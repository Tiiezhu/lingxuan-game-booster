package com.tiiezhu.gamebooster;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Katalog terpusat Panduan Fitur dan cara mengaktifkan izin untuk LingXuan v2.17.0.
 * Pure Java (tanpa import android.*) agar dapat diuji langsung oleh SelfCheck.
 */
public final class FeatureGuide {

    private FeatureGuide() {}

    public static final String TITLE = "Panduan Fitur";
    public static final String BTN_OPEN = "Buka Panduan Fitur";
    public static final String BTN_BACK = "Kembali";
    public static final String SEARCH_HINT = "Cari fitur...";
    public static final String SEARCH_EMPTY = "Tidak ada fitur yang cocok dengan kata kunci tersebut.";
    public static final String PERM_SECTION_TITLE = "Cara Mengaktifkan Izin";

    public static final String GROUP_UTAMA = "utama";
    public static final String GROUP_ALAT = "alat";
    public static final String GROUP_OTOMATISASI = "otomatisasi";
    public static final String GROUP_STATISTIK = "statistik";
    public static final String GROUP_JARINGAN = "jaringan";
    public static final String GROUP_KEAMANAN = "keamanan";

    public static final class Group {
        public final String id;
        public final String title;

        public Group(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    public static final class Entry {
        public final String group;
        public final String title;
        public final String desc;
        public final String howTo;
        public final String needs;
        public final String limit;

        public Entry(String group, String title, String desc, String howTo, String needs, String limit) {
            this.group = group != null ? group : "";
            this.title = title != null ? title : "";
            this.desc = desc != null ? desc : "";
            this.howTo = howTo != null ? howTo : "";
            this.needs = needs != null ? needs : "";
            this.limit = limit != null ? limit : "";
        }
    }

    public static final class PermGuide {
        public final String id;
        public final String title;
        public final String summary;
        public final String steps;
        public final String usedBy;

        public PermGuide(String id, String title, String summary, String steps, String usedBy) {
            this.id = id;
            this.title = title;
            this.summary = summary;
            this.steps = steps;
            this.usedBy = usedBy;
        }
    }

    public static final List<Group> GROUPS;
    public static final List<PermGuide> PERMISSION_GUIDES;
    public static final List<Entry> ALL;

    static {
        List<Group> g = new ArrayList<Group>();
        g.add(new Group(GROUP_UTAMA, "Utama & Boost"));
        g.add(new Group(GROUP_ALAT, "Alat"));
        g.add(new Group(GROUP_OTOMATISASI, "Otomatisasi"));
        g.add(new Group(GROUP_STATISTIK, "Statistik"));
        g.add(new Group(GROUP_JARINGAN, "Jaringan"));
        g.add(new Group(GROUP_KEAMANAN, "Keamanan"));
        GROUPS = Collections.unmodifiableList(g);

        List<PermGuide> p = new ArrayList<PermGuide>();
        p.add(new PermGuide(
            "perm_restricted",
            "Izinkan Setelan Terbatas (Android 13-16)",
            "Membuka blokir Android untuk Akses Penggunaan dan Akses Notifikasi pada aplikasi yang dipasang di luar Play Store.",
            "1. Tutup dialog peringatan setelan terbatas yang muncul.\n"
            + "2. Buka Setelan HP > Aplikasi > LingXuan.\n"
            + "3. Ketuk titik tiga (⋮) di kanan atas, lalu pilih Izinkan setelan terbatas.\n"
            + "4. Kembali ke Akses Penggunaan atau Akses Notifikasi, lalu nyalakan toggle LingXuan.",
            "Akses Penggunaan (Auto-Boost, Aplikasi Paling Boros) dan Akses Notifikasi (Riwayat Notifikasi Diblokir)."
        ));
        p.add(new PermGuide(
            "perm_overlay",
            "Overlay (Tampilkan di atas aplikasi lain)",
            "Mengizinkan HUD FPS, Panel Asisten In-Game, dan Crosshair tampil di atas layar game.",
            "1. Buka Settings > Izin Sistem & Animasi > ketuk Izin Overlay (atau ikuti dialog saat menyalakan HUD).\n"
            + "2. Pilih LingXuan lalu aktifkan Izinkan tampilan di atas aplikasi lain.",
            "Floating Overlay (HUD FPS), Panel Asisten In-Game, Crosshair Overlay, Mode View, dan Sound Radar."
        ));
        p.add(new PermGuide(
            "perm_shizuku",
            "Pairing Shizuku (Wireless Debugging)",
            "Memberikan akses shell adb (uid=2000) tanpa root untuk trim cache, force-stop, DPI, dan iPad View.",
            "1. Pasang Shizuku dari Play Store dan pastikan HP terhubung ke Wi-Fi.\n"
            + "2. Aktifkan Opsi Pengembang (Tentang Ponsel > ketuk Nomor Bentukan 7x), lalu buka Debugging Nirkabel.\n"
            + "3. Buka Shizuku > Start via Wireless debugging > Pairing, lalu di Debugging Nirkabel pilih Pasangkan dengan kode dan masukkan kode 6 digit di notifikasi Shizuku.\n"
            + "4. Kembali ke Shizuku > ketuk Start sampai status berjalan.\n"
            + "5. Buka LingXuan > Settings > 8. Shizuku > Minta Izin Shizuku > Tes Shizuku (pastikan output uid=2000).",
            "Boost Sistem (Shizuku), Optimasi RAM lanjutan, Trim Cache, Mode iPad View, DPI per Game, Nonaktifkan Batas Thermal, Bekukan Aplikasi Bawaan, dan Jadwal Bersihkan Sampah."
        ));
        PERMISSION_GUIDES = Collections.unmodifiableList(p);

        List<Entry> e = new ArrayList<Entry>();

        // 1. Utama & Boost (20 entri)
        e.add(new Entry(
            GROUP_UTAMA,
            "Dashboard Live",
            "Menampilkan data sistem HP tiap detik: refresh rate atau FPS, ping 8.8.8.8, CPU, RAM, suhu baterai, skor sistem, dan grafik tren.",
            "Buka panel Home untuk memantau kondisi HP secara langsung beserta 4 toggle Boost Features dan 4 kartu aksi cepat di bawahnya.",
            "",
            "Pada Android 8 ke atas, pembacaan CPU dari /proc/stat dapat dibatasi sistem bila Shizuku tidak aktif; metrik yang tidak terbaca tampil sebagai tanda strip."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "One-Tap BOOST",
            "Menutup proses aplikasi latar dengan daftar pengecualian (sistem, game, Shizuku, dan LingXuan) lalu melaporkan perubahan RAM sebelum dan sesudah.",
            "Ketuk Boost Now di Home atau panel Boost. Bila Shizuku aktif, tombol ini juga menjalankan trim cache dan force-stop aplikasi berat pilihan.",
            "Shizuku opsional untuk pm trim-caches dan am force-stop.",
            "Tidak menambah kapasitas RAM fisik. Perubahan availMem ditampilkan apa adanya sesuai laporan Android."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Optimasi RAM",
            "Memindai hingga 10 aplikasi latar terbesar berdasarkan PSS nyata, menghentikan aplikasi pilihan, dan mencegah aplikasi langsung hidup lagi.",
            "Buka Boost > 2b. Optimasi RAM > Segarkan Daftar App Latar > pilih aplikasi > ketuk Stop app yang dipilih atau Cegah hidup lagi. Ketuk Pulihkan selesai main.",
            "Shizuku untuk daftar PSS lengkap (dumpsys meminfo), am force-stop, Cegah hidup lagi (appops), dan Hapus Cache.",
            "Tanpa Shizuku, Android 8 ke atas menyembunyikan proses aplikasi lain sehingga daftar bisa kosong. Fitur ini tidak memakai drop_caches karena butuh root."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Profil Performa (Hemat/Seimbang/Kompetisi)",
            "Tiga preset pengaturan layar dan sistem: Hemat (60Hz, terang 100), Seimbang (90Hz, terang 180), dan Kompetisi (120Hz, terang 255, animasi 0.0, blokir update).",
            "Buka Boost > 3. Profil Performa lalu ketuk Hemat, Seimbang, atau Kompetisi. Profil juga bisa diganti langsung dari Panel Asisten In-Game.",
            "Izin Ubah Pengaturan Sistem untuk brightness/refresh rate; Shizuku untuk animasi dan game driver.",
            "Terkunci sementara saat Mode Turnamen aktif. PUBG Mobile Flash tetap dibatasi 60Hz."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Profil Kustom (maks 2)",
            "Membuat hingga 2 profil sendiri dengan nama bebas (maks 20 karakter), refresh rate 60/90/120Hz, dan tingkat kecerahan 0-255.",
            "Buka Boost > 3. Profil Performa > tambah atau ubah slot Profil Kustom, lalu pilih dari Dashboard, Main + Boost, atau panel in-game.",
            "Izin Ubah Pengaturan Sistem untuk menerapkan kecerahan dan refresh rate.",
            "Hanya mengatur refresh rate dan kecerahan; blokir update hanya mengikuti profil Kompetisi bila profil itu dipilih. Terkunci saat Mode Turnamen."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Bagikan Profil Kustom",
            "Mengekspor profil kustom yang ada menjadi file teks biasa (nama, Hz, kecerahan per profil) lalu membagikannya lewat menu bagikan Android, atau mengimpor file profil dari HP lain.",
            "Buka Boost > 3. Profil Performa > ketuk Bagikan Profil Kustom untuk mengekspor, atau Impor Profil Kustom lalu pilih file teks profil (format LINGXUAN-PROFILE-V1). Profil yang diimpor mengisi slot kosong yang tersedia.",
            "Minimal satu profil kustom tersimpan untuk ekspor; file profil untuk impor.",
            "File profil adalah teks biasa sehingga siapa pun yang memegang file bisa mengimpornya. Nama lebih dari 20 karakter dipotong mengikuti aturan profil kustom. Bila kedua slot penuh, hapus satu profil dulu sebelum mengimpor."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Game Mode",
            "Mengunci kecerahan, mematikan rotasi otomatis, menjaga layar menyala, dan menahan sinkronisasi latar selama bermain. DND tidak lagi dipakai karena menghilangkan suara game di sebagian HP.",
            "Buka Boost > 4. Game Mode (atau kartu Game Mode di Home), atur slider kecerahan, lalu ketuk Aktifkan Game Mode. Ketuk Matikan Game Mode & Kembalikan selesai main.",
            "Izin Ubah Pengaturan Sistem; Shizuku opsional untuk membatasi latar Play Store.",
            "Notifikasi dan panggilan tampil normal selama Game Mode. Blokir update mengurangi unduhan latar namun tidak menggantikan pengaturan manual Play Store."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Game Launcher + Main + Boost",
            "Daftar 12 game bawaan dan game kustom yang menjalankan 5 langkah otomatis: terapkan profil, BOOST, Game Mode, overlay HUD/panel, lalu buka game.",
            "Buka Boost > 9. Game Launcher, atur profil per game bila perlu, lalu ketuk Main + Boost. Gunakan Buka Biasa bila ingin membuka game tanpa boost.",
            "Izin Overlay untuk HUD dan panel otomatis; izin lain mengikuti fitur yang aktif.",
            "Game yang belum terpasang tidak akan dijalankan. Game kustom tidak mendukung patch file FPS config karena strukturnya tidak dikenal."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Game Lama Tidak Dimainkan",
            "Menampilkan game yang sudah 30 hari tidak dimainkan atau belum pernah dimainkan, lengkap dengan ukuran game dan tombol Buka serta Hapus Instalasi.",
            "Buka Boost > kartu Game Lama Tidak Dimainkan di bawah Game Launcher. Ketuk Buka untuk membuka game biasa, atau Hapus Instalasi untuk membuka halaman hapus sistem.",
            "",
            "Hanya saran bersih-bersih. LingXuan tidak pernah menghapus game otomatis; penghapusan selalu dilakukan lewat halaman sistem Android."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Label Dukungan 120fps per Game",
            "Menampilkan label kecil di samping nama game pada kartu Game Launcher: 120 FPS untuk game yang dukungan 120fps-nya dikenal resmi, dan 60 FPS untuk PUBG Mobile Flash.",
            "Buka Boost > 9. Game Launcher dan lihat label di samping nama tiap game.",
            "",
            "Label berdasarkan dukungan resmi yang diketahui publik dan bisa berubah seiring update game; ketersediaan sebenarnya tetap tergantung perangkat. Game lain dan game kustom tidak diberi label agar tidak ditebak."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "FPS Unlock",
            "Menerapkan refresh rate, game driver, serta template UserCustom.ini (60/90/120 FPS) lewat SAF, export Download/FPSUnlock120, atau salin perintah LADB.",
            "Buka Boost > 10. FPS Unlock, pilih game dan target FPS, lalu gunakan tombol patch SAF, export, atau salin perintah LADB. Backup otomatis dibuat sebelum patch SAF.",
            "Akses folder SAF (Config/Android) atau Akses Semua File untuk export; Shizuku/LADB opsional.",
            "PUBG Mobile Flash (com.tencent.igfit) dikunci resmi di 60 FPS dan selalu di-clamp 60 FPS (hanya 60 FPS Stabil). Mengubah UserCustom.ini pada PUBG Mobile berisiko Ban Pan; uji di akun percobaan dulu."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Bersihkan Sampah Sebelum Main",
            "Menjalankan pembersihan cache sistem (pm trim-caches) otomatis tepat sebelum game diluncurkan lewat Main + Boost.",
            "Nyalakan toggle Bersihkan Sampah Sebelum Main di kartu 2. One-Tap BOOST, lalu buka game lewat Main + Boost. Jumlah MB yang dibebaskan dicatat di Log.",
            "Shizuku aktif dan berizin.",
            "Tanpa Shizuku, langkah ini dilewati dan dicatat di Log sementara game tetap dibuka normal."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Mode Turnamen",
            "Mengaktifkan profil Kompetisi dan Game Mode lalu mengunci tombol Profil serta Game Mode selama durasi pilihan (1, 2, atau 3 jam).",
            "Buka Tools > Mode Turnamen, pilih durasi 1, 2, atau 3 jam, lalu ketuk Mulai Mode Turnamen. Bisa diakhiri lebih awal lewat tombol akhiri, Stop Booster, atau Pulihkan Semua.",
            "Izin Ubah Pengaturan Sistem untuk profil Kompetisi serta Game Mode.",
            "Pengembalian otomatis saat waktu habis berjalan ketika LingXuan atau layanan overlay masih aktif."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "DPI per Game",
            "Mengatur kerapatan layar khusus (Asli, 320, 360, 400, 440, atau 480 dpi) per game sebelum diluncurkan dan mengembalikannya selesai bermain.",
            "Buka Tools > DPI per Game, pilih game dan nilai DPI, lalu luncurkan lewat Main + Boost. DPI kembali normal saat Stop Booster, game keluar, atau aplikasi ditutup.",
            "Shizuku aktif (memakai perintah wm density).",
            "Tanpa Shizuku, DPI asli HP tetap dipakai. Perubahan kerapatan layar berlaku pada seluruh tampilan Android selama game berjalan."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Volume Media per Game",
            "Menyimpan target volume media (0-100%) per game agar otomatis diterapkan saat Main + Boost dan dikembalikan selesai bermain.",
            "Buka Tools > Volume Media per Game, pilih game, atur slider volume, lalu buka game lewat Main + Boost. Volume sebelumnya dipulihkan saat Stop Booster atau Pulihkan Semua.",
            "",
            "Hanya mengatur saluran volume media (STREAM_MUSIC), tidak mengatur volume voice chat dalam game."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Pengingat Isi Daya",
            "Memberi pengingat singkat saat game dibuka lewat Main + Boost dalam kondisi baterai di bawah 30% dan tidak sedang diisi daya.",
            "Berjalan otomatis saat Main + Boost ditekan; pengingat muncul di toast, Log, dan catatan kartu Boost tanpa menahan peluncuran game.",
            "",
            "Tidak tampil bila level baterai tidak terbaca oleh sistem."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Boost Sistem (Shizuku)",
            "Menjalankan tahap optimasi sistem non-root via Shizuku (uid 2000) saat Boost: skala animator ke 0, am kill-all, cached_apps_freezer enabled, dan turunkan max_cached_processes bila tervalidasi aman.",
            "Aktif secara bawaan di Settings > Boost Sistem (Shizuku) dan berjalan otomatis saat Boost atau Main + Boost. Semua nilai asli disimpan dan dipulihkan otomatis saat Stop Booster, game keluar, atau aplikasi ditutup.",
            "Shizuku aktif dan berizin (uid=2000).",
            "Dilewati secara jujur bila Shizuku tidak aktif tanpa menghambat pembukaan game. Tidak memakai drop_caches (butuh root), tidak memakai setprop persist, dan tidak mengubah thermal atau governor CPU."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Pulihkan Semua",
            "Tombol pemulihan darurat yang mengembalikan Mode Turnamen, DPI override, iPad View, Game Mode, Boost Sistem, dan volume media dalam satu ketuk.",
            "Ketuk Pulihkan Semua di kartu Pemulihan Darurat (panel Tools) atau langsung dari Panel Asisten In-Game.",
            "Shizuku dibutuhkan bila memulihkan DPI override, Mode iPad View, atau Boost Sistem.",
            "Tidak mematikan Mode View atau Sound Radar; hentikan kedua fitur itu secara terpisah bila sedang aktif."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Suhu Hanya Saat Game Mode",
            "Nilai suhu baterai di dashboard hanya diperbarui saat Game Mode aktif; di luar Game Mode tampil nilai terakhir yang dibekukan dengan label diperbarui saat Game Mode aktif.",
            "Buka panel Home dan lihat kartu suhu. Nyalakan Game Mode agar suhu diperbarui tiap detik.",
            "",
            "Angka beku bukan pembacaan baru. Level baterai tetap diperbarui seperti biasa."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Aplikasi LingXuan (Ukuran APK & RAM)",
            "Menampilkan ukuran file APK LingXuan yang terpasang, pemakaian RAM (PSS) proses LingXuan sendiri, serta versi dan versionCode di panel About.",
            "Buka panel About > kartu Aplikasi LingXuan. Nilai dibaca ulang setiap About dibuka.",
            "",
            "PSS adalah perkiraan pemakaian memori proses saat ini, termasuk porsi memori bersama."
        ));

        // 2. Alat (16 entri; Grafik Ping ditempatkan di Jaringan agar tidak duplikat)
        e.add(new Entry(
            GROUP_ALAT,
            "Floating Overlay (HUD FPS)",
            "Gelembung mengambang di sudut layar yang menampilkan FPS nyata (Choreographer), CPU, RAM, suhu baterai, dan ping tanpa menutup tengah layar.",
            "Nyalakan lewat Tools > 5. Floating Overlay, toggle FPS Boost di Home, atau otomatis saat Main + Boost. Seret untuk pindah posisi atau ketuk untuk membuka panel samping.",
            "Izin Overlay (Tampilkan di atas aplikasi lain).",
            "Bekerja sebagai overlay sistem di luar game, tidak membaca memori atau mengubah berkas game."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Panel Asisten In-Game (tab GB)",
            "Tab tepi kanan bertuliskan GB yang membuka panel samping saat bermain berisi grafik FPS mini, jam live, Boost Cepat, ganti profil, brightness, Mode View, dan Stop Booster.",
            "Ketuk Aktifkan Asisten Game di Home atau otomatis saat Main + Boost. Ketuk tab GB di tepi kanan untuk membuka panel; ketuk luar panel atau Ciutkan untuk menutup.",
            "Izin Overlay (Tampilkan di atas aplikasi lain).",
            "Murni overlay sistem di atas game; tidak menyuntik atau memodifikasi APK game."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Crosshair Overlay",
            "Titik bidik statis di atas layar dengan 4 bentuk, 5 warna, pengaturan ukuran/ketebalan/transparansi, mode geser posisi, dan 3 preset (PUBG, Free Fire, CODM).",
            "Buka Tools > 6. Crosshair Overlay > Tampilkan Crosshair, atau nyalakan dari Panel Asisten In-Game. Gunakan Atur Posisi (Geser) lalu Kunci Posisi agar tembus sentuhan.",
            "Izin Overlay (Tampilkan di atas aplikasi lain).",
            "Hanya gambar statis, bukan aimbot atau ESP. Beberapa game kompetitif melarang overlay pihak ketiga; uji di akun percobaan dulu."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Voice Changer Offline",
            "Merekam suara lewat mikrofon lalu memproses efek Chipmunk, Suara Dalam, Robot, Cepat, atau Lambat secara offline dan menyimpannya ke file WAV.",
            "Buka Tools > 7. Voice Changer (Offline) > Rekam Suara > Berhenti Rekam > pilih efek > Putar Hasil atau Simpan WAV ke Download/GameBooster/Voice/.",
            "Izin Mikrofon (RECORD_AUDIO).",
            "Hanya bekerja offline untuk rekaman lokal, tidak mengubah suara secara live ke voice chat game."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Voice Changer Live via XArena",
            "Pintasan langsung ke aplikasi sistem XArena bawaan Infinix untuk memakai fitur Magic Voice Changer saat bermain.",
            "Buka Tools > 7b. Voice Changer Live (via XArena) atau tombol Voice Changer (XArena) di panel in-game, lalu buka game dari XArena dan nyalakan Magic Voice Changer di panel XArena sebelum menyalakan mic.",
            "Aplikasi sistem XArena terpasang di HP (khusus perangkat Infinix/Transsion yang mendukung).",
            "Voice changer live hanya berjalan lewat XArena; LingXuan tidak bisa menyadap mikrofon game lain di Android non-root dan hanya membuka aplikasi XArena."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Mode iPad View",
            "Mengubah rasio layar sistem menjadi 4:3 Penuh atau 16:10 lewat perintah wm size dan wm density sebelum membuka game, lalu memulihkannya otomatis saat keluar.",
            "Buka Tools > Mode iPad View, pilih rasio 4:3 atau 16:10 dan game target, lalu mulai. Ketuk Pulihkan Layar kapan saja untuk kembali normal.",
            "Shizuku aktif dan berizin.",
            "Seluruh tampilan layar HP ikut berubah saat aktif dan gambar tampak gepeng. Opsi Letterbox tidak tersedia karena wm overscan dihapus sejak Android 11. Uji di akun percobaan dulu."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Mode View",
            "Filter visual layar berupa lapisan warna/gradien transparan di atas game dengan 4 preset (Jelas, Terang, Vivid, Malam) dan slider intensitas 0-100% (bawaan 40%).",
            "Buka Tools > kartu Mode View, pilih preset, atur intensitas, lalu ketuk Aktifkan Mode View. Bisa juga di-toggle dari Panel Asisten In-Game; preset dan intensitas tersimpan.",
            "Izin Overlay (Tampilkan di atas aplikasi lain).",
            "Ini filter visual di atas layar, bukan pendeteksi lawan dan tidak membuat lawan terlihat menembus tembok. Lapisan tidak menerima sentuhan sehingga tidak mengganggu kontrol game."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Sound Radar Langkah Kaki",
            "Prototipe radar arah audio stereo (Kiri, Tengah, Kanan) dari tangkap audio internal tanpa mikrofon: FFT kiri/kanan terpisah, 8 sub-pita langkah 150-1800 Hz dengan lantai noise adaptif per pita, penolakan tembakan broadband dan suara berkelanjutan, perkiraan jarak (Dekat/Sedang/Jauh), meter level live, dan log event langkah.",
            "Buka Tools > kartu 7c. Sound Radar Langkah Kaki > ketuk Mulai Radar. Bisa juga di-toggle dari Panel Asisten In-Game. Jalankan Kalibrasi Sound Radar di suasana game yang tenang agar lantai noise per pita terukur.",
            "Android 10 ke atas, izin Overlay, izin RECORD_AUDIO (untuk API AudioPlaybackCapture), dan MediaProjection.",
            "Prototipe dengan delay sekitar 0,1-0,2 detik; suara stabil (seperti bicara) di atas ~280 ms ditahan agar tidak memicu indikator langkah, tetapi tidak bisa memilah langkah sendiri, tembakan, atau kendaraan. Hening bila game memblokir tangkap audio (cek dulu lewat Kalibrasi Sound Radar)."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Kalibrasi Sound Radar",
            "Tes diagnostik singkat sekitar 3 detik yang mengukur energi RMS audio internal untuk mengecek apakah game mengizinkan tangkap audio serta memberi rekomendasi sensitivitas.",
            "Putar audio game atau media, buka Tools > Kalibrasi Sound Radar > ketuk Mulai Kalibrasi (3 dtk). Bila terbaca, ketuk Terapkan Sensitivitas Rekomendasi.",
            "Android 10 ke atas, izin RECORD_AUDIO, dan MediaProjection.",
            "Ini alat diagnostik, bukan perbaikan bila game memblokir AudioPlaybackCapture. Jika buffer hening, Sound Radar tidak akan mendengar apa-apa pada game tersebut."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Tangkap Layar (Panel)",
            "Menyimpan tangkapan layar game berformat PNG ke Download/GameBooster/Screenshots/ memanfaatkan sesi MediaProjection yang sedang aktif sambil menyembunyikan panel sejenak.",
            "Buka Panel Asisten In-Game lalu ketuk Tangkap Layar saat sesi MediaProjection (Sound Radar atau Rekam) sudah berjalan.",
            "Sesi MediaProjection aktif di OverlayService.",
            "Ditolak dengan pesan jujur bila MediaProjection belum aktif; nyalakan Sound Radar atau Rekam terlebih dahulu."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Rekam Gameplay (Panel)",
            "Merekam video layar gameplay ke format MP4 di Download/GameBooster/Recordings/ dengan indikator durasi live MM:SS di panel dan HUD.",
            "Buka Panel Asisten In-Game > ketuk Rekam Layar (izinkan MediaProjection bila belum aktif) > ketuk Berhenti Rekam untuk menyimpan. Berhenti otomatis saat Stop Booster atau aplikasi ditutup.",
            "Izin MediaProjection (bisa berbagi sesi yang sudah aktif).",
            "Merekam video layar MP4 saja tanpa mikrofon agar voice chat tidak terganggu; audio internal game tidak direkam oleh mode MediaRecorder ini. Beberapa ROM menolak VirtualDisplay kedua bila sesi tangkap lain sedang aktif."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Pintasan Chat dari Panel",
            "Tombol cepat di Panel Asisten In-Game untuk membuka WhatsApp atau Discord tanpa keluar dari alur overlay.",
            "Buka Panel Asisten In-Game, gulir ke grup Pintasan Chat, lalu ketuk WhatsApp atau Discord.",
            "Aplikasi WhatsApp atau Discord terpasang di HP.",
            "Hanya membuka aplikasi chat yang dipilih, tidak mengirim pesan otomatis. Bila belum terpasang, tampil pesan bahwa aplikasi tidak terpasang."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Status Thermal di HUD & Panel",
            "Menampilkan level thermal yang dilaporkan sistem Android di HUD overlay dan Panel Asisten In-Game: Normal, Ringan, Sedang, Berat, Kritis, Darurat, atau Mati.",
            "Nyalakan Floating Overlay (HUD FPS) atau Panel Asisten In-Game; baris Thermal muncul otomatis dan diperbarui tiap beberapa detik.",
            "Android 9 (API 29) ke atas.",
            "Ini status thermal yang dilaporkan sistem Android, bukan suhu CPU langsung. Pada perangkat di bawah Android 9 tampil tanda strip."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Mode Minimalis",
            "Menyembunyikan semua baris HUD kecuali angka FPS berwarna agar layar game lebih bersih saat bermain.",
            "Buka Panel Asisten In-Game lalu ketuk Mode Minimalis. Ketuk lagi chip FPS di layar untuk kembali ke panel penuh dan mematikan mode minimalis.",
            "Panel Asisten In-Game aktif.",
            "Hanya menyembunyikan HUD dan panel; Crosshair, Mode View, dan Sound Radar tetap berjalan bila aktif."
        ));

        // 3. Otomatisasi (21 entri)
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Hemat Baterai Otomatis (<20%)",
            "Memindahkan profil otomatis ke Hemat (60Hz, terang 100) saat Game Mode aktif dan baterai turun di bawah 20%, lalu mengembalikan profil sebelumnya saat diisi daya di atas 25%.",
            "Buka Settings > Hemat Baterai Otomatis lalu nyalakan toggle.",
            "",
            "Hanya berjalan saat Game Mode aktif. Mengikuti urutan prioritas profil otomatis (di bawah Ikuti Mode Hemat Sistem, di atas Mode Performa Saat Charging)."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Jadwal Game Mode",
            "Menyalakan Game Mode otomatis pada rentang jam dan hari pilihan (mendukung jadwal lintas tengah malam) lalu mematikannya saat jadwal selesai.",
            "Buka Settings > Jadwal Game Mode, atur jam mulai, jam selesai, dan hari aktif (default 19:00-23:00), lalu nyalakan toggle.",
            "Izin Game Mode (Pengaturan Sistem).",
            "Membutuhkan LingXuan atau overlay tetap berjalan; tidak dijamin berjalan bila aplikasi dimatikan oleh sistem Android."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Penghemat Data Saat Main",
            "Mengatur apakah Game Mode ikut mematikan sinkronisasi latar otomatis dan membatasi data latar Play Store selama bermain.",
            "Buka Settings > Penghemat Data Saat Main lalu nyalakan atau matikan toggle sesuai kebutuhan (default aktif). Saat nonaktif, Game Mode tidak membatasi data latar.",
            "Shizuku opsional untuk membatasi data latar Play Store lewat appops.",
            "Mengurangi unduhan latar namun tidak memblokir aplikasi yang dibuka manual oleh pengguna."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Peringatan FPS Turun",
            "Menampilkan peringatan singkat di HUD dan Log ketika rata-rata FPS 5 detik terakhir turun di bawah ambang pilihan (30, 45, atau 60 FPS).",
            "Buka Settings > Peringatan FPS Turun, pilih ambang batas (default 45 FPS), lalu aktifkan toggle saat HUD FPS berjalan.",
            "Floating Overlay (HUD FPS) aktif.",
            "Peringatan dibatasi paling sering tiap 30 detik agar tidak mengganggu layar."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Daftar App Selalu Ditutup & Dilindungi",
            "Menentukan aplikasi latar yang selalu dihentikan tiap Boost (Tutup) dan aplikasi yang tidak pernah disentuh Boost atau RAM cleaner (Lindungi).",
            "Buka Settings > Daftar App Tutup & Lindungi > ketuk Muat Daftar App, cari aplikasi bila perlu, lalu centang Tutup atau Lindungi.",
            "Shizuku opsional untuk am force-stop; tanpa Shizuku memakai killBackgroundProcesses.",
            "Bila satu aplikasi tercentang di kedua daftar, Lindungi selalu menang dan banner bentrok akan ditampilkan."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Auto-Boost Saat Game Dibuka dari Luar",
            "Mendeteksi game terdaftar yang dibuka dari launcher HP lalu menjalankan profil, BOOST, Game Mode, dan overlay otomatis dengan jeda minimal 30 detik.",
            "Buka Settings > Auto-Boost Saat Game Dibuka, berikan izin Akses Penggunaan lewat tombol pengaturan, lalu nyalakan toggle.",
            "Izin Akses Penggunaan (di Android 13-16 buka dulu Izinkan setelan terbatas) dan layanan overlay/asisten berjalan.",
            "Deteksi bisa tertunda beberapa detik karena jeda baca UsageStats Android dan hanya aktif saat overlay atau asisten berjalan."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Deteksi Game Baru Otomatis",
            "Memindai aplikasi berkategori game yang baru terpasang saat LingXuan dibuka dan menawarkan untuk menambahkannya ke Game Launcher.",
            "Berjalan otomatis saat aplikasi dibuka. Pilih Ya untuk menambah ke launcher atau Tidak agar paket yang sama tidak ditawarkan ulang.",
            "",
            "Game kustom mendukung Main + Boost dan statistik sesi, namun tidak mendukung patch FPS UserCustom.ini."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Mode Performa Saat Charging",
            "Memindahkan profil otomatis ke Kompetisi saat charger tersambung selama Game Mode aktif, lalu kembali ke profil sebelumnya saat charger dicabut.",
            "Buka Settings > Mode Performa Saat Charging lalu nyalakan toggle.",
            "",
            "Prioritas berada di bawah Ikuti Mode Hemat Sistem dan Hemat Baterai Otomatis (<20%), sehingga mode Hemat tetap menang bila baterai rendah atau hemat sistem menyala."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Ikuti Mode Hemat Sistem",
            "Memindahkan profil LingXuan otomatis ke Hemat saat Penghemat Baterai sistem Android dinyalakan, lalu memulihkan profil sebelumnya saat dimatikan.",
            "Buka Settings > Ikuti Mode Hemat Sistem lalu nyalakan toggle.",
            "",
            "Memiliki prioritas tertinggi di antara aturan profil otomatis."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Jadwal Bersihkan Sampah Otomatis",
            "Menjalankan pm trim-caches secara terjadwal pada hari dan jam pilihan (default Minggu 04:00) maksimal satu kali per hari.",
            "Buka Settings > Jadwal Bersihkan Sampah Otomatis, pilih jam dan hari, lalu nyalakan toggle.",
            "Shizuku aktif dan berizin.",
            "Hanya berjalan bila LingXuan terbuka atau overlay aktif; tidak berjalan bila aplikasi dimatikan sistem. Dilewati dan dicatat di Log bila Shizuku tidak aktif."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Boost Otomatis Saat RAM Menipis",
            "Menjalankan quick boost otomatis di latar saat Game Mode aktif dan RAM bebas turun di bawah 500 MB dengan jeda minimal 5 menit.",
            "Berjalan otomatis ketika Game Mode dan overlay aktif; catatan singkat muncul 5 detik di HUD tanpa mengubah profil aktif.",
            "Overlay aktif selama Game Mode.",
            "Tidak memakai drop_caches dan tidak mengubah profil performa."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Quick Settings Tile",
            "Ubin LingXuan Boost di panel cepat Android untuk menjalankan Boost cepat + Game Mode + overlay untuk game terakhir (atau Stop Booster bila sudah aktif) dalam satu ketuk.",
            "Buka Settings > Tile Panel Cepat (Quick Settings) > ketuk Tambah Tile ke Panel Cepat (Android 13+), atau tarik panel notifikasi dua kali > Edit > seret tile LingXuan Boost.",
            "Izin Overlay opsional bila ingin HUD ikut menyala dari tile.",
            "Tile harus ditambahkan oleh pengguna ke panel cepat Android. Bila belum ada game terakhir, tile hanya menjalankan BOOST + Game Mode."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Pengingat Cabut Charger (100%)",
            "Memberi notifikasi dan catatan di HUD satu kali saat baterai mencapai 100% sambil mengisi daya selama Game Mode aktif.",
            "Buka Settings > Pengingat Cabut Charger (100%) lalu nyalakan toggle (default aktif). Pengingat muncul sekali per sesi pengisian dan direset saat charger dicabut.",
            "Izin notifikasi (Android 13 ke atas).",
            "Hanya pengingat, bukan penghenti arus pengisian perangkat keras."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Pulihkan Otomatis bila Game Crash",
            "Memulihkan pengaturan penuh (Mode Turnamen, DPI, iPad View, Game Mode, Boost Sistem, volume media) secara otomatis saat game yang diluncurkan lewat Main + Boost tertutup tiba-tiba.",
            "Berjalan otomatis saat watcher keluar game aktif; tidak ada tombol yang perlu ditekan. Log mencatat: Game tertutup tiba-tiba, pengaturan dipulihkan.",
            "Minimal satu dari Mode iPad View, DPI per Game, atau Boost Sistem aktif (Boost Sistem aktif secara bawaan).",
            "Aplikasi tidak bisa membedakan crash dengan pengguna menutup paksa game; keduanya memicu pemulihan dan itu aman karena hanya mengembalikan pengaturan ke semula."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Hapus Cache Internal Mingguan",
            "Menghapus isi cache internal LingXuan dan file sementara yang lebih dari 7 hari, sekali seminggu, dan mencatat jumlah file serta ukuran yang dibebaskan di Log.",
            "Buka Settings > Hapus Cache Internal Mingguan lalu nyalakan toggle (default aktif). Berjalan otomatis saat aplikasi dibuka atau berkala saat aplikasi tetap berjalan.",
            "",
            "Hanya cache LingXuan sendiri; tidak pernah menghapus SharedPreferences, database, atau statistik."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Hapus Statistik Lama Otomatis",
            "Menghapus data statistik game yang tidak dimainkan lebih dari 90 hari, sekali seminggu, dan mencatat jumlah entri yang dihapus di Log.",
            "Buka Settings > Hapus Statistik Lama Otomatis lalu nyalakan toggle (default aktif). Berjalan otomatis saat aplikasi dibuka atau berkala saat aplikasi tetap berjalan.",
            "",
            "Hanya menghapus data statistik. Tidak pernah menghapus profil, pengaturan, atau daftar game. Penghapusan berdasarkan tanggal terakhir game dimainkan dan tanggal ringkasan sesi tercatat."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Filter Notifikasi",
            "Memilih aplikasi mana yang notifikasinya dicatat namanya dan ditampilkan di Panel Asisten In-Game saat Game Mode aktif.",
            "Buka Settings > Filter Notifikasi > ketuk Muat Daftar App, lalu ketuk Izinkan pada aplikasi yang ingin dipantau. Daftar notifikasi yang lolos filter tampil di panel in-game.",
            "Izin Akses Notifikasi (di Android 13-16 aktifkan dulu Izinkan setelan terbatas).",
            "Hanya nama aplikasi dan waktu yang dicatat; isi notifikasi tidak pernah dibaca. Notifikasi tetap tampil normal karena Game Mode tidak memakai DND."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Ikuti Penghemat Data Sistem",
            "Mengikuti status Penghemat Data sistem Android: saat sistem menyala dan Game Mode aktif, blokir data latar LingXuan diterapkan; saat sistem mati atau Game Mode berhenti, blokir dikembalikan.",
            "Buka Settings > Ikuti Penghemat Data Sistem lalu nyalakan toggle (default aktif). Pilihan manual pada Penghemat Data Saat Main selalu dihormati.",
            "",
            "Hanya mengikuti status sistem; tidak mengubah Penghemat Data sistem itu sendiri. Pilihan manual pengguna pada Penghemat Data Saat Main mengunci pengikut sampai status sistem berubah."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Cek Update Otomatis Mingguan",
            "Memeriksa pembaruan LingXuan secara otomatis sekali seminggu dan menampilkan banner di panel About bila ada versi lebih baru.",
            "Buka Settings > Cek Update Otomatis Mingguan lalu nyalakan toggle (default aktif). Banner muncul di About bila versi lebih baru diketahui.",
            "Koneksi internet aktif.",
            "Saat ini belum ada URL pemeriksaan resmi, jadi pemeriksaan diam dan tidak pernah mengklaim sudah versi terbaru. Pembaruan tetap diunduh manual dari sumber resmi."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Hapus Riwayat Notifikasi Lama Otomatis",
            "Menghapus entri riwayat notifikasi yang lebih dari 7 hari, sekali seminggu, dan mencatat jumlah entri yang dihapus di Log.",
            "Buka Settings > Hapus Riwayat Notifikasi Lama Otomatis lalu nyalakan toggle (default aktif). Berjalan otomatis saat aplikasi dibuka atau berkala saat aplikasi tetap berjalan.",
            "",
            "Hanya riwayat notifikasi; tidak pernah menghapus pengaturan, filter notifikasi, atau data lain."
        ));

