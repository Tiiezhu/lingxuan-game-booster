package com.tiiezhu.gamebooster;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bypass Charging versi terbaik (jujur): pengingat batas + pantau panas, ditambah
 * kontrol pengisian best-effort via Shizuku.
 *
 * Bypass charging sejati adalah fitur perangkat keras/firmware; aplikasi tidak bisa
 * menciptakannya. Di sini LingXuan mencoba menulis jalur kontrol sysfs yang dikenal
 * lewat Shizuku (uid 2000), memverifikasi dengan baca-balik, dan hanya mengklaim
 * berhasil bila terbukti. Di banyak ROM stok shell akan ditolak; maka fitur kembali
 * ke pengingat + Pendingin Otomatis dengan status jujur "tidak didukung di HP ini".
 * Nilai yang ditulis hanya berasal dari tabel tetap di Spec (tanpa input bebas).
 */
public final class BypassCharging {

    private static final String CH_ID = "game_booster_charge_alert";
    private static final int NOTIF_ID = 102;
    private static final Object LOCK = new Object();
    private static volatile long lastPendingRetryMs = 0L;

    private BypassCharging() {}

    /** Spesifikasi & logika murni Java (dapat diverifikasi SelfCheck tanpa android.jar). */
    public static final class Spec {
        public static final String TITLE = "Bypass Charging";
        public static final String HONEST_NOTE =
            "Kontrol pengisian best-effort lewat Shizuku, bukan bypass hardware. "
            + "Bypass sejati adalah fitur perangkat keras HP; aplikasi tidak bisa menciptakannya. "
            + "LingXuan mencoba jalur kontrol pengisian yang dikenal dan hanya mengklaim berhasil "
            + "bila terbukti lewat baca-balik. Bila HP menolak, fitur ini kembali ke pengingat "
            + "batas dan pantau panas.";

        public static final String PREF_ENABLED = "bypass_remind_enabled";
        public static final String PREF_LIMIT_PCT = "bypass_limit_pct";
        public static final String PREF_AUTO_ENABLED = "bypass_auto_enabled";
        public static final String PREF_SUPPORT_STATE = "bypass_support_state";
        public static final String PREF_ACTIVE_PATH = "bypass_active_path";
        public static final String PREF_ORIG_VALUE = "bypass_orig_value";
        public static final String PREF_STATE = "bypass_state";
        public static final String PREF_LAST_SUMMARY = "bypass_last_summary";

        public static final int[] LIMIT_OPTIONS = { 70, 80, 90 };
        public static final int DEFAULT_LIMIT_PCT = 80;

        public static final int SUPPORT_UNKNOWN = 0;
        public static final int SUPPORT_YES = 1;
        public static final int SUPPORT_NO = 2;

        public static final int STATE_IDLE = 0;
        public static final int STATE_STOPPED_LIMIT = 1;
        public static final int STATE_PAUSED_HEAT = 2;
        public static final int STATE_PENDING_RESTORE = 3;

        public static final float HEAT_PAUSE_TEMP_C = 45.0f;
        public static final float HEAT_RESUME_TEMP_C = 42.0f;
        public static final int RESUME_BELOW_LIMIT_PCT = 5;

        /** Satu jalur kontrol sysfs: nilai berhenti dan nilai jalan dari tabel tetap. */
        public static final class ControlPath {
            public final String path;
            /** Nilai untuk menghentikan pengisian; null untuk jenis batas persen. */
            public final String stopValue;
            /** Nilai untuk menjalankan pengisian; null berarti pulihkan nilai asli. */
            public final String runValue;
            /** true bila node menerima persen batas (charge_control_limit). */
            public final boolean limitKind;

            ControlPath(String path, String stopValue, String runValue, boolean limitKind) {
                this.path = path;
                this.stopValue = stopValue;
                this.runValue = runValue;
                this.limitKind = limitKind;
            }
        }

