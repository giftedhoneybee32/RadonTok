package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.WeakHashMap;

final class InkTok {

    private static final int WATCHED = 0x7e0c0821, HUNG = 0x7e0c0822, STIRRED = 0x7e0c08ef;
    private static final String PAGER = "com.ss.android.ugc.aweme.common.widget.VerticalViewPager";
    private static final String[] NAMES = {"iso", "wz_", "eqi", "u5x", "tv_title", "lel", "v_status_bar", "title", "lcy", "j5c",
            "e51", "lly", "ui_slot_input_layout_redesign", "p_m", "yqi", "p_i", "yps", "yqg", "ypr", "qhm", "qhi", "bxp", "tv_time_head",
            "top_status", "jyw", "jyu", "jyl", "kf_", "uis", "np9", "ipu", "tv_music_his", "tvl_his", "tvl_view_more", "tvl_unified_sug", "yyt", "q_s", "pju", "oj7", "vs7",
            "bzh", "ti2", "tkf", "zmq", "ih7", "b7u", "hau", "v6h", "u7c", "xkg", "xru",
            "wrap_bg_container", "feq", "xmx", "t38", "hc8", "a3c", "p_n", "e4t", "j8c", "lcz",
            "uih", "l2d", "l2j", "oev", "a6v", "lmc", "ioy", "w1t", "po5", "e3m", "a9m", "vfx", "n6t", "nb4", "hnz", "t3_", "pr2",
            "tix", "e0w", "yq3", "fe4", "e8_", "n6k"};
    private static final String[] ASKED = {"da8", "x1q", "l3v", "fb4", "l2r", "fcl", "l2s", "bti", "buf", "tgt", "ujk", "tl5", "tl6", "d5b", "m9i", "tv_progress",
            "u_c", "e9g", "xmu", "q2f", "p_z", "kuu", "video_record_new_scene_root", "i7v", "visual_area", "a6p", "fdw", "l7n", "wim", "a9f", "gzp", "tvl_unified_sug", "tv_top_text", "user_name", "qxb", "fbz", "tv_time_head"};

    private static SparseArray<String> roles;
    private static final Herd<Swell> SWELLS = new Herd<>();
    private static int[] table;
    private static long tableAt, tableKey;

    private InkTok() {}

    static boolean wanted() { return Design.margy() && !Version.LITE; }

    static int shade(int colour, float level, boolean dark, boolean amoled) {
        long now = SystemClock.uptimeMillis();
        int[] known = table;
        long mode = (dark ? 1 : 0) | (amoled ? 2 : 0);
        if (known == null || now - tableAt > 600L || (tableKey & 3L) != mode) {
            long key = ((long) Design.m3Seed() << 8) ^ ((long) AppearanceColors.get(AppearanceColors.BACKGROUND) << 20)
                    ^ ((long) AppearanceColors.get(AppearanceColors.SURFACE) << 32);
            key = key & ~3L | mode;
            if (known == null || key != tableKey) known = build(dark);
            table = known;
            tableKey = key;
            tableAt = now;
        }
        return (colour & 0xFF000000) | (known[Math.max(0, Math.min(255, Math.round(level * 255f)))] & 0xFFFFFF);
    }

    private static int[] build(boolean dark) {
        int[] made = new int[256];
        int page = apart(page()), body = apart(surface());
        for (int i = 0; i < 256; i++) {
            float l = i / 255f;
            if (dark) {
                if (l <= .084f) made[i] = page;
                else if (l <= .148f) made[i] = body;
                else if (l <= .32f) made[i] = Ink.tint(.26f, Ink.mix(.155f, .225f, (l - .148f) / .172f));
                else if (l <= .45f) made[i] = Ink.tint(.22f, Ink.mix(.225f, .46f, (l - .32f) / .13f));
                else made[i] = Ink.tint(Ink.mix(.14f, .032f, (l - .45f) / .55f), .965f * (1f - (float) Math.pow(1f - l, 1.35f)));
            } else {
                float back = 1f - l;
                if (back <= .012f) made[i] = page;
                else if (back <= .09f) made[i] = body;
                else made[i] = Ink.tint(Ink.mix(.45f, .10f, l), Ink.mix(.13f, .90f, Math.max(0f, l - .06f) / .85f));
            }
        }
        return made;
    }

    static int apart(int colour) {
        for (int i = 0; i < 6 && Nightly.owns(colour | 0xFF000000); i++) colour = colour + 0x010101;
        return colour;
    }

    static int surface() { return Ink.body(); }

    static final int NIGHT = 0xFF010101;

    static int page() { return Ink.page(); }

    static boolean known(Context context, int id) {
        if (role(context, id) != null) return true;
        return id == known.get("da8") || id == known.get("visual_area");
    }

    private static final ArrayList<WeakReference<View>> EARLY = new ArrayList<>();

    static void arrived(View view) {
        int id = view.getId();
        if (id == known.get("da8")) { InkMenu.came(view); return; }
        if (id == known.get("visual_area")) { InkAsk.came(view); return; }
        View root = view.getRootView();
        Object watch = root.getTag(WATCHED);
        if (watch instanceof Watch) { ((Watch) watch).born(view); return; }
        if (EARLY.size() > 400) EARLY.clear();
        EARLY.add(new WeakReference<>(view));
    }

    private static synchronized String role(Context context, int id) {
        if (roles == null) {
            SparseArray<String> made = new SparseArray<>();
            java.util.HashMap<String, Integer> ids = new java.util.HashMap<>();
            for (String name : NAMES) {
                int found = context.getResources().getIdentifier(name, "id", context.getPackageName());
                ids.put(name, found);
                if (found != 0) made.put(found, name);
            }
            for (String name : ASKED) if (!ids.containsKey(name)) ids.put(name, context.getResources().getIdentifier(name, "id", context.getPackageName()));
            known = ids;
            roles = made;
        }
        return roles.get(id);
    }

    private static java.util.HashMap<String, Integer> known;

    static int id(View view, String name) {
        role(view.getContext(), 0);
        Integer found = known.get(name);
        if (found == null) {
            found = view.getResources().getIdentifier(name, "id", view.getContext().getPackageName());
            known.put(name, found);
        }
        return found;
    }

    static String word(View view) {
        try { return view.getResources().getResourceEntryName(view.getId()); } catch (RuntimeException none) { return ""; }
    }

    static void attach(Activity activity) {
        MessageTimes.beside = wanted();
        if (!wanted() || activity == null || activity.getClass().getName().startsWith("cat.narezany.")) return;
        try { watch(activity.getWindow()); } catch (Throwable error) { Diary.detail("ink tok: " + error); }
    }

    static void attach(Dialog dialog) {
        TongueDesk.attach(dialog);
        if (!wanted() || dialog == null || dialog.getClass().getName().startsWith("cat.narezany.")) return;
        try {
            watch(dialog.getWindow());
            listen(dialog.getWindow());
        } catch (Throwable error) { Diary.detail("ink tok: " + error); }
    }

