import glob
import os
import re
import unittest

from test_calm_runtime import INK, MOD, between, run

STUBS = {
    "android/content/SharedPreferences.java": "package android.content; public class SharedPreferences {"
        " public final java.util.HashMap<String, Integer> kept = new java.util.HashMap<>();"
        " public int getInt(String k, int d) { return kept.getOrDefault(k, d); } public SharedPreferences edit() { return this; }"
        " public SharedPreferences putInt(String k, int v) { kept.put(k, v); return this; } public void apply() {} }",
    "android/content/Context.java": "package android.content; public class Context { public static final int MODE_PRIVATE = 0;"
        " public final SharedPreferences prefs = new SharedPreferences();"
        " public SharedPreferences getSharedPreferences(String n, int m) { return prefs; } }",
    "cat/narezany/margyt/Margy.java": "package cat.narezany.margyt; final class Margy { static final String PREFS = \"p\";"
        " static final android.content.Context here = new android.content.Context(); static android.content.Context context() { return here; } }",
    "cat/narezany/margyt/Design.java": "package cat.narezany.margyt; final class Design { static boolean margy = true; static boolean margy() { return margy; } }",
}

MAIN = """package cat.narezany.margyt;
public class Run {
    static float over, rest;
    static void play(float k, float c, float dt) {
        Ink.Spring one = new Ink.Spring(0f, k, c);
        one.to = 1f;
        over = 0f;
        rest = 0f;
        for (float t = 0f; t < 12f; t += dt) {
            one.step(dt);
            if (Float.isNaN(one.x) || Math.abs(one.x) > 5f) { over = 99f; return; }
            over = Math.max(over, one.x - 1f);
            if (Math.abs(one.x - 1f) > .02f) rest = t;
        }
    }
    public static void main(String[] args) {
        float[][] all = {%s};
        float[] place = new float[2], wave = new float[2], honey = new float[2];
        float lazy = 0f;
        boolean same = true, wild = false;
        for (float[] one : all) {
            float own = one[1] / (2f * (float) Math.sqrt(one[0]));
            same &= Thick.drag(one[0], one[1], 1f) == one[1];
            Thick.take(50);
            play(one[0], one[1], 1f / 60f);
            float usual = over;
            for (int value = 0; value <= 100; value += 5) {
                Thick.take(value);
                for (float dt : new float[] {1f / 120f, 1f / 60f, .033f}) {
                    play(one[0], one[1], dt);
                    if (over > 1f) wild = true;
                    if (value < 50) {
                        float[] kind = own >= .6f ? place : wave;
                        kind[0] = Math.max(kind[0], over);
                        kind[1] = Math.max(kind[1], rest);
                    } else if (value > 50) {
                        honey[0] = Math.max(honey[0], over - usual);
                        if (one[0] >= 90f) honey[1] = Math.max(honey[1], rest);
                        else lazy = Math.max(lazy, rest);
                    }
                }
            }
        }
        System.out.println("same " + same);
        System.out.println("wild " + wild);
        System.out.println("place_over " + place[0]);
        System.out.println("place_rest " + place[1]);
        System.out.println("wave_rest " + wave[1]);
        System.out.println("honey_over " + honey[0]);
        System.out.println("honey_rest " + honey[1]);
        System.out.println("lazy_rest " + lazy);
        Thick.choose(100);
        System.out.println("kept " + Margy.here.prefs.kept.get("ink_thickness"));
        System.out.println("honey_time " + Thick.time(360L));
        Design.margy = false;
        System.out.println("other_design " + Thick.now());
        Design.margy = true;
        Thick.choose(0);
        System.out.println("water_time " + Thick.time(360L));
        StringBuilder words = new StringBuilder();
        for (int value : new int[] {0, 21, 22, 46, 47, 50, 53, 54, 79, 80, 100}) words.append(Thick.word(value)).append('|');
        System.out.println("words " + words);
    }
}
"""


def springs():
    found = []
    for path in sorted(glob.glob(os.path.join(MOD, "*.java"))):
        with open(path, encoding="utf-8") as handle:
            text = handle.read()
        found += [(float(k), float(c)) for k, c in re.findall(r"new Ink\.Spring\([^;()]*?,\s*([\d.]+)f?,\s*([\d.]+)f?\)", text)]
    return found


class ThickTest(unittest.TestCase):
    def test_every_spring_survives_any_thickness(self):
        found = springs()
        self.assertGreater(len(found), 70)
        files = dict(STUBS)
        with open(os.path.join(MOD, "Thick.java"), encoding="utf-8") as handle:
            files["cat/narezany/margyt/Thick.java"] = handle.read()
        files["cat/narezany/margyt/Ink.java"] = INK % between("Ink.java", "    static final class Spring {", "    abstract static class Loop")
        files["cat/narezany/margyt/Run.java"] = MAIN % ", ".join("{%sf, %sf}" % one for one in found)
        got = run(files, "Run")
        print(len(found), got)
        self.assertEqual("true", got["same"])
        self.assertEqual("false", got["wild"])
        self.assertLess(float(got["place_over"]), .16)
        self.assertLess(float(got["place_rest"]), 1.6)
        self.assertLess(float(got["wave_rest"]), 6)
        self.assertLess(float(got["honey_over"]), .01)
        self.assertLess(float(got["honey_rest"]), 1.6)
        self.assertLess(float(got["lazy_rest"]), 2.5)
        self.assertEqual("100", got["kept"])
        self.assertEqual("612", got["honey_time"])
        self.assertEqual("270", got["water_time"])
        self.assertEqual("1.0", got["other_design"])
        self.assertEqual("как вода|как вода|пожиже|пожиже|обычная|обычная|обычная|погуще|погуще|как мёд|как мёд|", got["words"])


if __name__ == "__main__":
    unittest.main()
