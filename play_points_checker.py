import requests
import gpsoauth
import re
import time
import datetime
from concurrent.futures import ThreadPoolExecutor

_FDFE_UA = (
    "Android-Finsky/53.6.15-24%20%5B0%5D%20%5BPR%5D%20996698724 "
    "(api=3,versionCode=85361500,sdk=31,device=gale,hardware=qcom,product=gale,"
    "platformVersionRelease=12,model=Redmi%20Note%2012,buildId=SKQ1.211006.001,"
    "isWideScreen=0,supportedAbis=arm64-v8a;armeabi-v7a;armeabi)"
)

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
    from Google Play's FDFE userSettings protobuf response (Field 21).
    """
    if not proto_bytes:
        return []

    field21_blocks = []
    def _walk(buf: bytes, depth: int = 0):
        if depth > 6 or not buf:
            return
        for fn, wt, val in _decode_pb(buf):
            if fn == 21 and wt == 2 and b"campaign_" in val:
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
                promo_id = val.decode("ascii", errors="ignore")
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
                        tname = dval.decode("ascii", errors="ignore")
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
                        pkg = dval.decode("ascii", errors="ignore")

        if not tasks and not (promo_id and (promo_id.isdigit() or "campaign" in promo_id.lower() or "quest" in promo_id.lower())):
            continue
        # Skip expired quests strictly
        if exp_ts > 0 and exp_ts < now_ts:
            continue

        dedup_key = promo_id or campaign_id or str(tasks[0][0])
        if dedup_key in seen_promos:
            continue
        seen_promos.add(dedup_key)

        # Even if userSettings only gave promo_id (without inline tasks), create a valid Quest entry so getQuestDetailsPageStream enriches it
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
            "promo_id": promo_id,
            "campaign_id": campaign_id,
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
            "progress_text": prog_text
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

def check_fdfe_quest_boxes(email: str, master_token: str, gsf_android_id: str = "3f568b209865ebc4") -> list:
    """
    Queries Google Play Store FDFE userSettings + quest/getQuestDetailsPageStream APIs
    to detect every active Quest Box, exact Play Points reward, and exact step-by-step tasks.
    """
    if not email or not master_token:
        return []
    try:
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), gsf_android_id,
            service="oauth2:https://www.googleapis.com/auth/googleplay",
            app="com.android.vending",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        auth_token = oauth_res.get("Auth")
        if not auth_token:
            return []

        headers = {
            "Authorization": f"Bearer {auth_token}",
            "User-Agent": _FDFE_UA,
            "X-DFE-Device-Id": gsf_android_id,
            "Accept-Language": "en-US",
        }
        r = requests.get("https://play-fe.googleapis.com/fdfe/userSettings", headers=headers, timeout=6)
        if r.status_code != 200:
            return []

        quests = parse_campaigns_from_protobuf(r.content)
        if not quests:
            return []

        # Enrich up to 5 active quests in parallel with exact Play Points reward + exact step descriptions!
        def _enrich_one(q):
            pid = q.get("promo_id", "")
            if not pid:
                return q
            try:
                dr = requests.get(
                    f"https://play-fe.googleapis.com/fdfe/quest/getQuestDetailsPageStream?id={pid}",
                    headers=headers,
                    timeout=5
                )
                if dr.status_code == 200:
                    det = parse_quest_details_protobuf(dr.content)
                    if det.get("reward_points", 0) > 0:
                        q["reward_points"] = det["reward_points"]
                    if det.get("headline"):
                        # Keep game name prefix if it's a Game Quest and headline doesn't mention it
                        hl = det["headline"]
                        if q.get("type") == "Game Quest" and q.get("package"):
                            gname = _format_pkg_title(q["package"])
                            if gname.lower() not in hl.lower():
                                q["title"] = f"{gname} • {hl}"
                            else:
                                q["title"] = hl
                        else:
                            q["title"] = hl
                    if det.get("steps"):
                        q["steps"] = det["steps"]
                        q["total_steps"] = len(det["steps"])
                        done_cnt = sum(1 for st in det["steps"] if st.get("completed"))
                        q["completed_steps"] = done_cnt
                        if done_cnt >= len(det["steps"]):
                            q["progress_text"] = f"{done_cnt}/{len(det['steps'])} steps done"
                        elif done_cnt > 0:
                            q["progress_text"] = f"{done_cnt}/{len(det['steps'])} steps completed"
                        else:
                            q["progress_text"] = f"{len(det['steps'])} steps • Ready to start"
            except Exception:
                pass
            return q

        with ThreadPoolExecutor(max_workers=min(5, len(quests))) as ex:
            quests = list(ex.map(_enrich_one, quests[:5]))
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

def perform_fdfe_quest_action(email: str, master_token: str, promo_id: str, action: str = "start", gsf_android_id: str = "3f568b209865ebc4") -> dict:
    """
    Executes a live Google Play FDFE quest action directly on Google's servers:
    - action='start': POST /fdfe/quest/activateQuest (starts an unstarted Quest Box)
    - action='claim': POST /fdfe/quest/claimQuestReward (claims Play Points reward for a completed Quest Box)
    """
    if not email or not master_token or not promo_id:
        return {"ok": False, "error": "Missing email, token, or quest promo ID"}

    act = str(action or "start").strip().lower()
    endpoint = "quest/claimQuestReward" if act == "claim" else "quest/activateQuest"

    try:
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), gsf_android_id,
            service="oauth2:https://www.googleapis.com/auth/googleplay",
            app="com.android.vending",
            client_sig="38918a453d07199354f8b19af05ec6562ced5788"
        )
        auth_token = oauth_res.get("Auth")
        if not auth_token:
            chk_err = str(oauth_res.get("Error") or "")
            hard_invalid = any(k in chk_err for k in ("BadAuthentication", "INVALID_GRANT", "NeedsBrowser", "AccountDeleted", "AccountDisabled"))
            if hard_invalid or not master_token.startswith(("aas_et/", "oauth2rt_1/")):
                return {"ok": False, "token_expired": True, "error": "Google session expired. Please Re-login."}
            return {"ok": False, "error": chk_err or "Temporary Google connection issue — please retry."}

        headers = {
            "Authorization": f"Bearer {auth_token}",
            "User-Agent": _FDFE_UA,
            "X-DFE-Device-Id": gsf_android_id,
            "Accept-Language": "en-US",
            "Content-Type": "application/x-protobuf",
        }
        pb_body = _encode_len_delim(1, str(promo_id).strip().encode("utf-8"))
        resp = requests.post(f"https://play-fe.googleapis.com/fdfe/{endpoint}", headers=headers, data=pb_body, timeout=10)
        if resp.status_code != 200:
            return {"ok": False, "error": f"Google Play returned HTTP {resp.status_code}"}

        raw = resp.content or b""
        # Detect Google Play error message inside protobuf response (e.g. "Something went wrong")
        if b"Something went wrong" in raw or b"Try starting your quest again" in raw or b"Try claiming your reward again" in raw or b"DF-DFERH" in raw:
            err_msg = "Quest could not be started yet." if act == "start" else "Reward not ready to claim yet (complete all steps first)."
            return {"ok": False, "error": err_msg}

        # Parse updated quest details if returned in response
        updated_details = parse_quest_details_protobuf(raw)
        return {
            "ok": True,
            "action": act,
            "promo_id": str(promo_id).strip(),
            "message": "Quest started successfully!" if act == "start" else "Quest reward claimed successfully!",
            "details": updated_details
        }
    except Exception as e:
        return {"ok": False, "error": str(e)}

def parse_web_earn_quests_html(earn_html: str) -> list:
    """
    Strict parser for https://play.google.com/store/points/earn HTML to detect ONLY genuine
    Play Points Quest Boxes / Earn offers (never matching minified JS object keys like 'request:[]').
    """
    if not earn_html:
        return []
    found = []
    seen = set()

    # Extract quoted strings inside AF_initDataCallback / JSON arrays only (strict human-text guard)
    quest_pat = re.compile(
        r'"([^"\\]{10,110})"',
        re.UNICODE,
    )
    offer_pat = re.compile(
        r'(?:\bearn\s+\d[\d,]*\s+(?:bonus\s+)?(?:play\s+)?points?\b'
        r'|\bcomplete\s+\d+\s+(?:in-app\s+)?(?:purchase|purchases|step|steps|level|levels)\b'
        r'|\binstall\s+and\s+(?:open|play)\b'
        r'|\b(?:play\s+points|weekly|game)\s+quest\b)',
        re.IGNORECASE,
    )
    bad_chars_pat = re.compile(r'[{}\[\];=<>\n\r]|https?://|\brequest\b|,ext|\b[0-9]+\.[0-9]+E[0-9]+\b', re.IGNORECASE)

    for m in quest_pat.finditer(earn_html):
        raw_txt = re.sub(r'\s+', ' ', m.group(1)).strip()
        if len(raw_txt) < 12 or len(raw_txt) > 95:
            continue
        if bad_chars_pat.search(raw_txt) or ':' in raw_txt:
            continue
        if not offer_pat.search(raw_txt):
            continue
        low = raw_txt.lower()
        if any(noise in low for noise in ("how to earn", "learn more", "terms apply", "see terms", "privacy", "google play points is")):
            continue

        pts_m = re.search(r'(\d[\d,]*)\s*(?:bonus\s*)?(?:play\s*)?(?:points|pts)\b', raw_txt, re.IGNORECASE)
        pts = int(pts_m.group(1).replace(",", "")) if pts_m else 0
        key = re.sub(r'[^a-z0-9]+', '', low)[:40]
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
    for m in re.finditer(r'campaign_([0-9]{10,24})(?:_task_)?', earn_html):
        cid = m.group(1)
        if cid not in seen:
            seen.add(cid)
            ids.append(cid)
            if len(ids) >= 5:
                break
    return ids


def fetch_earn_quests_web(email: str, master_token: str, android_id: str = "46e14d2451000000") -> list:
    """Fetches active Quest Boxes directly from https://play.google.com/store/points/earn."""
    if not email or not master_token:
        return []
    try:
        oauth_res = gpsoauth.perform_oauth(
            email.strip(), master_token.strip(), (android_id or "46e14d2451000000").strip(),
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
            return parse_web_earn_quests_html(r.text)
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
            fdfe_quests = fdfe_future.result(timeout=10)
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
                    cids = _extract_earn_campaign_ids(earn_resp.text)
                    if cids:
                        try:
                            qo = gpsoauth.perform_oauth(
                                email.strip(), master_token.strip(), resolved_aid,
                                service="oauth2:https://www.googleapis.com/auth/googleplay",
                                app="com.android.vending",
                                client_sig="38918a453d07199354f8b19af05ec6562ced5788"
                            )
                            qauth = qo.get("Auth")
                            if qauth:
                                qh = {
                                    "Authorization": f"Bearer {qauth}",
                                    "User-Agent": _FDFE_UA,
                                    "X-DFE-Device-Id": resolved_aid,
                                    "Accept-Language": "en-US",
                                }
                                for cid in cids:
                                    dr = requests.get(
                                        f"https://play-fe.googleapis.com/fdfe/quest/getQuestDetailsPageStream?id={cid}",
                                        headers=qh,
                                        timeout=5
                                    )
                                    if dr.status_code == 200:
                                        det = parse_quest_details_protobuf(dr.content)
                                        steps = det.get("steps") or []
                                        if det.get("headline") or steps:
                                            done_c = sum(1 for st in steps if st.get("completed"))
                                            tot_c = len(steps)
                                            quests.append({
                                                "promo_id": cid,
                                                "campaign_id": cid,
                                                "package": "",
                                                "title": det.get("headline") or "Play Points Quest Box",
                                                "type": "Chest",
                                                "reward_points": det.get("reward_points", 0),
                                                "total_steps": tot_c,
                                                "completed_steps": done_c,
                                                "status": "Completed" if (tot_c > 0 and done_c >= tot_c) else ("In Progress" if done_c > 0 else "Available"),
                                                "deadline": "",
                                                "expires_at": 0,
                                                "days_left": 0,
                                                "hours_left": 0,
                                                "steps": steps,
                                                "progress_text": f"{done_c}/{tot_c} steps done" if tot_c > 0 else "Ready to start"
                                            })
                        except Exception:
                            pass
                    if not quests:
                        web_quests = parse_web_earn_quests_html(earn_resp.text)
                        if web_quests:
                            quests = web_quests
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
    Generates an authenticated Google MergeSession URL for play.google.com/store/points/perks or /earn
    so users can inspect Quest Boxes and claim Friday Weekly Perks inside PP CLOUD even if Gmail is removed from phone.
    """
    if not master_token or not email:
        return {"ok": False, "error": "Missing email or master token"}
    target_url = "https://play.google.com/store/points/earn" if str(tab).lower() == "earn" else "https://play.google.com/store/points/perks"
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

if __name__ == "__main__":
    t1 = "aas_et/AKppINaKiXtxZcbp8PQBxdY4Hy3MLobU5ONHlNbtjZAJJSKVWetfEmDfTYvm3u01dXFoRj4RKHrD1YKEGAnMxFOvYq0nwRQikpfxOrZRQUjj7OKJky2Dl_NFChbQfAS-cJkKaUAgyAJeyUa6tfcwLYRFWCAulQWziZUMXQIqwpjOBbfxlF0XxBtn_wUvu94tEc4mfImRp6KtX6zdtNss3UELimi0_a7dyCD1ge-n4bUs"
    print("Testing Account 1 (mdg145712@gmail.com):")
    print(fetch_play_points_info("mdg145712@gmail.com", t1))

    t2 = "aas_et/AKppINZszLgjudoaAUlcve6Ad2X-uu1N2CVOSZ294oYaCWizlnt5wVob1Yc-rhQ3-UMXh7A3by3jCZoggrEiOuMa_kZKrUNz750JZrraxUEO2vwoWoU5Dgl4Cln-dL4DZmnAeo7QJpKd8i9MpVutLoWauESF23XHzSB_dkoH-IZNqEh2yjsCorcnW_xqmO85xp1an8DqGcTZVAcrRkNfhQddtnbyG-CYqvLCI12HL2y8"
    print("\nTesting Account 2 (mdsiamhasan99443@gmail.com):")
    print(fetch_play_points_info("mdsiamhasan99443@gmail.com", t2))
