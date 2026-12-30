import os
import re
import unittest

from test_calm_runtime import MOD, run

STUBS = {
    "android/graphics/Canvas.java": "package android.graphics; public class Canvas { public int save() { return 1; } public void restoreToCount(int n) {}"
        " public void translate(float x, float y) {} public void scale(float x, float y) {} public int saveLayerAlpha(float l, float t, float r, float b, int a) { return 1; }"
        " public void drawPath(Path p, Paint q) {} public void drawCircle(float x, float y, float r, Paint p) {} public boolean clipPath(Path p) { return true; }"
        " public void drawRect(float l, float t, float r, float b, Paint p) {} public void rotate(float a) {} }",
    "android/graphics/Rect.java": "package android.graphics; public class Rect { public int left, top, right, bottom; public Rect() {} public Rect(int l, int t, int r, int b) { left = l; top = t; right = r; bottom = b; } public void set(int l, int t, int r, int b) {} }",
    "android/graphics/ColorFilter.java": "package android.graphics; public class ColorFilter {}",
    "android/graphics/PixelFormat.java": "package android.graphics; public class PixelFormat { public static final int TRANSLUCENT = -3; }",
    "android/graphics/Path.java": "package android.graphics; public class Path { public void reset() {} public void rewind() {} public void moveTo(float x, float y) {} public void lineTo(float x, float y) {}"
        " public void quadTo(float a, float b, float x, float y) {} public void cubicTo(float a, float b, float c, float d, float x, float y) {} public void close() {} }",
    "android/graphics/Paint.java": "package android.graphics; public class Paint { public static final int ANTI_ALIAS_FLAG = 1; public Paint(int f) {} public enum Style { STROKE, FILL } public enum Cap { ROUND } public enum Join { ROUND }"
        " public void setStyle(Style s) {} public void setStrokeCap(Cap c) {} public void setStrokeJoin(Join j) {} public void setStrokeWidth(float w) {} public void setColor(int c) {} public void setAlpha(int a) {} }",
    "android/graphics/drawable/Drawable.java": "package android.graphics.drawable; public abstract class Drawable { boolean recording; public abstract void draw(android.graphics.Canvas c);"
        " public void setBounds(int l, int t, int r, int b) {} public boolean getPadding(android.graphics.Rect r) { return false; } public void invalidateSelf() {} public abstract void setAlpha(int a); public abstract void setColorFilter(android.graphics.ColorFilter f); public abstract int getOpacity();"
        " public final void record(android.graphics.Canvas c) { if (recording) throw new IllegalStateException(\"Recording currently in progress\"); recording = true; try { draw(c); } finally { recording = false; } } }",
    "android/graphics/drawable/LayerDrawable.java": "package android.graphics.drawable; public class LayerDrawable extends Drawable { final Drawable[] all; public LayerDrawable(Drawable[] a) { all = a; }"
        " public void draw(android.graphics.Canvas c) { for (Drawable one : all) one.draw(c); } public void setAlpha(int a) {} public void setColorFilter(android.graphics.ColorFilter f) {} public int getOpacity() { return -3; } }",
    "android/view/View.java": "package android.view; import android.graphics.drawable.Drawable; public class View { public android.graphics.Rect clip; public android.graphics.Rect getClipBounds() { return clip; } public Object getParent() { return null; } public int w = 100, h = 40, shown; public ViewGroup root; Drawable back; Object tag; float alpha = 1f, veil = 1f;"
        " public static class Metrics { public float density = 1f; } public static class Res { public Metrics getDisplayMetrics() { return new Metrics(); } } public Res getResources() { return new Res(); }"
        " public Object getTag(int k) { return tag; } public void setTag(int k, Object v) { tag = v; } public Drawable getBackground() { return back; } public void setBackground(Drawable d) { back = d; }"
        " public int getWidth() { return w; } public int getHeight() { return h; } public View getRootView() { return root; } public boolean isAttachedToWindow() { return true; } public boolean isShown() { return true; } public boolean isPressed() { return false; }"
        " public void getLocationOnScreen(int[] a) {} public void getLocationInWindow(int[] a) {} public float getAlpha() { return alpha; } public void setAlpha(float a) { alpha = a; } public float getTransitionAlpha() { return veil; } public void setTransitionAlpha(float a) { veil = a; }"
        " public float getTranslationX() { return 0f; } public float getTranslationY() { return 0f; } public void setTranslationX(float v) {} public void setTranslationY(float v) {} public void setScaleX(float v) {} public void setScaleY(float v) {} public void invalidate() {}"
        " public void draw(android.graphics.Canvas c) { if (back != null) back.record(c); shown++; } }",
    "android/view/ViewGroup.java": "package android.view; import android.graphics.drawable.Drawable; public class ViewGroup extends View { public final java.util.List<Drawable> over = new java.util.ArrayList<>(); public class Overlay { public void add(Drawable d) { if (!over.contains(d)) over.add(d); } public void remove(Drawable d) { over.remove(d); } }"
        " public Overlay getOverlay() { return new Overlay(); } }",
    "android/os/SystemClock.java": "package android.os; public class SystemClock { public static long uptimeMillis() { return 1L; } }",
    "android/os/Build.java": "package android.os; public class Build { public static class VERSION { public static final int SDK_INT = 34; } }",
    "cat/narezany/margyt/Md3.java": "package cat.narezany.margyt; final class Md3 { static int behind(android.view.View v) { return 0; } }",
    "cat/narezany/margyt/NavBar.java": "package cat.narezany.margyt; final class NavBar { static float bright(int c) { return 0f; } }",
    "cat/narezany/margyt/InkTok.java": "package cat.narezany.margyt; final class InkTok { static int surface() { return 0; } }",
    "cat/narezany/margyt/InkTab.java": "package cat.narezany.margyt; abstract class InkTab extends android.graphics.drawable.Drawable {}",
    "cat/narezany/margyt/UiMotion.java": "package cat.narezany.margyt; final class UiMotion { static int strength() { return 1; } }",
    "cat/narezany/margyt/InkGoo.java": "package cat.narezany.margyt; final class InkGoo { static float ease(float s) { return s; } void clear() {} void box(float a, float b, float c, float d, float e, float f) {} void ball(float a, float b, float c, float d) {}"
        " boolean trace(android.graphics.Path p, float s) { return false; } void low(android.graphics.Path p, float a, float b, float c, float d) {} }",
    "cat/narezany/margyt/Ink.java": "package cat.narezany.margyt; final class Ink { static final java.util.List<Loop> loops = new java.util.ArrayList<>(); static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); } static float mix(float a, float b, float t) { return a + (b - a) * t; }"
        " static boolean light() { return false; } static boolean dark() { return true; } static int hush() { return 0; } static int wire() { return 0; } static int rim() { return 0; } static int tint(float a, float b) { return 0; }"
        " static final class Spring { float x, to, v, k, c; Spring(float x, float k, float c) { this.x = to = x; } void step(float dt) { x = to; } boolean still(float e) { return true; } }"
        " abstract static class Loop { abstract boolean step(float dt); boolean on; void wake() { if (!loops.contains(this)) loops.add(this); } } static void run() { for (Loop one : new java.util.ArrayList<>(loops)) if (!one.step(.6f)) loops.remove(one); } }",
}

