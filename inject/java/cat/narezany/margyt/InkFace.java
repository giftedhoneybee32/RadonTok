package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

final class InkFace {

    private static final int HEAD = 0x7e0c0841;

    private InkFace() {}

    static final class Head {
        LinearLayout row, column;
        View avatar, names, numbers;
        boolean aside, note, banner, set;
        int top, high;
        View tap;
        android.graphics.Rect spot;
        long lost, since;
        int hold, held, idle;
        CharSequence text;
    }

    private static final Herd<Head> HEADS = new Herd<>();

    private static boolean moved(Head head) {
        ViewGroup.LayoutParams words = head.column.getLayoutParams(), face = head.avatar.getLayoutParams();
        return head.set && words instanceof ViewGroup.MarginLayoutParams && (((ViewGroup.MarginLayoutParams) words).topMargin != head.top || face instanceof ViewGroup.MarginLayoutParams && ((ViewGroup.MarginLayoutParams) face).topMargin != head.high);
    }

    static boolean steady() {
        boolean wait = false;
        long now = android.os.SystemClock.uptimeMillis();
        java.util.ArrayList<Head> here = HEADS.now();
        for (int i = here.size() - 1; i >= 0; i--) {
            Head head = here.get(i);
            if (head == null || head.row == null) { HEADS.drop(head); continue; }
            if (!head.row.isAttachedToWindow() || !head.row.isShown()) continue;
            View column = InkTok.parent(head.row);
            int wanted = InkTok.id(head.row, "tkf");
            while (column != null && column.getId() != wanted) column = InkTok.parent(column);
            if (now - head.since > 1000L) {
                head.since = now;
                head.held = 0;
            }
            if (moved(head) && head.held < 8) head.hold = 3;
            if (head.hold > 0) {
                head.hold--;
                head.held++;
                head(head.row);
                if (column != null) {
                    parts(column);
                    column.requestLayout();
                }
                named(head, column);
                wait = true;
                continue;
            }
            named(head, column);
            if (column instanceof ViewGroup) flow((ViewGroup) column);
        }
        return wait;
    }

    static void named(Head head, View column) {
        if (column == null) return;
        View name = head.names.findViewById(InkTok.id(head.row, "tjz"));
        if (!(name instanceof TextView)) return;
        if (((TextView) name).getText() == head.text) {
            if (Looks.painted((TextView) name) || ++head.idle % 24 != 0) return;
            int[] colours = Looks.of(ProfileVerdict.uidOf(column));
            if (colours != null && colours.length > 1) Looks.paint((TextView) name, colours);
            return;
        }
        String uid = ProfileVerdict.uidOf(column);
        if (uid == null) return;
        Badge.again((TextView) name, uid);
        head.text = ((TextView) name).getText();
    }

    private static final java.util.WeakHashMap<View, Integer> TOPS = new java.util.WeakHashMap<>();
    private static final java.util.WeakHashMap<View, Integer> COUNTS = new java.util.WeakHashMap<>();

    static void flow(ViewGroup column) { flow(column, false); }

    static void flow(ViewGroup column, boolean pushed) {
        int now = 0;
        for (int i = 0; i < column.getChildCount(); i++) if (column.getChildAt(i).getVisibility() == View.VISIBLE && column.getChildAt(i).getHeight() > 0) now++;
        Integer was = COUNTS.put(column, now);
        boolean glide = was != null && (pushed || was != now) && was > 0 && Motion.enabled(column.getContext());
        glide(column, 0, glide, true);
        if (column.getParent() instanceof ViewGroup) glide((ViewGroup) column.getParent(), ((ViewGroup) column.getParent()).indexOfChild(column) + 1, glide, false);
    }

