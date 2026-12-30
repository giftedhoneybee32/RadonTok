import os
import unittest

from test_calm_runtime import MOD, run
from test_rest_runtime import cut

MAIN = """package cat.narezany.margyt;
public class Run {
    static final long STEP = 400L, STUCK = 4000L;
    %s
    public static void main(String[] args) throws Exception {
        String trace = "----- pid 1 -----\\nHeap: 1%% free, 510MB/512MB; 90 objects\\nTotal blocking GC time: 41.2s\\nnoise\\n\\n"
            + "\\"main\\" prio=5 tid=1 Blocked\\n  at cat.narezany.margyt.A.b(A.java:1)\\n  - waiting to lock <0x1> (a X) held by thread 17\\n\\n"
            + "\\"worker\\" prio=5 tid=17 Native\\n  at X.y(Z)\\n\\n\\"secret\\" prio=5 tid=18 Native\\n  at other(Z)\\n\\n";
        String said = ExitTrace.read(new java.io.ByteArrayInputStream(trace.getBytes("UTF-8")), true);
        System.out.println("heap " + said.contains("510MB/512MB") + "," + said.contains("41.2s"));
        System.out.println("main " + said.contains("A.java:1"));
        System.out.println("owner " + said.contains("\\"worker\\""));
        System.out.println("others_left_out " + !said.contains("secret"));
        byte[] stone = "\\u0001abc\\u0002art::mirror::Class::SetStatus\\u0000/apex/libart.so\\u0001SIGSEGV\\u0003plain words here".getBytes("UTF-8");
        System.out.println("native " + ExitTrace.read(new java.io.ByteArrayInputStream(stone), false).replace("\\n", "|"));
        System.out.println("nothing " + ExitTrace.read(null, true).isEmpty());
        System.out.println("stuck " + stuck(3900, 12) + "," + stuck(4100, 9) + "," + stuck(60000, 1));
    }
}
"""


class ExitTraceTest(unittest.TestCase):
    def test_the_main_thread_and_who_holds_it_are_kept(self):
        with open(os.path.join(MOD, "ExitTrace.java"), encoding="utf-8") as handle:
            files = {"cat/narezany/margyt/ExitTrace.java": handle.read()}
        files["cat/narezany/margyt/Run.java"] = MAIN % cut("Stall.java", "static boolean stuck(")
        got = run(files, "Run")
        self.assertEqual({"heap": "true,true", "main": "true", "owner": "true", "others_left_out": "true",
                          "native": "art::mirror::Class::SetStatus|/apex/libart.so|SIGSEGV", "nothing": "true", "stuck": "false,true,false"}, got)


if __name__ == "__main__":
    unittest.main()
