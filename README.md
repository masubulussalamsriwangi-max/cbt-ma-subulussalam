# CBT MA Subulussalam (Android) — panduan singkat

## 1. Server (hosting PHP/MySQL)
1. Buat folder `cat-app` di hosting, unggah isi folder `server/` (config.php, status.php, selesai.php, pelanggaran.php).
2. Buka phpMyAdmin → import `server/schema.sql`.
3. Edit `config.php`: isi data database dan ganti `APP_KEY` dengan kata acak panjang.
4. Unggah `unduh.html` dan `logo.png` ke hosting sebagai halaman unduhan untuk peserta (ganti link GitHub di dalamnya).

## 2. Aplikasi
1. Edit `app/src/main/java/id/sekolah/cat/Config.kt`: samakan `APP_KEY`, cek `EXAM_URL` dan `API_URL`.
2. Buat repository di GitHub, unggah SEMUA isi folder ini (pastikan folder `.github` ikut).
3. Buka tab **Actions** → tunggu build selesai (±5 menit).
4. APK otomatis muncul di tab **Releases** dengan nama `CBT-Subulussalam.apk`. Link tetapnya:
   `https://github.com/USERNAME/NAMA-REPO/releases/latest/download/CBT-Subulussalam.apk`

## 3. Peserta
Buka halaman `unduh.html` → Unduh → Instal (izinkan sumber tidak dikenal) → buka aplikasi.

## Catatan
- Minimal Android 8.0. Pada Android 12+ aplikasi meminta sistem menyembunyikan overlay aplikasi lain; hasilnya tetap bergantung pada versi Android dan modifikasi pabrikan.
- `FLAG_SECURE` membantu mencegah screenshot/perekaman layar oleh mekanisme Android yang menghormatinya; tidak mencegah kamera eksternal atau semua metode modifikasi sistem.
- Saat ujian dimulai, `startLockTask()` pada HP pribadi biasanya hanya menawarkan screen pinning, bukan kiosk mode terkelola. Siswa mungkin masih dapat keluar melalui kontrol sistem.
- Sentuhan yang terdeteksi tertutup/terhalang jendela ditolak oleh `SecureWebView` dan dicatat sebagai indikasi.
- Peristiwa fokus, Home, split-screen, PiP, dan sentuhan terhalang dicatat. Callback yang berdekatan digabungkan agar satu tindakan tidak dihitung berulang.
- Batas peringatan diatur di `Config.MAX_VIOLATIONS` (bawaan 3). Pada versi ini ujian tidak otomatis dikunci hanya berdasarkan sinyal perangkat; pengawas memeriksa log terlebih dahulu untuk mengurangi salah-kunci.
- **Tidak ada aplikasi Android biasa yang dapat menjamin pemblokiran sempurna seluruh floating window pada HP pribadi.** Untuk jaminan kiosk lebih kuat diperlukan perangkat yang dikelola sekolah (Device Owner/MDM), yang bukan sasaran mode BYOD ini.
- iPhone tidak dapat menjalankan APK Android. Gunakan CBT web di Safari; Guided Access atau Single App Mode adalah pengaturan iOS terpisah.
- `APP_KEY` yang ditanam di APK dapat diekstrak oleh pihak yang membongkar APK. Gunakan HTTPS, pembatasan API di server, dan autentikasi/sesi peserta; jangan menganggap APP_KEY di aplikasi sebagai rahasia yang tidak bisa diketahui.
- Membuka kunci peserta: lihat komentar di akhir `schema.sql`.
