package com.tiiezhu.gamebooster;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/**
 * Statistik & lanjutan v2.5.0 (No. 17, 26, 27, 30, 21, 40):
 * Logika murni Java + konstanta preferensi agar dapat diverifikasi langsung di SelfCheck.
 * Render gambar statistik (Canvas/Bitmap) tetap di MainActivity karena butuh runtime Android.
 */
public final class GameStats {

    private GameStats() {}

    // ==================== SESI & STATISTIK GAME (No. 26) ====================

    /** Waktu mulai sesi aktif (epoch ms). 0 = tidak ada sesi berjalan. */
    public static final String PREF_SESSION_START_MS = "session_start_ms";
    public static final String PREF_SESSION_PKG = "session_pkg";
    public static final String PREF_SESSION_PROFILE = "session_profile";
    /** Ringkasan sesi terakhir (satu baris, untuk kartu Statistik & bagikan). */
    public static final String PREF_LAST_SESSION_SUMMARY = "last_session_summary";
    /** Rekor sesi untuk Pencapaian (No. 111) + tanggal ringkasan untuk pruning (No. 124). */
    public static final String PREF_BEST_AVG_FPS = "stats_best_avg_fps";
    public static final String PREF_LONGEST_SESSION_MS = "stats_longest_session_ms";
    public static final String PREF_LAST_SESSION_MS = "last_session_summary_ms";

    public static String statsMinutesKey(String pkg) {
        return "stats_min_" + pkg;
    }

    public static String statsSessionsKey(String pkg) {
        return "stats_sessions_" + pkg;
    }

    /** Format durasi: "45 dtk" / "12 mnt" / "1j 23m". */
    public static String formatDuration(long durationMs) {
        if (durationMs < 0) durationMs = 0;
        long sec = durationMs / 1000;
        if (sec < 60) return sec + " dtk";
        long min = sec / 60;
        if (min < 60) return min + " mnt";
        long h = min / 60;
        long m = min % 60;
        return h + "j " + m + "m";
    }

    /** Satu baris ringkasan sesi, dipakai kartu Statistik dan teks bagikan. */
    public static String buildSessionSummary(String gameName, String profileLabel, long durationMs,
                                             int avgFps, float maxTempC) {
        String fpsPart = avgFps >= 0 ? (avgFps + " FPS rata-rata") : "FPS tidak tercatat";
        String tempPart = maxTempC >= 0f
            ? String.format(Locale.US, "suhu maks %.1f°C", maxTempC) : "suhu tidak tercatat";
        return gameName + " • " + profileLabel + " • " + formatDuration(durationMs)
            + " • " + fpsPart + " • " + tempPart;
    }

    /** Baris total per game, diurutkan dari input (pemanggil sudah mengurutkan). */
    public static String formatTotalsLine(String gameName, long totalMinutes, int sessions) {
        String hours;
        if (totalMinutes < 60) {
            hours = totalMinutes + " mnt";
        } else {
            hours = (totalMinutes / 60) + "j " + (totalMinutes % 60) + "m";
        }
        return gameName + ": " + hours + " (" + sessions + " sesi)";
    }

    /** Teks yang digambar ke gambar bagikan + dikirim sebagai teks pendamping. */
    public static List<String> buildShareLines(String lastSessionSummary, List<String> topTotals,
                                               long totalMinutesAll, int totalSessionsAll) {
        List<String> lines = new ArrayList<String>();
        lines.add("LingXuan — Statistik Sesi");
        lines.add("");
        lines.add("Sesi terakhir:");
        lines.add(lastSessionSummary != null && !lastSessionSummary.isEmpty()
            ? lastSessionSummary : "Belum ada sesi tercatat — main dulu satu game.");
        lines.add("");
        lines.add("Game paling sering dimainkan:");
        if (topTotals == null || topTotals.isEmpty()) {
            lines.add("Belum ada data.");
        } else {
            for (String t : topTotals) lines.add(t);
        }
        lines.add("");
        lines.add("Total: " + formatDuration(totalMinutesAll * 60_000L) + " • " + totalSessionsAll + " sesi");
        lines.add("created by Tiiezhu");
        return lines;
    }

    // ==================== GRAFIK PING (No. 17) ====================

