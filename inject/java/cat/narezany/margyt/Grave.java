package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.lang.ref.Reference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

final class Grave {
    static final String[] PLOTS = {
            "Accent", "AdText", "AdWords", "Ambient", "AppLock", "AppearanceColors", "Avariyka", "AvatarShape", "BottomChrome", "BurnEye", "Calm",
            "ChatFolders", "ChatM3", "ChessRoom", "CoinsScreen", "CommentSend", "CommentStyle", "CrashConsent", "DateOverlay", "Dates", "Design",
            "Dim", "DownloadChoice", "Face", "Feed", "FeedRail", "FeedScroll", "Fonts", "Frames", "FriendAvatars", "Ghost", "GlassBackdrop",
            "GlassVideo", "Glyphs", "InboxClean", "InboxMd3", "InkAsk", "InkCard", "InkFace", "InkFeed", "InkFront", "InkIsland", "InkMenu",
            "InkPress", "InkRise", "InkSet", "InkStage", "InkTok", "InkVolume", "LikeCake", "LikeColors", "LiveGlass", "Mailbox", "MaterialSlop",
            "Md3", "MotionBlur", "MotionCues", "MusicTab", "NativeRepostVisual", "NavBar", "NoFeed", "NotInterested", "OfflineComments", "Oilify", "OwnLike",
            "PlayerTools", "Popup", "ProfileGrid", "ProfileLayout", "ProfileMd3", "ProfileVerdict", "Repost", "Rubble", "Screen", "Seekbar",
            "ShareFolders", "Shot", "Sliced", "SponsorBlock", "StoryLikes", "TabBadges", "Themes", "TilcayoRun", "TouchHook", "Tutorial", "UiMotion",
            "ViceGradient", "VideoActions", "VideoOpenTransition", "VideoResume", "ViewEditor", "Watch", "WavySeek"};

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final HashMap<Class<?>, Field[]> INSIDE = new HashMap<>();
    private static Method loaded;
    static int buried;

    private Grave() {}

    static void bury(Activity dead) {
        if (dead == null || Version.LITE) return;
        View root = dead.getWindow() == null ? null : dead.getWindow().peekDecorView();
        for (long wait : new long[]{700L, 5000L}) MAIN.postDelayed(() -> dig(dead, root, 0), wait);
    }

    private static void dig(Activity dead, View root, int from) {
        long until = System.nanoTime() + 2_000_000L;
        int at = from;
        while (at < PLOTS.length && System.nanoTime() < until) {
            try { plot(PLOTS[at], dead, root); } catch (Throwable error) { Diary.detail("grave " + PLOTS[at] + ": " + error); }
            at++;
        }
        final int next = at;
        if (next < PLOTS.length) MAIN.postDelayed(() -> dig(dead, root, next), 12L);
    }

    private static void plot(String name, Activity dead, View root) throws Exception {
        String full = "cat.narezany.margyt." + name;
        ClassLoader loader = Grave.class.getClassLoader();
        if (loaded == null) {
            loaded = ClassLoader.class.getDeclaredMethod("findLoadedClass", String.class);
            loaded.setAccessible(true);
        }
        if (loaded.invoke(loader, full) == null) return;
        for (Field field : Class.forName(full, true, loader).getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) continue;
            Class<?> type = field.getType();
            boolean one = Reference.class.isAssignableFrom(type), many = Collection.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type);
            if (!one && !many) continue;
            field.setAccessible(true);
            Object held = field.get(null);
            if (held == null) continue;
            if (one) { if (belongs(((Reference<?>) held).get(), dead, root, 0)) { ((Reference<?>) held).clear(); buried++; } }
            else synchronized (held) { clean(held, dead, root); }
        }
    }

    static void clean(Object held, Activity dead, View root) {
        if (held instanceof Map) {
            for (Iterator<? extends Map.Entry<?, ?>> it = ((Map<?, ?>) held).entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<?, ?> one = it.next();
                if (belongs(one.getKey(), dead, root, 0) || belongs(one.getValue(), dead, root, 0)) { it.remove(); buried++; }
            }
            return;
        }
        for (Iterator<?> it = ((Collection<?>) held).iterator(); it.hasNext(); ) if (belongs(it.next(), dead, root, 0)) { it.remove(); buried++; }
    }

    static boolean belongs(Object one, Activity dead, View root, int depth) {
        if (one == null || depth > 2) return false;
        if (one == dead || one == root) return true;
        if (one instanceof Reference) return belongs(((Reference<?>) one).get(), dead, root, depth);
        if (one instanceof View) return Ink.activity(((View) one).getContext()) == dead || root != null && ((View) one).getRootView() == root;
        if (one instanceof Dialog) return Ink.activity(((Dialog) one).getContext()) == dead;
        if (!one.getClass().getName().startsWith("cat.narezany.margyt.")) return false;
        for (Field field : inside(one.getClass())) try { if (belongs(field.get(one), dead, root, depth + 1)) return true; } catch (IllegalAccessException closed) { return false; }
        return false;
    }

    private static Field[] inside(Class<?> of) {
        Field[] known = INSIDE.get(of);
        if (known != null) return known;
        ArrayList<Field> out = new ArrayList<>();
        for (Class<?> c = of; c != null && c.getName().startsWith("cat.narezany.margyt."); c = c.getSuperclass()) for (Field field : c.getDeclaredFields()) {
            Class<?> type = field.getType();
            if (Modifier.isStatic(field.getModifiers()) || !(View.class.isAssignableFrom(type) || Reference.class.isAssignableFrom(type) || Activity.class.isAssignableFrom(type) || Dialog.class.isAssignableFrom(type))) continue;
            field.setAccessible(true);
            out.add(field);
        }
        INSIDE.put(of, known = out.toArray(new Field[0]));
        return known;
    }
}
