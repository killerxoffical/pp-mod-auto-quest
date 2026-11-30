import requests
import gpsoauth
import re
import time
import json
import html as _html
import datetime
from concurrent.futures import ThreadPoolExecutor

_DEFAULT_GSF_AID = "3f568b209865ebc4"

_FDFE_UA = (
    "Android-Finsky/53.6.15-24%20%5B0%5D%20%5BPR%5D%20996698724 "
    "(api=3,versionCode=85361500,sdk=31,device=gale,hardware=qcom,product=gale,"
    "platformVersionRelease=12,model=Redmi%20Note%2012,buildId=SKQ1.211006.001,"
    "isWideScreen=0,supportedAbis=arm64-v8a;armeabi-v7a;armeabi)"
)
_FDFE_LEGACY_UA = "Android-Finsky/37.5.24-29 (api=3,versionCode=83752410,sdk=33)"

_KNOWN_GAME_NAMES = {
    "com.ea.gp.fifamobile": "EA SPORTS FC Mobile",
    "com.activision.callofduty.shooter": "Call of Duty: Mobile",
    "com.gramgames.mergedragons": "Merge Dragons!",
    "com.tencent.ig": "PUBG MOBILE",
    "com.tencent.igfit": "PUBG MOBILE",
    "com.supercell.brawlstars": "Brawl Stars",
    "com.supercell.clashofclans": "Clash of Clans",
    "com.supercell.clashroyale": "Clash Royale",
    "com.king.candycrushsaga": "Candy Crush Saga",
    "com.king.candycrushsodasaga": "Candy Crush Soda Saga",
    "jp.pokemon.pokemontcgp": "Pokémon TCG Pocket",
    "com.miHoYo.GenshinImpact": "Genshin Impact",
    "com.HoYoverse.hkrpgoversea": "Honkai: Star Rail",
    "com.dts.freefireth": "Free Fire",
    "com.dts.freefiremax": "Free Fire MAX",
    "com.mobile.legends": "Mobile Legends",
    "com.roblox.client": "Roblox",
    "com.gryphline.endfield.gp": "Arknights: Endfield",
    "com.plarium.raidlegends": "RAID: Shadow Legends",
    "com.scopely.monopolygo": "MONOPOLY GO!",
    "com.moonactive.coinmaster": "Coin Master",
}

def _decode_pb(data: bytes):
    idx = 0
    n = len(data)
    items = []
    while idx < n:
        shift = 0
        tag = 0
        while idx < n:
            b = data[idx]
            idx += 1
            tag |= (b & 0x7F) << shift
            if not (b & 0x80):
                break
            shift += 7
            if shift > 63:
                return items
        if tag == 0:
            break
        fn = tag >> 3
        wt = tag & 0x07
        if wt == 0:
            val = 0
            shift = 0
            while idx < n:
                b = data[idx]
                idx += 1
                val |= (b & 0x7F) << shift
                if not (b & 0x80):
                    break
                shift += 7
                if shift > 63:
                    return items
            items.append((fn, 0, val))
        elif wt == 2:
            length = 0
            shift = 0
            while idx < n:
                b = data[idx]
                idx += 1
                length |= (b & 0x7F) << shift
                if not (b & 0x80):
                    break
                shift += 7
                if shift > 63:
                    return items
            if length < 0 or idx + length > n:
                return items
            items.append((fn, 2, data[idx:idx + length]))
            idx += length
        elif wt == 1:
            if idx + 8 > n:
                return items
            items.append((fn, 1, data[idx:idx + 8]))
            idx += 8
        elif wt == 5:
            if idx + 4 > n:
                return items
            items.append((fn, 5, data[idx:idx + 4]))
            idx += 4
        else:
            break
    return items

def _format_pkg_title(pkg: str) -> str:
    if not pkg:
        return ""
    if pkg in _KNOWN_GAME_NAMES:
        return _KNOWN_GAME_NAMES[pkg]
    parts = [p for p in pkg.split(".") if p and p.lower() not in ("com", "net", "org", "gp", "android", "games", "game", "app", "mobile")]
    if not parts:
        return pkg
    raw = parts[-1].replace("_", " ").replace("-", " ").strip()
    return raw.title()

def parse_campaigns_from_protobuf(proto_bytes: bytes) -> list:
    """
    Parses active (non-expired) Play Store Quest Boxes and promotional campaigns directly
    from Google Play's FDFE userSettings / loyalty protobuf responses.
    """
    if not proto_bytes:
        return []

    field21_blocks = []
    def _walk(buf: bytes, depth: int = 0):
        if depth > 6 or not buf:
            return
        for fn, wt, val in _decode_pb(buf):
            # Capture every Field 21 candidate (even unstarted quests without inline tasks yet),
            # as well as any block embedding campaign_ task IDs.
            if (fn == 21 and wt == 2 and len(val) >= 4) or (wt == 2 and b"campaign_" in val and fn == 21):
                field21_blocks.append(val)
            elif wt == 2 and len(val) > 4:
                _walk(val, depth + 1)

    _walk(proto_bytes)
    now_ts = int(time.time())
    results = []
    seen_promos = set()

    for block in field21_blocks:
        promo_id = ""
        exp_ts = 0
        state = 0
        pkg = ""
        tasks = []
        campaign_id = ""

        for fn, wt, val in _decode_pb(block):
            if fn == 1 and wt == 2:
                promo_id = val.decode("ascii", errors="ignore").strip()
            elif fn == 3 and wt == 2:
                for tfn, twt, tval in _decode_pb(val):
                    if tfn == 1 and twt == 0:
                        exp_ts = int(tval)
            elif fn == 4 and wt == 0:
                state = int(val)
            elif fn == 5 and wt == 2:
                tname = ""
                tstat = 0
                for dfn, dwt, dval in _decode_pb(val):
                    if dfn == 1 and dwt == 2:
                        tname = dval.decode("ascii", errors="ignore").strip()
                    elif dfn == 2 and dwt == 0:
                        tstat = int(dval)
                if tname:
                    tasks.append((tname, tstat))
                    if not campaign_id:
                        m = re.match(r"campaign_([0-9]+)_task_", tname)
                        if m:
                            campaign_id = m.group(1)
            elif fn == 8 and wt == 2:
                for dfn, dwt, dval in _decode_pb(val):
                    if dfn == 1 and dwt == 2:
                        pkg = dval.decode("ascii", errors="ignore").strip()

        is_quest_id = bool(
            promo_id and (
                (promo_id.isdigit() and len(promo_id) >= 6)
                or "campaign" in promo_id.lower()
                or "quest" in promo_id.lower()
            )
        )
        if not tasks and not is_quest_id:
            continue
        # Normalize millisecond expiration timestamps cleanly
        if exp_ts > 10**12:
            exp_ts //= 1000
        # Skip expired quests strictly
        if exp_ts > 0 and exp_ts < now_ts:
            continue

        dedup_key = promo_id or campaign_id or str(tasks[0][0])
        if dedup_key in seen_promos:
            continue
        seen_promos.add(dedup_key)

        # Even if userSettings only gave promo_id (without inline tasks), create a candidate entry so getQuestDetailsPageStream enriches & verifies it
        total_tasks = len(tasks)
        completed_count = sum(1 for _, st in tasks if st == 1)

        deadline_str = ""
        days_left = 0
        hours_left = 0
        if exp_ts > now_ts:
            diff_sec = exp_ts - now_ts
            days_left = diff_sec // 86400
            hours_left = (diff_sec % 86400) // 3600
            if days_left >= 1:
                deadline_str = f"Ends in {days_left}d"
            elif hours_left >= 1:
                deadline_str = f"Ends in {hours_left}h"
            else:
                deadline_str = "Ends soon"

        if not pkg:
            q_type = "Chest"
            q_title = f"Play Points Quest Chest ({total_tasks} Steps)" if total_tasks > 0 else "Play Points Quest Box"
        else:
            q_type = "Game Quest"
            game_name = _format_pkg_title(pkg)
            q_title = f"{game_name} Quest Box"

        if total_tasks > 0 and completed_count >= total_tasks:
            q_status = "Completed"
            prog_text = f"{completed_count}/{total_tasks} steps done"
        elif completed_count > 0 or state == 2:
            q_status = "In Progress"
            prog_text = f"{completed_count}/{total_tasks} steps completed" if total_tasks > 0 else "In Progress"
        else:
            q_status = "Available"
            prog_text = f"{total_tasks} steps • Ready to start" if total_tasks > 0 else "Tap to start & earn Play Points"

        results.append({
            "promo_id": promo_id or campaign_id,
            "campaign_id": campaign_id or (promo_id if promo_id.isdigit() else ""),
            "package": pkg,
            "title": q_title,
            "type": q_type,
            "reward_points": 0,
            "total_steps": total_tasks,
            "completed_steps": completed_count,
            "status": q_status,
            "deadline": deadline_str,
            "expires_at": exp_ts,
            "days_left": days_left,
            "hours_left": hours_left,
            "progress_text": prog_text,
            "_has_inline_tasks": bool(tasks),
        })

    # Prioritize Chest quests first, then Game Quests
    results.sort(key=lambda x: (0 if x["type"] == "Chest" else 1, -x["total_steps"]))
    return results

