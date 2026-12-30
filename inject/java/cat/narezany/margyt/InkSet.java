package cat.narezany.margyt;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Parcel;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;

final class InkSet extends Drawable {

    private static final int MOST = 260;
    private static WeakReference<InkSet> shown = new WeakReference<>(null);

    private static final class Piece {
        String words;
        final Rect at = new Rect();
        int id;
    }

    private final WeakReference<View> compose;
    private final float d, sp;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path path = new Path(), inner = new Path();
    private final ArrayList<Piece> heads = new ArrayList<>();
    private final ArrayList<Rect> cards = new ArrayList<>();
    private final InkTide tide;
    private final Drawable arrow;
    private final int[] spot = new int[2];
    private Piece title, anchor;
    private int viewId, offset, bar;
    private long scanned;
    private boolean dirty = true, failed;
    private int misses;
    private final long born = SystemClock.uptimeMillis();

    static boolean wants(Activity activity) {
        return activity != null && activity.getClass().getName().endsWith(".SettingContainerActivity");
    }

    static void look(View root) {
        View found = find(root, 0);
        if (found == null || !(found.getParent() instanceof View) || found.getWidth() == 0) return;
        View holder = (View) found.getParent();
        if (holder.getForeground() instanceof InkSet) {
            InkSet had = (InkSet) holder.getForeground();
            had.dirty = true;
            shown = new WeakReference<>(had);
            return;
        }
        InkSet made = new InkSet(found, holder);
        InkTok.open(holder, 3);
        InkTok.above(holder);
        holder.setForeground(made);
        shown = new WeakReference<>(made);
    }

    static boolean on(View root) {
        InkSet one = shown.get();
        View view = one == null ? null : one.compose.get();
        return view != null && view.isAttachedToWindow() && view.getRootView() == root;
    }

    static void frame() {
        InkSet one = shown.get();
        if (one != null) one.check();
    }

