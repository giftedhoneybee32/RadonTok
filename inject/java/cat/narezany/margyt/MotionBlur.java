package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.WeakHashMap;

/**
 * Motion blur: whatever scrolls is blurred along the way it moves, as much as it moves.
 * The feed going to the next video is smeared up and down, a row of chats sideways.
 *
 * Every list, pager and scroll view of a screen is found when the screen is laid out
 * (not on every frame), and before each frame each says how far it has scrolled since
 * the last one. That distance is the blur, in its own direction, and it fades out as the
 * scrolling stops. Android 12 and later (RenderEffect).
 *
 * A video drawn in a SurfaceView is a layer of its own that no effect reaches, so with
 * the blur on, TikTok's player is asked for a TextureView instead ({@link #textureVideo}).
 */
public final class MotionBlur {

    private MotionBlur() {}

    static final String KEY = "motion_blur", STRENGTH = "motion_blur_strength";
    private static final int TAG = 0x7e0d0442;

    private static final float CROSS = .28f;

    private static Boolean on;
    private static int strength = -1;

    static boolean on() {
        if (on == null) {
            Context c = Margy.context();
            if (c == null) return false;
            on = !DevicePerformance.light() && c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false);
        }
        return on && android.os.Build.VERSION.SDK_INT >= 31;
    }

    static void set(boolean value) {
        on = value;
        Context c = Margy.context();
        if (c != null) c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply();
    }

    /** 0 to 100: how much blur a given speed makes. */
    static int strength() {
        if (strength < 0) {
            Context c = Margy.context();
            strength = c == null ? 50 : c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getInt(STRENGTH, 50);
        }
        return strength;
    }

    static void setStrength(int value) {
        strength = Math.max(0, Math.min(100, value));
        Context c = Margy.context();
        if (c != null) c.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putInt(STRENGTH, strength).apply();
    }

    /**
     * Asked by TikTok's player settings (PlayerSettingService.isUseSurfaceView) when a player
     * is made: with the blur on, the answer is no, and the video comes in a TextureView.
     */
    public static boolean textureVideo() {
        try {
            return on() || Ambient.on();
        } catch (Throwable ignored) {
            return false;
        }
    }

    // --------------------------------------------------------------- the screens

    static void attach(Activity activity) {
        if (!on()) return;
        try {
            View decor = activity.getWindow().getDecorView();
            if (decor.getTag(TAG) instanceof Watcher) return;
            Watcher watcher = new Watcher(decor);
            decor.setTag(TAG, watcher);
            ViewTreeObserver tree = decor.getViewTreeObserver();
            tree.addOnGlobalLayoutListener(watcher);
            tree.addOnPreDrawListener(watcher);
        } catch (Throwable error) {
            Diary.note("motion blur: " + error);
        }
    }

    private static Method vertical, horizontal;

    private static int offset(View view, boolean down) {
        try {
            if (vertical == null) {
                vertical = View.class.getDeclaredMethod("computeVerticalScrollOffset");
                vertical.setAccessible(true);
                horizontal = View.class.getDeclaredMethod("computeHorizontalScrollOffset");
                horizontal.setAccessible(true);
            }
            return (Integer) (down ? vertical : horizontal).invoke(view);
        } catch (Throwable error) {
            return down ? view.getScrollY() : view.getScrollX();
        }
    }

    /** One thing that scrolls, and where it was on the last frame. */
    private static final class Mover {
        int x, y;
        float blurX, blurY, shownX = -1, shownY = -1;
        boolean known, rows;
        int many;
        int[] ids = new int[24], lefts = new int[24], tops = new int[24], freshIds = new int[24], freshLefts = new int[24], freshTops = new int[24], gapsX = new int[24], gapsY = new int[24];
        int movedX, movedY, calm, skipped;

        boolean naps(int beat) {
            if (calm < 10 || blurX > 0 || blurY > 0 || (beat & 3) == 0) return false;
            skipped++;
            return true;
        }

        void measure(ViewGroup list) {
            int now = Math.min(24, list.getChildCount()), both = 0;
            for (int i = 0; i < now; i++) {
                View child = list.getChildAt(i);
                int id = System.identityHashCode(child);
                freshIds[i] = id;
                freshLefts[i] = child.getLeft();
                freshTops[i] = child.getTop();
                for (int k = 0; k < many; k++) if (ids[k] == id) {
                    gapsX[both] = freshLefts[i] - lefts[k];
                    gapsY[both++] = freshTops[i] - tops[k];
                    break;
                }
            }
            int[] spare = ids;
            ids = freshIds;
            freshIds = spare;
            spare = lefts;
            lefts = freshLefts;
            freshLefts = spare;
            spare = tops;
            tops = freshTops;
            freshTops = spare;
            many = now;
            movedX = middle(gapsX, both);
            movedY = middle(gapsY, both);
        }

        private static int middle(int[] of, int count) {
            if (count == 0) return 0;
            java.util.Arrays.sort(of, 0, count);
            return of[count / 2];
        }
    }

    private static final class Watcher implements ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnPreDrawListener {
        final java.lang.ref.WeakReference<View> root;
        final java.util.Map<View, Mover> movers = new ViewMap<>();
        long found;

        Watcher(View root) {
            this.root = new java.lang.ref.WeakReference<>(root);
        }

        @Override
        public void onGlobalLayout() {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - found < 700L) return;
            found = now;
            View top = root.get();
            if (top != null) find(top, new int[] {20000});
        }

        private void find(View view, int[] budget) {
            if (budget[0]-- <= 0 || view.getVisibility() != View.VISIBLE) return;
            if (scrolls(view) && !movers.containsKey(view)) {
                Mover made = new Mover();
                made.rows = rows(view);
                movers.put(view, made);
            }
            if (view instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) find(group.getChildAt(i), budget);
            }
        }

        private boolean rows(View view) {
            if (!(view instanceof ViewGroup)) return false;
            for (Class<?> c = view.getClass(); c != null && c != View.class; c = c.getSuperclass()) if (c.getName().equals("androidx.recyclerview.widget.RecyclerView")) return true;
            return view instanceof android.widget.AbsListView;
        }

        private long framed, asked;
        private int beats;
        private float rate = 1000f / 60f;

        private boolean scrolls(View view) {
            if (view instanceof android.widget.ScrollView || view instanceof android.widget.HorizontalScrollView
                    || view instanceof android.widget.AbsListView) return true;
            for (Class<?> c = view.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
                String name = c.getName();
                if (name.equals("androidx.recyclerview.widget.RecyclerView") || name.equals("androidx.viewpager.widget.ViewPager")
                        || name.endsWith(".VerticalViewPager") || name.equals("androidx.core.widget.NestedScrollView")) return true;
            }
            return false;
        }

        @Override
        public boolean onPreDraw() {
            if (!on()) {
                for (View view : new ArrayList<>(movers.keySet())) if (view != null) view.setRenderEffect(null);
                movers.clear();
                return true;
            }
            float density = 1f;
            View top = root.get();
            if (top != null) density = top.getResources().getDisplayMetrics().density;
            float gain = 0.15f + 0.45f * strength() / 100f, most = 28f * density, still = 2.2f * density;
            long time = System.nanoTime();
            float beat = 1000f / 60f;
            try { if (time - asked > 1_000_000_000L) { asked = time; if (top != null && top.getDisplay() != null) rate = 1000f / Math.max(30f, top.getDisplay().getRefreshRate()); } beat = rate; } catch (Throwable ignored) { }
            float passed = framed == 0L ? beat : Math.max(beat * .6f, Math.min(50f, (time - framed) / 1e6f));
            framed = time;
            float up = 1f - (float) Math.exp(-passed / 26f), down = 1f - (float) Math.exp(-passed / 70f);
            if (movers.isEmpty()) return true;
            beats++;
            for (java.util.Map.Entry<View, Mover> entry : new ArrayList<>(movers.entrySet())) {
                View view = entry.getKey();
                Mover m = entry.getValue();
                if (view == null || m.naps(beats)) continue;
                int over = m.skipped + 1;
                m.skipped = 0;
                if (!view.isAttachedToWindow() || !view.isShown()) { m.known = false; m.many = 0; m.calm++; clear(view, m); continue; }
                float dx, dy;
                if (m.rows) {
                    m.measure((ViewGroup) view);
                    if (!m.known) { m.known = true; continue; }
                    dx = Math.abs(m.movedX);
                    dy = Math.abs(m.movedY);
                } else {
                    int x = offset(view, false), y = offset(view, true);
                    if (!m.known) { m.x = x; m.y = y; m.known = true; continue; }
                    dx = Math.abs(x - m.x);
                    dy = Math.abs(y - m.y);
                    m.x = x;
                    m.y = y;
                }
                if (dx == 0f && dy == 0f) m.calm++;
                else m.calm = 0;
                dx /= over;
                dy /= over;
                float along = Math.min(most, Math.max(0f, dy * beat / passed - still) * gain), across = Math.min(most, Math.max(0f, dx * beat / passed - still) * gain);
                float wantX = Math.max(across, along * CROSS), wantY = Math.max(along, across * CROSS);
                m.blurX += (wantX - m.blurX) * (wantX > m.blurX ? up : down);
                m.blurY += (wantY - m.blurY) * (wantY > m.blurY ? up : down);
                if (wantX < 0.3f && m.blurX < 0.6f) m.blurX = 0;
                if (wantY < 0.3f && m.blurY < 0.6f) m.blurY = 0;
                if (Math.abs(m.blurX - m.shownX) < 0.2f && Math.abs(m.blurY - m.shownY) < 0.2f && (m.blurX > 0 || m.blurY > 0 || m.shownX == 0 && m.shownY == 0)) { if (m.blurX > 0 || m.blurY > 0) view.postInvalidateOnAnimation(); continue; }
                m.shownX = m.blurX;
                m.shownY = m.blurY;
                if (m.blurX == 0 && m.blurY == 0) view.setRenderEffect(null);
                else view.setRenderEffect(RenderEffect.createBlurEffect(Math.max(0.01f, m.blurX), Math.max(0.01f, m.blurY), Shader.TileMode.CLAMP));
                // fading out needs frames even when nothing moves any more
                if (m.blurX > 0 || m.blurY > 0) view.postInvalidateOnAnimation();
            }
            return true;
        }

        private void clear(View view, Mover m) {
            if (m.shownX != 0 || m.shownY != 0) {
                view.setRenderEffect(null);
                m.shownX = m.shownY = 0;
                m.blurX = m.blurY = 0;
            }
        }
    }
}
