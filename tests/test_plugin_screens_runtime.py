import pathlib
import shutil
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
SOURCES = {
    "android/content/Context.java": "package android.content; public class Context{}",
    "android/content/ContextWrapper.java": "package android.content; public class ContextWrapper extends Context{Context base;public ContextWrapper(Context b){base=b;}public Context getBaseContext(){return base;}}",
    "android/app/Activity.java": "package android.app; public class Activity extends android.content.ContextWrapper{public Activity(){super(null);}}",
    "android/view/View.java": "package android.view; public class View{android.content.Context c;public View root=this;public View(android.content.Context c){this.c=c;}public android.content.Context getContext(){return c;}public View getRootView(){return root;}}",
    "cat/narezany/margyt/Harness.java": """package cat.narezany.margyt;
import android.app.Activity;import android.content.*;import android.view.View;import java.util.*;
class Harness {
 static class Base { final Map<View,Object> parent = new WeakHashMap<>(); }
 static class Plug extends Base { static final WeakHashMap<Object,Object> shared = new WeakHashMap<>(); final Map<Object,Object> plain = new HashMap<>(); String name = "x"; }
 static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
 public static void main(String[] a) {
  Activity gone = new Activity(), stays = new Activity();
  View decor = new View(new Context()), child = new View(new Context()), wrapped = new View(new ContextWrapper(gone)), other = new View(stays);
  child.root = decor;
  Plug plug = new Plug();
  for (View v : new View[]{decor, child, wrapped, other}) { plug.parent.put(v, v); plug.plain.put(v, v); }
  Plug.shared.put(gone, 1); Plug.shared.put(stays, 1); Plug.shared.put("word", 1);
  check(PluginScreens.forget(plug, gone, decor) == 4, "count");
  check(plug.parent.size() == 1 && plug.parent.containsKey(other), "views of the open screen stay");
  check(Plug.shared.size() == 2 && !Plug.shared.containsKey(gone), "static map");
  check(plug.plain.size() == 4, "ordinary maps are the plugin's own");
  check(PluginScreens.forget(plug, gone, null) == 0, "second pass");
 }
}""",
}


@unittest.skipUnless(shutil.which("javac"), "no javac")
class PluginScreensTests(unittest.TestCase):
    def test_closed_screens_are_let_go(self):
        with tempfile.TemporaryDirectory() as room:
            room = pathlib.Path(room)
            files = dict(SOURCES)
            files["cat/narezany/margyt/PluginScreens.java"] = (ROOT / "inject/java/cat/narezany/margyt/PluginScreens.java").read_text(encoding="utf-8")
            for name, text in files.items():
                path = room / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8")
            subprocess.run(["javac", "-nowarn", "-d", str(room / "out")] + [str(room / n) for n in files], check=True, capture_output=True)
            subprocess.run(["java", "-cp", str(room / "out"), "cat.narezany.margyt.Harness"], check=True)


if __name__ == "__main__":
    unittest.main()