    /** Riwayat ping 30 sampel terakhir (1 sampel per ~3 detik dari dashboard). */
    public static final class PingHistory {
        public static final int CAPACITY = 30;
        public static final int MAX_MS = 200;
        private final int[] buf = new int[CAPACITY];
        private int count = 0;
        private int writeIdx = 0;

        public synchronized void push(int ms) {
            if (ms < 0) return;
            buf[writeIdx] = Math.min(MAX_MS, ms);
            writeIdx = (writeIdx + 1) % CAPACITY;
            if (count < CAPACITY) count++;
        }

        public synchronized int size() {
            return count;
        }

        public synchronized int last() {
            if (count == 0) return -1;
            return buf[(writeIdx - 1 + CAPACITY) % CAPACITY];
        }

        public synchronized double avg() {
            if (count == 0) return -1;
            long sum = 0;
            for (int i = 0; i < count; i++) sum += buf[i];
            return sum / (double) count;
        }

        public synchronized int max() {
            if (count == 0) return -1;
            int m = 0;
            for (int i = 0; i < count; i++) m = Math.max(m, buf[i]);
            return m;
        }

        public static String formatStatus(int lastMs, double avgMs, int maxMs, int samples) {
            if (samples <= 0 || lastMs < 0) return "Belum ada sampel ping — main atau tunggu dashboard mengukur.";
            String avgStr = avgMs >= 0 ? String.valueOf(Math.round(avgMs)) : "-";
            return "Ping: " + lastMs + " ms • rata-rata " + avgStr + " ms • maks " + maxMs
                + " ms (" + samples + " sampel)";
        }
    }

    // ==================== MODE TURNAMEN (No. 30) ====================

    public static final class Tournament {
        public static final String TITLE = "Mode Turnamen";
        public static final String PREF_ACTIVE = "tournament_active";
        public static final String PREF_END_MS = "tournament_end_ms";
        public static final String PREF_PREV_PROFILE = "tournament_prev_profile";

        /** Durasi yang bisa dipilih (menit). */
        public static final int[] DURATION_OPTIONS_MIN = { 60, 120, 180 };
        public static final int DEFAULT_DURATION_MIN = 60;

        public static final String HONEST_NOTE =
            "Performa maksimal (profil Kompetisi), notifikasi mati (Game Mode), "
            + "dan tombol Profil + Game Mode terkunci sampai turnamen selesai. "
            + "Stop Booster mengakhiri turnamen lebih awal.";

        public static boolean isActive(long endMs, long nowMs) {
            return endMs > 0 && nowMs < endMs;
        }

        /** Sisa waktu: "45 mnt" / "1j 23m". */
        public static String formatRemaining(long endMs, long nowMs) {
            long remain = endMs - nowMs;
            if (remain <= 0) return "0 mnt";
            return formatDuration(remain);
        }

        public static int clampDurationMin(int min) {
            for (int opt : DURATION_OPTIONS_MIN) {
                if (opt == min) return opt;
            }
            return DEFAULT_DURATION_MIN;
        }
    }

    // ==================== DPI PER GAME (No. 21) ====================

    public static final class DpiPerGame {
        public static final String TITLE = "DPI per Game";
        public static final String PREF_OVERRIDE_ACTIVE = "dpi_override_active";
        public static final String PREF_ORIG_DENSITY = "dpi_orig_density";
        public static final String PREF_OVERRIDE_PKG = "dpi_override_pkg";
        public static final String PREF_OVERRIDE_DPI = "dpi_override_value";

        /** 0 = pakai DPI asli HP. */
        public static final int[] DPI_OPTIONS = { 0, 320, 360, 400, 440, 480 };
        public static final int MIN_DPI = 160;
        public static final int MAX_DPI = 640;

        public static final String HONEST_NOTE =
            "Kerapatan layar (DPI) diubah via Shizuku sebelum game dibuka dan dipulihkan "
            + "otomatis saat Stop Booster / game keluar / app ditutup. Butuh Shizuku aktif.";

        public static String prefKey(String pkg) {
            return "dpi_game_" + pkg;
        }

        public static int loadDpi(SharedPreferences prefs, String pkg) {
            if (prefs == null || pkg == null) return 0;
            return clampDpi(prefs.getInt(prefKey(pkg), 0));
        }

        /** 0 berarti Asli; selain itu dijepit ke 160–640. */
        public static int clampDpi(int dpi) {
            if (dpi <= 0) return 0;
            if (dpi < MIN_DPI) return MIN_DPI;
            if (dpi > MAX_DPI) return MAX_DPI;
            return dpi;
        }

