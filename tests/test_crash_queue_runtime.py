import pathlib
import subprocess
import tempfile
import unittest

from test_archive_features_runtime import method


class CrashQueueTest(unittest.TestCase):
    def test_partial_and_corrupt_files_do_not_block_delivery(self):
        harness = r'''
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.nio.file.*;
import org.json.JSONObject;
public class Test {
    static Object app = new Object();
    static final int PAYLOAD_LIMIT = 16000;
    static final AtomicBoolean sending = new AtomicBoolean();
    static boolean consent, online;
    static int posts;
    static File queue;
    static File directory() {return queue;}
    static boolean enabled(Object context) {return consent;}
    static class ExitReports {
        static boolean enabled(Object app) {return false;}
        static void collect(Object app) {}
    }
    static class Badges {static String SERVER = "test";}
    static class Net {
        static void away(String name, Runnable work) {work.run();}
        static String post(String url, String payload) {
            posts++;
            return online ? "ok" : null;
        }
    }
    static File put(String name, String content) throws Exception {
        File file = new File(queue, name);
        Files.write(file.toPath(), content.getBytes("UTF-8"));
        return file;
    }
    public static void main(String[] args) throws Exception {
        queue = new File(args[0]);
        queue.mkdir();
        File broken = put("1.json","invalid");
        File missing = put("2.json","empty");
        File pending = put("3.tmp","unfinished");
        File good = put("4.json","report");
        flush();
        if (posts != 0 || !good.exists()) throw new AssertionError("consent");
        consent = true;
        flush();
        if (posts != 1 || !good.exists() || sending.get()) throw new AssertionError("retry");
        online = true;
        flush();
        if (posts != 2 || good.exists() || broken.exists() || missing.exists() || !pending.exists()) throw new AssertionError("delivery");
        flush();
        if (posts != 2) throw new AssertionError("duplicate");
    }
''' + method('CrashReports.java', 'static void flush(') + '}'
        with tempfile.TemporaryDirectory() as folder:
            root = pathlib.Path(folder)
            (root / 'Test.java').write_text(harness)
            package = root / 'org/json'
            package.mkdir(parents=True)
            (package / 'JSONException.java').write_text('package org.json; public class JSONException extends Exception {}')
            (package / 'JSONObject.java').write_text('''
package org.json;
public class JSONObject {
    String value;
    public JSONObject(String text) throws JSONException {
        if (text.equals("invalid")) throw new JSONException();
        value = text;
    }
    public String optString(String key) {return value.equals("report") ? "stack" : "";}
    public boolean optBoolean(String key) {return value.equals("ok");}
}
''')
            subprocess.run(['javac', 'Test.java'], cwd=root, check=True)
            subprocess.run(['java', '-cp', folder, 'Test', 'queue'], cwd=root, check=True)
