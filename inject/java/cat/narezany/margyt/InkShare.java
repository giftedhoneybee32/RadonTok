package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

final class InkShare {

    private static final int BLOB = 0x7e0c0861;
    private static final ArrayList<WeakReference<Blob>> BLOBS = new ArrayList<>();

    private InkShare() {}

    private static android.graphics.ColorMatrixColorFilter made;
    private static int madeOf;

    private static android.graphics.ColorMatrixColorFilter mark() {
        int ink = Ink.milk();
        if (made != null && madeOf == ink) return made;
        madeOf = ink;
        made = new android.graphics.ColorMatrixColorFilter(new float[]{
                0f, 0f, 0f, 0f, android.graphics.Color.red(ink),
                0f, 0f, 0f, 0f, android.graphics.Color.green(ink),
                0f, 0f, 0f, 0f, android.graphics.Color.blue(ink),
                2f, 2f, 2f, 4f, -2015f});
        return made;
    }

    static boolean rows(ViewGroup list) {
        int row = InkTok.id(list, "a9f");
        return row != 0 && list.getChildCount() > 0 && list.getChildAt(0).getId() == row;
    }

    static void list(ViewGroup list) {
        int one = InkTok.id(list, "l7n"), two = InkTok.id(list, "wim"), row = InkTok.id(list, "a9f");
        for (int i = 0; i < list.getChildCount(); i++) {
            View item = list.getChildAt(i);
            if (item.getId() == row && row != 0) { InkCard.plainRow(item); continue; }
            View found = one == 0 ? null : item.findViewById(one);
            if (found == null && two != 0) found = item.findViewById(two);
            if (found != null) button(found);
        }
    }

