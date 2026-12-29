import json
import os
import re
import time

WAIT = 10
MOST_NAME = 40
MUSIC = re.compile(r"^[0-9]{5,25}$")


def prepare(db):
    db.executescript("""
        CREATE TABLE IF NOT EXISTS profile_track (
            uid     TEXT PRIMARY KEY,
            music   TEXT NOT NULL,
            name    TEXT NOT NULL DEFAULT '',
            changed INTEGER NOT NULL DEFAULT 0
        );
    """)
    db.commit()
    shelve(db)


def shelf(db):
    path = next((row[2] for row in db.execute("PRAGMA database_list") if row[1] == "main"), "")
    return os.path.join(os.path.dirname(path), "tracks") if path else None


def lay(folder, uid, music, name):
    if not folder:
        return
    path = os.path.join(folder, uid + ".json")
    try:
        if music is None:
            if os.path.exists(path):
                os.remove(path)
            return
        with open(path + ".new", "w", encoding="utf-8") as handle:
            handle.write(json.dumps({"uid": uid, "music": music, "name": name}, ensure_ascii=False))
        os.chmod(path + ".new", 0o644)
        os.replace(path + ".new", path)
    except OSError as error:
        print("track shelf: %s" % error, flush=True)


def shelve(db):
    folder = shelf(db)
    if not folder:
        return
    os.makedirs(folder, mode=0o755, exist_ok=True)
    rows = {row[0]: (row[1], row[2]) for row in db.execute("SELECT uid, music, name FROM profile_track")}
    for uid, (music, name) in rows.items():
        lay(folder, uid, music, name)
    for entry in os.listdir(folder):
        uid, dot, rest = entry.partition(".")
        if uid.isdigit() and rest == "json" and uid not in rows:
            lay(folder, uid, None, "")


def clean(name):
    if not isinstance(name, str):
        return ""
    name = re.sub(r"[\x00-\x1f\x7f​-‏‪-‮⁦-⁩]", "", name)
    return " ".join(name.split())[:MOST_NAME]


def of(db, uid):
    row = db.execute("SELECT music, name FROM profile_track WHERE uid = ?", (uid,)).fetchone()
    if not row:
        return {"uid": uid, "music": None}
    return {"uid": uid, "music": row[0], "name": row[1]}


def put(db, uid, body):
    row = db.execute("SELECT changed FROM profile_track WHERE uid = ?", (uid,)).fetchone()
    now = int(time.time())
    if row and now - row[0] < WAIT:
        return 429, {"error": "too often", "wait": WAIT - (now - row[0])}
    music = body.get("music")
    if music is None:
        db.execute("DELETE FROM profile_track WHERE uid = ?", (uid,))
        db.commit()
        lay(shelf(db), uid, None, "")
        return 200, {"uid": uid, "music": None}
    music = str(music)
    if not MUSIC.match(music):
        return 400, {"error": "music is a TikTok sound id"}
    name = clean(body.get("name"))
    db.execute("INSERT INTO profile_track (uid, music, name, changed) VALUES (?,?,?,?)"
               " ON CONFLICT(uid) DO UPDATE SET music = excluded.music, name = excluded.name,"
               " changed = excluded.changed", (uid, music, name, now))
    db.commit()
    lay(shelf(db), uid, music, name)
    return 200, {"uid": uid, "music": music, "name": name}
