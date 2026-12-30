import os
import subprocess
import tempfile
import unittest

HOME = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD = os.path.join(HOME, "inject", "java", "cat", "narezany", "margyt")

STUBS = {
    "android/graphics/Paint.java": "package android.graphics; public class Paint { public static final int ANTI_ALIAS_FLAG = 1;"
        " public enum Style { FILL, STROKE } public enum Join { ROUND } public enum Cap { BUTT, ROUND }"
        " public Paint(int f) {} public void setStrokeJoin(Join j) {} public void setStyle(Style s) {} public void setColor(int c) {}"
        " public void setStrokeCap(Cap c) {} public void setStrokeWidth(float w) {} }",
    "android/graphics/Path.java": "package android.graphics; public class Path { public static int built; public void reset() { built++; }"
        " public void moveTo(float a, float b) {} public void lineTo(float a, float b) {} public void close() {}"
        " public void cubicTo(float a, float b, float c, float d, float e, float f) {} }",
    "android/graphics/Canvas.java": "package android.graphics; public class Canvas { public int save() { return 0; } public void restore() {}"
        " public void translate(float a, float b) {} public void drawPath(Path p, Paint q) {}"
        " public boolean clipRect(float a, float b, float c, float d) { return true; } public void drawCircle(float a, float b, float c, Paint q) {} }",
}

INK = """package cat.narezany.margyt;
final class Ink {
    static float clamp(float x, float a, float b) { return Math.max(a, Math.min(b, x)); }
%s
}
"""

MAIN = """package cat.narezany.margyt;
public class Run {
    static int[] play(float seconds, float every, boolean calm, int hz) {
        InkCrest crest = new InkCrest(3f);
        float wide = 1260f;
        long tick = -1L;
        int drawn = 0, busy = 0;
        float last = 0f;
        for (int i = 0; i < hz * 8; i++) {
            long now = 1000L + i * 1000L / hz;
            float t = i / (float) hz, progress = Math.min(1f, (float) (Math.floor(t / every) * every) / seconds);
            boolean moved = progress != last, due = tick >= 0L && now >= tick;
            last = progress;
            if (!moved && !due && i > hz && busy == 0) continue;
            if (due) tick = -1L;
            boolean full = crest.step(1f / hz, 1f / hz, 126f, true, progress, false, false, false, wide, true, calm);
            if (full) { crest.ask(now); if (i > hz) { busy++; drawn++; } continue; }
            busy = 0;
            boolean behind = crest.behind(wide, calm);
            long wait = crest.wait(now, calm);
            if (crest.reshaped() || behind && wait == 0L) { crest.ask(now); if (i > hz) drawn++; wait = crest.wait(now, calm); behind = false; }
            if ((behind || crest.chasing(wide, calm)) && tick < 0L) tick = now + Math.max(16L, wait);
        }
        return new int[] {drawn / 7};
    }

    public static void main(String[] args) {
        System.out.println("strong15 " + play(15f, .25f, false, 120)[0]);
        System.out.println("strong60 " + play(60f, .25f, false, 120)[0]);
        System.out.println("calm15 " + play(15f, .25f, true, 60)[0]);
        System.out.println("calm60 " + play(60f, .1f, true, 60)[0]);
        InkCrest crest = new InkCrest(3f);
        android.graphics.Canvas canvas = new android.graphics.Canvas();
        for (int i = 0; i < 400; i++) crest.step(.016f, .016f, 126f, true, .5f, false, false, false, 1260f, true, false);
        crest.pool(canvas, 100f, 1260f, 300f, -1);
        crest.rim(canvas, 100f, 1260f, -1);
        int before = android.graphics.Path.built;
        for (int i = 0; i < 50; i++) {
            crest.step(.016f, .016f, 126f, true, .5f + i * .001f, false, false, false, 1260f, true, false);
            crest.pool(canvas, 100f, 1260f, 300f, -1);
            crest.rim(canvas, 100f, 1260f, -1);
        }
        System.out.println("rebuilt " + (android.graphics.Path.built - before));
    }
}
"""

