package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.view.View;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.WeakHashMap;

final class InkTide implements InkWeather.Cloud {

    private static final WeakHashMap<InkTide, Boolean> ALL = new WeakHashMap<>();

    final Ink.Spring aim, lift = new Ink.Spring(0f, 170f, 9f), sway = new Ink.Spring(0f, 120f, 7f), lean = new Ink.Spring(0f, 46f, 5.2f);
    private final ArrayList<float[]> drops = new ArrayList<>();
    private final Path bead = new Path();
    private final Paint edgeLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    float edge, rest;
    private final WeakReference<View> host;
    private final WeakReference<Drawable> fresh;
    private final boolean hangs;
    private final float d;
    private final int[] at = new int[2];
    private float before = Float.NaN;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            aim.step(dt);
            lift.step(dt);
            sway.step(dt);
            lean.step(dt);
            boolean rains = fall(dt);
            Drawable paint = fresh.get();
            View view = host.get();
            if (paint == null || view == null || !view.isAttachedToWindow()) return false;
            paint.invalidateSelf();
            if (!aim.still(.002f) || !lift.still(.06f) || !sway.still(.06f) || !lean.still(.0012f) || rains) return true;
            aim.snap();
            lift.snap();
            sway.snap();
            lean.snap();
            return false;
        }
    };

    InkTide(View host, float rest, boolean hangs, Drawable fresh) {
        this.host = new WeakReference<>(host);
        this.fresh = new WeakReference<>(fresh);
        this.rest = rest;
        this.hangs = hangs;
        this.d = host.getResources().getDisplayMetrics().density;
        this.aim = new Ink.Spring(rest, 210f, 19f);
        ALL.put(this, Boolean.TRUE);
        lean.x = lean.to = InkWeather.now() * .17f;
        InkWeather.add(this);
    }

    float at() { return Ink.clamp(aim.x + lean.x, .12f, .88f); }

    float tilt() { return lean.x; }

    @Override public boolean seen() {
        View view = host.get();
        if (view == null || !view.isAttachedToWindow() || !view.isShown() || view.getWidth() == 0) return false;
        view.getLocationOnScreen(at);
        return Math.abs(at[0]) < view.getWidth() * .5f;
    }

    @Override public void lean(float x, float kick) {
        lean.to = x * .17f;
        if (kick != 0f) sway.v += kick * (hangs ? 95f : -60f);
        loop.wake();
    }

    @Override public boolean drip() {
        View view = host.get();
        if (!hangs || !drops.isEmpty() || view == null) return false;
        InkTok.free(view);
        drops.add(new float[]{0f, Float.NaN, 0f, 0f, 3.6f + (float) Math.random() * 1.9f, Float.MAX_VALUE, -1f, 0f});
        loop.wake();
        return true;
    }

    private static final float RIPE = .95f;

    private boolean fall(float dt) {
        if (drops.isEmpty()) return false;
        View view = host.get();
        float floor = view == null ? 0f : view.getRootView().getHeight() * 1.1f;
        for (int i = drops.size() - 1; i >= 0; i--) {
            float[] one = drops.get(i);
            one[0] += dt;
            if (one[0] < RIPE || Float.isNaN(one[1])) continue;
            if (one[6] >= 0f) {
                one[6] += dt;
                if (one[6] > .5f) drops.remove(i);
                continue;
            }
            if (view != null && ((int) one[7]++) % 4 == 0) {
                float found = InkTok.ledge(view.getRootView(), one[1] + offX, one[2] + offY - 6f * d);
                one[5] = found == Float.MAX_VALUE ? found : found - offY;
            }
            if (one[3] == 0f) sway.v -= 34f;
            one[3] = Math.min(one[3] + 1500f * d * dt, 1900f * d);
            one[2] += one[3] * dt;
            if (one[2] >= one[5]) {
                one[2] = one[5];
                one[6] = 0f;
            } else if (one[2] > floor) drops.remove(i);
        }
        return !drops.isEmpty();
    }

    private float offX, offY;

    private void burst(Canvas canvas, Paint paint, float[] one, int colour) {
        float t = one[6], x = one[1], y = one[2], k = Ink.clamp(t / .5f, 0f, 1f), wide = (7f + 15f * (float) Math.sqrt(k)) * d, high = 4.6f * d * (1f - k);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colour);
        bead.reset();
        bead.moveTo(x - wide, y + d);
        bead.cubicTo(x - wide * .5f, y, x - wide * .35f, y - high, x, y - high);
        bead.cubicTo(x + wide * .35f, y - high, x + wide * .5f, y, x + wide, y + d);
        bead.close();
        canvas.drawPath(bead, paint);
        for (int i = 0; i < 5; i++) {
            float luck = (one[4] * 37f + i * 13.7f) % 1f, vx = (i - 2f) * (34f + luck * 26f) * d, vy = -(120f + luck * 95f) * d;
            float px = x + vx * t, py = y + vy * t + 620f * d * t * t, r = (1.9f - .16f * Math.abs(i - 2)) * d * (1f - k * .55f);
            if (py < y + r) canvas.drawCircle(px, py, r, paint);
        }
    }

    void rain(Canvas canvas, Paint paint, float x, float y, int colour, float above) {
        View view = host.get();
        if (drops.isEmpty() || view == null) return;
        view.getLocationInWindow(at);
        offX = at[0];
        offY = at[1] - above;
        for (float[] one : drops) {
            if (one[6] >= 0f) { burst(canvas, paint, one, colour); continue; }
            float r = one[4] * d, k = InkGoo.ease(one[0] / RIPE);
            bead.reset();
            if (one[0] < RIPE || Float.isNaN(one[1])) {
                one[1] = x;
                one[2] = y + 14f * d * k;
                r *= .3f + .7f * k;
                float c = one[2] - r, wide = (5f + 8f * k) * d, neck = r * Ink.mix(.75f, -.22f, k * k);
                bead.moveTo(x - wide, y - 4f * d);
                bead.cubicTo(x - wide * .4f, y - 2f * d, x - neck, Math.max(y + 1.5f * d * k, c - r * 1.15f), x - r, c);
                bead.cubicTo(x - r, c + r * 1.33f, x + r, c + r * 1.33f, x + r, c);
                bead.cubicTo(x + neck, Math.max(y + 1.5f * d * k, c - r * 1.15f), x + wide * .4f, y - 2f * d, x + wide, y - 4f * d);
                bead.close();
            } else {
                x = one[1];
                float c = one[2] - r, tail = r * (1.7f + Math.min(1.5f, one[3] / (900f * d)));
                bead.moveTo(x, c - tail);
                bead.cubicTo(x + r * .3f, c - r * 1.1f, x + r, c - r * .7f, x + r, c);
                bead.cubicTo(x + r, c + r * 1.33f, x - r, c + r * 1.33f, x - r, c);
                bead.cubicTo(x - r, c - r * .7f, x - r * .3f, c - r * 1.1f, x, c - tail);
                bead.close();
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(colour);
            canvas.drawPath(bead, paint);
            float c = one[2] - r;
            edgeLine.setStyle(Paint.Style.STROKE);
            edgeLine.setStrokeCap(Paint.Cap.ROUND);
            edgeLine.setStrokeWidth(1.5f * d);
            edgeLine.setColor(Ink.rim());
            edgeLine.setAlpha(Math.round(210f * k));
            canvas.drawArc(x - r + .75f * d, c - r + .75f * d, x + r - .75f * d, c + r - .75f * d, 28f, 124f, false, edgeLine);
        }
    }

    float out() { return Ink.clamp(lift.x + sway.x, -13f, 26f) * d; }

    void settle(float where) {
        if (Math.abs(where - rest) < .004f) return;
        rest = where;
        aim.to = where;
        if (Float.isNaN(before)) aim.snap();
    }

    void arrive() {
        View view = host.get();
        if (view == null || !Motion.enabled(view.getContext())) return;
        lift.x = -13f;
        lift.v = 210f;
        loop.wake();
    }

    static void touch(float rawX, float rawY, boolean down, boolean up, float speed) {
        if (ALL.isEmpty()) return;
        for (InkTide one : ALL.keySet().toArray(new InkTide[0])) if (one != null) one.feel(rawX, rawY, down, up, speed);
    }

    private void feel(float rawX, float rawY, boolean down, boolean up, float speed) {
        View view = host.get();
        if (view == null || !view.isShown() || view.getWidth() == 0 || !Motion.enabled(view.getContext())) return;
        view.getLocationOnScreen(at);
        float w = view.getWidth(), sign = hangs ? 1f : -1f;
        if (at[0] > w * .6f || at[0] < -w * .6f) return;
        if (up) {
            aim.to = rest;
            lift.to = 0f;
            sway.v += sign * Ink.clamp(speed / d * .11f, -240f, 240f);
            before = rawY;
        } else {
            float near = 1f - Ink.clamp(Math.abs(rawY - at[1] - edge) / (330f * d), 0f, 1f);
            aim.to = Ink.mix(rest, Ink.clamp((rawX - at[0]) / w, .14f, .86f), Math.min(1f, near * 2.2f));
            lift.to = Ink.mix(1f, 16f, near * near);
            if (down) lift.v += Ink.mix(10f, 150f, near * near);
            else if (!Float.isNaN(before)) sway.v += sign * Ink.clamp((rawY - before) / d * 4.2f, -90f, 90f);
            before = rawY;
        }
        loop.wake();
    }
}
