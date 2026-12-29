import json
import os
import sqlite3
import sys
import tempfile

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "server"))
import tracks

with tempfile.TemporaryDirectory() as home:
    db = sqlite3.connect(os.path.join(home, "badges.db"))
    tracks.prepare(db)
    folder = os.path.join(home, "tracks")
    path = os.path.join(folder, "7551880794956989495.json")

    code, out = tracks.put(db, "7551880794956989495", {"music": "6760594484188153862", "name": "Кот \"и\" пёс"})
    assert code == 200
    assert json.load(open(path, encoding="utf-8")) == out == tracks.of(db, "7551880794956989495")

    assert tracks.put(db, "7551880794956989495", {"music": "111111"})[0] == 429
    assert json.load(open(path, encoding="utf-8")) == out

    os.remove(path)
    open(os.path.join(folder, "1234567.json"), "w").write("{}")
    tracks.prepare(db)
    assert os.listdir(folder) == ["7551880794956989495.json"]

    db.execute("UPDATE profile_track SET changed = 0")
    assert tracks.put(db, "7551880794956989495", {"music": None}) == (200, {"uid": "7551880794956989495", "music": None})
    assert os.listdir(folder) == []

    memory = sqlite3.connect(":memory:")
    tracks.prepare(memory)
    assert tracks.put(memory, "7551880794956989495", {"music": "111111"})[0] == 200
print("track shelf ok")
