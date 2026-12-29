import pathlib
import subprocess
import tempfile
import unittest

from test_archive_features_runtime import method

JAVA = pathlib.Path(__file__).resolve().parents[1] / 'inject/java/cat/narezany/margyt'


def run_java(files, main):
    with tempfile.TemporaryDirectory() as folder:
        root = pathlib.Path(folder)
        for name, source in files.items():
            path = root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(source)
        subprocess.run(['javac', '--release', '8', '-d', folder, *files], cwd=root, check=True)
        subprocess.run(['java', '-cp', folder, 'cat.narezany.margyt.' + main], check=True)


class StabilityTests(unittest.TestCase):
    def test_asset_closure_and_lossless_replay(self):
        main = '''
package cat.narezany.margyt;
import java.io.*;
import java.util.Arrays;
class ReadTest {
    static class Source extends InputStream {
        ByteArrayInputStream in;
        int closes;
        boolean interrupt;
        Source(byte[] data, boolean interrupt) {in = new ByteArrayInputStream(data); this.interrupt = interrupt;}
        public int read() {return in.read();}
        public int read(byte[] b, int offset, int len) throws IOException {
            if (interrupt && in.available() < 15000) {interrupt = false; throw new IOException();}
            return in.read(b, offset, len);
        }
        public void close() {closes++;}
    }
    static void run(int size, boolean interrupted, boolean complete) throws Exception {
        byte[] data = new byte[size];
        for (int i=0; i<size; i++) data[i] = (byte)i;
        Source stream = new Source(data, interrupted);
        AssetBytes result = AssetBytes.read(stream, 16384);
        if (stream.closes != (complete ? 1 : 0)) throw new AssertionError("ownership");
        try (InputStream input = result.original()) {
            ByteArrayOutputStream copy = new ByteArrayOutputStream();
            for (int n; (n = input.read()) != -1;) copy.write(n);
            if (!Arrays.equals(copy.toByteArray(), data)) throw new AssertionError("data");
        }
        if (stream.closes != 1) throw new AssertionError("close");
    }
    public static void main(String[] args) throws Exception {
        run(0,false,true);
        run(16384,false,true);
        run(16385,false,false);
        run(26000,false,false);
        run(16384,true,false);
    }
}
'''
        run_java({'AssetBytes.java': (JAVA / 'AssetBytes.java').read_text(), 'ReadTest.java': main}, 'ReadTest')

    def test_bounds_and_pressure(self):
        main = '''package cat.narezany.margyt;
class Bounds {
''' + method('ImageCache.java', 'static int sample(') + method('MemoryGuard.java', 'static boolean pressured(') + '''
    public static void main(String[] args) {
        if (sample(0, 512, 512)!=0 || sample(40, -1, 512)!=0 || sample(40, 100, 0)!=0) throw new AssertionError();
        if (sample(512, 512, 512)!=1 || sample(513, 400, 512)!=2) throw new AssertionError();
        if (sample(100, 32000, 512)!=64 || sample(32000, 100, 512)!=64) throw new AssertionError();
        if (sample(Integer.MAX_VALUE, Integer.MAX_VALUE, 512)!=4194304) throw new AssertionError();
        if (pressured(512, 65, 512) || !pressured(512, 64, 512) || pressured(64, 1, 512)) throw new AssertionError();
    }
}
'''
        run_java({'Bounds.java': main}, 'Bounds')

    def test_only_structural_exception_details_are_retained(self):
        main = '''package cat.narezany.margyt;
class Details {
    private static final int FIELD_LIMIT = 120;
''' + method('CrashReports.java', 'private static String truncate(') + method('CrashReports.java', 'private static String detail(') + '''
    public static void main(String[] args) {
        String span = "setSpan (0 ... 14) ends beyond length 11";
        if (!span.equals(detail(new IndexOutOfBoundsException(span)))) throw new AssertionError();
        if (!detail(new RuntimeException("some private message")).isEmpty()) throw new AssertionError();
        if (!detail(new ArrayIndexOutOfBoundsException("length=3; index=2 private")).isEmpty()) throw new AssertionError();
        if (!detail(new OutOfMemoryError("Failed to allocate 44 bytes with private text")).equals("Failed to allocate 44 bytes")) throw new AssertionError();
    }
}
'''
        run_java({'Details.java': main}, 'Details')
