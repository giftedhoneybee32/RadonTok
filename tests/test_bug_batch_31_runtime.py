import unittest

from test_calm_runtime import run
from test_rest_runtime import cut

MAIN = """package cat.narezany.margyt;
import java.util.*;
public class Run {
    static final int ROOT = 1, REPLY = 2, MORE = 3, UNSURE = -1;
    %s
    %s
    %s
    public static void main(String[] args) {
        Map<Integer, Integer> types = new HashMap<>();
        learn(types, 10, ROOT);
        learn(types, 11, REPLY);
        System.out.println("early " + guess(types, 10) + "," + guess(types, 11) + "," + guess(types, 12));
        learn(types, 12, MORE);
        learn(types, 11, REPLY);
        System.out.println("known " + guess(types, 11) + "," + guess(types, 12) + "," + guess(types, 77));
        learn(types, 11, ROOT);
        System.out.println("torn " + guess(types, 11));
        System.out.println("never " + failed(null, "a"));
        System.out.println("once " + failed("1\\na", "a"));
        System.out.println("twice " + failed("2\\na", "a"));
        System.out.println("updated " + failed("2\\na", "b"));
        System.out.println("broken " + failed("x\\na", "a") + failed("2", "a"));
    }
}
"""


class BugBatchTest(unittest.TestCase):
    def test_next_comment_is_known_and_a_fallen_start_is_remembered(self):
        got = run({"cat/narezany/margyt/Run.java": MAIN % (cut("InkRow.java", "static void learn("), cut("InkRow.java", "static int guess("), cut("ArtTrial.java", "static int failed("))}, "Run")
        self.assertEqual({"early": "1,2,-1", "known": "2,3,1", "torn": "-1", "never": "0", "once": "1", "twice": "2", "updated": "0", "broken": "00"}, got)


if __name__ == "__main__":
    unittest.main()
