import json
import os
import re
import subprocess
import sys
import tempfile
import unittest

from test_calm_runtime import HOME, MOD

sys.path.insert(0, HOME)
sys.path.insert(0, os.path.join(HOME, "server"))
from margyt import dexpatch

FACES = "com/ss/android/ugc/aweme/utils/IChatCustomize"

STUBS = {
    "android/content/SharedPreferences": "public class SharedPreferences { public static java.util.Map<String, String> kept = new java.util.HashMap<>(); public String getString(String k, String d) { return kept.getOrDefault(k, d); } public SharedPreferences edit() { return this; } public SharedPreferences putString(String k, String v) { kept.put(k, v); return this; } public void apply() {} }",
    "android/content/Context": "public class Context { public SharedPreferences getSharedPreferences(String n, int m) { return new SharedPreferences(); } public android.content.res.Resources getResources() { return new android.content.res.Resources(); } }",
    "android/content/res/Resources": "public class Resources { public android.util.DisplayMetrics getDisplayMetrics() { return new android.util.DisplayMetrics(); } }",
    "android/util/DisplayMetrics": "public class DisplayMetrics { public float density = 3f; }",
    "android/app/Activity": "public class Activity extends android.content.Context { public boolean isFinishing() { return false; } }",
    "android/os/Looper": "public class Looper { static Looper main = new Looper(); public static Thread home; public static Looper getMainLooper() { return main; } public static Looper myLooper() { return Thread.currentThread() == home ? main : null; } }",
    "android/os/Handler": "public class Handler { public Handler(Looper l) {} public boolean post(Runnable r) { new Thread(r).start(); return true; } public boolean postDelayed(Runnable r, long w) { return true; } }",
    "android/os/SystemClock": "public class SystemClock { public static long elapsedRealtime() { return 1000; } }",
    "android/graphics/drawable/Drawable": "public class Drawable {}",
    "android/widget/ImageView": "public class ImageView { public Object shown; public void setImageDrawable(android.graphics.drawable.Drawable d) { shown = d; } }",
    "org/json/JSONObject": "public class JSONObject { java.util.Map<String, Object> m = new java.util.LinkedHashMap<>(); public JSONObject() {} public JSONObject(String s) {} public JSONObject put(String k, Object v) { m.put(k, v); return this; } public JSONObject optJSONObject(String k) { return (JSONObject) m.get(k); } public java.util.Iterator<String> keys() { return m.keySet().iterator(); } public String optString(String k, String d) { return m.containsKey(k) ? String.valueOf(m.get(k)) : d; } public int optInt(String k, int d) { return d; } }",
    "com/ss/android/ugc/aweme/models/MessageBubbleStyle": """public class MessageBubbleStyle { public final MessageBubbleStyleData data; public final String label, resourceId; public String title, urlPrefix;
        public MessageBubbleStyle(String t, String id, String u, MessageBubbleStyleData d, String l, long w) { title = t; resourceId = id; urlPrefix = u; data = d; label = l; }
        public static class MessageBubbleStyleData { public final String bubbleImageKey, thumbnailImageKey, contentColorHex; public final Long endDate, startDate; public final boolean isLockedWheeBubble;
            public MessageBubbleStyleData(String a, String b, String c, ImageSize s, StretchPosition p, boolean x, boolean y, MessageBubbleInsetsData i, String k, Long f, Long t, String g, String h, boolean l) { bubbleImageKey = a; thumbnailImageKey = c; contentColorHex = k; startDate = f; endDate = t; isLockedWheeBubble = l; }
            public static class ImageSize { public ImageSize(float w, float h) {} } public static class StretchPosition { public StretchPosition(float a, float b, float c, float d) {} } public static class MessageBubbleInsetsData { public MessageBubbleInsetsData(float a, float b, float c, float d) {} } } }""",
    FACES + "ResourceHelper": "public interface IChatCustomizeResourceHelper { java.util.List getCategories(); com.ss.android.ugc.aweme.models.MessageBubbleStyle getLoadedBubbleStyle(String id); com.ss.android.ugc.aweme.models.MessageBubbleStyle getBubbleStyleForMessage(cat.narezany.margyt.Run.Letter m); boolean isBubbleStyleSettable(String id); java.util.Set getSettableBubbleStyleResourceIds(); java.util.concurrent.ConcurrentHashMap<String, com.ss.android.ugc.aweme.models.MessageBubbleStyle> getBubbleStyles(); }",
    FACES + "ImageLoadHelper": "public interface IChatCustomizeImageLoadHelper { boolean canSkipDefaultLoad(com.ss.android.ugc.aweme.models.MessageBubbleStyle s); android.graphics.drawable.Drawable getLoadedDrawable(com.ss.android.ugc.aweme.models.MessageBubbleStyle s, boolean mine); }",
    FACES + "Helper": "public interface IChatCustomizeHelper { com.ss.android.ugc.aweme.models.MessageBubbleStyle getUserCurrentBubbleStyle(); void updateUserBubbleStyleAfterSaving(com.ss.android.ugc.aweme.models.MessageBubbleStyle s); }",
}

