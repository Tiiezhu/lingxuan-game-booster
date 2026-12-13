package com.tiiezhu.gamebooster;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Riwayat notifikasi yang tiba saat Game Mode aktif (No. 37).
 * PRIVASI: hanya menyimpan nama aplikasi dan waktu kedatangan (maks 50 terakhir).
 * Tidak pernah membaca atau menyimpan isi pesan, judul, atau extras notifikasi.
 */
public class GameNotificationListener extends NotificationListenerService {

    private static final Object HISTORY_LOCK = new Object();

    public static final class Spec {
        public static final String TITLE = "Riwayat Notifikasi Diblokir";
        public static final String BTN_OPEN_SETTINGS = "Buka Pengaturan Akses Notifikasi";
        public static final String BTN_CLEAR = "Hapus Riwayat";
        public static final int MAX_ENTRIES = 50;
        public static final String PREF_HISTORY = "blocked_notif_history_v1";
        public static final String HONEST_NOTE =
            "Mencatat nama aplikasi dan waktu notifikasi yang tiba saat Game Mode aktif (maks 50 terakhir). "
            + "Isi pesan tidak dibaca atau disimpan. Nama paket aplikasi juga dicatat hanya untuk mencocokkan Filter Notifikasi (No. 101). "
            + "Notifikasi tetap tampil normal karena DND tidak lagi dipakai oleh Game Mode.";
        public static final String EMPTY_NO_PERMISSION =
            "Izin Akses Notifikasi belum aktif. Aktifkan lewat tombol pengaturan di bawah untuk mencatat notifikasi saat Game Mode aktif.";
        public static final String EMPTY_NO_DATA =
            "Belum ada notifikasi yang tercatat selama Game Mode aktif.";

        public static final class Entry {
            public final String appName;
            public final long timeMs;
            public final String pkg;

            public Entry(String appName, long timeMs) {
                this(appName, timeMs, "");
            }

            public Entry(String appName, long timeMs, String pkg) {
                this.appName = sanitizeAppName(appName);
                this.timeMs = Math.max(0L, timeMs);
                this.pkg = sanitizePkg(pkg);
            }
        }

        public static String sanitizePkg(String raw) {
            if (raw == null) return "";
            String s = raw.trim();
            return SysStats.isSafePackageName(s) ? s : "";
        }

        public static String sanitizeAppName(String raw) {
            if (raw == null) return "Aplikasi";
            String clean = raw.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').replace('|', ' ').trim();
            if (clean.isEmpty()) return "Aplikasi";
            if (clean.length() > 60) clean = clean.substring(0, 60).trim();
            return clean.isEmpty() ? "Aplikasi" : clean;
        }

        public static List<Entry> addEntry(List<Entry> current, String appName, long timeMs) {
            return addEntry(current, appName, timeMs, "");
        }

        public static List<Entry> addEntry(List<Entry> current, String appName, long timeMs, String pkg) {
            List<Entry> out = new ArrayList<Entry>();
            out.add(new Entry(appName, timeMs, pkg));
            if (current != null) {
                for (int i = 0; i < current.size() && out.size() < MAX_ENTRIES; i++) {
                    Entry e = current.get(i);
                    if (e != null) out.add(e);
                }
            }
            return out;
        }