    private static void watch(Window window) {
        if (window == null) return;
        View root = window.getDecorView();
        if (root.getTag(WATCHED) instanceof Watch) { ((Watch) root.getTag(WATCHED)).soon(); return; }
        Watch watch = new Watch(root);
        root.setTag(WATCHED, watch);
        root.getViewTreeObserver().addOnGlobalLayoutListener(watch);
        root.getViewTreeObserver().addOnPreDrawListener(watch);
        root.getViewTreeObserver().addOnScrollChangedListener(AvatarShape::moving);
        for (int i = 0; i < EARLY.size(); ) {
            View one = EARLY.get(i).get();
            if (one != null && one.isAttachedToWindow() && one.getRootView() != root) { i++; continue; }
            EARLY.remove(i);
            if (one != null && one.isAttachedToWindow()) watch.born(one);
        }
        watch.soon();
    }

    private static final WeakHashMap<Window, Boolean> HEARD = new WeakHashMap<>();

    private static void listen(Window window) {
        if (window == null || HEARD.containsKey(window)) return;
        Window.Callback base = window.getCallback();
        if (base == null) return;
        HEARD.put(window, Boolean.TRUE);
        window.setCallback((Window.Callback) java.lang.reflect.Proxy.newProxyInstance(base.getClass().getClassLoader(), new Class<?>[]{Window.Callback.class}, (proxy, method, args) -> {
            if (args != null && args.length == 1 && args[0] instanceof MotionEvent && method.getName().equals("dispatchTouchEvent")) touch((MotionEvent) args[0]);
            try {
                return method.invoke(base, args);
            } catch (java.lang.reflect.InvocationTargetException thrown) {
                throw thrown.getCause();
            }
        }));
    }

    private static float fingerY, speed;
    private static long fingerAt;

    static void touch(MotionEvent event) {
        try {
            int action = event.getActionMasked();
            float x = event.getRawX(), y = event.getRawY();
            boolean down = action == MotionEvent.ACTION_DOWN, up = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
            long now = event.getEventTime();
            if (down) {
                speed = 0f;
                InkMenu.press(x, y);
            } else if (!up && now > fingerAt) speed = speed * .55f + (y - fingerY) / (now - fingerAt) * 1000f * .45f;
            if (up && now - fingerAt > 90L) speed = 0f;
            if (!up) {
                fingerY = y;
                fingerAt = now;
            }
            InkTide.touch(x, y, down, up, speed);
            InkShare.touch(x, y, action);
            if (SWELLS.isEmpty()) return;
            for (Swell one : SWELLS.now()) if (one != null) one.touch(x, y, down, up);
        } catch (RuntimeException error) {
            Diary.detail("ink touch: " + error);
        }
    }

    interface Work { void on(ViewGroup list); }

    private static final class Tracked {
        final WeakReference<ViewGroup> list;
        final Work work;

        Tracked(ViewGroup list, Work work) {
            this.list = new WeakReference<>(list);
            this.work = work;
        }
    }

    private static final class Watch implements ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnPreDrawListener {
        final WeakReference<View> root;
        final ArrayList<WeakReference<ViewGroup>> lists = new ArrayList<>();
        private final Pace pace = new Pace(0L, 24);
        private boolean queued, broken;
        private long looked;
        private int put;
        private final Runnable look = () -> {
            queued = false;
            look();
        };

        Watch(View root) { this.root = new WeakReference<>(root); }

        void soon() {
            View view = root.get();
            if (queued || view == null) return;
            queued = true;
            view.postDelayed(look, pace.rest(Math.max(16L, 110L - (SystemClock.uptimeMillis() - looked))));
        }

        private long peered;

        @Override public void onGlobalLayout() {
            View view = root.get();
            if (view != null && wanted() && !Calm.swiping()) {
                long now = SystemClock.uptimeMillis();
                boolean menu = InkMenu.near(view), ask = InkAsk.near(view), all = !Births.armed() || now - peered > 500L;
                if (all) peered = now;
                try {
                    if (menu || all) InkMenu.look(view);
                    if (ask || all) InkAsk.look(view);
                } catch (RuntimeException error) { Diary.detail("ink menu: " + error); }
            }
            soon();
        }

        private final ArrayList<WeakReference<View>> fresh = new ArrayList<>(), alive = new ArrayList<>(), asleep = new ArrayList<>();
        private Boolean compose;
        private WeakReference<View> pager = new WeakReference<>(null);
        private long scanned;
        private int held;

        void born(View view) {
            for (View up = parent(view); up != null; up = parent(up)) if (up.getClass().getName().equals(PAGER)) return;
            for (WeakReference<View> one : fresh) if (one.get() == view) return;
            fresh.add(new WeakReference<>(view));
            for (WeakReference<View> one : alive) if (one.get() == view) return;
            alive.add(new WeakReference<>(view));
        }

        private boolean welcome() {
            for (int i = 0; i < asleep.size(); ) {
                View one = asleep.get(i).get();
                boolean gone = one == null || !one.isAttachedToWindow();
                if (!gone && (one.getWidth() == 0 || !one.isShown())) { i++; continue; }
                if (!gone) fresh.add(asleep.get(i));
                asleep.remove(i);
            }
            if (fresh.isEmpty()) return true;
            ArrayList<WeakReference<View>> now = new ArrayList<>(fresh);
            fresh.clear();
            if (!wanted() || broken) return true;
            boolean any = false;
            for (WeakReference<View> one : now) {
                View view = one.get();
                if (view != null && view.isAttachedToWindow() && (view.getWidth() == 0 || !view.isShown())) asleep.add(one);
                else if (wear(view)) any = true;
            }
            View view = root.get();
            if (any && view != null && view.isLayoutRequested() && held < 2) { held++; return false; }
            held = 0;
            return true;
        }

        private boolean wear(View view) {
            if (view == null || !view.isAttachedToWindow() || !view.isShown()) return false;
            String role = role(view.getContext(), view.getId());
            if (role == null) return false;
            try { dress(this, view, role); } catch (RuntimeException error) { Diary.detail("ink tok " + role + ": " + error); }
            return true;
        }

        private void rounds() {
            for (int i = 0; i < alive.size(); ) {
                View one = alive.get(i).get();
                if (one == null || !one.isAttachedToWindow()) { alive.remove(i); continue; }
                wear(one);
                i++;
            }
            View feed = pager.get();
            if (feed != null && feed.isAttachedToWindow() && feed.isShown()) Calm.feed(feed);
        }

        final ArrayList<WeakReference<ViewGroup>> chats = new ArrayList<>();

        final ArrayList<Tracked> rows = new ArrayList<>();

        void follow(View list, Work work) {
            if (!(list instanceof ViewGroup)) return;
            for (Tracked one : rows) if (one.list.get() == list) return;
            rows.add(new Tracked((ViewGroup) list, work));
        }