        /** Tabel jalur kontrol yang dikenal, urutan percobaan dari yang paling umum. */
        public static final ControlPath[] CONTROL_PATHS = {
            new ControlPath("/sys/class/power_supply/battery/charging_enabled", "0", "1", false),
            new ControlPath("/sys/class/power_supply/battery/input_suspend", "1", "0", false),
            new ControlPath("/sys/class/power_supply/battery/battery_charging_enabled", "0", "1", false),
            new ControlPath("/sys/class/power_supply/battery/mmi_charging_enable", "0", "1", false),
            new ControlPath("/sys/class/power_supply/charger/bypass_charging", "1", "0", false),
            new ControlPath("/sys/class/power_supply/battery/charge_control_limit", null, null, true)
        };

        /** Jalur sysfs yang dikenal (untuk cek keberadaan read-only). */
        public static final String[] KNOWN_SYSFS_PATHS = {
            "/sys/class/power_supply/battery/charging_enabled",
            "/sys/class/power_supply/battery/input_suspend",
            "/sys/class/power_supply/battery/battery_charging_enabled",
            "/sys/class/power_supply/battery/mmi_charging_enable",
            "/sys/class/power_supply/charger/bypass_charging",
            "/sys/class/power_supply/battery/charge_control_limit"
        };

        public static ControlPath findPath(String path) {
            if (path == null) return null;
            for (ControlPath cp : CONTROL_PATHS) {
                if (cp.path.equals(path)) return cp;
            }
            return null;
        }

        public static int clampLimitPct(int pct) {
            for (int opt : LIMIT_OPTIONS) {
                if (opt == pct) return opt;
            }
            return DEFAULT_LIMIT_PCT;
        }

        public static boolean shouldAlert(boolean enabled, boolean gameModeActive,
                                          boolean charging, int levelPct, int limitPct) {
            return enabled && gameModeActive && charging && levelPct >= clampLimitPct(limitPct);
        }

        public static String formatLimitAlert(int limitPct) {
            return "Baterai sudah " + clampLimitPct(limitPct)
                + "% — cabut charger supaya baterai tidak panas saat main";
        }

        public static String formatSysfsReport(String foundPath) {
            if (foundPath == null || foundPath.isEmpty()) {
                return "Jalur kontrol pengisian: tidak ditemukan di HP ini";
            }
            return "Jalur kontrol pengisian ditemukan: " + foundPath
                + " (belum terbukti bisa ditulis, ketuk Uji Dukungan HP Ini)";
        }

        public static String formatLiveLine(boolean gameModeActive, boolean charging,
                                            int levelPct, float tempC, int limitPct) {
            String lvl = levelPct >= 0 ? (levelPct + "%") : "-";
            String tmp = tempC >= 0f ? String.format(Locale.US, "%.1f°C", tempC) : "-";
            String chg = charging ? "Sedang di-charge" : "Tidak di-charge";
            String gm = gameModeActive ? "Game Mode aktif" : "Game Mode nonaktif";
            return chg + " | Baterai " + lvl + " | Suhu " + tmp
                + " | Batas " + clampLimitPct(limitPct) + "% | " + gm;
        }

        // ---------- validasi nilai (anti injeksi shell) ----------

        /** Nilai asli node hanya boleh dipulihkan bila bentuknya dikenal aman. */
        public static boolean isRestorableOriginal(ControlPath cp, String value) {
            if (cp == null || value == null) return false;
            if (cp.limitKind) {
                Integer pct = parsePct(value);
                return pct != null && pct >= 0 && pct <= 100;
            }
            return "0".equals(value) || "1".equals(value);
        }

        /**
         * Satu-satunya gerbang nilai tulis: hanya nilai dari tabel tetap,
         * persen batas yang dikenal, atau nilai asli yang sudah tervalidasi.
         */
        public static boolean isWritableValue(ControlPath cp, String value, String origValue) {
            if (cp == null || value == null) return false;
            if (value.equals(origValue)) return isRestorableOriginal(cp, value);
            if (cp.limitKind) {
                // Hanya digit 0..100 (parsePct menolak karakter lain), aman untuk shell.
                // Perlu rentang penuh agar jeda panas bisa menulis level baterai saat ini.
                Integer pct = parsePct(value);
                return pct != null && pct >= 0 && pct <= 100;
            }
            return value.equals(cp.stopValue) || value.equals(cp.runValue);
        }

