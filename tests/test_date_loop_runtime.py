import pathlib
import subprocess
import tempfile
import unittest

from test_date_overlay_runtime import ROOT, STUBS

HARNESS = """package cat.narezany.margyt;
import android.view.*;
import android.widget.*;
public class LoopHarness {
    static int writes;
    static class Counted extends TextView {
        Counted() { super(new android.content.Context()); }
        public void setText(CharSequence s) { writes++; super.setText(s); }
    }
    public static void main(String[] args) {
        FrameLayout root = new FrameLayout();
        root.width = 400; root.height = 900;
        FrameLayout page = new FrameLayout();
        page.width = 400; page.height = 900;
        root.addView(page, new FrameLayout.LayoutParams(400, 900));
        Counted date = new Counted();
        date.width = 80; date.height = 24;
        page.addView(date, new FrameLayout.LayoutParams(80, 24));
        page.nativeDate = date;
        date.setText("Yesterday");
        DateOverlay.register(page, "01.01.2021");
        for (int i = 0; i < 60; i++) { android.os.SystemClock.now += 8; DateOverlay.update(); }
        int open = writes;
        page.attached = false;
        date.attached = false;
        for (int i = 0; i < 240; i++) { android.os.SystemClock.now += 8; DateOverlay.update(); }
        System.out.println(open + " " + (writes - open));
    }
}
"""


class DateLoopTest(unittest.TestCase):
    def test_a_closed_video_is_left_alone(self):
        with tempfile.TemporaryDirectory() as temp:
            work = pathlib.Path(temp)
            sources = dict(STUBS)
            sources["cat/narezany/margyt/DateOverlay.java"] = (ROOT / "inject/java/cat/narezany/margyt/DateOverlay.java").read_text(encoding="utf-8")
            sources["cat/narezany/margyt/LoopHarness.java"] = HARNESS
            __import__("android_doubles").with_mod(sources)
            for name, content in sources.items():
                (work / name).parent.mkdir(parents=True, exist_ok=True)
                (work / name).write_text(content, encoding="utf-8")
            built = subprocess.run(["javac", "-nowarn", "-d", str(work / "out")] + [str(work / n) for n in sources], capture_output=True, text=True)
            self.assertEqual(0, built.returncode, built.stderr[-1500:])
            ran = subprocess.run(["java", "-cp", str(work / "out"), "cat.narezany.margyt.LoopHarness"], capture_output=True, text=True)
            self.assertEqual(0, ran.returncode, ran.stderr[-800:])
            opened, closed = map(int, ran.stdout.split())
            print("открыто", opened, "после закрытия", closed)
            self.assertLessEqual(closed, 2)


if __name__ == "__main__":
    unittest.main()