        // 4. Statistik (10 entri)
        e.add(new Entry(
            GROUP_STATISTIK,
            "Statistik Game",
            "Mencatat durasi sesi, FPS rata-rata, suhu maks per sesi, serta total jam main dan jumlah sesi per game secara lokal di HP.",
            "Mainkan game lewat Main + Boost lalu tekan Stop Booster selesai main. Lihat ringkasan dan daftar game di Tools > Statistik Game.",
            "Overlay FPS aktif bila ingin FPS rata-rata sesi ikut tercatat.",
            "Data tersimpan lokal di SharedPreferences dan tidak disinkronkan ke server mana pun."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Bagikan Statistik Sesi (Gambar)",
            "Membuat kartu gambar statistik sesi (1080x1350 PNG) bergaya LingXuan, menyimpannya ke Pictures/GameBooster, lalu membuka menu bagikan Android.",
            "Buka Tools > Statistik Game > ketuk Bagikan Statistik Sesi (Gambar) setelah menyelesaikan minimal satu sesi.",
            "Minimal satu sesi tercatat di Statistik Game.",
            ""
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Pencapaian Pribadi",
            "Menampilkan 9 pencapaian yang dihitung dari statistik tercatat: total jam main 10, 50, dan 100 jam, jumlah sesi 10, 50, dan 100 sesi, FPS rata-rata sesi 55, sesi terpanjang 2 jam, dan main di 5 game berbeda.",
            "Buka Tools > kartu Pencapaian Pribadi di bawah Statistik Game. Pencapaian yang terbuka menampilkan tanggal pertama kali tercapai; yang terkunci menampilkan progres nyata.",
            "Minimal satu sesi tercatat di Statistik Game.",
            "Pencapaian dihitung dari sesi yang tercatat sejak v2.5. Sesi sebelum itu tidak terhitung. Menghapus semua statistik juga menghapus tanggal pencapaian."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Terakhir Dimainkan per Game",
            "Menampilkan tanggal terakhir setiap game dimainkan (format singkat Indonesia) pada tiap kartu di Game Launcher.",
            "Buka Boost > 9. Game Launcher. Tanggal diperbarui otomatis setiap game dijalankan lewat LingXuan atau saat sesi selesai.",
            "",
            "Game yang belum pernah diluncurkan lewat LingXuan tampil sebagai Belum pernah dimainkan."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "RAM Tiap Game di Launcher",
            "Menampilkan pemakaian RAM (PSS) tiap game yang sedang berjalan pada kartu Game Launcher saat daftar disegarkan.",
            "Buka Boost > 9. Game Launcher; pembacaan dilakukan di latar saat panel dibuka tanpa polling tiap detik.",
            "Shizuku aktif untuk membaca PSS proses game lain.",
            "Pada Android 8 sampai Android 16, ActivityManager menyembunyikan proses aplikasi lain dari aplikasi non-sistem, sehingga tanpa Shizuku nilai RAM sering tidak terbaca dan tampil sebagai tanda garis kosong."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Ukuran Game di Launcher",
            "Menampilkan ukuran tiap game pada kartu Game Launcher beserta label Total atau APK saja, dan menyediakan pilihan urutan Nama (A-Z) atau Ukuran (terbesar dulu).",
            "Buka Boost > 9. Game Launcher; ukuran dibaca di latar saat daftar disegarkan. Gunakan pemilih Urutkan di atas daftar untuk mengubah urutan.",
            "Izin Akses Penggunaan untuk ukuran total (app + data + cache); tanpa izin, tampil ukuran file APK saja.",
            "Ukuran total memakai StorageStatsManager Android; bila izin belum diberikan atau pembacaan gagal, tampil ukuran file APK dengan label APK saja, atau tanda garis kosong bila keduanya gagal."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Pemakaian Data per Game",
            "Menampilkan total data yang dipakai tiap game (unduh + unggah) pada kartu Game Launcher sejak HP dinyalakan.",
            "Buka Boost > 9. Game Launcher; pemakaian data dibaca di latar saat daftar disegarkan.",
            "",
            "Counter TrafficStats reset setiap HP dinyalakan, jadi angka ini bukan total bulanan atau total selamanya. Bila UID game tidak terbaca, tampil tanda garis kosong."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Versi Game Terpasang",
            "Menampilkan nomor versi dan tanggal pembaruan terakhir asli dari PackageManager pada tiap kartu Game Launcher.",
            "Buka Boost > 9. Game Launcher untuk melihat versi dan tanggal update di bawah nama masing-masing game.",
            "",
            "Game yang tidak terpasang di HP tampil sebagai Belum terpasang."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Aplikasi Paling Boros",
            "Menampilkan 10 aplikasi latar teratas berdasarkan durasi pemakaian layar (foreground) 7 hari terakhir dengan tombol Tutup per aplikasi.",
            "Buka Settings > Aplikasi Paling Boros, berikan izin Akses Penggunaan bila diminta, lalu ketuk Muat Ulang Daftar atau Tutup pada aplikasi yang ingin dihentikan.",
            "Izin Akses Penggunaan (di Android 13-16 aktifkan dulu Izinkan setelan terbatas); Shizuku opsional untuk force-stop.",
            "Data adalah durasi pemakaian layar (foreground) dari UsageStats Android, bukan pengukuran mAh baterai per aplikasi."
        ));
        e.add(new Entry(
            GROUP_STATISTIK,
            "Riwayat Notifikasi Diblokir",
            "Mencatat hingga 50 notifikasi terakhir (hanya nama aplikasi dan jam kedatangan) yang masuk saat Game Mode aktif.",
            "Buka Settings > Riwayat Notifikasi Diblokir > ketuk Buka Pengaturan Akses Notifikasi lalu aktifkan LingXuan. Gunakan Hapus Riwayat untuk membersihkan daftar.",
            "Izin Akses Notifikasi (di Android 13-16 aktifkan dulu Izinkan setelan terbatas).",
            "Hanya menyimpan nama aplikasi, nama paket, dan waktu tanpa pernah membaca atau menyimpan isi pesan. Nama paket dipakai hanya untuk mencocokkan Filter Notifikasi (No. 101). Notifikasi tetap tampil normal; pencatat ini hanya mencatat nama aplikasi dan waktu."
        ));