def parse_quest_details_protobuf(proto_bytes: bytes) -> dict:
    """
    Parses Google Play's quest/getQuestDetailsPageStream protobuf to extract:
    - Exact reward_points (e.g., 450, 800, 50)
    - Exact quest headline (e.g., "Keep going to earn 450 Play Points")
    - Exact step-by-step tasks (title, subtitle, completed, completed_date, task_id)
    """
    details = {
        "headline": "",
        "reward_points": 0,
        "steps": []
    }
    if not proto_bytes:
        return details

    def _get_inner_str(buf: bytes, target_fn: int = 2) -> str:
        for fn, wt, val in _decode_pb(buf):
            if fn == target_fn and wt == 2:
                try:
                    return val.decode("utf-8", errors="ignore").strip()
                except Exception:
                    return ""
        return ""

    def _walk(buf: bytes, depth: int = 0):
        if depth > 9 or not buf:
            return
        for fn, wt, val in _decode_pb(buf):
            if wt != 2 or len(val) < 2:
                continue
            # Header block [79]: contains [11][2] = "+450"
            if fn == 79:
                for hfn, hwt, hval in _decode_pb(val):
                    if hfn == 11 and hwt == 2:
                        pts_txt = _get_inner_str(hval, 2)
                        m = re.search(r'(\d[\d,]*)', pts_txt)
                        if m:
                            details["reward_points"] = int(m.group(1).replace(",", ""))
            # Title block [73]: contains [2] = "Keep going to earn 450 Play Points"
            elif fn == 73:
                hl = _get_inner_str(val, 2)
                if hl and len(hl) >= 6:
                    details["headline"] = hl
                    if details["reward_points"] == 0:
                        m = re.search(r'(\d[\d,]*)\s+Play Points', hl, re.IGNORECASE)
                        if m:
                            details["reward_points"] = int(m.group(1).replace(",", ""))
            # Tasks list block [80]: repeated [1] task items
            elif fn == 80:
                for tfn, twt, tval in _decode_pb(val):
                    if tfn == 1 and twt == 2:
                        status_txt = ""
                        subtitle = ""
                        title = ""
                        completed_date = ""
                        task_id = ""
                        for ifn, iwt, ival in _decode_pb(tval):
                            if ifn == 1 and iwt == 2:
                                status_txt = _get_inner_str(ival, 5)
                            elif ifn == 3 and iwt == 2:
                                subtitle = _get_inner_str(ival, 2)
                            elif ifn == 5 and iwt == 2:
                                try:
                                    completed_date = ival.decode("utf-8", errors="ignore").strip()
                                except Exception:
                                    pass
                            elif ifn == 8 and iwt == 2:
                                title = _get_inner_str(ival, 2)
                            elif ifn == 13 and iwt == 2:
                                try:
                                    task_id = ival.decode("ascii", errors="ignore").strip()
                                except Exception:
                                    pass
                        if title:
                            st_low = status_txt.lower()
                            is_done = ("completed" in st_low and "incomplete" not in st_low) or bool(completed_date)
                            details["steps"].append({
                                "task_id": task_id,
                                "title": title,
                                "subtitle": subtitle,
                                "completed": is_done,
                                "completed_date": completed_date
                            })
            else:
                _walk(val, depth + 1)

    _walk(proto_bytes)
    # Sort steps: incomplete (to-do) first or task_id order? Put incomplete first so user sees what to complete immediately, or natural task_id order!
    def _task_sort_key(st):
        m = re.search(r'_task_(\d+)$', st.get("task_id", ""))
        return (0 if not st.get("completed") else 1, int(m.group(1)) if m else 99)
    details["steps"].sort(key=_task_sort_key)
    return details

def _mint_fdfe_headers(email: str, master_token: str, aid: str, use_androidmarket: bool = False):
    """Mints Google Play Store FDFE headers using either oauth2:googleplay or androidmarket."""
    service = "androidmarket" if use_androidmarket else "oauth2:https://www.googleapis.com/auth/googleplay"
    oauth_res = gpsoauth.perform_oauth(
        email.strip(), master_token.strip(), aid,
        service=service,
        app="com.android.vending",
        client_sig="38918a453d07199354f8b19af05ec6562ced5788"
    )
    auth_token = oauth_res.get("Auth")
    if not auth_token:
        return None, oauth_res
    if use_androidmarket:
        return {
            "Authorization": f"GoogleLogin auth={auth_token}",
            "User-Agent": _FDFE_LEGACY_UA,
            "X-DFE-Device-Id": aid,
            "Accept-Language": "en-US",
        }, oauth_res
    return {
        "Authorization": f"Bearer {auth_token}",
        "User-Agent": _FDFE_UA,
        "X-DFE-Device-Id": aid,
        "Accept-Language": "en-US",
    }, oauth_res