POWER = """package cat.narezany.margyt;
public class Power {
    static String cores(String... parts) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length; i++) out.append("processor\\t: ").append(i).append("\\nCPU implementer\\t: ").append(parts[i].split("/")[0])
            .append("\\nCPU part\\t: ").append(parts[i].split("/")[1]).append("\\n\\n");
        return out.toString();
    }
    static void show(String name, float little, float big, String a, String b) {
        float[] speeds = {little, little, little, little, little, little, big, big};
        float power = Calm.power(cores(a, a, a, a, a, a, b, b), speeds);
        System.out.println(name + " " + (power > 0f && power < Calm.ENOUGH));
    }
    public static void main(String[] args) {
        show("helio_g85", 1.8f, 2.0f, "0x41/0xd05", "0x41/0xd0a");
        show("sd680", 1.9f, 2.4f, "0x51/0x801", "0x51/0x800");
        show("unisoc_t606", 1.6f, 1.6f, "0x41/0xd05", "0x41/0xd0a");
        show("only_a53", 1.5f, 2.0f, "0x41/0xd03", "0x41/0xd03");
        show("helio_g99", 2.0f, 2.2f, "0x41/0xd05", "0x41/0xd0b");
        show("sd778", 1.9f, 2.4f, "0x41/0xd05", "0x41/0xd41");
        show("sd845", 1.8f, 2.8f, "0x51/0x803", "0x51/0x802");
        show("new_chip", 2.0f, 3.2f, "0x41/0xd80", "0x41/0xd82");
        show("closed_speed", 0f, 0f, "0x41/0xd05", "0x41/0xd0a");
        System.out.println("unreadable " + Calm.power("", new float[16]));
        System.out.println("heavy " + Calm.heavy(500, 60) + " " + Calm.heavy(500, 59));
    }
}
"""


def between(name, start, end):
    with open(os.path.join(MOD, name), encoding="utf-8") as handle:
        text = handle.read()
    at = text.index(start)
    return text[at:text.index(end, at)]


def run(files, main):
    with tempfile.TemporaryDirectory() as root:
        paths = []
        for name, text in files.items():
            path = os.path.join(root, name)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as handle:
                handle.write(text)
            paths.append(path)
        subprocess.run(["javac", "-nowarn", "-d", root] + paths, check=True, capture_output=True, text=True)
        out = subprocess.run(["java", "-Xmx200m", "-cp", root, "cat.narezany.margyt." + main], check=True, capture_output=True, text=True).stdout
    return dict(line.split(" ", 1) for line in out.strip().split("\n"))


class CalmTest(unittest.TestCase):
    def test_wave_rests_while_a_video_plays(self):
        with open(os.path.join(MOD, "InkCrest.java"), encoding="utf-8") as handle:
            crest = handle.read()
        files = dict(STUBS)
        files["cat/narezany/margyt/InkCrest.java"] = crest
        files["cat/narezany/margyt/Ink.java"] = INK % between("Ink.java", "    static final class Spring {", "    abstract static class Loop")
        files["cat/narezany/margyt/SponsorBlock.java"] = "package cat.narezany.margyt; final class SponsorBlock { static final class Span { float from, to; int colour; } }"
        files["cat/narezany/margyt/Thick.java"] = "package cat.narezany.margyt; final class Thick { static float drag(float k, float c) { return c; } }"
        files["cat/narezany/margyt/Run.java"] = MAIN
        got = run(files, "Run")
        print(got)
        self.assertLessEqual(int(got["strong15"]), 31)
        self.assertLessEqual(int(got["strong60"]), 31)
        self.assertLessEqual(int(got["calm15"]), 9)
        self.assertLessEqual(int(got["calm60"]), 9)
        self.assertGreater(int(got["calm15"]), 1)
        self.assertEqual("0", got["rebuilt"])

    def test_weak_chips_are_told_from_strong_ones(self):
        code = "package cat.narezany.margyt;\nfinal class Calm {\n    static final float ENOUGH = 4.8f;\n%s%s}\n" % (
            between("Calm.java", "    static float power(", "    private static final class Meter"),
            between("Calm.java", "    static boolean heavy(", "    private static void keep"))
        self.assertIn("ENOUGH = 4.8f;", between("Calm.java", "    static final float ENOUGH", "    private static final int WATCHED"))
        got = run({"cat/narezany/margyt/Calm.java": code, "cat/narezany/margyt/Power.java": POWER}, "Power")
        weak = [name for name, value in got.items() if value == "true"]
        self.assertEqual(["helio_g85", "sd680", "unisoc_t606", "only_a53", "closed_speed"], weak)
        self.assertEqual("0.0", got["unreadable"])
        self.assertEqual("true false", got["heavy"])


if __name__ == "__main__":
    unittest.main()
