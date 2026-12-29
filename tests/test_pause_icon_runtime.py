import pathlib
import shutil
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
SOURCES = {
    "android/os/Looper.java": "package android.os; public class Looper{static final Looper L=new Looper();public static Looper myLooper(){return L;}public static Looper getMainLooper(){return L;}}",
    "android/os/SystemClock.java": "package android.os; public class SystemClock{public static long now=1000;public static long uptimeMillis(){return now;}}",
    "android/view/ViewPropertyAnimator.java": "package android.view; public class ViewPropertyAnimator{public void cancel(){}}",
    "android/view/View.java": "package android.view; public class View{public static final int VISIBLE=0,GONE=8;public int seen=GONE;public float alpha=1;public int getVisibility(){return seen;}public void setVisibility(int v){seen=v;}public void setAlpha(float a){alpha=a;}public ViewPropertyAnimator animate(){return new ViewPropertyAnimator();}}",
    "cat/narezany/margyt/Diary.java": "package cat.narezany.margyt; class Diary{static void detail(String s){throw new AssertionError(s);}}",
    "cat/narezany/margyt/NativeRead.java": "package cat.narezany.margyt; class NativeRead{static android.view.View icon=new android.view.View();static String aid=\"1\";static Object get(Object o,String n){return n.equals(\"LLZZLLIL\")?icon:o;}static String aid(Object o){return aid;}}",
    "cat/narezany/margyt/Harness.java": """package cat.narezany.margyt;
import android.os.SystemClock;import android.view.View;
class Harness {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static void tick(String id,long at){SystemClock.now+=300;PauseIcon.playing("p",id,at);}
 public static void main(String[] a){
  View icon=NativeRead.icon;
  tick("1",0);tick("1",300);tick("1",600);icon.seen=View.VISIBLE;tick("1",900);
  check(icon.seen==View.GONE&&icon.alpha==0f,"stuck icon goes while the video runs");
  icon.seen=View.VISIBLE;PauseIcon.stopped();tick("1",900);tick("1",900);tick("1",900);
  check(icon.seen==View.VISIBLE,"a real pause keeps it");
  tick("1",1200);tick("1",1500);check(icon.seen==View.GONE,"gone after resuming");
  icon.seen=View.VISIBLE;tick("2",100);check(icon.seen==View.VISIBLE,"next video needs its own proof");
  NativeRead.aid="3";tick("2",400);tick("2",700);tick("2",1000);check(icon.seen==View.VISIBLE,"another video's cell is left alone");
 }
}""",
}


@unittest.skipUnless(shutil.which("javac"), "no javac")
class PauseIconTests(unittest.TestCase):
    def test_icon_only_stays_while_paused(self):
        with tempfile.TemporaryDirectory() as room:
            room = pathlib.Path(room)
            files = dict(SOURCES)
            files["cat/narezany/margyt/PauseIcon.java"] = (ROOT / "inject/java/cat/narezany/margyt/PauseIcon.java").read_text(encoding="utf-8")
            for name, text in files.items():
                path = room / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(text, encoding="utf-8")
            subprocess.run(["javac", "-nowarn", "-d", str(room / "out")] + [str(room / n) for n in files], check=True)
            subprocess.run(["java", "-cp", str(room / "out"), "cat.narezany.margyt.Harness"], check=True)


if __name__ == "__main__":
    unittest.main()
