<?php
declare(strict_types=1);

require_once __DIR__ . '/lib/Config.php';
require_once __DIR__ . '/lib/Db.php';
require_once __DIR__ . '/lib/Http.php';
require_once __DIR__ . '/lib/Jwt.php';
require_once __DIR__ . '/lib/AuthMiddleware.php';
require_once __DIR__ . '/lib/ChallengeRules.php';
require_once __DIR__ . '/lib/SchemaUpgrader.php';
require_once __DIR__ . '/lib/MonthlySpecials.php';
require_once __DIR__ . '/lib/ChallengeAiDesigner.php';

if (is_file(__DIR__ . '/lib/NotificationTemplates.php')) {
    require_once __DIR__ . '/lib/NotificationTemplates.php';
}
if (is_file(__DIR__ . '/lib/FcmService.php')) {
    require_once __DIR__ . '/lib/FcmService.php';
}

foreach (glob(__DIR__ . '/controllers/*.php') ?: [] as $ctrl) {
    require_once $ctrl;
}

Http::cors();

set_exception_handler(static function (Throwable $e): void {
    error_log('[DayMark API] ' . $e->getMessage() . ' in ' . $e->getFile() . ':' . $e->getLine());
    Http::error('INTERNAL_ERROR', 'An unexpected server error occurred.', 500);
});

$method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
$uriPath = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';

// Strip /daymark/api or /api prefix cleanly
$path = preg_replace('#^/daymark/api#', '', $uriPath);
if ($path === $uriPath) {
    $path = preg_replace('#^/api#', '', $uriPath);
}
$path = '/' . trim((string)$path, '/');

// --- Health ---
if ($method === 'GET' && ($path === '/health' || $path === '/')) {
    $dbOk = 'error';
    try {
        Db::pdo()->query('SELECT 1');
        $dbOk = 'ok';
    } catch (Throwable $e) {
        $dbOk = 'error';
    }
    Http::respond([
        'status' => 'ok',
        'service' => 'daymark-api',
        'db' => $dbOk,
        'serverTimeMillis' => (int)round(microtime(true) * 1000),
    ]);
}

// --- Auth ---
if ($method === 'POST' && $path === '/auth/register') { AuthController::register(); }
if ($method === 'POST' && $path === '/auth/login') { AuthController::login(); }
if ($method === 'POST' && $path === '/auth/google') { AuthController::google(); }
if ($method === 'POST' && $path === '/auth/refresh') { AuthController::refresh(); }
if ($method === 'POST' && $path === '/auth/logout') { AuthController::logout(); }

// --- Profile ---
if ($method === 'GET' && $path === '/profile/me') { ProfileController::me(); }
if ($method === 'POST' && $path === '/profile/setup') { ProfileController::setup(); }
if ($method === 'PATCH' && $path === '/profile/me') { ProfileController::updateMe(); }
if ($method === 'DELETE' && $path === '/profile/me') { ProfileController::deleteMe(); }
if ($method === 'POST' && $path === '/profile/device-token') { ProfileController::registerDeviceToken(); }
if ($method === 'GET' && $path === '/profile/awards') { ProfileController::awards(); }
if ($method === 'POST' && $path === '/profile/claim-referral') { ProfileController::claimReferral(); }

// --- Sync ---
if (class_exists('SyncController')) {
    if ($method === 'POST' && $path === '/sync/push') { SyncController::push(); }
    if ($method === 'GET' && $path === '/sync/pull') { SyncController::pull(); }
}

