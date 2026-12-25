# LingXuan (凌玄) - Game Booster Android Universal

**created by Tiiezhu**

LingXuan adalah aplikasi booster game Android non-root berbahasa Indonesia. Aplikasi ini **universal: bisa digunakan di semua model smartphone Android**, tidak terikat merek atau seri perangkat tertentu. Fitur dasar berjalan di Android 7.0 ke atas, dan fitur penuh tersedia di Android 10 ke atas.

LingXuan bekerja murni sebagai overlay dan layanan sistem di luar game. Aplikasi ini tidak menyuntik atau mengubah APK game, tidak membaca memori game, dan tidak melakukan auto-aim atau injeksi sentuhan.

- Nama aplikasi: `LingXuan (凌玄)`
- Paket: `com.tiiezhu.gamebooster`
- Versi: `2.23.0` (`versionCode 38`)
- Ukuran APK: sekitar 0,5 MB, ringan tanpa library berat
- APK siap pasang tersedia di halaman **Releases**

## Kompatibilitas Universal

LingXuan dirancang untuk seluruh smartphone Android. Tidak ada syarat merek, chipset, atau seri perangkat tertentu.

| Kebutuhan | Keterangan |
|---|---|
| Android 7.0 (API 24) ke atas | Fitur dasar: dashboard, BOOST, profil, Game Mode, panel in-game, crosshair, Mode View |
| Android 10 (API 29) ke atas | Fitur penuh: Sound Radar, rekam gameplay, tangkap layar, status thermal sistem |
| Izin overlay (tampil di atas aplikasi lain) | Untuk tab tepi dan panel asisten in-game, crosshair, Mode View, dan Sound Radar |
| Izin ubah pengaturan sistem | Untuk refresh rate layar (60/90/120Hz) dan kunci rotasi otomatis saat Game Mode |
| Shizuku (opsional) | Untuk fitur tingkat sistem: Mode iPad View, DPI per game, boost sistem, nonaktifkan batas thermal, bekukan aplikasi bawaan |
| Layar berapa pun | Profil refresh rate 60/90/120Hz diterapkan mengikuti kemampuan layar perangkat |

Semua fitur yang butuh izin atau perangkat lunak tambahan akan memberi tahu dengan jujur bila belum tersedia, tanpa memblokir fitur lain.

## Fitur Utama

