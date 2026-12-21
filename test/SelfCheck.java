import com.tiiezhu.gamebooster.AppGuard;
import com.tiiezhu.gamebooster.Automation;
import com.tiiezhu.gamebooster.BoostTileService;
import com.tiiezhu.gamebooster.CustomProfiles;
import com.tiiezhu.gamebooster.GameNotificationListener;
import com.tiiezhu.gamebooster.GameplayRecorder;
import com.tiiezhu.gamebooster.GameStats;
import com.tiiezhu.gamebooster.BypassCharging;
import com.tiiezhu.gamebooster.CrosshairView;
import com.tiiezhu.gamebooster.FeatureGuide;
import com.tiiezhu.gamebooster.Games;
import com.tiiezhu.gamebooster.IpadView;
import com.tiiezhu.gamebooster.LingXuanBackgroundView;
import com.tiiezhu.gamebooster.LingXuanSplashView;
import com.tiiezhu.gamebooster.NetworkTools;
import com.tiiezhu.gamebooster.OverlayService;
import com.tiiezhu.gamebooster.ViewModeOverlayView;
import com.tiiezhu.gamebooster.SecurityCenter;
import com.tiiezhu.gamebooster.SoundRadarEngine;
import com.tiiezhu.gamebooster.SparklineView;
import com.tiiezhu.gamebooster.Strings;
import com.tiiezhu.gamebooster.SysStats;
import com.tiiezhu.gamebooster.ThemeSpec;
import com.tiiezhu.gamebooster.VoiceChanger;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Self-check non-trivial logic (CPU parser, Flash 60fps guard, 12-game catalog, profiles, LADB).
 * Run: $HOME/jdk17/bin/javac -cp build/manual-apk/classes:$HOME/android-sdk/platforms/android-34/android.jar test/SelfCheck.java && \
 *      $HOME/jdk17/bin/java -ea -cp test:build/manual-apk/classes SelfCheck
 */