        public static Integer parsePct(String value) {
            if (value == null || value.isEmpty() || value.length() > 3) return null;
            for (int i = 0; i < value.length(); i++) {
                char c = value.charAt(i);
                if (c < '0' || c > '9') return null;
            }
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /** Nilai berhenti untuk jalur ini pada batas persen tertentu. */
        public static String stopValueFor(ControlPath cp, int limitPct) {
            if (cp == null) return null;
            if (cp.limitKind) return String.valueOf(clampLimitPct(limitPct));
            return cp.stopValue;
        }

        /** Nilai jalan/pulih: nilai asli yang tercatat selalu menang. */
        public static String runValueFor(ControlPath cp, String origValue) {
            if (cp == null) return null;
            if (origValue != null && isRestorableOriginal(cp, origValue)) return origValue;
            return cp.runValue;
        }

        /** Perintah baca; null bila jalur tidak ada di tabel tetap. */
        public static String buildReadCmd(String path) {
            if (findPath(path) == null) return null;
            return "cat " + path;
        }

        /** Perintah tulis; null bila jalur/nilai tidak lolos validasi tabel. */
        public static String buildWriteCmd(String path, String value, String origValue) {
            ControlPath cp = findPath(path);
            if (!isWritableValue(cp, value, origValue)) return null;
            return "echo " + value + " > " + path;
        }

        /** Ambil token pertama keluaran cat sebagai nilai node. */
        public static String parseNodeValue(String out) {
            if (out == null) return null;
            String t = out.trim();
            if (t.isEmpty()) return null;
            int sp = 0;
            while (sp < t.length() && !Character.isWhitespace(t.charAt(sp))) sp++;
            return t.substring(0, sp);
        }

        // ---------- keputusan kontrol otomatis (murni) ----------

        /**
         * Keadaan yang diinginkan dari kondisi sekarang.
         * Histeresis: berhenti di batas, lanjut di batas-5%; jeda panas di 45°C,
         * lanjut di 42°C bila baterai di bawah batas. Di luar Game Mode, charger
         * dicabut, toggle mati, atau tidak didukung: selalu kembali jalan (IDLE).
         */
        public static int desiredState(boolean autoEnabled, boolean supported,
                                       boolean gameModeActive, boolean charging,
                                       int levelPct, int limitPct, float tempC,
                                       int currentState) {
            if (!autoEnabled || !supported || !gameModeActive || !charging) {
                return STATE_IDLE;
            }
            int limit = clampLimitPct(limitPct);
            if (tempC >= HEAT_PAUSE_TEMP_C) return STATE_PAUSED_HEAT;
            if (currentState == STATE_PAUSED_HEAT && tempC > HEAT_RESUME_TEMP_C) {
                return STATE_PAUSED_HEAT;
            }
            if (levelPct >= limit) return STATE_STOPPED_LIMIT;
            if (currentState == STATE_STOPPED_LIMIT
                    && levelPct > limit - RESUME_BELOW_LIMIT_PCT) {
                return STATE_STOPPED_LIMIT;
            }
            return STATE_IDLE;
        }

        public static String formatSupportLine(int supportState, String activePath) {
            if (supportState == SUPPORT_YES) {
                return "Dukungan HP ini: didukung (jalur: " + activePath + ")";
            }
            if (supportState == SUPPORT_NO) {
                return "Dukungan HP ini: tidak didukung di HP ini "
                    + "(pengingat dan Pendingin Otomatis tetap berjalan)";
            }
            return "Dukungan HP ini: belum diuji";
        }

        public static String formatStateLine(int state, boolean autoEnabled,
                                             int supportState, int limitPct) {
            if (state == STATE_PENDING_RESTORE) {
                return "Keadaan: menunggu pemulihan pengisian "
                    + "(percobaan terakhir gagal, akan dicoba lagi)";
            }
            if (state == STATE_STOPPED_LIMIT) {
                return "Keadaan: pengisian dihentikan di batas "
                    + clampLimitPct(limitPct) + "% (lanjut di "
                    + (clampLimitPct(limitPct) - RESUME_BELOW_LIMIT_PCT) + "%)";
            }
            if (state == STATE_PAUSED_HEAT) {
                return "Keadaan: pengisian dijeda karena panas (lanjut di 42°C)";
            }
            if (!autoEnabled) return "Keadaan: pengingat saja (kontrol otomatis mati)";
            if (supportState != SUPPORT_YES) {
                return "Keadaan: pengingat saja (kontrol belum terbukti didukung)";
            }
            return "Keadaan: ngecas normal, siap berhenti di batas "
                + clampLimitPct(limitPct) + "% saat Game Mode";
        }
    }

