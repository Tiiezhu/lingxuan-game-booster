package com.tiiezhu.gamebooster;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Katalog terpusat Panduan Fitur dan cara mengaktifkan izin untuk LingXuan v2.22.0.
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
            "Membuka blokir Android untuk Akses Penggunaan pada aplikasi yang dipasang di luar Play Store.",
            "1. Tutup dialog peringatan setelan terbatas yang muncul.\n"
            + "2. Buka Setelan HP > Aplikasi > LingXuan.\n"
            + "3. Ketuk titik tiga (⋮) di kanan atas, lalu pilih Izinkan setelan terbatas.\n"
            + "4. Kembali ke Akses Penggunaan, lalu nyalakan toggle LingXuan.",
            "Akses Penggunaan (Aplikasi Paling Boros dan Ukuran Game Total di launcher)."
        ));
        p.add(new PermGuide(
            "perm_overlay",
            "Overlay (Tampilkan di atas aplikasi lain)",
            "Mengizinkan Panel Asisten In-Game, Crosshair, Mode View, dan Sound Radar tampil di atas layar game.",
            "1. Buka Settings > Izin Sistem & Animasi > ketuk Izin Overlay.\n"
            + "2. Pilih LingXuan lalu aktifkan Izinkan tampilan di atas aplikasi lain.",
            "Panel Asisten In-Game (tab GB), Crosshair Overlay, Mode View, dan Sound Radar."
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
            "Boost Sistem (Shizuku), Optimasi RAM lanjutan, Trim Cache, Mode iPad View, DPI per Game, Nonaktifkan Batas Thermal, dan Bekukan Aplikasi Bawaan."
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
            "Tiga preset pengaturan layar dan sistem: Hemat (60Hz, hemat baterai), Seimbang (90Hz, game driver aktif), dan Kompetisi (120Hz, animasi 0.0, blokir update).",
            "Buka Boost > 3. Profil Performa lalu ketuk Hemat, Seimbang, atau Kompetisi. Profil juga bisa diganti langsung dari Panel Asisten In-Game.",
            "Izin Ubah Pengaturan Sistem untuk refresh rate; Shizuku untuk animasi dan game driver.",
            "Terkunci sementara saat Mode Turnamen aktif. PUBG Mobile Flash tetap dibatasi 60Hz."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Profil Kustom (maks 2)",
            "Membuat hingga 2 profil sendiri dengan nama bebas (maks 20 karakter) dan refresh rate 60/90/120Hz.",
            "Buka Boost > 3. Profil Performa > tambah atau ubah slot Profil Kustom, lalu pilih dari Dashboard, Main + Boost, atau panel in-game.",
            "Izin Ubah Pengaturan Sistem untuk menerapkan refresh rate.",
            "Hanya mengatur nama dan refresh rate; blokir update hanya mengikuti profil Kompetisi bila profil itu dipilih. Terkunci saat Mode Turnamen."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Bagikan Profil Kustom",
            "Mengekspor profil kustom yang ada menjadi file teks biasa (nama dan Hz per profil) lalu membagikannya lewat menu bagikan Android, atau mengimpor file profil dari perangkat lain.",
            "Buka Boost > 3. Profil Performa > ketuk Bagikan Profil Kustom untuk mengekspor, atau Impor Profil Kustom lalu pilih file teks profil (format LINGXUAN-PROFILE-V1). Profil yang diimpor mengisi slot kosong yang tersedia.",
            "Minimal satu profil kustom tersimpan untuk ekspor; file profil untuk impor.",
            "File profil adalah teks biasa sehingga siapa pun yang memegang file bisa mengimpornya. Nama lebih dari 20 karakter dipotong mengikuti aturan profil kustom. Bila kedua slot penuh, hapus satu profil dulu sebelum mengimpor."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Game Mode",
            "Mematikan rotasi otomatis, menjaga layar menyala, dan menahan sinkronisasi latar selama bermain. Kecerahan layar tidak diubah dan DND tidak dipakai.",
            "Buka Boost > 4. Game Mode (atau kartu Game Mode di Home) lalu ketuk Aktifkan Game Mode. Ketuk Matikan Game Mode & Kembalikan selesai main.",
            "Izin Ubah Pengaturan Sistem untuk rotasi otomatis; Shizuku opsional untuk membatasi latar Play Store.",
            "Notifikasi dan panggilan tampil normal selama Game Mode. Blokir update mengurangi unduhan latar namun tidak menggantikan pengaturan manual Play Store."
        ));
        e.add(new Entry(
            GROUP_UTAMA,
            "Game Launcher + Main + Boost",
            "Daftar 12 game bawaan dan game kustom yang menjalankan 5 langkah otomatis: terapkan profil, BOOST, Game Mode, Asisten Game (tab tepi), lalu buka game.",
            "Buka Boost > 9. Game Launcher, atur profil per game bila perlu, lalu ketuk Main + Boost. Gunakan Buka Biasa bila ingin membuka game tanpa boost.",
            "Izin Overlay untuk tab tepi Asisten Game; izin lain mengikuti fitur yang aktif.",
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

        // 2. Alat (12 entri; Grafik Ping ditempatkan di Jaringan agar tidak duplikat)
        e.add(new Entry(
            GROUP_ALAT,
            "Panel Asisten In-Game (tab GB)",
            "Tab tepi kanan bertuliskan GB yang membuka panel samping saat bermain berisi statistik FPS/CPU/RAM/suhu/ping live, grafik FPS mini, jam live, Boost Cepat, ganti profil, crosshair, Mode View, Sound Radar, tangkap layar, rekam layar, dan Stop Booster.",
            "Ketuk Aktifkan Asisten Game di Home atau Tools, atau otomatis saat Main + Boost. Ketuk atau geser tab GB di tepi kanan untuk membuka panel; ketuk luar panel atau Tutup untuk menutup.",
            "Izin Overlay (Tampilkan di atas aplikasi lain).",
            "Murni overlay sistem di atas game; tidak menyuntik atau memodifikasi APK game. Sampling FPS hanya berjalan saat panel samping terbuka."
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
            "Merekam video layar gameplay ke format MP4 di Download/GameBooster/Recordings/ dengan indikator durasi live MM:SS di panel.",
            "Buka Panel Asisten In-Game > ketuk Rekam Layar (izinkan MediaProjection bila belum aktif) > ketuk Berhenti Rekam untuk menyimpan. Berhenti otomatis saat Stop Booster atau aplikasi ditutup.",
            "Izin MediaProjection (bisa berbagi sesi yang sudah aktif).",
            "Merekam video layar MP4 saja tanpa mikrofon agar voice chat tidak terganggu; audio internal game tidak direkam oleh mode MediaRecorder ini. Beberapa ROM menolak VirtualDisplay kedua bila sesi tangkap lain sedang aktif."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Status Thermal di Panel",
            "Menampilkan level thermal yang dilaporkan sistem Android di Panel Asisten In-Game: Normal, Ringan, Sedang, Berat, Kritis, Darurat, atau Mati.",
            "Buka Panel Asisten In-Game; baris Thermal muncul otomatis dan diperbarui tiap beberapa detik saat panel terbuka.",
            "Android 10 (API 29) ke atas.",
            "Ini status thermal yang dilaporkan sistem Android, bukan suhu CPU langsung. Pada perangkat di bawah Android 10 tampil tanda strip."
        ));

        // 3. Otomatisasi (6 entri inti)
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
            "Daftar App Selalu Ditutup & Dilindungi",
            "Menentukan aplikasi latar yang selalu dihentikan tiap Boost (Tutup) dan aplikasi yang tidak pernah disentuh Boost atau RAM cleaner (Lindungi).",
            "Buka Settings > Daftar App Tutup & Lindungi > ketuk Muat Daftar App, cari aplikasi bila perlu, lalu centang Tutup atau Lindungi.",
            "Shizuku opsional untuk am force-stop; tanpa Shizuku memakai killBackgroundProcesses.",
            "Bila satu aplikasi tercentang di kedua daftar, Lindungi selalu menang dan banner bentrok akan ditampilkan."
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
            "Quick Settings Tile",
            "Ubin LingXuan Boost di panel cepat Android untuk menjalankan Boost cepat + Game Mode + Asisten Game untuk game terakhir (atau Stop Booster bila sudah aktif) dalam satu ketuk.",
            "Buka Settings > Tile Panel Cepat (Quick Settings) > ketuk Tambah Tile ke Panel Cepat (Android 13+), atau tarik panel notifikasi dua kali > Edit > seret tile LingXuan Boost.",
            "Izin Overlay opsional bila ingin tab tepi Asisten Game ikut menyala dari tile.",
            "Tile harus ditambahkan oleh pengguna ke panel cepat Android. Bila belum ada game terakhir, tile hanya menjalankan BOOST + Game Mode."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Pulihkan Otomatis bila Game Crash",
            "Memulihkan pengaturan penuh (Mode Turnamen, DPI, iPad View, Game Mode, Boost Sistem, volume media) secara otomatis saat game yang diluncurkan lewat Main + Boost tertutup tiba-tiba.",
            "Berjalan otomatis saat watcher keluar game aktif; tidak ada tombol yang perlu ditekan. Log mencatat: Game tertutup tiba-tiba, pengaturan dipulihkan.",
            "Minimal satu dari Mode iPad View, DPI per Game, atau Boost Sistem aktif (Boost Sistem aktif secara bawaan).",
            "Aplikasi tidak bisa membedakan crash dengan pengguna menutup paksa game; keduanya memicu pemulihan dan itu aman karena hanya mengembalikan pengaturan ke semula."
        ));

        // 4. Statistik (9 entri)
        e.add(new Entry(
            GROUP_STATISTIK,
            "Statistik Game",
            "Mencatat durasi sesi, FPS rata-rata, suhu maks per sesi, serta total jam main dan jumlah sesi per game secara lokal di HP.",
            "Mainkan game lewat Main + Boost lalu tekan Stop Booster selesai main. Lihat ringkasan dan daftar game di Tools > Statistik Game.",
            "Buka Panel Asisten In-Game saat bermain bila ingin sampel FPS sesi ikut tercatat.",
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
            "Warna Ping di Panel",
            "Memberi kode warna pada angka ping di Panel Asisten In-Game: emas untuk 60 ms ke bawah, abu terang untuk 61-150 ms atau belum terukur, dan merah redup di atas 150 ms.",
            "Buka Panel Asisten In-Game; warna ping berubah otomatis mengikuti hasil ukur.",
            "Asisten Game aktif dan koneksi internet tersedia.",
            "Mengikuti hasil ukur ping ke 8.8.8.8 yang diperbarui berkala saat panel terbuka."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Warna FPS di Panel",
            "Memberi kode warna pada angka FPS di Panel Asisten In-Game: emas untuk 55 FPS ke atas, abu terang untuk 30-54 FPS, dan merah redup di bawah 30 FPS.",
            "Buka Panel Asisten In-Game; warna FPS berubah otomatis mengikuti hasil ukur.",
            "Asisten Game aktif.",
            "Warna mengikuti FPS terukur Choreographer saat panel terbuka; nilai di bawah 0 tampil tanpa warna khusus."
        ));
        e.add(new Entry(
            GROUP_JARINGAN,
            "Status Koneksi di Panel",
            "Menampilkan jenis koneksi aktif (WiFi, Data Seluler, Ethernet, atau Offline) beserta kekuatan sinyal WiFi di Panel Asisten In-Game, diperbarui berkala saat panel terbuka.",
            "Buka Panel Asisten In-Game; baris koneksi muncul otomatis di bawah status thermal.",
            "",
            "Dibaca tanpa izin jaringan tambahan lewat antarmuka jaringan dan /proc/net/wireless; pada sebagian ROM, kekuatan sinyal WiFi tidak terbaca sehingga hanya tampil jenis koneksi."
        ));

        // 6. Keamanan (5 entri)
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
            "Pengingat batas baterai (70%, 80%, atau 90%) dan pantau suhu saat Game Mode, ditambah kontrol pengisian best-effort lewat Shizuku: uji dukungan HP, hentikan ngecas di batas, jeda saat suhu 45°C, dan pulihkan otomatis.",
            "Buka Settings > Bypass Charging, pilih batas baterai (default 80%), colokkan charger, ketuk Uji Dukungan HP Ini, lalu nyalakan Hentikan Ngecas di Batas bila hasil uji didukung.",
            "Shizuku aktif dan charger tercolok untuk uji dan kontrol otomatis.",
            "Bukan bypass perangkat keras: bypass sejati adalah fitur perangkat keras HP dan aplikasi tidak bisa menciptakannya. Kontrol hanya bekerja bila HP mengizinkan jalur kontrol pengisian ditulis lewat Shizuku dan terbukti lewat baca-balik; bila ditolak, fitur kembali ke pengingat dan Pendingin Otomatis."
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
            "Memeriksa 6 hal sekaligus di perangkat saat ini dan menampilkan hasil jujur tiap baris: Shizuku, Overlay, Akses Penggunaan, MediaProjection, Tangkap Audio, dan Tulis Penyimpanan.",
            "Buka Settings > Tes Live Terpadu > ketuk Jalankan Semua Tes. Ketuk tombol perbaikan di baris yang gagal untuk membuka pengaturan yang relevan. Hasil juga dicatat di Log.",
            "Untuk Tangkap Audio: MediaProjection aktif (nyalakan Sound Radar atau Rekam).",
            "Tidak ada hasil yang dipalsukan: status hanya Lolos, Gagal, Belum diuji, atau Tidak dapat diperiksa. MediaProjection yang belum aktif bukan kegagalan, hanya belum diuji."
        ));

        e.add(new Entry(
            GROUP_ALAT,
            "Nonaktifkan Batas Thermal (Shizuku)",
            "Menjalankan cmd thermalservice override-status 0 saat Game Mode aktif agar status thermal yang dilaporkan ke aplikasi menjadi normal, lalu memulihkannya dengan cmd thermalservice reset.",
            "Buka Settings > kartu Nonaktifkan Batas Thermal (Shizuku) lalu nyalakan toggle (default mati). Diterapkan saat Game Mode aktif dan dipulihkan otomatis bila suhu mencapai 45°C, saat Game Mode berhenti, atau aplikasi ditutup.",
            "Shizuku aktif dan berizin.",
            "Hanya mengubah status thermal yang dilaporkan ke aplikasi. Perangkat keras tetap melindungi diri dan tetap ada risiko panas berlebih bila dipakai lama. Sebagian ROM menolak perintah ini; kegagalan ditampilkan jujur di Log."
        ));
        e.add(new Entry(
            GROUP_ALAT,
            "Bekukan Aplikasi Bawaan (Shizuku)",
            "Menampilkan aplikasi bawaan/promosi dari daftar kurasi yang benar-benar terpasang sebagai aplikasi sistem di HP ini, lalu membekukannya dengan pm suspend agar tidak berjalan di latar.",
            "Buka Settings > kartu Bekukan Aplikasi Bawaan (Shizuku), ketuk Bekukan pada aplikasi yang dipilih, atau Cairkan Semua untuk memulihkan semuanya sekaligus.",
            "Shizuku aktif dan berizin.",
            "Aplikasi yang dibekukan tidak bisa dibuka sampai dicairkan kembali dengan pm unsuspend. Hanya paket kurasi yang terpasang sebagai aplikasi bawaan yang ditampilkan; aplikasi sistem inti dan instalasi pengguna tidak pernah disentuh."
        ));
        e.add(new Entry(
            GROUP_OTOMATISASI,
            "Pendingin Otomatis",
            "Mengurangi beban perangkat secara bertahap saat suhu baterai naik selama Game Mode: tahap 1 membatasi refresh rate maks 90Hz, tahap 2 membatasi refresh rate 60Hz dan menghentikan hingga 3 aplikasi latar berat via Shizuku, tahap 3 pada 45°C memberi peringatan kuat dan memulihkan batas thermal.",
            "Buka Settings > kartu Pendingin Otomatis, nyalakan toggle (default aktif), lalu pilih ambang mulai 40, 42, atau 44°C. Nilai refresh rate asli dipulihkan otomatis saat suhu turun, Stop Booster, keluar game, atau aplikasi ditutup.",
            "Izin Ubah Pengaturan Sistem untuk refresh rate; Shizuku opsional untuk menghentikan aplikasi latar.",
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