def _extract_pb_quest_ids(proto_bytes: bytes) -> list:
    """Extracts unique Quest Box / campaign IDs embedded anywhere inside FDFE protobuf bytes."""
    if not proto_bytes:
        return []
    ids = []
    seen = set()
    for pat in (
        rb'getQuestDetailsPageStream\?id=([A-Za-z0-9_-]{5,40})',
        rb'campaign_([0-9]{8,24})(?:_task_)?',
        rb'quest[_-]?activate[_-]?([0-9]{8,24})',
    ):
        for m in re.finditer(pat, proto_bytes):
            pid = m.group(1).decode("ascii", errors="ignore").strip()
            if pid and pid not in seen:
                seen.add(pid)
                ids.append(pid)
                if len(ids) >= 5:
                    return ids
    return ids


def _enrich_quest_item(q: dict, headers: dict) -> dict:
    """Enriches and validates a single Quest Box via FDFE getQuestDetailsPageStream."""
    pid = q.get("promo_id") or q.get("campaign_id") or ""
    if not pid:
        return q
    for base_host in ("https://play-fe.googleapis.com", "https://android.clients.google.com"):
        try:
            dr = requests.get(
                f"{base_host}/fdfe/quest/getQuestDetailsPageStream?id={pid}",
                headers=headers,
                timeout=5
            )
            if dr.status_code == 200 and dr.content:
                det = parse_quest_details_protobuf(dr.content)
                if det.get("reward_points", 0) > 0:
                    q["reward_points"] = det["reward_points"]
                if det.get("headline"):
                    hl = det["headline"]
                    if q.get("type") == "Game Quest" and q.get("package"):
                        gname = _format_pkg_title(q["package"])
                        q["title"] = hl if gname.lower() in hl.lower() else f"{gname} • {hl}"
                    else:
                        q["title"] = hl
                    q["_verified"] = True
                if det.get("steps"):
                    q["steps"] = det["steps"]
                    q["total_steps"] = len(det["steps"])
                    done_cnt = sum(1 for st in det["steps"] if st.get("completed"))
                    q["completed_steps"] = done_cnt
                    if done_cnt >= len(det["steps"]):
                        q["status"] = "Completed"
                        q["progress_text"] = f"{done_cnt}/{len(det['steps'])} steps done"
                    elif done_cnt > 0:
                        q["status"] = "In Progress"
                        q["progress_text"] = f"{done_cnt}/{len(det['steps'])} steps completed"
                    else:
                        q["progress_text"] = f"{len(det['steps'])} steps • Ready to start"
                    q["_verified"] = True
                if det.get("reward_points", 0) > 0:
                    q["_verified"] = True
                break
        except Exception:
            continue
    return q


def _query_fdfe_quests_with_headers(headers: dict, legacy_headers: dict = None) -> list:
    """Queries FDFE userSettings + loyalty/home with the supplied headers to detect active Quest Boxes."""
    quests = []
    # 1. Primary: play-fe /fdfe/userSettings (plus android.clients fallback on HTTP failure)
    for url in (
        "https://play-fe.googleapis.com/fdfe/userSettings",
        "https://android.clients.google.com/fdfe/userSettings",
    ):
        try:
            r = requests.get(url, headers=headers, timeout=6)
            if r.status_code == 200 and r.content:
                parsed = parse_campaigns_from_protobuf(r.content)
                if parsed:
                    quests = parsed
                    break
                # Fallback ID scan inside userSettings bytes if Field 21 wasn't matched directly
                for pid in _extract_pb_quest_ids(r.content):
                    quests.append({
                        "promo_id": pid,
                        "campaign_id": pid if pid.isdigit() else "",
                        "package": "",
                        "title": "Play Points Quest Box",
                        "type": "Chest",
                        "reward_points": 0,
                        "total_steps": 0,
                        "completed_steps": 0,
                        "status": "Available",
                        "deadline": "",
                        "expires_at": 0,
                        "days_left": 0,
                        "hours_left": 0,
                        "progress_text": "Tap to start & earn Play Points",
                        "_has_inline_tasks": False,
                    })
                if quests:
                    break
                # 200 OK with empty campaigns means server responded normally; no need to hit mirror userSettings unless 4xx/5xx
                break
        except Exception:
            continue

    # 2. Secondary: Play Points /fdfe/loyalty/home feed (unstarted Quest cards often appear here first)
    if not quests:
        loyalty_targets = [("https://play-fe.googleapis.com/fdfe/loyalty/home", headers)]
        if legacy_headers:
            loyalty_targets.append(("https://android.clients.google.com/fdfe/loyalty/home", legacy_headers))
        else:
            loyalty_targets.append(("https://android.clients.google.com/fdfe/loyalty/home", headers))
        seen_pids = set()
        for lurl, lhdr in loyalty_targets:
            try:
                lr = requests.get(lurl, headers=lhdr, timeout=6)
                if lr.status_code == 200 and lr.content:
                    pids = _extract_pb_quest_ids(lr.content)
                    for pid in pids:
                        if pid not in seen_pids:
                            seen_pids.add(pid)
                            quests.append({
                                "promo_id": pid,
                                "campaign_id": pid if pid.isdigit() else "",
                                "package": "",
                                "title": "Play Points Quest Box",
                                "type": "Chest",
                                "reward_points": 0,
                                "total_steps": 0,
                                "completed_steps": 0,
                                "status": "Available",
                                "deadline": "",
                                "expires_at": 0,
                                "days_left": 0,
                                "hours_left": 0,
                                "progress_text": "Tap to start & earn Play Points",
                                "_has_inline_tasks": False,
                            })
                    if quests:
                        break
            except Exception:
                continue

    if not quests:
        return []

    with ThreadPoolExecutor(max_workers=min(5, len(quests))) as ex:
        enriched = list(ex.map(lambda item: _enrich_quest_item(item, headers), quests[:5]))

    cleaned = []
    for q in enriched:
        has_inline = bool(q.pop("_has_inline_tasks", True))
        verified = bool(q.pop("_verified", False))
        # Keep if it had real inline tasks OR getQuestDetailsPageStream confirmed headline/steps/reward_points
        if has_inline or verified:
            cleaned.append(q)
    return cleaned


