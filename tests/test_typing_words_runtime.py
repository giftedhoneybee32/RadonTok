import os
import re
import subprocess
import tempfile
import unittest

from test_calm_runtime import HOME, MOD

HERE = os.path.join(MOD, "textanim")

STUBS = {
    "android/text/NoCopySpan": "public interface NoCopySpan {}",
    "android/text/style/UpdateAppearance": "public interface UpdateAppearance {}",
    "android/text/style/CharacterStyle": "public abstract class CharacterStyle { public abstract void updateDrawState(android.text.TextPaint p); }",
    "android/text/style/ReplacementSpan": "public abstract class ReplacementSpan extends CharacterStyle { public void updateDrawState(android.text.TextPaint p) {} }",
    "android/text/style/UnderlineSpan": "public class UnderlineSpan extends CharacterStyle { public void updateDrawState(android.text.TextPaint p) {} }",
    "android/text/Spanned": "public interface Spanned extends CharSequence { int SPAN_EXCLUSIVE_EXCLUSIVE = 33; <T> T[] getSpans(int a, int b, Class<T> c); int getSpanStart(Object o); int getSpanEnd(Object o); int nextSpanTransition(int a, int b, Class c); }",
    "android/text/Spannable": "public interface Spannable extends Spanned { void setSpan(Object o, int a, int b, int f); void removeSpan(Object o); }",
    "android/text/Editable": "public interface Editable extends Spannable {}",
    "android/text/TextWatcher": "public interface TextWatcher extends NoCopySpan { void beforeTextChanged(CharSequence s, int a, int c, int n); void onTextChanged(CharSequence s, int a, int b, int c); void afterTextChanged(Editable e); }",
    "android/text/TextPaint": "public class TextPaint extends android.graphics.Paint { public TextPaint() {} public TextPaint(int f) {} public void set(TextPaint p) { super.set(p); } }",
    "android/graphics/Paint": """public class Paint { public static final int ANTI_ALIAS_FLAG = 1; public int color = 0xFF000000; public Object filter; public Paint() {} public Paint(int f) {} public void setStyle(Style s) {} public void setStrokeJoin(Join j) {} public void setStrokeWidth(float w) {}
        public enum Style { FILL, FILL_AND_STROKE } public enum Join { ROUND }
        public void set(Paint p) { color = p.color; filter = p.filter; } public void setColor(int c) { color = c; } public int getColor() { return color; } public int getAlpha() { return color >>> 24; }
        public void setAlpha(int a) { color = color & 0xFFFFFF | a << 24; } public float getTextSize() { return 10; } public Object setColorFilter(ColorFilter f) { return filter = f; }
        public float measureText(CharSequence s, int a, int b) { return (b - a) * 10; } public float measureText(String s, int a, int b) { return (b - a) * 10; } public Shader getShader() { return null; } public Shader setShader(Shader s) { return s; } }""",
    "android/graphics/ColorFilter": "public class ColorFilter {}",
    "android/graphics/Shader": "public class Shader {}",
    "android/graphics/PorterDuff": "public class PorterDuff { public enum Mode { SRC } }",
    "android/graphics/PorterDuffColorFilter": "public class PorterDuffColorFilter extends ColorFilter { public PorterDuffColorFilter(int c, PorterDuff.Mode m) {} }",
    "android/graphics/drawable/Drawable": "public abstract class Drawable { public void setBounds(int a, int b, int c, int d) {} }",
    "android/graphics/Canvas": """public class Canvas { public java.util.List<Object[]> drawn = new java.util.ArrayList<>(); float x, y; java.util.ArrayDeque<float[]> kept = new java.util.ArrayDeque<>();
        public int save() { kept.push(new float[] {x, y}); return kept.size(); } public void restoreToCount(int n) { while (kept.size() >= n) { float[] k = kept.pop(); x = k[0]; y = k[1]; } }
        public void translate(float a, float b) { x += a; y += b; } public boolean clipRect(int a, int b, int c, int d) { return true; } public void rotate(float a, float b, float c) {} public void scale(float a, float b, float c, float d) {}
        public void drawText(CharSequence s, int a, int b, float px, float py, Paint p) { for (int i = a; i < b; i++) drawn.add(new Object[] {i, px + x + (i - a) * 10, py + y, p.filter == null && p.getAlpha() > 0}); } }""",
    "android/view/View": "public class View { public java.util.List<Runnable> later = new java.util.ArrayList<>(); public boolean post(Runnable r) { later.add(r); return true; } public void postOnAnimation(Runnable r) { later.add(r); } public boolean removeCallbacks(Runnable r) { return true; } public void invalidate() {} public void postInvalidateOnAnimation() {} public void postInvalidateDelayed(long l) {} public boolean isAttachedToWindow() { return true; } public boolean isShown() { return true; } public boolean isFocused() { return true; } public int getWidth() { return 100; } public int getHeight() { return 100; } public int getScrollX() { return 0; } public int getScrollY() { return 0; } public ViewOverlay getOverlay() { return new ViewOverlay(); } public boolean performHapticFeedback(int i) { return true; } public android.content.res.Resources getResources() { return new android.content.res.Resources(); } public void getLocationInWindow(int[] a) {} }",
    "android/view/ViewOverlay": "public class ViewOverlay { public void add(android.graphics.drawable.Drawable d) {} public void remove(android.graphics.drawable.Drawable d) {} }",
    "android/content/res/Resources": "public class Resources { public android.util.DisplayMetrics getDisplayMetrics() { return new android.util.DisplayMetrics(); } }",
    "android/util/DisplayMetrics": "public class DisplayMetrics { public float density = 1f; }",
    "android/view/animation/AnimationUtils": "public class AnimationUtils { public static long now = 1000; public static long currentAnimationTimeMillis() { return now; } }",
    "android/widget/TextView": "public class TextView extends android.view.View {}",
    "android/widget/EditText": """public class EditText extends TextView { public Object layout; public android.text.Editable text; public Object watcher; public android.text.Editable getText() { return text; } public android.text.Layout getLayout() { return (android.text.Layout) layout; }
        public void addTextChangedListener(android.text.TextWatcher w) { watcher = w; } public void removeTextChangedListener(android.text.TextWatcher w) {} public boolean isCursorVisible() { return true; } public void setCursorVisible(boolean b) {} public int getCompoundPaddingLeft() { return 0; } public int getTotalPaddingTop() { return 0; } public int getExtendedPaddingTop() { return 0; }
        public android.text.TextPaint getPaint() { return new android.text.TextPaint(); } public int getCurrentTextColor() { return 0xFF000000; } public int getSelectionStart() { return text.length(); } public int getSelectionEnd() { return text.length(); } public int length() { return text.length(); } }""",
    "android/text/Layout": """public class Layout { final CharSequence text; final int wide; int[] line; float[] x;
        public Layout(Spanned text, int wide) { this.text = text; this.wide = wide; int n = text.length(); line = new int[n + 1]; x = new float[n + 1]; int row = 0, start = 0;
            for (int i = 0; i < n; ) { int end = i; if (text.charAt(i) == ' ') end = i + 1; else while (end < n && text.charAt(end) != ' ' && (end == i || text.getSpans(end - 1, end + 1, android.text.style.ReplacementSpan.class).length == 0)) end++;
                if (text.charAt(i) != ' ' && i > start && end - start > wide) { row++; start = i; } for (int k = i; k < end; k++) { line[k] = row; x[k] = (k - start) * 10; } i = end; }
            line[n] = row; x[n] = n == 0 ? 0 : x[n - 1] + 10; }
        public CharSequence getText() { return text; } public int getLineForOffset(int o) { return line[o]; } public float getPrimaryHorizontal(int o) { return x[o]; } public int getLineBaseline(int l) { return l * 20 + 15; } public int getLineTop(int l) { return l * 20; } public int getLineBottom(int l) { return l * 20 + 20; } public boolean isRtlCharAt(int o) { return false; }
        public int getLineForVertical(int y) { return Math.max(0, Math.min(line[text.length()], y / 20)); } public int getLineStart(int l) { for (int i = 0; i < line.length; i++) if (line[i] == l) return i; return 0; } public int getLineEnd(int l) { for (int i = line.length - 1; i >= 0; i--) if (line[i] == l) return Math.min(text.length(), i + 1); return 0; } }""",
}

