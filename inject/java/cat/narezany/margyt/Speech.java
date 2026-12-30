package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.ImageView;

import com.ss.android.ugc.aweme.models.MessageBubbleStyle;

import org.json.JSONObject;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class Speech {
    private Speech() {}

    private static final String FALLBACK = "bubble_fallback", GROUP = "margy";
    private static final String[] IDS = {"7700310000000000001", "7700310000000000002", "7700310000000000003", "7700310000000000004", "7700310000000000005", "7700310000000000006"};
    static final String[] CODES = {"oil", "cat", "blot", "vice", "ink", "glass"};
    private static final String[] INK = {"#FFEEF6EE", "#FF2B1503", "#FFF4F0FF", "#FFFFFFFF", "#FF15110A", "#FFFFFFFF"};
    private static final float SIDE = 14f, ABOVE = 9f;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final MessageBubbleStyle[] STYLES = new MessageBubbleStyle[IDS.length];

    private static volatile Map<String, String> worn = new HashMap<>();
    private static volatile String ownChoice, ownUid;
    private static volatile long ownUntil;
    private static volatile Object shelf, helper;

    static String name(int kind) {
        switch (kind) {
            case 0: return Local.of("Нефть");
            case 1: return Local.of("Тилкайо");
            case 2: return Local.of("Клякса");
            case 3: return Local.of("Вайс-Сити");
            case 4: return Local.of("Чернила");
            default: return Local.of("Стекло");
        }
    }

    static int kind(Object style) { return style instanceof MessageBubbleStyle ? kindOf(((MessageBubbleStyle) style).resourceId) : -1; }

    static int kindOf(String id) { return id == null ? -1 : Arrays.asList(IDS).indexOf(id); }

    static float[] room(int kind) {
        float[] out = SpeechArt.ROOM[kind];
        return new float[] {out[1] + ABOVE, out[0] + SIDE, out[3] + ABOVE, out[2] + SIDE};
    }

    static MessageBubbleStyle style(int kind) {
        if (kind < 0 || kind >= IDS.length) return null;
        MessageBubbleStyle known = STYLES[kind];
        if (known != null) return known;
        float[] in = room(kind), out = SpeechArt.ROOM[kind];
        MessageBubbleStyle.MessageBubbleStyleData data = new MessageBubbleStyle.MessageBubbleStyleData("margy", "margy", "margy",
                new MessageBubbleStyle.MessageBubbleStyleData.ImageSize(48f + out[0] + out[2], 38f + out[1] + out[3]),
                new MessageBubbleStyle.MessageBubbleStyleData.StretchPosition(0f, 0f, 0f, 0f), false, true,
                new MessageBubbleStyle.MessageBubbleStyleData.MessageBubbleInsetsData(in[0], in[1], in[2], in[3]), INK[kind], null, null, "", "", false);
        return STYLES[kind] = new MessageBubbleStyle(name(kind), IDS[kind], "", data, "", 0L);
    }

    static boolean on() { return !Version.LITE; }

    static void learn(JSONObject root) {
        JSONObject on = root.optJSONObject("bubbles");
        if (on == null) return;
        Map<String, String> who = new HashMap<>();
        java.util.Iterator<String> keys = on.keys();
        while (keys.hasNext()) { String uid = keys.next(); who.put(uid, on.optString(uid, "")); }
        if (ownChoice != null) {
            String said = who.get(ownUid);
            if (ownChoice.equals(said == null ? "" : said) || SystemClock.elapsedRealtime() > ownUntil) ownChoice = null;
        }
        worn = who;
    }

    static int of(String uid) {
        if (uid == null) return -1;
        String code = ownChoice != null && uid.equals(ownUid) ? ownChoice : worn.get(uid);
        return code == null || code.isEmpty() ? -1 : Arrays.asList(CODES).indexOf(code);
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, 0);
    }

    private static void wear(int kind) {
        String code = kind < 0 ? "" : CODES[kind], uid = Account.id();
        if (uid == null || kind < 0 && of(uid) < 0) return;
        ownUid = uid;
        ownChoice = code;
        ownUntil = SystemClock.elapsedRealtime() + 5 * 60 * 1000L;
        send(code, uid, 0);
    }

    private static void send(String code, String uid, int tries) {
        String token = Mine.token();
        if (token.length() == 0) { unproved(); return; }
        Net.away("bubble", () -> {
            try {
                Net.Said said = Net.talk(Badges.SERVER + "/bubble", new JSONObject().put("uid", uid).put("token", token).put("bubble", code).toString());
                if (said.code == 429 && tries < 5) {
                    int wait = new JSONObject(said.body).optInt("wait", 5);
                    MAIN.postDelayed(() -> { if (code.equals(ownChoice)) send(code, uid, tries + 1); }, (wait + 1) * 1000L);
                } else if (said.ok()) Badges.refresh();
                else if (Mine.asksForProof(said)) MAIN.post(Speech::unproved);
                else Diary.note("bubble: " + said.code);
            } catch (Throwable error) {
                Diary.note("bubble: " + error);
            }
        });
    }

    private static void unproved() {
        if (ownChoice != null && !ownChoice.isEmpty()) Screen.say(Local.of("Пока этот пузырь видишь только ты. Подтверди аккаунт в настройках MargyT, и его увидят другие."));
    }

    private static Object wrapped(Object from, String face, InvocationHandler how) throws Exception {
        Class<?> type = Class.forName(face, false, from.getClass().getClassLoader());
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, how);
    }

    private static Object pass(Object to, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(to, args);
        } catch (InvocationTargetException wrong) {
            throw wrong.getTargetException();
        }
    }

    private static final Object[][] KEPT = new Object[3][];

    private static Object kept(int which, Object from, String face, Made made) {
        if (from == null || !on() || Proxy.isProxyClass(from.getClass())) return from;
        Object[] had = KEPT[which];
        if (had != null && had[0] == from) return had[1];
        try {
            Object out = wrapped(from, face, made.of(from));
            KEPT[which] = new Object[] {from, out};
            return out;
        } catch (Throwable error) {
            Diary.note("bubbles: " + error);
            return from;
        }
    }

    private interface Made { InvocationHandler of(Object from); }

    public static Object shelf(Object from) {
        shelf = from;
        return kept(0, from, "com.ss.android.ugc.aweme.utils.IChatCustomizeResourceHelper", to -> (self, method, args) -> {
            String name = method.getName();
            if (args != null && args.length > 0) {
                if (name.equals("getBubbleStyleForMessage")) {
                    MessageBubbleStyle own = spoken(args[0]);
                    if (own != null) return own;
                } else if (args[0] instanceof String) {
                    int kind = kindOf((String) args[0]);
                    if (kind >= 0 && name.equals("getLoadedBubbleStyle")) return style(kind);
                    if (kind >= 0 && name.equals("isBubbleStyleSettable")) return true;
                    if (name.equals("getCategoryFromId") && GROUP.equals(args[0])) return group();
                }
            } else if (name.equals("getBubbleStyles")) {
                Object theirs = pass(to, method, args);
                return theirs instanceof Map ? new Both((Map<?, ?>) theirs) : theirs;
            } else if (name.equals("getCategories")) {
                List<Object> all = new ArrayList<>();
                Object own = group();
                if (own != null) all.add(own);
                Object theirs = pass(to, method, args);
                if (theirs instanceof List) all.addAll((List<?>) theirs);
                return all;
            }
            return pass(to, method, args);
        });
    }

    private static final class Both extends java.util.concurrent.ConcurrentHashMap<Object, Object> {
        Both(Map<?, ?> theirs) { super(theirs); }

        @Override public Object get(Object id) {
            int kind = id instanceof String ? kindOf((String) id) : -1;
            return kind >= 0 ? style(kind) : super.get(id);
        }

        @Override public boolean containsKey(Object id) { return id instanceof String && kindOf((String) id) >= 0 || super.containsKey(id); }
    }

    private static Object group() {
        try {
            for (java.lang.reflect.Constructor<?> one : Class.forName("X.0knB", false, Speech.class.getClassLoader()).getConstructors())
                if (one.getParameterTypes().length == 5) return one.newInstance(GROUP, "Margy", new ArrayList<>(Arrays.asList(IDS)), 0, null);
        } catch (Throwable error) {
            Diary.note("bubble group: " + error);
        }
        return null;
    }

    static MessageBubbleStyle spoken(Object message) {
        Object ext = NativeRead.get(message, "getLocalExt");
        if (ext instanceof Map && "1".equals(((Map<?, ?>) ext).get("is_mock"))) {
            Object id = ((Map<?, ?>) ext).get("customizeId");
            return id instanceof String ? style(kindOf((String) id)) : null;
        }
        long sender = NativeRead.number(NativeRead.get(message, "getSender"));
        return sender <= 0 ? null : style(of(String.valueOf(sender)));
    }

    public static Object pictures(Object from) {
        return kept(1, from, "com.ss.android.ugc.aweme.utils.IChatCustomizeImageLoadHelper", to -> (self, method, args) -> {
            int kind = -1;
            if (args != null) for (Object one : args) kind = Math.max(kind, kind(one));
            if (kind >= 0) {
                Context context = Margy.context();
                float density = context == null ? 3f : context.getResources().getDisplayMetrics().density;
                String name = method.getName();
                if (name.equals("canSkipDefaultLoad")) return true;
                if (name.equals("getLoadedDrawable") || name.equals("getImageDrawable")) return new SpeechArt(kind, density, false);
                if (name.equals("loadPreviewImage")) {
                    ImageView into = (ImageView) args[0];
                    Drawable small = new SpeechArt(kind, density, true);
                    if (Looper.myLooper() == Looper.getMainLooper()) into.setImageDrawable(small); else MAIN.post(() -> into.setImageDrawable(small));
                    return unit();
                }
            }
            return pass(to, method, args);
        });
    }

    private static Object unit() throws Exception {
        Class<?> type = Class.forName("kotlin.Unit", false, Speech.class.getClassLoader());
        for (java.lang.reflect.Field one : type.getDeclaredFields())
            if (one.getType() == type) { one.setAccessible(true); return one.get(null); }
        return null;
    }

    public static Object helper(Object from) {
        helper = from;
        return kept(2, from, "com.ss.android.ugc.aweme.utils.IChatCustomizeHelper", to -> (self, method, args) -> {
            String name = method.getName();
            if (name.equals("getUserCurrentBubbleStyle")) {
                MessageBubbleStyle own = style(of(Account.id()));
                if (own != null) return own;
            } else if (name.equals("updateUserBubbleStyleAfterSaving")) {
                int kind = kind(args[0]);
                MAIN.post(() -> wear(kind));
                if (kind >= 0) return pass(to, method, new Object[] {loaded(fallback())});
            }
            return pass(to, method, args);
        });
    }

    private static String fallback() {
        SharedPreferences prefs = prefs();
        return prefs == null ? "" : prefs.getString(FALLBACK, "");
    }

    private static MessageBubbleStyle loaded(String id) {
        if (id == null || id.isEmpty() || shelf == null) return null;
        try {
            Object got = shelf.getClass().getMethod("getLoadedBubbleStyle", String.class).invoke(shelf, id);
            return got instanceof MessageBubbleStyle ? (MessageBubbleStyle) got : null;
        } catch (Throwable error) {
            return null;
        }
    }

    static List<MessageBubbleStyle> theirs() {
        List<MessageBubbleStyle> out = new ArrayList<>();
        if (shelf == null) return out;
        try {
            Object ids = shelf.getClass().getMethod("getSettableBubbleStyleResourceIds").invoke(shelf);
            long now = System.currentTimeMillis() / 1000L;
            if (ids instanceof Iterable) for (Object id : (Iterable<?>) ids) {
                MessageBubbleStyle one = loaded(String.valueOf(id));
                if (one == null || one.data == null || one.data.isLockedWheeBubble) continue;
                if (one.data.startDate != null && one.data.startDate > now || one.data.endDate != null && one.data.endDate < now) continue;
                out.add(one);
            }
        } catch (Throwable error) {
            Diary.note("bubble list: " + error);
        }
        return out;
    }

    private static String current() {
        String kept = fallback();
        if (!kept.isEmpty() && loaded(kept) != null) return kept;
        try {
            Object now = helper == null ? null : helper.getClass().getMethod("getUserCurrentBubbleStyle").invoke(helper);
            return now instanceof MessageBubbleStyle ? ((MessageBubbleStyle) now).resourceId : "";
        } catch (Throwable error) {
            return "";
        }
    }

    public static void sending(Object settings) {
        java.lang.reflect.Field field;
        try {
            if (settings == null || !on()) return;
            field = settings.getClass().getField("chatBubbleId");
            Object id = field.get(settings);
            if (id == null || kindOf(String.valueOf(id)) < 0) return;
        } catch (Throwable error) {
            Diary.note("bubble settings: " + error);
            return;
        }
        String picked = Looper.myLooper() == Looper.getMainLooper() ? current() : asked();
        if (picked == null) throw new IllegalStateException("the spare bubble was not chosen");
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putString(FALLBACK, picked).apply();
        try {
            field.set(settings, picked.isEmpty() ? 0L : Long.parseLong(picked));
        } catch (Throwable error) {
            throw new IllegalStateException("bubble id: " + error);
        }
    }

    private static String asked() {
        final CountDownLatch wait = new CountDownLatch(1);
        final String[] said = new String[1];
        MAIN.post(() -> {
            Activity activity = Watch.here();
            if (activity == null || activity.isFinishing()) { said[0] = current(); wait.countDown(); return; }
            try {
                SpeechSpare.show(activity, theirs(), current(), picked -> { said[0] = picked; wait.countDown(); });
            } catch (Throwable error) {
                Diary.note("spare bubble: " + error);
                said[0] = current();
                wait.countDown();
            }
        });
        try {
            wait.await(5, TimeUnit.MINUTES);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
        return said[0];
    }
}