        void talk(ViewGroup list) {
            for (WeakReference<ViewGroup> one : chats) if (one.get() == list) return;
            chats.add(new WeakReference<>(list));
        }

        @Override public boolean onPreDraw() {
            if (!welcome()) return false;
            try {
                View top = root.get();
                if (compose == null && top != null) compose = InkSet.wants(Ink.activity(top.getContext()));
                if (Boolean.TRUE.equals(compose) && top != null && wanted() && !InkSet.on(top)) InkSet.look(top);
                InkTab.frame();
                InkMenu.frame();
                InkAsk.frame();
                InkFace.frame();
                InkFront.frame();
                InkRow.frame();
                InkSay.frame();
                InkStage.frame();
                InkCard.frame();
                InkSet.frame();
                Frames.frame();
                for (Swell one : SWELLS.now()) if (one != null) one.check();
            } catch (RuntimeException error) { Diary.detail("ink frame: " + error); }
            for (int i = rows.size() - 1; i >= 0; i--) {
                Tracked one = rows.get(i);
                ViewGroup list = one.list.get();
                if (list == null || !list.isAttachedToWindow()) { rows.remove(i); continue; }
                try { if (list.isShown()) one.work.on(list); } catch (Throwable error) { rows.remove(i); Diary.note("ink rows: " + error); }
            }
            for (int i = chats.size() - 1; i >= 0; i--) {
                ViewGroup list = chats.get(i).get();
                if (list == null || !list.isAttachedToWindow()) { chats.remove(i); continue; }
                try { if (stirred(list)) InkTalk.list(list); } catch (Throwable error) { chats.remove(i); Diary.note("ink talk: " + error); }
            }
            for (int i = lists.size() - 1; i >= 0; i--) {
                ViewGroup list = lists.get(i).get();
                if (list == null || !list.isAttachedToWindow()) { lists.remove(i); continue; }
                try { if (stirred(list)) runs(list); } catch (Throwable ignored) { lists.remove(i); }
            }
            try { return !InkFace.steady(); } catch (RuntimeException error) { Diary.detail("ink steady: " + error); }
            return true;
        }

        private void look() {
            View view = root.get();
            if (view == null || !view.isAttachedToWindow() || !wanted() || broken) return;
            if (Calm.swiping() && put < 8) {
                put++;
                queued = true;
                view.postDelayed(look, 100L);
                return;
            }
            looked = SystemClock.uptimeMillis();
            long begun = pace.start();
            try {
                if (put > 0) {
                    put = 0;
                    InkMenu.look(view);
                    InkAsk.look(view);
                }
                long now = SystemClock.uptimeMillis();
                if (!Births.armed() || now - scanned > 3000L) {
                    scanned = now;
                    visit(view, 0, new int[] {2600});
                } else rounds();
                if (InkSet.wants(Ink.activity(view.getContext()))) InkSet.look(view);
            } catch (Throwable error) {
                Diary.note("ink tok: " + error);
            } finally {
                pace.done(begun);
            }
        }

        private void visit(View view, int depth, int[] budget) {
            if (depth > 60 || budget[0]-- <= 0 || view.getVisibility() != View.VISIBLE) return;
            int id = view.getId();
            if (id >>> 24 == 0x7f) {
                String role = role(view.getContext(), id);
                if (role != null) {
                    if (Births.armed() && !Births.marked(view)) {
                        Births.mark(view);
                        Births.missed(role, view);
                    }
                    try { dress(this, view, role); } catch (RuntimeException error) { Diary.detail("ink tok " + role + ": " + error); }
                }
            }
            if (!(view instanceof ViewGroup) || feed(view)) return;
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) visit(group.getChildAt(i), depth + 1, budget);
        }

        private boolean feed(View view) {
            if (!view.getClass().getName().equals(PAGER)) return false;
            pager = new WeakReference<>(view);
            if (view.isShown()) Calm.feed(view);
            return true;
        }

