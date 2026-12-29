package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;

final class InkPool extends Drawable {

    private final ViewGroup list;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Ink.Spring pull = new Ink.Spring(0f, 340f, 15f);
    private final float d;
    private View held;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            pull.step(dt);
            boolean busy = !pull.still(.004f);
            if (!busy) {
                pull.snap();
                if (pull.to == 0f) held = null;
            }
            invalidateSelf();
            return busy && list.isAttachedToWindow();
        }
    };

    InkPool(ViewGroup list, int colour) {
        this.list = list;
        this.d = list.getResources().getDisplayMetrics().density;
        paint.setColor(colour);
    }

    Drawable touch(View row) { return new Touch(row); }

    static boolean owns(Drawable drawable) { return drawable instanceof Touch; }

    private void press(View row, boolean down) {
        if (!Motion.enabled(row.getContext())) return;
        if (down) {
            held = row;
            pull.k = 340f;
            pull.c = 17f;
            pull.to = 1f;
        } else {
            if (held != row) return;
            pull.k = 300f;
            pull.c = 11f;
            pull.to = 0f;
            if (pull.x < .5f) pull.v += 9f;
        }
        loop.wake();
    }

    static void shape(Path path, float w, float h, float t, float b, float y0, float y1, boolean above, boolean below, float a, float d) {
        t = Math.min(t, h / 2f);
        b = Math.min(b, h - t);
        float in = 13f * d * a, out = (above ? 3.5f : 1f) * d * a, row = y1 - y0;
        float up = Math.min(26f * d, row * .46f), down = above && !below ? Math.max(12f * d, Math.min(up, row - b)) : up;
        float sag = below ? 0f : 7f * d * a;
        path.reset();
        path.moveTo(t, 0f);
        path.lineTo(w - t, 0f);
        path.arcTo(w - t * 2f, 0f, w, t * 2f, 270f, 90f, false);
        if (above) {
            path.lineTo(w, y0 - up);
            path.cubicTo(w, y0 - up * .45f, w - in, y0 - up * .4f, w - in, y0);
            path.cubicTo(w - in, y0 + down * .4f, w + (below ? out : 0f), y0 + down * .35f, w + (below ? out : 0f), y0 + down);
        }
        if (below) {
            path.cubicTo(w + (above ? out : 0f), y0 + (above ? down : t), w + out, y1 - up * 1.2f, w + out * .8f, y1 - up);
            path.cubicTo(w + out * .4f, y1 - up * .35f, w - in, y1 - up * .4f, w - in, y1);
            path.cubicTo(w - in, y1 + up * .4f, w, y1 + up * .45f, w, y1 + up);
        }
        path.lineTo(w, h - b);
        path.arcTo(w - b * 2f, h - b * 2f, w, h, 0f, 90f, false);
        float c = w / 2f, reach = Math.max(0f, c - b);
        path.cubicTo(c + reach * .55f, h, c + reach * .55f, h + sag, c, h + sag);
        path.cubicTo(c - reach * .55f, h + sag, c - reach * .55f, h, b, h);
        path.arcTo(0f, h - b * 2f, b * 2f, h, 90f, 90f, false);
        if (below) {
            path.lineTo(0f, y1 + up);
            path.cubicTo(0f, y1 + up * .45f, in, y1 + up * .4f, in, y1);
            path.cubicTo(in, y1 - up * .4f, -out * .4f, y1 - up * .35f, -out * .8f, y1 - up);
            path.cubicTo(-out, y1 - up * 1.2f, above ? -out : 0f, y0 + (above ? down : t), above ? -out : 0f, y0 + (above ? down : t));
        }
        if (above) {
            path.lineTo(below ? -out : 0f, y0 + down);
            path.cubicTo(below ? -out : 0f, y0 + down * .35f, in, y0 + down * .4f, in, y0);
            path.cubicTo(in, y0 - up * .4f, 0f, y0 - up * .45f, 0f, y0 - up);
        }
        path.lineTo(0f, t);
        path.arcTo(0f, 0f, t * 2f, t * 2f, 180f, 90f, false);
        path.close();
    }

    @Override public void draw(Canvas canvas) {
        Rect box = getBounds();
        if (box.isEmpty()) return;
        int first = -1, last = -1, count = list.getChildCount(), shown = 0;
        for (int i = 0; i < count; i++) {
            View one = list.getChildAt(i);
            if (one.getVisibility() == View.GONE || one.getHeight() <= 0) continue;
            if (first < 0) first = i;
            last = i;
            shown++;
        }
        if (first < 0) return;
        float w = box.width(), h = box.height(), y0 = 0f, y1 = h, a = 0f;
        boolean above = false, below = false;
        View row = held;
        int at = row == null ? -1 : list.indexOfChild(row);
        if (at >= 0 && row.getVisibility() == View.VISIBLE) {
            a = pull.x;
            y0 = row.getTop();
            y1 = row.getBottom();
            int end = at;
            for (int i = at + 1; i < count; i++) {
                View next = list.getChildAt(i);
                if (next.getVisibility() == View.GONE || next.getHeight() <= 0) continue;
                if (next.isClickable()) break;
                y1 = next.getBottom();
                end = i;
            }
            above = at > first;
            below = end < last;
        }
        shape(path, w, h, 20f * d, (shown == 1 ? 30f : 38f) * d, y0, y1, above, below, a, d);
        canvas.save();
        canvas.translate(box.left, box.top);
        canvas.drawPath(path, paint);
        canvas.restore();
    }

    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    private final class Touch extends Drawable {
        private final View row;
        private boolean down;

        Touch(View row) { this.row = row; }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int one : state) if (one == android.R.attr.state_pressed) now = true;
            now &= row.isClickable();
            if (now == down) return false;
            down = now;
            press(row, now);
            return true;
        }

        @Override public void draw(Canvas canvas) { }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSPARENT; }
    }
}
