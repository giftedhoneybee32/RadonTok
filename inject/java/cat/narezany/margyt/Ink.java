package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

final class Ink {

    static final int BLACK = 0xFF000000, HOT = 0xFFF2745F, ON_HOT = 0xFF2A0903;
    private static final int DRESSED = 0x7e0c0801;
    private static final String GLYPHS = "account_circle=e853;add=e145;animation=e71c;arrow_back=e5c4;arrow_forward=e5c8;article=ef42;backspace=e14a;badge=ea67;block=e033;bolt=ea0b;bookmark=e866;bug_report=e868;celebration=ea65;chat=e0b7;chat_bubble=e0ca;check=e5ca;check_circle=e86c;chess=f25e;chevron_right=e409;close=e14c;code=e86f;content_copy=e14d;contrast=eb37;delete=e872;download=e171;edit=e150;expand_more=e5cf;extension=e87b;eye_closed=e8f5;eye_open=e417;fast_forward=e01f;fast_rewind=e020;favorite=e87d;favorite_border=e87d;favorite_fill=e87d;fingerprint=e90d;flag=e153;flare=e3e4;folder_open=e2c8;font_download=e167;forum=e0bf;fullscreen=e5d0;gradient=e3e9;group=e7ef;group_add=e7f0;hd=e052;history=e28e;home=e88a;image=e251;inbox=e156;info=e88e;key=e73c;language=e894;library_music=e030;link=e157;lock=e88d;logout=e9ba;lyrics=ec0b;mail=e0be;mic=e029;movie=e02c;music_note=e3a1;nights_stay=e1f9;notifications=e7f4;notifications_off=e7f6;open_with=e89f;palette=e3b7;pause=e034;person=e7fd;person_add=e7fe;place=e0c8;play_arrow=e037;play_circle=e038;public=e80b;queue_music=e03d;redeem=e8b1;redeem_fill=e8b1;repeat=e040;restore=e8ba;schedule=e192;school=e80c;sd=e9dd;search=e8b6;send=e163;settings=e8b8;share=e80d;shuffle=e043;skip_next=e044;skip_previous=e045;speed=e9e4;star=e838;storefront=ea12;swap_vert=e0c3;sync=e627;tag=e9ef;text_fields=e262;timeline=e922;timer=e425;toll=e8e0;touch_app=e913;trending_down=e8e3;tune=e429;update=e923;upload=e2c6;verified=e031;vibration=e62d;videocam=e04b;view_compact=e42b;visibility=e417;visibility_off=e8f5;volume_up=e050;wallpaper=e1bc";

    private Ink() {}

