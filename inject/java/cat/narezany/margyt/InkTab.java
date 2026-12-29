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
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

final class InkTab extends Drawable {

    private static final int WORN = 0x7e0c0825, PICKED = 0x7e0c0826;
    private static final ArrayList<WeakReference<ViewGroup>> ROWS = new ArrayList<>();

    private final WeakReference<ViewGroup> owner;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path(), line = new Path();
    private final Ink.Spring left = new Ink.Spring(0f, 210f, 21f), right = new Ink.Spring(0f, 210f, 21f), drip = new Ink.Spring(1f, 170f, 9f);
    private final float d, size, tall;
    private final boolean icons;
    private final int body;
    private final Rect spot = new Rect();
    private int chosen = -1;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            left.step(dt);
            right.step(dt);
            drip.step(dt);
            boolean busy = !left.still(.4f) || !right.still(.4f) || !drip.still(.01f);
            if (!busy) { left.snap(); right.snap(); drip.snap(); }
            invalidateSelf();
            ViewGroup row = owner.get();
            return busy && row != null && row.isAttachedToWindow();
        }
    };

    private InkTab(ViewGroup row, boolean icons, float size, float tall, int body) {
        this.owner = new WeakReference<>(row);
        this.d = row.getResources().getDisplayMetrics().density;
        this.icons = icons;
        this.size = size;
        this.tall = tall;
        this.body = body;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
    }

    static void wear(ViewGroup row, boolean icons, float size, float tall, int body) {
        hush(row);
        Object known = row.getTag(WORN);
        if (known instanceof InkTab) {
            if (row.getBackground() != known) row.setBackground((InkTab) known);
            return;
        }
        InkTab made = new InkTab(row, icons, size, tall, body);
        row.setTag(WORN, made);
        row.setBackground(made);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        ROWS.add(new WeakReference<>(row));
        made.look();
    }

    static void folders(ViewGroup row, View chosen) { folders(row, chosen, InkTok.surface()); }

    static void folders(ViewGroup row, View chosen, int body) {
        row.setTag(PICKED, chosen);
        for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i).getBackground() != null) row.getChildAt(i).setBackground(null);
        wear(row, false, 0f, 34f, body);
    }

    static void frame() {
        for (int i = ROWS.size() - 1; i >= 0; i--) {
            ViewGroup one = ROWS.get(i).get();
            if (one == null) { ROWS.remove(i); continue; }
            if (one.isAttachedToWindow() && one.isShown() && one.getTag(WORN) instanceof InkTab) ((InkTab) one.getTag(WORN)).look();
        }
    }

    private void look() {
        ViewGroup row = owner.get();
        if (row == null || row.getWidth() == 0) return;
        int now = -1;
        Object held = row.getTag(PICKED);
        boolean whole = held instanceof View && ((View) held).getParent() == row;
        if (whole) {
            now = row.indexOfChild((View) held);
            for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i).getBackground() != null) row.getChildAt(i).setBackground(null);
        } else for (int i = 0; i < row.getChildCount(); i++) if (picked(row.getChildAt(i), 0)) { now = i; break; }
        if (now < 0) return;
        View tab = row.getChildAt(now);
        float centre = tab.getLeft() + tab.getWidth() / 2f, half;
        if (whole) half = tab.getWidth() / 2f;
        else if (icons) half = Math.min(tab.getWidth() / 2f, 25f * d);
        else {
            for (int i = 0; i < row.getChildCount(); i++) {
                TextView word = InkFeed.word(row.getChildAt(i), 0);
                if (word != null && size > 0f) InkTok.head(word, size);
            }
            TextView word = InkFeed.word(tab, 0);
            if (word == null || word.getLayout() == null || word.getWidth() == 0) return;
            spot.set(0, 0, word.getWidth(), word.getHeight());
            row.offsetDescendantRectToMyCoords(word, spot);
            centre = spot.left + word.getCompoundPaddingLeft() + (word.getWidth() - word.getCompoundPaddingLeft() - word.getCompoundPaddingRight()) / 2f;
            half = Math.min(tab.getWidth() / 2f, Math.min(word.getLayout().getLineWidth(0), word.getWidth()) / 2f + 13f * d);
        }
        float l = centre - half, r = centre + half;
        boolean first = chosen < 0;
        if (now == chosen && Math.abs(l - left.to) < .5f && Math.abs(r - right.to) < .5f) return;
        boolean forward = r > right.to, moved = now != chosen;
        chosen = now;
        left.to = l;
        right.to = r;
        if (first || !Motion.enabled(row.getContext())) {
            left.snap();
            right.snap();
            invalidateSelf();
            return;
        }
        right.k = forward ? 340f : 150f;
        left.k = forward ? 150f : 340f;
        if (moved) {
            drip.v -= 7f;
            InkRise.tab(row, forward ? 1 : -1);
        }
        loop.wake();
    }

    private static boolean picked(View view, int depth) {
        if (view.getVisibility() != View.VISIBLE) return false;
        if (view.isSelected()) return true;
        return false;
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (chosen < 0 || right.x - left.x < 8f * d) return;
        float w = right.x - left.x, rest = right.to - left.to, h = Math.min(tall * d, b.height() - 6.5f * d) * Ink.clamp(1f - (w - rest) / Math.max(1f, rest) * .22f, .7f, 1.06f);
        float cx = (left.x + right.x) / 2f, sag = 3.5f * d * Ink.clamp(drip.x, -.6f, 2.6f);
        drop(canvas, shape, line, paint, rim, cx, b.exactCenterY() - 1.6f * d, w, h, sag, body, d);
    }

    private static final android.graphics.PathMeasure MEASURE = new android.graphics.PathMeasure();
    private static final Path LOW = new Path();

    static void drop(Canvas canvas, Path shape, Path line, Paint fill, Paint rim, float cx, float cy, float w, float h, float sag, int body, float d) {
        float r = Math.min(h, w) / 2f, l = cx - w / 2f, q = cx + w / 2f, top = cy - h / 2f, low = cy + h / 2f + sag, reach = Math.max(w * .5f - r * 1.16f, w * .16f);
        LOW.reset();
        LOW.moveTo(q, cy);
        LOW.cubicTo(q, cy + (low - cy) * .64f, cx + reach, low, cx, low);
        LOW.cubicTo(cx - reach, low, l, cy + (low - cy) * .64f, l, cy);
        shape.reset();
        shape.moveTo(l, cy);
        shape.arcTo(l, top, l + r * 2f, top + r * 2f, 180f, 90f, false);
        shape.lineTo(q - r, top);
        shape.arcTo(q - r * 2f, top, q, top + r * 2f, 270f, 90f, false);
        shape.cubicTo(q, cy + (low - cy) * .64f, cx + reach, low, cx, low);
        shape.cubicTo(cx - reach, low, l, cy + (low - cy) * .64f, l, cy);
        shape.close();
        fill.setColor(body);
        canvas.drawPath(shape, fill);
        MEASURE.setPath(LOW, false);
        float whole = MEASURE.getLength(), skip = Math.min(whole * .13f, r * .62f);
        line.reset();
        MEASURE.getSegment(skip, whole - skip, line, true);
        int kept = canvas.save();
        canvas.clipPath(shape);
        rim.setColor(Ink.rim());
        rim.setStrokeWidth(7.5f * d);
        canvas.drawPath(line, rim);
        canvas.restoreToCount(kept);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    static void hush(ViewGroup row) {
        Md3.hideLine(row);
        if (row.getParent() instanceof View) quiet(row.getParent());
        quiet(row);
    }

    private static final class Quiet extends Drawable {
        @Override public void draw(Canvas canvas) { }
        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSPARENT; }
    }

    private static void quiet(Object bar) {
        for (Class<?> type = bar.getClass(); type != null && !type.getName().startsWith("android."); type = type.getSuperclass()) {
            Drawable known = null;
            try {
                Method ask = type.getMethod("getTabSelectedIndicator");
                Object found = ask.invoke(bar);
                if (found instanceof Drawable) known = (Drawable) found;
            } catch (Throwable none) { }
            if (known instanceof Quiet) return;
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !Drawable.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object held = field.get(bar);
                    if (held == null || held instanceof Quiet) continue;
                    if (held != known && !field.getName().contains("ndicator")) continue;
                    if (!field.getType().isAssignableFrom(Quiet.class)) continue;
                    field.set(bar, new Quiet());
                    ((View) bar).invalidate();
                } catch (Throwable error) {
                    Diary.detail("ink tab line: " + error);
                }
            }
        }
    }
}
