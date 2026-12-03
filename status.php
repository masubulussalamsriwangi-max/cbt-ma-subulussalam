<?php
require __DIR__ . '/config.php';
$id = guard();
$pdo = db();
$pdo->prepare("INSERT IGNORE INTO status_peserta (peserta_id, status, waktu_mulai) VALUES (?, 'sedang', NOW())")
    ->execute([$id]);
$st = $pdo->prepare("SELECT status FROM status_peserta WHERE peserta_id = ?");
$st->execute([$id]);
echo json_encode(['ok' => true, 'status' => $st->fetchColumn()]);