        public static String serialize(List<Entry> entries) {
            if (entries == null || entries.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            int count = Math.min(entries.size(), MAX_ENTRIES);
            for (int i = 0; i < count; i++) {
                Entry e = entries.get(i);
                if (e == null) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(e.timeMs).append('|').append(sanitizeAppName(e.appName));
                if (e.pkg != null && !e.pkg.isEmpty()) sb.append('|').append(e.pkg);
            }
            return sb.toString();
        }

        public static List<Entry> parse(String raw) {
            List<Entry> out = new ArrayList<Entry>();
            if (raw == null || raw.trim().isEmpty()) return out;
            String[] lines = raw.split("\n");
            for (String line : lines) {
                if (out.size() >= MAX_ENTRIES) break;
                if (line == null) continue;
                int sep = line.indexOf('|');
                if (sep <= 0 || sep >= line.length() - 1) continue;
                try {
                    long ts = Long.parseLong(line.substring(0, sep).trim());
                    String rest = line.substring(sep + 1);
                    int sep2 = rest.indexOf('|');
                    String name = sep2 < 0 ? rest : rest.substring(0, sep2);
                    String pkg = sep2 < 0 ? "" : rest.substring(sep2 + 1);
                    out.add(new Entry(name, ts, pkg));
                } catch (NumberFormatException ignored) {}
            }
            return out;
        }

        public static String formatEntry(Entry e) {
            return formatEntry(e, TimeZone.getDefault());
        }

        public static String formatEntry(Entry e, TimeZone tz) {
            if (e == null) return "-";
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.US);
            if (tz != null) sdf.setTimeZone(tz);
            return sdf.format(new Date(e.timeMs)) + " · " + e.appName;
        }
    }

    // Filter notifikasi (No. 101): aplikasi yang diizinkan tampil di panel in-game
    // saat Game Mode aktif. Logika murni agar dapat diuji SelfCheck.
    public static final class NotifFilter {
        public static final String TITLE = "Filter Notifikasi";
        public static final String PREF_ENABLED = "notif_filter_enabled";
        public static final String PREF_ALLOWED_PKGS = "notif_filter_allowed_pkgs";
        public static final String PREF_LAST_ALLOWED_APP = "notif_filter_last_app";
        public static final String PREF_LAST_ALLOWED_MS = "notif_filter_last_ms";
        public static final String HONEST_NOTE =
            "Pilih aplikasi yang notifikasinya ingin dicatat di panel in-game dan badge HUD saat Game Mode aktif. "
            + "Notifikasi kini tampil normal (tidak lagi disembunyikan DND); filter hanya mencatat aplikasi yang diizinkan yang masuk saat bermain.";
        public static final String EMPTY_ALLOWED =
            "Belum ada aplikasi yang diizinkan. Pilih aplikasi di bawah agar notifikasinya tampil di panel saat main.";
        public static final String EMPTY_NO_ENTRY =
            "Belum ada notifikasi dari aplikasi yang diizinkan selama Game Mode aktif.";
        public static final String PANEL_TITLE = "Notifikasi Masuk (Filter)";
        public static final String PANEL_NOTE =
            "Hanya aplikasi yang diizinkan di Pengaturan yang tampil di sini. Isi notifikasi tidak pernah dibaca atau disimpan.";

        public static boolean isAllowed(String pkg, java.util.Set<String> allowed) {
            if (pkg == null || pkg.isEmpty() || allowed == null) return false;
            return allowed.contains(pkg);
        }

        /** Hanya entri dari aplikasi yang diizinkan (paket dikenal); entri lama tanpa paket tidak ikut. */
        public static List<Spec.Entry> filterEntries(List<Spec.Entry> entries, java.util.Set<String> allowed) {
            List<Spec.Entry> out = new ArrayList<Spec.Entry>();
            if (entries == null || allowed == null || allowed.isEmpty()) return out;
            for (Spec.Entry e : entries) {
                if (e != null && e.pkg != null && !e.pkg.isEmpty() && allowed.contains(e.pkg)) out.add(e);
            }
            return out;
        }

        /** Hapus entri yang lebih tua dari cutoffMs; kembalikan daftar yang tersisa. */
        public static List<Spec.Entry> pruneOlderThan(List<Spec.Entry> entries, long cutoffMs) {
            List<Spec.Entry> out = new ArrayList<Spec.Entry>();
            if (entries == null) return out;
            for (Spec.Entry e : entries) {
                if (e != null && e.timeMs >= cutoffMs) out.add(e);
            }
            return out;
        }