MATES = {
    "Main": "public class Main { public boolean sendSparksEnabled() { return false; } boolean sendGuessEnabled() { return false; } Config configFor(EditText v) { return new Config(); } int accentColor() { return 0; } float[] takeSendPoint() { return null; }"
            " int getSendShape() { return 0; } int getSendSwirl() { return 0; } int getSendDir() { return 0; } int getSendMotion() { return 0; } int getSendDuration() { return 0; } int getSendArc() { return 0; } int getSendWave() { return 0; } int getSendPreset() { return 0; } int getSendPalette() { return 0; } int getSendAmount() { return 0; } int getSendSpeed() { return 0; } int getSendMorph() { return 0; } }",
    "Config": "public class Config { static final int DIR_RANDOM = 9, TILT_RIGHT = 1, TILT_ALTERNATE = 2, TILT_RANDOM = 3, GLOW_ACCENT = 5, STYLE_FALL = 1, STYLE_SAND = 2, STYLE_SMOKE = 3; boolean caret, ghosts, particles, haptic, selEffect, glow = true, aura, gradientText, slide = true, blur, blurErase, scale; int style, stagger = 0, duration = 400, glowMs = 600, jitter, slideDir, tiltDir, easing, glowMode, pivot, tilt, shake, squash, fadeStart = 30, blurEnd = 50, blurMode; float slideDp = 0f, blurDp;"
              " int getCaretColor(int a, int b) { return 0; } int getGlowColor(long n, int o, int a, int c) { return 0xFFFF0000; } }",
    "Caret": "class Caret { static final long NEXT_FRAME = -1; void reset() {} long draw(EditText v, Canvas c, Config g, int i, boolean f, long n) { return 0; } long drawSelection(EditText v, Canvas c, Config g, int i, boolean f, long n) { return 0; } void typed(CharSequence s, int a, int b, long n) {} void erased(long n) {} void wake(long n) {} }",
    "Particles": "class Particles { static final int SEND_CLASSIC = 0, SEND_FIREWORK = 1, SEND_CONFETTI = 2; void clear() {} void setSendOptions(int a, int b, int c) {} void setSendMotion(int a, int b, int c, int d) {} boolean burstSend(EditText v, Config c, java.util.ArrayList<Ghost> g, float x, float y, int a, int b, int e, int f) { return false; } boolean burst(EditText v, Config c, java.util.ArrayList<Ghost> g) { return false; } }",
    "ParticleLayer": "class ParticleLayer { ParticleLayer(Particles p) {} void attach(EditText v) {} void detach() {} }",
    "CaretOverlay": "class CaretOverlay extends android.graphics.drawable.Drawable { CaretOverlay(InputTracker t, EditText v) {} }",
    "Ghosts": "class Ghosts { static final int LIMIT = 120; void add(Ghost g, long n) {} void clear() {} boolean draw(EditText v, Canvas c, Config g, long n) { return false; } }",
    "Ghost": "class Ghost { boolean emoji; int offset, fadeMs; Ghost(int o, String t, float x, float b, float w, boolean e) { offset = o; emoji = e; } }",
    "Motion": "class Motion { static float clamp(float v) { return Math.max(0, Math.min(1, v)); } static void slide(Canvas c, int d, float x) {} static void transform(Canvas c, Config g, float x, float y, float t) {} static int mixColors(int a, int b, float r) { return 0xFF000000 | a; }"
              " static void drawBlurred(Canvas c, Paint p, Paint q, CharSequence s, int a, int b, float x, float y, float m, float r, int l, int o) {} }",
    "Easing": "class Easing { static float apply(int k, float t) { return t; } static float smooth(float t) { return t; } }",
}

