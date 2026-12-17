<?php
declare(strict_types=1);

final class FeedbackController
{
    public static function submit(): void
    {
        $user = AuthMiddleware::requireUser();
        $body = Http::jsonBody();

        $category = strtoupper(trim((string)($body['category'] ?? 'IDEA')));
        if (!in_array($category, ['IDEA', 'BUG', 'GENERAL'], true)) {
            $category = 'IDEA';
        }
        $message = trim((string)($body['message'] ?? ''));
        if (strlen($message) < 4) {
            Http::error('INVALID_MESSAGE', 'Please write a little more detail before submitting.', 422);
        }
        $message = substr($message, 0, 2000);
        $showUsername = !empty($body['showUsernamePublicly']) ? 1 : 0;
        $metaRaw = $body['metadata'] ?? [];
        $metaJson = json_encode(is_array($metaRaw) ? $metaRaw : [], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) ?: '{}';

        $pdo = Db::pdo();
        $stmt = $pdo->prepare(
            'INSERT INTO dm_feedback (user_id, category, message, metadata_json, show_username_publicly)
             VALUES (?, ?, ?, ?, ?)'
        );
        $stmt->execute([(int)$user['id'], $category, $message, substr($metaJson, 0, 2000), $showUsername]);
        $newId = (int)$pdo->lastInsertId();

        // Auto-upvote own idea
        $pdo->prepare('INSERT IGNORE INTO dm_feedback_votes (feedback_id, user_id) VALUES (?, ?)')->execute([$newId, (int)$user['id']]);

        Http::respond(['ok' => true, 'id' => $newId], 201);
    }

    public static function roadmap(): void
    {
        $user = AuthMiddleware::requireUser();
        $uid = (int)$user['id'];
        $pdo = Db::pdo();

        $stmt = $pdo->prepare(
            'SELECT f.id, f.category, f.public_title, f.message, f.status, f.show_username_publicly,
                    f.admin_note, f.created_at, u.username,
                    (SELECT COUNT(*) FROM dm_feedback_votes v WHERE v.feedback_id = f.id) AS vote_count,
                    EXISTS(SELECT 1 FROM dm_feedback_votes v WHERE v.feedback_id = f.id AND v.user_id = ?) AS has_voted
             FROM dm_feedback f
             JOIN dm_users u ON u.id = f.user_id
             WHERE f.is_public_roadmap = 1
             ORDER BY FIELD(f.status, "IN_PROGRESS", "PLANNED", "UNDER_REVIEW", "SHIPPED", "NEW"), vote_count DESC, f.id DESC
             LIMIT 100'
        );
        $stmt->execute([$uid]);

        $items = [];
        foreach ($stmt->fetchAll() as $r) {
            $title = trim((string)$r['public_title']);
            if ($title === '') {
                $title = mb_substr(trim((string)$r['message']), 0, 120);
            }
            $items[] = [
                'id' => (int)$r['id'],
                'category' => (string)$r['category'],
                'title' => $title,
                'description' => (string)$r['message'],
                'status' => (string)$r['status'],
                'adminNote' => (string)$r['admin_note'],
                'authorHandle' => ((int)$r['show_username_publicly'] === 1 && !empty($r['username'])) ? '@' . (string)$r['username'] : null,
                'voteCount' => (int)$r['vote_count'],
                'hasVoted' => (bool)$r['has_voted'],
                'createdAt' => (string)$r['created_at'],
            ];
        }

        Http::respond(['items' => $items]);
    }

