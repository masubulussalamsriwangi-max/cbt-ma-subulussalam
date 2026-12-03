<?php
require __DIR__ . '/config.php';
$id = guard();
$jenis = $_POST['jenis'] ?? '';
if (!in_array($jenis, ['fokus_hilang', 'multi_window', 'pip', 'overlay_touch', 'meninggalkan_aplikasi'], true)) fail(400);
db()->prepare("INSERT INTO pelanggaran (peserta_id, jenis, waktu, ip) VALUES (?, ?, NOW(), ?)")
    ->execute([$id, $jenis, $_SERVER['REMOTE_ADDR'] ?? '']);
echo json_encode(['ok' => true]);
