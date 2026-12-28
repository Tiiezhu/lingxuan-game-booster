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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Helper otomatisasi inti: DataSaver, AppPolicy, SystemBoost, CrashRecovery,
 * ThermalOverride, BloatwareFreeze, dan AutoCooler.
 */
public final class Automation {

    private static final String CH_COOLER = "lingxuan_auto_cooler";
    private static final int NOTIF_COOLER_ID = 106;

    private Automation() {}

    // Penghemat Data saat main (manual)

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

    // Daftar app selalu ditutup dan dilindungi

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

    // Boost Sistem via Shizuku (uid 2000 non-root, simpan & pulihkan nilai asli)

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

    // Pulihkan otomatis bila game crash / keluar tiba-tiba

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

    // Nonaktifkan Batas Thermal (Shizuku)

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

    // Bekukan aplikasi bawaan (Shizuku): manual + otomatis saat mulai main

    public static final class BloatwareFreeze {
        public static final String TITLE = "Bekukan Aplikasi Bawaan (Shizuku)";
        public static final String AUTO_FREEZE_TITLE = "Bekukan Aplikasi Saat Mulai Main";
        public static final String PREF_FROZEN_PKGS = "frozen_bloat_pkgs";
        public static final String PREF_AUTO_FREEZE_ENABLED = "auto_freeze_before_play";
        public static final String PREF_AUTO_FREEZE_SELECTED = "auto_freeze_selected_pkgs";
        public static final String PREF_AUTO_FROZEN_SESSION = "auto_frozen_session_pkgs";
        public static final boolean DEFAULT_AUTO_FREEZE_ENABLED = true;
        public static final String HONEST_NOTE =
            "Hanya menampilkan aplikasi bawaan/promosi aman dari daftar kurasi yang benar-benar terpasang di HP ini. "
            + "Aplikasi yang dipilih dapat dibekukan otomatis (pm suspend) saat Main + Boost dan dicairkan otomatis "
            + "(pm unsuspend) saat Stop Booster atau Game Mode dimatikan. "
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
            // Aplikasi bawaan promosi & duplikat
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

        public static boolean isAutoFreezeEnabled(SharedPreferences prefs) {
            return prefs == null || prefs.getBoolean(PREF_AUTO_FREEZE_ENABLED, DEFAULT_AUTO_FREEZE_ENABLED);
        }

        public static Set<String> loadAutoFreezeSelected(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_AUTO_FREEZE_SELECTED, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }

        public static void saveAutoFreezeSelected(SharedPreferences prefs, Set<String> selected) {
            if (prefs == null) return;
            Set<String> clean = new HashSet<String>();
            if (selected != null) {
                for (String pkg : selected) {
                    if (isSafeToFreeze(pkg)) clean.add(pkg);
                }
            }
            prefs.edit().putStringSet(PREF_AUTO_FREEZE_SELECTED, clean).apply();
        }

        public static Set<String> loadAutoFrozenSession(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_AUTO_FROZEN_SESSION, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }

        private static void saveAutoFrozenSession(SharedPreferences prefs, Set<String> session) {
            if (prefs == null) return;
            prefs.edit().putStringSet(PREF_AUTO_FROZEN_SESSION, new HashSet<String>(session)).apply();
        }

        public static boolean hasAutoFrozenSession(Context ctx) {
            if (ctx == null) return false;
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            return !loadAutoFrozenSession(prefs).isEmpty();
        }

        /**
         * Saring kandidat pembekuan otomatis murni Java (dapat diuji SelfCheck):
         * hormati pilihan user + daftar beku tersimpan, dan tolak keras paket kritis,
         * launcher, game target, daftar lindungi, Shizuku, app sendiri, dan nama paket tidak aman.
         */
        public static List<String> filterSafeAutoFreezeTargets(Set<String> selectedPkgs,
                                                               Set<String> savedFrozenPkgs,
                                                               String selfPkg,
                                                               String targetGamePkg,
                                                               Set<String> protectedPkgs,
                                                               Set<String> launcherPkgs) {
            Set<String> merged = new HashSet<String>();
            if (selectedPkgs != null) merged.addAll(selectedPkgs);
            if (savedFrozenPkgs != null) merged.addAll(savedFrozenPkgs);
            List<String> out = new ArrayList<String>();
            for (String pkg : merged) {
                if (!isSafeToFreeze(pkg)) continue;
                if (selfPkg != null && pkg.equals(selfPkg)) continue;
                if (ShizukuHelper.MANAGER_PKG.equals(pkg)) continue;
                if (targetGamePkg != null && !targetGamePkg.isEmpty() && pkg.equals(targetGamePkg)) continue;
                if (AppPolicy.isProtected(pkg, protectedPkgs)) continue;
                if (launcherPkgs != null && launcherPkgs.contains(pkg)) continue;
                out.add(pkg);
            }
            Collections.sort(out);
            return out;
        }

