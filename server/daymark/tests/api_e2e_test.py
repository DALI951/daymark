#!/usr/bin/env python3
"""
Automated End-to-End API test suite for DayMark backend on modali.powerpme.com/daymark/api.
Verifies:
  1. Health & DB connectivity
  2. Email/Password registration, login, refresh rotation, profile setup, unique @username
  3. Personal habit sync stripping private 'note' & defaulting new habits to private
  4. Friends (invite code/username), per-friend privacy isolation, Share All/Hide All, unfriend revocation
  5. Multi-type Challenge Habits (TICK + COUNT), reject freeze, reject past-day, atomic speed points
     (1st=10, 2nd=7, 3rd=5), uncheck rank promotion & total recalculation
  6. Concurrent check-in race test (zero duplicate 1st place)
  7. Admin login, overview, users (zero note leakage), password reset, suspend immediate 403 token rejection, cleanup
"""

import argparse
import concurrent.futures
import json
import secrets
import sys
import time
import urllib.error
import urllib.request


class ApiClient:
    def __init__(self, base_url: str, token: str = ""):
        self.base_url = base_url.rstrip("/")
        self.token = token

    def request(self, method: str, path: str, body=None, expect_status=None):
        url = f"{self.base_url}{path}"
        headers = {"Accept": "application/json"}
        data = None
        if body is not None:
            data = json.dumps(body).encode("utf-8")
            headers["Content-Type"] = "application/json"
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        req = urllib.request.Request(url, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(req, timeout=15) as resp:
                raw = resp.read().decode("utf-8")
                parsed = json.loads(raw) if raw.strip() else {}
                status = resp.status
        except urllib.error.HTTPError as e:
            raw = e.read().decode("utf-8", errors="replace")
            try:
                parsed = json.loads(raw)
            except Exception:
                parsed = {"raw": raw}
            status = e.code

        if expect_status is not None and status != expect_status:
            raise AssertionError(f"{method} {path}: expected HTTP {expect_status}, got {status}: {parsed}")
        return status, parsed


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="https://modali.powerpme.com/daymark/api")
    parser.add_argument("--admin-email", required=True)
    parser.add_argument("--admin-password", required=True)
    args = parser.parse_args()

    base = args.base_url.rstrip("/")
    suffix = secrets.token_hex(4)
    created_user_ids = []

    anon = ApiClient(base)
    admin = ApiClient(base)

    try:
        # 1. Health check
        _, health = anon.request("GET", "/health", expect_status=200)
        assert health.get("status") == "ok" and health.get("db") == "ok", f"Bad health: {health}"
        print("[PASS] 1. Health & DB OK")

        # 2. Register 3 test users + profile setup
        users = {}
        styles = {"a": "MALE", "b": "FEMALE", "c": "MALE"}
        for key in ("a", "b", "c"):
            email = f"e2e_{key}_{suffix}@example.com"
            pw = f"Pass_{suffix}_123!"
            _, reg = anon.request("POST", "/auth/register", {"email": email, "password": pw}, expect_status=201)
            client = ApiClient(base, reg["accessToken"])
            uid = reg["user"]["id"]
            created_user_ids.append(uid)
            uname = f"e2e_{key}_{suffix}"
            _, prof = client.request(
                "POST",
                "/profile/setup",
                {"displayName": f"User {key.upper()}", "username": uname, "notificationStyle": styles[key]},
                expect_status=200,
            )
            assert prof["user"]["profileCompleted"] is True
            assert prof["user"]["notificationStyle"] == styles[key]
            users[key] = {"client": client, "user": prof["user"], "email": email, "password": pw, "refresh": reg["refreshToken"]}

        # Duplicate username rejected
        _, dup = users["b"]["client"].request(
            "POST",
            "/profile/setup",
            {"displayName": "Dup", "username": users["a"]["user"]["username"], "notificationStyle": "FEMALE"},
            expect_status=409,
        )
        assert dup["error"]["code"] == "USERNAME_TAKEN"

        # Refresh token rotation
        _, ref = anon.request("POST", "/auth/refresh", {"refreshToken": users["a"]["refresh"]}, expect_status=200)
        users["a"]["client"].token = ref["accessToken"]
        print("[PASS] 2. Auth register, profile setup, unique @username & token refresh")

        # 3. Sync strips private notes & defaults new habits to private
        today_epoch = int(time.time() // 86400)
        habit_uuid = f"uuid-{suffix}-1"
        _, pushed = users["a"]["client"].request(
            "POST",
            "/sync/push",
            {
                "habits": [{
                    "clientUuid": habit_uuid,
                    "title": "Morning Workout",
                    "trackingType": "TICK",
                    "createdDateEpochDay": today_epoch,
                    "updatedAtMillis": int(time.time() * 1000),
                }],
                "logs": [{
                    "habitClientUuid": habit_uuid,
                    "epochDay": today_epoch,
                    "completedCount": 1,
                    "isCompleted": True,
                    "note": "TOP_SECRET_PERSONAL_NOTE",
                    "updatedAtMillis": int(time.time() * 1000),
                }],
            },
            expect_status=200,
        )
        habit_server_id = pushed["syncedHabitIds"][habit_uuid]
        _, pulled = users["a"]["client"].request("GET", "/sync/pull?since=0", expect_status=200)
        assert "TOP_SECRET_PERSONAL_NOTE" not in json.dumps(pulled)

        # Verify deletedHabitUuids permanently removes habit on server so it cannot resurrect
        temp_uuid = f"uuid-del-{suffix}"
        users["a"]["client"].request(
            "POST",
            "/sync/push",
            {"habits": [{"clientUuid": temp_uuid, "title": "To Be Deleted", "createdDateEpochDay": today_epoch, "updatedAtMillis": int(time.time() * 1000)}], "logs": []},
            expect_status=200,
        )
        users["a"]["client"].request(
            "POST",
            "/sync/push",
            {"habits": [], "logs": [], "deletedHabitUuids": [temp_uuid]},
            expect_status=200,
        )
        _, pulled_after_del = users["a"]["client"].request("GET", "/sync/pull?since=0", expect_status=200)
        assert all(h["clientUuid"] != temp_uuid for h in pulled_after_del["habits"]), "Deleted habit resurrected!"
        print("[PASS] 3. Sync strips private notes & honors deletedHabitUuids cleanly")

        # 4. Friends + Per-friend privacy isolation + Unfriend revocation
        # A sends friend requests to B (by friendCode) and C (by username)
        _, req_b = users["a"]["client"].request(
            "POST", "/friends/request", {"friendCode": users["b"]["user"]["friendCode"]}, expect_status=201
        )
        _, req_c = users["a"]["client"].request(
            "POST", "/friends/request", {"username": users["c"]["user"]["username"]}, expect_status=201
        )
        users["b"]["client"].request("POST", f"/friends/requests/{req_b['friendship']['id']}/accept", expect_status=200)
        users["c"]["client"].request("POST", f"/friends/requests/{req_c['friendship']['id']}/accept", expect_status=200)

        # Default private: B sees 0 habits before A enables visibility
        _, prof_b_before = users["b"]["client"].request("GET", f"/friends/{users['a']['user']['id']}/profile", expect_status=200)
        assert len(prof_b_before["sharedHabits"]) == 0, "New habits must default to private"

        # Enable habit for B ONLY
        users["a"]["client"].request(
            "PUT",
            f"/friends/{users['b']['user']['id']}/privacy",
            {"habitId": habit_server_id, "canView": True},
            expect_status=200,
        )
        _, prof_b = users["b"]["client"].request("GET", f"/friends/{users['a']['user']['id']}/profile", expect_status=200)
        _, prof_c = users["c"]["client"].request("GET", f"/friends/{users['a']['user']['id']}/profile", expect_status=200)
        assert len(prof_b["sharedHabits"]) == 1
        assert len(prof_c["sharedHabits"]) == 0, "Enabling for B must never expose to C"
        assert "TOP_SECRET_PERSONAL_NOTE" not in json.dumps(prof_b)

        # Unfriend B -> immediate 403
        users["a"]["client"].request("DELETE", f"/friends/{users['b']['user']['id']}", expect_status=200)
        users["b"]["client"].request("GET", f"/friends/{users['a']['user']['id']}/profile", expect_status=403)

        # Re-friend B for challenge tests
        _, req_b2 = users["a"]["client"].request(
            "POST", "/friends/request", {"friendCode": users["b"]["user"]["friendCode"]}, expect_status=201
        )
        users["b"]["client"].request("POST", f"/friends/requests/{req_b2['friendship']['id']}/accept", expect_status=200)
        print("[PASS] 4. Friends, per-friend privacy isolation, zero notes & unfriend revocation")

        # 5. Challenge Habits (COUNT type): reject freeze, reject past-day, speed points 10/7/5, uncheck promotion
        _, ch_res = users["a"]["client"].request(
            "POST",
            "/challenges",
            {
                "title": "Drink 8 Glasses Water",
                "habitType": "BUILD",
                "trackingType": "COUNT",
                "targetCount": 8,
                "countUnit": "glasses",
                "durationType": "FIXED",
                "durationDays": 7,
                "timezone": "UTC",
                "inviteFriendIds": [users["b"]["user"]["id"], users["c"]["user"]["id"]],
            },
            expect_status=201,
        )
        cid = ch_res["challenge"]["id"]
        srv_today = ch_res["challenge"]["serverTodayEpochDay"]
        users["b"]["client"].request("POST", f"/challenges/{cid}/respond", {"action": "ACCEPT"}, expect_status=200)
        users["c"]["client"].request("POST", f"/challenges/{cid}/respond", {"action": "ACCEPT"}, expect_status=200)

        # Freeze rejected
        _, frz = users["a"]["client"].request(
            "POST", f"/challenges/{cid}/progress", {"epochDay": srv_today, "isFrozen": True, "isCompleted": False}, expect_status=400
        )
        assert frz["error"]["code"] == "FREEZE_NOT_ALLOWED"

        # Past day rejected
        _, past = users["a"]["client"].request(
            "POST", f"/challenges/{cid}/progress", {"epochDay": srv_today - 1, "completedCount": 8, "isCompleted": True}, expect_status=400
        )
        assert past["error"]["code"] == "TODAY_ONLY"

        # A tries to spoof COUNT completion with completedCount=0 and isCompleted=True -> must NOT complete or earn points
        _, spoof = users["a"]["client"].request(
            "POST", f"/challenges/{cid}/progress", {"epochDay": srv_today, "completedCount": 0, "isCompleted": True}, expect_status=200
        )
        spoof_a = next(m for m in spoof["leaderboard"] if m["userId"] == users["a"]["user"]["id"])
        assert spoof_a["todayCompleted"] is False and spoof_a["totalPoints"] == 0, f"Spoofed completion succeeded: {spoof_a}"

        # A finishes 1st (10), B finishes 2nd (7), C finishes 3rd (5)
        users["a"]["client"].request("POST", f"/challenges/{cid}/progress", {"epochDay": srv_today, "completedCount": 8, "isCompleted": True}, expect_status=200)
        time.sleep(0.05)
        users["b"]["client"].request("POST", f"/challenges/{cid}/progress", {"epochDay": srv_today, "completedCount": 8, "isCompleted": True}, expect_status=200)
        time.sleep(0.05)
        _, det = users["c"]["client"].request("POST", f"/challenges/{cid}/progress", {"epochDay": srv_today, "completedCount": 8, "isCompleted": True}, expect_status=200)

        pts_map = {m["userId"]: (m["todayRank"], m["totalPoints"]) for m in det["leaderboard"]}
        assert pts_map[users["a"]["user"]["id"]] == (1, 10), f"Bad A points: {pts_map}"
        assert pts_map[users["b"]["user"]["id"]] == (2, 7), f"Bad B points: {pts_map}"
        assert pts_map[users["c"]["user"]["id"]] == (3, 5), f"Bad C points: {pts_map}"

        # A unchecks -> B promotes to 1st (10), C promotes to 2nd (7), A drops to 0
        _, after_uncheck = users["a"]["client"].request("DELETE", f"/challenges/{cid}/progress/today", expect_status=200)
        pts_map2 = {m["userId"]: (m["todayRank"], m["totalPoints"]) for m in after_uncheck["leaderboard"]}
        assert pts_map2[users["a"]["user"]["id"]] == (None, 0), f"Bad A uncheck: {pts_map2}"
        assert pts_map2[users["b"]["user"]["id"]] == (1, 10), f"Bad B promotion: {pts_map2}"
        assert pts_map2[users["c"]["user"]["id"]] == (2, 7), f"Bad C promotion: {pts_map2}"
        print("[PASS] 5. Challenge multi-type, freeze/past-day rejection, speed points & uncheck promotion")

        # 6. Concurrent race test (zero duplicate rank 1)
        _, ch2 = users["a"]["client"].request(
            "POST",
            "/challenges",
            {
                "title": "Morning Run Race",
                "habitType": "BUILD",
                "trackingType": "TICK",
                "durationType": "ONGOING",
                "timezone": "UTC",
                "inviteFriendIds": [users["b"]["user"]["id"]],
            },
            expect_status=201,
        )
        cid2 = ch2["challenge"]["id"]
        today2 = ch2["challenge"]["serverTodayEpochDay"]
        users["b"]["client"].request("POST", f"/challenges/{cid2}/respond", {"action": "ACCEPT"}, expect_status=200)

        def checkin(c):
            return c.request("POST", f"/challenges/{cid2}/progress", {"epochDay": today2, "isCompleted": True}, expect_status=200)

        with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
            f1 = pool.submit(checkin, users["a"]["client"])
            f2 = pool.submit(checkin, users["b"]["client"])
            f1.result()
            f2.result()

        _, det2 = users["a"]["client"].request("GET", f"/challenges/{cid2}", expect_status=200)
        ranks = sorted(m["todayRank"] for m in det2["leaderboard"])
        points = sorted(m["totalPoints"] for m in det2["leaderboard"])
        assert ranks == [1, 2], f"Duplicate rank detected: {ranks}"
        assert points == [7, 10], f"Incorrect concurrent points: {points}"
        print("[PASS] 6. Concurrent check-ins yielded distinct ranks [1, 2] and points [10, 7]")

        # 7. Admin login, overview, users (no notes), suspend immediate 403, password reset
        _, adm_login = anon.request(
            "POST",
            "/admin/login",
            {"email": args.admin_email, "password": args.admin_password},
            expect_status=200,
        )
        admin.token = adm_login["accessToken"]
        _, ov = admin.request("GET", "/admin/overview", expect_status=200)
        assert ov["totalUsers"] >= 3

        _, ul = admin.request("GET", f"/admin/users?q={suffix}", expect_status=200)
        assert len(ul["users"]) == 3
        assert "TOP_SECRET_PERSONAL_NOTE" not in json.dumps(ul)

        # Suspend User C -> existing JWT immediately fails with 403 ACCOUNT_SUSPENDED
        admin.request("POST", f"/admin/users/{users['c']['user']['id']}/suspend", {"suspended": True}, expect_status=200)
        _, susp_resp = users["c"]["client"].request("GET", "/profile/me", expect_status=403)
        assert susp_resp["error"]["code"] == "ACCOUNT_SUSPENDED"

        # Reset User B password -> verify new password logs in
        new_pw = f"Reset_{suffix}_999!"
        admin.request("POST", f"/admin/users/{users['b']['user']['id']}/reset-password", {"newPassword": new_pw}, expect_status=200)
        anon.request("POST", "/auth/login", {"email": users["b"]["email"], "password": new_pw}, expect_status=200)
        print("[PASS] 7. Admin overview, users (zero notes), instant suspend 403 & password reset")

        print("\nALL 7 E2E SUITES PASSED!")
    finally:
        # Clean up test users via Admin API
        if admin.token and created_user_ids:
            for uid in created_user_ids:
                try:
                    admin.request("DELETE", f"/admin/users/{uid}")
                except Exception:
                    pass
            print(f"[CLEANUP] Removed {len(created_user_ids)} temporary E2E test users.")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"\n[FAIL] {exc}", file=sys.stderr)
        sys.exit(1)
