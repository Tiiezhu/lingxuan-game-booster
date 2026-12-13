package com.tiiezhu.gamebooster;

import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Debug;
import android.os.Environment;
import android.os.PowerManager;
import android.os.Process;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.view.Display;
import android.view.WindowManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pembaca metrik sistem nyata untuk Dashboard & Overlay.
 */
public final class SysStats {

    public static final class CpuSampler {
        private long prevTotal = -1;
        private long prevIdle = -1;

        /** Parse baris pertama /proc/stat ("cpu  u n s i iw irq sirq st ...") */
        public static long[] parseProcStatLine(String line) {
            if (line == null) return null;
            String trimmed = line.trim();
            if (!trimmed.startsWith("cpu")) return null;
            String[] parts = trimmed.split("\\s+");
            if (parts.length < 5) return null;
            try {
                long total = 0;
                for (int i = 1; i < parts.length; i++) total += Long.parseLong(parts[i]);
                long idle = Long.parseLong(parts[4]);
                if (parts.length > 5) idle += Long.parseLong(parts[5]); // iowait
                return new long[] { total, idle };
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public int computePercent(long[] sample) {
            if (sample == null) return -1;
            long total = sample[0], idle = sample[1];
            if (prevTotal < 0) {
                prevTotal = total; prevIdle = idle;
                return -2; // sampel pertama, tunggu delta 1 detik
            }
            long dt = total - prevTotal;
            long di = idle - prevIdle;
            prevTotal = total; prevIdle = idle;
            if (dt <= 0) return 0;
            int pct = (int) Math.round(100.0 * (dt - di) / dt);
            return Math.max(0, Math.min(100, pct));
        }

        /** Baca /proc/stat langsung; bila diblokir SELinux, fallback via Shizuku jika tersedia. */
        public int samplePercent(boolean allowShizuku) {
            String line = readFirstLine("/proc/stat");
            if (line == null && allowShizuku && ShizukuHelper.isGranted()) {
                ShizukuHelper.Result r = ShizukuHelper.exec("head -n 1 /proc/stat", 1500);
                if (r.ok && r.out != null) line = r.out.trim();
            }
            if (line == null) return -1;
            return computePercent(parseProcStatLine(line));
        }
    }

    static String readFirstLine(String path) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(path));
            return br.readLine();
        } catch (Exception e) {
            return null;
        } finally {
            try { if (br != null) br.close(); } catch (Exception ignored) {}
        }
    }

    public static final class RamInfo {
        public final long usedMb, availMb, totalMb;
        RamInfo(long u, long a, long t) { usedMb = u; availMb = a; totalMb = t; }
    }

    public static final class RamApp {
        public final String pkg;
        public final int pssKb;
        public RamApp(String pkg, int pssKb) { this.pkg = pkg; this.pssKb = pssKb; }
        public double pssMb() { return pssKb / 1024.0; }
    }

    public static final class RamScanResult {
        public final List<RamApp> apps;
        public final String source;
        public RamScanResult(List<RamApp> apps, String source) { this.apps = apps; this.source = source; }
    }

    /** Validasi nama paket sebelum masuk perintah shell Shizuku. */
    public static boolean isSafePackageName(String pkg) {
        if (pkg == null || pkg.length() < 3 || pkg.length() > 128) return false;
        if (pkg.indexOf('.') < 0) return false;
        for (int i = 0; i < pkg.length(); i++) {
            char c = pkg.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9') || c == '.' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    public static boolean isExcludedRamPkg(String pkg, String selfPkg, String selectedGamePkg, Set<String> launchers) {
        return isExcludedRamPkg(pkg, selfPkg, selectedGamePkg, launchers, null);
    }

    public static boolean isExcludedRamPkg(String pkg, String selfPkg, String selectedGamePkg,
                                           Set<String> launchers, Set<String> protectedPkgs) {
        if (!isSafePackageName(pkg)) return true;
        if (pkg.equals(selfPkg)) return true;
        if (pkg.equals(ShizukuHelper.MANAGER_PKG)) return true;
        if (selectedGamePkg != null && pkg.equals(selectedGamePkg)) return true;
        if (launchers != null && launchers.contains(pkg)) return true;
        if (Automation.AppPolicy.isProtected(pkg, protectedPkgs)) return true;
        if (pkg.equals("android") || pkg.equals("system")
            || pkg.equals("com.android.systemui")
            || pkg.equals("com.android.phone")
            || pkg.equals("com.android.settings")
            || pkg.equals("com.android.bluetooth")
            || pkg.equals("com.android.nfc")
            || pkg.equals("com.android.shell")
            || pkg.equals("com.android.se")
            || pkg.equals("com.android.networkstack")
            || pkg.equals("com.google.android.gms")
            || pkg.equals("com.google.android.gsf")
            || pkg.startsWith("com.android.providers.")
            || pkg.startsWith("com.android.inputmethod.")
            || pkg.startsWith("com.google.android.inputmethod.")
            || pkg.startsWith("com.mediatek.")
            || pkg.startsWith("com.transsion.XOSLauncher")
            || pkg.startsWith("com.transsion.hilauncher")) {
            return true;
        }
        return false;
    }

    /** Parse 1 baris dari bagian 'Total PSS by process:' pada dumpsys meminfo. */
    public static RamApp parseDumpsysMeminfoLine(String line) {
        if (line == null) return null;
        String s = line.trim();
        int kIdx = s.indexOf("K:");
        if (kIdx <= 0) return null;
        String numStr = s.substring(0, kIdx).replace(",", "").trim();
        int pssKb;
        try { pssKb = Integer.parseInt(numStr); }
        catch (NumberFormatException e) { return null; }
        if (pssKb <= 0) return null;
        String rest = s.substring(kIdx + 2).trim();
        int sp = rest.indexOf(' ');
        String proc = sp > 0 ? rest.substring(0, sp) : rest;
        int colon = proc.indexOf(':');
        String pkg = colon > 0 ? proc.substring(0, colon) : proc;
        if (!isSafePackageName(pkg)) return null;
        return new RamApp(pkg, pssKb);
    }

    private static boolean isEligibleInstalledApp(PackageManager pm, String pkg) {
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            if (ai.uid < 10000) return false;
            if ((ai.flags & ApplicationInfo.FLAG_PERSISTENT) != 0) return false;
            boolean isSys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean isUpdatedSys = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            if (isSys && !isUpdatedSys) return false;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Daftar app latar yang benar-benar sedang jalan + PSS nyata (maks maxCount, urut terbesar).
     * Sumber utama: ActivityManager.getRunningAppProcesses + getProcessMemoryInfo.
     * Jika dibatasi Android 8+ (hasil 0) dan Shizuku aktif, baca PSS nyata dari 'dumpsys meminfo'.
     */
    public static RamScanResult scanRunningRamApps(Context ctx, String selectedGamePkg, int maxCount) {
        if (ctx == null) return new RamScanResult(Collections.<RamApp>emptyList(), "-");
        PackageManager pm = ctx.getPackageManager();
        if (pm == null) return new RamScanResult(Collections.<RamApp>emptyList(), "-");
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        String selfPkg = ctx.getPackageName();
        Set<String> protectedPkgs = Automation.AppPolicy.loadProtected(
            ctx.getSharedPreferences("gamebooster", Context.MODE_PRIVATE));

        Set<String> launchers = new HashSet<String>();
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> ris = pm.queryIntentActivities(home, 0);
            if (ris != null) {
                for (ResolveInfo ri : ris) {
                    if (ri.activityInfo != null && ri.activityInfo.packageName != null) {
                        launchers.add(ri.activityInfo.packageName);
                    }
                }
            }
        } catch (Exception ignored) {}

        Map<String, Integer> pssByPkg = new HashMap<String, Integer>();
        String source = "ActivityManager.getRunningAppProcesses + getProcessMemoryInfo";

        if (am != null) {
            try {
                List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
                if (procs != null && !procs.isEmpty()) {
                    List<ActivityManager.RunningAppProcessInfo> filtered = new ArrayList<ActivityManager.RunningAppProcessInfo>();
                    for (ActivityManager.RunningAppProcessInfo p : procs) {
                        if (p.pid <= 0) continue;
                        String pkg = (p.pkgList != null && p.pkgList.length > 0) ? p.pkgList[0] : p.processName;
                        if (pkg != null && pkg.indexOf(':') > 0) pkg = pkg.substring(0, pkg.indexOf(':'));
                        if (isExcludedRamPkg(pkg, selfPkg, selectedGamePkg, launchers, protectedPkgs)) continue;
                        if (!isEligibleInstalledApp(pm, pkg)) continue;
                        filtered.add(p);
                    }
                    if (!filtered.isEmpty()) {
                        int[] pids = new int[filtered.size()];
                        for (int i = 0; i < filtered.size(); i++) pids[i] = filtered.get(i).pid;
                        Debug.MemoryInfo[] infos = am.getProcessMemoryInfo(pids);
                        if (infos != null) {
                            for (int i = 0; i < Math.min(filtered.size(), infos.length); i++) {
                                if (infos[i] == null) continue;
                                int pss = infos[i].getTotalPss();
                                if (pss <= 0) continue;
                                ActivityManager.RunningAppProcessInfo p = filtered.get(i);
                                String pkg = (p.pkgList != null && p.pkgList.length > 0) ? p.pkgList[0] : p.processName;
                                if (pkg != null && pkg.indexOf(':') > 0) pkg = pkg.substring(0, pkg.indexOf(':'));
                                Integer prev = pssByPkg.get(pkg);
                                pssByPkg.put(pkg, (prev == null ? 0 : prev) + pss);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        // Di Android 8+, getRunningAppProcesses() untuk app non-sistem hanya mengembalikan proses sendiri.
        if (pssByPkg.isEmpty() && ShizukuHelper.isGranted()) {
            ShizukuHelper.Result r = ShizukuHelper.exec("dumpsys meminfo", 6000);
            if (r.ok && r.out != null) {
                boolean inSection = false;
                String[] lines = r.out.split("\n");
                for (String line : lines) {
                    if (!inSection) {
                        if (line.contains("Total PSS by process:")) inSection = true;
                        continue;
                    }
                    if (line.contains("Total PSS by OOM") || line.contains("Total PSS by category")) break;
                    RamApp parsed = parseDumpsysMeminfoLine(line);
                    if (parsed == null) continue;
                    if (isExcludedRamPkg(parsed.pkg, selfPkg, selectedGamePkg, launchers, protectedPkgs)) continue;
                    if (!isEligibleInstalledApp(pm, parsed.pkg)) continue;
                    Integer prev = pssByPkg.get(parsed.pkg);
                    pssByPkg.put(parsed.pkg, (prev == null ? 0 : prev) + parsed.pssKb);
                }
                if (!pssByPkg.isEmpty()) {
                    source = "Shizuku dumpsys meminfo (PSS nyata — fallback pembatasan Android 8+)";
                }
            }
        }

        List<RamApp> list = new ArrayList<RamApp>(pssByPkg.size());
        for (Map.Entry<String, Integer> e : pssByPkg.entrySet()) {
            list.add(new RamApp(e.getKey(), e.getValue()));
        }
        Collections.sort(list, new Comparator<RamApp>() {
            @Override public int compare(RamApp a, RamApp b) {
                return Integer.compare(b.pssKb, a.pssKb);
            }
        });
        if (list.size() > maxCount) {
            list = new ArrayList<RamApp>(list.subList(0, maxCount));
        }
        return new RamScanResult(list, source);
    }

    /**
     * Hitung skor kondisi sistem 0..100 murni dari metrik nyata (RAM bebas + CPU idle + suhu baterai).
     * Metrik yang tidak tersedia (< 0) dilewati tanpa dikarang; bila semua tidak tersedia, kembalikan -1.
     */
    public static int computePerformanceScore(long availRamMb, long totalRamMb, int cpuPercent, float tempC) {
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        if (totalRamMb > 0 && availRamMb >= 0) {
            double ramFreePct = Math.max(0.0, Math.min(100.0, (availRamMb * 100.0) / totalRamMb));
            weightedSum += ramFreePct * 0.45;
            totalWeight += 0.45;
        }
        if (cpuPercent >= 0 && cpuPercent <= 100) {
            double cpuIdle = 100.0 - cpuPercent;
            weightedSum += cpuIdle * 0.35;
            totalWeight += 0.35;
        }
        if (tempC > 0f && tempC < 120f) {
            // <= 30C -> 100 (dingin), >= 50C -> 0 (panas)
            double tempScore = Math.max(0.0, Math.min(100.0, (50.0 - tempC) * 5.0));
            weightedSum += tempScore * 0.20;
            totalWeight += 0.20;
        }
        if (totalWeight <= 0.0) return -1;
        return Math.max(0, Math.min(100, (int) Math.round(weightedSum / totalWeight)));
    }

    public static RamInfo readRam(Context ctx) {
        if (ctx == null) return new RamInfo(-1, -1, -1);
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return new RamInfo(-1, -1, -1);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long total = mi.totalMem / (1024L * 1024L);
        long avail = mi.availMem / (1024L * 1024L);
        long used = Math.max(0, total - avail);
        return new RamInfo(used, avail, total);
    }

    public static final class BatteryInfo {
        public final int levelPct;
        public final float tempC;
        public final boolean charging;
        public final int plugged;
        BatteryInfo(int l, float t, boolean ch, int pl) {
            levelPct = l; tempC = t; charging = ch; plugged = pl;
        }
    }

    public static BatteryInfo parseBatteryIntent(Intent i) {
        if (i == null) return new BatteryInfo(-1, -1f, false, 0);
        int lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = (lvl >= 0 && scale > 0) ? (lvl * 100 / scale) : -1;
        int tempTenths = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        float tempC = tempTenths >= 0 ? (tempTenths / 10f) : -1f;
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        boolean charging = (plugged != 0)
            || status == BatteryManager.BATTERY_STATUS_CHARGING
            || status == BatteryManager.BATTERY_STATUS_FULL;
        return new BatteryInfo(pct, tempC, charging, plugged);
    }

    public static BatteryInfo readBattery(Context ctx) {
        if (ctx == null) return new BatteryInfo(-1, -1f, false, 0);
        try {
            Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            return parseBatteryIntent(i);
        } catch (Exception e) {
            return new BatteryInfo(-1, -1f, false, 0);
        }
    }

    public static boolean isPowerSaveMode(Context ctx) {
        if (ctx == null) return false;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isPowerSaveMode();
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    public static boolean hasUsageStatsPermission(Context ctx) {
        if (ctx == null) return false;
        try {
            AppOpsManager aom = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
            if (aom == null) return false;
            int mode = Build.VERSION.SDK_INT >= 29
                ? aom.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName())
                : aom.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    // Harus dipanggil di thread latar (bukan main thread) untuk deteksi game foreground (No. 43).
    public static String queryForegroundPackage(Context ctx, long windowMs) {
        if (ctx == null || windowMs <= 0L || !hasUsageStatsPermission(ctx)) return null;
        try {
            UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) return null;
            long end = System.currentTimeMillis();
            long start = Math.max(0L, end - windowMs);
            UsageEvents events = usm.queryEvents(start, end);
            if (events == null) return null;
            UsageEvents.Event ev = new UsageEvents.Event();
            String latestPkg = null;
            long latestTs = -1L;
            while (events.hasNextEvent()) {
                events.getNextEvent(ev);
                int type = ev.getEventType();
                boolean resumed = (type == UsageEvents.Event.MOVE_TO_FOREGROUND)
                    || (Build.VERSION.SDK_INT >= 29 && type == UsageEvents.Event.ACTIVITY_RESUMED);
                if (resumed && ev.getPackageName() != null && ev.getTimeStamp() >= latestTs) {
                    latestTs = ev.getTimeStamp();
                    latestPkg = ev.getPackageName();
                }
            }
            return latestPkg;
        } catch (Exception e) {
            return null;
        }
    }

    // Pindai app terpasang yang bertanda kategori GAME untuk tawaran tambah ke launcher (No. 49).
    @SuppressWarnings("deprecation")
    public static List<GameStats.CustomGames.Entry> scanInstalledGameApps(Context ctx) {
        List<GameStats.CustomGames.Entry> out = new ArrayList<GameStats.CustomGames.Entry>();
        if (ctx == null) return out;
        try {
            PackageManager pm = ctx.getPackageManager();
            if (pm == null) return out;
            String selfPkg = ctx.getPackageName();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            if (apps == null) return out;
            for (ApplicationInfo ai : apps) {
                if (ai == null || !isSafePackageName(ai.packageName)) continue;
                if (ai.packageName.equals(selfPkg) || Games.isKnownGame(ai.packageName)) continue;
                boolean isGame = (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME)
                    || ((ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0);
                if (!isGame) continue;
                if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue;
                CharSequence cs = null;
                try { cs = pm.getApplicationLabel(ai); } catch (Exception ignored) {}
                String label = GameStats.CustomGames.sanitizeLabel(cs != null ? cs.toString() : null, ai.packageName);
                out.add(new GameStats.CustomGames.Entry(ai.packageName, label));
            }
            Collections.sort(out, new Comparator<GameStats.CustomGames.Entry>() {
                @Override public int compare(GameStats.CustomGames.Entry a, GameStats.CustomGames.Entry b) {
                    return a.label.compareToIgnoreCase(b.label);
                }
            });
        } catch (Exception ignored) {}
        return out;
    }

    // Info versi dan waktu update terakhir dari PackageManager untuk kartu launcher (No. 87).
    public static final class GamePkgInfo {
        public final boolean installed;
        public final String versionName;
        public final long lastUpdateTime;
        public GamePkgInfo(boolean installed, String versionName, long lastUpdateTime) {
            this.installed = installed;
            this.versionName = versionName;
            this.lastUpdateTime = lastUpdateTime;
        }
    }

    public static GamePkgInfo readGamePkgInfo(Context ctx, String pkg) {
        if (ctx == null || pkg == null || pkg.isEmpty()) return new GamePkgInfo(false, null, 0L);
        try {
            PackageManager pm = ctx.getPackageManager();
            if (pm == null) return new GamePkgInfo(false, null, 0L);
            android.content.pm.PackageInfo pi = pm.getPackageInfo(pkg, 0);
            if (pi == null) return new GamePkgInfo(false, null, 0L);
            return new GamePkgInfo(true, pi.versionName, pi.lastUpdateTime);
        } catch (Exception e) {
            return new GamePkgInfo(false, null, 0L);
        }
    }

    // Baca RAM PSS (KB) proses game yang sedang berjalan (No. 85). Kembalikan map kosong bila tersembunyi sistem.
    public static Map<String, Integer> queryGamesRamPssKb(Context ctx, Set<String> targetPkgs) {
        Map<String, Integer> pssByPkg = new HashMap<String, Integer>();
        if (ctx == null || targetPkgs == null || targetPkgs.isEmpty()) return pssByPkg;
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            try {
                List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
                if (procs != null && !procs.isEmpty()) {
                    List<ActivityManager.RunningAppProcessInfo> matched = new ArrayList<ActivityManager.RunningAppProcessInfo>();
                    List<String> matchedPkgs = new ArrayList<String>();
                    for (ActivityManager.RunningAppProcessInfo p : procs) {
                        if (p == null || p.pid <= 0) continue;
                        String pkg = (p.pkgList != null && p.pkgList.length > 0) ? p.pkgList[0] : p.processName;
                        if (pkg != null && pkg.indexOf(':') > 0) pkg = pkg.substring(0, pkg.indexOf(':'));
                        if (pkg == null || !targetPkgs.contains(pkg)) continue;
                        matched.add(p);
                        matchedPkgs.add(pkg);
                    }
                    if (!matched.isEmpty()) {
                        int[] pids = new int[matched.size()];
                        for (int i = 0; i < matched.size(); i++) pids[i] = matched.get(i).pid;
                        Debug.MemoryInfo[] infos = am.getProcessMemoryInfo(pids);
                        if (infos != null) {
                            for (int i = 0; i < Math.min(matched.size(), infos.length); i++) {
                                if (infos[i] == null) continue;
                                int pss = infos[i].getTotalPss();
                                if (pss <= 0) continue;
                                String pkg = matchedPkgs.get(i);
                                Integer prev = pssByPkg.get(pkg);
                                pssByPkg.put(pkg, (prev == null ? 0 : prev) + pss);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        if (pssByPkg.isEmpty() && ShizukuHelper.isGranted()) {
            try {
                ShizukuHelper.Result r = ShizukuHelper.exec("dumpsys meminfo", 5000);
                if (r.ok && r.out != null) {
                    boolean inSection = false;
                    String[] lines = r.out.split("\n");
                    for (String line : lines) {
                        if (!inSection) {
                            if (line.contains("Total PSS by process:")) inSection = true;
                            continue;
                        }
                        if (line.contains("Total PSS by OOM") || line.contains("Total PSS by category")) break;
                        RamApp parsed = parseDumpsysMeminfoLine(line);
                        if (parsed == null || !targetPkgs.contains(parsed.pkg)) continue;
                        Integer prev = pssByPkg.get(parsed.pkg);
                        pssByPkg.put(parsed.pkg, (prev == null ? 0 : prev) + parsed.pssKb);
                    }
                }
            } catch (Exception ignored) {}
        }
        return pssByPkg;
    }

    // Daftar app paling sering dipakai di foreground (UsageStats N hari terakhir) untuk No. 89.
    public static List<NetworkTools.HeavyUsage.UsageApp> queryTopUsageApps(
            Context ctx, int days, int maxCount, String activeGamePkg) {
        List<NetworkTools.HeavyUsage.UsageApp> empty = new ArrayList<NetworkTools.HeavyUsage.UsageApp>();
        if (ctx == null || days <= 0 || maxCount <= 0 || !hasUsageStatsPermission(ctx)) return empty;
        try {
            UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
            PackageManager pm = ctx.getPackageManager();
            if (usm == null || pm == null) return empty;
            long end = System.currentTimeMillis();
            long start = Math.max(0L, end - days * 24L * 60L * 60L * 1000L);
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end);
            if (stats == null || stats.isEmpty()) return empty;

            Map<String, Long> fgByPkg = new HashMap<String, Long>();
            for (UsageStats us : stats) {
                if (us == null || us.getPackageName() == null) continue;
                long fg = us.getTotalTimeInForeground();
                if (fg <= 0L) continue;
                Long prev = fgByPkg.get(us.getPackageName());
                fgByPkg.put(us.getPackageName(), (prev == null ? 0L : prev) + fg);
            }

            Set<String> launchers = new HashSet<String>();
            try {
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                List<ResolveInfo> ris = pm.queryIntentActivities(home, 0);
                if (ris != null) {
                    for (ResolveInfo ri : ris) {
                        if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null) {
                            launchers.add(ri.activityInfo.packageName);
                        }
                    }
                }
            } catch (Exception ignored) {}

            List<NetworkTools.HeavyUsage.UsageApp> raw = new ArrayList<NetworkTools.HeavyUsage.UsageApp>();
            for (Map.Entry<String, Long> e : fgByPkg.entrySet()) {
                String pkg = e.getKey();
                if (!isEligibleInstalledApp(pm, pkg)) continue;
                String label = pkg;
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                    CharSequence cs = pm.getApplicationLabel(ai);
                    if (cs != null && cs.length() > 0) label = cs.toString();
                } catch (Exception ignored) {}
                raw.add(new NetworkTools.HeavyUsage.UsageApp(pkg, label, e.getValue()));
            }
            return NetworkTools.HeavyUsage.filterAndSortTop(
                raw, ctx.getPackageName(), activeGamePkg, launchers, maxCount);
        } catch (Exception e) {
            return empty;
        }
    }

    @SuppressWarnings("deprecation")
    public static float readRefreshRate(Context ctx) {
        if (ctx == null) return 0f;
        try {
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            if (wm == null) return 0f;
            Display d = wm.getDefaultDisplay();
            return d != null ? d.getRefreshRate() : 0f;
        } catch (Exception e) {
            return 0f;
        }
    }

    public static final class StorageInfo {
        public final long totalMb, availMb;
        StorageInfo(long t, long a) { totalMb = t; availMb = a; }
    }

    public static StorageInfo readInternalStorage() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long total = sf.getTotalBytes() / (1024L * 1024L);
            long avail = sf.getAvailableBytes() / (1024L * 1024L);
            return new StorageInfo(total, avail);
        } catch (Exception e) {
            return new StorageInfo(-1, -1);
        }
    }

    public static long readFreeStorageMb() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            return sf.getAvailableBytes() / (1024L * 1024L);
        } catch (Exception e) {
            return -1;
        }
    }

    public static String formatTextOrDash(String s) {
        if (s == null) return "-";
        String t = s.trim();
        if (t.isEmpty() || "unknown".equalsIgnoreCase(t)) return "-";
        return t;
    }

    public static String formatModel(String manufacturer, String model) {
        String mfg = formatTextOrDash(manufacturer);
        String mdl = formatTextOrDash(model);
        if ("-".equals(mfg)) return mdl;
        if ("-".equals(mdl)) return mfg;
        if (mdl.toLowerCase(Locale.US).startsWith(mfg.toLowerCase(Locale.US))) return mdl;
        return mfg + " " + mdl;
    }

    public static String formatAndroid(String release, int sdkInt) {
        String rel = formatTextOrDash(release);
        if (!"-".equals(rel) && sdkInt > 0) return "Android " + rel + " (API " + sdkInt + ")";
        if (!"-".equals(rel)) return "Android " + rel;
        if (sdkInt > 0) return "API " + sdkInt;
        return "-";
    }

    public static String formatSizeMb(long mb) {
        if (mb < 0) return "-";
        if (mb >= 1024L) return String.format(Locale.US, "%.1f GB", mb / 1024.0);
        return mb + " MB";
    }

    public static String formatTotalFreeMb(long totalMb, long availMb) {
        if (totalMb <= 0) return "-";
        if (availMb >= 0) return formatSizeMb(totalMb) + " total · " + formatSizeMb(availMb) + " bebas";
        return formatSizeMb(totalMb) + " total";
    }

    public static String formatDisplay(int widthPx, int heightPx, float hz) {
        boolean hasRes = widthPx > 0 && heightPx > 0;
        boolean hasHz = hz > 0f;
        if (hasRes && hasHz) return widthPx + " x " + heightPx + " px · " + Math.round(hz) + " Hz";
        if (hasRes) return widthPx + " x " + heightPx + " px";
        if (hasHz) return Math.round(hz) + " Hz";
        return "-";
    }

    public static String formatBattery(int levelPct, float tempC) {
        boolean hasLvl = levelPct >= 0;
        boolean hasTemp = tempC >= 0f;
        if (hasLvl && hasTemp) return String.format(Locale.US, "%d%% · %.1f °C", levelPct, tempC);
        if (hasLvl) return levelPct + "%";
        if (hasTemp) return String.format(Locale.US, "%.1f °C", tempC);
        return "-";
    }

    /**
     * Ping host dengan InetAddress.isReachable lalu fallback TCP connect ke port tujuan.
     * Mengembalikan ms >= 1 jika merespons, atau -1 jika timeout/offline/diblokir.
     */
    public static int pingHostMs(String host, int port, int timeoutMs) {
        if (host == null || host.trim().isEmpty()) return -1;
        int effTimeout = timeoutMs > 0 ? timeoutMs : 1500;
        int effPort = (port > 0 && port <= 65535) ? port : 443;
        try {
            InetAddress addr = InetAddress.getByName(host.trim());
            long t0 = System.nanoTime();
            if (addr.isReachable(effTimeout)) {
                return (int) Math.max(1, (System.nanoTime() - t0) / 1_000_000L);
            }
            long t1 = System.nanoTime();
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(addr, effPort), effTimeout);
                return (int) Math.max(1, (System.nanoTime() - t1) / 1_000_000L);
            } finally {
                try { s.close(); } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            return -1;
        }
    }

    /** Ping referensi 8.8.8.8:53 (mengembalikan ms >= 1 atau -1 jika gagal/offline). */
    public static int pingDnsMs(int timeoutMs) {
        return pingHostMs("8.8.8.8", 53, timeoutMs);
    }

    // Status thermal sistem Android API 29+ (No. 98, bukan suhu CPU langsung).
    public static final class Thermal {
        public static final int UNSUPPORTED = -1;
        public static final int COLOR_BAD = 0xFFB04A3A;
        public static final String HONEST_NOTE =
            "Status thermal dilaporkan sistem Android, bukan suhu CPU langsung.";
        public static final String UNSUPPORTED_NOTE = "tidak didukung perangkat ini";

        public static String labelForStatus(int status) {
            switch (status) {
                case 0: return "Normal";
                case 1: return "Ringan";
                case 2: return "Sedang";
                case 3: return "Berat";
                case 4: return "Kritis";
                case 5: return "Darurat";
                case 6: return "Mati";
                default: return "—";
            }
        }

        public static int colorForStatus(int status) {
            if (status < 0) return ThemeSpec.TEXT_MUTED;
            if (status == 0) return ThemeSpec.ASH_WHITE;
            if (status == 1) return ThemeSpec.ACCENT_GLOW;
            if (status == 2) return ThemeSpec.ACCENT;
            return COLOR_BAD;
        }

        public static String formatHudSegment(int status) {
            return "Thermal " + labelForStatus(status);
        }

        public static String formatPanelSegment(int status, boolean supported) {
            if (!supported) {
                return "Thermal: — (" + UNSUPPORTED_NOTE + ")";
            }
            return "Thermal: " + labelForStatus(status);
        }

        public static int readStatus(Context ctx) {
            if (ctx == null || Build.VERSION.SDK_INT < 29) return UNSUPPORTED;
            try {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                return pm != null ? pm.getCurrentThermalStatus() : UNSUPPORTED;
            } catch (Exception e) {
                return UNSUPPORTED;
            }
        }
    }

    // Gate pembacaan suhu baterai hanya saat Game Mode aktif (No. 128).
    public static final class TempGate {
        public static final String SUBLABEL_FROZEN = "diperbarui saat Game Mode aktif";

        public static boolean shouldPollTemp(boolean gameModeActive) {
            return gameModeActive;
        }

        public static String formatDisplayTemp(boolean gameModeActive, float liveTempC, float frozenTempC) {
            float effective = gameModeActive ? liveTempC : frozenTempC;
            if (effective >= 0f) {
                return String.format(Locale.US, "%.1f°C", effective);
            }
            return "—";
        }
    }

    // Info ukuran APK dan pemakaian RAM PSS LingXuan sendiri untuk About (No. 139).
    public static final class AppSelfInfo {
        public static final String CARD_TITLE = "Aplikasi LingXuan";
        public static final String PSS_HONEST_NOTE =
            "PSS adalah perkiraan pemakaian memori proses LingXuan saat ini (termasuk porsi memori bersama).";

        public static String formatApkSizeBytes(long bytes) {
            if (bytes <= 0L) return "—";
            if (bytes < 1024L * 1024L) {
                return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
            }
            return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
        }

        public static String formatPssKb(int pssKb) {
            if (pssKb <= 0) return "—";
            return String.format(Locale.US, "%.1f MB", pssKb / 1024.0);
        }

        public static String formatVersion(String versionName, int versionCode) {
            String vn = (versionName != null && !versionName.trim().isEmpty()) ? versionName.trim() : "—";
            if (versionCode > 0) return vn + " (versionCode " + versionCode + ")";
            return vn;
        }

        public static long readApkSizeBytes(Context ctx) {
            if (ctx == null) return -1L;
            try {
                ApplicationInfo ai = ctx.getApplicationInfo();
                if (ai == null || ai.sourceDir == null || ai.sourceDir.isEmpty()) return -1L;
                File f = new File(ai.sourceDir);
                return (f.exists() && f.isFile()) ? f.length() : -1L;
            } catch (Exception e) {
                return -1L;
            }
        }

        public static int readSelfPssKb(Context ctx) {
            if (ctx == null) return -1;
            try {
                ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
                if (am == null) return -1;
                Debug.MemoryInfo[] infos = am.getProcessMemoryInfo(new int[] { Process.myPid() });
                if (infos != null && infos.length > 0 && infos[0] != null) {
                    int pss = infos[0].getTotalPss();
                    return pss > 0 ? pss : -1;
                }
            } catch (Exception ignored) {}
            return -1;
        }
    }

    // Status koneksi di panel & HUD (No. 119): tanpa izin baru (tanpa ACCESS_NETWORK_STATE /
    // ACCESS_WIFI_STATE) — transport dibaca dari NetworkInterface yang aktif, level sinyal
    // WiFi dibaca dari /proc/net/wireless (link quality 0-70). Bila level tidak terbaca,
    // hanya jenis koneksi yang tampil. SSID tidak pernah dibaca (butuh izin lokasi).
    public static final class ConnStatus {
        public static final int TYPE_UNKNOWN = -1;
        public static final int TYPE_OFFLINE = 0;
        public static final int TYPE_WIFI = 1;
        public static final int TYPE_CELLULAR = 2;
        public static final int TYPE_ETHERNET = 3;

        public static final int SIGNAL_UNKNOWN = -1;
        public static final int SIGNAL_WEAK = 0;
        public static final int SIGNAL_MEDIUM = 1;
        public static final int SIGNAL_STRONG = 2;

        public static final String HONEST_NOTE =
            "Jenis koneksi dibaca dari antarmuka jaringan yang aktif; level sinyal WiFi dibaca dari /proc/net/wireless. "
            + "Tanpa izin lokasi, SSID tidak ditampilkan. Bila level sinyal tidak terbaca, hanya jenis koneksi yang tampil.";

        public static final class Status {
            public final int type;
            public final int signal;

            public Status(int type, int signal) {
                this.type = type;
                this.signal = signal;
            }
        }

        /** Link quality /proc/net/wireless (0-70) ke level sinyal 3 tingkat. */
        public static int levelForLinkQuality(int quality) {
            if (quality < 0) return SIGNAL_UNKNOWN;
            if (quality < 25) return SIGNAL_WEAK;
            if (quality < 45) return SIGNAL_MEDIUM;
            return SIGNAL_STRONG;
        }

        public static String signalLabel(int signal) {
            if (signal == SIGNAL_WEAK) return "Lemah";
            if (signal == SIGNAL_MEDIUM) return "Sedang";
            if (signal == SIGNAL_STRONG) return "Kuat";
            return "";
        }

        /** Parse isi /proc/net/wireless: "wlan0: 0000   60.  -42. ..." jadi link quality 60, -1 bila tidak ketemu. */
        public static int parseWirelessQuality(String content) {
            if (content == null || content.isEmpty()) return -1;
            String[] lines = content.split("\n");
            for (String line : lines) {
                if (line == null) continue;
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("Inter-") || t.startsWith("face")) continue;
                int colon = t.indexOf(':');
                if (colon <= 0) continue;
                String iface = t.substring(0, colon).trim();
                if (!iface.startsWith("wlan")) continue;
                String rest = t.substring(colon + 1).trim();
                String[] parts = rest.split("\\s+");
                if (parts.length < 2) return -1;
                try {
                    String q = parts[1].replace(".", "").trim();
                    int val = Integer.parseInt(q);
                    return (val >= 0 && val <= 100) ? val : -1;
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
            return -1;
        }

        /** Tentukan transport dari nama antarmuka yang aktif (pure). WiFi menang bila ikut aktif. */
        public static int detectTransport(Set<String> upIfaceNames) {
            if (upIfaceNames == null || upIfaceNames.isEmpty()) return TYPE_OFFLINE;
            boolean cellular = false;
            boolean ethernet = false;
            for (String name : upIfaceNames) {
                if (name == null) continue;
                String n = name.trim().toLowerCase(Locale.US);
                if (n.startsWith("wlan")) return TYPE_WIFI;
                if (n.startsWith("rmnet") || n.startsWith("ccmni") || n.startsWith("ppp")) cellular = true;
                if (n.startsWith("eth") || n.startsWith("en")) ethernet = true;
            }
            if (cellular) return TYPE_CELLULAR;
            if (ethernet) return TYPE_ETHERNET;
            return TYPE_UNKNOWN;
        }

        public static String formatStatus(Status s) {
            if (s == null) return "—";
            switch (s.type) {
                case TYPE_WIFI: {
                    String sig = signalLabel(s.signal);
                    return sig.isEmpty() ? "WiFi" : "WiFi · Sinyal " + sig;
                }
                case TYPE_CELLULAR: return "Data Seluler";
                case TYPE_ETHERNET: return "Ethernet";
                case TYPE_OFFLINE: return "Offline";
                default: return "—";
            }
        }

        public static String formatShortHud(Status s) {
            if (s == null) return "—";
            switch (s.type) {
                case TYPE_WIFI: {
                    String sig = signalLabel(s.signal);
                    return sig.isEmpty() ? "WiFi" : "WiFi " + sig;
                }
                case TYPE_CELLULAR: return "Data";
                case TYPE_ETHERNET: return "Ethernet";
                case TYPE_OFFLINE: return "Offline";
                default: return "—";
            }
        }

        /** Baca status koneksi saat ini tanpa izin baru; UNKNOWN bila tidak terbaca. */
        public static Status read() {
            Set<String> up = new HashSet<String>();
            try {
                Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
                while (ifaces != null && ifaces.hasMoreElements()) {
                    NetworkInterface ni = ifaces.nextElement();
                    if (ni == null) continue;
                    try {
                        if (ni.isUp() && !ni.isLoopback()) up.add(ni.getName());
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}
            int type = detectTransport(up);
            int signal = SIGNAL_UNKNOWN;
            if (type == TYPE_WIFI) {
                signal = levelForLinkQuality(parseWirelessQuality(readProcNetWireless()));
            }
            return new Status(type, signal);
        }

        private static String readProcNetWireless() {
            BufferedReader br = null;
            try {
                br = new BufferedReader(new FileReader("/proc/net/wireless"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
                return sb.toString();
            } catch (Exception e) {
                return "";
            } finally {
                if (br != null) {
                    try { br.close(); } catch (Exception ignored) {}
                }
            }
        }
    }

    // Pemakaian data per game (No. 105): TrafficStats per UID.
    // Counter reset tiap HP dinyalakan, jadi labelnya jujur "sejak HP dinyalakan",
    // bukan total bulanan atau total selamanya.
    public static final class GameDataUsage {
        public static final String HONEST_LABEL = "Data sejak HP dinyalakan";
        public static final String HONEST_NOTE =
            "Counter data TrafficStats reset setiap HP dinyalakan, jadi angka ini "
            + "bukan total bulanan atau total selamanya.";

        public static String formatDataBytes(long bytes) {
            if (bytes < 0L) return "—";
            if (bytes < 1024L) return bytes + " B";
            if (bytes < 1024L * 1024L) {
                return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
            }
            if (bytes < 1024L * 1024L * 1024L) {
                return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
            }
            return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        }

        /** Total rx+tx sejak boot untuk satu paket; -1 bila UID tidak terbaca atau tidak didukung. */
        public static long readGameDataBytes(Context ctx, String pkg) {
            if (ctx == null || pkg == null || pkg.isEmpty()) return -1L;
            try {
                PackageManager pm = ctx.getPackageManager();
                if (pm == null) return -1L;
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                if (ai == null) return -1L;
                int uid = ai.uid;
                long rx = TrafficStats.getUidRxBytes(uid);
                long tx = TrafficStats.getUidTxBytes(uid);
                if (rx < 0L && tx < 0L) return -1L;
                return Math.max(0L, rx) + Math.max(0L, tx);
            } catch (Exception e) {
                return -1L;
            }
        }
    }

    // Ukuran game di launcher (No. 115): total via StorageStatsManager bila izin
    // Akses Penggunaan diberikan, fallback ke ukuran file APK saja.
    public static final class GameSize {
        public static final String LABEL_TOTAL = "Total";
        public static final String LABEL_APK_ONLY = "APK saja";

        public static final class Result {
            public final long bytes;
            public final boolean isTotal;
            public Result(long bytes, boolean isTotal) {
                this.bytes = bytes;
                this.isTotal = isTotal;
            }
        }

        public static String formatGameSizeBytes(long bytes) {
            if (bytes < 0L) return "—";
            return GameDataUsage.formatDataBytes(bytes);
        }

        public static String formatSizeLine(long bytes, boolean isTotal) {
            if (bytes < 0L) return "—";
            return formatGameSizeBytes(bytes) + " (" + (isTotal ? LABEL_TOTAL : LABEL_APK_ONLY) + ")";
        }

        /** Ukuran total (app + data + cache) atau fallback ukuran APK; -1 bila keduanya gagal. */
        public static Result queryGameSize(Context ctx, String pkg) {
            if (ctx == null || pkg == null || pkg.isEmpty()) return new Result(-1L, false);
            if (Build.VERSION.SDK_INT >= 26 && hasUsageStatsPermission(ctx)) {
                try {
                    StorageManager sm = (StorageManager) ctx.getSystemService(Context.STORAGE_SERVICE);
                    StorageStatsManager ssm = (StorageStatsManager) ctx.getSystemService(Context.STORAGE_STATS_SERVICE);
                    if (sm != null && ssm != null) {
                        StorageStats st = ssm.queryStatsForPackage(
                            StorageManager.UUID_DEFAULT, pkg, Process.myUserHandle());
                        if (st != null) {
                            long total = st.getAppBytes() + st.getDataBytes() + st.getCacheBytes();
                            if (total >= 0L) return new Result(total, true);
                        }
                    }
                } catch (Exception ignored) {}
            }
            try {
                PackageManager pm = ctx.getPackageManager();
                if (pm == null) return new Result(-1L, false);
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                if (ai == null || ai.sourceDir == null || ai.sourceDir.isEmpty()) {
                    return new Result(-1L, false);
                }
                File apk = new File(ai.sourceDir);
                if (!apk.exists() || !apk.isFile()) return new Result(-1L, false);
                long len = apk.length();
                return len > 0L ? new Result(len, false) : new Result(-1L, false);
            } catch (Exception e) {
                return new Result(-1L, false);
            }
        }
    }
}