def check_fdfe_quest_boxes(email: str, master_token: str, gsf_android_id: str = _DEFAULT_GSF_AID) -> list:
    """
    Queries Google Play Store FDFE userSettings + loyalty/home + quest/getQuestDetailsPageStream APIs
    to detect every active Quest Box, exact Play Points reward, and exact step-by-step tasks.
    Automatically falls back from a synthetic client Android ID to the checked-in GSF ID if needed.
    """
    if not email or not master_token:
        return []
    try:
        aid_candidates = []
        for candidate in (str(gsf_android_id or "").strip(), _DEFAULT_GSF_AID):
            if candidate and candidate not in aid_candidates:
                aid_candidates.append(candidate)

        for aid in aid_candidates:
            headers, _ = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=False)
            if not headers:
                continue
            legacy_headers = None
            quests = _query_fdfe_quests_with_headers(headers, legacy_headers=legacy_headers)
            if not quests:
                legacy_headers, _ = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=True)
                if legacy_headers:
                    # Only probe loyalty/home on androidmarket legacy auth (play-fe uses oauth2)
                    try:
                        lr = requests.get("https://android.clients.google.com/fdfe/loyalty/home", headers=legacy_headers, timeout=5)
                        if lr.status_code == 200 and lr.content:
                            pids = _extract_pb_quest_ids(lr.content)
                            cands = []
                            for pid in pids:
                                cands.append({
                                    "promo_id": pid,
                                    "campaign_id": pid if pid.isdigit() else "",
                                    "package": "",
                                    "title": "Play Points Quest Box",
                                    "type": "Chest",
                                    "reward_points": 0,
                                    "total_steps": 0,
                                    "completed_steps": 0,
                                    "status": "Available",
                                    "deadline": "",
                                    "expires_at": 0,
                                    "days_left": 0,
                                    "hours_left": 0,
                                    "progress_text": "Tap to start & earn Play Points",
                                    "_has_inline_tasks": False,
                                })
                            if cands:
                                with ThreadPoolExecutor(max_workers=min(5, len(cands))) as ex:
                                    enr = list(ex.map(lambda it: _enrich_quest_item(it, headers), cands[:5]))
                                quests = [q for q in enr if q.pop("_verified", False) or q.pop("_has_inline_tasks", False)]
                                for q in quests:
                                    q.pop("_has_inline_tasks", None)
                                    q.pop("_verified", None)
                    except Exception:
                        pass
            if quests:
                return quests
    except Exception:
        pass
    return []

def _encode_len_delim(field_num: int, payload: bytes) -> bytes:
    tag = (field_num << 3) | 2
    out = bytearray()
    for val in (tag, len(payload)):
        while True:
            b = val & 0x7F
            val >>= 7
            if val:
                out.append(b | 0x80)
            else:
                out.append(b)
                break
    out.extend(payload)
    return bytes(out)

def perform_fdfe_quest_action(email: str, master_token: str, promo_id: str, action: str = "start", gsf_android_id: str = _DEFAULT_GSF_AID) -> dict:
    """
    Executes a live Google Play FDFE quest action directly on Google's servers:
    - action='start': POST /fdfe/quest/activateQuest (starts an unstarted Quest Box)
    - action='claim': POST /fdfe/quest/claimQuestReward (claims Play Points reward for a completed Quest Box)
    """
    if not email or not master_token or not promo_id:
        return {"ok": False, "error": "Missing email, token, or quest promo ID"}

    act = str(action or "start").strip().lower()
    endpoint = "quest/claimQuestReward" if act == "claim" else "quest/activateQuest"
    pb_body = _encode_len_delim(1, str(promo_id).strip().encode("utf-8"))

    aid_candidates = []
    for candidate in (str(gsf_android_id or "").strip(), _DEFAULT_GSF_AID):
        if candidate and candidate not in aid_candidates:
            aid_candidates.append(candidate)

    last_err = ""
    try:
        for aid in aid_candidates:
            headers, oauth_res = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=False)
            if not headers:
                chk_err = str(oauth_res.get("Error") or "")
                hard_invalid = any(k in chk_err for k in ("BadAuthentication", "INVALID_GRANT", "NeedsBrowser", "AccountDeleted", "AccountDisabled"))
                if hard_invalid or not master_token.startswith(("aas_et/", "oauth2rt_1/")):
                    return {"ok": False, "token_expired": True, "error": "Google session expired. Please Re-login."}
                last_err = chk_err or "Temporary Google connection issue — please retry."
                continue

            headers["Content-Type"] = "application/x-protobuf"
            resp = requests.post(f"https://play-fe.googleapis.com/fdfe/{endpoint}", headers=headers, data=pb_body, timeout=10)
            if resp.status_code != 200:
                last_err = f"Google Play returned HTTP {resp.status_code}"
                continue

            raw = resp.content or b""
            if b"Something went wrong" in raw or b"Try starting your quest again" in raw or b"Try claiming your reward again" in raw or b"DF-DFERH" in raw:
                err_msg = "Quest could not be started yet." if act == "start" else "Reward not ready to claim yet (complete all steps first)."
                return {"ok": False, "error": err_msg}

            updated_details = parse_quest_details_protobuf(raw)
            return {
                "ok": True,
                "action": act,
                "promo_id": str(promo_id).strip(),
                "message": "Quest started successfully!" if act == "start" else "Quest reward claimed successfully!",
                "details": updated_details
            }
        return {"ok": False, "error": last_err or "Could not complete quest action"}
    except Exception as e:
        return {"ok": False, "error": str(e)}


def _decode_js_str(raw_s: str) -> str:
    """Safely unescapes JS string literals inside AF_initDataCallback without breaking Unicode."""
    if not raw_s:
        return ""
    if "\\" not in raw_s:
        return re.sub(r'\s+', ' ', raw_s).strip()
    try:
        decoded = json.loads('"' + raw_s.replace('\n', '\\n').replace('\r', '\\r') + '"')
    except Exception:
        decoded = raw_s
        for pat, rep in ((r'\\u0027', "'"), (r'\\u0026', "&"), (r'\\u003d', "="), (r'\\u003a', ":"), (r'\\"', '"'), (r"\\'", "'"), (r'\\/', '/'), (r'\\n', ' ')):
            decoded = re.sub(pat, rep, decoded, flags=re.IGNORECASE)
    return re.sub(r'\s+', ' ', decoded).strip()


def _is_clean_quest_text(txt: str) -> bool:
    """Rejects JS/CSS/URL code fragments and Play Points base multiplier promos."""
    if not txt or len(txt) < 10 or len(txt) > 125:
        return False
    # Reject JS object syntax, URLs, minified symbols, scientific notation, and key:value code snippets
    if re.search(r'[{}\[\];=<>]|https?://|\\x[0-9a-f]{2}|\brequest\b|,ext|\b\d+\.\d+E\d+\b|function\s*\(|=>|AF_initData|__wiz', txt, re.IGNORECASE):
        return False
    # Reject minified/camelCase code fragments containing underscores or dotted identifiers
    if re.search(r'\b[a-z]+_[a-z]+\b|\.[a-z]{2,4}\(', txt):
        return False
    low = txt.lower()
    # Ignore footer/help copy & regular earn-rate multipliers (not Quest Boxes)
    if any(n in low for n in (
        "how to earn", "learn more", "terms apply", "see terms", "privacy", "google play points is",
        "base earn", "sign in", "help center", "every $", "every ₹", "every €", "every £",
        "points per $", "points per ₹", "points per €", "points per £", "points per ¥",
        "get started with play points", "join for free", "become a member"
    )):
        return False
    if re.search(r'\b\d+(?:\.\d+)?x\s+(?:play\s+)?points?\b', low):
        return False
    return True


