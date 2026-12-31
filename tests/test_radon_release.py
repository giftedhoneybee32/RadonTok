"""Regression tests for the RadonTok dashboard, launcher state and obfuscated lists."""
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest


JAVA = Path(__file__).resolve().parents[1] / "inject/java/cat/narezany/margyt"
JDK = shutil.which("javac") and shutil.which("java")


def run_java(source):
    with tempfile.TemporaryDirectory() as work:
        Path(work, "Test.java").write_text(source, encoding="utf-8")
        subprocess.run(["javac", "-encoding", "UTF-8", "Test.java"], cwd=work, check=True)
        subprocess.run(["java", "Test"], cwd=work, check=True)


class RadonRelease(unittest.TestCase):
    def test_retired_settings_have_no_routes(self):
        src = (JAVA / "SettingsActivity.java").read_text(encoding="utf-8")
        for token in ("Mailbox.", "OPEN_PLUGIN", "MargyCode", "Text.BADGES", "giftRow(",
                      "proveRow(", "margyt_prove", "new ThanksSpace("):
            self.assertNotIn(token, src)
        manifest = (Path(__file__).resolve().parents[1] / "margyt/build.py").read_text(encoding="utf-8")
        for token in ("DevLinkActivity", "PluginOpenActivity", "PluginEditorActivity", "StoreActivity"):
            self.assertNotIn(token, manifest)
        self.assertIn("new RadonThanksSpace(", src)

    def test_dashboard_pages_have_routes_and_content(self):
        src = (JAVA / "SettingsActivity.java").read_text(encoding="utf-8")
        shelves = dict(re.findall(r'new Shelf\((\d), "(\w+)"', src))
        ids = set(re.findall(r'new Shelf\(\d, "(\w+)"', src))
        expected = set("""style md3 theme font tongue typing motionblur uimotion
            frames gradient nickfont look account reposts feed video sponsor region burn
            motion downloads backup diagnostics diary update thanks ghost cleanlinks
            streaks notifications applock nofeed radon_visual""".split())
        self.assertEqual(expected, ids)
        groups = re.search(r'int\[\] groups = \{([\d, ]+)};', src).group(1).split(", ")
        self.assertEqual(set(groups), set(shelves))
        self.assertNotIn("hiddenShelf(", src)
        self.assertTrue(set(re.findall(r'openShelf\("(\w+)"', src)) <= ids)
        for key in ("Text.VIDEO", "Text.BACKUP", "Text.DOWNLOADS", "SPONSOR", "GHOST",
                    "CLEAN_LINKS", "BURN", "MOTION", "Text.APPEARANCE", "NO_FEED"):
            self.assertIn("column.addView(section(" + key + "))", src)

    @unittest.skipUnless(JDK, "requires a JDK")
    def test_alias_switch_preserves_at_least_one_launcher_and_repairs_stale_preferences(self):
        src = (JAVA / "Launcher.java").read_text(encoding="utf-8")
        methods = src[src.index("    public static void choose("):src.index("    /** The picture")]
        methods += src[src.index("    private static int indexOf("):src.index("    private static SharedPreferences prefs(")]
        run_java("""
import java.util.*;
class Shots {
    static String ENTRY = "entry", DEFAULT = "default";
    static String[] KEYS = {"amoled", "glass", "classic"};
    static String[] COMPONENTS = {"a", "g", "c"};
}
class ComponentName {
    String name;
    ComponentName(String pkg, String name) {this.name = name;}
}
class PackageManager {
    static int COMPONENT_ENABLED_STATE_DEFAULT=0, COMPONENT_ENABLED_STATE_ENABLED=1,
            COMPONENT_ENABLED_STATE_DISABLED=2, DONT_KILL_APP=1;
    Map<String,Integer> states = new HashMap<>();
    int getComponentEnabledSetting(ComponentName key) {return states.getOrDefault(key.name,0);}
    int visible() {
        int count = states.getOrDefault("default",0)==2 ? 0 : 1;
        for (String id : Shots.COMPONENTS) if (states.getOrDefault(id,0)==1) count++;
        return count;
    }
    void setComponentEnabledSetting(ComponentName key, int value, int flag) {
        states.put(key.name, value);
        if (flag != DONT_KILL_APP || visible()==0) throw new AssertionError();
    }
}
class Context {
    PackageManager pm = new PackageManager();
    PackageManager getPackageManager(){return pm;}
    String getPackageName(){return "sample";}
    Context getSharedPreferences(String store,int flags){return this;}
    Context edit(){return this;}
    Context putString(String key,String value){Test.saved=value; return this;}
    void apply(){}
}
class Diary {static void note(String text){throw new AssertionError(text);}}
class Margy {static String PREFS="settings";}
public class Test {
    static String DEFAULT="", KEY="icon", saved="classic";
    static String chosen(){return saved;}
""" + methods + """
    public static void main(String[] args) {
        Context c = new Context();
        repair(c);
        if (!saved.isEmpty()) throw new AssertionError("fresh install");
        for (String key : new String[]{"glass", "amoled", "classic", "invalid"}) {
            choose(c,key);
            String expected = key.equals("invalid") ? "" : key;
            if (c.pm.visible()!=1 || !expected.equals(saved)) throw new AssertionError(key);
            saved="stale";
            repair(c);
            if (c.pm.visible()!=1 || !expected.equals(saved)) throw new AssertionError("repair");
        }
        c.pm.states.put("default",2);
        repair(c);
        if (c.pm.visible()!=1 || !saved.isEmpty()) throw new AssertionError("missing alias");
    }
}
""")

    @unittest.skipUnless(JDK, "requires a JDK")
    def test_list_rows_without_androidx_does_not_repeat_or_leak_callbacks(self):
        src = (JAVA / "ListRows.java").read_text(encoding="utf-8")
        body = src[src.index("final class ListRows"):].replace("android.view.", "")
        run_java("""
import java.util.*;
class View {
    interface OnLayoutChangeListener {void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob);}
    interface OnAttachStateChangeListener {void onViewAttachedToWindow(View v); void onViewDetachedFromWindow(View v);}
}
class ViewTreeObserver {
    interface OnScrollChangedListener {void onScrollChanged();}
    OnScrollChangedListener listener;
    boolean isAlive(){return true;}
    void addOnScrollChangedListener(OnScrollChangedListener l){listener=l;}
    void removeOnScrollChangedListener(OnScrollChangedListener l){if (l==listener) listener=null;}
}
class ViewGroup extends View {
    List<View> rows=new ArrayList<>();
    ViewTreeObserver tree = new ViewTreeObserver();
    OnAttachStateChangeListener state;
    OnLayoutChangeListener layout;
    void addOnAttachStateChangeListener(OnAttachStateChangeListener l){state=l;}
    boolean isAttachedToWindow(){return true;}
    boolean isShown(){return true;}
    int getChildCount(){return rows.size();}
    View getChildAt(int i){return rows.get(i);}
    void addOnLayoutChangeListener(OnLayoutChangeListener l){layout=l;}
    void removeOnLayoutChangeListener(OnLayoutChangeListener l){if (layout==l) layout=null;}
    ViewTreeObserver getViewTreeObserver(){return tree;}
}
""" + body + """
public class Test {
    public static void main(String[] args) {
        ViewGroup list=new ViewGroup();
        list.rows.add(new View());
        List<View> seen=new ArrayList<>();
        ListRows.watch(list,seen::add);
        View added=new View();
        list.rows.add(added);
        list.tree.listener.onScrollChanged();
        list.layout.onLayoutChange(list,0,0,0,0,0,0,0,0);
        if (seen.size()!=1 || seen.get(0)!=added) throw new AssertionError("duplicate");
        list.rows.remove(added);
        list.tree.listener.onScrollChanged();
        list.rows.add(added);
        list.tree.listener.onScrollChanged();
        if (seen.size()!=2) throw new AssertionError("recycled row");
        list.state.onViewDetachedFromWindow(list);
        if (list.tree.listener!=null || list.layout!=null) throw new AssertionError("stale observer");
        list.state.onViewAttachedToWindow(list);
        if (seen.size()!=2 || list.tree.listener==null) throw new AssertionError("reattach");
    }
}
""")


    @unittest.skipUnless(JDK, "requires a JDK")
    def test_modal_selection_and_button_contrast(self):
        from test_settings_safety_runtime import method
        palette = "\n".join(method("Skin.java", signature) for signature in (
            "    int accentInk()", "    int onAccent()", "    private static double light(",
            "    private static double linear("))
        mix = method("NavBar.java", "    static int mix(")
        run_java("""
class Color {
    static int red(int c) { return c >> 16 & 255; }
    static int green(int c) { return c >> 8 & 255; }
    static int blue(int c) { return c & 255; }
    static int argb(int a,int r,int g,int b) { return a<<24 | r<<16 | g<<8 | b; }
}
class NavBar { """ + mix + """ }
class Accent { static int value; static int colour() { return value; } }
class Test {
    int card;
    boolean dark() { return true; }
""" + palette + """
    static double contrast(int a, int b) {
        double x = light(a) + .05, y = light(b) + .05;
        return Math.max(x/y, y/x);
    }
    public static void main(String[] args) {
        Test skin = new Test();
        for (int card : new int[]{0xff1d2228, 0xff1e293b, 0xff111111, 0xff244561, 0xff251949}) {
            skin.card = card;
            for (int tint : new int[]{0xff3cf6d5, 0xff38bff8, 0xff050505, 0xffbb2626, card}) {
                Accent.value = tint;
                int accent = skin.accentInk();
                if (contrast(accent, card) < 4.5 || contrast(accent, skin.onAccent()) < 4.5)
                    throw new AssertionError("insufficient contrast");
                if (tint == 0xff3cf6d5 && accent != tint) throw new AssertionError("changed Radon accent");
            }
        }
    }
}
""")