public class SelfCheck {
    public static void main(String[] args) {
        // 1. Catalog: exact 12 games
        assert Games.LIST.length == 12 : "Expected 12 games, got " + Games.LIST.length;
        String[] expectedPkgs = {
            "com.tencent.ig", "com.tencent.igfit", "com.tencent.iglite",
            "com.mobile.legends", "com.dts.freefireth", "com.dts.freefiremax",
            "com.activision.callofduty.shooter", "com.miHoYo.GenshinImpact",
            "com.levelinfinite.sgameGlobal", "com.garena.game.df",
            "com.netease.newspike", "com.roblox.client"
        };
        for (String pkg : expectedPkgs) {
            assert Games.isKnownGame(pkg) : "Missing game pkg: " + pkg;
        }

        // 2. PUBG Flash 60fps-only guard (NEVER allow 90/120 for Flash)
        Games.Game flash = Games.LIST[1];
        assert flash.isFlash() : "Index 1 must be Flash";
        assert Games.clampFpsForGame(flash, 120) == 60 : "Flash must clamp 120 -> 60";
        assert Games.clampFpsForGame(flash, 90) == 60 : "Flash must clamp 90 -> 60";
        assert Games.clampFpsForGame(flash, 60) == 60 : "Flash must stay 60";
        String flashLadb = Games.ladbCommands(flash, 120);
        assert flashLadb.contains("peak_refresh_rate 60") : "Flash LADB must cap at 60Hz";
        assert !flashLadb.contains("peak_refresh_rate 120") : "Flash LADB must NOT request 120Hz";

        // 3. PUBG Mobile 120/90/60
        Games.Game pubgm = Games.LIST[0];
        assert Games.clampFpsForGame(pubgm, 120) == 120;
        assert Games.clampFpsForGame(pubgm, 90) == 90;
        assert Games.clampFpsForGame(pubgm, 60) == 60;
        assert Games.templateFor(120).contains("r.PUBGDeviceFPSLow=120");
        assert Games.templateFor(90).contains("r.PUBGDeviceFPSLow=90");
        assert Games.templateFor(60).contains("r.PUBGDeviceFPSLow=60");
        assert Games.ladbCommands(pubgm, 120).contains("peak_refresh_rate 120");

        // 4. Exact 3 Profiles (Hemat / Seimbang / Kompetisi) + migrasi performa/ultra -> kompetisi
        assert Games.PROFILES.length == 3 : "Expected 3 profiles, got " + Games.PROFILES.length;
        Games.Profile pHemat = Games.profileById("hemat");
        Games.Profile pSeimbang = Games.profileById("seimbang");
        Games.Profile pKompetisi = Games.profileById("kompetisi");
        assert pHemat.id.equals("hemat") && pHemat.peakHz == 60 && pHemat.brightness == 100
            && pHemat.animScale.equals("1.0") && !pHemat.gameDriver
            && !pHemat.disableAutoSync && !pHemat.blockUpdate;
        assert pSeimbang.id.equals("seimbang") && pSeimbang.peakHz == 90 && pSeimbang.brightness == 180
            && pSeimbang.animScale.equals("0.5") && pSeimbang.gameDriver
            && !pSeimbang.disableAutoSync && !pSeimbang.blockUpdate;
        assert pKompetisi.id.equals("kompetisi") && pKompetisi.peakHz == 120 && pKompetisi.minHz == 120
            && pKompetisi.brightness == 255 && pKompetisi.animScale.equals("0.0")
            && pKompetisi.gameDriver && pKompetisi.disableAutoSync
            && pKompetisi.blockUpdate;
        assert Games.profileById("performa").id.equals("kompetisi") : "performa must migrate to kompetisi";
        assert Games.profileById("ultra").id.equals("kompetisi") : "ultra must migrate to kompetisi";
        assert Games.profileById("unknown").id.equals("seimbang");

        // 5. /proc/stat CPU parser + delta computation
        SysStats.CpuSampler sampler = new SysStats.CpuSampler();
        assert SysStats.CpuSampler.parseProcStatLine(null) == null;
        assert SysStats.CpuSampler.parseProcStatLine("invalid line") == null;
        assert SysStats.CpuSampler.parseProcStatLine("cpu 1 2") == null;
        long[] s1 = SysStats.CpuSampler.parseProcStatLine("cpu  100 0 100 700 100 0 0 0"); // total=1000, idle=800
        assert s1 != null && s1[0] == 1000 && s1[1] == 800;
        assert sampler.computePercent(s1) == -2; // first sample
        long[] s2 = SysStats.CpuSampler.parseProcStatLine("cpu  150 0 150 750 150 0 0 0"); // total=1200 (+200), idle=900 (+100) => 50%
        assert sampler.computePercent(s2) == 50 : "Expected 50% CPU";
        assert sampler.computePercent(s2) == 0 : "Zero delta must return 0";

        // 6. Crosshair v1.1 spec: 4 shapes, 5 colors, clamping, alpha, 3 game presets
        assert CrosshairView.Spec.SHAPE_LABELS.length == 4 : "Expected 4 crosshair shapes";
        assert CrosshairView.Spec.COLOR_VALUES.length == 5 : "Expected 5 crosshair colors";
        assert CrosshairView.Spec.clampShape(-1) == CrosshairView.SHAPE_CROSS;
        assert CrosshairView.Spec.clampShape(99) == CrosshairView.SHAPE_CROSS;
        assert CrosshairView.Spec.clampShape(3) == CrosshairView.SHAPE_CROSS_DOT;
        assert CrosshairView.Spec.clampColorIdx(-1) == 1;
        assert CrosshairView.Spec.clampColorIdx(9) == 1;
        assert CrosshairView.Spec.clamp(5, 10, 80) == 10;
        assert CrosshairView.Spec.clamp(120, 10, 80) == 80;
        assert CrosshairView.Spec.alphaFromPercent(10) == 77 : "30% alpha clamp => 77";
        assert CrosshairView.Spec.alphaFromPercent(100) == 255;
        int[] pPubg = CrosshairView.Spec.preset("pubg");
        assert pPubg[0] == CrosshairView.SHAPE_CROSS && pPubg[1] == 1 : "PUBG preset must be silang hijau";
        int[] pFf = CrosshairView.Spec.preset("ff");
        assert pFf[0] == CrosshairView.SHAPE_DOT && pFf[1] == 2 : "FF preset must be titik kuning";
        int[] pCodm = CrosshairView.Spec.preset("codm");
        assert pCodm[0] == CrosshairView.SHAPE_CIRCLE && pCodm[1] == 0 : "CODM preset must be lingkaran putih";

        // 7. RAM optimizer pure-Java helpers: package safety, exclusions, dumpsys meminfo parser
        assert SysStats.isSafePackageName("com.instagram.android");
        assert !SysStats.isSafePackageName("com.bad;rm -rf /");
        assert !SysStats.isSafePackageName("no_dot");
        Set<String> launchers = new HashSet<String>(Collections.singletonList("com.miui.home"));
        assert SysStats.isExcludedRamPkg("com.tiiezhu.gamebooster", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        assert SysStats.isExcludedRamPkg("moe.shizuku.privileged.api", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        assert SysStats.isExcludedRamPkg("com.tencent.igfit", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        assert SysStats.isExcludedRamPkg("com.miui.home", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        assert SysStats.isExcludedRamPkg("com.android.systemui", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        assert !SysStats.isExcludedRamPkg("com.instagram.android", "com.tiiezhu.gamebooster", "com.tencent.igfit", launchers);
        SysStats.RamApp parsed = SysStats.parseDumpsysMeminfoLine("   145,280K: com.instagram.android:push (pid 9876 / activities)");
        assert parsed != null && parsed.pkg.equals("com.instagram.android") && parsed.pssKb == 145280;
        assert SysStats.parseDumpsysMeminfoLine("   10,000K: /system/bin/surfaceflinger (pid 500)") == null;

        // 8. Offline Voice Changer pure-Java DSP + WAV header
        int sr = 16000;
        short[] tone = new short[sr]; // 1.0 sec sine wave
        for (int i = 0; i < sr; i++) {
            tone[i] = (short) Math.round(16000.0 * Math.sin(2.0 * Math.PI * 440.0 * i / sr));
        }
        assert VoiceChanger.Dsp.EFFECT_LABELS.length == 5;
        short[] chip = VoiceChanger.Dsp.applyEffect(tone, sr, VoiceChanger.EFFECT_CHIPMUNK);
        short[] deep = VoiceChanger.Dsp.applyEffect(tone, sr, VoiceChanger.EFFECT_DEEP);
        short[] robo = VoiceChanger.Dsp.applyEffect(tone, sr, VoiceChanger.EFFECT_ROBOT);
        short[] fast = VoiceChanger.Dsp.applyEffect(tone, sr, VoiceChanger.EFFECT_FAST);
        short[] slow = VoiceChanger.Dsp.applyEffect(tone, sr, VoiceChanger.EFFECT_SLOW);
        assert chip.length < tone.length && chip.length > 0 : "Chipmunk must shorten samples";
        assert deep.length > tone.length : "Suara Dalam must lengthen samples";
        assert robo.length > tone.length : "Robot pitch-down must lengthen samples";
        assert fast.length < tone.length && fast.length > chip.length : "Cepat between Chipmunk and original";
        assert slow.length > tone.length && slow.length < deep.length : "Lambat between original and Suara Dalam";
        byte[] wav = VoiceChanger.Dsp.encodeWav(chip, sr);
        assert wav.length == 44 + chip.length * 2 : "WAV length must be 44 + 2*samples";
        assert wav[0] == 'R' && wav[1] == 'I' && wav[2] == 'F' && wav[3] == 'F';
        assert wav[8] == 'W' && wav[9] == 'A' && wav[10] == 'V' && wav[11] == 'E';
        assert wav[36] == 'd' && wav[37] == 'a' && wav[38] == 't' && wav[39] == 'a';

        Path mainAct = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/MainActivity.java");
        if (Files.isRegularFile(mainAct)) {
            try {
                String src = new String(Files.readAllBytes(mainAct), StandardCharsets.UTF_8);

                // 10. v1.4 Main + Boost sequence, Buka Biasa, honest not-installed guard, last played
                assert src.contains("\"Main + Boost\"") : "MainActivity must have Main + Boost button";
                assert src.contains("\"Buka Biasa\"") : "MainActivity must preserve Buka Biasa button";
                assert src.contains("game belum terpasang") : "MainActivity must log honest 'game belum terpasang'";
                assert src.contains("PanelSpec.PREF_LAST_GAME") && src.contains("PanelSpec.PREF_LAST_PROFILE")
                    : "MainActivity must persist last played game + profile";
                assert src.contains("PanelSpec.HONEST_OVERLAY_NOTE") : "MainActivity must display honest non-injection note";
                int pbStart = src.indexOf("private void playAndBoostGame(");
                assert pbStart > 0 : "playAndBoostGame method missing";
                String pbBody = src.substring(pbStart, src.indexOf("private void launchGamePlain(", pbStart));
                int idxInst = pbBody.indexOf("if (!isInstalled(g.pkg))");
                int idxProf = pbBody.indexOf("applyProfile(");
                int idxBoost = pbBody.indexOf("runBoost(");
                int idxGm = pbBody.indexOf("enableGameModeForBoost(");
                int idxHud = pbBody.indexOf("ACTION_HUD_ASSISTANT_ON");
                int idxOpen = pbBody.indexOf("startActivity(launchIntent)");
                assert idxInst >= 0 && idxProf > idxInst && idxBoost > idxProf
                    && idxGm > idxBoost && idxHud > idxGm && idxOpen > idxHud
                    : "Main+Boost order must be: installed-check -> Profil -> BOOST -> GameMode -> Overlay -> BukaGame";
            } catch (Exception e) {
                throw new AssertionError("Failed reading MainActivity.java: " + e.getMessage(), e);
            }
        }

        // 11. v1.4 In-game floating panel pure-Java spec + OverlayService wiring
        assert OverlayService.PanelSpec.MAIN_BOOST_STEPS.length == 5 : "Expected 5 Main+Boost steps";
        assert OverlayService.PanelSpec.BTN_QUICK_BOOST.equals("Boost Cepat");
        assert OverlayService.PanelSpec.BTN_CROSSHAIR.equals("Crosshair");
        assert OverlayService.PanelSpec.BTN_HUD_FPS.equals("HUD FPS");
        assert OverlayService.PanelSpec.BTN_STOP_BOOSTER.equals("Stop Booster");
        assert OverlayService.PanelSpec.BTN_COLLAPSE.equals("Ciutkan");
        assert OverlayService.PanelSpec.HONEST_OVERLAY_NOTE.contains("TIDAK menyuntik/mengubah APK game")
            && OverlayService.PanelSpec.HONEST_OVERLAY_NOTE.contains("TIDAK membaca memori game");
        int collapsedFlags = OverlayService.PanelSpec.computeWindowFlags(false, 8, 32, 128);
        assert (collapsedFlags & 8) != 0 && (collapsedFlags & 32) == 0 && (collapsedFlags & 128) != 0
            : "Collapsed bubble must set FLAG_NOT_FOCUSABLE";
        int expandedFlags = OverlayService.PanelSpec.computeWindowFlags(true, 8, 32, 128);
        assert (expandedFlags & 8) == 0 && (expandedFlags & 32) != 0 && (expandedFlags & 128) != 0
            : "Expanded panel must be focusable (clear FLAG_NOT_FOCUSABLE) with FLAG_NOT_TOUCH_MODAL";
        assert OverlayService.PanelSpec.formatLastPlayed("PUBG Mobile Flash", "Seimbang")
            .equals("Terakhir dimainkan: PUBG Mobile Flash + Seimbang");
        assert OverlayService.PanelSpec.formatLastPlayed("", "")
            .equals("Terakhir dimainkan: belum ada");
        assert OverlayService.PanelSpec.formatActiveStatus("PUBG Mobile Flash")
            .equals("LingXuan aktif di PUBG Mobile Flash");

        Path ovSvc = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/OverlayService.java");
        if (Files.isRegularFile(ovSvc)) {
            try {
                String ovSrc = new String(Files.readAllBytes(ovSvc), StandardCharsets.UTF_8);
                assert ovSrc.contains("TYPE_APPLICATION_OVERLAY") : "OverlayService must use TYPE_APPLICATION_OVERLAY";
                assert ovSrc.contains("FLAG_NOT_FOCUSABLE") && ovSrc.contains("FLAG_NOT_TOUCH_MODAL")
                    : "OverlayService must toggle focusability between bubble and panel";
                assert ovSrc.contains("PanelSpec.BTN_QUICK_BOOST") : "Panel must wire Boost Cepat";
                assert ovSrc.contains("PanelSpec.BTN_CROSSHAIR") : "Panel must wire Crosshair toggle";
                assert ovSrc.contains("PanelSpec.BTN_HUD_FPS") : "Panel must wire HUD FPS toggle";
                assert ovSrc.contains("PanelSpec.BTN_STOP_BOOSTER") : "Panel must wire Stop Booster";
                assert ovSrc.contains("PanelSpec.BTN_COLLAPSE") : "Panel must wire Ciutkan button";
                assert ovSrc.contains("runQuickBoostSync") && ovSrc.contains("restoreGameModeSync")
                    : "OverlayService must share Boost and Stop Booster restore logic";
            } catch (Exception e) {
                throw new AssertionError("Failed reading OverlayService.java: " + e.getMessage(), e);
            }
        }

        // 12. v1.5+ LingXuan Theme: palette, reduced motion, real score formula, custom views, all old sections preserved
        assert LingXuanBackgroundView.Spec.BRAND_TITLE.equals("LingXuan 凌玄");
        assert !LingXuanBackgroundView.Spec.BRAND_TAGLINE.contains("!") : "Tagline must not contain exclamation mark";
        assert LingXuanBackgroundView.Spec.HEX_OBSIDIAN.equals("#111111") && LingXuanBackgroundView.Spec.OBSIDIAN == 0xFF111111;
        assert LingXuanBackgroundView.Spec.HEX_CHARCOAL.equals("#252525") && LingXuanBackgroundView.Spec.CHARCOAL == 0xFF252525;
        assert LingXuanBackgroundView.Spec.HEX_SMOKE.equals("#777777") && LingXuanBackgroundView.Spec.SMOKE == 0xFF777777;
        assert LingXuanBackgroundView.Spec.HEX_ASH_WHITE.equals("#D6D3CE") && LingXuanBackgroundView.Spec.ASH_WHITE == 0xFFD6D3CE;
        assert LingXuanBackgroundView.Spec.HEX_ANTIQUE_GOLD.equals("#C6A46A") && LingXuanBackgroundView.Spec.ANTIQUE_GOLD == 0xFFC6A46A;
        assert LingXuanBackgroundView.Spec.HEX_SOFT_GOLD_GLOW.equals("#E8CC91") && LingXuanBackgroundView.Spec.SOFT_GOLD_GLOW == 0xFFE8CC91;
        assert LingXuanBackgroundView.Spec.HEX_DEEP_SHADOW.equals("#090909") && LingXuanBackgroundView.Spec.DEEP_SHADOW == 0xFF090909;
        assert LingXuanBackgroundView.Spec.MAX_AMBIENT_PARTICLES == 12 : "v2.16 gold dust must stay bounded at 12 particles, Home only";
        assert LingXuanBackgroundView.Spec.FRAME_INTERVAL_MS >= 30L : "Frame throttle must be >= 30ms";
        assert LingXuanBackgroundView.Spec.isReducedMotionScale(0f) : "Scale 0 must trigger reduced motion";
        assert !LingXuanBackgroundView.Spec.isReducedMotionScale(1f) : "Scale 1 must allow animation";

        // Honest real performance score (RAM free + CPU idle + temp, -1 when unavailable)
        assert SysStats.computePerformanceScore(4000, 8000, 20, 35.0f) == 66 : "Expected real weighted score 66";
        assert SysStats.computePerformanceScore(4000, 8000, -1, 35.0f) == 58 : "Missing CPU must compute honestly from RAM+Temp";
        assert SysStats.computePerformanceScore(0, 0, -1, -1f) == -1 : "No real metrics must return -1 (display '-')";

        Path bgPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/LingXuanBackgroundView.java");
        Path ringPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/LingXuanRingView.java");
        Path chPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/CrosshairView.java");
        assert Files.isRegularFile(bgPath) : "LingXuanBackgroundView.java must exist";
        assert Files.isRegularFile(ringPath) : "LingXuanRingView.java must exist";
        try {
            String bgSrc = new String(Files.readAllBytes(bgPath), StandardCharsets.UTF_8);
            assert bgSrc.contains("ANIMATOR_DURATION_SCALE") : "Background view must respect reduced motion";
            String ringSrc = new String(Files.readAllBytes(ringPath), StandardCharsets.UTF_8);
            assert ringSrc.contains("setBoosting") && ringSrc.contains("playBoostSuccess") && ringSrc.contains("\"-\"")
                : "Ring view must support boost waves, success animation, and honest '-' fallback";

            String mSrc = new String(Files.readAllBytes(mainAct), StandardCharsets.UTF_8);
            assert mSrc.contains("new LingXuanBackgroundView") : "MainActivity must instantiate LingXuanBackgroundView";
            assert mSrc.contains("new LingXuanRingView") : "MainActivity must instantiate LingXuanRingView";
            assert mSrc.contains("Typeface.SERIF") : "MainActivity must use serif headings";
            assert mSrc.contains("SysStats.computePerformanceScore") : "MainActivity must feed real score into ring";
            assert !mSrc.contains("#0F1115") && !mSrc.contains("#FFD54F") : "Old theme colors must be removed from MainActivity";
            String[] requiredSections = {
                "1. Dashboard Live", "2. One-Tap BOOST", "2b. Optimasi RAM",
                "3. Profil Performa", "4. Game Mode", "5. Floating Overlay",
                "6. Crosshair Overlay", "7. Voice Changer", "8. Shizuku",
                "9. Game Launcher", "10. FPS Unlock", "11. Log Aktivitas"
            };
            for (String sec : requiredSections) {
                assert mSrc.contains(sec) : "Missing preserved section: " + sec;
            }

            String oSrc = new String(Files.readAllBytes(ovSvc), StandardCharsets.UTF_8);
            assert oSrc.contains("LingXuanBackgroundView.Spec") : "OverlayService must use LingXuan palette";
            assert !oSrc.contains("#0F1115") && !oSrc.contains("#FFD54F") : "Old theme colors must be removed from OverlayService";

            String cSrc = new String(Files.readAllBytes(chPath), StandardCharsets.UTF_8);
            assert !cSrc.contains("FFD54F") : "Old gold color must be removed from CrosshairView";
        } catch (Exception e) {
            throw new AssertionError("Failed reading v1.5 sources: " + e.getMessage(), e);
        }

        Path readme = Paths.get("README.md");
        if (Files.isRegularFile(readme)) {
            try {
                String rSrc = new String(Files.readAllBytes(readme), StandardCharsets.UTF_8);
                // README publik universal: versi terkini, kompatibilitas semua smartphone,
                // tanpa penyebutan layanan lain / orang lain / merek / spesifikasi perangkat.
                assert rSrc.contains("2.21.0") && rSrc.contains("versionCode 36")
                    && rSrc.contains("universal") && rSrc.contains("semua model smartphone Android")
                    && rSrc.contains("created by Tiiezhu")
                    && rSrc.contains("Android 7.0") && rSrc.contains("Android 10")
                    && rSrc.contains("Sound Radar") && rSrc.contains("Mode View")
                    && rSrc.contains("Panel asisten in-game") && rSrc.contains("Panduan Fitur")
                    && rSrc.contains("77 entri")
                    : "README must document universal compatibility and v2.21.0";
                assert !rSrc.contains("XArena") && !rSrc.contains("Infinix")
                    && !rSrc.contains("Dimensity") && !rSrc.contains("Note 50")
                    && !rSrc.contains("Magic Voice Changer")
                    : "README must not mention other services or device brands/specs";
                assert rSrc.contains("tidak menyuntik") && rSrc.contains("tidak membaca memori game")
                    : "README must include honest non-injection notice";
                assert !rSrc.contains("SOC 2") && !rSrc.contains("ISO 27001")
                    : "README must NEVER claim fake security certifications";
            } catch (Exception e) {
                throw new AssertionError("Failed reading README.md: " + e.getMessage(), e);
            }
        }

        // 13. v1.6 LingXuan Landscape Desktop Edition: orientation, 5-menu sidebar, Home 3-col + 4 cards, real toggles, sparkline, no fake metrics
        SparklineView.History hist = new SparklineView.History();
        assert SparklineView.History.CAPACITY == 30 : "Sparkline capacity must be 30";
        hist.push(-5); // ignored
        assert hist.size() == 0 : "Negative sample must be ignored";
        for (int i = 0; i < 35; i++) hist.push(i * 4); // overflows capacity + clamps > 100
        assert hist.size() == 30 : "Sparkline buffer must cap at 30";
        assert hist.get(0) == 20 : "Oldest retained sample must be 5*4=20, got " + hist.get(0);
        assert hist.get(29) == 100 : "Samples > 100 must clamp to 100";

        try {
            String mfSrc = new String(Files.readAllBytes(Paths.get("app/src/main/AndroidManifest.xml")), StandardCharsets.UTF_8);
            assert mfSrc.contains("android:screenOrientation=\"sensorLandscape\"")
                : "AndroidManifest must set sensorLandscape";

            String mSrc = new String(Files.readAllBytes(mainAct), StandardCharsets.UTF_8);
            assert mSrc.contains("SCREEN_ORIENTATION_SENSOR_LANDSCAPE") : "MainActivity must request SENSOR_LANDSCAPE";
            assert mSrc.contains("buildSidebar(") && mSrc.contains("\"LingXuan v2.21.0\"")
                : "MainActivity must build sidebar with v2.21.0 footer";
            String[] sidebarMenus = { "\"Home\"", "\"Boost\"", "\"Tools\"", "\"Settings\"", "\"About\"" };
            for (String menu : sidebarMenus) {
                assert mSrc.contains(menu) : "Missing sidebar menu: " + menu;
            }
            assert mSrc.contains("\"Performance Status\"") && mSrc.contains("\"Boost Now\"")
                && mSrc.contains("\"Boost Features\"") && mSrc.contains("new SparklineView")
                : "Home panel must have 3-column Performance Status, Boost Now, Boost Features, and SparklineView";
            String[] bottomCards = { "\"Game Mode\"", "\"Junk Cleaner\"", "\"Temp Monitor\"", "\"Battery Saver\"" };
            for (String cardName : bottomCards) {
                assert mSrc.contains(cardName) : "Missing Home bottom card: " + cardName;
            }
            assert mSrc.contains("\"Optimasi selesai\"") && mSrc.contains("boostDoneOnce = true")
                : "Top bar quiet status must activate after BOOST succeeds without exclamation mark";

            // 4 Boost Features toggles wired to real actions + Flash 60 clamp preserved
            assert mSrc.contains("onToggleTurboMode(") && mSrc.contains("onToggleRamCleaner(")
                && mSrc.contains("onToggleNetworkOptimizer(") && mSrc.contains("onToggleFpsBoost(")
                : "All 4 Boost Features toggles must be wired to real handlers";
            int fpsTogIdx = mSrc.indexOf("private void onToggleFpsBoost(");
            String fpsTogBody = mSrc.substring(fpsTogIdx, mSrc.indexOf("private void refreshHomeStateUi(", fpsTogIdx));
            assert fpsTogBody.contains("Games.clampFpsForGame(") && fpsTogBody.contains("peak_refresh_rate")
                : "FPS Boost toggle must clamp Flash to 60 and apply real refresh rate";

            // No hardcoded fake metrics
            assert !mSrc.contains("144 FPS") && !mSrc.contains("98%")
                : "MainActivity must NOT hardcode fake metrics (144 FPS / 98%)";

            String shSrc = new String(Files.readAllBytes(Paths.get("build.sh")), StandardCharsets.UTF_8);
            assert shSrc.contains("--version-code 36") && shSrc.contains("--version-name \"2.21.0\"")
                && shSrc.contains("game-booster-v2.21.apk") && shSrc.contains("game-booster-debug.keystore")
                && shSrc.contains("aapt2\" compile --dir app/src/main/res")
                : "build.sh must compile res and target versionCode 36 / 2.21.0 with same keystore";

            // 14. v1.7 in-game assistant: edge tab, slide-in side panel, all live controls, auto-activation via Main+Boost
            assert OverlayService.PanelSpec.EDGE_TAB_WIDTH_DP == 28 : "Edge tab width must be ~28dp";
            assert OverlayService.PanelSpec.EDGE_TAB_HEIGHT_DP == 90 : "Edge tab height must be ~90dp";
            assert OverlayService.PanelSpec.SIDE_PANEL_WIDTH_DP == 280 : "Side panel width must be ~280dp";
            assert OverlayService.PanelSpec.EDGE_TAB_LABEL.contains("G") && OverlayService.PanelSpec.EDGE_TAB_LABEL.contains("B")
                : "Edge tab label must contain vertical GB";
            assert OverlayService.PanelSpec.BTN_VIEW_MODE.equals("Mode View") : "Panel must define Mode View button (DND removed in v2.16)";
            assert OverlayService.PanelSpec.BTN_OPEN_APP.equals("Buka LingXuan") : "Panel must define Buka LingXuan button";
            assert OverlayService.PanelSpec.BTN_HOME_ASSISTANT_ON.equals("Aktifkan Asisten Game")
                : "Home must define Aktifkan Asisten Game button";
            int sideFlags = OverlayService.PanelSpec.computeSidePanelFlags(32, 262144, 128);
            assert (sideFlags & 8) == 0 && (sideFlags & 32) != 0 && (sideFlags & 262144) != 0 && (sideFlags & 128) != 0
                : "Open side panel must be focusable with FLAG_NOT_TOUCH_MODAL | FLAG_WATCH_OUTSIDE_TOUCH | FLAG_KEEP_SCREEN_ON";
            assert OverlayService.PanelSpec.clampEdgeY(-20, 1080, 90) == 0 : "Edge tab Y clamp min 0";
            assert OverlayService.PanelSpec.clampEdgeY(2000, 1080, 90) == 990 : "Edge tab Y clamp max screen-tab";
            assert OverlayService.PanelSpec.clampEdgeY(300, 1080, 90) == 300 : "Edge tab Y inside bounds unchanged";

            String ovSrc = new String(Files.readAllBytes(ovSvc), StandardCharsets.UTF_8);
            assert ovSrc.contains("ACTION_ASSISTANT_ON") && ovSrc.contains("ACTION_ASSISTANT_OFF")
                : "OverlayService must expose ACTION_ASSISTANT_ON/OFF";
            assert ovSrc.contains("showEdgeTab()") && ovSrc.contains("openSidePanel()") && ovSrc.contains("closeSidePanel()")
                : "OverlayService must implement edge tab and slide-in side panel";
            assert ovSrc.contains("FLAG_WATCH_OUTSIDE_TOUCH") && ovSrc.contains("ACTION_OUTSIDE")
                : "Side panel must close on outside tap without blocking center";
            assert ovSrc.contains("panelBrightSeek") && ovSrc.contains("applyBrightnessManualSync")
                : "Side panel must wire live Brightness SeekBar reusing Game Mode logic";
            assert ovSrc.contains("PanelSpec.BTN_VIEW_MODE") && !ovSrc.contains("setDndSync")
                : "Side panel must wire Mode View toggle and no DND toggle";
            assert ovSrc.contains("PanelSpec.BTN_OPEN_APP") && ovSrc.contains("PanelSpec.BTN_CLOSE")
                : "Side panel must wire Buka Game Booster and Close buttons";
            assert ovSrc.contains("PanelSpec.HONEST_OVERLAY_NOTE")
                : "Side panel must display honest non-injection note";

            // Auto-activation in Main+Boost + manual button on Home
            int pbStart2 = mSrc.indexOf("private void playAndBoostGame(");
            String pbBody2 = mSrc.substring(pbStart2, mSrc.indexOf("private void launchGamePlain(", pbStart2));
            assert pbBody2.contains("ACTION_HUD_ASSISTANT_ON")
                : "Main+Boost must auto-activate both HUD FPS and Assistant edge tab via combined action";
            assert mSrc.contains("PanelSpec.BTN_HOME_ASSISTANT_ON") && mSrc.contains("toggleAssistant()")
                : "Home dashboard must wire 'Aktifkan Asisten Game' button";

            // 15. v1.9 LingXuan-only tokens + 9-pass AI Unslop checklist (4dp grid, 240-280dp sidebar, nested radii, contrast >= 4.5:1)
            assert ThemeSpec.OBSIDIAN == 0xFF111111 && ThemeSpec.CHARCOAL == 0xFF252525
                && ThemeSpec.SMOKE == 0xFF777777 && ThemeSpec.ASH_WHITE == 0xFFD6D3CE
                && ThemeSpec.ANTIQUE_GOLD == 0xFFC6A46A && ThemeSpec.SOFT_GOLD_GLOW == 0xFFE8CC91
                && ThemeSpec.DEEP_SHADOW == 0xFF090909 : "ThemeSpec must preserve exact LingXuan palette";
            assert ThemeSpec.BG == ThemeSpec.OBSIDIAN && ThemeSpec.ACCENT == ThemeSpec.ANTIQUE_GOLD
                && ThemeSpec.ACCENT_GLOW == ThemeSpec.SOFT_GOLD_GLOW && ThemeSpec.TEXT == ThemeSpec.ASH_WHITE
                && ThemeSpec.ON_ACCENT == ThemeSpec.DEEP_SHADOW : "Semantic tokens must map to LingXuan";

            assert ThemeSpec.SPACE_GRID_DP == 4 && ThemeSpec.SPACE_ITEM_DP % 4 == 0
                && ThemeSpec.SPACE_CARD_PAD_DP % 4 == 0 && ThemeSpec.SPACE_GROUP_DP % 4 == 0
                && ThemeSpec.SPACE_SECTION_DP % 4 == 0 && ThemeSpec.SPACE_GUTTER_DP % 4 == 0
                && ThemeSpec.SPACE_ITEM_DP < ThemeSpec.SPACE_GROUP_DP
                && ThemeSpec.SIDEBAR_WIDTH_DP >= 240 && ThemeSpec.SIDEBAR_WIDTH_DP <= 280
                && ThemeSpec.ICON_SIZE_DP == 16 && ThemeSpec.ICON_STROKE_DP == 1.5f
                && ThemeSpec.TOUCH_TARGET_MIN_DP == 48 : "Unslop 4dp grid, 240-280dp sidebar, 16dp/1.5 stroke icons required";
            assert ThemeSpec.CORNER_BTN_DP >= 8 && ThemeSpec.CORNER_BTN_DP <= 10
                && ThemeSpec.CORNER_CARD_DP >= 12 && ThemeSpec.CORNER_CARD_DP <= 16
                && (ThemeSpec.CORNER_CARD_DP - ThemeSpec.CORNER_BTN_DP) >= 4
                : "Unslop nested radii required (controls 8-10dp, cards 12-16dp)";
            assert ThemeSpec.TEXT_APP_TITLE_SP == 20 && ThemeSpec.TEXT_SECTION_TITLE_SP == 16
                && ThemeSpec.TEXT_BODY_SP == 13 && ThemeSpec.TEXT_SMALL_SP == 11
                && ThemeSpec.HEADING_LETTER_SPACING == 0.0f : "Typography scale 20/16/13/11sp with zero wide tracking required";

            assert ThemeSpec.contrastRatio(ThemeSpec.TEXT, ThemeSpec.BG) >= ThemeSpec.MIN_CONTRAST_NORMAL : "TEXT/BG contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.TEXT, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "TEXT/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.TEXT_SECONDARY, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "SECONDARY/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.TEXT_MUTED, ThemeSpec.BG) >= ThemeSpec.MIN_CONTRAST_NORMAL : "MUTED/BG contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.TEXT_MUTED, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "MUTED/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.ACCENT, ThemeSpec.BG) >= ThemeSpec.MIN_CONTRAST_NORMAL : "ACCENT/BG contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.ACCENT, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "ACCENT/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.ACCENT_GLOW, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "GLOW/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.ON_ACCENT, ThemeSpec.ACCENT) >= ThemeSpec.MIN_CONTRAST_NORMAL : "ON_ACCENT/ACCENT contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.STATUS_OK, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "OK/CARD contrast < 4.5";
            assert ThemeSpec.contrastRatio(ThemeSpec.STATUS_DANGER, ThemeSpec.CARD_OPAQUE) >= ThemeSpec.MIN_CONTRAST_NORMAL : "DANGER/CARD contrast < 4.5";

            // Ensure NO Red Magic / Black Shark colors, NO hype words, NO fake security certifications, NO exclamation marks in UI strings
            Path javaDir = Paths.get("app/src/main/java/com/tiiezhu/gamebooster");
            Pattern strLitPat = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(javaDir, "*.java")) {
                for (Path jf : ds) {
                    String jsrc = new String(Files.readAllBytes(jf), StandardCharsets.UTF_8);
                    String upper = jsrc.toUpperCase(java.util.Locale.US);
                    assert !upper.contains("E10600") && !upper.contains("00E676")
                        && !upper.contains("RED_MAGIC") && !upper.contains("BLACK_SHARK")
                        : "Forbidden Red Magic / Black Shark color or token found in " + jf.getFileName();
                    assert !upper.contains("SOC 2") && !upper.contains("ISO 27001") && !upper.contains("ISO27001")
                        : "Forbidden fake security certification claim in " + jf.getFileName();
                    Matcher sm = strLitPat.matcher(jsrc);
                    while (sm.find()) {
                        String lit = sm.group(1);
                        assert !lit.contains("!") : "Unslop Pass 4: exclamation mark in " + jf.getFileName() + ": " + lit;
                        String low = lit.toLowerCase(java.util.Locale.US);
                        assert !low.contains("supercharge") && !low.contains("seamless") && !low.contains("ai-powered")
                            : "Unslop Pass 4: hype word in " + jf.getFileName() + ": " + lit;
                    }
                }
            }

            // Unslop UI checks: sentence-case sidebar headers, vector icons (no emoji), tabular nums, single easing, no decorative filler or idle loops
            assert mSrc.contains("\"Utama\"") && mSrc.contains("\"Alat\"") && mSrc.contains("\"Sistem\"")
                && !mSrc.contains("\"UTAMA\"") && !mSrc.contains("\"ALAT\"") && !mSrc.contains("\"SISTEM\"")
                : "Sidebar group headers must be sentence case (Utama, Alat, Sistem)";
            assert mSrc.contains("NavIconDrawable") && !mSrc.contains("⚡") && !mSrc.contains("⚙") && !mSrc.contains("ℹ")
                : "MainActivity must use vector NavIconDrawable and no emoji icons";
            assert mSrc.contains("setFontFeatureSettings(\"tnum\")") && ovSrc.contains("setFontFeatureSettings(\"tnum\")")
                : "Tabular figures (tnum) must be applied to numeric readouts";
            assert mSrc.contains("PathInterpolator") && ovSrc.contains("PathInterpolator")
                : "Single cubic-bezier PathInterpolator easing must be used";
            assert mSrc.contains("OnApplyWindowInsetsListener") && ovSrc.contains("OnApplyWindowInsetsListener")
                : "Both MainActivity and OverlayService must apply safe-area window insets";
            assert mSrc.contains("RippleDrawable") && ovSrc.contains("RippleDrawable")
                : "Buttons must use RippleDrawable pressed feedback without layout shift";
            assert !mSrc.contains("HorizontalScrollView") && !ovSrc.contains("HorizontalScrollView")
                : "App must not use horizontal scroll";

            String bgSrcCheck = new String(Files.readAllBytes(bgPath), StandardCharsets.UTF_8);
            assert !bgSrcCheck.contains("ValueAnimator.INFINITE") && !bgSrcCheck.contains("smokePaint") && !bgSrcCheck.contains("mountainFar")
                : "Unslop Pass 8 & 9: background must have no decorative blobs/smoke/mountains and no infinite loop";
            String ringSrcCheck = new String(Files.readAllBytes(ringPath), StandardCharsets.UTF_8);
            assert !ringSrcCheck.contains("pulsePhase") && !ringSrcCheck.contains("glowPaint")
                : "Unslop Pass 8 & 9: ring must have no idle pulse or blurry glow";

            Pattern tinyFont = Pattern.compile("setTextSize\\(\\s*(?:[0-9]|10)(?:\\.\\d+f?)?\\s*\\)");
            Matcher mMainTiny = tinyFont.matcher(mSrc);
            assert !mMainTiny.find() : "MainActivity has setTextSize < 11sp: " + mMainTiny.group();
            Matcher mOvTiny = tinyFont.matcher(ovSrc);
            assert !mOvTiny.find() : "OverlayService has setTextSize < 11sp: " + mOvTiny.group();

            // Shortened descriptions with honest warnings preserved
            assert OverlayService.PanelSpec.HONEST_OVERLAY_NOTE.length() <= 100
                : "HONEST_OVERLAY_NOTE should be concise (<= 100 chars), got " + OverlayService.PanelSpec.HONEST_OVERLAY_NOTE.length();
            for (Games.Profile gp : Games.PROFILES) {
                assert gp.desc.length() <= 60 : "Profile desc too long: " + gp.desc;
            }

            // 16. v1.9 (B) Pusat Keamanan
            assert SecurityCenter.Spec.TITLE.equals("Pusat Keamanan");
            assert SecurityCenter.Spec.BTN_RUN_CHECK.equals("Periksa Keamanan");
            assert SecurityCenter.Spec.DISPLAY_PERMISSIONS.length == 4 : "Expected 4 documented permissions in Pusat Keamanan (DND removed in v2.16)";
            assert SecurityCenter.Spec.findUnexpectedPermissions(SecurityCenter.Spec.DECLARED_MANIFEST_PERMS).isEmpty();
            assert SecurityCenter.Spec.findUnexpectedPermissions(new String[] { "android.permission.READ_CONTACTS" }).size() == 1;
            String joinedStmts = String.join(" ", SecurityCenter.Spec.HONEST_STATEMENTS);
            assert joinedStmts.contains("8.8.8.8") && joinedStmts.contains("Tanpa login")
                && joinedStmts.contains("kata sandi") && joinedStmts.contains("Shizuku")
                : "Pusat Keamanan must state offline/ping 8.8.8.8, no login, no password, and Shizuku consent";
            String secReport = SecurityCenter.Spec.buildReport(true, 10, 10, Collections.<String>emptyList(), true);
            assert secReport.contains("[OK] Tidak ada angka palsu")
                && secReport.contains("[OK] Tidak ada tombol mati")
                && secReport.contains("[OK] Izin sesuai daftar")
                : "SecurityCenter report format mismatch";
            assert mSrc.contains("SecurityCenter.Spec.TITLE") && mSrc.contains("SecurityCenter.Spec.BTN_RUN_CHECK")
                && mSrc.contains("runSecuritySelfCheck()") : "MainActivity must wire Pusat Keamanan panel and Periksa Keamanan button";

            // 17. v1.9.3 LingXuan (凌玄) App Label + Transparent Launcher Icon (no white border) in AndroidManifest, res/mipmap-* & APK badging
            assert mfSrc.contains("package=\"com.tiiezhu.gamebooster\"") : "Package name must NOT change";
            assert mfSrc.contains("android:label=\"LingXuan (凌玄)\"") : "App label must be LingXuan (凌玄)";
            assert mfSrc.contains("android:icon=\"@mipmap/ic_launcher\"")
                && mfSrc.contains("android:roundIcon=\"@mipmap/ic_launcher_round\"")
                : "AndroidManifest must set android:icon=@mipmap/ic_launcher and android:roundIcon=@mipmap/ic_launcher_round";
            String[] mipmaps = { "mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi" };
            int[] mipmapSizes = { 48, 72, 96, 144, 192 };
            for (int i = 0; i < mipmaps.length; i++) {
                Path ic = Paths.get("app/src/main/res/" + mipmaps[i] + "/ic_launcher.png");
                assert Files.isRegularFile(ic) && Files.size(ic) > 1000 : "Missing launcher icon: " + ic;
                byte[] hdr = Files.readAllBytes(ic);
                assert hdr.length > 26 && (hdr[0] & 0xFF) == 0x89 && hdr[1] == 'P' && hdr[2] == 'N' && hdr[3] == 'G'
                    : "Invalid PNG header: " + ic;
                int w = ((hdr[16] & 0xFF) << 24) | ((hdr[17] & 0xFF) << 16) | ((hdr[18] & 0xFF) << 8) | (hdr[19] & 0xFF);
                int h = ((hdr[20] & 0xFF) << 24) | ((hdr[21] & 0xFF) << 16) | ((hdr[22] & 0xFF) << 8) | (hdr[23] & 0xFF);
                assert w == mipmapSizes[i] && h == mipmapSizes[i]
                    : "Icon size mismatch for " + ic + ": got " + w + "x" + h + ", expected " + mipmapSizes[i];
                BufferedImage bi = ImageIO.read(ic.toFile());
                assert bi != null && bi.getColorModel().hasAlpha()
                    : "Icon must have alpha channel: " + ic;
                assertTransparentBorder(bi, ic.toString());
            }
            Path srcIcon192Trans = Paths.get("icon/lingxuan_icon_192_transparent.png");
            Path oldIcon192 = Paths.get("icon/lingxuan_icon_192.png");
            Path resIconXxx = Paths.get("app/src/main/res/mipmap-xxxhdpi/ic_launcher.png");
            byte[] xxxBytes = Files.readAllBytes(resIconXxx);
            assert Files.isRegularFile(srcIcon192Trans)
                && Arrays.equals(Files.readAllBytes(srcIcon192Trans), xxxBytes)
                : "mipmap-xxxhdpi/ic_launcher.png must match icon/lingxuan_icon_192_transparent.png";
            assert !Files.isRegularFile(oldIcon192)
                || !Arrays.equals(Files.readAllBytes(oldIcon192), xxxBytes)
                : "mipmap-xxxhdpi/ic_launcher.png must NOT be the old opaque icon/lingxuan_icon_192.png";
            Path apkPath = Paths.get("game-booster-v2.21.apk");
            assert Files.isRegularFile(apkPath) : "Built APK missing: " + apkPath;
            try (ZipFile zf = new ZipFile(apkPath.toFile())) {
                for (String mm : mipmaps) {
                    ZipEntry ze = zf.getEntry("res/" + mm + "-v4/ic_launcher.png");
                    if (ze == null) ze = zf.getEntry("res/" + mm + "/ic_launcher.png");
                    assert ze != null : "APK missing packaged mipmap icon: " + mm;
                    try (InputStream is = zf.getInputStream(ze)) {
                        BufferedImage apkBi = ImageIO.read(is);
                        assert apkBi != null && apkBi.getColorModel().hasAlpha()
                            : "Packaged APK icon must preserve alpha channel: " + ze.getName();
                        assertTransparentBorder(apkBi, apkPath + "!" + ze.getName());
                    }
                }
            }
            String sdk = System.getenv("ANDROID_HOME");
            if (sdk == null || sdk.isEmpty()) {
                String envHome = System.getenv("HOME");
                sdk = (envHome != null && !envHome.isEmpty() ? envHome : System.getProperty("user.home")) + "/android-sdk";
            }
            Process badgingProc = new ProcessBuilder(
                sdk + "/build-tools/34.0.0/aapt2", "dump", "badging", apkPath.toString()
            ).redirectErrorStream(true).start();
            String badging = new String(badgingProc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int badgingExit = badgingProc.waitFor();
            assert badgingExit == 0 : "aapt2 dump badging failed (exit " + badgingExit + "): " + badging;
            assert badging.contains("package: name='com.tiiezhu.gamebooster'")
                && badging.contains("versionCode='36'")
                && badging.contains("versionName='2.21.0'")
                : "APK badging package/version mismatch: " + badging;
            assert badging.contains("application-label:'LingXuan (凌玄)'")
                : "APK badging must report application-label:'LingXuan (凌玄)'";
            assert badging.contains("application-icon-640:'res/mipmap-anydpi-v26/ic_launcher.xml'")
                || badging.contains("application-icon-65534:'res/mipmap-anydpi-v26/ic_launcher.xml'")
                : "APK badging must report packaged adaptive icon res/mipmap-anydpi-v26/ic_launcher.xml";

            // 18. v1.9 (D) Bypass Charging (honest reminder + heat monitor, NO sysfs writes)
            assert BypassCharging.Spec.TITLE.equals("Bypass Charging");
            assert BypassCharging.Spec.DEFAULT_LIMIT_PCT == 80;
            assert BypassCharging.Spec.LIMIT_OPTIONS.length == 3
                && BypassCharging.Spec.LIMIT_OPTIONS[0] == 70
                && BypassCharging.Spec.LIMIT_OPTIONS[1] == 80
                && BypassCharging.Spec.LIMIT_OPTIONS[2] == 90;
            assert BypassCharging.Spec.clampLimitPct(70) == 70;
            assert BypassCharging.Spec.clampLimitPct(90) == 90;
            assert BypassCharging.Spec.clampLimitPct(55) == 80;
            assert BypassCharging.Spec.shouldAlert(true, true, true, 80, 80);
            assert BypassCharging.Spec.shouldAlert(true, true, true, 92, 80);
            assert !BypassCharging.Spec.shouldAlert(false, true, true, 85, 80);
            assert !BypassCharging.Spec.shouldAlert(true, false, true, 85, 80);
            assert !BypassCharging.Spec.shouldAlert(true, true, false, 85, 80);
            assert !BypassCharging.Spec.shouldAlert(true, true, true, 79, 80);
            assert BypassCharging.Spec.formatLimitAlert(80)
                .equals("Baterai sudah 80% — cabut charger supaya baterai tidak panas saat main");
            assert BypassCharging.Spec.HONEST_NOTE.contains("bukan bypass hardware");
            assert BypassCharging.Spec.KNOWN_SYSFS_PATHS.length >= 4;

            Path bcPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/BypassCharging.java");
            String bcSrc = new String(Files.readAllBytes(bcPath), StandardCharsets.UTF_8);
            assert !bcSrc.contains("FileOutputStream") && !bcSrc.contains("FileWriter")
                && !bcSrc.contains("RandomAccessFile") && !bcSrc.contains("Files.write")
                : "BypassCharging must never write sysfs directly (only validated Shizuku shell writes)";
            assert mSrc.contains("ACTION_POWER_CONNECTED") && mSrc.contains("ACTION_POWER_DISCONNECTED")
                && mSrc.contains("ACTION_BATTERY_CHANGED")
                : "MainActivity must listen to BatteryManager power/battery broadcasts";
            assert mSrc.contains("BypassCharging.Spec.TITLE") && mSrc.contains("BypassCharging.Spec.HONEST_NOTE")
                : "MainActivity must wire honest Bypass Charging UI";

            // 19. v1.9.4 Tagline 'created by Tiiezhu' + About 'Perangkat Kamu' real device info card
            assert LingXuanBackgroundView.Spec.BRAND_TAGLINE.equals("created by Tiiezhu")
                : "BRAND_TAGLINE must be exact 'created by Tiiezhu', got: " + LingXuanBackgroundView.Spec.BRAND_TAGLINE;
            int sbStart = mSrc.indexOf("private void buildSidebar(");
            int sbEnd = mSrc.indexOf("private void switchPanel(", sbStart);
            assert sbStart > 0 && sbEnd > sbStart : "buildSidebar bounds missing";
            String sbBody = mSrc.substring(sbStart, sbEnd);
            assert sbBody.contains("LingXuanBackgroundView.Spec.BRAND_TAGLINE") || sbBody.contains("\"created by Tiiezhu\"")
                : "Sidebar must display 'created by Tiiezhu' tagline";

            int abStart = mSrc.indexOf("private void buildAboutPanel(");
            int abEnd = mSrc.indexOf("private void refreshBypassChargingUi(", abStart);
            assert abStart > 0 && abEnd > abStart : "buildAboutPanel bounds missing";
            String abBody = mSrc.substring(abStart, abEnd);
            assert abBody.contains("LingXuanBackgroundView.Spec.BRAND_TAGLINE") || abBody.contains("\"created by Tiiezhu\"")
                : "About panel must display 'created by Tiiezhu' tagline";
            assert abBody.contains("\"Perangkat Kamu\"")
                && abBody.contains("\"Model\"") && abBody.contains("\"Android\"")
                && abBody.contains("\"Chipset\"") && abBody.contains("\"RAM\"")
                && abBody.contains("\"Layar\"") && abBody.contains("\"Baterai\"")
                && abBody.contains("\"Penyimpanan\"")
                : "About panel must contain 'Perangkat Kamu' card with all 7 labeled rows";
            assert abBody.contains("Build.MANUFACTURER") && abBody.contains("Build.MODEL")
                && abBody.contains("Build.VERSION.RELEASE") && abBody.contains("Build.VERSION.SDK_INT")
                && abBody.contains("Build.HARDWARE") && abBody.contains("SysStats.readRam")
                && abBody.contains("DisplayMetrics") && abBody.contains("SysStats.readRefreshRate")
                && abBody.contains("SysStats.readBattery") && abBody.contains("SysStats.readInternalStorage")
                : "About 'Perangkat Kamu' card must read real values from Android APIs";
            assert mSrc.contains("if (idx == PANEL_ABOUT) refreshAboutDeviceInfo()")
                : "Dynamic device info (RAM/battery/storage/display) must refresh when About panel opens";

            // Pure-Java device info formatter checks (real values + honest '-' fallbacks)
            assert SysStats.formatModel("Acme", "X6858").equals("Acme X6858");
            assert SysStats.formatModel("Acme", "Acme X6858").equals("Acme X6858");
            assert SysStats.formatModel("", null).equals("-");
            assert SysStats.formatAndroid("15", 35).equals("Android 15 (API 35)");
            assert SysStats.formatAndroid("", 0).equals("-");
            assert SysStats.formatTextOrDash("mt6878").equals("mt6878");
            assert SysStats.formatTextOrDash("unknown").equals("-");
            assert SysStats.formatTextOrDash("  ").equals("-");
            assert SysStats.formatTotalFreeMb(8192, 3584).equals("8.0 GB total · 3.5 GB bebas");
            assert SysStats.formatTotalFreeMb(0, 0).equals("-");
            assert SysStats.formatDisplay(1600, 720, 120.0f).equals("1600 x 720 px · 120 Hz");
            assert SysStats.formatDisplay(1600, 720, 0f).equals("1600 x 720 px");
            assert SysStats.formatDisplay(0, 0, 0f).equals("-");
            assert SysStats.formatBattery(84, 34.5f).equals("84% · 34.5 °C");
            assert SysStats.formatBattery(84, -1f).equals("84%");
            assert SysStats.formatBattery(-1, -1f).equals("-");

            // 20. v1.9.5 Opening Splash (LingXuanSplashView): exists, duration <= 3s, tap-to-skip, Reduced Motion instant skip, reuse, no new libs
            assert LingXuanSplashView.Spec.TOTAL_DURATION_MS == 2500L
                : "Splash duration must be ~2.5s (2500ms), got " + LingXuanSplashView.Spec.TOTAL_DURATION_MS;
            assert LingXuanSplashView.Spec.TOTAL_DURATION_MS <= 3000L
                && LingXuanSplashView.Spec.isWithinMaxDuration(LingXuanSplashView.Spec.TOTAL_DURATION_MS)
                && !LingXuanSplashView.Spec.isWithinMaxDuration(3001L)
                : "Splash total duration must be <= 3000ms";
            assert LingXuanSplashView.Spec.MAX_PARTICLES > 0
                && LingXuanSplashView.Spec.MAX_PARTICLES <= LingXuanSplashView.Spec.MAX_PARTICLES_LIMIT
                && LingXuanSplashView.Spec.MAX_PARTICLES_LIMIT == 40
                : "Splash gold dust particles must be capped <= 40";
            assert LingXuanSplashView.Spec.TITLE_LATIN.equals("LingXuan")
                && LingXuanSplashView.Spec.TITLE_HANZI.equals("凌玄")
                && LingXuanSplashView.Spec.TAGLINE.equals("created by Tiiezhu")
                : "Splash must display LingXuan, 凌玄, and created by Tiiezhu";
            assert LingXuanSplashView.Spec.shouldShowSplash(false)
                : "Splash must show when Reduced Motion is OFF";
            assert !LingXuanSplashView.Spec.shouldShowSplash(true)
                : "Splash must skip immediately when Reduced Motion is ON";
            assert LingXuanSplashView.Spec.phaseProgress(0L, 500L, 1200L) == 0f;
            assert Math.abs(LingXuanSplashView.Spec.phaseProgress(850L, 500L, 1200L) - 0.5f) < 0.001f;
            assert LingXuanSplashView.Spec.phaseProgress(1200L, 500L, 1200L) == 1f;
            assert LingXuanSplashView.Spec.phaseProgress(2500L, 2000L, 2500L) == 1f;

            Path splashPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/LingXuanSplashView.java");
            assert Files.isRegularFile(splashPath) : "LingXuanSplashView.java must exist";
            String spSrc = new String(Files.readAllBytes(splashPath), StandardCharsets.UTF_8);
            assert spSrc.contains("new LingXuanBackgroundView") && spSrc.contains("new LingXuanRingView")
                && spSrc.contains("setSplashProgress(")
                : "Splash must reuse LingXuanBackgroundView and LingXuanRingView";
            assert spSrc.contains("PathInterpolator") && spSrc.contains("ThemeSpec.EASE_X1")
                : "Splash must reuse shared cubic-bezier easing from ThemeSpec";
            assert !spSrc.contains("ValueAnimator.INFINITE")
                : "Splash must NOT use infinite animation loop";
            assert spSrc.contains("setOnClickListener") && spSrc.contains("skip()")
                : "Splash must support tap-to-skip";
            assert spSrc.contains("checkReducedMotion") && spSrc.contains("Spec.shouldShowSplash")
                : "Splash must respect Reduced Motion and skip immediately";

            int buildUiIdx = mSrc.indexOf("buildUi();");
            int splashAddIdx = mSrc.indexOf("new LingXuanSplashView(");
            assert buildUiIdx > 0 && splashAddIdx > buildUiIdx
                : "MainActivity must attach LingXuanSplashView after dashboard buildUi (non-blocking)";
            assert mSrc.contains("LingXuanSplashView.Spec.shouldShowSplash(isMotionDisabled())")
                && mSrc.contains("splashView.start()") && mSrc.contains("splashView.skip()")
                : "MainActivity must gate splash on Reduced Motion, start it, and cancel/skip on lifecycle pause/destroy";

            // Libraries in libs/: only 4 Shizuku 13.1.5 AARs (TensorFlow Lite removed in v2.16)
            Set<String> allowedLibs = new HashSet<String>(Arrays.asList(
                "shizuku-api-13.1.5.aar",
                "shizuku-aidl-13.1.5.aar",
                "shizuku-shared-13.1.5.aar",
                "shizuku-provider-13.1.5.aar"
            ));
            Set<String> actualLibs = new HashSet<String>();
            try (DirectoryStream<Path> lds = Files.newDirectoryStream(Paths.get("libs"))) {
                for (Path lf : lds) {
                    actualLibs.add(lf.getFileName().toString());
                }
            }
            assert actualLibs.equals(allowedLibs)
                : "Unexpected libraries in libs/; expected " + allowedLibs + ", got " + actualLibs;

            // 21. v2.16.0 Mode View menggantikan deteksi layar: file/model/AAR deteksi terhapus,
            // filter visual 4 preset + intensitas, tanpa MediaProjection, Flash tetap clamp 60
            assert mfSrc.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION")
                && mfSrc.contains("mediaProjection")
                : "Manifest must keep FOREGROUND_SERVICE_MEDIA_PROJECTION for Sound Radar/recording";
            assert !mfSrc.contains("ACCESS_NOTIFICATION_POLICY")
                : "Manifest must NOT declare ACCESS_NOTIFICATION_POLICY (DND removed in v2.16)";
            assert !Files.exists(Paths.get("app/src/main/java/com/tiiezhu/gamebooster/ScreenPersonDetector.java"))
                && !Files.exists(Paths.get("app/src/main/java/com/tiiezhu/gamebooster/DetectionOverlayView.java"))
                && !Files.exists(Paths.get("app/src/main/assets/efficientdet_lite0.tflite"))
                : "Detection sources and TFLite model must be deleted in v2.16";
            try (ZipFile apkZip = new ZipFile(apkPath.toFile())) {
                assert apkZip.getEntry("assets/efficientdet_lite0.tflite") == null
                    && apkZip.getEntry("lib/arm64-v8a/libtensorflowlite_jni.so") == null
                    && apkZip.getEntry("lib/arm64-v8a/libtensorflowlite_gpu_jni.so") == null
                    : "APK must NOT bundle TFLite model or native libs in v2.16";
            }
            assert ViewModeOverlayView.Spec.TITLE.equals("Mode View");
            assert ViewModeOverlayView.Spec.PRESET_IDS.length == 4
                && ViewModeOverlayView.Spec.PRESET_LABELS.length == 4
                && ViewModeOverlayView.Spec.presetLabel("jelas").equals("Jelas")
                && ViewModeOverlayView.Spec.presetLabel("terang").equals("Terang")
                && ViewModeOverlayView.Spec.presetLabel("vivid").equals("Vivid")
                && ViewModeOverlayView.Spec.presetLabel("malam").equals("Malam")
                && ViewModeOverlayView.Spec.presetLabel("tidak-ada").equals("Jelas")
                : "Mode View must have 4 presets Jelas/Terang/Vivid/Malam with safe fallback";
            assert ViewModeOverlayView.Spec.DEFAULT_INTENSITY == 40
                && ViewModeOverlayView.Spec.clampIntensity(-5) == 0
                && ViewModeOverlayView.Spec.clampIntensity(150) == 100
                : "Mode View intensity must clamp 0-100 with default 40";
            int[] vmOff = ViewModeOverlayView.Spec.computeOverlayColors("vivid", 0);
            assert vmOff[0] == 0 && vmOff[1] == 0 && vmOff[2] == 0
                : "Mode View intensity 0 must be fully transparent";
            for (String preset : ViewModeOverlayView.Spec.PRESET_IDS) {
                int[] cols = ViewModeOverlayView.Spec.computeOverlayColors(preset, 100);
                for (int c : cols) {
                    int alpha = (c >>> 24) & 0xFF;
                    assert alpha > 0 && alpha <= 0x64
                        : "Mode View overlay alpha must stay translucent for " + preset + ", got " + alpha;
                }
            }
            assert ViewModeOverlayView.Spec.HONEST_NOTE.contains("filter visual")
                && ViewModeOverlayView.Spec.HONEST_NOTE.contains("bukan pendeteksi lawan")
                && ViewModeOverlayView.Spec.HONEST_NOTE.contains("menembus tembok")
                : "Mode View honest note must deny enemy detection / through-wall";
            assert ViewModeOverlayView.Spec.formatStatus(true, "malam", 40).contains("Malam")
                && ViewModeOverlayView.Spec.formatStatus(false, "jelas", 40).contains("Nonaktif");

            // ZERO input injection / AccessibilityService gesture code across ALL Java sources
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(javaDir, "*.java")) {
                for (Path jf : ds) {
                    String jsrc = new String(Files.readAllBytes(jf), StandardCharsets.UTF_8);
                    String noComments = stripComments(jsrc);
                    assert !noComments.contains("AccessibilityService")
                        && !noComments.contains("dispatchGesture")
                        && !noComments.contains("GestureDescription")
                        && !noComments.contains("injectInputEvent")
                        && !noComments.contains("MotionEvent.obtain")
                        : "Forbidden touch/input injection or AccessibilityService gesture in " + jf.getFileName();
                }
            }

            // 22. Sound Radar Langkah Kaki (PIN dihapus total di v2.17: kartu selalu tampil, tanpa gerbang PIN)
            Path srEngPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/SoundRadarEngine.java");
            Path srViewPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/SoundRadarView.java");
            assert Files.isRegularFile(srEngPath) && Files.isRegularFile(srViewPath)
                : "SoundRadarEngine.java and SoundRadarView.java must exist";
            assert !Files.exists(Paths.get("app/src/main/java/com/tiiezhu/gamebooster/FeatureLock.java"))
                : "FeatureLock.java must be deleted in v2.17 (PIN removed)";
            String srEngSrc = new String(Files.readAllBytes(srEngPath), StandardCharsets.UTF_8);
            String srViewSrc = new String(Files.readAllBytes(srViewPath), StandardCharsets.UTF_8);

            // (A) Sound Radar: AudioPlaybackCapture (no MIC), stereo, honest note, pure-Java stereo onset + direction tests
            assert srEngSrc.contains("AudioPlaybackCaptureConfiguration")
                && srEngSrc.contains("CHANNEL_IN_STEREO")
                && srEngSrc.contains("USAGE_GAME")
                && !srEngSrc.contains("AudioSource.MIC")
                : "SoundRadarEngine must use AudioPlaybackCaptureConfiguration stereo (no microphone)";
            assert !srEngSrc.contains("ValueAnimator.INFINITE") && !srViewSrc.contains("ValueAnimator.INFINITE")
                : "Sound Radar must NOT use ValueAnimator.INFINITE";
            assert SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE.contains("Prototipe")
                && SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE.contains("langkah kakimu sendiri")
                && SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE.contains("tembakan/kendaraan bisa salah baca")
                && SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE.contains("delay ~0,1-0,2 detik")
                && SoundRadarEngine.Spec.HONEST_PROTOTYPE_NOTE.contains("hening")
                : "Sound Radar honest disclaimer must match exact required text";
            assert Math.abs(SoundRadarEngine.Spec.clampSensitivity(0.05f) - 0.20f) < 0.001f;
            assert Math.abs(SoundRadarEngine.Spec.clampSensitivity(2.00f) - 1.00f) < 0.001f;
            assert Math.abs(SoundRadarEngine.Spec.DEFAULT_SENSITIVITY - 0.60f) < 0.001f;

            // Stereo analyzer pure-Java tests: silence -> NONE, left burst -> LEFT, right burst -> RIGHT, balanced -> CENTER
            int srRate = 44100;
            int chunkFrames = SoundRadarEngine.Spec.CHUNK_FRAMES;
            SoundRadarEngine.Analyzer an = new SoundRadarEngine.Analyzer(srRate);
            short[] silent = new short[chunkFrames * 2];
            SoundRadarEngine.Snapshot snapSilent = an.analyzeStereo(silent, silent.length, 0.60f);
            assert snapSilent.direction == SoundRadarEngine.DIR_NONE && snapSilent.intensity == 0f
                : "Silence must report DIR_NONE and 0 intensity";

            short[] leftBurst = synthStereoFootstep(chunkFrames, srRate, 520.0, 20000.0, 2000.0);
            SoundRadarEngine.Snapshot snapLeft = an.analyzeStereo(leftBurst, leftBurst.length, 0.60f);
            assert snapLeft.onset && snapLeft.direction == SoundRadarEngine.DIR_LEFT
                && snapLeft.leftBar > snapLeft.rightBar && snapLeft.intensity > 0.15f
                : "Left-heavy footstep burst must detect onset DIR_LEFT (got dir=" + snapLeft.direction + ", L=" + snapLeft.leftBar + ", R=" + snapLeft.rightBar + ")";

            an.reset();
            short[] rightBurst = synthStereoFootstep(chunkFrames, srRate, 520.0, 2000.0, 20000.0);
            SoundRadarEngine.Snapshot snapRight = an.analyzeStereo(rightBurst, rightBurst.length, 0.60f);
            assert snapRight.onset && snapRight.direction == SoundRadarEngine.DIR_RIGHT
                && snapRight.rightBar > snapRight.leftBar && snapRight.intensity > 0.15f
                : "Right-heavy footstep burst must detect onset DIR_RIGHT (got dir=" + snapRight.direction + ")";

            an.reset();
            short[] centerBurst = synthStereoFootstep(chunkFrames, srRate, 520.0, 16000.0, 16000.0);
            SoundRadarEngine.Snapshot snapCenter = an.analyzeStereo(centerBurst, centerBurst.length, 0.60f);
            assert snapCenter.onset && snapCenter.direction == SoundRadarEngine.DIR_CENTER
                && snapCenter.centerBar > 0.15f
                : "Balanced stereo burst must detect onset DIR_CENTER (got dir=" + snapCenter.direction + ")";

            // (B) v2.17: PIN dihapus total — nol gerbang PIN di jalur Sound Radar mana pun
            assert !mSrc.contains("FeatureLock") && !ovSrc.contains("FeatureLock")
                && !mSrc.contains("Fitur Terkunci") && !ovSrc.contains("Fitur Terkunci")
                && !mSrc.contains("Kunci Sekarang") && !ovSrc.contains("Kunci Sekarang")
                && !mSrc.contains("showPinGateDialog") && !mSrc.contains("lockedGateCard")
                && !mSrc.contains("unlockedFeaturesBox")
                : "v2.17 must have zero PIN gate remnants in MainActivity/OverlayService";
            assert mSrc.contains("cardHero(parent, \"7c. \" + SoundRadarEngine.Spec.TITLE)")
                && mSrc.contains("card(parent, ViewModeOverlayView.Spec.TITLE)")
                && mSrc.contains("fl_pin_sha256") && mSrc.contains("fl_pin_salt")
                && mSrc.contains("OverlayService.hasActiveMediaProjection")
                : "Tools must show Sound Radar 7c directly (no hidden menu) and clean up legacy PIN prefs";

            assert !ovSrc.contains("startAiDetection") && !ovSrc.contains("ACTION_AI_DETECT")
                : "OverlayService must not contain removed detection start paths";
            int srStartIdx = ovSrc.indexOf("private void startSoundRadar(");
            assert srStartIdx > 0;
            String srStartHead = ovSrc.substring(srStartIdx, srStartIdx + 900);
            assert !srStartHead.contains("FeatureLock")
                && srStartHead.contains("AppGuard.isLockedFeatureBlocked()")
                : "OverlayService startSoundRadar must keep AppGuard gate only (no PIN)";
            assert ovSrc.contains("ACTION_SOUND_RADAR_ON") && ovSrc.contains("ACTION_SOUND_RADAR_OFF")
                && ovSrc.contains("ensureMediaProjection(") && ovSrc.contains("releaseMediaProjectionIfUnused()")
                : "OverlayService must share MediaProjection and stop radar on close";

            // exported=false for feature service + no deep links + allowBackup=false
            assert mfSrc.contains("android:name=\".OverlayService\"")
                && mfSrc.contains("android:exported=\"false\"")
                && mfSrc.contains("android:allowBackup=\"false\"")
                && !mfSrc.contains("<data ")
                && !mfSrc.contains("android.intent.action.VIEW")
                : "Manifest must keep OverlayService exported=false, allowBackup=false, and zero deep links";

            // v2.17: Sound Radar overlay tanpa FLAG_SECURE (PIN dihapus; screenshot/rekaman pengguna memuat radar)
            int radarFlags = OverlayService.PanelSpec.computeRadarOverlayFlags(8, 16, 256, 512);
            assert (radarFlags & 8192) == 0 : "computeRadarOverlayFlags must NOT include FLAG_SECURE (0x2000)";
            assert !ovSrc.contains("showDetectionOverlay")
                : "Detection overlay must be removed in v2.16";
            int showRadIdx = ovSrc.indexOf("private void showSoundRadarOverlay(");
            assert showRadIdx > 0;
            String showRadBody = ovSrc.substring(showRadIdx, ovSrc.indexOf("private void hideSoundRadarOverlay(", showRadIdx));
            assert !showRadBody.contains("FLAG_SECURE")
                : "Sound Radar overlay must NOT set FLAG_SECURE in v2.17";

            // Re-verify PUBG Flash still clamps to 60 in v2.1.0
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60";

            // 23. v2.2.0 Mode iPad View: 3 mode rasio, simpan+pulihkan resolusi, Shizuku wajib, tanpa tulis file game, Flash tetap clamp 60
            assert IpadView.Spec.TITLE.equals("Mode iPad View");
            assert IpadView.Spec.HONEST_WARNING.equals(
                "Layar HP ikut berubah selama mode aktif (termasuk UI di luar game); "
                + "gambar terlihat gepeng kecuali Letterbox; coba di akun percobaan dulu.")
                : "Mode iPad View honest warning must match exact required text";
            assert IpadView.Spec.MODES.length == 3 : "Expected exact 3 iPad View ratio modes, got " + IpadView.Spec.MODES.length;
            IpadView.Spec.Mode m43 = IpadView.Spec.modeById(IpadView.Spec.MODE_4_3);
            IpadView.Spec.Mode m1610 = IpadView.Spec.modeById(IpadView.Spec.MODE_16_10);
            IpadView.Spec.Mode mLb = IpadView.Spec.modeById(IpadView.Spec.MODE_LETTERBOX);
            assert m43.available && m43.ratioLong == 4 && m43.ratioShort == 3 : "4:3 mode must be available";
            assert m1610.available && m1610.ratioLong == 16 && m1610.ratioShort == 10 : "16:10 mode must be available";
            assert !mLb.available && mLb.unavailableReason.contains("wm overscan")
                && mLb.unavailableReason.contains("Android 11")
                : "Letterbox must honestly report unavailability and wm overscan Android 11 removal";

            // Parse wm size / wm density + compute targets (720x1600@320 & FHD+ 1080x2400@440)
            IpadView.Spec.DisplayState st720 = IpadView.Spec.parseWmOutputs(
                "Physical size: 720x1600\n", "Physical density: 320\n");
            assert st720.hasPhysicalSize() && st720.physW == 720 && st720.physH == 1600
                && st720.overrideW == 0 && st720.physDensity == 320 && st720.overrideDensity == 0;
            IpadView.Spec.TargetSpec t720_43 = IpadView.Spec.computeTarget(st720, m43);
            assert t720_43 != null && t720_43.width == 1200 && t720_43.height == 1600
                && t720_43.sizeCmd.equals("wm size 1200x1600")
                && t720_43.densityCmd.equals("wm density 413")
                : "720x1600 4:3 target mismatch: " + (t720_43 != null ? t720_43.sizeCmd + " / " + t720_43.densityCmd : "null");
            IpadView.Spec.TargetSpec t720_1610 = IpadView.Spec.computeTarget(st720, m1610);
            assert t720_1610 != null && t720_1610.width == 1000 && t720_1610.height == 1600
                && t720_1610.sizeCmd.equals("wm size 1000x1600")
                && t720_1610.densityCmd.equals("wm density 377")
                : "720x1600 16:10 target mismatch";
            assert IpadView.Spec.computeTarget(st720, mLb) == null
                : "Unavailable Letterbox mode must NOT produce a fake target";

            IpadView.Spec.DisplayState st1080 = IpadView.Spec.parseWmOutputs(
                "Physical size: 1080x2400\nOverride size: 1000x2200\n",
                "Physical density: 440\nOverride density: 400\n");
            assert st1080.overrideW == 1000 && st1080.overrideH == 2200 && st1080.overrideDensity == 400;
            IpadView.Spec.TargetSpec t1080_43 = IpadView.Spec.computeTarget(st1080, m43);
            assert t1080_43 != null && t1080_43.sizeCmd.equals("wm size 1800x2400")
                && t1080_43.densityCmd.equals("wm density 568");
            IpadView.Spec.TargetSpec t1080_1610 = IpadView.Spec.computeTarget(st1080, m1610);
            assert t1080_1610 != null && t1080_1610.sizeCmd.equals("wm size 1500x2400")
                && t1080_1610.densityCmd.equals("wm density 519");

            // Save + restore command builders (stock -> reset; pre-existing override -> exact restore)
            assert IpadView.Spec.buildRestoreSizeCmd(0, 0).equals("wm size reset");
            assert IpadView.Spec.buildRestoreDensityCmd(0).equals("wm density reset");
            assert IpadView.Spec.buildRestoreSizeCmd(1000, 2200).equals("wm size 1000x2200");
            assert IpadView.Spec.buildRestoreDensityCmd(400).equals("wm density 400");

            // Foreground/pid watcher parser & auto-restore logic
            assert IpadView.Spec.buildForegroundCheckCmd("com.tencent.ig") != null;
            assert IpadView.Spec.buildForegroundCheckCmd("bad;rm -rf /") == null;
            IpadView.Spec.WatchStatus wsInGame = IpadView.Spec.parseForegroundCheck(
                "  topResumedActivity=ActivityRecord{1 u0 com.tencent.ig/com.epicgames.ue4.GameActivity t9}\n---PID---\n12345\n",
                "com.tencent.ig");
            assert wsInGame.hasResumedInfo && wsInGame.resumedHasGame && wsInGame.pidAlive;
            assert !IpadView.Spec.shouldAutoRestore(true, wsInGame, 0);
            IpadView.Spec.WatchStatus wsLeftCached = IpadView.Spec.parseForegroundCheck(
                "  topResumedActivity=ActivityRecord{2 u0 com.transsion.XOSLauncher/.Launcher t1}\n---PID---\n12345\n",
                "com.tencent.ig");
            assert !IpadView.Spec.shouldAutoRestore(true, wsLeftCached, 1) : "1 miss should wait for confirmation";
            assert IpadView.Spec.shouldAutoRestore(true, wsLeftCached, 2) : "2 misses away from game must auto-restore";
            IpadView.Spec.WatchStatus wsDead = IpadView.Spec.parseForegroundCheck(
                "  topResumedActivity=ActivityRecord{2 u0 com.transsion.XOSLauncher/.Launcher t1}\n---PID---\n\n",
                "com.tencent.ig");
            assert IpadView.Spec.shouldAutoRestore(true, wsDead, 1) : "Dead game process must auto-restore immediately";

            // Source checks: Shizuku wajib, save BEFORE modify, zero game file writes, auto-restore hooks wired
            Path ipadPath = Paths.get("app/src/main/java/com/tiiezhu/gamebooster/IpadView.java");
            assert Files.isRegularFile(ipadPath) : "IpadView.java must exist";
            String ipadSrc = new String(Files.readAllBytes(ipadPath), StandardCharsets.UTF_8);
            assert ipadSrc.contains("ShizukuHelper.isGranted()") && ipadSrc.contains("ShizukuHelper.exec(")
                : "IpadView must enforce ShizukuHelper.isGranted() and reuse ShizukuHelper.exec";
            assert !ipadSrc.contains("FileOutputStream") && !ipadSrc.contains("FileWriter")
                && !ipadSrc.contains("RandomAccessFile") && !ipadSrc.contains("Files.write")
                && !ipadSrc.contains("UserCustom.ini")
                : "IpadView must NEVER write game files or touch UserCustom.ini";
            int saveIdx = ipadSrc.indexOf("putBoolean(Spec.PREF_SAVED, true)");
            int applySizeIdx = ipadSrc.indexOf("ShizukuHelper.exec(target.sizeCmd");
            assert saveIdx > 0 && applySizeIdx > saveIdx
                : "IpadView.applySync must save original wm size/density BEFORE modifying display";

            assert mSrc.contains("IpadView.Spec.TITLE") && mSrc.contains("IpadView.Spec.HONEST_WARNING")
                && mSrc.contains("IpadView.Spec.BTN_RESTORE") && mSrc.contains("IpadView.Spec.BTN_GOTO_SHIZUKU")
                && mSrc.contains("openShizukuPanelWithGuide()") && mSrc.contains("playAndBoostGame(g)")
                && mSrc.contains("IpadView.restoreSync(MainActivity.this, \"App ditutup\"")
                : "MainActivity must wire Mode iPad View card, Shizuku redirect, Main+Boost reuse, and auto-restore on close";
            assert ovSrc.contains("IpadView.restoreSync(ctx, \"Stop Booster\"")
                && ovSrc.contains("ACTION_IPAD_WATCH_START")
                && ovSrc.contains("restoreIpadSyncBounded(\"Aplikasi ditutup\")")
                && ovSrc.contains("IpadView.Spec.shouldAutoRestore(")
                : "OverlayService must auto-restore iPad View on Stop Booster, app close, and game exit";
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.2.0";

            // 24. v2.3.0+ Batch Panel + Poles: Mode View/Radar di panel (tanpa PIN sejak v2.17), Tangkap Layar jujur, Sparkline FPS, Jam HH:mm, Adaptive Icon, tanpa string tampil 'Game Booster', Flash tetap clamp 60
            assert OverlayService.PanelSpec.BTN_VIEW_MODE.equals("Mode View");
            assert OverlayService.PanelSpec.BTN_SOUND_RADAR.equals("Sound Radar");
            assert OverlayService.PanelSpec.BTN_SCREENSHOT.equals("Tangkap Layar");
            assert OverlayService.PanelSpec.SCREENSHOT_SUBDIR.equals("GameBooster/Screenshots");

            // Panel Mode View & Sound Radar buttons wired (keduanya tanpa PIN sejak v2.17)
            assert ovSrc.contains("PanelSpec.BTN_VIEW_MODE") && ovSrc.contains("PanelSpec.BTN_SOUND_RADAR")
                && ovSrc.contains("onPanelToggleViewMode()") && ovSrc.contains("onPanelToggleSoundRadar()")
                : "Side panel must wire Mode View and Sound Radar quick toggle buttons";
            int panVmIdx = ovSrc.indexOf("private void onPanelToggleViewMode()");
            int panRdIdx = ovSrc.indexOf("private void onPanelToggleSoundRadar()");
            assert panVmIdx > 0 && panRdIdx > panVmIdx;
            String panVmBody = ovSrc.substring(panVmIdx, panRdIdx);
            String panRdBody = ovSrc.substring(panRdIdx, ovSrc.indexOf("private DisplayMetrics readRealDisplayMetrics()", panRdIdx));
            assert !panVmBody.contains("FeatureLock")
                && panVmBody.contains("showViewModeOverlay()")
                : "Panel Mode View toggle must work without PIN";
            assert !panRdBody.contains("FeatureLock")
                && panRdBody.contains("AppGuard.isLockedFeatureBlocked()")
                && panRdBody.contains("openMainForPanelFeature(PANEL_REQ_RADAR")
                : "Panel Sound Radar toggle must start directly (AppGuard gate only, permission via MainActivity)";
            int mainPendingIdx = mSrc.indexOf("private void handlePendingPanelFeatureRequest()");
            assert mainPendingIdx > 0 : "MainActivity must handle pending panel feature requests";
            int mainPendingEnd = mSrc.indexOf("protected void onPause()", mainPendingIdx);
            String mainPendingBody = mSrc.substring(mainPendingIdx, mainPendingEnd > mainPendingIdx ? mainPendingEnd : mainPendingIdx + 900);
            assert !mainPendingBody.contains("FeatureLock")
                && !mainPendingBody.contains("showPinGateDialog")
                && mainPendingBody.contains("toggleSoundRadar()")
                && !mainPendingBody.contains("PROJ_TARGET_AI")
                : "MainActivity panel trigger handler must start Radar directly (no PIN dialog)";

            // Tangkap Layar: honest refusal without MediaProjection + verified PNG save helper
            String noMpMsg = OverlayService.PanelSpec.checkScreenshotPrecondition(false);
            assert noMpMsg != null && noMpMsg.contains("Sound Radar") && noMpMsg.contains("Rekam")
                : "Screenshot without MediaProjection must honestly reference Sound Radar / Rekam, got: " + noMpMsg;
            assert OverlayService.PanelSpec.checkScreenshotPrecondition(true) == null
                : "Screenshot precondition must pass when MediaProjection is active";
            String shotName = OverlayService.PanelSpec.buildScreenshotFileName(1700000000000L);
            assert shotName.startsWith("lingxuan_") && shotName.endsWith(".png") : "Invalid screenshot filename: " + shotName;
            Path tmpShotDir = Files.createTempDirectory("lingxuan_shot_check");
            try {
                byte[] dummyPng = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0 };
                String savedPath = OverlayService.PanelSpec.writePngToDirectory(tmpShotDir.toFile(), shotName, dummyPng);
                Path savedFile = Paths.get(savedPath);
                assert Files.isRegularFile(savedFile) && Arrays.equals(Files.readAllBytes(savedFile), dummyPng)
                    : "writePngToDirectory must persist PNG bytes accurately";
                Files.deleteIfExists(savedFile);
            } finally {
                Files.deleteIfExists(tmpShotDir);
            }
            assert ovSrc.contains("PanelSpec.BTN_SCREENSHOT") && ovSrc.contains("runPanelScreenshot()")
                && ovSrc.contains("captureSingleFramePng(") && ovSrc.contains("saveScreenshotPng(")
                && ovSrc.contains("MediaStore.Downloads.EXTERNAL_CONTENT_URI")
                : "OverlayService must wire Tangkap Layar via MediaProjection + Download/GameBooster/Screenshots fallback";

            // Sparkline FPS mini in panel (reusing SparklineView with 0-120 scale)
            SparklineView.History fpsHist = new SparklineView.History(OverlayService.PanelSpec.FPS_SPARKLINE_MAX);
            assert fpsHist.maxValue() == 120;
            fpsHist.push(60);
            fpsHist.push(120);
            fpsHist.push(180);
            assert fpsHist.size() == 3 && fpsHist.get(0) == 60 && fpsHist.get(1) == 120 && fpsHist.get(2) == 120
                : "FPS Sparkline history must scale to 120 and clamp >120";
            assert ovSrc.contains("new SparklineView(this, PanelSpec.FPS_SPARKLINE_MAX)")
                && ovSrc.contains("panelFpsSparkline.addSample(")
                : "Side panel must embed and update live FPS SparklineView";

            // Clock HH:mm in panel updating every minute
            String clkSample = OverlayService.PanelSpec.formatClock(1700000000000L);
            assert clkSample.matches("^\\d{2}:\\d{2}$") : "Panel clock must format HH:mm, got: " + clkSample;
            long waitMin = OverlayService.PanelSpec.msUntilNextMinute(1700000015000L);
            assert waitMin >= 1000L && waitMin <= 60_000L : "msUntilNextMinute out of range: " + waitMin;
            assert ovSrc.contains("panelClockView") && ovSrc.contains("clockTask")
                && ovSrc.contains("PanelSpec.formatClock(") && ovSrc.contains("PanelSpec.msUntilNextMinute(")
                : "Side panel must show HH:mm clock updated every minute";

            // Adaptive icon resources + packaged inside APK
            Path adIconXml = Paths.get("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml");
            Path adRoundXml = Paths.get("app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml");
            Path colorsXml = Paths.get("app/src/main/res/values/colors.xml");
            Path fgXml = Paths.get("app/src/main/res/drawable/ic_launcher_foreground.xml");
            Path fgArt = Paths.get("app/src/main/res/drawable-nodpi/ic_launcher_foreground_art.png");
            assert Files.isRegularFile(adIconXml) && Files.isRegularFile(adRoundXml)
                && Files.isRegularFile(colorsXml) && Files.isRegularFile(fgXml) && Files.isRegularFile(fgArt)
                : "All adaptive icon resource files must exist";
            String adIconSrc = new String(Files.readAllBytes(adIconXml), StandardCharsets.UTF_8);
            String adRoundSrc = new String(Files.readAllBytes(adRoundXml), StandardCharsets.UTF_8);
            String colorsSrc = new String(Files.readAllBytes(colorsXml), StandardCharsets.UTF_8);
            assert adIconSrc.contains("<adaptive-icon") && adIconSrc.contains("@color/ic_launcher_background")
                && adIconSrc.contains("@drawable/ic_launcher_foreground")
                : "ic_launcher.xml must define adaptive-icon with obsidian background and LingXuan foreground";
            assert adRoundSrc.contains("<adaptive-icon") && adRoundSrc.contains("@color/ic_launcher_background")
                && adRoundSrc.contains("@drawable/ic_launcher_foreground")
                : "ic_launcher_round.xml must define adaptive-icon with obsidian background and LingXuan foreground";
            assert colorsSrc.toUpperCase(java.util.Locale.US).contains("#111111")
                : "ic_launcher_background must be LingXuan obsidian #111111";
            BufferedImage fgBi = ImageIO.read(fgArt.toFile());
            assert fgBi != null && fgBi.getColorModel().hasAlpha() : "Adaptive foreground PNG must have alpha";
            assertTransparentBorder(fgBi, fgArt.toString());
            try (ZipFile zf = new ZipFile(apkPath.toFile())) {
                assert zf.getEntry("res/mipmap-anydpi-v26/ic_launcher.xml") != null
                    : "APK missing packaged res/mipmap-anydpi-v26/ic_launcher.xml";
                assert zf.getEntry("res/mipmap-anydpi-v26/ic_launcher_round.xml") != null
                    : "APK missing packaged res/mipmap-anydpi-v26/ic_launcher_round.xml";
                assert zf.getEntry("res/drawable/ic_launcher_foreground.xml") != null
                    : "APK missing packaged res/drawable/ic_launcher_foreground.xml";
                ZipEntry fgArtZip = zf.getEntry("res/drawable-nodpi-v4/ic_launcher_foreground_art.png");
                if (fgArtZip == null) fgArtZip = zf.getEntry("res/drawable-nodpi/ic_launcher_foreground_art.png");
                assert fgArtZip != null : "APK missing packaged adaptive foreground PNG";
            }
            assert badging.contains("res/mipmap-anydpi-v26/ic_launcher.xml")
                : "aapt2 dump badging must reference packaged adaptive icon xml";

            // Zero user-facing 'Game Booster' string literals across all Java sources & AndroidManifest
            assert !mfSrc.toLowerCase(java.util.Locale.US).contains("game booster")
                : "AndroidManifest must not contain user-facing 'Game Booster'";
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(javaDir, "*.java")) {
                for (Path jf : ds) {
                    String jsrc = new String(Files.readAllBytes(jf), StandardCharsets.UTF_8);
                    String noComments = stripComments(jsrc);
                    Matcher sm = strLitPat.matcher(noComments);
                    while (sm.find()) {
                        String low = sm.group(1).toLowerCase(java.util.Locale.US);
                        assert !low.contains("game booster")
                            : "Legacy user-facing 'Game Booster' string found in " + jf.getFileName() + ": " + sm.group(1);
                    }
                }
            }

            // PUBG Mobile Flash still clamped to 60 FPS in v2.3.0
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.3.0";
            assert Games.clampFpsForGame(Games.LIST[1], 90) == 60 : "PUBG Flash 90 must clamp to 60 in v2.3.0";

            // 25. v2.4.0 Batch Otomatisasi: Hemat Baterai Otomatis, Jadwal Game Mode, Penghemat Data, Peringatan FPS Turun, App Tutup & Lindungi
            assert Automation.BatteryAuto.LOW_THRESHOLD_PCT == 20 && Automation.BatteryAuto.RECOVER_THRESHOLD_PCT == 25
                : "BatteryAuto thresholds must be 20% low / 25% recover";
            assert Automation.BatteryAuto.evaluate(true, true, false, 19, false) == Automation.BatteryAuto.ACTION_SWITCH_HEMAT
                : "BatteryAuto must switch to Hemat below 20% during Game Mode";
            assert Automation.BatteryAuto.evaluate(true, true, false, 20, false) == Automation.BatteryAuto.ACTION_NONE
                : "BatteryAuto must not trigger at exactly 20%";
            assert Automation.BatteryAuto.evaluate(true, true, true, 26, true) == Automation.BatteryAuto.ACTION_RESTORE_PREV
                : "BatteryAuto must restore previous profile above 25% while charging";
            assert Automation.BatteryAuto.evaluate(true, true, true, 26, false) == Automation.BatteryAuto.ACTION_NONE
                : "BatteryAuto must not restore while not charging";
            assert Automation.BatteryAuto.evaluate(false, true, false, 10, false) == Automation.BatteryAuto.ACTION_NONE
                : "BatteryAuto must do nothing when disabled";
            assert Automation.Schedule.formatTime(19 * 60).equals("19:00") && Automation.Schedule.formatTime(23 * 60 + 5).equals("23:05")
                : "Schedule.formatTime must render HH:mm";
            assert Automation.Schedule.isWithinSchedule(true, 19 * 60, 23 * 60, 0x7F, 1, 20 * 60)
                : "Schedule must be inside 19:00-23:00 on an enabled day";
            assert !Automation.Schedule.isWithinSchedule(true, 19 * 60, 23 * 60, 0x7F, 1, 18 * 60 + 59)
                : "Schedule must be outside before 19:00";
            assert Automation.Schedule.isWithinSchedule(true, 22 * 60, 2 * 60, 0x7F, 1, 23 * 60)
                : "Overnight schedule must be inside after start";
            assert Automation.Schedule.isWithinSchedule(true, 22 * 60, 2 * 60, 0x7F, 2, 60)
                : "Overnight schedule must be inside early morning of the next day";
            assert Automation.Schedule.evaluate(true, true, false, false) == Automation.Schedule.ACTION_AUTO_ENABLE
                : "Schedule must auto-enable Game Mode inside window";
            assert Automation.Schedule.evaluate(true, false, true, true) == Automation.Schedule.ACTION_AUTO_DISABLE
                : "Schedule must auto-disable Game Mode outside window";
            assert Automation.FpsDropMonitor.clampThreshold(50) == Automation.FpsDropMonitor.DEFAULT_THRESHOLD
                : "Unknown FPS threshold must clamp to default 45";
            Automation.FpsDropMonitor mon = new Automation.FpsDropMonitor();
            assert mon.onSample(20, true, 45, 1000L) == null;
            assert mon.onSample(20, true, 45, 2000L) == null;
            assert mon.onSample(20, true, 45, 3000L) == null;
            assert mon.onSample(20, true, 45, 4000L) == null;
            String dropAlert = mon.onSample(20, true, 45, 5000L);
            assert dropAlert != null && dropAlert.contains("di bawah 45")
                : "FpsDropMonitor must alert after 5s below threshold, got: " + dropAlert;
            assert mon.onSample(20, true, 45, 6000L) == null
                : "FpsDropMonitor must respect 30s cooldown";
            assert Automation.DataSaver.formatStatus(false, false, false, false).contains("Nonaktif")
                : "DataSaver status must say Nonaktif when disabled";
            assert Automation.DataSaver.formatStatus(true, true, true, true).contains("Aktif")
                : "DataSaver status must say Aktif when enabled";
            Set<String> always = new HashSet<String>(Arrays.asList("com.a", "com.b"));
            Set<String> prot = new HashSet<String>(Arrays.asList("com.b", "com.c"));
            assert Automation.AppPolicy.findConflicts(always, prot).size() == 1
                : "AppPolicy must detect the conflicting package";
            Set<String> eff = Automation.AppPolicy.resolveEffectiveAlwaysClose(always, prot);
            assert eff.size() == 1 && eff.contains("com.a")
                : "AppPolicy must drop protected package from effective always-close";
            assert !Automation.AppPolicy.canStopApp("com.b", "com.tiiezhu.gamebooster", null, prot)
                : "AppPolicy must never stop a protected app";
            assert !Automation.AppPolicy.canStopApp("com.tiiezhu.gamebooster", "com.tiiezhu.gamebooster", null, prot)
                : "AppPolicy must never stop the app itself";
            assert mSrc.contains("refreshAutoBatteryUi()") && mSrc.contains("refreshScheduleUi()")
                && mSrc.contains("refreshDataSaverUi()") && mSrc.contains("refreshFpsDropUi()")
                && mSrc.contains("refreshBoostAppPolicySummary()") && mSrc.contains("loadInstalledAppsForPolicy()")
                && mSrc.contains("updateAutoBatterySaverLive(") && mSrc.contains("evaluateGameModeScheduleLive()")
                : "MainActivity must wire all v2.4.0 automation UI + live methods";
            assert !ovSrc.contains(".putBoolean(Automation.DataSaver.PREF_ENABLED, false)")
                : "restoreGameModeSync must not clear the user's DataSaver toggle";
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.4.0";

            // 26. v2.5.0 Statistik & lanjutan: Grafik Ping, Statistik Game, Bersihkan Sampah, Mode Turnamen, DPI per Game, Bagikan Statistik
            assert GameStats.formatDuration(45_000L).equals("45 dtk")
                : "formatDuration(45s) must be '45 dtk', got: " + GameStats.formatDuration(45_000L);
            assert GameStats.formatDuration(12 * 60_000L).equals("12 mnt")
                : "formatDuration(12m) must be '12 mnt'";
            assert GameStats.formatDuration(83 * 60_000L).equals("1j 23m")
                : "formatDuration(83m) must be '1j 23m', got: " + GameStats.formatDuration(83 * 60_000L);
            String sessSum = GameStats.buildSessionSummary("PUBG Mobile Flash", "Kompetisi", 3_600_000L, 58, 39.5f);
            assert sessSum.contains("PUBG Mobile Flash") && sessSum.contains("1j")
                && sessSum.contains("58 FPS") && sessSum.contains("39.5")
                : "Session summary must contain game, duration, avg FPS and max temp, got: " + sessSum;
            assert GameStats.buildSessionSummary("MLBB", "Seimbang", 600_000L, -1, -1f).contains("FPS tidak tercatat")
                : "Session summary must honestly say FPS not recorded when no samples";
            assert GameStats.formatTotalsLine("PUBG Mobile Flash", 125, 3).contains("2j 5m")
                : "Totals line must render 125 min as 2j 5m, got: " + GameStats.formatTotalsLine("PUBG Mobile Flash", 125, 3);
            GameStats.PingHistory ph = new GameStats.PingHistory();
            ph.push(34); ph.push(40); ph.push(28); ph.push(120); ph.push(36);
            assert ph.size() == 5 && ph.last() == 36 && ph.max() == 120
                : "PingHistory must track size/last/max";
            assert Math.abs(ph.avg() - 51.6) < 0.01 : "PingHistory avg must be 51.6, got: " + ph.avg();
            assert GameStats.PingHistory.formatStatus(34, 40.0, 120, 5).contains("34 ms")
                && GameStats.PingHistory.formatStatus(34, 40.0, 120, 5).contains("rata-rata 40 ms")
                : "Ping status must show last and average";
            assert GameStats.Tournament.isActive(System.currentTimeMillis() + 60_000L, System.currentTimeMillis())
                : "Tournament must be active before end time";
            assert !GameStats.Tournament.isActive(System.currentTimeMillis() - 1_000L, System.currentTimeMillis())
                : "Tournament must be inactive after end time";
            long tourneyNow = System.currentTimeMillis();
            assert GameStats.Tournament.formatRemaining(tourneyNow + 65 * 60_000L, tourneyNow).equals("1j 5m")
                : "Tournament remaining 65 min must format as '1j 5m'";
            assert GameStats.Tournament.clampDurationMin(999) == GameStats.Tournament.DEFAULT_DURATION_MIN
                : "Unknown tournament duration must clamp to default 60";
            assert GameStats.DpiPerGame.clampDpi(0) == 0 && GameStats.DpiPerGame.clampDpi(999) == 640
                && GameStats.DpiPerGame.clampDpi(100) == 160
                : "DpiPerGame.clampDpi must keep 0 as Asli and clamp into 160-640";
            int[] parsedDens = GameStats.DpiPerGame.parseWmDensity("Physical density: 320\nOverride density: 420\n");
            assert parsedDens[0] == 320 && parsedDens[1] == 420
                : "parseWmDensity must read physical 320 and override 420";
            assert GameStats.DpiPerGame.parseWmDensity("Physical density: 440")[1] == -1
                : "parseWmDensity must return -1 override when none present";
            assert GameStats.DpiPerGame.buildRestoreCommand(-1).equals("wm density reset")
                && GameStats.DpiPerGame.buildRestoreCommand(420).equals("wm density 420")
                : "DPI restore command must reset or restore the original override";
            assert mSrc.contains("refreshStatsUi()") && mSrc.contains("refreshTournamentUi()")
                && mSrc.contains("refreshDpiUi()") && mSrc.contains("shareSessionStats()")
                && mSrc.contains("startBoostFlow(") && mSrc.contains("runJunkCleanBeforePlay(")
                && mSrc.contains("applyDpiOverride(") && mSrc.contains("checkTournamentLive()")
                && mSrc.contains("isTournamentActive()")
                : "MainActivity must wire all v2.5.0 stats/tournament/DPI/share UI + methods";
            assert ovSrc.contains("finalizeSessionSync(") && ovSrc.contains("restoreDpiOverrideSync(")
                && ovSrc.contains("PREF_SESSION_START_MS") && ovSrc.contains("sSessionFpsSum")
                : "OverlayService must finalize sessions and restore DPI overrides";
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.5.0";

            // 27. v2.7.0 Profil & Panel + AppGuard
            assert GameStats.PingColor.level(-1) == GameStats.PingColor.LEVEL_UNKNOWN
                && GameStats.PingColor.colorFor(GameStats.PingColor.level(-1)) == ThemeSpec.ASH_WHITE
                : "Unknown ping must be ash white, not red";
            assert GameStats.PingColor.level(60) == GameStats.PingColor.LEVEL_GOOD
                && GameStats.PingColor.colorFor(GameStats.PingColor.LEVEL_GOOD) == ThemeSpec.ACCENT
                : "Ping <= 60ms must be gold";
            assert GameStats.PingColor.level(61) == GameStats.PingColor.LEVEL_MEDIUM
                && GameStats.PingColor.level(150) == GameStats.PingColor.LEVEL_MEDIUM
                && GameStats.PingColor.colorFor(GameStats.PingColor.LEVEL_MEDIUM) == ThemeSpec.ASH_WHITE
                : "Ping 61..150ms must be ash white";
            assert GameStats.PingColor.level(151) == GameStats.PingColor.LEVEL_BAD
                && GameStats.PingColor.colorFor(GameStats.PingColor.LEVEL_BAD) == 0xFFB04A3A
                : "Ping > 150ms must use dim red #B04A3A";

            assert CustomProfiles.Spec.clampHz(50) == 60 && CustomProfiles.Spec.clampHz(60) == 60
                && CustomProfiles.Spec.clampHz(80) == 90 && CustomProfiles.Spec.clampHz(90) == 90
                && CustomProfiles.Spec.clampHz(110) == 120 && CustomProfiles.Spec.clampHz(144) == 120
                : "CustomProfiles.clampHz must snap to nearest {60, 90, 120}";
            assert CustomProfiles.Spec.clampBrightness(-10) == 0
                && CustomProfiles.Spec.clampBrightness(180) == 180
                && CustomProfiles.Spec.clampBrightness(300) == 255
                : "CustomProfiles.clampBrightness must clamp into 0..255";
            assert CustomProfiles.Spec.buildProfile(1, "   ", 90, 180) == null
                : "CustomProfiles must reject blank names";
            Games.Profile cp = CustomProfiles.Spec.buildProfile(1, "  Scrim Malam 1234567890123  ", 120, 210);
            assert cp != null && cp.id.equals("custom_1") && cp.label.length() <= CustomProfiles.Spec.MAX_NAME_LEN
                && cp.peakHz == 120 && cp.brightness == 210 && cp.animScale.equals("0.5")
                && cp.gameDriver && !cp.disableAutoSync && !cp.blockUpdate
                : "CustomProfiles.buildProfile must sanitize name, clamp fields, and keep non-custom flags fixed";

            assert GameStats.MediaVolume.clampPct(-5) == 0 && GameStats.MediaVolume.clampPct(120) == 100
                : "MediaVolume.clampPct must clamp 0..100";
            assert GameStats.MediaVolume.pctToIndex(0, 15) == 0
                && GameStats.MediaVolume.pctToIndex(100, 15) == 15
                && GameStats.MediaVolume.pctToIndex(50, 15) == 8
                && GameStats.MediaVolume.pctToIndex(50, 25) == 13
                && GameStats.MediaVolume.indexToPct(15, 15) == 100
                && GameStats.MediaVolume.indexToPct(0, 25) == 0
                : "MediaVolume pct/index conversion mismatch";

            assert AppGuard.Spec.sha256Hex("abc".getBytes(StandardCharsets.UTF_8))
                .equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
                : "AppGuard.Spec.sha256Hex('abc') mismatch";
            assert AppGuard.Spec.sha256Hex(null).equals("") && AppGuard.Spec.sha256Hex(new byte[0]).equals("")
                : "AppGuard.Spec.sha256Hex(null/empty) must return empty string";
            assert AppGuard.Spec.parseTracerPid("Name:\ttest\nTracerPid:\t0\nUid:\t1000\n") == 0
                && AppGuard.Spec.parseTracerPid("Name:\ttest\nTracerPid:\t4321\n") == 4321
                && AppGuard.Spec.parseTracerPid("TracerPid:\tnotanumber\n") == 0
                && AppGuard.Spec.parseTracerPid(null) == 0
                : "AppGuard.Spec.parseTracerPid failed";
            assert !AppGuard.Spec.isDebuggerAttached(false, 0)
                && AppGuard.Spec.isDebuggerAttached(true, 0)
                && AppGuard.Spec.isDebuggerAttached(false, 99)
                : "AppGuard.Spec.isDebuggerAttached failed";

            assert !GameStats.LowRamAuto.shouldTrigger(false, 300, 0L, 1_000_000L)
                && !GameStats.LowRamAuto.shouldTrigger(true, -1, 0L, 1_000_000L)
                && !GameStats.LowRamAuto.shouldTrigger(true, 500, 0L, 1_000_000L)
                && GameStats.LowRamAuto.shouldTrigger(true, 499, 0L, 1_000_000L)
                && !GameStats.LowRamAuto.shouldTrigger(true, 300, 900_000L, 1_000_000L)
                && GameStats.LowRamAuto.shouldTrigger(true, 300, 600_000L, 1_000_000L)
                : "LowRamAuto threshold/cooldown logic failed";

            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.7.0";

            int guardIdx = mSrc.indexOf("AppGuard.checkOnLaunch(");
            int guardBuildUiIdx = mSrc.indexOf("buildUi();");
            assert guardIdx > 0 && guardBuildUiIdx > guardIdx
                : "MainActivity must call AppGuard.checkOnLaunch before buildUi()";
            assert mSrc.contains("resolveProfile(") && mSrc.contains("rebuildCustomProfilesUi(")
                && mSrc.contains("showCustomProfileDialog(") && mSrc.contains("runRestoreAll()")
                && mSrc.contains("checkLowBatteryReminderOnPlay()") && mSrc.contains("refreshMediaVolUi()")
                && mSrc.contains("OverlayService.applyProfileSync(")
                && mSrc.contains("OverlayService.applyMediaVolumeForGameSync(")
                && mSrc.contains("AppGuard.isLockedFeatureBlocked()")
                : "MainActivity must wire all v2.7.0 features and AppGuard gates";
            assert ovSrc.contains("applyProfileSync(") && ovSrc.contains("rebuildPanelProfileButtons()")
                && ovSrc.contains("runPanelRestoreAll()") && ovSrc.contains("restoreMediaVolumeSync(")
                && ovSrc.contains("GameStats.PingColor.colorFor(")
                && ovSrc.contains("GameStats.LowRamAuto.shouldTrigger(")
                && ovSrc.contains("AppGuard.isLockedFeatureBlocked()")
                : "OverlayService must wire v2.7.0 panel profiles, restore all, ping color, volume restore, low-RAM auto-boost, and AppGuard";

            // 28. v2.8.0 Otomatisasi & Launcher (No. 43, 49, 50, 88, 82, 85, 87)
            // Prioritas profil otomatis: Hemat sistem (No. 88) > Hemat Baterai <20% (No. 13) > Performa Charging (No. 50)
            assert Automation.ProfilePriority.resolveReason(true, true, true, true, true, true, true, 15)
                == Automation.ProfilePriority.REASON_SYS_POWER_SAVE
                : "System power save must outrank low battery and charging perf";
            assert Automation.ProfilePriority.resolveReason(true, true, false, false, true, true, true, 80)
                == Automation.ProfilePriority.REASON_SYS_POWER_SAVE
                : "System power save must beat charging perf";
            assert "hemat".equals(Automation.ProfilePriority.targetProfileId(Automation.ProfilePriority.REASON_SYS_POWER_SAVE));
            assert Automation.ProfilePriority.resolveReason(true, false, true, false, true, true, true, 18)
                == Automation.ProfilePriority.REASON_LOW_BATTERY
                : "Low battery <20% must beat charging perf";
            assert Automation.ProfilePriority.resolveReason(true, false, true, true, true, true, true, 22)
                == Automation.ProfilePriority.REASON_LOW_BATTERY
                : "Active low battery hysteresis (22%) must still beat charging perf";
            assert "hemat".equals(Automation.ProfilePriority.targetProfileId(Automation.ProfilePriority.REASON_LOW_BATTERY));
            assert Automation.ProfilePriority.resolveReason(true, false, true, true, true, true, true, 26)
                == Automation.ProfilePriority.REASON_CHARGING_PERF
                : "Once battery recovers >25% while charging in Game Mode, charging perf should activate";
            assert Automation.ProfilePriority.resolveReason(false, false, false, false, true, true, true, 50)
                == Automation.ProfilePriority.REASON_CHARGING_PERF
                : "Charging perf must activate when charging in Game Mode";
            assert "kompetisi".equals(Automation.ProfilePriority.targetProfileId(Automation.ProfilePriority.REASON_CHARGING_PERF));
            assert Automation.ProfilePriority.resolveReason(false, false, false, false, true, true, false, 50)
                == Automation.ProfilePriority.REASON_NONE
                : "Unplugging charger must return REASON_NONE";
            assert Automation.ProfilePriority.resolveReason(false, false, false, false, true, false, true, 50)
                == Automation.ProfilePriority.REASON_NONE
                : "Charging outside Game Mode must not trigger charging perf";
            assert Automation.ProfilePriority.targetProfileId(Automation.ProfilePriority.REASON_NONE) == null;

            // Auto-Boost cooldown (>= 30s) & foreground transition guard (No. 43)
            assert Automation.AutoBoost.COOLDOWN_MS == 30_000L;
            assert Automation.AutoBoost.shouldTrigger(true, true, false, "com.tencent.ig", "com.android.launcher", true, 0L, 100_000L)
                : "Auto-Boost should trigger on foreground transition to tracked game";
            assert !Automation.AutoBoost.shouldTrigger(true, true, false, "com.tencent.ig", "com.tencent.ig", true, 0L, 100_000L)
                : "Auto-Boost must not re-trigger when foreground has not changed";
            assert !Automation.AutoBoost.shouldTrigger(true, true, true, "com.tencent.ig", "com.android.launcher", true, 0L, 100_000L)
                : "Auto-Boost must not trigger when Game Mode is already active";
            assert !Automation.AutoBoost.shouldTrigger(true, false, false, "com.tencent.ig", "com.android.launcher", true, 0L, 100_000L)
                : "Auto-Boost must not trigger without UsageStats permission";
            assert !Automation.AutoBoost.shouldTrigger(true, true, false, "com.tencent.ig", "com.android.launcher", true, 80_000L, 100_000L)
                : "Auto-Boost must respect 30s cooldown";
            assert Automation.AutoBoost.shouldTrigger(true, true, false, "com.tencent.ig", "com.android.launcher", true, 70_000L, 100_000L)
                : "Auto-Boost should allow trigger once 30s cooldown has elapsed";
            assert Automation.AutoBoost.formatStatus(true, false, true).contains("belum diberikan");

            // Format tanggal Indonesia singkat (No. 82 & No. 87)
            java.util.TimeZone utc = java.util.TimeZone.getTimeZone("UTC");
            java.util.Calendar dec10 = java.util.Calendar.getInstance(utc);
            dec10.set(2026, java.util.Calendar.DECEMBER, 10, 12, 0, 0);
            long dec10Ms = dec10.getTimeInMillis();
            assert GameStats.formatDateId(dec10Ms, utc).equals("10 Des 2026")
                : "Expected '10 Des 2026', got: " + GameStats.formatDateId(dec10Ms, utc);
            assert GameStats.formatLastPlayedDate(dec10Ms, utc).equals("10 Des 2026");
            assert GameStats.formatLastPlayedDate(0L, utc).equals("Belum pernah dimainkan");

            // RAM PSS tiap game (No. 85) - jujur "—" bila tidak terbaca/tidak berjalan
            assert GameStats.RAM_UNAVAILABLE.equals("—");
            assert GameStats.formatGameRamPss(0).equals("—")
                && GameStats.formatGameRamPss(-10).equals("—");
            assert GameStats.formatGameRamPss(512 * 1024).equals("512 MB");
            assert GameStats.formatGameRamPss(1536 * 1024).equals("1.5 GB");

            // Versi + tanggal update terakhir (No. 87)
            assert GameStats.formatGameVersionLine(false, "1.0.0", dec10Ms, utc).equals("Belum terpasang");
            assert GameStats.formatGameVersionLine(true, "3.5.0", dec10Ms, utc).equals("v3.5.0 · update 10 Des 2026");
            assert GameStats.formatGameVersionLine(true, "v2.1", dec10Ms, utc).equals("v2.1 · update 10 Des 2026");

            // Daftar game kustom & deteksi game baru (No. 49)
            java.util.List<GameStats.CustomGames.Entry> cg = new java.util.ArrayList<GameStats.CustomGames.Entry>();
            cg = GameStats.CustomGames.addEntry(cg, "com.example.arena", "Arena Legends");
            cg = GameStats.CustomGames.addEntry(cg, "com.tencent.ig", "PUBG Duplikat"); // known game must be ignored
            cg = GameStats.CustomGames.addEntry(cg, "bad;pkg", "Invalid"); // unsafe pkg must be ignored
            assert cg.size() == 1 && cg.get(0).pkg.equals("com.example.arena") && cg.get(0).label.equals("Arena Legends");
            String cgRaw = GameStats.CustomGames.serialize(cg);
            java.util.List<GameStats.CustomGames.Entry> cgParsed = GameStats.CustomGames.parse(cgRaw);
            assert cgParsed.size() == 1 && cgParsed.get(0).pkg.equals("com.example.arena")
                && cgParsed.get(0).label.equals("Arena Legends");
            java.util.List<GameStats.CustomGames.Entry> scanned = Arrays.asList(
                new GameStats.CustomGames.Entry("com.example.arena", "Arena Legends"),
                new GameStats.CustomGames.Entry("com.example.dismissed", "Game Lama"),
                new GameStats.CustomGames.Entry("com.example.newgame", "Game Baru")
            );
            java.util.List<GameStats.CustomGames.Entry> newCands = GameStats.CustomGames.findNewCandidates(
                scanned,
                new HashSet<String>(Collections.singletonList("com.example.arena")),
                new HashSet<String>(Collections.singletonList("com.example.dismissed")));
            assert newCands.size() == 1 && newCands.get(0).pkg.equals("com.example.newgame")
                : "findNewCandidates must skip already-added and dismissed games";
            assert Games.customGame("Game Baru", "com.example.newgame").isCustom();
            assert GameStats.CustomGames.removeEntry(cgParsed, "com.example.arena").isEmpty();

            // Wiring checks for v2.8.0 + PUBG Flash clamp 60 + AppGuard intact
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.8.0";
            assert mSrc.contains("ACTION_POWER_SAVE_MODE_CHANGED") && mSrc.contains("powerSaveReceiverRegistered")
                && mSrc.contains("ACTION_USAGE_ACCESS_SETTINGS") && mSrc.contains("scanForNewInstalledGames()")
                && mSrc.contains("showDetectedGameOfferDialog(") && mSrc.contains("GameStats.formatLastPlayedDate(")
                && mSrc.contains("SysStats.queryGamesRamPssKb(") && mSrc.contains("GameStats.formatGameVersionLine(")
                && mSrc.contains("OverlayService.evaluateAutoProfilesSync(")
                : "MainActivity must wire all v2.8.0 automation and launcher features";
            assert ovSrc.contains("ACTION_POWER_SAVE_MODE_CHANGED") && ovSrc.contains("powerSaveReceiverRegistered")
                && ovSrc.contains("evaluateAutoProfilesSync(") && ovSrc.contains("checkAutoBoostExternal()")
                && ovSrc.contains("SysStats.queryForegroundPackage(") && ovSrc.contains("GameStats.lastPlayedKey(")
                : "OverlayService must wire v2.8.0 Auto-Boost, power save receiver, unified priority, and last_played";
            String sysSrc = new String(Files.readAllBytes(Paths.get("app/src/main/java/com/tiiezhu/gamebooster/SysStats.java")), StandardCharsets.UTF_8);
            assert sysSrc.contains("hasUsageStatsPermission(") && sysSrc.contains("queryForegroundPackage(")
                && sysSrc.contains("isPowerSaveMode(") && sysSrc.contains("scanInstalledGameApps(")
                && sysSrc.contains("queryGamesRamPssKb(") && sysSrc.contains("readGamePkgInfo(")
                : "SysStats must expose all v2.8.0 helpers";

            // 29. v2.9.0 Jaringan & Alat (No. 56, 63, 64, 67, 68, 78, 89)
            // No. 56: Tes ping ke server game
            assert NetworkTools.GamePing.TARGETS.length >= 4 : "Expected at least 4 game ping targets incl. 8.8.8.8";
            boolean hasPubgT = false, hasMlbbT = false, hasFfT = false, hasDnsRef = false;
            for (NetworkTools.GamePing.Target t : NetworkTools.GamePing.TARGETS) {
                if (t.name.contains("PUBG")) hasPubgT = true;
                if (t.name.contains("Mobile Legends")) hasMlbbT = true;
                if (t.name.contains("Free Fire")) hasFfT = true;
                if ("8.8.8.8".equals(t.host) && t.isReference) hasDnsRef = true;
            }
            assert hasPubgT && hasMlbbT && hasFfT && hasDnsRef
                : "GamePing must include PUBG Mobile, Mobile Legends, Free Fire, and 8.8.8.8 reference";
            assert NetworkTools.GamePing.formatLatency(-1).equals("tidak merespons")
                : "Failed ping must report honest 'tidak merespons'";
            assert NetworkTools.GamePing.formatLatency(42).equals("42 ms");
            assert NetworkTools.GamePing.HONEST_NOTE.contains("bukan server pertandingan resmi");
            assert sysSrc.contains("pingHostMs(") && mSrc.contains("runGamePingTest()");

            // No. 63: Jadwal bersihkan sampah otomatis
            assert Automation.AutoJunkSchedule.DEFAULT_TIME_MIN == 4 * 60
                && Automation.AutoJunkSchedule.DEFAULT_DAYS_MASK == 1
                : "AutoJunkSchedule default must be Sunday (bit 0) at 04:00";
            assert Automation.AutoJunkSchedule.shouldRun(true, 1, 240, 0, 240, "", "2026-12-13")
                : "AutoJunkSchedule must trigger on Sunday 04:00 when not yet run today";
            assert !Automation.AutoJunkSchedule.shouldRun(true, 1, 240, 0, 242, "2026-12-13", "2026-12-13")
                : "AutoJunkSchedule must NOT run twice on the same date";
            assert !Automation.AutoJunkSchedule.shouldRun(true, 1, 240, 1, 240, "", "2026-12-14")
                : "AutoJunkSchedule must not run on non-scheduled day";
            assert !Automation.AutoJunkSchedule.shouldRun(true, 1, 240, 0, 300, "", "2026-12-13")
                : "AutoJunkSchedule must not run outside trigger window";
            assert !Automation.AutoJunkSchedule.shouldRun(false, 1, 240, 0, 240, "", "2026-12-13")
                : "AutoJunkSchedule must not run when disabled";
            assert Automation.AutoJunkSchedule.HONEST_NOTE.contains("dimatikan sistem");
            assert ovSrc.contains("evaluateAutoJunkScheduleSync(") && ovSrc.contains("checkAutoJunkSchedule()")
                && mSrc.contains("evaluateAutoJunkScheduleLive()") && mSrc.contains("refreshAutoJunkScheduleUi()");

            // No. 64: Tes kecepatan internet (Unduh saja)
            assert NetworkTools.SpeedTest.TIMEOUT_MS == 15_000;
            assert Math.abs(NetworkTools.SpeedTest.computeMbps(1_000_000L, 1000L) - 8.0) < 0.001
                : "1 MB in 1s must equal 8.0 Mbps";
            assert NetworkTools.SpeedTest.computeMbps(0L, 1000L) < 0.0;
            NetworkTools.SpeedTest.Result okSpd = new NetworkTools.SpeedTest.Result(
                true, 24.5, 5_000_000L, 1632L, 1700000000000L, null);
            String okSpdStr = NetworkTools.SpeedTest.formatResult(okSpd);
            assert okSpdStr.contains("Unduh: 24.5 Mbps") && !okSpdStr.toLowerCase(java.util.Locale.US).contains("unggah")
                : "SpeedTest result must label Unduh only, got: " + okSpdStr;
            NetworkTools.SpeedTest.Result failSpd = new NetworkTools.SpeedTest.Result(
                false, -1.0, 0L, 0L, 1700000000000L, "timeout");
            assert NetworkTools.SpeedTest.formatResult(failSpd).contains("Gagal");
            assert mSrc.contains("runInternetSpeedTest()");

            // No. 67: Bahasa Inggris/Indonesia
            assert Strings.PREF_LANG.equals("lang") && Strings.LANG_ID.equals("id") && Strings.LANG_EN.equals("en");
            assert Strings.normalizeLang(null).equals("id") && Strings.normalizeLang("en").equals("en");
            assert Strings.translate("Utama", "id").equals("Utama");
            assert Strings.translate("Utama", "en").equals("Main");
            assert Strings.translate("Perangkat Kamu", "en").equals("Your Device");
            assert Strings.translate("Teks belum ada di kamus", "en").equals("Teks belum ada di kamus")
                : "Untranslated text must fall back honestly to Indonesian";
            assert Strings.translationCount() >= 40 : "Expected centralized Strings translations >= 40";
            assert mSrc.contains("Strings.loadLang(") && mSrc.contains("setAppLanguage(");

            // No. 68: Pintasan chat dari panel
            assert NetworkTools.ChatShortcuts.WHATSAPP_PKG.equals("com.whatsapp")
                && NetworkTools.ChatShortcuts.DISCORD_PKG.equals("com.discord");
            assert NetworkTools.ChatShortcuts.notInstalledMessage("WhatsApp").equals("WhatsApp tidak terpasang")
                && NetworkTools.ChatShortcuts.notInstalledMessage("Discord").equals("Discord tidak terpasang");
            assert ovSrc.contains("launchChatShortcut(")
                && ovSrc.contains("NetworkTools.ChatShortcuts.WHATSAPP_PKG")
                && ovSrc.contains("NetworkTools.ChatShortcuts.DISCORD_PKG");

            // No. 78: Pengingat update LingXuan
            assert NetworkTools.UpdateCheck.INSTALLED_VERSION.equals("2.21.0")
                && NetworkTools.UpdateCheck.INSTALLED_VERSION_CODE == 36;
            assert NetworkTools.UpdateCheck.STATUS_UNAVAILABLE.equals("belum dapat memeriksa");
            NetworkTools.UpdateCheck.Result unconfUpd = NetworkTools.UpdateCheck.checkSync("", "2.12.0", 1000);
            assert !unconfUpd.ok && !unconfUpd.updateAvailable
                && unconfUpd.statusText.equals("belum dapat memeriksa")
                : "Unconfigured update URL must honestly report 'belum dapat memeriksa' with no fake update";
            assert "2.12.0".equals(NetworkTools.UpdateCheck.parseVersionPayload("{\"tag_name\":\"v2.12.0\"}"));
            assert "2.11.1".equals(NetworkTools.UpdateCheck.parseVersionPayload("v2.11.1\n"));
            assert NetworkTools.UpdateCheck.parseVersionPayload("invalid") == null;
            assert NetworkTools.UpdateCheck.compareVersions("2.12.0", "2.11.0") > 0;
            assert NetworkTools.UpdateCheck.compareVersions("2.11.0", "2.11.0") == 0;
            assert NetworkTools.UpdateCheck.compareVersions("2.10.0", "2.11.0") < 0;
            assert mSrc.contains("checkLingXuanUpdate(") && mSrc.contains("NetworkTools.UpdateCheck.TITLE");

            // No. 89: Aplikasi paling boros (UsageStats foreground 7 hari)
            assert NetworkTools.HeavyUsage.WINDOW_DAYS == 7 && NetworkTools.HeavyUsage.MAX_APPS == 10;
            assert NetworkTools.HeavyUsage.HONEST_NOTE.contains("foreground")
                && NetworkTools.HeavyUsage.HONEST_NOTE.contains("bukan pengukuran mAh");
            java.util.List<NetworkTools.HeavyUsage.UsageApp> rawUsage = Arrays.asList(
                new NetworkTools.HeavyUsage.UsageApp("com.tiiezhu.gamebooster", "LingXuan", 900_000L),
                new NetworkTools.HeavyUsage.UsageApp("com.tencent.ig", "PUBG Mobile", 800_000L),
                new NetworkTools.HeavyUsage.UsageApp("moe.shizuku.privileged.api", "Shizuku", 700_000L),
                new NetworkTools.HeavyUsage.UsageApp("com.miui.home", "Launcher", 600_000L),
                new NetworkTools.HeavyUsage.UsageApp("com.social.a", "App A", 300_000L),
                new NetworkTools.HeavyUsage.UsageApp("com.video.b", "App B", 500_000L)
            );
            java.util.List<NetworkTools.HeavyUsage.UsageApp> topUsage = NetworkTools.HeavyUsage.filterAndSortTop(
                rawUsage, "com.tiiezhu.gamebooster", "com.tencent.ig", launchers, 10);
            assert topUsage.size() == 2 && topUsage.get(0).pkg.equals("com.video.b")
                && topUsage.get(1).pkg.equals("com.social.a")
                : "HeavyUsage must exclude self/active-game/Shizuku/launcher and sort descending";
            assert sysSrc.contains("queryTopUsageApps(")
                && mSrc.contains("refreshHeavyUsageList()") && mSrc.contains("stopHeavyUsageApp(");

            // 30. v2.10.0 Sisa Antrean (No. 28 Rekam Layar, No. 7 QS Tile, No. 10 Kalibrasi Radar, No. 37 Riwayat Notif)
            // No. 28: GameplayRecorder pure-Java specs + OverlayService wiring
            assert GameplayRecorder.Spec.RECORDING_SUBDIR.equals("GameBooster/Recordings");
            int[] recDim = GameplayRecorder.Spec.computeVideoSize(2400, 1080);
            assert recDim[0] <= 1280 && recDim[1] <= 1280 && recDim[0] % 16 == 0 && recDim[1] % 16 == 0
                : "Recorder video size must be <=1280px and multiple of 16, got " + recDim[0] + "x" + recDim[1];
            assert GameplayRecorder.Spec.formatDurationMmSs(0L).equals("00:00");
            assert GameplayRecorder.Spec.formatDurationMmSs(125_000L).equals("02:05");
            assert GameplayRecorder.Spec.formatRecordingIndicator(65_000L).equals("Merekam 01:05");
            assert GameplayRecorder.Spec.buildFileName(1700000000000L).endsWith(".mp4");
            assert GameplayRecorder.Spec.HONEST_NOTE.contains("AudioPlaybackCapture");
            assert ovSrc.contains("ACTION_RECORD_START") && ovSrc.contains("ACTION_RECORD_STOP")
                && ovSrc.contains("startGameplayRecording(") && ovSrc.contains("stopGameplayRecording(")
                && ovSrc.contains("onPanelToggleRecord()");
            assert mSrc.contains("requestScreenRecordingFromPanel()") && mSrc.contains("startScreenRecordingService(");

            // No. 7: Quick Settings Tile (BoostTileService)
            assert BoostTileService.Spec.isBoosterActive(true, false, false);
            assert BoostTileService.Spec.isBoosterActive(false, true, false);
            assert !BoostTileService.Spec.isBoosterActive(false, false, false);
            assert BoostTileService.Spec.formatSubtitle(true, "PUBG Mobile", "").contains("PUBG Mobile");
            assert BoostTileService.Spec.formatSubtitle(false, "", "").equals("Ketuk untuk Boost");
            assert BoostTileService.Spec.HONEST_NOTE.contains("manual");
            assert mfSrc.contains("android:name=\".BoostTileService\"")
                && mfSrc.contains("android.permission.BIND_QUICK_SETTINGS_TILE")
                && mfSrc.contains("android.service.quicksettings.action.QS_TILE")
                && mfSrc.contains("@drawable/ic_qs_boost");
            assert Files.isRegularFile(Paths.get("app/src/main/res/drawable/ic_qs_boost.xml"))
                : "QS tile vector icon ic_qs_boost.xml missing";
            assert mSrc.contains("requestAddTileService") && mSrc.contains("BoostTileService.Spec.BTN_ADD_TILE");

            // No. 10: Kalibrasi Sound Radar
            assert SoundRadarEngine.Calibration.TITLE.equals("Kalibrasi Sound Radar");
            assert SoundRadarEngine.Calibration.computeRms(new short[256], 256) == 0f;
            SoundRadarEngine.Calibration.Result silentCal =
                SoundRadarEngine.Calibration.evaluate(0f, 0f, 0, 20, 1700000000000L);
            assert SoundRadarEngine.Calibration.STATUS_SILENT.equals(silentCal.status)
                && silentCal.summary.equals("Game ini tidak mengizinkan tangkap audio di perangkat ini, Sound Radar tidak akan mendengar apa-apa")
                : "Silent calibration must report exact honest blocked message, got: " + silentCal.summary;
            SoundRadarEngine.Calibration.Result okCal =
                SoundRadarEngine.Calibration.evaluate(0.05f, 0.10f, 15, 20, 1700000000000L);
            assert SoundRadarEngine.Calibration.STATUS_OK.equals(okCal.status)
                && okCal.recommendedSens >= 0.20f && okCal.recommendedSens <= 1.00f
                && okCal.summary.contains("Rekomendasi sensitivitas")
                : "Audible calibration must report level and recommended sensitivity";
            assert ovSrc.contains("ACTION_SOUND_RADAR_CALIBRATE") && ovSrc.contains("startSoundRadarCalibration(");
            assert mSrc.contains("startSoundRadarCalibrationFlow()") && mSrc.contains("refreshRadarCalibrationUi()")
                && mSrc.contains("applyCalibratedSensitivity()");

            // No. 37: Riwayat Notifikasi Diblokir (maks 50, tanpa isi pesan/body)
            assert GameNotificationListener.Spec.MAX_ENTRIES == 50;
            java.util.List<GameNotificationListener.Spec.Entry> nh = new java.util.ArrayList<GameNotificationListener.Spec.Entry>();
            for (int i = 0; i < 60; i++) {
                nh = GameNotificationListener.Spec.addEntry(nh, "App " + i, 1700000000000L + i * 1000L);
            }
            assert nh.size() == 50 && nh.get(0).appName.equals("App 59") && nh.get(49).appName.equals("App 10")
                : "Notification history must cap at 50 newest entries";
            String nhSer = GameNotificationListener.Spec.serialize(nh);
            java.util.List<GameNotificationListener.Spec.Entry> nhBack = GameNotificationListener.Spec.parse(nhSer);
            assert nhBack.size() == 50 && nhBack.get(0).appName.equals("App 59");
            assert GameNotificationListener.Spec.HONEST_NOTE.contains("DND")
                && GameNotificationListener.Spec.HONEST_NOTE.contains("Isi pesan tidak dibaca atau disimpan");
            String gnlSrc = new String(Files.readAllBytes(
                Paths.get("app/src/main/java/com/tiiezhu/gamebooster/GameNotificationListener.java")), StandardCharsets.UTF_8);
            String gnlCode = stripComments(gnlSrc);
            assert !gnlCode.contains("EXTRA_TEXT") && !gnlCode.contains("EXTRA_TITLE")
                && !gnlCode.contains("EXTRA_BIG_TEXT") && !gnlCode.contains("tickerText")
                && !gnlCode.contains(".extras")
                : "Privacy violation: GameNotificationListener must NEVER read notification text/title/extras";
            assert mfSrc.contains("android:name=\".GameNotificationListener\"")
                && mfSrc.contains("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")
                && mfSrc.contains("android.service.notification.NotificationListenerService");
            assert mSrc.contains("ACTION_NOTIFICATION_LISTENER_SETTINGS")
                && mSrc.contains("clearBlockedNotifHistory()") && mSrc.contains("refreshNotifHistoryUi()");

            // Re-verify PUBG Flash clamp 60 + card padding 12dp + AppGuard intact in v2.11.0
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.11.0";
            assert ThemeSpec.SPACE_CARD_PAD_DP == 12 : "Card padding must be 12dp";
            assert AppGuard.Spec.PINNED_CERT_SHA256.equals(
                "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245");

            // 31. v2.11.0 Panduan Fitur (FeatureGuide pure-Java catalog, permission guides, forbidden claims, MainActivity & Strings wiring)
            assert FeatureGuide.GROUPS.size() == 6 : "Expected 6 guide groups, got " + FeatureGuide.GROUPS.size();
            assert FeatureGuide.ALL.size() == 77 : "Expected 77 feature guide entries in v2.18 (XArena entry removed), got " + FeatureGuide.ALL.size();
            Set<String> validGroupIds = new HashSet<String>();
            for (FeatureGuide.Group grp : FeatureGuide.GROUPS) {
                assert grp.id != null && !grp.id.trim().isEmpty() && grp.title != null && !grp.title.trim().isEmpty();
                validGroupIds.add(grp.id);
                int cnt = FeatureGuide.countInGroup(grp.id);
                assert cnt >= 3 : "Guide group '" + grp.title + "' must have >= 3 entries, got " + cnt;
            }
            Set<String> seenGuideTitles = new HashSet<String>();
            boolean hasAi = false, hasRadar = false, hasFlash60 = false, hasBypass = false,
                hasIpad = false, hasRestoreAll = false, hasCalib = false, hasNotifHist = false, hasRamGame = false,
                hasThermalOff = false, hasFreeze = false, hasCooler = false;
            for (FeatureGuide.Entry ge : FeatureGuide.ALL) {
                assert validGroupIds.contains(ge.group) : "Unknown group id: " + ge.group;
                assert !ge.title.trim().isEmpty() : "Guide entry title must not be empty";
                assert !ge.desc.trim().isEmpty() : "Guide entry desc must not be empty: " + ge.title;
                assert !ge.howTo.trim().isEmpty() : "Guide entry howTo must not be empty: " + ge.title;
                assert seenGuideTitles.add(ge.title) : "Duplicate guide entry title: " + ge.title;
                String tl = ge.title.toLowerCase(java.util.Locale.US);
                if (tl.equals("mode view")) {
                    hasAi = true;
                    assert !ge.limit.trim().isEmpty()
                        && ge.limit.toLowerCase(java.util.Locale.US).contains("filter visual")
                        && ge.limit.toLowerCase(java.util.Locale.US).contains("bukan pendeteksi lawan")
                        && ge.limit.toLowerCase(java.util.Locale.US).contains("menembus tembok")
                        : "Mode View entry must include honest filter-visual limit";
                }
                if (tl.contains("nonaktifkan batas thermal")) {
                    hasThermalOff = true;
                    assert (ge.howTo + ge.limit).contains("45") && ge.needs.toLowerCase(java.util.Locale.US).contains("shizuku")
                        : "Thermal override entry must mention 45C safety and Shizuku";
                }
                if (tl.contains("bekukan aplikasi bawaan")) {
                    hasFreeze = true;
                    assert ge.limit.toLowerCase(java.util.Locale.US).contains("tidak bisa dibuka")
                        : "Freeze entry must honestly say frozen apps cannot open";
                }
                if (tl.equals("pendingin otomatis")) {
                    hasCooler = true;
                    assert ge.limit.toLowerCase(java.util.Locale.US).contains("tidak ada kendali kipas")
                        : "Auto Cooler entry must honestly deny fan control";
                }
                if (tl.contains("sound radar langkah kaki")) {
                    hasRadar = true;
                    assert !ge.limit.trim().isEmpty() && ge.limit.toLowerCase(java.util.Locale.US).contains("kalibrasi")
                        : "Sound Radar entry must include honest limit referencing Kalibrasi";
                }
                if (tl.contains("fps unlock")) {
                    hasFlash60 = ge.limit.contains("60") && ge.limit.toLowerCase(java.util.Locale.US).contains("flash");
                    assert hasFlash60 : "FPS Unlock entry must include honest Flash 60 FPS clamp limit";
                }
                if (tl.contains("bypass charging")) {
                    hasBypass = true;
                    assert !ge.limit.trim().isEmpty()
                        && ge.limit.toLowerCase(java.util.Locale.US).contains("bukan bypass perangkat keras")
                        && ge.desc.toLowerCase(java.util.Locale.US).contains("best-effort")
                        : "Bypass Charging entry must honestly deny hardware bypass (best-effort only)";
                }
                if (tl.contains("mode ipad view")) {
                    hasIpad = true;
                    assert ge.needs.toLowerCase(java.util.Locale.US).contains("shizuku")
                        && !ge.limit.trim().isEmpty();
                }
                if (tl.contains("pulihkan semua")) hasRestoreAll = true;
                if (tl.contains("kalibrasi sound radar")) hasCalib = true;
                if (tl.contains("riwayat notifikasi diblokir")) {
                    hasNotifHist = true;
                    assert ge.limit.toLowerCase(java.util.Locale.US).contains("isi pesan");
                }
                if (tl.contains("ram tiap game")) {
                    hasRamGame = true;
                    assert !ge.limit.trim().isEmpty() && ge.limit.contains("Android 16")
                        : "RAM Tiap Game entry must include honest Android 16 limitation";
                }
            }
            assert hasAi && hasRadar && hasFlash60 && hasBypass && hasIpad && hasRestoreAll
                && hasCalib && hasNotifHist && hasRamGame && hasThermalOff && hasFreeze && hasCooler
                : "FeatureGuide missing one or more required key entries";

            // Permission guides must cover Restricted Settings (Android 13-16), Overlay, Shizuku (DND guide removed v2.16)
            assert FeatureGuide.PERMISSION_GUIDES.size() == 3 : "Expected 3 permission guides (DND guide removed in v2.16), got " + FeatureGuide.PERMISSION_GUIDES.size();
            String guideAllText = FeatureGuide.allTextCombined();
            String guideAllLower = guideAllText.toLowerCase(java.util.Locale.US);
            assert guideAllLower.contains("izinkan setelan terbatas")
                && guideAllLower.contains("titik tiga")
                && guideAllLower.contains("akses penggunaan")
                && guideAllLower.contains("akses notifikasi")
                && guideAllLower.contains("uid=2000")
                : "Permission guides must document Restricted Settings steps and Shizuku uid=2000";

            // Forbidden claims and antislop checks across ALL guide text
            String[] forbiddenGuideClaims = {
                "membedakan musuh", "bypass hardware", "anti-ban", "100% aman", "tidak akan di-ban",
                "soc 2", "iso 27001", "supercharge", "seamless", "ai-powered",
                "fitur terkunci", "kunci sekarang", "featurelock"
            };
            for (String bad : forbiddenGuideClaims) {
                assert !guideAllLower.contains(bad)
                    : "Forbidden claim found in FeatureGuide: " + bad;
            }
            assert !guideAllText.contains("—") : "Antislop R-02: em dash must not appear in FeatureGuide text";
            assert !guideAllText.contains("!") : "Unslop Pass 4: exclamation mark must not appear in FeatureGuide text";

            // Search filter pure-Java checks
            assert FeatureGuide.filterByQuery("").size() == FeatureGuide.ALL.size();
            assert FeatureGuide.filterByQuery(null).size() == FeatureGuide.ALL.size();
            assert FeatureGuide.filterByQuery("shizuku").size() >= 1;
            assert FeatureGuide.filterByQuery("zzz_tidak_ada_fitur").isEmpty();

            // Strings EN mapping for guide chrome + MainActivity wiring (6th panel, sidebar still 5)
            assert Strings.translate("Panduan Fitur", "en").equals("Feature Guide");
            assert Strings.translate("Kembali", "en").equals("Back");
            assert Strings.translate("Cara Mengaktifkan Izin", "en").equals("How to Enable Permissions");
            assert mSrc.contains("PANEL_GUIDE = 5") && mSrc.contains("SIDEBAR_PANEL_COUNT = 5")
                && mSrc.contains("buildGuidePanel(") && mSrc.contains("openGuidePanel()")
                && mSrc.contains("closeGuidePanel()") && mSrc.contains("guide_return_panel")
                && mSrc.contains("FeatureGuide.TITLE") && mSrc.contains("FeatureGuide.BTN_OPEN")
                && mSrc.contains("FeatureGuide.PERM_SECTION_TITLE")
                && mSrc.contains("public void onBackPressed()")
                : "MainActivity must wire PANEL_GUIDE (6th panel) with 5-menu sidebar, return panel memory, and Back handler";

            // 32. v2.12.0 Perbaikan Tes Live: Sound Radar spectral flux + Mode View (v2.16) + Boost Sistem (Shizuku)
            // (A) Sound Radar synthetic PCM: silence -> NONE, soft transient footstep -> detected, sustained voice >300ms -> NOT triggered
            SoundRadarEngine.Analyzer an2 = new SoundRadarEngine.Analyzer(srRate);
            short[] silenceChunk = new short[chunkFrames * 2];
            for (int c = 0; c < 10; c++) {
                SoundRadarEngine.Snapshot s0 = an2.analyzeStereo(silenceChunk, silenceChunk.length, 0.60f);
                assert !s0.onset && s0.direction == SoundRadarEngine.DIR_NONE && s0.intensity == 0f && s0.liveLevel == 0f
                    : "Silence chunk " + c + " must never trigger Sound Radar";
            }
            // Soft transient footstep (~60ms, low amplitude ~2200/32768) left -> MUST trigger DIR_LEFT
            short[] softStepLeft = synthStereoFootstep(chunkFrames, srRate, 640.0, 2200.0, 350.0);
            SoundRadarEngine.Snapshot sSoft = an2.analyzeStereo(softStepLeft, softStepLeft.length, 0.60f);
            assert sSoft.onset && sSoft.direction == SoundRadarEngine.DIR_LEFT && sSoft.intensity > 0.15f && sSoft.liveLevel > 0.05f
                : "Soft transient footstep must be detected on LEFT (onset=" + sSoft.onset + ", dir=" + sSoft.direction + ", int=" + sSoft.intensity + ")";

            // Sustained voice-like audio (~650ms = 28 chunks, 280Hz+560Hz with gentle modulation):
            // after ~300ms (chunks 16..27), MUST NOT trigger step onset and step indicator MUST be off while liveLevel > 0
            an2.reset();
            int sustainedTriggersAfter300ms = 0;
            SoundRadarEngine.Snapshot lastVoiceSnap = null;
            for (int c = 0; c < 28; c++) {
                double mod = 1.0 + 0.12 * Math.sin(c * 0.7);
                short[] voiceChunk = synthSustainedVoiceChunk(chunkFrames, srRate, c * chunkFrames, 12000.0 * mod, 11500.0 * mod);
                SoundRadarEngine.Snapshot sv = an2.analyzeStereo(voiceChunk, voiceChunk.length, 0.60f);
                lastVoiceSnap = sv;
                if (c >= 16) {
                    if (sv.onset || sv.direction != SoundRadarEngine.DIR_NONE) {
                        sustainedTriggersAfter300ms++;
                    }
                }
            }
            assert sustainedTriggersAfter300ms == 0 && lastVoiceSnap != null
                && lastVoiceSnap.sustainedSuppressed && lastVoiceSnap.liveLevel > 0.15f
                : "Sustained voice (>300ms) must NOT trigger step indicator (triggers=" + sustainedTriggersAfter300ms
                    + ", suppressed=" + (lastVoiceSnap != null && lastVoiceSnap.sustainedSuppressed)
                    + ", dir=" + (lastVoiceSnap != null ? lastVoiceSnap.direction : -1) + ")";

            // Sound Radar calibration integration & in-memory step event log
            assert Math.abs(SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
                false, 0.60f, SoundRadarEngine.Calibration.STATUS_OK, 0.85f) - 0.85f) < 0.001f
                : "Calibration recommended sensitivity must apply automatically when no manual override";
            assert Math.abs(SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
                true, 0.50f, SoundRadarEngine.Calibration.STATUS_OK, 0.85f) - 0.50f) < 0.001f
                : "Explicit sensitivity pref must be honored";
            SoundRadarEngine.StepEventLog stepLog = new SoundRadarEngine.StepEventLog();
            assert !stepLog.record(SoundRadarEngine.DIR_NONE, 1000L);
            assert stepLog.record(SoundRadarEngine.DIR_LEFT, 1000L);
            assert !stepLog.record(SoundRadarEngine.DIR_LEFT, 1050L) : "Cooldown must suppress duplicate step log";
            assert stepLog.record(SoundRadarEngine.DIR_RIGHT, 1500L);
            java.util.List<String> evList = stepLog.snapshot();
            assert evList.size() == 2 && evList.get(0).startsWith("Langkah Kanan ") && evList.get(1).startsWith("Langkah Kiri ")
                : "StepEventLog must store newest-first formatted events, got: " + evList;
            assert mSrc.contains("soundRadarMeterBar") && mSrc.contains("soundRadarStepLogView")
                && mSrc.contains("soundRadarCalibRecView")
                : "MainActivity Sound Radar card must show live level meter, step event log, and calibration rec";

            // (B) Mode View menggantikan deteksi lama + nol string user-facing lama di semua file Java
            assert ViewModeOverlayView.Spec.TITLE.equals("Mode View");
            assert mSrc.contains("ViewModeOverlayView.Spec.TITLE")
                && ovSrc.contains("showViewModeOverlay()")
                && ovSrc.contains("hideViewModeOverlay()")
                : "Mode View must be wired in Tools card and in-game panel";
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(javaDir, "*.java")) {
                for (Path jf : ds) {
                    String jsrc = new String(Files.readAllBytes(jf), StandardCharsets.UTF_8);
                    String noComments = stripComments(jsrc);
                    Matcher sm = strLitPat.matcher(noComments);
                    while (sm.find()) {
                        String low = sm.group(1).toLowerCase(java.util.Locale.US);
                        assert !low.contains("deteksi ai") && !low.contains("deteksi musuh")
                            && !low.contains("ai deteksi") && !low.contains("mode thermal")
                            : "Legacy user string found in " + jf.getFileName() + ": " + sm.group(1);
                    }
                }
            }