    static android.app.Activity activity(Context context) {
        for (int i = 0; i < 8 && context != null; i++) {
            if (context instanceof android.app.Activity) return (android.app.Activity) context;
            context = context instanceof android.content.ContextWrapper ? ((android.content.ContextWrapper) context).getBaseContext() : null;
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    static void bars(android.view.Window window) {
        if (window == null || android.os.Build.VERSION.SDK_INT < 26) return;
        android.view.View decor = window.getDecorView();
        int was = decor.getSystemUiVisibility() & ~(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        if (light()) was |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (NavBar.bright(page()) > .5f) was |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        decor.setSystemUiVisibility(was);
    }

    static void deep(android.view.Window window) {
        if (window == null || android.os.Build.VERSION.SDK_INT < 30) return;
        android.view.WindowManager.LayoutParams at = window.getAttributes();
        at.setFitInsetsTypes(0);
        at.setFitInsetsSides(0);
        at.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        at.flags |= android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        window.setAttributes(at);
        window.setNavigationBarContrastEnforced(false);
    }

    static float mix(float a, float b, float t) { return a + (b - a) * t; }

    static float clamp(float x, float a, float b) { return Math.max(a, Math.min(b, x)); }

    static final class Spring {
        float x, v, to, k, c;

        Spring(float x, float k, float c) {
            this.x = x;
            this.to = x;
            this.k = k;
            this.c = c;
        }

        void step(float dt) {
            float h = dt / 4f, drag = Thick.drag(k, c);
            for (int i = 0; i < 4; i++) {
                v += (k * (to - x) - drag * v) * h;
                x += v * h;
            }
        }

        void snap() { x = to; v = 0; }

        boolean still(float e) { return Math.abs(to - x) < e && Math.abs(v) < e * 8f; }
    }

    abstract static class Loop implements Choreographer.FrameCallback {
        private long last;
        private boolean running;

        void wake() {
            if (running) return;
            running = true;
            last = 0;
            Choreographer.getInstance().postFrameCallback(this);
        }

        void stop() {
            running = false;
            Choreographer.getInstance().removeFrameCallback(this);
        }

        @Override public void doFrame(long now) {
            if (!running) return;
            float dt = last == 0 ? 1f / 60f : Math.min(.033f, (now - last) / 1e9f);
            last = now;
            if (step(dt)) Choreographer.getInstance().postFrameCallback(this);
            else running = false;
        }

        abstract boolean step(float dt);
    }

    private interface Shade { int make(); }

    private static final int SHADES = 11;
    private static final int[] kept = new int[SHADES];
    private static final long[] keptAt = new long[SHADES];
    private static final Thread MAIN = android.os.Looper.getMainLooper() == null ? null : android.os.Looper.getMainLooper().getThread();
    private static boolean told;
    private static final android.content.SharedPreferences.OnSharedPreferenceChangeListener CHANGED = (prefs, key) -> forget();

    static void forget() { java.util.Arrays.fill(keptAt, 0L); }

    private static int kept(int slot, Shade shade) {
        if (Thread.currentThread() != MAIN) return shade.make();
        long now = (android.os.SystemClock.uptimeMillis() >> 5) + 1L;
        if (keptAt[slot] == now && told) return kept[slot];
        if (!told) {
            Context c = Margy.context();
            if (c == null) return shade.make();
            told = true;
            c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(CHANGED);
        }
        int made = shade.make();
        kept[slot] = made;
        keptAt[slot] = now;
        return made;
    }

    static int tint(float saturation, float value) {
        float[] hsv = new float[3];
        Color.colorToHSV(Design.m3Seed(), hsv);
        hsv[1] = saturation * Math.min(1f, hsv[1] / .3f);
        hsv[2] = value;
        return Color.HSVToColor(hsv);
    }

    static boolean dark() {
        try { return Themes.isDark(); } catch (Throwable early) { return true; }
    }

    static boolean amoled() {
        try { return Themes.isAmoled(); } catch (Throwable early) { return false; }
    }

    static int page() { return kept(0, Ink::makePage); }

    private static int makePage() {
        int custom = AppearanceColors.get(AppearanceColors.BACKGROUND);
        if (custom != 0) return custom;
        if (amoled()) return BLACK;
        boolean dark = dark();
        if (!Themes.paints()) return dark ? BLACK : 0xFFFFFFFF;
        int own = Themes.ground() | 0xFF000000;
        if (!Themes.materialOn()) return own;
        float[] hsv = new float[3];
        Color.colorToHSV(own, hsv);
        if (dark) hsv[2] = Math.min(1f, hsv[2] + .026f);
        else {
            hsv[1] = Math.max(hsv[1], .045f);
            hsv[2] = Math.min(hsv[2], .905f);
        }
        return Color.HSVToColor(hsv);
    }

    static boolean deepPage() {
        if (!dark()) return false;
        int now = page();
        return Math.max(Color.red(now), Math.max(Color.green(now), Color.blue(now))) < 13;
    }

    static boolean light() { return NavBar.bright(body()) > .5f; }

    static int nightBody() { return dark() ? body() : tint(.30f, .085f); }

    static int nightMilk() { return tint(.032f, .965f); }

    static int nightDim() { return tint(.135f, .667f); }

    static int nightHush() { return tint(.26f, .15f); }

    static int nightWire() { return tint(.25f, .23f); }

    static int nightRing() { return tint(.16f, .50f); }

    private static final String OIL = "ink_black_oil";
    private static Boolean blackOil;

    static boolean blackOil() {
        Boolean known = blackOil;
        if (known != null) return known;
        Context c = Margy.context();
        if (c == null) return false;
        boolean now = c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getBoolean(OIL, false);
        blackOil = now;
        return now;
    }

    static void blackOil(boolean on) {
        Context c = Margy.context();
        blackOil = on;
        if (c != null) c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putBoolean(OIL, on).apply();
    }

    static int body() { return kept(1, Ink::makeBody); }

    private static int makeBody() {
        int custom = AppearanceColors.get(AppearanceColors.SURFACE);
        if (custom != 0) return custom;
        if (!dark()) return NavBar.bright(page()) > .945f ? tint(.07f, .93f) : tint(.016f, .992f);
        if (deepPage()) return tint(.30f, .115f);
        if (blackOil()) return BLACK;
        float[] hsv = new float[3];
        Color.colorToHSV(page(), hsv);
        hsv[2] *= .62f;
        return Color.HSVToColor(hsv);
    }

    static int milk() { return kept(2, Ink::makeMilk); }

    private static int makeMilk() { return light() ? tint(.45f, .13f) : nightMilk(); }

    static int dim() { return kept(3, Ink::makeDim); }

    private static int makeDim() { return light() ? tint(.22f, .43f) : nightDim(); }

    static int hush() { return kept(4, Ink::makeHush); }

    private static int makeHush() { return light() ? tint(.055f, .895f) : deepPage() ? tint(.26f, .19f) : nightHush(); }

    static int wire() { return kept(5, Ink::makeWire); }

    private static int makeWire() { return light() ? tint(.09f, .80f) : nightWire(); }

    static int ring() { return kept(6, Ink::makeRing); }

    private static int makeRing() { return light() ? tint(.10f, .72f) : nightRing(); }

    static int onPage() { return kept(7, Ink::makeOnPage); }

    private static int makeOnPage() { return NavBar.bright(page()) < .5f ? nightMilk() : tint(.45f, .13f); }

    static int onPageDim() { return kept(8, Ink::makeOnPageDim); }

    private static int makeOnPageDim() { return NavBar.bright(page()) < .5f ? tint(.136f, .75f) : tint(.33f, .38f); }

    static int rim() { return kept(9, Ink::makeRim); }

    private static int makeRim() {
        int colour = Design.m3Seed() | 0xFF000000;
        if (light()) {
            for (int i = 0; i < 6 && NavBar.bright(colour) > .60f; i++) colour = NavBar.mix(colour, BLACK, .16f);
            return colour;
        }
        for (int i = 0; i < 6 && NavBar.bright(colour) < .46f; i++) colour = NavBar.mix(colour, 0xFFFFFFFF, .22f);
        return colour;
    }

    static int onRim() { return kept(10, Ink::makeOnRim); }

    private static int makeOnRim() { return NavBar.bright(rim()) > .5f ? NavBar.mix(rim(), BLACK, .9f) : 0xFFFFFFFF; }

    static int ripple() { return (rim() & 0xFFFFFF) | 0x33000000; }

    private static final Typeface[] heads = new Typeface[10], names = new Typeface[10], texts = new Typeface[10];
    private static Typeface glyphs;

    private static Typeface face(Context context, String file, int weight, Typeface[] kept) {
        int at = Math.max(0, Math.min(9, weight / 100));
        if (kept[at] != null) return kept[at];
        Typeface made = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                made = new Typeface.Builder(context.getAssets(), "margyt/fonts/" + file)
                        .setFontVariationSettings("'wght' " + weight).build();
            }
            if (made == null) {
                made = Typeface.createFromAsset(context.getAssets(), "margyt/fonts/" + file);
                if (weight >= 600) made = Typeface.create(made, Typeface.BOLD);
            }
        } catch (Throwable error) {
            Diary.detail("ink font: " + error);
            made = weight >= 600 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        }
        kept[at] = made;
        return made;
    }

    static Typeface head(Context context) { return face(context, "ink_head.ttf", 700, heads); }

    static Typeface text(Context context, int weight) { return face(context, "ink_text.ttf", weight, texts); }

    static TextView head(TextView view, float sp) {
        view.setTypeface(head(view.getContext()));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setLetterSpacing(0f);
        view.setIncludeFontPadding(false);
        Fonts.keep(view);
        return view;
    }

    static TextView name(TextView view) {
        if (Fonts.chosenFace() != null) {
            view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16.5f);
            view.setLetterSpacing(0f);
            return view;
        }
        head(view, 20.5f);
        view.setTypeface(face(view.getContext(), "ink_head.ttf", 600, names));
        view.setLineSpacing(0f, 1f);
        return view;
    }