MATES = {
    "Version": "class Version { static final boolean LITE = false; }",
    "Margy": "class Margy { static final String PREFS = \"p\"; static android.content.Context context() { return new android.content.Context(); } }",
    "Local": "class Local { static String of(String s) { return s; } }",
    "Diary": "class Diary { static void note(String s) { System.out.println(\"note \" + s); } }",
    "Account": "class Account { static String id() { return \"77\"; } }",
    "Mine": "class Mine { static String token() { return \"t\"; } static boolean asksForProof(Net.Said s) { return false; } }",
    "Badges": "class Badges { static final String SERVER = \"s\"; static void refresh() {} }",
    "Net": "class Net { static class Said { int code = 200; String body = \"{}\"; boolean ok() { return true; } } interface Job { void run() throws Exception; } static void away(String n, Job j) { try { j.run(); } catch (Exception e) { throw new RuntimeException(e); } } static Said talk(String u, String b) { Run.sent.add(u); return new Said(); } }",
    "Screen": "class Screen { static void say(String s) {} }",
    "Watch": "class Watch { static android.app.Activity here() { return new android.app.Activity(); } }",
    "SpeechSpare": "class SpeechSpare { interface Picked { void at(String id); } static String answer; static void show(android.app.Activity a, java.util.List<com.ss.android.ugc.aweme.models.MessageBubbleStyle> t, String now, Picked p) { Run.offered = t.size() + \":\" + now; p.at(answer); } }",
    "SpeechArt": "class SpeechArt extends android.graphics.drawable.Drawable { static final float[][] ROOM = new float[6][4]; final int kind; SpeechArt(int k, float d, boolean m) { kind = k; } }",
}