        // 5. Jaringan (6 entri; satu grup per fitur, tidak duplikat dengan Alat)
        e.add(new Entry(
            GROUP_JARINGAN,
            "Tes Ping ke Server Game",
            "Menguji latensi ke endpoint web publik terkait PUBG Mobile, Mobile Legends, Free Fire, serta referensi DNS 8.8.8.8 lengkap dengan waktu tes.",
            "Buka Tools > Tes Ping ke Server Game > ketuk Mulai Tes Ping dan tunggu hasil tiap host selesai diukur.",
            "Koneksi internet aktif.",
            "Endpoint yang diuji adalah host web publik terkait game, bukan server pertandingan resmi. Host yang timeout atau memblokir ICMP/TCP tampil tidak merespons."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Tes Kecepatan Internet",
            "Mengukur kecepatan unduh nyata (Mbps) dengan mengunduh sampel hingga 5 MB dari endpoint publik Cloudflare (timeout 15 detik).",
            "Buka Tools > Tes Kecepatan Internet > ketuk Mulai Tes Unduh dan tunggu hasil Mbps muncul.",
            "Koneksi internet aktif.",
            "Hanya mengukur kecepatan unduh; kecepatan unggah tidak diukur dan menggunakan kuota data hingga 5 MB per tes."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Grafik Ping Selama Main",
            "Grafik garis real-time latensi ke 8.8.8.8 (skala 0-200 ms, 30 sampel terakhir) beserta nilai ping terakhir, rata-rata, dan maksimum.",
            "Buka Tools > Grafik Ping Selama Main (berada di panel Alat/Tools) untuk melihat tren ping yang diperbarui tiap sekitar 3 detik.",
            "Koneksi internet aktif.",
            "Mengukur latensi ke 8.8.8.8 sebagai indikator kestabilan jaringan, bukan ping langsung ke server match game."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Warna Ping di HUD & Panel",
            "Memberi kode warna pada angka ping di HUD overlay dan Panel Asisten In-Game: emas untuk 60 ms ke bawah, abu terang untuk 61-150 ms atau belum terukur, dan merah redup di atas 150 ms.",
            "Nyalakan Floating Overlay (HUD FPS) atau Panel Asisten In-Game; warna ping berubah otomatis mengikuti hasil ukur.",
            "Overlay aktif dan koneksi internet tersedia.",
            "Mengikuti hasil ukur ping ke 8.8.8.8 yang diperbarui berkala."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Warna FPS di HUD & Panel",
            "Memberi kode warna pada angka FPS di HUD overlay dan Panel Asisten In-Game: emas untuk 55 FPS ke atas, abu terang untuk 30-54 FPS, dan merah redup di bawah 30 FPS.",
            "Nyalakan Floating Overlay (HUD FPS) atau Panel Asisten In-Game; warna FPS berubah otomatis mengikuti hasil ukur.",
            "Overlay aktif.",
            "Warna mengikuti FPS terukur Choreographer; nilai di bawah 0 tampil tanpa warna khusus."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Status Koneksi di Panel",
            "Menampilkan jenis koneksi aktif (WiFi, Data Seluler, Ethernet, atau Offline) beserta kekuatan sinyal WiFi di HUD dan Panel Asisten In-Game, diperbarui tiap beberapa detik.",
            "Nyalakan Floating Overlay (HUD FPS) atau Panel Asisten In-Game; baris koneksi muncul otomatis di bawah status thermal.",
            "",
            "Dibaca tanpa izin jaringan tambahan lewat antarmuka jaringan dan /proc/net/wireless; pada sebagian ROM, kekuatan sinyal WiFi tidak terbaca sehingga hanya tampil jenis koneksi."
        ));