        private static final Object AUTO_FREEZE_LOCK = new Object();

        /**
         * Bekukan otomatis daftar aplikasi bawaan kurasi pilihan user via Shizuku sebelum game dibuka.
         * Menjalankan di thread pemanggil (harus thread latar), timeout per perintah 4000ms.
         */
        public static List<String> autoFreezeBeforePlaySync(Context ctx, String targetGamePkg) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (AUTO_FREEZE_LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                if (!isAutoFreezeEnabled(prefs)) {
                    lines.add("[INFO] Pembekuan otomatis: nonaktif, dilewati.");
                    return lines;
                }
                if (!ShizukuHelper.isGranted()) {
                    lines.add("[INFO] Pembekuan otomatis: Shizuku tidak aktif, dilewati (game tetap dibuka).");
                    return lines;
                }
                Set<String> selected = loadAutoFreezeSelected(prefs);
                Set<String> savedFrozen = loadFrozen(prefs);
                Set<String> protectedPkgs = AppPolicy.loadProtected(prefs);
                Set<String> launchers = SysStats.resolveLauncherPackages(ctx);
                List<String> targets = filterSafeAutoFreezeTargets(
                    selected, savedFrozen, ctx.getPackageName(), targetGamePkg, protectedPkgs, launchers);
                if (targets.isEmpty()) {
                    lines.add("[INFO] Pembekuan otomatis: belum ada aplikasi bawaan kurasi yang dipilih di kartu Bekukan, dilewati.");
                    return lines;
                }
                PackageManager pm = ctx.getPackageManager();
                Set<String> frozenNow = loadFrozen(prefs);
                Set<String> sessionFrozen = loadAutoFrozenSession(prefs);
                int okCount = 0;
                int failCount = 0;
                for (String pkg : targets) {
                    if (!isSafeToFreeze(pkg)) continue;
                    try {
                        ApplicationInfo ai = pm != null ? pm.getApplicationInfo(pkg, 0) : null;
                        if (ai == null || !isPreinstalled(ai.flags)) {
                            lines.add("[INFO] Pembekuan otomatis lewati " + pkg + ": bukan aplikasi bawaan terpasang.");
                            continue;
                        }
                    } catch (Exception e) {
                        lines.add("[INFO] Pembekuan otomatis lewati " + pkg + ": paket tidak ditemukan.");
                        continue;
                    }
                    ShizukuHelper.Result r = ShizukuHelper.exec("pm suspend " + pkg, 4000);
                    if (r.ok) {
                        okCount++;
                        frozenNow.add(pkg);
                        sessionFrozen.add(pkg);
                        lines.add("[OK] Pembekuan otomatis: pm suspend " + pkg);
                    } else {
                        failCount++;
                        lines.add("[GAGAL] Pembekuan otomatis pm suspend " + pkg + ": " + r.summary());
                    }
                }
                saveFrozen(prefs, frozenNow);
                saveAutoFrozenSession(prefs, sessionFrozen);
                lines.add("[INFO] Ringkasan pembekuan otomatis: " + okCount + " dibekukan, " + failCount + " gagal.");
                return lines;
            }
        }