        public static String formatDpiLabel(int dpi) {
            return dpi <= 0 ? "Asli" : (dpi + " dpi");
        }

        /** Hasil parse output `wm density`: {physical, override} (-1 bila tidak terbaca). */
        public static int[] parseWmDensity(String out) {
            int physical = -1;
            int override = -1;
            if (out != null) {
                physical = extractDensity(out, "Physical density:");
                override = extractDensity(out, "Override density:");
            }
            return new int[] { physical, override };
        }

        private static int extractDensity(String out, String marker) {
            int idx = out.indexOf(marker);
            if (idx < 0) return -1;
            int start = idx + marker.length();
            int end = start;
            while (end < out.length() && (Character.isDigit(out.charAt(end)) || out.charAt(end) == ' ')) {
                end++;
            }
            try {
                return Integer.parseInt(out.substring(start, end).trim());
            } catch (Exception e) {
                return -1;
            }
        }

        /** Perintah pulihkan: reset bila tidak ada override asli, atau kembalikan nilai override lama. */
        public static String buildRestoreCommand(int origOverrideDensity) {
            if (origOverrideDensity > 0) return "wm density " + origOverrideDensity;
            return "wm density reset";
        }
    }

    // ==================== BERSIHKAN SAMPAH SEBELUM MAIN (No. 27) ====================

    public static final class JunkClean {
        public static final String TITLE = "Bersihkan Sampah Sebelum Main";
        public static final String PREF_ENABLED = "junk_clean_before_play";
    }

    // Warna status ping di HUD dan panel samping (No. 45).
    public static final class PingColor {
        public static final int LEVEL_UNKNOWN = -1;
        public static final int LEVEL_GOOD = 0;
        public static final int LEVEL_MEDIUM = 1;
        public static final int LEVEL_BAD = 2;

        public static final int THRESHOLD_GOOD_MAX_MS = 60;
        public static final int THRESHOLD_MEDIUM_MAX_MS = 150;

        public static final int COLOR_GOOD = ThemeSpec.ACCENT;
        public static final int COLOR_MEDIUM = ThemeSpec.ASH_WHITE;
        public static final int COLOR_BAD = 0xFFB04A3A;

        public static int level(int ms) {
            if (ms < 0) return LEVEL_UNKNOWN;
            if (ms <= THRESHOLD_GOOD_MAX_MS) return LEVEL_GOOD;
            if (ms <= THRESHOLD_MEDIUM_MAX_MS) return LEVEL_MEDIUM;
            return LEVEL_BAD;
        }

        public static int colorFor(int level) {
            if (level == LEVEL_GOOD) return COLOR_GOOD;
            if (level == LEVEL_BAD) return COLOR_BAD;
            return COLOR_MEDIUM;
        }

        public static int colorForMs(int ms) {
            return colorFor(level(ms));
        }
    }

    // Warna FPS di HUD dan panel samping (No. 117): cerminan PingColor (No. 45).
    // Ambang: >=55 FPS emas, 30-54 FPS abu terang, <30 FPS merah redup, "-" abu terang.
    public static final class FpsColor {
        public static final int LEVEL_UNKNOWN = -1;
        public static final int LEVEL_GOOD = 0;
        public static final int LEVEL_MEDIUM = 1;
        public static final int LEVEL_BAD = 2;

        public static final int THRESHOLD_GOOD_MIN_FPS = 55;
        public static final int THRESHOLD_MEDIUM_MIN_FPS = 30;

        public static final int COLOR_GOOD = ThemeSpec.ACCENT;
        public static final int COLOR_MEDIUM = ThemeSpec.ASH_WHITE;
        public static final int COLOR_BAD = 0xFFB04A3A;

        public static int level(int fps) {
            if (fps < 0) return LEVEL_UNKNOWN;
            if (fps >= THRESHOLD_GOOD_MIN_FPS) return LEVEL_GOOD;
            if (fps >= THRESHOLD_MEDIUM_MIN_FPS) return LEVEL_MEDIUM;
            return LEVEL_BAD;
        }

        public static int colorFor(int level) {
            if (level == LEVEL_GOOD) return COLOR_GOOD;
            if (level == LEVEL_BAD) return COLOR_BAD;
            return COLOR_MEDIUM;
        }

