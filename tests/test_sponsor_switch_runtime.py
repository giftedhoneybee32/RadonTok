import os
import unittest

from test_calm_runtime import MOD, run
from test_rest_runtime import cut

PREFS = """package android.content; import java.util.*;
public class SharedPreferences { final Map<String, Object> all = new HashMap<>();
 public boolean getBoolean(String k, boolean d) { return all.containsKey(k) ? (Boolean) all.get(k) : d; }
 @SuppressWarnings("unchecked") public Set<String> getStringSet(String k, Set<String> d) { return all.containsKey(k) ? (Set<String>) all.get(k) : d; }
 public Editor edit() { return new Editor(); }
 public class Editor { public Editor putBoolean(String k, boolean v) { all.put(k, v); return this; } public Editor putStringSet(String k, Set<String> v) { all.put(k, v); return this; } public void apply() {} } }"""

STUBS = {
    "android/content/SharedPreferences.java": PREFS,
    "android/content/Context.java": "package android.content; public class Context {}",
    "android/os/SystemClock.java": "package android.os; public class SystemClock { public static long now = 10000; public static long uptimeMillis() { return now += 1000; } }",
    "cat/narezany/margyt/Margy.java": "package cat.narezany.margyt; class Margy { static android.content.Context context() { return null; } }",
    "cat/narezany/margyt/AccountAppearance.java": "package cat.narezany.margyt; class AccountAppearance { static final android.content.SharedPreferences P = new android.content.SharedPreferences(); static android.content.SharedPreferences prefs(android.content.Context c) { return P; } }",
    "cat/narezany/margyt/DevicePerformance.java": "package cat.narezany.margyt; class DevicePerformance { static boolean limited(android.content.Context c) { return false; } }",
    "cat/narezany/margyt/Watch.java": "package cat.narezany.margyt; class Watch { static Object here() { return \"\"; } }",
    "cat/narezany/margyt/Diary.java": "package cat.narezany.margyt; class Diary { static void note(String s) { throw new RuntimeException(s); } }",
    "cat/narezany/margyt/Blocked.java": "package cat.narezany.margyt; class Blocked { static void skipped(String aid, long start) {} }",
    "cat/narezany/margyt/PlayerTools.java": "package cat.narezany.margyt; class PlayerTools { static int jumps; static long at = 5000; static Object manager() { return \"m\"; } static Object player() { return \"m\"; } static String aid() { return \"v\"; } static long position(Object m) { return at; } static long duration(Object m) { return 60000; } static boolean seekTo(Object m, long p, long d) { jumps++; return true; } static float percent(long a, long b) { return 0; } }",
    "cat/narezany/margyt/NativeRead.java": "package cat.narezany.margyt; class NativeRead { static Object get(Object o, String n) { return n.contains(\"Position\") ? PlayerTools.at : 60000L; } static long number(Object o) { return (Long) o; } static void floating(Object p, String n, float v) { PlayerTools.jumps++; } }",
}

MAIN = """package cat.narezany.margyt;
import java.util.*;
import java.lang.ref.WeakReference;
class Main { void post(Runnable r) { } void postDelayed(Runnable r, long ms) { } }
class SponsorBlock {
    static final String KEY_SKIP = "sb_skip", KEY_MARKS = "sb_marks", KEY_ON = "sb_on", KEY_SOUND = "sb_sound", KEY_WORDS = "sb_words", DEAF = "sb_deaf";
    static final Main main = new Main(); static long spansAt; static final Set<Long> allowed = new HashSet<>(); static long[] lastSkipped;
    static long[][] parts = {{4000, 9000, 7}};
    static long[][] partsOf(String aid) { return parts; } static void undo(String a, long[] p) { } static void switched() { }
    %s
}
class AdWords {
    static final Main main = new Main(); static WeakReference<Object> manager = new WeakReference<>("m"); static long[] current = {4000, 9000};
    static long lastSkip, markDuration; static int allowed = -1; static final Runnable watch = () -> { }; static void mark() { } static boolean quiet() { return true; }
    static void notice(Object p, int i, long a, long b) { }
    %s
}
public class Run {
    static int jumps(Runnable of) { int had = PlayerTools.jumps; of.run(); return PlayerTools.jumps - had; }
    static String both() { return jumps(() -> SponsorBlock.look()) + "," + jumps(() -> AdWords.check()); }
    public static void main(String[] args) {
        System.out.println("fresh " + both());
        SponsorBlock.set(SponsorBlock.KEY_WORDS, false);
        System.out.println("words_off " + both());
        SponsorBlock.set(SponsorBlock.KEY_WORDS, true);
        SponsorBlock.set(SponsorBlock.KEY_ON, false);
        System.out.println("switched_off " + both());
        SponsorBlock.set(SponsorBlock.KEY_ON, true);
        SponsorBlock.set(SponsorBlock.KEY_SKIP, false);
        System.out.println("only_marks " + both());
        SponsorBlock.set(SponsorBlock.KEY_SKIP, true);
        SponsorBlock.set(SponsorBlock.KEY_WORDS, false);
        SponsorBlock.parts = new long[][] {{4000, 9000, -3}};
        System.out.println("by_sound " + both());
        SponsorBlock.deafen(SponsorBlock.parts[0]);
        System.out.println("told_it_is_no_advert " + both());
        SponsorBlock.parts = new long[][] {{4000, 9000, -4}};
        SponsorBlock.set(SponsorBlock.KEY_SOUND, false);
        System.out.println("sound_off " + both());
    }
}
"""


class SponsorSwitchTest(unittest.TestCase):
    def test_one_switch_stops_every_kind_of_skip(self):
        sponsor = "\n".join(cut("SponsorBlock.java", start) for start in (
            "static boolean enabled()", "static boolean wordsOn()", "static boolean wordsSkip()", "static boolean wordsMark()",
            "private static boolean flag(", "static boolean skipOn()", "static boolean marksOn()", "static boolean soundOn()",
            "static void set(String key", "private static boolean counts(", "private static Set<String> deaf()", "private static void deafen(",
            "private static long look()"))
        words = "\n".join(cut("AdWords.java", start) for start in ("static boolean skips()", "static boolean marks()", "private static void check()"))
        files = dict(STUBS)
        files["cat/narezany/margyt/Run.java"] = MAIN % (sponsor.replace("private static", "static"), words.replace("private static", "static"))
        got = run(files, "Run")
        self.assertEqual({"fresh": "1,1", "words_off": "1,0", "switched_off": "0,0", "only_marks": "0,0", "by_sound": "1,0",
                          "told_it_is_no_advert": "0,0", "sound_off": "0,0"}, got)


if __name__ == "__main__":
    unittest.main()