        void track(ViewGroup list) {
            for (WeakReference<ViewGroup> one : lists) if (one.get() == list) return;
            lists.add(new WeakReference<>(list));
            list.setClipToPadding(false);
        }
    }

    static boolean stirred(ViewGroup list) { return stirred(list, STIRRED); }

    static boolean stirred(ViewGroup list, int key) {
        int count = list.getChildCount();
        long mark = count, now = SystemClock.uptimeMillis();
        for (int i = 0; i < count; i++) {
            View child = list.getChildAt(i);
            mark = mark * 1000003L + System.identityHashCode(child) + child.getTop() * 31L + child.getHeight() * 7L + child.getVisibility();
        }
        Object had = list.getTag(key);
        long[] kept = had instanceof long[] ? (long[]) had : new long[2];
        if (had instanceof long[] && kept[0] == mark && now - kept[1] < 150L) return false;
        kept[0] = mark;
        kept[1] = now;
        if (!(had instanceof long[])) list.setTag(key, kept);
        return true;
    }

    static View seen(View root, int id) {
        if (id == 0 || root == null || root.getVisibility() != View.VISIBLE) return null;
        if (root.getId() == id) return root;
        if (root instanceof ViewGroup) for (int i = ((ViewGroup) root).getChildCount() - 1; i >= 0; i--) {
            View found = seen(((ViewGroup) root).getChildAt(i), id);
            if (found != null) return found;
        }
        return null;
    }

    static View near(View from, int id) {
        if (id == 0) return null;
        for (View up = parent(from); up != null; up = parent(up)) {
            View found = up.findViewById(id);
            if (found != null) return found;
        }
        return null;
    }

    static View parent(View view) { return view.getParent() instanceof View ? (View) view.getParent() : null; }

    private static boolean under(View view, String name, int levels) {
        int wanted = id(view, name);
        if (wanted == 0) return false;
        for (View up = parent(view); up != null && levels-- > 0; up = parent(up)) if (up.getId() == wanted) return true;
        return false;
    }

    static float d(View view) { return view.getResources().getDisplayMetrics().density; }

    private static final int FENCED = 0x7e0c08d6;

    private static void fence(View view) {
        Rect now = view.getClipBounds();
        if (now != null && view.getTag(FENCED) == null) return;
        int w = view.getWidth(), h = view.getHeight();
        if (now == null || now.right != w || now.bottom != h) view.setClipBounds(new Rect(0, 0, w, h));
        if (view.getTag(FENCED) != null) return;
        view.setTag(FENCED, Boolean.TRUE);
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> { if (r - l != or - ol || b - t != ob - ot) fence(v); });
    }

    static float ledge(View root, float x, float y) { return ledge(root, 0f, 0f, x, y, Float.MAX_VALUE, 0); }

    private static float ledge(View view, float ox, float oy, float x, float y, float best, int depth) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() < .3f || depth > 60) return best;
        float l = ox + view.getX(), t = oy + view.getY();
        int w = view.getWidth(), h = view.getHeight();
        if (x < l || x > l + w || t + h < y || t >= best) return best;
        float edge = Float.NaN;
        if (view instanceof Expressive.Group) edge = ((ViewGroup) view).getChildCount() == 0 ? Float.NaN : ((ViewGroup) view).getChildAt(0).getTop();
        else if (w > 90f * d(view)) {
            Drawable back = InkPress.real(view);
            if (back instanceof Shape) edge = ((Shape) back).ledge();
        }
        if (!Float.isNaN(edge) && t + edge > y && t + edge < best) best = t + edge;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) best = ledge(((ViewGroup) view).getChildAt(i), l - view.getScrollX(), t - view.getScrollY(), x, y, best, depth + 1);
        return best;
    }

    static void free(View from) {
        float tall = from.getRootView().getHeight() * .82f;
        View child = from;
        for (View up = parent(from); up instanceof ViewGroup; up = parent(up)) {
            ViewGroup group = (ViewGroup) up;
            if (group.getClipChildren()) {
                for (int i = 0; i < group.getChildCount(); i++) {
                    View other = group.getChildAt(i);
                    if (other != child && other instanceof ViewGroup) fence(other);
                }
                group.setClipChildren(false);
            }
            if (group.getHeight() >= tall) return;
            child = up;
        }
    }

    static void open(View view, int levels) {
        for (View up = parent(view); up instanceof ViewGroup && levels-- > 0; up = parent(up)) {
            ((ViewGroup) up).setClipChildren(false);
            ((ViewGroup) up).setClipToPadding(false);
        }
    }

    static void bare(View view, int width, int depth) {
        Drawable back = view.getBackground();
        if (back != null && !(back instanceof Shape) && view.getWidth() >= width * .85f && plain(back) && !button(view, back)) view.setBackground(null);
        if (!(view instanceof ViewGroup) || depth <= 0) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) if (group.getChildAt(i).getWidth() >= width * .85f) bare(group.getChildAt(i), width, depth - 1);
    }

    private static final int CHATTY = 0x7e0c08f2;

    private static boolean chatty(View view) {
        Object known = view.getTag(CHATTY);
        if (known instanceof Boolean) return (Boolean) known;
        int one = id(view, "a3c"), two = id(view, "hc8");
        View up = view;
        boolean found = false;
        for (int i = 0; i < 6 && up != null && !found; i++, up = parent(up))
            found = one != 0 && up.findViewById(one) != null || two != 0 && up.findViewById(two) != null;
        view.setTag(CHATTY, found);
        return found;
    }

    static boolean button(View view, Drawable back) {
        int colour = Bubbles.solid(back);
        if (colour >>> 24 < 200 || view.getHeight() > 80f * d(view)) return false;
        int r = colour >> 16 & 255, g = colour >> 8 & 255, b = colour & 255;
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 64) return true;
        return Math.abs(NavBar.bright(colour) - NavBar.bright(surface())) > .3f;
    }

    static boolean plain(Drawable back) {
        return back instanceof ColorDrawable || back instanceof GradientDrawable || Bubbles.solid(back) != 0;
    }

    static void head(View view, float size) {
        if (!(view instanceof TextView)) return;
        TextView text = (TextView) view;
        float want = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, size, view.getResources().getDisplayMetrics());
        if (text.getTypeface() == Ink.head(view.getContext()) && Math.abs(text.getTextSize() - want) < 1f) return;
        boolean padding = text.getIncludeFontPadding();
        Ink.head(text, size);
        text.setIncludeFontPadding(padding);
    }

    static void ground(View view, int colour) {
        if (view == null || view.getBackground() instanceof ViceGradient && (colour | 0xFF000000) == (page() | 0xFF000000)) return;
        if ((colour | 0xFF000000) != (page() | 0xFF000000)) colour = apart(colour);
        if (!(view.getBackground() instanceof ColorDrawable) || ((ColorDrawable) view.getBackground()).getColor() != colour) view.setBackgroundColor(colour);
    }

    static void night(View view, int depth) {
        if (view.getVisibility() != View.VISIBLE) return;
        Drawable back = view.getBackground();
        int mine = page() & 0xFFFFFF;
        if (back instanceof ViceGradient || back instanceof ColorDrawable && ((ColorDrawable) back).getColor() >>> 24 > 200
                && ((((ColorDrawable) back).getColor() & 0xFFFFFF) == mine || (((ColorDrawable) back).getColor() & 0xFFFFFF) == 0)) view.setBackgroundColor(NIGHT);
        if (!(view instanceof ViewGroup) || depth <= 0) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) if (group.getChildAt(i).getWidth() >= view.getWidth() * .9f) night(group.getChildAt(i), depth - 1);
    }

    private static void words(ViewGroup list) {
        int one = id(list, "tvl_his"), two = id(list, "tvl_unified_sug");
        for (int i = 0; i < list.getChildCount(); i++) {
            View text = list.getChildAt(i).findViewById(one);
            if (text == null && two != 0) text = list.getChildAt(i).findViewById(two);
            if (text != null) reface(text, 20.5f);
        }
    }

    static void above(View bar) {
        View one = bar;
        for (int i = 0; i < 5; i++) {
            View up = parent(one);
            if (!(up instanceof ViewGroup)) return;
            ViewGroup group = (ViewGroup) up;
            boolean covered = false;
            float need = 0f;
            for (int k = group.indexOfChild(one) + 1; k < group.getChildCount(); k++) {
                View later = group.getChildAt(k);
                if (later.getVisibility() == View.GONE) continue;
                covered = true;
                need = Math.max(need, later.getZ());
            }
            if (covered) {
                if (one.getZ() <= need) {
                    one.setOutlineProvider(null);
                    one.setTranslationZ(need + 2f * d(bar) - one.getElevation());
                }
                return;
            }
            one = up;
        }
    }

    private static final java.util.IdentityHashMap<Class<?>, java.lang.reflect.Method[]> LAID = new java.util.IdentityHashMap<>();
    private static final java.lang.reflect.Method[] NONE = new java.lang.reflect.Method[0];

    static void reface(View view, float sp) {
        if (view instanceof TextView) { head(view, sp); return; }
        java.lang.reflect.Method[] both = LAID.get(view.getClass());
        if (both == null) {
            both = NONE;
            try {
                both = new java.lang.reflect.Method[]{view.getClass().getMethod("getTextLayout"), view.getClass().getMethod("setTextLayout", android.text.Layout.class)};
            } catch (NoSuchMethodException none) { }
            LAID.put(view.getClass(), both);
        }
        if (both.length == 0 || Fonts.chosenFace() != null && Ink.head(view.getContext()) == null) return;
        try {
            Object found = both[0].invoke(view);
            if (!(found instanceof android.text.Layout)) return;
            android.text.Layout old = (android.text.Layout) found;
            android.graphics.Typeface face = Ink.head(view.getContext());
            if (old.getPaint().getTypeface() == face || old.getText().length() == 0) return;
            android.text.TextPaint paint = new android.text.TextPaint(old.getPaint());
            paint.setTypeface(face);
            paint.setTextSize(sp * view.getResources().getDisplayMetrics().scaledDensity);
            CharSequence words = old.getText();
            float need = 0f;
            for (String line : words.toString().split("\n")) need = Math.max(need, android.text.Layout.getDesiredWidth(line, paint));
            need = Math.max(need, android.text.Layout.getDesiredWidth(words, paint));
            View room = parent(view);
            int most = room == null || room.getWidth() == 0 ? old.getWidth() : Math.max(old.getWidth(), room.getWidth() - view.getLeft() - Math.round(4f * d(view)));
            int wide = Math.max(1, Math.min(most, (int) Math.ceil(need) + 2)), lines = need <= most ? 1 : Math.max(2, old.getLineCount());
            android.text.StaticLayout made = android.text.StaticLayout.Builder.obtain(words, 0, words.length(), paint, wide)
                    .setAlignment(old.getAlignment()).setIncludePad(false).setMaxLines(lines).setEllipsize(android.text.TextUtils.TruncateAt.END).build();
            both[1].invoke(view, made);
            view.invalidate();
        } catch (Throwable error) {
            Diary.detail("ink reface: " + error);
            LAID.put(view.getClass(), NONE);
        }
    }

    static void roomy(View view, int up) {
        if (!(view instanceof TextView) || ((TextView) view).length() == 0) return;
        TextView text = (TextView) view;
        int want = (int) Math.ceil(text.getPaint().measureText(text.getText().toString())) + text.getCompoundPaddingLeft() + text.getCompoundPaddingRight() + 3;
        View one = view;
        for (int i = 0; i <= up && one != null; i++, one = parent(one)) {
            ViewGroup.LayoutParams at = one.getLayoutParams();
            if (one.getWidth() >= want || at == null || at.width == ViewGroup.LayoutParams.WRAP_CONTENT && i > 0 || at.width == want) continue;
            if (at instanceof LinearLayout.LayoutParams && ((LinearLayout.LayoutParams) at).weight > 0f) return;
            at.width = want;
            one.setLayoutParams(at);
        }
    }

    private static void sink(View view, float dp) {
        if (view.getTag(HUNG) != null || !(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) return;
        view.setTag(HUNG, Boolean.TRUE);
        ViewGroup.MarginLayoutParams at = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        at.topMargin += Math.round(dp * d(view));
        view.setLayoutParams(at);
    }

    static void air(View list, float dp) {
        if (list.getTag(HUNG) != null || !(list instanceof ViewGroup)) return;
        list.setTag(HUNG, Boolean.TRUE);
        boolean top = !list.canScrollVertically(-1);
        int more = Math.round(dp * d(list));
        list.setPadding(list.getPaddingLeft(), list.getPaddingTop() + more, list.getPaddingRight(), list.getPaddingBottom());
        ((ViewGroup) list).setClipToPadding(false);
        if (top) list.post(() -> { try { list.scrollBy(0, -more * 2); } catch (RuntimeException ignored) { } });
    }

    static void deep(View list) {
        View root = list.getRootView();
        int[] at = new int[2];
        list.getLocationInWindow(at);
        int gap = root.getHeight() - at[1] - list.getHeight();
        float d = d(list);
        if (gap <= 0 || gap > 64f * d || !(list instanceof ViewGroup)) return;
        for (View one = list, up = parent(list); up != null && up != root; one = up, up = parent(up)) {
            if (up.getHeight() - one.getBottom() <= 1) continue;
            if (up.getPaddingBottom() > 0 && up.getPaddingBottom() <= gap + 2) up.setPadding(up.getPaddingLeft(), up.getPaddingTop(), up.getPaddingRight(), 0);
            if (one.getLayoutParams() instanceof ViewGroup.MarginLayoutParams && ((ViewGroup.MarginLayoutParams) one.getLayoutParams()).bottomMargin > 0) {
                ((ViewGroup.MarginLayoutParams) one.getLayoutParams()).bottomMargin = 0;
                one.setLayoutParams(one.getLayoutParams());
            }
        }
        if (list.getPaddingBottom() < gap) {
            list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), list.getPaddingBottom() + gap);
            ((ViewGroup) list).setClipToPadding(false);
        }
    }

    private static void raised(View view, int depth) {
        Drawable back = view.getBackground();
        if (back instanceof Pill) return;
        if (back != null && plain(back) && view.getHeight() > 28f * d(view)) {
            Pill made = new Pill(surface(), 28f * d(view));
            made.hair(d(view));
            view.setBackground(made);
            return;
        }
        if (view instanceof ViewGroup && depth < 4) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) raised(((ViewGroup) view).getChildAt(i), depth + 1);
    }

    static void wear(View bar, int colour) {
        Crown made = new Crown(bar);
        made.colour = colour;
        open(bar, 3);
        bar.setBackground(made);
    }

    private static void crown(View bar) {
        if (bar instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) bar).getChildCount(); i++) bare(((ViewGroup) bar).getChildAt(i), bar.getWidth(), 2);
        above(bar);
        if (!(bar.getBackground() instanceof Crown)) {
            open(bar, 3);
            bar.setBackground(new Crown(bar));
        }
    }

    static void pill(View view, int colour, float radius) {
        Drawable back = InkPress.real(view);
        if (back instanceof Pill && ((Pill) back).paint.getColor() == colour) return;
        view.setBackground(new Pill(colour, radius * d(view)));
    }

    private static void dress(Watch watch, View view, String role) {
        switch (role) {
            case "iso": {
                View holder = parent(view);
                if (under(view, "iso", 6) || view.getHeight() < 200 || holder == null) return;
                swell(view);
                view.setClipToOutline(false);
                shelf(view.findViewById(id(view, "lc7")));
                bareInside(view);
                return;
            }
            case "u5x": {
                View holder = parent(view);
                if (holder == null || view.getHeight() < 120) return;
                swell(holder);
                bare(view, view.getWidth(), 16);
                return;
            }
            case "wz_": {
                if (under(view, "lc7", 5)) { head(view, 21f); return; }
                head(view, 25f);
                View row = parent(view);
                if (row instanceof LinearLayout && row.getTag(HUNG) == null) {
                    row.setTag(HUNG, Boolean.TRUE);
                    float d = d(view);
                    ((LinearLayout) row).setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    row.setPadding(Math.round(18f * d), row.getPaddingTop(), row.getPaddingRight(), row.getPaddingBottom() + Math.round(11f * d));
                    if (row.getLayoutParams().height > 0) {
                        row.getLayoutParams().height += Math.round(11f * d);
                        row.setLayoutParams(row.getLayoutParams());
                    }
                    int from = ((ViewGroup) row).indexOfChild(view) + 1;
                    if (from > 0 && from < ((ViewGroup) row).getChildCount() && ((ViewGroup) row).getChildAt(from).getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                        ViewGroup.MarginLayoutParams at = (ViewGroup.MarginLayoutParams) ((ViewGroup) row).getChildAt(from).getLayoutParams();
                        at.setMarginStart(at.getMarginStart() + Math.round(9f * d));
                        ((ViewGroup) row).getChildAt(from).setLayoutParams(at);
                    }
                }
                return;
            }
            case "eqi":
            case "j5c":
            case "yqi":
                if (view.getAlpha() != 0f) view.setAlpha(0f);
                return;
            case "tv_title":
                if (under(view, "u5x", 12)) head(view, 24f);
                return;
            case "lel":
            case "top_status":
                ground(parent(view), page());
                crown(view);
                return;
            case "e51":
                crown(view);
                if (view.getBackground() instanceof Crown) ((Crown) view.getBackground()).hang(view.findViewById(id(view, "m3p")));
                return;
            case "p_n":
            case "e4t":
            case "j8c":
            case "lcz":
                bare(view, view.getWidth(), 8);
                return;
            case "p_m":
                crown(view);
                Activity screen = Ink.activity(view.getContext());
                if (screen != null) screen.getWindow().setStatusBarColor(surface());
                return;
            case "p_i":
                ground(view, surface());
                return;
            case "v_status_bar":
                if (view.getBackground() != null) view.setBackground(null);
                return;
            case "t38":
                ground(view, page());
                return;
            case "title": {
                View above = parent(view), over = above == null ? null : parent(above);
                if (over != null && over.getId() == id(view, "lel") || under(view, "lel", 4)) head(view, 24f);
                return;
            }
            case "yps":
            case "yqg":
                head(view, 21f);
                roomy(view, 3);
                return;
            case "ypr":
                pill(view, Ink.rim(), 3f);
                return;
            case "tv_time_head":
                head(view, 21f);
                if (view instanceof TextView) ((TextView) view).setTextColor(Ink.onPage());
                return;
            case "jyw":
                head(view, 25f);
                roomy(view, 0);
                return;
            case "tvl_his":
                reface(view, 20.5f);
                return;
            case "jyu":
                head(view, 20.5f);
                if (((TextView) view).getCurrentTextColor() != Ink.milk() && Ink.dark()) ((TextView) view).setTextColor(Ink.milk());
                return;
            case "tv_music_his":
                head(view, 20.5f);
                return;
            case "ipu":
                watch.follow(view, InkCard::filters);
                return;
            case "tvl_view_more":
                if (view instanceof TextView) ((TextView) view).setTextColor(Ink.rim());
                return;
            case "tvl_unified_sug":
                reface(view, 20.5f);
                return;
            case "kf_":
                InkCard.list(view, Local.of("Недавнее"), 26f);
                watch.follow(view, list -> { words(list); InkRise.list(list, InkRise.RISE); });
                return;
            case "jyl":
                InkCard.list(view, null, 0f);
                watch.follow(view, list -> InkRise.list(list, InkRise.RISE));
                return;
            case "uis":
                if (under(view, "j8c", 8)) {
                    InkCard.list(view, null, 27f);
                    watch.follow(view, list -> { words(list); InkRise.list(list, InkRise.RISE); });
                }
                return;
            case "yyt":
                raised(view, 0);
                return;
            case "pju":
                sink(view, 17f);
                return;
            case "oj7":
                pill(view, surface(), 20f);
                return;
            case "vs7": {
                View card = parent(view);
                if (card != null && !(card.getBackground() instanceof InkCard)) card.setBackground(new InkCard(card, 8f, null, 0f));
                return;
            }
            case "np9":
                InkCard.columns(view);
                watch.follow(view, list -> { InkCard.flush(list); InkRise.list(list, InkRise.SLIDE); });
                return;
            case "lcy":
                if (view instanceof ViewGroup) watch.track((ViewGroup) view);
                return;
            case "qhm": {
                View list = parent(view);
                if (list instanceof ViewGroup) watch.track((ViewGroup) list);
                return;
            }
            case "lly":
                if (view.getBackground() != null && chatty(view)) view.setBackground(null);
                return;
            case "uih":
                if (view instanceof ViewGroup) watch.talk((ViewGroup) view);
                return;
            case "l2d":
            case "l2j":
                return;
            case "oev":
                if (view.getBackground() != null) view.setBackground(null);
                return;
            case "a6v":
                pill(view, Ink.hush(), 22f);
                return;
            case "lmc":
                InkTalk.plus(view);
                return;
            case "ioy":
                if (!under(view, "e51", 9)) return;
                head(view, 23.5f);
                roomy(view, 1);
                return;
            case "w1t":
                if (under(view, "e51", 9)) InkTalk.status(view);
                return;
            case "po5":
                InkSay.day(view);
                return;
            case "ui_slot_input_layout_redesign":
                InkSay.foot(view);
                return;
            case "a3c":
            case "hc8":
                if (view.getBackground() != null && plain(view.getBackground())) view.setBackground(null);
                return;
            case "e3m":
            case "a9m":
                if (under(view, "u5x", 14)) watch.follow(view, list -> {
                    InkShare.list(list);
                    InkRise.list(list, InkShare.rows(list) ? InkRise.RISE : InkRise.POP);
                });
                return;
            case "pr2":
            case "nb4":
                bare(view, view.getWidth(), 9);
                ground(view, surface());
                return;
            case "n6t":
                if (view instanceof ViewGroup && parent(view) instanceof ViewGroup) {
                    View line = ((ViewGroup) parent(view)).getChildAt(0);
                    if (line != view && line.getHeight() < 3f * d(view) && line.getAlpha() != 0f) line.setAlpha(0f);
                }
                return;
            case "yq3":
                InkCard.chosen(view);
                return;
            case "vfx":
                if (under(view, "u5x", 14)) watch.follow(view, list -> InkRise.list(list, InkRise.POP));
                return;
            case "t3_":
                watch.follow(view, list -> InkRise.list(list, InkRise.POP));
                if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) head(((ViewGroup) view).getChildAt(i), 21f);
                return;
            case "fe4":
                InkCard.add(view);
                return;
            case "tix":
                InkCard.drawer(view);
                watch.follow(view, list -> {
                    if (InkCard.seen(list)) InkRise.list(list, InkRise.RISE);
                    else InkRise.forget(list);
                });
                return;
            case "e0w":
                if (under(view, "tix", 8)) InkCard.row(view);
                return;
            case "qhi":
                air(view, 21f);
                deep(view);
                watch.follow(view, list -> InkRise.list(list, InkRise.RISE));
                return;
            case "n6k":
                pill(view, Ink.hush(), 26f);
                return;
            case "bxp":
                pill(view, Ink.rim(), 6f);
                if (view.getTranslationX() == 0f) view.setTranslationX(7f * d(view));
                return;
            case "q_s":
                if (view instanceof ViewGroup && ((ViewGroup) view).getChildAt(0) instanceof ViewGroup) InkTab.wear((ViewGroup) ((ViewGroup) view).getChildAt(0), false, 20f, 33f, surface());
                return;
            case "zmq":
                if (view instanceof ViewGroup && ((ViewGroup) view).getChildAt(0) instanceof ViewGroup) InkTab.wear((ViewGroup) ((ViewGroup) view).getChildAt(0), true, 0f, 33f, surface());
                return;
            case "bzh":
                InkFace.cover(view);
                return;
            case "ti2":
                InkFace.head(view);
                return;
            case "tkf":
                InkFace.parts(view);
                return;
            case "ih7":
                watch.follow(view, list -> { InkCard.grid(list); InkRise.list(list, InkRise.SLIDE); });
                return;
            case "b7u":
                InkStage.host(view);
                return;
            case "hau":
                pill(view, Ink.hush(), 24f);
                return;
            case "v6h":
                InkStage.tools(view);
                return;
            case "u7c":
            case "xkg":
            case "xru":
                InkStage.goal(view);
                return;
            case "wrap_bg_container":
                InkStage.words(view);
                return;
            case "feq":
                InkStage.camera(view);
                return;
            case "e8_":
                bareInside(view);
                InkStage.music(view);
                return;
            case "xmx":
                InkStage.modes(view);
                return;
            default:
        }
    }

    static void bareInside(View panel) {
        if (!(panel instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) panel;
        int kept = id(panel, "lc7");
        for (int i = 0; i < group.getChildCount(); i++) if (kept == 0 || group.getChildAt(i).getId() != kept) bare(group.getChildAt(i), panel.getWidth(), 7);
    }

    private static void shelf(View over) {
        if (over == null) return;
        android.content.res.ColorStateList now = over.getBackgroundTintList();
        if (now == null || now.getDefaultColor() != surface()) over.setBackgroundTintList(android.content.res.ColorStateList.valueOf(surface()));
    }

    private static void swell(View panel) {
        if (panel.getBackground() instanceof Swell) return;
        open(panel, 4);
        Swell made = new Swell(panel);
        panel.setBackground(made);
        SWELLS.add(made, panel);
        made.arrive();
    }

    private static final java.util.IdentityHashMap<Class<?>, Boolean> CHATS = new java.util.IdentityHashMap<>();

    private static boolean chat(View view) {
        Boolean known = CHATS.get(view.getClass());
        if (known == null) CHATS.put(view.getClass(), known = view.getClass().getSimpleName().startsWith("MultiSelect"));
        return known;
    }

    private static boolean row(View child, int first) {
        int id = child.getId();
        if (id != 0 && id != View.NO_ID && id == first || chat(child)) return true;
        return child instanceof LinearLayout && ((ViewGroup) child).getChildCount() > 0 && chat(((ViewGroup) child).getChildAt(0));
    }

    private static void runs(ViewGroup list) {
        int count = list.getChildCount();
        if (count == 0) return;
        int item = id(list, "qhm"), time = id(list, "tv_time_head");
        View before = null;
        boolean was = false;
        for (int i = 0; i < count; i++) {
            View child = list.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getHeight() <= 1) continue;
            boolean mine = row(child, item) && (time == 0 || child.findViewById(time) == null);
            if (mine) {
                View face = child;
                Row back = InkPress.real(face) instanceof Row ? (Row) InkPress.real(face) : null;
                if (back == null) {
                    if (child instanceof ViewGroup && !chat(child))
                        for (int k = 0; k < ((ViewGroup) child).getChildCount(); k++) {
                            View inner = ((ViewGroup) child).getChildAt(k);
                            if (inner.getBackground() != null && plain(inner.getBackground())) inner.setBackground(null);
                        }
                    back = new Row(face);
                    face.setBackground(back);
                }
                back.set(was ? 0 : before == null && list.canScrollVertically(-1) ? 0 : 1, -1);
                if (child instanceof LinearLayout && ((ViewGroup) child).getChildCount() > 0) {
                    View inner = ((ViewGroup) child).getChildAt(0);
                    if (inner.getBackground() != null && plain(inner.getBackground())) inner.setBackground(null);
                }
            } else {
                if (InkPress.real(child) instanceof Row) child.setBackground(null);
                if (was && before != null && InkPress.real(before) instanceof Row) ((Row) InkPress.real(before)).set(-1, 1);
            }
            if (was && mine && before != null && InkPress.real(before) instanceof Row) ((Row) InkPress.real(before)).set(-1, 0);
            before = child;
            was = mine;
        }
        if (was && InkPress.real(before) instanceof Row) ((Row) InkPress.real(before)).set(-1, list.canScrollVertically(1) ? 0 : 1);
    }

    abstract static class Shape extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final WeakReference<View> host;
        final float d;

        Shape(View host, int colour) {
            this.host = new WeakReference<>(host);
            this.d = host == null ? 1f : host.getResources().getDisplayMetrics().density;
            paint.setColor(colour);
        }

        float ledge() { return Float.NaN; }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static final class Pill extends Shape {
        @Override float ledge() { return getBounds().width() > 120f * d && getBounds().height() > 30f * d ? 0f : Float.NaN; }

        private final float radius;

        Pill(int colour, float radius) {
            super(null, colour);
            this.radius = radius;
        }

        private Paint hair;

        void hair(float d) {
            hair = new Paint(Paint.ANTI_ALIAS_FLAG);
            hair.setStyle(Paint.Style.STROKE);
            hair.setStrokeWidth(1.6f * d);
            hair.setColor(Ink.wire());
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float r = Math.min(radius, b.height() / 2f);
            canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, r, r, paint);
            if (hair != null) canvas.drawRoundRect(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f, r, r, hair);
        }
    }

    static final class Swell extends Shape implements InkWeather.Cloud {
        private final Ink.Spring aim = new Ink.Spring(.5f, 210f, 19f), lift = new Ink.Spring(0f, 170f, 9f), bulge = new Ink.Spring(22f, 150f, 9f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                aim.step(dt);
                lift.step(dt);
                bulge.step(dt);
                lean.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && (!lean.still(.0012f) || !aim.still(.002f) || !lift.still(.1f) || !bulge.still(.1f));
            }
        };

        private final Ink.Spring lean = new Ink.Spring(0f, 46f, 5.2f);

        Swell(View host) {
            super(host, surface());
            lean.x = lean.to = InkWeather.now() * .19f;
            InkWeather.add(this, host);
        }

        @Override public boolean seen() {
            View view = host.get();
            return view != null && view.isAttachedToWindow() && view.isShown() && view.getWidth() > 0;
        }

        @Override public void lean(float x, float kick) {
            lean.to = x * .19f;
            if (kick != 0f) bulge.v -= kick * 150f;
            loop.wake();
        }

        @Override public boolean drip() { return false; }

        void arrive() {
            View view = host.get();
            if (view == null || !Motion.enabled(view.getContext())) return;
            bulge.x = 6f;
            bulge.v = 330f;
            loop.wake();
        }

        void touch(float rawX, float rawY, boolean down, boolean up) {
            View view = host.get();
            if (view == null || !view.isShown() || view.getWidth() == 0 || !Motion.enabled(view.getContext())) return;
            int[] at = new int[2];
            view.getLocationOnScreen(at);
            if (up || rawY < at[1] - 60f * d) {
                aim.to = .5f;
                lift.to = 0f;
            } else {
                aim.to = Ink.clamp((rawX - at[0]) / view.getWidth(), .12f, .88f);
                float near = 1f - Ink.clamp((rawY - at[1]) / Math.max(1f, view.getHeight()), 0f, 1f);
                lift.to = Ink.mix(3f, 14f, near);
                if (down) lift.v += Ink.mix(30f, 130f, near);
            }
            loop.wake();
        }

        private final int[] spot = new int[2];
        private int before = Integer.MIN_VALUE;

        void check() {
            View view = host.get();
            if (view == null || !view.isAttachedToWindow() || !view.isShown()) return;
            view.getLocationOnScreen(spot);
            int moved = before == Integer.MIN_VALUE ? 0 : spot[1] - before;
            before = spot[1];
            if (moved == 0 || Math.abs(moved) > 400f * d || !Motion.enabled(view.getContext())) return;
            bulge.v = Ink.clamp(bulge.v - moved / d * 1.4f, -240f, 260f);
            loop.wake();
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            canvas.save();
            canvas.translate(b.left, b.top);
            Ink.dome(path, b.width(), b.height() + 80f * d, -8f * d, 28f * d, (bulge.x + lift.x) * d, b.width() * Ink.clamp(aim.x + lean.x, .1f, .9f));
            canvas.drawPath(path, paint);
            canvas.restore();
        }
    }

    private static final class Crown extends Shape {
        private final int[] at = new int[2];
        private final InkTide tide;
        private int colour;
        private WeakReference<View> face = new WeakReference<>(null);
        private final Rect round = new Rect();

        void hang(View view) {
            View bar = host.get();
            if (view == null || bar == null || view.getWidth() == 0 || !(bar instanceof ViewGroup)) return;
            if (face.get() != view) {
                face = new WeakReference<>(view);
                open(view, 7);
            }
            round.set(0, 0, view.getWidth(), view.getHeight());
            try { ((ViewGroup) bar).offsetDescendantRectToMyCoords(view, round); } catch (IllegalArgumentException gone) { return; }
            float to = bar.getHeight() + 4f * d - round.exactCenterY();
            if (Math.abs(view.getTranslationY() - to) < .5f && view.getScaleX() == 1.2f) return;
            view.setTranslationY(to);
            view.setScaleX(1.2f);
            view.setScaleY(1.2f);
            invalidateSelf();
        }

        private float wave(float w, float side, float depth, float peak, float x) {
            float c = Ink.clamp(peak, w * .12f, w * .88f), rest = w - c, low = side + depth, from = 0f, to = 1f;
            boolean right = x > c;
            for (int i = 0; i < 18; i++) {
                float m = (from + to) / 2f, u = 1f - m;
                float at = right ? u * u * u * w + 3f * u * u * m * (w - rest * .37f) + 3f * u * m * m * (w - rest * .5f) + m * m * m * c
                        : 3f * u * u * m * c * .37f + 3f * u * m * m * c * .5f + m * m * m * c;
                if (right ? at > x : at < x) from = m;
                else to = m;
            }
            float u = 1f - from;
            return u * u * u * side + 3f * u * u * from * side + 3f * u * from * from * low + from * from * from * low;
        }

        private void drop(Canvas canvas, View view, float w, float up, float side, float depth) {
            float cx = round.exactCenterX(), cy = up + round.exactCenterY() + view.getTranslationY(), q = view.getWidth() * .5f * view.getScaleX() + 3.5f * d, out = 13f * d;
            float x1 = cx - q - out, x2 = cx + q + out, y1 = wave(w, side, depth, tide.at() * w, x1), y2 = wave(w, side, depth, tide.at() * w, x2);
            canvas.drawCircle(cx, cy, q, paint);
            path.reset();
            path.moveTo(x1, y1 - 1f * d);
            path.cubicTo(cx - q - 3f * d, y1 - .5f * d, cx - q, y1 + 3f * d, cx - q * .98f, Math.max(cy, y1 + 5f * d));
            path.lineTo(cx + q * .98f, Math.max(cy, y2 + 5f * d));
            path.cubicTo(cx + q, y2 + 3f * d, cx + q + 3f * d, y2 - .5f * d, x2, y2 - 1f * d);
            path.lineTo(x2, y2 - 12f * d);
            path.lineTo(x1, y1 - 12f * d);
            path.close();
            canvas.drawPath(path, paint);
        }

        Crown(View host) {
            super(host, surface());
            tide = new InkTide(host, .5f, true, this);
            tide.arrive();
        }

        @Override public void draw(Canvas canvas) {
            View view = host.get();
            Rect b = getBounds();
            if (view == null || b.isEmpty()) return;
            view.getLocationInWindow(at);
            float up = Math.max(0, at[1]), w = b.width(), side = up + b.height() - 3f * d, depth = 21f * d + tide.out();
            tide.edge = b.height() + 8f * d;
            canvas.save();
            canvas.translate(b.left, b.top - up);
            Ink.belly(path, w, side + depth, depth, tide.at() * w);
            paint.setColor(colour == 0 ? surface() : colour);
            canvas.drawPath(path, paint);
            View one = face.get();
            if (one != null && one.isShown()) drop(canvas, one, w, up, side, depth);
            tide.rain(canvas, paint, tide.at() * w, side + depth, colour == 0 ? surface() : colour, up);
            canvas.restore();
        }
    }

    private static final class Row extends Shape {
        private boolean head, tail, down;
        private final float[] radii = new float[8];

        Row(View host) { super(host, surface()); }

        @Override float ledge() { return head ? 0f : Float.NaN; }

        void set(int first, int last) {
            boolean top = first < 0 ? head : first == 1, foot = last < 0 ? tail : last == 1;
            if (top == head && foot == tail) return;
            head = top;
            tail = foot;
            invalidateSelf();
        }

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
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float side = 9f * d, big = 34f * d, small = 20f * d;
            radii[0] = radii[1] = radii[2] = radii[3] = head ? small : 0f;
            radii[4] = radii[5] = radii[6] = radii[7] = tail ? big : 0f;
            path.reset();
            path.addRoundRect(b.left + side, b.top - (head ? 0f : 1f), b.right - side, b.bottom + (tail ? 0f : 1f), radii, Path.Direction.CW);
            paint.setColor(surface());
            canvas.drawPath(path, paint);
            if (!down) return;
            paint.setColor(Ink.hush());
            canvas.drawRoundRect(b.left + side + 6f * d, b.top + 3f * d, b.right - side - 6f * d, b.bottom - 3f * d, 24f * d, 24f * d, paint);
        }
    }
}
