package cat.narezany.margyt;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

public final class InkFront {

    private static final int KNOWN = 0x7e0c08e3;
    private static final Herd<Row> ROWS = new Herd<>();
    private static final ArrayList<WeakReference<LinearLayout>> STIRRED = new ArrayList<>();

    private static boolean pushed;

    private InkFront() {}

    public static LinearLayout row(Context context) {
        try {
            if (InkTok.wanted()) return new Row(context);
        } catch (Throwable error) {
            Diary.note("ink front row: " + error);
        }
        return new LinearLayout(context);
    }

    public static LinearLayout words(Context context) {
        try {
            if (InkTok.wanted()) return new Words(context);
        } catch (Throwable error) {
            Diary.note("ink front words: " + error);
        }
        return new LinearLayout(context);
    }

    public static LinearLayout shelf(Context context) {
        try {
            if (InkTok.wanted()) return new InkFlow(context);
        } catch (Throwable error) {
            Diary.note("ink front shelf: " + error);
        }
        return new LinearLayout(context);
    }

    static final class Words extends LinearLayout {
        Words(Context context) { super(context); }

        @Override public void addView(View child, int index, ViewGroup.LayoutParams params) {
            super.addView(child, index < 0 ? -1 : Math.min(index, getChildCount()), params);
        }
    }

    public static void column(LinearLayout column) {
        try {
            if (column == null || !InkTok.wanted() || column.getTag(KNOWN) != null) return;
            column.setTag(KNOWN, Boolean.TRUE);
            column.addOnLayoutChangeListener((view, a, b, c, e, f, g, h, i) -> {
                try {
                    InkFace.parts(view);
                } catch (RuntimeException error) {
                    Diary.detail("ink front parts: " + error);
                }
                STIRRED.add(new WeakReference<>((LinearLayout) view));
            });
        } catch (Throwable error) {
            Diary.note("ink front column: " + error);
        }
    }

