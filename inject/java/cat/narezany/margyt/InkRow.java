package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

public final class InkRow extends InkTok.Shape {

    static final int ROOT = 1, REPLY = 2, MORE = 3;
    private static final float SIDE = 6f;
    static final int COUNT_INK = 0x7e0c08e1;
    private static final int LIKED = 0x7e0c08e2, AIRED = 0x7e0c08e4, SHAPE = 0x7e0c08e5;

    private static final Herd<InkRow> ALL = new Herd<>();
    private static final Ink.Spring sway = new Ink.Spring(0f, 88f, 5.6f), thin = new Ink.Spring(1f, 170f, 15f);
    private static float side = 1f, axis, was;
    private static boolean told;

    private static final Ink.Loop LOOP = new Ink.Loop() {
        @Override boolean step(float dt) {
            sway.step(dt);
            thin.step(dt);
            boolean seen = false;
            for (InkRow one : shown()) {
                seen = true;
                if ((one.kind != ROOT || one.below) && (one.keys[6] != lean(one.d) || one.keys[7] != slim())) one.invalidateSelf();
            }
            return seen && !(sway.still(.04f) && thin.still(.004f));
        }
    };

    private static float lean(float d) { return Math.round(Ink.clamp(sway.x, -6f, 6f) * d * 2f) / 2f; }

    private static float slim() { return Math.round(thin.x * 40f) / 40f; }

    private static final InkWeather.Cloud AIR = new InkWeather.Cloud() {
        @Override public boolean seen() { return !shown().isEmpty(); }
        @Override public void lean(float x, float kick) {
            sway.to = Ink.clamp(x * 8f, -4.5f, 4.5f);
            sway.v += kick * 26f;
            LOOP.wake();
        }
        @Override public boolean drip() { return false; }
    };

