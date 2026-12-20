#!/usr/bin/env python3
"""
E2E suite for v1.4 moderation features (run against local or deployed API):
  8.  Feedback submit/roadmap/admin list/vote + telemetry ping (previously HTTP 500)
  9.  Creator-only challenge editing (PATCH /challenges/{id})
  10. Check-in time windows (CHECKIN_WINDOW_CLOSED)
  11. Admin per-challenge suspension (CHECKIN_SUSPENDED) + lift
  12. Admin grid, check/uncheck re-ranking, member reset

Usage:
  python tests/api_e2e_moderation_test.py --base-url http://127.0.0.1:8099/api \
      --admin-email admin@daymark.local --admin-password 'AdminPass123!'
"""

import argparse
import os
import secrets
import sys
import time
from datetime import datetime, timedelta, timezone

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from api_e2e_test import ApiClient  # noqa: E402


def utc_now_minute() -> int:
    now = datetime.now(timezone.utc)
    return now.hour * 60 + now.minute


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
        _, adm_login = anon.request(
            "POST", "/admin/login", {"email": args.admin_email, "password": args.admin_password}, expect_status=200
        )
        admin.token = adm_login["accessToken"]

        users = {}
        for key in ("a", "b", "c"):
            email = f"mod_{key}_{suffix}@example.com"
            _, reg = anon.request("POST", "/auth/register", {"email": email, "password": f"Pass_{suffix}_1!"}, expect_status=201)
            client = ApiClient(base, reg["accessToken"])
            created_user_ids.append(reg["user"]["id"])
            _, prof = client.request(
                "POST", "/profile/setup",
                {"displayName": f"Mod {key.upper()}", "username": f"mod_{key}_{suffix}", "notificationStyle": "MALE"},
                expect_status=200,
            )
            users[key] = {"client": client, "user": prof["user"]}
        uid = {k: users[k]["user"]["id"] for k in users}
        A, B, C = users["a"]["client"], users["b"]["client"], users["c"]["client"]

        for other in ("b", "c"):
            _, fr = A.request("POST", "/friends/request", {"friendCode": users[other]["user"]["friendCode"]}, expect_status=201)
            users[other]["client"].request("POST", f"/friends/requests/{fr['friendship']['id']}/accept", expect_status=200)

        # ---------- 8. Feedback & telemetry ----------
        msg = f"Please add dark sunrise mode {suffix}"
        _, fb = B.request("POST", "/feedback", {"category": "IDEA", "message": msg, "showUsernamePublicly": True,
                                                "metadata": {"appVersion": "1.4.0"}}, expect_status=201)
        fb_id = fb["id"]
        B.request("POST", "/feedback", {"category": "BUG", "message": "no"}, expect_status=422)
        _, fl = admin.request("GET", "/admin/feedback", expect_status=200)
        assert any(i["id"] == fb_id and i["message"] == msg for i in fl["items"]), "Feedback missing in admin list"
        admin.request("PATCH", f"/admin/feedback/{fb_id}", {"isPublicRoadmap": True, "status": "PLANNED"}, expect_status=200)
        _, rm = C.request("GET", "/roadmap", expect_status=200)
        item = next(i for i in rm["items"] if i["id"] == fb_id)
        assert item["voteCount"] == 1 and item["hasVoted"] is False
        _, vote = C.request("POST", f"/roadmap/{fb_id}/vote", expect_status=200)
        assert vote["hasVoted"] is True and vote["voteCount"] == 2
        A.request("GET", "/admin/feedback", expect_status=403)
        _, ping = B.request("POST", "/telemetry/ping", {"appVersion": "1.4.0", "habitCount": 2}, expect_status=200)
        admin.request("GET", "/admin/analytics", expect_status=200)
        print("[PASS] 8. Feedback submit/admin/roadmap/vote + telemetry ping & analytics")

        # ---------- 9. Creator-only editing ----------
        _, ch = A.request("POST", "/challenges", {
            "title": "Wake Up Early", "trackingType": "TICK", "durationType": "FIXED", "durationDays": 10,
            "timezone": "UTC", "inviteFriendIds": [uid["b"], uid["c"]],
        }, expect_status=201)
        cid = ch["challenge"]["id"]
        today = ch["challenge"]["serverTodayEpochDay"]
        assert ch["challenge"]["checkinOpenMinute"] is None and ch["challenge"]["checkinCloseMinute"] is None
        assert ch["challenge"]["isCheckinOpenNow"] is True
        B.request("POST", f"/challenges/{cid}/respond", {"action": "ACCEPT"}, expect_status=200)
        C.request("POST", f"/challenges/{cid}/respond", {"action": "ACCEPT"}, expect_status=200)

        _, ne = B.request("PATCH", f"/challenges/{cid}", {"title": "Hacked"}, expect_status=403)
        assert ne["error"]["code"] == "NOT_CREATOR"
        _, ed = A.request("PATCH", f"/challenges/{cid}", {
            "title": "Wake Up Before 7", "description": "No snoozing", "colorHex": 4283215696,
            "endEpochDay": today + 20, "trackingType": "COUNT",
        }, expect_status=200)
        assert ed["challenge"]["title"] == "Wake Up Before 7"
        assert ed["challenge"]["description"] == "No snoozing"
        assert ed["challenge"]["endEpochDay"] == today + 20
        assert ed["challenge"]["trackingType"] == "TICK", "trackingType must stay locked"
        _, bad_end = A.request("PATCH", f"/challenges/{cid}", {"endEpochDay": today - 1}, expect_status=400)
        assert bad_end["error"]["code"] == "INVALID_END_DATE"
        _, bad_win = A.request("PATCH", f"/challenges/{cid}", {"checkinOpenMinute": 600, "checkinCloseMinute": 500}, expect_status=400)
        assert bad_win["error"]["code"] == "INVALID_WINDOW"
        A.request("PATCH", f"/challenges/{cid}", {"title": ""}, expect_status=400)
        print("[PASS] 9. Creator-only edit, locked fields, end-date & window validation")

        # ---------- 10. Check-in window ----------
        now_m = utc_now_minute()
        if now_m + 120 <= 1439:
            closed_win = (now_m + 60, now_m + 120)
        else:
            closed_win = (0, now_m - 60)
        _, wd = A.request("PATCH", f"/challenges/{cid}", {"checkinOpenMinute": closed_win[0], "checkinCloseMinute": closed_win[1]}, expect_status=200)
        assert wd["challenge"]["isCheckinOpenNow"] is False
        assert wd["challenge"]["checkinOpenMinute"] == closed_win[0]
        _, wc = B.request("POST", f"/challenges/{cid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=400)
        assert wc["error"]["code"] == "CHECKIN_WINDOW_CLOSED", wc
        # Open-ended window ("from X") that includes now
        A.request("PATCH", f"/challenges/{cid}", {"checkinOpenMinute": max(0, now_m - 30), "checkinCloseMinute": None}, expect_status=200)
        _, ok = B.request("POST", f"/challenges/{cid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=200)
        assert ok["challenge"]["isCheckinOpenNow"] is True
        assert ok["myProgress"]["todayCompleted"] is True
        # Closing window blocks unchecking too
        A.request("PATCH", f"/challenges/{cid}", {"checkinOpenMinute": closed_win[0], "checkinCloseMinute": closed_win[1]}, expect_status=200)
        _, wu = B.request("DELETE", f"/challenges/{cid}/progress/today", expect_status=400)
        assert wu["error"]["code"] == "CHECKIN_WINDOW_CLOSED", wu
        # Back to all day
        _, ad = A.request("PATCH", f"/challenges/{cid}", {"checkinOpenMinute": None, "checkinCloseMinute": None}, expect_status=200)
        assert ad["challenge"]["checkinOpenMinute"] is None and ad["challenge"]["checkinWindowLabel"] == "All day"
        print("[PASS] 10. Check-in window rejects check-in & uncheck outside hours, open-ended window & reset to all day")

        # ---------- 11. Per-challenge suspension ----------
        A.request("POST", f"/challenges/{cid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=200)
        # Board now: B rank1 (10), A rank2 (7)
        until = (datetime.now(timezone.utc) + timedelta(days=2)).strftime("%Y-%m-%dT%H:%M:%SZ")
        B.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend", {"until": until}, expect_status=403)
        admin.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend",
                      {"until": "2020-01-01T00:00:00Z", "reason": "x"}, expect_status=400)
        admin.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend",
                      {"until": 12345, "reason": "x"}, expect_status=400)
        naive_until = (datetime.now(timezone.utc) + timedelta(days=2)).strftime("%Y-%m-%d %H:%M:%S")
        _, naive_resp = admin.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend",
                      {"until": naive_until, "reason": "Naive UTC check"}, expect_status=200)
        assert naive_resp["suspendedUntil"] == naive_until.replace(" ", "T") + "Z", naive_resp
        admin.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend",
                      {"until": until, "reason": "Checking in without doing it"}, expect_status=200)
        _, sc = C.request("POST", f"/challenges/{cid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=403)
        assert sc["error"]["code"] == "CHECKIN_SUSPENDED", sc
        _, su = C.request("DELETE", f"/challenges/{cid}/progress/today", expect_status=403)
        assert su["error"]["code"] == "CHECKIN_SUSPENDED", su
        _, sdet = C.request("GET", f"/challenges/{cid}", expect_status=200)
        assert sdet["myProgress"]["suspendedUntil"] is not None
        assert sdet["myProgress"]["suspensionReason"] == "Checking in without doing it"
        # Other challenges are unaffected (per-challenge scope)
        _, other = A.request("POST", "/challenges", {"title": "Other", "timezone": "UTC", "inviteFriendIds": [uid["c"]]}, expect_status=201)
        ocid = other["challenge"]["id"]
        C.request("POST", f"/challenges/{ocid}/respond", {"action": "ACCEPT"}, expect_status=200)
        C.request("POST", f"/challenges/{ocid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=200)
        # Lift
        admin.request("POST", f"/admin/challenges/{cid}/members/{uid['c']}/suspend", {"until": None}, expect_status=200)
        _, lifted = C.request("POST", f"/challenges/{cid}/progress", {"epochDay": today, "isCompleted": True}, expect_status=200)
        assert lifted["myProgress"]["suspendedUntil"] is None
        # Board now: B 1 (10), A 2 (7), C 3 (5)
        print("[PASS] 11. Per-challenge suspension blocks only that challenge, validates date, lifts cleanly")

        # ---------- 12. Admin grid, toggles, reset ----------
        A.request("GET", f"/admin/challenges/{cid}/grid", expect_status=403)
        _, grid = admin.request("GET", f"/admin/challenges/{cid}/grid?days=14", expect_status=200)
        assert grid["days"][-1] == today and grid["days"][0] >= today - 13
        assert grid["days"][0] == today, "Grid must not include days before the challenge started"
        rows = {m["userId"]: m for m in grid["members"]}
        assert set(rows) == {uid["a"], uid["b"], uid["c"]}
        assert rows[uid["b"]]["cells"][str(today)] is True

        # Admin unchecks B today -> A promoted to 1st (10), C to 2nd (7)
        _, g2 = admin.request("POST", f"/admin/challenges/{cid}/checkins",
                              {"userId": uid["b"], "epochDay": today, "completed": False}, expect_status=200)
        _, det = A.request("GET", f"/challenges/{cid}", expect_status=200)
        pts = {m["userId"]: (m["todayRank"], m["totalPoints"]) for m in det["leaderboard"]}
        assert pts[uid["a"]] == (1, 10) and pts[uid["c"]] == (2, 7) and pts[uid["b"]] == (None, 0), pts
        # Admin re-checks B -> ranks last (3rd, 5 pts)
        admin.request("POST", f"/admin/challenges/{cid}/checkins",
                      {"userId": uid["b"], "epochDay": today, "completed": True}, expect_status=200)
        _, det = A.request("GET", f"/challenges/{cid}", expect_status=200)
        pts = {m["userId"]: (m["todayRank"], m["totalPoints"]) for m in det["leaderboard"]}
        assert pts[uid["b"]] == (3, 5), pts
        # Invalid days / non-member
        admin.request("POST", f"/admin/challenges/{cid}/checkins",
                      {"userId": uid["b"], "epochDay": today + 1, "completed": True}, expect_status=400)
        admin.request("POST", f"/admin/challenges/{cid}/checkins",
                      {"userId": uid["b"], "epochDay": today - 1, "completed": True}, expect_status=400)
        admin.request("POST", f"/admin/challenges/{ocid}/checkins",
                      {"userId": uid["b"], "epochDay": today, "completed": True}, expect_status=404)
        # Reset A -> A has 0, C promoted to 1st, B to 2nd
        admin.request("POST", f"/admin/challenges/{cid}/members/{uid['a']}/reset", expect_status=200)
        _, det = B.request("GET", f"/challenges/{cid}", expect_status=200)
        pts = {m["userId"]: (m["todayRank"], m["totalPoints"]) for m in det["leaderboard"]}
        assert pts[uid["a"]] == (None, 0) and pts[uid["c"]] == (1, 10) and pts[uid["b"]] == (2, 7), pts
        _, grid = admin.request("GET", f"/admin/challenges/{cid}/grid", expect_status=200)
        rows = {m["userId"]: m for m in grid["members"]}
        assert not any(rows[uid["a"]]["cells"].values())
        print("[PASS] 12. Admin grid, check/uncheck re-ranking, member reset & validation")

        print("\nALL MODERATION E2E SUITES PASSED!")
    finally:
        if admin.token and created_user_ids:
            for u in created_user_ids:
                try:
                    admin.request("DELETE", f"/admin/users/{u}")
                except Exception:
                    pass
            print(f"[CLEANUP] Removed {len(created_user_ids)} temporary test users.")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"\n[FAIL] {exc}", file=sys.stderr)
        sys.exit(1)
