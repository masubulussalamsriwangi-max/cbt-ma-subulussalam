CREATE TABLE status_peserta (
  peserta_id    VARCHAR(40) PRIMARY KEY,
  status        ENUM('belum','sedang','selesai','dikunci') NOT NULL DEFAULT 'sedang',
  waktu_mulai   DATETIME NULL,
  waktu_selesai DATETIME NULL
);

CREATE TABLE pelanggaran (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  peserta_id VARCHAR(40) NOT NULL,
  jenis      VARCHAR(30) NOT NULL,
  waktu      DATETIME NOT NULL,
  ip         VARCHAR(45),
  INDEX (peserta_id)
);

-- Membuka kunci peserta (misal salah kunci / izin pengawas):
-- UPDATE status_peserta SET status='sedang', waktu_selesai=NULL WHERE peserta_id='NOMOR_PESERTA';
