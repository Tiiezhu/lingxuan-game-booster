package com.tiiezhu.gamebooster;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java specs, formatters, and network helpers for v2.9.0 ("Jaringan & Alat"):
 * No. 56 (Game Server Ping), No. 64 (Download Speed Test), No. 68 (Chat Shortcuts),
 * No. 78 (LingXuan Update Check), and No. 89 (Top Foreground Usage Apps).
 */
public final class NetworkTools {

    private NetworkTools() {}

    // 56. Tes ping ke server game

    public static final class GamePing {
        public static final String TITLE = "Tes Ping ke Server Game";
        public static final String BTN_START = "Mulai Tes Ping";
        public static final String UNREACHABLE_LABEL = "tidak merespons";
        public static final int DEFAULT_TIMEOUT_MS = 2500;
        public static final String HONEST_NOTE =
            "Menguji endpoint web publik terkait game, bukan server pertandingan resmi. "
            + "Host yang timeout atau memblokir ICMP/TCP ditampilkan tidak merespons.";

        public static final class Target {
            public final String name;
            public final String host;
            public final int port;
            public final boolean isReference;

            public Target(String name, String host, int port, boolean isReference) {
                this.name = name;
                this.host = host;
                this.port = port;
                this.isReference = isReference;
            }
        }

        public static final Target[] TARGETS = new Target[] {
            new Target("PUBG Mobile", "pubgmobile.com", 443, false),
            new Target("Mobile Legends", "m.mobilelegends.com", 443, false),
            new Target("Free Fire", "ff.garena.com", 443, false),
            new Target("Referensi DNS", "8.8.8.8", 53, true)
        };

        public static String formatLatency(int ms) {
            return ms >= 0 ? (ms + " ms") : UNREACHABLE_LABEL;
        }

        public static String formatRow(Target target, int ms) {
            if (target == null) return UNREACHABLE_LABEL;
            return target.name + " (" + target.host + "): " + formatLatency(ms);
        }