    private final int kind;
    private final Paint thread = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] cuts = {new Path(), new Path(), new Path()};
    private final Path line = new Path(), pill = new Path();
    private int many;
    private boolean strung;
    private final RectF oval = new RectF();
    private final Rect box = new Rect();
    private final float[] radii = new float[8], keys = new float[9], next = new float[9];
    private final Ink.Spring fill = new Ink.Spring(0f, 120f, 17f);
    private final Ink.Loop pour = new Ink.Loop() {
        @Override boolean step(float dt) {
            fill.step(dt);
            invalidateSelf();
            View view = host.get();
            return view != null && view.isAttachedToWindow() && !fill.still(.004f);
        }
    };
    private WeakReference<View> face = new WeakReference<>(null), like = new WeakReference<>(null), hate = new WeakReference<>(null),
            heart = new WeakReference<>(null), number = new WeakReference<>(null), buttons = new WeakReference<>(null);
    private boolean below, answers, fresh = true, liked;
    private int seenAt = Integer.MIN_VALUE;

    private InkRow(View host, int kind) {
        super(host, Ink.hush());
        this.kind = kind;
        thread.setStyle(Paint.Style.STROKE);
        below = kind == REPLY;
        ALL.add(this, host);
    }

    public static void created(Object cell) {
        try {
            if (!InkTok.wanted()) return;
            Object found = NativeRead.field(cell, "itemView");
            if (!(found instanceof ViewGroup)) return;
            ViewGroup row = (ViewGroup) found;
            if (of(row) != null) return;
            String name = cell.getClass().getName();
            int kind = name.contains("Secondary") ? REPLY : name.contains("More") ? MORE : ROOT;
            float d = InkTok.d(row);
            row.setPadding(row.getPaddingLeft() + Math.round(8.5f * d), row.getPaddingTop() + Math.round((kind == ROOT ? 10f : kind == MORE ? 2f : 0f) * d),
                    row.getPaddingRight() + Math.round(7f * d), row.getPaddingBottom() + Math.round((kind == MORE ? 11f : 3f) * d));
            row.setClipToPadding(false);
            row.setClipChildren(false);
            InkRow made = new InkRow(row, kind);
            row.setTag(SHAPE, made);
            row.setBackground(made);
            wear(row, kind);
            if (!told) {
                told = true;
                InkWeather.add(AIR, null);
            }
        } catch (Throwable error) {
            Diary.note("ink row: " + error);
        }
    }

    public static void bound(Object cell) {
        try {
            if (!InkTok.wanted()) return;
            Object found = NativeRead.field(cell, "itemView");
            if (!(found instanceof ViewGroup)) return;
            InkRow shape = of((View) found);
            if (shape == null) {
                created(cell);
                shape = of((View) found);
                if (shape == null) return;
            }
            if (InkPress.real((View) found) != shape) ((View) found).setBackground(shape);
            shape.answers = shape.kind == ROOT && cell.getClass().getName().endsWith("CommentItemCell") && replies(cell);
            shape.fresh = true;
            Object type = NativeRead.get(cell, "getItemViewType");
            if (type instanceof Number) learn(TYPES, ((Number) type).intValue(), shape.kind);
            wear((ViewGroup) found, shape.kind);
            shape.invalidateSelf();
        } catch (Throwable error) {
            Diary.note("ink row bind: " + error);
        }
    }

    public static void liked(Object buttons, Boolean on) {
        try {
            if (on == null || !(buttons instanceof View)) return;
            ((View) buttons).setTag(LIKED, on);
        } catch (Throwable error) {
            Diary.detail("ink row like: " + error);
        }
    }

    static InkRow of(View view) {
        Object held = view == null ? null : view.getTag(SHAPE);
        return held instanceof InkRow ? (InkRow) held : null;
    }

    private static void air(View view, float room) {
        if (view == null || !(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) return;
        ViewGroup.MarginLayoutParams at = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        Object own = view.getTag(AIRED);
        if (own instanceof Integer && (Integer) own == at.topMargin) return;
        at.topMargin += Math.round(room * InkTok.d(view));
        view.setTag(AIRED, at.topMargin);
        view.setLayoutParams(at);
    }

    static boolean holds(View target) {
        View up = target;
        for (int i = 0; i < 3 && up != null; i++) {
            if (of(up) != null) return target.getWidth() > up.getWidth() * .75f;
            up = InkTok.parent(up);
        }
        return false;
    }

    private static java.lang.reflect.Method comment;
    private static boolean lost;

    private static boolean replies(Object cell) {
        if (lost) return false;
        try {
            if (comment == null) {
                for (Class<?> owner = cell.getClass(); owner != null && comment == null; owner = owner.getSuperclass())
                    for (java.lang.reflect.Method one : owner.getDeclaredMethods())
                        if (one.getParameterTypes().length == 0 && one.getReturnType().getName().equals("com.ss.android.ugc.aweme.comment.model.Comment")) {
                            one.setAccessible(true);
                            comment = one;
                            break;
                        }
                if (comment == null) { lost = true; return false; }
            }
            return NativeRead.number(NativeRead.get(comment.invoke(cell), "getReplyCommentTotal")) > 0L;
        } catch (Throwable error) {
            lost = true;
            Diary.detail("ink row replies: " + error);
            return false;
        }
    }

    private static void wear(ViewGroup row, int kind) {
        float d = InkTok.d(row);
        if (kind == MORE) {
            View gap = named(row, "gjs");
            if (gap != null && gap.getLayoutParams() != null && gap.getLayoutParams().width != 0) {
                gap.getLayoutParams().width = 0;
                gap.setLayoutParams(gap.getLayoutParams());
            }
            ghost(row, "view_more_comment_divider");
            ghost(row, "lb8");
            View opener = named(row, "i5f");
            boolean closed = opener != null && opener.getVisibility() == View.VISIBLE;
            View up = named(row, "eko");
            if (up != null) up.setAlpha(closed ? 1f : 0f);
            accent(row, "tv_reply_comment_title");
            if (!closed) accent(row, "eks");
            return;
        }
        ghost(row, "upz");
        air(named(row, "eva"), 5f);
        air(named(row, "ged"), 7.8f);
        View author = named(row, "euq");
        if (author instanceof TextView) {
            int side = Math.round(7f * d);
            if (author.getPaddingLeft() != side) author.setPadding(side, 0, side, 0);
            ((TextView) author).setTextColor(Ink.rim());
            InkTok.pill(author, NavBar.mix(Ink.hush(), Ink.rim(), .2f), 9f);
            ghost(row, "euj");
        }
    }

    private static View named(View row, String name) { return row.findViewById(InkTok.id(row, name)); }

    private static void ghost(View row, String name) {
        View view = named(row, name);
        if (view != null && view.getAlpha() != 0f) view.setAlpha(0f);
    }

    private static void accent(View row, String name) {
        View view = named(row, name);
        if (view instanceof TextView && ((TextView) view).getCurrentTextColor() != Ink.rim()) ((TextView) view).setTextColor(Ink.rim());
    }

    private static ArrayList<InkRow> shown() {
        ArrayList<InkRow> out = new ArrayList<>();
        java.util.ArrayList<InkRow> here = ALL.now();
        for (int i = here.size() - 1; i >= 0; i--) {
            InkRow one = here.get(i);
            View view = one == null ? null : one.host.get();
            if (view == null) continue;
            if (view.getParent() instanceof ViewGroup && view.isAttachedToWindow() && view.isShown()) out.add(one);
        }
        return out;
    }

    private static int print;
    private static long printed;

    static void frame() {
        if (ALL.isEmpty()) return;
        ArrayList<InkRow> rows = shown();
        if (rows.isEmpty()) return;
        float moved = 0f;
        int mark = rows.size();
        for (InkRow one : rows) {
            View view = one.host.get();
            mark = ((mark * 31 + System.identityHashCode(one)) * 31 + view.getTop()) * 31 + view.getHeight();
        }
        long now = android.os.SystemClock.uptimeMillis();
        boolean late = now - printed >= 130L, same = mark == print && !late;
        if (!same) print = mark;
        if (late) printed = now;
        if (!same) for (InkRow one : rows) {
            View view = one.host.get();
            if (InkPress.real(view) != one && !(view.getBackground() instanceof InkPress)) view.setBackground(one);
            int top = view.getTop();
            if (one.seenAt != Integer.MIN_VALUE) {
                float step = (top - one.seenAt) / one.d;
                if (Math.abs(step) < 160f && Math.abs(step) > Math.abs(moved)) moved = step;
            }
            one.seenAt = top;
            one.meet(rows, view);
            if (late || one.fresh) one.tidy();
        }
        View any = rows.get(0).host.get();
        if (!Motion.enabled(any.getContext()) || Calm.on()) return;
        if (Math.abs(moved) > .5f) {
            if (moved * was < 0f) side = -side;
            was = moved;
            thin.to = Ink.clamp(1f - Math.abs(moved) * .016f, .58f, 1f);
            sway.v = Ink.clamp(sway.v + side * Ink.clamp(Math.abs(moved), 0f, 18f) * .9f, -70f, 70f);
            LOOP.wake();
        } else if (thin.to != 1f) {
            thin.to = 1f;
            LOOP.wake();
        }
    }

    private static final int UNSURE = -1;
    private static final java.util.HashMap<Integer, Integer> TYPES = new java.util.HashMap<>();
    private static java.lang.reflect.Method where, source, typeAt, size;
    private static boolean blind;
    private int coming = UNSURE;
    private long asked;

    static void learn(java.util.Map<Integer, Integer> types, int type, int kind) {
        Integer had = types.get(type);
        types.put(type, had == null || had == kind ? kind : UNSURE);
    }

    static int guess(java.util.Map<Integer, Integer> types, int type) {
        Integer known = types.get(type);
        if (known != null) return known;
        return types.containsValue(ROOT) && types.containsValue(REPLY) && types.containsValue(MORE) ? ROOT : UNSURE;
    }

    private int ahead(View list, View view) {
        long now = android.os.SystemClock.uptimeMillis();
        if (blind || !fresh && asked != 0L && now - asked < 130L) return coming;
        asked = now;
        coming = UNSURE;
        try {
            if (where == null) {
                where = list.getClass().getMethod("getChildAdapterPosition", View.class);
                source = list.getClass().getMethod("getAdapter");
                Class<?> owner = source.getReturnType();
                size = owner.getMethod("getItemCount");
                typeAt = owner.getMethod("getItemViewType", int.class);
            }
            Object adapter = source.invoke(list);
            int at = ((Number) where.invoke(list, view)).intValue();
            if (adapter == null || at < 0) return coming;
            coming = at + 1 >= ((Number) size.invoke(adapter)).intValue() ? ROOT : guess(TYPES, ((Number) typeAt.invoke(adapter, at + 1)).intValue());
        } catch (Throwable error) {
            blind = true;
            Diary.note("ink row ahead: " + error);
        }
        return coming;
    }

    private void meet(ArrayList<InkRow> rows, View view) {
        if (kind == MORE) return;
        View after = null;
        InkRow found = null;
        for (InkRow one : rows) {
            View other = one.host.get();
            if (other == null || other.getParent() != view.getParent() || other.getTop() <= view.getTop()) continue;
            if (after == null || other.getTop() < after.getTop()) {
                after = other;
                found = one;
            }
        }
        boolean now;
        View list = (View) view.getParent();
        if (found != null) now = found.kind != ROOT && after.getTop() - view.getBottom() <= 3f * d;
        else {
            int next = ahead(list, view);
            now = next == UNSURE ? view.getBottom() >= list.getHeight() - list.getPaddingBottom() - 2 && (kind == REPLY || answers) : next == REPLY || next == MORE;
        }
        if (now == below) return;
        below = now;
        invalidateSelf();
    }

    private View kept(WeakReference<View> known, View row, String name) {
        View had = known.get();
        return had != null && had.isAttachedToWindow() ? had : named(row, name);
    }

    private void tidy() {
        View row = host.get();
        if (row == null) return;
        if (kind == MORE) {
            View opener = named(row, "i5f");
            boolean closed = opener != null && opener.getVisibility() == View.VISIBLE;
            if (closed == liked && !fresh) return;
            liked = closed;
            fresh = false;
            wear((ViewGroup) row, kind);
            invalidateSelf();
            return;
        }
        View all = kept(buttons, row, "ged"), good = kept(like, row, "nkf"), bad = kept(hate, row, "k7x"), sum = kept(number, row, "tv_like_count"), mark = kept(heart, row, "mgv");
        if (all == null || good == null || !(sum instanceof TextView) || mark == null) return;
        air(all, 7.8f);
        if (like.get() != good || heart.get() != mark) {
            buttons = new WeakReference<>(all);
            like = new WeakReference<>(good);
            hate = new WeakReference<>(bad);
            number = new WeakReference<>(sum);
            heart = new WeakReference<>(mark);
            sum.setTag(COUNT_INK, Ink.onRim());
            if (mark instanceof com.bytedance.tux.icon.TuxIconView) ((com.bytedance.tux.icon.TuxIconView) mark).setTintColor(Ink.onRim());
        }
        Object state = all.getTag(LIKED);
        boolean on = Boolean.TRUE.equals(state);
        if (on != liked || fresh) {
            boolean run = !fresh && Motion.enabled(row.getContext());
            liked = on;
            fresh = false;
            fill.to = on ? 1f : 0f;
            if (run) pour.wake();
            else fill.snap();
            invalidateSelf();
        }
        if (on && ((TextView) sum).getCurrentTextColor() != Ink.onRim()) ((TextView) sum).setTextColor(Ink.onRim());
        if (bad == null || good.getWidth() == 0 || bad.getWidth() == 0) return;
        float shift = bad.getVisibility() == View.VISIBLE ? bad.getLeft() - (good.getLeft() + end((TextView) sum) + 9f * d) : 0f;
        if (Math.abs(good.getTranslationX() - shift) > .6f) {
            good.setTranslationX(shift);
            invalidateSelf();
        }
    }

    private float end(TextView sum) {
        View mark = heart.get();
        if (sum.getVisibility() != View.VISIBLE || sum.length() == 0 || sum.getLayout() == null) return mark == null ? 0f : mark.getRight();
        return sum.getLeft() + sum.getPaddingLeft() + sum.getLayout().getLineWidth(0);
    }

    private boolean place(View row, View child) {
        if (child == null || child.getWidth() == 0 || !(row instanceof ViewGroup)) return false;
        box.set(0, 0, child.getWidth(), child.getHeight());
        try {
            ((ViewGroup) row).offsetDescendantRectToMyCoords(child, box);
        } catch (IllegalArgumentException gone) {
            return false;
        }
        return true;
    }

    @Override float ledge() { return kind == ROOT ? 8f * d : Float.NaN; }

    private boolean broken;

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (broken) {
            paint.setColor(Ink.hush());
            canvas.drawRoundRect(SIDE * d, kind == ROOT ? 8f * d : 0f, b.width() - SIDE * d, b.height(), 20f * d, 20f * d, paint);
            return;
        }
        int kept = canvas.save();
        try {
            render(canvas, b);
        } catch (RuntimeException error) {
            broken = true;
            Diary.note("ink row draw: " + error);
        }
        canvas.restoreToCount(kept);
    }

    private void render(Canvas canvas, Rect b) {
        View row = host.get();
        if (row == null || b.isEmpty()) return;
        float cx, cy, r;
        if (kind == MORE) {
            View words = named(row, "n_j");
            cx = axis == 0f ? 40f * d : axis;
            cy = place(row, words) ? box.exactCenterY() : b.height() * .4f;
            r = 11.5f * d;
        } else {
            View avatar = kept(face, row, "iwl");
            face = new WeakReference<>(avatar);
            boolean known = place(row, avatar);
            cx = known ? box.exactCenterX() : (kind == ROOT ? 40f : 83.7f) * d;
            cy = known ? box.exactCenterY() : (kind == ROOT ? 41f : 24f) * d;
            r = known ? box.width() / 2f + 2f * d : (kind == ROOT ? 25f : 18f) * d;
            if (kind == ROOT) axis = cx;
        }
        next[0] = b.width();
        next[1] = b.height();
        next[2] = cx;
        next[3] = cy;
        next[4] = r;
        next[5] = below ? 1f : 0f;
        next[6] = lean(d);
        next[7] = slim();
        next[8] = axis;
        if (!java.util.Arrays.equals(keys, next)) {
            System.arraycopy(next, 0, keys, 0, keys.length);
            build(b.width(), b.height(), cx, cy, r, next[6], 3f * d * next[7]);
        }
        paint.setColor(Ink.hush());
        canvas.drawPath(path, paint);
        int behind = InkTok.surface();
        paint.setColor(behind);
        for (int i = 0; i < many; i++) canvas.drawPath(cuts[i], paint);
        if (strung) {
            thread.setColor(behind);
            thread.setStrokeWidth(6f * d * next[7]);
            canvas.drawPath(line, thread);
        }
        if (kind == MORE) chevron(canvas, row, cx, cy);
        else buttons(canvas, row);
    }

    private void build(float w, float h, float cx, float cy, float r, float off, float n) {
        float left = SIDE * d, right = w - SIDE * d, top = kind == ROOT ? 8f * d : 0f, line0 = (axis == 0f ? 40f * d : axis) + off;
        boolean last = !below;
        float small = kind == ROOT ? 22f * d : 0f, big = last ? Math.min(34f * d, (h - top) * .5f) : 0f;
        radii[0] = radii[1] = radii[2] = radii[3] = small;
        radii[4] = radii[5] = radii[6] = radii[7] = big;
        many = 0;
        strung = false;
        path.reset();
        path.addRoundRect(left, top, right, h, radii, Path.Direction.CW);
        if (kind == ROOT) {
            bite(left, top, cx, cy, r);
            if (below) stem(cx, cy + r, h, line0, n);
        } else if (kind == REPLY) {
            hook(line0, cx, cy, r, n);
            if (below) {
                line.moveTo(line0, -1f);
                line.lineTo(line0, h + 1f);
            }
        } else {
            Path cut = cut();
            cut.moveTo(line0 - n, -1f);
            cut.cubicTo(line0 - n, cy - r - 4f * d, cx - 6f * d, cy - r, cx - 9f * d, cy - r * .5f);
            cut.lineTo(cx + 9f * d, cy - r * .5f);
            cut.cubicTo(cx + 6f * d, cy - r, line0 + n, cy - r - 4f * d, line0 + n, -1f);
            cut.close();
            ball(cx, cy, r);
        }
    }

    private Path cut() {
        Path cut = cuts[many++];
        cut.reset();
        return cut;
    }

    private void ball(float cx, float cy, float r) { cut().addCircle(cx, cy, r, Path.Direction.CW); }

    private void bite(float left, float top, float cx, float cy, float r) {
        float out = left - 2f * d;
        Path cut = cut();
        cut.moveTo(out, top - 2f * d);
        cut.lineTo(out, cy + 27f * d);
        cut.lineTo(left, cy + 27f * d);
        cut.cubicTo(left, cy + 12f * d, cx - r - 1.7f * d, cy + 3.8f * d, cx - r * .866f, cy + r * .5f);
        oval.set(cx - r, cy - r, cx + r, cy + r);
        cut.arcTo(oval, 150f, -150f, false);
        cut.cubicTo(cx + r + 1f * d, top + 6f * d, cx + r + 7f * d, top, cx + r + 21f * d, top);
        cut.lineTo(cx + r + 21f * d, top - 2f * d);
        cut.close();
    }

    private void stem(float cx, float from, float h, float to, float n) {
        float neck = Math.min(from + 18f * d, h), end = h + 1f, a = Ink.mix(neck, end, .4f), c = Ink.mix(neck, end, .7f);
        Path cut = cut();
        cut.moveTo(cx - 13f * d, from - 4f * d);
        cut.cubicTo(cx - 5f * d, from + 3f * d, cx - n, from + 8f * d, cx - n, neck);
        cut.cubicTo(cx - n, a, to - n, c, to - n, end);
        cut.lineTo(to + n, end);
        cut.cubicTo(to + n, c, cx + n, a, cx + n, neck);
        cut.cubicTo(cx + n, from + 8f * d, cx + 5f * d, from + 3f * d, cx + 13f * d, from - 4f * d);
        cut.close();
    }

    private void hook(float x, float cx, float cy, float r, float n) {
        line.reset();
        line.moveTo(x, -1f);
        line.lineTo(x, Math.max(0f, cy - 16f * d));
        line.cubicTo(x, cy - 3f * d, x + 8f * d, cy, cx - r + 3f * d, cy);
        strung = true;
        float root = cx - r;
        Path cut = cut();
        cut.moveTo(root - 9f * d, cy - n);
        cut.cubicTo(root - 3f * d, cy - n, root + 1f * d, cy - 7f * d, root + 5f * d, cy - 12f * d);
        cut.lineTo(root + 5f * d, cy + 12f * d);
        cut.cubicTo(root + 1f * d, cy + 7f * d, root - 3f * d, cy + n, root - 9f * d, cy + n);
        cut.close();
        ball(cx, cy, r);
    }

    private void chevron(Canvas canvas, View row, float cx, float cy) {
        View opener = named(row, "i5f");
        float way = opener != null && opener.getVisibility() == View.VISIBLE ? 1f : -1f;
        line.reset();
        line.moveTo(cx - 4.2f * d, cy - 2f * d * way);
        line.lineTo(cx, cy + 2.2f * d * way);
        line.lineTo(cx + 4.2f * d, cy - 2f * d * way);
        thread.setStrokeWidth(2f * d);
        thread.setStrokeCap(Paint.Cap.ROUND);
        thread.setStrokeJoin(Paint.Join.ROUND);
        thread.setColor(Ink.rim());
        canvas.drawPath(line, thread);
        thread.setStrokeCap(Paint.Cap.BUTT);
    }

    private void buttons(Canvas canvas, View row) {
        View good = like.get(), bad = hate.get(), mark = heart.get(), sum = number.get();
        if (good == null || mark == null || good.getVisibility() != View.VISIBLE || !place(row, good)) return;
        float x = box.left + good.getTranslationX(), y = box.exactCenterY(), half = 15f * d;
        float from = x + mark.getLeft() - 8f * d, to = x + (sum instanceof TextView ? end((TextView) sum) : mark.getRight()) + 9f * d;
        if (to - from < half * 2f) {
            float middle = x + (mark.getLeft() + mark.getRight()) / 2f;
            from = middle - half;
            to = middle + half;
        }
        paint.setColor(InkTok.surface());
        canvas.drawRoundRect(from, y - half, to, y + half, half, half, paint);
        if (bad != null && bad.getVisibility() == View.VISIBLE && place(row, bad)) canvas.drawCircle(box.exactCenterX(), box.exactCenterY(), half, paint);
        if (fill.x < .01f) return;
        paint.setColor(Ink.rim());
        if (fill.x > .985f) {
            canvas.drawRoundRect(from, y - half, to, y + half, half, half, paint);
            return;
        }
        int kept = canvas.save();
        pill.reset();
        pill.addRoundRect(from, y - half, to, y + half, half, half, Path.Direction.CW);
        canvas.clipPath(pill);
        canvas.drawCircle(x + (mark.getLeft() + mark.getRight()) / 2f, y, (to - from) * fill.x, paint);
        canvas.restoreToCount(kept);
    }
}
