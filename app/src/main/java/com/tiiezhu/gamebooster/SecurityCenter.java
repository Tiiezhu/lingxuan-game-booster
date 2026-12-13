package com.tiiezhu.gamebooster;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pusat Keamanan: inventaris izin jujur + pernyataan privasi offline + runtime SelfCheck keamanan.
 * Murni Java agar dapat diverifikasi SelfCheck tanpa android.jar.
 */
public final class SecurityCenter {

    private SecurityCenter() {}

    public static final class Spec {
        public static final String TITLE = "Pusat Keamanan";
        public static final String BTN_RUN_CHECK = "Periksa Keamanan";

        /** Daftar izin utama yang ditampilkan beserta fungsinya: { nama, konstanta, fungsi }. */
        public static final String[][] DISPLAY_PERMISSIONS = {
            { "Overlay", "android.permission.SYSTEM_ALERT_WINDOW",
              "Menampilkan tab tepi GB, panel asisten in-game, HUD FPS, Mode View, dan crosshair" },
            { "Tulis Pengaturan", "android.permission.WRITE_SETTINGS",
              "Mengatur kecerahan layar, rotasi otomatis, dan refresh rate" },
            { "Rekam Audio", "android.permission.RECORD_AUDIO",
              "Merekam suara di Voice Changer offline atau tangkap audio internal Sound Radar" },
            { "Shizuku", "moe.shizuku.manager.permission.API_V23",
              "Menjalankan perintah shell non-root (uid 2000) hanya bila diizinkan pengguna" }
        };

        /** Seluruh izin yang dideklarasikan di AndroidManifest.xml. */
        public static final String[] DECLARED_MANIFEST_PERMS = {
            "android.permission.INTERNET",
            "android.permission.KILL_BACKGROUND_PROCESSES",
            "android.permission.QUERY_ALL_PACKAGES",
            "android.permission.PACKAGE_USAGE_STATS",
            "android.permission.WRITE_SETTINGS",
            "android.permission.WRITE_SECURE_SETTINGS",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_SYNC_SETTINGS",
            "android.permission.WRITE_SYNC_SETTINGS",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "moe.shizuku.manager.permission.API_V23"
        };

        public static final String[] HONEST_STATEMENTS = {
            "Data pribadi tidak dikirim ke mana pun (koneksi internet hanya untuk ping 8.8.8.8, tes ping/unduh, dan cek update saat diminta user)",
            "Tanpa login, tanpa akun, dan tanpa menyimpan kata sandi",
            "Shizuku hanya berjalan bila user memasang dan memberi izin secara langsung",
            "Bypass Charging adalah kontrol pengisian best-effort lewat Shizuku dengan nilai dari tabel tetap, bukan bypass perangkat keras",
            "Aplikasi tidak mengklaim sertifikasi keamanan pihak ketiga"
        };

        public static List<String> findUnexpectedPermissions(String[] requested) {
            List<String> extra = new ArrayList<String>();
            if (requested == null) return extra;
            Set<String> allowed = new HashSet<String>(Arrays.asList(DECLARED_MANIFEST_PERMS));
            for (String p : requested) {
                if (p != null && !allowed.contains(p)) {
                    extra.add(p);
                }
            }
            return extra;
        }

        public static String buildReport(boolean noFakeMetricsOk, int activeButtons, int totalButtons,
                                         List<String> unexpectedPerms, boolean bypassReadOnlyOk) {
            boolean buttonsOk = totalButtons > 0 && activeButtons == totalButtons;
            boolean permsOk = unexpectedPerms != null && unexpectedPerms.isEmpty();
            StringBuilder sb = new StringBuilder();
            sb.append(noFakeMetricsOk ? "[OK] " : "[PERIKSA] ")
                .append("Tidak ada angka palsu: metrik dibaca langsung dari sistem dan fallback '-'")
                .append('\n');
            sb.append(buttonsOk ? "[OK] " : "[PERIKSA] ")
                .append("Tidak ada tombol mati: ").append(activeButtons).append('/').append(totalButtons)
                .append(" kontrol utama terpasang listener")
                .append('\n');
            sb.append(permsOk ? "[OK] " : "[PERIKSA] ")
                .append("Izin sesuai daftar: ")
                .append(permsOk ? "semua izin manifest cocok daftar resmi"
                    : ("ditemukan izin di luar daftar: " + unexpectedPerms))
                .append('\n');
            sb.append(bypassReadOnlyOk ? "[OK] " : "[PERIKSA] ")
                .append("Bypass Charging jujur: kontrol best-effort terverifikasi baca-balik, bukan bypass perangkat keras");
            return sb.toString();
        }
    }