            // (C) Boost Sistem (Shizuku): pure-Java validators, restore builders, wiring, and forbidden-command guard
            assert Automation.SystemBoost.TITLE.equals("Boost Sistem (Shizuku)");
            assert Automation.SystemBoost.normalizeSettingValue("null\n").equals(Automation.SystemBoost.SENTINEL_DELETE);
            assert Automation.SystemBoost.normalizeSettingValue("1.0\n").equals("1.0");
            assert Automation.SystemBoost.isSafeSettingValue("max_cached_processes=32,bg_current_drain_window=10");
            assert !Automation.SystemBoost.isSafeSettingValue("bad;rm -rf /");
            assert !Automation.SystemBoost.isSafeSettingValue("bad value with space");
            assert "max_cached_processes=16".equals(Automation.SystemBoost.buildUpdatedAmConstants("null", 16));
            assert "foo=1,max_cached_processes=16,bar=2".equals(
                Automation.SystemBoost.buildUpdatedAmConstants("foo=1,max_cached_processes=32,bar=2", 16));
            assert "foo=1,max_cached_processes=16".equals(
                Automation.SystemBoost.buildUpdatedAmConstants("foo=1", 16));
            assert Automation.SystemBoost.buildUpdatedAmConstants("Error: permission denied", 16) == null
                : "Unvalidated activity_manager_constants output must return null (skip safely)";
            assert "settings delete global cached_apps_freezer".equals(
                Automation.SystemBoost.buildRestoreCmd("cached_apps_freezer", Automation.SystemBoost.SENTINEL_DELETE));
            assert "settings put global window_animation_scale 1.0".equals(
                Automation.SystemBoost.buildRestoreCmd("window_animation_scale", "1.0"));
            assert Automation.SystemBoost.buildRestoreCmd("window_animation_scale", "1.0;id") == null;