    public static void cover(View view) {
        try {
            if (view == null || !InkTok.wanted() || view.getTag(KNOWN) != null) return;
            view.setTag(KNOWN, Boolean.TRUE);
            InkSlab.install(view);
            if (view.isAttachedToWindow()) {
                InkFace.cover(view);
                return;
            }
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View now) {
                    now.removeOnAttachStateChangeListener(this);
                    try {
                        InkFace.cover(now);
                    } catch (Throwable error) {
                        Diary.note("ink front cover: " + error);
                    }
                }

                @Override public void onViewDetachedFromWindow(View now) { }
            });
        } catch (Throwable error) {
            Diary.note("ink front cover: " + error);
        }
    }

    static void frame() {
        java.util.ArrayList<Row> here = ROWS.now();
        for (int i = here.size() - 1; i >= 0; i--) {
            Row row = here.get(i);
            if (row == null) continue;
            if (row.isAttachedToWindow() && row.isShown()) row.look();
        }
        if (STIRRED.isEmpty()) return;
        ArrayList<WeakReference<LinearLayout>> all = new ArrayList<>(STIRRED);
        STIRRED.clear();
        ArrayList<LinearLayout> done = new ArrayList<>();
        for (WeakReference<LinearLayout> one : all) {
            LinearLayout column = one.get();
            if (column == null || done.contains(column) || !column.isAttachedToWindow() || !column.isShown()) continue;
            done.add(column);
            InkFace.flow(column, pushed);
        }
        pushed = false;
    }

    static final class Row extends LinearLayout {
        private final InkFace.Head head = new InkFace.Head();
        private final int face, page;
        private final Runnable again = this::requestLayout;
        private long lost;
        private boolean broken, drawn, shownNote, shownBanner, spread;
        private LinearLayout sum;
        private final View blank = new View(getContext());
        private final android.graphics.Rect box = new android.graphics.Rect();
        float bulbX, bulbY, bulbR, stats;

        Row(Context context) {
            super(context);
            face = InkTok.id(this, "tgt");
            page = InkTok.id(this, "tkf");
            head.row = this;
            head.aside = true;
            head.set = true;
            setGravity(Gravity.TOP | Gravity.START);
            setBaselineAligned(false);
            ROWS.add(this, this);
        }

        @Override public void setLayoutParams(ViewGroup.LayoutParams params) {
            if (params != null) params.width = LayoutParams.MATCH_PARENT;
            if (params instanceof MarginLayoutParams) {
                MarginLayoutParams at = (MarginLayoutParams) params;
                at.leftMargin = at.rightMargin = 0;
                at.setMarginStart(0);
                at.setMarginEnd(0);
            }
            super.setLayoutParams(params);
        }

        @Override public void addView(View child, int index, ViewGroup.LayoutParams params) {
            if (child.getId() == face) {
                head.avatar = child;
                super.addView(child, 0, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
                return;
            }
            boolean led = getChildCount() > 0 && getChildAt(0).getId() == face;
            int at = index < 0 ? getChildCount() : Math.max(led ? 1 : 0, Math.min(index, getChildCount()));
            if (child instanceof LinearLayout && (head.column == null || head.column.getParent() != this)) {
                head.column = (LinearLayout) child;
                head.column.setGravity(Gravity.START);
                super.addView(child, at, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                return;
            }
            super.addView(child, at, params);
        }

        private boolean noted(boolean measured) {
            View note = head.avatar.findViewById(InkTok.id(this, "ujk"));
            for (View up = note; up != null && up != head.avatar; up = InkTok.parent(up)) if (up.getVisibility() != VISIBLE) return false;
            return note != null && (note.getMeasuredWidth() > 0 || !measured && !note.isLaidOut());
        }

        private boolean pictured() {
            View cover = InkTok.near(this, InkTok.id(this, "bzh"));
            return cover instanceof ViewGroup && InkFace.pictured((ViewGroup) cover, 3);
        }

        boolean ready() {
            return !broken && head.avatar != null && head.column != null && head.avatar.getParent() == this && head.column.getParent() == this && head.column.getChildCount() > 0;
        }

        private void pull(boolean out) {
            if (out && (sum == null || sum.getParent() != this)) {
                int count = InkTok.id(this, "tl6");
                for (int i = 1; i < head.column.getChildCount(); i++) {
                    View one = head.column.getChildAt(i);
                    if (!(one instanceof LinearLayout) || one.findViewById(count) == null) continue;
                    head.column.removeView(one);
                    sum = (LinearLayout) one;
                    super.addView(sum, getChildCount(), new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
                    return;
                }
            } else if (!out && sum != null && sum.getParent() == this) {
                removeView(sum);
                shift(0f);
                head.column.addView(sum, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
                sum = null;
            }
        }

        private void share() {
            if (sum == null || sum.getChildCount() != 3) return;
            float[] parts = {1f, 1.2f, 1.25f};
            for (int i = 0; i < 3; i++) {
                if (!(sum.getChildAt(i).getLayoutParams() instanceof LayoutParams)) return;
                LayoutParams at = (LayoutParams) sum.getChildAt(i).getLayoutParams();
                at.width = 0;
                at.weight = parts[i];
                at.leftMargin = at.rightMargin = 0;
                at.setMarginStart(0);
                at.setMarginEnd(0);
            }
            sum.forceLayout();
        }

        private void shift(float scale) {
            if (sum == null) return;
            int count = InkTok.id(this, "tl6");
            for (int i = 0; i < sum.getChildCount(); i++) {
                View item = sum.getChildAt(i), number = item.findViewById(count);
                if (!(item instanceof ViewGroup) || number == null) continue;
                box.set(0, 0, number.getWidth(), number.getHeight());
                ((ViewGroup) item).offsetDescendantRectToMyCoords(number, box);
                item.setTranslationX(-box.left * scale);
                View label = item.findViewById(InkTok.id(this, "tl5"));
                if (label instanceof android.widget.TextView) ((android.widget.TextView) label).setGravity(Gravity.START);
            }
        }

        private void spread(int spec) {
            int w = MeasureSpec.getSize(spec), free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            float d = InkTok.d(this);
            LayoutParams face = (LayoutParams) head.avatar.getLayoutParams(), words = (LayoutParams) head.column.getLayoutParams();
            head.avatar.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.AT_MOST), free);
            View inner = head.avatar.findViewById(InkTok.id(this, "buf"));
            if (inner == null || inner.getMeasuredHeight() == 0) inner = head.avatar;
            bulbR = Math.min(inner.getMeasuredWidth() * .5f + 1f * d, 56f * d);
            int from = face.leftMargin + head.avatar.getMeasuredWidth() + words.leftMargin;
            head.column.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w - from), MeasureSpec.EXACTLY), free);
            float centre = face.topMargin + head.avatar.getMeasuredHeight() - inner.getMeasuredHeight() * .48f;
            stats = Math.max(centre + bulbR + 25f * d, words.topMargin + head.column.getMeasuredHeight() + 24f * d);
            int tall = 0;
            if (sum != null && sum.getVisibility() != GONE) {
                share();
                sum.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w - Math.round(42f * d)), MeasureSpec.EXACTLY), free);
                tall = sum.getMeasuredHeight();
            }
            setMeasuredDimension(w, Math.round(stats) + tall);
        }

        private void put() {
            float d = InkTok.d(this);
            LayoutParams face = (LayoutParams) head.avatar.getLayoutParams(), words = (LayoutParams) head.column.getLayoutParams();
            int x = face.leftMargin, y = face.topMargin;
            head.avatar.layout(x, y, x + head.avatar.getMeasuredWidth(), y + head.avatar.getMeasuredHeight());
            x += head.avatar.getMeasuredWidth() + words.leftMargin;
            head.column.layout(x, words.topMargin, x + head.column.getMeasuredWidth(), words.topMargin + head.column.getMeasuredHeight());
            if (sum != null && sum.getVisibility() != GONE) {
                int left = Math.round(26f * d), top = Math.round(stats);
                sum.layout(left, top, left + sum.getMeasuredWidth(), top + sum.getMeasuredHeight());
                shift(1f);
            }
            View inner = head.avatar.findViewById(InkTok.id(this, "buf"));
            if (inner == null || inner.getHeight() == 0) inner = head.avatar;
            box.set(0, 0, inner.getWidth(), inner.getHeight());
            offsetDescendantRectToMyCoords(inner, box);
            bulbX = box.exactCenterX();
            bulbY = box.top + box.height() * .52f;
        }

        private void settle() {
            spread = InkSlab.over(this) != null;
            pull(spread);
            head.names = head.column.getChildAt(0);
            head.numbers = spread ? sum != null ? sum : blank : head.column.getChildAt(head.column.getChildCount() - 1);
            boolean noted = noted(false), banner = pictured();
            if (head.note && !noted || head.banner && !banner) {
                long now = android.os.SystemClock.uptimeMillis();
                if (lost == 0L) {
                    lost = now;
                    postDelayed(again, 460L);
                }
                if (now - lost < 450L) {
                    noted |= head.note;
                    banner |= head.banner;
                } else lost = 0L;
            } else lost = 0L;
            head.note = noted;
            head.banner = banner;
            LayoutParams words = (LayoutParams) head.column.getLayoutParams();
            words.width = 0;
            words.weight = 1f;
            words.gravity = Gravity.TOP;
            words.rightMargin = 0;
            words.setMarginEnd(0);
            InkFace.margins(head);
            head.column.forceLayout();
            InkFace.numbers(head.numbers, 0, InkTok.d(this));
        }

        @Override protected void onMeasure(int width, int height) {
            if (ready()) {
                try {
                    settle();
                } catch (RuntimeException error) {
                    broken = true;
                    Diary.note("ink front settle: " + error);
                }
            }
            measured(width, height);
            try {
                if (!ready() || lost != 0L || noted(true) == head.note) return;
                head.note = !head.note;
                InkFace.margins(head);
                head.column.forceLayout();
            } catch (RuntimeException error) {
                broken = true;
                Diary.note("ink front measure: " + error);
            }
            measured(width, height);
        }

        private void measured(int width, int height) {
            if (spread && ready()) spread(width);
            else super.onMeasure(width, height);
        }

        @Override protected void onLayout(boolean changed, int a, int b, int c, int e) {
            boolean run = ready() && drawn && (shownNote != head.note || shownBanner != head.banner) && isShown() && Motion.enabled(getContext());
            int face = run ? head.avatar.getTop() : 0, words = run ? head.column.getTop() : 0, sums = run && sum != null ? sum.getTop() : 0;
            if (spread && ready()) put();
            else super.onLayout(changed, a, b, c, e);
            if (!ready()) return;
            shownNote = head.note;
            shownBanner = head.banner;
            if (run) {
                slide(head.avatar, face);
                slide(head.column, words);
                if (spread && sum != null && sums != 0) slide(sum, sums);
                pushed = true;
            }
            try {
                InkTok.open(head.avatar, 6);
                InkFace.free(head.avatar, 5);
                Frames.fence(this);
                View note = head.note ? head.avatar.findViewById(InkTok.id(this, "ujk")) : null;
                if (note != null && note.getWidth() > 0) InkFace.beside(head, note);
            } catch (RuntimeException error) {
                Diary.detail("ink front layout: " + error);
            }
        }

        private void slide(View view, int from) {
            if (from == view.getTop()) return;
            view.setTranslationY(view.getTranslationY() + from - view.getTop());
            view.animate().translationY(0f).setDuration(Thick.time(420L)).setInterpolator(new android.view.animation.PathInterpolator(.2f, .9f, .25f, 1f)).start();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Births.again(this);
        }

        void look() {
            if (!ready()) return;
            drawn = true;
            if (pictured() != head.banner && lost == 0L) requestLayout();
            View column = InkTok.parent(this);
            while (column != null && column.getId() != page) column = InkTok.parent(column);
            InkFace.named(head, column);
        }
    }
}
