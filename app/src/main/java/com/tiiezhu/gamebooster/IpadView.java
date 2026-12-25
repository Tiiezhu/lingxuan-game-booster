package com.tiiezhu.gamebooster;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mode iPad View non-root via Shizuku (uid 2000): ubah resolusi & densitas layar via 'wm size' / 'wm density'
 * sebelum game dibuka dan pulihkan otomatis saat Stop Booster / app ditutup / game keluar.
 * TIDAK menyentuh atau menulis file game apa pun.
 */
public final class IpadView {

    private IpadView() {}

    /** Spesifikasi & logika murni Java (dapat diuji di SelfCheck tanpa android.jar). */
    public static final class Spec {
        public static final String TITLE = "Mode iPad View";
        public static final String HONEST_WARNING =
            "Layar HP ikut berubah selama mode aktif (termasuk UI di luar game); "
            + "gambar terlihat gepeng kecuali Letterbox; coba di akun percobaan dulu.";
        public static final String SHIZUKU_REQUIRED_NOTE =
            "Syarat wajib: Shizuku aktif (uid 2000). Ubah resolusi dan densitas layar via wm size / wm density tanpa mengubah file game.";
        public static final String LETTERBOX_UNAVAILABLE_REASON =
            "Mode Letterbox tidak tersedia di Android 11+ non-root: perintah 'wm overscan' sudah dihapus Google sejak Android 11 (API 30), "
            + "sedangkan kombinasi 'wm size' + 'wm scaling off' tidak konsisten antar ROM OEM (bisa tetap gepeng atau koordinat sentuhan meleset) "
            + "dan pada layar 20:9 posisi landscape bilah hitamnya berada di kiri-kanan (pillarbox), bukan atas-bawah.";

        public static final String BTN_APPLY_LAUNCH = "Aktifkan iPad View & Buka Game";
        public static final String BTN_RESTORE = "Pulihkan Layar";
        public static final String BTN_GOTO_SHIZUKU = "Buka Panel Shizuku & Panduan Pairing";

        public static final String MODE_4_3 = "4_3";
        public static final String MODE_16_10 = "16_10";
        public static final String MODE_LETTERBOX = "letterbox";

        public static final String PREF_SELECTED_MODE = "ipad_selected_mode";
        public static final String PREF_ACTIVE = "ipad_view_active";
        public static final String PREF_ACTIVE_MODE = "ipad_active_mode";
        public static final String PREF_ACTIVE_W = "ipad_active_w";
        public static final String PREF_ACTIVE_H = "ipad_active_h";
        public static final String PREF_ACTIVE_D = "ipad_active_d";
        public static final String PREF_TARGET_PKG = "ipad_target_pkg";
        public static final String PREF_SAVED = "ipad_saved_orig";
        public static final String PREF_ORIG_PHYS_W = "ipad_orig_phys_w";
        public static final String PREF_ORIG_PHYS_H = "ipad_orig_phys_h";
        public static final String PREF_ORIG_OVR_W = "ipad_orig_ovr_w";
        public static final String PREF_ORIG_OVR_H = "ipad_orig_ovr_h";
        public static final String PREF_ORIG_PHYS_D = "ipad_orig_phys_d";
        public static final String PREF_ORIG_OVR_D = "ipad_orig_ovr_d";

        public static final int MIN_SAFE_DENSITY = 160;
        public static final int MAX_SAFE_DENSITY = 640;

        public static final class Mode {
            public final String id;
            public final String label;
            public final String shortDesc;
            public final int ratioLong;
            public final int ratioShort;
            public final boolean available;
            public final String unavailableReason;

            public Mode(String id, String label, String shortDesc, int ratioLong, int ratioShort,
                        boolean available, String unavailableReason) {
                this.id = id;
                this.label = label;
                this.shortDesc = shortDesc;
                this.ratioLong = ratioLong;
                this.ratioShort = ratioShort;
                this.available = available;
                this.unavailableReason = unavailableReason;
            }
        }

        public static final Mode[] MODES = new Mode[] {
            new Mode(MODE_4_3, "4:3 Penuh", "FOV paling lebar, paling gepeng",
                4, 3, true, ""),
            new Mode(MODE_16_10, "16:10", "Jalan tengah, gepeng lebih ringan",
                16, 10, true, ""),
            new Mode(MODE_LETTERBOX, "Letterbox (Tidak Tersedia)",
                "4:3 bilah hitam tanpa distorsi — tidak andal di non-root Android 11+",
                4, 3, false, LETTERBOX_UNAVAILABLE_REASON)
        };