- **Dashboard performa live**: CPU, RAM, suhu baterai, refresh rate, ping, dan cincin skor performa nyata, tanpa angka palsu.
- **One-Tap BOOST**: menghentikan aplikasi latar, membersihkan cache, dan mengoptimalkan RAM sebelum bermain, dengan hasil sebelum dan sesudah yang jujur.
- **Profil performa**: Hemat (60Hz), Seimbang (90Hz), Kompetisi (120Hz), plus 2 profil kustom (nama dan refresh rate), termasuk profil per game dan Mode Turnamen.
- **Game Mode manual**: layar tetap menyala, rotasi otomatis terkunci, blokir update dan sinkronisasi latar, lalu pulihkan semuanya otomatis saat berhenti. Kecerahan layar tidak pernah diubah oleh aplikasi.
- **Panel asisten in-game**: tab tepi yang bisa digeser, membuka panel samping berisi statistik FPS/CPU/RAM/suhu/ping live (sampling hanya saat panel terbuka), Boost Cepat, ganti profil, crosshair, Mode View, Sound Radar, tangkap layar, rekam gameplay, dan Stop Booster.
- **Launcher game**: 12 game populer bawaan plus game kustom pilihan sendiri, dengan Main + Boost satu ketuk, statistik per game, dan info versi/ukuran/data.
- **Crosshair overlay**: bentuk, warna, ukuran, ketebalan, dan posisi yang bisa diatur, dengan preset per jenis game.
- **Mode View**: filter visual layar 4 preset (Jelas, Terang, Vivid, Malam) dengan intensitas 0-100%. Ini filter visual, bukan deteksi musuh.
- **Sound Radar langkah kaki**: membaca audio game secara stereo untuk memperkirakan arah dan jarak suara langkah (Dekat/Sedang/Jauh), dengan kalibrasi per pita frekuensi. Batasan jujur: tidak bisa memilah langkah sendiri, tembakan dan kendaraan bisa salah baca, dan hening bila game memblokir tangkap audio.
- **Mode iPad View dan DPI per game**: mengubah resolusi dan kepadatan layar sementara lewat Shizuku, dipulihkan otomatis saat game ditutup.
- **Pendingin Otomatis**: menurunkan refresh rate bertahap (maks 90Hz di tahap 1, 60Hz + tutup hingga 3 aplikasi latar berat via Shizuku di tahap 2) dan memberi peringatan suhu tinggi serta pemulihan batas thermal di 45°C, lalu memulihkannya saat suhu normal.
- **Nonaktifkan Batas Thermal (Shizuku)**: opsi lanjutan dengan reset keselamatan otomatis di 45°C. Perangkat keras tetap melindungi diri; gunakan dengan bijak.
- **Bekukan Aplikasi Bawaan (Shizuku)**: membekukan aplikasi bawaan yang aman dibekukan agar perangkat lebih ringan, bisa dicairkan kapan saja.
- **Bypass Charging**: pengingat batas isi daya (70/80/90%) dan pantau panas, ditambah kontrol pengisian best-effort lewat Shizuku: uji dukungan HP, hentikan ngecas di batas, jeda saat suhu 45°C, pulihkan otomatis.
- **Statistik dan pencapaian**: durasi main, FPS rata-rata, suhu tertinggi, grafik ping, pencapaian pribadi, dan bagikan statistik sesi sebagai gambar.
- **Panduan Fitur**: 58 entri penjelasan fitur, cara pakai, kebutuhan izin, dan batasan jujur, lengkap dengan pencarian.
- **Pusat Keamanan**: daftar izin dan fungsinya, Tes Live Terpadu (6 pemeriksaan), dan pemeriksaan keamanan mandiri. Data tidak dikirim ke mana pun; aplikasi bekerja offline selain pemeriksaan ping, tes unduh, dan cek update yang kamu jalankan sendiri.
- **Bahasa Indonesia dan Inggris**, animasi halus yang menghormati Reduced Motion, dan tampilan landscape dengan palet LingXuan: obsidian, arang, abu, dan emas antik.

## Catatan Versi 2.23.0

- **Dashboard langsung dapat disentuh saat dibuka**: animasi splash layar penuh yang sebelumnya bisa menelan sentuhan saat dibuka dihapus total, seluruh view dekoratif (`bgView`, `ringView`) dipastikan non-clickable dan non-focusable, serta pemindaian awal yang berat (daftar aplikasi RAM, paket launcher, kurasi bekukan aplikasi, dan probe sysfs) dipindah ke thread latar atau ditunda sampai panel terkait dibuka.
- **Ukuran APK lebih ringkas**: aset foreground ikon adaptif dioptimalkan ke ukuran standar adaptive icon (432x432) tanpa menurunkan ketajaman visual, dan berkas ikon round duplikat dihapus dengan mengarahkan `android:roundIcon` ke sumber yang sama.
- **Penguatan keamanan**: menonaktifkan lalu lintas HTTP cleartext (`usesCleartextTraffic=false`) dan mewajibkan HTTPS pada tes unduh serta cek update, menghapus izin `READ_EXTERNAL_STORAGE` yang tidak dipakai, menambahkan validasi ketat perintah shell Shizuku (refresh rate Pendingin Otomatis, paket `game_driver_opt_in_app`, daftar lindungi, batas nilai `wm size`/`wm density`), serta perlindungan path traversal pada penyimpanan tangkap layar dan ekspor profil.

## Catatan Versi 2.22.0