    private static View find(View view, int depth) {
        if (view.getClass().getName().endsWith("AndroidComposeView")) return view;
        if (!(view instanceof ViewGroup) || depth > 16 || view.getVisibility() != View.VISIBLE) return null;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = find(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private InkSet(View view, View holder) {
        compose = new WeakReference<>(view);
        d = view.getResources().getDisplayMetrics().density;
        sp = view.getResources().getDisplayMetrics().scaledDensity;
        words.setTypeface(Ink.head(view.getContext()));
        arrow = Ink.glyph(view.getContext(), "arrow_back", Ink.milk());
        tide = new InkTide(holder, .5f, true, this);
        tide.arrive();
    }

    private void check() {
        View view = compose.get();
        if (view == null || failed || !view.isAttachedToWindow() || !view.isShown()) return;
        long now = SystemClock.uptimeMillis();
        if (dirty && now - scanned > (heads.isEmpty() && now - born < 1500L ? 15L : 260L) || now - scanned > 2600L && misses < 4) {
            scanned = now;
            dirty = false;
            try {
                scan(view);
                if (heads.isEmpty() && now - born < 1500L) dirty = true;
            } catch (Throwable error) {
                failed = true;
                Diary.note("ink settings: " + error);
            }
            invalidateSelf();
            return;
        }
        if (anchor == null) return;
        AccessibilityNodeProvider provider = view.getAccessibilityNodeProvider();
        AccessibilityNodeInfo info = provider == null ? null : provider.createAccessibilityNodeInfo(anchor.id);
        if (info == null) { dirty = true; return; }
        Rect at = new Rect();
        info.getBoundsInScreen(at);
        int moved = at.top - anchor.at.top;
        if (moved != offset) {
            offset = moved;
            invalidateSelf();
        }
    }

    private int[] children(AccessibilityNodeInfo info) {
        int many = info.getChildCount();
        if (many <= 0) return new int[0];
        int[] out = new int[many];
        try {
            java.lang.reflect.Method ask = AccessibilityNodeInfo.class.getDeclaredMethod("getChildId", int.class);
            ask.setAccessible(true);
            for (int i = 0; i < many; i++) out[i] = (int) ((Long) ask.invoke(info, i) >> 32);
            return out;
        } catch (Throwable hidden) { }
        Parcel parcel = Parcel.obtain();
        try {
            info.writeToParcel(parcel, 0);
            ByteBuffer raw = ByteBuffer.wrap(parcel.marshall()).order(ByteOrder.LITTLE_ENDIAN);
            for (int p = 0; p + 4 + many * 8 <= raw.limit(); p += 4) {
                if (raw.getInt(p) != many) continue;
                int low = raw.getInt(p + 4);
                if (low <= 0 || viewId != 0 && low != viewId) continue;
                boolean same = true;
                for (int i = 0; i < many && same; i++) {
                    same = raw.getInt(p + 4 + i * 8) == low;
                    out[i] = raw.getInt(p + 8 + i * 8);
                    same &= out[i] >= 0;
                }
                if (!same) continue;
                if (many > 1) viewId = low;
                return out;
            }
        } finally {
            parcel.recycle();
        }
        return new int[0];
    }

    private void scan(View view) {
        AccessibilityNodeProvider provider = view.getAccessibilityNodeProvider();
        if (provider == null) { failed = true; return; }
        heads.clear();
        cards.clear();
        title = anchor = null;
        offset = 0;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        HashSet<Integer> seen = new HashSet<>();
        ArrayList<Piece> texts = new ArrayList<>(), rows = new ArrayList<>();
        queue.add(-1);
        int wide = view.getWidth(), done = 0;
        while (!queue.isEmpty() && done++ < MOST) {
            int id = queue.poll();
            if (!seen.add(id)) continue;
            AccessibilityNodeInfo info = provider.createAccessibilityNodeInfo(id);
            if (info == null) continue;
            Piece one = new Piece();
            one.id = id;
            info.getBoundsInScreen(one.at);
            CharSequence said = info.getText();
            one.words = said == null ? null : said.toString();
            boolean tap = info.isClickable();
            for (int child : children(info)) queue.add(child);
            if (id == -1 || one.at.isEmpty()) continue;
            if (tap && one.at.width() > wide * .7f) rows.add(one);
            else if (!tap && one.words != null && one.words.length() > 1) texts.add(one);
        }
        if (rows.size() < 3) { if (SystemClock.uptimeMillis() - born > 1500L) misses++; dirty = misses < 4; return; }
        misses = 0;
        rows.sort((a, b) -> a.at.top - b.at.top);
        texts.sort((a, b) -> a.at.top - b.at.top);
        for (Piece one : texts) {
            boolean inside = false;
            for (Piece row : rows) if (one.at.centerY() > row.at.top && one.at.centerY() < row.at.bottom) inside = true;
            if (inside) continue;
            if (title == null && one.at.bottom <= rows.get(0).at.top && one.at.height() > 26f * d) title = one;
            else if (one.at.height() < 30f * d && one.words.length() < 48 && one.at.left < wide * .3f) heads.add(one);
        }
        Rect card = null;
        for (Piece row : rows) {
            boolean cut = card == null || row.at.top - card.bottom > 9f * d;
            if (cut) cards.add(card = new Rect(row.at));
            else card.union(row.at);
        }
        for (Rect one : cards) {
            one.left = Math.round(8f * d);
            one.right = wide - Math.round(8f * d);
            one.top -= Math.round(1f * d);
            one.bottom += Math.round(1f * d);
        }
        anchor = title != null ? title : rows.get(0);
        view.getLocationOnScreen(spot);
        bar = spot[1];
    }

    private static String brief(String said) {
        String low = said.toLowerCase(java.util.Locale.ROOT);
        if (low.startsWith("настройки и")) return "Настройки";
        if (low.startsWith("налаштування")) return "Налаштування";
        if (low.startsWith("settings and")) return "Settings";
        return said;
    }

    @Override public void draw(Canvas canvas) {
        View view = compose.get();
        if (view == null || failed || anchor == null) return;
        view.getLocationOnScreen(spot);
        float ox = -spot[0], oy = -spot[1] + offset, w = view.getWidth();
        int page = InkTok.page(), ink = Ink.onPage();
        paint.setColor(page);
        for (Rect one : cards) {
            float l = one.left, t = one.top + oy, r = one.right, b = one.bottom + oy;
            if (b < 0f || t > view.getHeight()) continue;
            path.reset();
            path.addRect(0f, t - 2f * d, w, b + 2f * d, Path.Direction.CW);
            inner.reset();
            inner.addRoundRect(l, t, r, b, new float[]{20f * d, 20f * d, 20f * d, 20f * d, 34f * d, 34f * d, 34f * d, 34f * d}, Path.Direction.CW);
            path.op(inner, Path.Op.DIFFERENCE);
            canvas.drawPath(path, paint);
        }
        for (Piece one : heads) {
            float t = one.at.top + oy, b = one.at.bottom + oy;
            if (b < 0f || t > view.getHeight()) continue;
            paint.setColor(page);
            canvas.drawRect(one.at.left + ox - 4f * d, t - 3f * d, w - 6f * d, b + 2f * d, paint);
            words.setColor(ink);
            words.setTextSize(23.5f * sp);
            canvas.drawText(one.words, 18f * d, b - 1f * d, words);
        }
        float low = 50f * d, side = low;
        if (title != null) {
            paint.setColor(page);
            canvas.drawRect(0f, Math.max(0f, title.at.top + oy - 8f * d), w, title.at.bottom + oy + 4f * d, paint);
            side = Math.max(low, title.at.bottom + oy - 26f * d);
        }
        float more = Ink.clamp((side - low) / (60f * d), 0f, 1f), depth = 21f * d + tide.out();
        tide.edge = side;
        canvas.save();
        canvas.translate(0f, -bar);
        Ink.belly(path, w, bar + side + depth, depth, tide.at() * w);
        paint.setColor(InkTok.surface());
        canvas.drawPath(path, paint);
        tide.rain(canvas, paint, tide.at() * w, bar + side + depth, InkTok.surface(), bar);
        canvas.restore();
        int half = Math.round(12.5f * d), ax = Math.round(28f * d), ay = Math.round(26f * d);
        arrow.setBounds(ax - half, ay - half, ax + half, ay + half);
        arrow.draw(canvas);
        if (title == null) return;
        words.setColor(Ink.milk());
        words.setTextSize(Ink.mix(27f, 38f, more) * sp);
        canvas.drawText(brief(title.words), Ink.mix(60f, 20f, more) * d, Ink.mix(35f * d, side - 6f * d, more), words);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
