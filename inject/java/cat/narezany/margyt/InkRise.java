package cat.narezany.margyt;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.WeakHashMap;

final class InkRise {

    static final int RISE = 0, SLIDE = 1, POP = 2;
    private static final int STATE = 0x7e0c08b1, SEEN = 0x7e0c08b2;
    private static final WeakHashMap<View, Item> ITEMS = new WeakHashMap<>();
    private static final ArrayList<WeakReference<ViewGroup>> LISTS = new ArrayList<>();
    private static int epochs, tabDir;
    private static long tabAt;

    private InkRise() {}

    private static final class State {
        final java.util.HashSet<Long> spots = new java.util.HashSet<>();
        long born;
        int epoch, mode, dir;
        long until;
    }

    private static final class Item {
        final Ink.Spring s = new Ink.Spring(1f, 185f, 17.5f);
        float wait;
        int mode, dir;
    }

    private static final Ink.Loop LOOP = new Ink.Loop() {
        @Override boolean step(float dt) {
            for (View view : ITEMS.keySet().toArray(new View[0])) {
                Item one = view == null ? null : ITEMS.get(view);
                if (one == null) continue;
                if (!view.isAttachedToWindow()) { rest(view); ITEMS.remove(view); continue; }
                one.wait -= dt;
                if (one.wait <= 0f) one.s.to = 0f;
                one.s.step(dt);
                if (one.s.to == 0f && one.s.still(.004f)) { rest(view); ITEMS.remove(view); }
                else place(view, one);
            }
            return !ITEMS.isEmpty();
        }
    };

    static boolean busy(View view) { return ITEMS.containsKey(view); }

    private static void rest(View view) {
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setScaleX(1f);
        view.setScaleY(1f);
    }

    private static void place(View view, Item one) {
        float r = one.s.x, d = view.getResources().getDisplayMetrics().density;
        view.setAlpha(Ink.clamp((1f - r) * 1.5f, 0f, 1f));
        if (one.mode == RISE) {
            view.setTranslationY(r * 46f * d);
            view.setScaleX(1f - .06f * Math.max(0f, r));
            view.setScaleY(1f - .06f * Math.max(0f, r));
        } else if (one.mode == SLIDE) {
            view.setTranslationX(r * 54f * d * one.dir);
            view.setScaleX(1f - .18f * r);
            view.setScaleY(1f - .18f * r);
        } else {
            view.setScaleX(Math.max(.05f, 1f - .6f * r));
            view.setScaleY(Math.max(.05f, 1f - .6f * r));
            view.setTranslationY(r * 22f * d);
        }
    }

    private static boolean allowed(View view) { return Motion.enabled(view.getContext()) && !Calm.on(); }

    static void start(View view, int mode, int dir, float wait) {
        if (view == null || !allowed(view)) return;
        Item one = new Item();
        one.mode = mode;
        one.dir = dir;
        one.wait = wait;
        ITEMS.put(view, one);
        place(view, one);
        LOOP.wake();
    }

    static void list(ViewGroup list, int mode) {
        if (!allowed(list)) return;
        long now = SystemClock.uptimeMillis();
        Object held = list.getTag(STATE);
        State state = held instanceof State ? (State) held : null;
        if (state == null) {
            state = new State();
            state.epoch = ++epochs;
            boolean tab = now - tabAt < 1000L && mode == SLIDE;
            state.mode = tab ? SLIDE : mode == SLIDE ? RISE : mode;
            state.dir = tab ? tabDir : 1;
            state.until = now + 800L;
            state.born = now;
            list.setTag(STATE, state);
            LISTS.add(new WeakReference<>(list));
        }
        if (now > state.until || list.getChildCount() == 0) return;
        float wait = 0f;
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            Object seen = child.getTag(SEEN);
            if (seen instanceof Integer && (Integer) seen == state.epoch || child.getHeight() == 0) continue;
            child.setTag(SEEN, state.epoch);
            if (!state.spots.add((long) (child.getLeft() / 12) << 32 | (child.getTop() / 12 & 0xFFFFFFFFL))) continue;
            start(child, state.mode, state.dir, wait);
            wait += state.mode == POP ? .035f : .028f;
        }
    }

    static void forget(View list) { if (list.getTag(STATE) != null) list.setTag(STATE, null); }

    static void tab(View row, int dir) {
        tabAt = SystemClock.uptimeMillis();
        tabDir = dir;
        for (int i = LISTS.size() - 1; i >= 0; i--) {
            ViewGroup list = LISTS.get(i).get();
            if (list == null) { LISTS.remove(i); continue; }
            if (!list.isAttachedToWindow() || list.getRootView() != row.getRootView()) continue;
            Object held = list.getTag(STATE);
            if (!(held instanceof State) || ((State) held).mode == POP || tabAt - ((State) held).born < 1100L) continue;
            ((State) held).spots.clear();
            ((State) held).epoch = ++epochs;
            ((State) held).mode = SLIDE;
            ((State) held).dir = dir;
            ((State) held).until = tabAt + 900L;
        }
    }
}
