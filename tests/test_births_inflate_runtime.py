import os
import unittest

from test_calm_runtime import MOD, run

STUBS = {
    "org/xmlpull/v1/XmlPullParser.java": "package org.xmlpull.v1; public interface XmlPullParser {}",
    "android/content/Context.java": "package android.content; public class Context {}",
    "android/view/LayoutInflater.java": "package android.view; public class LayoutInflater { public View inflate(org.xmlpull.v1.XmlPullParser p, ViewGroup r, boolean a) { return null; } }",
    "android/view/View.java": "package android.view; import java.util.*; public class View { public interface OnAttachStateChangeListener { void onViewAttachedToWindow(View v); void onViewDetachedFromWindow(View v); }"
        " public int id; public ViewGroup up; public boolean on; final Map<Integer, Object> tags = new HashMap<>(); public final List<OnAttachStateChangeListener> ears = new ArrayList<>(); public View(int i) { id = i; }"
        " public int getId() { return id; } public android.content.Context getContext() { return null; } public Object getTag(int k) { return tags.get(k); } public void setTag(int k, Object v) { tags.put(k, v); }"
        " public void addOnAttachStateChangeListener(OnAttachStateChangeListener l) { ears.add(l); } public boolean isAttachedToWindow() { return on; } public void attach() { on = true; for (OnAttachStateChangeListener l : ears) l.onViewAttachedToWindow(this); } }",
    "android/view/ViewGroup.java": "package android.view; import java.util.*; public class ViewGroup extends View { public final List<View> kids = new ArrayList<>(); public ViewGroup(int i) { super(i); } public ViewGroup add(View v) { kids.add(v); v.up = this; return this; }"
        " public int getChildCount() { return kids.size(); } public View getChildAt(int i) { return kids.get(i); } public void attach() { super.attach(); for (View v : kids) v.attach(); } }",
    "cat/narezany/margyt/Diary.java": "package cat.narezany.margyt; final class Diary { static void detail(String s) { throw new RuntimeException(s); } static void note(String s) { throw new RuntimeException(s); } }",
    "cat/narezany/margyt/Version.java": "package cat.narezany.margyt; final class Version { static final boolean LITE = Boolean.getBoolean(\"lite\"), DIAG = Boolean.parseBoolean(\"true\"); }",
    "cat/narezany/margyt/InkTok.java": "package cat.narezany.margyt; final class InkTok { static android.view.View parent(android.view.View v) { return v.up; } static boolean on = true; static final java.util.List<Integer> came = new java.util.ArrayList<>(); static boolean wanted() { return on; } static boolean known(android.content.Context c, int id) { return id == 0x7f000001 || id == 0x7f000002; } static void arrived(android.view.View v) { came.add(v.getId() & 0xff); } }",
    "cat/narezany/margyt/Lsp.java": "package cat.narezany.margyt; final class Lsp { static Callback held; static final class Frame { Object[] args; Object extra; Object result; Object getResult() { return result; } } abstract static class Callback { void beforeCall(Frame f) throws Throwable {} void afterCall(Frame f) throws Throwable {} } static boolean hook(java.lang.reflect.Member m, Callback c) { held = c; return true; } }",
}

MAIN = """package cat.narezany.margyt;
import android.view.*;
public class Run {
    static View inflate(View made, ViewGroup parent, boolean attach) throws Throwable {
        Lsp.Frame f = new Lsp.Frame();
        f.args = new Object[] {null, parent, attach};
        Lsp.held.beforeCall(f);
        if (attach && parent != null) { parent.add(made); f.result = parent; } else f.result = made;
        Lsp.held.afterCall(f);
        return (View) f.result;
    }
    public static void main(String[] args) throws Throwable {
        Births.arm();
        System.out.println("armed " + Births.armed());
        ViewGroup sheet = new ViewGroup(0x7f000001);
        sheet.add(new ViewGroup(5).add(new View(0x7f000002))).add(new View(0x7f000009));
        inflate(sheet, null, false);
        System.out.println("before " + InkTok.came.size());
        sheet.attach();
        System.out.println("came " + InkTok.came.toString().replace(" ", ""));
        View inner = new View(0x7f000002);
        inflate(inner, sheet, true);
        System.out.println("only_new " + Births.caught);
        inner.attach();
        inflate(sheet, null, false);
        System.out.println("once " + Births.caught + "," + inner.ears.size());
        sheet.attach();
        System.out.println("again " + InkTok.came.size());
        InkTok.on = false;
        ViewGroup other = new ViewGroup(0x7f000001);
        inflate(other, null, false);
        System.out.println("off " + Births.marked(other));
        InkTok.on = true;
        View live = new View(0x7f000001);
        live.attach();
        int had = InkTok.came.size();
        Births.mark(live);
        System.out.println("live " + (InkTok.came.size() - had));
        ViewGroup made = new ViewGroup(0x7f000001);
        made.add(new View(0x7f000002));
        int before = Births.caught;
        Births.handed(made);
        Births.handed(made);
        System.out.println("handed_twice " + (Births.caught - before));
        made.add(new View(0x7f000002));
        Births.handed(made);
        System.out.println("only_the_new_child " + (Births.caught - before));
        ViewGroup early = new ViewGroup(5);
        early.add(new View(0x7f000002));
        Births.ready(early);
        Births.ready(early);
        System.out.println("early " + (Births.caught - before) + "," + Births.late);
        View renamed = new View(5);
        early.add(renamed);
        Births.handed(early);
        renamed.id = 0x7f000001;
        Births.again(early);
        System.out.println("named_later " + (Births.caught - before));
    }
}
"""


class BirthsInflateTest(unittest.TestCase):
    def test_every_view_is_looked_at_once_when_it_is_born(self):
        files = dict(STUBS)
        with open(os.path.join(MOD, "Births.java"), encoding="utf-8") as handle:
            files["cat/narezany/margyt/Births.java"] = handle.read()
        files["cat/narezany/margyt/Run.java"] = MAIN
        got = run(files, "Run")
        print(got)
        self.assertEqual({"armed": "true", "before": "0", "came": "[1,2]", "only_new": "3", "once": "3,1", "again": "6", "off": "false", "live": "1",
                          "handed_twice": "2", "only_the_new_child": "3", "early": "4,1", "named_later": "5"}, got)


if __name__ == "__main__":
    unittest.main()
