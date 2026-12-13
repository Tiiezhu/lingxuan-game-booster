package com.tiiezhu.gamebooster;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.io.File;
import java.util.Locale;

/**
 * Bypass Charging (jujur): mode pengingat + pantau panas baterai saat Game Mode aktif & HP di-charge.
 * TIDAK menulis sysfs (menulis sysfs butuh root; Shizuku uid 2000 tidak dapat mengontrol sirkuit charging).
 */
public final class BypassCharging {

    private static final String CH_ID = "game_booster_charge_alert";
    private static final int NOTIF_ID = 102;

    private BypassCharging() {}

    /** Spesifikasi & logika murni Java (dapat diverifikasi SelfCheck tanpa android.jar). */
    public static final class Spec {
        public static final String TITLE = "Bypass Charging";
        public static final String HONEST_NOTE =
            "Ini mode pengingat dan pantau panas, bukan bypass hardware. "
            + "App biasa dan Shizuku uid 2000 tidak bisa menghentikan pengisian baterai atau menulis sysfs.";
        public static final String XARENA_NOTE =
            "Bila XArena HP kamu punya Bypass Charging bawaan, nyalakan dari sana";
        public static final String BTN_OPEN_XARENA = "Buka XArena";

        public static final String PREF_ENABLED = "bypass_remind_enabled";
        public static final String PREF_LIMIT_PCT = "bypass_limit_pct";

        public static final int[] LIMIT_OPTIONS = { 70, 80, 90 };
        public static final int DEFAULT_LIMIT_PCT = 80;

        /** Jalur sysfs umum yang hanya dicek read-only (tidak pernah ditulis). */
        public static final String[] KNOWN_SYSFS_PATHS = {
            "/sys/class/power_supply/battery/charging_enabled",
            "/sys/class/power_supply/battery/input_suspend",
            "/sys/class/power_supply/battery/battery_charging_enabled",
            "/sys/class/power_supply/battery/mmi_charging_enable",
            "/sys/class/power_supply/charger/bypass_charging",
            "/sys/devices/platform/charger/bypass_charger"
        };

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
                return "Cek sysfs (read-only): tidak didukung di HP ini";
            }
            return "Cek sysfs (read-only): didukung secara jalur (" + foundPath
                + "), tetapi menulis butuh root dan app tidak menulis sysfs";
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
    }

    /** Cek read-only (hanya File.exists / canRead, tanpa pernah membuka stream tulis). */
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