    // ---------- akses node lewat Shizuku ----------

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
    }

    public static int supportState(Context ctx) {
        if (ctx == null) return Spec.SUPPORT_UNKNOWN;
        return prefs(ctx).getInt(Spec.PREF_SUPPORT_STATE, Spec.SUPPORT_UNKNOWN);
    }

    public static int currentState(Context ctx) {
        if (ctx == null) return Spec.STATE_IDLE;
        return prefs(ctx).getInt(Spec.PREF_STATE, Spec.STATE_IDLE);
    }

    public static boolean isAutoEnabled(Context ctx) {
        if (ctx == null) return false;
        return prefs(ctx).getBoolean(Spec.PREF_AUTO_ENABLED, false);
    }

    /** Baca nilai node lewat Shizuku; null bila gagal/tidak ada. */
    private static String readNode(String path) {
        String cmd = Spec.buildReadCmd(path);
        if (cmd == null) return null;
        ShizukuHelper.Result r = ShizukuHelper.exec(cmd, 3000);
        if (!r.ok) return null;
        return Spec.parseNodeValue(r.out);
    }

    /** Tulis lalu verifikasi baca-balik; true hanya bila nilai terbukti berubah. */
    private static boolean writeNodeVerified(String path, String value, String origValue) {
        String cmd = Spec.buildWriteCmd(path, value, origValue);
        if (cmd == null) return false;
        ShizukuHelper.Result r = ShizukuHelper.exec(cmd, 3000);
        if (!r.ok) return false;
        String back = readNode(path);
        return value.equals(back);
    }

