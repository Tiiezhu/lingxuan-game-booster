package com.tiiezhu.gamebooster;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/**
 * Batch Otomatisasi (v2.4..v2.16):
 * Logika murni Java + konstanta preferensi agar dapat diverifikasi langsung di SelfCheck.
 */
public final class Automation {

    private static final String CH_AUTO_BAT = "lingxuan_auto_battery";
    private static final int NOTIF_AUTO_BAT_ID = 103;
    private static final String CH_FULL_CHARGE = "lingxuan_full_charge";
    private static final int NOTIF_FULL_CHARGE_ID = 104;
    private static final String CH_UPDATE = "lingxuan_update";
    private static final int NOTIF_UPDATE_ID = 105;
    private static final String CH_COOLER = "lingxuan_auto_cooler";
    private static final int NOTIF_COOLER_ID = 106;

    private Automation() {}

    // ==================== 1. HEMAT BATERAI OTOMATIS (No. 13) ====================

    public static final class BatteryAuto {
        public static final String TITLE = "Hemat Baterai Otomatis";
        public static final String PREF_ENABLED = "auto_bat_saver_enabled";
        public static final String PREF_TRIGGERED = "auto_bat_saver_triggered";
        public static final String PREF_PREV_PROFILE = "auto_bat_saver_prev_profile";

        public static final int LOW_THRESHOLD_PCT = 20;
        public static final int RECOVER_THRESHOLD_PCT = 25;

        public static final int ACTION_NONE = 0;
        public static final int ACTION_SWITCH_HEMAT = 1;
        public static final int ACTION_RESTORE_PREV = 2;

        public static final String BANNER_TEXT = "Baterai di bawah 20% — profil Hemat aktif";

        /**
         * Evaluasi transisi profil otomatis:
         * - Saat aktif + Game Mode aktif + baterai < 20% -> pindah ke profil Hemat.
         * - Saat sudah terpindah + sedang di-charge + baterai > 25% -> kembalikan ke profil sebelumnya.
         */
        public static int evaluate(boolean enabled, boolean gameModeActive,
                                   boolean currentlyTriggered, int levelPct, boolean charging) {
            if (levelPct < 0) return ACTION_NONE;
            if (!enabled) return ACTION_NONE;
            if (!currentlyTriggered) {
                if (gameModeActive && levelPct < LOW_THRESHOLD_PCT) {
                    return ACTION_SWITCH_HEMAT;
                }
                return ACTION_NONE;
            }
            if (charging && levelPct > RECOVER_THRESHOLD_PCT) {
                return ACTION_RESTORE_PREV;
            }
            return ACTION_NONE;
        }

        public static String formatStatusLine(boolean enabled, boolean triggered,
                                              String prevProfileId, int levelPct, boolean charging) {
            String bat = levelPct >= 0 ? (levelPct + "%") : "-";
            String chg = charging ? "mengisi" : "baterai";
            if (!enabled) return "Nonaktif | Baterai " + bat + " (" + chg + ")";
            if (triggered) {
                Games.Profile prev = Games.profileById(prevProfileId);
                return "Aktif (Hemat sementara, sebelumnya " + prev.label + ") | Baterai " + bat + " (" + chg + ")";
            }
            return "Siaga (aktif < " + LOW_THRESHOLD_PCT + "%, pulih > " + RECOVER_THRESHOLD_PCT
                + "% saat charge) | Baterai " + bat;
        }
    }

    public static void postBatteryAutoNotification(Context ctx, int levelPct) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                CH_AUTO_BAT, "Hemat Baterai Otomatis LingXuan", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(ctx, 3, open, piFlags);

