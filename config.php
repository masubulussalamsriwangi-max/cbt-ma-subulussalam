<?php
// Isi sesuai database hosting Anda
const DB_HOST = 'localhost';
const DB_NAME = 'NAMA_DATABASE';
const DB_USER = 'USER_DATABASE';
const DB_PASS = 'PASSWORD_DATABASE';
// Harus sama dengan APP_KEY di Config.kt
const APP_KEY = 'GANTI-DENGAN-KUNCI-RAHASIA';

function db(): PDO {
    static $pdo = null;
    if (!$pdo) {
        $pdo = new PDO('mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4',
            DB_USER, DB_PASS, [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION]);
    }
    return $pdo;
}

function fail(int $code): void {
    http_response_code($code);
    exit(json_encode(['ok' => false]));
}

// Memeriksa kunci aplikasi + nomor peserta, mengembalikan nomor peserta
function guard(): string {
    header('Content-Type: application/json');
    if ($_SERVER['REQUEST_METHOD'] !== 'POST') fail(405);
    if (!hash_equals(APP_KEY, $_SERVER['HTTP_X_APP_KEY'] ?? '')) fail(403);
    $id = $_POST['peserta'] ?? '';
    if (!preg_match('/^[A-Za-z0-9._-]{1,40}$/', $id)) fail(400);
    return $id;
}
