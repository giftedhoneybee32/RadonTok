import concurrent.futures
import json
import pathlib
import random
import subprocess
import sys
import tempfile
import threading
import types
import unittest
import urllib.error
import urllib.request
from unittest.mock import patch

root = pathlib.Path(__file__).resolve().parents[1]
sys.path.insert(0,str(root/'server'))
try:
    import cgi
except ImportError:
    sys.modules.setdefault("cgi",types.ModuleType("cgi"))
import badges
import chess_games
import chess


class Match(unittest.TestCase):
    def sql(self,statement,*params):
        db=badges.connect()
        try:
            with db:
                return db.execute(statement,params).fetchall()
        finally:
            db.close()

    def ranked(self):
        self.assertTrue(self.call(1,"search",ticket="a"*32)["searching"])
        found=self.call(2,"search",ticket="b"*32)
        self.game=found["id"]
        self.assertTrue(found["ranked"])
        self.assertEqual(self.call(1,"pulse",ticket="a"*32)["id"],self.game)
        self.assertEqual(self.call(1,"leave",ticket="a"*32)["id"],self.game)
        self.assertEqual(self.call(2,"search",ticket="c"*32)["id"],self.game)
        return (2,1) if found["white"] else (1,2)

    def test_queue(self):
        self.call(1,"search",403,token="",guest="d"*64,ticket="a"*32)
        self.call(1,"search",400,ticket="x")
        first=self.call(1,"search",elo=999,awarded=True,ticket="a"*32)
        self.assertEqual(first["profile"]["elo"],100)
        self.assertEqual(first["range"],75)
        self.call(1,"search",ticket="b"*32)
        self.call(1,"leave",ticket="a"*32)
        self.assertTrue(self.call(1,"pulse",ticket="b"*32)["searching"])
        self.call(1,"leave",ticket="b"*32)
        self.assertFalse(self.call(1,"pulse",ticket="b"*32)["searching"])
        self.call(1,"search",ticket="c"*32)
        self.sql("UPDATE chess_queue SET seen=0")
        self.assertTrue(self.call(2,"search",ticket="d"*32)["searching"])
        self.assertFalse(self.call(1,"pulse",ticket="c"*32)["searching"])

    def test_nearest(self):
        self.sql("INSERT INTO chess_player(uid,elo) VALUES('1111111',160),('2222222',50),('3333333',115)")
        for n in [1,2]:
            self.assertTrue(self.call(n,"search",ticket=str(n)*32)["searching"])
        self.assertEqual(self.call(3,"search",ticket="3"*32)["peer_elo"],160)
        self.assertTrue(self.call(2,"pulse",ticket="2"*32)["searching"])

    def test_outsider(self):
        self.sql("INSERT INTO chess_player(uid,elo) VALUES('1111111',200)")
        for n in [1,2]:
            self.assertTrue(self.call(n,"search",ticket=str(n)*32)["searching"])
        self.sql("UPDATE chess_queue SET joined=joined-11")
        self.game=self.call(2,"pulse",ticket="2"*32)["id"]
        loss=self.call(2,"resign",after=1500,elo=222,delta=100)
        self.assertTrue(loss["outsider"])
        self.assertEqual((loss["after"],loss["delta"]),(88,-12))
        self.assertEqual(self.call(1,"get")["after"],212)
        self.call(2,"resign",409)
        self.assertEqual(self.call(2,"list")["profile"]["outsiders"],1)
        self.assertEqual(self.call(1,"list")["profile"]["outsiders"],0)

    def test_ranked_mate(self):
        pair=self.ranked()
        for i,m in enumerate("f2f3 e7e5 g2g4 d8h4".split()):
            reply=self.call(pair[i%2],"move",move=m,ply=i)
        self.assertEqual((reply["state"],reply["after"]),("black",116))
        loss=self.call(pair[0],"get")
        self.assertEqual(loss["after"],84)
        self.assertFalse(loss["outsider"])

    def test_ranked_draw(self):
        pair=self.ranked()
        for i,m in enumerate("g1f3 g8f6 f3g1 f6g8".split()*2):
            reply=self.call(pair[i%2],"move",move=m,ply=i)
        self.assertEqual(reply["delta"],0)
        self.assertEqual(self.call(1,"list")["profile"]["draws"],1)

    def test_timeout(self):
        w,b=self.ranked()
        self.call(w,"move",move="e2e4",ply=0)
        self.sql("UPDATE chess_game SET updated=updated-181")
        self.call(b,"move",409,move="e7e5",ply=1)
        self.assertEqual(self.call(b,"get")["state"],"timeout_black")
        self.assertEqual(self.call(w,"list")["profile"]["elo"],116)
        self.assertTrue(self.call(b,"search",ticket="d"*32)["searching"])

    def test_award_once(self):
        self.sql("INSERT INTO chess_player(uid,elo,peak) VALUES('1111111',999,999),('2222222',999,999)")
        self.ranked()
        with concurrent.futures.ThreadPoolExecutor(2) as pool:
            result=list(pool.map(lambda n:self.call(n,"resign",None),[2,2]))
        self.assertEqual(sum(r.get("delta")==-16 for r in result),1)
        self.assertTrue(self.call(1,"get")["awarded"])
        self.assertEqual(self.call(1,"list")["profile"]["elo"],1015)
        self.ranked()
        self.call(1,"resign")
        info=self.call(1,"list")["profile"]
        self.assertTrue(info["badge"])
        self.assertLess(info["elo"],1000)
        self.assertEqual(self.call(2,"get")["after"],1000)
        self.assertEqual(self.sql("SELECT uid,badge FROM held ORDER BY uid"),[("1111111","chess_player"),("2222222","chess_player")])
        self.assertEqual(self.sql("SELECT title_ru FROM badge WHERE id='chess_player'"),[("Шахматист",)])

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        db_path = patch.object(badges,"DB",tmp.name+"/games.db")
        db_path.start()
        self.addCleanup(db_path.stop)
        db = badges.connect()
        db.execute("CREATE TABLE badge(id TEXT PRIMARY KEY, colour TEXT, image TEXT, title TEXT, title_ru TEXT, title_uk TEXT, text TEXT, text_ru TEXT, text_uk TEXT)")
        db.execute("CREATE TABLE held(uid TEXT, badge TEXT, given_at INTEGER, PRIMARY KEY(uid,badge))")
        db.execute("CREATE TABLE owner(uid TEXT PRIMARY KEY, token TEXT, proved INTEGER)")
        db.executemany("INSERT INTO owner VALUES(?,?,1)",[(str(i)*7,'key'+str(i)) for i in range(1,4)])
        chess_games.prepare(db)
        db.close()
        server = badges.Server(("127.0.0.1",0),badges.Handler)
        threading.Thread(target=server.serve_forever,daemon=True).start()
        self.addCleanup(server.server_close)
        self.addCleanup(server.shutdown)
        self.url = "http://127.0.0.1:%s/chess"%server.server_port
        self.game = ""

    def call(self,n,action,expect=200,**fields):
        data = dict(uid=str(n)*7,token='key'+str(n),id=self.game,action=action,face=dict(name='player'+str(n),avatar='https://x.tiktokcdn.com/abc'))
        data.update(fields)
        try:
            res=urllib.request.urlopen(self.url,json.dumps(data).encode(),timeout=5)
        except urllib.error.HTTPError as error:
            res=error
        with res:
            self.assertIn("no-store",res.headers["Cache-Control"])
            result=json.load(res)
            if expect is not None:
                self.assertEqual(res.code,expect,result)
            return result

    def start(self):
        self.game=self.call(1,"invite",to="2222222")["id"]
        self.assertEqual(self.call(2,"list")["games"][0]["peer"]["avatar"],"https://x.tiktokcdn.com/abc")
        self.call(1,"accept",409)
        self.call(3,"get",404)
        self.call(2,"invite",409,to="1111111")
        self.call(2,"accept",403,token="bad")
        accepted=self.call(2,"accept")
        self.assertEqual(self.call(1,"get")["peer"]["name"],"player2")
        return (2,1) if accepted["white"] else (1,2)

    def test_mate(self):
        pair=self.start()
        self.call(pair[1],"move",409,move="e7e5",ply=0)
        self.call(pair[0],"move",400,move="a1a8",ply=0)
        for i,m in enumerate("f2f3 e7e5 g2g4 d8h4".split()):
            reply=self.call(pair[i%2],"move",move=m,ply=i)
        self.assertEqual(reply["state"],"black")
        self.assertEqual(self.call(pair[0],"get")["moves"],reply["moves"])
        self.assertFalse(reply["ranked"])
        for n in pair:
            info=self.call(n,"list")["profile"]
            self.assertEqual((info["elo"],info["wins"],info["losses"]),(100,0,0))
        self.call(pair[0],"move",409,move="e2e4",ply=4)

    def test_guest_cancel(self):
        guest=dict(token="",guest="f"*64)
        self.game=self.call(1,"invite",to="2222222",**guest)["id"]
        self.assertTrue(self.call(2,"get")["peer"]["guest"])
        self.call(2,"accept",404,**guest)
        self.call(1,"get",404,token="",guest="0"*64)
        self.call(1,"close",**guest)
        self.assertFalse(self.call(2,"list")["games"])
        self.call(2,"accept",409)

    def test_race(self):
        w,b=self.start()
        with concurrent.futures.ThreadPoolExecutor(2) as pool:
            result=list(pool.map(lambda move:self.call(w,"move",None,move=move,ply=0),["e2e4","d2d4"]))
        self.assertEqual(sum(row.get("ply")==1 for row in result),1)
        self.assertEqual(self.call(b,"get")["ply"],1)
        self.assertEqual(self.call(b,"resign")["state"],"resign_black")

    def test_draw(self):
        pair=self.start()
        for i,m in enumerate("g1f3 g8f6 f3g1 f6g8".split()*2):
            reply=self.call(pair[i%2],"move",move=m,ply=i)
        self.assertEqual(reply["state"],"repeat")

    def test_guest_plays_verified_receiver(self):
        guest=dict(token="",guest="a"*64)
        self.game=self.call(1,"invite",to="2222222",**guest)["id"]
        receiver=self.call(2,"accept")
        self.assertTrue(receiver["peer"]["guest"])
        self.assertEqual(self.call(1,"get",**guest)["peer"]["avatar"],"https://x.tiktokcdn.com/abc")
        w,b=(2,1) if receiver["white"] else (1,2)
        for i,move in enumerate("e2e4 c7c5 g1f3 b8c6".split()):
            n=(w,b)[i%2]
            self.call(n,"move",move=move,ply=i,**(guest if n==1 else {}))
        self.assertEqual(self.call(1,"get",**guest)["moves"],self.call(2,"get")["moves"])

    def test_bad_input_and_expiry(self):
        self.call(1,"invite",400,to="1111111")
        self.call(1,"invite",400,to=[])
        self.call(1,"list",403,token="тест")
        self.call(1,"get",400,id=[])
        self.game=self.call(1,"invite",to="2222222")["id"]
        db=badges.connect()
        with db:
            db.execute("UPDATE chess_game SET expires=0")
        db.close()
        self.call(2,"accept",404)
        self.assertFalse(self.call(1,"list")["games"])

    def test_decline(self):
        self.game=self.call(1,"invite",to="2222222")["id"]
        self.call(2,"close")
        self.assertEqual(self.call(1,"get")["state"],"closed")
        self.assertEqual(chess_games.face(dict(avatar="https://example.com/abc")),chess_games.face({}))