        String body = BatteryAuto.BANNER_TEXT + (levelPct >= 0 ? (" (" + levelPct + "%)") : "");
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, CH_AUTO_BAT)
            : new Notification.Builder(ctx);
        Notification notif = nb
            .setContentTitle("LingXuan Hemat Baterai Otomatis")
            .setContentText(body)
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        try {
            nm.notify(NOTIF_AUTO_BAT_ID, notif);
        } catch (Exception ignored) {}
    }

    // ==================== 2. JADWAL GAME MODE (No. 20) ====================

    public static final class Schedule {
        public static final String TITLE = "Jadwal Game Mode";
        public static final String PREF_ENABLED = "gm_sched_enabled";
        public static final String PREF_START_MIN = "gm_sched_start_min";
        public static final String PREF_END_MIN = "gm_sched_end_min";
        public static final String PREF_DAYS_MASK = "gm_sched_days_mask";
        public static final String PREF_TRIGGERED = "gm_sched_triggered";

        public static final int DEFAULT_START_MIN = 19 * 60; // 19:00
        public static final int DEFAULT_END_MIN = 23 * 60;   // 23:00
        public static final int DEFAULT_DAYS_MASK = 0x7F;    // semua hari (Min-Sab)

        public static final int ACTION_NONE = 0;
        public static final int ACTION_AUTO_ENABLE = 1;
        public static final int ACTION_AUTO_DISABLE = 2;

        /** Urutan cocok dengan Calendar.DAY_OF_WEEK - 1 (0=Minggu .. 6=Sabtu). */
        public static final String[] DAY_LABELS = { "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab" };

        public static final String HONEST_BG_NOTE =
            "Butuh LingXuan tetap berjalan di layar atau latar (overlay aktif). "
            + "Tidak dijamin berjalan bila aplikasi dimatikan sistem.";

        public static int clampMinuteOfDay(int min) {
            if (min < 0) return 0;
            if (min >= 1440) return 1439;
            return min;
        }

        public static String formatTime(int minuteOfDay) {
            int m = clampMinuteOfDay(minuteOfDay);
            return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
        }

        public static boolean isDayEnabled(int daysMask, int day0Sun) {
            if (day0Sun < 0 || day0Sun > 6) return false;
            return (daysMask & (1 << day0Sun)) != 0;
        }

        public static int toggleDay(int daysMask, int day0Sun) {
            if (day0Sun < 0 || day0Sun > 6) return daysMask;
            return daysMask ^ (1 << day0Sun);
        }

        public static String formatDays(int daysMask) {
            if ((daysMask & 0x7F) == 0x7F) return "Setiap hari";
            if ((daysMask & 0x7F) == 0) return "Tidak ada hari dipilih";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 7; i++) {
                if (isDayEnabled(daysMask, i)) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(DAY_LABELS[i]);
                }
            }
            return sb.toString();
        }

        /**
         * Cek apakah waktu saat ini berada di dalam jadwal (mendukung lintas tengah malam, misal 22:00-02:00).
         */
        public static boolean isWithinSchedule(boolean enabled, int startMin, int endMin,
                                               int daysMask, int day0Sun, int nowMin) {
            if (!enabled || (daysMask & 0x7F) == 0) return false;
            if (day0Sun < 0 || day0Sun > 6) return false;
            int s = clampMinuteOfDay(startMin);
            int e = clampMinuteOfDay(endMin);
            int n = clampMinuteOfDay(nowMin);
            if (s == e) return false;
            if (s < e) {
                return isDayEnabled(daysMask, day0Sun) && n >= s && n < e;
            }
            // Lintas tengah malam: bagian malam pakai hari ini, bagian dini hari pakai hari kemarin
            if (n >= s && isDayEnabled(daysMask, day0Sun)) return true;
            int yesterday = (day0Sun + 6) % 7;
            return n < e && isDayEnabled(daysMask, yesterday);
        }

        public static int evaluate(boolean enabled, boolean inWindow,
                                   boolean wasTriggeredBySchedule, boolean gmCurrentlyActive) {
            if (enabled && inWindow && !wasTriggeredBySchedule) {
                return gmCurrentlyActive ? ACTION_NONE : ACTION_AUTO_ENABLE;
            }
            if (wasTriggeredBySchedule && (!enabled || !inWindow)) {
                return ACTION_AUTO_DISABLE;
            }
            return ACTION_NONE;
        }
    }

    // ==================== 3. PENGHEMAT DATA SAAT MAIN (No. 38) ====================

    public static final class DataSaver {
        public static final String TITLE = "Penghemat Data Saat Main";
        public static final String PREF_ENABLED = "gm_data_saver_enabled";
        public static final String PREF_APPLIED = "gm_data_saver_applied";

        public static String formatStatus(boolean enabled, boolean syncOff, boolean vendingOpBlocked, boolean hasShizuku) {
            if (!enabled) {
                return "Nonaktif — sinkronisasi dan data latar normal";
            }
            String syncPart = syncOff ? "Auto-sync OFF" : "Auto-sync belum berubah";
            String opPart = vendingOpBlocked
                ? "appops Play Store dibatasi"
                : (hasShizuku ? "appops normal" : "appops butuh Shizuku");
            return "Aktif (" + syncPart + " · " + opPart + ") — pulih otomatis saat Stop Booster";
        }
    }

    // ==================== 3b. IKUTI PENGHEMAT DATA SISTEM (No. 106) ====================
    // Saat Penghemat Data sistem Android menyala, LingXuan ikut mengaktifkan perilaku
    // Penghemat Data No. 38; saat sistem mematikannya, blokir sistem dikembalikan.
    // Hanya berlaku saat Game Mode aktif; di luar Game Mode hanya dicatat statusnya.
    // Pilihan manual pengguna TIDAK PERNAH ditimpa tanpa jejak (pelajaran v2.4):
    // bila pengguna mengubah Penghemat Data manual saat blokir sistem aktif, pilihan
    // manual dihormati dan pengikut berhenti sampai ada perubahan sistem berikutnya.

    public static final class SystemDataSaver {
        public static final String TITLE = "Ikuti Penghemat Data Sistem";
        public static final String PREF_ENABLED = "auto_sys_datasaver_enabled";
        public static final String PREF_APPLIED = "auto_sys_datasaver_applied";
        public static final String PREF_MANUAL_HOLD = "auto_sys_datasaver_manual_hold";
        public static final String PREF_LAST_SYS_ON = "auto_sys_datasaver_last_sys_on";
        public static final String HONEST_NOTE =
            "Saat Penghemat Data sistem Android menyala, LingXuan ikut memblokir auto-sync dan data latar Play Store "
            + "selama Game Mode aktif; saat sistem mematikannya, blokir dikembalikan. "
            + "Bila kamu mengubah Penghemat Data manual saat blokir sistem aktif, pilihanmu dihormati dan pengikut berhenti "
            + "sampai ada perubahan sistem berikutnya.";

        public static final int ACTION_NONE = 0;
        public static final int ACTION_APPLY = 1;
        public static final int ACTION_RESTORE = 2;
        public static final int ACTION_RELEASE = 3;

        private static final Object LOCK = new Object();

        /**
         * Mesin status murni. RELEASE = bersihkan flag pengikut tanpa menyentuh blokir
         * (blokir kini milik alur manual, atau Game Mode sudah berakhir dan pemulihan
         * menjadi tanggung jawab jalur Stop Booster).
         */
        public static int evaluate(boolean followerEnabled, boolean restrictOn,
                                   boolean gameModeActive, boolean userDataSaverOn,
                                   boolean applied, boolean manualHold) {
            if (!followerEnabled || manualHold) return ACTION_NONE;
            if (applied && !gameModeActive) return ACTION_RELEASE;
            if (applied && !restrictOn) {
                return (userDataSaverOn && gameModeActive) ? ACTION_RELEASE : ACTION_RESTORE;
            }
            if (!applied && restrictOn && gameModeActive) return ACTION_APPLY;
            return ACTION_NONE;
        }

        /** Status Penghemat Data sistem saat ini; false bila tidak terbaca (tanpa izin baru). */
        public static boolean isRestrictOn(Context ctx) {
            if (ctx == null) return false;
            try {
                android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm == null) return false;
                return cm.getRestrictBackgroundStatus()
                    == android.net.ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED;
            } catch (Exception e) {
                return false;
            }
        }

        public static String formatStatus(boolean enabled, boolean restrictOn,
                                          boolean applied, boolean manualHold) {
            String base = enabled ? "Aktif" : "Nonaktif";
            if (!enabled) return base + " — Penghemat Data manual tetap berlaku";
            String sys = restrictOn ? "Penghemat Data sistem: menyala" : "Penghemat Data sistem: mati";
            if (applied) return base + " (" + sys + " · blokir sistem aktif)";
            if (manualHold) return base + " (" + sys + " · pilihan manual dihormati, menunggu perubahan sistem)";
            return base + " (" + sys + ")";
        }

        /**
         * Evaluasi + terapkan/pulihkan blokir sistem di thread pemanggil (panggil dari
         * thread latar). Kembalikan baris log, atau null bila tidak ada perubahan.
         * Perubahan status sistem membersihkan manual-hold sebelum dievaluasi.
         */
        public static String evaluateAndApplySync(Context ctx) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean enabled = prefs.getBoolean(PREF_ENABLED, true);
                if (!enabled) return null;
                boolean restrictOn = isRestrictOn(ctx);
                boolean lastSysOn = prefs.getBoolean(PREF_LAST_SYS_ON, false);
                boolean manualHold = prefs.getBoolean(PREF_MANUAL_HOLD, false);
                if (restrictOn != lastSysOn) {
                    manualHold = false;
                    prefs.edit()
                        .putBoolean(PREF_LAST_SYS_ON, restrictOn)
                        .putBoolean(PREF_MANUAL_HOLD, false)
                        .apply();
                }
                boolean gmActive = prefs.getBoolean("gm_active", false);
                boolean userOn = prefs.getBoolean(DataSaver.PREF_ENABLED, true);
                boolean applied = prefs.getBoolean(PREF_APPLIED, false);
                int action = evaluate(enabled, restrictOn, gmActive, userOn, applied, manualHold);
                if (action == ACTION_NONE) return null;
                List<String> lines = new ArrayList<String>();
                if (action == ACTION_APPLY) {
                    OverlayService.setBackgroundDataBlockedSync(ctx, true, lines);
                    prefs.edit().putBoolean(PREF_APPLIED, true).apply();
                    StringBuilder sb = new StringBuilder("[OK] Ikuti Penghemat Data Sistem: Penghemat Data sistem menyala, blokir data diterapkan.");
                    for (String l : lines) {
                        if (l != null && l.startsWith("[GAGAL]")) sb.append(" ").append(l);
                    }
                    return sb.toString();
                }
                if (action == ACTION_RESTORE) {
                    OverlayService.setBackgroundDataBlockedSync(ctx, false, lines);
                    prefs.edit().putBoolean(PREF_APPLIED, false).apply();
                    return "[OK] Ikuti Penghemat Data Sistem: Penghemat Data sistem mati, blokir data dikembalikan.";
                }
                prefs.edit().putBoolean(PREF_APPLIED, false).apply();
                if (userOn && gmActive) {
                    return "[INFO] Ikuti Penghemat Data Sistem: blokir tetap aktif karena Penghemat Data manual menyala.";
                }
                return "[INFO] Ikuti Penghemat Data Sistem: status pengikut direset (Game Mode tidak aktif).";
            }
        }

        /** Dipanggil saat pengguna mengubah Penghemat Data manual; kembalikan baris log atau null. */
        public static String onManualToggleSync(Context ctx, boolean nowEnabled) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean applied = prefs.getBoolean(PREF_APPLIED, false);
                if (!applied) return null;
                List<String> lines = new ArrayList<String>();
                prefs.edit()
                    .putBoolean(PREF_MANUAL_HOLD, true)
                    .putBoolean(PREF_APPLIED, false)
                    .apply();
                if (!nowEnabled) {
                    OverlayService.setBackgroundDataBlockedSync(ctx, false, lines);
                    return "[OK] Penghemat Data dimatikan manual: blokir sistem ikut dibuka, pengikut berhenti sampai ada perubahan sistem.";
                }
                return "[INFO] Penghemat Data dinyalakan manual: blokir tetap aktif sebagai pilihan manual, pengikut berhenti sampai ada perubahan sistem.";
            }
        }
    }

    // ==================== 4. PERINGATAN FPS TURUN (No. 33) ====================

    public static final class FpsDropMonitor {
        public static final String TITLE = "Peringatan FPS Turun";
        public static final String PREF_ENABLED = "fps_drop_alert_enabled";
        public static final String PREF_THRESHOLD = "fps_drop_threshold";

        public static final int[] THRESHOLD_OPTIONS = { 30, 45, 60 };
        public static final int DEFAULT_THRESHOLD = 45;
        public static final int WINDOW_SECONDS = 5;
        public static final long COOLDOWN_MS = 30_000L;

        private final int[] window = new int[WINDOW_SECONDS];
        private int count = 0;
        private int writeIdx = 0;
        private long lastAlertMs = -1L;

        public static int clampThreshold(int fps) {
            for (int opt : THRESHOLD_OPTIONS) {
                if (opt == fps) return opt;
            }
            return DEFAULT_THRESHOLD;
        }

        public static String formatAlert(int threshold, double avgFps) {
            int thr = clampThreshold(threshold);
            return "FPS turun di bawah " + thr + " (rata-rata 5 dtk: " + Math.round(avgFps) + " FPS)";
        }

        public static String formatShortHudAlert(int threshold) {
            return "FPS turun di bawah " + clampThreshold(threshold);
        }

        public synchronized void reset() {
            count = 0;
            writeIdx = 0;
            lastAlertMs = -1L;
        }

        /**
         * Catat 1 sampel FPS per detik. Mengembalikan teks peringatan bila rata-rata 5 detik
         * terakhir jatuh di bawah ambang dan jeda >= 30 detik; selain itu null.
         */
        public synchronized String onSample(int fps, boolean enabled, int threshold, long nowMs) {
            if (fps < 0) return null;
            window[writeIdx] = fps;
            writeIdx = (writeIdx + 1) % WINDOW_SECONDS;
            if (count < WINDOW_SECONDS) count++;
            if (!enabled || count < WINDOW_SECONDS) return null;

            double sum = 0.0;
            for (int i = 0; i < WINDOW_SECONDS; i++) sum += window[i];
            double avg = sum / WINDOW_SECONDS;
            int thr = clampThreshold(threshold);
            if (avg < thr) {
                if (lastAlertMs < 0L || (nowMs - lastAlertMs) >= COOLDOWN_MS) {
                    lastAlertMs = nowMs;
                    return formatAlert(thr, avg);
                }
            }
            return null;
        }
    }

    // ==================== 5 & 6. APP SELALU DITUTUP & DILINDUNGI (No. 16 & 31) ====================

    public static final class AppPolicy {
        public static final String TITLE = "Daftar App Tutup & Lindungi";
        /** Reuse key force_stop_pkgs agar kompatibel penuh dengan data v2.3. */
        public static final String PREF_ALWAYS_CLOSE = "force_stop_pkgs";
        public static final String PREF_PROTECTED = "protected_pkgs";

        public static Set<String> findConflicts(Set<String> alwaysClosePkgs, Set<String> protectedPkgs) {
            Set<String> conflicts = new HashSet<String>();
            if (alwaysClosePkgs == null || protectedPkgs == null) return conflicts;
            for (String p : alwaysClosePkgs) {
                if (p != null && protectedPkgs.contains(p)) {
                    conflicts.add(p);
                }
            }
            return conflicts;
        }

        /** Jika satu app ada di kedua daftar, Lindungi selalu menang. */
        public static Set<String> resolveEffectiveAlwaysClose(Set<String> alwaysClosePkgs, Set<String> protectedPkgs) {
            Set<String> out = new HashSet<String>();
            if (alwaysClosePkgs == null) return out;
            for (String p : alwaysClosePkgs) {
                if (p == null) continue;
                if (protectedPkgs != null && protectedPkgs.contains(p)) continue;
                out.add(p);
            }
            return out;
        }

        public static boolean isProtected(String pkg, Set<String> protectedPkgs) {
            return pkg != null && protectedPkgs != null && protectedPkgs.contains(pkg);
        }

        public static boolean canStopApp(String pkg, String selfPkg, String targetGamePkg, Set<String> protectedPkgs) {
            if (!SysStats.isSafePackageName(pkg)) return false;
            if (pkg.equals(selfPkg)) return false;
            if (pkg.equals(ShizukuHelper.MANAGER_PKG)) return false;
            if (targetGamePkg != null && pkg.equals(targetGamePkg)) return false;
            if (isProtected(pkg, protectedPkgs)) return false;
            return true;
        }

        public static String formatConflictNotice(Set<String> conflicts) {
            if (conflicts == null || conflicts.isEmpty()) return "";
            return "Bentrok (" + conflicts.size()
                + " app ada di daftar Tutup dan Lindungi): Lindungi menang — app tersebut tidak akan dihentikan.";
        }

        public static String formatBoostCardSummary(int effectiveAlwaysCloseCount, int protectedCount, int conflictCount) {
            String base = "App selalu ditutup: " + effectiveAlwaysCloseCount + " | Dilindungi: " + protectedCount;
            if (conflictCount > 0) {
                return base + " (" + conflictCount + " bentrok, Lindungi menang)";
            }
            return base;
        }

        public static Set<String> loadAlwaysClose(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_ALWAYS_CLOSE, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }

        public static Set<String> loadProtected(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_PROTECTED, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }
    }

    // ==================== 7. AUTO-BOOST GAME DARI LUAR (No. 43) ====================

    public static final class AutoBoost {
        public static final String TITLE = "Auto-Boost Saat Game Dibuka";
        public static final String PREF_ENABLED = "auto_boost_ext_enabled";
        public static final long COOLDOWN_MS = 30_000L;
        public static final String HONEST_NOTE =
            "Mendeteksi game yang dibuka dari luar lewat UsageStats Android. "
            + "Deteksi bisa terlambat beberapa detik, butuh izin Akses Penggunaan, "
            + "dan berjalan saat overlay atau asisten LingXuan aktif.";

        // Hanya picu saat foreground berubah ke game terdaftar, Game Mode belum aktif, dan cooldown >= 30 dtk.
        public static boolean shouldTrigger(boolean enabled, boolean permGranted, boolean gameModeActive,
                                            String currentFgPkg, String prevFgPkg,
                                            boolean isTrackedGame, long lastTriggerMs, long nowMs) {
            if (!enabled || !permGranted || gameModeActive || !isTrackedGame) return false;
            if (currentFgPkg == null || currentFgPkg.isEmpty()) return false;
            if (currentFgPkg.equals(prevFgPkg)) return false;
            if (lastTriggerMs > 0L && (nowMs - lastTriggerMs) < COOLDOWN_MS) return false;
            return true;
        }

        public static String formatStatus(boolean enabled, boolean permGranted, boolean overlayAlive) {
            if (!permGranted) return "Izin Akses Penggunaan belum diberikan";
            if (!enabled) return "Nonaktif (izin Akses Penggunaan siap)";
            if (!overlayAlive) return "Aktif (menunggu overlay atau asisten berjalan)";
            return "Aktif memantau game foreground (jeda min 30 dtk)";
        }
    }

    // ==================== 8. MODE PERFORMA SAAT CHARGING (No. 50) ====================

    public static final class ChargingPerf {
        public static final String TITLE = "Mode Performa Saat Charging";
        public static final String PREF_ENABLED = "auto_charge_perf_enabled";
        public static final String PREF_TRIGGERED = "auto_charge_perf_triggered";
        public static final String PREF_PREV_PROFILE = "auto_charge_perf_prev_profile";
        public static final String HONEST_NOTE =
            "Saat charger tersambung dan Game Mode aktif, profil pindah otomatis ke Kompetisi "
            + "lalu pulih saat charger dicabut. Hemat sistem dan baterai di bawah 20% tetap menang.";

        public static String formatStatus(boolean enabled, boolean active, boolean charging,
                                          boolean gameModeActive, String baseProfileLabel) {
            if (!enabled) return "Nonaktif";
            if (active) {
                return "Aktif: profil Kompetisi saat charging (sebelumnya " + baseProfileLabel + ")";
            }
            if (!charging) return "Siaga (menunggu charger tersambung saat Game Mode aktif)";
            if (!gameModeActive) return "Siaga (charger tersambung, Game Mode belum aktif)";
            return "Siaga (ditahan prioritas Hemat)";
        }
    }

    // ==================== 9. IKUTI MODE HEMAT SISTEM (No. 88) ====================

    public static final class SystemPowerSave {
        public static final String TITLE = "Ikuti Mode Hemat Sistem";
        public static final String PREF_ENABLED = "auto_sys_powersave_enabled";
        public static final String PREF_TRIGGERED = "auto_sys_powersave_triggered";
        public static final String PREF_PREV_PROFILE = "auto_sys_powersave_prev_profile";
        public static final String HONEST_NOTE =
            "Saat Penghemat Baterai sistem Android menyala, profil LingXuan pindah ke Hemat "
            + "dan pulih saat dimatikan. Prioritas tertinggi: menang atas Mode Performa saat charging.";

        public static String formatStatus(boolean enabled, boolean sysPowerSaveOn, boolean active,
                                          String baseProfileLabel) {
            String sysState = sysPowerSaveOn ? "menyala" : "mati";
            if (!enabled) return "Nonaktif (hemat sistem Android: " + sysState + ")";
            if (active) {
                return "Aktif: profil Hemat mengikuti sistem (sebelumnya " + baseProfileLabel + ")";
            }
            return "Siaga (hemat sistem Android: " + sysState + ")";
        }
    }

    // ==================== PRIORITAS PROFIL OTOMATIS (No. 88 > No. 13 > No. 50) ====================

    public static final class ProfilePriority {
        public static final String PREF_BASE_PROFILE = "auto_prof_base_profile";
        public static final String PREF_ACTIVE_REASON = "auto_prof_active_reason";

        public static final int REASON_NONE = 0;
        public static final int REASON_SYS_POWER_SAVE = 1;
        public static final int REASON_LOW_BATTERY = 2;
        public static final int REASON_CHARGING_PERF = 3;

        // Prioritas: Hemat sistem (No. 88) > Hemat Baterai Otomatis <20% (No. 13) > Performa charging (No. 50).
        public static int resolveReason(boolean sysPowerSaveEnabled, boolean sysPowerSaveOn,
                                        boolean autoBatEnabled, boolean autoBatTriggered,
                                        boolean chargingPerfEnabled, boolean gameModeActive,
                                        boolean charging, int batteryPct) {
            if (sysPowerSaveEnabled && sysPowerSaveOn) {
                return REASON_SYS_POWER_SAVE;
            }
            boolean lowBatActive = autoBatEnabled && (
                (autoBatTriggered && !(charging && batteryPct > BatteryAuto.RECOVER_THRESHOLD_PCT))
                || (gameModeActive && batteryPct >= 0 && batteryPct < BatteryAuto.LOW_THRESHOLD_PCT)
            );
            if (lowBatActive) {
                return REASON_LOW_BATTERY;
            }
            if (chargingPerfEnabled && gameModeActive && charging) {
                return REASON_CHARGING_PERF;
            }
            return REASON_NONE;
        }

        public static String targetProfileId(int reason) {
            if (reason == REASON_SYS_POWER_SAVE || reason == REASON_LOW_BATTERY) return "hemat";
            if (reason == REASON_CHARGING_PERF) return "kompetisi";
            return null;
        }
    }

    // 10. Jadwal bersihkan sampah otomatis (No. 63)

    public static final class AutoJunkSchedule {
        public static final String TITLE = "Jadwal Bersihkan Sampah Otomatis";
        public static final String PREF_ENABLED = "auto_junk_sched_enabled";
        public static final String PREF_TIME_MIN = "auto_junk_sched_time_min";
        public static final String PREF_DAYS_MASK = "auto_junk_sched_days_mask";
        public static final String PREF_LAST_RUN_DATE = "auto_junk_sched_last_date";
        public static final String PREF_LAST_RESULT = "auto_junk_sched_last_result";

        public static final int DEFAULT_TIME_MIN = 4 * 60; // 04:00
        public static final int DEFAULT_DAYS_MASK = 1;     // Minggu (bit 0)
        public static final int WINDOW_MINUTES = 15;

        public static final String HONEST_NOTE =
            "Menjalankan pm trim-caches via Shizuku sesuai jadwal dan mencatat MB yang dibebaskan di Log. "
            + "Jadwal hanya berjalan bila aplikasi tetap berjalan atau overlay aktif, tidak berjalan bila dimatikan sistem.";

        public static String formatDateKey(int year, int month1Based, int dayOfMonth) {
            return String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth);
        }

        // Jalankan sekali per tanggal saat hari cocok dan waktu berada di jendela 15 menit sejak jam jadwal.
        public static boolean shouldRun(boolean enabled, int daysMask, int schedMin,
                                        int day0Sun, int nowMin, String lastRunDate, String todayDate) {
            if (!enabled || (daysMask & 0x7F) == 0) return false;
            if (todayDate == null || todayDate.isEmpty()) return false;
            if (todayDate.equals(lastRunDate)) return false;
            if (!Schedule.isDayEnabled(daysMask, day0Sun)) return false;
            int s = Schedule.clampMinuteOfDay(schedMin);
            int n = Schedule.clampMinuteOfDay(nowMin);
            int end = Math.min(1439, s + WINDOW_MINUTES - 1);
            return n >= s && n <= end;
        }

        public static String formatStatus(boolean enabled, int schedMin, int daysMask,
                                          String lastRunDate, String lastResult) {
            String base = (enabled ? "Aktif" : "Nonaktif") + " · "
                + Schedule.formatTime(schedMin) + " · " + Schedule.formatDays(daysMask);
            if (lastRunDate != null && !lastRunDate.isEmpty()) {
                String res = (lastResult != null && !lastResult.isEmpty()) ? (" (" + lastResult + ")") : "";
                return base + "\nTerakhir jalan: " + lastRunDate + res;
            }
            return base + "\nTerakhir jalan: belum pernah";
        }
    }

    // 11. Boost Sistem via Shizuku (v2.12.0, uid 2000 non-root, simpan & pulihkan nilai asli)

    public static final class SystemBoost {
        public static final String TITLE = "Boost Sistem (Shizuku)";
        public static final String PREF_ENABLED = "sys_boost_enabled";
        public static final String PREF_ACTIVE = "sys_boost_active";
        public static final String PREF_ORIG_WIN_ANIM = "sys_boost_orig_win_anim";
        public static final String PREF_ORIG_TRANS_ANIM = "sys_boost_orig_trans_anim";
        public static final String PREF_ORIG_DUR_ANIM = "sys_boost_orig_dur_anim";
        public static final String PREF_ORIG_FREEZER = "sys_boost_orig_freezer";
        public static final String PREF_ORIG_AM_CONST = "sys_boost_orig_am_const";
        public static final String PREF_LAST_SUMMARY = "sys_boost_last_summary";

        public static final String SENTINEL_DELETE = "__DELETE__";
        public static final int TARGET_MAX_CACHED_PROCS = 16;

        public static final String[] ANIM_KEYS = {
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale"
        };
        public static final String[] ANIM_ORIG_PREFS = {
            PREF_ORIG_WIN_ANIM,
            PREF_ORIG_TRANS_ANIM,
            PREF_ORIG_DUR_ANIM
        };
        public static final String KEY_CACHED_FREEZER = "cached_apps_freezer";
        public static final String KEY_AM_CONSTANTS = "activity_manager_constants";

        public static final String HONEST_NOTE =
            "Menjalankan perintah sistem non-root via Shizuku (uid 2000) saat Boost: skala animator ke 0, "
            + "am kill-all, cached_apps_freezer enabled, dan turunkan max_cached_processes (bila tervalidasi aman). "
            + "Nilai asli disimpan dan dipulihkan saat Stop Booster, game keluar, atau aplikasi ditutup. "
            + "Tidak memakai perintah root (tanpa ubah cache kernel, properti persist, thermal, atau governor).";

        private static final Object LOCK = new Object();

        public static String normalizeSettingValue(String raw) {
            if (raw == null) return SENTINEL_DELETE;
            String t = raw.trim();
            if (t.isEmpty() || "null".equalsIgnoreCase(t)) return SENTINEL_DELETE;
            return t;
        }

        public static boolean isSafeSettingValue(String val) {
            if (val == null || val.isEmpty() || val.length() > 512) return false;
            for (int i = 0; i < val.length(); i++) {
                char c = val.charAt(i);
                boolean ok = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_' || c == '.' || c == ',' || c == '=' || c == ':' || c == '-';
                if (!ok) return false;
            }
            return true;
        }

        /**
         * Validasi dan perbarui kunci max_cached_processes di activity_manager_constants.
         * Mengembalikan null bila nilai lama tidak dapat divalidasi aman (lewati jujur).
         */
        public static String buildUpdatedAmConstants(String currentRaw, int targetMaxCached) {
            if (targetMaxCached < 8 || targetMaxCached > 64) return null;
            String norm = normalizeSettingValue(currentRaw);
            if (SENTINEL_DELETE.equals(norm)) {
                return "max_cached_processes=" + targetMaxCached;
            }
            if (!isSafeSettingValue(norm)) return null;
            String[] parts = norm.split(",");
            StringBuilder out = new StringBuilder();
            boolean replaced = false;
            for (String p : parts) {
                String tok = p.trim();
                if (tok.isEmpty()) continue;
                int eq = tok.indexOf('=');
                if (eq <= 0 || eq >= tok.length() - 1) return null;
                String k = tok.substring(0, eq);
                if (out.length() > 0) out.append(',');
                if ("max_cached_processes".equals(k)) {
                    out.append("max_cached_processes=").append(targetMaxCached);
                    replaced = true;
                } else {
                    out.append(tok);
                }
            }
            if (!replaced) {
                if (out.length() > 0) out.append(',');
                out.append("max_cached_processes=").append(targetMaxCached);
            }
            String result = out.toString();
            return isSafeSettingValue(result) ? result : null;
        }

        public static String buildRestoreCmd(String key, String savedOrig) {
            if (key == null || key.isEmpty() || savedOrig == null || savedOrig.isEmpty()) return null;
            if (!isSafeSettingValue(key)) return null;
            if (SENTINEL_DELETE.equals(savedOrig)) {
                return "settings delete global " + key;
            }
            if (!isSafeSettingValue(savedOrig)) return null;
            return "settings put global " + key + " " + savedOrig;
        }

        public static String formatStatus(boolean enabled, boolean shizukuGranted,
                                          boolean active, String lastSummary) {
            if (!enabled) return "Nonaktif (dilewati saat Boost)";
            if (!shizukuGranted) return "Aktif di Settings, menunggu Shizuku (dilewati bila Shizuku tidak aktif)";
            String state = active ? "Aktif diterapkan (menunggu pemulihan saat Stop Booster / keluar)" : "Siap (Shizuku uid 2000)";
            if (lastSummary != null && !lastSummary.isEmpty()) {
                return state + "\nTerakhir: " + lastSummary;
            }
            return state;
        }

        public static boolean isActive(Context ctx) {
            if (ctx == null) return false;
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            if (prefs.getBoolean(PREF_ACTIVE, false)) return true;
            for (String k : ANIM_ORIG_PREFS) {
                if (prefs.contains(k)) return true;
            }
            return prefs.contains(PREF_ORIG_FREEZER) || prefs.contains(PREF_ORIG_AM_CONST);
        }

        /** Jalankan tahap Boost Sistem via Shizuku; tiap perintah dicatat [OK]/[GAGAL] dan tidak pernah memblokir game. */
        public static List<String> applySync(Context ctx) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                if (!prefs.getBoolean(PREF_ENABLED, true)) {
                    lines.add("[INFO] Boost Sistem (Shizuku): nonaktif di Settings, dilewati.");
                    return lines;
                }
                if (!ShizukuHelper.isGranted()) {
                    lines.add("[INFO] Boost Sistem (Shizuku): dilewati (Shizuku tidak aktif).");
                    prefs.edit().putString(PREF_LAST_SUMMARY, "dilewati (Shizuku tidak aktif)").apply();
                    return lines;
                }

                int okCount = 0;
                int failCount = 0;
                boolean anyPersistentChanged = false;

                // (a) Skala animator -> 0 (simpan nilai asli dulu per kunci)
                for (int i = 0; i < ANIM_KEYS.length; i++) {
                    String key = ANIM_KEYS[i];
                    String origPref = ANIM_ORIG_PREFS[i];
                    if (!prefs.contains(origPref)) {
                        ShizukuHelper.Result rg = ShizukuHelper.exec("settings get global " + key, 2500);
                        if (!rg.ok) {
                            failCount++;
                            lines.add("[GAGAL] Boost Sistem baca " + key + ": " + rg.summary());
                            continue;
                        }
                        String norm = normalizeSettingValue(rg.out);
                        if (!SENTINEL_DELETE.equals(norm) && !isSafeSettingValue(norm)) {
                            failCount++;
                            lines.add("[GAGAL] Boost Sistem " + key + ": nilai asli tidak valid, dilewati.");
                            continue;
                        }
                        prefs.edit().putString(origPref, norm).apply();
                    }
                    ShizukuHelper.Result rp = ShizukuHelper.exec("settings put global " + key + " 0", 2500);
                    if (rp.ok) {
                        okCount++;
                        anyPersistentChanged = true;
                        lines.add("[OK] Boost Sistem: " + key + " -> 0");
                    } else {
                        failCount++;
                        lines.add("[GAGAL] Boost Sistem " + key + " -> 0: " + rp.summary());
                    }
                }

                // (b) Hentikan proses latar via am kill-all
                ShizukuHelper.Result rKill = ShizukuHelper.exec("am kill-all", 5000);
                if (rKill.ok) {
                    okCount++;
                    lines.add("[OK] Boost Sistem: am kill-all selesai.");
                } else {
                    failCount++;
                    lines.add("[GAGAL] Boost Sistem am kill-all: " + rKill.summary());
                }

                // (c) Bekukan aplikasi cached via cached_apps_freezer enabled (simpan nilai asli dulu)
                boolean canSetFreezer = true;
                if (!prefs.contains(PREF_ORIG_FREEZER)) {
                    ShizukuHelper.Result rg = ShizukuHelper.exec("settings get global " + KEY_CACHED_FREEZER, 2500);
                    if (!rg.ok) {
                        failCount++;
                        canSetFreezer = false;
                        lines.add("[GAGAL] Boost Sistem baca " + KEY_CACHED_FREEZER + ": " + rg.summary());
                    } else {
                        String norm = normalizeSettingValue(rg.out);
                        if (!SENTINEL_DELETE.equals(norm) && !isSafeSettingValue(norm)) {
                            failCount++;
                            canSetFreezer = false;
                            lines.add("[GAGAL] Boost Sistem " + KEY_CACHED_FREEZER + ": nilai asli tidak valid, dilewati.");
                        } else {
                            prefs.edit().putString(PREF_ORIG_FREEZER, norm).apply();
                        }
                    }
                }
                if (canSetFreezer) {
                    ShizukuHelper.Result rf = ShizukuHelper.exec(
                        "settings put global " + KEY_CACHED_FREEZER + " enabled", 2500);
                    if (rf.ok) {
                        okCount++;
                        anyPersistentChanged = true;
                        lines.add("[OK] Boost Sistem: " + KEY_CACHED_FREEZER + " -> enabled");
                    } else {
                        failCount++;
                        lines.add("[GAGAL] Boost Sistem " + KEY_CACHED_FREEZER + ": " + rf.summary());
                    }
                }

                // (d) Turunkan max_cached_processes pada activity_manager_constants bila tervalidasi aman
                ShizukuHelper.Result rAmGet = ShizukuHelper.exec("settings get global " + KEY_AM_CONSTANTS, 2500);
                if (!rAmGet.ok) {
                    failCount++;
                    lines.add("[GAGAL] Boost Sistem baca " + KEY_AM_CONSTANTS + ": " + rAmGet.summary());
                } else {
                    String updated = buildUpdatedAmConstants(rAmGet.out, TARGET_MAX_CACHED_PROCS);
                    if (updated == null) {
                        lines.add("[INFO] Boost Sistem: " + KEY_AM_CONSTANTS + " dilewati (nilai tidak dapat divalidasi aman).");
                    } else {
                        if (!prefs.contains(PREF_ORIG_AM_CONST)) {
                            prefs.edit().putString(PREF_ORIG_AM_CONST, normalizeSettingValue(rAmGet.out)).apply();
                        }
                        ShizukuHelper.Result rAmPut = ShizukuHelper.exec(
                            "settings put global " + KEY_AM_CONSTANTS + " " + updated, 2500);
                        if (rAmPut.ok) {
                            okCount++;
                            anyPersistentChanged = true;
                            lines.add("[OK] Boost Sistem: " + KEY_AM_CONSTANTS + " max_cached_processes=" + TARGET_MAX_CACHED_PROCS);
                        } else {
                            failCount++;
                            lines.add("[GAGAL] Boost Sistem " + KEY_AM_CONSTANTS + ": " + rAmPut.summary());
                        }
                    }
                }

                String summary = okCount + " OK, " + failCount + " gagal";
                SharedPreferences.Editor ed = prefs.edit().putString(PREF_LAST_SUMMARY, summary);
                if (anyPersistentChanged) ed.putBoolean(PREF_ACTIVE, true);
                ed.apply();
                return lines;
            }
        }

        /** Pulihkan semua nilai asli Boost Sistem dengan log [OK]/[GAGAL] per nilai. */
        public static List<String> restoreSync(Context ctx, String reason) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (LOCK) {
                if (!isActive(ctx)) return lines;
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                String tag = (reason != null && !reason.isEmpty()) ? (" (" + reason + ")") : "";
                if (!ShizukuHelper.isGranted()) {
                    lines.add("[GAGAL] Pulihkan Boost Sistem" + tag + ": Shizuku tidak aktif, nilai asli belum bisa dikembalikan.");
                    return lines;
                }

                String[] allKeys = {
                    ANIM_KEYS[0], ANIM_KEYS[1], ANIM_KEYS[2], KEY_CACHED_FREEZER, KEY_AM_CONSTANTS
                };
                String[] allOrigPrefs = {
                    ANIM_ORIG_PREFS[0], ANIM_ORIG_PREFS[1], ANIM_ORIG_PREFS[2], PREF_ORIG_FREEZER, PREF_ORIG_AM_CONST
                };

                boolean anyLeft = false;
                for (int i = 0; i < allKeys.length; i++) {
                    if (!prefs.contains(allOrigPrefs[i])) continue;
                    String orig = prefs.getString(allOrigPrefs[i], "");
                    String cmd = buildRestoreCmd(allKeys[i], orig);
                    if (cmd == null) {
                        prefs.edit().remove(allOrigPrefs[i]).apply();
                        lines.add("[GAGAL] Pulihkan Boost Sistem" + tag + " " + allKeys[i] + ": nilai tersimpan tidak valid.");
                        continue;
                    }
                    ShizukuHelper.Result rr = ShizukuHelper.exec(cmd, 2500);
                    if (rr.ok) {
                        prefs.edit().remove(allOrigPrefs[i]).apply();
                        String origLabel = SENTINEL_DELETE.equals(orig) ? "default sistem" : orig;
                        lines.add("[OK] Pulihkan Boost Sistem" + tag + ": " + allKeys[i] + " -> " + origLabel);
                    } else {
                        anyLeft = true;
                        lines.add("[GAGAL] Pulihkan Boost Sistem" + tag + " " + allKeys[i] + ": " + rr.summary());
                    }
                }
                if (!anyLeft) {
                    prefs.edit()
                        .putBoolean(PREF_ACTIVE, false)
                        .putString(PREF_LAST_SUMMARY, "dipulihkan" + tag)
                        .apply();
                }
                return lines;
            }
        }
    }

    // 12. Pengingat cabut charger saat baterai 100% (No. 99)

    public static final class FullChargeReminder {
        public static final String TITLE = "Pengingat Cabut Charger (100%)";
        public static final String PREF_ENABLED = "full_charge_remind_enabled";
        public static final String MESSAGE = "Baterai 100% — cabut charger untuk kesehatan baterai";
        public static final String HUD_SHORT = "Baterai 100%: cabut charger";
        public static final String HONEST_NOTE =
            "Ini hanya pengingat saat baterai mencapai 100% selama Game Mode aktif, bukan penghenti arus pengisian perangkat keras.";

        public static final int ACTION_NOOP = 0;
        public static final int ACTION_ALERT = 1;
        public static final int ACTION_RESET = 2;

        private static final Object LOCK = new Object();
        private static boolean alertedInSession = false;

        /** Evaluasi murni sekali per sesi pengisian (reset saat charger dicabut atau baterai < 100%). */
        public static int evaluate(boolean enabled, boolean gameModeActive,
                                   boolean charging, int levelPct, boolean alreadyAlerted) {
            if (!charging || (levelPct >= 0 && levelPct < 100)) {
                return ACTION_RESET;
            }
            if (enabled && gameModeActive && charging && levelPct >= 100 && !alreadyAlerted) {
                return ACTION_ALERT;
            }
            return ACTION_NOOP;
        }

        /** Versi stateful bersama antara MainActivity.batteryReceiver dan OverlayService HUD tick. */
        public static boolean checkAndMarkOnce(boolean enabled, boolean gameModeActive,
                                               boolean charging, int levelPct) {
            synchronized (LOCK) {
                int act = evaluate(enabled, gameModeActive, charging, levelPct, alertedInSession);
                if (act == ACTION_RESET) {
                    alertedInSession = false;
                    return false;
                }
                if (act == ACTION_ALERT) {
                    alertedInSession = true;
                    return true;
                }
                return false;
            }
        }

        public static void resetSession() {
            synchronized (LOCK) {
                alertedInSession = false;
            }
        }

        public static String formatStatus(boolean enabled, boolean gameModeActive,
                                          boolean charging, int levelPct) {
            if (!enabled) return "Nonaktif";
            String bat = levelPct >= 0 ? (levelPct + "%") : "—";
            if (!gameModeActive) return "Aktif (siaga saat Game Mode aktif · Baterai " + bat + ")";
            if (charging && levelPct >= 100) return "Baterai 100% saat mengisi, cabut charger";
            return "Aktif memantau (Baterai " + bat + (charging ? ", mengisi)" : ", tidak mengisi)");
        }
    }

    public static void postFullChargeNotification(Context ctx) {
        if (ctx == null) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                CH_FULL_CHARGE, "Pengingat Baterai 100% LingXuan", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(ctx, 4, open, piFlags);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, CH_FULL_CHARGE)
            : new Notification.Builder(ctx);
        Notification notif = nb
            .setContentTitle("LingXuan Kesehatan Baterai")
            .setContentText(FullChargeReminder.MESSAGE)
            .setStyle(new Notification.BigTextStyle().bigText(FullChargeReminder.MESSAGE))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        try {
            nm.notify(NOTIF_FULL_CHARGE_ID, notif);
        } catch (Exception ignored) {}
    }

    // 13. Pulihkan otomatis bila game crash / keluar tiba-tiba (No. 103)

    public static final class CrashRecovery {
        public static final String LOG_MESSAGE = "Game tertutup tiba-tiba — pengaturan dipulihkan";
        public static final String HONEST_LIMIT =
            "Aplikasi tidak bisa membedakan crash dengan pengguna menutup paksa game; keduanya memicu pemulihan dan itu aman karena hanya mengembalikan pengaturan ke semula.";

        /** Guard murni Java agar satu sesi game tidak memicu pemulihan ganda. */
        public static final class Guard {
            private boolean restored = false;

            public synchronized void arm() {
                restored = false;
            }

            public synchronized boolean tryAcquire() {
                if (restored) return false;
                restored = true;
                return true;
            }

            public synchronized boolean isRestored() {
                return restored;
            }
        }
    }

    // 14. Hapus cache internal LingXuan otomatis tiap minggu (No. 137)

    public static final class WeeklyCacheClean {
        public static final String TITLE = "Hapus Cache Internal Mingguan";
        public static final String PREF_ENABLED = "weekly_cache_clean_enabled";
        public static final String PREF_LAST_RUN_DATE = "weekly_cache_clean_last_date";
        public static final String PREF_LAST_RESULT = "weekly_cache_clean_last_result";
        public static final int INTERVAL_DAYS = 7;
        public static final long MAX_AGE_MS = 7L * 24L * 60L * 60L * 1000L;
        public static final String HONEST_NOTE =
            "Menghapus isi cache internal LingXuan dan file sementara lebih dari 7 hari sekali seminggu. "
            + "Hanya cache LingXuan sendiri; tidak pernah menghapus SharedPreferences, database, atau statistik.";

        private static final Object LOCK = new Object();

        public static final class CleanStats {
            public final int deletedFiles;
            public final long freedBytes;

            public CleanStats(int deletedFiles, long freedBytes) {
                this.deletedFiles = deletedFiles;
                this.freedBytes = freedBytes;
            }
        }

        public static long parseDateKeyToEpochDay(String dateKey) {
            if (dateKey == null) return -1L;
            String s = dateKey.trim();
            String[] p = s.split("-");
            if (p.length != 3) return -1L;
            try {
                int y = Integer.parseInt(p[0]);
                int m = Integer.parseInt(p[1]);
                int d = Integer.parseInt(p[2]);
                if (y < 1970 || y > 2200 || m < 1 || m > 12 || d < 1 || d > 31) return -1L;
                GregorianCalendar gc = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
                gc.setLenient(false);
                gc.clear();
                gc.set(y, m - 1, d, 0, 0, 0);
                long ms = gc.getTimeInMillis();
                return ms / (24L * 60L * 60L * 1000L);
            } catch (Exception e) {
                return -1L;
            }
        }

        /** Jalan sekali seminggu: true bila enabled dan belum pernah jalan atau jarak >= 7 hari. */
        public static boolean shouldRunWeekly(boolean enabled, String lastRunDate, String todayDate) {
            if (!enabled) return false;
            long todayDay = parseDateKeyToEpochDay(todayDate);
            if (todayDay < 0L) return false;
            if (lastRunDate == null || lastRunDate.trim().isEmpty()) return true;
            long lastDay = parseDateKeyToEpochDay(lastRunDate);
            if (lastDay < 0L) return true;
            return (todayDay - lastDay) >= INTERVAL_DAYS;
        }

        public static String formatBytesFreed(long bytes) {
            if (bytes < 0L) return "0 B";
            if (bytes < 1024L) return bytes + " B";
            if (bytes < 1024L * 1024L) {
                return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
            }
            return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
        }

        public static String formatStatus(boolean enabled, String lastRunDate, String lastResult) {
            String base = enabled ? "Aktif (otomatis tiap 7 hari)" : "Nonaktif";
            if (lastRunDate != null && !lastRunDate.isEmpty()) {
                String res = (lastResult != null && !lastResult.isEmpty()) ? (" · " + lastResult) : "";
                return base + "\nTerakhir: " + lastRunDate + res;
            }
            return base + "\nTerakhir: belum pernah";
        }

        /** Hapus hanya file > maxAgeMs di dalam cacheDir; lewati folder non-cache dan cegah keluar lewat symlink. */
        public static CleanStats cleanOldFilesInDir(File cacheDir, long nowMs, long maxAgeMs) {
            if (cacheDir == null || !cacheDir.exists() || !cacheDir.isDirectory()) {
                return new CleanStats(0, 0L);
            }
            String rootCanonical;
            try {
                rootCanonical = cacheDir.getCanonicalPath();
            } catch (Exception e) {
                return new CleanStats(0, 0L);
            }
            int[] counts = new int[] { 0 };
            long[] freed = new long[] { 0L };
            cleanRecursive(cacheDir, rootCanonical, nowMs, maxAgeMs, counts, freed, true);
            return new CleanStats(counts[0], freed[0]);
        }

        private static void cleanRecursive(File dir, String rootCanonical, long nowMs, long maxAgeMs,
                                           int[] counts, long[] freed, boolean isRoot) {
            File[] children = dir.listFiles();
            if (children == null) return;
            for (File f : children) {
                if (f == null) continue;
                String name = f.getName();
                if ("shared_prefs".equalsIgnoreCase(name) || "databases".equalsIgnoreCase(name)) {
                    continue;
                }
                try {
                    String canon = f.getCanonicalPath();
                    if (!canon.equals(rootCanonical) && !canon.startsWith(rootCanonical + File.separator)) {
                        continue;
                    }
                } catch (Exception e) {
                    continue;
                }
                if (f.isDirectory()) {
                    cleanRecursive(f, rootCanonical, nowMs, maxAgeMs, counts, freed, false);
                    File[] rem = f.listFiles();
                    if (rem != null && rem.length == 0) {
                        long age = nowMs - f.lastModified();
                        if (age > maxAgeMs) {
                            try { f.delete(); } catch (Exception ignored) {}
                        }
                    }
                } else if (f.isFile()) {
                    long lm = f.lastModified();
                    if (lm > 0L && (nowMs - lm) > maxAgeMs) {
                        long len = Math.max(0L, f.length());
                        try {
                            if (f.delete()) {
                                counts[0]++;
                                freed[0] += len;
                            }
                        } catch (Exception ignored) {}
                    }
                }
            }
        }

        /** Evaluasi mingguan sinkron di thread latar; kembalikan baris log atau null bila belum waktunya. */
        public static String evaluateSync(Context ctx) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean enabled = prefs.getBoolean(PREF_ENABLED, true);
                if (!enabled) return null;
                Calendar cal = Calendar.getInstance();
                String today = AutoJunkSchedule.formatDateKey(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                String lastDate = prefs.getString(PREF_LAST_RUN_DATE, "");
                if (!shouldRunWeekly(enabled, lastDate, today)) return null;

                long nowMs = System.currentTimeMillis();
                CleanStats internal = cleanOldFilesInDir(ctx.getCacheDir(), nowMs, MAX_AGE_MS);
                File extCache = null;
                try { extCache = ctx.getExternalCacheDir(); } catch (Exception ignored) {}
                CleanStats external = cleanOldFilesInDir(extCache, nowMs, MAX_AGE_MS);
                int totalFiles = internal.deletedFiles + external.deletedFiles;
                long totalBytes = internal.freedBytes + external.freedBytes;
                String freedStr = formatBytesFreed(totalBytes);
                String summary = totalFiles + " file dihapus, " + freedStr + " dibebaskan";
                prefs.edit()
                    .putString(PREF_LAST_RUN_DATE, today)
                    .putString(PREF_LAST_RESULT, summary)
                    .apply();
                return "[OK] Hapus Cache Internal Mingguan (" + today + "): " + summary + ".";
            }
        }
    }

    // Hapus statistik lama otomatis (No. 124): sekali seminggu, hapus agregat
    // per game yang tidak dimainkan >90 hari dan ringkasan sesi terakhir bila
    // tanggal tercatatnya >90 hari. Hanya statistik; tidak pernah menghapus
    // profil, pengaturan, atau daftar game.
    public static final class StatsPrune {
        public static final String TITLE = "Hapus Statistik Lama Otomatis";
        public static final String PREF_ENABLED = "stats_prune_enabled";
        public static final String PREF_LAST_RUN_DATE = "stats_prune_last_date";
        public static final String PREF_LAST_RESULT = "stats_prune_last_result";
        public static final int INTERVAL_DAYS = 7;
        public static final String HONEST_NOTE =
            "Menghapus data statistik game yang tidak dimainkan lebih dari 90 hari, sekali seminggu. "
            + "Hanya statistik; tidak pernah menghapus profil, pengaturan, atau daftar game.";

        private static final Object LOCK = new Object();

        public static String formatStatus(boolean enabled, String lastRunDate, String lastResult) {
            String base = enabled ? "Aktif (otomatis tiap 7 hari)" : "Nonaktif";
            if (lastRunDate != null && !lastRunDate.isEmpty()) {
                String res = (lastResult != null && !lastResult.isEmpty()) ? (" · " + lastResult) : "";
                return base + "\nTerakhir: " + lastRunDate + res;
            }
            return base + "\nTerakhir: belum pernah";
        }

        /** Evaluasi mingguan sinkron di thread latar; kembalikan baris log atau null bila belum waktunya. */
        public static String evaluateSync(Context ctx) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean enabled = prefs.getBoolean(PREF_ENABLED, true);
                if (!enabled) return null;
                Calendar cal = Calendar.getInstance();
                String today = AutoJunkSchedule.formatDateKey(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                String lastDate = prefs.getString(PREF_LAST_RUN_DATE, "");
                if (!WeeklyCacheClean.shouldRunWeekly(enabled, lastDate, today)) return null;

                long nowMs = System.currentTimeMillis();
                SharedPreferences.Editor ed = prefs.edit();
                int removed = 0;
                int gamesWithStatsLeft = 0;
                for (Games.Game g : GameStats.CustomGames.allLauncherGames(prefs)) {
                    long lastPlayed = prefs.getLong(GameStats.lastPlayedKey(g.pkg), 0L);
                    boolean hasStats = prefs.getLong(GameStats.statsMinutesKey(g.pkg), 0L) > 0L
                        || prefs.getInt(GameStats.statsSessionsKey(g.pkg), 0) > 0;
                    if (GameStats.StatsPrune.isGameStatsStale(lastPlayed, nowMs) && hasStats) {
                        ed.remove(GameStats.statsMinutesKey(g.pkg));
                        ed.remove(GameStats.statsSessionsKey(g.pkg));
                        removed++;
                    } else if (hasStats) {
                        gamesWithStatsLeft++;
                    }
                }
                long summaryMs = prefs.getLong(GameStats.PREF_LAST_SESSION_MS, 0L);
                boolean summaryRemoved = false;
                if (GameStats.StatsPrune.isSummaryStale(summaryMs, nowMs)) {
                    ed.remove(GameStats.PREF_LAST_SESSION_SUMMARY);
                    ed.remove(GameStats.PREF_LAST_SESSION_MS);
                    removed++;
                    summaryRemoved = true;
                }
                boolean summaryGone = summaryRemoved
                    || prefs.getString(GameStats.PREF_LAST_SESSION_SUMMARY, "").isEmpty();
                if (removed > 0 && gamesWithStatsLeft == 0 && summaryGone) {
                    ed.remove(GameStats.PREF_BEST_AVG_FPS);
                    ed.remove(GameStats.PREF_LONGEST_SESSION_MS);
                    for (GameStats.Milestones.Def d : GameStats.Milestones.ALL) {
                        ed.remove(GameStats.Milestones.unlockKey(d.id));
                    }
                }
                String summary = removed == 0
                    ? "tidak ada statistik yang lebih dari 90 hari"
                    : removed + " entri statistik dihapus";
                ed.putString(PREF_LAST_RUN_DATE, today)
                    .putString(PREF_LAST_RESULT, summary)
                    .apply();
                return "[OK] Hapus Statistik Lama Otomatis (" + today + "): " + summary + ".";
            }
        }
    }

    // Hapus riwayat notifikasi lama otomatis (No. 125): sekali seminggu, hapus
    // entri riwayat notifikasi No. 37 yang lebih dari 7 hari. Hanya riwayat
    // notifikasi; tidak pernah menghapus pengaturan, filter No. 101, atau data lain.
    public static final class NotifHistoryPrune {
        public static final String TITLE = "Hapus Riwayat Notifikasi Lama Otomatis";
        public static final String PREF_ENABLED = "notif_prune_enabled";
        public static final String PREF_LAST_RUN_DATE = "notif_prune_last_date";
        public static final String PREF_LAST_RESULT = "notif_prune_last_result";
        public static final int INTERVAL_DAYS = 7;
        public static final int PRUNE_AGE_DAYS = 7;
        public static final long PRUNE_AGE_MS = 7L * 24L * 60L * 60L * 1000L;
        public static final String HONEST_NOTE =
            "Menghapus entri riwayat notifikasi yang lebih dari 7 hari, sekali seminggu. "
            + "Hanya riwayat notifikasi; tidak pernah menghapus pengaturan, filter notifikasi, atau data lain.";

        private static final Object LOCK = new Object();

        public static String formatStatus(boolean enabled, String lastRunDate, String lastResult) {
            String base = enabled ? "Aktif (otomatis tiap 7 hari)" : "Nonaktif";
            if (lastRunDate != null && !lastRunDate.isEmpty()) {
                String res = (lastResult != null && !lastResult.isEmpty()) ? (" · " + lastResult) : "";
                return base + "\nTerakhir: " + lastRunDate + res;
            }
            return base + "\nTerakhir: belum pernah";
        }

        /** Evaluasi mingguan sinkron di thread latar; kembalikan baris log atau null bila belum waktunya. */
        public static String evaluateSync(Context ctx) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean enabled = prefs.getBoolean(PREF_ENABLED, true);
                if (!enabled) return null;
                Calendar cal = Calendar.getInstance();
                String today = AutoJunkSchedule.formatDateKey(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                String lastDate = prefs.getString(PREF_LAST_RUN_DATE, "");
                if (!WeeklyCacheClean.shouldRunWeekly(enabled, lastDate, today)) return null;

                long nowMs = System.currentTimeMillis();
                long cutoffMs = nowMs - PRUNE_AGE_MS;
                List<GameNotificationListener.Spec.Entry> cur = GameNotificationListener.loadHistory(ctx);
                int removed = GameNotificationListener.NotifFilter.countOlderThan(cur, cutoffMs);
                String summary;
                if (removed > 0) {
                    List<GameNotificationListener.Spec.Entry> kept =
                        GameNotificationListener.NotifFilter.pruneOlderThan(cur, cutoffMs);
                    prefs.edit()
                        .putString(GameNotificationListener.Spec.PREF_HISTORY,
                            GameNotificationListener.Spec.serialize(kept))
                        .apply();
                    summary = removed + " entri riwayat notifikasi dihapus";
                } else {
                    summary = "tidak ada riwayat notifikasi yang lebih dari 7 hari";
                }
                prefs.edit()
                    .putString(PREF_LAST_RUN_DATE, today)
                    .putString(PREF_LAST_RESULT, summary)
                    .apply();
                return "[OK] Hapus Riwayat Notifikasi Lama Otomatis (" + today + "): " + summary + ".";
            }
        }
    }

    // Cek update otomatis mingguan (No. 114): perluasan cek manual No. 78.
    // Dievaluasi sekali seminggu saat aplikasi dibuka (tanpa background polling,
    // tanpa service baru). Bila VERSION_CHECK_URL masih kosong, tidak ada yang
    // diperiksa dan TIDAK ada klaim palsu "sudah versi terbaru".
    public static final class AutoUpdateCheck {
        public static final String TITLE = "Cek Update Otomatis Mingguan";
        public static final String PREF_ENABLED = "auto_update_check_enabled";
        public static final String PREF_LAST_RUN_DATE = "auto_update_check_last_date";
        public static final String PREF_LAST_RESULT = "auto_update_check_last_result";
        public static final String PREF_LATEST_KNOWN = "auto_update_check_latest";
        public static final int INTERVAL_DAYS = 7;
        public static final String HONEST_NOTE =
            "Memeriksa versi terbaru sekali seminggu saat aplikasi dibuka. "
            + "Sampai maintainer mempublikasikan URL versi, pemeriksaan ini belum bisa berjalan "
            + "dan aplikasi tidak akan mengklaim sudah versi terbaru.";

        private static final Object LOCK = new Object();

        public static String formatStatus(boolean enabled, String lastRunDate, String lastResult) {
            String base = enabled ? "Aktif (otomatis tiap 7 hari)" : "Nonaktif";
            if (lastRunDate != null && !lastRunDate.isEmpty()) {
                String res = (lastResult != null && !lastResult.isEmpty()) ? (" · " + lastResult) : "";
                return base + "\nTerakhir: " + lastRunDate + res;
            }
            return base + "\nTerakhir: belum pernah";
        }

        /** Evaluasi mingguan sinkron di thread latar; kembalikan baris log atau null. */
        public static String evaluateSync(Context ctx) {
            if (ctx == null) return null;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean enabled = prefs.getBoolean(PREF_ENABLED, true);
                if (!enabled) return null;
                String url = NetworkTools.UpdateCheck.VERSION_CHECK_URL;
                if (url == null || url.trim().isEmpty()) return null;
                Calendar cal = Calendar.getInstance();
                String today = AutoJunkSchedule.formatDateKey(
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                String lastDate = prefs.getString(PREF_LAST_RUN_DATE, "");
                if (!WeeklyCacheClean.shouldRunWeekly(enabled, lastDate, today)) return null;

                NetworkTools.UpdateCheck.Result res = NetworkTools.UpdateCheck.checkSync(
                    url, NetworkTools.UpdateCheck.INSTALLED_VERSION, NetworkTools.UpdateCheck.TIMEOUT_MS);
                String summary = res.statusText != null ? res.statusText : "belum dapat memeriksa";
                prefs.edit()
                    .putString(PREF_LAST_RUN_DATE, today)
                    .putString(PREF_LAST_RESULT, summary)
                    .apply();
                if (res.updateAvailable && res.latestVersion != null) {
                    prefs.edit().putString(PREF_LATEST_KNOWN, res.latestVersion).apply();
                    postUpdateAvailableNotification(ctx, res.latestVersion);
                    return "[INFO] Cek update otomatis: update tersedia: v" + res.latestVersion + ".";
                }
                return null;
            }
        }
    }

    public static void postUpdateAvailableNotification(Context ctx, String latestVersion) {
        if (ctx == null || latestVersion == null || latestVersion.trim().isEmpty()) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                CH_UPDATE, "Pembaruan LingXuan", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(ctx, 5, open, piFlags);

        String text = "LingXuan v" + latestVersion.trim() + " tersedia. Buka About untuk memeriksa.";
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, CH_UPDATE)
            : new Notification.Builder(ctx);
        Notification notif = nb
            .setContentTitle("Pembaruan LingXuan tersedia")
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        try {
            nm.notify(NOTIF_UPDATE_ID, notif);
        } catch (Exception ignored) {}
    }

    // ==================== 15. NONAKTIFKAN BATAS THERMAL (SHIZUKU, v2.16.0) ====================

    public static final class ThermalOverride {
        public static final String TITLE = "Nonaktifkan Batas Thermal (Shizuku)";
        public static final String PREF_ENABLED = "thermal_override_enabled";
        public static final String PREF_ACTIVE = "thermal_override_active";
        public static final String PREF_LAST_SUMMARY = "thermal_override_last_summary";

        public static final float SAFETY_RESET_TEMP_C = 45.0f;
        public static final String CMD_DISABLE = "cmd thermalservice override-status 0";
        public static final String CMD_RESET = "cmd thermalservice reset";
        public static final String TOAST_SAFETY_RESET = "Batas thermal dipulihkan demi keamanan";
        public static final String HONEST_NOTE =
            "Hanya mengubah status thermal yang dilaporkan ke aplikasi saat Game Mode aktif. "
            + "Perangkat keras tetap melindungi diri, tetap ada risiko panas berlebih bila dipakai lama, "
            + "dan membutuhkan Shizuku. Otomatis dipulihkan bila suhu mencapai 45°C atau saat Game Mode berhenti.";

        private static final Object LOCK = new Object();

        /** Keamanan wajib: bila override aktif dan suhu mencapai/melewati 45°C, wajib reset. */
        public static boolean shouldSafetyReset(boolean active, float tempC) {
            return active && tempC >= SAFETY_RESET_TEMP_C;
        }

        public static boolean isEnabled(Context ctx) {
            if (ctx == null) return false;
            return ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE)
                .getBoolean(PREF_ENABLED, false);
        }

        public static boolean isActive(Context ctx) {
            if (ctx == null) return false;
            return ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE)
                .getBoolean(PREF_ACTIVE, false);
        }

        public static String formatStatus(boolean enabled, boolean shizukuGranted,
                                          boolean active, String lastSummary) {
            if (active && lastSummary != null
                    && (lastSummary.startsWith("gagal pulih") || lastSummary.startsWith("reset gagal"))) {
                return "Menunggu pemulihan thermal (percobaan terakhir gagal, akan dicoba lagi)";
            }
            if (!shizukuGranted) {
                if (active) return "Override masih aktif, menunggu Shizuku untuk pemulihan";
                return enabled
                    ? "Aktif di Settings, butuh Shizuku (tidak diterapkan saat Shizuku mati)"
                    : "Nonaktif (butuh Shizuku untuk menjalankan override thermal)";
            }
            if (!enabled) {
                return active ? "Menunggu pemulihan thermal" : "Nonaktif (aman, default mati)";
            }
            String base = active
                ? "Aktif diterapkan (auto-reset bila suhu >= 45°C)"
                : "Siap diterapkan saat Game Mode aktif (Shizuku siap)";
            if (lastSummary != null && !lastSummary.isEmpty()) {
                return base + "\nTerakhir: " + lastSummary;
            }
            return base;
        }

        /** Terapkan override-status 0 saat Game Mode aktif bila diaktifkan; non-blocking. */
        public static List<String> applyIfEnabledSync(Context ctx) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                if (!prefs.getBoolean(PREF_ENABLED, false)) {
                    return lines;
                }
                if (!ShizukuHelper.isGranted()) {
                    lines.add("[INFO] Batas Thermal (Shizuku): dilewati (Shizuku tidak aktif).");
                    prefs.edit().putString(PREF_LAST_SUMMARY, "dilewati (Shizuku mati)").apply();
                    return lines;
                }
                SysStats.BatteryInfo bat = SysStats.readBattery(ctx);
                if (bat != null && bat.tempC >= SAFETY_RESET_TEMP_C) {
                    lines.add("[INFO] Batas Thermal (Shizuku): dilewati karena suhu sudah "
                        + String.format(Locale.US, "%.1f°C", bat.tempC) + " (>= 45°C).");
                    prefs.edit().putString(PREF_LAST_SUMMARY, "dilewati (suhu tinggi)").apply();
                    return lines;
                }
                ShizukuHelper.Result r = ShizukuHelper.exec(CMD_DISABLE, 3000);
                if (r.ok) {
                    prefs.edit()
                        .putBoolean(PREF_ACTIVE, true)
                        .putString(PREF_LAST_SUMMARY, "override-status 0 OK")
                        .apply();
                    lines.add("[OK] Batas Thermal: " + CMD_DISABLE + " diterapkan.");
                } else {
                    prefs.edit()
                        .putString(PREF_LAST_SUMMARY, "ditolak ROM: " + r.summary())
                        .apply();
                    lines.add("[GAGAL] Batas Thermal (" + CMD_DISABLE + "): " + r.summary());
                }
                return lines;
            }
        }

        /** Pulihkan batas thermal secara idempoten. Mengembalikan daftar baris log (kosong bila tidak aktif). */
        public static List<String> resetSync(Context ctx, String reason) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                if (!prefs.getBoolean(PREF_ACTIVE, false)) return lines;
                String tag = (reason != null && !reason.isEmpty()) ? (" (" + reason + ")") : "";
                if (!ShizukuHelper.isGranted()) {
                    // Status aktif dipertahankan agar pemulihan dicoba lagi saat Shizuku hidup.
                    prefs.edit()
                        .putString(PREF_LAST_SUMMARY, "gagal pulih (Shizuku mati)")
                        .apply();
                    lines.add("[GAGAL] Pulihkan Batas Thermal" + tag + ": Shizuku tidak aktif.");
                    return lines;
                }
                ShizukuHelper.Result r = ShizukuHelper.exec(CMD_RESET, 3000);
                if (r.ok) {
                    prefs.edit()
                        .putBoolean(PREF_ACTIVE, false)
                        .putString(PREF_LAST_SUMMARY, "dipulihkan" + tag)
                        .apply();
                    lines.add("[OK] Pulihkan Batas Thermal" + tag + ": " + CMD_RESET + " berhasil.");
                } else {
                    prefs.edit().putString(PREF_LAST_SUMMARY, "reset gagal: " + r.summary()).apply();
                    lines.add("[GAGAL] Pulihkan Batas Thermal" + tag + " (" + CMD_RESET + "): " + r.summary());
                }
                return lines;
            }
        }

        /** Cek suhu keselamatan; mengembalikan true bila reset baru saja dipicu karena suhu >= 45°C. */
        public static boolean safetyResetIfHotSync(Context ctx, float tempC, List<String> logOut) {
            if (ctx == null) return false;
            synchronized (LOCK) {
                boolean active = isActive(ctx);
                if (!shouldSafetyReset(active, tempC)) return false;
                List<String> res = resetSync(ctx,
                    "keamanan suhu " + String.format(Locale.US, "%.1f°C", tempC));
                if (logOut != null) logOut.addAll(res);
                return !isActive(ctx);
            }
        }
    }

    // ==================== 16. BEKUKAN APLIKASI BAWAAN (SHIZUKU, v2.16.0) ====================

    public static final class BloatwareFreeze {
        public static final String TITLE = "Bekukan Aplikasi Bawaan (Shizuku)";
        public static final String PREF_FROZEN_PKGS = "frozen_bloat_pkgs";
        public static final String HONEST_NOTE =
            "Hanya menampilkan aplikasi bawaan/promosi aman dari daftar kurasi yang benar-benar terpasang di HP ini. "
            + "Aplikasi yang dibekukan tidak bisa dibuka sampai dicairkan kembali. "
            + "Membutuhkan Shizuku (pm suspend / pm unsuspend). Tidak mencakup aplikasi sistem inti.";

        public static final class Item {
            public final String pkg;
            public final String label;
            public final String category;

            public Item(String pkg, String label, String category) {
                this.pkg = pkg;
                this.label = label;
                this.category = category;
            }
        }

        /** Daftar kurasi paket bloatware/promosi/duplikat yang aman (tidak ada paket sistem kritis). */
        public static final List<Item> CURATED_PACKAGES = Collections.unmodifiableList(Arrays.asList(
            // Infinix / Transsion XOS bloatware & promosi
            new Item("com.transsion.palmstore", "Palm Store", "Toko bawaan"),
            new Item("com.transsion.phoenix", "Phoenix Browser", "Browser duplikat"),
            new Item("com.transsion.aivoiceassistant", "Folax Asisten", "Asisten bawaan"),
            new Item("com.transsion.xclub", "XClub", "Komunitas bawaan"),
            new Item("com.transsion.magicshow", "Magic Show", "Promosi bawaan"),
            new Item("com.transsion.letschat", "LetsChat", "Pesan promosi"),
            new Item("com.transsion.carlcare", "Carlcare", "Layanan bawaan"),
            new Item("com.transsion.xshare", "XShare", "Berbagi berkas"),
            new Item("com.transsion.wezone", "WeZone", "Komunitas bawaan"),
            new Item("com.transsion.infinix.xpark", "XPark", "Promosi bawaan"),
            new Item("com.transsion.aha", "AHA Games", "Toko game bawaan"),
            new Item("com.afmobi.boomplayer", "Boomplay", "Musik bawaan"),
            new Item("com.vskit.video", "Vskit", "Video bawaan"),
            // Aplikasi promosi / OEM pihak ketiga umum
            new Item("com.facebook.appmanager", "Meta App Manager", "Layanan promosi"),
            new Item("com.facebook.services", "Meta Services", "Layanan promosi"),
            new Item("com.facebook.system", "Meta App Installer", "Layanan promosi"),
            new Item("com.facebook.katana", "Facebook", "Media sosial"),
            new Item("com.zhiliaoapp.musically", "TikTok", "Media sosial"),
            new Item("com.ss.android.ugc.trill", "TikTok Asia", "Media sosial"),
            new Item("com.opera.mini.native", "Opera Mini", "Browser duplikat"),
            new Item("com.opera.browser", "Opera Browser", "Browser duplikat"),
            new Item("cn.wps.moffice_eng", "WPS Office", "Dokumen bawaan"),
            new Item("com.netflix.mediaclient", "Netflix", "Streaming"),
            new Item("com.spotify.music", "Spotify", "Musik"),
            new Item("com.google.android.videos", "Google TV", "Media bawaan"),
            new Item("com.google.android.apps.books", "Google Play Buku", "Media bawaan"),
            new Item("com.google.android.apps.magazines", "Google Berita", "Berita bawaan"),
            new Item("com.google.android.apps.podcasts", "Google Podcasts", "Media bawaan"),
            new Item("com.google.android.apps.youtube.music", "YouTube Music", "Musik bawaan"),
            new Item("com.microsoft.skydrive", "OneDrive", "Penyimpanan awan"),
            new Item("com.linkedin.android", "LinkedIn", "Media sosial"),
            new Item("com.shopee.id", "Shopee", "Belanja promosi"),
            new Item("com.lazada.android", "Lazada", "Belanja promosi"),
            new Item("com.tokopedia.tkpd", "Tokopedia", "Belanja promosi"),
            new Item("com.booking", "Booking.com", "Promosi bawaan")
        ));

        public static final Set<String> CRITICAL_DENY_EXACT = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "android",
            "system",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.mms",
            "com.android.contacts",
            "com.android.dialer",
            "com.android.vending",
            "com.android.shell",
            "com.android.bluetooth",
            "com.android.nfc",
            "com.android.networkstack",
            "com.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.webview",
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.google.android.contacts",
            "com.google.android.packageinstaller",
            "com.google.android.permissioncontroller",
            "com.google.android.inputmethod.latin",
            "com.transsion.XOSLauncher",
            "com.transsion.hilauncher",
            "com.tiiezhu.gamebooster",
            ShizukuHelper.MANAGER_PKG
        )));

        public static final String[] CRITICAL_DENY_PREFIXES = {
            "com.android.",
            "com.mediatek.",
            "com.qualcomm.",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.inputmethod",
            "com.transsion.XOSLauncher",
            "com.transsion.hilauncher"
        };

        /** Guard keras: tidak pernah mengizinkan paket sistem kritis atau di luar daftar kurasi. */
        public static boolean isCriticalPackage(String pkg) {
            if (pkg == null || pkg.isEmpty()) return true;
            if (CRITICAL_DENY_EXACT.contains(pkg)) return true;
            String low = pkg.toLowerCase(Locale.US);
            for (String pref : CRITICAL_DENY_PREFIXES) {
                if (low.startsWith(pref.toLowerCase(Locale.US))) return true;
            }
            if (low.contains("launcher") || low.contains("systemui") || low.contains("telecom")
                || low.contains("dialer") || low.contains("keyguard") || low.contains("providers.")) {
                return true;
            }
            return false;
        }

        public static boolean isCuratedPackage(String pkg) {
            if (pkg == null || pkg.isEmpty()) return false;
            for (Item it : CURATED_PACKAGES) {
                if (it.pkg.equals(pkg)) return true;
            }
            return false;
        }

        public static boolean isSafeToFreeze(String pkg) {
            return SysStats.isSafePackageName(pkg) && isCuratedPackage(pkg) && !isCriticalPackage(pkg);
        }

        /** Hanya aplikasi bawaan (preinstalled/system) yang boleh dibekukan, bukan instalasi pengguna. */
        public static boolean isPreinstalled(int flags) {
            return (flags & ApplicationInfo.FLAG_SYSTEM) != 0
                || (flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
        }

        public static Set<String> loadFrozen(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_FROZEN_PKGS, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }

        private static void saveFrozen(SharedPreferences prefs, Set<String> frozen) {
            if (prefs == null) return;
            prefs.edit().putStringSet(PREF_FROZEN_PKGS, new HashSet<String>(frozen)).apply();
        }

        /** Kembalikan daftar kurasi yang benar-benar terpasang di perangkat saat ini. */
        public static List<Item> scanInstalledCurated(Context ctx) {
            List<Item> out = new ArrayList<Item>();
            if (ctx == null) return out;
            PackageManager pm = ctx.getPackageManager();
            if (pm == null) return out;
            for (Item it : CURATED_PACKAGES) {
                if (!isSafeToFreeze(it.pkg)) continue;
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(it.pkg, 0);
                    if (ai != null && isPreinstalled(ai.flags)) {
                        CharSequence realLabel = pm.getApplicationLabel(ai);
                        String display = (realLabel != null && realLabel.length() > 0)
                            ? realLabel.toString() : it.label;
                        out.add(new Item(it.pkg, display, it.category));
                    }
                } catch (Exception ignored) {}
            }
            return out;
        }

        public static String suspendSync(Context ctx, String pkg) {
            if (ctx == null || !isSafeToFreeze(pkg)) {
                return "[GAGAL] Paket ditolak karena tidak termasuk daftar kurasi aman.";
            }
            try {
                ApplicationInfo ai = ctx.getPackageManager().getApplicationInfo(pkg, 0);
                if (ai == null || !isPreinstalled(ai.flags)) {
                    return "[GAGAL] Bekukan " + pkg + ": bukan aplikasi bawaan, dilewati.";
                }
            } catch (Exception e) {
                return "[GAGAL] Bekukan " + pkg + ": paket tidak ditemukan.";
            }
            if (!ShizukuHelper.isGranted()) {
                return "[GAGAL] Bekukan " + pkg + ": Shizuku tidak aktif.";
            }
            ShizukuHelper.Result r = ShizukuHelper.exec("pm suspend " + pkg, 4000);
            if (r.ok) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                Set<String> frozen = loadFrozen(prefs);
                frozen.add(pkg);
                saveFrozen(prefs, frozen);
                return "[OK] Bekukan aplikasi: pm suspend " + pkg;
            }
            return "[GAGAL] pm suspend " + pkg + ": " + r.summary();
        }

        public static String unsuspendSync(Context ctx, String pkg) {
            if (ctx == null || !SysStats.isSafePackageName(pkg) || isCriticalPackage(pkg)) {
                return "[GAGAL] Paket tidak valid untuk dicairkan.";
            }
            if (!ShizukuHelper.isGranted()) {
                return "[GAGAL] Cairkan " + pkg + ": Shizuku tidak aktif.";
            }
            ShizukuHelper.Result r = ShizukuHelper.exec("pm unsuspend " + pkg, 4000);
            if (r.ok) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                Set<String> frozen = loadFrozen(prefs);
                frozen.remove(pkg);
                saveFrozen(prefs, frozen);
                return "[OK] Cairkan aplikasi: pm unsuspend " + pkg;
            }
            return "[GAGAL] pm unsuspend " + pkg + ": " + r.summary();
        }

        public static List<String> unsuspendAllSync(Context ctx) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            Set<String> frozen = loadFrozen(prefs);
            if (frozen.isEmpty()) {
                lines.add("[INFO] Cairkan Semua: tidak ada aplikasi yang tercatat dibekukan.");
                return lines;
            }
            if (!ShizukuHelper.isGranted()) {
                lines.add("[GAGAL] Cairkan Semua: Shizuku tidak aktif.");
                return lines;
            }
            Set<String> remaining = new HashSet<String>();
            for (String pkg : frozen) {
                if (!SysStats.isSafePackageName(pkg) || isCriticalPackage(pkg)) continue;
                ShizukuHelper.Result r = ShizukuHelper.exec("pm unsuspend " + pkg, 4000);
                if (r.ok) {
                    lines.add("[OK] Cairkan aplikasi: pm unsuspend " + pkg);
                } else {
                    remaining.add(pkg);
                    lines.add("[GAGAL] pm unsuspend " + pkg + ": " + r.summary());
                }
            }
            saveFrozen(prefs, remaining);
            return lines;
        }
    }

    // ==================== 17. PENDINGIN OTOMATIS (v2.16.0) ====================

    public static final class AutoCooler {
        public static final String TITLE = "Pendingin Otomatis";
        public static final String PREF_ENABLED = "auto_cooler_enabled";
        public static final String PREF_THRESHOLD_C = "auto_cooler_threshold_c";
        public static final String PREF_ACTIVE_STAGE = "auto_cooler_active_stage";
        public static final String PREF_SAVED_ORIG = "auto_cooler_saved_orig";
        public static final String PREF_ORIG_BRIGHT = "auto_cooler_orig_bright";
        public static final String PREF_ORIG_BRIGHT_MODE = "auto_cooler_orig_bright_mode";
        public static final String PREF_ORIG_PEAK_HZ = "auto_cooler_orig_peak_hz";
        public static final String PREF_ORIG_MIN_HZ = "auto_cooler_orig_min_hz";

        public static final int[] THRESHOLD_OPTIONS = { 40, 42, 44 };
        public static final int DEFAULT_THRESHOLD_C = 40;
        public static final float STAGE2_DELTA_C = 3.0f;
        public static final float STAGE3_TEMP_C = 45.0f;
        public static final float HYSTERESIS_C = 2.0f;

        public static final int STAGE_OFF = 0;
        public static final int STAGE_1 = 1;
        public static final int STAGE_2 = 2;
        public static final int STAGE_3 = 3;

        public static final String HONEST_NOTE =
            "Pendinginan perangkat lunak hanya mengurangi beban perangkat (kecerahan, refresh rate, aplikasi latar) "
            + "selama Game Mode aktif. Tidak bisa mendinginkan perangkat keras secara langsung dan tidak ada kendali kipas di HP ini. "
            + "Memakai histeresis turun 2°C agar pengaturan tidak naik-turun bergetar.";

        private static final Object LOCK = new Object();

        public static int clampThreshold(int thrC) {
            for (int opt : THRESHOLD_OPTIONS) {
                if (opt == thrC) return opt;
            }
            return DEFAULT_THRESHOLD_C;
        }

        /**
         * Evaluasi tahap pendinginan bertahap dengan histeresis turun 2°C:
         * - Naik langsung saat tempC melewati ambang tahap (Tahap 1: >= thr, Tahap 2: >= thr+3, Tahap 3: >= 45°C).
         * - Turun hanya bila tempC turun >= 2°C di bawah ambang tahap yang sedang aktif.
         */
        public static int evaluateStage(boolean enabled, boolean gameModeActive,
                                        int startThresholdC, int currentStage, float tempC) {
            if (!enabled || !gameModeActive || tempC < 0f) {
                return STAGE_OFF;
            }
            int thr1 = clampThreshold(startThresholdC);
            float thr2 = thr1 + STAGE2_DELTA_C;
            int cur = Math.max(STAGE_OFF, Math.min(STAGE_3, currentStage));

            int targetUp = STAGE_OFF;
            if (tempC >= STAGE3_TEMP_C) {
                targetUp = STAGE_3;
            } else if (tempC >= thr2) {
                targetUp = STAGE_2;
            } else if (tempC >= thr1) {
                targetUp = STAGE_1;
            }

            if (targetUp >= cur) {
                return targetUp;
            }

            // Histeresis turun 2°C per tahap
            int next = cur;
            if (next == STAGE_3) {
                if (tempC > (STAGE3_TEMP_C - HYSTERESIS_C)) return STAGE_3;
                next = (thr2 < STAGE3_TEMP_C) ? STAGE_2 : STAGE_1;
            }
            if (next == STAGE_2) {
                if (tempC > (thr2 - HYSTERESIS_C)) return STAGE_2;
                next = STAGE_1;
            }
            if (next == STAGE_1) {
                if (tempC > (thr1 - HYSTERESIS_C)) return STAGE_1;
                next = STAGE_OFF;
            }
            return next;
        }

        public static int computeCappedBrightness(int origBright, int stage) {
            int base = origBright > 0 ? Math.min(255, origBright) : 180;
            if (stage == STAGE_1) return Math.max(10, Math.round(base * 0.60f));
            if (stage >= STAGE_2) return Math.max(10, Math.round(base * 0.40f));
            return base;
        }

        /** Parse nilai setting refresh rate ("90.0") ke Hz bulat; 0 bila tidak dikenal. */
        public static int parseHzSetting(String raw) {
            if (raw == null) return 0;
            try {
                float v = Float.parseFloat(raw.trim());
                if (v <= 0f || v > 240f) return 0;
                return Math.round(v);
            } catch (Exception e) {
                return 0;
            }
        }

        public static int computeCappedHz(int origHz, int stage, boolean isFlash) {
            if (isFlash) return 60;
            int base = origHz > 0 ? origHz : 120;
            if (stage == STAGE_1) return Math.min(base, 90);
            if (stage >= STAGE_2) return Math.min(base, 60);
            return base;
        }

        public static String hudLineForStage(int stage) {
            if (stage == STAGE_1) return "Pendingin aktif tahap 1";
            if (stage == STAGE_2) return "Pendingin aktif tahap 2";
            if (stage >= STAGE_3) return "Pendingin tahap 3: suhu tinggi, istirahat dulu";
            return "";
        }

        public static String formatStatus(boolean enabled, int thresholdC, int activeStage, float tempC) {
            int thr = clampThreshold(thresholdC);
            String tStr = tempC >= 0f ? String.format(Locale.US, "%.1f°C", tempC) : "-";
            if (!enabled) return "Nonaktif | Ambang: " + thr + "°C | Suhu: " + tStr;
            if (activeStage == STAGE_OFF) {
                return "Siaga (mulai " + thr + "°C, histeresis 2°C) | Suhu: " + tStr;
            }
            return hudLineForStage(activeStage) + " | Ambang: " + thr + "°C | Suhu: " + tStr;
        }

        private static String readSystemSetting(Context ctx, String key) {
            try {
                String v = Settings.System.getString(ctx.getContentResolver(), key);
                if (v != null && !v.trim().isEmpty()) return v.trim();
            } catch (Exception ignored) {}
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result r = ShizukuHelper.exec("settings get system " + key, 2000);
                if (r.ok) return SystemBoost.normalizeSettingValue(r.out);
            }
            return SystemBoost.SENTINEL_DELETE;
        }

        private static boolean writeSystemSetting(Context ctx, String key, String value, List<String> lines, String label) {
            if (ShizukuHelper.isGranted()) {
                String cmd = SystemBoost.SENTINEL_DELETE.equals(value)
                    ? ("settings delete system " + key)
                    : ("settings put system " + key + " " + value);
                ShizukuHelper.Result r = ShizukuHelper.exec(cmd, 2500);
                if (r.ok) {
                    lines.add("[OK] Pendingin Otomatis: " + label + " -> " + value);
                    return true;
                }
                lines.add("[GAGAL] Pendingin Otomatis " + label + ": " + r.summary());
                return false;
            }
            if (Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)) {
                try {
                    if (SystemBoost.SENTINEL_DELETE.equals(value)) {
                        Settings.System.putString(ctx.getContentResolver(), key, null);
                    } else {
                        Settings.System.putString(ctx.getContentResolver(), key, value);
                    }
                    lines.add("[OK] Pendingin Otomatis: " + label + " -> " + value);
                    return true;
                } catch (Exception e) {
                    lines.add("[GAGAL] Pendingin Otomatis " + label + ": " + e.getMessage());
                    return false;
                }
            }
            lines.add("[GAGAL] Pendingin Otomatis " + label + ": butuh izin Ubah Pengaturan Sistem atau Shizuku.");
            return false;
        }

        private static boolean writeBrightness(Context ctx, int level, int mode, List<String> lines) {
            int clamped = Math.max(10, Math.min(255, level));
            if (Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(ctx)) {
                try {
                    Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, mode);
                    Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, clamped);
                    lines.add("[OK] Pendingin Otomatis: kecerahan -> " + clamped);
                    return true;
                } catch (Exception e) {
                    lines.add("[GAGAL] Pendingin Otomatis kecerahan: " + e.getMessage());
                }
            }
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result rm = ShizukuHelper.exec("settings put system screen_brightness_mode " + mode, 2000);
                ShizukuHelper.Result rb = ShizukuHelper.exec("settings put system screen_brightness " + clamped, 2000);
                if (rm.ok && rb.ok) {
                    lines.add("[OK] Pendingin Otomatis (Shizuku): kecerahan -> " + clamped);
                    return true;
                }
                lines.add("[GAGAL] Pendingin Otomatis kecerahan (Shizuku): " + rb.summary());
                return false;
            }
            lines.add("[GAGAL] Pendingin Otomatis kecerahan: butuh izin Ubah Pengaturan Sistem atau Shizuku.");
            return false;
        }

        /** Terapkan tahap pendinginan 1/2/3 secara sinkron di thread latar; tidak pernah memblokir game. */
        public static List<String> applyStageSync(Context ctx, int targetStage, float tempC,
                                                  String activeGamePkg, boolean isFlash) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            if (targetStage <= STAGE_OFF) {
                return restoreSync(ctx, "suhu kembali normal");
            }
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                int prevStage = prefs.getInt(PREF_ACTIVE_STAGE, STAGE_OFF);
                if (prevStage == targetStage) return lines;

                if (!prefs.getBoolean(PREF_SAVED_ORIG, false)) {
                    int origBright = 180;
                    int origMode = 0;
                    try {
                        origBright = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 180);
                        origMode = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                    } catch (Exception ignored) {}
                    String origPeak = readSystemSetting(ctx, "peak_refresh_rate");
                    String origMin = readSystemSetting(ctx, "min_refresh_rate");
                    prefs.edit()
                        .putBoolean(PREF_SAVED_ORIG, true)
                        .putInt(PREF_ORIG_BRIGHT, origBright)
                        .putInt(PREF_ORIG_BRIGHT_MODE, origMode)
                        .putString(PREF_ORIG_PEAK_HZ, origPeak)
                        .putString(PREF_ORIG_MIN_HZ, origMin)
                        .apply();
                }

                int origBright = prefs.getInt(PREF_ORIG_BRIGHT, 180);
                int capBright = computeCappedBrightness(origBright, targetStage);
                int origHz = parseHzSetting(prefs.getString(PREF_ORIG_PEAK_HZ, null));
                // Hz asli tidak dikenal: pakai cap paling aman 60 agar tidak pernah menaikkan refresh rate.
                int capHz = origHz > 0 ? computeCappedHz(origHz, targetStage, isFlash) : 60;

                lines.add("[INFO] Pendingin Otomatis masuk Tahap " + targetStage
                    + " (suhu " + String.format(Locale.US, "%.1f°C", tempC) + ").");
                boolean brightOk = writeBrightness(ctx, capBright, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL, lines);
                boolean peakOk = writeSystemSetting(ctx, "peak_refresh_rate", capHz + ".0", lines, "peak_refresh_rate");
                writeSystemSetting(ctx, "min_refresh_rate", Math.min(capHz, 60) + ".0", lines, "min_refresh_rate");

                // Tahap 2 & 3: hentikan aplikasi latar terberat bila naik ke >= tahap 2
                if (targetStage >= STAGE_2 && prevStage < STAGE_2) {
                    if (ShizukuHelper.isGranted()) {
                        SysStats.RamScanResult scan = SysStats.scanRunningRamApps(ctx, activeGamePkg, 3);
                        if (scan.apps.isEmpty()) {
                            lines.add("[INFO] Pendingin Tahap 2: tidak ada aplikasi latar berat yang aman dihentikan.");
                        } else {
                            for (SysStats.RamApp app : scan.apps) {
                                ShizukuHelper.Result r = ShizukuHelper.exec("am force-stop " + app.pkg, 3000);
                                if (r.ok) {
                                    lines.add("[OK] Pendingin Tahap 2: am force-stop " + app.pkg);
                                } else {
                                    lines.add("[GAGAL] Pendingin Tahap 2 force-stop " + app.pkg + ": " + r.summary());
                                }
                            }
                        }
                    } else {
                        lines.add("[INFO] Pendingin Tahap 2: hentikan aplikasi latar dilewati (Shizuku tidak aktif).");
                    }
                }

                // Tahap 3 (>= 45°C): pulihkan override thermal bagian D bila sedang aktif (idempoten, tanpa bentrok)
                if (targetStage >= STAGE_3) {
                    List<String> thLines = ThermalOverride.resetSync(ctx, "Pendingin Tahap 3 suhu >= 45°C");
                    lines.addAll(thLines);
                }

                prefs.edit().putInt(PREF_ACTIVE_STAGE, targetStage).apply();
                if (brightOk || peakOk || targetStage >= STAGE_3) {
                    postAutoCoolerNotification(ctx, targetStage, tempC);
                }
                return lines;
            }
        }

        /** Pulihkan nilai asli kecerahan dan refresh rate saat suhu normal, Stop Booster, keluar game, atau app ditutup. */
        public static List<String> restoreSync(Context ctx, String reason) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                boolean hadSaved = prefs.getBoolean(PREF_SAVED_ORIG, false);
                int prevStage = prefs.getInt(PREF_ACTIVE_STAGE, STAGE_OFF);
                if (!hadSaved && prevStage == STAGE_OFF) return lines;

                String tag = (reason != null && !reason.isEmpty()) ? (" (" + reason + ")") : "";
                boolean restoreOk = true;
                if (hadSaved) {
                    int origBright = prefs.getInt(PREF_ORIG_BRIGHT, 180);
                    int origMode = prefs.getInt(PREF_ORIG_BRIGHT_MODE, 0);
                    String origPeak = prefs.getString(PREF_ORIG_PEAK_HZ, SystemBoost.SENTINEL_DELETE);
                    String origMin = prefs.getString(PREF_ORIG_MIN_HZ, SystemBoost.SENTINEL_DELETE);

                    restoreOk = writeBrightness(ctx, origBright, origMode, lines);
                    restoreOk = writeSystemSetting(ctx, "peak_refresh_rate", origPeak, lines, "pulih peak_refresh_rate") && restoreOk;
                    restoreOk = writeSystemSetting(ctx, "min_refresh_rate", origMin, lines, "pulih min_refresh_rate") && restoreOk;
                }
                if (restoreOk) {
                    prefs.edit()
                        .putInt(PREF_ACTIVE_STAGE, STAGE_OFF)
                        .putBoolean(PREF_SAVED_ORIG, false)
                        .remove(PREF_ORIG_BRIGHT)
                        .remove(PREF_ORIG_BRIGHT_MODE)
                        .remove(PREF_ORIG_PEAK_HZ)
                        .remove(PREF_ORIG_MIN_HZ)
                        .apply();
                    lines.add("[OK] Pendingin Otomatis dipulihkan" + tag + ".");
                } else {
                    // Nilai asli dipertahankan agar pemulihan bisa dicoba lagi.
                    prefs.edit().putInt(PREF_ACTIVE_STAGE, STAGE_OFF).apply();
                    lines.add("[GAGAL] Pendingin Otomatis belum pulih sepenuhnya" + tag
                        + "; nilai asli disimpan untuk percobaan berikutnya.");
                }
                return lines;
            }
        }
    }

    public static void postAutoCoolerNotification(Context ctx, int stage, float tempC) {
        if (ctx == null || stage <= AutoCooler.STAGE_OFF) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                CH_COOLER, "Pendingin Otomatis LingXuan", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        int piFlags = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(ctx, 6, open, piFlags);

        String tStr = tempC >= 0f ? String.format(Locale.US, "%.1f°C", tempC) : "-";
        String title;
        String body;
        if (stage == AutoCooler.STAGE_1) {
            title = "Pendingin aktif tahap 1";
            body = "Suhu " + tStr + ": kecerahan dibatasi 60% dan refresh rate maks 90Hz untuk mengurangi panas.";
        } else if (stage == AutoCooler.STAGE_2) {
            title = "Pendingin aktif tahap 2";
            body = "Suhu " + tStr + ": kecerahan dibatasi 40%, refresh rate 60Hz, dan aplikasi latar berat dihentikan.";
        } else {
            title = "Peringatan suhu tinggi (" + tStr + ")";
            body = "Suhu mencapai 45°C atau lebih. Sebaiknya istirahatkan perangkat sejenak agar tidak kepanasan.";
        }
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(ctx, CH_COOLER)
            : new Notification.Builder(ctx);
        Notification notif = nb
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(new Notification.BigTextStyle().bigText(body))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build();
        try {
            nm.notify(NOTIF_COOLER_ID, notif);
        } catch (Exception ignored) {}
    }
}