        public static Mode modeById(String id) {
            for (Mode m : MODES) {
                if (m.id.equals(id)) return m;
            }
            return MODES[0];
        }

        public static final class DisplayState {
            public final int physW;
            public final int physH;
            public final int overrideW;
            public final int overrideH;
            public final int physDensity;
            public final int overrideDensity;

            public DisplayState(int physW, int physH, int overrideW, int overrideH,
                                int physDensity, int overrideDensity) {
                this.physW = physW;
                this.physH = physH;
                this.overrideW = overrideW;
                this.overrideH = overrideH;
                this.physDensity = physDensity;
                this.overrideDensity = overrideDensity;
            }

            public boolean hasPhysicalSize() {
                return physW > 0 && physH > 0;
            }

            public boolean hasPhysicalDensity() {
                return physDensity > 0;
            }

            public int activeW() { return overrideW > 0 ? overrideW : physW; }
            public int activeH() { return overrideH > 0 ? overrideH : physH; }
            public int activeDensity() { return overrideDensity > 0 ? overrideDensity : physDensity; }
        }

        public static final class TargetSpec {
            public final Mode mode;
            public final int width;
            public final int height;
            public final int density;
            public final String sizeCmd;
            public final String densityCmd;

            public TargetSpec(Mode mode, int width, int height, int density) {
                this.mode = mode;
                this.width = width;
                this.height = height;
                this.density = density;
                this.sizeCmd = "wm size " + width + "x" + height;
                this.densityCmd = "wm density " + density;
            }
        }

