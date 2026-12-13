package com.tiiezhu.gamebooster;

/**
 * Katalog 12 game + template UserCustom.ini (reuse dari fps-unlock-120)
 * + 3 profil performa (Hemat / Seimbang / Kompetisi).
 */
public final class Games {

    public static final class Game {
        public final String name, pkg, method, configPath, note, ingame;
        public final int maxAllowedFps; // Flash dikunci 60 resmi (tes live 2026-12-06)

        Game(String n, String p, String m, String c, String no, String ig, int maxFps) {
            name = n; pkg = p; method = m; configPath = c; note = no; ingame = ig;
            maxAllowedFps = maxFps;
        }

        public boolean isFlash() {
            return "com.tencent.igfit".equals(pkg);
        }

        public boolean isCustom() {
            return "CUSTOM".equals(method);
        }
    }

    public static Game customGame(String name, String pkg) {
        return new Game(name, pkg, "CUSTOM", "-",
            "Game kustom: Main + Boost tanpa patch FPS config (template tidak dikenal).", "-", 120);
    }

    public static final class Profile {
        public final String id, label, desc;
        public final int peakHz, minHz, brightness;
        public final String animScale;
        public final boolean gameDriver, disableAutoSync, blockUpdate;

        Profile(String id, String label, int peakHz, int minHz, int brightness,
                String animScale, boolean gameDriver,
                boolean disableAutoSync, boolean blockUpdate, String desc) {
            this.id = id; this.label = label;
            this.peakHz = peakHz; this.minHz = minHz; this.brightness = brightness;
            this.animScale = animScale; this.gameDriver = gameDriver;
            this.disableAutoSync = disableAutoSync;
            this.blockUpdate = blockUpdate;
            this.desc = desc;
        }
    }

    public static final Profile[] PROFILES = new Profile[] {
        new Profile("hemat", "Hemat", 60, 60, 100, "1.0", false, false, false,
            "60Hz, layar redup, hemat baterai"),
        new Profile("seimbang", "Seimbang", 90, 60, 180, "0.5", true, false, false,
            "90Hz, layar sedang, game driver aktif"),
        new Profile("kompetisi", "Kompetisi", 120, 120, 255, "0.0", true, true, true,
            "120Hz, layar terang, tahan update")
    };

    public static Profile profileById(String id) {
        if ("performa".equals(id) || "ultra".equals(id)) return PROFILES[2]; // migrasi v1.0/v1.1 -> Kompetisi
        for (Profile p : PROFILES) if (p.id.equals(id)) return p;
        return PROFILES[1]; // default: Seimbang
    }

    public static final Game[] LIST = new Game[] {
        new Game("PUBG Mobile", "com.tencent.ig", "CONFIG",
            "files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Config/Android/UserCustom.ini",
            "Bisa 120/90/60 FPS. Peringatan: risiko ban 10 tahun — coba di akun cadangan dulu.",
            "Settings > Graphics > Frame Rate: 120 / Extreme+ (Smooth)", 120),
        new Game("PUBG Mobile Flash", "com.tencent.igfit", "CONFIG",
            "files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Config/Android/UserCustom.ini",
            "Flash dikunci 60 FPS resmi (clamp 60) — hanya tersedia 60 FPS stabil, bukan 90/120.",
            "Settings > Graphics > Frame Rate: 60 (Smooth)", 60),
        new Game("PUBG Mobile Lite", "com.tencent.iglite", "CONFIG",
            "files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Config/Android/UserCustom.ini",
            "Atur file config Lite. 90 FPS biasanya paling stabil.",
            "Settings > Graphics > Frame Rate: High / 90", 120),
        new Game("Mobile Legends", "com.mobile.legends", "ASSET",
            "files/Dragon2017/assets (folder, 64-bit arm64-v8a saja)",
            "Set layar 120Hz. Tanpa file asset 64-bit tambahan, batas FPS ikut chipset HP.",
            "Settings > Graphics > Frame Rate: Ultra / Super", 120),
        new Game("Free Fire", "com.dts.freefireth", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Atur layar 120Hz & game driver, lalu pilih High di game.",
            "Settings > Graphics > Frame Rate: High, Graphics: Smooth", 120),
        new Game("Free Fire Max", "com.dts.freefiremax", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Atur layar 120Hz & game driver, lalu pilih High di game.",
            "Settings > Graphics > Frame Rate: High, Graphics: Smooth", 120),
        new Game("Call of Duty Mobile", "com.activision.callofduty.shooter", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Aktifkan 120Hz di sistem lalu pilih Frame Rate Max di game.",
            "Settings > Graphics > Frame Rate: Max, Quality: Low/Medium", 120),
        new Game("Genshin Impact", "com.miHoYo.GenshinImpact", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Paling stabil di 60 FPS; hindari memaksa grafis tinggi + 120 FPS.",
            "Settings > Graphics > FPS: 60, Render: Medium", 120),
        new Game("Honor of Kings", "com.levelinfinite.sgameGlobal", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Aktifkan Ultra FPS di game setelah layar diset 120Hz.",
            "Settings > Graphics > Frame Rate: Ultra / Extreme", 120),
        new Game("Delta Force", "com.garena.game.df", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Pilih Smooth + 120 FPS di pengaturan game.",
            "Settings > Graphics > Frame Rate: 120, Graphics: Smooth", 120),
        new Game("Blood Strike", "com.netease.newspike", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Ringan; lancar di 120 FPS pada grafis Smooth.",
            "Settings > Graphics > Frame Rate: Ultra / 120", 120),
        new Game("Roblox", "com.roblox.client", "SYSTEM",
            "-(via layar 120Hz + game driver)",
            "Layar 120Hz membantu respons, tapi batas FPS tetap ikut game-nya.",
            "Settings > Rendering, matikan efek berat", 120),
    };

