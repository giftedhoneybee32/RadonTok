package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.view.Gravity;
import android.view.Choreographer;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import java.lang.ref.WeakReference;

final class InkVolume {

    static final String KEY = "ink_volume";
    private static final int WIDE = 104, TALL = 268;
    private static final long STAY = 1500L;

    private static Dialog window;
    private static Swell swell;
    private static WeakReference<Activity> owner = new WeakReference<>(null);

    private InkVolume() {}

    static boolean on() {
        Context context = Margy.context();
        return context != null && context.getSharedPreferences(Margy.PREFS, 0).getBoolean(KEY, true);
    }

    static void set(boolean value) {
        Context context = Margy.context();
        if (context != null) context.getSharedPreferences(Margy.PREFS, 0).edit().putBoolean(KEY, value).apply();
    }

    static boolean mine(KeyEvent event) {
        int code = event.getKeyCode();
        return (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) && !Version.LITE && on();
    }

    private static AudioManager sound(Context context) {
        AudioManager sound = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        return sound == null || sound.getMode() != AudioManager.MODE_NORMAL || sound.isVolumeFixed() ? null : sound;
    }

    static int now(Context context) {
        AudioManager sound = sound(context);
        return sound == null ? -1 : sound.getStreamVolume(AudioManager.STREAM_MUSIC);
    }

    static boolean hear(Context context, KeyEvent event) {
        return mine(event) && turn(activity(context), event, false, 0);
    }