RUN = """package cat.narezany.margyt;
import com.ss.android.ugc.aweme.models.MessageBubbleStyle; import com.ss.android.ugc.aweme.utils.*; import java.util.*;
public class Run {
    static List<String> sent = Collections.synchronizedList(new ArrayList<>()); static String offered = "";
    public static class Letter { final long from; final Map<String, String> ext = new HashMap<>(); Letter(long f) { from = f; } public long getSender() { return from; } public Map<String, String> getLocalExt() { return ext; } }
    public static class Settings { public Long chatBubbleId; }
    static MessageBubbleStyle theirs(String id, boolean locked) { return new MessageBubbleStyle("T" + id, id, "https://x/", new MessageBubbleStyle.MessageBubbleStyleData("a", "", "b", null, null, false, false, null, "#FF000000", null, null, "", "", locked), "", 0); }
    public static void main(String[] args) throws Exception {
        android.os.Looper.home = Thread.currentThread();
        Map<String, MessageBubbleStyle> have = new LinkedHashMap<>(); have.put("5", theirs("5", false)); have.put("6", theirs("6", true));
        IChatCustomizeResourceHelper plain = new IChatCustomizeResourceHelper() {
            public List getCategories() { return Arrays.asList("theirs"); } public MessageBubbleStyle getLoadedBubbleStyle(String id) { return have.get(id); } public MessageBubbleStyle getBubbleStyleForMessage(Letter m) { return have.get("5"); } public boolean isBubbleStyleSettable(String id) { return have.containsKey(id); } public Set getSettableBubbleStyleResourceIds() { return have.keySet(); } public java.util.concurrent.ConcurrentHashMap<String, MessageBubbleStyle> getBubbleStyles() { return new java.util.concurrent.ConcurrentHashMap<>(have); } };
        MessageBubbleStyle[] now = new MessageBubbleStyle[1];
        IChatCustomizeHelper own = new IChatCustomizeHelper() { public MessageBubbleStyle getUserCurrentBubbleStyle() { return now[0]; } public void updateUserBubbleStyleAfterSaving(MessageBubbleStyle s) { now[0] = s; } };
        IChatCustomizeResourceHelper shelf = (IChatCustomizeResourceHelper) Speech.shelf(plain); IChatCustomizeHelper helper = (IChatCustomizeHelper) Speech.helper(own);
        IChatCustomizeImageLoadHelper art = (IChatCustomizeImageLoadHelper) Speech.pictures(new IChatCustomizeImageLoadHelper() { public boolean canSkipDefaultLoad(MessageBubbleStyle s) { return false; } public android.graphics.drawable.Drawable getLoadedDrawable(MessageBubbleStyle s, boolean m) { return null; } });
        System.out.println("same " + (Speech.shelf(plain) == shelf) + " " + (Speech.shelf(shelf) == shelf));
        String cat = "7700310000000000002"; MessageBubbleStyle mine = shelf.getLoadedBubbleStyle(cat);
        System.out.println("style " + mine.title + " " + mine.resourceId.equals(cat) + " " + shelf.getLoadedBubbleStyle("5").title + " " + shelf.isBubbleStyleSettable(cat) + " " + shelf.isBubbleStyleSettable("9"));
        System.out.println("art " + ((SpeechArt) art.getLoadedDrawable(mine, true)).kind + " " + art.canSkipDefaultLoad(mine) + " " + art.canSkipDefaultLoad(have.get("5")) + " " + art.getLoadedDrawable(have.get("5"), true));
        java.util.concurrent.ConcurrentHashMap<String, MessageBubbleStyle> table = shelf.getBubbleStyles();
        System.out.println("table " + table.get(cat).title + " " + table.get("5").title + " " + table.get("9") + " " + table.containsKey(cat) + " " + table.values().size());
        Letter fromMe = new Letter(77), fromFriend = new Letter(88), stranger = new Letter(99), mock = new Letter(77);
        org.json.JSONObject root = new org.json.JSONObject().put("bubbles", new org.json.JSONObject().put("88", "vice").put("99", "unknown"));
        Speech.learn(root);
        System.out.println("friend " + shelf.getBubbleStyleForMessage(fromFriend).title + " stranger " + shelf.getBubbleStyleForMessage(stranger).title + " me " + shelf.getBubbleStyleForMessage(fromMe).title);
        Settings settings = new Settings(); settings.chatBubbleId = Long.parseLong(cat); SpeechSpare.answer = "5";
        Thread io = new Thread(() -> Speech.sending(settings)); io.start(); io.join(5000);
        System.out.println("sent " + settings.chatBubbleId + " offered " + offered);
        helper.updateUserBubbleStyleAfterSaving(mine); Thread.sleep(200);
        System.out.println("saved " + now[0].resourceId + " shown " + helper.getUserCurrentBubbleStyle().title + " server " + sent + " me " + shelf.getBubbleStyleForMessage(fromMe).title);
        mock.ext.put("is_mock", "1"); mock.ext.put("customizeId", "5"); System.out.print("mock " + shelf.getBubbleStyleForMessage(mock).title); mock.ext.put("customizeId", cat); System.out.println(" " + shelf.getBubbleStyleForMessage(mock).title);
        Settings plainSettings = new Settings(); plainSettings.chatBubbleId = 5L; Speech.sending(plainSettings); Settings none = new Settings(); Speech.sending(none); System.out.println("plain " + plainSettings.chatBubbleId + " " + none.chatBubbleId);
        String[] fell = {"no"}; SpeechSpare.answer = null; Settings back = new Settings(); back.chatBubbleId = Long.parseLong(cat);
        io = new Thread(() -> { try { Speech.sending(back); } catch (IllegalStateException e) { fell[0] = "yes"; } }); io.start(); io.join(5000); System.out.println("cancelled " + fell[0] + " " + back.chatBubbleId.equals(Long.parseLong(cat)));
        helper.updateUserBubbleStyleAfterSaving(have.get("5")); Thread.sleep(200);
        System.out.println("off " + helper.getUserCurrentBubbleStyle().title + " me " + shelf.getBubbleStyleForMessage(fromMe).title);
    }
}
"""


