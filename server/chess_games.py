import hashlib
import json
import re
import secrets
import time


def prepare(db):
    db.executescript("""
        CREATE TABLE IF NOT EXISTS chess_game(
            id TEXT PRIMARY KEY, a TEXT NOT NULL, b TEXT NOT NULL,
            fa TEXT NOT NULL, fb TEXT NOT NULL, first INTEGER NOT NULL,
            state TEXT NOT NULL, moves TEXT NOT NULL, created INTEGER NOT NULL,
            updated INTEGER NOT NULL, expires INTEGER NOT NULL, source TEXT NOT NULL
        );
        CREATE INDEX IF NOT EXISTS chess_a ON chess_game(a,expires);
        CREATE INDEX IF NOT EXISTS chess_b ON chess_game(b,expires);
        CREATE INDEX IF NOT EXISTS chess_ip ON chess_game(source,created);
        CREATE INDEX IF NOT EXISTS chess_exp ON chess_game(expires);
    """)
    prepare_rating(db)


START_ELO = 100
GOAL = 1000
BADGE = "chess_player"
HEARTBEAT = 12
TURN = 180


def prepare_rating(db):
    db.executescript("""
        CREATE TABLE IF NOT EXISTS chess_player(
            uid TEXT PRIMARY KEY, elo INTEGER NOT NULL DEFAULT 100,
            peak INTEGER NOT NULL DEFAULT 100, outsiders INTEGER NOT NULL DEFAULT 0,
            wins INTEGER NOT NULL DEFAULT 0, losses INTEGER NOT NULL DEFAULT 0,
            draws INTEGER NOT NULL DEFAULT 0
        );
        CREATE TABLE IF NOT EXISTS chess_queue(
            uid TEXT PRIMARY KEY, ticket TEXT NOT NULL, joined INTEGER NOT NULL,
            seen INTEGER NOT NULL, face TEXT NOT NULL
        );
        CREATE INDEX IF NOT EXISTS chess_seen ON chess_queue(seen);
        CREATE TABLE IF NOT EXISTS chess_rated(
            game TEXT PRIMARY KEY, a TEXT NOT NULL, b TEXT NOT NULL,
            ra INTEGER NOT NULL, rb INTEGER NOT NULL, da INTEGER, db INTEGER,
            awards INTEGER NOT NULL DEFAULT 0
        );
        CREATE INDEX IF NOT EXISTS chess_ra ON chess_rated(a) WHERE da IS NULL;
        CREATE INDEX IF NOT EXISTS chess_rb ON chess_rated(b) WHERE da IS NULL;
    """)
    db.execute("INSERT OR IGNORE INTO badge(id,colour,image,title,title_ru,title_uk,text,text_ru,text_uk) "
               "VALUES(?,?,?,?,?,?,?,?,?)",
               (BADGE,"F5AA32","chess_player.png","Chess player","Шахматист","Шахіст",
                "Reached 1000 Elo in ranked chess.","Достиг 1000 Эло в рейтинговых шахматах.",
                "Досяг 1000 Ело в рейтингових шахах."))
    db.commit()


def profile(db, uid):
    row = db.execute("SELECT elo,peak,outsiders,wins,losses,draws FROM chess_player WHERE uid=?",(uid,)).fetchone()
    elo,peak,outsiders,wins,losses,draws = row or (START_ELO,START_ELO,0,0,0,0)
    return dict(elo=elo,peak=peak,outsiders=outsiders,wins=wins,losses=losses,draws=draws,
                badge=peak>=GOAL,goal=GOAL,turn_seconds=TURN)


def winner(state):
    if state in ("white","resign_black","timeout_black"):
        return True
    if state in ("black","resign_white","timeout_white"):
        return False
    return None