        // 6. Keamanan (6 entri)
        e.add(new Entry(
            GROUP_KEAMANAN,
            "Pusat Keamanan & Periksa Keamanan",
            "Menampilkan status izin aplikasi, pernyataan privasi offline, dan tombol pemeriksaan runtime terhadap tombol mati, angka palsu, serta daftar izin manifest.",
            "Buka Settings > Pusat Keamanan untuk melihat daftar izin lalu ketuk Periksa Keamanan untuk menjalankan cek cepat.",
            "",
            "Aplikasi tidak memakai akun, tidak menyimpan kata sandi, dan tidak mengklaim sertifikasi keamanan pihak ketiga."
        ));
        e.add(new Entry(
            GROUP_KEAMANAN,
            "AppGuard (Integritas & Debugger)",
            "Memeriksa SHA-256 sertifikat penandatangan APK saat dibuka serta mendeteksi debugger aktif (Debug dan TracerPid).",
            "Berjalan otomatis saat LingXuan dibuka. Jika tanda tangan tidak cocok atau debugger terdeteksi, peringatan tampil dan Sound Radar dinonaktifkan.",
            "",
            "Proteksi sisi klien ini hanya penghambat dasar, bukan anti-reverse-engineering mutlak."
        ));
        e.add(new Entry(
            GROUP_KEAMANAN,
            "Bypass Charging",
            "Mode pengingat batas baterai (70%, 80%, atau 90%) dan pantau suhu saat Game Mode aktif sambil mengisi daya, ditambah cek read-only jalur sysfs dan pintasan XArena.",
            "Buka Settings > Bypass Charging, pilih batas baterai (default 80%), lalu nyalakan toggle. Saat batas tercapai di Game Mode, muncul notifikasi pengingat untuk mencabut charger.",
            "",
            "Hanya pengingat dan pantau panas, tidak mengontrol sirkuit pengisian daya perangkat (menulis sysfs charging memerlukan root). Untuk fitur pengisian langsung bawaan HP Infinix, gunakan tombol Buka XArena."
        ));
        e.add(new Entry(
            GROUP_KEAMANAN,
            "Panel Shizuku & Pairing",
            "Menampilkan status Shizuku secara real-time, tombol buka aplikasi Shizuku, minta izin, tes shell (id), dan panduan pairing Wireless Debugging.",
            "Buka Settings > 8. Shizuku, ketuk Minta Izin Shizuku (pilih Izinkan selalu), lalu ketuk Tes Shizuku untuk memastikan output uid=2000.",
            "Aplikasi Shizuku terpasang dan sudah dijalankan lewat Wireless Debugging.",
            "Shizuku berhenti setiap HP di-restart (perilaku bawaan Android non-root); cukup buka Shizuku dan ketuk Start lagi setelah restart."
        ));
        e.add(new Entry(
            GROUP_KEAMANAN,
            "Tes Live Terpadu",
            "Memeriksa 7 hal sekaligus di perangkat saat ini dan menampilkan hasil jujur tiap baris: Shizuku, Overlay, Akses Penggunaan, Akses Notifikasi, MediaProjection, Tangkap Audio, dan Tulis Penyimpanan.",
            "Buka Settings > Tes Live Terpadu > ketuk Jalankan Semua Tes. Ketuk tombol perbaikan di baris yang gagal untuk membuka pengaturan yang relevan. Hasil juga dicatat di Log.",
            "Untuk Tangkap Audio: MediaProjection aktif (nyalakan Sound Radar atau Rekam).",
            "Tidak ada hasil yang dipalsukan: status hanya Lolos, Gagal, Belum diuji, atau Tidak dapat diperiksa. MediaProjection yang belum aktif bukan kegagalan, hanya belum diuji."
        ));

