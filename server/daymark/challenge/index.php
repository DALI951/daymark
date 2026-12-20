<?php
declare(strict_types=1);

require_once __DIR__ . '/../api/lib/Config.php';
require_once __DIR__ . '/../api/lib/Db.php';
require_once __DIR__ . '/../api/lib/ChallengeRules.php';

$code = strtoupper(preg_replace('/[^A-Za-z0-9_-]/', '', (string)($_GET['code'] ?? '')) ?: '');
$found = false;
$title = 'DayMark Challenge';
$description = '';
$creatorName = 'A DayMark friend';
$memberCount = 1;
$windowLabel = 'All day';
$trackingType = 'TICK';
$status = 'ACTIVE';

if ($code !== '') {
    try {
        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'SELECT c.*, u.display_name AS creator_name, u.username AS creator_username,
                    (SELECT COUNT(*) FROM dm_challenge_members cm WHERE cm.challenge_id = c.id AND cm.status = "ACCEPTED") AS member_count
             FROM dm_challenges c
             JOIN dm_users u ON u.id = c.creator_id
             WHERE c.invite_code = ? LIMIT 1'
        );
        $stmt->execute([$code]);
        $c = $stmt->fetch();
        if ($c) {
            $found = true;
            $title = (string)$c['title'];
            $description = trim((string)$c['description']);
            $creatorName = $c['creator_name'] !== '' ? (string)$c['creator_name'] : ('@' . (string)$c['creator_username']);
            $memberCount = max(1, (int)$c['member_count']);
            $openMin = $c['checkin_open_minute'] !== null ? (int)$c['checkin_open_minute'] : null;
            $closeMin = $c['checkin_close_minute'] !== null ? (int)$c['checkin_close_minute'] : null;
            $windowLabel = ChallengeRules::windowLabel($openMin, $closeMin);
            $trackingType = (string)$c['tracking_type'];
            $status = (string)$c['status'];
        }
    } catch (Throwable $e) {
        // Render clean fallback card
    }
}

$safeCode = htmlspecialchars($code !== '' ? $code : 'DAYMARK', ENT_QUOTES, 'UTF-8');
$safeTitle = htmlspecialchars($title, ENT_QUOTES, 'UTF-8');
$safeDesc = htmlspecialchars($description, ENT_QUOTES, 'UTF-8');
$safeCreator = htmlspecialchars($creatorName, ENT_QUOTES, 'UTF-8');
$safeWindow = htmlspecialchars($windowLabel, ENT_QUOTES, 'UTF-8');
$ogTitle = $found
    ? htmlspecialchars("🏆 {$creatorName} challenged you: {$title}", ENT_QUOTES, 'UTF-8')
    : '🏆 Join a DayMark Habit Challenge';
$ogDesc = $found
    ? htmlspecialchars("Join {$memberCount} player" . ($memberCount === 1 ? '' : 's') . " on DayMark · Check-ins: {$windowLabel} · 1st place gets +10 pts daily. Free & zero ads.", ENT_QUOTES, 'UTF-8')
    : 'Compete with friends in daily speed-ranked habit challenges on DayMark. 100% free & ad-free Android app.';