class Rules(unittest.TestCase):
    def test_engine(self):
        source="""
package cat.narezany.margyt;
import java.util.*;
public class Check {
    static long count(ChessRules b,int depth){
        if(depth==0)return 1;
        long n=0;
        for(int m:b.legal())n+=count(b.after(m),depth-1);
        return n;
    }
    public static void main(String[] args) throws Exception{
        if(count(new ChessRules(),4)!=197281)throw new AssertionError();
        ChessRules b=new ChessRules();
        ChessRules values=b.play("e2e4").play("d7d5").play("e4d5");
        if(values.material()!=1||values.play("d8d5").material()!=0)throw new AssertionError();
        values.cells[3]=0;
        values.cells[0]=0;
        if(values.material()!=-13)throw new AssertionError();
        ChessRules passant=b;
        for(String move:"e2e4 a7a6 e4e5 d7d5 e5d6".split(" "))passant=passant.play(move);
        if(passant.material()!=1)throw new AssertionError();
        for(String s:"f2f3 e7e5 g2g4".split(" "))b=b.play(s);
        if(!ChessRules.uci(b.choose(2,new Random(42))).equals("d8h4"))throw new AssertionError();
        for(int level=0;level<3;level++){
            b=new ChessRules();
            for(int i=0;i<24;i++){
                int m=b.choose(level,new Random(i));
                if(m<0)break;
                if(!b.legal().contains(m))throw new AssertionError();
                b=b.after(m);
            }
        }
        Scanner input=new Scanner(System.in);
        while(input.hasNextLine()){
            String line=input.nextLine();
            b=new ChessRules();
            if(!line.isEmpty())for(String move:line.split(" "))b=b.play(move);
            ArrayList<String> legal=new ArrayList<>();
            for(int m:b.legal())legal.add(ChessRules.uci(m));
            Collections.sort(legal);
            System.out.println(String.join(" ",legal));
        }
    }
}
"""
        rng=random.Random(67)
        positions=["","e2e4 a7a6 e4e5 d7d5","e2e4 e7e5 g1f3 b8c6 f1c4 g8f6","a2a4 b7b5 a4b5 a7a6 b5a6 h7h6 a6a7 h6h5"]
        for _ in range(16):
            b=chess.Board()
            for i in range(85):
                if b.is_game_over():
                    break
                b.push(rng.choice(list(b.legal_moves)))
                if i%4==0:
                    positions.append(" ".join(m.uci() for m in b.move_stack))
        with tempfile.TemporaryDirectory() as directory:
            java=pathlib.Path(directory)/'Check.java'
            java.write_text(source)
            subprocess.run(['javac','-d',directory,java,root/'inject/java/cat/narezany/margyt/ChessRules.java'],check=True)
            out=subprocess.run(['java','-Xmx256m','-cp',directory,'cat.narezany.margyt.Check'],text=True,input='\n'.join(positions)+'\n',capture_output=True,check=True)
            self.assertEqual(len(positions),len(out.stdout.splitlines()))
            for moves,got in zip(positions,out.stdout.splitlines()):
                b=chess.Board()
                for m in moves.split():
                    b.push_uci(m)
                self.assertEqual(got.split(),sorted(m.uci() for m in b.legal_moves),moves)
