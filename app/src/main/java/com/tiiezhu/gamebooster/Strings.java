package com.tiiezhu.gamebooster;

import android.content.SharedPreferences;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Centralized Indonesian/English UI strings (No. 67).
 * Indonesian is the default and automatic fallback for unmapped strings.
 */
public final class Strings {

    public static final String PREF_LANG = "lang";
    public static final String LANG_ID = "id";
    public static final String LANG_EN = "en";

    private static volatile String activeLang = LANG_ID;

    private static final Map<String, String> EN_MAP;

    static {
        Map<String, String> m = new HashMap<String, String>();

        // Sidebar and navigation
        m.put("Utama", "Main");
        m.put("Alat", "Tools");
        m.put("Sistem", "System");
        m.put("Tampilan landscape", "Landscape view");

        // Home panel
        m.put("Ruang Kontrol Game", "Game Control Room");
        m.put("Optimasi selesai", "Optimization complete");
        m.put("1. Dashboard Live — data sistem per detik", "1. Live Dashboard, real-time system metrics");
        m.put("Memindai data sistem", "Scanning system data");
        m.put("Semua toggle mengubah pengaturan sistem langsung", "Every toggle changes real system settings");
        m.put("Aktifkan Asisten Game", "Enable Game Assistant");
        m.put("Matikan Asisten Game", "Disable Game Assistant");
        m.put("Nonaktif", "Off");
        m.put("Aktif", "On");
        m.put("Siap", "Ready");
        m.put("Senyap, terang & tahan update", "Quiet, bright & hold updates");
        m.put("Hapus cache via Shizuku", "Clear cache via Shizuku");
        m.put("Profil Hemat (60Hz)", "Battery Saver profile (60Hz)");
        m.put("Mode penuh: 120Hz, terang, senyap", "Full mode: 120Hz, bright, quiet");
        m.put("Tutup app latar & hapus cache", "Stop background apps & trim cache");
        m.put("Hentikan sinkronisasi latar", "Pause background sync");
        m.put("Atur layar & driver (Flash clamp 60)", "Set refresh & driver (Flash clamped 60)");
        m.put("Terakhir dimainkan: belum ada", "Last played: none yet");
        m.put("Status: Siap", "Status: Ready");

        // Boost panel cards and buttons
        m.put("2. One-Tap BOOST", "2. One-Tap BOOST");
        m.put("2b. Optimasi RAM", "2b. RAM Optimizer");
        m.put("3. Profil Performa", "3. Performance Profiles");
        m.put("4. Game Mode", "4. Game Mode");
        m.put("9. Game Launcher (12 Game)", "9. Game Launcher (12 Games)");
        m.put("10. FPS Unlock (12 Game)", "10. FPS Unlock (12 Games)");
        m.put("Atur App Tutup & Lindungi", "Manage Close & Protect Apps");
        m.put("Bersihkan Sampah Sebelum Main", "Clean Junk Before Playing");
        m.put("Boost sekarang", "Boost Now");
        m.put("Pilih App Berat untuk Dihentikan", "Pick Heavy Apps to Stop");
        m.put("Bersihkan Cache Sistem", "Clean System Cache");
        m.put("Segarkan Daftar App Latar", "Refresh Background Apps");
        m.put("Stop app yang dipilih", "Stop Selected Apps");
        m.put("Cegah hidup lagi", "Restrict Restart");
        m.put("Pulihkan", "Restore");
        m.put("Hapus Cache (Shizuku)", "Clear Cache (Shizuku)");
        m.put("Hemat", "Eco");
        m.put("Seimbang", "Balanced");
        m.put("Kompetisi", "Competitive");
        m.put("Terapkan Ulang Profil Aktif", "Reapply Active Profile");
        m.put("Buka Izin Ubah Pengaturan Sistem", "Open Write Settings Permission");
        m.put("Aktifkan Game Mode", "Enable Game Mode");
        m.put("Matikan Game Mode & Kembalikan", "Disable Game Mode & Restore");
        m.put("Main + Boost", "Play + Boost");
        m.put("Buka Biasa", "Launch Normal");

        // Tools panel cards and buttons
        m.put("5. Floating Overlay", "5. Floating Overlay");
        m.put("6. Crosshair Overlay", "6. Crosshair Overlay");
        m.put("7. Voice Changer (Offline)", "7. Voice Changer (Offline)");
        m.put("7b. Voice Changer Live (via XArena)", "7b. Live Voice Changer (via XArena)");
        m.put("Buka Floating Overlay", "Open Floating Overlay");
        m.put("Tampilkan Crosshair", "Show Crosshair");
        m.put("Atur Posisi (Geser)", "Adjust Position (Drag)");
        m.put("Rekam Suara", "Record Voice");
        m.put("Putar Hasil", "Play Result");
        m.put("Simpan WAV", "Save WAV");
        m.put("Mode iPad View", "iPad View Mode");
        m.put("Pulihkan Layar", "Restore Display");
        m.put("Grafik Ping Selama Main", "In-Game Ping Graph");
        m.put("Tes Ping ke Server Game", "Game Server Ping Test");
        m.put("Mulai Tes Ping", "Start Ping Test");
        m.put("Menguji ping...", "Testing ping...");
        m.put("Tes Kecepatan Internet", "Internet Speed Test");
        m.put("Mulai Tes Unduh", "Start Download Test");
        m.put("Mengukur unduh...", "Measuring download...");
        m.put("Statistik Game", "Game Statistics");
        m.put("Bagikan Statistik Sesi (Gambar)", "Share Session Stats (Image)");
        m.put("Hapus Semua Statistik", "Clear All Statistics");
        m.put("Mode Turnamen", "Tournament Mode");
        m.put("Mulai Mode Turnamen", "Start Tournament Mode");
        m.put("DPI per Game", "DPI per Game");
        m.put("Volume Media per Game", "Media Volume per Game");
        m.put("Hapus", "Remove");
        m.put("Pemulihan Darurat", "Emergency Restore");
        m.put("Pulihkan Semua", "Restore All");
        m.put("Kalibrasi Sound Radar", "Sound Radar Calibration");
        m.put("Mulai Kalibrasi (3 dtk)", "Start Calibration (3s)");
        m.put("Terapkan Sensitivitas Rekomendasi", "Apply Recommended Sensitivity");

        // Settings panel cards and buttons
        m.put("Bahasa / Language", "Language / Bahasa");
        m.put("8. Shizuku", "8. Shizuku");
        m.put("Buka Aplikasi Shizuku", "Open Shizuku App");
        m.put("Minta Izin Shizuku", "Request Shizuku Permission");
        m.put("Tes Shizuku", "Test Shizuku");
        m.put("Panduan Aktifkan Shizuku", "Shizuku Setup Guide");
        m.put("Izin Sistem & Animasi", "System Permissions & Motion");
        m.put("Izin Pengaturan", "Settings Perm");
        m.put("Izin Overlay", "Overlay Perm");
        m.put("Bypass Charging", "Bypass Charging");
        m.put("Hemat Baterai Otomatis", "Auto Battery Saver");
        m.put("Auto-Boost Saat Game Dibuka", "Auto-Boost on Game Launch");
        m.put("Buka Pengaturan Akses Penggunaan", "Open Usage Access Settings");
        m.put("Mode Performa Saat Charging", "Charging Performance Mode");
        m.put("Ikuti Mode Hemat Sistem", "Follow System Power Saver");
        m.put("Jadwal Game Mode", "Game Mode Schedule");
        m.put("Jadwal Bersihkan Sampah Otomatis", "Auto Junk Clean Schedule");
        m.put("Penghemat Data Saat Main", "In-Game Data Saver");
        m.put("Peringatan FPS Turun", "FPS Drop Alert");
        m.put("Daftar App Tutup & Lindungi", "Always-Close & Protected Apps");
        m.put("Muat Daftar App", "Load App List");
        m.put("Aplikasi Paling Boros", "Most Used Foreground Apps");
        m.put("Muat Ulang Daftar", "Refresh List");
        m.put("Tutup", "Close");
        m.put("Tile Panel Cepat (Quick Settings)", "Quick Settings Tile");
        m.put("Tambah Tile ke Panel Cepat", "Add Tile to Quick Settings");
        m.put("Riwayat Notifikasi Diblokir", "Blocked Notification History");
        m.put("Buka Pengaturan Akses Notifikasi", "Open Notification Access Settings");
        m.put("Hapus Riwayat", "Clear History");
        m.put("Pusat Keamanan", "Security Center");
        m.put("Periksa Keamanan", "Run Security Check");
        m.put("Tes Live Terpadu", "Integrated Live Test");
        m.put("Jalankan Semua Tes", "Run All Tests");
        m.put("Pengingat Cabut Charger (100%)", "Unplug Charger Reminder (100%)");
        m.put("Hapus Cache Internal Mingguan", "Weekly Internal Cache Cleanup");
        m.put("11. Log Aktivitas", "11. Activity Log");
        m.put("Bersihkan Log", "Clear Log");

        // About panel
        m.put("Perangkat Kamu", "Your Device");
        m.put("Aplikasi LingXuan", "LingXuan App");
        m.put("Ukuran APK", "APK Size");
        m.put("RAM LingXuan", "LingXuan RAM");
        m.put("Versi", "Version");
        m.put("Model", "Model");
        m.put("Android", "Android");
        m.put("Chipset", "Chipset");
        m.put("RAM", "RAM");
        m.put("Layar", "Display");
        m.put("Baterai", "Battery");
        m.put("Penyimpanan", "Storage");
        m.put("Pembaruan LingXuan", "LingXuan Updates");
        m.put("Periksa Update", "Check for Updates");
        m.put("Catatan Penting", "Important Notes");

        // In-game panel buttons
        m.put("Boost Cepat", "Quick Boost");
        m.put("Mode View", "View Mode");
        m.put("Aktifkan Mode View", "Enable View Mode");
        m.put("Matikan Mode View", "Disable View Mode");
        m.put("Boost Sistem (Shizuku)", "System Boost (Shizuku)");
        m.put("Tangkap Layar", "Screenshot");
        m.put("Rekam Layar", "Record Screen");
        m.put("Berhenti Rekam", "Stop Recording");
        m.put("Buka LingXuan", "Open LingXuan");
        m.put("Stop Booster", "Stop Booster");
        m.put("Ciutkan", "Collapse");
        m.put("Pintasan Chat", "Chat Shortcuts");

        // Feature Guide (v2.11.0): chrome, permission titles, groups, and feature names
        m.put("Panduan Fitur", "Feature Guide");
        m.put("Buka Panduan Fitur", "Open Feature Guide");
        m.put("Kembali", "Back");
        m.put("Cari fitur...", "Search features...");
        m.put("Tidak ada fitur yang cocok dengan kata kunci tersebut.", "No features match your search.");
        m.put("Cara Mengaktifkan Izin", "How to Enable Permissions");
        m.put("Izinkan Setelan Terbatas (Android 13-16)", "Allow Restricted Settings (Android 13-16)");
        m.put("Overlay (Tampilkan di atas aplikasi lain)", "Overlay (Display over other apps)");
        m.put("Pairing Shizuku (Wireless Debugging)", "Shizuku Pairing (Wireless Debugging)");
        m.put("Utama & Boost", "Main & Boost");
        m.put("Otomatisasi", "Automation");
        m.put("Statistik", "Statistics");
        m.put("Jaringan", "Network");
        m.put("Keamanan", "Security");
        m.put("Dashboard Live", "Live Dashboard");
        m.put("One-Tap BOOST", "One-Tap BOOST");
        m.put("Optimasi RAM", "RAM Optimizer");
        m.put("Profil Performa (Hemat/Seimbang/Kompetisi)", "Performance Profiles (Eco/Balanced/Competitive)");
        m.put("Profil Kustom (maks 2)", "Custom Profiles (max 2)");
        m.put("Game Mode", "Game Mode");
        m.put("Game Launcher + Main + Boost", "Game Launcher + Play + Boost");
        m.put("FPS Unlock", "FPS Unlock");
        m.put("Pengingat Isi Daya", "Charging Reminder");
        m.put("Floating Overlay (HUD FPS)", "Floating Overlay (FPS HUD)");
        m.put("Panel Asisten In-Game (tab GB)", "In-Game Assistant Panel (GB tab)");
        m.put("Crosshair Overlay", "Crosshair Overlay");
        m.put("Voice Changer Offline", "Offline Voice Changer");
        m.put("Voice Changer Live via XArena", "Live Voice Changer via XArena");
        m.put("Sound Radar Langkah Kaki", "Footstep Sound Radar");
        m.put("Tangkap Layar (Panel)", "Screenshot (Panel)");
        m.put("Rekam Gameplay (Panel)", "Record Gameplay (Panel)");
        m.put("Pintasan Chat dari Panel", "In-Game Panel Chat Shortcuts");
        m.put("Hemat Baterai Otomatis (<20%)", "Auto Battery Saver (<20%)");
        m.put("Daftar App Selalu Ditutup & Dilindungi", "Always-Close & Protected Apps");
        m.put("Auto-Boost Saat Game Dibuka dari Luar", "Auto-Boost on External Game Launch");
        m.put("Deteksi Game Baru Otomatis", "Auto-Detect New Games");
        m.put("Boost Otomatis Saat RAM Menipis", "Auto-Boost on Low RAM");
        m.put("Quick Settings Tile", "Quick Settings Tile");
        m.put("Terakhir Dimainkan per Game", "Last Played per Game");
        m.put("RAM Tiap Game di Launcher", "Per-Game RAM in Launcher");
        m.put("Versi Game Terpasang", "Installed Game Version");
        m.put("Warna Ping di HUD & Panel", "Ping Color in HUD & Panel");
        m.put("Pusat Keamanan & Periksa Keamanan", "Security Center & Security Check");
        m.put("AppGuard (Integritas & Debugger)", "AppGuard (Integrity & Debugger)");
        m.put("Panel Shizuku & Pairing", "Shizuku Panel & Pairing");
        m.put("Tes Live Terpadu", "Integrated Live Test");
        m.put("Status Thermal di HUD & Panel", "Thermal Status in HUD & Panel");
        m.put("Pengingat Cabut Charger (100%)", "Unplug Charger Reminder (100%)");
        m.put("Pulihkan Otomatis bila Game Crash", "Auto-Restore on Game Crash");
        m.put("Hapus Cache Internal Mingguan", "Weekly Internal Cache Cleanup");
        m.put("Suhu Hanya Saat Game Mode", "Temperature Only During Game Mode");
        m.put("Aplikasi LingXuan (Ukuran APK & RAM)", "LingXuan App (APK Size & RAM)");
        // v2.14.0: judul/kolom baru (detail tetap Bahasa Indonesia, sama seperti cakupan v2.9/v2.11)
        m.put("Bagikan Profil Kustom", "Share Custom Profiles");
        m.put("Impor Profil Kustom", "Import Custom Profiles");
        m.put("Game Lama Tidak Dimainkan", "Games Not Played in a While");
        m.put("Pencapaian Pribadi", "Personal Achievements");
        m.put("Ukuran Game di Launcher", "Game Size in Launcher");
        m.put("Pemakaian Data per Game", "Data Usage per Game");
        m.put("Label Dukungan 120fps per Game", "120fps Support Label per Game");
        m.put("Hapus Statistik Lama Otomatis", "Auto-Clear Old Statistics");
        // v2.15.0: judul fitur baru (detail tetap Bahasa Indonesia, sama seperti cakupan v2.9/v2.11)
        m.put("Filter Notifikasi", "Notification Filter");
        m.put("Ikuti Penghemat Data Sistem", "Follow System Data Saver");
        m.put("Cek Update Otomatis Mingguan", "Weekly Auto Update Check");
        m.put("Warna FPS di HUD & Panel", "FPS Color in HUD & Panel");
        m.put("Status Koneksi di Panel", "Connection Status in Panel");
        m.put("Mode Minimalis", "Minimal Mode");
        m.put("Hapus Riwayat Notifikasi Lama Otomatis", "Auto-Clear Old Notification History");
        // v2.16.0: judul fitur baru (detail tetap Bahasa Indonesia, sama seperti cakupan sebelumnya)
        m.put("Nonaktifkan Batas Thermal (Shizuku)", "Disable Thermal Limit (Shizuku)");
        m.put("Bekukan Aplikasi Bawaan (Shizuku)", "Freeze Preinstalled Apps (Shizuku)");
        m.put("Pendingin Otomatis", "Auto Cooler");

        EN_MAP = Collections.unmodifiableMap(m);
    }