            String autoSrc = new String(Files.readAllBytes(
                Paths.get("app/src/main/java/com/tiiezhu/gamebooster/Automation.java")), StandardCharsets.UTF_8);
            String autoCode = stripComments(autoSrc);
            assert !autoCode.contains("drop_caches") && !autoCode.contains("setprop persist")
                : "SystemBoost must NEVER run drop_caches or setprop persist";
            assert ovSrc.contains("Automation.SystemBoost.applySync(")
                && ovSrc.contains("Automation.SystemBoost.restoreSync(")
                && mSrc.contains("Automation.SystemBoost.PREF_ENABLED")
                && mSrc.contains("Automation.SystemBoost.restoreSync(")
                : "SystemBoost must be wired into Boost, Restore (Stop/Close/Exit), and Settings toggle";
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60 : "PUBG Flash must remain clamped to 60 in v2.16.0";
            assert AppGuard.Spec.PINNED_CERT_SHA256.equals(
                "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245");

            // 33. v2.13.0 Diagnostik & Kesehatan (No. 91, 98, 99, 103, 128, 137, 139)
            // (A) Status thermal sistem (No. 98): pemetaan label/warna + segmen HUD/panel jujur
            assert SysStats.Thermal.labelForStatus(0).equals("Normal");
            assert SysStats.Thermal.labelForStatus(1).equals("Ringan");
            assert SysStats.Thermal.labelForStatus(2).equals("Sedang");
            assert SysStats.Thermal.labelForStatus(3).equals("Berat");
            assert SysStats.Thermal.labelForStatus(4).equals("Kritis");
            assert SysStats.Thermal.labelForStatus(5).equals("Darurat");
            assert SysStats.Thermal.labelForStatus(6).equals("Mati");
            assert SysStats.Thermal.labelForStatus(-1).equals("—");
            assert SysStats.Thermal.labelForStatus(99).equals("—");
            assert SysStats.Thermal.colorForStatus(-1) == ThemeSpec.TEXT_MUTED;
            assert SysStats.Thermal.colorForStatus(0) == ThemeSpec.ASH_WHITE;
            assert SysStats.Thermal.colorForStatus(1) == ThemeSpec.ACCENT_GLOW;
            assert SysStats.Thermal.colorForStatus(2) == ThemeSpec.ACCENT;
            assert SysStats.Thermal.colorForStatus(3) == SysStats.Thermal.COLOR_BAD;
            assert SysStats.Thermal.colorForStatus(6) == SysStats.Thermal.COLOR_BAD;
            assert SysStats.Thermal.formatHudSegment(2).equals("Thermal Sedang");
            assert SysStats.Thermal.formatPanelSegment(2, true).equals("Thermal: Sedang");
            assert SysStats.Thermal.formatPanelSegment(-1, false).contains("tidak didukung perangkat ini")
                : "Unsupported thermal must say so honestly, got: " + SysStats.Thermal.formatPanelSegment(-1, false);

