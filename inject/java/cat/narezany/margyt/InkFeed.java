package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

final class InkFeed {

    private static final int WIRE = 0x7e0c0811, NAMED = 0x7e0c0812, RING = 0x7e0c0813;
    private static final Map<String, Integer> IDS = new HashMap<>();
    private static WeakReference<ViewGroup> strip = new WeakReference<>(null);
    private static boolean crowd;

    private InkFeed() {}

    private static int id(Context context, String name) {
        Integer known = IDS.get(name);
        if (known != null) return known;
        int found = context.getResources().getIdentifier(name, "id", context.getPackageName());
        IDS.put(name, found);
        return found;
    }

    static void slot(View slot, int which) {
        if (which != 0) return;
        View page = slot;
        int face = id(slot.getContext(), "user_avatar"), words = id(slot.getContext(), "bwy"), title = id(slot.getContext(), "title");
        for (int i = 0; i < 9 && page.getParent() instanceof View; i++) {
            page = (View) page.getParent();
            if (face != 0) {
                View avatar = page.findViewById(face);
                if (avatar != null) { ring(avatar); face = 0; }
            }
            View caption = words == 0 ? null : page.findViewById(words);
            if (caption == null) continue;
            raise(page);
            View name = title == 0 ? null : caption.findViewById(title);
            if (name instanceof TextView) head((TextView) name, 21f);
            return;
        }
    }

    private static void raise(View page) {
        int whole = id(page.getContext(), "top_widget_container"), row = id(page.getContext(), "lpp");
        View all = page;
        for (int i = 0; i < 10 && all.getId() != whole; i++) {
            if (!(all.getParent() instanceof View)) return;
            all = (View) all.getParent();
        }
        if (whole == 0 || all.getId() != whole || !(all.getParent() instanceof View)) return;
        View strip = row == 0 ? null : ((View) all.getParent()).findViewById(row);
        float d = page.getResources().getDisplayMetrics().density;
        boolean stands = strip != null && strip.getVisibility() == View.VISIBLE && strip.getHeight() > 20f * d;
        int below = id(page.getContext(), "oxr");
        View bar = below == 0 ? null : page.getRootView().findViewById(below);
        float want = stands || bar == null || !NavBar.wears(bar) ? 0f : -15f * d;
        if (Math.abs(all.getTranslationY() - want) > .5f) {
            all.setTranslationY(want);
            RAISED.put(all, Boolean.TRUE);
        }
    }

    private static final java.util.Map<View, Boolean> RAISED = new ViewMap<>();
    private static final java.util.Map<TextView, Object[]> WAS = new ViewMap<>();
    private static final java.util.Map<View, Drawable> RINGED = new ViewMap<>();