    private static void glide(ViewGroup group, int from, boolean run, boolean fresh) {
        for (int i = from; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getHeight() == 0) { TOPS.remove(child); continue; }
            Integer was = TOPS.put(child, child.getTop());
            if (!run) continue;
            if (was == null) {
                if (!fresh) continue;
                float full = child.getAlpha();
                if (full < .05f) continue;
                child.setAlpha(0f);
                child.animate().alpha(full).setStartDelay(Thick.time(110L)).setDuration(Thick.time(260L)).start();
            } else if (Math.abs(was - child.getTop()) > 2 && child.getTranslationY() == 0f) {
                child.setTranslationY(was - child.getTop());
                child.animate().translationY(0f).setStartDelay(0L).setDuration(Thick.time(420L)).setInterpolator(new android.view.animation.PathInterpolator(.2f, .9f, .25f, 1f)).start();
            }
        }
    }

    static void head(View view) {
        if (!(view instanceof LinearLayout) || view instanceof InkFront.Row) return;
        LinearLayout row = (LinearLayout) view;
        Object known = row.getTag(HEAD);
        Head head = known instanceof Head ? (Head) known : null;
        if (head == null) {
            head = take(row);
            if (head == null) return;
            row.setTag(HEAD, head);
            HEADS.add(head, row);
        }
        View cover = InkTok.near(row, InkTok.id(row, "bzh"));
        boolean banner = cover instanceof ViewGroup && pictured((ViewGroup) cover, 3);
        View note = head.avatar.findViewById(InkTok.id(row, "ujk"));
        boolean noted = note != null && note.getVisibility() == View.VISIBLE && note.getWidth() > 0;
        InkTok.open(head.avatar, 5);
        free(head.avatar, 5);
        Frames.fence(row);
        boolean moved = moved(head);
        if (head.set && (head.note && !noted || head.banner && !banner)) {
            long time = android.os.SystemClock.uptimeMillis();
            if (head.lost == 0L) {
                head.lost = time;
                final LinearLayout kept = row;
                row.postDelayed(() -> { if (kept.isAttachedToWindow()) head(kept); }, 460L);
            }
            if (time - head.lost < 450L) {
                noted |= head.note;
                banner |= head.banner;
            }
        } else head.lost = 0L;
        if (!head.set || noted != head.note || banner != head.banner || moved) {
            head.note = noted;
            head.banner = banner;
            head.set = true;
            place(head);
        }
        if (noted && note != null && note.getWidth() > 0) beside(head, note);
        if (!head.aside) even(head.numbers, 0);
    }

    private static Head take(LinearLayout row) {
        if (row.getChildCount() < 2) return null;
        Head head = new Head();
        int face = InkTok.id(row, "tgt");
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child.getId() == face) head.avatar = child;
            else if (child instanceof LinearLayout && head.column == null) head.column = (LinearLayout) child;
        }
        if (head.avatar == null || head.column == null || head.column.getChildCount() < 2 || head.column.getOrientation() != LinearLayout.VERTICAL) return null;
        head.row = row;
        head.names = head.column.getChildAt(0);
        head.numbers = head.column.getChildAt(head.column.getChildCount() - 1);
        head.aside = Flags.newProfile();
        float d = InkTok.d(row);
        ViewGroup.LayoutParams outer = row.getLayoutParams();
        if (outer instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) outer;
            margins.leftMargin = margins.rightMargin = 0;
            margins.setMarginStart(0);
            margins.setMarginEnd(0);
        }
        outer.width = ViewGroup.LayoutParams.MATCH_PARENT;
        outer.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        row.setLayoutParams(outer);
        row.setPadding(0, 0, 0, row.getPaddingBottom());
        row.setBaselineAligned(false);
        row.removeView(head.avatar);
        row.removeView(head.column);
        if (head.aside) {
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP | Gravity.START);
            row.addView(head.avatar, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(head.column, 1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            head.column.setGravity(Gravity.START);
        } else {
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            row.addView(head.avatar, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(head.column, 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            head.column.setGravity(Gravity.CENTER_HORIZONTAL);
            centre(head.names, 3);
            centre(head.numbers, 2);
        }
        InkTok.open(head.avatar, 5);
        numbers(head.numbers, 0, d);
        return head;
    }

    static void free(View view, int depth) {
        if (!(view instanceof ViewGroup) || depth < 0) return;
        ((ViewGroup) view).setClipChildren(false);
        ((ViewGroup) view).setClipToPadding(false);
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) free(((ViewGroup) view).getChildAt(i), depth - 1);
    }

    static void numbers(View view, int depth, float d) {
        if (view.getId() == InkTok.id(view, "tl6")) InkTok.head(view, 25f);
        if (depth > 3 || !(view instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) numbers(((ViewGroup) view).getChildAt(i), depth + 1, d);
    }

    private static void even(View view, int depth) {
        if (!(view instanceof ViewGroup) || depth > 2) return;
        View count = null, name = null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getId() == InkTok.id(view, "tl6")) count = child;
            else if (child.getId() == InkTok.id(view, "tl5")) name = child;
            else even(child, depth + 1);
        }
        if (count == null || name == null || count.getWidth() == 0 || name.getWidth() == 0) return;
        float a = count.getLeft() + count.getWidth() / 2f, b = name.getLeft() + name.getWidth() / 2f, middle = Math.max(a, b);
        count.setTranslationX(middle - a);
        name.setTranslationX(middle - b);
    }

    private static final Herd<Hang> HANGS = new Herd<>();

    static void cover(View view) {
        if (view.getForeground() instanceof Hang) return;
        Hang made = new Hang(view);
        InkTok.open(view, 3);
        view.setForeground(made);
        HANGS.add(made, view);
    }

    static void frame() {
        java.util.ArrayList<Hang> here = HANGS.now();
        for (int i = here.size() - 1; i >= 0; i--) {
            Hang one = here.get(i);
            View view = one == null ? null : one.host.get();
            if (view == null) continue;
            if (view.isAttachedToWindow() && view.isShown()) one.check();
        }
    }

    static void margins(Head head) {
        float d = InkTok.d(head.row);
        LinearLayout.LayoutParams face = (LinearLayout.LayoutParams) head.avatar.getLayoutParams(), words = (LinearLayout.LayoutParams) head.column.getLayoutParams();
        ViewGroup.MarginLayoutParams numbers = head.numbers.getLayoutParams() instanceof ViewGroup.MarginLayoutParams ? (ViewGroup.MarginLayoutParams) head.numbers.getLayoutParams() : null;
        int lifted = head.note ? Math.round(-18f * d) : 0;
        if (head.aside) {
            face.topMargin = Math.round((head.banner ? 14f : head.note ? 18f : 4f) * d) + lifted;
            words.topMargin = Math.round((head.banner ? head.note ? 51f : 38f : head.note ? 56f : 4f) * d);
            words.leftMargin = Math.round(1f * d);
            if (numbers != null) numbers.topMargin = Math.round((head.banner ? 4f : 21f) * d);
        } else {
            face.topMargin = Math.round((head.banner ? 24f : 14f) * d) + lifted;
            words.topMargin = Math.round(2f * d);
            if (numbers != null) numbers.topMargin = Math.round(8f * d);
        }
        head.top = words.topMargin;
        head.high = face.topMargin;
        face.leftMargin = head.aside ? Math.round(7f * d) : 0;
    }

    private static void place(Head head) {
        margins(head);
        head.avatar.setLayoutParams(head.avatar.getLayoutParams());
        head.column.setLayoutParams(head.column.getLayoutParams());
        if (head.numbers.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) head.numbers.setLayoutParams(head.numbers.getLayoutParams());
    }

    static void beside(Head head, View note) {
        float d = InkTok.d(head.row);
        InkTok.open(note, 6);
        View face = head.avatar.findViewById(InkTok.id(note, "buf"));
        if (face == null || face.getWidth() == 0) return;
        float left = 0f;
        for (View up = note; up != null && up != head.avatar; up = up.getParent() instanceof View ? (View) up.getParent() : null) left += up.getLeft();
        float want = (head.aside ? 118f : 122f) * d - left;
        if (Math.abs(note.getTranslationX() - want) > 1f) note.setTranslationX(want);
        float down = head.aside ? head.banner ? 2f * d : -4f * d : 4f * d;
        if (Math.abs(note.getTranslationY() - down) > 1f) note.setTranslationY(down);
        View tap = tap(note, 0);
        for (View up = note; tap == null && up != null && up != head.row; up = InkTok.parent(up)) if (up.hasOnClickListeners()) tap = up;
        if (tap == null) return;
        int[] at = new int[2], base = new int[2];
        note.getLocationInWindow(at);
        head.row.getLocationInWindow(base);
        int x = at[0] - base[0], y = at[1] - base[1], more = Math.round(6f * d);
        android.graphics.Rect spot = new android.graphics.Rect(x - more, y - more, x + note.getWidth() + more, y + note.getHeight());
        if (head.tap == tap && spot.equals(head.spot)) return;
        head.tap = tap;
        head.spot = spot;
        head.row.setTouchDelegate(new android.view.TouchDelegate(spot, tap));
    }

    private static View tap(View view, int depth) {
        if (view.hasOnClickListeners()) return view;
        if (!(view instanceof ViewGroup) || depth > 5) return null;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = tap(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static void centre(View view, int depth) {
        if (view instanceof LinearLayout) ((LinearLayout) view).setGravity(Gravity.CENTER_HORIZONTAL);
        ViewGroup.LayoutParams at = view.getLayoutParams();
        if (at instanceof LinearLayout.LayoutParams && view.getParent() instanceof LinearLayout && ((LinearLayout) view.getParent()).getOrientation() == LinearLayout.VERTICAL) {
            ((LinearLayout.LayoutParams) at).gravity = Gravity.CENTER_HORIZONTAL;
            view.setLayoutParams(at);
        } else if (at instanceof FrameLayout.LayoutParams) {
            ((FrameLayout.LayoutParams) at).gravity = Gravity.CENTER_HORIZONTAL;
            view.setLayoutParams(at);
        }
        if (view instanceof TextView) ((TextView) view).setGravity(Gravity.CENTER_HORIZONTAL);
        if (depth <= 0 || !(view instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) centre(((ViewGroup) view).getChildAt(i), depth - 1);
    }

    private static View image(ViewGroup group, int depth) {
        View best = null;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            if (child instanceof ImageView && ((ImageView) child).getDrawable() != null && child.getHeight() > 0) best = child;
            else if (child instanceof ViewGroup && depth > 0 && best == null) best = image((ViewGroup) child, depth - 1);
            else if (best != null && !(child instanceof ViewGroup) && child.getAlpha() != 0f && child.getWidth() >= group.getWidth() * .9f) child.setAlpha(0f);
        }
        return best;
    }

    static boolean pictured(ViewGroup group, int depth) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            if (child instanceof ImageView && ((ImageView) child).getDrawable() != null && child.getHeight() > 0) return true;
            if (child instanceof ViewGroup && depth > 0 && pictured((ViewGroup) child, depth - 1)) return true;
        }
        return false;
    }

    private static void join(ViewGroup column) {
        View first = null, second = null;
        int between = 0;
        for (int i = 0; i < column.getChildCount(); i++) {
            View child = column.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) continue;
            boolean plate = child.getBackground() instanceof Plate && ((Plate) child.getBackground()).wide && child instanceof LinearLayout;
            if (plate && first == null) first = child;
            else if (plate && second == null) second = child;
            else if (first != null && second == null) between++;
        }
        if (first == null || second == null) return;
        if (between > 0) {
            ViewGroup.LayoutParams at = second.getLayoutParams();
            column.removeView(second);
            column.addView(second, column.indexOfChild(first) + 1, at);
        }
        glue(first, true);
        glue(second, false);
    }

    private static void glue(View view, boolean head) {
        ((Plate) view.getBackground()).part(head ? 1 : 2);
        if (!(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) return;
        ViewGroup.MarginLayoutParams at = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (head && at.bottomMargin == 0 || !head && at.topMargin == 0) return;
        if (head) at.bottomMargin = 0;
        else at.topMargin = 0;
        view.setLayoutParams(at);
    }

    static void parts(View view) {
        if (!(view instanceof ViewGroup) || InkSlab.live(view)) return;
        ViewGroup column = (ViewGroup) view;
        join(column);
        for (int i = 0; i < column.getChildCount(); i++) {
            View child = column.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getWidth() == 0) continue;
            Drawable back = InkPress.real(child);
            if (back instanceof GradientDrawable && !(back instanceof Design.FixedGradient)) {
                boolean wide = !ProfileTrack.pill(child) && child.getWidth() > column.getWidth() * .75f;
                child.setBackground(new Plate(child, wide));
                if (wide) plate(child);
                continue;
            }
            if (!(back instanceof Plate)) chips(child, 0);
            else if (((Plate) back).wide) plate(child);
        }
    }

    private static void plate(View view) {
        if (view instanceof TextView) { ((TextView) view).setTextColor(Ink.milk()); return; }
        if (!(view instanceof ViewGroup)) return;
        boolean[] first = {true};
        words((ViewGroup) view, first);
    }

    private static void words(ViewGroup group, boolean[] first) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                if (first[0]) {
                    InkTok.head(child, 20.5f);
                    ((TextView) child).setTextColor(Ink.milk());
                    first[0] = false;
                } else if (((TextView) child).getCurrentTextColor() != Ink.dim()) {
                    ((TextView) child).setTextColor(Ink.dim());
                    child.setAlpha(1f);
                }
            } else if (child instanceof ViewGroup) words((ViewGroup) child, first);
        }
    }

    private static void chips(View view, int depth) { chips(view, depth, InkTok.surface()); }

    static void chips(View view, int depth, int fill) {
        if (!(view instanceof ViewGroup) || depth > 5) return;
        ViewGroup group = (ViewGroup) view;
        float d = InkTok.d(view);
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            Drawable back = InkPress.real(child);
            if (back != null && !(back instanceof InkTok.Shape) && child.getHeight() > 24f * d && child.getHeight() < 56f * d && child.getWidth() > 30f * d) {
                int colour = Bubbles.solid(back);
                float[] hsv = new float[3];
                android.graphics.Color.colorToHSV(colour, hsv);
                boolean loud = colour >>> 24 > 200 && hsv[1] > .30f && hsv[2] > .42f;
                if (!loud && (colour != 0 || back instanceof GradientDrawable)) {
                    InkTok.pill(child, fill, 26f);
                    continue;
                }
                if (loud) continue;
            }
            chips(child, depth + 1, fill);
        }
    }

    static final class Plate extends InkTok.Shape {
        final boolean wide;
        private int part;

        void part(int now) {
            if (part == now) return;
            part = now;
            invalidateSelf();
        }

        @Override float ledge() { return part == 2 ? Float.NaN : 0f; }

        private final float[] radii = new float[8];

        Plate(View host, boolean wide) {
            super(host, InkTok.surface());
            this.wide = wide;
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float most = b.height() / 2f, small = wide ? Math.min(20f * d, most) : most, big = wide ? Math.min(32f * d, most) : most;
            radii[0] = radii[1] = radii[2] = radii[3] = part == 2 ? 0f : small;
            radii[4] = radii[5] = radii[6] = radii[7] = part == 1 ? 0f : big;
            path.reset();
            path.addRoundRect(b.left, b.top, b.right, b.bottom, radii, Path.Direction.CW);
            paint.setColor(InkTok.surface());
            canvas.drawPath(path, paint);
        }
    }

    static final class Hang extends InkTok.Shape {
        private final int[] at = new int[2], face = new int[2], spot = new int[2];
        private WeakReference<View> avatar = new WeakReference<>(null), numbers = new WeakReference<>(null);
        private final Path hole = new Path(), drop = new Path();
        final InkTide tide;
        private ViceGradient sky;
        private Paint top;

        Hang(View host) {
            super(host, InkTok.page());
            tide = new InkTide(host, .5f, true, this);
            tide.arrive();
        }

        private int seen = Integer.MIN_VALUE;
        private final InkGoo goo = new InkGoo();
        private final Ink.Spring fat = new Ink.Spring(0f, 150f, 9f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                fat.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && !fat.still(.03f);
            }
        };

        private final float[] shape = new float[7];

        private boolean drawnAs(float... now) {
            boolean same = true;
            for (int i = 0; i < shape.length; i++) {
                float next = Math.round(now[i] * 4f) / 4f;
                if (shape[i] != next) { shape[i] = next; same = false; }
            }
            return same && !drop.isEmpty();
        }

        void check() {
            View known = avatar.get(), view = host.get();
            if (known == null || view == null) return;
            known.getLocationInWindow(face);
            view.getLocationInWindow(at);
            int now = face[1] - at[1];
            if (now == seen) return;
            if (seen != Integer.MIN_VALUE && Math.abs(now - seen) < 200f * d) {
                fat.v += Ink.clamp((seen - now) / d * 1.6f, -26f, 26f);
                loop.wake();
            }
            seen = now;
            invalidateSelf();
        }

        private View find(WeakReference<View> known, String... names) {
            View had = known.get();
            if (had != null && had.isAttachedToWindow()) return had;
            View view = host.get(), stage = InkTok.parent(view);
            if (stage == null) return null;
            for (String name : names) {
                int id = InkTok.id(view, name);
                View found = InkTok.near(view, id);
                if (found != null) return found;
            }
            return null;
        }

        @Override public void draw(Canvas canvas) {
            int kept = canvas.save();
            canvas.clipRect(0f, -20000f, getBounds().width(), 40000f);
            fill(canvas);
            canvas.restoreToCount(kept);
        }

        private void fill(Canvas canvas) {
            View view = host.get();
            Rect b = getBounds();
            if (view == null || b.isEmpty()) return;
            View known = find(avatar, "tgt", "bti"), counts = find(numbers, "ti4", "tl6");
            avatar = new WeakReference<>(known);
            numbers = new WeakReference<>(counts);
            if (known == null || known.getWidth() == 0) return;
            View inner = known.findViewById(InkTok.id(view, "buf"));
            if (inner == null || inner.getHeight() == 0) inner = known;
            view.getLocationInWindow(at);
            inner.getLocationInWindow(face);
            float w = b.width(), cx = face[0] - at[0] + inner.getWidth() / 2f, cy = face[1] - at[1] + inner.getHeight() * .52f;
            boolean picture = view instanceof ViewGroup && pictured((ViewGroup) view, 3), aside = cx < w * .4f;
            float side = cy - 22f * d;
            if (picture) {
                View image = image((ViewGroup) view, 3);
                if (image != null) {
                    image.getLocationInWindow(spot);
                    side = Math.min(side, spot[1] - at[1] + image.getHeight() - 24f * d);
                }
            }
            if (!picture && aside && counts != null) {
                counts.getLocationInWindow(spot);
                side = spot[1] - at[1] - (counts.getId() == InkTok.id(view, "ti4") ? 27f : 21f) * d;
            }
            float depth = 21f * d + tide.out();
            tide.edge = side;
            tide.settle(Ink.clamp(cx / w, .14f, .86f));
            path.reset();
            if (side > 20f * d) {
                Ink.belly(path, w, side + depth, depth, tide.at() * w);
                float r = inner.getWidth() * .5f + 1f * d;
                r = Math.min(r, 56f * d);
                float up = -at[1], long0 = cy - up, thin = Ink.clamp(170f * d / Math.max(60f * d, long0), .62f, 1.35f);
                float neck = Ink.clamp(19f * thin + fat.x, 9f, 34f) * d;
                boolean same = drawnAs(picture ? 1f : 0f, cx, cy, r, w, picture ? up : side, picture ? neck : depth);
                if (!same) goo.clear();
                if (same) {
                } else if (picture) {
                    goo.box(cx, up - 71f * d, 150f * d, 60f * d, 0f, 0f);
                    goo.box(cx, (up - 40f * d + cy) / 2f, neck, (cy - up + 40f * d) / 2f, 0f, 49f * d);
                    goo.ball(cx, cy, r, 49f * d);
                } else {
                    goo.box(w / 2f, side / 2f - 40f * d, w / 2f + 24f * d, side / 2f + 40f * d + depth * .4f, 0f, 0f);
                    goo.ball(cx, cy, r, 40f * d);
                }
                if (!same && !goo.trace(drop, 3.7f * d)) {
                    drop.reset();
                    drop.addCircle(cx, cy, r, Path.Direction.CW);
                }
            }
            hole.reset();
            hole.setFillType(Path.FillType.EVEN_ODD);
            hole.addRect(-2f, 0f, w + 2f, b.height() + 2f, Path.Direction.CW);
            if (picture && side > 20f * d) hole.addPath(path);
            if (Themes.gradientOn()) {
                if (sky == null) sky = new ViceGradient(view, InkTok.page(), null);
                sky.setBounds(b);
                int kept = canvas.save();
                canvas.clipPath(hole);
                sky.draw(canvas);
                canvas.restoreToCount(kept);
            } else {
                paint.setColor(InkTok.page());
                canvas.drawPath(hole, paint);
            }
            if (!picture && side > 20f * d) {
                paint.setColor(InkTok.surface());
                canvas.drawPath(path, paint);
                canvas.drawPath(drop, paint);
            }
            if (picture && side > 20f * d) {
                if (top == null) {
                    top = new Paint();
                    top.setShader(new android.graphics.LinearGradient(0f, 0f, 0f, 100f * d, 0x80000000, 0, android.graphics.Shader.TileMode.CLAMP));
                }
                canvas.drawRect(0f, 0f, w, Math.min(100f * d, side), top);
                paint.setColor(InkTok.surface());
                canvas.drawPath(drop, paint);
                tide.rain(canvas, paint, cx, cy + Math.min(inner.getWidth() * .5f + 1f * d, 56f * d), InkTok.surface(), 0f);
            } else if (side > 20f * d) tide.rain(canvas, paint, tide.at() * w, side + depth, InkTok.surface(), 0f);
        }
    }
}