    public static function toggleVote(int $feedbackId): void
    {
        $user = AuthMiddleware::requireUser();
        $uid = (int)$user['id'];
        $pdo = Db::pdo();

        $chk = $pdo->prepare('SELECT id FROM dm_feedback WHERE id = ? AND is_public_roadmap = 1 LIMIT 1');
        $chk->execute([$feedbackId]);
        if (!$chk->fetch()) {
            Http::error('NOT_FOUND', 'Roadmap item not found.', 404);
        }

        $exists = $pdo->prepare('SELECT 1 FROM dm_feedback_votes WHERE feedback_id = ? AND user_id = ?');
        $exists->execute([$feedbackId, $uid]);
        if ($exists->fetch()) {
            $pdo->prepare('DELETE FROM dm_feedback_votes WHERE feedback_id = ? AND user_id = ?')->execute([$feedbackId, $uid]);
            $hasVoted = false;
        } else {
            $pdo->prepare('INSERT IGNORE INTO dm_feedback_votes (feedback_id, user_id) VALUES (?, ?)')->execute([$feedbackId, $uid]);
            $hasVoted = true;
        }

        $cntStmt = $pdo->prepare('SELECT COUNT(*) FROM dm_feedback_votes WHERE feedback_id = ?');
        $cntStmt->execute([$feedbackId]);
        $voteCount = (int)$cntStmt->fetchColumn();

        Http::respond([
            'id' => $feedbackId,
            'hasVoted' => $hasVoted,
            'voteCount' => $voteCount,
        ]);
    }

    public static function adminList(): void
    {
        AuthMiddleware::requireAdmin();
        $pdo = Db::pdo();

        $category = strtoupper(trim((string)($_GET['category'] ?? '')));
        $status = strtoupper(trim((string)($_GET['status'] ?? '')));

        $where = ['1=1'];
        $params = [];
        if (in_array($category, ['IDEA', 'BUG', 'GENERAL'], true)) {
            $where[] = 'f.category = ?';
            $params[] = $category;
        }
        if (in_array($status, ['NEW', 'UNDER_REVIEW', 'PLANNED', 'IN_PROGRESS', 'SHIPPED'], true)) {
            $where[] = 'f.status = ?';
            $params[] = $status;
        }

        $sql = 'SELECT f.*, u.email, u.username, u.display_name,
                       (SELECT COUNT(*) FROM dm_feedback_votes v WHERE v.feedback_id = f.id) AS vote_count
                FROM dm_feedback f
                JOIN dm_users u ON u.id = f.user_id
                WHERE ' . implode(' AND ', $where) . '
                ORDER BY f.id DESC
                LIMIT 200';
        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);

        $items = [];
        foreach ($stmt->fetchAll() as $r) {
            $items[] = [
                'id' => (int)$r['id'],
                'category' => (string)$r['category'],
                'message' => (string)$r['message'],
                'metadata' => json_decode((string)$r['metadata_json'], true) ?: [],
                'showUsernamePublicly' => (bool)$r['show_username_publicly'],
                'status' => (string)$r['status'],
                'isPublicRoadmap' => (bool)$r['is_public_roadmap'],
                'publicTitle' => (string)$r['public_title'],
                'adminNote' => (string)$r['admin_note'],
                'voteCount' => (int)$r['vote_count'],
                'userEmail' => (string)$r['email'],
                'username' => (string)($r['username'] ?? ''),
                'displayName' => (string)($r['display_name'] ?? ''),
                'createdAt' => (string)$r['created_at'],
            ];
        }

        Http::respond(['items' => $items]);
    }

    public static function adminUpdate(int $feedbackId): void
    {
        AuthMiddleware::requireAdmin();
        $body = Http::jsonBody();
        $pdo = Db::pdo();

        $fields = [];
        $params = [];

        if (isset($body['status'])) {
            $st = strtoupper(trim((string)$body['status']));
            if (in_array($st, ['NEW', 'UNDER_REVIEW', 'PLANNED', 'IN_PROGRESS', 'SHIPPED'], true)) {
                $fields[] = 'status = ?';
                $params[] = $st;
            }
        }
        if (array_key_exists('isPublicRoadmap', $body)) {
            $fields[] = 'is_public_roadmap = ?';
            $params[] = !empty($body['isPublicRoadmap']) ? 1 : 0;
        }
        if (array_key_exists('publicTitle', $body)) {
            $fields[] = 'public_title = ?';
            $params[] = substr(trim((string)$body['publicTitle']), 0, 180);
        }
        if (array_key_exists('adminNote', $body)) {
            $fields[] = 'admin_note = ?';
            $params[] = substr(trim((string)$body['adminNote']), 0, 500);
        }

        if ($fields) {
            $params[] = $feedbackId;
            $pdo->prepare('UPDATE dm_feedback SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
        }

        Http::respond(['ok' => true, 'id' => $feedbackId]);
    }
}