        public static int colorForFps(int fps) {
            return colorFor(level(fps));
        }
    }

    // Volume media per game (No. 69).
    public static final class MediaVolume {
        public static final String TITLE = "Volume Media per Game";
        public static final String HONEST_NOTE =
            "Hanya volume media (musik/video). Volume voice chat dalam game tidak diubah.";
        public static final String PREF_PREV_INDEX = "media_vol_prev";
        public static final String PREF_PREV_MAX = "media_vol_prev_max";
        public static final int UNSET = -1;

        public static String prefKey(String pkg) {
            return "vol_game_" + pkg;
        }

        public static int clampPct(int pct) {
            if (pct < 0) return 0;
            if (pct > 100) return 100;
            return pct;
        }

        public static int pctToIndex(int pct, int maxIndex) {
            if (maxIndex <= 0) return 0;
            int p = clampPct(pct);
            int idx = (int) Math.round(p * maxIndex / 100.0);
            if (idx < 0) return 0;
            if (idx > maxIndex) return maxIndex;
            return idx;
        }

        public static int indexToPct(int index, int maxIndex) {
            if (maxIndex <= 0) return 0;
            int clamped = Math.max(0, Math.min(maxIndex, index));
            return clampPct((int) Math.round(clamped * 100.0 / maxIndex));
        }

        public static int loadPct(SharedPreferences prefs, String pkg) {
            if (prefs == null || pkg == null) return UNSET;
            int v = prefs.getInt(prefKey(pkg), UNSET);
            return v < 0 ? UNSET : clampPct(v);
        }
    }

    // Ambang dan cooldown boost otomatis saat RAM menipis (No. 73).
    public static final class LowRamAuto {
        public static final long THRESHOLD_AVAIL_MB = 500L;
        public static final long COOLDOWN_MS = 5L * 60_000L;

        public static boolean shouldTrigger(boolean gmActive, long availMb, long lastBoostMs, long nowMs) {
            if (!gmActive || availMb < 0 || availMb >= THRESHOLD_AVAIL_MB) return false;
            if (lastBoostMs > 0L && (nowMs - lastBoostMs) < COOLDOWN_MS) return false;
            return true;
        }
    }

