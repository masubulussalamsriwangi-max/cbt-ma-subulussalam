<?php
require __DIR__ . '/config.php';
$id = guard();
$alasan = $_POST['alasan'] ?? '';
if (!in_array($alasan, ['selesai', 'dikunci'], true)) fail(400);
$pdo = db();
$pdo->prepare("UPDATE status_peserta SET status = ?, waktu_selesai = NOW() WHERE peserta_id = ? AND status = 'sedang'")
    ->execute([$alasan, $id]);
$st = $pdo->prepare("SELECT status FROM status_peserta WHERE peserta_id = ?");
$st->execute([$id]);
// ok hanya jika status akhir sesuai (aman jika permintaan diulang saat sinyal buruk)
echo json_encode(['ok' => $st->fetchColumn() === $alasan]);