$canonicalUrl = htmlspecialchars('https://modali.powerpme.com/daymark/c/' . rawurlencode($code), ENT_QUOTES, 'UTF-8');
$deepLink = htmlspecialchars('daymark://challenge/' . rawurlencode($code), ENT_QUOTES, 'UTF-8');
?>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title><?= $ogTitle ?></title>
  <meta name="description" content="<?= $ogDesc ?>" />
  <meta property="og:type" content="website" />
  <meta property="og:site_name" content="DayMark" />
  <meta property="og:title" content="<?= $ogTitle ?>" />
  <meta property="og:description" content="<?= $ogDesc ?>" />
  <meta property="og:url" content="<?= $canonicalUrl ?>" />
  <meta property="og:image" content="https://modali.powerpme.com/daymark/og-image.png" />
  <meta property="og:image:width" content="1200" />
  <meta property="og:image:height" content="630" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:title" content="<?= $ogTitle ?>" />
  <meta name="twitter:description" content="<?= $ogDesc ?>" />
  <meta name="twitter:image" content="https://modali.powerpme.com/daymark/og-image.png" />
  <link rel="icon" type="image/svg+xml" href="/daymark/favicon.svg" />
  <meta name="theme-color" content="#ffd600" />
  <style>
    body { margin:0; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; background:radial-gradient(circle at top,#241f0b 0%,#07080c 58%); color:#f4f5f8; display:flex; align-items:center; justify-content:center; min-height:100vh; padding:24px; }
    .card { max-width:440px; width:100%; background:#12141c; border:1px solid rgba(255,214,0,0.32); border-radius:26px; padding:32px 26px; text-align:center; box-shadow:0 28px 80px rgba(0,0,0,0.6); }
    .badge { display:inline-block; background:#ffd600; color:#0b0c10; font-weight:800; padding:6px 14px; border-radius:999px; font-size:11px; letter-spacing:0.1em; text-transform:uppercase; }
    h1 { margin:16px 0 8px; font-size:25px; line-height:1.25; }
    .sub { color:#a4abbe; font-size:14px; line-height:1.5; margin:0 0 18px; }
    .chips { display:flex; gap:8px; justify-content:center; flex-wrap:wrap; margin-bottom:20px; }
    .chip { background:#1b1f2d; border:1px solid #2b3044; color:#dce2f0; font-size:12px; font-weight:600; padding:6px 11px; border-radius:999px; }
    .code { font-family:monospace; font-size:22px; font-weight:800; letter-spacing:0.18em; background:#090b10; border:1px dashed #ffd600; color:#ffd600; padding:13px 16px; border-radius:14px; margin-bottom:18px; user-select:all; }
    .btn { display:block; width:100%; box-sizing:border-box; padding:14px 18px; border-radius:14px; background:#ffd600; color:#0b0c10; font-weight:800; text-decoration:none; font-size:15px; margin-bottom:10px; border:none; cursor:pointer; }
    .btn-dl { background:rgba(255,214,0,0.14); color:#ffd600; border:1px solid rgba(255,214,0,0.42); }
    .btn-ghost { background:#1c1f2b; color:#f4f5f8; border:1px solid #2d3142; }
    .foot { margin-top:14px; font-size:12px; color:#8890a6; }
    .foot a { color:#ffd600; text-decoration:none; font-weight:600; }
  </style>
</head>
<body>
  <div class="card">
    <span class="badge">DayMark Challenge</span>
    <?php if ($found): ?>
      <h1><?= $safeTitle ?></h1>
      <p class="sub">
        <strong><?= $safeCreator ?></strong> challenged you to compete daily — 1st place earns <strong>+10 pts</strong>, 2nd +7, 3rd +5. No streak freezes!
        <?= $safeDesc !== '' ? '<br><br>' . $safeDesc : '' ?>
      </p>
      <div class="chips">
        <span class="chip">👥 <?= $memberCount ?> player<?= $memberCount === 1 ? '' : 's' ?></span>
        <span class="chip">🕒 <?= $safeWindow ?></span>
        <span class="chip">⚡ <?= htmlspecialchars($trackingType, ENT_QUOTES, 'UTF-8') ?></span>
      </div>
    <?php else: ?>
      <h1>Challenge Invite</h1>
      <p class="sub">Open DayMark to join this challenge and race your friends on the daily leaderboard.</p>
    <?php endif; ?>

    <div class="code" id="codeBox"><?= $safeCode ?></div>
    <a class="btn" href="<?= $deepLink ?>">Open &amp; Join in Android App</a>
    <a class="btn btn-dl" href="/daymark/app/?join=<?= rawurlencode($code) ?>">📱 On iPhone? Join in Web App</a>
    <a class="btn btn-ghost" href="/daymark/download?ref=challenge_invite">Download Free Android APK</a>
    <button class="btn btn-ghost" onclick="navigator.clipboard?.writeText(document.getElementById('codeBox').textContent.trim()).then(()=>this.textContent='Code Copied!')">Copy Invite Code</button>
    <div class="foot">100% Free · Zero Ads · <a href="/daymark/?ref=challenge_invite">Explore DayMark &rarr;</a></div>
  </div>
</body>
</html>
