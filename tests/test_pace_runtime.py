import os
import unittest

from test_calm_runtime import MOD, run

CLOCK = "package android.os; public class SystemClock { public static long now; public static long elapsedRealtimeNanos() { return now; } }"
MAIN = """package cat.narezany.margyt;
import android.os.SystemClock;
public class Run {
    static double share(long cost, long least, int part, long frame) {
        Pace pace = new Pace(least, part);
        long spent = 0L, start = SystemClock.now;
        for (int i = 0; i < 6000; i++) {
            if (pace.ready()) { long at = pace.start(); SystemClock.now += cost; spent += cost; pace.done(at); }
            SystemClock.now += frame;
        }
        return 100.0 * spent / (SystemClock.now - start);
    }
    public static void main(String[] args) {
        System.out.println("cheap " + share(300_000L, 48L, 28, 8_300_000L));
        System.out.println("heavy " + share(12_000_000L, 48L, 28, 8_300_000L));
        System.out.println("free " + share(6_000_000L, 0L, 24, 8_300_000L));
        Pace pace = new Pace(0L, 24);
        long at = pace.start(); SystemClock.now += 10_000_000L; pace.done(at);
        System.out.println("rest " + pace.rest(16L));
        System.out.println("least " + new Pace(0L, 24).rest(16L));
        at = pace.start(); SystemClock.now += 900_000_000L; pace.done(at);
        System.out.println("cap " + pace.rest(0L));
    }
}
"""


class PaceTest(unittest.TestCase):
    def test_a_walk_never_takes_more_than_its_share(self):
        with open(os.path.join(MOD, "Pace.java"), encoding="utf-8") as handle:
            pace = handle.read()
        got = run({"android/os/SystemClock.java": CLOCK, "cat/narezany/margyt/Pace.java": pace, "cat/narezany/margyt/Run.java": MAIN}, "Run")
        print(got)
        self.assertLess(float(got["cheap"]), 1)
        self.assertLess(float(got["heavy"]), 3.6)
        self.assertLess(float(got["free"]), 4.2)
        self.assertEqual("240", got["rest"])
        self.assertEqual("16", got["least"])
        self.assertLessEqual(int(got["cap"]), 1500)


if __name__ == "__main__":
    unittest.main()