def finish(db, row, state, now):
    game,a,b,_,_,first = row[:6]
    ratings = db.execute("SELECT ra,rb FROM chess_rated WHERE game=? AND da IS NULL",(game,)).fetchone()
    if not ratings:
        return
    ra,rb = ratings
    won = winner(state)
    score = 0.5 if won is None else float(won==bool(first))
    expected = 1/(1+10**((rb-ra)/400))
    change = round(32*(score-expected))
    awards = 0
    deltas = []
    for i,(uid,before,other,delta,points) in enumerate(((a,ra,rb,change,score),(b,rb,ra,-change,1-score))):
        elo = max(0,before+delta)
        deltas.append(elo-before)
        db.execute("UPDATE chess_player SET elo=?,peak=max(peak,?),outsiders=outsiders+?,"
                   "wins=wins+?,losses=losses+?,draws=draws+? WHERE uid=?",
                   (elo,elo,points==0 and before<other,points==1,points==0,points==0.5,uid))
        if elo>=GOAL:
            added = db.execute("INSERT OR IGNORE INTO held(uid,badge,given_at) VALUES(?,?,?)",(uid,BADGE,now))
            if added.rowcount:
                awards |= 1<<i
    db.execute("UPDATE chess_rated SET da=?,db=?,awards=? WHERE game=?",(*deltas,awards,game))


def active(db, uid):
    return db.execute("SELECT g.* FROM chess_rated r JOIN chess_game g ON r.game=g.id "
                      "WHERE r.da IS NULL AND (r.a=? OR r.b=?) LIMIT 1",(uid,uid)).fetchone()


def expire(db, uid, now):
    row = active(db,uid)
    if not row or row[9]+TURN>now:
        return
    db.execute("BEGIN IMMEDIATE")
    row = active(db,uid)
    if row and row[9]+TURN<=now:
        white = len(row[7].split())%2==0
        state = "timeout_white" if white else "timeout_black"
        db.execute("UPDATE chess_game SET state=?,updated=?,expires=? WHERE id=?",(state,now,now+86400,row[0]))
        finish(db,row,state,now)
    db.commit()


def prune(db, now):
    expired = db.execute("SELECT id FROM chess_game WHERE expires<=? AND NOT (source='ranked' AND state='play') LIMIT 100",(now,)).fetchall()
    if expired:
        db.executemany("DELETE FROM chess_rated WHERE game=?",expired)
        db.executemany("DELETE FROM chess_game WHERE id=?",expired)