    public static boolean isKnownGame(String pkg) {
        for (Game g : LIST) if (g.pkg.equals(pkg)) return true;
        return false;
    }

    // Template UserCustom.ini PUBG (persis dari fps-unlock-120)
    public static final String USERCUSTOM_120 =
        "[UserCustom DeviceProfile]\n" +
        "+CVars=r.PUBGDeviceFPSLow=120\n" +
        "+CVars=r.PUBGDeviceFPSMid=120\n" +
        "+CVars=r.PUBGDeviceFPSHigh=120\n" +
        "+CVars=r.PUBGDeviceFPSHDR=120\n" +
        "+CVars=r.PUBGQualityLevel=0\n" +
        "+CVars=r.ViewDistanceScale=1.0\n" +
        "+CVars=r.ShadowQuality=0\n" +
        "+CVars=r.MobileHDR=0\n";

    public static final String USERCUSTOM_90 =
        "[UserCustom DeviceProfile]\n" +
        "+CVars=r.PUBGDeviceFPSLow=90\n" +
        "+CVars=r.PUBGDeviceFPSMid=90\n" +
        "+CVars=r.PUBGDeviceFPSHigh=90\n" +
        "+CVars=r.PUBGDeviceFPSHDR=90\n" +
        "+CVars=r.PUBGQualityLevel=0\n" +
        "+CVars=r.ViewDistanceScale=1.0\n" +
        "+CVars=r.ShadowQuality=0\n" +
        "+CVars=r.MobileHDR=0\n";

    public static final String USERCUSTOM_60 =
        "[UserCustom DeviceProfile]\n" +
        "+CVars=r.PUBGDeviceFPSLow=60\n" +
        "+CVars=r.PUBGDeviceFPSMid=60\n" +
        "+CVars=r.PUBGDeviceFPSHigh=60\n" +
        "+CVars=r.PUBGDeviceFPSHDR=60\n" +
        "+CVars=r.PUBGQualityLevel=0\n" +
        "+CVars=r.ViewDistanceScale=1.0\n" +
        "+CVars=r.ShadowQuality=0\n" +
        "+CVars=r.MobileHDR=0\n";

    public static int clampFpsForGame(Game g, int fps) {
        int clamped = Math.min(fps, g.maxAllowedFps);
        if (clamped >= 120) return 120;
        if (clamped >= 90) return 90;
        return 60;
    }

    // Label dukungan 120fps per game (No. 118): hanya untuk game yang dukungan
    // 120fps-nya dikenal resmi. Flash selalu "60 FPS" (clamp 60). Game lain /
    // game kustom: "" (tanpa label, jangan ditebak). Label bisa berubah seiring
    // update game; ketersediaan sebenarnya tetap tergantung perangkat.
    public static String fpsSupportLabel(String pkg) {
        if ("com.tencent.igfit".equals(pkg)) return "60 FPS";
        if ("com.tencent.ig".equals(pkg)
            || "com.mobile.legends".equals(pkg)
            || "com.activision.callofduty.shooter".equals(pkg)
            || "com.dts.freefiremax".equals(pkg)
            || "com.levelinfinite.sgameGlobal".equals(pkg)
            || "com.garena.game.df".equals(pkg)
            || "com.netease.newspike".equals(pkg)) return "120 FPS";
        return "";
    }

    public static String templateFor(int fps) {
        if (fps >= 120) return USERCUSTOM_120;
        if (fps >= 90) return USERCUSTOM_90;
        return USERCUSTOM_60;
    }

    public static String ladbCommands(Game g, int fps) {
        int safeFps = clampFpsForGame(g, fps);
        int hz = g.isFlash() ? 60 : Math.min(120, Math.max(60, safeFps));
        String src = "/sdcard/Download/FPSUnlock120/" + g.pkg + "/UserCustom.ini";
        String dst = "/sdcard/Android/data/" + g.pkg + "/" + g.configPath;
        String dstDir = dst.substring(0, dst.lastIndexOf('/'));
        return "cp " + dst + " /sdcard/Download/FPSUnlock120/" + g.pkg + "/UserCustom.ini.bak\n" +
            "cp " + src + " " + dst + "\n" +
            "chmod 644 " + dst + "\n" +
            "ls -l " + dstDir + "/UserCustom.ini\n" +
            "settings put system peak_refresh_rate " + hz;
    }
}