class Mod(unittest.TestCase):
    def test_the_whole_way_of_a_bubble(self):
        with tempfile.TemporaryDirectory() as root:
            files = []

            def put(name, text):
                path = os.path.join(root, name + ".java")
                os.makedirs(os.path.dirname(path), exist_ok=True)
                with open(path, "w", encoding="utf-8") as handle:
                    handle.write(text)
                files.append(path)

            for name, body in STUBS.items():
                put(name, "package %s;\n%s\n" % (os.path.dirname(name).replace("/", "."), body))
            for name, body in MATES.items():
                put("cat/narezany/margyt/" + name, "package cat.narezany.margyt;\n" + body)
            for name in ("Speech", "NativeRead"):
                with open(os.path.join(MOD, name + ".java"), encoding="utf-8") as handle:
                    text = handle.read()
                if name == "NativeRead":
                    text = "package cat.narezany.margyt;\nclass NativeRead { static Object get(Object o, String n) { try { return o.getClass().getMethod(n).invoke(o); } catch (Exception e) { return null; } } static long number(Object o) { return o instanceof Number ? ((Number) o).longValue() : 0; } }\n"
                put("cat/narezany/margyt/" + name, text)
            put("cat/narezany/margyt/Run", RUN)
            built = subprocess.run(["javac", "-nowarn", "-d", root] + files, capture_output=True, text=True)
            self.assertEqual(0, built.returncode, built.stderr[:3000])
            ran = subprocess.run(["java", "-Xmx200m", "-cp", root, "cat.narezany.margyt.Run"], capture_output=True, text=True, timeout=30)
        self.assertEqual(0, ran.returncode, ran.stderr[:2000])
        out = ran.stdout
        if os.environ.get("SHOW"):
            print(out)
        for line in ("same true true", "style Тилкайо true T5 true false", "art 1 true false null", "table Тилкайо T5 null true 2", "friend Вайс-Сити stranger T5 me T5", "sent 5 offered 1:",
                     "saved 5 shown Тилкайо server [s/bubble] me Тилкайо", "mock T5 Тилкайо", "plain 5 null", "cancelled yes true", "off T5 me T5"):
            self.assertIn(line, out)

    def test_hooks_land_in_the_real_smali(self):
        face = dexpatch.BUBBLE_FACE % "Helper"
        text = (".method public final LIZJ()%s\n    .registers 2\n\n    move-result-object v0\n\n    return-object v0\n.end method\n" % face)
        owner, method, _label, find, put = dexpatch.bubble_hook("LIZJ", "Helper", "helper")
        self.assertEqual("LX/0BjE;", owner)
        self.assertRegex(text, method)
        self.assertIn("Speech;->helper(Ljava/lang/Object;)Ljava/lang/Object;", re.sub(find, put, text))
        self.assertIn("check-cast v0, " + face, re.sub(find, put, text))


class Server(unittest.TestCase):
    def test_bubble_is_kept_and_told_to_everybody(self):
        code = """
import json, os, sys, time
sys.path.insert(0, %r)
import types
sys.modules.setdefault("cgi", types.ModuleType("cgi"))
import badges
badges.DB = os.path.join(%r, "b.db")
badges.EVERY = 0
badges.prepare()
import fonts
db = badges.connect()
fonts.prepare(db)
db.execute("INSERT INTO owner (uid, token, proved, written, claimed) VALUES ('7001001', 'k', 1, 0, 0)")
db.commit(); db.close()
out = [badges.bubble_wear({"uid": "7001001", "token": "k", "bubble": "cat"}, "1.1.1.1"), badges.public(include_gifts=False)["bubbles"],
       badges.bubble_wear({"uid": "7001001", "token": "bad", "bubble": "cat"}, "1.1.1.2")[0], badges.bubble_wear({"uid": "7001001", "token": "k", "bubble": "x"}, "1.1.1.3")[0],
       badges.bubble_wear({"uid": "7001001", "token": "k", "bubble": ["cat"]}, "1.1.1.4")[0], badges.bubble_wear({"uid": "7001001", "token": "k", "bubble": ""}, "1.1.1.5")[0], badges.public(include_gifts=False)["bubbles"]]
print(json.dumps(out))
"""
        with tempfile.TemporaryDirectory() as folder:
            env = dict(os.environ, MARGYT_DB=os.path.join(folder, "b.db"), MARGYT_BADGES_DB=os.path.join(folder, "b.db"))
            ran = subprocess.run([sys.executable, "-W", "ignore", "-c", code % (os.path.join(HOME, "server"), folder)], capture_output=True, text=True, env=env, cwd=folder)
        self.assertEqual(0, ran.returncode, ran.stderr[-1500:])
        out = json.loads(ran.stdout.strip().split("\n")[-1])
        self.assertEqual([[200, {"bubble": "cat"}], {"7001001": "cat"}, 403, 400, 400, 200, {}], out)


if __name__ == "__main__":
    unittest.main()