    // Format tanggal singkat Indonesia (contoh: 10 Des 2026) untuk No. 82 & No. 87.
    private static final String[] MONTHS_ID = {
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    public static String lastPlayedKey(String pkg) {
        return "last_played_" + pkg;
    }

    public static String formatDateId(long epochMs) {
        return formatDateId(epochMs, TimeZone.getDefault());
    }

    public static String formatDateId(long epochMs, TimeZone tz) {
        if (epochMs <= 0L) return "";
        Calendar cal = Calendar.getInstance(tz != null ? tz : TimeZone.getDefault());
        cal.setTimeInMillis(epochMs);
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int mon = cal.get(Calendar.MONTH);
        int year = cal.get(Calendar.YEAR);
        String monLabel = (mon >= 0 && mon < MONTHS_ID.length) ? MONTHS_ID[mon] : "Jan";
        return day + " " + monLabel + " " + year;
    }

    public static String formatLastPlayedDate(long epochMs) {
        return formatLastPlayedDate(epochMs, TimeZone.getDefault());
    }

    public static String formatLastPlayedDate(long epochMs, TimeZone tz) {
        if (epochMs <= 0L) return "Belum pernah dimainkan";
        return formatDateId(epochMs, tz);
    }

    // Format RAM PSS tiap game di launcher (No. 85): "—" jujur saat tidak berjalan / tidak terbaca.
    public static final String RAM_UNAVAILABLE = "—";
    public static final String LAUNCHER_RAM_HONEST_NOTE =
        "RAM tiap game menampilkan PSS saat proses berjalan. Di Android 8 sampai 16 proses app lain "
        + "disembunyikan sistem tanpa Shizuku, sehingga nilai tampil \"—\" bila tidak terbaca.";

    public static String formatGameRamPss(int pssKb) {
        if (pssKb <= 0) return RAM_UNAVAILABLE;
        long mb = Math.round(pssKb / 1024.0);
        if (mb <= 0L) mb = 1L;
        if (mb >= 1024L) return String.format(Locale.US, "%.1f GB", mb / 1024.0);
        return mb + " MB";
    }

    // Format versi + tanggal update terakhir game terpasang (No. 87).
    public static String formatGameVersionLine(boolean installed, String versionName, long lastUpdateMs) {
        return formatGameVersionLine(installed, versionName, lastUpdateMs, TimeZone.getDefault());
    }

    public static String formatGameVersionLine(boolean installed, String versionName, long lastUpdateMs, TimeZone tz) {
        if (!installed) return "Belum terpasang";
        String ver = (versionName != null) ? versionName.trim() : "";
        String verPart;
        if (ver.isEmpty()) {
            verPart = "Versi -";
        } else if (ver.startsWith("v") || ver.startsWith("V")) {
            verPart = ver;
        } else {
            verPart = "v" + ver;
        }
        String upd = formatDateId(lastUpdateMs, tz);
        if (upd.isEmpty()) return verPart;
        return verPart + " · update " + upd;
    }

    // Game lama tidak dimainkan (No. 108): stale bila belum pernah dimainkan
    // atau terakhir dimainkan lebih dari 30 hari lalu.
    public static final class StaleGames {
        public static final int STALE_DAYS = 30;
        public static final long STALE_AGE_MS = 30L * 24L * 60L * 60L * 1000L;

        public static boolean isStale(long lastPlayedMs, long nowMs) {
            if (nowMs <= 0L) return false;
            if (lastPlayedMs <= 0L) return true;
            return (nowMs - lastPlayedMs) > STALE_AGE_MS;
        }

        /** Hari sejak terakhir dimainkan; -1 bila belum pernah dimainkan. */
        public static long daysSince(long lastPlayedMs, long nowMs) {
            if (lastPlayedMs <= 0L || nowMs < lastPlayedMs) return -1L;
            return (nowMs - lastPlayedMs) / (24L * 60L * 60L * 1000L);
        }

        public static String formatStaleLine(long lastPlayedMs, long nowMs) {
            if (lastPlayedMs <= 0L) return "Belum pernah dimainkan";
            long d = daysSince(lastPlayedMs, nowMs);
            if (d <= 0L) return "Terakhir dimainkan: hari ini";
            if (d == 1L) return "Terakhir dimainkan: 1 hari lalu";
            return "Terakhir dimainkan: " + d + " hari lalu";
        }
    }

    // Pencapaian pribadi / milestone (No. 111): hanya dari statistik yang
    // tercatat sejak v2.5, bukan ditebak.
    public static final class Milestones {
        public static final String HONEST_NOTE =
            "Pencapaian dihitung dari sesi yang tercatat sejak v2.5. Sesi sebelum itu tidak terhitung.";

        public static final class Def {
            public final String id;
            public final String title;
            public final String target;
            public Def(String id, String title, String target) {
                this.id = id;
                this.title = title;
                this.target = target;
            }
        }

        public static final Def[] ALL = new Def[] {
            new Def("hours_10", "Main 10 Jam", "Total 10 jam main"),
            new Def("hours_50", "Main 50 Jam", "Total 50 jam main"),
            new Def("hours_100", "Main 100 Jam", "Total 100 jam main"),
            new Def("sessions_10", "10 Sesi", "Total 10 sesi"),
            new Def("sessions_50", "50 Sesi", "Total 50 sesi"),
            new Def("sessions_100", "100 Sesi", "Total 100 sesi"),
            new Def("fps_55", "FPS Rata-rata 55", "Satu sesi dengan FPS rata-rata 55 atau lebih"),
            new Def("longest_2h", "Sesi 2 Jam", "Satu sesi 2 jam atau lebih"),
            new Def("games_5", "Main 5 Game", "Main di 5 game berbeda"),
        };

        public static String unlockKey(String id) {
            return "milestone_unlocked_" + id;
        }

        public static boolean isUnlocked(String id, long totalMinutes, int totalSessions,
                                         int bestAvgFps, long longestSessionMs, int distinctGames) {
            if (id == null) return false;
            if ("hours_10".equals(id)) return totalMinutes >= 600L;
            if ("hours_50".equals(id)) return totalMinutes >= 3000L;
            if ("hours_100".equals(id)) return totalMinutes >= 6000L;
            if ("sessions_10".equals(id)) return totalSessions >= 10;
            if ("sessions_50".equals(id)) return totalSessions >= 50;
            if ("sessions_100".equals(id)) return totalSessions >= 100;
            if ("fps_55".equals(id)) return bestAvgFps >= 55;
            if ("longest_2h".equals(id)) return longestSessionMs >= 2L * 60L * 60L * 1000L;
            if ("games_5".equals(id)) return distinctGames >= 5;
            return false;
        }

        /** Progres nyata menuju target, mis. "7j 30m / 10 jam" atau "7 / 10 sesi". */
        public static String formatProgress(String id, long totalMinutes, int totalSessions,
                                            int bestAvgFps, long longestSessionMs, int distinctGames) {
            if (id == null) return "";
            if ("hours_10".equals(id)) return formatDuration(totalMinutes * 60_000L) + " / 10 jam";
            if ("hours_50".equals(id)) return formatDuration(totalMinutes * 60_000L) + " / 50 jam";
            if ("hours_100".equals(id)) return formatDuration(totalMinutes * 60_000L) + " / 100 jam";
            if ("sessions_10".equals(id)) return totalSessions + " / 10 sesi";
            if ("sessions_50".equals(id)) return totalSessions + " / 50 sesi";
            if ("sessions_100".equals(id)) return totalSessions + " / 100 sesi";
            if ("fps_55".equals(id)) {
                return bestAvgFps < 0 ? "belum ada sesi dengan FPS tercatat" : bestAvgFps + " / 55 FPS";
            }
            if ("longest_2h".equals(id)) return formatDuration(longestSessionMs) + " / 2 jam";
            if ("games_5".equals(id)) return distinctGames + " / 5 game";
            return "";
        }
    }

    // Hapus statistik lama otomatis (No. 124): agregat per game dianggap usang
    // bila game tidak dimainkan lebih dari 90 hari; ringkasan sesi terakhir
    // dianggap usang bila tanggal tercatatnya lebih dari 90 hari.
    public static final class StatsPrune {
        public static final int PRUNE_AGE_DAYS = 90;
        public static final long PRUNE_AGE_MS = 90L * 24L * 60L * 60L * 1000L;

        public static boolean isGameStatsStale(long lastPlayedMs, long nowMs) {
            if (lastPlayedMs <= 0L || nowMs <= 0L) return false;
            return (nowMs - lastPlayedMs) > PRUNE_AGE_MS;
        }

        public static boolean isSummaryStale(long summaryMs, long nowMs) {
            if (summaryMs <= 0L || nowMs <= 0L) return false;
            return (nowMs - summaryMs) > PRUNE_AGE_MS;
        }
    }

    // Penyimpanan dan deteksi game kustom di launcher (No. 49).
    public static final class CustomGames {
        public static final String PREF_LIST = "custom_games_v1";
        public static final String PREF_DISMISSED = "detected_games_dismissed";
        public static final String HONEST_NOTE =
            "Game kustom mendukung Main + Boost, tetapi tanpa patch FPS config karena template tidak dikenal.";

        public static final class Entry {
            public final String pkg;
            public final String label;
            public Entry(String pkg, String label) {
                this.pkg = pkg;
                this.label = label;
            }
        }

        public static String sanitizeLabel(String raw, String fallbackPkg) {
            String s = raw != null ? raw.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim() : "";
            if (s.length() > 40) s = s.substring(0, 40).trim();
            if (!s.isEmpty()) return s;
            return fallbackPkg != null ? fallbackPkg : "";
        }

        public static List<Entry> parse(String raw) {
            List<Entry> out = new ArrayList<Entry>();
            if (raw == null || raw.trim().isEmpty()) return out;
            Set<String> seen = new HashSet<String>();
            String[] lines = raw.split("\n");
            for (String line : lines) {
                if (line == null) continue;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) continue;
                int tab = trimmed.indexOf('\t');
                String pkg = (tab >= 0 ? trimmed.substring(0, tab) : trimmed).trim();
                String lbl = (tab >= 0 ? trimmed.substring(tab + 1) : "").trim();
                if (!SysStats.isSafePackageName(pkg)) continue;
                if (Games.isKnownGame(pkg) || seen.contains(pkg)) continue;
                seen.add(pkg);
                out.add(new Entry(pkg, sanitizeLabel(lbl, pkg)));
            }
            return out;
        }

        public static String serialize(List<Entry> entries) {
            if (entries == null || entries.isEmpty()) return "";
            StringBuilder sb = new StringBuilder();
            Set<String> seen = new HashSet<String>();
            for (Entry e : entries) {
                if (e == null || !SysStats.isSafePackageName(e.pkg)) continue;
                if (Games.isKnownGame(e.pkg) || seen.contains(e.pkg)) continue;
                seen.add(e.pkg);
                if (sb.length() > 0) sb.append('\n');
                sb.append(e.pkg).append('\t').append(sanitizeLabel(e.label, e.pkg));
            }
            return sb.toString();
        }

        public static List<Entry> addEntry(List<Entry> current, String pkg, String label) {
            List<Entry> out = new ArrayList<Entry>();
            if (current != null) out.addAll(current);
            if (!SysStats.isSafePackageName(pkg) || Games.isKnownGame(pkg)) return out;
            for (Entry e : out) {
                if (pkg.equals(e.pkg)) return out;
            }
            out.add(new Entry(pkg, sanitizeLabel(label, pkg)));
            return out;
        }

        public static List<Entry> removeEntry(List<Entry> current, String pkg) {
            List<Entry> out = new ArrayList<Entry>();
            if (current == null) return out;
            for (Entry e : current) {
                if (e != null && !e.pkg.equals(pkg)) out.add(e);
            }
            return out;
        }

        public static List<Entry> findNewCandidates(List<Entry> installedGames,
                                                    Set<String> customPkgs,
                                                    Set<String> dismissedPkgs) {
            List<Entry> out = new ArrayList<Entry>();
            if (installedGames == null) return out;
            Set<String> seen = new HashSet<String>();
            for (Entry e : installedGames) {
                if (e == null || !SysStats.isSafePackageName(e.pkg)) continue;
                if (Games.isKnownGame(e.pkg)) continue;
                if (customPkgs != null && customPkgs.contains(e.pkg)) continue;
                if (dismissedPkgs != null && dismissedPkgs.contains(e.pkg)) continue;
                if (seen.contains(e.pkg)) continue;
                seen.add(e.pkg);
                out.add(new Entry(e.pkg, sanitizeLabel(e.label, e.pkg)));
            }
            return out;
        }

        public static List<Entry> load(SharedPreferences prefs) {
            if (prefs == null) return new ArrayList<Entry>();
            return parse(prefs.getString(PREF_LIST, ""));
        }

        public static void save(SharedPreferences prefs, List<Entry> entries) {
            if (prefs == null) return;
            prefs.edit().putString(PREF_LIST, serialize(entries)).apply();
        }

        public static Set<String> loadPkgSet(SharedPreferences prefs) {
            Set<String> set = new HashSet<String>();
            for (Entry e : load(prefs)) set.add(e.pkg);
            return set;
        }

        public static Set<String> loadDismissed(SharedPreferences prefs) {
            if (prefs == null) return new HashSet<String>();
            Set<String> s = prefs.getStringSet(PREF_DISMISSED, null);
            return s != null ? new HashSet<String>(s) : new HashSet<String>();
        }

        public static void markDismissed(SharedPreferences prefs, String pkg) {
            if (prefs == null || !SysStats.isSafePackageName(pkg)) return;
            Set<String> s = loadDismissed(prefs);
            s.add(pkg);
            prefs.edit().putStringSet(PREF_DISMISSED, s).apply();
        }

        public static boolean isKnownOrCustomGame(SharedPreferences prefs, String pkg) {
            if (pkg == null || pkg.isEmpty()) return false;
            if (Games.isKnownGame(pkg)) return true;
            return loadPkgSet(prefs).contains(pkg);
        }

        public static Games.Game findGameByPkg(SharedPreferences prefs, String pkg) {
            if (pkg == null || pkg.isEmpty()) return null;
            for (Games.Game g : Games.LIST) {
                if (pkg.equals(g.pkg)) return g;
            }
            for (Entry e : load(prefs)) {
                if (pkg.equals(e.pkg)) return Games.customGame(e.label, e.pkg);
            }
            return null;
        }

        public static List<Games.Game> allLauncherGames(SharedPreferences prefs) {
            List<Games.Game> out = new ArrayList<Games.Game>();
            for (Games.Game g : Games.LIST) out.add(g);
            for (Entry e : load(prefs)) out.add(Games.customGame(e.label, e.pkg));
            return out;
        }
    }
}