            // (B) Gate suhu baterai (No. 128): hanya segar saat Game Mode aktif
            assert SysStats.TempGate.shouldPollTemp(true) && !SysStats.TempGate.shouldPollTemp(false);
            assert SysStats.TempGate.formatDisplayTemp(true, 36.5f, 30.0f).equals("36.5°C");
            assert SysStats.TempGate.formatDisplayTemp(false, 36.5f, 30.0f).equals("30.0°C")
                : "Outside Game Mode the frozen temp must be shown, not the live reading";
            assert SysStats.TempGate.formatDisplayTemp(false, -1f, -1f).equals("—");
            assert SysStats.TempGate.formatDisplayTemp(true, -1f, 30.0f).equals("—")
                : "Live temp unreadable during Game Mode must show dash, not a stale frozen value";

            // (C) Pengingat cabut charger 100% (No. 99): sekali per sesi pengisian
            assert Automation.FullChargeReminder.evaluate(true, true, true, 100, false)
                == Automation.FullChargeReminder.ACTION_ALERT;
            assert Automation.FullChargeReminder.evaluate(true, true, true, 100, true)
                == Automation.FullChargeReminder.ACTION_NOOP
                : "Already alerted in this charge session must not alert again";
            assert Automation.FullChargeReminder.evaluate(true, true, false, 100, false)
                == Automation.FullChargeReminder.ACTION_RESET;
            assert Automation.FullChargeReminder.evaluate(true, true, true, 99, false)
                == Automation.FullChargeReminder.ACTION_RESET;
            assert Automation.FullChargeReminder.evaluate(false, true, true, 100, false)
                == Automation.FullChargeReminder.ACTION_NOOP;
            assert Automation.FullChargeReminder.evaluate(true, false, true, 100, false)
                == Automation.FullChargeReminder.ACTION_NOOP
                : "Reminder must only fire while Game Mode is active";
            assert Automation.FullChargeReminder.formatStatus(false, true, true, 100).equals("Nonaktif");
            Automation.FullChargeReminder.resetSession();
            assert Automation.FullChargeReminder.checkAndMarkOnce(true, true, true, 100);
            assert !Automation.FullChargeReminder.checkAndMarkOnce(true, true, true, 100)
                : "Shared once-per-session state must fire exactly once";
            assert !Automation.FullChargeReminder.checkAndMarkOnce(true, true, false, 100);
            assert Automation.FullChargeReminder.checkAndMarkOnce(true, true, true, 100)
                : "Unplugging must reset the once-per-session state";