// --- Friends & Per-Friend Privacy ---
if (class_exists('FriendsController')) {
    if ($method === 'GET' && $path === '/friends') { FriendsController::listAll(); }
    if ($method === 'GET' && $path === '/friends/search') { FriendsController::search(); }
    if ($method === 'POST' && $path === '/friends/request') { FriendsController::sendRequest(); }
    if ($method === 'POST' && preg_match('#^/friends/requests/(\d+)/accept$#', $path, $m)) {
        FriendsController::acceptRequest((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/friends/requests/(\d+)/decline$#', $path, $m)) {
        FriendsController::declineRequest((int)$m[1]);
    }
    if ($method === 'DELETE' && preg_match('#^/friends/(\d+)$#', $path, $m)) {
        FriendsController::unfriend((int)$m[1]);
    }
    if ($method === 'GET' && preg_match('#^/friends/(\d+)/privacy$#', $path, $m)) {
        FriendsController::getPrivacy((int)$m[1]);
    }
    if ($method === 'PUT' && preg_match('#^/friends/(\d+)/privacy$#', $path, $m)) {
        FriendsController::updatePrivacy((int)$m[1]);
    }
    if ($method === 'GET' && preg_match('#^/friends/(\d+)/profile$#', $path, $m)) {
        FriendsController::viewProfile((int)$m[1]);
    }
}

// --- Challenges & Leaderboards ---
if (class_exists('ChallengesController')) {
    if ($method === 'GET' && $path === '/challenges') { ChallengesController::listAll(); }
    if ($method === 'GET' && $path === '/challenges/monthly-special') { ChallengesController::monthlySpecial(); }
    if ($method === 'POST' && $path === '/challenges/ai-design') { ChallengesController::aiDesign(); }
    if ($method === 'POST' && $path === '/challenges') { ChallengesController::create(); }
    if ($method === 'GET' && preg_match('#^/challenges/invite/([A-Za-z0-9_-]+)$#', $path, $m)) {
        ChallengesController::previewByInviteCode((string)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/challenges/invite/([A-Za-z0-9_-]+)/join$#', $path, $m)) {
        ChallengesController::joinByInviteCode((string)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/challenges/(\d+)/respond$#', $path, $m)) {
        ChallengesController::respond((int)$m[1]);
    }
    if ($method === 'GET' && preg_match('#^/challenges/(\d+)$#', $path, $m)) {
        ChallengesController::detail((int)$m[1]);
    }
    if ($method === 'PATCH' && preg_match('#^/challenges/(\d+)$#', $path, $m)) {
        ChallengesController::update((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/challenges/(\d+)/invite$#', $path, $m)) {
        ChallengesController::inviteFriends((int)$m[1]);
    }
    if ($method === 'DELETE' && preg_match('#^/challenges/(\d+)$#', $path, $m)) {
        ChallengesController::deleteOrLeave((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/challenges/(\d+)/progress$#', $path, $m)) {
        ChallengesController::upsertProgress((int)$m[1]);
    }
    if ($method === 'DELETE' && preg_match('#^/challenges/(\d+)/progress/today$#', $path, $m)) {
        ChallengesController::uncheckToday((int)$m[1]);
    }
    if ($method === 'DELETE' && preg_match('#^/challenges/(\d+)/checkins/(\d+)/today$#', $path, $m)) {
        ChallengesController::creatorRemoveSubmission((int)$m[1], (int)$m[2]);
    }
}

// --- Telemetry & Feedback / Roadmap ---
if (class_exists('TelemetryController')) {
    if ($method === 'POST' && $path === '/telemetry/ping') { TelemetryController::ping(); }
    if ($method === 'POST' && $path === '/telemetry/crash') { TelemetryController::crash(); }
    if ($method === 'GET' && $path === '/admin/analytics') { TelemetryController::adminAnalytics(); }
}
if (class_exists('FeedbackController')) {
    if ($method === 'POST' && $path === '/feedback') { FeedbackController::submit(); }
    if ($method === 'GET' && $path === '/roadmap') { FeedbackController::roadmap(); }
    if ($method === 'POST' && preg_match('#^/roadmap/(\d+)/vote$#', $path, $m)) {
        FeedbackController::toggleVote((int)$m[1]);
    }
    if ($method === 'GET' && $path === '/admin/feedback') { FeedbackController::adminList(); }
    if ($method === 'PATCH' && preg_match('#^/admin/feedback/(\d+)$#', $path, $m)) {
        FeedbackController::adminUpdate((int)$m[1]);
    }
}

// --- Admin ---
if (class_exists('AdminController')) {
    if ($method === 'POST' && $path === '/admin/login') { AdminController::login(); }
    if ($method === 'GET' && $path === '/admin/overview') { AdminController::overview(); }
    if ($method === 'GET' && $path === '/admin/downloads') { AdminController::downloads(); }
    if ($method === 'GET' && $path === '/admin/users') { AdminController::listUsers(); }
    if ($method === 'POST' && preg_match('#^/admin/users/(\d+)/suspend$#', $path, $m)) {
        AdminController::setSuspended((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/admin/users/(\d+)/reset-password$#', $path, $m)) {
        AdminController::resetPassword((int)$m[1]);
    }
    if ($method === 'DELETE' && preg_match('#^/admin/users/(\d+)$#', $path, $m)) {
        AdminController::deleteUser((int)$m[1]);
    }
    if ($method === 'GET' && $path === '/admin/challenges') { AdminController::listChallenges(); }
    if ($method === 'GET' && preg_match('#^/admin/challenges/(\d+)/grid$#', $path, $m)) {
        AdminController::challengeGrid((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/admin/challenges/(\d+)/checkins$#', $path, $m)) {
        AdminController::setChallengeCheckin((int)$m[1]);
    }
    if ($method === 'POST' && preg_match('#^/admin/challenges/(\d+)/members/(\d+)/reset$#', $path, $m)) {
        AdminController::resetChallengeMember((int)$m[1], (int)$m[2]);
    }
    if ($method === 'POST' && preg_match('#^/admin/challenges/(\d+)/members/(\d+)/suspend$#', $path, $m)) {
        AdminController::suspendChallengeMember((int)$m[1], (int)$m[2]);
    }
    if ($method === 'GET' && $path === '/admin/broadcasts') { AdminController::listBroadcasts(); }
    if ($method === 'POST' && $path === '/admin/broadcast') { AdminController::sendBroadcast(); }
}

Http::error('NOT_FOUND', "Route {$method} {$path} not found.", 404);