        /** Cairkan otomatis aplikasi yang dibekukan untuk sesi main saat Stop Booster / Game Mode mati. */
        public static List<String> autoUnfreezeOnStopSync(Context ctx, String reason) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            synchronized (AUTO_FREEZE_LOCK) {
                SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
                Set<String> sessionFrozen = loadAutoFrozenSession(prefs);
                if (sessionFrozen.isEmpty()) return lines;
                String tag = (reason != null && !reason.isEmpty()) ? (" (" + reason + ")") : "";
                if (!ShizukuHelper.isGranted()) {
                    lines.add("[GAGAL] Pencairan otomatis" + tag + ": Shizuku tidak aktif, aplikasi beku belum bisa dicairkan.");
                    return lines;
                }
                Set<String> allFrozen = loadFrozen(prefs);
                Set<String> remainingSession = new HashSet<String>();
                for (String pkg : sessionFrozen) {
                    if (!SysStats.isSafePackageName(pkg) || isCriticalPackage(pkg)) continue;
                    ShizukuHelper.Result r = ShizukuHelper.exec("pm unsuspend " + pkg, 4000);
                    if (r.ok) {
                        allFrozen.remove(pkg);
                        lines.add("[OK] Pencairan otomatis" + tag + ": pm unsuspend " + pkg);
                    } else {
                        remainingSession.add(pkg);
                        lines.add("[GAGAL] Pencairan otomatis" + tag + " pm unsuspend " + pkg + ": " + r.summary());
                    }
                }
                saveFrozen(prefs, allFrozen);
                saveAutoFrozenSession(prefs, remainingSession);
                return lines;
            }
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
                Set<String> sessionFrozen = loadAutoFrozenSession(prefs);
                if (sessionFrozen.remove(pkg)) {
                    saveAutoFrozenSession(prefs, sessionFrozen);
                }
                return "[OK] Cairkan aplikasi: pm unsuspend " + pkg;
            }
            return "[GAGAL] pm unsuspend " + pkg + ": " + r.summary();
        }

        public static List<String> unsuspendAllSync(Context ctx) {
            List<String> lines = new ArrayList<String>();
            if (ctx == null) return lines;
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            Set<String> frozen = loadFrozen(prefs);
            frozen.addAll(loadAutoFrozenSession(prefs));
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
            saveAutoFrozenSession(prefs, remaining);
            return lines;
        }
    }

    // Pendingin Otomatis (refresh rate, force-stop latar, dan peringatan suhu)

    public static final class AutoCooler {
        public static final String TITLE = "Pendingin Otomatis";
        public static final String PREF_ENABLED = "auto_cooler_enabled";
        public static final String PREF_THRESHOLD_C = "auto_cooler_threshold_c";
        public static final String PREF_ACTIVE_STAGE = "auto_cooler_active_stage";
        public static final String PREF_SAVED_ORIG = "auto_cooler_saved_orig";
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
            "Pendinginan perangkat lunak hanya mengurangi beban perangkat (refresh rate, aplikasi latar, dan peringatan suhu) "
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

        public static boolean isAllowedRefreshKey(String key) {
            return "peak_refresh_rate".equals(key) || "min_refresh_rate".equals(key);
        }

        public static boolean isSafeRefreshValue(String value) {
            if (SystemBoost.SENTINEL_DELETE.equals(value)) return true;
            if (value == null || value.isEmpty() || value.length() > 16) return false;
            if (!SystemBoost.isSafeSettingValue(value)) return false;
            return parseHzSetting(value) > 0;
        }

        public static String buildSystemSettingCmd(String key, String value) {
            if (!isAllowedRefreshKey(key) || !isSafeRefreshValue(value)) return null;
            return SystemBoost.SENTINEL_DELETE.equals(value)
                ? ("settings delete system " + key)
                : ("settings put system " + key + " " + value);
        }

        private static String readSystemSetting(Context ctx, String key) {
            if (!isAllowedRefreshKey(key)) return SystemBoost.SENTINEL_DELETE;
            try {
                String v = Settings.System.getString(ctx.getContentResolver(), key);
                if (v != null && !v.trim().isEmpty()) {
                    String norm = v.trim();
                    if (isSafeRefreshValue(norm)) return norm;
                }
            } catch (Exception ignored) {}
            if (ShizukuHelper.isGranted()) {
                ShizukuHelper.Result r = ShizukuHelper.exec("settings get system " + key, 2000);
                if (r.ok) {
                    String norm = SystemBoost.normalizeSettingValue(r.out);
                    if (isSafeRefreshValue(norm)) return norm;
                }
            }
            return SystemBoost.SENTINEL_DELETE;
        }

        private static boolean writeSystemSetting(Context ctx, String key, String value, List<String> lines, String label) {
            String cmd = buildSystemSettingCmd(key, value);
            if (cmd == null) {
                lines.add("[GAGAL] Pendingin Otomatis " + label + ": nilai pengaturan tidak valid.");
                return false;
            }
            if (ShizukuHelper.isGranted()) {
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
                    String origPeak = readSystemSetting(ctx, "peak_refresh_rate");
                    String origMin = readSystemSetting(ctx, "min_refresh_rate");
                    prefs.edit()
                        .putBoolean(PREF_SAVED_ORIG, true)
                        .putString(PREF_ORIG_PEAK_HZ, origPeak)
                        .putString(PREF_ORIG_MIN_HZ, origMin)
                        .apply();
                }

                int origHz = parseHzSetting(prefs.getString(PREF_ORIG_PEAK_HZ, null));
                // Hz asli tidak dikenal: pakai cap paling aman 60 agar tidak pernah menaikkan refresh rate.
                int capHz = origHz > 0 ? computeCappedHz(origHz, targetStage, isFlash) : 60;

                lines.add("[INFO] Pendingin Otomatis masuk Tahap " + targetStage
                    + " (suhu " + String.format(Locale.US, "%.1f°C", tempC) + ").");
                boolean peakOk = writeSystemSetting(ctx, "peak_refresh_rate", capHz + ".0", lines, "peak_refresh_rate");
                writeSystemSetting(ctx, "min_refresh_rate", Math.min(capHz, 60) + ".0", lines, "min_refresh_rate");

                // Tahap 2 & 3: hentikan aplikasi latar terberat bila naik ke >= tahap 2
                if (targetStage >= STAGE_2 && prevStage < STAGE_2) {
                    if (ShizukuHelper.isGranted()) {
                        SysStats.RamScanResult scan = SysStats.scanRunningRamApps(ctx, activeGamePkg, 3);
                        if (scan.apps.isEmpty()) {
                            lines.add("[INFO] Pendingin Tahap 2: tidak ada aplikasi latar berat yang aman dihentikan.");
                        } else {
                            Set<String> protectedPkgs = AppPolicy.loadProtected(prefs);
                            String selfPkg = ctx.getPackageName();
                            for (SysStats.RamApp app : scan.apps) {
                                if (!AppPolicy.canStopApp(app.pkg, selfPkg, activeGamePkg, protectedPkgs)) continue;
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

                // Tahap 3 (>= 45°C): pulihkan override thermal bila sedang aktif
                if (targetStage >= STAGE_3) {
                    List<String> thLines = ThermalOverride.resetSync(ctx, "Pendingin Tahap 3 suhu >= 45°C");
                    lines.addAll(thLines);
                }

                prefs.edit().putInt(PREF_ACTIVE_STAGE, targetStage).apply();
                if (peakOk || targetStage >= STAGE_3) {
                    postAutoCoolerNotification(ctx, targetStage, tempC);
                }
                return lines;
            }
        }

        /** Pulihkan nilai asli refresh rate saat suhu normal, Stop Booster, keluar game, atau app ditutup. */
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
                    String origPeak = prefs.getString(PREF_ORIG_PEAK_HZ, SystemBoost.SENTINEL_DELETE);
                    String origMin = prefs.getString(PREF_ORIG_MIN_HZ, SystemBoost.SENTINEL_DELETE);

                    restoreOk = writeSystemSetting(ctx, "peak_refresh_rate", origPeak, lines, "pulih peak_refresh_rate");
                    restoreOk = writeSystemSetting(ctx, "min_refresh_rate", origMin, lines, "pulih min_refresh_rate") && restoreOk;
                }
                if (restoreOk) {
                    prefs.edit()
                        .putInt(PREF_ACTIVE_STAGE, STAGE_OFF)
                        .putBoolean(PREF_SAVED_ORIG, false)
                        .remove(PREF_ORIG_PEAK_HZ)
                        .remove(PREF_ORIG_MIN_HZ)
                        .apply();
                    lines.add("[OK] Pendingin Otomatis dipulihkan" + tag + ".");
                } else {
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
            body = "Suhu " + tStr + ": refresh rate dibatasi maks 90Hz untuk mengurangi panas.";
        } else if (stage == AutoCooler.STAGE_2) {
            title = "Pendingin aktif tahap 2";
            body = "Suhu " + tStr + ": refresh rate dibatasi 60Hz dan aplikasi latar berat dihentikan.";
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
