import os
import re
import unittest

from test_calm_runtime import MOD, run


def cut(name, start):
    with open(os.path.join(MOD, name), encoding="utf-8") as handle:
        text = handle.read()
    at = text.index(start)
    depth = 0
    for i in range(text.index("{", at), len(text)):
        depth += {"{": 1, "}": -1}.get(text[i], 0)
        if depth == 0:
            return text[at:i + 1]
    raise AssertionError(start)


STUBS = {
    "android/os/SystemClock.java": "package android.os; public class SystemClock { public static long now; public static long uptimeMillis() { return now; } }",
    "android/view/View.java": "package android.view; public class View { public int top, left; public int getTop() { return top; } public int getLeft() { return left; } }",
    "android/view/ViewGroup.java": "package android.view; public class ViewGroup extends View { public View[] kids = new View[0]; public int getChildCount() { return kids.length; } public View getChildAt(int i) { return kids[i]; } }",
}

MAIN = """package cat.narezany.margyt;
import java.util.*;
import android.view.*;
public class Run {
    %s
    %s
    public static void main(String[] args) {
        Mover m = new Mover();
        int looked = 0;
        for (int i = 0; i < 40; i++) if (!m.naps(i)) looked++;
        System.out.println("fresh " + looked);
        m.calm = 10; m.skipped = 0; looked = 0;
        int most = 0;
        for (int i = 0; i < 40; i++) if (!m.naps(i)) { looked++; m.skipped = 0; } else most = Math.max(most, m.skipped);
        System.out.println("calm " + looked + "," + most);
        m.blurY = 3f; looked = 0;
        for (int i = 0; i < 40; i++) if (!m.naps(i)) looked++;
        System.out.println("fading " + looked);
        List<Object> page = new ArrayList<>(Arrays.asList("a", "b"));
        Clean clean = new Clean(page);
        System.out.println("same " + clean.holds(page));
        System.out.println("other " + clean.holds(new ArrayList<>(page)));
        page.set(1, "c");
        System.out.println("swapped " + clean.holds(page));
        clean = new Clean(page);
        page.add("d");
        System.out.println("longer " + clean.holds(page));
        clean = new Clean(page);
        android.os.SystemClock.now += 151;
        System.out.println("later " + clean.holds(page));
        System.out.println("empty " + new Clean(new ArrayList<>()).holds(new ArrayList<>()));
    }
}
"""


class RestTest(unittest.TestCase):
    def test_still_things_are_looked_at_rarely_and_moving_ones_always(self):
        files = dict(STUBS)
        files["cat/narezany/margyt/Run.java"] = MAIN % (cut("MotionBlur.java", "private static final class Mover"), cut("Feed.java", "static final class Clean"))
        got = run(files, "Run")
        self.assertEqual({"fresh": "40", "calm": "10,3", "fading": "40", "same": "true", "other": "false", "swapped": "false",
                          "longer": "false", "later": "false", "empty": "false"}, got)


if __name__ == "__main__":
    unittest.main()
