import os
import re
import subprocess
import tempfile
import unittest

from test_calm_runtime import HOME, MOD
from test_tongue_runtime import cut


def source(name):
    with open(os.path.join(MOD, name), encoding="utf-8") as handle:
        return handle.read()


def run(main, text):
    with tempfile.TemporaryDirectory() as root:
        path = os.path.join(root, main + ".java")
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(text)
        subprocess.run(["javac", "-nowarn", "-d", root, path], check=True, capture_output=True, text=True)
        return subprocess.run(["java", "-Xmx200m", "-cp", root, "cat.narezany.margyt." + main], check=True, capture_output=True, text=True).stdout


class Glyphs(unittest.TestCase):
    def test_lights_of_every_phone(self):
        text = source("Glyphs.java")
        body = cut(text, "    static final class Phone {", "    private static final Phone HERE")
        body += cut(text, "    static int[] lamps(", "    private static HandlerThread thread;")
        out = run("Run", """package cat.narezany.margyt;
public class Run {
    static final int MANY = 8, BRIGHT = 4095;
%s
    static void grid(int[] frame, int side) {
        for (int y = 0; y < side; y++) {
            StringBuilder line = new StringBuilder("|");
            for (int x = 0; x < side; x++) line.append(frame[y * side + x] == 0 ? '.' : frame[y * side + x] > 2000 ? '#' : '+');
            System.out.println(line);
        }
    }
    public static void main(String[] args) {
        String[] models = {"A063", "A065", "AIN065", "A142", "A142P", "A059", "A059P", "A069", "A009P"};
        float[] quiet = new float[MANY], loud = {1, 1, 1, 1, 1, 1, 1, 1};
        for (String model : models) {
            Phone one = phone("Nothing", model);
            int[] off = lamps(one, -1f, 0f, quiet), full = lamps(one, -1f, 0f, loud), half = lamps(one, -1f, .5f, quiet), flash = lamps(one, .2f, 0f, quiet);
            int dark = 0, lit = 0, part = 0, burst = 0;
            for (int i = 0; i < one.size; i++) { if (off[i] == 0) dark++; if (full[i] == BRIGHT) lit++; if (half[i] > 0) part++; if (flash[i] == BRIGHT) burst++; }
            System.out.println(model + " " + one.size + " " + (dark == one.size) + " " + (lit == one.size) + " " + (burst == one.size) + " " + part + "/" + one.bar.length);
        }
        System.out.println("other " + phone("vivo", "A063") + " " + phone("Nothing", "X1") + " " + phone(null, null));
        for (String model : new String[] {"A024", "A069P"}) {
            Phone one = phone("nothing", model);
            grid(picture(one, .6f, 0f, quiet), one.side);
            grid(picture(one, -1f, .5f, quiet), one.side);
            int most = 0;
            for (int value : picture(one, -1f, 0f, loud)) most = Math.max(most, value);
            int none = 0;
            for (int value : picture(one, -1f, 0f, quiet)) none += value;
            System.out.println("matrix " + one.size + " " + most + " " + none);
        }
    }
}
""" % body)
        print(out) if os.environ.get("SHOW") else None
        sizes = {"A063": 15, "A065": 33, "AIN065": 33, "A142": 26, "A142P": 26, "A059": 36, "A059P": 36, "A069": 6, "A009P": 4}
        for model, size in sizes.items():
            line = re.search(r"^%s (\d+) (\w+) (\w+) (\w+) (\d+)/(\d+)$" % model, out, re.M)
            self.assertEqual((str(size), "true", "true", "true"), line.groups()[:4], model)
            self.assertAlmostEqual(int(line.group(6)) / 2, int(line.group(5)), delta=1, msg=model)
        self.assertIn("other null null null", out)
        self.assertIn("matrix 625 4095 0", out)
        self.assertIn("matrix 169 4095 0", out)

    def test_nothing_is_drawn_on_the_screen_any_more(self):
        text = source("Glyphs.java")
        for word in ("Canvas", "Paint", "addView", "getOverlay", "WindowManager"):
            self.assertNotIn(word, text)
        with open(os.path.join(HOME, "margyt", "build.py"), encoding="utf-8") as handle:
            build = handle.read()
        self.assertIn('"com.nothing.ketchum.permission.ENABLE"', build)
        self.assertIn('"com.nothing.thirdparty"', build)
        self.assertIn('"NothingKey"', build)


class Plain(unittest.TestCase):
    def test_tiktok_style_switches_off_the_shapes_of_styles_only(self):
        for name, start in (("Md3.java", "private static boolean on(int which)"), ("NavBar.java", "static boolean isEnabled()"),
                            ("ChatM3.java", "static boolean isEnabled()"), ("CommentStyle.java", "static boolean enabled()"),
                            ("Loading.java", "public static boolean isEnabled()"), ("Corners.java", "public static boolean isEnabled()")):
            text = source(name)
            at = text.index(start)
            self.assertIn("Design.plain()", text[at:at + 700], name + " " + start)
        for name in ("Accent.java", "AppearanceColors.java", "Themes.java", "AvatarShape.java", "LikeColors.java"):
            self.assertNotIn("Design.plain()", source(name), name)
        self.assertIn('"tiktok".equals(key)', cut(source("Design.java"), "static boolean valid(", "static boolean glass()"))

    def test_every_list_of_styles_knows_it(self):
        text = source("SettingsActivity.java")
        self.assertEqual(2, text.count('{"margy", "md3", "glass", "fluent", "tiktok"}'))
        self.assertEqual(0, text.count('"glass", "fluent"}'))
        self.assertIn('applyDesign("tiktok")', text)


class Like(unittest.TestCase):
    def test_heart_keeps_the_colours_of_the_picture(self):
        text = source("Heart.java")
        self.assertIn("OwnLike.heart(", text)
        for line in text.split("\n"):
            if "setTintColor(LikeColors.colour())" in line:
                self.assertIn("!OwnLike.on()", line)

    def test_only_the_filled_heart_is_covered(self):
        text = source("OwnLike.java")
        self.assertIn("boolean liked = icon.isSelected();", text)
        self.assertNotIn("painted(View", text)
        body = cut(text, "    private static void dress(", "    private static void undress(")
        self.assertIn("if (!liked)", body)
        self.assertIn("worn.off(like)", body)


if __name__ == "__main__":
    unittest.main()
