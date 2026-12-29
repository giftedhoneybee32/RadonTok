package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

final class InkFly extends View {

    private static final float FLIGHT = .46f, PATIENCE = .6f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG), ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Ink.Spring swell = new Ink.Spring(0f, 260f, 15f);
    private final TextView source;
    private final String word;
    private final float d, small;
    private final float[] from = new float[2], to = new float[2];
    private final int[] spot = new int[2];
    private TextView target;
    private InkHead head;
    private float time, flown, last, speed;
    private boolean sunk;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return InkFly.this.step(dt); }
    };

    private InkFly(Context context, TextView source, FrameLayout root) {
        super(context);
        this.source = source;
        this.word = source.getText().toString();
        d = getResources().getDisplayMetrics().density;
        small = source.getTextSize();
        ink.setTypeface(Ink.head(context));
        ink.setColor(Ink.milk());
        paint.setColor(Ink.body());
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(4f * d);
        rim.setColor(Ink.rim());
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        place(source, root, from);
        swell.to = 1f;
    }

    static InkFly start(FrameLayout root, TextView source) {
        if (!Motion.enabled(root.getContext()) || !source.isShown() || source.getLayout() == null || source.getLineCount() > 1) return null;
        InkFly fly = new InkFly(root.getContext(), source, root);
        root.addView(fly, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        source.setAlpha(0f);
        fly.loop.wake();
        return fly;
    }

    boolean waiting() { return target == null && getParent() != null && time < PATIENCE; }

    void land(TextView title, InkHead head) {
        target = title;
        this.head = head;
        title.setAlpha(0f);
    }

    private void place(TextView view, View root, float[] out) {
        view.getLocationInWindow(spot);
        float x = spot[0] + view.getCompoundPaddingLeft(), y = spot[1] + view.getBaseline();
        root.getLocationInWindow(spot);
        out[0] = x - spot[0];
        out[1] = y - spot[1];
    }

    void finish() {
        loop.stop();
        source.setAlpha(1f);
        if (target != null) target.setAlpha(1f);
        if (getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) getParent();
            parent.post(() -> parent.removeView(this));
        }
    }

    private void morph(Canvas canvas, float left, float base, float size, float turn, float whole) {
        String next = target.getText().toString();
        if (whole <= 0f || next.equals(word)) { canvas.drawText(word, left, base, ink); return; }
        int same = 0, most = Math.min(word.length(), next.length());
        while (same < most && word.charAt(same) == next.charAt(same)) same++;
        if (same < 3) same = 0;
        if (same > 0) canvas.drawText(next, 0, same, left, base, ink);
        String gone = word.substring(same), come = next.substring(same);
        float at = left + ink.measureText(next, 0, same);
        letters(canvas, gone, at, base, size, 1f - turn, -1f);
        letters(canvas, come, at, base, size, turn, 1f);
        ink.setAlpha(255);
    }

    private void letters(Canvas canvas, String text, float x, float base, float size, float shown, float side) {
        int count = text.length();
        for (int i = 0; i < count; i++) {
            float late = count < 2 ? 0f : i / (float) (count - 1) * .55f;
            float own = side > 0f ? Ink.clamp((shown - late) / .45f, 0f, 1f) : Ink.clamp((shown - (.55f - late)) / .45f, 0f, 1f);
            if (own > 0f) {
                float eased = own * own * (3f - 2f * own);
                ink.setAlpha(Math.round(255 * eased));
                canvas.drawText(text, i, i + 1, x, base + side * (1f - eased) * size * .55f, ink);
            }
            x += ink.measureText(text, i, i + 1);
        }
    }

    private float wide(float turn) {
        float now = ink.measureText(word);
        if (target == null) return now;
        return Ink.mix(now, Math.min(ink.measureText(target.getText().toString()), getWidth() - to[0] - 20f * d), turn);
    }

    private boolean step(float dt) {
        time += dt;
        swell.step(dt);
        if (target == null) {
            if (time > PATIENCE) swell.to = 0f;
            if (time > PATIENCE + .22f) { finish(); return false; }
        } else if (target.isLaidOut() && target.getWidth() > 0) {
            flown = Math.min(1f, flown + dt / FLIGHT);
            if (flown >= 1f) {
                place(target, (View) getParent(), to);
                finish();
                return false;
            }
        }
        invalidate();
        return isAttachedToWindow();
    }

    private static float ease(float t) {
        return t < .5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    @Override protected void onDraw(Canvas canvas) {
        float p = ease(flown);
        if (target != null && target.isLaidOut()) place(target, (View) getParent(), to);
        else { to[0] = from[0]; to[1] = from[1]; }
        float size = target == null ? small : Ink.mix(small, target.getTextSize(), p);
        ink.setTextSize(size);
        float turn = target == null ? 0f : Ink.clamp((flown - .12f) / .72f, 0f, 1f);
        float text = wide(turn), left = Ink.mix(from[0], to[0], p) + (float) Math.sin(p * Math.PI) * 26f * d, base = Ink.mix(from[1], to[1], p);
        float pace = Math.abs(base - last) / Math.max(1f, getHeight());
        speed = last == 0f ? 0f : speed * .6f + pace * .4f;
        last = base;
        float stretch = Math.min(.5f, speed * 7f), full = Math.max(0f, swell.x);
        float w = (text + 34f * d) * Ink.mix(.7f, 1f, full) * (1f - stretch * .12f), h = Math.max(size * 1.75f, 40f * d) * Ink.mix(.4f, 1f, full) * (1f + stretch * .55f);
        float cx = left + text / 2f, cy = base - size * .31f;
        if (!sunk && head != null && flown > .12f && head.getWidth() > 0) {
            head.getLocationInWindow(spot);
            float x = spot[0], y = spot[1];
            ((View) getParent()).getLocationInWindow(spot);
            x -= spot[0];
            y -= spot[1];
            if (cy - h / 2f < y + head.edge(cx - x) + 6f * d) {
                sunk = true;
                head.splash(cx - x, w / 2f);
            }
        }
        Ink.capsule(path, cx, cy, w, h, stretch * 14f * d);
        float fade = 1f - Ink.clamp((p - .72f) / .2f, 0f, 1f);
        paint.setAlpha(Math.round(255 * Ink.clamp(full * 2f, 0f, 1f)));
        canvas.drawPath(path, paint);
        rim.setAlpha(Math.round(255 * fade * Ink.clamp(full, 0f, 1f)));
        canvas.drawPath(path, rim);
        if (target == null) canvas.drawText(word, left, base, ink);
        else morph(canvas, left, base, size, turn, turn);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        loop.stop();
        source.setAlpha(1f);
        if (target != null) target.setAlpha(1f);
    }
}