    /** Cek keberadaan read-only (hanya File.exists / canRead, tanpa membuka stream tulis). */
    public static String probeSysfsReadOnly() {
        for (String p : Spec.KNOWN_SYSFS_PATHS) {
            try {
                File f = new File(p);
                if (f.exists() && f.canRead()) {
                    return p;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Uji Dukungan HP Ini: untuk tiap jalur yang ada, baca nilai asli, tulis nilai
     * uji, verifikasi baca-balik, lalu SEGERA pulihkan nilai asli dan verifikasi.
     * Jalur pertama yang terbukti terkendali dicatat. Pemulihan gagal = pending.
     */
    public static List<String> testSupportSync(Context ctx) {
        List<String> lines = new ArrayList<String>();
        if (ctx == null) return lines;
        synchronized (LOCK) {
            SharedPreferences prefs = prefs(ctx);
            if (currentState(ctx) != Spec.STATE_IDLE) {
                lines.add("[INFO] Uji Dukungan: pulihkan pengisian yang sedang ditahan dulu.");
                lines.addAll(restoreSyncLocked(ctx, "sebelum uji dukungan"));
                if (currentState(ctx) != Spec.STATE_IDLE) return lines;
            }
            if (!ShizukuHelper.isGranted()) {
                lines.add("[GAGAL] Uji Dukungan Bypass Charging: Shizuku tidak aktif. "
                    + "Aktifkan Shizuku dulu, lalu coba lagi.");
                return lines;
            }
            SysStats.BatteryInfo bat = SysStats.readBattery(ctx);
            if (bat == null || !bat.charging) {
                lines.add("[GAGAL] Uji Dukungan Bypass Charging: charger belum tercolok. "
                    + "Colokkan charger, lalu coba lagi.");
                return lines;
            }
            int limit = Spec.clampLimitPct(
                prefs.getInt(Spec.PREF_LIMIT_PCT, Spec.DEFAULT_LIMIT_PCT));
            for (Spec.ControlPath cp : Spec.CONTROL_PATHS) {
                String orig = readNode(cp.path);
                if (orig == null) continue;
                if (!Spec.isRestorableOriginal(cp, orig)) {
                    lines.add("[INFO] Jalur " + cp.path + " nilai aslinya tidak dikenal ("
                        + orig + "), dilewati demi keamanan.");
                    continue;
                }
                String testValue = Spec.stopValueFor(cp, limit);
                if (testValue.equals(orig)) {
                    // Nilai uji harus berbeda dari asli agar baca-balik membuktikan kontrol.
                    testValue = cp.limitKind
                        ? String.valueOf(limit == 70 ? 80 : 70)
                        : cp.runValue;
                }
                if (!writeNodeVerified(cp.path, testValue, orig)) {
                    lines.add("[INFO] Jalur " + cp.path + " ditolak sistem, lanjut jalur berikutnya.");
                    continue;
                }
                // Terbukti terkendali: pulihkan SEKARANG dan verifikasi.
                if (!writeNodeVerified(cp.path, orig, orig)) {
                    prefs.edit()
                        .putInt(Spec.PREF_SUPPORT_STATE, Spec.SUPPORT_YES)
                        .putString(Spec.PREF_ACTIVE_PATH, cp.path)
                        .putString(Spec.PREF_ORIG_VALUE, orig)
                        .putInt(Spec.PREF_STATE, Spec.STATE_PENDING_RESTORE)
                        .putString(Spec.PREF_LAST_SUMMARY, "uji: pemulihan gagal di " + cp.path)
                        .apply();
                    lines.add("[GAGAL] Uji Dukungan: jalur " + cp.path
                        + " bisa ditulis tetapi pemulihan nilai asli gagal. "
                        + "Pengisian mungkin tertahan; LingXuan akan terus mencoba memulihkan. "
                        + "Bila baterai tidak ngecas, cabut-colok charger atau restart HP.");
                    return lines;
                }
                prefs.edit()
                    .putInt(Spec.PREF_SUPPORT_STATE, Spec.SUPPORT_YES)
                    .putString(Spec.PREF_ACTIVE_PATH, cp.path)
                    .putString(Spec.PREF_ORIG_VALUE, orig)
                    .putInt(Spec.PREF_STATE, Spec.STATE_IDLE)
                    .putString(Spec.PREF_LAST_SUMMARY, "didukung: " + cp.path)
                    .apply();
                lines.add("[OK] Uji Dukungan Bypass Charging: didukung (jalur: " + cp.path
                    + "). Nilai asli sudah dipulihkan dan terverifikasi.");
                return lines;
            }
            prefs.edit()
                .putInt(Spec.PREF_SUPPORT_STATE, Spec.SUPPORT_NO)
                .putString(Spec.PREF_ACTIVE_PATH, "")
                .putInt(Spec.PREF_STATE, Spec.STATE_IDLE)
                .putString(Spec.PREF_LAST_SUMMARY, "tidak didukung di HP ini")
                .apply();
            lines.add("[INFO] Uji Dukungan Bypass Charging: tidak didukung di HP ini. "
                + "Pengingat batas dan Pendingin Otomatis tetap berjalan.");
            return lines;
        }
    }

    /**
     * Evaluasi kontrol otomatis dari kondisi baterai sekarang. Dipanggil berkala
     * dari tick OverlayService/MainActivity di latar. Pemulihan tertunda selalu
     * dicoba lagi lebih dulu, apa pun keadaan toggle/Game Mode.
     */
    public static List<String> evaluateSync(Context ctx, SysStats.BatteryInfo bat,
                                            boolean gameModeActive) {
        List<String> lines = new ArrayList<String>();
        if (ctx == null || bat == null) return lines;
        synchronized (LOCK) {
            int state = currentState(ctx);
            if (state == Spec.STATE_PENDING_RESTORE) {
                long now = System.currentTimeMillis();
                if (now - lastPendingRetryMs < 30000L) return lines;
                lastPendingRetryMs = now;
                lines.addAll(restoreSyncLocked(ctx, "coba lagi pemulihan"));
                return lines;
            }
            SharedPreferences prefs = prefs(ctx);
            boolean auto = prefs.getBoolean(Spec.PREF_AUTO_ENABLED, false);
            boolean supported = supportState(ctx) == Spec.SUPPORT_YES;
            if (!auto && state == Spec.STATE_IDLE) return lines;
            int limit = Spec.clampLimitPct(
                prefs.getInt(Spec.PREF_LIMIT_PCT, Spec.DEFAULT_LIMIT_PCT));
            int desired = Spec.desiredState(auto, supported, gameModeActive,
                bat.charging, bat.levelPct, limit, bat.tempC, state);
            if (desired == state) return lines;
            if (desired == Spec.STATE_IDLE) {
                lines.addAll(restoreSyncLocked(ctx, "kondisi kembali normal"));
                return lines;
            }
            if (state != Spec.STATE_IDLE) {
                // Sudah berhenti secara fisik; cukup ganti label alasan.
                prefs.edit().putInt(Spec.PREF_STATE, desired).apply();
                return lines;
            }
            lines.addAll(stopChargingSyncLocked(ctx, desired, limit, bat.levelPct));
            return lines;
        }
    }

    /** Hentikan pengisian lewat jalur aktif dan verifikasi baca-balik. */
    private static List<String> stopChargingSyncLocked(Context ctx, int desiredState,
                                                       int limit, int levelPct) {
        List<String> lines = new ArrayList<String>();
        SharedPreferences prefs = prefs(ctx);
        String path = prefs.getString(Spec.PREF_ACTIVE_PATH, "");
        Spec.ControlPath cp = Spec.findPath(path);
        if (cp == null) {
            lines.add("[GAGAL] Kontrol pengisian: jalur aktif tidak dikenal, dilewati.");
            return lines;
        }
        if (!ShizukuHelper.isGranted()) {
            lines.add("[GAGAL] Kontrol pengisian: Shizuku tidak aktif, pengisian tidak dihentikan.");
            return lines;
        }
        String orig = prefs.getString(Spec.PREF_ORIG_VALUE, "");
        // Jalur batas-persen: jeda panas menulis level saat ini agar benar-benar berhenti.
        String stopValue = Spec.stopValueFor(cp, limit);
        if (cp.limitKind && desiredState == Spec.STATE_PAUSED_HEAT
                && levelPct >= 0 && levelPct <= 100) {
            stopValue = String.valueOf(levelPct);
        }
        // Segarkan nilai asli sebelum berhenti, agar pemulihan tepat.
        String now = readNode(cp.path);
        if (now != null && Spec.isRestorableOriginal(cp, now)
                && !now.equals(stopValue)) {
            orig = now;
        }
        if (writeNodeVerified(cp.path, stopValue, orig)) {
            prefs.edit()
                .putString(Spec.PREF_ORIG_VALUE, orig)
                .putInt(Spec.PREF_STATE, desiredState)
                .putString(Spec.PREF_LAST_SUMMARY,
                    desiredState == Spec.STATE_PAUSED_HEAT
                        ? "dijeda karena panas" : "dihentikan di batas " + limit + "%")
                .apply();
            lines.add(desiredState == Spec.STATE_PAUSED_HEAT
                ? "[OK] Kontrol pengisian: dijeda karena suhu mencapai 45°C."
                : "[OK] Kontrol pengisian: dihentikan di batas " + limit + "%.");
        } else {
            prefs.edit()
                .putString(Spec.PREF_LAST_SUMMARY, "gagal menghentikan pengisian")
                .apply();
            lines.add("[GAGAL] Kontrol pengisian: sistem menolak menghentikan pengisian "
                + "lewat " + cp.path + ". Pengingat tetap berjalan.");
        }
        return lines;
    }

    /**
     * Pulihkan pengisian ke nilai asli secara idempoten. Dipanggil saat Game Mode
     * mati, Stop Booster, aplikasi ditutup, charger dicabut, atau toggle dimatikan.
     * Gagal = status pending dipertahankan dan dicoba lagi, tidak dianggap pulih.
     */
    public static List<String> restoreSync(Context ctx, String reason) {
        List<String> lines = new ArrayList<String>();
        if (ctx == null) return lines;
        synchronized (LOCK) {
            lines.addAll(restoreSyncLocked(ctx, reason));
            return lines;
        }
    }

    private static List<String> restoreSyncLocked(Context ctx, String reason) {
        List<String> lines = new ArrayList<String>();
        SharedPreferences prefs = prefs(ctx);
        int state = prefs.getInt(Spec.PREF_STATE, Spec.STATE_IDLE);
        if (state == Spec.STATE_IDLE) return lines;
        String tag = (reason != null && !reason.isEmpty()) ? (" (" + reason + ")") : "";
        String path = prefs.getString(Spec.PREF_ACTIVE_PATH, "");
        Spec.ControlPath cp = Spec.findPath(path);
        if (cp == null) {
            prefs.edit()
                .putInt(Spec.PREF_STATE, Spec.STATE_PENDING_RESTORE)
                .putString(Spec.PREF_LAST_SUMMARY, "gagal pulih: jalur tidak dikenal")
                .apply();
            lines.add("[GAGAL] Pulihkan pengisian" + tag + ": jalur aktif tidak dikenal.");
            return lines;
        }
        if (!ShizukuHelper.isGranted()) {
            prefs.edit()
                .putInt(Spec.PREF_STATE, Spec.STATE_PENDING_RESTORE)
                .putString(Spec.PREF_LAST_SUMMARY, "gagal pulih (Shizuku mati)")
                .apply();
            lines.add("[GAGAL] Pulihkan pengisian" + tag + ": Shizuku tidak aktif, "
                + "akan dicoba lagi.");
            return lines;
        }
        String orig = prefs.getString(Spec.PREF_ORIG_VALUE, "");
        String runValue = Spec.runValueFor(cp, orig);
        if (runValue != null && writeNodeVerified(cp.path, runValue, orig)) {
            prefs.edit()
                .putInt(Spec.PREF_STATE, Spec.STATE_IDLE)
                .putString(Spec.PREF_LAST_SUMMARY, "dipulihkan" + tag)
                .apply();
            lines.add("[OK] Pulihkan pengisian" + tag + ": nilai asli " + runValue
                + " terverifikasi di " + cp.path + ".");
        } else {
            prefs.edit()
                .putInt(Spec.PREF_STATE, Spec.STATE_PENDING_RESTORE)
                .putString(Spec.PREF_LAST_SUMMARY, "gagal pulih di " + cp.path)
                .apply();
            lines.add("[GAGAL] Pulihkan pengisian" + tag + ": sistem menolak menulis "
                + runValue + " ke " + cp.path + ", akan dicoba lagi. "
                + "Bila baterai tidak ngecas, cabut-colok charger atau restart HP.");
        }
        return lines;
    }

    public static void postLimitNotification(Context ctx, int limitPct, float tempC) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                CH_ID, "Pengingat Pengisian Baterai", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(ctx, 2, open, piFlags);

        String body = Spec.formatLimitAlert(limitPct);
        if (tempC >= 0f) {
            body += String.format(Locale.US, " (suhu %.1f°C)", tempC);
        }

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, CH_ID)
            : new Notification.Builder(ctx);
        Notification notif = nb
            .setContentTitle("Pengingat Baterai LingXuan")
            .setContentText(body)
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        try {
            nm.notify(NOTIF_ID, notif);
        } catch (Exception ignored) {}
    }
}
