package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.WeakHashMap;

final class InkSlab extends LinearLayout {

    static final int BRIEF = 0x7e0c08e7;
    private static final int TILED = 0x7e0c08e6;
    private static final int FREE = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);

    private final float d;
    private final int head;
    private final WeakHashMap<View, int[]> spots = new WeakHashMap<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Rect box = new Rect();
    private final Ink.Spring low = new Ink.Spring(0f, 190f, 21f);
    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            low.step(dt);
            invalidate();
            return isAttachedToWindow() && !low.still(.3f);
        }
    };

    private InkFront.Row row;
    private View date, track, link;
    private boolean broken, beside, set;
    private int end;

    InkSlab(Context context) {
        super(context);
        d = context.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        head = InkTok.id(this, "ti2");
    }

    static void install(View cover) {
        ViewGroup page = cover.getParent() instanceof ViewGroup ? (ViewGroup) cover.getParent() : null;
        if (page == null) return;
        int id = InkTok.id(cover, "tkf");
        View old = page.findViewById(id);
        if (old == null || old.getClass() != LinearLayout.class || ((ViewGroup) old).getChildCount() > 0 || !(old.getParent() instanceof ViewGroup)) return;
        ViewGroup holder = (ViewGroup) old.getParent();
        int at = holder.indexOfChild(old);
        ViewGroup.LayoutParams where = old.getLayoutParams();
        InkSlab made = new InkSlab(old.getContext());
        made.setId(id);
        made.setVisibility(old.getVisibility());
        holder.removeViewAt(at);
        holder.addView(made, at, where);
    }

    static InkSlab over(View view) {
        View up = InkTok.parent(view);
        for (int i = 0; i < 6 && up != null; i++) {
            if (up instanceof InkSlab) return ((InkSlab) up).broken ? null : (InkSlab) up;
            up = InkTok.parent(up);
        }
        return null;
    }

    static boolean live(View view) { return view instanceof InkSlab && ((InkSlab) view).live(); }

    boolean live() {
        if (broken || getChildCount() == 0) return false;
        if (row == null || over(row) != this) {
            View found = findViewById(head);
            row = found instanceof InkFront.Row ? (InkFront.Row) found : null;
        }
        return row != null && row.ready();
    }

    private int px(float dp) { return Math.round(dp * d); }

    private static int exact(int size) { return MeasureSpec.makeMeasureSpec(Math.max(0, size), MeasureSpec.EXACTLY); }

    private static int most(int size) { return MeasureSpec.makeMeasureSpec(Math.max(0, size), MeasureSpec.AT_MOST); }

    private void spot(View view, int x, int y) {
        int[] at = spots.get(view);
        if (at == null) spots.put(view, at = new int[2]);
        at[0] = x;
        at[1] = y;
    }

    private View top(View inner) {
        View view = inner;
        while (view != null && view.getParent() != this) view = InkTok.parent(view);
        return view;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Births.again(this);
    }

    @Override protected void onMeasure(int width, int height) {
        if (live() && MeasureSpec.getSize(width) > 0) {
            try {
                gather(MeasureSpec.getSize(width));
                return;
            } catch (RuntimeException error) {
                broken = true;
                Diary.note("ink slab: " + error);
            }
        }
        super.onMeasure(width, height);
    }

    private void gather(int w) {
        View front = top(row), bio = null, tools = null, deal = null;
        date = null;
        track = null;
        link = null;
        ArrayList<View> tiles = new ArrayList<>(), rest = new ArrayList<>();
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == front) continue;
            if (ProfileTrack.pill(child)) track = child;
            else if (ProfileJoined.mine(child)) date = child;
            else if (ProfileVerdict.plate(child)) tiles.add(child);
            else if (tools == null && ProfileParts.has(child, ProfileParts.TOOLS)) tools = child;
            else if (bio == null && ProfileParts.has(child, ProfileParts.BIO)) bio = child;
            else if (deal == null && ProfileParts.has(child, ProfileParts.DEAL)) deal = child;
            else rest.add(child);
        }
        LayoutParams first = (LayoutParams) front.getLayoutParams();
        front.measure(exact(w), FREE);
        int y = first.topMargin;
        spot(front, 0, y);
        y += front.getMeasuredHeight();
        if (bio != null) {
            if (bio instanceof ViewGroup) words((ViewGroup) bio, tools);
            bio.measure(exact(w - px(52f)), FREE);
            if (bio.getMeasuredHeight() > px(6f)) y += px(9f);
            spot(bio, px(26f), y);
            y += bio.getMeasuredHeight();
        }
        beside = false;
        if (date != null) {
            stamp((TextView) date);
            date.measure(most(w - px(52f)), FREE);
            beside = link != null && px(26f) + link.getMeasuredWidth() + px(10f) + date.getMeasuredWidth() <= w - px(22f);
            if (beside) spot(date, px(36f) + link.getMeasuredWidth(), y - px(8f) - date.getMeasuredHeight());
            else {
                y += px(9f);
                spot(date, px(26f), y);
                y += date.getMeasuredHeight();
            }
        }
        if (tools != null) {
            chips(tools, w - px(40f));
            tools.measure(exact(w - px(40f)), FREE);
            if (tools.getMeasuredHeight() > 0) y += px(10f);
            spot(tools, px(20f), y);
            y += tools.getMeasuredHeight();
        }
        y = tiles(tiles, w, y);
        if (deal != null) {
            InkFace.chips(deal, 0, Ink.hush());
            deal.measure(exact(w - px(40f)), FREE);
            if (deal.getMeasuredHeight() > 0) y += px(12f);
            spot(deal, px(20f), y);
            y += deal.getMeasuredHeight();
        }
        y += px(14f);
        end = y;
        if (track != null) {
            y += px(17f);
            track.measure(exact(w - px(28f)), exact(px(InkPlayer.TALL)));
            spot(track, px(14f), y);
            y += px(InkPlayer.TALL + 4f);
        }
        for (View other : rest) {
            LayoutParams at = (LayoutParams) other.getLayoutParams();
            other.measure(getChildMeasureSpec(exact(w), at.leftMargin + at.rightMargin, at.width), at.height > 0 ? exact(at.height) : FREE);
            int tall = other.getMeasuredHeight(), wide = other.getMeasuredWidth();
            if (tall > 0) y += Math.max(at.topMargin, px(6f));
            spot(other, at.gravity == Gravity.CENTER_HORIZONTAL ? (w - wide) / 2 : at.leftMargin, y);
            if (tall > 0) y += tall + at.bottomMargin;
        }
        setMeasuredDimension(w, y + px(2f));
    }

    private int tiles(ArrayList<View> tiles, int w, int y) {
        ArrayList<View> plates = new ArrayList<>();
        for (View one : tiles) {
            if (one instanceof ViewGroup) {
                tile((ViewGroup) one);
                plates.add(one);
                continue;
            }
            InkTok.pill(one, Ink.hush(), 16f);
            if (one instanceof TextView) ((TextView) one).setGravity(Gravity.CENTER_VERTICAL);
            one.measure(most(w - px(40f)), exact(px(33f)));
            y += px(10f);
            spot(one, px(20f), y);
            y += px(33f);
        }
        int half = (w - px(40f) - px(9f)) / 2;
        for (int i = 0; i < plates.size(); i += 2) {
            View a = plates.get(i), b = i + 1 < plates.size() ? plates.get(i + 1) : null;
            int each = b == null ? w - px(40f) : half;
            a.measure(exact(each), FREE);
            int tall = a.getMeasuredHeight();
            if (b != null) {
                b.measure(exact(each), FREE);
                tall = Math.max(tall, b.getMeasuredHeight());
                b.measure(exact(each), exact(tall));
            }
            a.measure(exact(each), exact(tall));
            y += px(i == 0 ? 10f : 9f);
            spot(a, px(20f), y);
            if (b != null) spot(b, px(20f) + half + px(9f), y);
            y += tall;
        }
        return y;
    }

    @Override protected void onLayout(boolean changed, int a, int b, int c, int e) {
        if (!live() || end == 0) {
            super.onLayout(changed, a, b, c, e);
            return;
        }
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int[] at = spots.get(child);
            if (child.getVisibility() == GONE || at == null) continue;
            child.layout(at[0], at[1], at[0] + child.getMeasuredWidth(), at[1] + child.getMeasuredHeight());
        }
        if (beside && link != null && date != null) {
            try {
                box.set(0, 0, link.getWidth(), link.getHeight());
                offsetDescendantRectToMyCoords(link, box);
                int y = box.centerY() - date.getMeasuredHeight() / 2, x = box.right + px(10f);
                date.layout(x, y, x + date.getMeasuredWidth(), y + date.getMeasuredHeight());
            } catch (IllegalArgumentException gone) {
                Diary.detail("ink slab date: " + gone);
            }
        }
        low.to = end;
        if (!set || !Motion.enabled(getContext()) || Math.abs(low.to - low.x) < 1f) {
            set = true;
            low.snap();
            invalidate();
        } else loop.wake();
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (live() && end > 0) {
            try {
                pour(canvas);
            } catch (RuntimeException error) {
                broken = true;
                Diary.note("ink slab draw: " + error);
                post(this::requestLayout);
            }
        }
        super.dispatchDraw(canvas);
    }

    private void pour(Canvas canvas) {
        float left = 0f, above = 0f;
        for (View up = row; up != null && up != this; up = InkTok.parent(up)) {
            left += up.getLeft() + up.getTranslationX();
            above += up.getTop() + up.getTranslationY();
        }
        float cx = left + row.bulbX, cy = above + row.bulbY, r = row.bulbR, top = above + row.stats - 14f * d, w = getWidth(), bottom = Math.max(low.x, top + 60f * d);
        paint.setColor(InkTok.surface());
        canvas.drawRoundRect(10f * d, top, w - 10f * d, bottom, 34f * d, 34f * d, paint);
        canvas.drawCircle(cx, cy, r, paint);
        float hip = r * .42f, from = cy + r * .784f, waist = cy + r + Math.max(3f * d, (top - cy - r) * .42f);
        path.reset();
        path.moveTo(cx - r * .62f, from);
        path.cubicTo(cx - r * .5f, cy + r * .93f, cx - hip, cy + r - 1f * d, cx - hip, waist);
        path.cubicTo(cx - hip, top - 1f * d, cx - hip - 4f * d, top + .5f * d, cx - hip - 12f * d, top + 1.5f * d);
        path.lineTo(cx - hip - 12f * d, top + 20f * d);
        path.lineTo(cx + hip + 20f * d, top + 20f * d);
        path.lineTo(cx + hip + 20f * d, top + .5f * d);
        path.cubicTo(cx + hip + 6f * d, top + .5f * d, cx + hip, top - 1f * d, cx + hip, waist);
        path.cubicTo(cx + hip, cy + r - 1f * d, cx + r * .5f, cy + r * .93f, cx + r * .62f, from);
        path.close();
        canvas.drawPath(path, paint);
        if (track == null || track.getVisibility() != VISIBLE || track.getWidth() == 0) return;
        float lid = track.getTop() + track.getTranslationY(), side = 10f * d, neck = 27f * d, far = 71f * d, mid = (bottom + lid) / 2f;
        path.reset();
        path.moveTo(side, bottom - 33f * d);
        path.cubicTo(side, bottom - 12f * d, neck, bottom - 6f * d, neck, mid);
        path.cubicTo(neck, lid + 2f * d, 14.5f * d, lid + 5f * d, 14f * d, lid + 27f * d);
        path.lineTo(far + 14f * d, lid + 27f * d);
        path.lineTo(far + 14f * d, lid + .5f * d);
        path.cubicTo(far + 5f * d, lid + .5f * d, far, lid - 2f * d, far, mid);
        path.cubicTo(far, bottom + 2f * d, far + 5f * d, bottom - .5f * d, far + 14f * d, bottom - .5f * d);
        path.lineTo(far + 14f * d, bottom - 33f * d);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void words(ViewGroup bio, View tools) {
        View school = bio.findViewById(InkTok.id(this, "tga"));
        if (school != null) {
            View piece = school;
            while (piece.getParent() != bio && piece.getParent() instanceof ViewGroup) piece = (View) piece.getParent();
            ViewGroup shelf = shelf(tools);
            if (shelf != null && piece.getParent() == bio) {
                for (View up = school; up != null && up != bio; up = InkTok.parent(up)) {
                    if (up != school) up.setPadding(0, 0, 0, 0);
                    if (up != piece && up.getLayoutParams() instanceof MarginLayoutParams) ((MarginLayoutParams) up.getLayoutParams()).setMargins(0, 0, 0, 0);
                }
                bio.removeView(piece);
                ProfileParts.forget(piece, ProfileParts.BIO);
                LayoutParams at = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                at.gravity = Gravity.CENTER_VERTICAL;
                shelf.addView(piece, Math.min(2, shelf.getChildCount()), at);
            } else InkTok.pill(school, Ink.hush(), 26f);
        }
        links(bio, 0);
    }

    private static boolean address(CharSequence text) {
        if (text == null || text.length() < 4) return false;
        String said = text.toString().trim();
        for (int i = 0; i < said.length(); i++) if (Character.isWhitespace(said.charAt(i))) return false;
        int dot = said.lastIndexOf('.');
        return said.startsWith("http") || dot > 0 && dot < said.length() - 1;
    }

    private void links(ViewGroup group, int depth) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != VISIBLE) continue;
            if (child instanceof TextView && address(((TextView) child).getText())) {
                TextView text = (TextView) child;
                String said = text.getText().toString(), bare = said.startsWith("https://") ? said.substring(8) : said.startsWith("http://") ? said.substring(7) : said;
                if (bare.endsWith("/")) bare = bare.substring(0, bare.length() - 1);
                if (!bare.equals(said)) text.setText(bare);
                if (text.getCurrentTextColor() != Ink.rim()) text.setTextColor(Ink.rim());
                InkTok.pill(text, Ink.hush(), 26f);
                loosen(text);
                if (text.getTag(TILED) == null) {
                    text.setTag(TILED, Boolean.TRUE);
                    mark(text, "link", 17f, 6f, Ink.rim());
                    text.setPadding(px(10f), px(5f), px(13f), px(5f));
                    text.setSingleLine(true);
                    text.setEllipsize(TextUtils.TruncateAt.END);
                }
                if (link == null) link = text;
            } else if (child instanceof ViewGroup && depth < 6 && child.findViewById(InkTok.id(this, "th5")) == null) links((ViewGroup) child, depth + 1);
        }
    }

    private void loosen(View inner) {
        for (View up = inner; up != null && up.getParent() != this; up = InkTok.parent(up)) {
            ViewGroup.LayoutParams at = up.getLayoutParams();
            if (at == null || at.height <= 0) continue;
            at.height = LayoutParams.WRAP_CONTENT;
            up.setLayoutParams(at);
        }
    }

    private void mark(TextView text, String name, float size, float gap, int colour) {
        Drawable mark = Ink.glyph(getContext(), name, colour);
        mark.setBounds(0, 0, px(size), px(size));
        text.setCompoundDrawablesRelative(mark, null, null, null);
        text.setCompoundDrawablePadding(px(gap));
        text.setGravity(Gravity.CENTER_VERTICAL);
    }

    private void stamp(TextView text) {
        if (text.getTag(TILED) != null) return;
        text.setTag(TILED, Boolean.TRUE);
        mark(text, "schedule", 16f, 5f, Ink.dim());
    }

    private ViewGroup shelf(View tools) {
        if (tools == null) return null;
        android.widget.HorizontalScrollView scroll = ProfileParts.scroll(tools);
        View inside = scroll == null || scroll.getChildCount() == 0 ? null : scroll.getChildAt(0);
        return inside instanceof LinearLayout ? (ViewGroup) inside : null;
    }

    private static void flat(View tools, View shelf) {
        for (View up = shelf; up != null; up = InkTok.parent(up)) {
            if (up != shelf && (up.getPaddingLeft() != 0 || up.getPaddingRight() != 0)) up.setPadding(0, up.getPaddingTop(), 0, up.getPaddingBottom());
            if (up.getScrollX() != 0) up.scrollTo(0, up.getScrollY());
            if (up instanceof ViewGroup) ((ViewGroup) up).setClipToPadding(false);
            up.setHorizontalFadingEdgeEnabled(false);
            up.setOverScrollMode(OVER_SCROLL_NEVER);
            if (up == tools) return;
            if (!(up.getLayoutParams() instanceof MarginLayoutParams)) continue;
            MarginLayoutParams at = (MarginLayoutParams) up.getLayoutParams();
            if (at.leftMargin == 0 && at.rightMargin == 0) continue;
            at.leftMargin = at.rightMargin = 0;
            at.setMarginStart(0);
            at.setMarginEnd(0);
            up.setLayoutParams(at);
        }
    }

    private void chips(View tools, int room) {
        ViewGroup shelf = shelf(tools);
        if (shelf instanceof InkFlow) {
            flat(tools, shelf);
            ((InkFlow) shelf).room(room);
            for (int i = 0; i < shelf.getChildCount(); i++) {
                View child = shelf.getChildAt(i), school = child.findViewById(InkTok.id(this, "tga"));
                shorten(school);
                InkTok.pill(school != null ? school : child, Ink.hush(), 26f);
            }
            return;
        }
        if (shelf == null) {
            InkFace.chips(tools, 0, Ink.hush());
            return;
        }
        if (shelf.getPaddingLeft() != px(10f)) shelf.setPadding(px(10f), shelf.getPaddingTop(), px(10f), shelf.getPaddingBottom());
        boolean led = false;
        for (int i = 0; i < shelf.getChildCount(); i++) {
            View child = shelf.getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            if (child.getLayoutParams() instanceof MarginLayoutParams) {
                MarginLayoutParams at = (MarginLayoutParams) child.getLayoutParams();
                int want = led ? px(6f) : 0;
                if (at.leftMargin != want || at.rightMargin != 0) {
                    at.leftMargin = want;
                    at.rightMargin = 0;
                    at.setMarginStart(want);
                    at.setMarginEnd(0);
                    child.setLayoutParams(at);
                }
            }
            led = true;
            View school = child.findViewById(InkTok.id(this, "tga"));
            shorten(school);
            InkTok.pill(school != null ? school : child, Ink.hush(), 26f);
        }
    }

    private static void shorten(View school) {
        if (school instanceof TextView && ((TextView) school).getText().toString().endsWith(" колледж")) ((TextView) school).setText("Колледж");
    }

    private void tile(ViewGroup plate) {
        if (plate.getTag(TILED) != null) return;
        plate.setTag(TILED, Boolean.TRUE);
        View picture = plate.getChildCount() > 1 ? plate.getChildAt(0) : null, inside = plate.getChildCount() > 1 ? plate.getChildAt(1) : null;
        plate.setBackground(new Tile(plate));
        if (!(plate instanceof LinearLayout) || !(picture instanceof ImageView) || !(inside instanceof ViewGroup) || ((ViewGroup) inside).getChildCount() < 2
                || !(((ViewGroup) inside).getChildAt(0) instanceof TextView) || !(((ViewGroup) inside).getChildAt(1) instanceof TextView)) return;
        final TextView title = (TextView) ((ViewGroup) inside).getChildAt(0), body = (TextView) ((ViewGroup) inside).getChildAt(1);
        ((ViewGroup) inside).removeAllViews();
        plate.removeAllViews();
        LinearLayout line = new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        picture.setPadding(0, 0, 0, 0);
        line.addView(picture, new LayoutParams(px(22f), px(22f)));
        LayoutParams next = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        next.leftMargin = px(7f);
        Ink.head(title, 16.5f);
        title.setTextColor(Ink.milk());
        title.setAlpha(1f);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        line.addView(title, next);
        FrameLayout under = new FrameLayout(getContext());
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.3f);
        body.setTextColor(Ink.dim());
        body.setAlpha(1f);
        body.setLineSpacing(0f, 1.06f);
        body.setMaxLines(2);
        body.setEllipsize(TextUtils.TruncateAt.END);
        final String whole = body.getText().toString();
        if (body.getTag(BRIEF) instanceof String) body.setText((String) body.getTag(BRIEF));
        under.addView(body, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        ((LinearLayout) plate).setOrientation(VERTICAL);
        ((LinearLayout) plate).setGravity(Gravity.TOP | Gravity.START);
        plate.setPadding(px(13f), px(11f), px(12f), px(12f));
        plate.addView(line, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.topMargin = px(4f);
        plate.addView(under, below);
        if (!plate.hasOnClickListeners()) plate.setOnClickListener(view -> Popup.show(view.getContext(), title.getText().toString(), whole));
    }

    static final class Tile extends InkTok.Shape {
        private final float[] radii = new float[8];

        Tile(View host) { super(host, Ink.hush()); }

        @Override float ledge() { return 0f; }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float small = Math.min(18f * d, b.height() / 2f), big = Math.min(28f * d, b.height() / 2f);
            radii[0] = radii[1] = radii[2] = radii[3] = small;
            radii[4] = radii[5] = radii[6] = radii[7] = big;
            path.reset();
            path.addRoundRect(b.left, b.top, b.right, b.bottom, radii, Path.Direction.CW);
            paint.setColor(Ink.hush());
            canvas.drawPath(path, paint);
        }
    }
}