    // Mode Tes Live Terpadu (No. 91): status jujur tanpa pemalsuan.
    public static final class LiveCheck {
        public static final String TITLE = "Tes Live Terpadu";
        public static final String BTN_RUN_ALL = "Jalankan Semua Tes";
        public static final String HONEST_NOTE =
            "Memeriksa izin dan kemampuan nyata di perangkat saat ini. Tidak ada hasil yang dipalsukan.";

        public static final String STATUS_PASS = "[Lolos]";
        public static final String STATUS_FAIL = "[Gagal]";
        public static final String STATUS_UNTESTED = "[Belum diuji]";
        public static final String STATUS_UNAVAILABLE = "[Tidak dapat diperiksa]";

        public static final String FIX_NONE = "";
        public static final String FIX_SHIZUKU_PERM = "shizuku_perm";
        public static final String FIX_SHIZUKU_OPEN = "shizuku_open";
        public static final String FIX_SHIZUKU_GUIDE = "shizuku_guide";
        public static final String FIX_OVERLAY = "overlay";
        public static final String FIX_USAGE = "usage";
        public static final String FIX_NOTIF = "notif";
        public static final String FIX_TOOLS = "tools";
        public static final String FIX_AUDIO_PERM = "audio_perm";
        public static final String FIX_CALIBRATE = "calibrate";
        public static final String FIX_STORAGE = "storage";

        public static final String[] CHECK_NAMES = {
            "Shizuku",
            "Overlay",
            "Akses Penggunaan (UsageStats)",
            "Akses Notifikasi",
            "MediaProjection",
            "Tangkap Audio",
            "Tulis Penyimpanan"
        };

        public static final class Item {
            public final String name;
            public final String status;
            public final String detail;
            public final String fixAction;
            public final String fixLabel;

            public Item(String name, String status, String detail, String fixAction, String fixLabel) {
                this.name = name != null ? name : "";
                this.status = status != null ? status : STATUS_UNTESTED;
                this.detail = detail != null ? detail : "";
                this.fixAction = fixAction != null ? fixAction : FIX_NONE;
                this.fixLabel = fixLabel != null ? fixLabel : "";
            }

            public String toLogLine() {
                return "[TES-LIVE] " + name + " " + status + " " + detail;
            }
        }

        public static List<Item> initialUntestedItems() {
            List<Item> list = new ArrayList<Item>(CHECK_NAMES.length);
            for (String n : CHECK_NAMES) {
                list.add(new Item(n, STATUS_UNTESTED, "Ketuk Jalankan Semua Tes untuk memeriksa.", FIX_NONE, ""));
            }
            return list;
        }

        public static Item evaluateMediaProjection(boolean activeNow) {
            if (activeNow) {
                return new Item("MediaProjection", STATUS_PASS, "Aktif sesi ini.", FIX_NONE, "");
            }
            return new Item(
                "MediaProjection",
                STATUS_UNTESTED,
                "Belum aktif, nyalakan Sound Radar atau Rekam untuk menguji.",
                FIX_TOOLS,
                "Buka Tools");
        }

        public static Item evaluateAudioCapture(int sdkInt, boolean hasRecordPerm, boolean hasProjection,
                                                String probeStatus, String probeLevelLabel, String probeErr) {
            if (sdkInt < 29) {
                return new Item("Tangkap Audio", STATUS_UNAVAILABLE,
                    "Tangkap audio internal butuh Android 10 (API 29) ke atas.", FIX_NONE, "");
            }
            if (!hasRecordPerm) {
                return new Item("Tangkap Audio", STATUS_FAIL,
                    "Izin RECORD_AUDIO belum aktif untuk AudioPlaybackCapture.", FIX_AUDIO_PERM, "Minta Izin");
            }
            if (!hasProjection) {
                return new Item("Tangkap Audio", STATUS_UNTESTED,
                    "MediaProjection belum aktif; nyalakan Sound Radar atau jalankan Kalibrasi untuk menguji.",
                    FIX_CALIBRATE, "Kalibrasi");
            }
            if ("ok".equals(probeStatus)) {
                String lvl = (probeLevelLabel != null && !probeLevelLabel.isEmpty()) ? (" (" + probeLevelLabel + ")") : "";
                return new Item("Tangkap Audio", STATUS_PASS, "Audio terdengar" + lvl + ".", FIX_NONE, "");
            }
            if ("silent".equals(probeStatus)) {
                return new Item("Tangkap Audio", STATUS_FAIL,
                    "Game ini tidak mengizinkan tangkap audio di perangkat ini.", FIX_NONE, "");
            }
            String reason = (probeErr != null && !probeErr.isEmpty()) ? probeErr : "buffer audio tidak terbaca";
            return new Item("Tangkap Audio", STATUS_FAIL, "Gagal menangkap audio: " + reason + ".", FIX_CALIBRATE, "Uji Ulang");
        }
    }
}