WORDS = """package cat.narezany.margyt.textanim;
import android.text.*; import android.text.style.*; import android.widget.*; import android.graphics.*; import android.view.animation.AnimationUtils; import java.util.*;
public class Run {
    static class Words implements Editable {
        StringBuilder own = new StringBuilder(); LinkedHashMap<Object, int[]> spans = new LinkedHashMap<>();
        public int length() { return own.length(); } public char charAt(int i) { return own.charAt(i); } public CharSequence subSequence(int a, int b) { return own.substring(a, b); } public String toString() { return own.toString(); }
        @SuppressWarnings("unchecked") public <T> T[] getSpans(int a, int b, Class<T> c) { ArrayList<Object> out = new ArrayList<>(); for (Map.Entry<Object, int[]> e : spans.entrySet()) if (c.isInstance(e.getKey()) && e.getValue()[0] < b && e.getValue()[1] > a) out.add(e.getKey()); return out.toArray((T[]) java.lang.reflect.Array.newInstance(c, 0)); }
        public int getSpanStart(Object o) { return spans.containsKey(o) ? spans.get(o)[0] : -1; } public int getSpanEnd(Object o) { return spans.containsKey(o) ? spans.get(o)[1] : -1; }
        public int nextSpanTransition(int a, int b, Class c) { int best = b; for (Map.Entry<Object, int[]> e : spans.entrySet()) if (c.isInstance(e.getKey())) for (int v : e.getValue()) if (v > a && v < best) best = v; return best; }
        public void setSpan(Object o, int a, int b, int f) { if (a < 0 || b > length() || a > b) throw new IndexOutOfBoundsException(a + ".." + b + " of " + length()); spans.put(o, new int[] {a, b}); } public void removeSpan(Object o) { spans.remove(o); }
    }
    static EditText view = new EditText(); static Words text = new Words(); static int wide = 10;
    static void change(int a, int b, String with) {
        TextWatcher w = (TextWatcher) view.watcher;
        w.beforeTextChanged(text, a, b - a, with.length());
        text.own.replace(a, b, with);
        int put = with.length(), delta = put - (b - a);
        for (Iterator<Map.Entry<Object, int[]>> it = text.spans.entrySet().iterator(); it.hasNext(); ) {
            int[] s = it.next().getValue();
            if (b > a && s[0] >= a && s[1] <= b && (put == 0 || s[0] > a || s[1] < b)) { it.remove(); continue; }
            if (s[0] >= b && (b > a || s[0] >= a)) s[0] += delta; else if (s[0] > a) s[0] = a + put;
            if (s[1] >= b && (b > a || s[1] > a)) s[1] += delta; else if (s[1] > a) s[1] = a;
        }
        view.layout = new Layout(text, wide);
        w.onTextChanged(text, a, b - a, put);
        w.afterTextChanged(text);
    }
    static float[] wordAt; static int bad, frames;
    static float[][] frame(InputTracker t) {
        AnimationUtils.now += 16;
        List<Runnable> todo = new ArrayList<>(view.later); view.later.clear(); for (Runnable r : todo) r.run();
        Canvas canvas = new Canvas();
        Layout layout = view.getLayout();
        int[] seen = new int[text.length()]; float[][] at = new float[text.length()][];
        for (int i = 0; i < text.length(); i++) {
            TextPaint p = new TextPaint(); for (CharacterStyle s : text.getSpans(i, i + 1, CharacterStyle.class)) s.updateDrawState(p);
            if (p.filter == null) { seen[i]++; at[i] = new float[] {layout.getPrimaryHorizontal(i), layout.getLineBaseline(layout.getLineForOffset(i))}; }
        }
        t.drawOverlay(view, canvas);
        for (Object[] d : canvas.drawn) { int i = (Integer) d[0]; if (!(Boolean) d[3]) { bad++; System.out.println("bad clear " + i); } seen[i]++; at[i] = new float[] {(Float) d[1], (Float) d[2]}; }
        for (int i = 0; i < seen.length; i++) if (seen[i] != 1) { bad++; if (bad < 6) System.out.println("bad '" + text + "' letter " + i + " drawn " + seen[i]); }
        frames++;
        return at;
    }
    static void type(InputTracker t, String all, boolean composing, int gap) {
        int from = text.length();
        for (int i = 0; i < all.length(); i++) {
            char c = all.charAt(i);
            if (composing && c != ' ') change(from, text.length(), text.own.substring(from) + c); else { change(text.length(), text.length(), "" + c); if (c == ' ') from = text.length(); }
            int line = view.getLayout().getLineForOffset(from < text.length() ? from : text.length()), last = view.getLayout().getLineForOffset(text.length());
            float[][] at = frame(t);
            if (from < text.length()) {
                boolean whole = true; for (int k = from; k < text.length(); k++) whole &= view.getLayout().getLineForOffset(k) == line;
                System.out.println("key " + c + " line " + line + " whole " + whole + " x " + Math.round(at[from][0]) + " y " + Math.round(at[from][1]) + " glide " + t.glide.running());
            }
            for (int k = 1; k < gap; k++) frame(t);
        }
    }
    public static void main(String[] args) {
        for (boolean composing : new boolean[] {true, false}) {
            view = new EditText(); text = new Words(); view.text = text; view.layout = new Layout(text, wide);
            InputTracker t = new InputTracker(new Main(), view);
            System.out.println("mode " + composing);
            type(t, "abcd efghijk lm", composing, 5);
            System.out.println("settling");
            for (int i = 0; i < 100; i++) frame(t);
            System.out.println("left " + text.spans.size() + " active " + t.active.size());
            change(text.length() - 3, text.length(), ""); for (int i = 0; i < 40; i++) frame(t);
            change(9, 12, ""); float[][] at = frame(t); System.out.println("back x " + Math.round(at[5][0]) + " y " + Math.round(at[5][1]) + " glide " + t.glide.running());
            for (int i = 0; i < 40; i++) at = frame(t);
            System.out.println("home x " + Math.round(at[5][0]) + " y " + Math.round(at[5][1]) + " left " + text.spans.size());
            type(t, "zz", composing, 1); change(0, text.length(), ""); for (int i = 0; i < 5; i++) frame(t); System.out.println("sent " + text.spans.size() + " active " + t.active.size());
            t.dispose();
        }
        System.out.println("bad " + bad + " frames " + frames);
    }
}
"""