    private Strings() {}

    public static String normalizeLang(String lang) {
        if (LANG_EN.equalsIgnoreCase(lang)) return LANG_EN;
        return LANG_ID;
    }

    public static void setLang(String lang) {
        activeLang = normalizeLang(lang);
    }

    public static String getLang() {
        return activeLang;
    }

    public static boolean isEnglish() {
        return LANG_EN.equals(activeLang);
    }

    public static String loadLang(SharedPreferences prefs) {
        if (prefs == null) return LANG_ID;
        return normalizeLang(prefs.getString(PREF_LANG, LANG_ID));
    }

    public static void saveLang(SharedPreferences prefs, String lang) {
        String norm = normalizeLang(lang);
        activeLang = norm;
        if (prefs != null) {
            prefs.edit().putString(PREF_LANG, norm).apply();
        }
    }

    /** Translate an Indonesian key using the active language; falls back to the original key. */
    public static String t(String idText) {
        return translate(idText, activeLang);
    }

    public static String translate(String idText, String lang) {
        if (idText == null) return "";
        if (!LANG_EN.equals(normalizeLang(lang))) return idText;
        String mapped = EN_MAP.get(idText);
        return mapped != null ? mapped : idText;
    }

    public static int translationCount() {
        return EN_MAP.size();
    }
}