            // (D) Guard pemulihan-ganda crash (No. 103)
            Automation.CrashRecovery.Guard crashGuardTest = new Automation.CrashRecovery.Guard();
            assert !crashGuardTest.isRestored();
            assert crashGuardTest.tryAcquire();
            assert crashGuardTest.isRestored();
            assert !crashGuardTest.tryAcquire() : "Crash recovery must not run twice in one game session";
            crashGuardTest.arm();
            assert !crashGuardTest.isRestored() && crashGuardTest.tryAcquire() : "Arming must allow exactly one recovery again";

            // (E) Hapus cache internal mingguan (No. 137): kunci tanggal + format + pembersihan aman
            assert Automation.WeeklyCacheClean.parseDateKeyToEpochDay("2026-12-10") > 0L;
            assert Automation.WeeklyCacheClean.parseDateKeyToEpochDay("bad") == -1L;
            assert Automation.WeeklyCacheClean.parseDateKeyToEpochDay("2026-13-40") == -1L;
            assert Automation.WeeklyCacheClean.parseDateKeyToEpochDay(null) == -1L;
            assert !Automation.WeeklyCacheClean.shouldRunWeekly(false, "", "2026-12-10");
            assert Automation.WeeklyCacheClean.shouldRunWeekly(true, "", "2026-12-10");
            assert Automation.WeeklyCacheClean.shouldRunWeekly(true, "2026-12-03", "2026-12-10")
                : "7 days after last run must run again";
            assert !Automation.WeeklyCacheClean.shouldRunWeekly(true, "2026-12-04", "2026-12-10")
                : "6 days after last run must not run yet";
            assert Automation.WeeklyCacheClean.shouldRunWeekly(true, "bad-date", "2026-12-10");
            assert Automation.WeeklyCacheClean.formatBytesFreed(500L).equals("500 B");
            assert Automation.WeeklyCacheClean.formatBytesFreed(2048L).equals("2.0 KB");
            assert Automation.WeeklyCacheClean.formatBytesFreed(3L * 1024L * 1024L).equals("3.00 MB");
            java.nio.file.Path tmpCache = java.nio.file.Files.createTempDirectory("lx-cache-test");
            java.io.File oldFile = new java.io.File(tmpCache.toFile(), "old.tmp");
            java.io.File newFile = new java.io.File(tmpCache.toFile(), "new.tmp");
            java.nio.file.Files.write(oldFile.toPath(), "old-data".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            java.nio.file.Files.write(newFile.toPath(), "new-data".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            long nowMs = System.currentTimeMillis();
            oldFile.setLastModified(nowMs - 8L * 24L * 60L * 60L * 1000L);
            newFile.setLastModified(nowMs);
            java.io.File dbDir = new java.io.File(tmpCache.toFile(), "databases");
            dbDir.mkdir();
            java.io.File dbFile = new java.io.File(dbDir, "keep.db");
            java.nio.file.Files.write(dbFile.toPath(), "db".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            dbFile.setLastModified(nowMs - 30L * 24L * 60L * 60L * 1000L);
            Automation.WeeklyCacheClean.CleanStats cs = Automation.WeeklyCacheClean.cleanOldFilesInDir(
                tmpCache.toFile(), nowMs, Automation.WeeklyCacheClean.MAX_AGE_MS);
            assert cs.deletedFiles == 1 && cs.freedBytes == 8L
                : "Only the >7d file must be deleted, got deleted=" + cs.deletedFiles + " freed=" + cs.freedBytes;
            assert !oldFile.exists() && newFile.exists() && dbFile.exists()
                : "Weekly cache clean must never touch fresh files, databases/ or shared_prefs/";
            newFile.delete();
            dbFile.delete();
            dbDir.delete();
            tmpCache.toFile().delete();

            // (F) Info APK & RAM sendiri (No. 139): formatter jujur
            assert SysStats.AppSelfInfo.formatApkSizeBytes(0L).equals("—");
            assert SysStats.AppSelfInfo.formatApkSizeBytes(512L).equals("0.5 KB");
            assert SysStats.AppSelfInfo.formatApkSizeBytes(9_500_000L).contains("MB");
            assert SysStats.AppSelfInfo.formatPssKb(0).equals("—");
            assert SysStats.AppSelfInfo.formatPssKb(2048).equals("2.0 MB");
            assert SysStats.AppSelfInfo.formatVersion("2.13.0", 28).equals("2.13.0 (versionCode 28)");
            assert SysStats.AppSelfInfo.formatVersion("", 0).equals("—");

            // (G) Tes Live Terpadu (No. 91): status awal + evaluator MediaProjection/Audio jujur
            java.util.List<SecurityCenter.LiveCheck.Item> untested = SecurityCenter.LiveCheck.initialUntestedItems();
            assert untested.size() == 7 : "Live test must cover exactly 7 checks (DND check removed in v2.16), got " + untested.size();
            for (SecurityCenter.LiveCheck.Item it : untested) {
                assert SecurityCenter.LiveCheck.STATUS_UNTESTED.equals(it.status);
            }
            SecurityCenter.LiveCheck.Item mpOn = SecurityCenter.LiveCheck.evaluateMediaProjection(true);
            assert SecurityCenter.LiveCheck.STATUS_PASS.equals(mpOn.status);
            SecurityCenter.LiveCheck.Item mpOff = SecurityCenter.LiveCheck.evaluateMediaProjection(false);
            assert SecurityCenter.LiveCheck.STATUS_UNTESTED.equals(mpOff.status)
                && SecurityCenter.LiveCheck.FIX_TOOLS.equals(mpOff.fixAction);
            SecurityCenter.LiveCheck.Item auOld = SecurityCenter.LiveCheck.evaluateAudioCapture(
                28, true, true, null, "", "");
            assert SecurityCenter.LiveCheck.STATUS_UNAVAILABLE.equals(auOld.status);
            SecurityCenter.LiveCheck.Item auNoPerm = SecurityCenter.LiveCheck.evaluateAudioCapture(
                29, false, false, null, "", "");
            assert SecurityCenter.LiveCheck.STATUS_FAIL.equals(auNoPerm.status)
                && SecurityCenter.LiveCheck.FIX_AUDIO_PERM.equals(auNoPerm.fixAction);
            SecurityCenter.LiveCheck.Item auNoProj = SecurityCenter.LiveCheck.evaluateAudioCapture(
                29, true, false, null, "", "");
            assert SecurityCenter.LiveCheck.STATUS_UNTESTED.equals(auNoProj.status)
                && SecurityCenter.LiveCheck.FIX_CALIBRATE.equals(auNoProj.fixAction);
            SecurityCenter.LiveCheck.Item auOk = SecurityCenter.LiveCheck.evaluateAudioCapture(
                29, true, true, "ok", "Kuat", "");
            assert SecurityCenter.LiveCheck.STATUS_PASS.equals(auOk.status)
                && auOk.detail.contains("Audio terdengar");
            SecurityCenter.LiveCheck.Item auSilent = SecurityCenter.LiveCheck.evaluateAudioCapture(
                29, true, true, "silent", "", "");
            assert SecurityCenter.LiveCheck.STATUS_FAIL.equals(auSilent.status)
                && auSilent.detail.contains("tidak mengizinkan tangkap audio");
            SecurityCenter.LiveCheck.Item auErr = SecurityCenter.LiveCheck.evaluateAudioCapture(
                29, true, true, "error", "", "boom");
            assert SecurityCenter.LiveCheck.STATUS_FAIL.equals(auErr.status) && auErr.detail.contains("boom");

            // (H) Wiring v2.13: UI + OverlayService + FeatureGuide + Strings + versi
            assert mSrc.contains("runLiveTestAll()") && mSrc.contains("refreshFullChargeUi()")
                && mSrc.contains("refreshWeeklyCacheUi()") && mSrc.contains("evaluateWeeklyCacheLive()")
                && mSrc.contains("SysStats.TempGate.formatDisplayTemp")
                && mSrc.contains("Automation.FullChargeReminder.PREF_ENABLED")
                && mSrc.contains("Automation.WeeklyCacheClean.PREF_ENABLED")
                && mSrc.contains("SysStats.AppSelfInfo.CARD_TITLE") && mSrc.contains("frozenTempC")
                && mSrc.contains("LingXuan v2.21.0")
                : "MainActivity must wire Live Test, 100% reminder, weekly cache, temp gate, and About self-info";
            assert ovSrc.contains("SysStats.Thermal.formatHudSegment")
                && ovSrc.contains("SysStats.Thermal.formatPanelSegment")
                && ovSrc.contains("checkFullChargeReminder(")
                && ovSrc.contains("Automation.CrashRecovery.Guard")
                && ovSrc.contains("crashGuard.tryAcquire()")
                && ovSrc.contains("Automation.CrashRecovery.LOG_MESSAGE")
                && ovSrc.contains("SysStats.TempGate.formatDisplayTemp")
                : "OverlayService must show thermal in HUD/panel, check 100% reminder, and crash-restore";
            assert FeatureGuide.ALL.size() == 77 : "FeatureGuide must have 77 entries in v2.18, got " + FeatureGuide.ALL.size();
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_UTAMA) == 20;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_ALAT) == 15;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_OTOMATISASI) == 21;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_STATISTIK) == 10;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_KEAMANAN) == 5;
            assert Strings.translate("Tes Live Terpadu", "en").equals("Integrated Live Test");
            assert Strings.translate("Aplikasi LingXuan", "en").equals("LingXuan App");
            assert NetworkTools.UpdateCheck.INSTALLED_VERSION.equals("2.21.0")
                && NetworkTools.UpdateCheck.INSTALLED_VERSION_CODE == 36;

            // 34. v2.15.0 Launcher, Profil & Statistik (No. 105, 107, 108, 111, 115, 118, 124)
            // (A) Pemakaian data per game (No. 105): format + label jujur
            assert SysStats.GameDataUsage.formatDataBytes(-1L).equals("—");
            assert SysStats.GameDataUsage.formatDataBytes(0L).equals("0 B");
            assert SysStats.GameDataUsage.formatDataBytes(512L).equals("512 B");
            assert SysStats.GameDataUsage.formatDataBytes(2048L).equals("2.0 KB");
            assert SysStats.GameDataUsage.formatDataBytes(3L * 1024L * 1024L).equals("3.0 MB");
            assert SysStats.GameDataUsage.formatDataBytes(5L * 1024L * 1024L * 1024L).equals("5.00 GB");
            assert SysStats.GameDataUsage.HONEST_LABEL.equals("Data sejak HP dinyalakan")
                : "Data usage label must say since boot, never monthly or forever";

            // (B) Ukuran game (No. 115): format + label Total / APK saja
            assert SysStats.GameSize.formatGameSizeBytes(-1L).equals("—");
            assert SysStats.GameSize.formatGameSizeBytes(2L * 1024L * 1024L).equals("2.0 MB");
            assert SysStats.GameSize.formatSizeLine(2L * 1024L * 1024L, true).equals("2.0 MB (Total)");
            assert SysStats.GameSize.formatSizeLine(512L * 1024L, false).equals("512.0 KB (APK saja)");
            assert SysStats.GameSize.formatSizeLine(-1L, false).equals("—");

            // (C) Label dukungan 120fps (No. 118): Flash selalu 60, 7 game resmi 120, sisanya tanpa label
            assert Games.fpsSupportLabel("com.tencent.igfit").equals("60 FPS")
                : "PUBG Flash must be labelled 60 FPS";
            assert Games.fpsSupportLabel("com.tencent.ig").equals("120 FPS");
            assert Games.fpsSupportLabel("com.mobile.legends").equals("120 FPS");
            assert Games.fpsSupportLabel("com.activision.callofduty.shooter").equals("120 FPS");
            assert Games.fpsSupportLabel("com.dts.freefiremax").equals("120 FPS");
            assert Games.fpsSupportLabel("com.levelinfinite.sgameGlobal").equals("120 FPS");
            assert Games.fpsSupportLabel("com.garena.game.df").equals("120 FPS");
            assert Games.fpsSupportLabel("com.netease.newspike").equals("120 FPS");
            assert Games.fpsSupportLabel("com.tencent.iglite").equals("")
                : "Lite must have no 120fps label (never guessed)";
            assert Games.fpsSupportLabel("com.miHoYo.GenshinImpact").equals("");
            assert Games.fpsSupportLabel("com.roblox.client").equals("");
            assert Games.fpsSupportLabel("com.dts.freefireth").equals("");
            assert Games.fpsSupportLabel("com.example.customgame").equals("");
            assert Games.fpsSupportLabel(null).equals("");

            // (D) Bagikan / impor profil kustom (No. 107): format + parse ketat + clamp
            java.util.List<Games.Profile> exportProfiles = new java.util.ArrayList<Games.Profile>();
            exportProfiles.add(CustomProfiles.Spec.buildProfile(1, "HematKu", 60, 100));
            exportProfiles.add(CustomProfiles.Spec.buildProfile(2, "Balap", 120, 255));
            String exported = CustomProfiles.Share.formatExport(exportProfiles);
            assert exported.startsWith(CustomProfiles.Share.FILE_HEADER + "\n");
            assert exported.contains("HematKu\t60\t100") : "Export must write name, Hz, brightness per profile, got: " + exported;
            assert exported.contains("Balap\t120\t255");
            CustomProfiles.Share.ImportResult impOk = CustomProfiles.Share.parseImport(exported);
            assert impOk.errors.isEmpty() : "Round-trip export must parse cleanly, got: " + impOk.errors;
            assert impOk.profiles.size() == 2;
            assert impOk.profiles.get(0).name.equals("HematKu") && impOk.profiles.get(0).hz == 60
                && impOk.profiles.get(0).brightness == 100;
            CustomProfiles.Share.ImportResult impBadHeader = CustomProfiles.Share.parseImport("bukan header\nA\t90\t180\n");
            assert impBadHeader.profiles.isEmpty() && !impBadHeader.errors.isEmpty()
                : "Wrong header must reject the whole file";
            CustomProfiles.Share.ImportResult impEmpty = CustomProfiles.Share.parseImport("");
            assert impEmpty.profiles.isEmpty() && !impEmpty.errors.isEmpty();
            CustomProfiles.Share.ImportResult impMixed = CustomProfiles.Share.parseImport(
                CustomProfiles.Share.FILE_HEADER + "\nBagus\t90\t180\nRusak\tbukanangka\t180\n\t90\t180\nNamaProfilKustomYangTerlaluPanjangSekali\t120\t255\n");
            assert impMixed.profiles.size() == 1 : "Only the valid line must import, got " + impMixed.profiles.size();
            assert impMixed.profiles.get(0).name.equals("Bagus");
            assert impMixed.errors.size() == 3 : "Three bad lines must each report an error, got " + impMixed.errors.size();
            CustomProfiles.Share.ImportResult impClamp = CustomProfiles.Share.parseImport(
                CustomProfiles.Share.FILE_HEADER + "\nClamp\t77\t999\n");
            assert impClamp.profiles.size() == 1;
            assert impClamp.profiles.get(0).hz == 90 : "Hz 77 must clamp to nearest 90, got " + impClamp.profiles.get(0).hz;
            assert impClamp.profiles.get(0).brightness == 255 : "Brightness 999 must clamp to 255";

            // (E) Game lama tidak dimainkan (No. 108): ambang 30 hari
            long dayMs = 24L * 60L * 60L * 1000L;
            long tNow = System.currentTimeMillis();
            assert GameStats.StaleGames.isStale(0L, tNow) : "Never played must be stale";
            assert !GameStats.StaleGames.isStale(tNow - 29L * dayMs, tNow);
            assert GameStats.StaleGames.isStale(tNow - 31L * dayMs, tNow);
            assert GameStats.StaleGames.daysSince(0L, tNow) == -1L;
            assert GameStats.StaleGames.daysSince(tNow - 5L * dayMs, tNow) == 5L;
            assert GameStats.StaleGames.formatStaleLine(0L, tNow).equals("Belum pernah dimainkan");
            assert GameStats.StaleGames.formatStaleLine(tNow - 5L * dayMs, tNow).contains("5 hari lalu");
            assert !GameStats.StaleGames.isStale(tNow, 0L) : "Invalid now must never be stale";

            // (F) Pencapaian pribadi (No. 111): ambang + progres jujur
            assert GameStats.Milestones.ALL.length == 9 : "Must define exactly 9 milestones";
            assert GameStats.Milestones.isUnlocked("hours_10", 600L, 0, -1, 0L, 0);
            assert !GameStats.Milestones.isUnlocked("hours_10", 599L, 0, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("hours_50", 3000L, 0, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("hours_100", 6000L, 0, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("sessions_10", 0L, 10, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("sessions_50", 0L, 50, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("sessions_100", 0L, 100, -1, 0L, 0);
            assert GameStats.Milestones.isUnlocked("fps_55", 0L, 0, 55, 0L, 0);
            assert !GameStats.Milestones.isUnlocked("fps_55", 0L, 0, 54, 0L, 0);
            assert !GameStats.Milestones.isUnlocked("fps_55", 0L, 0, -1, 0L, 0)
                : "No recorded FPS must not unlock the FPS milestone";
            assert GameStats.Milestones.isUnlocked("longest_2h", 0L, 0, -1, 2L * 60L * 60L * 1000L, 0);
            assert !GameStats.Milestones.isUnlocked("longest_2h", 0L, 0, -1, 2L * 60L * 60L * 1000L - 1L, 0);
            assert GameStats.Milestones.isUnlocked("games_5", 0L, 0, -1, 0L, 5);
            assert !GameStats.Milestones.isUnlocked("games_5", 0L, 0, -1, 0L, 4);
            assert !GameStats.Milestones.isUnlocked("unknown_id", 99999L, 999, 120, 99999999L, 99);
            assert GameStats.Milestones.formatProgress("hours_10", 450L, 0, -1, 0L, 0).equals("7j 30m / 10 jam");
            assert GameStats.Milestones.formatProgress("sessions_10", 0L, 7, -1, 0L, 0).equals("7 / 10 sesi");
            assert GameStats.Milestones.formatProgress("fps_55", 0L, 0, -1, 0L, 0).contains("belum ada sesi");
            assert GameStats.Milestones.formatProgress("fps_55", 0L, 0, 40, 0L, 0).equals("40 / 55 FPS");
            assert GameStats.Milestones.formatProgress("games_5", 0L, 0, -1, 0L, 3).equals("3 / 5 game");
            assert GameStats.Milestones.unlockKey("hours_10").equals("milestone_unlocked_hours_10");

            // (G) Hapus statistik lama (No. 124): ambang 90 hari + kunci tanggal mingguan
            assert GameStats.StatsPrune.PRUNE_AGE_DAYS == 90;
            assert !GameStats.StatsPrune.isGameStatsStale(0L, tNow)
                : "Never-played game has no stats to prune";
            assert !GameStats.StatsPrune.isGameStatsStale(tNow - 89L * dayMs, tNow);
            assert GameStats.StatsPrune.isGameStatsStale(tNow - 91L * dayMs, tNow);
            assert !GameStats.StatsPrune.isSummaryStale(0L, tNow)
                : "Summary without a recorded date must be kept, not guessed stale";
            assert GameStats.StatsPrune.isSummaryStale(tNow - 91L * dayMs, tNow);
            assert !GameStats.StatsPrune.isSummaryStale(tNow - 10L * dayMs, tNow);
            assert Automation.StatsPrune.INTERVAL_DAYS == 7;
            assert !Automation.WeeklyCacheClean.shouldRunWeekly(false, "", "2026-12-10");

            // (H) Wiring v2.14: UI + OverlayService + FeatureGuide + Strings + versi
            assert mSrc.contains("launcherSortSpinner") && mSrc.contains("launcherSortMode")
                && mSrc.contains("refreshStaleGamesUi()") && mSrc.contains("refreshMilestonesUi()")
                && mSrc.contains("refreshStatsPruneUi()") && mSrc.contains("evaluateStatsPruneLive()")
                && mSrc.contains("exportCustomProfiles()") && mSrc.contains("importCustomProfiles()")
                && mSrc.contains("REQ_IMPORT_PROFILE") && mSrc.contains("importProfilesFromUri(")
                && mSrc.contains("Games.fpsSupportLabel") && mSrc.contains("SysStats.GameSize.queryGameSize")
                && mSrc.contains("SysStats.GameDataUsage.readGameDataBytes")
                && mSrc.contains("Automation.StatsPrune.PREF_ENABLED")
                && mSrc.contains("LingXuan v2.21.0")
                : "MainActivity must wire launcher sort, stale games, milestones, stats prune, and profile share/import";
            assert ovSrc.contains("PREF_BEST_AVG_FPS") && ovSrc.contains("PREF_LONGEST_SESSION_MS")
                && ovSrc.contains("PREF_LAST_SESSION_MS")
                : "OverlayService must record best FPS, longest session, and summary date at session finalize";
            assert Strings.translate("Bagikan Profil Kustom", "en").equals("Share Custom Profiles");
            assert Strings.translate("Impor Profil Kustom", "en").equals("Import Custom Profiles");
            assert Strings.translate("Game Lama Tidak Dimainkan", "en").equals("Games Not Played in a While");
            assert Strings.translate("Pencapaian Pribadi", "en").equals("Personal Achievements");
            assert Strings.translate("Ukuran Game di Launcher", "en").equals("Game Size in Launcher");
            assert Strings.translate("Pemakaian Data per Game", "en").equals("Data Usage per Game");
            assert Strings.translate("Label Dukungan 120fps per Game", "en").equals("120fps Support Label per Game");
            assert Strings.translate("Hapus Statistik Lama Otomatis", "en").equals("Auto-Clear Old Statistics");
            String guideText = FeatureGuide.allTextCombined();
            assert !guideText.contains("—") : "FeatureGuide text must not contain em dash (antislop R-02)";
            assert !guideText.contains("!") : "FeatureGuide text must not contain exclamation marks";
            assert !guideText.contains("bypass hardware") || guideText.contains("bukan bypass hardware")
                : "FeatureGuide must never claim bypass hardware";
            assert !guideText.contains("anti-ban") && !guideText.contains("100% aman")
                && !guideText.contains("membedakan musuh")
                : "FeatureGuide must never contain forbidden claims";
            assert !guideText.contains("Deteksi AI") && !guideText.contains("Deteksi Musuh")
                : "No user-facing Deteksi AI strings allowed";

            // 35. v2.15.0 Panel & Otomatisasi (No. 101, 106, 114, 117, 119, 120, 125)
            // (A) Warna FPS di HUD & Panel (No. 117): ambang 55 / 30
            assert GameStats.FpsColor.level(-1) == GameStats.FpsColor.LEVEL_UNKNOWN;
            assert GameStats.FpsColor.level(0) == GameStats.FpsColor.LEVEL_BAD;
            assert GameStats.FpsColor.level(29) == GameStats.FpsColor.LEVEL_BAD;
            assert GameStats.FpsColor.level(30) == GameStats.FpsColor.LEVEL_MEDIUM;
            assert GameStats.FpsColor.level(54) == GameStats.FpsColor.LEVEL_MEDIUM;
            assert GameStats.FpsColor.level(55) == GameStats.FpsColor.LEVEL_GOOD;
            assert GameStats.FpsColor.level(120) == GameStats.FpsColor.LEVEL_GOOD;
            assert GameStats.FpsColor.colorForFps(60) == GameStats.FpsColor.COLOR_GOOD;
            assert GameStats.FpsColor.colorForFps(40) == GameStats.FpsColor.COLOR_MEDIUM;
            assert GameStats.FpsColor.colorForFps(10) == GameStats.FpsColor.COLOR_BAD;
            assert GameStats.FpsColor.colorForFps(-1) == GameStats.FpsColor.COLOR_MEDIUM
                : "Unknown FPS must fall back to the medium (ash) color, never red";
            assert GameStats.FpsColor.COLOR_BAD == 0xFFB04A3A;

            // (B) Status koneksi (No. 119): level sinyal, parsing /proc/net/wireless, transport, format
            assert SysStats.ConnStatus.levelForLinkQuality(-1) == SysStats.ConnStatus.SIGNAL_UNKNOWN;
            assert SysStats.ConnStatus.levelForLinkQuality(0) == SysStats.ConnStatus.SIGNAL_WEAK;
            assert SysStats.ConnStatus.levelForLinkQuality(24) == SysStats.ConnStatus.SIGNAL_WEAK;
            assert SysStats.ConnStatus.levelForLinkQuality(25) == SysStats.ConnStatus.SIGNAL_MEDIUM;
            assert SysStats.ConnStatus.levelForLinkQuality(44) == SysStats.ConnStatus.SIGNAL_MEDIUM;
            assert SysStats.ConnStatus.levelForLinkQuality(45) == SysStats.ConnStatus.SIGNAL_STRONG;
            assert SysStats.ConnStatus.levelForLinkQuality(70) == SysStats.ConnStatus.SIGNAL_STRONG;
            String wirelessSample = "Inter-| sta-|   Quality        |   Discarded packets               | Missed | WE\n"
                + " face | tus | link level noise |  nwid  crypt   frag  retry   misc | beacon | 22\n"
                + "wlan0: 0000   60.  -42.  -256        0      0      0      0      0        0\n";
            assert SysStats.ConnStatus.parseWirelessQuality(wirelessSample) == 60;
            assert SysStats.ConnStatus.parseWirelessQuality("") == -1;
            assert SysStats.ConnStatus.parseWirelessQuality(null) == -1;
            assert SysStats.ConnStatus.parseWirelessQuality("wlan0: 0000   70.  -40.  -256        0      0      0      0      0        0\n") == 70;
            assert SysStats.ConnStatus.parseWirelessQuality("rmnet_data0: 0000   60.  -42.  -256        0      0      0      0      0        0\n") == -1
                : "Only wlan interfaces carry WiFi link quality";
            java.util.Set<String> noIfaces = new java.util.HashSet<String>();
            assert SysStats.ConnStatus.detectTransport(noIfaces) == SysStats.ConnStatus.TYPE_OFFLINE;
            assert SysStats.ConnStatus.detectTransport(null) == SysStats.ConnStatus.TYPE_OFFLINE;
            java.util.Set<String> wifiIfaces = new java.util.HashSet<String>();
            wifiIfaces.add("wlan0");
            assert SysStats.ConnStatus.detectTransport(wifiIfaces) == SysStats.ConnStatus.TYPE_WIFI;
            java.util.Set<String> cellIfaces = new java.util.HashSet<String>();
            cellIfaces.add("rmnet_data0");
            assert SysStats.ConnStatus.detectTransport(cellIfaces) == SysStats.ConnStatus.TYPE_CELLULAR;
            java.util.Set<String> ethIfaces = new java.util.HashSet<String>();
            ethIfaces.add("eth0");
            assert SysStats.ConnStatus.detectTransport(ethIfaces) == SysStats.ConnStatus.TYPE_ETHERNET;
            java.util.Set<String> mixedIfaces = new java.util.HashSet<String>();
            mixedIfaces.add("rmnet_data0");
            mixedIfaces.add("wlan0");
            assert SysStats.ConnStatus.detectTransport(mixedIfaces) == SysStats.ConnStatus.TYPE_WIFI
                : "WiFi must win when both WiFi and cellular are up";
            assert SysStats.ConnStatus.formatStatus(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_WIFI, SysStats.ConnStatus.SIGNAL_STRONG)).equals("WiFi · Sinyal Kuat");
            assert SysStats.ConnStatus.formatStatus(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_WIFI, SysStats.ConnStatus.SIGNAL_UNKNOWN)).equals("WiFi");
            assert SysStats.ConnStatus.formatStatus(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_CELLULAR, SysStats.ConnStatus.SIGNAL_UNKNOWN)).equals("Data Seluler");
            assert SysStats.ConnStatus.formatStatus(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_ETHERNET, SysStats.ConnStatus.SIGNAL_UNKNOWN)).equals("Ethernet");
            assert SysStats.ConnStatus.formatStatus(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_OFFLINE, SysStats.ConnStatus.SIGNAL_UNKNOWN)).equals("Offline");
            assert SysStats.ConnStatus.formatStatus(null).equals("—");
            assert SysStats.ConnStatus.formatShortHud(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_WIFI, SysStats.ConnStatus.SIGNAL_WEAK)).equals("WiFi Lemah");
            assert SysStats.ConnStatus.formatShortHud(new SysStats.ConnStatus.Status(SysStats.ConnStatus.TYPE_CELLULAR, SysStats.ConnStatus.SIGNAL_UNKNOWN)).equals("Data");
            assert SysStats.ConnStatus.formatShortHud(null).equals("—");

            // (C) Ikuti Penghemat Data sistem (No. 106): matriks evaluasi murni
            assert Automation.SystemDataSaver.evaluate(true, true, true, true, false, false) == Automation.SystemDataSaver.ACTION_APPLY;
            assert Automation.SystemDataSaver.evaluate(true, false, true, false, true, false) == Automation.SystemDataSaver.ACTION_RESTORE;
            assert Automation.SystemDataSaver.evaluate(true, false, true, true, true, false) == Automation.SystemDataSaver.ACTION_RELEASE
                : "Applied + system off + manual on + GM active must release to manual ownership, not restore";
            assert Automation.SystemDataSaver.evaluate(true, true, false, true, true, false) == Automation.SystemDataSaver.ACTION_RELEASE
                : "Applied + Game Mode inactive must release, restore is Stop Booster's job";
            assert Automation.SystemDataSaver.evaluate(true, true, true, true, false, true) == Automation.SystemDataSaver.ACTION_NONE
                : "Manual hold must freeze the follower";
            assert Automation.SystemDataSaver.evaluate(false, true, true, true, false, false) == Automation.SystemDataSaver.ACTION_NONE;
            assert Automation.SystemDataSaver.evaluate(true, false, true, true, false, false) == Automation.SystemDataSaver.ACTION_NONE;
            assert Automation.SystemDataSaver.evaluate(true, true, false, true, false, false) == Automation.SystemDataSaver.ACTION_NONE;
            assert Automation.SystemDataSaver.evaluateAndApplySync(null) == null;
            assert Automation.SystemDataSaver.onManualToggleSync(null, true) == null;
            assert Automation.SystemDataSaver.formatStatus(false, true, false, false).startsWith("Nonaktif");
            assert Automation.SystemDataSaver.formatStatus(true, true, true, false).contains("blokir sistem aktif");
            assert Automation.SystemDataSaver.formatStatus(true, false, false, true).contains("pilihan manual dihormati");

            // (D) Filter + prune riwayat notifikasi (No. 101, 125): izinkan, saring, hapus lama, format v1
            java.util.Set<String> allowedPkgs = new java.util.HashSet<String>();
            allowedPkgs.add("com.whatsapp");
            assert GameNotificationListener.NotifFilter.isAllowed("com.whatsapp", allowedPkgs);
            assert !GameNotificationListener.NotifFilter.isAllowed("com.discord", allowedPkgs);
            assert !GameNotificationListener.NotifFilter.isAllowed("com.whatsapp", null);
            assert !GameNotificationListener.NotifFilter.isAllowed("", allowedPkgs);
            assert !GameNotificationListener.NotifFilter.isAllowed(null, allowedPkgs);
            assert GameNotificationListener.NotifFilter.formatAllowedSummary(0).equals("Diizinkan: belum ada aplikasi");
            assert GameNotificationListener.NotifFilter.formatAllowedSummary(1).equals("Diizinkan: 1 aplikasi");
            assert GameNotificationListener.NotifFilter.formatAllowedSummary(3).equals("Diizinkan: 3 aplikasi");
            java.util.List<GameNotificationListener.Spec.Entry> notifEntries =
                new java.util.ArrayList<GameNotificationListener.Spec.Entry>();
            notifEntries = GameNotificationListener.Spec.addEntry(notifEntries, "WhatsApp", tNow, "com.whatsapp");
            notifEntries = GameNotificationListener.Spec.addEntry(notifEntries, "Discord", tNow - 1000L, "com.discord");
            notifEntries = GameNotificationListener.Spec.addEntry(notifEntries, "Lama", tNow - 10L * dayMs, "com.whatsapp");
            java.util.List<GameNotificationListener.Spec.Entry> filtered =
                GameNotificationListener.NotifFilter.filterEntries(notifEntries, allowedPkgs);
            assert filtered.size() == 2 : "Only allowed packages must pass the filter, got " + filtered.size();
            boolean sawWa = false;
            boolean sawLama = false;
            for (GameNotificationListener.Spec.Entry fe : filtered) {
                if ("WhatsApp".equals(fe.appName)) sawWa = true;
                if ("Lama".equals(fe.appName)) sawLama = true;
            }
            assert sawWa && sawLama;
            assert GameNotificationListener.NotifFilter.filterEntries(notifEntries, null).isEmpty();
            assert GameNotificationListener.NotifFilter.filterEntries(notifEntries, new java.util.HashSet<String>()).isEmpty();
            long pruneCutoff = tNow - Automation.NotifHistoryPrune.PRUNE_AGE_MS;
            assert GameNotificationListener.NotifFilter.countOlderThan(notifEntries, pruneCutoff) == 1;
            java.util.List<GameNotificationListener.Spec.Entry> kept =
                GameNotificationListener.NotifFilter.pruneOlderThan(notifEntries, pruneCutoff);
            assert kept.size() == 2;
            assert GameNotificationListener.NotifFilter.countOlderThan(kept, pruneCutoff) == 0;
            assert Automation.NotifHistoryPrune.INTERVAL_DAYS == 7;
            assert Automation.NotifHistoryPrune.PRUNE_AGE_DAYS == 7;
            assert Automation.NotifHistoryPrune.evaluateSync(null) == null;
            // Kompatibilitas format v1 (tanpa paket) tetap terbaca, paket kosong
            java.util.List<GameNotificationListener.Spec.Entry> v1Entries =
                GameNotificationListener.Spec.parse("1000|AppLama\n2000|AppLama2\n");
            assert v1Entries.size() == 2;
            assert v1Entries.get(0).pkg.equals("") : "v1 entries must parse with empty pkg";
            assert v1Entries.get(0).timeMs == 1000L && v1Entries.get(0).appName.equals("AppLama");
            assert GameNotificationListener.NotifFilter.filterEntries(v1Entries, allowedPkgs).isEmpty()
                : "v1 entries without a known package must never pass the filter";
            java.util.List<GameNotificationListener.Spec.Entry> v2Entries =
                GameNotificationListener.Spec.parse("1000|WhatsApp|com.whatsapp\n");
            assert v2Entries.size() == 1 && v2Entries.get(0).pkg.equals("com.whatsapp");
            assert GameNotificationListener.Spec.serialize(v2Entries).equals("1000|WhatsApp|com.whatsapp");
            assert GameNotificationListener.Spec.serialize(v1Entries).equals("1000|AppLama\n2000|AppLama2");

            // (E) Cek update otomatis mingguan (No. 114): URL kosong tetap diam
            assert Automation.AutoUpdateCheck.INTERVAL_DAYS == 7;
            assert NetworkTools.UpdateCheck.VERSION_CHECK_URL == null
                || NetworkTools.UpdateCheck.VERSION_CHECK_URL.trim().isEmpty()
                : "No update URL published yet, the weekly check must stay silent";
            assert Automation.AutoUpdateCheck.evaluateSync(null) == null;
            assert Automation.WeeklyCacheClean.shouldRunWeekly(true, "", "2026-12-10");
            assert !Automation.WeeklyCacheClean.shouldRunWeekly(true, "2026-12-10", "2026-12-10");
            assert Automation.WeeklyCacheClean.shouldRunWeekly(true, "2026-12-03", "2026-12-10");

            // (F) Wiring v2.15: UI + OverlayService + FeatureGuide + Strings + versi
            assert mSrc.contains("refreshSysDataSaverUi()") && mSrc.contains("evaluateSystemDataSaverLive()")
                && mSrc.contains("refreshAutoUpdateCheckUi()") && mSrc.contains("evaluateAutoUpdateCheckLive()")
                && mSrc.contains("refreshNotifPruneUi()") && mSrc.contains("evaluateNotifPruneLive()")
                && mSrc.contains("refreshNotifFilterUi()") && mSrc.contains("rebuildNotifFilterList()")
                && mSrc.contains("refreshUpdateBanner()") && mSrc.contains("restrictReceiver")
                && mSrc.contains("Automation.SystemDataSaver.onManualToggleSync")
                && mSrc.contains("Automation.AutoUpdateCheck.PREF_LATEST_KNOWN")
                && mSrc.contains("GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS")
                && mSrc.contains("LingXuan v2.21.0")
                : "MainActivity must wire system data saver, weekly update check, notif filter, prune, and update banner";
            assert ovSrc.contains("PREF_MINIMAL_MODE") && ovSrc.contains("BTN_MINIMAL")
                && ovSrc.contains("GameStats.FpsColor.colorForFps") && ovSrc.contains("minimalToggleBtn")
                && ovSrc.contains("panelNotifFilterView") && ovSrc.contains("refreshPanelNotifFilterUi()")
                && ovSrc.contains("SysStats.ConnStatus.formatShortHud") && ovSrc.contains("SysStats.ConnStatus.formatStatus")
                && ovSrc.contains("checkSystemDataSaver()") && ovSrc.contains("Automation.SystemDataSaver.evaluateAndApplySync")
                && ovSrc.contains("notifFilterHudLine")
                : "OverlayService must wire minimal mode, FPS color, connection status, notif filter panel, and data saver follower";
            assert FeatureGuide.ALL.size() == 77 : "FeatureGuide must have 77 entries in v2.18, got " + FeatureGuide.ALL.size();
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_UTAMA) == 20;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_ALAT) == 15;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_OTOMATISASI) == 21;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_STATISTIK) == 10;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_JARINGAN) == 6;
            assert FeatureGuide.countInGroup(FeatureGuide.GROUP_KEAMANAN) == 5;
            assert Strings.translate("Filter Notifikasi", "en").equals("Notification Filter");
            assert Strings.translate("Ikuti Penghemat Data Sistem", "en").equals("Follow System Data Saver");
            assert Strings.translate("Cek Update Otomatis Mingguan", "en").equals("Weekly Auto Update Check");
            assert Strings.translate("Warna FPS di HUD & Panel", "en").equals("FPS Color in HUD & Panel");
            assert Strings.translate("Status Koneksi di Panel", "en").equals("Connection Status in Panel");
            assert Strings.translate("Mode Minimalis", "en").equals("Minimal Mode");
            assert Strings.translate("Hapus Riwayat Notifikasi Lama Otomatis", "en").equals("Auto-Clear Old Notification History");
            assert !guideText.contains("—") : "FeatureGuide text must not contain em dash (antislop R-02)";
            assert !guideText.contains("!") : "FeatureGuide text must not contain exclamation marks";
            assert NetworkTools.UpdateCheck.INSTALLED_VERSION.equals("2.21.0")
                && NetworkTools.UpdateCheck.INSTALLED_VERSION_CODE == 36;

            // 36. v2.16.0: DND terhapus, Sound Radar DSP, Thermal Override, Bekukan Bawaan,
            // Pendingin Otomatis, MotionGate, urutan Main+Boost, AppGuard utuh
            // (A) DND tidak ada lagi di jalur Game Mode/panel/izin
            assert !mfSrc.contains("ACCESS_NOTIFICATION_POLICY")
                : "Manifest must not declare DND permission";
            String mainCode36 = stripComments(mSrc);
            String ovCode36 = stripComments(ovSrc);
            assert !ovCode36.contains("setDndSync") && !ovCode36.contains("BTN_DND")
                && !mainCode36.contains("ACCESS_NOTIFICATION_POLICY")
                : "DND activation paths must be removed";
            assert mainCode36.contains("DND tidak lagi dipakai")
                : "Game Mode card must honestly explain DND removal";

            // (B) Sound Radar: broadband panjang ditolak, jarak perkiraan, lantai kalibrasi
            SoundRadarEngine.Analyzer anBb = new SoundRadarEngine.Analyzer(srRate);
            long lcg = 123456789L;
            int bbOnsetsLate = 0;
            boolean bbRejectedSeen = false;
            for (int c = 0; c < 24; c++) {
                short[] noise = new short[chunkFrames * 2];
                for (int i = 0; i < noise.length; i++) {
                    lcg = (lcg * 6364136223846793005L + 1442695040888963407L);
                    noise[i] = (short) ((lcg >>> 33) % 24000 - 12000);
                }
                SoundRadarEngine.Snapshot sb = anBb.analyzeStereo(noise, noise.length, 0.60f);
                if (sb.broadbandRejected) bbRejectedSeen = true;
                if (c >= 8 && sb.onset) bbOnsetsLate++;
            }
            assert bbRejectedSeen && bbOnsetsLate == 0
                : "Long broadband burst must be rejected (rejected=" + bbRejectedSeen
                + ", lateOnsets=" + bbOnsetsLate + ")";
            SoundRadarEngine.Analyzer anDist = new SoundRadarEngine.Analyzer(srRate);
            short[] loudCenter = synthStereoFootstep(chunkFrames, srRate, 520.0, 20000.0, 20000.0);
            SoundRadarEngine.Snapshot sLoud = anDist.analyzeStereo(loudCenter, loudCenter.length, 0.60f);
            assert sLoud.onset && sLoud.distance != SoundRadarEngine.DIST_NONE
                && sLoud.distanceScore > 0f
                : "Loud footstep must carry estimated distance";
            assert SoundRadarEngine.Spec.distanceLabel(SoundRadarEngine.DIST_NEAR).equals("Dekat")
                && SoundRadarEngine.Spec.distanceLabel(SoundRadarEngine.DIST_MID).equals("Sedang")
                && SoundRadarEngine.Spec.distanceLabel(SoundRadarEngine.DIST_FAR).equals("Jauh")
                && SoundRadarEngine.Spec.classifyDistance(0.9f) == SoundRadarEngine.DIST_NEAR
                && SoundRadarEngine.Spec.classifyDistance(0.4f) == SoundRadarEngine.DIST_MID
                && SoundRadarEngine.Spec.classifyDistance(0.1f) == SoundRadarEngine.DIST_FAR
                && SoundRadarEngine.Spec.classifyDistance(0f) == SoundRadarEngine.DIST_NONE;
            float[] floors36 = new float[] { 0.01f, 0.02f, 0.03f, 0.04f, 0.05f, 0.06f, 0.07f, 0.08f };
            float[] floorsRt = SoundRadarEngine.Calibration.parseBandFloors(
                SoundRadarEngine.Calibration.serializeBandFloors(floors36));
            assert floorsRt != null && floorsRt.length == 8
                && Math.abs(floorsRt[0] - 0.01f) < 0.001f && Math.abs(floorsRt[7] - 0.08f) < 0.001f
                : "Calibration band floors must round-trip 8 values";
            SoundRadarEngine.Analyzer anCal = new SoundRadarEngine.Analyzer(srRate);
            float[] highFloors = new float[8];
            java.util.Arrays.fill(highFloors, 0.25f);
            anCal.setCalibratedBandFloors(highFloors);
            short[] soft36 = synthStereoFootstep(chunkFrames, srRate, 640.0, 2200.0, 350.0);
            SoundRadarEngine.Snapshot sCal = anCal.analyzeStereo(soft36, soft36.length, 0.60f);
            assert !sCal.onset
                : "High calibration floors must suppress below-floor soft transient";

            // (C) Nonaktifkan Batas Thermal: ambang keselamatan 45C + status gagal pulih jujur
            assert Automation.ThermalOverride.SAFETY_RESET_TEMP_C == 45.0f
                && Automation.ThermalOverride.shouldSafetyReset(true, 45.0f)
                && Automation.ThermalOverride.shouldSafetyReset(true, 47.5f)
                && !Automation.ThermalOverride.shouldSafetyReset(true, 44.9f)
                && !Automation.ThermalOverride.shouldSafetyReset(false, 50.0f);
            assert Automation.ThermalOverride.CMD_DISABLE.equals("cmd thermalservice override-status 0")
                && Automation.ThermalOverride.CMD_RESET.equals("cmd thermalservice reset")
                && Automation.ThermalOverride.TOAST_SAFETY_RESET.contains("demi keamanan")
                && Automation.ThermalOverride.HONEST_NOTE.contains("45")
                && Automation.ThermalOverride.HONEST_NOTE.contains("Shizuku")
                && Automation.ThermalOverride.HONEST_NOTE.contains("risiko panas berlebih");
            assert Automation.ThermalOverride.formatStatus(true, false, true, "gagal pulih (Shizuku mati)")
                    .contains("Menunggu pemulihan")
                && Automation.ThermalOverride.formatStatus(false, false, true, "")
                    .contains("menunggu Shizuku")
                : "Failed thermal restore must stay visible as pending, never as restored";

            // (D) Bekukan Aplikasi Bawaan: kurasi aman, kritis ditolak, hanya preinstalled
            for (Automation.BloatwareFreeze.Item it : Automation.BloatwareFreeze.CURATED_PACKAGES) {
                assert !Automation.BloatwareFreeze.isCriticalPackage(it.pkg)
                    && Automation.BloatwareFreeze.isSafeToFreeze(it.pkg)
                    : "Curated package must be safe and non-critical: " + it.pkg;
            }
            assert !Automation.BloatwareFreeze.isSafeToFreeze("com.android.systemui")
                && !Automation.BloatwareFreeze.isSafeToFreeze("com.tiiezhu.gamebooster")
                && !Automation.BloatwareFreeze.isSafeToFreeze("com.example.userapp")
                && Automation.BloatwareFreeze.isCriticalPackage("com.transsion.hilauncher");
            assert Automation.BloatwareFreeze.isPreinstalled(1)
                && Automation.BloatwareFreeze.isPreinstalled(128)
                && !Automation.BloatwareFreeze.isPreinstalled(0)
                : "Only FLAG_SYSTEM / FLAG_UPDATED_SYSTEM_APP packages may be frozen";
            assert Automation.BloatwareFreeze.HONEST_NOTE.contains("tidak bisa dibuka")
                && Automation.BloatwareFreeze.HONEST_NOTE.contains("Shizuku");

            // (E) Pendingin Otomatis: tahap, histeresis 2C, cap tidak menaikkan Hz, Flash 60
            assert Automation.AutoCooler.evaluateStage(true, true, 40, 0, 39.9f) == 0
                && Automation.AutoCooler.evaluateStage(true, true, 40, 0, 40.0f) == 1
                && Automation.AutoCooler.evaluateStage(true, true, 40, 1, 43.0f) == 2
                && Automation.AutoCooler.evaluateStage(true, true, 40, 2, 45.0f) == 3
                && Automation.AutoCooler.evaluateStage(true, true, 44, 1, 45.0f) == 3
                && Automation.AutoCooler.evaluateStage(false, true, 40, 2, 46.0f) == 0
                && Automation.AutoCooler.evaluateStage(true, false, 40, 2, 46.0f) == 0;
            assert Automation.AutoCooler.evaluateStage(true, true, 40, 3, 43.5f) == 3
                && Automation.AutoCooler.evaluateStage(true, true, 40, 2, 41.5f) == 2
                && Automation.AutoCooler.evaluateStage(true, true, 40, 1, 38.5f) == 1
                && Automation.AutoCooler.evaluateStage(true, true, 40, 1, 37.9f) == 0
                : "Auto Cooler downward hysteresis must be 2C per stage";
            assert Automation.AutoCooler.computeCappedBrightness(200, 1) == 120
                && Automation.AutoCooler.computeCappedBrightness(200, 2) == 80
                && Automation.AutoCooler.computeCappedHz(120, 1, false) == 90
                && Automation.AutoCooler.computeCappedHz(120, 2, false) == 60
                && Automation.AutoCooler.computeCappedHz(60, 1, false) == 60
                && Automation.AutoCooler.computeCappedHz(90, 1, false) == 90
                && Automation.AutoCooler.computeCappedHz(120, 1, true) == 60
                && Automation.AutoCooler.parseHzSetting("90.0") == 90
                && Automation.AutoCooler.parseHzSetting("null") == 0
                && Automation.AutoCooler.clampThreshold(41) == 40;
            assert Automation.AutoCooler.HONEST_NOTE.contains("tidak ada kendali kipas")
                && Automation.AutoCooler.hudLineForStage(3).contains("istirahat");

            // (F) MotionGate: Reduced Motion + Kompetisi mematikan animasi dekoratif
            assert ThemeSpec.MotionGate.isMotionDisabled(true, "seimbang")
                && ThemeSpec.MotionGate.isMotionDisabled(false, "kompetisi")
                && !ThemeSpec.MotionGate.isMotionDisabled(false, "seimbang")
                && !ThemeSpec.MotionGate.shouldAnimate(false, "kompetisi", true)
                && !ThemeSpec.MotionGate.shouldAnimate(false, "seimbang", false)
                && ThemeSpec.MotionGate.shouldAnimate(false, "seimbang", true)
                && ThemeSpec.MotionGate.effectiveDurationMs(240L, true, "seimbang") == 0L
                && ThemeSpec.MotionGate.effectiveDurationMs(240L, false, "seimbang") == 240L;

            // (G) Urutan Main+Boost + AppGuard pin + Flash clamp tetap
            int pbIdx36 = mSrc.indexOf("private void playAndBoostGame(");
            int rbIdx36 = mSrc.indexOf("private void runBoostChain(");
            assert pbIdx36 > 0 && rbIdx36 > pbIdx36
                : "Main+Boost order must stay playAndBoostGame -> runBoostChain";
            assert AppGuard.Spec.PINNED_CERT_SHA256.equals(
                "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245");
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60;
            assert Strings.translate("Mode View", "en").equals("View Mode")
                && Strings.translate("Pendingin Otomatis", "en").equals("Auto Cooler")
                && Strings.translate("Bekukan Aplikasi Bawaan (Shizuku)", "en")
                    .equals("Freeze Preinstalled Apps (Shizuku)");
            // 37. v2.18.0: fitur pintasan aplikasi sistem merek tertentu dihapus total,
            // penyebutan merek/spesifikasi perangkat dibersihkan, voice changer offline tetap.
            // ID paket fungsional daftar bekukan/perlindungan launcher boleh tersisa.
            try (DirectoryStream<Path> ds218 = Files.newDirectoryStream(javaDir, "*.java")) {
                for (Path jf : ds218) {
                    String jsrc = new String(Files.readAllBytes(jf), StandardCharsets.UTF_8);
                    String low218 = jsrc.toLowerCase(java.util.Locale.US);
                    assert !low218.contains("xarena")
                        : "v2.18 must have zero XArena remnants in " + jf.getFileName();
                    assert !jsrc.contains("Magic Voice Changer")
                        : "v2.18 must have zero Magic Voice Changer remnants in " + jf.getFileName();
                    assert !jsrc.contains("Infinix") && !jsrc.contains("Note 50")
                        && !jsrc.contains("Dimensity")
                        : "v2.18 must have zero brand/device-spec mentions in " + jf.getFileName();
                }
            }
            assert FeatureGuide.ALL.size() == 77
                && FeatureGuide.countInGroup(FeatureGuide.GROUP_ALAT) == 15
                : "FeatureGuide must have 77 entries (Alat 15) in v2.18, got " + FeatureGuide.ALL.size();
            assert VoiceChanger.Dsp.EFFECT_LABELS.length == 5
                && mSrc.contains("7. Voice Changer (Offline)")
                : "Offline voice changer must remain in v2.18";
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60
                : "Flash must remain clamped to 60 in v2.18";
            assert AppGuard.Spec.PINNED_CERT_SHA256.equals(
                "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245")
                : "AppGuard pin must be unchanged in v2.18";

            // 38. v2.19.0: Bypass Charging versi terbaik — kontrol pengisian
            // best-effort via Shizuku, jujur bukan bypass hardware.
            assert BypassCharging.Spec.CONTROL_PATHS.length == 6
                : "v2.19 control path table must have 6 entries";
            assert BypassCharging.Spec.CONTROL_PATHS[0].path
                    .equals("/sys/class/power_supply/battery/charging_enabled")
                && "0".equals(BypassCharging.Spec.CONTROL_PATHS[0].stopValue)
                && "1".equals(BypassCharging.Spec.CONTROL_PATHS[0].runValue);
            assert BypassCharging.Spec.CONTROL_PATHS[1].path
                    .equals("/sys/class/power_supply/battery/input_suspend")
                && "1".equals(BypassCharging.Spec.CONTROL_PATHS[1].stopValue)
                && "0".equals(BypassCharging.Spec.CONTROL_PATHS[1].runValue);
            assert BypassCharging.Spec.CONTROL_PATHS[5].limitKind
                && BypassCharging.Spec.CONTROL_PATHS[5].path
                    .equals("/sys/class/power_supply/battery/charge_control_limit");
            // Validasi nilai: hanya tabel tetap / persen dikenal / nilai asli aman.
            BypassCharging.Spec.ControlPath cp0 = BypassCharging.Spec.CONTROL_PATHS[0];
            BypassCharging.Spec.ControlPath cpLim = BypassCharging.Spec.CONTROL_PATHS[5];
            assert BypassCharging.Spec.isWritableValue(cp0, "0", "1");
            assert BypassCharging.Spec.isWritableValue(cp0, "1", "1");
            assert !BypassCharging.Spec.isWritableValue(cp0, "2", "1");
            assert !BypassCharging.Spec.isWritableValue(cp0, "0; rm -rf /", "1");
            assert !BypassCharging.Spec.isWritableValue(cp0, "$(reboot)", "1");
            assert BypassCharging.Spec.isWritableValue(cpLim, "80", "100");
            assert BypassCharging.Spec.isWritableValue(cpLim, "100", "100");
            assert BypassCharging.Spec.isWritableValue(cpLim, "55", "100");
            assert !BypassCharging.Spec.isWritableValue(cpLim, "101", "100");
            assert !BypassCharging.Spec.isWritableValue(cpLim, "80;id", "100");
            assert BypassCharging.Spec.buildWriteCmd(cp0.path, "0", "1")
                .equals("echo 0 > " + cp0.path);
            assert BypassCharging.Spec.buildWriteCmd(cp0.path, "0;id", "1") == null;
            assert BypassCharging.Spec.buildWriteCmd("/sys/evil", "0", "1") == null;
            assert BypassCharging.Spec.buildReadCmd("/etc/passwd") == null;
            assert "1".equals(BypassCharging.Spec.parseNodeValue("1\n"));
            assert BypassCharging.Spec.parseNodeValue("") == null;
            assert BypassCharging.Spec.isRestorableOriginal(cp0, "1")
                && !BypassCharging.Spec.isRestorableOriginal(cp0, "on")
                && BypassCharging.Spec.isRestorableOriginal(cpLim, "100")
                && !BypassCharging.Spec.isRestorableOriginal(cpLim, "101");
            // Keputusan: batas + histeresis 5%.
            int IDLE = BypassCharging.Spec.STATE_IDLE;
            int STOP = BypassCharging.Spec.STATE_STOPPED_LIMIT;
            int HEAT = BypassCharging.Spec.STATE_PAUSED_HEAT;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 79, 80, 35f, IDLE) == IDLE;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 80, 80, 35f, IDLE) == STOP;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 76, 80, 35f, STOP) == STOP;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 75, 80, 35f, STOP) == IDLE;
            // Keputusan: jeda panas 45°C, lanjut 42°C di bawah batas.
            assert BypassCharging.Spec.desiredState(true, true, true, true, 50, 80, 45f, IDLE) == HEAT;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 50, 80, 43f, HEAT) == HEAT;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 50, 80, 42f, HEAT) == IDLE;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 85, 80, 42f, HEAT) == STOP;
            assert BypassCharging.Spec.desiredState(true, true, true, true, 85, 80, 46f, STOP) == HEAT;
            // Di luar syarat: selalu kembali jalan.
            assert BypassCharging.Spec.desiredState(false, true, true, true, 90, 80, 35f, STOP) == IDLE;
            assert BypassCharging.Spec.desiredState(true, false, true, true, 90, 80, 35f, STOP) == IDLE;
            assert BypassCharging.Spec.desiredState(true, true, false, true, 90, 80, 35f, STOP) == IDLE;
            assert BypassCharging.Spec.desiredState(true, true, true, false, 90, 80, 35f, STOP) == IDLE;
            // Teks jujur + UI terhubung + panduan tetap 77 entri.
            assert BypassCharging.Spec.HONEST_NOTE.contains("bukan bypass hardware")
                && BypassCharging.Spec.HONEST_NOTE.contains("best-effort");
            assert BypassCharging.Spec.formatSupportLine(
                    BypassCharging.Spec.SUPPORT_NO, "").contains("tidak didukung di HP ini");
            assert BypassCharging.Spec.formatStateLine(
                    BypassCharging.Spec.STATE_PENDING_RESTORE, true, 1, 80)
                .contains("menunggu pemulihan");
            assert mSrc.contains("Uji Dukungan HP Ini")
                && mSrc.contains("Hentikan Ngecas di Batas (Bila Didukung)")
                && mSrc.contains("BypassCharging.testSupportSync")
                && mSrc.contains("BypassCharging.evaluateSync")
                && mSrc.contains("BypassCharging.restoreSync")
                : "MainActivity must wire v2.19 bypass test/auto/restore UI";
            String ovSrc219 = new String(Files.readAllBytes(Paths.get(
                "app/src/main/java/com/tiiezhu/gamebooster/OverlayService.java")),
                StandardCharsets.UTF_8);
            assert ovSrc219.contains("BypassCharging.evaluateSync")
                && ovSrc219.contains("BypassCharging.restoreSync")
                : "OverlayService must evaluate and restore bypass charging";
            assert FeatureGuide.ALL.size() == 77
                : "FeatureGuide must stay 77 entries in v2.19, got " + FeatureGuide.ALL.size();
            assert Strings.translate("Uji Dukungan HP Ini", "en")
                    .equals("Test This Phone's Support")
                && Strings.translate("Hentikan Ngecas di Batas (Bila Didukung)", "en")
                    .equals("Stop Charging at Limit (If Supported)");
            assert Games.clampFpsForGame(Games.LIST[1], 120) == 60
                : "Flash must remain clamped to 60 in v2.19";
            assert AppGuard.Spec.PINNED_CERT_SHA256.equals(
                "5b3dc23bb883c2356d3679c9fbac6a74a1cfddc30386a3a39524c9f1543e3245")
                : "AppGuard pin must be unchanged in v2.19";

            // 39. v2.20.0: FPS Boost HUD segera, aksi gabungan Play+Boost, brightness 255 Asisten + Play+Boost, fallback default 255
            assert OverlayService.ACTION_HUD_ASSISTANT_ON.equals("com.tiiezhu.gamebooster.HUD_ASSISTANT_ON")
                : "v2.20 OverlayService must expose ACTION_HUD_ASSISTANT_ON constant";
            assert mSrc.contains("Versi: 2.21.0 (versionCode 36)")
                && mSrc.contains("LingXuan (凌玄) v2.21.0 siap.")
                : "v2.21 MainActivity About and log header must report 2.21.0 (versionCode 36)";
            int fpsIdx220 = mSrc.indexOf("private void onToggleFpsBoost(");
            String fpsBody220 = mSrc.substring(fpsIdx220, mSrc.indexOf("private void refreshHomeStateUi(", fpsIdx220));
            int fpsThreadIdx = fpsBody220.indexOf("new Thread(");
            int fpsPermIdx = fpsBody220.indexOf("ensureOverlayPermission(");
            int fpsHudOnIdx = fpsBody220.indexOf("ACTION_HUD_ON");
            assert fpsThreadIdx > 0 && fpsPermIdx > 0 && fpsPermIdx < fpsThreadIdx
                && fpsHudOnIdx > 0 && fpsHudOnIdx < fpsThreadIdx
                && fpsBody220.contains("ACTION_HUD_OFF")
                : "v2.20 onToggleFpsBoost must check overlay permission and start HUD synchronously before background thread";

            int pbIdx220 = mSrc.indexOf("private void runBoostChain(");
            String pbBody220 = mSrc.substring(pbIdx220, mSrc.indexOf("private void launchGamePlain(", pbIdx220));
            assert pbBody220.contains("ACTION_HUD_ASSISTANT_ON")
                && !pbBody220.contains("ACTION_HUD_ON")
                && !pbBody220.contains("ACTION_ASSISTANT_ON")
                : "v2.20 runBoostChain must use single combined ACTION_HUD_ASSISTANT_ON";

            int startCmdIdx = ovSrc219.indexOf("public int onStartCommand(");
            String startCmdBody = ovSrc219.substring(startCmdIdx, ovSrc219.indexOf("stopSelfIfIdle();", startCmdIdx));
            int combBranchIdx = startCmdBody.indexOf("ACTION_HUD_ASSISTANT_ON");
            assert combBranchIdx > 0 : "v2.20 OverlayService.onStartCommand must handle ACTION_HUD_ASSISTANT_ON";
            int nextElseIdx = startCmdBody.indexOf("} else if (", combBranchIdx);
            String combBranch = nextElseIdx > 0 ? startCmdBody.substring(combBranchIdx, nextElseIdx) : startCmdBody.substring(combBranchIdx);
            assert combBranch.contains("showHudBubble()") && combBranch.contains("showEdgeTab()")
                : "v2.20 ACTION_HUD_ASSISTANT_ON must call both showHudBubble() and showEdgeTab()";

            int showHudIdx = ovSrc219.indexOf("private boolean showHudBubble()");
            String showHudBody = ovSrc219.substring(showHudIdx, ovSrc219.indexOf("private void hideHudBubble()", showHudIdx));
            assert showHudBody.contains("hudView.setVisibility(View.VISIBLE)")
                && showHudBody.contains("wm.updateViewLayout(hudView, hudLp)")
                && showHudBody.contains("recordLog(")
                : "v2.20 showHudBubble must refresh visibility/layout when already created and log addView failures honestly";

            int asstIdx220 = mSrc.indexOf("private void toggleAssistant()");
            String asstBody220 = mSrc.substring(asstIdx220, mSrc.indexOf("private void toggleOverlay()", asstIdx220));
            int asstReturnIdx = asstBody220.indexOf("return;");
            int asstBrightIdx = asstBody220.indexOf("applyBrightnessManual(255, false)");
            assert asstReturnIdx > 0 && asstBrightIdx > asstReturnIdx
                : "v2.20 toggleAssistant ON must apply brightness 255/255 via applyBrightnessManual(255, false) without changing brightness on OFF";

            int gmBoostIdx220 = mSrc.indexOf("private void enableGameModeForBoost(");
            String gmBoostBody220 = mSrc.substring(gmBoostIdx220, mSrc.indexOf("private void disableGameMode()", gmBoostIdx220));
            assert gmBoostBody220.contains("applyBrightnessManual(255, true)")
                && gmBoostBody220.contains("255/255")
                && !gmBoostBody220.contains("applyBrightnessManual(prof.brightness")
                : "v2.20 enableGameModeForBoost must apply brightness 255/255 instead of prof.brightness";

            assert !mSrc.contains("prefs.getInt(\"gm_target_bright\", 180)")
                && mSrc.contains("prefs.getInt(\"gm_target_bright\", 255)")
                && !ovSrc219.contains("prefs.getInt(\"gm_target_bright\", 180)")
                && ovSrc219.contains("prefs.getInt(\"gm_target_bright\", 255)")
                && !ovSrc219.contains("\"Brightness: 180/255\"")
                && ovSrc219.contains("\"Brightness: 255/255\"")
                : "v2.20 default gm_target_bright fallback and initial panel label must be 255";
            assert ovSrc219.contains("gm_saved_sys") && ovSrc219.contains("gm_prev_bval")
                && ovSrc219.contains("gm_prev_bmode") && ovSrc219.contains("gm_prev_rot")
                : "v2.20 brightness restore keys must remain intact";

            // 40. v2.21.0: brightness 255 terpusat + bright_full_lock + commit/read-back + HUD attached/clamp/retry
            int asstBranchIdx221 = startCmdBody.indexOf("ACTION_ASSISTANT_ON");
            int asstBranchEnd221 = startCmdBody.indexOf("} else if (", asstBranchIdx221);
            String asstBranch221 = startCmdBody.substring(asstBranchIdx221, asstBranchEnd221);
            assert asstBranch221.contains("applyBrightnessManualSync(this, 255, false)")
                && asstBranch221.contains("recordLog(")
                && asstBranch221.contains("setBrightFullLock(this, true)")
                && asstBranch221.indexOf("applyBrightnessManualSync(this, 255, false)") < asstBranch221.indexOf("showEdgeTab()")
                : "v2.21 ACTION_ASSISTANT_ON must lock and force brightness 255/255 with log before showEdgeTab()";
            assert combBranch.contains("applyBrightnessManualSync(this, 255, false)")
                && combBranch.contains("recordLog(")
                && combBranch.contains("setBrightFullLock(this, true)")
                && combBranch.contains("scheduleHudVerify()")
                && combBranch.indexOf("applyBrightnessManualSync(this, 255, false)") < combBranch.indexOf("showEdgeTab()")
                : "v2.21 ACTION_HUD_ASSISTANT_ON must lock/force brightness 255/255 before showEdgeTab() and schedule HUD verify";
            int hudOnBranchIdx221 = startCmdBody.indexOf("ACTION_HUD_ON");
            int hudOnBranchEnd221 = startCmdBody.indexOf("} else if (", hudOnBranchIdx221);
            String hudOnBranch221 = startCmdBody.substring(hudOnBranchIdx221, hudOnBranchEnd221);
            assert hudOnBranch221.contains("showHudBubble()") && hudOnBranch221.contains("scheduleHudVerify()")
                : "v2.21 ACTION_HUD_ON must call showHudBubble() and scheduleHudVerify()";
            int asstOffBranchIdx221 = startCmdBody.indexOf("ACTION_ASSISTANT_OFF");
            int asstOffBranchEnd221 = startCmdBody.indexOf("} else if (", asstOffBranchIdx221);
            String asstOffBranch221 = startCmdBody.substring(asstOffBranchIdx221, asstOffBranchEnd221);
            assert asstOffBranch221.contains("setBrightFullLock(this, false)")
                : "v2.21 ACTION_ASSISTANT_OFF must clear bright_full_lock";

            assert ovSrc219.contains("\"bright_full_lock\"")
                : "v2.21 OverlayService must define bright_full_lock pref key";
            int coreIdx221 = ovSrc219.indexOf("public static List<String> applyProfileCoreSync(");
            String coreBody221 = ovSrc219.substring(coreIdx221, ovSrc219.indexOf("public static List<String> applyProfileSync(", coreIdx221));
            assert coreBody221.contains("isBrightFullLocked(")
                && coreBody221.contains("resolveEffectiveBrightness(")
                && !coreBody221.contains("applyBrightnessManualSync(ctx, p.brightness, false)")
                : "v2.21 applyProfileCoreSync must guard brightness with bright_full_lock";

            int autoProfIdx221 = ovSrc219.indexOf("public static AutoProfileEval evaluateAutoProfilesSync(");
            String autoProfBody221 = ovSrc219.substring(autoProfIdx221, ovSrc219.indexOf("public static String applyBrightnessManualSync(", autoProfIdx221));
            assert autoProfBody221.contains("isBrightFullLocked(")
                && autoProfBody221.contains("resolveEffectiveBrightness(")
                && !autoProfBody221.contains(".putInt(\"gm_target_bright\", target.brightness)")
                && !autoProfBody221.contains(".putInt(\"gm_target_bright\", baseProf.brightness)")
                : "v2.21 evaluateAutoProfilesSync must guard gm_target_bright with bright_full_lock";

            int restoreIdx221 = ovSrc219.indexOf("public static List<String> restoreGameModeSync(");
            String restoreBody221 = ovSrc219.substring(restoreIdx221, ovSrc219.indexOf("private static final Object AUTO_PROFILE_LOCK", restoreIdx221));
            assert restoreBody221.contains("PREF_BRIGHT_FULL_LOCK, false")
                : "v2.21 restoreGameModeSync must clear bright_full_lock";

            int brightSyncIdx221 = ovSrc219.indexOf("public static String applyBrightnessManualSync(");
            String brightSyncBody221 = ovSrc219.substring(brightSyncIdx221, ovSrc219.indexOf("private WindowManager wm;", brightSyncIdx221));
            assert brightSyncBody221.contains(".putInt(\"gm_target_bright\", val).commit()")
                && brightSyncBody221.contains("Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS,")
                && brightSyncBody221.contains("Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,")
                && brightSyncBody221.contains("terbaca ")
                && brightSyncBody221.contains("[GAGAL] Brightness (")
                : "v2.21 applyBrightnessManualSync must commit gm_target_bright, read back brightness/mode, retry once, and log read-back value";

            int autoBoostIdx221 = ovSrc219.indexOf("private void runAutoBoostChainSync(");
            String autoBoostBody221 = ovSrc219.substring(autoBoostIdx221, ovSrc219.indexOf("private void checkGameModeSchedule()", autoBoostIdx221));
            assert autoBoostBody221.contains("setBrightFullLock(this, true)")
                && autoBoostBody221.contains("applyBrightnessManualSync(this, 255, true)")
                && autoBoostBody221.contains("scheduleHudVerify()")
                && !autoBoostBody221.contains("applyBrightnessManualSync(this, prof.brightness, true)")
                : "v2.21 Auto-Boost must set bright_full_lock, force 255, and schedule HUD verify";

            String tileSrc221 = new String(Files.readAllBytes(Paths.get(
                "app/src/main/java/com/tiiezhu/gamebooster/BoostTileService.java")), StandardCharsets.UTF_8);
            assert tileSrc221.contains("ACTION_HUD_ASSISTANT_ON")
                && tileSrc221.contains("setBrightFullLock(ctx, true)")
                : "v2.21 BoostTileService must set bright_full_lock and use ACTION_HUD_ASSISTANT_ON";

            int panelSeekIdx221 = ovSrc219.indexOf("panelBrightSeek.setOnSeekBarChangeListener(");
            String panelSeekBody221 = ovSrc219.substring(panelSeekIdx221, ovSrc219.indexOf("brightBox.addView(panelBrightSeek);", panelSeekIdx221));
            assert panelSeekBody221.contains("PREF_BRIGHT_FULL_LOCK, false")
                && panelSeekBody221.contains("setBrightFullLock(OverlayService.this, false)")
                : "v2.21 panel manual brightness slider must clear bright_full_lock";

            int mainSeekIdx221 = mSrc.indexOf("gmBrightSeek.setOnSeekBarChangeListener(");
            String mainSeekBody221 = mSrc.substring(mainSeekIdx221, mSrc.indexOf("gm.addView(gmBrightSeek);", mainSeekIdx221));
            assert mainSeekBody221.contains("PREF_BRIGHT_FULL_LOCK, false")
                && mainSeekBody221.contains("setBrightFullLock(MainActivity.this, false)")
                : "v2.21 MainActivity manual brightness slider must clear bright_full_lock";

            assert asstBody220.contains("openWriteSettings()")
                && asstBody220.contains("setBrightFullLock(this, true)")
                && asstBody220.indexOf("openWriteSettings()") < asstBody220.indexOf("ACTION_ASSISTANT_ON")
                : "v2.21 toggleAssistant ON must set bright_full_lock and open WRITE_SETTINGS if missing without cancelling tab";

            int disGmIdx221 = mSrc.indexOf("private void disableGameMode()");
            String disGmBody221 = mSrc.substring(disGmIdx221, mSrc.indexOf("private boolean ensureOverlayPermission(", disGmIdx221));
            assert disGmBody221.contains("setBrightFullLock(this, false)")
                : "v2.21 disableGameMode must clear bright_full_lock";

            assert ovSrc219.contains("private boolean showHudBubble()")
                && ovSrc219.contains("isAttachedToWindow()")
                && ovSrc219.contains("getWindowToken()")
                && ovSrc219.contains("hudView.setAlpha(1f)")
                && ovSrc219.contains("clampHudPosition(")
                && ovSrc219.contains("600L")
                : "v2.21 showHudBubble must return boolean, verify attached/token, set alpha 1f, clamp position, and schedule 600ms verify";

            assert fpsBody220.contains("700L")
                && fpsBody220.indexOf("ACTION_HUD_ON", fpsHudOnIdx + 1) > fpsHudOnIdx
                : "v2.21 onToggleFpsBoost ON must schedule ~700ms check and retry ACTION_HUD_ON once if hudRunning is false";

            assert OverlayService.PREF_BRIGHT_FULL_LOCK.equals("bright_full_lock")
                : "v2.21 PREF_BRIGHT_FULL_LOCK constant mismatch";
            assert OverlayService.PanelSpec.resolveEffectiveBrightness(true, 70) == 255
                && OverlayService.PanelSpec.resolveEffectiveBrightness(true, 100) == 255
                && OverlayService.PanelSpec.resolveEffectiveBrightness(true, 180) == 255
                && OverlayService.PanelSpec.resolveEffectiveBrightness(false, 70) == 70
                && OverlayService.PanelSpec.resolveEffectiveBrightness(false, 5) == 10
                && OverlayService.PanelSpec.resolveEffectiveBrightness(false, 300) == 255
                : "v2.21 resolveEffectiveBrightness must enforce 255 when locked and respect manual/profile when unlocked";

            int[] hudOk = OverlayService.PanelSpec.clampHudPosition(200, 300, 2400, 1080, 300, 140);
            assert hudOk[0] == 200 && hudOk[1] == 300 : "In-bounds HUD position must stay unchanged";
            int[] hudNegX = OverlayService.PanelSpec.clampHudPosition(-10, 200, 2400, 1080, 300, 140);
            assert hudNegX[0] == 24 && hudNegX[1] == 140 : "Negative X HUD must reset to (24,140)";
            int[] hudNegY = OverlayService.PanelSpec.clampHudPosition(100, -5, 2400, 1080, 300, 140);
            assert hudNegY[0] == 24 && hudNegY[1] == 140 : "Negative Y HUD must reset to (24,140)";
            int[] hudOffR = OverlayService.PanelSpec.clampHudPosition(2200, 200, 2400, 1080, 300, 140);
            assert hudOffR[0] == 24 && hudOffR[1] == 140 : "Right-offscreen HUD must reset to (24,140)";
            int[] hudOffB = OverlayService.PanelSpec.clampHudPosition(100, 1000, 2400, 1080, 300, 140);
            assert hudOffB[0] == 24 && hudOffB[1] == 140 : "Bottom-offscreen HUD must reset to (24,140)";
            int[] hudTiny = OverlayService.PanelSpec.clampHudPosition(50, 50, 100, 100, 80, 80);
            assert hudTiny[0] == 20 && hudTiny[1] == 20 : "Tiny screen reset must clamp within maxX/maxY";
        } catch (Exception e) {
            throw new AssertionError("Failed v1.6/v1.7/v1.8/v1.9/v2.0/v2.1 assertions: " + e.getMessage(), e);
        }

        System.out.println("SELF-CHECK PASSED: all assertions OK");
    }

    // Hapus komentar blok /* ... */ dan baris // ... secara iteratif (tanpa regex):
    // regex (?s)/\*.*?\*/ memakai rekursi per karakter dan StackOverflow pada
    // file sumber yang besar. Versi ini sadar string/char literal: /* atau //
    // di dalam "..." (mis. "text/*" pada impor profil) bukan komentar dan
    // tidak boleh ikut terhapus, karena menghapusnya merusak literal string
    // dan membuat pemindaian literal sesudahnya meluber. Perilaku untuk
    // komentar asli sama dengan regex lama (komentar diganti satu spasi).
    private static String stripComments(String src) {
        if (src == null) return "";
        StringBuilder sb = new StringBuilder(src.length());
        int i = 0;
        int n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (c == '"') {
                sb.append(c);
                i++;
                while (i < n) {
                    char d = src.charAt(i);
                    sb.append(d);
                    i++;
                    if (d == '\\' && i < n) {
                        sb.append(src.charAt(i));
                        i++;
                    } else if (d == '"' || d == '\n') {
                        break;
                    }
                }
            } else if (c == '\'') {
                sb.append(c);
                i++;
                while (i < n) {
                    char d = src.charAt(i);
                    sb.append(d);
                    i++;
                    if (d == '\\' && i < n) {
                        sb.append(src.charAt(i));
                        i++;
                    } else if (d == '\'' || d == '\n') {
                        break;
                    }
                }
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int end = src.indexOf("*/", i + 2);
                if (end < 0) break;
                sb.append(' ');
                i = end + 2;
            } else if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                int end = src.indexOf('\n', i + 2);
                sb.append(' ');
                if (end < 0) break;
                i = end;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private static short[] synthStereoFootstep(int frames, int sr, double freqHz, double ampL, double ampR) {
        short[] pcm = new short[frames * 2];
        for (int i = 0; i < frames; i++) {
            double s = Math.sin(2.0 * Math.PI * freqHz * i / sr);
            pcm[i * 2] = (short) Math.round(ampL * s);
            pcm[i * 2 + 1] = (short) Math.round(ampR * s);
        }
        return pcm;
    }

    private static short[] synthSustainedVoiceChunk(int frames, int sr, int sampleOffset, double ampL, double ampR) {
        short[] pcm = new short[frames * 2];
        for (int i = 0; i < frames; i++) {
            double t = (sampleOffset + i) / (double) sr;
            double s = 0.65 * Math.sin(2.0 * Math.PI * 280.0 * t)
                + 0.35 * Math.sin(2.0 * Math.PI * 560.0 * t);
            pcm[i * 2] = (short) Math.round(ampL * s);
            pcm[i * 2 + 1] = (short) Math.round(ampR * s);
        }
        return pcm;
    }

    private static void assertTransparentBorder(BufferedImage bi, String label) {
        int w = bi.getWidth(), h = bi.getHeight();
        int[][] corners = { {0, 0}, {w - 1, 0}, {0, h - 1}, {w - 1, h - 1} };
        for (int[] c : corners) {
            int a = (bi.getRGB(c[0], c[1]) >>> 24) & 0xFF;
            assert a == 0 : "Corner (" + c[0] + "," + c[1] + ") must be transparent (alpha 0), got " + a + " in " + label;
        }
        int zeroAlpha = 0, opaque = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (bi.getRGB(x, y) >>> 24) & 0xFF;
                if (a == 0) zeroAlpha++;
                else if (a == 255) opaque++;
            }
        }
        assert zeroAlpha > 0 && opaque > 0
            : "Icon must have both transparent border and opaque artwork (zero=" + zeroAlpha + ", opaque=" + opaque + ") in " + label;
    }
}
