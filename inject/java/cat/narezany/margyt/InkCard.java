package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;

final class InkCard extends InkTok.Shape {

    private static final int DONE = 0x7e0c0871;

    private final float side, small, big;
    private final String title;
    private final Paint words = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    float top, more;

    InkCard(View host, float side, String title, float top) {
        super(host, InkTok.surface());
        this.side = side * d;
        this.title = title;
        this.top = top;
        small = 20f * d;
        big = 34f * d;
        if (title != null) {
            words.setTypeface(Ink.head(host.getContext()));
            words.setTextSize(25f * host.getResources().getDisplayMetrics().scaledDensity);
        }
    }

    @Override float ledge() { return top; }

    @Override public boolean getPadding(Rect padding) { return false; }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        float h = b.height() - top;
        if (h < 8f * d) return;
        float a = Math.min(small, h / 2f), c = Math.min(big, h / 2f);
        path.reset();
        path.addRoundRect(b.left + side + more, b.top + top, b.right - side, b.bottom, new float[]{a, a, a, a, c, c, c, c}, Path.Direction.CW);
        paint.setColor(InkTok.surface());
        canvas.drawPath(path, paint);
        if (title == null) return;
        words.setColor(Ink.dark() ? Ink.milk() : Ink.tint(.45f, .13f));
        canvas.drawText(title, b.left + 16f * d, b.top + top - 13f * d, words);
    }

    static void list(View view, String title, float wave) {
        boolean empty = !(view instanceof ViewGroup) || ((ViewGroup) view).getChildCount() == 0;
        if (view.getTag(DONE) == null) {
            view.setTag(DONE, Boolean.TRUE);
            float d = InkTok.d(view);
            int over = title == null ? Math.round(wave * d) : Math.round((wave + 44f) * d);
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop() + over + Math.round(7f * d), view.getPaddingRight(), view.getPaddingBottom() + Math.round(11f * d));
            ((ViewGroup) view).setClipToPadding(false);
            view.setBackground(new InkCard(view, 8f, title, over));
        }
        if (view.getBackground() instanceof InkCard) view.getBackground().setVisible(!empty, false);
    }

    static Drawable mark(View view, int fill, float inset) {
        Chosen made = (Chosen) mark(view, fill);
        made.inset = inset;
        return made;
    }

    static boolean marked(View view) { return view.getBackground() instanceof Chosen; }

    static Drawable mark(View view, int fill) {
        Chosen made = new Chosen(view);
        made.fill = fill;
        return made;
    }

    static void tile(View view, int fill) {
        tile(view);
        Flat back = new Flat(view);
        back.fill = fill;
        view.setBackground(back);
    }

    static void tile(View view) {
        if (view.getTag(DONE) == null) {
            view.setTag(DONE, Boolean.TRUE);
            final float d = InkTok.d(view);
            view.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View one, Outline out) {
                    float a = 18f * d, c = 30f * d;
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        Path path = new Path();
                        path.addRoundRect(0f, 0f, one.getWidth(), one.getHeight(), new float[]{a, a, a, a, c, c, c, c}, Path.Direction.CW);
                        out.setPath(path);
                    } else out.setRoundRect(0, 0, one.getWidth(), one.getHeight(), 24f * d);
                }
            });
            view.setClipToOutline(true);
        }
        if (!(view.getBackground() instanceof Flat)) {
            view.setBackground(new Flat(view));
            view.invalidateOutline();
        }
        View inner = !(view instanceof ViewGroup) || ((ViewGroup) view).getChildCount() == 0 ? null : ((ViewGroup) view).getChildAt(0);
        if (inner != null && inner.getBackground() != null && InkTok.plain(inner.getBackground())) inner.setBackground(null);
    }

    private static void toggle(View row) {
        View box = row.findViewById(InkTok.id(row, "i7v"));
        if (!(box instanceof android.widget.FrameLayout)) return;
        android.widget.FrameLayout holder = (android.widget.FrameLayout) box;
        android.widget.Checkable real = null;
        M3Switch ours = null;
        for (int i = 0; i < holder.getChildCount(); i++) {
            View one = holder.getChildAt(i);
            if (one instanceof M3Switch) ours = (M3Switch) one;
            else if (one instanceof android.widget.Checkable && one.getVisibility() == View.VISIBLE) real = (android.widget.Checkable) one;
        }
        if (real == null) {
            if (ours != null) holder.removeView(ours);
            return;
        }
        if (ours == null) {
            ours = new M3Switch(row.getContext());
            ours.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            ours.setChecked(real.isChecked());
            holder.setClipChildren(false);
            holder.addView(ours, 0, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER));
        }
        if (((View) real).getAlpha() != 0f) ((View) real).setAlpha(0f);
        if (ours.isChecked() != real.isChecked()) ours.setChecked(real.isChecked());
    }

    static void plainRow(View row) {
        speed(row);
        toggle(row);
        if (InkPress.real(row) instanceof Calm) return;
        row.setBackground(new Calm(row));
        row.setClipToOutline(false);
    }

    private static void speed(View row) {
        View box = row.findViewById(InkTok.id(row, "i7v"));
        if (!(box instanceof ViewGroup) || ((ViewGroup) box).getChildCount() != 1 || !(((ViewGroup) box).getChildAt(0) instanceof ViewGroup)) return;
        ViewGroup parts = (ViewGroup) ((ViewGroup) box).getChildAt(0);
        if (parts.getChildCount() < 3) return;
        View picked = null;
        for (int i = 0; i < parts.getChildCount(); i++) {
            View one = parts.getChildAt(i);
            if (!(one instanceof TextView)) return;
            Drawable back = one.getBackground();
            if (back != null && (Bubbles.solid(back) >>> 24 > 20 || back instanceof android.graphics.drawable.GradientDrawable && Bubbles.solid(back) == 0)) picked = one;
        }
        if (picked != null) {
            InkTab.folders(parts, picked, Ink.hush());
            for (int i = 0; i < parts.getChildCount(); i++) ((TextView) parts.getChildAt(i)).setTextColor(parts.getChildAt(i) == picked ? 0xFFFFFFFF : Ink.dim());
        }
    }

    private static final class Calm extends InkTok.Shape {
        private boolean down;

        Calm(View host) { super(host, Ink.hush()); }

        @Override public boolean isStateful() { return true; }

        @Override protected boolean onStateChange(int[] state) {
            boolean now = false;
            for (int one : state) if (one == android.R.attr.state_pressed) now = true;
            if (now == down) return false;
            down = now;
            invalidateSelf();
            return true;
        }

        @Override public void draw(Canvas canvas) {
            if (!down) return;
            Rect b = getBounds();
            paint.setColor(Ink.hush());
            canvas.drawRoundRect(b.left, b.top + 2f * d, b.right, b.bottom - 2f * d, 22f * d, 22f * d, paint);
        }
    }

    static void columns(View view) {
        if (!(view instanceof ViewGroup)) return;
        ViewGroup list = (ViewGroup) view;
        float d = InkTok.d(view);
        if (view.getTag(DONE) == null) {
            view.setTag(DONE, Boolean.TRUE);
            int side = Math.round(8f * d);
            list.setPadding(list.getPaddingLeft() + side, list.getPaddingTop(), list.getPaddingRight() + side, list.getPaddingBottom());
            list.setClipToPadding(false);
        }
        InkTok.deep(view);
    }

    static void flush(ViewGroup list) {
        float w = list.getWidth(), d = InkTok.d(list), top = Float.MAX_VALUE;
        if (w == 0) return;
        boolean first = !list.canScrollVertically(-1);
        if (list.getClipChildren()) list.setClipChildren(false);
        Rect kept = list.getClipBounds();
        if (list.getHeight() > 0 && (kept == null || kept.width() != list.getWidth() || kept.height() != list.getHeight())) list.setClipBounds(new Rect(0, 0, list.getWidth(), list.getHeight()));
        for (int i = 0; i < list.getChildCount(); i++) {
            View one = list.getChildAt(i);
            if (one.getWidth() > w * .6f || one.getWidth() < w * .3f) continue;
            top = Math.min(top, one.getTop());
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            View one = list.getChildAt(i);
            if (one.getWidth() > w * .6f || one.getWidth() < w * .3f) continue;
            if (!(InkPress.real(one) instanceof Slice)) slice(one);
            Drawable back = InkPress.real(one);
            boolean before = one.getLeft() + one.getWidth() / 2f < w / 2f, head = one.getTop() <= top + 2f * d && (first || top > 12f * d);
            if (back instanceof Slice) ((Slice) back).at(before, head);
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            View one = list.getChildAt(i);
            if (one.getWidth() > w * .6f || one.getWidth() < w * .3f || InkRise.busy(one)) continue;
            float middle = one.getLeft() + one.getWidth() / 2f, gap = middle < w / 2f ? w / 2f - one.getRight() : one.getLeft() - w / 2f, want = middle < w / 2f ? gap : -gap;
            if (gap > 14f * d || gap < 0f) continue;
            if (Math.abs(one.getTranslationX() - want) > .5f) one.setTranslationX(want);
        }
    }

    private static void slice(View cell) {
        if (cell.getClipToOutline()) {
            cell.setClipToOutline(false);
            int id = InkTok.id(cell, "vag");
            View film = id == 0 ? null : cell.findViewById(id);
            if (film != null && !film.getClipToOutline()) {
                final float round = 9f * InkTok.d(cell);
                film.setOutlineProvider(new ViewOutlineProvider() {
                    @Override public void getOutline(View one, Outline out) { out.setRoundRect(0, 0, one.getWidth(), one.getHeight(), round); }
                });
                film.setClipToOutline(true);
            }
        }
        for (String name : new String[]{"fbz", "g7q"}) {
            int id = InkTok.id(cell, name);
            View inner = id == 0 ? null : cell.findViewById(id);
            if (inner != null && inner.getBackground() != null && InkTok.plain(inner.getBackground())) inner.setBackground(null);
        }
        cell.setBackground(new Slice(cell));
    }

    private static final class Slice extends InkTok.Shape {
        private final float[] radii = new float[8];
        private boolean before, head;

        Slice(View host) { super(host, InkTok.surface()); }

        @Override float ledge() { return head ? -6f * d : Float.NaN; }

        void at(boolean before, boolean head) {
            if (this.before == before && this.head == head) return;
            this.before = before;
            this.head = head;
            invalidateSelf();
        }

        @Override public boolean getPadding(Rect padding) { return false; }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float more = 6f * d, a = head ? 22f * d : 0f;
            radii[0] = radii[1] = before ? a : 0f;
            radii[2] = radii[3] = before ? 0f : a;
            path.reset();
            path.addRoundRect(b.left - (before ? more : 0f), b.top - more, b.right + (before ? 1f : more), b.bottom + 900f * d, radii, Path.Direction.CW);
            paint.setColor(InkTok.surface());
            canvas.drawPath(path, paint);
        }
    }

    static void filters(ViewGroup holder) {
        ViewGroup list = null;
        View one = holder;
        for (int i = 0; i < 4 && one instanceof ViewGroup; i++) {
            if (((ViewGroup) one).getChildCount() > 1 && ((ViewGroup) one).getChildAt(0) instanceof TextView) { list = (ViewGroup) one; break; }
            one = ((ViewGroup) one).getChildCount() == 0 ? null : ((ViewGroup) one).getChildAt(0);
        }
        if (list == null) return;
        TextView picked = null;
        int many = list.getChildCount();
        for (int i = 0; i < many; i++) if (!(list.getChildAt(i) instanceof TextView)) return;
        for (int i = 0; i < many; i++) {
            TextView chip = (TextView) list.getChildAt(i);
            int same = 0;
            for (int k = 0; k < many; k++) if (((TextView) list.getChildAt(k)).getCurrentTextColor() == chip.getCurrentTextColor()) same++;
            if (chip.isSelected()) { picked = chip; break; }
            if (many > 2 && same == 1 && (picked == null || chip.getCurrentTextColor() >>> 24 > picked.getCurrentTextColor() >>> 24)) picked = chip;
        }
        if (picked == null) return;
        for (int i = 0; i < list.getChildCount(); i++) {
            TextView chip = (TextView) list.getChildAt(i);
            if (chip == picked && chip.getBackground() instanceof Chosen) continue;
            if (chip == picked) chip.setBackground(mark(chip, InkTok.surface(), 1f));
            else if (chip.getBackground() != null) chip.setBackground(null);
        }
    }

    static void grid(View view) {
        if (!(view instanceof ViewGroup)) return;
        ViewGroup list = (ViewGroup) view;
        for (int i = 0; i < list.getChildCount(); i++) {
            View cell = list.getChildAt(i);
            if (cell.getTag(DONE) != null || cell.getHeight() < 60f * InkTok.d(view)) continue;
            cell.setTag(DONE, Boolean.TRUE);
            final float round = 14f * InkTok.d(view);
            final int gap = Math.round(1f * InkTok.d(view));
            cell.setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View one, Outline out) { out.setRoundRect(gap, gap, one.getWidth() - gap, one.getHeight() - gap, round); }
            });
            cell.setClipToOutline(true);
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            View cell = list.getChildAt(i);
            if (cell.getTag(PINNED) != null) {
                ((Pin) cell.getTag(PINNED)).check();
                continue;
            }
            View label = cell.getTag(DONE) == null ? null : cell.findViewById(InkTok.id(view, "tv_top"));
            if (label == null) continue;
            Pin made = new Pin(cell, label, Math.round(1f * InkTok.d(view)));
            int side = Math.round(36f * InkTok.d(view));
            made.setBounds(0, 0, side, side);
            cell.setTag(PINNED, made);
            cell.getOverlay().add(made);
            made.check();
        }
    }

    private static final int PINNED = 0x7e0c08e8;

    private static final class Pin extends InkTok.Shape {
        private final WeakReference<View> label;
        private final float gap;

        Pin(View host, View label, float gap) {
            super(host, Ink.rim());
            this.label = new WeakReference<>(label);
            this.gap = gap;
        }

        private boolean on;

        void check() {
            View view = label.get();
            if (view == null) return;
            if (view.getAlpha() != 0f) view.setAlpha(0f);
            boolean now = view.getVisibility() == View.VISIBLE;
            if (now == on) return;
            on = now;
            View cell = host.get();
            if (cell != null) cell.invalidate();
        }

        @Override public void draw(Canvas canvas) {
            if (!on) return;
            float s = 34f * d, r = 22f * d;
            int kept = canvas.save();
            canvas.translate(gap, gap);
            path.reset();
            path.moveTo(0f, 0f);
            path.lineTo(s, 0f);
            path.lineTo(s, s - r);
            path.cubicTo(s, s - r * .45f, s - r * .55f, s, s - r, s);
            path.lineTo(0f, s);
            path.close();
            paint.setColor(Ink.rim());
            canvas.drawPath(path, paint);
            float x = 15.5f * d, y = 15f * d;
            paint.setColor(Ink.onRim());
            canvas.drawRoundRect(x - 5.2f * d, y - 7.4f * d, x + 5.2f * d, y - 5f * d, 1.1f * d, 1.1f * d, paint);
            canvas.drawRect(x - 3.4f * d, y - 5.6f * d, x + 3.4f * d, y - .4f * d, paint);
            canvas.drawRoundRect(x - 5.8f * d, y - .8f * d, x + 5.8f * d, y + 1.7f * d, 1.2f * d, 1.2f * d, paint);
            canvas.drawRoundRect(x - .95f * d, y + 1f * d, x + .95f * d, y + 8f * d, .9f * d, .9f * d, paint);
            canvas.restoreToCount(kept);
        }
    }


    static void chosen(View view) {
        Drawable back = view.getBackground();
        if (back == null || back instanceof Chosen) return;
        int colour = Bubbles.solid(back);
        if (colour >>> 24 < 0x18 && !(back instanceof android.graphics.drawable.GradientDrawable)) return;
        view.setBackground(new Chosen(view));
    }

    static void add(View view) {
        if (view.getBackground() instanceof Lump) return;
        view.setBackground(new Lump(view));
        view.setClipToOutline(false);
        ImageView icon = icon(view, 0);
        if (icon == null) return;
        icon.setBackground(null);
        icon.setColorFilter(Ink.rim(), PorterDuff.Mode.SRC_IN);
    }

    private static ImageView icon(View view, int depth) {
        if (view instanceof ImageView) return (ImageView) view;
        if (!(view instanceof ViewGroup) || depth > 5) return null;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            ImageView found = icon(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    static void row(View view) {
        ImageView icon = icon(view, 0);
        if (icon == null || icon.getTag(DONE) != null) return;
        icon.setTag(DONE, Boolean.TRUE);
        icon.setColorFilter(Ink.rim(), PorterDuff.Mode.SRC_IN);
    }

    static boolean seen(View view) {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return view.isShown() && at[0] < view.getRootView().getWidth() - 40f * InkTok.d(view);
    }

    static void drawer(View view) {
        View scroll = InkTok.parent(view), panel = InkTok.parent(scroll);
        if (!(view instanceof ViewGroup) || panel == null || panel.getWidth() == 0) return;
        if (!(panel.getBackground() instanceof Side)) {
            for (int i = 0; panel instanceof ViewGroup && i < ((ViewGroup) panel).getChildCount(); i++) InkTok.bare(((ViewGroup) panel).getChildAt(i), panel.getWidth(), 8);
            panel.setBackground(new Side(panel));
        }
        float d = InkTok.d(view);
        ViewGroup column = (ViewGroup) view;
        for (int i = 0; i < column.getChildCount(); i++) {
            View child = column.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            if (child.getHeight() <= 2f * d) { if (child.getAlpha() != 0f) child.setAlpha(0f); continue; }
            if (!(child instanceof ViewGroup) || ((ViewGroup) child).getChildCount() == 0) continue;
            View first = ((ViewGroup) child).getChildAt(0);
            float top = 0f;
            if (first instanceof TextView) {
                InkTok.head(first, 21.5f);
                ((TextView) first).setSingleLine(false);
                ((TextView) first).setMaxLines(2);
                if (((TextView) first).getCurrentTextColor() != Ink.milk() && Ink.dark()) ((TextView) first).setTextColor(Ink.milk());
                top = first.getBottom() + 3f * d;
            }
            if (!(child.getBackground() instanceof InkCard)) {
                InkCard made = new InkCard(child, 13f, null, top);
                made.more = 6f * d;
                child.setBackground(made);
            }
            InkCard card = (InkCard) child.getBackground();
            if (Math.abs(card.top - top) > 1f) {
                card.top = top;
                card.invalidateSelf();
            }
        }
    }

    private static WeakReference<Side> drawn = new WeakReference<>(null);

    static void frame() {
        Side one = drawn.get();
        if (one != null) one.check();
    }

    private static final class Flat extends InkTok.Shape {
        private int fill;

        Flat(View host) { super(host, InkTok.surface()); }

        @Override float ledge() { return 0f; }

        @Override public void draw(Canvas canvas) {
            paint.setColor(fill == 0 ? InkTok.surface() : fill);
            canvas.drawRect(getBounds(), paint);
        }
    }

    private static final class Lump extends InkTok.Shape {
        Lump(View host) { super(host, Ink.hush()); }

        @Override float ledge() { return 0f; }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width(), h = b.height(), x = b.left, y = b.top;
            path.reset();
            path.moveTo(x + w / 2f, y + h * .02f);
            path.cubicTo(x + w * .82f, y + h * .02f, x + w * .98f, y + h * .24f, x + w * .98f, y + h * .54f);
            path.cubicTo(x + w * .98f, y + h * .84f, x + w * .78f, y + h * .98f, x + w / 2f, y + h * .98f);
            path.cubicTo(x + w * .22f, y + h * .98f, x + w * .02f, y + h * .84f, x + w * .02f, y + h * .54f);
            path.cubicTo(x + w * .02f, y + h * .24f, x + w * .18f, y + h * .02f, x + w / 2f, y + h * .02f);
            path.close();
            paint.setColor(Ink.hush());
            canvas.drawPath(path, paint);
        }
    }

    private static final class Chosen extends InkTok.Shape {
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path line = new Path();
        private int fill;
        private float inset;

        Chosen(View host) {
            super(host, Ink.hush());
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float in = inset * d, h = b.height() - 3.5f * d - in * 2f;
            InkTab.drop(canvas, path, line, paint, rim, b.exactCenterX(), b.top + in + h / 2f, b.width(), h, 3.5f * d, fill == 0 ? Ink.hush() : fill, d);
        }
    }

    private static final class Side extends InkTok.Shape {
        private final InkTide tide;

        Side(View host) {
            super(host, InkTok.page());
            tide = new InkTide(host, .5f, false, this);
            drawn = new WeakReference<>(this);
        }

        private final int[] at = new int[2];
        private WeakReference<View> strip = new WeakReference<>(null);
        private long sought;

        private View strip(View panel) {
            View had = strip.get();
            if (had != null && had.isAttachedToWindow()) return had;
            if (!panel.isShown()) return null;
            long now = android.os.SystemClock.uptimeMillis();
            if (now - sought < 600L) return null;
            sought = now;
            View found = panel.isShown() ? panel.getRootView().findViewById(InkTok.id(panel, "gzp")) : null;
            strip = new WeakReference<>(found);
            return found;
        }

        void check() {
            View panel = host.get();
            if (panel == null || !panel.isAttachedToWindow()) return;
            View strip = strip(panel);
            if (strip == null) return;
            panel.getLocationInWindow(at);
            float want = panel.isShown() ? Math.min(0f, at[0] - strip.getWidth()) : 0f;
            if (Math.abs(strip.getTranslationX() - want) > .5f) strip.setTranslationX(want);
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width(), h = b.height(), in = 6f * d, bulge = Ink.clamp(tide.out() * .7f, -8f * d, 12f * d);
            path.reset();
            path.moveTo(w, 0f);
            path.lineTo(in, 0f);
            path.cubicTo(in, h * .17f, -bulge, h * .24f, -bulge, h * .46f);
            path.cubicTo(-bulge, h * .68f, in, h * .76f, in, h);
            path.lineTo(w, h);
            path.close();
            paint.setColor(InkTok.page());
            canvas.drawPath(path, paint);
        }
    }
}
