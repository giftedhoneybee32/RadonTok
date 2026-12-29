package cat.narezany.margyt;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Random;

final class Oilify {

    private static final String STATE = "oilify_state", FROM = "oilify_from";
    private static final int OWED = 1, DONE = 2;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ArrayList<WeakReference<Activity>> ALIVE = new ArrayList<>();
    private static WeakReference<Activity> waiting = new WeakReference<>(null);
    private static boolean playing;
    private static int state;

    private Oilify() {}

    private static SharedPreferences prefs(Context context) { return context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE); }

    static void prepare(Application app) {
        if (android.os.Build.VERSION.SDK_INT >= 28 && !app.getPackageName().equals(Application.getProcessName())) return;
        try {
            SharedPreferences prefs = prefs(app);
            state = prefs.getInt(STATE, 0);
            if (state == DONE) return;
            String saved = prefs.getString(Design.KEY, null);
            if (state == OWED) {
                String from = prefs.getString(FROM, "md3");
                if (!from.equals(saved)) Design.choose(app, from);
                return;
            }
            android.content.pm.PackageInfo pack = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
            boolean updated = pack.lastUpdateTime - pack.firstInstallTime > 5000L;
            if (Version.LITE || !updated || "margy".equals(saved)) {
                settle(app, DONE);
                return;
            }
            String from = saved != null && Design.valid(saved) ? saved : "md3";
            prefs.edit().putString(FROM, from).apply();
            settle(app, OWED);
            Design.choose(app, from);
        } catch (Throwable error) {
            Diary.note("oilify: " + error);
        }
    }

    private static void settle(Context context, int now) {
        state = now;
        prefs(context).edit().putInt(STATE, now).apply();
    }

    static void created(Activity activity) {
        for (int i = ALIVE.size() - 1; i >= 0; i--) if (ALIVE.get(i).get() == null) ALIVE.remove(i);
        ALIVE.add(new WeakReference<>(activity));
    }

    static void destroyed(Activity activity) {
        for (int i = ALIVE.size() - 1; i >= 0; i--) if (ALIVE.get(i).get() == null || ALIVE.get(i).get() == activity) ALIVE.remove(i);
    }

    static void resumed(Activity activity) {
        if (state != OWED || Version.LITE || activity.getClass().getName().startsWith("cat.narezany.")) return;
        waiting = new WeakReference<>(activity);
        MAIN.removeCallbacks(TRY);
        tries = 0;
        MAIN.postDelayed(TRY, 1100L);
    }

    private static int tries;
    private static final Runnable TRY = new Runnable() {
        @Override public void run() {
            Activity activity = waiting.get();
            if (state != OWED || playing || activity == null || activity.isFinishing() || activity.isDestroyed() || Watch.here() != activity) return;
            View root = activity.getWindow().getDecorView();
            if (!root.isAttachedToWindow() || !root.hasWindowFocus() || AppLock.covering() || !NavBar.home(root)) {
                if (tries++ < 400) MAIN.postDelayed(this, 700L);
                return;
            }
            play(activity);
        }
    };

    static void again(Activity settings) {
        String from = Design.margy() ? "md3" : Design.key();
        Design.choose(settings, from);
        state = OWED;
        prefs(settings).edit().putString(Design.KEY, from).putString(FROM, from).putInt(STATE, OWED).commit();
        try { android.widget.Toast.makeText(settings.getApplicationContext(), Local.of("Открой TikTok снова"), android.widget.Toast.LENGTH_LONG).show(); } catch (Throwable ignored) { }
        for (WeakReference<Activity> one : new ArrayList<>(ALIVE)) {
            Activity known = one.get();
            if (known != null && known != settings && !known.isDestroyed()) try { known.finishAndRemoveTask(); } catch (Throwable ignored) { }
        }
        try { settings.finishAndRemoveTask(); } catch (Throwable ignored) { }
        MAIN.postDelayed(() -> Runtime.getRuntime().exit(0), 420L);
    }

    private static void restart(Activity activity, String key) {
        Design.choose(activity, key);
        state = DONE;
        prefs(activity).edit().putString(Design.KEY, key).putInt(STATE, DONE).commit();
        try {
            android.content.Intent intent = activity.getPackageManager().getLaunchIntentForPackage(activity.getPackageName());
            if (intent == null) return;
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            activity.finish();
            Runtime.getRuntime().exit(0);
        } catch (Throwable error) {
            Diary.note("oilify restart: " + error);
        }
    }

    private static void become(Activity activity, String key) {
        Design.choose(activity, key);
        View root = activity.getWindow().getDecorView();
        try {
            if (Design.margy()) {
                InkTok.attach(activity);
                Md3.redress();
            } else InkFeed.leave();
            NavBar.attach(activity);
        } catch (Throwable error) {
            Diary.note("oilify change: " + error);
        }
        root.requestLayout();
        root.invalidate();
    }

    private static void play(Activity activity) {
        final String from = prefs(activity).getString(FROM, "md3");
        View root = activity.getWindow().getDecorView();
        if (!(root instanceof FrameLayout)) return;
        playing = true;
        if (!Motion.enabled(activity)) {
            become(activity, "margy");
            playing = false;
            ask(activity, from);
            return;
        }
        final Stage stage = new Flood(activity, () -> become(activity, "margy"), () -> {
            playing = false;
            if (!activity.isFinishing() && !activity.isDestroyed()) ask(activity, from);
        });
        stage.on((FrameLayout) root);
    }

    static String slop(String from) {
        return Local.of("glass".equals(from) ? "Хочу мой Гласс-слоп\nобратно!" : "fluent".equals(from) ? "Хочу мой Флюент-слоп\nобратно!" : "Хочу мой МД3-слоп\nобратно!");
    }

    private static void ask(final Activity activity, final String from) {
        final float d = activity.getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Math.round(24f * d), Math.round(30f * d), Math.round(24f * d), Math.round(34f * d));
        TextView words = new TextView(activity);
        words.setText(Local.of("MargyT теперь имеет свою дизайн-систему, и она тебя приятно удивит."));
        words.setGravity(Gravity.CENTER_HORIZONTAL);
        Ink.head(words, 24f);
        words.setTextColor(Ink.dark() ? Ink.milk() : Ink.tint(.45f, .13f));
        card.addView(words, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final SheetDialog window = new SheetDialog(activity, true).perch();
        final boolean[] back = new boolean[1];
        TextView stay = new TextView(activity), slop = new TextView(activity);
        stay.setText(Local.of("Продолжить"));
        stay.setTag(InkWell.BUTTON, InkWell.MAIN);
        stay.setOnClickListener(v -> window.dismiss());
        slop.setText(slop(from));
        slop.setTag(InkWell.BUTTON, InkWell.SIDE);
        slop.setOnClickListener(v -> {
            back[0] = true;
            window.dismiss();
        });
        card.addView(stay);
        card.addView(slop);
        if (window.getWindow() != null) {
            window.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            window.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            window.getWindow().setDimAmount(.42f);
        }
        window.setContentView(card);
        window.setOnDismissListener(gone -> {
            settle(activity, DONE);
            if (back[0]) MAIN.postDelayed(() -> restore(activity, from), 120L);
        });
        try { window.show(); } catch (Throwable error) {
            settle(activity, DONE);
            Diary.note("oilify ask: " + error);
        }
    }

    private static void restore(Activity activity, String from) {
        if (activity.isFinishing() || activity.isDestroyed()) { Design.choose(activity, from); return; }
        View root = activity.getWindow().getDecorView();
        if (!(root instanceof FrameLayout) || !Motion.enabled(activity)) { restart(activity, from); return; }
        playing = true;
        new Cats(activity, () -> become(activity, from), () -> {
            playing = false;
            restart(activity, from);
        }).on((FrameLayout) root);
    }

    private abstract static class Stage extends View {
        final float d;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Path path = new Path(), top = new Path();
        final Random random = new Random();
        final ArrayList<float[]> parts = new ArrayList<>();
        int oil = Ink.body();
        final int milk = oil, night = Ink.nightBody(), rim = Ink.rim();
        private final Runnable swap, end;
        float w, h, base, time;
        private boolean swapped, over;

        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                if (over || !isAttachedToWindow()) { finish(); return false; }
                measure(dt);
                time += dt;
                try { tick(dt); } catch (RuntimeException error) { Diary.note("oilify frame: " + error); swap(); finish(); return false; }
                invalidate();
                return !over;
            }
        };

        Stage(Context context, Runnable swap, Runnable end) {
            super(context);
            d = context.getResources().getDisplayMetrics().density;
            this.swap = swap;
            this.end = end;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void on(FrameLayout root) {
            setElevation(998f);
            root.addView(this, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            w = root.getWidth() / d;
            h = root.getHeight() / d;
            base = h - 74f;
            measure(9f);
            loop.wake();
        }

        private void measure(float dt) {
            if (getWidth() > 0) {
                w = getWidth() / d;
                h = getHeight() / d;
            }
            float found = NavBar.inkTop(getRootView());
            if (swapped && still()) return;
            if (found > h * .5f * d && found < h * d) base += (found / d - base) * Math.min(1f, dt * 9f);
        }

        void swap() {
            if (swapped) return;
            swapped = true;
            swap.run();
        }

        void finish() {
            if (over) return;
            over = true;
            swap();
            loop.stop();
            if (getParent() instanceof ViewGroup) {
                final ViewGroup parent = (ViewGroup) getParent();
                parent.post(() -> parent.removeView(this));
            }
            end.run();
        }

        float crest(float x) { return NavBar.inkLift(getRootView(), x * d) / d; }

        void spray(float x, float y, float vx, float vy, float r) { parts.add(new float[]{x, y, vx, vy, r}); }

        void drops(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(oil);
            for (float[] one : parts) {
                float stretch = 1f + (float) Math.hypot(one[2], one[3]) / 2400f;
                canvas.save();
                canvas.translate(one[0], one[1]);
                canvas.rotate((float) Math.toDegrees(Math.atan2(one[3], one[2])));
                canvas.scale(stretch, 1f / stretch);
                canvas.drawCircle(0f, 0f, one[4], paint);
                canvas.restore();
            }
        }

        float fade = 1f;

        void line(Canvas canvas, Path along, float wide) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(wide);
            paint.setColor(rim);
            paint.setAlpha(Math.round(255f * fade));
            canvas.drawPath(along, paint);
        }

        boolean still() { return false; }
        abstract void tick(float dt);
        abstract void paint(Canvas canvas);

        @Override protected void onDraw(Canvas canvas) {
            if (over || w == 0f) return;
            canvas.save();
            canvas.scale(d, d);
            paint(canvas);
            canvas.restore();
        }

        @Override public boolean onTouchEvent(MotionEvent event) { return true; }
    }

    private static final class Flood extends Stage {
        private static final int N = 52;
        private static final float DROP = .95f, HIT = 1.37f, GULP = .62f, SURGE = .72f, HOLD = .3f, DRAIN = .85f;
        private final float[] u = new float[N + 1], v = new float[N + 1], lag = new float[N + 1], at = new float[N + 1];
        private float hang, neck, ballY, ballV;
        private boolean ball, hit, slosh;

        Flood(Context context, Runnable swap, Runnable end) {
            super(context, swap, end);
            float a = random.nextFloat() * 6f, b = random.nextFloat() * 6f;
            for (int i = 0; i <= N; i++) {
                float x = i / (float) N;
                lag[i] = .5f + .3f * (float) Math.sin(x * 7.2f + a) + .12f * (float) Math.sin(x * 15f + b);
            }
        }

        private void poke(float x, float wide, float force) {
            for (int i = 0; i <= N; i++) {
                float q = (i / (float) N * w - x) / wide;
                v[i] += force * (float) Math.exp(-q * q);
            }
        }

        private float level(int i) {
            float t = time - HIT, e = lag[i], low = h + 16f, bar = base - 6f, full = -70f;
            if (t < 0f) return low;
            if (t < GULP) return Ink.mix(low, bar, InkGoo.ease(t / .42f));
            if (t < GULP + SURGE + HOLD + .12f) return Ink.mix(bar, full, InkGoo.ease((t - GULP - e * .16f) / SURGE));
            float k = Ink.clamp((t - GULP - SURGE - HOLD - .12f - e * .34f) / DRAIN, 0f, 1f);
            return Ink.mix(full, base - crest(i / (float) N * w), 1f - (float) Math.pow(1f - k, 2.2f));
        }

        @Override void tick(float dt) {
            float step = dt / 3f;
            for (int s = 0; s < 3; s++) {
                for (int i = 0; i <= N; i++) v[i] += (900f * (u[i == 0 ? 1 : i - 1] + u[i == N ? N - 1 : i + 1] - 2f * u[i]) - 26f * u[i] - 3.4f * v[i]) * step;
                for (int i = 0; i <= N; i++) u[i] += v[i] * step;
            }
            if (time < DROP) {
                float k = InkGoo.ease(time / DROP);
                hang = 8f + k * 94f;
                neck = Ink.mix(30f, 9f, k);
            } else if (time < HIT) {
                if (!ball) {
                    ball = true;
                    ballY = hang - 24f;
                    ballV = 60f;
                }
                float need = Math.max(.02f, HIT - time), far = base - ballY;
                ballV += Math.max(900f, 2f * (far - ballV * need) / (need * need)) * dt;
                ballY += ballV * dt;
                hang *= (float) Math.exp(-9f * dt);
            }
            if (!hit && time >= HIT) {
                hit = true;
                ball = false;
                poke(w / 2f, 34f, -560f);
                poke(w / 2f - 70f, 26f, 330f);
                poke(w / 2f + 70f, 26f, 330f);
                for (int i = 0; i < 13; i++) {
                    double a = -Math.PI / 2 + (random.nextFloat() - .5f) * 2.1f;
                    float s = 330f + random.nextFloat() * 430f;
                    spray(w / 2f + (random.nextFloat() - .5f) * 40f, base - 4f, (float) Math.cos(a) * s, (float) Math.sin(a) * s, 4f + random.nextFloat() * 8f);
                }
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            }
            if (hit && night != milk) oil = NavBar.mix(milk, night, InkGoo.ease((time - HIT - GULP - SURGE - HOLD - DRAIN * .35f) / (DRAIN * .7f)));
            if (hit) {
                hang *= (float) Math.exp(-6f * dt);
                float t = time - HIT;
                if (t > GULP && t < GULP + SURGE * .7f) poke(random.nextFloat() * w, 40f, (random.nextFloat() - .35f) * 95f);
                if (t > GULP + SURGE + HOLD * .4f) swap();
                if (!slosh && t > GULP + SURGE + HOLD + DRAIN * .75f) {
                    slosh = true;
                    poke(w * .5f, 120f, -90f);
                }
                if (t > GULP + SURGE + HOLD + DRAIN + .12f + .34f + .6f) { finish(); return; }
            }
            for (int i = 0; i <= N; i++) at[i] = level(i) - u[i] * Ink.clamp((HIT + GULP + SURGE + HOLD + DRAIN + 1f - time) / .5f, 0f, 1f);
            for (int i = parts.size() - 1; i >= 0; i--) {
                float[] one = parts.get(i);
                one[3] += 1500f * dt;
                one[0] += one[2] * dt;
                one[1] += one[3] * dt;
                int near = Math.max(0, Math.min(N, Math.round(one[0] / w * N)));
                if (one[3] > 0f && one[1] > at[near] + one[4]) {
                    poke(one[0], 14f, -40f);
                    parts.remove(i);
                } else if (one[1] > h + 30f) parts.remove(i);
            }
        }

        @Override void paint(Canvas canvas) {
            drops(canvas);
            path.reset();
            top.reset();
            top.moveTo(0f, at[0]);
            path.moveTo(-4f, h + 4f);
            path.lineTo(-4f, at[0]);
            path.lineTo(0f, at[0]);
            float cell = w / N;
            for (int i = 0; i < N; i++) {
                float a = at[Math.max(0, i - 1)], b = at[i], c = at[i + 1], e = at[Math.min(N, i + 2)], x = i * cell, y1 = b + (c - a) / 6f, y2 = c - (e - b) / 6f;
                path.cubicTo(x + cell / 3f, y1, x + cell * 2f / 3f, y2, x + cell, c);
                top.cubicTo(x + cell / 3f, y1, x + cell * 2f / 3f, y2, x + cell, c);
            }
            path.lineTo(w + 4f, at[N]);
            path.lineTo(w + 4f, h + 4f);
            path.close();
            if (time >= HIT) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(oil);
                fade = InkGoo.ease((HIT + GULP + SURGE + HOLD + DRAIN + 1.06f - time) / .45f);
                paint.setAlpha(Math.round(255f * fade));
                canvas.drawPath(path, paint);
                line(canvas, top, 5f);
            }
            if (hang > 1f) drip(canvas);
            if (ball) {
                float stretch = Ink.clamp(1f + ballV / 3600f, 1f, 1.5f);
                canvas.save();
                canvas.translate(w / 2f, ballY);
                canvas.scale(1f / (float) Math.sqrt(stretch), stretch);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(oil);
                canvas.drawCircle(0f, 0f, 26f, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f);
                paint.setColor(rim);
                canvas.drawCircle(0f, 0f, 26f, paint);
                canvas.restore();
            }
        }

        private void drip(Canvas canvas) {
            float squash = Math.min(1f, hang / 44f), y = Math.max(44f, hang), r = Ink.mix(6f, 27f, Ink.clamp(y / 100f, 0f, 1f)), x = w / 2f, wide = Ink.mix(30f, 86f, Ink.clamp(y / 60f, 0f, 1f));
            path.reset();
            path.moveTo(x - wide, -4f);
            if (ball || hit) {
                path.cubicTo(x - wide * .45f, -4f, x - neck, y * .3f, x - neck * .6f, y * .72f);
                path.quadTo(x, y * 1.05f, x + neck * .6f, y * .72f);
                path.cubicTo(x + neck, y * .3f, x + wide * .45f, -4f, x + wide, -4f);
            } else {
                float c = y - r, g = InkGoo.ease((y - 22f) / 30f), n = Ink.mix(r * 1.02f, neck, g), a = Ink.mix(c, Math.max(0f, c - r * 1.05f), g), b = Ink.mix(c, c - r * .45f, g), e = Ink.mix(c, c - r * .62f, g);
                path.cubicTo(x - wide * .42f, -4f, x - n, c * .35f - 3f * (1f - g), x - n, a);
                path.cubicTo(x - n, b, x - r, e, x - r, c);
                path.cubicTo(x - r, c + r * 1.32f, x + r, c + r * 1.32f, x + r, c);
                path.cubicTo(x + r, e, x + n, b, x + n, a);
                path.cubicTo(x + n, c * .35f - 3f * (1f - g), x + wide * .42f, -4f, x + wide, -4f);
            }
            canvas.save();
            canvas.scale(1f, squash);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(oil);
            canvas.drawPath(path, paint);
            line(canvas, path, 4f);
            canvas.restore();
        }
    }

    private static final class Cats extends Stage {
        private static final float[] TALL = {62f, 48f, 40f}, GAP = {0f, 66f, 122f}, PHASE = {0f, .35f, .6f};
        private static final float STAY = 1.9f;
        private final Bitmap picture;
        private final RectF box = new RectF();
        private final String say = Local.of("Держи свой слоп");
        private float front = -60f, speed, rise, stopped = -1f;

        Cats(Context context, Runnable swap, Runnable end) {
            super(context, swap, end);
            Bitmap found = null;
            try { found = TilcayoRun.picture(context, TilcayoRun.skin(context)); } catch (Throwable ignored) { }
            picture = found;
            oil = night;
        }

        @Override void tick(float dt) {
            rise = InkGoo.ease(time / .45f);
            if (time > .5f) swap();
            if (time > .35f) {
                speed = Ink.mix(speed, Ink.clamp(300f - front * .1f, 190f, 300f), 1f - (float) Math.exp(-4f * dt));
                front += speed * dt;
                if (front < w && random.nextFloat() < dt * 26f) spray(front + 20f, base - 30f - random.nextFloat() * 20f, 60f + random.nextFloat() * 220f, -120f - random.nextFloat() * 260f, 2.5f + random.nextFloat() * 5f);
            }
            for (int i = parts.size() - 1; i >= 0; i--) {
                float[] one = parts.get(i);
                one[3] += 1200f * dt;
                one[0] += one[2] * dt;
                one[1] += one[3] * dt;
                if (one[1] > base + 8f && one[0] > front || one[1] > h + 10f) parts.remove(i);
            }
            if (stopped >= 0f && time - stopped > STAY && last() > w + 60f || time > 9f) finish();
        }

        @Override boolean still() { return true; }

        private float last() { return stopped < 0f ? front : w * .46f + Math.max(0f, time - stopped - STAY) * 300f; }

        private float pile(float x) {
            float k = Ink.clamp(front / w, 0f, 1f), q = Math.max(0f, x - front);
            return Ink.mix(time < .5f ? crest(x) : 12f, 12f, rise) + Ink.mix(26f, 62f, k) * rise * (float) Math.exp(-q / Ink.mix(34f, 62f, k)) + 2.5f * (float) Math.sin(x * .05f - time * 7f) * rise;
        }

        @Override void paint(Canvas canvas) {
            if (front < w + 30f) {
                boolean face = front > -10f;
                float s = Math.max(front, -10f);
                path.reset();
                top.reset();
                path.moveTo(face ? s + 20f : s - 6f, h + 4f);
                if (face) {
                    float a = pile(s), b = pile(s + 16f);
                    path.cubicTo(s + 4f, h - 10f, s - 6f, base + 34f, s - 6f, base + 16f);
                    path.cubicTo(s - 8f, base - a * .55f, s + 4f, base - a * 1.02f, s + 16f, base - b);
                    top.moveTo(s - 5f, base + 12f);
                    top.cubicTo(s - 8f, base - a * .55f, s + 4f, base - a * 1.02f, s + 16f, base - b);
                } else {
                    path.lineTo(s, base - pile(s));
                    top.moveTo(s, base - pile(s));
                }
                for (float x = (face ? s + 16f : s) + 6f; x <= w + 12f; x += 6f) {
                    float y = base - pile(x);
                    path.lineTo(x, y);
                    top.lineTo(x, y);
                }
                path.lineTo(w + 12f, h + 4f);
                path.close();
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(oil);
                paint.setAlpha(Math.round(255f * rise));
                canvas.drawPath(path, paint);
                line(canvas, top, 5f);
            }
            drops(canvas);
            if (picture == null) return;
            for (int i = 0; i < TALL.length; i++) cat(canvas, i);
        }

        private void cat(Canvas canvas, int i) {
            float tall = TALL[i], wide = tall * picture.getWidth() / picture.getHeight(), x = front - wide * .34f - GAP[i], phase = (time * 3.1f + PHASE[i]) % 1f;
            boolean runs = true;
            if (i == 2 && x > w * .46f) {
                if (stopped < 0f) {
                    stopped = time;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                runs = time - stopped > STAY;
                x = last();
            }
            if (x < -wide || x > w + wide) return;
            float hop = runs ? Math.abs((float) Math.sin(phase * Math.PI)) * tall * .2f : 0f;
            float squash = runs ? 1f - .1f * (float) Math.cos(phase * 2f * Math.PI) : 1f + .03f * (float) Math.sin(time * 9f);
            canvas.save();
            canvas.translate(x, base + 6f - hop);
            if (runs) canvas.rotate(i == 0 ? 7.5f : 3f);
            canvas.scale(1f / squash, squash);
            box.set(-wide / 2f, -tall, wide / 2f, 0f);
            paint.setAlpha(255);
            canvas.drawBitmap(picture, null, box, paint);
            canvas.restore();
            if (!runs) bubble(canvas, x, base - tall - 24f, time - stopped);
        }

        private void bubble(Canvas canvas, float x, float y, float age) {
            float a = InkGoo.ease(age / .16f) * InkGoo.ease((STAY - age) / .16f);
            if (a < .02f) return;
            paint.setTypeface(Ink.text(getContext(), 700));
            paint.setTextSize(15f);
            paint.setTextAlign(Paint.Align.CENTER);
            float half = paint.measureText(say) / 2f + 16f;
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(.6f + .4f * a, .6f + .4f * a, 0f, 24f);
            path.reset();
            path.addRoundRect(-half, -18f, half, 18f, 18f, 18f, Path.Direction.CW);
            top.reset();
            top.moveTo(-8f, 14f);
            top.lineTo(0f, 26f);
            top.lineTo(8f, 14f);
            top.close();
            path.op(top, Path.Op.UNION);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(oil);
            paint.setAlpha(Math.round(255f * a));
            canvas.drawPath(path, paint);
            paint.setColor(Ink.nightMilk());
            paint.setAlpha(Math.round(255f * a));
            canvas.drawText(say, 0f, 5.3f, paint);
            canvas.restore();
        }
    }
}
