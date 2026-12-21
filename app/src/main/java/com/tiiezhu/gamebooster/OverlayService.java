package com.tiiezhu.gamebooster;

import android.Manifest;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioManager;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.animation.TimeInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Floating overlay service v1.7:
 * - Tab tepi mengambang (tepi kanan, ~28dp x 90dp, teks 'GB' vertikal) -> slide-in panel samping (~280dp).
 * - Bubble FPS HUD (sudut kiri atas, bisa digeser, ketuk membuka panel samping yang sama).
 * - Crosshair overlay terpisah.
 * Murni overlay sistem di luar game (TIDAK menyuntik/mengubah APK game dan TIDAK membaca memori game).
 */
public class OverlayService extends Service {

    private static final String CH_ID = "game_booster_overlay";
    private static final int NOTIF_ID = 101;
    private static final String PLAY_STORE_PKG = "com.android.vending";
    public static final int MIN_BRIGHT = 10;
    public static final int MAX_BRIGHT = 255;
    public static final String PREF_BRIGHT_FULL_LOCK = "bright_full_lock";

    public static final String ACTION_HUD_ON = "com.tiiezhu.gamebooster.HUD_ON";
    public static final String ACTION_HUD_OFF = "com.tiiezhu.gamebooster.HUD_OFF";
    public static final String ACTION_ASSISTANT_ON = "com.tiiezhu.gamebooster.ASSISTANT_ON";
    public static final String ACTION_ASSISTANT_OFF = "com.tiiezhu.gamebooster.ASSISTANT_OFF";
    public static final String ACTION_HUD_ASSISTANT_ON = "com.tiiezhu.gamebooster.HUD_ASSISTANT_ON";
    public static final String ACTION_CROSSHAIR_ON = "com.tiiezhu.gamebooster.CROSSHAIR_ON";
    public static final String ACTION_CROSSHAIR_OFF = "com.tiiezhu.gamebooster.CROSSHAIR_OFF";
    public static final String ACTION_CROSSHAIR_UPDATE = "com.tiiezhu.gamebooster.CROSSHAIR_UPDATE";
    public static final String ACTION_VIEW_MODE_ON = "com.tiiezhu.gamebooster.VIEW_MODE_ON";
    public static final String ACTION_VIEW_MODE_OFF = "com.tiiezhu.gamebooster.VIEW_MODE_OFF";
    public static final String ACTION_VIEW_MODE_UPDATE = "com.tiiezhu.gamebooster.VIEW_MODE_UPDATE";
    public static final String ACTION_SOUND_RADAR_ON = "com.tiiezhu.gamebooster.SOUND_RADAR_ON";
    public static final String ACTION_SOUND_RADAR_OFF = "com.tiiezhu.gamebooster.SOUND_RADAR_OFF";
    public static final String ACTION_SOUND_RADAR_CONFIG = "com.tiiezhu.gamebooster.SOUND_RADAR_CONFIG";
    public static final String ACTION_IPAD_WATCH_START = "com.tiiezhu.gamebooster.IPAD_WATCH_START";
    public static final String ACTION_IPAD_WATCH_STOP = "com.tiiezhu.gamebooster.IPAD_WATCH_STOP";
    public static final String ACTION_RECORD_START = "com.tiiezhu.gamebooster.RECORD_START";
    public static final String ACTION_RECORD_STOP = "com.tiiezhu.gamebooster.RECORD_STOP";
    public static final String ACTION_SOUND_RADAR_CALIBRATE = "com.tiiezhu.gamebooster.SOUND_RADAR_CALIBRATE";
    public static final String ACTION_STOP_ALL = "com.tiiezhu.gamebooster.STOP_ALL";
    public static final String EXTRA_EDIT_MODE = "edit_mode";
    public static final String EXTRA_PROJECTION_CODE = "mp_code";
    public static final String EXTRA_PROJECTION_DATA = "mp_data";
    public static final String EXTRA_RADAR_SENSITIVITY = "radar_sens";
    public static final String EXTRA_GAME_PKG = "ipad_game_pkg";

    public static volatile boolean hudRunning = false;
    public static volatile boolean assistantRunning = false;
    public static volatile boolean crosshairRunning = false;
    public static volatile boolean crosshairEditMode = false;
    public static volatile boolean panelExpanded = false;
    public static volatile int lastMeasuredFps = -1;
    public static volatile boolean hasActiveMediaProjection = false;
    public static volatile boolean viewModeRunning = false;
    public static volatile boolean soundRadarRunning = false;
    public static volatile int soundRadarDir = SoundRadarEngine.DIR_NONE;
    public static volatile int soundRadarDistance = SoundRadarEngine.DIST_NONE;
    public static volatile float soundRadarIntensity = 0f;
    public static volatile float soundRadarLeft = 0f;
    public static volatile float soundRadarCenter = 0f;
    public static volatile float soundRadarRight = 0f;
    public static volatile float soundRadarLiveLevel = 0f;
    public static volatile boolean soundRadarSustainedSuppressed = false;
    public static volatile boolean soundRadarBroadbandRejected = false;
    public static volatile int soundRadarSampleRate = 0;
    public static volatile boolean soundRadarReusedProjection = false;
    public static volatile String soundRadarLastError = "";
    public static final SoundRadarEngine.StepEventLog soundRadarStepLog = new SoundRadarEngine.StepEventLog();
    public static volatile boolean ipadWatchRunning = false;
    public static volatile boolean screenRecordingRunning = false;
    public static volatile long screenRecordingStartMs = 0L;
    public static volatile String screenRecordingLastError = "";
    public static volatile boolean radarCalibRunning = false;
    public static volatile String radarCalibLastError = "";

    public static final int PANEL_REQ_NONE = 0;
    public static final int PANEL_REQ_RADAR = 2;
    public static final int PANEL_REQ_RECORD = 3;
    private static volatile int pendingPanelFeatureReq = PANEL_REQ_NONE;

    public static synchronized void setPendingPanelFeatureRequest(int req) {
        pendingPanelFeatureReq = req;
    }

    public static synchronized int consumePendingPanelFeatureRequest() {
        int r = pendingPanelFeatureReq;
        pendingPanelFeatureReq = PANEL_REQ_NONE;
        return r;
    }

    public static boolean hasPendingPanelFeatureRequest() {
        return pendingPanelFeatureReq != PANEL_REQ_NONE;
    }

    /** Spesifikasi murni Java (dapat diuji di SelfCheck tanpa android.jar). */
    public static final class PanelSpec {
        public static final String PREF_LAST_GAME = "last_played_game";
        public static final String PREF_LAST_PKG = "last_played_pkg";
        public static final String PREF_LAST_PROFILE = "last_played_profile";
        public static final String PREF_ACTIVE_GAME = "booster_active_game";
        public static final String PREF_EDGE_TAB_Y = "edge_tab_y";
        public static final String PREF_MINIMAL_MODE = "minimal_mode_enabled";

        public static final int EDGE_TAB_WIDTH_DP = 28;
        public static final int EDGE_TAB_HEIGHT_DP = 90;
        public static final int SIDE_PANEL_WIDTH_DP = 280;
        public static final int DEFAULT_HUD_X = 24;
        public static final int DEFAULT_HUD_Y = 140;
        public static final int FPS_SPARKLINE_MAX = 120;
        public static final String EDGE_TAB_LABEL = "G\nB";

        public static final String BTN_QUICK_BOOST = "Boost Cepat";
        public static final String BTN_CROSSHAIR = "Crosshair";
        public static final String BTN_HUD_FPS = "HUD FPS";
        public static final String BTN_VIEW_MODE = "Mode View";
        public static final String BTN_SOUND_RADAR = "Sound Radar";
        public static final String BTN_SCREENSHOT = "Tangkap Layar";
        public static final String BTN_OPEN_APP = "Buka LingXuan";
        public static final String BTN_STOP_BOOSTER = "Stop Booster";
        public static final String BTN_MINIMAL = "Mode Minimalis";
        public static final String BTN_COLLAPSE = "Ciutkan";
        public static final String BTN_CLOSE = "Tutup";
        public static final String BTN_HOME_ASSISTANT_ON = "Aktifkan Asisten Game";
        public static final String BTN_HOME_ASSISTANT_OFF = "Matikan Asisten Game";
        public static final String SCREENSHOT_SUBDIR = "GameBooster/Screenshots";
        public static final String SCREENSHOT_NO_PROJECTION =
            "Tidak bisa tangkap layar tanpa MediaProjection aktif, nyalakan Sound Radar atau Rekam Layar dulu";
        public static final String HONEST_OVERLAY_NOTE =
            "Overlay di luar game: TIDAK menyuntik/mengubah APK game dan TIDAK membaca memori game.";
        public static final String[] MAIN_BOOST_STEPS = new String[] {
            "Terapkan Profil", "Jalankan BOOST", "Nyalakan Game Mode", "Nyalakan Overlay FPS & Asisten", "Buka Game"
        };

        /** Tab tepi / bubble tertutup: FLAG_NOT_FOCUSABLE (jangan blokir sentuhan game). Panel terbuka: fokus aktif. */
        public static int computeWindowFlags(boolean expanded, int flagNotFocusable,
                                             int flagNotTouchModal, int flagKeepScreenOn) {
            return expanded
                ? (flagNotTouchModal | flagKeepScreenOn)
                : (flagNotFocusable | flagKeepScreenOn);
        }

        /** Panel samping terbuka: tombol dapat diklik + sentuhan di luar panel menutup panel. */
        public static int computeSidePanelFlags(int flagNotTouchModal, int flagWatchOutsideTouch,
                                                int flagKeepScreenOn) {
            return flagNotTouchModal | flagWatchOutsideTouch | flagKeepScreenOn;
        }

        /** Overlay Sound Radar: non-touchable, tanpa FLAG_SECURE (PIN dihapus di v2.17). */
        public static int computeRadarOverlayFlags(int flagNotFocusable, int flagNotTouchable,
                                                   int flagLayoutInScreen, int flagLayoutNoLimits) {
            return flagNotFocusable | flagNotTouchable | flagLayoutInScreen | flagLayoutNoLimits;
        }

        public static int clampEdgeY(int y, int screenHeight, int tabHeight) {
            int max = Math.max(0, screenHeight - tabHeight);
            if (y < 0) return 0;
            return Math.min(y, max);
        }

        public static int resolveEffectiveBrightness(boolean brightFullLocked, int requestedBright) {
            int clamped = Math.max(MIN_BRIGHT, Math.min(MAX_BRIGHT, requestedBright));
            return brightFullLocked ? MAX_BRIGHT : clamped;
        }

        public static int[] clampHudPosition(int x, int y, int screenW, int screenH, int bubbleW, int bubbleH) {
            if (screenW <= 0 || screenH <= 0) {
                return new int[] { x < 0 ? DEFAULT_HUD_X : x, y < 0 ? DEFAULT_HUD_Y : y };
            }
            int maxX = Math.max(0, screenW - Math.max(1, bubbleW));
            int maxY = Math.max(0, screenH - Math.max(1, bubbleH));
            if (x < 0 || y < 0 || x > maxX || y > maxY) {
                return new int[] { Math.min(DEFAULT_HUD_X, maxX), Math.min(DEFAULT_HUD_Y, maxY) };
            }
            return new int[] { x, y };
        }

        public static String formatLastPlayed(String gameName, String profileLabel) {
            if (gameName == null || gameName.trim().isEmpty()) {
                return "Terakhir dimainkan: belum ada";
            }
            String prof = (profileLabel == null || profileLabel.trim().isEmpty()) ? "Seimbang" : profileLabel;
            return "Terakhir dimainkan: " + gameName + " + " + prof;
        }

        public static String formatActiveStatus(String gameName) {
            if (gameName == null || gameName.trim().isEmpty()) {
                return "Status: Siap (pilih game di Boost)";
            }
            return "LingXuan aktif di " + gameName;
        }

        public static String formatClock(long epochMs) {
            return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(epochMs));
        }

        public static long msUntilNextMinute(long epochMs) {
            long rem = 60_000L - (Math.abs(epochMs) % 60_000L);
            return rem < 1000L ? 1000L : rem;
        }

        public static String buildScreenshotFileName(long epochMs) {
            return "lingxuan_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date(epochMs)) + ".png";
        }

        public static String checkScreenshotPrecondition(boolean hasProjection) {
            return hasProjection ? null : SCREENSHOT_NO_PROJECTION;
        }