- **Penghapusan total HUD FPS**: bubble HUD FPS, toggle HUD di panel, tombol Floating Overlay di Tools, dan aktivasi otomatis saat membuka aplikasi dihapus. FPS Boost di Home kini hanya mengatur refresh rate dan game driver (dengan clamp 60 FPS untuk PUBG Mobile Flash). Asisten Game hanya menampilkan tab tepi dan panel samping; statistik FPS di dalam panel samping tetap tersedia dan hanya melakukan sampling saat panel terbuka.
- **Penghapusan total kontrol kecerahan**: semua penggeser kecerahan (Game Mode, panel samping, profil kustom), penguncian kecerahan, dan pembatasan kecerahan di Pendingin Otomatis dihapus. Aplikasi tidak lagi mengubah kecerahan layar sistem, selain satu kali pemulihan otomatis bagi pengguna yang memperbarui dari versi lama dengan penyimpanan kecerahan tertinggal.
- **Pembersihan fitur latar pemberat**: Auto-Boost dari luar (polling latar), profil otomatis berbasis baterai/charger/hemat daya sistem, jadwal Game Mode dan pembersihan sampah, pembersihan cache/statistik/riwayat mingguan, cek update mingguan, riwayat dan filter notifikasi (beserta layanan NotificationListener), pengikut penghemat data sistem, peringatan FPS turun, auto-boost RAM rendah, pengingat baterai penuh 100%, Mode Minimalis, dan pintasan chat di panel dihapus agar lebih ringan saat bermain.

## Catatan Jujur

- LingXuan adalah overlay dan pengoptimal sistem, bukan alat curang. Tidak ada injeksi ke game, pembacaan memori, atau auto-aim.
- Bypass Charging bukan bypass pengisian daya perangkat keras: bypass sejati adalah fitur perangkat keras HP dan aplikasi tidak bisa menciptakannya. Kontrol hanya bekerja bila HP mengizinkan jalur kontrol pengisian ditulis lewat Shizuku dan terbukti lewat baca-balik; bila ditolak, fitur kembali ke pengingat dan Pendingin Otomatis.
- Perlindungan anti-reverse-engineering di dalam aplikasi adalah penghambat dasar, bukan jaminan mutlak.
- Beberapa fitur tingkat sistem membutuhkan Shizuku yang sudah dipasangkan; tanpa Shizuku, fitur lain tetap berjalan normal.

## Cara Build dari Source

Butuh JDK 17 dan Android SDK (platform android-34, build-tools 34.0.0). Tanpa Gradle:

```bash
export JAVA_HOME=/path/ke/jdk17
export ANDROID_HOME=/path/ke/android-sdk
./build.sh
```

`build.sh` mengompilasi dengan `javac`, `d8`, dan `aapt2`, lalu menandatangani APK. Bila keystore belum ada, script membuat keystore debug sendiri. Catatan: APK hasil build sendiri memiliki sertifikat berbeda dari rilis resmi, sehingga pemeriksaan tanda tangan di dalam aplikasi akan menandai build tersebut dan menonaktifkan Sound Radar; sesuaikan pin sertifikat di `AppGuard.java` bila membangun untuk pemakaian sendiri.

Pengujian mandiri:

```bash
$JAVA_HOME/bin/javac -encoding UTF-8 -cp build/manual-apk/classes:$ANDROID_HOME/platforms/android-34/android.jar test/SelfCheck.java
$JAVA_HOME/bin/java -ea -cp test:build/manual-apk/classes SelfCheck
```

## Struktur Proyek

- `app/src/main/java/com/tiiezhu/gamebooster/`: seluruh source code aplikasi
- `app/src/main/res/`: ikon adaptif dan resource
- `libs/`: library Shizuku API 13.1.5
- `icon/`: artwork ikon LingXuan
- `test/SelfCheck.java`: pengujian mandiri
- `build.sh`: script build manual