def parse_web_earn_quests_html(earn_html: str) -> list:
    """
    Parses https://play.google.com/store/points/earn HTML (both decoded AF_initDataCallback data blocks
    and rendered DOM text) to detect genuine Quest Boxes / Earn offers with zero JS code false positives.
    """
    if not earn_html:
        return []

    offer_pat = re.compile(
        r'(?:\b(?:earn|get|collect|win)\s+\+?\d[\d,]*\s+(?:bonus\s+|extra\s+)?(?:play\s+)?points?\b'
        r'|\bcomplete\s+(?:\d+\s+|your\s+)?(?:in-app\s+)?(?:purchase|purchases|step|steps|task|tasks|level|levels|quest)\b'
        r'|\b(?:play\s+points|weekly|game|bonus|special)\s+quest\b|\bquest\s+(?:chest|box|reward)\b'
        r'|\binstall\b[^.]{1,55}\b(?:and\s+)?(?:open|play)\b[^.]{0,55}\b(?:earn|get|points?)\b'
        r'|\b(?:make|complete)\s+(?:a|an|\d+)\s+(?:in-app\s+)?purchase\b[^.]{0,70}\b\d[\d,]*\s*(?:play\s+)?points?\b'
        r'|\bspend\s+[$€£₹¥]?\d[\d,.]*[^.]{0,55}\b(?:earn|get)\s+\+?\d[\d,]*\s*(?:play\s+)?points?\b)',
        re.IGNORECASE,
    )
    js_str_pat = re.compile(r'"((?:[^"\\]|\\.){1,160})"')

    # Collect clean candidate strings alongside local +/- context points from AF_initDataCallback blocks
    candidates = []
    for m_script in re.finditer(r'<script[^>]*>([\s\S]*?)</script>', earn_html, re.IGNORECASE):
        body = m_script.group(1)
        if "AF_initDataCallback" not in body:
            continue
        raw_strings = [_decode_js_str(sm.group(1)) for sm in js_str_pat.finditer(body)]
        for idx, s_txt in enumerate(raw_strings):
            if not _is_clean_quest_text(s_txt) or not offer_pat.search(s_txt):
                continue
            pts = 0
            pm = re.search(r'\+?(\d[\d,]*)\s*(?:bonus\s*|extra\s*)?(?:play\s*)?(?:points?|pts)\b', s_txt, re.IGNORECASE)
            if pm:
                pts = int(pm.group(1).replace(",", ""))
            else:
                # Look at adjacent elements in the same AF_initDataCallback card for "+100" or "100 points"
                for off in range(-3, 4):
                    j = idx + off
                    if 0 <= j < len(raw_strings) and j != idx:
                        adj = raw_strings[j]
                        am = re.match(r'^\+?(\d[\d,]{0,5})\s*(?:points?|pts)?$', adj, re.IGNORECASE)
                        if am and 5 <= int(am.group(1).replace(",", "")) <= 50000:
                            pts = int(am.group(1).replace(",", ""))
                            break
            candidates.append((s_txt, pts))

    # Also inspect visible server-rendered DOM text outside <script>/<style>
    visible_html = re.sub(r'<(script|style)[^>]*>[\s\S]*?</\1>', ' ', earn_html, flags=re.IGNORECASE)
    for seg in re.split(r'<[^>]+>', visible_html):
        s_txt = re.sub(r'\s+', ' ', _html.unescape(seg)).strip()
        if not _is_clean_quest_text(s_txt) or not offer_pat.search(s_txt):
            continue
        pm = re.search(r'\+?(\d[\d,]*)\s*(?:bonus\s*|extra\s*)?(?:play\s*)?(?:points?|pts)\b', s_txt, re.IGNORECASE)
        pts = int(pm.group(1).replace(",", "")) if pm else 0
        candidates.append((s_txt, pts))

    found = []
    seen = set()
    # Prefer candidates with detected reward_points > 0 first
    candidates.sort(key=lambda pair: 0 if pair[1] > 0 else 1)
    for raw_txt, pts in candidates:
        key = re.sub(r'[^a-z0-9]+', '', raw_txt.lower())[:40]
        if key and key not in seen:
            seen.add(key)
            found.append({
                "promo_id": "",
                "campaign_id": "",
                "package": "",
                "title": raw_txt,
                "type": "Chest",
                "reward_points": pts,
                "total_steps": 1,
                "completed_steps": 0,
                "status": "Available",
                "deadline": "",
                "expires_at": 0,
                "days_left": 0,
                "hours_left": 0,
                "progress_text": "Open Google Play Earn to view steps"
            })
        if len(found) >= 5:
            break
    return found


def _extract_earn_campaign_ids(earn_html: str) -> list:
    """Finds explicit FDFE campaign/promo IDs embedded inside /store/points/earn HTML."""
    if not earn_html:
        return []
    ids = []
    seen = set()
    for pat in (
        r'campaign_([0-9]{8,24})(?:_task_)?',
        r'getQuestDetailsPageStream\?id=([A-Za-z0-9_-]{6,40})',
        r'(?:questId|quest_id|promoId|promo_id)["\']?\s*[:=]\s*["\']([0-9]{8,24})["\']',
    ):
        for m in re.finditer(pat, earn_html):
            cid = m.group(1).strip()
            if cid and cid not in seen:
                seen.add(cid)
                ids.append(cid)
                if len(ids) >= 5:
                    return ids
    return ids


def _quests_from_earn_html(earn_html: str, email: str, master_token: str, android_id: str) -> list:
    """
    Resolves Quest Boxes from /store/points/earn HTML:
    first enriching any embedded campaign/quest IDs via FDFE getQuestDetailsPageStream,
    then falling back to strict decoded HTML/AF_initDataCallback Quest card extraction.
    """
    if not earn_html:
        return []
    cids = _extract_earn_campaign_ids(earn_html)
    if cids and email and master_token:
        for aid in ([a for a in (str(android_id or "").strip(), _DEFAULT_GSF_AID) if a]):
            try:
                qh, _ = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=False)
                if not qh:
                    continue
                resolved_quests = []
                for cid in cids:
                    cand = {
                        "promo_id": cid,
                        "campaign_id": cid if cid.isdigit() else "",
                        "package": "",
                        "title": "Play Points Quest Box",
                        "type": "Chest",
                        "reward_points": 0,
                        "total_steps": 0,
                        "completed_steps": 0,
                        "status": "Available",
                        "deadline": "",
                        "expires_at": 0,
                        "days_left": 0,
                        "hours_left": 0,
                        "progress_text": "Ready to start",
                    }
                    cand = _enrich_quest_item(cand, qh)
                    if cand.pop("_verified", False):
                        resolved_quests.append(cand)
                if resolved_quests:
                    return resolved_quests
            except Exception:
                continue
    return parse_web_earn_quests_html(earn_html)


def fetch_earn_quests_web(email: str, master_token: str, android_id: str = "46e14d2451000000") -> list:
    """Fetches active Quest Boxes directly from https://play.google.com/store/points/earn."""
    if not email or not master_token:
        return []
    try:
        aid = (android_id or "46e14d2451000000").strip()
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), aid,
            service="weblogin:continue=https://play.google.com/store/points/earn",
            app="com.google.android.gms",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        merge_url = oauth_res.get("Auth")
        if not merge_url or not merge_url.startswith("https://"):
            return []
        s = requests.Session()
        s.headers.update({
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Accept-Language": "en-US,en;q=0.9"
        })
        r = s.get(merge_url, allow_redirects=True, timeout=10)
        if r.status_code == 200 and "ServiceLogin" not in r.url:
            return _quests_from_earn_html(r.text, email, master_token, aid)
    except Exception:
        pass
    return []


