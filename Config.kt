package id.sekolah.cat

/** Ubah nilai di sini sebelum build. */
object Config {
    const val EXAM_URL = "https://cat.masubulussalam.my.id"
    // Folder tempat file PHP dari folder "server" diunggah (tanpa garis miring di akhir)
    const val API_URL = "https://cat.masubulussalam.my.id/cat-app"
    // Harus sama dengan APP_KEY di server/config.php
    const val APP_KEY = "GANTI-DENGAN-KUNCI-RAHASIA"
    // Batas pelanggaran sebelum ujian dikunci
    const val MAX_VIOLATIONS = 3
}