        // v2.16.0: tiga fitur baru (Mode View menggantikan entri lama di grup Alat)
        e.add(new Entry(
            GROUP_ALAT,
            "Nonaktifkan Batas Thermal (Shizuku)",
            "Menjalankan cmd thermalservice override-status 0 saat Game Mode aktif agar status thermal yang dilaporkan ke aplikasi menjadi normal, lalu memulihkannya dengan cmd thermalservice reset.",
            "Buka Tools > kartu Nonaktifkan Batas Thermal (Shizuku) lalu nyalakan toggle (default mati). Diterapkan saat Game Mode aktif dan dipulihkan otomatis bila suhu mencapai 45°C, saat Game Mode berhenti, atau aplikasi ditutup.",
            "Shizuku aktif dan berizin.",
            "Hanya mengubah status thermal yang dilaporkan ke aplikasi. Perangkat keras tetap melindungi diri dan tetap ada risiko panas berlebih bila dipakai lama. Sebagian ROM menolak perintah ini; kegagalan ditampilkan jujur di Log."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Bekukan Aplikasi Bawaan (Shizuku)",
            "Menampilkan aplikasi bawaan/promosi dari daftar kurasi yang benar-benar terpasang sebagai aplikasi sistem di HP ini, lalu membekukannya dengan pm suspend agar tidak berjalan di latar.",
            "Buka Tools > kartu Bekukan Aplikasi Bawaan (Shizuku), ketuk Bekukan pada aplikasi yang dipilih, atau Cairkan Semua untuk memulihkan semuanya sekaligus.",
            "Shizuku aktif dan berizin.",
            "Aplikasi yang dibekukan tidak bisa dibuka sampai dicairkan kembali dengan pm unsuspend. Hanya paket kurasi yang terpasang sebagai aplikasi bawaan yang ditampilkan; aplikasi sistem inti dan instalasi pengguna tidak pernah disentuh."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Pendingin Otomatis",
            "Mengurangi beban perangkat secara bertahap saat suhu baterai naik selama Game Mode: tahap 1 membatasi kecerahan 60% dan refresh rate maks 90Hz, tahap 2 kecerahan 40%, refresh rate 60Hz, dan menghentikan hingga 3 aplikasi latar berat via Shizuku, tahap 3 pada 45°C memberi peringatan kuat dan memulihkan batas thermal.",
            "Buka Tools > kartu Pendingin Otomatis, nyalakan toggle (default aktif), lalu pilih ambang mulai 40, 42, atau 44°C. Nilai kecerahan dan refresh rate asli dipulihkan otomatis saat suhu turun, Stop Booster, keluar game, atau aplikasi ditutup.",
            "Izin Ubah Pengaturan Sistem untuk kecerahan/refresh rate; Shizuku opsional untuk menghentikan aplikasi latar.",
            "Pendinginan perangkat lunak hanya mengurangi beban perangkat; tidak bisa mendinginkan perangkat keras secara langsung dan tidak ada kendali kipas di HP ini. Memakai histeresis turun 2°C agar pengaturan tidak naik-turun bergetar."
        ));