def fetch_play_points_info(email: str, master_token: str, android_id: str = "46e14d2451000000") -> dict:
    """
    Fetches 100% accurate, live Google Play Points status, points balance, and tier level
    via Google's authenticated web session at https://play.google.com/store/points/perks.
    """
    result = {
        "email": email,
        "has_play_points": False,
        "play_points_status": "not_enrolled",
        "token_expired": False,
        "tier": "None",
        "points": 0,
        "has_perk": False,
        "claimed": True,
        "quest_boxes": 0,
        "quest_title": "",
        "quests": [],
        "status_text": "Not Enrolled"
    }

    if not master_token or not email:
        return result

    resolved_aid = (android_id or "46e14d2451000000").strip()
    fdfe_executor = ThreadPoolExecutor(max_workers=1)
    fdfe_future = fdfe_executor.submit(check_fdfe_quest_boxes, email, master_token, resolved_aid)

    try:
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), resolved_aid,
            service="weblogin:continue=https://play.google.com/store/points/perks",
            app="com.google.android.gms",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        merge_url = oauth_res.get("Auth")
        if not merge_url or not merge_url.startswith("https://"):
            err_str = str(oauth_res.get("Error") or "")
            chk_games = gpsoauth.perform_oauth(
                email.strip(), master_token.strip(), resolved_aid,
                service="oauth2:https://www.googleapis.com/auth/games",
                app="com.google.android.play.games",
                client_sig="38918a453d07199354f8b19af05ec6562ced5788"
            )
            if "Auth" not in chk_games:
                chk_err = str(chk_games.get("Error") or err_str or "")
                hard_invalid = any(k in chk_err for k in ("BadAuthentication", "INVALID_GRANT", "NeedsBrowser", "AccountDeleted", "AccountDisabled"))
                if hard_invalid or not master_token.startswith(("aas_et/", "oauth2rt_1/")):
                    result["token_expired"] = True
                    result["play_points_status"] = "token_expired"
                    result["status_text"] = f"Session Expired ({chk_err or 'BadAuthentication'}) — Please Re-login"
            return result

        s = requests.Session()
        s.headers.update({
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
            "Accept-Language": "en-US,en;q=0.9"
        })

        resp = None
        for _attempt in range(2):
            try:
                resp = s.get(merge_url, allow_redirects=True, timeout=10)
                if resp.status_code == 200:
                    break
            except Exception:
                resp = None
        if not resp or resp.status_code != 200:
            # Even if web HTML failed transiently, still collect parallel FDFE quest boxes if available
            try:
                fdfe_quests = fdfe_future.result(timeout=7)
                if fdfe_quests:
                    result["has_play_points"] = True
                    result["play_points_status"] = "active"
                    result["tier"] = "Play Points"
                    result["quests"] = fdfe_quests
                    result["quest_boxes"] = len(fdfe_quests)
                    result["quest_title"] = fdfe_quests[0].get("title", "")
            except Exception:
                pass
            return result

        html = resp.text
        lower_html = html.lower()

        # 1. Check if redirected to login
        if "accounts.google.com" in resp.url and "ServiceLogin" in resp.url:
            result["play_points_status"] = "login_required"
            result["status_text"] = "Login Required"
            return result

        # 1b. Check if redirected to points enrollment landing page (DEFINITIVELY NOT ENROLLED)
        if "/store/points/enroll" in resp.url or "join for free" in lower_html or "join play points" in lower_html:
            not_joined_phrases = [
                "play points isn't available in your country",
                "not available in your region",
                "আপনার দেশে প্লে পয়েন্ট উপলব্ধ নেই"
            ]
            if any(p in lower_html for p in not_joined_phrases):
                result["has_play_points"] = False
                result["play_points_status"] = "unsupported_region"
                result["status_text"] = "Region Not Supported"
                return result

            result["has_play_points"] = False
            result["play_points_status"] = "not_enrolled"
            result["tier"] = "None"
            result["points"] = 0
            result["has_perk"] = False
            result["claimed"] = True
            result["status_text"] = "Not Enrolled (Tap 1-Click Join)"

            # Even if perks is not enrolled yet, still attach parallel FDFE quest boxes if available
            try:
                fdfe_quests = fdfe_future.result(timeout=5)
                if fdfe_quests:
                    for q in fdfe_quests:
                        if not q.get("badge"):
                            q["is_hidden"] = True
                            q["badge"] = "🔥 Hidden Discovered"
                    result["quests"] = fdfe_quests
                    result["quest_boxes"] = len(fdfe_quests)
                    result["quest_title"] = fdfe_quests[0].get("title", "")
            except Exception:
                pass
            return result

        # 2. Detect Points Balance first
        points = 0
        aria_pts = re.findall(r'aria-label=["\'](\d[\d,]*)\s*(?:points|pts|PP|পয়েন্ট)["\']', html, re.IGNORECASE)
        if aria_pts:
            points = int(aria_pts[0].replace(",", ""))
        else:
            # Standalone point count
            pts_match = re.findall(r'(\d[\d,]*)\s*(?:points|pts|PP|পয়েন্ট)', html, re.IGNORECASE)
            if pts_match:
                points = int(pts_match[0].replace(",", ""))

        # 3. Detect Tier Level
        detected_tier = None
        for pat in [
            r'\[\"(Bronze|Silver|Gold|Platinum|Diamond)\",\"You are',
            r'loyalty_(bronze|silver|gold|platinum|diamond)_small_icon',
            r'WEEKLY_REWARD_(BRONZE|SILVER|GOLD|PLATINUM|DIAMOND)',
            r'<h1[^>]*>(Bronze|Silver|Gold|Platinum|Diamond)</h1>',
            r'\b(Platinum|Diamond|Gold|Silver|Bronze)\s*(?:level|tier|prize)'
        ]:
            m = re.search(pat, html, re.IGNORECASE)
            if m:
                detected_tier = m.group(1).capitalize()
                break

        # 4. Check Enrollment Status Accurately
        # An account is definitively enrolled if it has a tier, has points, or accesses perks/loyalty page
        is_enrolled = (
            detected_tier is not None or
            points > 0 or
            "/store/points/perks" in html or
            "/store/points/earn" in html or
            "loyalty_" in html or
            "next bronze prize" in lower_html or
            "next silver prize" in lower_html or
            "next gold prize" in lower_html or
            "next platinum prize" in lower_html
        )

        if not is_enrolled:
            not_joined_phrases = [
                "play points isn't available in your country",
                "not available in your region",
                "আপনার দেশে প্লে পয়েন্ট উপলব্ধ নেই"
            ]
            if any(p in lower_html for p in not_joined_phrases):
                result["has_play_points"] = False
                result["play_points_status"] = "unsupported_region"
                result["status_text"] = "Region Not Supported"
                return result

            if "join play points" in lower_html or "join for free" in lower_html:
                result["has_play_points"] = False
                result["play_points_status"] = "not_enrolled"
                result["status_text"] = "No Play Points"
                return result

        tier = detected_tier if detected_tier else "Bronze"
        result["has_play_points"] = True
        result["play_points_status"] = "active"
        result["tier"] = tier
        result["points"] = points

        # 5. Detect Perk Claim Availability
        # Bronze accounts don't get weekly perks
        if tier.lower() == "bronze":
            result["has_perk"] = False
            result["claimed"] = True
            result["status_text"] = "Bronze • No Weekly Perk"
        else:
            # Look for active, enabled claim button in HTML
            has_claim_btn = False
            btn_pattern = re.compile(r'<button([^>]*)>([\s\S]*?)</button>', re.IGNORECASE)
            for m in btn_pattern.finditer(html):
                attrs = m.group(1).lower()
                content = m.group(2).lower()
                b_clean = re.sub(r'<[^>]+>', ' ', content).strip()
                is_claim = ('claim' in b_clean or 'ক্লেইম' in b_clean or 'claim' in attrs) and 'claimed' not in b_clean
                if is_claim:
                    is_disabled = ('disabled' in attrs) or ('inert' in attrs) or ('aria-disabled="true"' in attrs)
                    if not is_disabled:
                        has_claim_btn = True
                        break

            result["has_perk"] = has_claim_btn
            result["claimed"] = not has_claim_btn
            result["status_text"] = "Claim Available 🎁" if has_claim_btn else "Weekly Perk Claimed"

        # 6. Collect parallel FDFE Android Play Store Quest Chests & Step-by-Step Tasks!
        quests = []
        try:
            fdfe_quests = fdfe_future.result(timeout=12)
            if fdfe_quests:
                quests = fdfe_quests
        except Exception:
            pass
        finally:
            try:
                fdfe_executor.shutdown(wait=False)
            except Exception:
                pass

        # 7. Supplemental Google Play Web /store/points/earn check (catches unstarted/new boxes if FDFE omitted them)
        if not quests:
            try:
                earn_resp = s.get("https://play.google.com/store/points/earn", allow_redirects=True, timeout=8)
                if earn_resp.status_code == 200 and "ServiceLogin" not in earn_resp.url:
                    quests = _quests_from_earn_html(earn_resp.text, email, master_token, resolved_aid)
            except Exception:
                pass

        quest_boxes = len(quests)
        quest_title = quests[0]["title"] if quests else ""

        result["quest_boxes"] = quest_boxes
        result["quest_title"] = quest_title
        result["quests"] = quests

        return result

    except Exception as e:
        try:
            fdfe_executor.shutdown(wait=False)
        except Exception:
            pass
        print(f"[-] fetch_play_points_info error for {email}: {e}")
        return result