    static void dress(View root) { dress(root, 0); }

    private static void dress(View view, int depth) {
        if (view == null || depth > 40) return;
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            if (text.getTag(DRESSED) != null || text.getTag(Fonts.KEEP) != null) return;
            text.setTag(DRESSED, Boolean.TRUE);
            if (Fonts.chosenFace() != null) return;
            Typeface had = text.getTypeface();
            int weight = had == null ? 400 : android.os.Build.VERSION.SDK_INT >= 28 ? had.getWeight() : had.isBold() ? 700 : 400;
            if (had != null && had.equals(Typeface.MONOSPACE)) return;
            text.setTypeface(text(text.getContext(), weight >= 600 ? 700 : weight >= 500 ? 600 : 500));
            text.setLetterSpacing(0f);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) dress(group.getChildAt(i), depth + 1);
        }
    }

    static Drawable glyph(Context context, String name, int colour) {
        String mark = ";" + name + "=";
        String all = ";" + GLYPHS + ";";
        int at = all.indexOf(mark);
        if (at < 0) return SettingsGlyph.make(name, colour);
        int end = all.indexOf(';', at + mark.length());
        if (glyphs == null) {
            try {
                glyphs = Typeface.createFromAsset(context.getAssets(), "margyt/fonts/ink_icons.ttf");
            } catch (Throwable error) {
                Diary.detail("ink glyphs: " + error);
                return SettingsGlyph.make(name, colour);
            }
        }
        return new Glyph(new String(Character.toChars(Integer.parseInt(all.substring(at + mark.length(), end), 16))), colour,
                context.getResources().getDisplayMetrics().density);
    }

    static Typeface icons(Context context) {
        if (glyphs == null) glyph(context, "check", BLACK);
        return glyphs;
    }

    static String letter(String name) {
        String all = ";" + GLYPHS + ";", mark = ";" + name + "=";
        int at = all.indexOf(mark);
        return at < 0 ? null : new String(Character.toChars(Integer.parseInt(all.substring(at + mark.length(), all.indexOf(';', at + mark.length())), 16)));
    }

    private static final class Glyph extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String mark;
        private final int size;

        Glyph(String mark, int colour, float density) {
            this.mark = mark;
            this.size = Math.round(24 * density);
            paint.setTypeface(glyphs);
            paint.setColor(colour);
            paint.setTextAlign(Paint.Align.CENTER);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float side = Math.min(b.width(), b.height());
            paint.setTextSize(side);
            canvas.drawText(mark, b.exactCenterX(), b.exactCenterY() + side / 2f, paint);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
        @Override public void setTint(int colour) { paint.setColor(colour); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static void capsule(Path out, float cx, float cy, float w, float h, float sag) {
        float r = Math.min(w, h) / 2f, l = cx - w / 2f, t = cy - h / 2f, b = cy + h / 2f, right = cx + w / 2f;
        out.reset();
        out.moveTo(l, cy);
        out.arcTo(l, t, l + r * 2f, b, 180f, 90f, false);
        out.lineTo(right - r, t);
        out.arcTo(right - r * 2f, t, right, b, 270f, 90f, false);
        out.arcTo(right - r * 2f, t, right, b, 0f, 90f, false);
        float inR = mix(right - r, cx, .55f), inL = mix(l + r, cx, .55f);
        out.cubicTo(inR, b, inR, b + sag, cx, b + sag);
        out.cubicTo(inL, b + sag, inL, b, l + r, b);
        out.arcTo(l, t, l + r * 2f, b, 90f, 90f, false);
        out.close();
    }

    static void neck(Path out, float cx, float top, float base, float waist, float cy, float rx, float ry) {
        float s = cy - ry;
        out.reset();
        out.moveTo(cx - base, top);
        out.cubicTo(cx - base * .42f, top, cx - waist, mix(top, s, .28f), cx - waist, mix(top, s, .72f));
        out.cubicTo(cx - waist, s + ry * .12f, cx - rx, cy - ry * .62f, cx - rx, cy);
        out.arcTo(cx - rx, cy - ry, cx + rx, cy + ry, 180f, -180f, false);
        out.cubicTo(cx + rx, cy - ry * .62f, cx + waist, s + ry * .12f, cx + waist, mix(top, s, .72f));
        out.cubicTo(cx + waist, mix(top, s, .28f), cx + base * .42f, top, cx + base, top);
        out.close();
    }

    static void belly(Path out, float width, float h, float depth) {
        float side = h - depth, c = width / 2f;
        out.reset();
        out.moveTo(0, 0);
        out.lineTo(width, 0);
        out.lineTo(width, side);
        out.cubicTo(width * .8154f, side, width * .7487f, h, c, h);
        out.cubicTo(width * .2513f, h, width * .1846f, side, 0, side);
        out.close();
    }

    static void belly(Path out, float width, float h, float depth, float x) {
        float side = h - depth, c = clamp(x, width * .12f, width * .88f), rest = width - c;
        out.reset();
        out.moveTo(0, 0);
        out.lineTo(width, 0);
        out.lineTo(width, side);
        out.cubicTo(width - rest * .37f, side, width - rest * .5f, h, c, h);
        out.cubicTo(c * .5f, h, c * .37f, side, 0, side);
        out.close();
    }

    private static float cubic(float a, float b, float c, float d, float t) {
        float u = 1f - t;
        return u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * c + t * t * t * d;
    }

    static float bellyAt(float width, float h, float depth, float x) {
        float m = clamp(x > width / 2f ? width - x : x, 0, width / 2f), lo = 0f, hi = 1f;
        for (int i = 0; i < 18; i++) {
            float t = (lo + hi) / 2f;
            if (cubic(width / 2f, width * .2513f, width * .1846f, 0f, t) > m) lo = t; else hi = t;
        }
        return cubic(h, h, h - depth, h - depth, lo);
    }

    static void drip(Path out, float width, float h, float depth, float cx, float base, float waist, float cy, float rx, float ry) {
        float left = Math.max(0, cx - base), right = Math.min(width, cx + base);
        float l = bellyAt(width, h, depth, left), r = bellyAt(width, h, depth, right);
        float s = cy - ry, t = Math.max(l, r);
        out.reset();
        out.moveTo(left, l);
        out.cubicTo(cx - base * .5f, bellyAt(width, h, depth, cx - base * .5f), cx - waist, mix(t, s, .16f), cx - waist, mix(t, s, .66f));
        out.cubicTo(cx - waist, s + ry * .1f, cx - rx, cy - ry * .62f, cx - rx, cy);
        out.arcTo(cx - rx, cy - ry, cx + rx, cy + ry, 180f, -180f, false);
        out.cubicTo(cx + rx, cy - ry * .62f, cx + waist, s + ry * .1f, cx + waist, mix(t, s, .66f));
        out.cubicTo(cx + waist, mix(t, s, .16f), cx + base * .5f, bellyAt(width, h, depth, cx + base * .5f), right, r);
        out.lineTo(right, 0);
        out.lineTo(left, 0);
        out.close();
    }

    static void dome(Path out, float width, float height, float top, float shoulder, float bulge, float x) {
        float peak = top - bulge, side = top + shoulder, near = top + shoulder * .17f - bulge * .3f, rest = width - x;
        out.reset();
        out.moveTo(0, side);
        out.cubicTo(x * .1f, near, x * .42f, peak, x, peak);
        out.cubicTo(width - rest * .42f, peak, width - rest * .1f, near, width, side);
        out.lineTo(width, height);
        out.lineTo(0, height);
        out.close();
    }

    static void blob(Path out, float l, float t, float r, float b, float shoulder, float bulge, float x, float round) {
        float side = t + shoulder, near = t + shoulder * .17f - bulge * .3f, peak = t - bulge, left = x - l, right = r - x;
        side = Math.min(side, b - round);
        out.reset();
        out.moveTo(l, side);
        out.cubicTo(l + left * .1f, near, l + left * .42f, peak, x, peak);
        out.cubicTo(r - right * .42f, peak, r - right * .1f, near, r, side);
        out.lineTo(r, b - round);
        out.arcTo(r - round * 2f, b - round * 2f, r, b, 0f, 90f, false);
        out.lineTo(l + round, b);
        out.arcTo(l, b - round * 2f, l + round * 2f, b, 90f, 90f, false);
        out.close();
    }

    static void tear(Path out, float cx, float top, float w, float h) {
        out.reset();
        out.moveTo(cx, top);
        out.cubicTo(cx + w * .2f, top, cx + w * .5f, top + h * .30f, cx + w * .5f, top + h * .60f);
        out.cubicTo(cx + w * .5f, top + h * .85f, cx + w * .28f, top + h, cx, top + h);
        out.cubicTo(cx - w * .28f, top + h, cx - w * .5f, top + h * .85f, cx - w * .5f, top + h * .60f);
        out.cubicTo(cx - w * .5f, top + h * .30f, cx - w * .2f, top, cx, top);
        out.close();
    }

    static final class Edge extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path(), part = new Path();
        private final android.graphics.PathMeasure measure = new android.graphics.PathMeasure();
        private final float radius, thick;
        private float amount;

        Edge(int colour, float radius, float thick, float amount) {
            this.radius = radius;
            this.thick = thick;
            this.amount = amount;
            paint.setColor(colour);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(thick);
        }

        void amount(float value) { amount = clamp(value, 0f, 1f); invalidateSelf(); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty() || amount <= 0f) return;
            float q = thick / 2f, w = b.width(), r = Math.min(radius, b.height()) - q;
            path.reset();
            path.moveTo(b.left + q, b.top + q + r);
            path.arcTo(b.left + q, b.top + q, b.left + q + r * 2f, b.top + q + r * 2f, 180f, 90f, false);
            path.lineTo(b.left + w - q - r, b.top + q);
            path.arcTo(b.left + w - q - r * 2f, b.top + q, b.left + w - q, b.top + q + r * 2f, 270f, 90f, false);
            measure.setPath(path, false);
            part.reset();
            measure.getSegment(0, measure.getLength() * amount, part, true);
            canvas.drawPath(part, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
