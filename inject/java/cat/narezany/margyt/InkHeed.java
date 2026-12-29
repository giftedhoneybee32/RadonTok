package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;

public final class InkHeed extends InkTok.Shape {

    private static final int HEEDED = 0x7e0c08ec;

    private final Path edge = new Path(), part = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] here = new int[2], there = new int[2];
    private final Ink.Spring sag = new Ink.Spring(0f, 150f, 8f);
    private WeakReference<View> card = new WeakReference<>(null);
    private long since;
    private int turns;
    private float was = Float.NaN;
    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            View view = host.get();
            if (view == null || !view.isAttachedToWindow()) return false;
            sag.step(dt);
            if (++turns % 6 == 1) dress((ViewGroup) view);
            invalidateSelf();
            return view.isShown();
        }
    };

    private InkHeed(View host) {
        super(host, InkTok.surface());
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
    }

    public static void born(View root) {
        try {
            if (!InkTok.wanted() || !(root instanceof ViewGroup) || root.getTag(HEEDED) != null) return;
            final InkHeed made = new InkHeed(root);
            root.setTag(HEEDED, made);
            root.setBackground(made);
            ((ViewGroup) root).setClipChildren(false);
            ((ViewGroup) root).setClipToPadding(false);
            root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {
                    made.since = SystemClock.uptimeMillis();
                    made.sag.v = 60f;
                    made.loop.wake();
                }

                @Override public void onViewDetachedFromWindow(View view) { made.loop.stop(); }
            });
        } catch (Throwable error) {
            Diary.note("ink heed: " + error);
        }
    }

    private void dress(ViewGroup root) {
        try {
            View body = root.findViewById(InkTok.id(root, "lju"));
            if (body == null) return;
            card = new WeakReference<>(body);
            for (View up = body; up != null && up != root; up = InkTok.parent(up)) {
                if (up.getBackground() != null) up.setBackground(null);
                if (up.getElevation() != 0f) up.setElevation(0f);
                if (up instanceof ViewGroup) ((ViewGroup) up).setClipChildren(false);
            }
            InkFace.chips(body, 0, Ink.hush());
            if (root.getBackground() != this) root.setBackground(this);
        } catch (RuntimeException error) {
            Diary.detail("ink heed dress: " + error);
        }
    }

    private float left() {
        Object held = NativeRead.field(host.get(), "LLJJJIL");
        long whole = held instanceof Number ? ((Number) held).longValue() : 0L, gone = SystemClock.uptimeMillis() - since;
        if (whole < 800L || whole > 60000L) whole = 5000L;
        return Math.min(1f, gone / 380f) * Ink.clamp(1f - gone / (float) whole, 0f, 1f);
    }

    @Override public boolean getPadding(Rect padding) { return false; }

    @Override public void draw(Canvas canvas) {
        View root = host.get(), body = card.get();
        if (root == null || body == null || body.getWidth() == 0) return;
        root.getLocationInWindow(here);
        body.getLocationInWindow(there);
        float l = there[0] - here[0], t = there[1] - here[1], r = l + body.getWidth(), b = t + body.getHeight(), up = -here[1];
        if (!Float.isNaN(was) && Math.abs(t - was) < 300f * d) sag.v += Ink.clamp((t - was) / d * .9f, -14f, 14f);
        was = t;
        if (b < up - 6f * d) return;
        float q = Math.min(28f * d, (b - t) / 2f), deep = b + (8f + Ink.clamp(sag.x, -4f, 7f)) * d, m = (l + r) / 2f, reach = Math.max((r - l) / 2f - q * 1.16f, (r - l) * .16f), low = b - q, side = low + (deep - low) * .64f;
        paint.setColor(InkTok.surface());
        path.reset();
        path.moveTo(l, t + q);
        path.arcTo(l, t, l + q * 2f, t + q * 2f, 180f, 90f, false);
        path.lineTo(r - q, t);
        path.arcTo(r - q * 2f, t, r, t + q * 2f, 270f, 90f, false);
        path.lineTo(r, low);
        path.cubicTo(r, side, m + reach, deep, m, deep);
        path.cubicTo(m - reach, deep, l, side, l, low);
        path.close();
        canvas.drawPath(path, paint);
        edge.reset();
        edge.moveTo(l, low);
        edge.cubicTo(l, side, m - reach, deep, m, deep);
        edge.cubicTo(m + reach, deep, r, side, r, low);
        measure.setPath(edge, false);
        float whole = measure.getLength(), skip = q * .5f, share = left();
        if (share > .004f) {
            part.reset();
            measure.getSegment(skip, skip + Math.max(1f, (whole - skip * 2f) * share), part, true);
            int kept = canvas.save();
            canvas.clipPath(path);
            rim.setColor(Ink.rim());
            rim.setStrokeWidth(8f * d);
            canvas.drawPath(part, rim);
            canvas.restoreToCount(kept);
        }
        float tall = t - up;
        if (tall < 2f * d) return;
        float x = l + 36f * d, w = 31f * d * Ink.clamp(60f * d / Math.max(40f * d, tall), .55f, 1.05f), wide = x + w;
        path.reset();
        path.moveTo(x - 104f * d, up - 1f);
        path.cubicTo(x - 60f * d, up - 1f, x - w, up + tall * .24f, x - w, up + tall * .62f);
        path.cubicTo(x - w, t + 3f * d, l, t + 7f * d, l, t + q);
        path.lineTo(wide + 22f * d, t + q);
        path.lineTo(wide + 22f * d, t + .5f * d);
        path.cubicTo(wide + 8f * d, t + .5f * d, wide, t - 2f * d, wide, up + tall * .62f);
        path.cubicTo(wide, up + tall * .24f, x + 60f * d, up - 1f, x + 104f * d, up - 1f);
        path.close();
        canvas.drawPath(path, paint);
    }
}