        private static final Pattern PAT_PHYS_SIZE =
            Pattern.compile("Physical\\s+size\\s*:\\s*(\\d+)\\s*x\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
        private static final Pattern PAT_OVR_SIZE =
            Pattern.compile("Override\\s+size\\s*:\\s*(\\d+)\\s*x\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
        private static final Pattern PAT_PHYS_DENS =
            Pattern.compile("Physical\\s+density\\s*:\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
        private static final Pattern PAT_OVR_DENS =
            Pattern.compile("Override\\s+density\\s*:\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

        public static DisplayState parseWmOutputs(String sizeOut, String densityOut) {
            int pw = 0, ph = 0, ow = 0, oh = 0, pd = 0, od = 0;
            if (sizeOut != null) {
                Matcher mp = PAT_PHYS_SIZE.matcher(sizeOut);
                if (mp.find()) {
                    pw = safeInt(mp.group(1));
                    ph = safeInt(mp.group(2));
                }
                Matcher mo = PAT_OVR_SIZE.matcher(sizeOut);
                if (mo.find()) {
                    ow = safeInt(mo.group(1));
                    oh = safeInt(mo.group(2));
                }
            }
            if (densityOut != null) {
                Matcher mp = PAT_PHYS_DENS.matcher(densityOut);
                if (mp.find()) {
                    pd = safeInt(mp.group(1));
                }
                Matcher mo = PAT_OVR_DENS.matcher(densityOut);
                if (mo.find()) {
                    od = safeInt(mo.group(1));
                }
            }
            return new DisplayState(pw, ph, ow, oh, pd, od);
        }

        private static int safeInt(String s) {
            try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
        }

        private static int roundEven(double v) {
            int n = (int) Math.round(v);
            if (n < 2) n = 2;
            return (n % 2 == 0) ? n : (n + 1);
        }

        /**
         * Hitung resolusi & densitas target dari ukuran fisik asli HP.
         * Menjaga sisi panjang (agar tajam saat main) dan menyesuaikan sisi pendek ke rasio 4:3 atau 16:10,
         * serta menskalakan densitas berdasarkan akar rasio luas agar UI tetap terbaca & bisa disentuh.
         */
        public static TargetSpec computeTarget(DisplayState orig, Mode mode) {
            if (orig == null || !orig.hasPhysicalSize() || mode == null || !mode.available) {
                return null;
            }
            boolean portraitNatural = orig.physW <= orig.physH;
            int shortSide = Math.min(orig.physW, orig.physH);
            int longSide = Math.max(orig.physW, orig.physH);

            int newShort = roundEven((double) longSide * mode.ratioShort / mode.ratioLong);
            int newLong = longSide;
            if (newShort < shortSide) {
                newShort = shortSide;
                newLong = roundEven((double) shortSide * mode.ratioLong / mode.ratioShort);
            }

            int targetW = portraitNatural ? newShort : newLong;
            int targetH = portraitNatural ? newLong : newShort;

            int baseD = orig.physDensity > 0 ? orig.physDensity : 320;
            double areaRatio = ((double) targetW * (double) targetH) / ((double) orig.physW * (double) orig.physH);
            int targetD = (int) Math.round(baseD * Math.sqrt(Math.max(0.25, areaRatio)));
            if (targetD < MIN_SAFE_DENSITY) targetD = MIN_SAFE_DENSITY;
            if (targetD > MAX_SAFE_DENSITY) targetD = MAX_SAFE_DENSITY;

            return new TargetSpec(mode, targetW, targetH, targetD);
        }

        public static String buildRestoreSizeCmd(int origOverrideW, int origOverrideH) {
            if (origOverrideW >= 240 && origOverrideW <= 16384
                    && origOverrideH >= 240 && origOverrideH <= 16384) {
                return "wm size " + origOverrideW + "x" + origOverrideH;
            }
            return "wm size reset";
        }

        public static String buildRestoreDensityCmd(int origOverrideD) {
            if (origOverrideD >= MIN_SAFE_DENSITY && origOverrideD <= MAX_SAFE_DENSITY) {
                return "wm density " + origOverrideD;
            }
            return "wm density reset";
        }

        public static String formatRatioLabel(int w, int h) {
            if (w <= 0 || h <= 0) return "-";
            int lo = Math.min(w, h);
            int hi = Math.max(w, h);
            double r = (double) hi / (double) lo;
            if (Math.abs(r - (4.0 / 3.0)) < 0.03) return "4:3";
            if (Math.abs(r - 1.6) < 0.03) return "16:10";
            if (Math.abs(r - (16.0 / 9.0)) < 0.03) return "16:9";
            return String.format(Locale.US, "%.2f:1", r);
        }

        public static String formatStatusLine(boolean shizukuGranted, boolean active,
                                              String activeModeId, int activeW, int activeH, int activeD,
                                              int origW, int origH, int origD) {
            if (!shizukuGranted) {
                return "Status: Nonaktif (Shizuku belum terhubung / belum diizinkan)";
            }
            if (active && activeW > 0 && activeH > 0) {
                Mode m = modeById(activeModeId);
                String origStr = (origW > 0 && origH > 0)
                    ? (" | Asli tersimpan: " + origW + "x" + origH + (origD > 0 ? (" @ " + origD + " dpi") : ""))
                    : "";
                return "Status: Aktif (" + m.label + ") | Resolusi aktif: "
                    + activeW + "x" + activeH + " (" + formatRatioLabel(activeW, activeH) + ")"
                    + (activeD > 0 ? (" @ " + activeD + " dpi") : "")
                    + origStr;
            }
            String curRes = (activeW > 0 && activeH > 0)
                ? (activeW + "x" + activeH + " (" + formatRatioLabel(activeW, activeH) + ")"
                    + (activeD > 0 ? (" @ " + activeD + " dpi") : ""))
                : "baca saat diaktifkan";
            return "Status: Normal (nonaktif) | Layar saat ini: " + curRes;
        }

        /** Perintah cek foreground & proses game via Shizuku uid 2000 untuk auto-restore saat game keluar. */
        public static String buildForegroundCheckCmd(String pkg) {
            if (!SysStats.isSafePackageName(pkg)) return null;
            return "dumpsys activity activities 2>/dev/null | grep -E \"topResumedActivity|mResumedActivity\" | head -n 6; echo ---PID---; pidof " + pkg;
        }

        public static final class WatchStatus {
            public final boolean hasResumedInfo;
            public final boolean resumedHasGame;
            public final boolean pidAlive;

            public WatchStatus(boolean hasResumedInfo, boolean resumedHasGame, boolean pidAlive) {
                this.hasResumedInfo = hasResumedInfo;
                this.resumedHasGame = resumedHasGame;
                this.pidAlive = pidAlive;
            }
        }

        public static WatchStatus parseForegroundCheck(String out, String pkg) {
            if (out == null || pkg == null || pkg.isEmpty()) {
                return new WatchStatus(false, false, false);
            }
            String[] parts = out.split("---PID---", 2);
            String resumedPart = parts.length > 0 ? parts[0].trim() : "";
            String pidPart = parts.length > 1 ? parts[1].trim() : "";
            boolean hasResumed = !resumedPart.isEmpty();
            boolean resumedHas = hasResumed && (resumedPart.contains(pkg + "/") || resumedPart.contains(" " + pkg));
            boolean pidAlive = pidPart.matches(".*\\d+.*");
            return new WatchStatus(hasResumed, resumedHas, pidAlive);
        }

        public static boolean shouldAutoRestore(boolean seenGame, WatchStatus st, int consecutiveMisses) {
            if (!seenGame || st == null) return false;
            if (!st.pidAlive && (!st.hasResumedInfo || !st.resumedHasGame)) {
                return true;
            }
            return st.hasResumedInfo && !st.resumedHasGame && consecutiveMisses >= 2;
        }
    }

    public static final class ApplyResult {
        public final boolean ok;
        public final Spec.TargetSpec target;
        public final Spec.DisplayState original;
        public final String message;

        ApplyResult(boolean ok, Spec.TargetSpec target, Spec.DisplayState original, String message) {
            this.ok = ok;
            this.target = target;
            this.original = original;
            this.message = message;
        }
    }

    public static final class RestoreResult {
        public final boolean ok;
        public final boolean wasActive;
        public final String message;

        RestoreResult(boolean ok, boolean wasActive, String message) {
            this.ok = ok;
            this.wasActive = wasActive;
            this.message = message;
        }
    }

    public static boolean isActive(Context ctx) {
        if (ctx == null) return false;
        return ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE)
            .getBoolean(Spec.PREF_ACTIVE, false);
    }

    public static Spec.DisplayState readDisplayStateSync() {
        if (!ShizukuHelper.isGranted()) return null;
        ShizukuHelper.Result rSize = ShizukuHelper.exec("wm size", 4000);
        ShizukuHelper.Result rDens = ShizukuHelper.exec("wm density", 4000);
        if (!rSize.ok || !rDens.ok) return null;
        return Spec.parseWmOutputs(rSize.out, rDens.out);
    }

    /**
     * Alur aman:
     * 1) Cek Shizuku wajib aktif & mode tersedia.
     * 2) Baca & simpan ukuran + densitas asli layar (sebelum diubah).
     * 3) Jalankan 'wm size WxH' + 'wm density D' via Shizuku; rollback bila salah satu gagal.
     */
    public static ApplyResult applySync(Context ctx, Spec.Mode mode, String targetGamePkg) {
        if (!ShizukuHelper.isGranted()) {
            return new ApplyResult(false, null, null,
                "[GAGAL] Mode iPad View butuh Shizuku aktif dan diizinkan. Buka panel 8. Shizuku dan ikuti panduan pairing.");
        }
        if (mode == null || !mode.available) {
            String reason = mode != null ? mode.unavailableReason : "Mode rasio tidak valid.";
            return new ApplyResult(false, null, null,
                "[GAGAL] " + (mode != null ? mode.label : "Mode") + ": " + reason);
        }

        ShizukuHelper.Result rSize = ShizukuHelper.exec("wm size", 4000);
        ShizukuHelper.Result rDens = ShizukuHelper.exec("wm density", 4000);
        if (!rSize.ok || !rDens.ok) {
            return new ApplyResult(false, null, null,
                "[GAGAL] Tidak bisa membaca layar awal (wm size: " + rSize.summary()
                + ", wm density: " + rDens.summary() + ") — perubahan dibatalkan.");
        }
        Spec.DisplayState live = Spec.parseWmOutputs(rSize.out, rDens.out);
        if (!live.hasPhysicalSize() || !live.hasPhysicalDensity()) {
            return new ApplyResult(false, null, live,
                "[GAGAL] Output wm size / wm density tidak terbaca (" + rSize.summary()
                + " / " + rDens.summary() + ") — perubahan dibatalkan.");
        }

        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        Spec.DisplayState orig;
        if (prefs.getBoolean(Spec.PREF_SAVED, false)) {
            orig = new Spec.DisplayState(
                prefs.getInt(Spec.PREF_ORIG_PHYS_W, live.physW),
                prefs.getInt(Spec.PREF_ORIG_PHYS_H, live.physH),
                prefs.getInt(Spec.PREF_ORIG_OVR_W, 0),
                prefs.getInt(Spec.PREF_ORIG_OVR_H, 0),
                prefs.getInt(Spec.PREF_ORIG_PHYS_D, live.physDensity),
                prefs.getInt(Spec.PREF_ORIG_OVR_D, 0));
        } else {
            orig = live;
            // Simpan baseline asli SEBELUM mengubah layar
            prefs.edit()
                .putBoolean(Spec.PREF_SAVED, true)
                .putInt(Spec.PREF_ORIG_PHYS_W, orig.physW)
                .putInt(Spec.PREF_ORIG_PHYS_H, orig.physH)
                .putInt(Spec.PREF_ORIG_OVR_W, orig.overrideW)
                .putInt(Spec.PREF_ORIG_OVR_H, orig.overrideH)
                .putInt(Spec.PREF_ORIG_PHYS_D, orig.physDensity)
                .putInt(Spec.PREF_ORIG_OVR_D, orig.overrideDensity)
                .commit();
        }

        Spec.TargetSpec target = Spec.computeTarget(orig, mode);
        if (target == null) {
            return new ApplyResult(false, null, orig,
                "[GAGAL] Tidak bisa menghitung target resolusi untuk mode " + mode.label + ".");
        }

        ShizukuHelper.Result setSize = ShizukuHelper.exec(target.sizeCmd, 4000);
        if (!setSize.ok) {
            return new ApplyResult(false, target, orig,
                "[GAGAL] " + target.sizeCmd + ": " + setSize.summary());
        }

        ShizukuHelper.Result setDens = ShizukuHelper.exec(target.densityCmd, 4000);
        if (!setDens.ok) {
            String rollbackSize = Spec.buildRestoreSizeCmd(orig.overrideW, orig.overrideH);
            ShizukuHelper.exec(rollbackSize, 4000);
            return new ApplyResult(false, target, orig,
                "[GAGAL] " + target.densityCmd + ": " + setDens.summary()
                + " (ukuran layar dikembalikan via '" + rollbackSize + "').");
        }

        prefs.edit()
            .putBoolean(Spec.PREF_ACTIVE, true)
            .putString(Spec.PREF_ACTIVE_MODE, mode.id)
            .putInt(Spec.PREF_ACTIVE_W, target.width)
            .putInt(Spec.PREF_ACTIVE_H, target.height)
            .putInt(Spec.PREF_ACTIVE_D, target.density)
            .putString(Spec.PREF_TARGET_PKG, targetGamePkg != null ? targetGamePkg : "")
            .commit();

        return new ApplyResult(true, target, orig,
            "[OK] Mode iPad View (" + mode.label + ") aktif: '" + target.sizeCmd
            + "' & '" + target.densityCmd + "' (asli tersimpan: "
            + orig.activeW() + "x" + orig.activeH() + " @ " + orig.activeDensity() + " dpi).");
    }

    /** Pulihkan ukuran & densitas layar ke kondisi awal tersimpan (atau reset bila tidak ada override awal). */
    public static RestoreResult restoreSync(Context ctx, String reason, boolean forceResetIfInactive) {
        SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
        boolean active = prefs.getBoolean(Spec.PREF_ACTIVE, false);
        boolean saved = prefs.getBoolean(Spec.PREF_SAVED, false);
        if (!active && !saved && !forceResetIfInactive) {
            return new RestoreResult(true, false, "");
        }
        if (!ShizukuHelper.isGranted()) {
            return new RestoreResult(false, active,
                "[GAGAL] Tidak bisa pulihkan layar (" + reason
                + "): Shizuku tidak aktif. Aktifkan Shizuku lalu ketuk 'Pulihkan Layar' (atau jalankan 'wm size reset' & 'wm density reset').");
        }

        int ovrW = saved ? prefs.getInt(Spec.PREF_ORIG_OVR_W, 0) : 0;
        int ovrH = saved ? prefs.getInt(Spec.PREF_ORIG_OVR_H, 0) : 0;
        int ovrD = saved ? prefs.getInt(Spec.PREF_ORIG_OVR_D, 0) : 0;
        String cmdSize = Spec.buildRestoreSizeCmd(ovrW, ovrH);
        String cmdDens = Spec.buildRestoreDensityCmd(ovrD);

        ShizukuHelper.Result rSize = ShizukuHelper.exec(cmdSize, 4000);
        ShizukuHelper.Result rDens = ShizukuHelper.exec(cmdDens, 4000);
        if (rSize.ok && rDens.ok) {
            prefs.edit()
                .putBoolean(Spec.PREF_ACTIVE, false)
                .putBoolean(Spec.PREF_SAVED, false)
                .putString(Spec.PREF_ACTIVE_MODE, "")
                .putInt(Spec.PREF_ACTIVE_W, 0)
                .putInt(Spec.PREF_ACTIVE_H, 0)
                .putInt(Spec.PREF_ACTIVE_D, 0)
                .putString(Spec.PREF_TARGET_PKG, "")
                .commit();
            return new RestoreResult(true, active,
                "[OK] Layar dipulihkan (" + reason + "): '" + cmdSize + "' & '" + cmdDens + "'.");
        }
        return new RestoreResult(false, active,
            "[GAGAL] Pulihkan layar (" + reason + "): " + cmdSize + " -> " + rSize.summary()
            + " | " + cmdDens + " -> " + rDens.summary());
    }
}