    private static final int READY = 0x7e0c0862, SINCE = 0x7e0c0863;
    private static final android.graphics.Bitmap LOOK = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888);

    private static final int WAITING = 0, CUT = 1, NATIVE = 2;

    private static int ready(ImageView icon) {
        android.graphics.drawable.Drawable now = icon.getDrawable();
        if (now == null) return WAITING;
        Object known = icon.getTag(READY);
        if (known instanceof Object[] && ((Object[]) known)[0] == now) return (Integer) ((Object[]) known)[1];
        Object since = icon.getTag(SINCE);
        long time = android.os.SystemClock.uptimeMillis();
        if (!(since instanceof Object[]) || ((Object[]) since)[0] != now) icon.setTag(SINCE, since = new Object[]{now, time});
        long waited = time - (Long) ((Object[]) since)[1];
        android.graphics.ColorFilter had = icon.getColorFilter();
        int state = WAITING;
        try {
            if (had != mark()) icon.setColorFilter(mark());
            LOOK.eraseColor(0);
            Canvas small = new Canvas(LOOK);
            small.scale(16f / Math.max(1, icon.getWidth()), 16f / Math.max(1, icon.getHeight()));
            icon.draw(small);
            int solid = 0, marks = 0;
            for (int[] at : new int[][]{{8, 1}, {8, 14}, {1, 8}, {14, 8}, {3, 3}, {12, 12}, {12, 3}, {3, 12}}) if (LOOK.getPixel(at[0], at[1]) >>> 24 > 150) solid++;
            for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) if (LOOK.getPixel(x, y) >>> 24 > 110) marks++;
            if (solid < 3 && marks > 5 && marks < 118) state = CUT;
        } catch (RuntimeException hardware) {
            state = waited > 500L ? NATIVE : WAITING;
        }
        if (state == WAITING && waited > 900L) state = NATIVE;
        if (state != WAITING) icon.setTag(READY, new Object[]{now, state});
        return state;
    }

    static boolean own(ImageView icon) {
        int id = icon.getId();
        return id != View.NO_ID && InkTok.wanted() && id == InkTok.id(icon, "wik");
    }

    private static void glyph(ImageView icon) {
        android.graphics.drawable.Drawable now = icon.getDrawable();
        Object known = icon.getTag(READY);
        if (now == null || known == now) return;
        icon.setTag(READY, now);
        if (!(now instanceof android.graphics.drawable.LayerDrawable)) return;
        if (icon.getColorFilter() != null) icon.clearColorFilter();
        android.graphics.drawable.LayerDrawable layers = (android.graphics.drawable.LayerDrawable) now.mutate();
        int last = layers.getNumberOfLayers() - 1;
        for (int i = 0; i < last; i++) if (layers.getDrawable(i) != null) layers.getDrawable(i).setAlpha(0);
        android.graphics.drawable.Drawable mark = last < 0 ? null : layers.getDrawable(last);
        if (mark != null) mark.setColorFilter(new android.graphics.PorterDuffColorFilter(Ink.milk(), android.graphics.PorterDuff.Mode.SRC_IN));
        icon.invalidate();
    }

    static void button(View holder) {
        View item = InkTok.parent(holder);
        if (!(holder instanceof ViewGroup) || !(item instanceof ViewGroup) || ((ViewGroup) holder).getChildCount() == 0) return;
        View icon = ((ViewGroup) holder).getChildAt(0);
        if (holder.getBackground() != null) holder.setBackground(null);
        if (icon.getBackground() != null) icon.setBackground(null);
        if (icon instanceof ImageView && own((ImageView) icon)) glyph((ImageView) icon);
        else if (icon instanceof ImageView) {
            ImageView mark = (ImageView) icon;
            int state = ready(mark);
            if (state == NATIVE) {
                if (mark.getColorFilter() == mark()) mark.setColorFilter(null);
                if (mark.getScaleX() != .7f) {
                    mark.setScaleX(.7f);
                    mark.setScaleY(.7f);
                }
            } else if (mark.getColorFilter() != mark()) mark.setColorFilter(mark());
            if (state != NATIVE && mark.getScaleX() == .7f) {
                mark.setScaleX(1f);
                mark.setScaleY(1f);
            }
            if (state == WAITING) icon.invalidate();
            float want = state == WAITING ? 0f : 1f;
            if (icon.getAlpha() != want) icon.setAlpha(want);
        }
        Object known = item.getTag(BLOB);
        if (known instanceof Blob && ((Blob) known).holder.get() == holder) {
            if (item.getBackground() != known) item.setBackground((Blob) known);
            return;
        }
        Blob made = new Blob(item, holder);
        item.setTag(BLOB, made);
        item.setBackground(made);
        InkTok.open(holder, 5);
        BLOBS.add(new WeakReference<>(made));
    }

    static void touch(float rawX, float rawY, int action) {
        for (int i = BLOBS.size() - 1; i >= 0; i--) {
            Blob one = BLOBS.get(i).get();
            if (one == null) { BLOBS.remove(i); continue; }
            one.touch(rawX, rawY, action);
        }
    }

    private static final class Blob extends InkTok.Shape {
        private final Ink.Spring x = new Ink.Spring(0f, 260f, 13f), y = new Ink.Spring(0f, 260f, 13f), fat = new Ink.Spring(1f, 240f, 10f);
        private final int[] at = new int[2];
        final WeakReference<View> holder;
        private boolean held;
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                x.step(dt);
                y.step(dt);
                fat.step(dt);
                View view = host.get(), icon = holder.get();
                if (view == null || icon == null || !view.isAttachedToWindow()) return false;
                icon.setTranslationX(x.x * d);
                icon.setTranslationY(y.x * d);
                invalidateSelf();
                return !x.still(.05f) || !y.still(.05f) || !fat.still(.004f);
            }
        };

        Blob(View host, View holder) {
            super(host, Ink.hush());
            this.holder = new WeakReference<>(holder);
        }

        void touch(float rawX, float rawY, int action) {
            View view = holder.get();
            if (view == null || !view.isShown() || view.getWidth() == 0 || !Motion.enabled(view.getContext())) return;
            if (action == MotionEvent.ACTION_DOWN) {
                view.getLocationOnScreen(at);
                at[0] -= Math.round(view.getTranslationX());
                at[1] -= Math.round(view.getTranslationY());
                held = rawX > at[0] - 8f * d && rawX < at[0] + view.getWidth() + 8f * d && rawY > at[1] - 8f * d && rawY < at[1] + view.getHeight() + 34f * d;
                if (!held) return;
                fat.to = .88f;
                fat.v -= 2f;
            }
            if (!held) return;
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                held = false;
                x.to = y.to = 0f;
                fat.to = 1f;
                fat.v += 3f;
            } else {
                float dx = (rawX - at[0] - view.getWidth() / 2f) / d, dy = (rawY - at[1] - view.getHeight() / 2f) / d, far = (float) Math.hypot(dx, dy), pull = far < 1f ? 0f : Math.min(15f, far * .42f) / far;
                x.to = dx * pull;
                y.to = dy * pull;
            }
            loop.wake();
        }

        @Override public void draw(Canvas canvas) {
            View icon = holder.get();
            if (icon == null || icon.getWidth() == 0) return;
            float r = Math.min(icon.getWidth(), icon.getHeight()) / 2f + 1.5f * d, cx = icon.getLeft() + icon.getWidth() / 2f, cy = icon.getTop() + icon.getHeight() / 2f, away = (float) Math.hypot(x.x, y.x) * d, rr = r * Ink.clamp(fat.x, .6f, 1.2f);
            paint.setColor(Ink.hush());
            float px = cx + x.x * d, py = cy + y.x * d;
            if (away > 1.5f * d) {
                float foot = r * Ink.clamp(1f - away / (34f * d), .25f, .9f), nx = -y.x * d / away, ny = x.x * d / away;
                path.reset();
                path.moveTo(cx + nx * foot, cy + ny * foot);
                path.quadTo((cx + px) / 2f + nx * foot * .7f, (cy + py) / 2f + ny * foot * .7f, px + nx * rr * .92f, py + ny * rr * .92f);
                path.lineTo(px - nx * rr * .92f, py - ny * rr * .92f);
                path.quadTo((cx + px) / 2f - nx * foot * .7f, (cy + py) / 2f - ny * foot * .7f, cx - nx * foot, cy - ny * foot);
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawCircle(cx, cy, foot, paint);
            }
            path.reset();
            path.addOval(px - rr, py - rr, px + rr, py + rr * 1.05f, Path.Direction.CW);
            canvas.drawPath(path, paint);
        }
    }
}