        public static int countOlderThan(List<Spec.Entry> entries, long cutoffMs) {
            if (entries == null) return 0;
            int n = 0;
            for (Spec.Entry e : entries) {
                if (e != null && e.timeMs < cutoffMs) n++;
            }
            return n;
        }

        public static String formatAllowedSummary(int count) {
            if (count <= 0) return "Diizinkan: belum ada aplikasi";
            if (count == 1) return "Diizinkan: 1 aplikasi";
            return "Diizinkan: " + count + " aplikasi";
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();
        if (pkg == null || pkg.isEmpty() || pkg.equals(getPackageName())) return;
        if (sbn.isOngoing()) return;

        SharedPreferences prefs = getSharedPreferences("gamebooster", MODE_PRIVATE);
        boolean gmActive = prefs.getBoolean("gm_active", false);
        if (!gmActive) return;

        // Privasi ketat: hanya baca label aplikasi dan timestamp, jangan pernah membaca isi/extras notifikasi.
        String appName = resolveAppLabel(this, pkg);
        long postTime = sbn.getPostTime() > 0L ? sbn.getPostTime() : System.currentTimeMillis();
        recordEntry(this, appName, pkg, postTime);

        // v2.15.0 (No. 101): badge HUD/panel untuk aplikasi yang diizinkan filter.
        if (prefs.getBoolean(NotifFilter.PREF_ENABLED, true)) {
            java.util.Set<String> allowed = prefs.getStringSet(NotifFilter.PREF_ALLOWED_PKGS, null);
            if (NotifFilter.isAllowed(pkg, allowed)) {
                prefs.edit()
                    .putString(NotifFilter.PREF_LAST_ALLOWED_APP, appName)
                    .putLong(NotifFilter.PREF_LAST_ALLOWED_MS, postTime)
                    .apply();
            }
        }
    }

    private static String resolveAppLabel(Context ctx, String pkg) {
        try {
            PackageManager pm = ctx.getPackageManager();
            if (pm != null) {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                CharSequence cs = pm.getApplicationLabel(ai);
                if (cs != null && cs.length() > 0) return Spec.sanitizeAppName(cs.toString());
            }
        } catch (Throwable ignored) {}
        return Spec.sanitizeAppName(pkg);
    }

    public static void recordEntry(Context ctx, String appName, long timeMs) {
        recordEntry(ctx, appName, "", timeMs);
    }

    public static void recordEntry(Context ctx, String appName, String pkg, long timeMs) {
        if (ctx == null) return;
        synchronized (HISTORY_LOCK) {
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            List<Spec.Entry> cur = Spec.parse(prefs.getString(Spec.PREF_HISTORY, ""));
            List<Spec.Entry> next = Spec.addEntry(cur, appName, timeMs, pkg);
            prefs.edit().putString(Spec.PREF_HISTORY, Spec.serialize(next)).apply();
        }
    }

    public static List<Spec.Entry> loadHistory(Context ctx) {
        if (ctx == null) return new ArrayList<Spec.Entry>();
        synchronized (HISTORY_LOCK) {
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            return Spec.parse(prefs.getString(Spec.PREF_HISTORY, ""));
        }
    }

    public static void clearHistory(Context ctx) {
        if (ctx == null) return;
        synchronized (HISTORY_LOCK) {
            SharedPreferences prefs = ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE);
            prefs.edit().remove(Spec.PREF_HISTORY).apply();
        }
    }

    public static boolean isAccessGranted(Context ctx) {
        if (ctx == null) return false;
        try {
            String flat = Settings.Secure.getString(ctx.getContentResolver(), "enabled_notification_listeners");
            if (flat == null || flat.isEmpty()) return false;
            ComponentName cn = new ComponentName(ctx, GameNotificationListener.class);
            String full = cn.flattenToString();
            String shortName = cn.flattenToShortString();
            String[] parts = flat.split(":");
            for (String part : parts) {
                if (full.equals(part) || shortName.equals(part)) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
