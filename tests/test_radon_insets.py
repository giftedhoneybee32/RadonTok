"""Exercise the actual settings inset listener with Android API 28/29/30 doubles."""
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


@unittest.skipUnless(shutil.which("javac") and shutil.which("java"), "JDK required")
class Insets(unittest.TestCase):
    def test_padding_is_idempotent_and_tracks_rotation_and_keyboard(self):
        source = (Path(__file__).resolve().parents[1] /
                  "inject/java/cat/narezany/margyt/SystemBars.java").read_text(encoding="utf-8")
        methods = source[source.index("    static android.graphics.Rect safe("):
                         source.index("    static boolean is(")]
        harness = """
class android {
    static class os { static class Build { static class VERSION { static int SDK_INT; } } }
    static class graphics {
        static class Rect {
            int left,top,right,bottom;
            void set(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
        }
        static class Insets extends Rect {}
    }
    static class view {
        static class DisplayCutout {
            int getSafeInsetLeft(){return 30;} int getSafeInsetTop(){return 24;}
            int getSafeInsetRight(){return 0;} int getSafeInsetBottom(){return 0;}
        }
        static class WindowInsets {
            static class Type {
                static int systemBars(){return 1;} static int ime(){return 2;}
                static int displayCutout(){return 4;} static int mandatorySystemGestures(){return 8;}
            }
            int ime;
            graphics.Insets getInsets(int mask){
                if(mask!=15)throw new AssertionError("missing inset source");
                graphics.Insets result=new graphics.Insets();
                result.set(0,20,40,Math.max(ime,16));
                return result;
            }
            int getSystemWindowInsetLeft(){return 0;} int getSystemWindowInsetRight(){return 8;}
            int getSystemWindowInsetTop(){return 16;} int getSystemWindowInsetBottom(){return 12;}
            DisplayCutout getDisplayCutout(){return new DisplayCutout();}
            graphics.Insets getMandatorySystemGestureInsets(){return getInsets(15);}
        }
    }
}
class View extends android.graphics.Rect {
    interface Listener { android.view.WindowInsets apply(View v,android.view.WindowInsets i); }
    Listener listener;
    int getPaddingLeft(){return left;} int getPaddingTop(){return top;}
    int getPaddingRight(){return right;} int getPaddingBottom(){return bottom;}
    void setPadding(int l,int t,int r,int b){set(l,t,r,b);}
    void setOnApplyWindowInsetsListener(Listener l){listener=l;}
    void requestApplyInsets(){}
    void check(int l,int t,int r,int b){
        if(left!=l || top!=t || right!=r || bottom!=b)throw new AssertionError("padding");
    }
}
class Run {
""" + methods + """
    public static void main(String[] args) {
        View v=new View();v.setPadding(1,2,3,4);fit(v);
        android.view.WindowInsets i=new android.view.WindowInsets();
        android.os.Build.VERSION.SDK_INT=28;
        v.listener.apply(v,i);v.check(31,26,11,16);
        android.os.Build.VERSION.SDK_INT=29;
        v.listener.apply(v,i);v.check(31,26,11,20);
        android.os.Build.VERSION.SDK_INT=30;
        i.ime=320;
        for(int n=0;n<3;n++)v.listener.apply(v,i);
        v.check(1,22,43,324);
        i.ime=0;v.listener.apply(v,i);v.check(1,22,43,20);
    }
}
"""
        with tempfile.TemporaryDirectory() as work:
            path = Path(work) / "Run.java"
            path.write_text(harness, encoding="utf-8")
            subprocess.run(["javac", "-encoding", "UTF-8", str(path)], check=True)
            subprocess.run(["java", "-cp", work, "Run"], check=True)
