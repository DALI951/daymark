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
        $stmt = $pdo->prepare('SELECT display_name, username FROM dm_users WHERE is_admin = 0 AND is_suspended = 0 AND (friend_code = ? OR username = ?) LIMIT 1');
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
  <title>Join <?= $safeName ?> on DayMark</title>
  <meta property="og:type" content="website" />
  <meta property="og:site_name" content="DayMark" />
  <meta property="og:title" content="Join <?= $safeName ?> on DayMark" />
  <meta property="og:description" content="Track habits together and compete in daily speed-ranked Challenge Habits on DayMark. 100% free &amp; zero ads." />
  <meta property="og:image" content="https://modali.powerpme.com/daymark/og-image.png" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:image" content="https://modali.powerpme.com/daymark/og-image.png" />
  <link rel="icon" type="image/svg+xml" href="/daymark/favicon.svg" />
  <style>
    body { margin:0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background:radial-gradient(circle at top, #1d1a0d 0%, #07080c 58%); color:#f4f4f6; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
    .card { max-width:430px; width:100%; background:#12141c; border:1px solid #262938; border-radius:26px; padding:34px 28px; text-align:center; box-shadow:0 28px 80px rgba(0,0,0,0.55); }
    .badge { display:inline-block; background:#ffd600; color:#0b0c10; font-weight:800; padding:6px 14px; border-radius:999px; font-size:11px; letter-spacing:0.1em; text-transform:uppercase; }
    h1 { margin:18px 0 8px; font-size:24px; }
    p { color:#a4a8b8; line-height:1.55; margin:0 0 22px; font-size:14px; }
    .code { font-family:monospace; font-size:22px; font-weight:800; letter-spacing:0.16em; background:#090b10; border:1px dashed #ffd600; color:#ffd600; padding:14px 18px; border-radius:14px; margin-bottom:20px; user-select:all; }
    .btn { display:block; width:100%; box-sizing:border-box; padding:14px 18px; border-radius:14px; background:#ffd600; color:#0b0c10; font-weight:800; text-decoration:none; font-size:15px; margin-bottom:10px; }
    .btn-dl { background:rgba(255,214,0,0.14); color:#ffd600; border:1px solid rgba(255,214,0,0.4); }
    .btn-ghost { background:#1c1f2b; color:#f4f4f6; border:1px solid #2d3142; cursor:pointer; }
    .back { display:inline-block; margin-top:12px; color:#8d94aa; font-size:12px; text-decoration:none; }
  </style>
</head>
<body>
  <div class="card">
    <span class="badge">DayMark Invite</span>
    <h1>Join <?= $safeName ?> on DayMark</h1>
    <p><?= $safeHandle !== '' ? $safeHandle . ' invited you ' : 'You were invited ' ?>to track habits together and compete in daily Challenge Habits.</p>
    <div class="code" id="codeBox"><?= $safeCode !== '' ? $safeCode : 'DAYMARK' ?></div>
    <a class="btn" href="<?= htmlspecialchars($deepLink, ENT_QUOTES, 'UTF-8') ?>">Open in Android App</a>
    <a class="btn btn-dl" href="/daymark/app/">📱 On iPhone? Open DayMark Web App</a>
    <a class="btn btn-ghost" href="/daymark/download?ref=friend_invite">Download Free Android APK</a>
    <button class="btn btn-ghost" onclick="navigator.clipboard?.writeText(document.getElementById('codeBox').textContent.trim()).then(()=>this.textContent='Copied!')">Copy Friend Code</button>
    <a class="back" href="/daymark/?ref=friend_invite">Explore DayMark &rarr;</a>
  </div>
</body>
</html>
