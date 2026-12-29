package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

final class Glyphs extends Drawable {

    static final String KEY = "glyphs", MUSIC = "glyphs_music";
    private static final int CAMERA = 0, SLASH = 1, RING = 2, LINE = 6, DOT = 7, MANY = 8;
    private static final float WIDE = 300f, TALL = 640f;

    private static Boolean on, music;
    private static long touchedAt, flashedAt;
    private static final WeakHashMap<View, Boolean> HEARTS = new WeakHashMap<>();
    private static final Glyphs ONE = new Glyphs();

    private final Path[] shapes = new Path[MANY];
    private final PathMeasure measure = new PathMeasure();
    private final Path piece = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] lit = new float[MANY], heard = new float[MANY];
    private final Ink.Spring fill = new Ink.Spring(0f, 70f, 16f), seen = new Ink.Spring(0f, 120f, 20f), sound = new Ink.Spring(0f, 60f, 14f);
    private WeakReference<ViewGroup> stage = new WeakReference<>(null);
    private float flash = -1f, clock;
    private boolean loading;
    private int madeFor;

    private static volatile float[] bands = new float[MANY];
    private static volatile long bandsAt;
    private static final float[] peaks = new float[MANY];

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return Glyphs.this.step(dt); }
    };

    private Glyphs() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(0xFFFFFFFF);
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
    }

    static boolean on() {
        return false;
    }

    static void set(boolean value) {
        on = value;
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(KEY, value).apply();
        BeatHaptics.update();
        if (!value) ONE.leave();
    }

    static boolean music() {
        if (!on()) return false;
        if (music != null) return music;
        SharedPreferences p = prefs();
        if (p == null) return false;
        return music = p.getBoolean(MUSIC, false);
    }

    static void setMusic(boolean value) {
        music = value;
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(MUSIC, value).apply();
        BeatHaptics.update();
    }

    private static float downX, downY, tapX, tapY;
    private static final int[] AT = new int[2];

    static void touched(android.view.MotionEvent event) {
        int action = event.getActionMasked();
        if (action == android.view.MotionEvent.ACTION_DOWN) {
            downX = event.getRawX();
            downY = event.getRawY();
        } else if (action == android.view.MotionEvent.ACTION_UP && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) < 36f) {
            tapX = downX;
            tapY = downY;
            touchedAt = SystemClock.uptimeMillis();
        }
    }

    private static boolean tapped(View icon) {
        if (SystemClock.uptimeMillis() - touchedAt > 1200L) return false;
        icon.getLocationOnScreen(AT);
        float near = 40f * icon.getResources().getDisplayMetrics().density;
        return tapX > AT[0] - near && tapX < AT[0] + icon.getWidth() + near && tapY > AT[1] - near && tapY < AT[1] + icon.getHeight() + near;
    }

    static void painted(View icon, boolean liked) {
        if (icon == null || !on()) return;
        Boolean was = HEARTS.put(icon, liked);
        if (was != null && !was && liked && tapped(icon)) flash();
    }

    static void flash() {
        long now = SystemClock.uptimeMillis();
        if (!on() || now - flashedAt < 700L) return;
        flashedAt = now;
        if (!ONE.enter()) return;
        ONE.flash = 0f;
        ONE.loop.wake();
    }

    static void progress(int percent) {
        if (!on() || !ONE.enter()) return;
        float part = Ink.clamp(percent / 100f, .02f, 1f);
        if (!ONE.loading) {
            ONE.fill.x = 0f;
            ONE.fill.v = 0f;
        }
        ONE.loading = true;
        ONE.fill.to = part;
        ONE.loop.wake();
    }

    static void finished(boolean well) {
        if (!ONE.loading) return;
        ONE.loading = false;
        if (well && on()) {
            ONE.fill.to = 1f;
            flashedAt = 0L;
            flash();
        }
        ONE.loop.wake();
    }

    static void sound(byte[] fft, int rate) {
        int n = fft.length;
        float bin = rate / 1000f / n;
        if (bin <= 0f) return;
        float[] from = {60f, 7000f, 160f, 380f, 800f, 1700f, 3600f, 30f}, to = {160f, 13000f, 380f, 800f, 1700f, 3600f, 7000f, 75f}, now = new float[MANY];
        for (int i = 0; i < MANY; i++) {
            float sum = 0f;
            int count = 0;
            for (int k = Math.max(1, (int) (from[i] / bin)); k < n / 2 && k * bin <= to[i]; k++) {
                float re = fft[2 * k], im = fft[2 * k + 1];
                sum += Math.sqrt(re * re + im * im);
                count++;
            }
            float loud = count == 0 ? 0f : sum / count;
            peaks[i] = Math.max(2.5f, Math.max(loud, peaks[i] * .992f));
            float part = Ink.clamp((loud / peaks[i] - .34f) / .60f, 0f, 1f);
            now[i] = (float) Math.pow(part, 1.5f);
        }
        bands = now;
        bandsAt = SystemClock.uptimeMillis();
        if (!ONE.waiting) {
            ONE.waiting = true;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                ONE.waiting = false;
                if (music() && ONE.enter()) ONE.loop.wake();
            });
        }
    }

    private volatile boolean waiting;

    private boolean enter() {
        Activity activity = Watch.here();
        if (activity == null || activity.isFinishing() || activity.getClass().getName().startsWith("cat.narezany.") || !Motion.enabled(activity)) return false;
        View root = activity.getWindow().getDecorView();
        if (!(root instanceof ViewGroup) || !root.isAttachedToWindow()) return false;
        ViewGroup had = stage.get();
        if (had == root) return true;
        if (had != null) had.getOverlay().remove(this);
        stage = new WeakReference<>((ViewGroup) root);
        setBounds(0, 0, root.getWidth(), root.getHeight());
        ((ViewGroup) root).getOverlay().add(this);
        return true;
    }

    private void leave() {
        ViewGroup had = stage.get();
        if (had != null) had.getOverlay().remove(this);
        stage = new WeakReference<>(null);
        flash = -1f;
        loading = false;
        seen.x = seen.to = sound.x = sound.to = fill.x = fill.to = 0f;
    }

    private boolean step(float dt) {
        ViewGroup root = stage.get();
        if (root == null || !root.isAttachedToWindow() || !on()) { leave(); return false; }
        if (root.getWidth() != getBounds().width() || root.getHeight() != getBounds().height()) setBounds(0, 0, root.getWidth(), root.getHeight());
        clock += dt;
        if (flash >= 0f) {
            flash += dt;
            if (flash > 1.35f) flash = -1f;
        }
        boolean fresh = music() && SystemClock.uptimeMillis() - bandsAt < 400L && root.hasWindowFocus() && NavBar.home(root);
        sound.to = fresh ? 1f : 0f;
        sound.step(dt);
        float[] now = bands;
        for (int i = 0; i < MANY; i++) {
            float want = fresh ? now[i] : 0f;
            heard[i] += (want - heard[i]) * Math.min(1f, dt * (want > heard[i] ? 34f : 9f));
        }
        seen.to = loading || flash >= 0f && fill.x > .5f && flash < .5f ? 1f : 0f;
        seen.step(dt);
        fill.step(dt);
        for (int i = 0; i < MANY; i++) {
            float burst = 0f;
            if (flash >= 0f) {
                float up = Ink.clamp(flash / .06f, 0f, 1f), off = flash - (.24f + i * .085f);
                burst = off <= 0f ? up : (float) Math.exp(-off / .11f);
            }
            lit[i] = Math.max(burst, heard[i] * .82f * Ink.clamp(sound.x, 0f, 1f));
        }
        invalidateSelf();
        root.invalidate();
        if (flash < 0f && !loading && !fresh && seen.x < .01f && sound.x < .01f) { leave(); return false; }
        return true;
    }

    private void make(int w, int h) {
        int key = w * 31 + h;
        if (madeFor == key && shapes[0] != null) return;
        madeFor = key;
        for (int i = 0; i < MANY; i++) shapes[i] = new Path();
        shapes[CAMERA].moveTo(56f, 118f);
        shapes[CAMERA].lineTo(56f, 74f);
        shapes[CAMERA].arcTo(56f, 44f, 116f, 104f, 180f, 180f, false);
        shapes[CAMERA].lineTo(116f, 112f);
        shapes[SLASH].moveTo(196f, 116f);
        shapes[SLASH].lineTo(240f, 62f);
        for (int i = 0; i < 4; i++) shapes[RING + i].addArc(58f, 222f, 242f, 406f, -90f + i * 90f + 5f, 76f);
        shapes[LINE].moveTo(150f, 470f);
        shapes[LINE].lineTo(150f, 548f);
        shapes[DOT].moveTo(150f, 574f);
        shapes[DOT].lineTo(150f, 574.5f);
        float size = w / WIDE;
        android.graphics.Matrix fit = new android.graphics.Matrix();
        fit.setScale(size, size);
        fit.postTranslate(0f, (h - TALL * size) / 2f);
        for (Path one : shapes) one.transform(fit);
    }

    private void light(Canvas canvas, Path path, float power, float wide) {
        if (power < .02f) return;
        float[] spread = {4.4f, 2.9f, 1.8f}, soft = {.045f, .085f, .15f};
        for (int i = 0; i < spread.length; i++) {
            paint.setStrokeWidth(wide * spread[i]);
            paint.setAlpha(Math.round(255f * soft[i] * power));
            canvas.drawPath(path, paint);
        }
        paint.setStrokeWidth(wide);
        paint.setAlpha(Math.round(255f * Ink.clamp(power, 0f, 1f)));
        canvas.drawPath(path, paint);
    }

    private void ghost(Canvas canvas, Path path, float power, float wide) {
        if (power < .02f) return;
        paint.setStrokeWidth(wide);
        paint.setAlpha(Math.round(30f * power));
        canvas.drawPath(path, paint);
    }

    @Override public void draw(Canvas canvas) {
        int w = getBounds().width(), h = getBounds().height();
        if (w == 0 || h == 0) return;
        make(w, h);
        float wide = 8.4f * w / WIDE, shown = Ink.clamp(seen.x, 0f, 1f), behind = flash < 0f ? 0f : Ink.clamp((1.2f - flash) / .3f, 0f, 1f);
        for (int i = 0; i < MANY; i++) {
            boolean ring = i >= RING && i < RING + 4;
            ghost(canvas, shapes[i], Math.max(behind, ring || i == DOT ? shown : 0f), wide);
            light(canvas, shapes[i], lit[i], wide);
            if (shown < .02f) continue;
            if (ring) {
                float part = Ink.clamp(fill.x * 4f - (i - RING), 0f, 1f);
                if (part <= .01f) continue;
                piece.reset();
                measure.setPath(shapes[i], false);
                measure.getSegment(0f, measure.getLength() * part, piece, true);
                light(canvas, piece, shown, wide);
            } else if (i == DOT) light(canvas, shapes[i], shown * (.45f + .55f * (float) Math.pow(Math.sin(clock * 3.2f), 2)), wide);
        }
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