def window(wait):
    return min(400,75+25*(max(0,wait)//10))


def matchmaking(db, me, action, body, now):
    ticket = body.get("ticket")
    if not isinstance(ticket,str) or not re.fullmatch("[a-f0-9]{32}",ticket):
        return 400,{"error":"ticket"}
    db.execute("BEGIN IMMEDIATE")
    db.execute("DELETE FROM chess_queue WHERE seen<=?",(now-HEARTBEAT,))
    playing = active(db,me)
    if playing:
        result = view(db,playing,me,True,now)
        db.commit()
        return 200,result
    if action=="leave":
        db.execute("DELETE FROM chess_queue WHERE uid=? AND ticket=?",(me,ticket))
        db.commit()
        return 200,{"searching":False}
    if action=="search":
        prune(db,now)
        db.execute("INSERT OR IGNORE INTO chess_player(uid) VALUES(?)",(me,))
        db.execute("INSERT INTO chess_queue VALUES(?,?,?,?,?) ON CONFLICT(uid) DO UPDATE SET "
                   "ticket=excluded.ticket,joined=CASE WHEN ticket=excluded.ticket THEN joined ELSE excluded.joined END,"
                   "seen=excluded.seen,face=excluded.face",(me,ticket,now,now,face(body.get("face"))))
    own = db.execute("SELECT joined,face FROM chess_queue WHERE uid=? AND ticket=?",(me,ticket)).fetchone()
    if not own:
        db.commit()
        return 200,{"searching":False}
    db.execute("UPDATE chess_queue SET seen=? WHERE uid=?",(now,me))
    elapsed = now-own[0]
    rating = profile(db,me)
    score = rating["elo"]
    gap = window(elapsed)
    found = db.execute("SELECT q.uid,q.face,p.elo FROM chess_queue q JOIN chess_player p ON p.uid=q.uid "
                       "WHERE q.uid<>? AND abs(p.elo-?)<=? AND abs(p.elo-?)<=75+25*((?-q.joined)/10) "
                       "ORDER BY abs(p.elo-?),q.joined,q.uid LIMIT 1",(me,score,gap,score,now,score)).fetchone()
    if not found:
        db.commit()
        return 200,dict(searching=True,elapsed=elapsed,range=gap,profile=rating)
    other,opponent,theirs = found
    game = secrets.token_hex(12)
    db.execute("DELETE FROM chess_queue WHERE uid IN (?,?)",(me,other))
    db.execute("INSERT INTO chess_game VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
               (game,me,other,own[1],opponent,secrets.randbelow(2),"play","",now,now,now+604800,"ranked"))
    db.execute("INSERT INTO chess_rated(game,a,b,ra,rb) VALUES(?,?,?,?,?)",(game,me,other,score,theirs))
    row = db.execute("SELECT * FROM chess_game WHERE id=?",(game,)).fetchone()
    result = view(db,row,me,True,now)
    db.commit()
    return 200,result


def face(raw, guest=False):
    if not isinstance(raw,dict):
        raw = {}
    name, avatar = raw.get("name"), raw.get("avatar")
    if not isinstance(avatar,str) or not re.fullmatch(
            r"https://(?:[a-z0-9-]+\.)*(?:tiktokcdn(?:-[a-z]+)?|tiktokv|byteoversea|ibytedtos|ibyteimg|byteimg|muscdn)\.com/[!-~]{1,2048}", avatar):
        avatar = ""
    if not isinstance(name,str):
        name = ""
    name = "".join(c for c in name if c.isprintable() and not 0xd800 <= ord(c) <= 0xdfff).strip()[:40]
    return json.dumps(dict(name="" if guest else name,avatar=avatar,guest=guest))


def view(db, row, me, detail, now):
    game,a,b,fa,fb,first,state,moves,created,updated,expires,source = row
    result = dict(id=game,peer=json.loads(fb if me==a else fa),outgoing=me==a,
                  white=bool(first)==(me==a),state=state,ply=len(moves.split()),updated=updated)
    result["ranked"] = source=="ranked"
    if result["ranked"]:
        ra,rb,da,db_delta,awards = db.execute("SELECT ra,rb,da,db,awards FROM chess_rated WHERE game=?",(game,)).fetchone()
        mine,theirs,delta = (ra,rb,da) if me==a else (rb,ra,db_delta)
        result.update(elo=mine,peer_elo=theirs)
        if detail and state=="play":
            result["remaining"] = max(0,updated+TURN-now)
        if delta is not None:
            won = winner(state)
            result.update(delta=delta,after=mine+delta,outsider=mine<theirs and won is not None and won!=result["white"],
                          awarded=bool(awards&(1 if me==a else 2)))
    if detail:
        result["moves"] = moves
    return result


def outcome(board):
    if board.is_checkmate():
        return "black" if board.turn else "white"
    if board.is_stalemate():
        return "stalemate"
    if board.is_insufficient_material():
        return "material"
    if board.is_fifty_moves():
        return "fifty"
    if board.is_repetition(3):
        return "repeat"
    return "play"


def handle(connect, vouched, sane, body, ip):
    db = connect()
    try:
        uid = body.get("uid")
        if not sane(uid) or not uid.isascii():
            return 403, {"error":"login"}
        token = body.get("token","")
        if not isinstance(token,str) or not token.isascii():
            return 403, {"error":"prove"}
        verified = vouched(db,body)
        secret = body.get("guest","")
        if not verified and (token or not isinstance(secret,str) or not re.fullmatch("[a-f0-9]{64}",secret)):
            return 403, {"error":"prove"}
        me = verified or "g"+hashlib.sha256((uid+":"+secret).encode()).hexdigest()
        action = body.get("action")
        now = int(time.time())
        if verified:
            expire(db,me,now)
        if action in ("search","pulse","leave"):
            if not verified:
                return 403, {"error":"prove"}
            return matchmaking(db,me,action,body,now)
        if action == "list":
            db.execute("BEGIN")
            rows = db.execute("SELECT * FROM chess_game WHERE (a=? OR b=?) AND expires>? AND state!='closed' "
                              "ORDER BY state IN ('wait','play') DESC, updated DESC LIMIT 32",(me,me,now))
            out = {"games":[view(db,r,me,False,now) for r in rows]}
            if verified:
                out["profile"] = profile(db,me)
            return 200,out
        if action not in ("invite","get","accept","close","resign","move"):
            return 400, {"error":"action"}
        db.execute("BEGIN" if action=="get" else "BEGIN IMMEDIATE")
        if action == "invite":
            other = body.get("to")
            if not sane(other) or not other.isascii() or other==uid:
                return 400, {"error":"target"}
            source = hashlib.sha256(ip.encode()).hexdigest()[:20]
            prune(db,now)
            if db.execute("SELECT 1 FROM chess_game WHERE ((a=? AND b=?) OR (a=? AND b=?)) AND expires>? AND state IN ('wait','play')",
                          (me,other,other,me,now)).fetchone():
                return 409, {"error":"exists"}
            if db.execute("SELECT 1 FROM chess_game WHERE a=? AND b=? AND created>?",(me,other,now-60)).fetchone():
                return 429, {"error":"limit"}
            for actor in (me,other):
                count = db.execute("SELECT count(*) FROM chess_game WHERE (a=? OR b=?) AND expires>? AND state IN ('wait','play')",
                                   (actor,actor,now)).fetchone()[0]
                if count>=12:
                    return 429, {"error":"limit"}
            if db.execute("SELECT count(*) FROM chess_game WHERE source=? AND created>?",(source,now-600)).fetchone()[0]>=20:
                return 429, {"error":"limit"}
            game = secrets.token_hex(12)
            db.execute("INSERT INTO chess_game VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                       (game,me,other,face(body.get("face"),not verified),face(body.get("peer")),secrets.randbelow(2),
                        "wait","",now,now,now+86400,source))
        else:
            game = body.get("id")
            if not isinstance(game,str) or not re.fullmatch("[a-f0-9]{24}",game):
                return 400, {"error":"id"}
        row = db.execute("SELECT * FROM chess_game WHERE id=? AND (a=? OR b=?) AND expires>?",(game,me,me,now)).fetchone()
        if not row:
            return 404, {"error":"missing"}
        if action in ("get","invite"):
            result = view(db,row,me,True,now)
            db.commit()
            return 200,result
        _,a,b,fa,fb,first,state,moves,*rest = row
        white = bool(first)==(me==a)
        if action=="accept" and state=="wait" and me==b and verified:
            state = "play"
            fb = face(body.get("face"))
        elif action=="close" and state=="wait":
            state = "closed"
        elif action=="resign" and state=="play":
            state = "resign_white" if white else "resign_black"
        elif action=="move" and state=="play":
            move = body.get("move")
            if not isinstance(move,str) or not re.fullmatch("[a-h][1-8][a-h][1-8][qrbn]?",move):
                return 400, {"error":"move"}
            history = moves.split()
            if body.get("ply")!=len(history) or white!=(len(history)%2==0):
                return 409, {"error":"turn"}
            import chess
            board = chess.Board()
            for uci in history:
                board.push(chess.Move.from_uci(uci))
            try:
                board.push_uci(move)
            except ValueError:
                return 400, {"error":"move"}
            state = outcome(board)
            moves = (moves+" "+move).strip()
        else:
            return 409, {"error":"state"}
        db.execute("UPDATE chess_game SET state=?,fb=?,moves=?,updated=?,expires=? WHERE id=?",
                   (state,fb,moves,now,now+(604800 if state=="play" else 86400),game))
        if state not in ("play","closed") and row[11]=="ranked":
            finish(db,row,state,now)
        result = view(db,db.execute("SELECT * FROM chess_game WHERE id=?",(game,)).fetchone(),me,True,now)
        db.commit()
        return 200, result
    finally:
        db.close()
