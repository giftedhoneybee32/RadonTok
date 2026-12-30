import os
import re
import subprocess
import tempfile
import unittest

from test_calm_runtime import HOME, MOD
from test_tongue_runtime import cut

import sys
sys.path.insert(0, HOME)
from margyt import dexpatch


def source(name):
    with open(os.path.join(MOD, name), encoding="utf-8") as handle:
        return handle.read()


class Wide(unittest.TestCase):
    def test_which_camera_and_which_stop(self):
        body = cut(source("Shot.java"), "    static String pick(", "    private static void measure(")
        body += cut(source("InkZoom.java"), "    static float[] stops(", "    private void aim(")
        with tempfile.TemporaryDirectory() as root:
            path = os.path.join(root, "Run.java")
            with open(path, "w", encoding="utf-8") as handle:
                handle.write("""public class Run {
%s
    public static void main(String[] a) {
        String[] ids = {"0", "1", "2", "3", "4"};
        System.out.println("neo9 " + pick("0", 1f, ids, new float[] {1f, 0f, .6f, 1f, 0f}));
        System.out.println("samsung " + pick("0", .6f, ids, new float[] {.6f, 0f, .5f, 1f, 0f}));
        System.out.println("plain " + pick("0", 1f, ids, new float[] {1f, 0f, 1f, 0f, 0f}));
        float[] three = stops(.6f, 20f);
        System.out.println("stops " + three.length + " " + stops(.5f, 1.5f).length + " " + near(three, .6f) + near(three, .8f) + near(three, 1.1f) + near(three, 1.6f) + near(three, 9f));
        System.out.println("names " + name(.6f, .6f, true) + " " + name(1f, .6f, false) + " " + name(1f, 1f, true) + " " + name(2f, 3.46f, true) + " " + name(.6f, 1f, false));
    }
}
""" % body)
            subprocess.run(["javac", "-nowarn", "-d", root, path], check=True, capture_output=True, text=True)
            out = subprocess.run(["java", "-cp", root, "Run"], check=True, capture_output=True, text=True).stdout.strip().split("\n")
        self.assertEqual(["neo9 2", "samsung 0", "plain null", "stops 3 2 01122", "names 0,6\u00d7 1 1\u00d7 3,5\u00d7 0,6"], out)

    def test_choice_is_asked_at_every_way_out(self):
        text = (".method public final LJJIIJ()Ljava/lang/String;\n    .registers 16\n\n    return-object v2\n\n    :a\n    return-object v2\n.end method\n")
        row = [one for one in dexpatch.BIRTHS if one[2] == "wide camera"][0]
        self.assertRegex(text, row[1])
        new = re.sub(row[3], row[4], text)
        self.assertEqual(2, new.count("invoke-static {p0, v2}, Lcat/narezany/margyt/Shot;->camera("))

    def test_a_camera_that_does_not_open_is_given_up(self):
        text = source("Shot.java")
        body = cut(text, "    public static String camera(", "    private static final java.util.Map<String, Field> FIELDS")
        self.assertLess(body.index("tried >= PATIENCE"), body.index("putString(TRIED"))
        self.assertIn("return id;", body)
        self.assertIn(".remove(TRIED)", text)


class Kit(unittest.TestCase):
    def test_zoom_is_the_drop_of_the_kit(self):
        text = source("InkZoom.java")
        self.assertIn("InkTab.drop(canvas", text)
        self.assertIn("Ink.head(context)", text)
        self.assertNotIn("drawRoundRect", text)

    def test_the_limit_of_tiktok_is_lifted(self):
        text = source("Shot.java")
        self.assertIn('"LLLZ", "LLLLZLLLI"', text)
        self.assertIn("range.set(mode, new Range<>(low, high))", text)


if __name__ == "__main__":
    unittest.main()