        ALL = Collections.unmodifiableList(e);
    }

    /** Filter entri berdasarkan nama (contains, case-insensitive). Query kosong mengembalikan semua entri. */
    public static List<Entry> filterByQuery(String query) {
        if (query == null) return ALL;
        String needle = query.trim().toLowerCase(Locale.US);
        if (needle.isEmpty()) return ALL;
        List<Entry> out = new ArrayList<Entry>();
        for (Entry item : ALL) {
            if (item.title.toLowerCase(Locale.US).contains(needle)) {
                out.add(item);
            }
        }
        return out;
    }

    /** Ambil daftar entri milik satu grup dari daftar sumber. */
    public static List<Entry> entriesInGroup(String groupId, List<Entry> source) {
        List<Entry> out = new ArrayList<Entry>();
        if (groupId == null || source == null) return out;
        for (Entry item : source) {
            if (groupId.equals(item.group)) {
                out.add(item);
            }
        }
        return out;
    }

    /** Hitung jumlah entri pada satu grup di katalog utama. */
    public static int countInGroup(String groupId) {
        return entriesInGroup(groupId, ALL).size();
    }

    /** Gabungkan seluruh teks panduan (grup, izin, dan entri) untuk audit konten otomatis. */
    public static String allTextCombined() {
        StringBuilder sb = new StringBuilder();
        sb.append(TITLE).append('\n').append(PERM_SECTION_TITLE).append('\n');
        for (Group g : GROUPS) {
            sb.append(g.title).append('\n');
        }
        for (PermGuide p : PERMISSION_GUIDES) {
            sb.append(p.title).append('\n')
              .append(p.summary).append('\n')
              .append(p.steps).append('\n')
              .append(p.usedBy).append('\n');
        }
        for (Entry item : ALL) {
            sb.append(item.title).append('\n')
              .append(item.desc).append('\n')
              .append(item.howTo).append('\n')
              .append(item.needs).append('\n')
              .append(item.limit).append('\n');
        }
        return sb.toString();
    }
}
