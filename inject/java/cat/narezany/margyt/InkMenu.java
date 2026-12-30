package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

final class InkMenu extends Drawable {

    static float touchX, touchY;
    static long touched;
    private static WeakReference<InkMenu> open = new WeakReference<>(null);

    private final WeakReference<View> box, stage;
    private final Drawable before;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), line = new Path();
    private final InkGoo goo = new InkGoo();
    private final Ink.Spring p = new Ink.Spring(0f, 150f, 16.5f), q = new Ink.Spring(0f, 125f, 14.5f), drop = new Ink.Spring(0f, 380f, 24f);
    private final ArrayList<View> rows = new ArrayList<>();
    private final float d;
    private final long born = SystemClock.uptimeMillis();
    private float fromX, fromY, left, top, wide, tall, time, last = 1f;
    private boolean leaving, still;
    private WeakReference<ViewGroup> above = new WeakReference<>(null);

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return InkMenu.this.step(dt); }
    };

    static void press(float rawX, float rawY) {
        touchX = rawX;
        touchY = rawY;
        touched = SystemClock.uptimeMillis();
    }

    private static WeakReference<View> newcomer = new WeakReference<>(null);

    static void came(View view) { newcomer = new WeakReference<>(view); }

    static boolean near(View root) {
        View view = newcomer.get();
        return view != null && view.isAttachedToWindow() && view.getRootView() == root;
    }

    static void look(View root) {
        InkMenu known = open.get();
        View old = known == null ? null : known.box.get();
        if (old != null && old.isAttachedToWindow()) return;
        int id = InkTok.id(root, "da8");
        View found = id == 0 || root.findViewById(id) == null ? null : InkTok.seen(root, id);
        if (!(found instanceof ViewGroup) || !found.isShown() || found.getWidth() == 0 || found.getHeight() == 0) return;
        View stage = found;
        for (int i = 0; i < 6 && stage != null && (stage.getWidth() < root.getWidth() * .97f || stage.getHeight() < root.getHeight() * .85f); i++) stage = InkTok.parent(stage);
        if (stage == null || stage == root || stage.getWidth() < root.getWidth() * .97f || stage.getHeight() < root.getHeight() * .85f) return;
        InkMenu made = new InkMenu((ViewGroup) found, stage);
        InkTok.bareInside(found);
        found.setBackground(null);
        found.setElevation(0f);
        stage.setBackground(made);
        open = new WeakReference<>(made);
        made.start(found);
    }

    static void frame() {
        InkMenu now = open.get();
        View view = now == null ? null : now.box.get();
        if (view != null && view.isAttachedToWindow()) now.hold(view);
    }

    private InkMenu(ViewGroup view, View stage) {
        box = new WeakReference<>(view);
        this.stage = new WeakReference<>(stage);
        before = stage.getBackground();
        d = view.getResources().getDisplayMetrics().density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        rim.setStrokeJoin(Paint.Join.ROUND);
        find(view, 0);
        if (rows.size() > 1) for (View row : rows) dress(row, 0);
        place(view);
        aim();
    }

    private void aim() {
        View all = stage.get();
        if (all == null) return;
        int[] at = new int[2];
        all.getLocationOnScreen(at);
        float x = touchX - at[0], y = touchY - at[1];
        boolean fresh = born - touched < 1600L && x > left - 90f * d && x < left + wide + 90f * d && y > top - 130f * d && y < top + tall + 130f * d;
        fromX = fresh ? Ink.clamp(x, left + 18f * d, left + wide - 18f * d) : left + wide / 2f;
        fromY = fresh ? y > top + tall * .5f ? Math.max(y, top + tall + 16f * d) : Math.min(y, top - 16f * d) : top - 18f * d;
        fromY = Ink.clamp(fromY, top - 58f * d, top + tall + 58f * d);
    }

    private void place(View view) {
        View all = stage.get();
        if (all == null) return;
        float x = 0f, y = 0f;
        for (View up = view; up != null && up != all; up = InkTok.parent(up)) {
            x += up.getLeft() + up.getTranslationX();
            y += up.getTop() + up.getTranslationY();
        }
        left = x;
        top = y;
        wide = view.getWidth();
        tall = view.getHeight();
    }

    private void find(View view, int depth) {
        if (!(view instanceof ViewGroup) || depth > 9) return;
        ViewGroup group = (ViewGroup) view;
        int shown = 0;
        View only = null;
        for (int i = 0; i < group.getChildCount(); i++) if (group.getChildAt(i).getVisibility() == View.VISIBLE && group.getChildAt(i).getHeight() > 0) {
            shown++;
            only = group.getChildAt(i);
        }
        boolean column = shown > 1 && group.getChildAt(0).getBottom() <= group.getChildAt(group.getChildCount() - 1).getTop() + 2;
        if (column) for (int i = 0; i < group.getChildCount(); i++) rows.add(group.getChildAt(i));
        else if (shown == 1) find(only, depth + 1);
        else if (rows.isEmpty()) rows.add(view);
    }

    private static void dress(View view, int depth) {
        if (depth > 6) return;
        if (view instanceof TextView) {
            InkTok.head(view, 20.5f);
            return;
        }
        float d = InkTok.d(view);
        if (view instanceof ImageView && view.getWidth() < 26f * d && !InkTok.word(view).startsWith("tux_avatar")) {
            ((ImageView) view).setColorFilter(Ink.rim(), android.graphics.PorterDuff.Mode.SRC_IN);
            return;
        }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) if (!InkTok.word(((ViewGroup) view).getChildAt(i)).startsWith("tux_avatar")) dress(((ViewGroup) view).getChildAt(i), depth + 1);
    }

    private void start(View view) {
        drop.to = 1f;
        if (!Motion.enabled(view.getContext())) {
            p.x = p.to = q.x = q.to = 1f;
            time = 1f;
            show(1f);
            return;
        }
        show(0f);
        hold(view);
        loop.wake();
    }

    private void hold(View view) {
        float shown = 1f;
        View end = stage.get();
        for (View up = view; up != null; up = InkTok.parent(up)) {
            shown *= up.getAlpha();
            if (leaving) { if (up.getAlpha() != 0f) up.setAlpha(0f); }
            else if (up.getAlpha() != 1f) up.setAlpha(1f);
            if (up.getScaleX() != 1f) up.setScaleX(1f);
            if (up.getScaleY() != 1f) up.setScaleY(1f);
            if (up == end) break;
        }
        if (leaving) return;
        if (SystemClock.uptimeMillis() - born > 380L && shown < last - .015f && shown < .98f) { leave(view); return; }
        last = shown;
        float w = wide, h = tall, l = left, t = top;
        place(view);
        if (Math.abs(l - left) > 1f || Math.abs(t - top) > 1f) {
            fromX += left - l;
            aim();
        }
        if (Math.abs(w - wide) + Math.abs(h - tall) + Math.abs(l - left) + Math.abs(t - top) > 1f) {
            if (time > .5f) time = .3f;
            loop.wake();
        }
    }

    private void leave(View view) {
        leaving = true;
        time = 0f;
        for (Ink.Spring one : new Ink.Spring[]{p, q}) {
            one.k = 300f;
            one.c = 33f;
            one.to = 0f;
        }
        View all = stage.get(), root = view.getRootView();
        if (all != null) all.setAlpha(0f);
        if (root instanceof ViewGroup && all != null) {
            int[] at = new int[2], base = new int[2];
            all.getLocationInWindow(at);
            root.getLocationInWindow(base);
            setBounds(0, 0, root.getWidth(), root.getHeight());
            left += at[0] - base[0];
            top += at[1] - base[1];
            fromX += at[0] - base[0];
            fromY += at[1] - base[1];
            above = new WeakReference<>((ViewGroup) root);
            ((ViewGroup) root).getOverlay().add(this);
        }
        loop.wake();
    }

    private boolean step(float dt) {
        time += dt;
        if (!leaving && time > .07f) p.to = q.to = 1f;
        if (leaving && p.x < .12f) drop.to = 0f;
        p.step(dt);
        q.step(dt);
        drop.step(dt);
        if (!leaving) show(q.x);
        ViewGroup root = above.get();
        if (leaving && (drop.x < .03f && time > .12f || time > 1.2f)) {
            if (root != null) root.getOverlay().remove(this);
            return false;
        }
        still = !leaving && p.still(.002f) && q.still(.002f) && time > .5f;
        if (still) {
            p.snap();
            q.snap();
        }
        if (root != null) root.invalidate();
        else {
            View all = stage.get();
            if (all == null || !all.isAttachedToWindow()) return false;
            all.invalidate();
        }
        return !still;
    }

    private void show(float grown) {
        for (int i = 0; i < rows.size(); i++) {
            float s = InkGoo.ease((grown - .42f - Math.min(i, 6) * .06f) / .3f);
            View row = rows.get(i);
            if (row.getAlpha() != s) row.setAlpha(s);
            float down = (1f - s) * -12f * d;
            if (row.getTranslationY() != down) row.setTranslationY(down);
        }
    }

    @Override public void draw(Canvas canvas) {
        if (before instanceof ColorDrawable && !leaving) {
            before.setBounds(getBounds());
            before.draw(canvas);
        }
        float a = Math.max(0f, p.x), b = Math.max(0f, q.x), e = InkGoo.ease(a), cx = Ink.mix(fromX, left + wide / 2f, e), hh = tall / 2f * b, ww = wide / 2f * a;
        boolean under = fromY < top + tall / 2f;
        float cy = under ? Ink.mix(fromY - 4f * d, top, Ink.clamp(b, 0f, 1f)) + hh : Ink.mix(fromY + 4f * d, top + tall, Ink.clamp(b, 0f, 1f)) - hh;
        goo.clear();
        if (a > .02f) goo.box(cx, cy, ww, hh, Ink.mix(18f, 30f, Ink.clamp(a, 0f, 1f)) * d, 34f * d);
        float held = leaving ? 1f - Ink.clamp(a * 1.1f, 0f, 1f) : 1f - InkGoo.ease((b - .35f) / .65f);
        goo.ball(fromX, fromY, 17f * d * Math.max(0f, drop.x) * held, 34f * d);
        if (!goo.trace(body, 3.7f * d)) return;
        paint.setColor(InkTok.surface());
        rim.setStrokeWidth(3f * d);
        rim.setColor(Ink.dark() ? Ink.wire() : Ink.tint(.12f, .82f));
        canvas.drawPath(body, rim);
        canvas.drawPath(body, paint);
        float s = Ink.clamp((a - .55f) / .45f, 0f, 1f);
        if (s <= 0f) return;
        line.reset();
        goo.low(line, cy + hh - 26f * d, cy + hh + 30f * d, cx, ww * s + 2f * d);
        int kept = canvas.save();
        canvas.clipPath(body);
        rim.setStrokeWidth(9f * d);
        rim.setColor(Ink.rim());
        canvas.drawPath(line, rim);
        canvas.restoreToCount(kept);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