        public static String writePngToDirectory(File dir, String fileName, byte[] pngBytes) throws Exception {
            if (dir == null || fileName == null || fileName.trim().isEmpty()) {
                throw new IllegalArgumentException("Folder atau nama file tangkap layar tidak valid");
            }
            if (pngBytes == null || pngBytes.length < 8) {
                throw new IllegalArgumentException("Data PNG tangkap layar kosong");
            }
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Gagal membuat folder " + dir.getAbsolutePath());
            }
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            try {
                fos.write(pngBytes);
            } finally {
                fos.close();
            }
            return out.getAbsolutePath();
        }
    }

    private static final List<String> pendingLogs = new ArrayList<String>();

    public static void recordLog(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        synchronized (pendingLogs) {
            if (pendingLogs.size() >= 200) pendingLogs.remove(0);
            pendingLogs.add("[" + ts + "] " + msg);
        }
    }

    public static List<String> drainLogs() {
        synchronized (pendingLogs) {
            if (pendingLogs.isEmpty()) return new ArrayList<String>();
            List<String> copy = new ArrayList<String>(pendingLogs);
            pendingLogs.clear();
            return copy;
        }
    }

    /** Boost latar bersama (dipakai MainActivity & tombol Boost Cepat di panel in-game). */
    public static String runQuickBoostSync(Context ctx, String targetGamePkg) {
        SysStats.RamInfo before = SysStats.readRam(ctx);
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        PackageManager pm = ctx.getPackageManager();
        String selfPkg = ctx.getPackageName();
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        Set<String> protectedPkgs = Automation.AppPolicy.loadProtected(prefs);
        Set<String> customGamePkgs = GameStats.CustomGames.loadPkgSet(prefs);
        Set<String> alwaysCloseRaw = Automation.AppPolicy.loadAlwaysClose(prefs);
        Set<String> alwaysCloseEffective = Automation.AppPolicy.resolveEffectiveAlwaysClose(alwaysCloseRaw, protectedPkgs);

        int killedReq = 0;
        int protectedSkipped = 0;
        String killErr = "";
        try {
            List<ApplicationInfo> apps = pm != null ? pm.getInstalledApplications(0) : null;
            if (apps != null) {
                for (ApplicationInfo ai : apps) {
                    if (ai == null || ai.packageName == null) continue;
                    String pkg = ai.packageName;
                    if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                    if (pkg.equals(selfPkg)) continue;
                    if (pkg.equals(ShizukuHelper.MANAGER_PKG)) continue;
                    if (pkg.equals(targetGamePkg) || Games.isKnownGame(pkg) || customGamePkgs.contains(pkg)) continue;
                    if (Automation.AppPolicy.isProtected(pkg, protectedPkgs)) {
                        protectedSkipped++;
                        continue;
                    }
                    if (am != null) {
                        am.killBackgroundProcesses(pkg);
                        killedReq++;
                    }
                }
            }
        } catch (Exception e) {
            killErr = " | killBackgroundProcesses error: " + e.getMessage();
        }

        StringBuilder shNote = new StringBuilder();
        if (ShizukuHelper.isGranted()) {
            ShizukuHelper.Result trim = ShizukuHelper.exec("pm trim-caches 999999999999", 8000);
            shNote.append(" | Shizuku pm trim-caches: ")
                .append(trim.ok ? "OK" : ("GAGAL (" + trim.summary() + ")"));

            int fsOk = 0, fsFail = 0;
            for (String pkg : alwaysCloseEffective) {
                if (!Automation.AppPolicy.canStopApp(pkg, selfPkg, targetGamePkg, protectedPkgs)) continue;
                ShizukuHelper.Result fs = ShizukuHelper.exec("am force-stop " + pkg, 4000);
                if (fs.ok) fsOk++; else fsFail++;
            }
            if (!alwaysCloseEffective.isEmpty()) {
                shNote.append(" | selalu-tutup force-stop: ").append(fsOk).append(" OK, ").append(fsFail).append(" gagal");
            } else {
                shNote.append(" | selalu-tutup: 0 dipilih");
            }
        } else {
            int fbOk = 0;
            if (am != null) {
                for (String pkg : alwaysCloseEffective) {
                    if (!Automation.AppPolicy.canStopApp(pkg, selfPkg, targetGamePkg, protectedPkgs)) continue;
                    try {
                        am.killBackgroundProcesses(pkg);
                        fbOk++;
                    } catch (Exception ignored) {}
                }
            }
            shNote.append(" | Shizuku nonaktif (fallback killBackgroundProcesses");
            if (!alwaysCloseEffective.isEmpty()) {
                shNote.append(", selalu-tutup: ").append(fbOk);
            }
            shNote.append(")");
        }
        if (protectedSkipped > 0 || !protectedPkgs.isEmpty()) {
            shNote.append(" | dilindungi: ").append(protectedPkgs.size()).append(" app aman");
        }

        // Tahap Boost Sistem via Shizuku (v2.12.0, non-blocking bila gagal atau Shizuku nonaktif)
        List<String> sysLines = Automation.SystemBoost.applySync(ctx);
        int sysOk = 0, sysFail = 0;
        for (String sl : sysLines) {
            recordLog(sl);
            if (sl.startsWith("[OK]")) sysOk++;
            else if (sl.startsWith("[GAGAL]")) sysFail++;
        }
        if (sysOk > 0 || sysFail > 0) {
            shNote.append(" | Boost Sistem: ").append(sysOk).append(" OK");
            if (sysFail > 0) shNote.append(", ").append(sysFail).append(" gagal");
        }

        try { Thread.sleep(250); } catch (InterruptedException ignored) {}
        SysStats.RamInfo after = SysStats.readRam(ctx);
        long freedMb = after.availMb - before.availMb;
        return "BOOST selesai: " + killedReq + " app diminta stop. " +
            "RAM bebas: " + before.availMb + " MB -> " + after.availMb + " MB (" +
            (freedMb >= 0 ? "+" : "") + freedMb + " MB)" + killErr + shNote;
    }

    /** Reuse logika Blokir Update / Penghemat Data (auto-sync OFF + appops Play Store). */
    public static void setBackgroundDataBlockedSync(Context ctx, boolean block, List<String> lines) {
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        if (block) {
            try {
                if (!prefs.getBoolean("gm_saved_sync", false)) {
                    boolean prevSync = ContentResolver.getMasterSyncAutomatically();
                    prefs.edit().putBoolean("gm_prev_sync", prevSync).putBoolean("gm_saved_sync", true).apply();
                }
                ContentResolver.setMasterSyncAutomatically(false);
                lines.add("[OK] Auto-sync dimatikan (setMasterSyncAutomatically(false)).");
            } catch (Exception e) {
                lines.add("[GAGAL] Matikan auto-sync: " + e.getMessage());
            }
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result rv = ShizukuHelper.exec(
                    "cmd appops set " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND ignore", 4000);
                ShizukuHelper.exec(
                    "cmd appops set " + PLAY_STORE_PKG + " RUN_ANY_IN_BACKGROUND ignore", 4000);
                if (rv.ok) {
                    prefs.edit().putBoolean("gm_saved_vending_op", true).apply();
                    lines.add("[OK] Blokir data latar: appops " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND ignore (" + rv.summary() + ")");
                } else {
                    lines.add("[GAGAL] appops Play Store via Shizuku: " + rv.summary());
                }
            } else {
                lines.add("[INFO] Batasi latar Play Store (appops) butuh Shizuku; pakai tombol 'Buka Pengaturan Play Store' untuk matikan auto-update manual.");
            }
        } else {
            if (prefs.getBoolean("gm_saved_sync", false)) {
                try {
                    boolean prevSync = prefs.getBoolean("gm_prev_sync", true);
                    ContentResolver.setMasterSyncAutomatically(prevSync);
                    lines.add("[OK] Auto-sync dikembalikan ke " + (prevSync ? "ON" : "OFF") + ".");
                } catch (Exception e) {
                    lines.add("[GAGAL] Kembalikan auto-sync: " + e.getMessage());
                }
                prefs.edit().putBoolean("gm_saved_sync", false).apply();
            }
            if (prefs.getBoolean("gm_saved_vending_op", false)) {
                if (ShizukuHelper.isGranted()) {
                    ShizukuHelper.Result rv = ShizukuHelper.exec(
                        "cmd appops set " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND allow", 4000);
                    ShizukuHelper.exec(
                        "cmd appops set " + PLAY_STORE_PKG + " RUN_ANY_IN_BACKGROUND allow", 4000);
                    if (rv.ok) {
                        lines.add("[OK] appops " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND dikembalikan ke allow.");
                        prefs.edit().putBoolean("gm_saved_vending_op", false).apply();
                    } else {
                        lines.add("[GAGAL] Kembalikan appops Play Store: " + rv.summary());
                    }
                } else {
                    lines.add("[GAGAL] Tidak bisa kembalikan appops Play Store (Shizuku tidak aktif).");
                }
            }
        }
    }

    /** Reuse inti penerapan profil (refresh rate, game driver, animasi, brightness) untuk MainActivity & Otomatisasi. */
    public static List<String> applyProfileCoreSync(Context ctx, Games.Profile p, String gamePkg) {
        List<String> lines = new ArrayList<String>();
        boolean canWriteSys = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx);
        boolean hasShizuku = ShizukuHelper.isGranted();

        boolean hzOk = false;
        if (hasShizuku) {
            ShizukuHelper.Result r1 = ShizukuHelper.exec("settings put system peak_refresh_rate " + p.peakHz + ".0", 3000);
            ShizukuHelper.Result r2 = ShizukuHelper.exec("settings put system min_refresh_rate " + p.minHz + ".0", 3000);
            ShizukuHelper.exec("settings put system user_refresh_rate " + p.peakHz, 3000);
            if (r1.ok && r2.ok) {
                hzOk = true;
                lines.add("[OK] Refresh rate " + p.peakHz + "/" + p.minHz + "Hz via Shizuku");
            } else {
                lines.add("[GAGAL] Refresh rate via Shizuku: " + r1.summary() + " / " + r2.summary());
            }
        }
        if (!hzOk) {
            if (canWriteSys) {
                try {
                    Settings.System.putString(ctx.getContentResolver(), "peak_refresh_rate", p.peakHz + ".0");
                    Settings.System.putString(ctx.getContentResolver(), "min_refresh_rate", p.minHz + ".0");
                    Settings.System.putString(ctx.getContentResolver(), "user_refresh_rate", String.valueOf(p.peakHz));
                    lines.add("[OK] Refresh rate " + p.peakHz + "/" + p.minHz + "Hz via Settings.System");
                } catch (Exception e) {
                    lines.add("[GAGAL] Refresh rate via Settings.System: " + e.getMessage());
                }
            } else {
                lines.add("[GAGAL] Refresh rate: butuh izin WRITE_SETTINGS atau Shizuku");
            }
        }

        if (gamePkg != null && !gamePkg.isEmpty()) {
            String gdVal = p.gameDriver ? gamePkg : "";
            if (hasShizuku) {
                String cmd = p.gameDriver
                    ? "settings put global game_driver_opt_in_app " + gamePkg
                    : "settings delete global game_driver_opt_in_app";
                ShizukuHelper.Result rg = ShizukuHelper.exec(cmd, 3000);
                if (rg.ok) lines.add("[OK] game_driver_opt_in_app=" + (gdVal.isEmpty() ? "(hapus)" : gdVal) + " via Shizuku");
                else lines.add("[GAGAL] game_driver_opt_in_app via Shizuku: " + rg.summary());
            } else {
                try {
                    Settings.Global.putString(ctx.getContentResolver(), "game_driver_opt_in_app", gdVal);
                    lines.add("[OK] game_driver_opt_in_app via Settings.Global");
                } catch (Exception e) {
                    lines.add("[GAGAL] game_driver_opt_in_app: butuh Shizuku atau WRITE_SECURE_SETTINGS (" + e.getMessage() + ")");
                }
            }
        }

        String[] animKeys = new String[] {
            "window_animation_scale", "transition_animation_scale", "animator_duration_scale"
        };
        if (hasShizuku) {
            boolean allOk = true;
            String lastErr = "";
            for (String k : animKeys) {
                ShizukuHelper.Result ra = ShizukuHelper.exec("settings put global " + k + " " + p.animScale, 3000);
                if (!ra.ok) { allOk = false; lastErr = ra.summary(); }
            }
            if (allOk) lines.add("[OK] Animation scale " + p.animScale + "x via Shizuku");
            else lines.add("[GAGAL] Animation scale via Shizuku: " + lastErr);
        } else {
            try {
                for (String k : animKeys) {
                    Settings.Global.putString(ctx.getContentResolver(), k, p.animScale);
                }
                lines.add("[OK] Animation scale " + p.animScale + "x via Settings.Global");
            } catch (Exception e) {
                lines.add("[GAGAL] Animation scale: butuh Shizuku atau WRITE_SECURE_SETTINGS");
            }
        }

        int effBright = PanelSpec.resolveEffectiveBrightness(isBrightFullLocked(ctx), p.brightness);
        lines.add(applyBrightnessManualSync(ctx, effBright, false));
        return lines;
    }

    // Penerapan profil lengkap (dipakai bersama oleh MainActivity.applyProfile dan panel in-game).
    public static List<String> applyProfileSync(Context ctx, Games.Profile p, String gamePkg) {
        List<String> lines = applyProfileCoreSync(ctx, p, gamePkg);
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        if (p.disableAutoSync || p.blockUpdate) {
            if (prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, true)) {
                setBackgroundDataBlockedSync(ctx, true, lines);
            } else {
                lines.add("[INFO] Penghemat Data nonaktif, sinkronisasi dan data latar tidak diblokir.");
            }
        }
        if (p.blockUpdate) {
            prefs.edit().putBoolean("gm_active", true).apply();
            BoostTileService.requestListeningState(ctx);
        }
        return lines;
    }

    // Terapkan volume media per game sebelum game dibuka; simpan volume lama sekali per sesi.
    public static String applyMediaVolumeForGameSync(Context ctx, String gamePkg, String gameName) {
        if (ctx == null || gamePkg == null || gamePkg.isEmpty()) return null;
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        int pct = GameStats.MediaVolume.loadPct(prefs, gamePkg);
        if (pct == GameStats.MediaVolume.UNSET) return null;
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) {
            return "[GAGAL] Volume media (" + gameName + "): AudioManager tidak tersedia.";
        }
        try {
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if (max <= 0) {
                return "[GAGAL] Volume media (" + gameName + "): batas volume tidak terbaca.";
            }
            if (!prefs.contains(GameStats.MediaVolume.PREF_PREV_INDEX)) {
                int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                prefs.edit()
                    .putInt(GameStats.MediaVolume.PREF_PREV_INDEX, cur)
                    .putInt(GameStats.MediaVolume.PREF_PREV_MAX, max)
                    .apply();
            }
            int targetIdx = GameStats.MediaVolume.pctToIndex(pct, max);
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0);
            return "[OK] Volume media (" + gameName + ") diatur ke " + pct + "% (" + targetIdx + "/" + max + ").";
        } catch (Exception e) {
            return "[GAGAL] Volume media (" + gameName + "): " + e.getMessage();
        }
    }

    // Pulihkan volume media ke nilai sebelum game dibuka lalu hapus simpanan sesi.
    public static String restoreMediaVolumeSync(Context ctx, String reason) {
        if (ctx == null) return null;
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        if (!prefs.contains(GameStats.MediaVolume.PREF_PREV_INDEX)) return null;
        int prevIdx = prefs.getInt(GameStats.MediaVolume.PREF_PREV_INDEX, -1);
        prefs.edit()
            .remove(GameStats.MediaVolume.PREF_PREV_INDEX)
            .remove(GameStats.MediaVolume.PREF_PREV_MAX)
            .apply();
        if (prevIdx < 0) return null;
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) {
            return "[GAGAL] Pulihkan volume media (" + reason + "): AudioManager tidak tersedia.";
        }
        try {
            int curMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if (curMax <= 0) {
                return "[GAGAL] Pulihkan volume media (" + reason + "): batas volume tidak terbaca.";
            }
            int safeIdx = Math.max(0, Math.min(curMax, prevIdx));
            am.setStreamVolume(AudioManager.STREAM_MUSIC, safeIdx, 0);
            return "[OK] Volume media dipulihkan (" + reason + "): " + safeIdx + "/" + curMax + ".";
        } catch (Exception e) {
            return "[GAGAL] Pulihkan volume media (" + reason + "): " + e.getMessage();
        }
    }

    /** Nyalakan Game Mode otomatis untuk Jadwal Game Mode (brightness lock + blokir update, tanpa DND). */
    public static List<String> enableGameModeAutoSync(Context ctx) {
        List<String> lines = new ArrayList<String>();
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        int targetBright = PanelSpec.resolveEffectiveBrightness(
            isBrightFullLocked(prefs), prefs.getInt("gm_target_bright", 255));
        lines.add(applyBrightnessManualSync(ctx, targetBright, true));
        if (prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, true)) {
            setBackgroundDataBlockedSync(ctx, true, lines);
        } else {
            lines.add("[INFO] Penghemat Data nonaktif, sinkronisasi dan data latar tidak diblokir.");
        }
        List<String> thermalLines = Automation.ThermalOverride.applyIfEnabledSync(ctx);
        if (!thermalLines.isEmpty()) lines.addAll(thermalLines);
        prefs.edit()
            .putBoolean("gm_active", true)
            .putBoolean(Automation.Schedule.PREF_TRIGGERED, true)
            .apply();
        BoostTileService.requestListeningState(ctx);
        lines.add("[OK] Jadwal Game Mode: Game Mode menyala otomatis (blokir update + brightness lock).");
        return lines;
    }

    /** Kembalikan pengaturan Game Mode (dipakai MainActivity & tombol Stop Booster di panel in-game). */
    public static List<String> restoreGameModeSync(Context ctx) {
        List<String> lines = new ArrayList<String>();
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);

        List<String> coolerRestore = Automation.AutoCooler.restoreSync(ctx, "Stop Booster");
        if (!coolerRestore.isEmpty()) lines.addAll(coolerRestore);
        List<String> thermalRestore = Automation.ThermalOverride.resetSync(ctx, "Stop Booster");
        if (!thermalRestore.isEmpty()) lines.addAll(thermalRestore);
        List<String> bypassRestore = BypassCharging.restoreSync(ctx, "Stop Booster");
        if (!bypassRestore.isEmpty()) lines.addAll(bypassRestore);

        if (prefs.getBoolean("gm_saved_sys", false)) {
            if (Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)) {
                try {
                    int prevMode = prefs.getInt("gm_prev_bmode", Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
                    int prevBright = prefs.getInt("gm_prev_bval", 150);
                    int prevRot = prefs.getInt("gm_prev_rot", 1);
                    ContentResolver cr = ctx.getContentResolver();
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, prevMode);
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, prevBright);
                    Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, prevRot);
                    lines.add("[OK] Brightness (" + prevBright + "/255, mode=" + prevMode + ") & auto-rotate dikembalikan ke semula.");
                } catch (Exception e) {
                    lines.add("[GAGAL] Kembalikan brightness/rotasi: " + e.getMessage());
                }
            } else {
                lines.add("[GAGAL] Tidak bisa kembalikan brightness/rotasi (izin WRITE_SETTINGS dicabut).");
            }
        }

        if (prefs.getBoolean("gm_saved_sync", false)) {
            try {
                boolean prevSync = prefs.getBoolean("gm_prev_sync", true);
                ContentResolver.setMasterSyncAutomatically(prevSync);
                lines.add("[OK] Auto-sync dikembalikan ke " + (prevSync ? "ON" : "OFF") + ".");
            } catch (Exception e) {
                lines.add("[GAGAL] Kembalikan auto-sync: " + e.getMessage());
            }
        }

        if (prefs.getBoolean("gm_saved_vending_op", false)) {
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result rv = ShizukuHelper.exec(
                    "cmd appops set " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND allow", 4000);
                ShizukuHelper.exec(
                    "cmd appops set " + PLAY_STORE_PKG + " RUN_ANY_IN_BACKGROUND allow", 4000);
                if (rv.ok) {
                    lines.add("[OK] appops " + PLAY_STORE_PKG + " RUN_IN_BACKGROUND dikembalikan ke allow.");
                    prefs.edit().putBoolean("gm_saved_vending_op", false).apply();
                } else {
                    lines.add("[GAGAL] Kembalikan appops Play Store: " + rv.summary());
                }
            } else {
                lines.add("[GAGAL] Tidak bisa kembalikan appops Play Store (Shizuku tidak aktif).");
            }
        }

        boolean hadDataSaver = prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, false)
            || prefs.getBoolean(Automation.DataSaver.PREF_APPLIED, false);
        if (hadDataSaver) {
            lines.add("[OK] Penghemat Data dipulihkan (auto-sync dan data latar normal).");
        }

        String sessionMsg = finalizeSessionSync(ctx);
        if (sessionMsg != null && !sessionMsg.isEmpty()) lines.add(sessionMsg);

        IpadView.RestoreResult ipadRes = IpadView.restoreSync(ctx, "Stop Booster", false);
        if (ipadRes.message != null && !ipadRes.message.isEmpty()) {
            lines.add(ipadRes.message);
        }
        String dpiMsg = restoreDpiOverrideSync(ctx, "Stop Booster");
        if (dpiMsg != null && !dpiMsg.isEmpty()) lines.add(dpiMsg);
        String volMsg = restoreMediaVolumeSync(ctx, "Stop Booster");
        if (volMsg != null && !volMsg.isEmpty()) lines.add(volMsg);
        List<String> sysRestore = Automation.SystemBoost.restoreSync(ctx, "Stop Booster");
        if (!sysRestore.isEmpty()) lines.addAll(sysRestore);

        prefs.edit()
            .putBoolean("gm_active", false)
            .putBoolean(PREF_BRIGHT_FULL_LOCK, false)
            .putBoolean("gm_saved_sys", false)
            .putBoolean("gm_saved_sync", false)
            .putBoolean(Automation.DataSaver.PREF_APPLIED, false)
            .putBoolean(Automation.Schedule.PREF_TRIGGERED, false)
            .putString(PanelSpec.PREF_ACTIVE_GAME, "")
            .commit();
        AutoProfileEval evalAfterGm = evaluateAutoProfilesSync(ctx, SysStats.readBattery(ctx), SysStats.isPowerSaveMode(ctx));
        if (evalAfterGm.changed && evalAfterGm.lines != null) {
            lines.addAll(evalAfterGm.lines);
        }
        BoostTileService.requestListeningState(ctx);
        lines.add("[OK] Game Mode dimatikan & status booster dihentikan.");
        return lines;
    }

    // Evaluasi terpusat prioritas profil otomatis: Hemat sistem (No. 88) > Hemat <20% (No. 13) > Performa charging (No. 50).
    private static final Object AUTO_PROFILE_LOCK = new Object();

    public static final class AutoProfileEval {
        public final boolean changed;
        public final String summary;
        public final List<String> lines;
        public AutoProfileEval(boolean changed, String summary, List<String> lines) {
            this.changed = changed;
            this.summary = summary;
            this.lines = lines;
        }
    }

    public static AutoProfileEval evaluateAutoProfilesSync(Context ctx, SysStats.BatteryInfo bat, boolean sysPowerSaveOn) {
        if (ctx == null) return new AutoProfileEval(false, null, null);
        synchronized (AUTO_PROFILE_LOCK) {
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            boolean sysPsEnabled = prefs.getBoolean(Automation.SystemPowerSave.PREF_ENABLED, false);
            boolean autoBatEnabled = prefs.getBoolean(Automation.BatteryAuto.PREF_ENABLED, false);
            boolean autoBatTriggered = prefs.getBoolean(Automation.BatteryAuto.PREF_TRIGGERED, false);
            boolean chargePerfEnabled = prefs.getBoolean(Automation.ChargingPerf.PREF_ENABLED, false);
            boolean gmActive = prefs.getBoolean("gm_active", false);
            int batPct = bat != null ? bat.levelPct : -1;
            boolean charging = bat != null && bat.charging;

            int prevReason = prefs.getInt(Automation.ProfilePriority.PREF_ACTIVE_REASON,
                Automation.ProfilePriority.REASON_NONE);
            if (prevReason == Automation.ProfilePriority.REASON_NONE && autoBatTriggered) {
                prevReason = Automation.ProfilePriority.REASON_LOW_BATTERY;
                String legacyPrev = prefs.getString(Automation.BatteryAuto.PREF_PREV_PROFILE, "seimbang");
                prefs.edit()
                    .putInt(Automation.ProfilePriority.PREF_ACTIVE_REASON, prevReason)
                    .putString(Automation.ProfilePriority.PREF_BASE_PROFILE, legacyPrev)
                    .apply();
            }

            int nextReason = Automation.ProfilePriority.resolveReason(
                sysPsEnabled, sysPowerSaveOn, autoBatEnabled, autoBatTriggered,
                chargePerfEnabled, gmActive, charging, batPct);
            if (nextReason == prevReason) {
                return new AutoProfileEval(false, null, null);
            }

            long tEnd = prefs.getLong(GameStats.Tournament.PREF_END_MS, 0L);
            boolean tourneyOn = prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)
                && GameStats.Tournament.isActive(tEnd, System.currentTimeMillis());
            if (tourneyOn && nextReason == Automation.ProfilePriority.REASON_CHARGING_PERF) {
                return new AutoProfileEval(false, null, null);
            }

            String lastPkg = prefs.getString(PanelSpec.PREF_LAST_PKG, Games.LIST[1].pkg);
            List<String> lines = new ArrayList<String>();
            boolean keepLowBatFlag = autoBatEnabled && (
                nextReason == Automation.ProfilePriority.REASON_LOW_BATTERY
                || (autoBatTriggered && !(charging && batPct > Automation.BatteryAuto.RECOVER_THRESHOLD_PCT))
                || (gmActive && batPct >= 0 && batPct < Automation.BatteryAuto.LOW_THRESHOLD_PCT)
            );

            if (nextReason != Automation.ProfilePriority.REASON_NONE) {
                String baseId = (prevReason == Automation.ProfilePriority.REASON_NONE)
                    ? prefs.getString("active_profile", "seimbang")
                    : prefs.getString(Automation.ProfilePriority.PREF_BASE_PROFILE, "seimbang");
                Games.Profile baseProf = CustomProfiles.profileById(prefs, baseId);
                String targetId = Automation.ProfilePriority.targetProfileId(nextReason);
                Games.Profile target = CustomProfiles.profileById(prefs, targetId);

                int targetBright = PanelSpec.resolveEffectiveBrightness(isBrightFullLocked(prefs), target.brightness);
                prefs.edit()
                    .putString(Automation.ProfilePriority.PREF_BASE_PROFILE, baseProf.id)
                    .putInt(Automation.ProfilePriority.PREF_ACTIVE_REASON, nextReason)
                    .putBoolean(Automation.BatteryAuto.PREF_TRIGGERED, keepLowBatFlag)
                    .putString(Automation.BatteryAuto.PREF_PREV_PROFILE, baseProf.id)
                    .putBoolean(Automation.ChargingPerf.PREF_TRIGGERED,
                        nextReason == Automation.ProfilePriority.REASON_CHARGING_PERF)
                    .putString(Automation.ChargingPerf.PREF_PREV_PROFILE, baseProf.id)
                    .putBoolean(Automation.SystemPowerSave.PREF_TRIGGERED,
                        nextReason == Automation.ProfilePriority.REASON_SYS_POWER_SAVE)
                    .putString(Automation.SystemPowerSave.PREF_PREV_PROFILE, baseProf.id)
                    .putString("active_profile", target.id)
                    .putInt("gm_target_bright", targetBright)
                    .apply();

                lines.addAll(applyProfileCoreSync(ctx, target, lastPkg));
                String summary;
                if (nextReason == Automation.ProfilePriority.REASON_SYS_POWER_SAVE) {
                    summary = "Mode hemat sistem Android aktif, profil pindah ke Hemat (sebelumnya " + baseProf.label + ")";
                    lines.add("[OK] " + summary + ".");
                } else if (nextReason == Automation.ProfilePriority.REASON_LOW_BATTERY) {
                    summary = Automation.BatteryAuto.BANNER_TEXT + (batPct >= 0 ? (" (" + batPct + "%)") : "");
                    lines.add("[INFO] " + summary);
                    Automation.postBatteryAutoNotification(ctx, batPct);
                } else {
                    summary = "Charger tersambung saat Game Mode aktif, profil pindah ke Kompetisi (sebelumnya " + baseProf.label + ")";
                    lines.add("[OK] " + summary + ".");
                }
                return new AutoProfileEval(true, summary, lines);
            } else {
                String baseId = prefs.getString(Automation.ProfilePriority.PREF_BASE_PROFILE, "seimbang");
                Games.Profile baseProf = CustomProfiles.profileById(prefs, baseId);
                int baseBright = PanelSpec.resolveEffectiveBrightness(isBrightFullLocked(prefs), baseProf.brightness);
                prefs.edit()
                    .putInt(Automation.ProfilePriority.PREF_ACTIVE_REASON, Automation.ProfilePriority.REASON_NONE)
                    .putBoolean(Automation.BatteryAuto.PREF_TRIGGERED, false)
                    .putBoolean(Automation.ChargingPerf.PREF_TRIGGERED, false)
                    .putBoolean(Automation.SystemPowerSave.PREF_TRIGGERED, false)
                    .putString("active_profile", baseProf.id)
                    .putInt("gm_target_bright", baseBright)
                    .apply();

                lines.addAll(applyProfileCoreSync(ctx, baseProf, lastPkg));
                String summary;
                if (prevReason == Automation.ProfilePriority.REASON_SYS_POWER_SAVE) {
                    summary = "Mode hemat sistem Android mati, profil dipulihkan ke " + baseProf.label;
                } else if (prevReason == Automation.ProfilePriority.REASON_LOW_BATTERY) {
                    summary = "Baterai di atas 25% saat charging, profil dikembalikan ke " + baseProf.label;
                } else {
                    summary = "Charger dicabut atau Game Mode selesai, profil dipulihkan ke " + baseProf.label;
                }
                lines.add("[OK] " + summary + ".");
                return new AutoProfileEval(true, summary, lines);
            }
        }
    }

    public static boolean isBrightFullLocked(Context ctx) {
        if (ctx == null) return false;
        return isBrightFullLocked(ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE));
    }

    public static boolean isBrightFullLocked(SharedPreferences prefs) {
        return prefs != null && prefs.getBoolean(PREF_BRIGHT_FULL_LOCK, false);
    }

    public static void setBrightFullLock(Context ctx, boolean locked) {
        if (ctx == null) return;
        ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(PREF_BRIGHT_FULL_LOCK, locked)
            .commit();
    }

    /** Reuse simpan/kembalikan brightness Game Mode (dipakai MainActivity & slider panel samping). */
    public static String applyBrightnessManualSync(Context ctx, int targetBright, boolean alsoDisableRotate) {
        int val = CrosshairView.clamp(targetBright, MIN_BRIGHT, MAX_BRIGHT);
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        prefs.edit().putInt("gm_target_bright", val).commit();
        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(ctx)) {
            return "[GAGAL] Brightness (" + val + "/255): butuh izin WRITE_SETTINGS";
        }
        try {
            ContentResolver cr = ctx.getContentResolver();
            if (!prefs.getBoolean("gm_saved_sys", false)) {
                int prevMode = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 1);
                int prevBright = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 150);
                int prevRot = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1);
                prefs.edit()
                    .putInt("gm_prev_bmode", prevMode)
                    .putInt("gm_prev_bval", prevBright)
                    .putInt("gm_prev_rot", prevRot)
                    .putBoolean("gm_saved_sys", true)
                    .commit();
            }
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, val);
            int readBright = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, -1);
            int readMode = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, -1);
            if (readBright != val || readMode != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) {
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, val);
                readBright = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, -1);
                readMode = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, -1);
            }
            boolean exactOk = (readBright == val && readMode == Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            String readInfo = (readBright >= 0 ? (readBright + "/255") : "tidak terbaca")
                + (readMode != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL ? (", mode=" + readMode) : "");
            if (alsoDisableRotate) {
                Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0);
                if (exactOk) {
                    return "[OK] Brightness dikunci manual " + val + "/255 (terbaca " + readInfo + ") + auto-rotate mati.";
                }
                return "[INFO] Brightness diminta " + val + "/255 (terbaca " + readInfo + ") + auto-rotate mati.";
            }
            if (exactOk) {
                return "[OK] Brightness dikunci manual " + val + "/255 (terbaca " + readInfo + ").";
            }
            return "[INFO] Brightness diminta " + val + "/255 (terbaca " + readInfo + ").";
        } catch (Exception e) {
            return "[GAGAL] Atur brightness: " + e.getMessage();
        }
    }

    private WindowManager wm;
    private TextView hudView;
    private WindowManager.LayoutParams hudLp;
    private TextView edgeTabView;
    private WindowManager.LayoutParams edgeTabLp;
    private FrameLayout sidePanelRoot;
    private LinearLayout sidePanelCard;
    private WindowManager.LayoutParams sidePanelLp;
    private TextView panelTitle, panelClockView, panelStatsView, panelFeedbackView, panelBrightLabel, panelRecordStatusView;
    private TextView panelNotifFilterView;
    private SparklineView panelFpsSparkline;
    private SeekBar panelBrightSeek;
    private Button quickBoostBtn, crosshairToggleBtn, hudToggleBtn, viewModeToggleBtn, radarToggleBtn, screenshotBtn, recordToggleBtn, openAppBtn, stopBoosterBtn, ipadRestorePanelBtn, restoreAllPanelBtn, minimalToggleBtn;
    private LinearLayout panelProfilesBox;
    private final List<Button> panelProfileBtns = new ArrayList<Button>();
    private final List<String> panelProfileIds = new ArrayList<String>();
    private CrosshairView crosshairView;
    private WindowManager.LayoutParams crosshairLp;
    private MediaProjection sharedProjection;
    private MediaProjection.Callback sharedProjectionCb;
    private ViewModeOverlayView viewModeOverlayView;
    private WindowManager.LayoutParams viewModeLp;
    private SoundRadarView radarOverlayView;
    private WindowManager.LayoutParams radarLp;
    private SoundRadarEngine soundRadarEngine;
    private final GameplayRecorder gameplayRecorder = new GameplayRecorder();
    private Handler handler;
    private final SysStats.CpuSampler cpuSampler = new SysStats.CpuSampler();
    private final SparklineView.History fpsHistory = new SparklineView.History(PanelSpec.FPS_SPARKLINE_MAX);
    private final Automation.FpsDropMonitor fpsDropMonitor = new Automation.FpsDropMonitor();
    private static final Object SESSION_LOCK = new Object();
    private static final Object AUTO_JUNK_LOCK = new Object();
    private static volatile boolean autoJunkBusy = false;
    private static volatile long sSessionFpsSum = 0;
    private static volatile long sSessionFpsCount = 0;
    private static volatile float sSessionMaxTempC = -1f;
    private static volatile long lastLowRamBoostMs = 0L;
    private static volatile boolean lowRamBoostBusy = false;
    private volatile boolean coolerBusy = false;
    private volatile boolean thermalSafetyBusy = false;
    private String coolerHudLine = "";
    private String fpsDropHudLine = "";
    private long fpsDropHudUntilMs = 0L;
    private String lowRamHudLine = "";
    private long lowRamHudUntilMs = 0L;
    // v2.13.0: pengingat 100% (No. 99), suhu beku (No. 128), status thermal (No. 98), guard pulih-crash (No. 103)
    private String fullChargeHudLine = "";
    private long fullChargeHudUntilMs = 0L;
    private float frozenTempC = -1f;
    private int lastThermalStatus = SysStats.Thermal.UNSUPPORTED;
    private final Automation.CrashRecovery.Guard crashGuard = new Automation.CrashRecovery.Guard();
    // v2.15.0: status koneksi (No. 119), badge filter notifikasi (No. 101), pengikut penghemat data (No. 106)
    private SysStats.ConnStatus.Status lastConnStatus = null;
    private String notifFilterHudLine = "";
    private long notifFilterHudUntilMs = 0L;
    private volatile boolean sysDataSaverBusy = false;
    private volatile boolean autoBatBusy = false;
    private volatile boolean schedBusy = false;
    private volatile boolean restoreAllBusy = false;
    private volatile boolean profileApplyBusy = false;
    private volatile boolean autoBoostBusy = false;
    private volatile String lastObservedFgPkg = "";
    private volatile long lastAutoBoostTriggerMs = 0L;
    private int assistantTickCount = 0;
    private boolean powerSaveReceiverRegistered = false;
    private final BroadcastReceiver powerSaveReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            checkAutoProfiles(SysStats.readBattery(OverlayService.this));
        }
    };

    private volatile boolean quickBoostBusy = false;
    private volatile boolean screenshotBusy = false;
    private boolean samplingActive = false;
    private int frameCount = 0;
    private long lastFpsNs = 0;
    private volatile int currentFps = 0;
    private volatile int lastPingMs = -1;
    private volatile boolean pingInFlight = false;
    private int tick = 0;
    private boolean chargeAlertSentInCycle = false;
    private volatile boolean bypassControlBusy = false;
    private volatile String ipadWatchPkg = "";
    private volatile boolean ipadWatchSeenGame = false;
    private volatile int ipadWatchMisses = 0;
    private volatile boolean ipadWatchInFlight = false;

    private final Runnable ipadWatchTask = new Runnable() {
        @Override public void run() {
            if (!ipadWatchRunning) return;
            final boolean ipadActive = IpadView.isActive(OverlayService.this);
            final SharedPreferences wp = getSharedPreferences("gamebooster", MODE_PRIVATE);
            final boolean dpiActive = wp.getBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, false);
            final boolean sysBoostActive = Automation.SystemBoost.isActive(OverlayService.this);
            final boolean thermalActive = Automation.ThermalOverride.isActive(OverlayService.this);
            final boolean coolerActive = wp.getInt(Automation.AutoCooler.PREF_ACTIVE_STAGE, 0) > 0
                || wp.getBoolean(Automation.AutoCooler.PREF_SAVED_ORIG, false);
            final boolean bypassHeld = BypassCharging.currentState(OverlayService.this)
                != BypassCharging.Spec.STATE_IDLE;
            if (!ipadActive && !dpiActive && !sysBoostActive && !thermalActive && !coolerActive && !bypassHeld) {
                stopIpadWatch();
                stopSelfIfIdle();
                return;
            }
            final String pkg = ipadWatchPkg;
            final String cmd = IpadView.Spec.buildForegroundCheckCmd(pkg);
            if (cmd == null) {
                stopIpadWatch();
                stopSelfIfIdle();
                return;
            }
            if (!ipadWatchInFlight) {
                ipadWatchInFlight = true;
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            if (!ShizukuHelper.isGranted()) return;
                            ShizukuHelper.Result r = ShizukuHelper.exec(cmd, 3000);
                            if (!r.ok) return;
                            IpadView.Spec.WatchStatus st = IpadView.Spec.parseForegroundCheck(r.out, pkg);
                            if (st.resumedHasGame || st.pidAlive) {
                                ipadWatchSeenGame = true;
                            }
                            if (st.resumedHasGame) {
                                ipadWatchMisses = 0;
                            } else if (ipadWatchSeenGame && st.hasResumedInfo) {
                                ipadWatchMisses++;
                            }
                            if (IpadView.Spec.shouldAutoRestore(ipadWatchSeenGame, st, ipadWatchMisses)) {
                                final IpadView.RestoreResult rr = ipadActive
                                    ? IpadView.restoreSync(OverlayService.this, "Game keluar (" + pkg + ")", false)
                                    : null;
                                if (rr != null && rr.message != null && !rr.message.isEmpty()) {
                                    recordLog(rr.message);
                                }
                                final String dpiMsg = restoreDpiOverrideSync(OverlayService.this, "Game keluar (" + pkg + ")");
                                if (dpiMsg != null && !dpiMsg.isEmpty()) {
                                    recordLog(dpiMsg);
                                }
                                final List<String> sysRes = sysBoostActive
                                    ? Automation.SystemBoost.restoreSync(OverlayService.this, "Game keluar (" + pkg + ")")
                                    : java.util.Collections.<String>emptyList();
                                for (String sl : sysRes) recordLog(sl);
                                List<String> thRes = Automation.ThermalOverride.resetSync(OverlayService.this, "Game keluar (" + pkg + ")");
                                for (String tl : thRes) recordLog(tl);
                                List<String> coolRes = Automation.AutoCooler.restoreSync(OverlayService.this, "Game keluar (" + pkg + ")");
                                for (String cl : coolRes) recordLog(cl);
                                List<String> bpRes = BypassCharging.restoreSync(OverlayService.this, "Game keluar (" + pkg + ")");
                                for (String bl : bpRes) recordLog(bl);
                                // v2.13.0 (No. 103): game keluar tiba-tiba -> pemulihan penuh
                                // (langkah Pulihkan Semua). Guard sekali per sesi game; aplikasi
                                // tidak bisa membedakan crash dengan tutup paksa, keduanya aman
                                // karena pemulihan hanya mengembalikan pengaturan ke semula.
                                if (crashGuard.tryAcquire()) {
                                    SharedPreferences cp = getSharedPreferences("gamebooster", MODE_PRIVATE);
                                    if (cp.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)) {
                                        String prevId = cp.getString(GameStats.Tournament.PREF_PREV_PROFILE, "seimbang");
                                        Games.Profile prev = CustomProfiles.profileById(cp, prevId);
                                        cp.edit()
                                            .putBoolean(GameStats.Tournament.PREF_ACTIVE, false)
                                            .putLong(GameStats.Tournament.PREF_END_MS, 0)
                                            .putString("active_profile", prev.id)
                                            .putInt("gm_target_bright", prev.brightness)
                                            .apply();
                                        recordLog("[OK] Pulih Crash (1/5): Mode Turnamen diakhiri, profil kembali ke " + prev.label + ".");
                                    } else {
                                        recordLog("[OK] Pulih Crash (1/5): Mode Turnamen tidak aktif.");
                                    }
                                    List<String> gmLines = restoreGameModeSync(OverlayService.this);
                                    for (String l : gmLines) recordLog(l);
                                    String volMsg = restoreMediaVolumeSync(OverlayService.this, "Pulih Crash");
                                    if (volMsg != null && !volMsg.isEmpty()) recordLog(volMsg);
                                    recordLog("[INFO] " + Automation.CrashRecovery.LOG_MESSAGE);
                                }
                                final boolean anyOk = (rr != null && rr.ok)
                                    || (dpiMsg != null && dpiMsg.startsWith("[OK]"))
                                    || !sysRes.isEmpty();
                                if (handler != null) {
                                    handler.post(new Runnable() {
                                        @Override public void run() {
                                            stopIpadWatch();
                                            refreshPanelControls();
                                            if (anyOk) {
                                                Toast.makeText(OverlayService.this,
                                                    "Game keluar, layar dipulihkan otomatis", Toast.LENGTH_SHORT).show();
                                            }
                                            stopSelfIfIdle();
                                        }
                                    });
                                }
                            }
                        } finally {
                            ipadWatchInFlight = false;
                        }
                    }
                }).start();
            }
            if (ipadWatchRunning && handler != null) {
                handler.postDelayed(this, 3000);
            }
        }
    };

    private void startIpadWatch(String pkg) {
        if (!SysStats.isSafePackageName(pkg)) return;
        ipadWatchPkg = pkg;
        ipadWatchSeenGame = false;
        ipadWatchMisses = 0;
        crashGuard.arm();
        ipadWatchRunning = true;
        if (handler != null) {
            handler.removeCallbacks(ipadWatchTask);
            handler.postDelayed(ipadWatchTask, 3000);
        }
        refreshPanelControls();
        updateNotification();
    }

    private void stopIpadWatch() {
        ipadWatchRunning = false;
        ipadWatchPkg = "";
        ipadWatchSeenGame = false;
        ipadWatchMisses = 0;
        if (handler != null) {
            handler.removeCallbacks(ipadWatchTask);
        }
    }

    private void restoreIpadSyncBounded(final String reason) {
        final boolean ipadActive = IpadView.isActive(this);
        final SharedPreferences rp = getSharedPreferences("gamebooster", MODE_PRIVATE);
        final boolean dpiActive = rp.getBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, false);
        final boolean sysBoostActive = Automation.SystemBoost.isActive(this);
        final boolean thermalActive = Automation.ThermalOverride.isActive(this);
        final boolean coolerActive = rp.getInt(Automation.AutoCooler.PREF_ACTIVE_STAGE, 0) > 0
            || rp.getBoolean(Automation.AutoCooler.PREF_SAVED_ORIG, false);
        final boolean bypassHeld = BypassCharging.currentState(this)
            != BypassCharging.Spec.STATE_IDLE;
        if (!ipadActive && !dpiActive && !sysBoostActive && !thermalActive && !coolerActive && !bypassHeld) return;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                if (ipadActive) {
                    IpadView.RestoreResult rr = IpadView.restoreSync(OverlayService.this, reason, false);
                    if (rr.message != null && !rr.message.isEmpty()) {
                        recordLog(rr.message);
                    }
                }
                String dpiMsg = restoreDpiOverrideSync(OverlayService.this, reason);
                if (dpiMsg != null && !dpiMsg.isEmpty()) recordLog(dpiMsg);
                if (sysBoostActive) {
                    List<String> sysLines = Automation.SystemBoost.restoreSync(OverlayService.this, reason);
                    for (String sl : sysLines) recordLog(sl);
                }
                if (thermalActive) {
                    List<String> thLines = Automation.ThermalOverride.resetSync(OverlayService.this, reason);
                    for (String tl : thLines) recordLog(tl);
                }
                if (coolerActive) {
                    List<String> clLines = Automation.AutoCooler.restoreSync(OverlayService.this, reason);
                    for (String cl : clLines) recordLog(cl);
                }
                if (bypassHeld) {
                    List<String> bpLines = BypassCharging.restoreSync(OverlayService.this, reason);
                    for (String bl : bpLines) recordLog(bl);
                }
            }
        });
        t.start();
        try { t.join(2500); } catch (InterruptedException ignored) {}
    }

    private static String finalizeSessionSync(Context ctx) {
        if (ctx == null) return null;
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        long startMs = prefs.getLong(GameStats.PREF_SESSION_START_MS, 0);
        long fpsSum;
        long fpsCount;
        float maxTemp;
        synchronized (SESSION_LOCK) {
            fpsSum = sSessionFpsSum;
            fpsCount = sSessionFpsCount;
            maxTemp = sSessionMaxTempC;
            sSessionFpsSum = 0;
            sSessionFpsCount = 0;
            sSessionMaxTempC = -1f;
        }
        if (startMs <= 0) {
            return null;
        }
        long nowMs = System.currentTimeMillis();
        long durationMs = Math.max(0, nowMs - startMs);
        String pkg = prefs.getString(GameStats.PREF_SESSION_PKG, "");
        String gameName = prefs.getString(PanelSpec.PREF_LAST_GAME, pkg);
        String profile = prefs.getString(GameStats.PREF_SESSION_PROFILE, "");
        int avgFps = fpsCount > 0
            ? (int) Math.round((double) fpsSum / fpsCount) : -1;
        String summary = GameStats.buildSessionSummary(
            gameName.isEmpty() ? pkg : gameName, profile.isEmpty() ? "-" : profile,
            durationMs, avgFps, maxTemp);
        SharedPreferences.Editor ed = prefs.edit()
            .putString(GameStats.PREF_LAST_SESSION_SUMMARY, summary)
            .putLong(GameStats.PREF_LAST_SESSION_MS, nowMs)
            .putLong(GameStats.PREF_SESSION_START_MS, 0)
            .putString(GameStats.PREF_SESSION_PKG, "");
        if (avgFps >= 0) {
            int prevBest = prefs.getInt(GameStats.PREF_BEST_AVG_FPS, -1);
            if (avgFps > prevBest) ed.putInt(GameStats.PREF_BEST_AVG_FPS, avgFps);
        }
        long prevLongest = prefs.getLong(GameStats.PREF_LONGEST_SESSION_MS, 0L);
        if (durationMs > prevLongest) ed.putLong(GameStats.PREF_LONGEST_SESSION_MS, durationMs);
        if (pkg != null && !pkg.isEmpty()) {
            long prevMin = prefs.getLong(GameStats.statsMinutesKey(pkg), 0);
            int prevSessions = prefs.getInt(GameStats.statsSessionsKey(pkg), 0);
            ed.putLong(GameStats.statsMinutesKey(pkg), prevMin + durationMs / 60_000L)
              .putInt(GameStats.statsSessionsKey(pkg), prevSessions + 1)
              .putLong(GameStats.lastPlayedKey(pkg), nowMs);
        }
        ed.apply();
        return "[OK] Sesi selesai: " + summary;
    }

    /** v2.5.0 — pulihkan DPI override per game (reset / kembalikan density asli). */
    public static String restoreDpiOverrideSync(Context ctx, String reason) {
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        if (!prefs.getBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, false)) return null;
        int origOverride = prefs.getInt(GameStats.DpiPerGame.PREF_ORIG_DENSITY, -1);
        String cmd = GameStats.DpiPerGame.buildRestoreCommand(origOverride);
        String msg;
        if (!ShizukuHelper.isGranted()) {
            msg = "[GAGAL] Pulihkan DPI (" + reason + "): Shizuku tidak aktif — jalankan '" + cmd + "' manual.";
        } else {
            ShizukuHelper.Result r = ShizukuHelper.exec(cmd, 4000);
            msg = r.ok ? ("[OK] DPI dipulihkan (" + reason + "): " + cmd + ".")
                : ("[GAGAL] Pulihkan DPI (" + reason + "): " + r.summary());
        }
        prefs.edit()
            .putBoolean(GameStats.DpiPerGame.PREF_OVERRIDE_ACTIVE, false)
            .putInt(GameStats.DpiPerGame.PREF_ORIG_DENSITY, -1)
            .putString(GameStats.DpiPerGame.PREF_OVERRIDE_PKG, "")
            .apply();
        return msg;
    }

    private static TimeInterpolator easeOut() {
        if (Build.VERSION.SDK_INT >= 21) {
            return new PathInterpolator(ThemeSpec.EASE_X1, ThemeSpec.EASE_Y1, ThemeSpec.EASE_X2, ThemeSpec.EASE_Y2);
        }
        return new DecelerateInterpolator();
    }

    private final Choreographer.FrameCallback frameCb = new Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            if (!hudRunning && !panelExpanded) {
                samplingActive = false;
                return;
            }
            if (lastFpsNs == 0) lastFpsNs = frameTimeNanos;
            frameCount++;
            long elapsed = frameTimeNanos - lastFpsNs;
            if (elapsed >= 1_000_000_000L) {
                currentFps = (int) Math.round(frameCount * 1_000_000_000.0 / elapsed);
                lastMeasuredFps = currentFps;
                frameCount = 0;
                lastFpsNs = frameTimeNanos;
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private final Runnable refreshTask = new Runnable() {
        @Override public void run() {
            if (!hudRunning && !panelExpanded) {
                samplingActive = false;
                return;
            }
            tick++;
            final int cpu = cpuSampler.samplePercent(false); // jangan spam Shizuku tiap detik dari overlay
            SysStats.RamInfo ram = SysStats.readRam(OverlayService.this);
            SysStats.BatteryInfo bat = SysStats.readBattery(OverlayService.this);

            if ((tick % 3 == 1) && !pingInFlight) {
                pingInFlight = true;
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            lastPingMs = SysStats.pingDnsMs(1200);
                        } finally {
                            pingInFlight = false;
                        }
                    }
                }).start();
            }

            String cpuStr = cpu >= 0 ? (cpu + "%") : (cpu == -2 ? "..." : "-");
            // v2.13.0 (No. 128): suhu hanya segar saat Game Mode aktif; di luar itu pakai nilai beku.
            // v2.13.0 (No. 98): status thermal sistem dibaca tiap 3 detik (murah, satu panggilan binder).
            boolean gmNow = getSharedPreferences("gamebooster", MODE_PRIVATE).getBoolean("gm_active", false);
            if (gmNow && bat.tempC >= 0f) frozenTempC = bat.tempC;
            String tempStr = SysStats.TempGate.formatDisplayTemp(gmNow, bat.tempC, frozenTempC);
            if (tick % 3 == 1) {
                lastThermalStatus = SysStats.Thermal.readStatus(OverlayService.this);
            }
            int thermalStatus = lastThermalStatus;
            String pingStr = lastPingMs >= 0 ? (lastPingMs + "ms") : "-";

            long nowMs = System.currentTimeMillis();
            if (currentFps > 0 || lastMeasuredFps >= 0) {
                int fpsSample = Math.max(0, currentFps);
                fpsHistory.push(fpsSample);
                if (panelFpsSparkline != null && panelExpanded) {
                    panelFpsSparkline.addSample(fpsSample);
                }
                if (hudRunning && lastMeasuredFps >= 0) {
                    SharedPreferences p = getSharedPreferences("gamebooster", MODE_PRIVATE);
                    boolean alertOn = p.getBoolean(Automation.FpsDropMonitor.PREF_ENABLED, true);
                    int thr = Automation.FpsDropMonitor.clampThreshold(
                        p.getInt(Automation.FpsDropMonitor.PREF_THRESHOLD, Automation.FpsDropMonitor.DEFAULT_THRESHOLD));
                    String dropMsg = fpsDropMonitor.onSample(fpsSample, alertOn, thr, nowMs);
                    if (dropMsg != null) {
                        fpsDropHudLine = Automation.FpsDropMonitor.formatShortHudAlert(thr);
                        fpsDropHudUntilMs = nowMs + 5000L;
                        recordLog("[PERINGATAN] " + dropMsg);
                        setPanelFeedback(dropMsg);
                    }
                }
                // Akumulasi statistik sesi (FPS dan suhu maks) selama sesi aktif.
                SharedPreferences sessPrefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
                if (sessPrefs.getLong(GameStats.PREF_SESSION_START_MS, 0) > 0) {
                    synchronized (SESSION_LOCK) {
                        sSessionFpsSum += fpsSample;
                        sSessionFpsCount++;
                        if (bat.tempC >= 0f && (sSessionMaxTempC < 0f || bat.tempC > sSessionMaxTempC)) {
                            sSessionMaxTempC = bat.tempC;
                        }
                    }
                }
            }
            // Boost otomatis saat Game Mode aktif dan RAM bebas < 500 MB (cooldown 5 menit).
            SharedPreferences autoPrefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
            if (!lowRamBoostBusy && GameStats.LowRamAuto.shouldTrigger(gmNow, ram.availMb, lastLowRamBoostMs, nowMs)) {
                lowRamBoostBusy = true;
                lastLowRamBoostMs = nowMs;
                final String currentGamePkg = autoPrefs.getString(PanelSpec.PREF_LAST_PKG, "");
                final long availSnap = ram.availMb;
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            String res = runQuickBoostSync(OverlayService.this, currentGamePkg);
                            recordLog("[AUTO-RAM] RAM bebas " + availSnap + " MB: " + res);
                            if (handler != null) {
                                handler.post(new Runnable() {
                                    @Override public void run() {
                                        lowRamHudLine = "Auto-boost RAM (" + availSnap + "MB)";
                                        lowRamHudUntilMs = System.currentTimeMillis() + 5000L;
                                        setPanelFeedback("RAM menipis (" + availSnap + " MB): auto-boost selesai");
                                    }
                                });
                            }
                        } finally {
                            lowRamBoostBusy = false;
                        }
                    }
                }).start();
            }

            int pingColor = GameStats.PingColor.colorFor(GameStats.PingColor.level(lastPingMs));
            // v2.15.0 (No. 117): warna FPS seperti warna ping; (No. 120) Mode Minimalis hanya angka FPS.
            int fpsColor = GameStats.FpsColor.colorForFps(currentFps);
            boolean minimalMode = autoPrefs.getBoolean(PanelSpec.PREF_MINIMAL_MODE, false);
            // v2.15.0 (No. 101): badge HUD saat aplikasi yang diizinkan mengirim notifikasi (10 detik).
            long lastAllowedMs = autoPrefs.getLong(GameNotificationListener.NotifFilter.PREF_LAST_ALLOWED_MS, 0L);
            String lastAllowedApp = autoPrefs.getString(GameNotificationListener.NotifFilter.PREF_LAST_ALLOWED_APP, "");
            if (lastAllowedMs > 0L && lastAllowedApp != null && !lastAllowedApp.isEmpty()
                && (nowMs - lastAllowedMs) < 10_000L) {
                notifFilterHudLine = "Notif: " + lastAllowedApp;
                notifFilterHudUntilMs = lastAllowedMs + 10_000L;
            }
            if (hudView != null && hudRunning) {
                SpannableStringBuilder hudSb = new SpannableStringBuilder();
                int fpsStart = hudSb.length();
                hudSb.append("FPS ").append(String.valueOf(currentFps));
                hudSb.setSpan(new ForegroundColorSpan(fpsColor), fpsStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (!minimalMode) {
                hudSb.append(" | CPU ").append(cpuStr).append("\n")
                    .append("RAM ").append(String.valueOf(ram.usedMb))
                    .append("/").append(String.valueOf(ram.totalMb)).append("MB\n")
                    .append(tempStr).append(" | ");
                int pStart = hudSb.length();
                hudSb.append("Ping ").append(pingStr);
                hudSb.setSpan(new ForegroundColorSpan(pingColor), pStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (nowMs < fpsDropHudUntilMs && !fpsDropHudLine.isEmpty()) {
                    int fStart = hudSb.length();
                    hudSb.append("\n").append(fpsDropHudLine);
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.STATUS_DANGER), fStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (nowMs < lowRamHudUntilMs && !lowRamHudLine.isEmpty()) {
                    int rStart = hudSb.length();
                    hudSb.append("\n").append(lowRamHudLine);
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.ACCENT_GLOW), rStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                // v2.13.0 (No. 98): segmen status thermal sistem di HUD.
                int thStart = hudSb.length();
                hudSb.append("\n").append(SysStats.Thermal.formatHudSegment(thermalStatus));
                hudSb.setSpan(new ForegroundColorSpan(SysStats.Thermal.colorForStatus(thermalStatus)), thStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                // v2.15.0 (No. 119): segmen status koneksi di HUD (tanpa izin baru).
                if (lastConnStatus != null) {
                    hudSb.append("\n").append(SysStats.ConnStatus.formatShortHud(lastConnStatus));
                }
                // v2.13.0 (No. 99): catatan pengingat 100% di HUD (8 detik).
                if (nowMs < fullChargeHudUntilMs && !fullChargeHudLine.isEmpty()) {
                    int cStart = hudSb.length();
                    hudSb.append("\n").append(fullChargeHudLine);
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.ACCENT_GLOW), cStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                // v2.15.0 (No. 101): badge notifikasi yang lolos filter (10 detik).
                if (nowMs < notifFilterHudUntilMs && !notifFilterHudLine.isEmpty()) {
                    int nStart = hudSb.length();
                    hudSb.append("\n").append(notifFilterHudLine);
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.ACCENT_GLOW), nStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (screenRecordingRunning) {
                    int recStart = hudSb.length();
                    hudSb.append("\nREC ").append(GameplayRecorder.Spec.formatDurationMmSs(gameplayRecorder.getElapsedMs()));
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.STATUS_DANGER), recStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (coolerHudLine != null && !coolerHudLine.isEmpty()) {
                    int clStart = hudSb.length();
                    hudSb.append("\n").append(coolerHudLine);
                    hudSb.setSpan(new ForegroundColorSpan(ThemeSpec.ACCENT_GLOW), clStart, hudSb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                } // akhir blok Mode Minimalis (No. 120): hanya FPS bila aktif
                hudView.setTextColor(ThemeSpec.TEXT);
                hudView.setText(hudSb);
            }
            if (panelStatsView != null && panelExpanded) {
                SpannableStringBuilder psb = new SpannableStringBuilder();
                // v2.15.0 (No. 117): angka FPS berwarna seperti di HUD.
                int pfStart = psb.length();
                psb.append("FPS: ").append(String.valueOf(currentFps));
                psb.setSpan(new ForegroundColorSpan(fpsColor), pfStart, psb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                psb.append("  |  CPU: ").append(cpuStr).append("\n")
                    .append("RAM: ").append(String.valueOf(ram.usedMb))
                    .append("/").append(String.valueOf(ram.totalMb))
                    .append("MB (bebas ").append(String.valueOf(ram.availMb)).append("MB)\n")
                    .append("Suhu: ").append(tempStr).append("  |  ");
                int pStart = psb.length();
                psb.append("Ping: ").append(pingStr);
                psb.setSpan(new ForegroundColorSpan(pingColor), pStart, psb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                // v2.13.0 (No. 98): status thermal sistem di panel samping.
                int tpStart = psb.length();
                psb.append("\n").append(SysStats.Thermal.formatPanelSegment(thermalStatus, thermalStatus >= 0));
                psb.setSpan(new ForegroundColorSpan(SysStats.Thermal.colorForStatus(thermalStatus)), tpStart, psb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                // v2.15.0 (No. 119): status koneksi di panel samping.
                if (lastConnStatus != null) {
                    psb.append("\nKoneksi: ").append(SysStats.ConnStatus.formatStatus(lastConnStatus));
                }
                if (coolerHudLine != null && !coolerHudLine.isEmpty()) {
                    int clp = psb.length();
                    psb.append("\n").append(coolerHudLine);
                    psb.setSpan(new ForegroundColorSpan(ThemeSpec.ACCENT_GLOW), clp, psb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                panelStatsView.setTextColor(ThemeSpec.TEXT);
                panelStatsView.setText(psb);
                if (screenRecordingRunning) {
                    refreshRecordPanelUi();
                }
            }
            checkBypassChargingReminder(bat);
            checkBypassChargeControl(bat, gmNow);
            checkFullChargeReminder(bat);
            checkThermalAndAutoCooler(bat, gmNow);
            checkAutoProfiles(bat);
            if (tick % 3 == 0) checkAutoBoostExternal();
            if (tick % 5 == 1) checkGameModeSchedule();
            if (tick % 15 == 2) checkAutoJunkSchedule();
            // v2.15.0 (No. 119): segarkan status koneksi tiap 5 detik (tanpa izin baru).
            if (tick % 5 == 2) lastConnStatus = SysStats.ConnStatus.read();
            // v2.15.0 (No. 106): evaluasi pengikut Penghemat Data sistem tiap 30 detik.
            if (tick % 30 == 5) checkSystemDataSaver();
            if (handler != null) handler.postDelayed(this, 1000);
        }
    };

    private final Runnable clockTask = new Runnable() {
        @Override public void run() {
            if (!panelExpanded || panelClockView == null) return;
            long now = System.currentTimeMillis();
            panelClockView.setText(PanelSpec.formatClock(now));
            if (handler != null) {
                handler.postDelayed(this, PanelSpec.msUntilNextMinute(now));
            }
        }
    };

    private void checkBypassChargingReminder(SysStats.BatteryInfo bat) {
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(BypassCharging.Spec.PREF_ENABLED, false);
        int limit = BypassCharging.Spec.clampLimitPct(
            prefs.getInt(BypassCharging.Spec.PREF_LIMIT_PCT, BypassCharging.Spec.DEFAULT_LIMIT_PCT));
        boolean gmActive = prefs.getBoolean("gm_active", false);
        if (!bat.charging || (bat.levelPct >= 0 && bat.levelPct < limit - 2)) {
            chargeAlertSentInCycle = false;
            return;
        }
        if (!chargeAlertSentInCycle && BypassCharging.Spec.shouldAlert(enabled, gmActive, bat.charging, bat.levelPct, limit)) {
            chargeAlertSentInCycle = true;
            String alert = BypassCharging.Spec.formatLimitAlert(limit);
            BypassCharging.postLimitNotification(this, limit, bat.tempC);
            recordLog("[INFO] " + alert);
            setPanelFeedback(alert);
        }
    }

    // v2.19.0: kontrol pengisian best-effort via Shizuku (latar, tidak memblokir game).
    // Pemulihan tertunda selalu dicoba lagi; berhenti/lanjut mengikuti Spec.desiredState.
    private void checkBypassChargeControl(final SysStats.BatteryInfo bat, final boolean gmNow) {
        if (bypassControlBusy || bat == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean auto = prefs.getBoolean(BypassCharging.Spec.PREF_AUTO_ENABLED, false);
        int st = BypassCharging.currentState(this);
        if (!auto && st == BypassCharging.Spec.STATE_IDLE) return;
        bypassControlBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    List<String> lines = BypassCharging.evaluateSync(OverlayService.this, bat, gmNow);
                    for (String l : lines) recordLog(l);
                    if (!lines.isEmpty()) setPanelFeedback(lines.get(lines.size() - 1));
                } finally {
                    bypassControlBusy = false;
                }
            }
        }).start();
    }

    // v2.13.0 (No. 99): pengingat cabut charger saat baterai 100% (sekali per sesi pengisian;
    // state sekali-per-sesi dibagi dengan MainActivity lewat Automation.FullChargeReminder).
    private void checkFullChargeReminder(SysStats.BatteryInfo bat) {
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(Automation.FullChargeReminder.PREF_ENABLED, true);
        boolean gmActive = prefs.getBoolean("gm_active", false);
        if (Automation.FullChargeReminder.checkAndMarkOnce(enabled, gmActive, bat.charging, bat.levelPct)) {
            Automation.postFullChargeNotification(this);
            recordLog("[INFO] " + Automation.FullChargeReminder.MESSAGE);
            fullChargeHudLine = Automation.FullChargeReminder.HUD_SHORT;
            fullChargeHudUntilMs = System.currentTimeMillis() + 8000L;
            setPanelFeedback(Automation.FullChargeReminder.MESSAGE);
        }
    }

    private void checkThermalAndAutoCooler(final SysStats.BatteryInfo bat, final boolean gmNow) {
        final SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (!gmNow || bat == null || bat.tempC < 0f) {
            coolerHudLine = "";
            return;
        }
        final float tempC = bat.tempC;
        // Bagian D: keamanan wajib reset thermal override bila suhu >= 45°C
        if (!thermalSafetyBusy && Automation.ThermalOverride.shouldSafetyReset(
                Automation.ThermalOverride.isActive(this), tempC)) {
            thermalSafetyBusy = true;
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        List<String> logs = new ArrayList<String>();
                        final boolean triggered = Automation.ThermalOverride.safetyResetIfHotSync(
                            OverlayService.this, tempC, logs);
                        for (String l : logs) recordLog(l);
                        if (triggered && handler != null) {
                            handler.post(new Runnable() {
                                @Override public void run() {
                                    setPanelFeedback(Automation.ThermalOverride.TOAST_SAFETY_RESET);
                                    Toast.makeText(OverlayService.this,
                                        Automation.ThermalOverride.TOAST_SAFETY_RESET, Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    } finally {
                        thermalSafetyBusy = false;
                    }
                }
            }).start();
        }

        // Bagian F: Pendingin Otomatis bertahap (hanya memantau saat Game Mode aktif, histeresis 2°C)
        boolean coolerEnabled = prefs.getBoolean(Automation.AutoCooler.PREF_ENABLED, true);
        int startThr = Automation.AutoCooler.clampThreshold(
            prefs.getInt(Automation.AutoCooler.PREF_THRESHOLD_C, Automation.AutoCooler.DEFAULT_THRESHOLD_C));
        int curStage = prefs.getInt(Automation.AutoCooler.PREF_ACTIVE_STAGE, Automation.AutoCooler.STAGE_OFF);
        final int targetStage = Automation.AutoCooler.evaluateStage(coolerEnabled, gmNow, startThr, curStage, tempC);
        coolerHudLine = Automation.AutoCooler.hudLineForStage(targetStage);
        if (targetStage != curStage && !coolerBusy) {
            coolerBusy = true;
            final String activePkg = prefs.getString(PanelSpec.PREF_LAST_PKG, "");
            final boolean isFlash = "com.tencent.igfit".equals(activePkg);
            new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        List<String> logs = Automation.AutoCooler.applyStageSync(
                            OverlayService.this, targetStage, tempC, activePkg, isFlash);
                        for (String l : logs) recordLog(l);
                        final String hudMsg = Automation.AutoCooler.hudLineForStage(targetStage);
                        if (handler != null) {
                            handler.post(new Runnable() {
                                @Override public void run() {
                                    coolerHudLine = hudMsg;
                                    if (!hudMsg.isEmpty()) setPanelFeedback(hudMsg);
                                }
                            });
                        }
                    } finally {
                        coolerBusy = false;
                    }
                }
            }).start();
        }
    }

    private void checkAutoProfiles(final SysStats.BatteryInfo bat) {
        if (autoBatBusy) return;
        autoBatBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    boolean sysPsOn = SysStats.isPowerSaveMode(OverlayService.this);
                    final AutoProfileEval ev = evaluateAutoProfilesSync(OverlayService.this, bat, sysPsOn);
                    if (ev.changed) {
                        if (ev.lines != null) {
                            for (String l : ev.lines) recordLog(l);
                        }
                        if (handler != null) {
                            handler.post(new Runnable() {
                                @Override public void run() {
                                    if (ev.summary != null) setPanelFeedback(ev.summary);
                                    refreshPanelControls();
                                }
                            });
                        }
                    }
                } finally {
                    autoBatBusy = false;
                }
            }
        }).start();
    }

    // Poll UsageStats ringan saat hanya tab tepi asisten yang aktif (tanpa HUD/panel).
    private final Runnable assistantAutoBoostTask = new Runnable() {
        @Override public void run() {
            if (!assistantRunning || samplingActive) return;
            assistantTickCount++;
            checkAutoBoostExternal();
            if (assistantTickCount % 5 == 0) checkAutoJunkSchedule();
            if (handler != null && assistantRunning && !samplingActive) {
                handler.postDelayed(this, 3000L);
            }
        }
    };

    private void checkAutoBoostExternal() {
        if (autoBoostBusy) return;
        final SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (!prefs.getBoolean(Automation.AutoBoost.PREF_ENABLED, false)) {
            lastObservedFgPkg = "";
            return;
        }
        autoBoostBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    boolean enabled = prefs.getBoolean(Automation.AutoBoost.PREF_ENABLED, false);
                    boolean permGranted = SysStats.hasUsageStatsPermission(OverlayService.this);
                    if (!enabled || !permGranted) return;

                    String fgPkg = SysStats.queryForegroundPackage(OverlayService.this, 10_000L);
                    if (fgPkg == null || fgPkg.isEmpty()) return;

                    String prevFg = lastObservedFgPkg;
                    lastObservedFgPkg = fgPkg;

                    boolean gmActive = prefs.getBoolean("gm_active", false);
                    final Games.Game game = GameStats.CustomGames.findGameByPkg(prefs, fgPkg);
                    long nowMs = System.currentTimeMillis();
                    if (!Automation.AutoBoost.shouldTrigger(
                            enabled, permGranted, gmActive, fgPkg, prevFg, game != null, lastAutoBoostTriggerMs, nowMs)) {
                        return;
                    }
                    lastAutoBoostTriggerMs = nowMs;
                    runAutoBoostChainSync(game, nowMs);
                } finally {
                    autoBoostBusy = false;
                }
            }
        }).start();
    }

    private void runAutoBoostChainSync(final Games.Game g, long startMs) {
        if (g == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        String perGame = prefs.getString("game_prof_" + g.pkg, null);
        String profId = perGame != null ? perGame : prefs.getString("active_profile", "seimbang");
        Games.Profile prof = CustomProfiles.profileById(prefs, profId);

        recordLog("[AUTO-BOOST] Game terdeteksi di foreground: " + g.name + " (" + g.pkg + "), profil " + prof.label);
        setBrightFullLock(this, true);
        List<String> profLines = applyProfileSync(this, prof, g.pkg);
        for (String l : profLines) recordLog(l);

        String boostRes = runQuickBoostSync(this, g.pkg);
        recordLog("[AUTO-BOOST] " + boostRes);

        recordLog(applyBrightnessManualSync(this, 255, true));
        if (prefs.getBoolean(Automation.DataSaver.PREF_ENABLED, true)) {
            List<String> dataLines = new ArrayList<String>();
            setBackgroundDataBlockedSync(this, true, dataLines);
            for (String l : dataLines) recordLog(l);
        }
        List<String> thermalLines = Automation.ThermalOverride.applyIfEnabledSync(this);
        for (String tl : thermalLines) recordLog(tl);
        String volMsg = applyMediaVolumeForGameSync(this, g.pkg, g.name);
        if (volMsg != null && !volMsg.isEmpty()) recordLog(volMsg);

        prefs.edit()
            .putBoolean("gm_active", true)
            .putString(PanelSpec.PREF_LAST_GAME, g.name)
            .putString(PanelSpec.PREF_LAST_PKG, g.pkg)
            .putString(PanelSpec.PREF_LAST_PROFILE, prof.label)
            .putString(PanelSpec.PREF_ACTIVE_GAME, g.name)
            .putLong(GameStats.PREF_SESSION_START_MS, startMs)
            .putString(GameStats.PREF_SESSION_PKG, g.pkg)
            .putString(GameStats.PREF_SESSION_PROFILE, prof.label)
            .putLong(GameStats.lastPlayedKey(g.pkg), startMs)
            .apply();

        final String feedback = "Auto-Boost aktif di " + g.name;
        recordLog("[OK] " + feedback + ".");
        if (handler != null) {
            handler.post(new Runnable() {
                @Override public void run() {
                    if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(OverlayService.this)) {
                        showHudBubble();
                        showEdgeTab();
                        scheduleHudVerify();
                    }
                    refreshPanelControls();
                    updateNotification();
                    setPanelFeedback(feedback);
                    Toast.makeText(OverlayService.this, feedback, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void checkGameModeSchedule() {
        if (schedBusy) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean enabled = prefs.getBoolean(Automation.Schedule.PREF_ENABLED, false);
        boolean wasTriggered = prefs.getBoolean(Automation.Schedule.PREF_TRIGGERED, false);
        if (!enabled && !wasTriggered) return;
        int startMin = prefs.getInt(Automation.Schedule.PREF_START_MIN, Automation.Schedule.DEFAULT_START_MIN);
        int endMin = prefs.getInt(Automation.Schedule.PREF_END_MIN, Automation.Schedule.DEFAULT_END_MIN);
        int daysMask = prefs.getInt(Automation.Schedule.PREF_DAYS_MASK, Automation.Schedule.DEFAULT_DAYS_MASK);
        boolean gmActive = prefs.getBoolean("gm_active", false);
        Calendar cal = Calendar.getInstance();
        int day0Sun = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        boolean inWindow = Automation.Schedule.isWithinSchedule(enabled, startMin, endMin, daysMask, day0Sun, nowMin);
        final int action = Automation.Schedule.evaluate(enabled, inWindow, wasTriggered, gmActive);
        if (action == Automation.Schedule.ACTION_NONE) return;
        schedBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    if (action == Automation.Schedule.ACTION_AUTO_ENABLE) {
                        List<String> lines = enableGameModeAutoSync(OverlayService.this);
                        for (String l : lines) recordLog(l);
                        if (handler != null) {
                            handler.post(new Runnable() {
                                @Override public void run() {
                                    setPanelFeedback("Jadwal tiba — Game Mode aktif otomatis");
                                    refreshPanelControls();
                                }
                            });
                        }
                    } else if (action == Automation.Schedule.ACTION_AUTO_DISABLE) {
                        List<String> lines = restoreGameModeSync(OverlayService.this);
                        for (String l : lines) recordLog(l);
                        recordLog("[OK] Jadwal Game Mode selesai — Game Mode dimatikan otomatis.");
                        if (handler != null) {
                            handler.post(new Runnable() {
                                @Override public void run() {
                                    setPanelFeedback("Jadwal selesai — Game Mode dimatikan otomatis");
                                    refreshPanelControls();
                                }
                            });
                        }
                    }
                } finally {
                    schedBusy = false;
                }
            }
        }).start();
    }

    // Evaluasi jadwal bersihkan sampah otomatis (No. 63) bersama antara Dashboard dan OverlayService.
    public static String evaluateAutoJunkScheduleSync(Context ctx) {
        if (ctx == null) return null;
        synchronized (AUTO_JUNK_LOCK) {
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            boolean enabled = prefs.getBoolean(Automation.AutoJunkSchedule.PREF_ENABLED, false);
            if (!enabled) return null;
            int schedMin = prefs.getInt(Automation.AutoJunkSchedule.PREF_TIME_MIN,
                Automation.AutoJunkSchedule.DEFAULT_TIME_MIN);
            int daysMask = prefs.getInt(Automation.AutoJunkSchedule.PREF_DAYS_MASK,
                Automation.AutoJunkSchedule.DEFAULT_DAYS_MASK);
            String lastDate = prefs.getString(Automation.AutoJunkSchedule.PREF_LAST_RUN_DATE, "");
            Calendar cal = Calendar.getInstance();
            int day0Sun = cal.get(Calendar.DAY_OF_WEEK) - 1;
            int nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
            String today = Automation.AutoJunkSchedule.formatDateKey(
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
            if (!Automation.AutoJunkSchedule.shouldRun(enabled, daysMask, schedMin, day0Sun, nowMin, lastDate, today)) {
                return null;
            }
            prefs.edit().putString(Automation.AutoJunkSchedule.PREF_LAST_RUN_DATE, today).apply();
            if (!ShizukuHelper.isGranted()) {
                String res = "dilewati (Shizuku tidak aktif)";
                prefs.edit().putString(Automation.AutoJunkSchedule.PREF_LAST_RESULT, res).apply();
                String logLine = "[INFO] Jadwal Bersihkan Sampah (" + today + "): " + res + ".";
                recordLog(logLine);
                return logLine;
            }
            long freeBefore = SysStats.readFreeStorageMb();
            ShizukuHelper.Result r = ShizukuHelper.exec("pm trim-caches 999999999999", 10000);
            long freeAfter = SysStats.readFreeStorageMb();
            long delta = (freeBefore >= 0 && freeAfter >= 0) ? Math.max(0L, freeAfter - freeBefore) : 0L;
            String resSummary;
            String logLine;
            if (r.ok) {
                resSummary = "+" + delta + " MB dibebaskan";
                logLine = "[OK] Jadwal Bersihkan Sampah (" + today + "): pm trim-caches selesai, "
                    + "storage bebas " + freeBefore + " MB -> " + freeAfter + " MB (+" + delta + " MB).";
            } else {
                resSummary = "gagal (" + r.summary() + ")";
                logLine = "[GAGAL] Jadwal Bersihkan Sampah (" + today + "): pm trim-caches " + r.summary() + ".";
            }
            prefs.edit().putString(Automation.AutoJunkSchedule.PREF_LAST_RESULT, resSummary).apply();
            recordLog(logLine);
            return logLine;
        }
    }

    private void checkAutoJunkSchedule() {
        if (autoJunkBusy) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (!prefs.getBoolean(Automation.AutoJunkSchedule.PREF_ENABLED, false)) return;
        autoJunkBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String line = evaluateAutoJunkScheduleSync(OverlayService.this);
                    if (line != null && handler != null) {
                        handler.post(new Runnable() {
                            @Override public void run() {
                                setPanelFeedback("Jadwal bersihkan sampah dijalankan");
                            }
                        });
                    }
                } finally {
                    autoJunkBusy = false;
                }
            }
        }).start();
    }

    // v2.15.0 (No. 106): evaluasi pengikut Penghemat Data sistem di thread latar.
    private void checkSystemDataSaver() {
        if (sysDataSaverBusy) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (!prefs.getBoolean(Automation.SystemDataSaver.PREF_ENABLED, true)) return;
        sysDataSaverBusy = true;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final String line = Automation.SystemDataSaver.evaluateAndApplySync(OverlayService.this);
                    if (line != null) recordLog(line);
                } finally {
                    sysDataSaverBusy = false;
                }
            }
        }).start();
    }

    // Buka WhatsApp atau Discord via launch intent paket tanpa mengirim pesan otomatis (No. 68).
    private void launchChatShortcut(String pkg, String label) {
        try {
            PackageManager pm = getPackageManager();
            Intent launch = pm != null ? pm.getLaunchIntentForPackage(pkg) : null;
            if (launch == null) {
                String missing = NetworkTools.ChatShortcuts.notInstalledMessage(label);
                recordLog("[INFO] Panel chat: " + missing + " (" + pkg + ").");
                setPanelFeedback(missing);
                Toast.makeText(OverlayService.this, missing, Toast.LENGTH_SHORT).show();
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
            recordLog("[OK] Panel chat: membuka " + label + " (" + pkg + ").");
            closeSidePanel();
        } catch (Exception e) {
            String missing = NetworkTools.ChatShortcuts.notInstalledMessage(label);
            recordLog("[GAGAL] Panel chat " + label + ": " + e.getMessage());
            setPanelFeedback(missing);
            Toast.makeText(OverlayService.this, missing, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        handler = new Handler(Looper.getMainLooper());
        Strings.setLang(Strings.loadLang(getSharedPreferences("gamebooster", MODE_PRIVATE)));
        if (!powerSaveReceiverRegistered) {
            try {
                IntentFilter psf = new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(powerSaveReceiver, psf, Context.RECEIVER_NOT_EXPORTED);
                } else {
                    registerReceiver(powerSaveReceiver, psf);
                }
                powerSaveReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        startForegroundCompat();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, piFlags);

        String title;
        if (screenRecordingRunning) title = "Merekam layar (" + GameplayRecorder.Spec.formatDurationMmSs(gameplayRecorder.getElapsedMs()) + ")";
        else if (viewModeRunning && soundRadarRunning) title = "Mode View + Sound Radar aktif";
        else if (viewModeRunning) title = "Mode View + Overlay aktif";
        else if (soundRadarRunning) title = "Sound Radar + Overlay aktif";
        else if (ipadWatchRunning) title = "Mode iPad View + Asisten Game aktif";
        else if (assistantRunning && hudRunning) title = "Asisten Game + HUD FPS aktif";
        else if (assistantRunning) title = "Asisten Game (Tab Tepi) aktif";
        else if (hudRunning && crosshairRunning) title = "LingXuan HUD + Crosshair aktif";
        else if (crosshairRunning) title = "LingXuan Crosshair aktif";
        else title = "LingXuan HUD FPS aktif";

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CH_ID)
            : new Notification.Builder(this);
        return nb
            .setContentTitle(title)
            .setContentText("Ketuk tab tepi GB di kanan layar untuk buka panel samping")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setOngoing(true)
            .build();
    }

    private void startForegroundCompat() {
        startForegroundCompat(false);
    }

    private void startForegroundCompat(boolean includeMediaProjection) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(
                CH_ID, "LingXuan Overlay", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
        Notification notif = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            int fgsType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            if (includeMediaProjection) {
                fgsType |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
            }
            startForeground(NOTIF_ID, notif, fgsType);
        } else if (Build.VERSION.SDK_INT >= 29 && includeMediaProjection) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(NOTIF_ID, notif);
        }
    }

    private void updateNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            try { nm.notify(NOTIF_ID, buildNotification()); } catch (Exception ignored) {}
        }
    }

    @SuppressWarnings("deprecation")
    private int overlayWindowType() {
        return Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void styleMiniBtn(Button b, int bgColor, int strokeColor, int textColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bg.setStroke(Math.max(1, dp(1)), strokeColor);
        Drawable finalBg = (Build.VERSION.SDK_INT >= 21 && b.isEnabled())
            ? new RippleDrawable(ColorStateList.valueOf(
                bgColor == ThemeSpec.ACCENT ? ThemeSpec.RIPPLE_ON_GOLD : ThemeSpec.RIPPLE_GOLD), bg, null)
            : bg;
        b.setBackground(finalBg);
        b.setTextColor(textColor);
        b.setAlpha(b.isEnabled() ? 1f : 0.60f);
    }

    private Button makeMiniBtn(LinearLayout parent, String label, int bgColor, int strokeColor, int textColor) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(ThemeSpec.TEXT_BODY_SP);
        b.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        b.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        styleMiniBtn(b, bgColor, strokeColor, textColor);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        b.setLayoutParams(blp);
        parent.addView(b);
        return b;
    }

    private int screenHeightPx() {
        return getResources().getDisplayMetrics().heightPixels;
    }

    private boolean isPointInsideView(View v, float rawX, float rawY) {
        if (v == null || v.getVisibility() != View.VISIBLE) return false;
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        return rawX >= loc[0] && rawX <= loc[0] + v.getWidth()
            && rawY >= loc[1] && rawY <= loc[1] + v.getHeight();
    }

    private void ensureLiveSampling() {
        if (!hudRunning && !panelExpanded) {
            stopLiveSampling();
            return;
        }
        if (handler != null) handler.removeCallbacks(assistantAutoBoostTask);
        if (samplingActive) return;
        samplingActive = true;
        frameCount = 0;
        lastFpsNs = 0;
        try { Choreographer.getInstance().removeFrameCallback(frameCb); } catch (Exception ignored) {}
        Choreographer.getInstance().postFrameCallback(frameCb);
        handler.removeCallbacks(refreshTask);
        handler.post(refreshTask);
    }

    private void stopLiveSampling() {
        samplingActive = false;
        if (handler != null) handler.removeCallbacks(refreshTask);
        try { Choreographer.getInstance().removeFrameCallback(frameCb); } catch (Exception ignored) {}
        if (assistantRunning && handler != null) {
            handler.removeCallbacks(assistantAutoBoostTask);
            handler.postDelayed(assistantAutoBoostTask, 3000L);
        }
    }

    private void setPanelFeedback(String msg) {
        if (panelFeedbackView == null) return;
        if (msg == null || msg.isEmpty()) {
            panelFeedbackView.setVisibility(View.GONE);
        } else {
            panelFeedbackView.setVisibility(View.VISIBLE);
            panelFeedbackView.setText(msg);
        }
    }

    private boolean updatingPanelSeek = false;

    private void refreshPanelControls() {
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (panelTitle != null) {
            String activeGame = prefs.getString(PanelSpec.PREF_ACTIVE_GAME, "");
            panelTitle.setText(activeGame.isEmpty() ? "LingXuan 凌玄" : ("LingXuan • " + activeGame));
        }
        if (crosshairToggleBtn != null) {
            crosshairToggleBtn.setText(PanelSpec.BTN_CROSSHAIR + ": " + (crosshairRunning ? "Aktif" : "Mati"));
            styleMiniBtn(crosshairToggleBtn,
                crosshairRunning ? ThemeSpec.SURFACE_RAISED : ThemeSpec.CARD,
                crosshairRunning ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                crosshairRunning ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT);
        }
        if (hudToggleBtn != null) {
            hudToggleBtn.setText(PanelSpec.BTN_HUD_FPS + ": " + (hudRunning ? "Aktif" : "Mati"));
            styleMiniBtn(hudToggleBtn,
                hudRunning ? ThemeSpec.SURFACE_RAISED : ThemeSpec.CARD,
                hudRunning ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                hudRunning ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT);
        }
        if (panelBrightLabel != null && panelBrightSeek != null) {
            int val = CrosshairView.clamp(prefs.getInt("gm_target_bright", 255), MIN_BRIGHT, MAX_BRIGHT);
            panelBrightLabel.setText("Brightness: " + val + "/255");
            updatingPanelSeek = true;
            panelBrightSeek.setProgress(val - MIN_BRIGHT);
            updatingPanelSeek = false;
        }
        if (viewModeToggleBtn != null) {
            viewModeToggleBtn.setText(PanelSpec.BTN_VIEW_MODE + ": " + (viewModeRunning ? "Aktif" : "Mati"));
            styleMiniBtn(viewModeToggleBtn,
                viewModeRunning ? ThemeSpec.SURFACE_RAISED : ThemeSpec.CARD,
                viewModeRunning ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                viewModeRunning ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT);
        }
        if (radarToggleBtn != null) {
            radarToggleBtn.setText(PanelSpec.BTN_SOUND_RADAR + ": " + (soundRadarRunning ? "Aktif" : "Mati"));
            styleMiniBtn(radarToggleBtn,
                soundRadarRunning ? ThemeSpec.SURFACE_RAISED : ThemeSpec.CARD,
                soundRadarRunning ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                soundRadarRunning ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT);
        }
        if (ipadRestorePanelBtn != null) {
            ipadRestorePanelBtn.setVisibility(IpadView.isActive(this) ? View.VISIBLE : View.GONE);
        }
        // v2.15.0 (No. 120): label tombol Mode Minimalis mengikuti status.
        if (minimalToggleBtn != null) {
            boolean minimalOn = prefs.getBoolean(PanelSpec.PREF_MINIMAL_MODE, false);
            minimalToggleBtn.setText(PanelSpec.BTN_MINIMAL + ": " + (minimalOn ? "Aktif" : "Mati"));
            styleMiniBtn(minimalToggleBtn,
                minimalOn ? ThemeSpec.SURFACE_RAISED : ThemeSpec.CARD,
                minimalOn ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                minimalOn ? ThemeSpec.ACCENT_GLOW : ThemeSpec.TEXT);
        }
        refreshRecordPanelUi();
        rebuildPanelProfileButtons();
        refreshPanelNotifFilterUi();
    }

    // v2.15.0 (No. 101): isi bagian Notifikasi Masuk di panel (maks 5 entri yang lolos filter).
    private void refreshPanelNotifFilterUi() {
        if (panelNotifFilterView == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        java.util.Set<String> allowed = prefs.getStringSet(
            GameNotificationListener.NotifFilter.PREF_ALLOWED_PKGS, null);
        if (allowed == null || allowed.isEmpty()) {
            panelNotifFilterView.setText(GameNotificationListener.NotifFilter.EMPTY_ALLOWED);
            return;
        }
        java.util.List<GameNotificationListener.Spec.Entry> entries =
            GameNotificationListener.loadHistory(this);
        java.util.List<GameNotificationListener.Spec.Entry> shown =
            GameNotificationListener.NotifFilter.filterEntries(entries, allowed);
        if (shown.isEmpty()) {
            panelNotifFilterView.setText(GameNotificationListener.NotifFilter.EMPTY_NO_ENTRY);
            return;
        }
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (GameNotificationListener.Spec.Entry e : shown) {
            if (count >= 5) break;
            if (count > 0) sb.append("\n");
            sb.append(GameNotificationListener.Spec.formatEntry(e));
            count++;
        }
        panelNotifFilterView.setText(sb.toString());
    }

    private void refreshRecordPanelUi() {
        if (recordToggleBtn != null) {
            if (screenRecordingRunning) {
                recordToggleBtn.setText(Strings.t(GameplayRecorder.Spec.BTN_STOP));
                styleMiniBtn(recordToggleBtn, ThemeSpec.DANGER_BG, ThemeSpec.DANGER_BORDER, ThemeSpec.STATUS_DANGER);
            } else {
                recordToggleBtn.setText(Strings.t(GameplayRecorder.Spec.BTN_START));
                styleMiniBtn(recordToggleBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
            }
        }
        if (panelRecordStatusView != null) {
            if (screenRecordingRunning) {
                panelRecordStatusView.setText(GameplayRecorder.Spec.formatRecordingIndicator(gameplayRecorder.getElapsedMs()));
                panelRecordStatusView.setTextColor(ThemeSpec.STATUS_DANGER);
            } else {
                panelRecordStatusView.setText(
                    "MP4 disimpan di Download/" + GameplayRecorder.Spec.RECORDING_SUBDIR
                    + ". Video layar saja (audio internal hanya bila diizinkan AudioPlaybackCapture, belum direkam mode MediaRecorder).");
                panelRecordStatusView.setTextColor(ThemeSpec.TEXT_MUTED);
            }
        }
    }

    private void onPanelToggleRecord() {
        if (screenRecordingRunning) {
            stopGameplayRecording("Dihentikan dari panel in-game", true);
            return;
        }
        if (sharedProjection != null) {
            startGameplayRecording(0, null);
            return;
        }
        recordLog("[INFO] Panel in-game: meminta izin MediaProjection untuk Rekam Layar.");
        openMainForPanelFeature(PANEL_REQ_RECORD, "Meminta izin tangkap layar untuk merekam gameplay");
    }

    private void openMainForPanelFeature(int req, String toastMsg) {
        setPendingPanelFeatureRequest(req);
        if (toastMsg != null && !toastMsg.isEmpty()) {
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        }
        try {
            Intent open = new Intent(OverlayService.this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(open);
            closeSidePanel();
        } catch (Exception e) {
            setPendingPanelFeatureRequest(PANEL_REQ_NONE);
            recordLog("[GAGAL] Buka LingXuan untuk izin: " + e.getMessage());
            setPanelFeedback("Gagal membuka LingXuan: " + e.getMessage());
        }
    }

    private void onPanelToggleViewMode() {
        if (viewModeRunning) {
            hideViewModeOverlay();
            getSharedPreferences("gamebooster", MODE_PRIVATE).edit()
                .putBoolean(ViewModeOverlayView.Spec.PREF_ENABLED, false).apply();
            recordLog("[OK] Panel in-game: Mode View dimatikan.");
            setPanelFeedback("Mode View dimatikan");
        } else {
            SharedPreferences sp = getSharedPreferences("gamebooster", MODE_PRIVATE);
            sp.edit().putBoolean(ViewModeOverlayView.Spec.PREF_ENABLED, true).apply();
            showViewModeOverlay();
            String preset = ViewModeOverlayView.Spec.normalizePreset(
                sp.getString(ViewModeOverlayView.Spec.PREF_PRESET, ViewModeOverlayView.Spec.PRESET_JELAS));
            int intensity = ViewModeOverlayView.Spec.clampIntensity(
                sp.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
            String msg = "Mode View aktif (" + ViewModeOverlayView.Spec.presetLabel(preset) + ", " + intensity + "%)";
            recordLog("[OK] Panel in-game: " + msg + ".");
            setPanelFeedback(msg);
        }
        refreshPanelControls();
        updateNotification();
    }

    private void onPanelToggleSoundRadar() {
        if (soundRadarRunning) {
            stopSoundRadar("Dihentikan dari panel in-game");
            refreshPanelControls();
            updateNotification();
            return;
        }
        if (AppGuard.isLockedFeatureBlocked()) {
            recordLog("[DITOLAK] Panel in-game (Sound Radar): " + AppGuard.Spec.MSG_BLOCKED);
            setPanelFeedback(AppGuard.Spec.MSG_BLOCKED);
            Toast.makeText(this, AppGuard.Spec.MSG_BLOCKED, Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            String msg = "Sound Radar butuh Android 10 ke atas";
            recordLog("[GAGAL] Panel in-game: " + msg);
            setPanelFeedback(msg);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean hasAudioPerm = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        if (sharedProjection != null && hasAudioPerm) {
            SharedPreferences sp = getSharedPreferences("gamebooster", MODE_PRIVATE);
            float sens = SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
                sp.contains(SoundRadarEngine.Spec.PREF_SENSITIVITY),
                sp.getFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY),
                sp.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, ""),
                sp.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f));
            startSoundRadar(0, null, sens);
            refreshPanelControls();
            updateNotification();
            return;
        }
        recordLog("[INFO] Panel in-game: membuka LingXuan untuk izin Sound Radar.");
        openMainForPanelFeature(PANEL_REQ_RADAR, "Meminta izin Sound Radar");
    }

    @SuppressWarnings("deprecation")
    private DisplayMetrics readRealDisplayMetrics() {
        DisplayMetrics dm = new DisplayMetrics();
        Display d = wm != null ? wm.getDefaultDisplay() : null;
        if (d != null) {
            d.getRealMetrics(dm);
        } else {
            dm = getResources().getDisplayMetrics();
        }
        return dm;
    }

    private byte[] captureSingleFramePng(MediaProjection mp) throws Exception {
        DisplayMetrics dm = readRealDisplayMetrics();
        final int w = Math.max(1, dm.widthPixels);
        final int h = Math.max(1, dm.heightPixels);
        final int dpi = Math.max(1, dm.densityDpi);

        HandlerThread ht = new HandlerThread("LingXuanShot");
        ht.start();
        Handler bg = new Handler(ht.getLooper());
        ImageReader reader = null;
        VirtualDisplay vd = null;
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<Bitmap> bmpRef = new AtomicReference<Bitmap>(null);
        final AtomicReference<Throwable> errRef = new AtomicReference<Throwable>(null);

        try {
            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
                @Override public void onImageAvailable(ImageReader r) {
                    if (latch.getCount() == 0) return;
                    Image img = null;
                    try {
                        img = r.acquireLatestImage();
                        if (img == null) return;
                        Image.Plane plane = img.getPlanes()[0];
                        ByteBuffer buf = plane.getBuffer();
                        int pixelStride = plane.getPixelStride();
                        int rowStride = plane.getRowStride();
                        int rowPadding = rowStride - pixelStride * w;
                        int paddedW = w + (pixelStride > 0 ? (rowPadding / pixelStride) : 0);
                        Bitmap full = Bitmap.createBitmap(paddedW, h, Bitmap.Config.ARGB_8888);
                        full.copyPixelsFromBuffer(buf);
                        Bitmap cropped = (paddedW == w) ? full : Bitmap.createBitmap(full, 0, 0, w, h);
                        if (cropped != full) full.recycle();
                        bmpRef.set(cropped);
                        latch.countDown();
                    } catch (Throwable t) {
                        errRef.set(t);
                        latch.countDown();
                    } finally {
                        if (img != null) {
                            try { img.close(); } catch (Throwable ignored) {}
                        }
                    }
                }
            }, bg);

            vd = mp.createVirtualDisplay(
                "LingXuanScreenshot",
                w, h, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, bg);

            boolean got = latch.await(1500L, TimeUnit.MILLISECONDS);
            if (!got && bmpRef.get() == null && errRef.get() == null) {
                throw new IllegalStateException("Waktu tangkap layar habis (frame tidak diterima)");
            }
            if (errRef.get() != null) {
                throw new RuntimeException(errRef.get().getMessage(), errRef.get());
            }
            Bitmap bmp = bmpRef.get();
            if (bmp == null) {
                throw new IllegalStateException("Frame tangkap layar kosong");
            }
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)) {
                    throw new IllegalStateException("Gagal encode PNG");
                }
                return bos.toByteArray();
            } finally {
                bmp.recycle();
            }
        } finally {
            if (reader != null) {
                try { reader.setOnImageAvailableListener(null, null); } catch (Throwable ignored) {}
                try { reader.close(); } catch (Throwable ignored) {}
            }
            if (vd != null) {
                try { vd.release(); } catch (Throwable ignored) {}
            }
            try { ht.quitSafely(); } catch (Throwable ignored) {}
        }
    }

    /** Simpan PNG ke Download/GameBooster/Screenshots/ (fallback MediaStore Downloads di Android 10+). */
    public static String saveScreenshotPng(Context ctx, byte[] pngBytes) throws Exception {
        String fileName = PanelSpec.buildScreenshotFileName(System.currentTimeMillis());
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), PanelSpec.SCREENSHOT_SUBDIR);
            return PanelSpec.writePngToDirectory(dir, fileName, pngBytes);
        } catch (Exception directErr) {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = ctx.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/" + PanelSpec.SCREENSHOT_SUBDIR);
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw directErr;
                OutputStream os = null;
                try {
                    os = cr.openOutputStream(uri);
                    if (os == null) throw directErr;
                    os.write(pngBytes);
                } catch (Exception writeErr) {
                    try { cr.delete(uri, null, null); } catch (Exception ignored) {}
                    throw writeErr;
                } finally {
                    if (os != null) try { os.close(); } catch (Exception ignored) {}
                }
                return "Download/" + PanelSpec.SCREENSHOT_SUBDIR + "/" + fileName;
            }
            throw directErr;
        }
    }

    private void runPanelScreenshot() {
        if (screenshotBusy) return;
        final MediaProjection mp = sharedProjection;
        String preErr = PanelSpec.checkScreenshotPrecondition(mp != null);
        if (preErr != null) {
            recordLog("[INFO] Panel in-game (Tangkap Layar): " + preErr);
            setPanelFeedback(preErr);
            Toast.makeText(this, preErr, Toast.LENGTH_LONG).show();
            return;
        }
        screenshotBusy = true;
        if (screenshotBtn != null) {
            screenshotBtn.setEnabled(false);
            screenshotBtn.setText("Menangkap...");
            styleMiniBtn(screenshotBtn, ThemeSpec.DISABLED_BG, ThemeSpec.DISABLED_BORDER, ThemeSpec.DISABLED_TEXT);
        }
        final View hiddenPanel = sidePanelRoot;
        if (hiddenPanel != null) {
            hiddenPanel.setVisibility(View.INVISIBLE);
        }
        // Tunggu singkat agar panel hilang dari kompositor sebelum 1 frame game ditangkap
        if (handler == null) {
            screenshotBusy = false;
            return;
        }
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                new Thread(new Runnable() {
                    @Override public void run() {
                        String okPath = null;
                        String errMsg = null;
                        try {
                            byte[] png = captureSingleFramePng(mp);
                            okPath = saveScreenshotPng(OverlayService.this, png);
                        } catch (Throwable t) {
                            errMsg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                        }
                        final String finalPath = okPath;
                        final String finalErr = errMsg;
                        if (handler == null) {
                            screenshotBusy = false;
                            return;
                        }
                        handler.post(new Runnable() {
                            @Override public void run() {
                                screenshotBusy = false;
                                if (hiddenPanel != null && hiddenPanel == sidePanelRoot && panelExpanded) {
                                    hiddenPanel.setVisibility(View.VISIBLE);
                                }
                                if (screenshotBtn != null) {
                                    screenshotBtn.setEnabled(true);
                                    screenshotBtn.setText(PanelSpec.BTN_SCREENSHOT);
                                    styleMiniBtn(screenshotBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
                                }
                                if (finalPath != null) {
                                    String msg = "Tersimpan: " + finalPath;
                                    recordLog("[OK] Tangkap Layar: " + finalPath);
                                    setPanelFeedback(msg);
                                    Toast.makeText(OverlayService.this, msg, Toast.LENGTH_SHORT).show();
                                } else {
                                    String msg = "Tangkap layar gagal: " + finalErr;
                                    recordLog("[GAGAL] Tangkap Layar: " + finalErr);
                                    setPanelFeedback(msg);
                                    Toast.makeText(OverlayService.this, msg, Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    }
                }).start();
            }
        }, 120L);
    }

    private void runPanelQuickBoost() {
        if (quickBoostBusy) return;
        quickBoostBusy = true;
        if (quickBoostBtn != null) {
            quickBoostBtn.setEnabled(false);
            quickBoostBtn.setText("Boosting...");
            styleMiniBtn(quickBoostBtn, ThemeSpec.DISABLED_BG, ThemeSpec.DISABLED_BORDER, ThemeSpec.DISABLED_TEXT);
        }
        setPanelFeedback("Menjalankan Boost Cepat...");
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        final String targetPkg = prefs.getString(PanelSpec.PREF_LAST_PKG, "");
        new Thread(new Runnable() {
            @Override public void run() {
                final String res = runQuickBoostSync(OverlayService.this, targetPkg);
                recordLog("[OK] Panel in-game (" + PanelSpec.BTN_QUICK_BOOST + "): " + res);
                if (handler == null) {
                    quickBoostBusy = false;
                    return;
                }
                handler.post(new Runnable() {
                    @Override public void run() {
                        quickBoostBusy = false;
                        if (quickBoostBtn != null) {
                            quickBoostBtn.setEnabled(true);
                            quickBoostBtn.setText(PanelSpec.BTN_QUICK_BOOST);
                            styleMiniBtn(quickBoostBtn, ThemeSpec.ACCENT, ThemeSpec.ACCENT_GLOW, ThemeSpec.ON_ACCENT);
                        }
                        setPanelFeedback(res);
                        Toast.makeText(OverlayService.this, res, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }

    private void runPanelStopBooster() {
        if (stopBoosterBtn != null) {
            stopBoosterBtn.setEnabled(false);
            stopBoosterBtn.setText("Menghentikan...");
            styleMiniBtn(stopBoosterBtn, ThemeSpec.DISABLED_BG, ThemeSpec.DISABLED_BORDER, ThemeSpec.DISABLED_TEXT);
        }
        new Thread(new Runnable() {
            @Override public void run() {
                List<String> lines = restoreGameModeSync(OverlayService.this);
                for (String l : lines) recordLog(l);
                recordLog("[OK] " + PanelSpec.BTN_STOP_BOOSTER + " dari panel in-game: semua overlay dihentikan.");
                if (handler != null) handler.post(new Runnable() {
                    @Override public void run() {
                        stopAllOverlayFeaturesSync("Stop Booster dari panel in-game");
                        Toast.makeText(OverlayService.this,
                            "LingXuan dihentikan & pengaturan dikembalikan", Toast.LENGTH_SHORT).show();
                        stopSelf();
                    }
                });
            }
        }).start();
    }

    private void rebuildPanelProfileButtons() {
        if (panelProfilesBox == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        String activeId = CustomProfiles.profileById(prefs, prefs.getString("active_profile", "seimbang")).id;
        List<Games.Profile> profiles = CustomProfiles.allProfiles(prefs);
        panelProfilesBox.removeAllViews();
        panelProfileBtns.clear();
        panelProfileIds.clear();

        LinearLayout currentRow = null;
        for (int i = 0; i < profiles.size(); i++) {
            final Games.Profile p = profiles.get(i);
            boolean newRow = (i == 0) || (i == 3);
            if (newRow) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) rlp.setMargins(0, dp(4), 0, 0);
                currentRow.setLayoutParams(rlp);
                panelProfilesBox.addView(currentRow);
            }
            Button b = new Button(this);
            b.setText(p.label);
            b.setAllCaps(false);
            b.setTextSize(ThemeSpec.TEXT_SMALL_SP);
            b.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            b.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
            b.setPadding(dp(6), dp(8), dp(6), dp(8));
            boolean sel = p.id.equals(activeId);
            styleMiniBtn(b,
                sel ? ThemeSpec.ACCENT : ThemeSpec.CARD,
                sel ? ThemeSpec.ACCENT : ThemeSpec.HAIRLINE,
                sel ? ThemeSpec.ON_ACCENT : ThemeSpec.TEXT);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            boolean isLastInRow = (i == 2) || (i == profiles.size() - 1);
            blp.setMargins(0, 0, isLastInRow ? 0 : dp(4), 0);
            b.setLayoutParams(blp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { onPanelSelectProfile(p); }
            });
            currentRow.addView(b);
            panelProfileBtns.add(b);
            panelProfileIds.add(p.id);
        }
    }

    private void onPanelSelectProfile(final Games.Profile target) {
        if (target == null || profileApplyBusy) return;
        final SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        long tEnd = prefs.getLong(GameStats.Tournament.PREF_END_MS, 0);
        if (prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)
                && GameStats.Tournament.isActive(tEnd, System.currentTimeMillis())) {
            String msg = "Mode Turnamen aktif, profil terkunci";
            recordLog("[INFO] Panel in-game: " + msg);
            setPanelFeedback(msg);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            return;
        }
        profileApplyBusy = true;
        int panelBright = PanelSpec.resolveEffectiveBrightness(isBrightFullLocked(prefs), target.brightness);
        prefs.edit()
            .putString("active_profile", target.id)
            .putInt("gm_target_bright", panelBright)
            .apply();
        refreshPanelControls();
        setPanelFeedback("Menerapkan profil " + target.label + "...");
        final String targetPkg = prefs.getString(PanelSpec.PREF_LAST_PKG, Games.LIST[1].pkg);
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    List<String> lines = applyProfileSync(OverlayService.this, target, targetPkg);
                    recordLog("[OK] Panel in-game: ganti profil ke " + target.label + " (" + target.peakHz + "Hz)");
                    for (String l : lines) recordLog(l);
                    if (handler != null) {
                        handler.post(new Runnable() {
                            @Override public void run() {
                                setPanelFeedback("Profil " + target.label + " diterapkan (" + target.peakHz + "Hz)");
                                refreshPanelControls();
                            }
                        });
                    }
                } finally {
                    profileApplyBusy = false;
                }
            }
        }).start();
    }

    // Pemulihan darurat 5 langkah di panel in-game tanpa menyentuh Mode View/Sound Radar.
    private void runPanelRestoreAll() {
        if (restoreAllBusy) return;
        restoreAllBusy = true;
        if (restoreAllPanelBtn != null) {
            restoreAllPanelBtn.setEnabled(false);
            restoreAllPanelBtn.setText("Memulihkan...");
            styleMiniBtn(restoreAllPanelBtn, ThemeSpec.DISABLED_BG, ThemeSpec.DISABLED_BORDER, ThemeSpec.DISABLED_TEXT);
        }
        setPanelFeedback("Memulihkan semua pengaturan...");
        new Thread(new Runnable() {
            @Override public void run() {
                int failCount = 0;
                try {
                    SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
                    if (prefs.getBoolean(GameStats.Tournament.PREF_ACTIVE, false)) {
                        String prevId = prefs.getString(GameStats.Tournament.PREF_PREV_PROFILE, "seimbang");
                        Games.Profile prev = CustomProfiles.profileById(prefs, prevId);
                        prefs.edit()
                            .putBoolean(GameStats.Tournament.PREF_ACTIVE, false)
                            .putLong(GameStats.Tournament.PREF_END_MS, 0)
                            .putString("active_profile", prev.id)
                            .putInt("gm_target_bright", prev.brightness)
                            .apply();
                        recordLog("[OK] Pulihkan Semua (1/5): Mode Turnamen diakhiri, profil kembali ke " + prev.label + ".");
                    } else {
                        recordLog("[OK] Pulihkan Semua (1/5): Mode Turnamen tidak aktif.");
                    }
                    String dpiMsg = restoreDpiOverrideSync(OverlayService.this, "Pulihkan Semua");
                    if (dpiMsg != null && !dpiMsg.isEmpty()) {
                        recordLog(dpiMsg);
                        if (dpiMsg.startsWith("[GAGAL]")) failCount++;
                    } else {
                        recordLog("[OK] Pulihkan Semua (2/5): DPI sudah asli.");
                    }
                    IpadView.RestoreResult ipadRes = IpadView.restoreSync(OverlayService.this, "Pulihkan Semua", false);
                    if (ipadRes.message != null && !ipadRes.message.isEmpty()) {
                        recordLog(ipadRes.message);
                        if (!ipadRes.ok) failCount++;
                    } else {
                        recordLog("[OK] Pulihkan Semua (3/5): Mode iPad View tidak aktif.");
                    }
                    List<String> gmLines = restoreGameModeSync(OverlayService.this);
                    for (String l : gmLines) {
                        recordLog(l);
                        if (l != null && l.startsWith("[GAGAL]")) failCount++;
                    }
                    String volMsg = restoreMediaVolumeSync(OverlayService.this, "Pulihkan Semua");
                    if (volMsg != null && !volMsg.isEmpty()) {
                        recordLog(volMsg);
                        if (volMsg.startsWith("[GAGAL]")) failCount++;
                    } else {
                        recordLog("[OK] Pulihkan Semua (5/5): volume media sudah dipulihkan.");
                    }
                } finally {
                    final int finalFails = failCount;
                    if (handler != null) {
                        handler.post(new Runnable() {
                            @Override public void run() {
                                restoreAllBusy = false;
                                stopIpadWatch();
                                if (restoreAllPanelBtn != null) {
                                    restoreAllPanelBtn.setEnabled(true);
                                    restoreAllPanelBtn.setText("Pulihkan Semua");
                                    styleMiniBtn(restoreAllPanelBtn, ThemeSpec.CARD, ThemeSpec.ACCENT, ThemeSpec.ACCENT_GLOW);
                                }
                                refreshPanelControls();
                                updateNotification();
                                String summary = finalFails == 0
                                    ? "Semua pengaturan dipulihkan"
                                    : ("Pemulihan selesai (" + finalFails + " langkah gagal, cek Log)");
                                setPanelFeedback(summary);
                                Toast.makeText(OverlayService.this, summary, Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        restoreAllBusy = false;
                    }
                }
            }
        }).start();
    }

    // ==================== 1. TAB TEPI (COLLAPSED) ====================

    private void showEdgeTab() {
        if (wm == null) return;
        assistantRunning = true;
        if (edgeTabView != null) {
            if (!panelExpanded) edgeTabView.setVisibility(View.VISIBLE);
            return;
        }

        edgeTabView = new TextView(this);
        edgeTabView.setText(PanelSpec.EDGE_TAB_LABEL);
        edgeTabView.setContentDescription("Buka Asisten Game");
        edgeTabView.setGravity(Gravity.CENTER);
        edgeTabView.setTextColor(LingXuanBackgroundView.Spec.DEEP_SHADOW);
        edgeTabView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        edgeTabView.setTypeface(Typeface.DEFAULT_BOLD);
        edgeTabView.setLineSpacing(0f, 0.95f);
        edgeTabView.setPadding(dp(4), dp(4), dp(4), dp(4));

        GradientDrawable tabBg = new GradientDrawable();
        tabBg.setColor(ThemeSpec.ACCENT);
        float r = dp(ThemeSpec.CORNER_BTN_DP);
        tabBg.setCornerRadii(new float[] { r, r, 0f, 0f, 0f, 0f, r, r });
        tabBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        edgeTabView.setBackground(tabBg);

        final int slop = Math.max(10, ViewConfiguration.get(this).getScaledTouchSlop());
        final int swipeOpenPx = dp(24);
        final int tabH = dp(PanelSpec.EDGE_TAB_HEIGHT_DP);
        edgeTabView.setOnTouchListener(new View.OnTouchListener() {
            private int startY;
            private float touchX, touchY;
            private boolean draggingY, swipedOpen;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (edgeTabLp == null || edgeTabView == null || wm == null) return false;
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startY = edgeTabLp.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        draggingY = false;
                        swipedOpen = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - touchX;
                        float dy = e.getRawY() - touchY;
                        if (!draggingY && !swipedOpen && dx < -swipeOpenPx && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                            swipedOpen = true;
                            openSidePanel();
                            return true;
                        }
                        if (!swipedOpen && Math.abs(dy) > slop) draggingY = true;
                        if (draggingY) {
                            edgeTabLp.y = PanelSpec.clampEdgeY(startY + (int) dy, screenHeightPx(), tabH);
                            try { wm.updateViewLayout(edgeTabView, edgeTabLp); } catch (Exception ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (draggingY) {
                            getSharedPreferences("gamebooster", MODE_PRIVATE).edit()
                                .putInt(PanelSpec.PREF_EDGE_TAB_Y, edgeTabLp.y).apply();
                        } else if (!swipedOpen) {
                            openSidePanel();
                        }
                        return true;
                }
                return false;
            }
        });

        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        int defaultY = Math.max(dp(40), (screenHeightPx() - tabH) / 3);
        int savedY = prefs.getInt(PanelSpec.PREF_EDGE_TAB_Y, defaultY);

        edgeTabLp = new WindowManager.LayoutParams(
            dp(PanelSpec.EDGE_TAB_WIDTH_DP),
            tabH,
            overlayWindowType(),
            PanelSpec.computeWindowFlags(
                false,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON),
            PixelFormat.TRANSLUCENT);
        edgeTabLp.gravity = Gravity.TOP | Gravity.END;
        edgeTabLp.x = 0;
        edgeTabLp.y = PanelSpec.clampEdgeY(savedY, screenHeightPx(), tabH);
        if (Build.VERSION.SDK_INT >= 28) {
            edgeTabLp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        try {
            wm.addView(edgeTabView, edgeTabLp);
            if (panelExpanded) edgeTabView.setVisibility(View.GONE);
            if (!samplingActive && handler != null) {
                handler.removeCallbacks(assistantAutoBoostTask);
                handler.postDelayed(assistantAutoBoostTask, 3000L);
            }
        } catch (Exception e) {
            edgeTabView = null;
            edgeTabLp = null;
            assistantRunning = false;
        }
    }

    private void hideAssistant() {
        assistantRunning = false;
        setBrightFullLock(this, false);
        if (handler != null) handler.removeCallbacks(assistantAutoBoostTask);
        closeSidePanelImmediate();
        if (wm != null && edgeTabView != null) {
            try { wm.removeView(edgeTabView); } catch (Exception ignored) {}
        }
        edgeTabView = null;
        edgeTabLp = null;
    }

    // ==================== 2. PANEL SAMPING (EXPANDED) ====================

    private void openSidePanel() {
        if (wm == null) return;
        if (sidePanelRoot != null && panelExpanded) {
            refreshPanelControls();
            return;
        }
        closeSidePanelImmediate();

        final int panelW = dp(PanelSpec.SIDE_PANEL_WIDTH_DP);
        final int swipeClosePx = dp(48);

        sidePanelRoot = new FrameLayout(this) {
            private float downX, downY;
            private boolean ignoreSwipe;

            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                    closeSidePanel();
                    return true;
                }
                return super.dispatchKeyEvent(event);
            }

            @Override
            public boolean onInterceptTouchEvent(MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        ignoreSwipe = isPointInsideView(panelBrightSeek, downX, downY);
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (!ignoreSwipe) {
                            float dx = e.getRawX() - downX;
                            float dy = e.getRawY() - downY;
                            if (dx > swipeClosePx && dx > Math.abs(dy) * 1.5f) {
                                closeSidePanel();
                                return true;
                            }
                        }
                        break;
                }
                return super.onInterceptTouchEvent(e);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_OUTSIDE) {
                    closeSidePanel();
                    return true;
                }
                return super.onTouchEvent(e);
            }
        };
        sidePanelRoot.setBackgroundColor(Color.TRANSPARENT);

        sidePanelCard = new LinearLayout(this);
        sidePanelCard.setOrientation(LinearLayout.VERTICAL);
        final int pad = dp(ThemeSpec.SPACE_CARD_PAD_DP);
        sidePanelCard.setPadding(pad, pad, pad, pad);

        GradientDrawable panelBase = new GradientDrawable();
        panelBase.setColor(0xF5111111);
        float pr = dp(ThemeSpec.CORNER_CARD_DP);
        panelBase.setCornerRadii(new float[] { pr, pr, 0f, 0f, 0f, 0f, pr, pr });
        panelBase.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        sidePanelCard.setBackground(panelBase);

        // Safe-area agar isi panel tidak tertutup status/nav bar atau notch
        sidePanelCard.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int t, r, b;
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    t = sys.top; r = sys.right; b = sys.bottom;
                } else {
                    t = insets.getSystemWindowInsetTop();
                    r = insets.getSystemWindowInsetRight();
                    b = insets.getSystemWindowInsetBottom();
                    if (Build.VERSION.SDK_INT >= 28) {
                        DisplayCutout dc = insets.getDisplayCutout();
                        if (dc != null) {
                            t = Math.max(t, dc.getSafeInsetTop());
                            r = Math.max(r, dc.getSafeInsetRight());
                            b = Math.max(b, dc.getSafeInsetBottom());
                        }
                    }
                }
                v.setPadding(pad, pad + t, pad + r, pad + b);
                return insets;
            }
        });
        sidePanelRoot.addView(sidePanelCard, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Header tetap di atas: judul LingXuan 16sp bold + tombol Tutup (>=48dp)
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        sidePanelCard.addView(headerRow);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        headerRow.addView(titleCol);

        panelTitle = new TextView(this);
        panelTitle.setText("LingXuan 凌玄");
        panelTitle.setTextColor(LingXuanBackgroundView.Spec.SOFT_GOLD_GLOW);
        panelTitle.setTextSize(ThemeSpec.TEXT_SECTION_TITLE_SP);
        panelTitle.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        titleCol.addView(panelTitle);

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        titleCol.addView(metaRow);

        panelClockView = new TextView(this);
        panelClockView.setText(PanelSpec.formatClock(System.currentTimeMillis()));
        panelClockView.setTextColor(ThemeSpec.ACCENT_GLOW);
        panelClockView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        panelClockView.setTypeface(Typeface.MONOSPACE);
        if (Build.VERSION.SDK_INT >= 21) panelClockView.setFontFeatureSettings("tnum");
        panelClockView.setPadding(0, 0, dp(8), 0);
        metaRow.addView(panelClockView);

        TextView subTitle = new TextView(this);
        subTitle.setText("Geser kanan tutup");
        subTitle.setTextColor(ThemeSpec.TEXT_MUTED);
        subTitle.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        metaRow.addView(subTitle);

        Button closeBtn = new Button(this);
        closeBtn.setText(PanelSpec.BTN_CLOSE);
        closeBtn.setContentDescription(PanelSpec.BTN_COLLAPSE);
        closeBtn.setAllCaps(false);
        closeBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        closeBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        closeBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        closeBtn.setMinWidth(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        closeBtn.setMinimumWidth(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        closeBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        styleMiniBtn(closeBtn,
            LingXuanBackgroundView.Spec.CHARCOAL,
            LingXuanBackgroundView.Spec.GOLD_BORDER,
            LingXuanBackgroundView.Spec.ASH_WHITE);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeSidePanel(); }
        });
        headerRow.addView(closeBtn);

        View hdLine = new View(this);
        hdLine.setBackgroundColor(ThemeSpec.HAIRLINE);
        LinearLayout.LayoutParams hdLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        hdLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, dp(ThemeSpec.SPACE_ITEM_DP));
        sidePanelCard.addView(hdLine, hdLp);

        // Isi panel bisa di-scroll agar muat rapi di layar landscape
        ScrollView bodyScroll = new ScrollView(this);
        bodyScroll.setVerticalScrollBarEnabled(false);
        sidePanelCard.addView(bodyScroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        bodyScroll.addView(body, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 1. Live FPS / CPU / RAM / Suhu + grafik sparkline FPS mini (reuse SparklineView)
        LinearLayout statsBox = new LinearLayout(this);
        statsBox.setOrientation(LinearLayout.VERTICAL);
        statsBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable statsBg = new GradientDrawable();
        statsBg.setColor(ThemeSpec.SUB_ROW);
        statsBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        statsBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        statsBox.setBackground(statsBg);
        body.addView(statsBox);

        panelStatsView = new TextView(this);
        panelStatsView.setText("FPS: --  |  CPU: ...\nRAM: ...\nSuhu: --°C  |  Ping: ...");
        panelStatsView.setTextColor(ThemeSpec.TEXT);
        panelStatsView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        panelStatsView.setTypeface(Typeface.MONOSPACE);
        if (Build.VERSION.SDK_INT >= 21) panelStatsView.setFontFeatureSettings("tnum");
        statsBox.addView(panelStatsView);

        TextView fpsGraphLbl = new TextView(this);
        fpsGraphLbl.setText("Grafik FPS (0-120)");
        fpsGraphLbl.setTextColor(ThemeSpec.TEXT_MUTED);
        fpsGraphLbl.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        fpsGraphLbl.setPadding(0, dp(4), 0, dp(4));
        statsBox.addView(fpsGraphLbl);

        panelFpsSparkline = new SparklineView(this, PanelSpec.FPS_SPARKLINE_MAX);
        panelFpsSparkline.copyHistoryFrom(fpsHistory);
        statsBox.addView(panelFpsSparkline, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));

        panelFeedbackView = new TextView(this);
        panelFeedbackView.setTextColor(ThemeSpec.ACCENT_GLOW);
        panelFeedbackView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        panelFeedbackView.setPadding(dp(4), dp(ThemeSpec.SPACE_ITEM_DP), dp(4), dp(4));
        panelFeedbackView.setVisibility(View.GONE);
        body.addView(panelFeedbackView);

        // 2. Boost Cepat
        quickBoostBtn = makeMiniBtn(body, PanelSpec.BTN_QUICK_BOOST,
            ThemeSpec.ACCENT,
            ThemeSpec.ACCENT,
            ThemeSpec.ON_ACCENT);
        quickBoostBtn.setTypeface(Typeface.DEFAULT_BOLD);
        quickBoostBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPanelQuickBoost(); }
        });

        // 2b. Grup Profil (Hemat / Seimbang / Kompetisi + profil kustom)
        LinearLayout profBox = new LinearLayout(this);
        profBox.setOrientation(LinearLayout.VERTICAL);
        profBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable pBg = new GradientDrawable();
        pBg.setColor(ThemeSpec.SUB_ROW);
        pBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        pBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        profBox.setBackground(pBg);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pbLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        profBox.setLayoutParams(pbLp);
        body.addView(profBox);

        TextView profLbl = new TextView(this);
        profLbl.setText("Profil");
        profLbl.setTextColor(ThemeSpec.TEXT_MUTED);
        profLbl.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        profLbl.setPadding(0, 0, 0, dp(4));
        profBox.addView(profLbl);

        panelProfilesBox = new LinearLayout(this);
        panelProfilesBox.setOrientation(LinearLayout.VERTICAL);
        profBox.addView(panelProfilesBox);

        // 3. Pulihkan iPad View cepat (hanya muncul saat aktif)
        ipadRestorePanelBtn = makeMiniBtn(body, IpadView.Spec.BTN_RESTORE + " (iPad View)",
            ThemeSpec.DANGER_BG, ThemeSpec.DANGER_BORDER, ThemeSpec.TEXT);
        ipadRestorePanelBtn.setVisibility(IpadView.isActive(this) ? View.VISIBLE : View.GONE);
        ipadRestorePanelBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ipadRestorePanelBtn.setEnabled(false);
                new Thread(new Runnable() {
                    @Override public void run() {
                        final IpadView.RestoreResult rr = IpadView.restoreSync(
                            OverlayService.this, "Panel in-game", true);
                        if (rr.message != null && !rr.message.isEmpty()) recordLog(rr.message);
                        handler.post(new Runnable() {
                            @Override public void run() {
                                ipadRestorePanelBtn.setEnabled(true);
                                if (rr.ok) stopIpadWatch();
                                refreshPanelControls();
                                updateNotification();
                                setPanelFeedback(rr.message);
                                Toast.makeText(OverlayService.this,
                                    rr.ok ? "Layar dipulihkan ke normal" : rr.message, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                }).start();
            }
        });

        LinearLayout toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        toggleRow.setLayoutParams(trLp);
        body.addView(toggleRow);

        crosshairToggleBtn = new Button(this);
        crosshairToggleBtn.setAllCaps(false);
        crosshairToggleBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        crosshairToggleBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        crosshairToggleBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        crosshairToggleBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.setMargins(0, 0, dp(4), 0);
        crosshairToggleBtn.setLayoutParams(cLp);
        crosshairToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (crosshairRunning) {
                    hideCrosshair();
                    recordLog("[OK] Panel in-game: Crosshair dimatikan.");
                } else {
                    showCrosshair();
                    recordLog("[OK] Panel in-game: Crosshair dinyalakan.");
                }
                refreshPanelControls();
                updateNotification();
            }
        });
        toggleRow.addView(crosshairToggleBtn);

        hudToggleBtn = new Button(this);
        hudToggleBtn.setAllCaps(false);
        hudToggleBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        hudToggleBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        hudToggleBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        hudToggleBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hLp.setMargins(dp(4), 0, 0, 0);
        hudToggleBtn.setLayoutParams(hLp);
        hudToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (hudRunning) {
                    hideHudBubble();
                    recordLog("[OK] Panel in-game: HUD FPS dimatikan.");
                } else {
                    boolean ok = showHudBubble();
                    if (ok) scheduleHudVerify();
                    recordLog(ok
                        ? "[OK] Panel in-game: HUD FPS dinyalakan."
                        : "[GAGAL] Panel in-game: HUD FPS gagal dinyalakan.");
                }
                refreshPanelControls();
                updateNotification();
            }
        });
        toggleRow.addView(hudToggleBtn);

        // 3b. Toggle cepat Mode View (filter visual) + Sound Radar
        LinearLayout featureRow = new LinearLayout(this);
        featureRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams frLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        frLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        featureRow.setLayoutParams(frLp);
        body.addView(featureRow);

        viewModeToggleBtn = new Button(this);
        viewModeToggleBtn.setAllCaps(false);
        viewModeToggleBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        viewModeToggleBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        viewModeToggleBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        viewModeToggleBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams vmLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vmLp.setMargins(0, 0, dp(4), 0);
        viewModeToggleBtn.setLayoutParams(vmLp);
        viewModeToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onPanelToggleViewMode(); }
        });
        featureRow.addView(viewModeToggleBtn);

        radarToggleBtn = new Button(this);
        radarToggleBtn.setAllCaps(false);
        radarToggleBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        radarToggleBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        radarToggleBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        radarToggleBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams rdLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rdLp.setMargins(dp(4), 0, 0, 0);
        radarToggleBtn.setLayoutParams(rdLp);
        radarToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onPanelToggleSoundRadar(); }
        });
        featureRow.addView(radarToggleBtn);

        // 3c. Tangkap Layar + Rekam Layar (No. 28, reuse MediaProjection aktif)
        LinearLayout captureRow = new LinearLayout(this);
        captureRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams capLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        capLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        captureRow.setLayoutParams(capLp);
        body.addView(captureRow);

        screenshotBtn = new Button(this);
        screenshotBtn.setText(Strings.t(PanelSpec.BTN_SCREENSHOT));
        screenshotBtn.setAllCaps(false);
        screenshotBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        screenshotBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        screenshotBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        screenshotBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        styleMiniBtn(screenshotBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
        LinearLayout.LayoutParams ssLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ssLp.setMargins(0, 0, dp(4), 0);
        screenshotBtn.setLayoutParams(ssLp);
        screenshotBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPanelScreenshot(); }
        });
        captureRow.addView(screenshotBtn);

        recordToggleBtn = new Button(this);
        recordToggleBtn.setText(Strings.t(GameplayRecorder.Spec.BTN_START));
        recordToggleBtn.setAllCaps(false);
        recordToggleBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        recordToggleBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        recordToggleBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        recordToggleBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        styleMiniBtn(recordToggleBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
        LinearLayout.LayoutParams recLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        recLp.setMargins(dp(4), 0, 0, 0);
        recordToggleBtn.setLayoutParams(recLp);
        recordToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onPanelToggleRecord(); }
        });
        captureRow.addView(recordToggleBtn);

        panelRecordStatusView = new TextView(this);
        panelRecordStatusView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        panelRecordStatusView.setTextColor(ThemeSpec.TEXT_MUTED);
        panelRecordStatusView.setPadding(dp(4), dp(4), dp(4), 0);
        if (Build.VERSION.SDK_INT >= 21) panelRecordStatusView.setFontFeatureSettings("tnum");
        body.addView(panelRecordStatusView);

        // 4. Slider Brightness (pakai logika Game Mode yang sudah ada)
        LinearLayout brightBox = new LinearLayout(this);
        brightBox.setOrientation(LinearLayout.VERTICAL);
        brightBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bBg = new GradientDrawable();
        bBg.setColor(ThemeSpec.SUB_ROW);
        bBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        brightBox.setBackground(bBg);
        LinearLayout.LayoutParams bbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bbLp.setMargins(0, dp(ThemeSpec.SPACE_ITEM_DP), 0, 0);
        brightBox.setLayoutParams(bbLp);
        body.addView(brightBox);

        panelBrightLabel = new TextView(this);
        panelBrightLabel.setText("Brightness: 255/255");
        panelBrightLabel.setTextColor(ThemeSpec.TEXT);
        panelBrightLabel.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        brightBox.addView(panelBrightLabel);

        panelBrightSeek = new SeekBar(this);
        panelBrightSeek.setMax(MAX_BRIGHT - MIN_BRIGHT);
        panelBrightSeek.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        panelBrightSeek.setPadding(dp(4), dp(8), dp(4), dp(8));
        if (Build.VERSION.SDK_INT >= 21) {
            panelBrightSeek.setProgressTintList(ColorStateList.valueOf(LingXuanBackgroundView.Spec.ANTIQUE_GOLD));
            panelBrightSeek.setThumbTintList(ColorStateList.valueOf(LingXuanBackgroundView.Spec.SOFT_GOLD_GLOW));
            panelBrightSeek.setProgressBackgroundTintList(ColorStateList.valueOf(LingXuanBackgroundView.Spec.SMOKE));
        }
        panelBrightSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser || updatingPanelSeek) return;
                int val = progress + MIN_BRIGHT;
                panelBrightLabel.setText("Brightness: " + val + "/255");
                getSharedPreferences("gamebooster", MODE_PRIVATE).edit()
                    .putBoolean(PREF_BRIGHT_FULL_LOCK, false)
                    .putInt("gm_target_bright", val)
                    .apply();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                int val = seekBar.getProgress() + MIN_BRIGHT;
                setBrightFullLock(OverlayService.this, false);
                String res = applyBrightnessManualSync(OverlayService.this, val, false);
                recordLog("Panel in-game: " + res);
                setPanelFeedback(res);
                if (res.startsWith("[GAGAL]")) {
                    Toast.makeText(OverlayService.this, res, Toast.LENGTH_SHORT).show();
                }
            }
        });
        brightBox.addView(panelBrightSeek);

        // 6b. Pintasan Chat (WhatsApp & Discord) — buka via launch intent paket tanpa kirim pesan otomatis (No. 68)
        TextView chatHdr = new TextView(this);
        chatHdr.setText(Strings.t(NetworkTools.ChatShortcuts.GROUP_LABEL));
        chatHdr.setTextColor(ThemeSpec.TEXT_MUTED);
        chatHdr.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        chatHdr.setPadding(dp(4), dp(ThemeSpec.SPACE_ITEM_DP), dp(4), dp(4));
        body.addView(chatHdr);

        LinearLayout chatRow = new LinearLayout(this);
        chatRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams chatRowLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chatRowLp.setMargins(0, 0, 0, dp(ThemeSpec.SPACE_ITEM_DP));
        chatRow.setLayoutParams(chatRowLp);
        body.addView(chatRow);

        Button waBtn = new Button(this);
        waBtn.setText(NetworkTools.ChatShortcuts.WHATSAPP_LABEL);
        waBtn.setAllCaps(false);
        waBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        waBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        waBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        waBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        styleMiniBtn(waBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
        LinearLayout.LayoutParams waLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        waLp.setMargins(0, 0, dp(4), 0);
        waBtn.setLayoutParams(waLp);
        waBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                launchChatShortcut(NetworkTools.ChatShortcuts.WHATSAPP_PKG, NetworkTools.ChatShortcuts.WHATSAPP_LABEL);
            }
        });
        chatRow.addView(waBtn);

        Button dcBtn = new Button(this);
        dcBtn.setText(NetworkTools.ChatShortcuts.DISCORD_LABEL);
        dcBtn.setAllCaps(false);
        dcBtn.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        dcBtn.setMinHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        dcBtn.setMinimumHeight(dp(ThemeSpec.TOUCH_TARGET_MIN_DP));
        dcBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        styleMiniBtn(dcBtn, ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
        LinearLayout.LayoutParams dcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dcLp.setMargins(dp(4), 0, 0, 0);
        dcBtn.setLayoutParams(dcLp);
        dcBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                launchChatShortcut(NetworkTools.ChatShortcuts.DISCORD_PKG, NetworkTools.ChatShortcuts.DISCORD_LABEL);
            }
        });
        chatRow.addView(dcBtn);

        // v2.15.0 6c. Notifikasi Masuk (Filter) (No. 101) — hanya app yang diizinkan di Pengaturan.
        TextView notifFilterHdr = new TextView(this);
        notifFilterHdr.setText(GameNotificationListener.NotifFilter.PANEL_TITLE);
        notifFilterHdr.setTextColor(ThemeSpec.TEXT_MUTED);
        notifFilterHdr.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        notifFilterHdr.setPadding(dp(4), dp(ThemeSpec.SPACE_ITEM_DP), dp(4), dp(4));
        body.addView(notifFilterHdr);

        panelNotifFilterView = new TextView(this);
        panelNotifFilterView.setText(GameNotificationListener.NotifFilter.EMPTY_NO_ENTRY);
        panelNotifFilterView.setTextColor(ThemeSpec.TEXT);
        panelNotifFilterView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        panelNotifFilterView.setPadding(dp(4), 0, dp(4), dp(4));
        body.addView(panelNotifFilterView);

        TextView notifFilterNote = new TextView(this);
        notifFilterNote.setText(GameNotificationListener.NotifFilter.PANEL_NOTE);
        notifFilterNote.setTextColor(ThemeSpec.TEXT_MUTED);
        notifFilterNote.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        notifFilterNote.setPadding(dp(4), 0, dp(4), dp(ThemeSpec.SPACE_ITEM_DP));
        body.addView(notifFilterNote);

        // 7. Buka LingXuan + Stop Booster
        openAppBtn = makeMiniBtn(body, PanelSpec.BTN_OPEN_APP,
            LingXuanBackgroundView.Spec.CHARCOAL,
            LingXuanBackgroundView.Spec.GOLD_BORDER,
            LingXuanBackgroundView.Spec.ASH_WHITE);
        openAppBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    Intent open = new Intent(OverlayService.this, MainActivity.class);
                    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(open);
                    closeSidePanel();
                } catch (Exception e) {
                    recordLog("[GAGAL] Buka LingXuan: " + e.getMessage());
                }
            }
        });

        restoreAllPanelBtn = makeMiniBtn(body, "Pulihkan Semua",
            ThemeSpec.CARD, ThemeSpec.ACCENT, ThemeSpec.ACCENT_GLOW);
        restoreAllPanelBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPanelRestoreAll(); }
        });

        stopBoosterBtn = makeMiniBtn(body, PanelSpec.BTN_STOP_BOOSTER,
            LingXuanBackgroundView.Spec.BTN_DANGER,
            0x88C27A72,
            LingXuanBackgroundView.Spec.ASH_WHITE);
        stopBoosterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPanelStopBooster(); }
        });

        // v2.15.0 (No. 120): Mode Minimalis — HUD hanya menampilkan angka FPS.
        minimalToggleBtn = makeMiniBtn(body, PanelSpec.BTN_MINIMAL,
            ThemeSpec.CARD, ThemeSpec.HAIRLINE, ThemeSpec.TEXT);
        minimalToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
                boolean nowOn = !prefs.getBoolean(PanelSpec.PREF_MINIMAL_MODE, false);
                prefs.edit().putBoolean(PanelSpec.PREF_MINIMAL_MODE, nowOn).apply();
                recordLog("[OK] Mode Minimalis: " + (nowOn ? "Aktif" : "Nonaktif"));
                refreshPanelControls();
                if (nowOn) {
                    closeSidePanel();
                    Toast.makeText(OverlayService.this,
                        "Mode Minimalis aktif: hanya FPS di layar", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Catatan jujur non-injeksi di footer panel (teks >= 11sp, kontras >= 4.5:1)
        TextView honestNote = new TextView(this);
        honestNote.setText(PanelSpec.HONEST_OVERLAY_NOTE);
        honestNote.setTextColor(ThemeSpec.TEXT_MUTED);
        honestNote.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        honestNote.setPadding(dp(2), dp(ThemeSpec.SPACE_ITEM_DP), dp(2), dp(4));
        body.addView(honestNote);

        sidePanelLp = new WindowManager.LayoutParams(
            panelW,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            PanelSpec.computeSidePanelFlags(
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON),
            PixelFormat.TRANSLUCENT);
        sidePanelLp.gravity = Gravity.TOP | Gravity.END;
        sidePanelLp.x = 0;
        sidePanelLp.y = 0;
        if (Build.VERSION.SDK_INT >= 28) {
            sidePanelLp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        try {
            wm.addView(sidePanelRoot, sidePanelLp);
            panelExpanded = true;
            if (edgeTabView != null) edgeTabView.setVisibility(View.GONE);
            refreshPanelControls();
            ensureLiveSampling();
            handler.removeCallbacks(clockTask);
            handler.post(clockTask);

            boolean motionOff = isPanelMotionDisabled();
            if (!motionOff) {
                sidePanelCard.setTranslationX(panelW);
                sidePanelCard.animate()
                    .translationX(0f)
                    .setDuration(ThemeSpec.MOTION_MEDIUM_MS)
                    .setInterpolator(new OvershootInterpolator(0.55f))
                    .start();
            }
        } catch (Exception e) {
            clearSidePanelRefs();
            panelExpanded = false;
        }
    }

    private boolean isPanelMotionDisabled() {
        String prof = getSharedPreferences("gamebooster", MODE_PRIVATE)
            .getString("active_profile", "seimbang");
        return ThemeSpec.MotionGate.isMotionDisabled(
            LingXuanBackgroundView.checkReducedMotion(this), prof);
    }

    private void closeSidePanel() {
        if (!panelExpanded || sidePanelRoot == null) {
            closeSidePanelImmediate();
            return;
        }
        panelExpanded = false;
        if (handler != null) handler.removeCallbacks(clockTask);
        if (!hudRunning) stopLiveSampling();
        if (sidePanelCard == null || isPanelMotionDisabled()) {
            closeSidePanelImmediate();
            return;
        }
        final View removingRoot = sidePanelRoot;
        final int panelW = dp(PanelSpec.SIDE_PANEL_WIDTH_DP);
        sidePanelCard.animate().cancel();
        sidePanelCard.animate()
            .translationX(panelW)
            .setDuration(ThemeSpec.MOTION_SHORT_MS)
            .setInterpolator(easeOut())
            .withEndAction(new Runnable() {
                @Override public void run() {
                    if (wm != null) {
                        try { wm.removeView(removingRoot); } catch (Exception ignored) {}
                    }
                    if (sidePanelRoot == removingRoot) {
                        clearSidePanelRefs();
                    }
                    if (assistantRunning && edgeTabView != null) {
                        edgeTabView.setVisibility(View.VISIBLE);
                    }
                    if (!hudRunning && !assistantRunning && !crosshairRunning && !panelExpanded
                            && !viewModeRunning && !soundRadarRunning) {
                        stopSelf();
                    }
                }
            })
            .start();
    }

    private void closeSidePanelImmediate() {
        panelExpanded = false;
        if (sidePanelCard != null) sidePanelCard.animate().cancel();
        if (wm != null && sidePanelRoot != null) {
            try { wm.removeView(sidePanelRoot); } catch (Exception ignored) {}
        }
        clearSidePanelRefs();
        if (assistantRunning && edgeTabView != null) {
            edgeTabView.setVisibility(View.VISIBLE);
        }
        if (handler != null) handler.removeCallbacks(clockTask);
        if (!hudRunning) stopLiveSampling();
    }

    private void clearSidePanelRefs() {
        sidePanelRoot = null;
        sidePanelCard = null;
        sidePanelLp = null;
        panelTitle = null;
        panelClockView = null;
        panelStatsView = null;
        panelFpsSparkline = null;
        panelFeedbackView = null;
        panelBrightLabel = null;
        panelBrightSeek = null;
        quickBoostBtn = null;
        crosshairToggleBtn = null;
        hudToggleBtn = null;
        viewModeToggleBtn = null;
        radarToggleBtn = null;
        screenshotBtn = null;
        openAppBtn = null;
        stopBoosterBtn = null;
        ipadRestorePanelBtn = null;
        restoreAllPanelBtn = null;
        minimalToggleBtn = null;
        panelNotifFilterView = null;
        panelProfilesBox = null;
        panelProfileBtns.clear();
        panelProfileIds.clear();
    }

    // ==================== 3. BUBBLE HUD FPS (RINGAN, KETUK BUKA PANEL SAMPING) ====================

    private boolean hudWanted = false;
    private boolean hudVerifyPending = false;

    private final Runnable hudVerifyTask = new Runnable() {
        @Override public void run() {
            hudVerifyPending = false;
            if (!hudWanted) {
                stopSelfIfIdle();
                return;
            }
            if (!hudRunning || !isHudViewAttached()) {
                boolean ok = showHudBubble();
                recordLog(ok
                    ? "[OK] Verifikasi HUD FPS (retry): HUD berhasil ditampilkan ulang."
                    : "[GAGAL] Verifikasi HUD FPS (retry): HUD belum terpasang di layar.");
            }
            stopSelfIfIdle();
        }
    };

    private boolean isHudViewAttached() {
        if (hudView == null) return false;
        if (Build.VERSION.SDK_INT >= 19 && !hudView.isAttachedToWindow()) return false;
        return hudView.getWindowToken() != null;
    }

    private void clampHudLayoutParams(WindowManager.LayoutParams lp, View v) {
        if (lp == null) return;
        DisplayMetrics dm = readRealDisplayMetrics();
        int estW = (v != null && v.getWidth() > 0) ? v.getWidth() : dp(150);
        int estH = (v != null && v.getHeight() > 0) ? v.getHeight() : dp(72);
        int[] pos = PanelSpec.clampHudPosition(lp.x, lp.y, dm.widthPixels, dm.heightPixels, estW, estH);
        lp.x = pos[0];
        lp.y = pos[1];
    }

    private void scheduleHudVerify() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            hudWanted = false;
            hudVerifyPending = false;
            return;
        }
        hudWanted = true;
        if (handler == null) return;
        hudVerifyPending = true;
        handler.removeCallbacks(hudVerifyTask);
        handler.postDelayed(hudVerifyTask, 600L);
    }

    private void cancelHudVerify() {
        hudWanted = false;
        hudVerifyPending = false;
        if (handler != null) handler.removeCallbacks(hudVerifyTask);
    }

    private boolean showHudBubble() {
        if (wm == null) {
            hudRunning = false;
            recordLog("[GAGAL] HUD FPS: WindowManager tidak tersedia.");
            return false;
        }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            hudRunning = false;
            recordLog("[GAGAL] HUD FPS: butuh izin tampil di atas aplikasi lain.");
            return false;
        }
        if (hudView != null) {
            if (!isHudViewAttached() || hudLp == null) {
                TextView stale = hudView;
                hudView = null;
                hudLp = null;
                try { wm.removeView(stale); } catch (Exception ignored) {}
            } else {
                hudView.setAlpha(1f);
                hudView.setVisibility(View.VISIBLE);
                clampHudLayoutParams(hudLp, hudView);
                try {
                    wm.updateViewLayout(hudView, hudLp);
                    hudRunning = true;
                    refreshPanelControls();
                    ensureLiveSampling();
                    return true;
                } catch (Exception e) {
                    recordLog("[GAGAL] Perbarui layout HUD FPS, membuat ulang: " + e.getMessage());
                    TextView stale = hudView;
                    hudView = null;
                    hudLp = null;
                    try { wm.removeView(stale); } catch (Exception ignored) {}
                }
            }
        }

        hudView = new TextView(this);
        hudView.setText("FPS -- | CPU ...\nRAM ...\n--°C | Ping ...");
        hudView.setTextColor(ThemeSpec.TEXT);
        hudView.setTextSize(ThemeSpec.TEXT_SMALL_SP);
        hudView.setTypeface(Typeface.MONOSPACE);
        if (Build.VERSION.SDK_INT >= 21) hudView.setFontFeatureSettings("tnum");
        hudView.setPadding(dp(12), dp(8), dp(12), dp(8));
        hudView.setAlpha(1f);
        hudView.setVisibility(View.VISIBLE);

        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setColor(0xEB111111);
        bubbleBg.setCornerRadius(dp(ThemeSpec.CORNER_BTN_DP));
        bubbleBg.setStroke(Math.max(1, dp(1)), ThemeSpec.HAIRLINE);
        hudView.setBackground(bubbleBg);

        final int slop = Math.max(10, ViewConfiguration.get(this).getScaledTouchSlop());
        hudView.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            private boolean dragged;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (hudLp == null || hudView == null || wm == null) return false;
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = hudLp.x; startY = hudLp.y;
                        touchX = e.getRawX(); touchY = e.getRawY();
                        dragged = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - touchX);
                        int dy = (int) (e.getRawY() - touchY);
                        if (Math.abs(dx) > slop || Math.abs(dy) > slop) dragged = true;
                        if (dragged) {
                            DisplayMetrics dm = readRealDisplayMetrics();
                            int estW = hudView.getWidth() > 0 ? hudView.getWidth() : dp(150);
                            int estH = hudView.getHeight() > 0 ? hudView.getHeight() : dp(72);
                            int maxX = Math.max(0, dm.widthPixels - Math.max(1, estW));
                            int maxY = Math.max(0, dm.heightPixels - Math.max(1, estH));
                            hudLp.x = Math.max(0, Math.min(maxX, startX + dx));
                            hudLp.y = Math.max(0, Math.min(maxY, startY + dy));
                            try { wm.updateViewLayout(hudView, hudLp); } catch (Exception ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!dragged) {
                            if (panelExpanded) closeSidePanel();
                            else {
                                // v2.15.0 (No. 120): ketuk chip minimalis membuka panel penuh dan mematikan mode minimalis.
                                SharedPreferences hp = getSharedPreferences("gamebooster", MODE_PRIVATE);
                                if (hp.getBoolean(PanelSpec.PREF_MINIMAL_MODE, false)) {
                                    hp.edit().putBoolean(PanelSpec.PREF_MINIMAL_MODE, false).apply();
                                }
                                openSidePanel();
                            }
                        }
                        return true;
                }
                return false;
            }
        });

        hudLp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            PanelSpec.computeWindowFlags(
                false,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON),
            PixelFormat.TRANSLUCENT);
        hudLp.gravity = Gravity.TOP | Gravity.START;
        hudLp.x = PanelSpec.DEFAULT_HUD_X;
        hudLp.y = PanelSpec.DEFAULT_HUD_Y;
        clampHudLayoutParams(hudLp, hudView);

        try {
            wm.addView(hudView, hudLp);
            hudRunning = true;
            fpsDropMonitor.reset();
            fpsDropHudLine = "";
            fpsDropHudUntilMs = 0L;
            refreshPanelControls();
            ensureLiveSampling();
            return true;
        } catch (Exception e) {
            hudView = null;
            hudLp = null;
            hudRunning = false;
            recordLog("[GAGAL] Tampilkan HUD FPS: " + e.getMessage());
            return false;
        }
    }

    private void hideHudBubble() {
        cancelHudVerify();
        hudRunning = false;
        lastMeasuredFps = -1;
        fpsDropMonitor.reset();
        fpsDropHudLine = "";
        fpsDropHudUntilMs = 0L;
        if (!panelExpanded) stopLiveSampling();
        if (wm != null && hudView != null) {
            try { wm.removeView(hudView); } catch (Exception ignored) {}
        }
        hudView = null;
        hudLp = null;
    }

    private int crosshairFlags(boolean editMode) {
        int f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (!editMode) f |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        return f;
    }

    private void showCrosshair() {
        if (wm == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        if (crosshairView != null) {
            updateCrosshair(crosshairEditMode);
            return;
        }
        crosshairEditMode = false;
        crosshairView = new CrosshairView(this);
        crosshairView.loadFromPrefs(prefs, false);

        crosshairLp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            crosshairFlags(false),
            PixelFormat.TRANSLUCENT);
        crosshairLp.gravity = Gravity.CENTER;
        crosshairLp.x = prefs.getInt(CrosshairView.KEY_OFFSET_X, 0);
        crosshairLp.y = prefs.getInt(CrosshairView.KEY_OFFSET_Y, 0);
        if (Build.VERSION.SDK_INT >= 28) {
            crosshairLp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        crosshairView.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (!crosshairEditMode || crosshairLp == null) return false;
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = crosshairLp.x; startY = crosshairLp.y;
                        touchX = e.getRawX(); touchY = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        crosshairLp.x = startX + (int) (e.getRawX() - touchX);
                        crosshairLp.y = startY + (int) (e.getRawY() - touchY);
                        try { wm.updateViewLayout(crosshairView, crosshairLp); } catch (Exception ignored) {}
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        getSharedPreferences("gamebooster", MODE_PRIVATE).edit()
                            .putInt(CrosshairView.KEY_OFFSET_X, crosshairLp.x)
                            .putInt(CrosshairView.KEY_OFFSET_Y, crosshairLp.y)
                            .apply();
                        return true;
                }
                return false;
            }
        });

        try {
            wm.addView(crosshairView, crosshairLp);
            crosshairRunning = true;
        } catch (Exception e) {
            crosshairView = null;
            crosshairLp = null;
            crosshairRunning = false;
        }
    }

    private void updateCrosshair(boolean editMode) {
        crosshairEditMode = editMode;
        if (crosshairView == null || crosshairLp == null || wm == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        crosshairView.loadFromPrefs(prefs, editMode);
        crosshairLp.flags = crosshairFlags(editMode);
        crosshairLp.x = prefs.getInt(CrosshairView.KEY_OFFSET_X, 0);
        crosshairLp.y = prefs.getInt(CrosshairView.KEY_OFFSET_Y, 0);
        try { wm.updateViewLayout(crosshairView, crosshairLp); } catch (Exception ignored) {}
    }

    private void hideCrosshair() {
        crosshairRunning = false;
        crosshairEditMode = false;
        if (wm != null && crosshairView != null) {
            try { wm.removeView(crosshairView); } catch (Exception ignored) {}
        }
        crosshairView = null;
        crosshairLp = null;
    }

    // ==================== 4. SESI MEDIAPROJECTION BERSAMA + DETEKSI AI + SOUND RADAR ====================

    private String ensureMediaProjection(int resultCode, Intent data) {
        if (sharedProjection != null) {
            return null;
        }
        if (data == null) {
            return "Data izin MediaProjection kosong";
        }
        try {
            // Android 14+ wajib naikkan foreground service type mediaProjection SEBELUM getMediaProjection
            startForegroundCompat(true);
        } catch (Throwable t) {
            return "Gagal mulai layanan mediaProjection: " + t.getMessage();
        }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (mpm == null) {
            return "MediaProjectionManager tidak tersedia di perangkat ini";
        }
        try {
            sharedProjection = mpm.getMediaProjection(resultCode, data);
        } catch (Throwable t) {
            sharedProjection = null;
            return "Gagal membuat sesi MediaProjection: " + t.getMessage();
        }
        if (sharedProjection == null) {
            return "Izin tangkap layar ditolak atau tidak valid";
        }
        hasActiveMediaProjection = true;
        sharedProjectionCb = new MediaProjection.Callback() {
            @Override public void onStop() {
                hasActiveMediaProjection = false;
                sharedProjection = null;
                sharedProjectionCb = null;
                stopGameplayRecording("Sesi MediaProjection dihentikan sistem", false);
                stopSoundRadar("Sesi MediaProjection dihentikan sistem");
                stopSelfIfIdle();
            }
        };
        try {
            sharedProjection.registerCallback(sharedProjectionCb, handler);
        } catch (Throwable ignored) {}
        return null;
    }

    private void releaseMediaProjectionIfUnused() {
        if (soundRadarRunning || screenRecordingRunning || radarCalibRunning) return;
        hasActiveMediaProjection = false;
        MediaProjection mp = sharedProjection;
        MediaProjection.Callback cb = sharedProjectionCb;
        sharedProjection = null;
        sharedProjectionCb = null;
        if (mp != null) {
            if (cb != null) {
                try { mp.unregisterCallback(cb); } catch (Throwable ignored) {}
            }
            try { mp.stop(); } catch (Throwable ignored) {}
        }
        if (hudRunning || assistantRunning || crosshairRunning || viewModeRunning || panelExpanded) {
            try { startForegroundCompat(false); } catch (Throwable ignored) {}
        }
    }

    private void stopSelfIfIdle() {
        if (!hudRunning && !hudVerifyPending && !assistantRunning && !crosshairRunning && !panelExpanded
                && !viewModeRunning && !soundRadarRunning && !ipadWatchRunning
                && !screenRecordingRunning && !radarCalibRunning) {
            stopSelf();
        } else {
            updateNotification();
        }
    }

    private void stopAllOverlayFeaturesSync(String reason) {
        stopIpadWatch();
        stopGameplayRecording(reason, false);
        hideViewModeOverlay();
        stopSoundRadar(null);
        releaseMediaProjectionIfUnused();
        hideAssistant();
        hideHudBubble();
        hideCrosshair();
        BoostTileService.requestListeningState(this);
    }

    private void startGameplayRecording(int resultCode, Intent data) {
        if (screenRecordingRunning) return;
        screenRecordingLastError = "";
        boolean reused = (sharedProjection != null);
        String mpErr = ensureMediaProjection(resultCode, data);
        if (mpErr != null) {
            screenRecordingLastError = mpErr;
            recordLog("[GAGAL] Rekam Layar: " + mpErr);
            setPanelFeedback(mpErr);
            Toast.makeText(this, mpErr, Toast.LENGTH_LONG).show();
            return;
        }
        DisplayMetrics dm = readRealDisplayMetrics();
        String err = gameplayRecorder.start(
            this, sharedProjection, dm.widthPixels, dm.heightPixels, dm.densityDpi, false);
        if (err != null) {
            screenRecordingLastError = err;
            recordLog("[GAGAL] Rekam Layar: " + err);
            setPanelFeedback(err);
            Toast.makeText(this, err, Toast.LENGTH_LONG).show();
            releaseMediaProjectionIfUnused();
            refreshPanelControls();
            return;
        }
        screenRecordingRunning = true;
        screenRecordingStartMs = System.currentTimeMillis();
        recordLog("[OK] Rekam Layar dimulai (" + (reused ? "reuse sesi MediaProjection" : "sesi MediaProjection baru") + ").");
        setPanelFeedback("Rekaman layar aktif (disimpan ke Download/" + GameplayRecorder.Spec.RECORDING_SUBDIR + ")");
        Toast.makeText(this, "Rekam layar dimulai", Toast.LENGTH_SHORT).show();
        refreshPanelControls();
        updateNotification();
    }

    private void stopGameplayRecording(String reason, boolean showToast) {
        if (!screenRecordingRunning && !gameplayRecorder.isRecording()) return;
        GameplayRecorder.StopResult res = gameplayRecorder.stop();
        screenRecordingRunning = false;
        screenRecordingStartMs = 0L;
        if (res.ok && res.savedPath != null) {
            String durStr = GameplayRecorder.Spec.formatDurationMmSs(res.durationMs);
            String msg = "Rekaman tersimpan (" + durStr + "): " + res.savedPath;
            recordLog("[OK] Rekam Layar selesai" + (reason != null ? " (" + reason + ")" : "") + ": " + msg);
            setPanelFeedback(msg);
            if (showToast) Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        } else {
            String errMsg = res.error != null ? res.error : "gagal menyimpan rekaman";
            screenRecordingLastError = errMsg;
            recordLog("[GAGAL] Rekam Layar berhenti: " + errMsg);
            setPanelFeedback("Rekaman gagal disimpan: " + errMsg);
            if (showToast) Toast.makeText(this, "Rekaman gagal: " + errMsg, Toast.LENGTH_LONG).show();
        }
        releaseMediaProjectionIfUnused();
        refreshPanelControls();
        updateNotification();
    }

    private void startSoundRadarCalibration(int resultCode, Intent data) {
        if (radarCalibRunning) return;
        radarCalibLastError = "";
        String mpErr = ensureMediaProjection(resultCode, data);
        if (mpErr != null) {
            radarCalibLastError = mpErr;
            SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
            prefs.edit()
                .putLong(SoundRadarEngine.Calibration.PREF_LAST_TIME_MS, System.currentTimeMillis())
                .putString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, SoundRadarEngine.Calibration.STATUS_ERROR)
                .putString(SoundRadarEngine.Calibration.PREF_LAST_SUMMARY, mpErr)
                .putFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f)
                .apply();
            recordLog("[GAGAL] Kalibrasi Sound Radar: " + mpErr);
            Toast.makeText(this, mpErr, Toast.LENGTH_LONG).show();
            return;
        }
        radarCalibRunning = true;
        final MediaProjection mp = sharedProjection;
        recordLog("[INFO] Kalibrasi Sound Radar: mengukur audio internal selama ~3 detik...");
        new Thread(new Runnable() {
            @Override public void run() {
                final SoundRadarEngine.Calibration.Result res =
                    SoundRadarEngine.runCalibrationCapture(mp, SoundRadarEngine.Calibration.DURATION_MS);
                SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
                SharedPreferences.Editor ed = prefs.edit()
                    .putLong(SoundRadarEngine.Calibration.PREF_LAST_TIME_MS, res.testedAtMs)
                    .putString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, res.status)
                    .putFloat(SoundRadarEngine.Calibration.PREF_LAST_RMS, res.avgRms)
                    .putFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, res.recommendedSens)
                    .putString(SoundRadarEngine.Calibration.PREF_LAST_SUMMARY, res.summary);
                boolean autoApplied = SoundRadarEngine.Calibration.STATUS_OK.equals(res.status)
                    && res.recommendedSens > 0f;
                final float appliedSens = autoApplied
                    ? SoundRadarEngine.Spec.clampSensitivity(res.recommendedSens) : -1f;
                if (autoApplied) {
                    ed.putFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, appliedSens);
                }
                if (res.bandFloors != null) {
                    ed.putString(SoundRadarEngine.Calibration.PREF_BAND_FLOORS,
                        SoundRadarEngine.Calibration.serializeBandFloors(res.bandFloors));
                }
                ed.apply();
                recordLog("[KALIBRASI] " + res.summary);
                if (soundRadarEngine != null && res.bandFloors != null) {
                    soundRadarEngine.setCalibratedBandFloors(res.bandFloors);
                }
                if (autoApplied) {
                    if (soundRadarEngine != null) {
                        soundRadarEngine.setSensitivity(appliedSens);
                    }
                    recordLog("[OK] Kalibrasi Sound Radar: sensitivitas diterapkan otomatis ke "
                        + Math.round(appliedSens * 100f) + "% + ambang per pita diperbarui.");
                }
                if (handler != null) {
                    handler.post(new Runnable() {
                        @Override public void run() {
                            radarCalibRunning = false;
                            if (SoundRadarEngine.Calibration.STATUS_ERROR.equals(res.status)) {
                                radarCalibLastError = res.summary;
                            }
                            releaseMediaProjectionIfUnused();
                            stopSelfIfIdle();
                        }
                    });
                } else {
                    radarCalibRunning = false;
                }
            }
        }, "LingXuanRadarCalib").start();
    }

    private void showViewModeOverlay() {
        if (wm == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        String preset = ViewModeOverlayView.Spec.normalizePreset(
            prefs.getString(ViewModeOverlayView.Spec.PREF_PRESET, ViewModeOverlayView.Spec.PRESET_JELAS));
        int intensity = ViewModeOverlayView.Spec.clampIntensity(
            prefs.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
        if (viewModeOverlayView != null) {
            viewModeOverlayView.applyConfig(preset, intensity);
            viewModeRunning = true;
            return;
        }
        viewModeOverlayView = new ViewModeOverlayView(this);
        viewModeOverlayView.applyConfig(preset, intensity);
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        viewModeLp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT);
        viewModeLp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28) {
            viewModeLp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            wm.addView(viewModeOverlayView, viewModeLp);
            viewModeRunning = true;
        } catch (Exception e) {
            viewModeOverlayView = null;
            viewModeLp = null;
            viewModeRunning = false;
            recordLog("[GAGAL] Mode View: " + e.getMessage());
        }
    }

    private void updateViewModeOverlay() {
        if (viewModeOverlayView == null) return;
        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        String preset = ViewModeOverlayView.Spec.normalizePreset(
            prefs.getString(ViewModeOverlayView.Spec.PREF_PRESET, ViewModeOverlayView.Spec.PRESET_JELAS));
        int intensity = ViewModeOverlayView.Spec.clampIntensity(
            prefs.getInt(ViewModeOverlayView.Spec.PREF_INTENSITY, ViewModeOverlayView.Spec.DEFAULT_INTENSITY));
        viewModeOverlayView.applyConfig(preset, intensity);
    }

    private void hideViewModeOverlay() {
        viewModeRunning = false;
        if (wm != null && viewModeOverlayView != null) {
            try { wm.removeView(viewModeOverlayView); } catch (Exception ignored) {}
        }
        viewModeOverlayView = null;
        viewModeLp = null;
    }

    private void showSoundRadarOverlay() {
        if (wm == null || radarOverlayView != null) return;
        radarOverlayView = new SoundRadarView(this, true);
        int flags = PanelSpec.computeRadarOverlayFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            0);
        radarLp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            flags,
            PixelFormat.TRANSLUCENT);
        radarLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        radarLp.x = 0;
        radarLp.y = dp(12);
        if (Build.VERSION.SDK_INT >= 28) {
            radarLp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        try {
            wm.addView(radarOverlayView, radarLp);
        } catch (Exception e) {
            radarOverlayView = null;
            radarLp = null;
        }
    }

    private void hideSoundRadarOverlay() {
        if (wm != null && radarOverlayView != null) {
            try { wm.removeView(radarOverlayView); } catch (Exception ignored) {}
        }
        radarOverlayView = null;
        radarLp = null;
    }

    private void startSoundRadar(int resultCode, Intent data, float sens) {
        if (AppGuard.isLockedFeatureBlocked()) {
            soundRadarLastError = AppGuard.Spec.MSG_BLOCKED;
            recordLog("[DITOLAK] Sound Radar: " + AppGuard.Spec.MSG_BLOCKED);
            return;
        }
        stopSoundRadar(null);
        soundRadarLastError = "";
        soundRadarStepLog.clear();
        boolean reused = (sharedProjection != null);
        String mpErr = ensureMediaProjection(resultCode, data);
        if (mpErr != null) {
            soundRadarLastError = mpErr;
            recordLog("[GAGAL] Sound Radar: " + mpErr);
            Toast.makeText(this, mpErr, Toast.LENGTH_LONG).show();
            return;
        }

        showSoundRadarOverlay();
        soundRadarEngine = new SoundRadarEngine(new SoundRadarEngine.Listener() {
            @Override public void onUpdate(SoundRadarEngine.Snapshot snap) {
                if (snap == null) return;
                soundRadarDir = snap.direction;
                soundRadarDistance = snap.distance;
                soundRadarIntensity = snap.intensity;
                soundRadarLeft = snap.leftBar;
                soundRadarCenter = snap.centerBar;
                soundRadarRight = snap.rightBar;
                soundRadarLiveLevel = snap.liveLevel;
                soundRadarSustainedSuppressed = snap.sustainedSuppressed;
                soundRadarBroadbandRejected = snap.broadbandRejected;
                soundRadarSampleRate = snap.sampleRate;
                if (snap.onset && snap.direction != SoundRadarEngine.DIR_NONE) {
                    soundRadarStepLog.record(snap.direction, snap.distance, System.currentTimeMillis());
                }
                if (radarOverlayView != null) {
                    radarOverlayView.updateSnapshot(snap);
                }
            }
            @Override public void onStopped(String reason) {
                stopSoundRadar(reason);
                stopSelfIfIdle();
            }
        });
        SharedPreferences radarPrefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        float[] calFloors = SoundRadarEngine.Calibration.parseBandFloors(
            radarPrefs.getString(SoundRadarEngine.Calibration.PREF_BAND_FLOORS, ""));
        if (calFloors != null) {
            soundRadarEngine.setCalibratedBandFloors(calFloors);
        }

        String err = soundRadarEngine.start(sharedProjection, sens);
        if (err != null) {
            soundRadarLastError = err;
            stopSoundRadar(null);
            recordLog("[GAGAL] Sound Radar: " + err);
            Toast.makeText(this, "Sound Radar gagal: " + err, Toast.LENGTH_LONG).show();
            return;
        }
        soundRadarRunning = true;
        soundRadarReusedProjection = reused;
        recordLog("[OK] Sound Radar aktif (FFT stereo L/R + jarak, sensitivitas "
            + Math.round(SoundRadarEngine.Spec.clampSensitivity(sens) * 100f) + "%, "
            + (reused ? "reuse sesi MediaProjection" : "sesi MediaProjection baru") + ")");
        refreshPanelControls();
        updateNotification();
    }

    private void stopSoundRadar(String reason) {
        boolean wasRunning = soundRadarRunning || soundRadarEngine != null || radarOverlayView != null;
        soundRadarRunning = false;
        soundRadarDir = SoundRadarEngine.DIR_NONE;
        soundRadarDistance = SoundRadarEngine.DIST_NONE;
        soundRadarIntensity = 0f;
        soundRadarLeft = 0f;
        soundRadarCenter = 0f;
        soundRadarRight = 0f;
        soundRadarLiveLevel = 0f;
        soundRadarSustainedSuppressed = false;
        soundRadarBroadbandRejected = false;
        soundRadarSampleRate = 0;
        soundRadarReusedProjection = false;
        if (soundRadarEngine != null) {
            SoundRadarEngine e = soundRadarEngine;
            soundRadarEngine = null;
            e.stop(null);
        }
        hideSoundRadarOverlay();
        if (wasRunning && reason != null && !reason.isEmpty()) {
            recordLog("[OK] Sound Radar berhenti: " + reason);
        }
        releaseMediaProjectionIfUnused();
        refreshPanelControls();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // Berhenti otomatis dan pulihkan layar/thermal/pendingin saat app ditutup
        stopIpadWatch();
        restoreIpadSyncBounded("Aplikasi ditutup");
        stopGameplayRecording("Aplikasi ditutup", false);
        hideViewModeOverlay();
        stopSoundRadar("Aplikasi ditutup");
        releaseMediaProjectionIfUnused();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_HUD_ON.equals(action) || (intent != null && action == null)) {
            showHudBubble();
            scheduleHudVerify();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_HUD_OFF.equals(action)) {
            hideHudBubble();
            refreshPanelControls();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_ASSISTANT_ON.equals(action)) {
            setBrightFullLock(this, true);
            recordLog(applyBrightnessManualSync(this, 255, false));
            showEdgeTab();
            refreshPanelControls();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_HUD_ASSISTANT_ON.equals(action)) {
            setBrightFullLock(this, true);
            recordLog(applyBrightnessManualSync(this, 255, false));
            showHudBubble();
            showEdgeTab();
            scheduleHudVerify();
            refreshPanelControls();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_ASSISTANT_OFF.equals(action)) {
            setBrightFullLock(this, false);
            hideAssistant();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_CROSSHAIR_ON.equals(action)) {
            showCrosshair();
            refreshPanelControls();
        } else if (ACTION_CROSSHAIR_OFF.equals(action)) {
            hideCrosshair();
            refreshPanelControls();
        } else if (ACTION_CROSSHAIR_UPDATE.equals(action)) {
            boolean edit = intent.getBooleanExtra(EXTRA_EDIT_MODE, crosshairEditMode);
            updateCrosshair(edit);
        } else if (ACTION_VIEW_MODE_ON.equals(action)) {
            showViewModeOverlay();
            refreshPanelControls();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_VIEW_MODE_OFF.equals(action)) {
            hideViewModeOverlay();
            refreshPanelControls();
            BoostTileService.requestListeningState(this);
        } else if (ACTION_VIEW_MODE_UPDATE.equals(action)) {
            updateViewModeOverlay();
        } else if (ACTION_SOUND_RADAR_ON.equals(action)) {
            int code = intent.getIntExtra(EXTRA_PROJECTION_CODE, 0);
            Intent mpData = intent.getParcelableExtra(EXTRA_PROJECTION_DATA);
            SharedPreferences sp = getSharedPreferences("gamebooster", MODE_PRIVATE);
            float defSens = SoundRadarEngine.Calibration.resolveEffectiveSensitivity(
                sp.contains(SoundRadarEngine.Spec.PREF_SENSITIVITY),
                sp.getFloat(SoundRadarEngine.Spec.PREF_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY),
                sp.getString(SoundRadarEngine.Calibration.PREF_LAST_STATUS, ""),
                sp.getFloat(SoundRadarEngine.Calibration.PREF_LAST_REC_SENS, -1f));
            float sens = intent.getFloatExtra(EXTRA_RADAR_SENSITIVITY, defSens);
            startSoundRadar(code, mpData, sens);
        } else if (ACTION_SOUND_RADAR_OFF.equals(action)) {
            stopSoundRadar("Dihentikan oleh pengguna");
        } else if (ACTION_SOUND_RADAR_CONFIG.equals(action)) {
            if (!AppGuard.isLockedFeatureBlocked()) {
                float sens = intent.getFloatExtra(EXTRA_RADAR_SENSITIVITY, SoundRadarEngine.Spec.DEFAULT_SENSITIVITY);
                if (soundRadarEngine != null) {
                    soundRadarEngine.setSensitivity(sens);
                }
            }
        } else if (ACTION_RECORD_START.equals(action)) {
            int code = intent.getIntExtra(EXTRA_PROJECTION_CODE, 0);
            Intent mpData = intent.getParcelableExtra(EXTRA_PROJECTION_DATA);
            startGameplayRecording(code, mpData);
        } else if (ACTION_RECORD_STOP.equals(action)) {
            stopGameplayRecording("Dihentikan oleh pengguna", true);
        } else if (ACTION_SOUND_RADAR_CALIBRATE.equals(action)) {
            int code = intent.getIntExtra(EXTRA_PROJECTION_CODE, 0);
            Intent mpData = intent.getParcelableExtra(EXTRA_PROJECTION_DATA);
            startSoundRadarCalibration(code, mpData);
        } else if (ACTION_STOP_ALL.equals(action)) {
            stopAllOverlayFeaturesSync("Dihentikan lewat Tile Panel Cepat");
            stopSelf();
            return START_NOT_STICKY;
        } else if (ACTION_IPAD_WATCH_START.equals(action)) {
            String pkg = intent.getStringExtra(EXTRA_GAME_PKG);
            startIpadWatch(pkg);
        } else if (ACTION_IPAD_WATCH_STOP.equals(action)) {
            stopIpadWatch();
            refreshPanelControls();
        }

        stopSelfIfIdle();
        // START_NOT_STICKY: jangan muncul ulang otomatis jika app ditutup paksa.
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (powerSaveReceiverRegistered) {
            try { unregisterReceiver(powerSaveReceiver); } catch (Exception ignored) {}
            powerSaveReceiverRegistered = false;
        }
        stopIpadWatch();
        restoreIpadSyncBounded("Layanan dihentikan");
        stopGameplayRecording("Layanan overlay dihentikan", false);
        hideViewModeOverlay();
        stopSoundRadar("Layanan overlay dihentikan");
        releaseMediaProjectionIfUnused();
        hideAssistant();
        hideHudBubble();
        hideCrosshair();
        BoostTileService.requestListeningState(this);
        if (handler != null) handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