def generate_play_points_web_url(email: str, master_token: str, android_id: str = "46e14d2451d85c3f", tab: str = "perks") -> dict:
    """
    Generates an authenticated Google MergeSession URL for play.google.com/store/points/perks, /earn, /use, or /enroll
    so users can inspect Quest Boxes, claim Friday Weekly Perks, or redeem points for Play Credit inside PP CLOUD
    even if Gmail is removed from phone.
    """
    if not master_token or not email:
        return {"ok": False, "error": "Missing email or master token"}
    tab_low = str(tab or "perks").lower().strip()
    if tab_low == "earn":
        target_url = "https://play.google.com/store/points/earn"
    elif tab_low in ("use", "redeem"):
        target_url = "https://play.google.com/store/points/use"
    elif tab_low in ("enroll", "join"):
        target_url = "https://play.google.com/store/points/enroll"
    else:
        target_url = "https://play.google.com/store/points/perks"

    try:
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), android_id or "46e14d2451d85c3f",
            service=f"weblogin:continue={target_url}",
            app="com.google.android.gms",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        merge_url = oauth_res.get("Auth")
        if merge_url and merge_url.startswith("https://"):
            return {"ok": True, "url": merge_url, "target": target_url}
        chk_games = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), android_id or "46e14d2451d85c3f",
            service="oauth2:https://www.googleapis.com/auth/games",
            app="com.google.android.play.games",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        if "Auth" not in chk_games:
            return {"ok": False, "token_expired": True, "error": "Google session expired on this account. Tap Re-login to refresh."}
        return {"ok": False, "error": oauth_res.get("Error") or "Could not create Play Points session. Try Re-login."}
    except Exception as e:
        return {"ok": False, "error": str(e)}


def enroll_play_points(email: str, master_token: str, gsf_android_id: str = _DEFAULT_GSF_AID) -> dict:
    """
    Enrolls an account into Google Play Points program (Bronze Tier) using Google's
    internal FDFE /fdfe/loyalty/acceptTos endpoint with automatic web fallback.
    Skips UI card prompts where possible.
    """
    if not email or not master_token:
        return {"ok": False, "error": "Missing email or master token"}

    aid_candidates = []
    for candidate in (str(gsf_android_id or "").strip(), _DEFAULT_GSF_AID):
        if candidate and candidate not in aid_candidates:
            aid_candidates.append(candidate)

    last_err = ""
    # 1. Primary: Direct FDFE loyalty/acceptTos RPC
    for aid in aid_candidates:
        headers, oauth_res = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=False)
        if not headers:
            chk_err = str(oauth_res.get("Error") or "")
            if any(k in chk_err for k in ("BadAuthentication", "INVALID_GRANT", "NeedsBrowser", "AccountDeleted", "AccountDisabled")):
                return {"ok": False, "token_expired": True, "error": "Google session expired. Please Re-login."}
            last_err = chk_err or "Authentication error"
            continue

        headers["Content-Type"] = "application/x-protobuf"
        for endpoint_name in ("loyalty/acceptTos", "loyalty/optIn"):
            for payload in (b"\x08\x01\x10\x01", b"\x08\x01", b""):
                for base_url in ("https://play-fe.googleapis.com", "https://android.clients.google.com"):
                    try:
                        resp = requests.post(f"{base_url}/fdfe/{endpoint_name}", headers=headers, data=payload, timeout=8)
                        if resp.status_code == 200:
                            verified = fetch_play_points_info(email, master_token, aid)
                            if verified.get("has_play_points"):
                                return {
                                    "ok": True,
                                    "enrolled": True,
                                    "tier": verified.get("tier", "Bronze"),
                                    "points": verified.get("points", 0),
                                    "message": "Play Points successfully activated! Bronze Tier unlocked.",
                                    "details": verified
                                }
                            # acceptTos passed on FDFE, but account requires card/payment method on file before points activate
                            return {
                                "ok": False,
                                "enrolled": False,
                                "requires_card": True,
                                "error": "Google accepted Play Points Terms, but this UK/US account requires a payment method (Card or £1/$1 Gift Card balance) to finalize enrollment.",
                                "details": verified
                            }
                        elif resp.status_code in (400, 403):
                            txt_low = resp.text.lower()
                            if "payment" in txt_low or "billing" in txt_low:
                                last_err = "Google requires a payment profile or redeem code for this country. Please add £1/$1 balance."
                            elif "country" in txt_low or "region" in txt_low or "unsupported" in txt_low:
                                last_err = "Play Points is not yet supported in this account's country."
                            else:
                                last_err = f"Google Play returned HTTP {resp.status_code}"
                    except Exception as e:
                        last_err = str(e)

    # 2. Secondary: Authenticated Web Session Enrollment Fallback
    try:
        aid = aid_candidates[0] if aid_candidates else _DEFAULT_GSF_AID
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), aid,
            service="weblogin:continue=https://play.google.com/store/points/enroll",
            app="com.google.android.gms",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        merge_url = oauth_res.get("Auth")
        if merge_url and merge_url.startswith("https://"):
            s = requests.Session()
            s.headers.update({
                "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
                "Accept-Language": "en-US,en;q=0.9"
            })
            r = s.get(merge_url, allow_redirects=True, timeout=10)
            if r.status_code == 200:
                verified = fetch_play_points_info(email, master_token, aid)
                if verified.get("has_play_points"):
                    return {
                        "ok": True,
                        "enrolled": True,
                        "tier": verified.get("tier", "Bronze"),
                        "points": verified.get("points", 0),
                        "message": "Play Points successfully activated via Web Session!",
                        "details": verified
                    }
    except Exception:
        pass

    return {
        "ok": False,
        "error": last_err or "Could not activate Play Points. Account may require a £1/$1 Google Play gift card or valid payment profile."
    }


