package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;

final class InkPress extends Drawable {

    private static final int WET = 0x7e0c08c1;
    private static WeakReference<InkPress> now = new WeakReference<>(null);

    private final WeakReference<View> target;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), line = new Path();
    private final InkGoo goo = new InkGoo();
    private final Ink.Spring grown = new Ink.Spring(0f, 230f, 17f), x = new Ink.Spring(0f, 420f, 26f), y = new Ink.Spring(0f, 420f, 26f), tip = new Ink.Spring(0f, 300f, 14f);
    private final float d;
    private final int[] at = new int[2];
    private final float[][] bits = new float[4][6];
    private Drawable own;
    private LayerDrawable both;
    private float baseX, baseY, burst;
    private boolean out, live, broad, drawing;
    private WeakReference<ViewGroup> sky = new WeakReference<>(null);
    private float clear = 1f;
    private final int[] place = new int[2], base = new int[2];
    private int tone;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return InkPress.this.step(dt); }
    };

    private InkPress(View view) {
        target = new WeakReference<>(view);
        d = view.getResources().getDisplayMetrics().density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        rim.setStrokeJoin(Paint.Join.ROUND);
    }

    static Drawable real(View view) {
        Object held = view.getTag(WET);
        InkPress one = held instanceof InkPress ? (InkPress) held : null;
        Drawable now = view.getBackground();
        if (one == null) return now;
        if (now == one) return null;
        return one.both != null && now == one.both ? one.own : now;
    }

    private static boolean blank(View view) {
        View up = view;
        for (int i = 0; i < 4 && up != null; i++) {
            android.graphics.Rect seen = up.getClipBounds();
            if (seen != null && (seen.right <= Math.max(0, seen.left) || seen.bottom <= Math.max(0, seen.top) || seen.left >= up.getWidth() || seen.top >= up.getHeight())) return true;
            up = up.getParent() instanceof View ? (View) up.getParent() : null;
        }
        return false;
    }

    static void down(View view, float rawX, float rawY) {
        if (blank(view)) { now = new WeakReference<>(null); return; }
        Object held = view.getTag(WET);
        InkPress one = held instanceof InkPress ? (InkPress) held : new InkPress(view);
        view.setTag(WET, one);
        now = new WeakReference<>(one);
        one.begin(view, rawX, rawY);
    }

    static void move(float rawX, float rawY) {
        InkPress one = now.get();
        if (one == null || one.out) return;
        one.x.to = rawX - one.at[0];
        one.y.to = rawY - one.at[1];
        one.loop.wake();
    }

    static void up(boolean tapped) {
        InkPress one = now.get();
        if (one != null) one.end(tapped);
        now = new WeakReference<>(null);
    }

    static void cut() {
        InkPress one = now.get();
        now = new WeakReference<>(null);
        if (one == null || !one.live) return;
        one.end(false);
        one.grown.k = 1100f;
        one.grown.c = 66f;
        one.last = android.os.SystemClock.uptimeMillis() + 110L;
        one.loop.wake();
    }

    private long last;

    private void begin(View view, float rawX, float rawY) {
        last = 0L;
        view.getLocationOnScreen(at);
        if (!live) {
            baseX = view.getTranslationX();
            baseY = view.getTranslationY();
            Drawable had = view.getBackground();
            broad = view.getWidth() > view.getRootView().getWidth() * .6f || had instanceof InkTab;
            if (broad) {
                if (had == null) view.setBackground(this);
                else if (had != this) {
                    own = had;
                    both = new LayerDrawable(new Drawable[]{had, this});
                    view.setBackground(both);
                }
            } else {
                View root = view.getRootView();
                if (!(root instanceof ViewGroup)) return;
                if (had == this) view.setBackground(null);
                sky = new WeakReference<>((ViewGroup) root);
                idle = view.isPressed() || view.getAlpha() == 0f ? 1f : view.getAlpha();
                clear = idle;
                dulled = false;
                setBounds(0, 0, root.getWidth(), root.getHeight());
                ((ViewGroup) root).getOverlay().add(this);
                hide(view);
            }
        }
        live = true;
        out = false;
        burst = -1f;
        int behind = Md3.behind(view);
        tone = Ink.light() ? Math.abs(NavBar.bright(behind) - NavBar.bright(InkTok.surface())) < .05f ? Ink.hush() : InkTok.surface() : broad || NavBar.bright(behind) < .11f ? Ink.tint(.26f, .19f) : InkTok.surface();
        x.x = x.to = rawX - at[0];
        y.x = y.to = rawY - at[1];
        tip.x = 4f;
        tip.to = 19f;
        grown.k = 230f;
        grown.c = 17f;
        grown.to = 1f;
        loop.wake();
    }

    private void end(boolean tapped) {
        View view = target.get();
        if (out || view == null) return;
        out = true;
        grown.to = 0f;
        grown.k = 260f;
        grown.c = 20f;
        tip.to = 0f;
        if (tapped) {
            burst = 0f;
            for (int i = 0; i < bits.length; i++) {
                double turn = -Math.PI * (.18 + .21 * i) + Math.random() * .2;
                bits[i][0] = x.x;
                bits[i][1] = y.x;
                bits[i][2] = (float) (Math.cos(turn) * (120 + Math.random() * 90)) * d;
                bits[i][3] = (float) (Math.sin(turn) * (150 + Math.random() * 80)) * d;
                bits[i][4] = (float) (3.6 + Math.random() * 2.2) * d;
            }
        }
        x.to = view.getWidth() / 2f;
        y.to = view.getHeight() / 2f;
        loop.wake();
    }

    private boolean step(float dt) {
        View view = target.get();
        if (view == null || !view.isAttachedToWindow()) { if (view != null) rest(view); return false; }
        if (last != 0L && android.os.SystemClock.uptimeMillis() >= last || !broad && !view.isShown()) { rest(view); return false; }
        grown.step(dt);
        x.step(dt);
        y.step(dt);
        tip.step(dt);
        if (burst >= 0f) {
            burst += dt;
            for (float[] one : bits) {
                one[3] += 900f * d * dt;
                one[0] += one[2] * dt;
                one[1] += one[3] * dt;
            }
            if (burst > .42f) burst = -1f;
        }
        float s = Ink.clamp(grown.x, -.15f, 1.2f), w = Math.max(1f, view.getWidth()), h = Math.max(1f, view.getHeight()), dx = Ink.clamp((x.x - w / 2f) / w, -1f, 1f), dy = Ink.clamp((y.x - h / 2f) / h, -1f, 1f), force = (UiMotion.strength() + 2) / 3f;
        shiftX = dx * 6f * d * s * force;
        shiftY = dy * 4f * d * s * force;
        sizeX = 1f - .05f * s * force;
        sizeY = 1f - .035f * s * force;
        if (broad) {
            view.setTranslationX(baseX + shiftX);
            view.setTranslationY(baseY + shiftY);
            view.setScaleX(sizeX);
            view.setScaleY(sizeY);
            invalidateSelf();
            view.invalidate();
        } else {
            hide(view);
            ViewGroup root = sky.get();
            if (root == null) { rest(view); return false; }
            root.invalidate();
        }
        if (out && grown.still(.004f) && tip.x < 1f && burst < 0f) { rest(view); return false; }
        return true;
    }

    private float shiftX, shiftY, sizeX = 1f, sizeY = 1f;

    private float idle = 1f;
    private boolean dulled;

    private static final boolean VEILS = android.os.Build.VERSION.SDK_INT >= 29;

    private void hide(View view) {
        if (VEILS) {
            clear = view.getAlpha();
            if (view.getTransitionAlpha() != 0f) view.setTransitionAlpha(0f);
            return;
        }
        catchAlpha(view);
        view.setAlpha(0f);
    }

    private void show(View view) {
        if (VEILS) { view.setTransitionAlpha(1f); return; }
        catchAlpha(view);
        view.setAlpha(dulled && !view.isPressed() ? idle : clear);
    }

    private void catchAlpha(View view) {
        float now = view.getAlpha();
        if (now == 0f) return;
        clear = now;
        dulled = view.isPressed() && now < idle;
    }

    private void rest(View view) {
        live = false;
        if (broad) {
            view.setTranslationX(baseX);
            view.setTranslationY(baseY);
            view.setScaleX(1f);
            view.setScaleY(1f);
            if (both != null && view.getBackground() == both) view.setBackground(own);
        } else {
            ViewGroup root = sky.get();
            if (root != null) root.getOverlay().remove(this);
            show(view);
        }
        sky = new WeakReference<>(null);
        both = null;
        own = null;
        view.invalidate();
    }

    @Override public void draw(Canvas canvas) {
        View view = target.get();
        if (!live || view == null) return;
        if (broad) { oil(canvas, view); return; }
        ViewGroup root = sky.get();
        if (root == null || drawing || view.getBackground() == this || !view.isAttachedToWindow()) return;
        drawing = true;
        view.getLocationInWindow(place);
        root.getLocationInWindow(base);
        int kept = canvas.save();
        canvas.translate(place[0] - base[0], place[1] - base[1]);
        oil(canvas, view);
        canvas.translate(shiftX + view.getWidth() / 2f * (1f - sizeX), shiftY + view.getHeight() / 2f * (1f - sizeY));
        canvas.scale(sizeX, sizeY);
        if (clear < .99f) canvas.saveLayerAlpha(0f, 0f, view.getWidth(), view.getHeight(), Math.round(clear * 255f));
        try {
            view.draw(canvas);
        } finally {
            canvas.restoreToCount(kept);
            drawing = false;
        }
    }

    private void oil(Canvas canvas, View view) {
        float s = Ink.clamp(grown.x, 0f, 1.15f), w = view.getWidth(), h = view.getHeight(), e = InkGoo.ease(s), cx = Ink.mix(x.x, w / 2f, e), cy = Ink.mix(y.x, h / 2f, e), hw = (w / 2f + (broad ? -12f : 7f) * d) * s, hh = (h / 2f + (broad ? -3f : 6f) * d) * s;
        goo.clear();
        if (s > .03f) goo.box(cx, cy, hw, hh, Math.min(26f * d, hh), 26f * d);
        float vx = x.x - cx, vy = y.x - cy, ex = Math.max(0f, Math.abs(vx) - hw), ey = Math.max(0f, Math.abs(vy) - hh), far = (float) Math.hypot(ex, ey), most = 44f * d, q = far > most ? most / far : 1f;
        goo.ball(cx + Math.signum(vx) * (Math.min(Math.abs(vx), hw) + ex * q), cy + Math.signum(vy) * (Math.min(Math.abs(vy), hh) + ey * q), Math.max(0f, tip.x) * d, 30f * d);
        if (burst >= 0f) for (float[] one : bits) goo.ball(one[0], one[1], one[4] * (1f - burst / .42f), 9f * d);
        if (!goo.trace(body, Math.max(3.4f, Math.min(5.5f, Math.max(w, h) / (74f * d))) * d)) return;
        rim.setStrokeWidth(3f * d);
        rim.setColor(Ink.dark() ? Ink.wire() : Ink.tint(.12f, .82f));
        canvas.drawPath(body, rim);
        paint.setColor(tone);
        canvas.drawPath(body, paint);
        float edge = Ink.clamp(s * 1.5f - .5f, 0f, 1f);
        if (edge <= 0f) return;
        line.reset();
        goo.low(line, cy + hh * .45f, cy + hh + 60f * d, cx, hw * edge + 20f * d);
        int kept = canvas.save();
        canvas.clipPath(body);
        rim.setStrokeWidth(7f * d);
        rim.setColor(Ink.rim());
        canvas.drawPath(line, rim);
        canvas.restoreToCount(kept);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public boolean getPadding(android.graphics.Rect padding) { return false; }
}