        public static String formatTestTime(long epochMs) {
            return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(epochMs));
        }
    }

    // 64. Tes kecepatan internet (Unduh saja)

    public static final class SpeedTest {
        public static final String TITLE = "Tes Kecepatan Internet";
        public static final String BTN_START = "Mulai Tes Unduh";
        public static final String DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=5000000";
        public static final int TIMEOUT_MS = 15_000;
        public static final int MAX_BYTES = 5 * 1024 * 1024;
        public static final String HONEST_NOTE =
            "Hanya mengukur kecepatan unduh dari endpoint publik Cloudflare (maks 5 MB, timeout 15 dtk). "
            + "Kecepatan unggah tidak diukur.";

        public static final class Result {
            public final boolean ok;
            public final double downloadMbps;
            public final long bytesRead;
            public final long elapsedMs;
            public final long testedAtMs;
            public final String error;

            public Result(boolean ok, double downloadMbps, long bytesRead, long elapsedMs,
                          long testedAtMs, String error) {
                this.ok = ok;
                this.downloadMbps = downloadMbps;
                this.bytesRead = bytesRead;
                this.elapsedMs = elapsedMs;
                this.testedAtMs = testedAtMs;
                this.error = error;
            }
        }

        public static double computeMbps(long bytesRead, long elapsedMs) {
            if (bytesRead <= 0L || elapsedMs <= 0L) return -1.0;
            return (bytesRead * 8.0) / (elapsedMs * 1000.0);
        }

        public static String formatResult(Result r) {
            if (r == null || !r.ok || r.downloadMbps < 0.0) {
                String reason = (r != null && r.error != null && !r.error.isEmpty())
                    ? r.error : "tidak ada koneksi atau timeout";
                return "Gagal mengukur unduh (" + reason + ")";
            }
            String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(r.testedAtMs));
            double mb = r.bytesRead / (1024.0 * 1024.0);
            double sec = r.elapsedMs / 1000.0;
            return String.format(Locale.US, "Unduh: %.1f Mbps (%.1f MB dalam %.1f dtk) · %s",
                r.downloadMbps, mb, sec, ts);
        }

        public static Result runDownloadTest(String urlStr, int timeoutMs) {
            long now = System.currentTimeMillis();
            if (urlStr == null || urlStr.trim().isEmpty()) {
                return new Result(false, -1.0, 0L, 0L, now, "endpoint tidak tersedia");
            }
            int effTimeout = timeoutMs > 0 ? timeoutMs : TIMEOUT_MS;
            HttpURLConnection conn = null;
            InputStream is = null;
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(effTimeout);
                conn.setReadTimeout(effTimeout);
                conn.setUseCaches(false);
                conn.setRequestProperty("User-Agent", "LingXuan/" + UpdateCheck.INSTALLED_VERSION);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    return new Result(false, -1.0, 0L, 0L, System.currentTimeMillis(), "HTTP " + code);
                }
                is = conn.getInputStream();
                byte[] buf = new byte[16 * 1024];
                long startNs = System.nanoTime();
                long deadlineNs = startNs + (effTimeout * 1_000_000L);
                long total = 0L;
                int n;
                while ((n = is.read(buf)) > 0) {
                    total += n;
                    if (total >= MAX_BYTES || System.nanoTime() > deadlineNs) break;
                }
                long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
                if (total <= 0L) {
                    return new Result(false, -1.0, 0L, elapsedMs, System.currentTimeMillis(), "data kosong");
                }
                double mbps = computeMbps(total, elapsedMs);
                return new Result(true, mbps, total, elapsedMs, System.currentTimeMillis(), null);
            } catch (Exception e) {
                return new Result(false, -1.0, 0L, 0L, System.currentTimeMillis(), "tidak ada internet atau timeout");
            } finally {
                if (is != null) {
                    try { is.close(); } catch (Exception ignored) {}
                }
                if (conn != null) {
                    try { conn.disconnect(); } catch (Exception ignored) {}
                }
            }
        }
    }

    // 68. Pintasan chat dari panel in-game

    public static final class ChatShortcuts {
        public static final String GROUP_LABEL = "Pintasan Chat";
        public static final String WHATSAPP_PKG = "com.whatsapp";
        public static final String WHATSAPP_LABEL = "WhatsApp";
        public static final String WHATSAPP_NOT_INSTALLED = "WhatsApp tidak terpasang";
        public static final String DISCORD_PKG = "com.discord";
        public static final String DISCORD_LABEL = "Discord";
        public static final String DISCORD_NOT_INSTALLED = "Discord tidak terpasang";

        public static String notInstalledMessage(String appLabel) {
            if (WHATSAPP_LABEL.equals(appLabel)) return WHATSAPP_NOT_INSTALLED;
            if (DISCORD_LABEL.equals(appLabel)) return DISCORD_NOT_INSTALLED;
            return (appLabel != null ? appLabel : "Aplikasi") + " tidak terpasang";
        }
    }

    // 78. Pengingat update LingXuan

    public static final class UpdateCheck {
        public static final String TITLE = "Pembaruan LingXuan";
        public static final String BTN_CHECK = "Periksa Update";
        public static final String INSTALLED_VERSION = "2.17.0";
        public static final int INSTALLED_VERSION_CODE = 32;
        public static final String STATUS_UNAVAILABLE = "belum dapat memeriksa";
        public static final int TIMEOUT_MS = 6000;

        // Maintainer must publish a GitHub Releases API JSON or plain version file URL here.
        // Empty default reports "belum dapat memeriksa" honestly without fabricating updates.
        public static final String VERSION_CHECK_URL = "";

        private static final Pattern JSON_VER_PAT =
            Pattern.compile("\"(?:tag_name|version)\"\\s*:\\s*\"[vV]?([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)\"");
        private static final Pattern PLAIN_VER_PAT =
            Pattern.compile("^\\s*[vV]?([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)\\s*$");

        public static final class Result {
            public final boolean ok;
            public final String installedVersion;
            public final String latestVersion;
            public final boolean updateAvailable;
            public final String statusText;

            public Result(boolean ok, String installedVersion, String latestVersion,
                          boolean updateAvailable, String statusText) {
                this.ok = ok;
                this.installedVersion = installedVersion;
                this.latestVersion = latestVersion;
                this.updateAvailable = updateAvailable;
                this.statusText = statusText;
            }
        }

        public static String parseVersionPayload(String body) {
            if (body == null) return null;
            String trimmed = body.trim();
            if (trimmed.isEmpty()) return null;
            Matcher jm = JSON_VER_PAT.matcher(trimmed);
            if (jm.find()) return jm.group(1);
            String firstLine = trimmed.split("\\r?\\n")[0].trim();
            Matcher pm = PLAIN_VER_PAT.matcher(firstLine);
            if (pm.find()) return pm.group(1);
            return null;
        }

        public static int compareVersions(String a, String b) {
            int[] pa = parseParts(a);
            int[] pb = parseParts(b);
            for (int i = 0; i < 3; i++) {
                if (pa[i] != pb[i]) return Integer.compare(pa[i], pb[i]);
            }
            return 0;
        }

        private static int[] parseParts(String v) {
            int[] out = new int[] { 0, 0, 0 };
            if (v == null) return out;
            String clean = v.trim();
            if (clean.startsWith("v") || clean.startsWith("V")) clean = clean.substring(1);
            String[] segs = clean.split("\\.");
            for (int i = 0; i < Math.min(3, segs.length); i++) {
                try {
                    out[i] = Integer.parseInt(segs[i].replaceAll("[^0-9]", ""));
                } catch (NumberFormatException ignored) {}
            }
            return out;
        }

        public static Result checkSync(String urlStr, String installedVersion, int timeoutMs) {
            String inst = (installedVersion != null && !installedVersion.trim().isEmpty())
                ? installedVersion.trim() : INSTALLED_VERSION;
            if (urlStr == null || urlStr.trim().isEmpty()) {
                return new Result(false, inst, null, false, STATUS_UNAVAILABLE);
            }
            int effTimeout = timeoutMs > 0 ? timeoutMs : TIMEOUT_MS;
            HttpURLConnection conn = null;
            InputStream is = null;
            try {
                URL url = new URL(urlStr.trim());
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(effTimeout);
                conn.setReadTimeout(effTimeout);
                conn.setUseCaches(false);
                conn.setRequestProperty("Accept", "application/json, text/plain");
                conn.setRequestProperty("User-Agent", "LingXuan/" + inst);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    return new Result(false, inst, null, false, STATUS_UNAVAILABLE);
                }
                is = conn.getInputStream();
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[2048];
                int n;
                int limit = 32 * 1024;
                while ((n = is.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                    if (bos.size() >= limit) break;
                }
                String payload = new String(bos.toByteArray(), StandardCharsets.UTF_8);
                String latest = parseVersionPayload(payload);
                if (latest == null) {
                    return new Result(false, inst, null, false, STATUS_UNAVAILABLE);
                }
                boolean newer = compareVersions(latest, inst) > 0;
                String status = newer ? ("update tersedia: v" + latest) : "sudah versi terbaru";
                return new Result(true, inst, latest, newer, status);
            } catch (Exception e) {
                return new Result(false, inst, null, false, STATUS_UNAVAILABLE);
            } finally {
                if (is != null) {
                    try { is.close(); } catch (Exception ignored) {}
                }
                if (conn != null) {
                    try { conn.disconnect(); } catch (Exception ignored) {}
                }
            }
        }

        public static String formatDisplay(Result r) {
            if (r == null || !r.ok || r.latestVersion == null) {
                String inst = (r != null && r.installedVersion != null) ? r.installedVersion : INSTALLED_VERSION;
                return "Versi terpasang: v" + inst + "\nVersi terbaru: " + STATUS_UNAVAILABLE;
            }
            return "Versi terpasang: v" + r.installedVersion
                + "\nVersi terbaru: v" + r.latestVersion + " (" + r.statusText + ")";
        }
    }

    // 89. Aplikasi paling boros (UsageStats foreground 7 hari)

    public static final class HeavyUsage {
        public static final String TITLE = "Aplikasi Paling Boros";
        public static final int WINDOW_DAYS = 7;
        public static final int MAX_APPS = 10;
        public static final String HONEST_NOTE =
            "Data berdasarkan waktu pemakaian layar (foreground) 7 hari terakhir dari UsageStats Android, "
            + "bukan pengukuran mAh baterai per aplikasi.";

        public static final class UsageApp {
            public final String pkg;
            public final String label;
            public final long foregroundMs;

            public UsageApp(String pkg, String label, long foregroundMs) {
                this.pkg = pkg;
                this.label = label;
                this.foregroundMs = foregroundMs;
            }
        }

        public static boolean isExcluded(String pkg, String selfPkg, String activeGamePkg, Set<String> launchers) {
            if (!SysStats.isSafePackageName(pkg)) return true;
            if (pkg.equals(selfPkg)) return true;
            if (pkg.equals(ShizukuHelper.MANAGER_PKG)) return true;
            if (activeGamePkg != null && !activeGamePkg.isEmpty() && pkg.equals(activeGamePkg)) return true;
            if (launchers != null && launchers.contains(pkg)) return true;
            if (pkg.equals("android") || pkg.equals("system")
                || pkg.equals("com.android.systemui")
                || pkg.equals("com.android.settings")
                || pkg.equals("com.android.phone")) {
                return true;
            }
            return false;
        }

        public static List<UsageApp> filterAndSortTop(List<UsageApp> raw, String selfPkg,
                                                      String activeGamePkg, Set<String> launchers, int maxCount) {
            List<UsageApp> out = new ArrayList<UsageApp>();
            if (raw == null || maxCount <= 0) return out;
            for (UsageApp a : raw) {
                if (a == null || a.foregroundMs <= 0L) continue;
                if (isExcluded(a.pkg, selfPkg, activeGamePkg, launchers)) continue;
                out.add(a);
            }
            Collections.sort(out, new Comparator<UsageApp>() {
                @Override public int compare(UsageApp a, UsageApp b) {
                    int c = Long.compare(b.foregroundMs, a.foregroundMs);
                    if (c != 0) return c;
                    return a.pkg.compareTo(b.pkg);
                }
            });
            if (out.size() > maxCount) {
                return new ArrayList<UsageApp>(out.subList(0, maxCount));
            }
            return out;
        }

        public static String formatUsageLine(UsageApp app) {
            if (app == null) return "-";
            String name = (app.label != null && !app.label.trim().isEmpty()) ? app.label.trim() : app.pkg;
            return name + " (" + app.pkg + ") · " + GameStats.formatDuration(app.foregroundMs);
        }
    }
}