class Words(unittest.TestCase):
    def test_word_goes_to_the_next_line_in_one_piece(self):
        with tempfile.TemporaryDirectory() as root:
            files = []

            def put(name, text):
                path = os.path.join(root, "src", name + ".java")
                os.makedirs(os.path.dirname(path), exist_ok=True)
                with open(path, "w", encoding="utf-8") as handle:
                    handle.write(text)
                files.append(path)

            for name, body in STUBS.items():
                put(name, "package %s;\n%s\n" % (os.path.dirname(name).replace("/", "."), body))
            for name, body in MATES.items():
                put("cat/narezany/margyt/textanim/" + name, "package cat.narezany.margyt.textanim;\nimport android.widget.*; import android.graphics.*;\n" + body)
            for name in ("InputTracker", "AnimatedSpan", "Glide", "Clusters"):
                with open(os.path.join(HERE, name + ".java"), encoding="utf-8") as handle:
                    text = handle.read()
                known = {one.replace("/", ".") for one in STUBS}
                text = "\n".join(line for line in text.split("\n") if not re.match(r"import (?:static )?android\.", line) or line[7:].rstrip(";") in known)
                text = text.replace("HapticFeedbackConstants.KEYBOARD_TAP", "3").replace("new LinearGradient(x, top, x + w, bottom, 0xFFFE2C55, 0xFF25F4EE, Shader.TileMode.CLAMP)", "null")
                put("cat/narezany/margyt/textanim/" + name, text)
            put("cat/narezany/margyt/textanim/Run", WORDS)
            built = subprocess.run(["javac", "-nowarn", "-d", root] + files, capture_output=True, text=True)
            self.assertEqual(0, built.returncode, built.stderr[:3000])
            ran = subprocess.run(["java", "-Xmx200m", "-cp", root, "cat.narezany.margyt.textanim.Run"], capture_output=True, text=True)
            self.assertEqual(0, ran.returncode, ran.stderr[:2000])
            out = ran.stdout
        if os.environ.get("SHOW"):
            print(out)
        self.assertRegex(out, r"bad 0 frames \d+")
        self.assertNotIn("whole false", out)
        for part in out.split("mode ")[1:]:
            keys = re.findall(r"key (\w) line (\d) whole true x (\d+) y (\d+) glide (\w+)", part)
            turn = next(i for i, one in enumerate(keys) if one[1] == "1")
            self.assertEqual("j", keys[turn][0])
            self.assertEqual("true", keys[turn][4])
            self.assertGreater(int(keys[turn][2]), 25)
            self.assertLess(int(keys[turn][3]), 30)
            self.assertIn("left 0 active 0", part)
            self.assertRegex(part, r"home x 50 y 15 left 0")
            self.assertIn("sent 0 active 0", part)

    def test_letters_never_split_the_line(self):
        for name in ("AnimatedSpan.java", "Glide.java"):
            with open(os.path.join(HERE, name), encoding="utf-8") as handle:
                text = handle.read()
            self.assertNotIn("extends ReplacementSpan", text)
            self.assertNotIn("extends MetricAffectingSpan", text)
        with open(os.path.join(HERE, "AnimatedSpan.java"), encoding="utf-8") as handle:
            self.assertIn("extends Glide.Hidden", handle.read())


if __name__ == "__main__":
    unittest.main()