    static void leave() {
        ViewGroup row = strip.get();
        if (row != null) release(row);
        for (View one : new java.util.ArrayList<>(RAISED.keySet())) if (one != null) one.setTranslationY(0f);
        RAISED.clear();
        for (java.util.Map.Entry<TextView, Object[]> one : new java.util.ArrayList<>(WAS.entrySet())) {
            TextView view = one.getKey();
            if (view == null) continue;
            view.setTag(NAMED, null);
            view.setTypeface((Typeface) one.getValue()[0]);
            view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, (Float) one.getValue()[1]);
        }
        WAS.clear();
        for (java.util.Map.Entry<View, Drawable> one : new java.util.ArrayList<>(RINGED.entrySet())) {
            View box = one.getKey();
            if (box == null || !(box.getForeground() instanceof Ring)) continue;
            box.setForeground(one.getValue() instanceof Ring ? null : one.getValue());
            box.setTag(RING, null);
        }
        RINGED.clear();
    }

    private static void head(TextView view, float size) {
        Typeface face = Ink.head(view.getContext());
        if (view.getTypeface() == face && Boolean.TRUE.equals(view.getTag(NAMED))) return;
        view.setTag(NAMED, Boolean.TRUE);
        if (!WAS.containsKey(view)) WAS.put(view, new Object[]{view.getTypeface(), view.getTextSize()});
        boolean padding = view.getIncludeFontPadding();
        Ink.head(view, size);
        view.setIncludeFontPadding(padding);
    }

    static void ring(View avatar) {
        if (!(avatar.getParent() instanceof View)) return;
        View box = (View) avatar.getParent();
        Object known = box.getTag(RING);
        if (known instanceof Ring && box.getForeground() == known && ((Ring) known).around.get() == avatar) return;
        Ring ring = new Ring(avatar);
        RINGED.put(box, box.getForeground());
        box.setTag(RING, ring);
        box.setForeground(ring);
    }

    static boolean crowded(View bar, boolean read) {
        if (!read) return crowd;
        View page = FeedRail.likeOnScreen();
        int row = id(bar.getContext(), "lpp");
        crowd = false;
        if (page == null || row == 0) return false;
        for (int i = 0; i < 10 && page.getParent() instanceof View; i++) {
            page = (View) page.getParent();
            View found = page.findViewById(row);
            if (found == null) continue;
            crowd = found.getVisibility() == View.VISIBLE && found.getHeight() > 20f * found.getResources().getDisplayMetrics().density;
            View like = FeedRail.likeOnScreen();
            if (like != null) raise(like);
            return crowd;
        }
        return false;
    }

    static void tabs(ViewGroup row) {
        strip = new WeakReference<>(row);
        words(row);
        if (row.getTag(WIRE) instanceof Wire) return;
        Wire wire = new Wire(row);
        row.setTag(WIRE, wire);
        row.getOverlay().add(wire);
    }

    static void wire(ViewGroup row, boolean whole, boolean icons) {
        Md3.hideLine(row);
        if (row.getTag(WIRE) instanceof Wire) return;
        Wire wire = new Wire(row);
        wire.whole = whole;
        wire.icons = icons;
        row.setTag(WIRE, wire);
        row.getOverlay().add(wire);
        STRIPS.add(row, row);
    }

    private static final Herd<ViewGroup> STRIPS = new Herd<>();

    static void release(ViewGroup row) {
        Object wire = row.getTag(WIRE);
        if (!(wire instanceof Wire)) return;
        row.getOverlay().remove((Wire) wire);
        row.setTag(WIRE, null);
        strip = new WeakReference<>(null);
    }

    private static void words(ViewGroup row) {
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView word = word(row.getChildAt(i), 0);
            if (word != null) head(word, 19.5f);
        }
    }

    static TextView word(View view, int depth) {
        if (view instanceof TextView) return (TextView) view;
        if (!(view instanceof ViewGroup) || depth > 5) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            TextView found = word(group.getChildAt(i), depth + 1);
            if (found != null && found.length() > 0) return found;
        }
        return null;
    }

    static void strips() {
        java.util.ArrayList<ViewGroup> here = STRIPS.now();
        for (int i = here.size() - 1; i >= 0; i--) {
            ViewGroup one = here.get(i);
            if (one == null || !one.isAttachedToWindow()) continue;
            if (one.isShown() && one.getTag(WIRE) instanceof Wire) ((Wire) one.getTag(WIRE)).look();
        }
    }

    static void frame() {
        ViewGroup row = strip.get();
        if (row == null || !row.isAttachedToWindow() || !row.isShown() || !Design.margy()) return;
        Object wire = row.getTag(WIRE);
        if (wire instanceof Wire) ((Wire) wire).look();
    }

    private static final class Wire extends Drawable {
        private final WeakReference<ViewGroup> owner;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Ink.Spring left = new Ink.Spring(0f, 210f, 22f), right = new Ink.Spring(0f, 210f, 22f);
        private final float d;
        private final Rect spot = new Rect();
        private int chosen = -1;
        private float middle;
        boolean whole, icons;

        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                left.step(dt);
                right.step(dt);
                boolean busy = !left.still(.4f) || !right.still(.4f);
                if (!busy) { left.snap(); right.snap(); }
                fresh();
                ViewGroup row = owner.get();
                return busy && row != null && row.isAttachedToWindow();
            }
        };

        Wire(ViewGroup row) {
            owner = new WeakReference<>(row);
            d = row.getResources().getDisplayMetrics().density;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(4f * d);
        }

        private void fresh() {
            ViewGroup row = owner.get();
            if (row != null) row.invalidate();
        }

        private CharSequence said;
        private float saidWide, saidSize;
        private int saidLong;

        private float wide(TextView name) {
            CharSequence text = name.getText();
            if (text != said || text.length() != saidLong || name.getTextSize() != saidSize) {
                said = text;
                saidLong = text.length();
                saidSize = name.getTextSize();
                saidWide = name.getLayout().getLineWidth(0);
            }
            return saidWide;
        }

        void look() {
            ViewGroup row = owner.get();
            if (row == null) return;
            int now = -1;
            for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i).isSelected()) { now = i; break; }
            if (now >= 0 && (icons || whole)) {
                View tab = row.getChildAt(now);
                TextView name = icons ? null : word(tab, 0);
                float half = name != null && name.getLayout() != null ? wide(name) / 2f : 17f * d, at = tab.getLeft() + tab.getWidth() / 2f;
                chosen(row, now, at - half, at + half, row.getHeight() - 5f * d);
                return;
            }
            TextView word = now < 0 ? null : said(row.getChildAt(now));
            if (word == null || word.getLayout() == null || word.getWidth() == 0) return;
            float wide = Math.min(wide(word), word.getWidth());
            spot.set(0, 0, word.getWidth(), word.getHeight());
            row.offsetDescendantRectToMyCoords(word, spot);
            float centre = spot.left + word.getCompoundPaddingLeft() + (word.getWidth() - word.getCompoundPaddingLeft() - word.getCompoundPaddingRight()) / 2f;
            float l = centre - wide / 2f, r = centre + wide / 2f, y = spot.exactCenterY() + 17f * d;
            if (now != chosen) words(row);
            chosen(row, now, l, r, y);
        }

        private WeakReference<View> saidIn = new WeakReference<>(null);
        private WeakReference<TextView> saidBy = new WeakReference<>(null);

        private TextView said(View tab) {
            TextView had = saidIn.get() == tab ? saidBy.get() : null;
            if (had != null && had.length() > 0 && had.isAttachedToWindow() && had.getVisibility() == View.VISIBLE) return had;
            had = word(tab, 0);
            saidIn = new WeakReference<>(tab);
            saidBy = new WeakReference<>(had);
            return had;
        }

        private void chosen(ViewGroup row, int now, float l, float r, float y) {
            boolean first = chosen < 0;
            chosen = now;
            if (Math.abs(l - left.to) < .5f && Math.abs(r - right.to) < .5f && Math.abs(y - middle) < .5f) return;
            middle = y;
            boolean forward = r > right.to;
            left.to = l;
            right.to = r;
            if (first || !Motion.enabled(row.getContext())) {
                left.snap();
                right.snap();
                fresh();
                return;
            }
            right.k = forward ? 330f : 170f;
            left.k = forward ? 170f : 330f;
            loop.wake();
        }

        @Override public void draw(Canvas canvas) {
            if (right.x - left.x < 4f * d) return;
            ViewGroup row = owner.get();
            if (whole && row != null) {
                paint.setColor(Ink.dark() ? Ink.tint(.40f, .17f) : Ink.tint(.12f, .74f));
                canvas.drawLine(6f * d, middle, row.getWidth() - 6f * d, middle, paint);
            }
            paint.setColor(Ink.rim());
            canvas.drawLine(left.x + 2f * d, middle, right.x - 2f * d, middle, paint);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static final class Ring extends Drawable {
        final WeakReference<View> around;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final Paint filled = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Matrix fit = new android.graphics.Matrix();
        private final float d;

        Ring(View avatar) {
            around = new WeakReference<>(avatar);
            d = avatar.getResources().getDisplayMetrics().density;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f * d);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override public void draw(Canvas canvas) {
            View avatar = around.get();
            if (!Design.margy() || avatar == null || !avatar.isShown() || avatar.getWidth() == 0) return;
            float half = Math.min(avatar.getWidth(), avatar.getHeight()) / 2f + 1f * d;
            fit.setScale(half, half);
            fit.postTranslate(avatar.getLeft() + avatar.getWidth() / 2f, avatar.getTop() + avatar.getHeight() / 2f);
            if (AvatarShape.turning()) {
                fit.preRotate(AvatarShape.angle());
                AvatarShape.again(this);
            }
            paint.setColor(Ink.rim());
            Path around = MaterialSlop.on() ? null : AvatarShape.outline(AvatarShape.index(), half, half, paint);
            if (around == null) {
                (MaterialSlop.on() ? MaterialSlop.avatar() : AvatarShape.chosenUnit()).transform(fit, path);
                canvas.drawPath(path, paint);
                return;
            }
            fit.preScale(1f / half, 1f / half);
            around.transform(fit, path);
            filled.setColor(paint.getColor());
            canvas.drawPath(path, filled);
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