MAIN = """package cat.narezany.margyt;
public class Run {
    static void frame(android.view.ViewGroup root, android.view.View view) {
        android.graphics.Canvas canvas = new android.graphics.Canvas();
        view.draw(canvas);
        for (android.graphics.drawable.Drawable one : new java.util.ArrayList<>(root.over)) one.draw(canvas);
    }
    static void settle() { for (int i = 0; i < 9; i++) Ink.run(); }
    public static void main(String[] args) {
        android.view.ViewGroup root = new android.view.ViewGroup();
        root.w = 100;
        root.root = root;
        android.view.View view = new android.view.View();
        view.root = root;
        InkPress.down(view, 5f, 5f);
        Ink.run();
        frame(root, view);
        System.out.println("wide_over " + root.over.size());
        InkPress.up(true);
        settle();
        frame(root, view);
        System.out.println("left_behind " + (view.getBackground() instanceof InkPress));
        root.w = 400;
        view.shown = 0;
        InkPress.down(view, 5f, 5f);
        Ink.run();
        String fell = "none";
        try { frame(root, view); } catch (IllegalStateException error) { fell = error.getMessage().replace(' ', '_'); }
        System.out.println("fell " + fell);
        System.out.println("narrow_over " + root.over.size());
        System.out.println("shown " + view.shown);
        InkPress.up(false);
        settle();
        System.out.println("after_over " + root.over.size());
        System.out.println("veil " + view.getTransitionAlpha());
        view.setBackground((InkPress) view.getTag(0));
        InkPress.down(view, 5f, 5f);
        Ink.run();
        view.setBackground((InkPress) view.getTag(0));
        fell = "none";
        try { frame(root, view); } catch (IllegalStateException error) { fell = error.getMessage().replace(' ', '_'); }
        System.out.println("guard " + fell);
        InkPress.up(false);
        android.view.View hidden = new android.view.View();
        hidden.root = root;
        hidden.clip = %s;
        int over = root.over.size();
        InkPress.down(hidden, 5f, 5f);
        System.out.println("hidden_tab " + (root.over.size() - over) + "," + (hidden.getTransitionAlpha() == 1f));
        android.view.View whole = new android.view.View();
        whole.root = root;
        whole.clip = new android.graphics.Rect(0, 0, 100, 40);
        InkPress.down(whole, 5f, 5f);
        System.out.println("clipped_to_itself " + (root.over.size() - over));
    }
}
"""


class PressTest(unittest.TestCase):
    def test_a_button_that_grew_narrow_does_not_draw_itself(self):
        files = dict(STUBS)
        with open(os.path.join(MOD, "InkPress.java"), encoding="utf-8") as handle:
            files["cat/narezany/margyt/InkPress.java"] = handle.read()
        with open(os.path.join(MOD, "NavBar.java"), encoding="utf-8") as handle:
            nothing = re.search(r"NOTHING = (new android\.graphics\.Rect\([^)]*\));", handle.read()).group(1)
        files["cat/narezany/margyt/Run.java"] = MAIN.replace("hidden.clip = %s;", "hidden.clip = " + nothing + ";")
        got = run(files, "Run")
        print(got)
        self.assertEqual("none", got["fell"])
        self.assertEqual("none", got["guard"])
        self.assertEqual("1", got["narrow_over"])
        self.assertEqual("2", got["shown"])
        self.assertEqual("0", got["after_over"])
        self.assertEqual("1.0", got["veil"])
        self.assertEqual("0,true", got["hidden_tab"])
        self.assertEqual("1", got["clipped_to_itself"])


if __name__ == "__main__":
    unittest.main()
