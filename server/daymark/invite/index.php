<?php
declare(strict_types=1);

require_once __DIR__ . '/../api/lib/Config.php';
require_once __DIR__ . '/../api/lib/Db.php';

$code = preg_replace('/[^A-Za-z0-9_-]/', '', (string)($_GET['code'] ?? ''));
$inviterName = 'a DayMark friend';
$inviterHandle = '';

if ($code !== '') {
    try {
        $pdo = Db::pdo();
        $stmt = $pdo->prepare('SELECT display_name, username FROM dm_users WHERE friend_code = ? OR username = ? LIMIT 1');
        $stmt->execute([strtoupper($code), strtolower($code)]);
        $row = $stmt->fetch();
        if ($row) {
            $inviterName = $row['display_name'] !== '' ? (string)$row['display_name'] : 'a DayMark friend';
            if (!empty($row['username'])) {
                $inviterHandle = '@' . (string)$row['username'];
            }
        }
    } catch (Throwable $e) {
        // Render generic fallback page cleanly
    }
}

$safeCode = htmlspecialchars($code, ENT_QUOTES, 'UTF-8');
$safeName = htmlspecialchars($inviterName, ENT_QUOTES, 'UTF-8');
$safeHandle = htmlspecialchars($inviterHandle, ENT_QUOTES, 'UTF-8');
$deepLink = 'daymark://invite/' . rawurlencode($code);
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>DayMark Friend Invite</title>
  <style>
    body { margin:0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background:#0b0c10; color:#f4f4f6; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
    .card { max-width:420px; width:100%; background:#15171e; border:1px solid #262936; border-radius:24px; padding:32px; text-align:center; box-shadow:0 24px 64px rgba(0,0,0,0.45); }
    .badge { display:inline-block; background:#ffd600; color:#0b0c10; font-weight:800; padding:6px 14px; border-radius:999px; font-size:12px; letter-spacing:0.08em; text-transform:uppercase; }
    h1 { margin:18px 0 8px; font-size:24px; }
    p { color:#a4a8b8; line-height:1.5; margin:0 0 22px; }
    .code { font-family:monospace; font-size:22px; font-weight:800; letter-spacing:0.16em; background:#0e1015; border:1px dashed #ffd600; color:#ffd600; padding:14px 18px; border-radius:14px; margin-bottom:20px; user-select:all; }
    .btn { display:block; width:100%; box-sizing:border-box; padding:14px 18px; border-radius:14px; background:#ffd600; color:#0b0c10; font-weight:800; text-decoration:none; font-size:16px; margin-bottom:10px; }
    .btn-ghost { background:#20232e; color:#f4f4f6; border:1px solid #2d3142; cursor:pointer; }
  </style>
</head>
<body>
  <div class="card">
    <span class="badge">DayMark Invite</span>
    <h1>Join <?= $safeName ?> on DayMark</h1>
    <p><?= $safeHandle !== '' ? $safeHandle . ' invited you ' : 'You were invited ' ?>to track habits together and race in daily Challenge Habits.</p>
    <div class="code" id="codeBox"><?= $safeCode !== '' ? $safeCode : 'DAYMARK' ?></div>
    <a class="btn" href="<?= htmlspecialchars($deepLink, ENT_QUOTES, 'UTF-8') ?>">Open in DayMark App</a>
    <button class="btn btn-ghost" onclick="navigator.clipboard?.writeText(document.getElementById('codeBox').textContent.trim()).then(()=>this.textContent='Copied!')">Copy Friend Code</button>
  </div>
</body>
</html>