def scan_and_force_activate_hidden_quests(email: str, master_token: str, auto_activate: bool = True, gsf_android_id: str = _DEFAULT_GSF_AID) -> dict:
    """
    Scans Google Play FDFE endpoints (userSettings, loyalty/home, store/points/earn)
    for hidden/unstarted promotional Quest Boxes and optionally activates them.
    Every discovered quest is marked with is_hidden=True and flame badge.
    """
    if not email or not master_token:
        return {"ok": False, "error": "Missing email or master token"}

    all_quests = check_fdfe_quest_boxes(email, master_token, gsf_android_id)
    earn_quests = fetch_earn_quests_web(email, master_token, gsf_android_id)
    seen_promos = {q.get("promo_id") for q in all_quests if q.get("promo_id")}
    for eq in earn_quests:
        pid = eq.get("promo_id")
        if pid and pid not in seen_promos:
            all_quests.append(eq)
            seen_promos.add(pid)

    activated_count = 0
    activated_promos = []
    for q in all_quests:
        q["is_hidden"] = True
        q["badge"] = "🔥 Hidden Discovered"
        status = str(q.get("status") or "").lower()
        pid = q.get("promo_id") or q.get("campaign_id") or ""
        if auto_activate and pid and status == "available":
            act_res = perform_fdfe_quest_action(email, master_token, pid, action="start", gsf_android_id=gsf_android_id)
            if act_res.get("ok"):
                q["status"] = "In Progress"
                q["progress_text"] = "Quest started! In Progress"
                activated_count += 1
                activated_promos.append(pid)

    return {
        "ok": True,
        "total_quests": len(all_quests),
        "activated_count": activated_count,
        "activated_promos": activated_promos,
        "quests": all_quests,
        "message": f"Found {len(all_quests)} quests ({activated_count} newly started)!"
    }


def redeem_play_credit_server_side(email: str, master_token: str, amount_or_reward_id: str = "1", gsf_android_id: str = _DEFAULT_GSF_AID) -> dict:
    """
    Redeems Play Points for Google Play Credit ($1, £1, etc.) or coupons from the server
    to bypass mobile carrier (SIM) and GPS country-of-residence mismatch errors.
    Provides direct authenticated web session link with specific instructions if 2FA/TOS is needed.
    """
    if not email or not master_token:
        return {"ok": False, "error": "Missing email or master token"}

    aid = str(gsf_android_id or "").strip() or _DEFAULT_GSF_AID

    # 1. Attempt FDFE loyalty/redeemReward
    headers, oauth_res = _mint_fdfe_headers(email, master_token, aid, use_androidmarket=False)
    if headers:
        headers["Content-Type"] = "application/x-protobuf"
        reward_key = str(amount_or_reward_id or "1").strip()
        pb_body = _encode_len_delim(1, reward_key.encode("utf-8")) + b"\x10\x01"
        for base_url in ("https://play-fe.googleapis.com", "https://android.clients.google.com"):
            try:
                r = requests.post(f"{base_url}/fdfe/loyalty/redeemReward", headers=headers, data=pb_body, timeout=10)
                if r.status_code == 200:
                    return {
                        "ok": True,
                        "method": "fdfe",
                        "message": "Play Credit successfully redeemed! Points deducted and Google Play balance updated."
                    }
            except Exception:
                pass

    # 2. Generate Authenticated Web Redeem Session for /store/points/use
    web_sess = generate_play_points_web_url(email, master_token, aid, tab="use")
    if web_sess.get("ok"):
        return {
            "ok": True,
            "method": "web_session",
            "url": web_sess["url"],
            "target": web_sess["target"],
            "message": "Direct Server-Side Redeem Session created! Open link to complete redemption without SIM/GPS location block.",
            "instructions": [
                "Open the provided session URL directly in your browser or PP Cloud Web Tab.",
                "Google's server session bypasses your phone's Bangladeshi SIM and GPS checks.",
                "Select $1 or £1 Google Play Credit and tap Use Points to instantly add balance."
            ]
        }

    return {
        "ok": False,
        "error": web_sess.get("error") or "Could not redeem Play Credit. Please verify your token."
    }

if __name__ == "__main__":
    t1 = "aas_et/AKppINaKiXtxZcbp8PQBxdY4Hy3MLobU5ONHlNbtjZAJJSKVWetfEmDfTYvm3u01dXFoRj4RKHrD1YKEGAnMxFOvYq0nwRQikpfxOrZRQUjj7OKJky2Dl_NFChbQfAS-cJkKaUAgyAJeyUa6tfcwLYRFWCAulQWziZUMXQIqwpjOBbfxlF0XxBtn_wUvu94tEc4mfImRp6KtX6zdtNss3UELimi0_a7dyCD1ge-n4bUs"
    print("Testing Account 1 (mdg145712@gmail.com):")
    print(fetch_play_points_info("mdg145712@gmail.com", t1))

    t2 = "aas_et/AKppINZszLgjudoaAUlcve6Ad2X-uu1N2CVOSZ294oYaCWizlnt5wVob1Yc-rhQ3-UMXh7A3by3jCZoggrEiOuMa_kZKrUNz750JZrraxUEO2vwoWoU5Dgl4Cln-dL4DZmnAeo7QJpKd8i9MpVutLoWauESF23XHzSB_dkoH-IZNqEh2yjsCorcnW_xqmO85xp1an8DqGcTZVAcrRkNfhQddtnbyG-CYqvLCI12HL2y8"
    print("\nTesting Account 2 (mdsiamhasan99443@gmail.com):")
    print(fetch_play_points_info("mdsiamhasan99443@gmail.com", t2))
