package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

final class InkZoom extends View {
    static final int WIDE = 162, TALL = 48;

    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path(), line = new Path();
    private final Ink.Spring left = new Ink.Spring(0f, 210f, 21f), right = new Ink.Spring(0f, 210f, 21f), drip = new Ink.Spring(1f, 170f, 9f), shown = new Ink.Spring(0f, 200f, 20f);
    private final float d;
    private int chosen = -1;
    private float zoom;
    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            left.step(dt);
            right.step(dt);
            drip.step(dt);
            shown.step(dt);
            float s = Ink.clamp(shown.x, 0f, 1.1f);
            setScaleX(.7f + .3f * s);
            setScaleY(.7f + .3f * s);
            setAlpha(Ink.clamp(s, 0f, 1f));
            if (s < .02f && shown.to == 0f) setVisibility(INVISIBLE);
            invalidate();
            return isAttachedToWindow() && (!left.still(.4f) || !right.still(.4f) || !drip.still(.01f) || !shown.still(.002f));
        }
    };

    InkZoom(Context context) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        words.setTextAlign(Paint.Align.CENTER);
        words.setTextSize(18f * d);
        words.setTypeface(Ink.head(context));
        setVisibility(INVISIBLE);
        setClickable(true);
    }

    static float[] stops(float least, float most) { return most >= 2f ? new float[] {least, 1f, 2f} : new float[] {least, 1f}; }

    static int near(float[] stops, float zoom) {
        int best = 0;
        for (int i = 1; i < stops.length; i++) if (Math.abs(Math.log(stops[i] / zoom)) < Math.abs(Math.log(stops[best] / zoom))) best = i;
        return best;
    }

    static String name(float stop, float zoom, boolean on) {
        float value = on ? Math.round(zoom * 10f) / 10f : stop;
        String text = value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value).replace('.', ',');
        return on ? text + "×" : text;
    }

    private void aim(int next) {
        float[] stops = stops(Shot.least(), Shot.most());
        float one = WIDE * d / stops.length, middle = one * (next + .5f), half = 23f * d;
        boolean first = chosen < 0, forward = middle + half > right.to;
        if (next == chosen) return;
        chosen = next;
        left.to = middle - half;
        right.to = middle + half;
        if (first || !Motion.enabled(getContext())) {
            left.snap();
            right.snap();
            invalidate();
            return;
        }
        right.k = forward ? 340f : 150f;
        left.k = forward ? 150f : 340f;
        drip.v -= 7f;
        loop.wake();
    }

    void tell(float now, boolean visible) {
        boolean show = visible && now > 0f;
        if (show && getVisibility() != VISIBLE) setVisibility(VISIBLE);
        float to = show ? 1f : 0f;
        if (shown.to != to) {
            shown.to = to;
            if (!Motion.enabled(getContext())) shown.snap();
            loop.wake();
        }
        if (!show || Math.abs(now - zoom) < .02f && chosen >= 0) return;
        zoom = now;
        aim(near(stops(Shot.least(), Shot.most()), now));
        invalidate();
    }

    @Override protected void onMeasure(int width, int height) { setMeasuredDimension(Math.round(WIDE * d), Math.round(TALL * d)); }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (shown.to == 0f) return false;
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            float[] stops = stops(Shot.least(), Shot.most());
            int hit = Math.max(0, Math.min(stops.length - 1, (int) (event.getX() / getWidth() * stops.length)));
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            Shot.zoom(stops[hit]);
        }
        return true;
    }

    @Override protected void onDraw(Canvas canvas) {
        float[] stops = stops(Shot.least(), Shot.most());
        float one = WIDE * d / stops.length, mid = getHeight() / 2f - 1.6f * d;
        if (chosen >= 0 && right.x - left.x > 8f * d) {
            float w = right.x - left.x, rest = right.to - left.to, h = 34f * d * Ink.clamp(1f - (w - rest) / Math.max(1f, rest) * .22f, .7f, 1.06f);
            InkTab.drop(canvas, shape, line, body, rim, (left.x + right.x) / 2f, mid, w, h, 3.5f * d * Ink.clamp(drip.x, -.6f, 2.6f), Ink.BLACK, d);
        }
        for (int i = 0; i < stops.length; i++) {
            boolean on = i == chosen;
            float middle = one * (i + .5f), inside = on ? 1f : 0f;
            words.setShadowLayer(inside == 1f ? 0f : 5f * d, 0f, d, 0xB0000000);
            words.setColor(on ? Ink.nightMilk() : 0xFFFFFFFF);
            canvas.drawText(name(stops[i], zoom, on), middle, mid - (words.ascent() + words.descent()) / 2f, words);
        }
    }
}
