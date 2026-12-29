package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

final class InkDrop extends View {

    private static final int IDLE = 0, SWELL = 1, FALL = 2, GROW = 3, BAR = 4, CLOSING = 5, DONE = 6, UNDO = 7, SHRINK = 8, RISE = 9;

    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG), small = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), scar = new Path(), part = new Path(), check = new Path();
    private final android.graphics.PathMeasure measure = new android.graphics.PathMeasure();
    private final Ink.Spring y = new Ink.Spring(-20, 150, 13), w = new Ink.Spring(30, 210, 15), h = new Ink.Spring(30, 260, 19),
            p = new Ink.Spring(0, 60, 15), sc = new Ink.Spring(0, 320, 17);
    private final float d, k, low;
    private float wide = 252f, tall = 54f, shown, time, back;
    private int phase = IDLE;
    private boolean stuck = true, cross, noted;
    private StaticLayout words;
    private CharSequence line = "", under = "";
    private Runnable gone, settled;
    private float hold = 1.25f;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            InkDrop.this.step(dt);
            invalidate();
            boolean calm = phase == BAR && y.still(.05f) && w.still(.1f) && h.still(.05f) && p.still(.0004f) && sc.still(.05f) && shown >= 1f;
            return phase != IDLE && !calm && isAttachedToWindow();
        }
    };

    InkDrop(Context context, float topDp, float lower) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        k = (topDp + 38f) / 78f;
        low = topDp + 38f + lower;
        ink.setColor(Ink.body());
        rim.setColor(Ink.rim());
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        rim.setStrokeWidth(11f);
        tick.setColor(Ink.rim());
        tick.setStyle(Paint.Style.STROKE);
        tick.setStrokeCap(Paint.Cap.ROUND);
        tick.setStrokeJoin(Paint.Join.ROUND);
        tick.setStrokeWidth(3.4f);
        float scale = getResources().getDisplayMetrics().scaledDensity / d;
        big.setColor(Ink.milk());
        big.setTextSize(15f * scale);
        big.setTypeface(Ink.text(context, 600));
        small.setColor(Ink.dim());
        small.setTextSize(13f * scale);
        small.setTypeface(Ink.text(context, 500));
        check.moveTo(-8f, .5f);
        check.lineTo(-2.5f, 6f);
        check.lineTo(8.5f, -5.5f);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    static int height(float topDp) { return Math.round(topDp + 180f); }

    void onGone(Runnable action) { gone = action; }

    void onSettled(Runnable action) { settled = action; }

    boolean barred() { return phase == BAR; }

    boolean leaving() { return phase >= CLOSING; }

    float centre() { return low; }

    float right() { return wide / 2f; }

    void words(CharSequence title, CharSequence second, boolean stop) {
        line = title == null ? "" : title;
        under = second == null ? "" : second;
        cross = stop;
        setContentDescription(under.length() > 0 ? line + ", " + under : line);
        invalidate();
    }

    void message(CharSequence text, float screen) {
        words = null;
        float room = Math.min(330f, screen - 32f) - 40f;
        float natural = Layout.getDesiredWidth(text, big);
        words = new StaticLayout(text, big, (int) Math.ceil(Math.min(room, natural + 1f)), Layout.Alignment.ALIGN_CENTER, 1f, 2f, false);
        wide = Math.max(76f, words.getWidth() + 40f);
        tall = Math.max(42f, words.getHeight() + 22f);
        setContentDescription(text);
    }

    void start() {
        phase = SWELL;
        time = 0;
        y.x = -20f;
        y.to = 20f * k;
        loop.wake();
    }

    void arrive() {
        phase = GROW;
        stuck = false;
        time = 0;
        y.k = 150f;
        y.c = 13f;
        y.x = low;
        y.to = low;
        y.v = -330f;
        w.x = 46f;
        h.x = 62f;
        w.to = wide;
        h.to = tall;
        w.v = 280f;
        h.v = -190f;
        loop.wake();
    }

    void bump() {
        if (phase != BAR) return;
        h.v += 170f;
        w.v += 260f;
        y.v -= 160f;
        loop.wake();
    }

    void resume(float progress) {
        phase = BAR;
        stuck = false;
        shown = 1f;
        y.x = y.to = low;
        w.x = w.to = wide;
        h.x = h.to = tall;
        p.x = p.to = progress;
        invalidate();
    }

    void goal(float value) {
        if (phase >= CLOSING) return;
        p.to = Ink.clamp(value, 0f, 1f);
        loop.wake();
    }

    void finish(CharSequence note) {
        if (phase != BAR && phase != GROW) { retreat(); return; }
        noted = note != null && note.length() > 0;
        if (noted) {
            line = Local.of("Сохранено");
            under = note;
            hold = 2.6f;
        }
        cross = false;
        p.k = 140f;
        p.c = 22f;
        p.to = 1f;
        phase = CLOSING;
        time = 0;
        setContentDescription(noted ? line + ", " + under : Local.of("Загрузка завершена"));
        loop.wake();
    }

    void retreat() {
        if (phase == IDLE || phase >= UNDO) return;
        if (phase <= FALL) { shrink(); loop.wake(); return; }
        cross = false;
        p.k = 240f;
        p.c = 26f;
        p.to = 0f;
        phase = UNDO;
        time = 0;
        loop.wake();
    }

    private void shrink() {
        w.to = 26f;
        h.to = 26f;
        phase = SHRINK;
        time = 0;
    }

    private void step(float dt) {
        time += dt;
        y.step(dt);
        w.step(dt);
        h.step(dt);
        p.step(dt);
        sc.step(dt);
        if (phase == SWELL && time > .26f) {
            phase = FALL;
            y.k = 120f;
            y.c = 11.5f;
            y.to = low;
            time = 0;
        } else if (phase == FALL) {
            if (stuck && y.x > 47f * k) {
                stuck = false;
                sc.x = 15f;
                sc.v = -40f;
                sc.to = 0f;
            }
            if (y.x > low - 8f) {
                phase = GROW;
                w.to = wide;
                h.to = tall;
                w.v = 280f;
                h.v = -190f;
                time = 0;
            }
        } else if (phase == GROW) {
            if (time > .2f) shown = Math.min(1f, shown + dt * 6f);
            if (time > .5f) {
                phase = BAR;
                if (settled != null) settled.run();
            }
        } else if (phase == BAR) {
            shown = Math.min(1f, shown + dt * 6f);
        } else if (phase == CLOSING) {
            back = Ink.clamp((time - .32f) / .34f, 0f, 1f);
            if (!noted && time > .2f) shown = Math.max(0f, shown - dt * 7f);
            if (time > .62f) {
                if (!noted) {
                    w.to = 54f;
                    w.k = 230f;
                    w.c = 23f;
                    h.v = 90f;
                }
                phase = DONE;
                time = 0;
            }
        } else if (phase == DONE) {
            back = Math.min(1f, back + dt * 4f);
            if (time > hold) shown = Math.max(0f, shown - dt * 8f);
            if (time > hold + (noted ? .12f : 0f)) shrink();
        } else if (phase == UNDO) {
            shown = Math.max(0f, shown - dt * 7f);
            if (time > .24f) shrink();
        } else if (phase == SHRINK) {
            shown = Math.max(0f, shown - dt * 8f);
            if (time > .17f) {
                y.k = 95f;
                y.c = 13f;
                y.to = -24f;
                y.v = 70f;
                phase = RISE;
                time = 0;
            }
        } else if (phase == RISE) {
            if (!stuck && y.x < 40f * k) { stuck = true; sc.x = 0; }
            if (time > .75f) {
                phase = IDLE;
                if (gone != null) post(gone);
            }
        }
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        loop.stop();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (phase != IDLE) loop.wake();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (phase == IDLE) return;
        canvas.save();
        canvas.scale(d, d);
        float cx = getWidth() / d / 2f, cy = y.x, stretch = Ink.clamp(Math.abs(y.v) / 900f, 0f, .42f);
        float wx = Math.max(2f, w.x * (1f - stretch * .55f)), hx = Math.max(2f, h.x * (1f + stretch));
        if (stuck) {
            float far = Ink.clamp((y.x - 6f * k) / (42f * k), 0f, 1f);
            float waist = Ink.mix(wx * .5f, 1.6f, far * far), base = Ink.mix(17f, 30f, (float) Math.sin(far * 3.14f) * .6f + .4f);
            Ink.neck(body, cx, -2f, base, waist, Math.max(cy, -14f), wx / 2f, hx / 2f);
        } else {
            float sag = Ink.clamp(-w.v * .01f, -6f, 6f) * Ink.clamp((wx - hx) / 90f, 0f, 1f);
            Ink.capsule(body, cx, cy, wx, hx, sag);
        }
        canvas.drawPath(body, ink);
        if (!stuck && sc.x > .4f) {
            scar.reset();
            scar.moveTo(cx - 30f, -1f);
            scar.cubicTo(cx - 12f, -1f, cx - 7f, sc.x, cx, sc.x);
            scar.cubicTo(cx + 7f, sc.x, cx + 12f, -1f, cx + 30f, -1f);
            scar.close();
            canvas.drawPath(scar, ink);
        }
        if (!stuck && words == null && phase >= GROW && phase <= UNDO) {
            measure.setPath(body, false);
            float length = measure.getLength(), half = length / 2f, amount = Ink.clamp(p.x, 0f, 1f);
            float on = phase == CLOSING || phase == DONE ? Ink.mix(half * amount, length, back) : half * amount;
            if (on > 1f) {
                part.reset();
                measure.getSegment(0, on, part, true);
                canvas.save();
                canvas.clipPath(body);
                canvas.drawPath(part, rim);
                canvas.restore();
            }
        }
        if (shown > 0f) text(canvas, cx, cy);
        if (phase == DONE && !noted) {
            float t = Ink.clamp((time - .12f) / .16f, 0f, 1f), s = Ink.mix(.5f, 1.15f, t);
            canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(s, s);
            tick.setAlpha(Math.round(255 * t));
            canvas.drawPath(check, tick);
            canvas.restore();
        }
        canvas.restore();
    }

    private void text(Canvas canvas, float cx, float cy) {
        int alpha = Math.round(255 * shown);
        big.setAlpha(alpha);
        small.setAlpha(alpha);
        if (words != null) {
            canvas.save();
            canvas.translate(cx - words.getWidth() / 2f, cy - words.getHeight() / 2f);
            words.draw(canvas);
            canvas.restore();
            return;
        }
        float left = cx - wide / 2f + 24f, right = cx + wide / 2f - (cross ? 52f : 24f);
        CharSequence a = TextUtils.ellipsize(line, big, right - left, TextUtils.TruncateAt.END);
        if (under.length() > 0) {
            CharSequence b = TextUtils.ellipsize(under, small, right - left, TextUtils.TruncateAt.START);
            canvas.drawText(a, 0, a.length(), left, cy - 1.5f, big);
            canvas.drawText(b, 0, b.length(), left, cy + 15.5f, small);
        } else canvas.drawText(a, 0, a.length(), left, cy + 5.5f, big);
        if (!cross) return;
        float x = cx + wide / 2f - 28f, arm = 5.5f;
        tick.setColor(Ink.milk());
        tick.setAlpha(Math.round(200 * shown));
        tick.setStrokeWidth(2.4f);
        canvas.drawLine(x - arm, cy - arm, x + arm, cy + arm, tick);
        canvas.drawLine(x + arm, cy - arm, x - arm, cy + arm, tick);
        tick.setColor(Ink.rim());
        tick.setStrokeWidth(3.4f);
    }
}