    static boolean turn(Activity activity, KeyEvent event, boolean taken, int before) {
        try {
            AudioManager sound = activity == null || activity.isFinishing() ? null : sound(activity);
            if (sound == null) return taken;
            boolean up = event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP;
            if (taken) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && now(activity) != before) show(activity, up ? 1 : -1);
                return true;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                sound.adjustStreamVolume(AudioManager.STREAM_MUSIC, up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
                show(activity, up ? 1 : -1);
            }
            return true;
        } catch (Throwable error) {
            Diary.note("ink volume: " + error);
            return taken;
        }
    }

    private static void show(Activity activity, int way) {
        AudioManager sound = sound(activity);
        if (sound == null) return;
        float level = sound.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) Math.max(1, sound.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        if (window == null || !window.isShowing() || owner.get() != activity || swell == null) {
            hide();
            Swell made = new Swell(activity, sound);
            made.start(level);
            Dialog dialog = new Dialog(activity);
            Window win = dialog.getWindow();
            if (win == null) return;
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setDimAmount(0f);
            win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            win.setWindowAnimations(0);
            win.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
            dialog.setContentView(made, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            dialog.setCanceledOnTouchOutside(false);
            win.getDecorView().setPadding(0, 0, 0, 0);
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            WindowManager.LayoutParams at = win.getAttributes();
            at.width = Math.round(WIDE * metrics.density);
            at.height = Math.round(TALL * metrics.density);
            at.gravity = Gravity.TOP | Gravity.RIGHT;
            at.x = 0;
            at.y = Math.max(0, Math.round(metrics.heightPixels * .36f - TALL * metrics.density / 2f));
            win.setAttributes(at);
            window = dialog;
            swell = made;
            owner = new WeakReference<>(activity);
            dialog.show();
        }
        swell.level(level, way);
    }

    private static void hide() {
        Dialog old = window;
        window = null;
        swell = null;
        try { if (old != null && old.isShowing()) old.dismiss(); } catch (Throwable ignored) { }
    }

    private static final class Swell extends View {
        private static final float TOP = 6f, FOOT = 262f, HIGH = 78f, LOW = 190f;

        private final AudioManager sound;
        private final Spring open = new Spring(0f, 210f, 16f), level = new Spring(0f, 190f, 19f),
                held = new Spring(0f, 260f, 22f), kick = new Spring(0f, 260f, 11f);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Drawable mark;
        private final float d;
        private final Runnable away = () -> {
            open.to = 0f;
            wake();
        };

        private final Loop loop = new Loop() {
            @Override boolean step(float dt) {
                open.step(dt);
                level.step(dt);
                held.step(dt);
                kick.step(dt);
                if (open.to == 0f && open.x < .01f) {
                    if (swell == Swell.this) post(InkVolume::hide);
                    return false;
                }
                boolean busy = !open.still(.003f) || !level.still(.001f) || !held.still(.004f) || !kick.still(.05f);
                if (!busy) { open.snap(); level.snap(); held.snap(); kick.snap(); }
                invalidate();
                return busy && isAttachedToWindow();
            }
        };

        Swell(Context context, AudioManager sound) {
            super(context);
            this.sound = sound;
            d = getResources().getDisplayMetrics().density;
            mark = SettingsGlyph.make("volume_up", Skin.CYAN);
            words.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            words.setTextAlign(Paint.Align.CENTER);
            words.setTextSize(25f);
            words.setColor(Color.WHITE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            setContentDescription(Local.of("Громкость"));
        }

        void start(float now) {
            level.x = level.to = now;
            open.to = 1f;
            if (!Motion.enabled(getContext())) open.snap();
        }

        void level(float now, int way) {
            if (Math.abs(now - level.to) < .0005f) kick.v += way * 90f;
            level.to = now;
            open.to = 1f;
            removeCallbacks(away);
            postDelayed(away, STAY);
            if (!Motion.enabled(getContext())) level.snap();
            wake();
        }

        private void wake() {
            loop.wake();
            invalidate();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            wake();
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(away);
            loop.stop();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE: {
                    removeCallbacks(away);
                    held.to = 1f;
                    float now = clamp((LOW - event.getY() / d) / (LOW - HIGH), 0f, 1f);
                    int most = Math.max(1, sound.getStreamMaxVolume(AudioManager.STREAM_MUSIC)), step = Math.round(now * most);
                    try {
                        if (step != sound.getStreamVolume(AudioManager.STREAM_MUSIC)) sound.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0);
                    } catch (Throwable ignored) {
                    }
                    level.to = now;
                    wake();
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    held.to = 0f;
                    postDelayed(away, STAY);
                    wake();
                    return true;
                default:
                    return true;
            }
        }

        private static float ease(float x) {
            float t = clamp(x, 0f, 1f);
            return t * t * t * (t * (6f * t - 15f) + 10f);
        }

        private float out(float y) {
            float shoulder = Math.min(ease((y - TOP) / 92f), ease((FOOT - y) / 92f)), at = mix(LOW, HIGH, level.x) - kick.x * .5f, near = (y - at) / 26f;
            return Math.max(0f, open.x) * ((60f + 8f * held.x) * shoulder + (5f + 7f * held.x) * (float) Math.exp(-near * near) * Math.min(1f, shoulder * 1.6f));
        }

        private void line(float from, float to, float wide) {
            path.rewind();
            for (int i = 0; i <= 48; i++) {
                float y = mix(from, to, i / 48f), x = wide - out(y);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            if (open.x < .005f) return;
            float wide = getWidth() / d;
            canvas.save();
            canvas.scale(d, d);
            path.rewind();
            path.moveTo(wide + 2f, TOP);
            for (int i = 0; i <= 90; i++) {
                float y = mix(TOP, FOOT, i / 90f);
                path.lineTo(wide - out(y), y);
            }
            path.lineTo(wide + 2f, FOOT);
            path.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Skin.CARD);
            canvas.drawPath(path, paint);
            float seen = clamp((open.x - .45f) / .4f, 0f, 1f), now = clamp(level.x, 0f, 1f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5f);
            paint.setColor(0xFF475569);
            paint.setAlpha(Math.round(255 * seen));
            line(LOW, HIGH, wide);
            canvas.drawPath(path, paint);
            if (now > .004f) {
                paint.setStrokeWidth(6f + 2.5f * held.x);
                paint.setColor(Skin.CYAN);
                paint.setAlpha(Math.round(255 * seen));
                line(LOW, mix(LOW, HIGH, now), wide);
                canvas.drawPath(path, paint);
            }
            float cx = wide - 27f * Math.max(0f, open.x), cy = (TOP + FOOT) / 2f;
            words.setAlpha(Math.round(255 * seen));
            canvas.drawText(String.valueOf(Math.round(now * 100f)), cx, cy + 4f, words);
            mark.setAlpha(Math.round(255 * seen));
            mark.setBounds(Math.round(cx - 10f), Math.round(cy + 12f), Math.round(cx + 10f), Math.round(cy + 32f));
            mark.draw(canvas);
            canvas.restore();
        }
    }
    static android.app.Activity activity(Context context) {
        for (int i = 0; i < 8 && context != null; i++) {
            if (context instanceof android.app.Activity) return (android.app.Activity) context;
            context = context instanceof android.content.ContextWrapper ? ((android.content.ContextWrapper) context).getBaseContext() : null;
        }
        return null;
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
            float h = dt / 4f, drag = c;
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

}
