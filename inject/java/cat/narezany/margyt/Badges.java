package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Roles come only from the APK. The old service still supplies frames, fonts and verdicts. */
public final class Badges {

    private Badges() {}

    public static final String SERVER = "https://margy.narez.xyz/api";

    private static final String SOURCE = SERVER + "/badges";
    private static final String FILES = SERVER + "/icon/";

    private static final long EVERY = 2 * 60 * 1000L;

    /** One badge, as the file describes it. */
    public static final class Badge {
        public final String id;
        public final String image;
        public final int colour;
        public final String title;
        public final String text;
        public final String button;
        JSONObject gift;
        int giftTop, giftBottom;

        Badge(String id, String image, int colour, String title, String text, String button) {
            this.id = id;
            this.image = image;
            this.colour = colour;
            this.title = title;
            this.text = text;
            this.button = button;
        }
    }

public static final String KEY = "badges_on";

    private static volatile Boolean cached;

    public static boolean isEnabled() {
        Boolean known = cached;
        if (known != null) return known;
        try {
            android.content.Context context = Margy.context();
            if (context == null) return true;  // on until there is somewhere to read from
            boolean on = context.getSharedPreferences(Margy.PREFS,
                    android.content.Context.MODE_PRIVATE).getBoolean(KEY, true);
            cached = on;
            return on;
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static void setEnabled(boolean enabled) {
        cached = enabled;
        try {
            android.content.Context context = Margy.context();
            if (context == null) return;
            context.getSharedPreferences(Margy.PREFS, android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY, enabled).apply();
        } catch (Throwable ignored) {
        }
    }

    private static final Map<String, Long> handles = new HashMap<>();
    private static final Map<String, Long> ids = new HashMap<>();
    private static final Map<String, String> observed = new HashMap<>();
    private static final Map<String, String> owners = new HashMap<>();
    private static final Map<Long, Roles> combinations = new HashMap<>();
    private static long beta, hunters, contributors;

    private static final class Roles {
        final Badge[] badges;
        final String marks;

        Roles(long bits) {
            badges = new Badge[Long.bitCount(bits)];
            StringBuilder result = new StringBuilder(badges.length);
            for (int i = 0; bits != 0; i++, bits &= bits - 1) {
                int index = Long.numberOfTrailingZeros(bits);
                badges[i] = numbered[index];
                result.append((char) (FIRST + index));
            }
            marks = result.toString();
        }
    }

    private static String normalize(String handle) {
        String name = handle.trim().toLowerCase(java.util.Locale.ROOT);
        return name.startsWith("@") ? name.substring(1) : name;
    }

    private static void assign(Map<String, Long> table, String key, long bit) {
        if (key.isEmpty()) return;
        Long prior = table.get(key);
        table.put(key, prior == null ? bit : prior | bit);
    }

    /**
     * The same badges by number, because a name has to carry which one it has.
     *
     * The mark left on a name is a single character, and there is nothing else
     * about it that says whose badge it is -- the view that draws it never sees
     * the account. So the character *is* the number: the first badge is
     * U+E000, the second U+E001, and the list here says which is which. They
     * are private-use codepoints, so nothing else can collide with them, and
     * the numbering only has to hold for as long as the app is running.
     */
    private static volatile Badge[] numbered = new Badge[0];

    /** What the administration says about an account: good or not, and why. */
    static final class Verdict {
        final boolean good;
        final String reason;
        Verdict(boolean good, String reason) { this.good = good; this.reason = reason; }
    }

    private static volatile Map<String, Verdict> verdicts = new HashMap<String, Verdict>();

    /** The mark the administration put on an account, or null. */
    static Verdict verdict(String uid) {
        return uid == null ? null : verdicts.get(uid);
    }

    /**
     * Where the marks sit in the private-use area -- and it moves every start.
     *
     * A mark used to be U+E000 plus the badge's number, the same on every
     * phone and every run. Which meant anybody could put that character in
     * their own name and wear somebody else's badge: the drawing code sees a
     * character, not an account.
     *
     * Two things fix that, and this is the second one. The first is that a
     * name is stripped of every private-use character before the mod adds its
     * own, so nothing typed into a name survives. This covers everywhere else
     * -- a comment, a bio, anything that is not a name: the run picks a random
     * place in the private-use area, so a character copied out of somebody's
     * screenshot is not a mark on anybody else's phone, and not on the same
     * phone tomorrow.
     */
    private static final char FIRST = pick();

    private static final int MOST = 64;

    private static char pick() {
        // U+E000..U+F8FF is the private-use area. Room for the badges and for
        // the gradients, which take the block straight after.
        int room = 0xF8FF - 0xE000 - MOST - Looks.MOST;
        return (char) (0xE000 + (int) (Math.random() * room));
    }

    /** Where the gradient marks begin, next door to the badges. */
    static char looksFirst() {
        return (char) (FIRST + MOST);
    }

    /** Anything in the private-use area, ours or not. Names are cleared of it. */
    public static boolean isPrivate(char c) {
        return c >= '\uE000' && c <= '\uF8FF';
    }

    private static volatile boolean started;

    /** The mod's own note, for anything that needs a picture and has none. */
    public static Bitmap note() {
        Bitmap known = ownNote;
        if (known != null) return known;
        try {
            byte[] png = android.util.Base64.decode(Emblem.PNG, android.util.Base64.DEFAULT);
            ownNote = BitmapFactory.decodeByteArray(png, 0, png.length);
        } catch (Throwable error) {
            Diary.note("badge: " + error);
        }
        return ownNote;
    }

    private static volatile Bitmap ownNote;

    public static Badge byId(String id) {
        for (Badge badge : numbered) {
            if (badge != null && badge.id.equals(id)) return badge;
        }
        return null;
    }

    static Badge[] all() {
        return numbered.clone();
    }

    private static void loadRoles(Context context) {
        try (java.io.InputStream in = context.getAssets().open("radontok/badges.json");
             java.io.ByteArrayOutputStream data = new java.io.ByteArrayOutputStream()) {
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) != -1) data.write(buf, 0, n);
            JSONObject config = new JSONObject(data.toString("UTF-8"));
            JSONArray roles = config.getJSONArray("badges");
            JSONArray extra = config.getJSONArray("categories");
            JSONArray community = config.getJSONArray("community");
            for (int i = 0; i < community.length(); i++) extra.put(community.getJSONObject(i));
            if (roles.length() + extra.length() > MOST) throw new IllegalArgumentException("Too many badges");
            Badge[] list = new Badge[roles.length() + extra.length()];
            for (int i = 0; i < roles.length(); i++) {
                JSONObject role = roles.getJSONObject(i);
                String handle = role.getString("handle");
                int color = "base".equals(role.getString("id")) ? 0xFF42CA98 : Skin.CYAN;
                Badge badge = new Badge(role.getString("id"), "", color,
                        "@" + handle, role.getString("text"), Text.CLOSE);
                list[i] = badge;
                JSONArray users = role.getJSONArray("users");
                if (users.length() == 0) assign(handles, normalize(handle), 1L << i);
                for (int k = 0; k < users.length(); k++) assign(ids, users.getString(k).trim(), 1L << i);
            }
            for (int i = 0; i < extra.length(); i++) {
                JSONObject group = extra.getJSONObject(i);
                String id = group.getString("id");
                int tint = "friends".equals(id) ? 0xFFA78BFA : "droped".equals(id) ? 0xFFFF8670 : 0xFFFFBF32;
                long bit = 1L << (roles.length() + i);
                if (group.has("color")) tint = android.graphics.Color.parseColor(group.getString("color"));
                if ("beta_testers".equals(id)) beta = bit;
                if ("bug_hunters".equals(id)) hunters = bit;
                if ("contributors".equals(id)) contributors = bit;
                Badge badge = new Badge(id, "", tint, "RadonTok", group.getString("text"), Text.CLOSE);
                list[roles.length() + i] = badge;
                JSONArray names = group.getJSONArray("usernames");
                JSONArray users = group.getJSONArray("userIds");
                for (int k = 0; k < names.length(); k++) assign(handles, normalize(names.getString(k)), bit);
                for (int k = 0; k < users.length(); k++) assign(ids, users.getString(k).trim(), bit);
            }
            numbered = list;
        } catch (Exception error) {
            handles.clear();
            ids.clear();
            Diary.note("RadonTok roles: " + error);
        }
    }

    // Use the unique account handle, never the editable display name.
    static synchronized void observe(String uid, String handle) {
        if (uid == null || uid.isEmpty() || handle == null || handle.isEmpty()) return;
        String name = normalize(handle);
        String old = observed.get(uid);
        if (name.equals(old)) return;
        if (old != null) {
            owners.remove(old);
            observed.remove(uid);
        }
        if (!handles.containsKey(name)) return;
        String previous = owners.put(name, uid);
        if (previous != null) observed.remove(previous);
        observed.put(uid, name);
    }

    private static synchronized Roles resolve(String uid) {
        Long stable = ids.get(uid);
        String name = observed.get(uid);
        Long fallback = name == null ? null : handles.get(name);
        if (stable == null && fallback == null) return null;
        long bits = (stable == null ? 0L : stable) | (fallback == null ? 0L : fallback);
        if ((bits & contributors) != 0) bits &= ~(hunters | beta);
        else if ((bits & hunters) != 0) bits &= ~beta;
        Roles cached = combinations.get(bits);
        if (cached == null) combinations.put(bits, cached = new Roles(bits));
        return cached;
    }

    public static Badge[] of(String uid) {
        Roles roles = resolve(uid);
        return roles == null ? null : roles.badges;
    }

    public static String marksFor(String uid) {
        Roles roles = isEnabled() ? resolve(uid) : null;
        return roles == null ? "" : roles.marks;
    }

    /** Whether a character is one of ours, without looking anything up. */
    public static boolean isMark(char c) {
        return c >= FIRST && c < FIRST + MOST;
    }

    public static Badge byMark(char c) {
        Badge[] list = numbered;
        int at = c - FIRST;
        return at >= 0 && at < list.length ? list[at] : null;
    }

    // ------------------------------------------------------------- keeping up

    /**
     * Read what is on disk, then ask the server -- now and every five minutes.
     *
     * Called from the mod's start-up hook, so the first read happens before
     * TikTok has drawn anything.
     */
    public static synchronized void start(Context context) {
        if (started) return;
        started = true;
        loadRoles(context);
        byte[] cached = Net.read(file(context));
        if (cached != null) {
            apply(cached);
        }

        final Handler handler = new Handler(Looper.getMainLooper());
        final Context application = context.getApplicationContext();
        handler.post(new Runnable() {
            @Override
            public void run() {
                // a TikTok put away keeps running for hours: nothing is fetched for a screen nobody sees
                if (Watch.here() != null) refresh(application);
                handler.postDelayed(this, EVERY);
            }
        });
    }

    /** What the server said last time, so it need not say it again. */
    private static volatile String tag;

    /** Ask the server again now, after something of ours changed there. */
    static void refresh() {
        Context context = Margy.context();
        if (context != null) refresh(context);
    }

    private static void refresh(final Context context) {
        Net.away("badges", new Runnable() {
            @Override
            public void run() {
                // The server answers 304 when nothing has changed, which is
                // most of the time -- so asking every two minutes costs a few
                // hundred bytes rather than the whole list.
                Net.Answer said = Net.fetch(SOURCE, tag);
                if (said == null || said.unchanged) return;
                tag = said.tag;
                if (said.body == null) return;
                if (apply(said.body)) {
                    Net.save(file(context), said.body);
                    told();
                }
            }
        });
    }

    /**
     * Somebody waiting to hear that the list has arrived.
     *
     * The settings screen, and nothing else: it is built from what is known at
     * the moment it opens, and on the first run after an update what is known
     * is a file cached before any of this existed. Without this the free badge
     * would be offered a minute after the screen it is offered on was drawn.
     */
    private static volatile Runnable waiting;

    public static void tell(Runnable then) {
        waiting = then;
    }

    /** The screen that asked to be told is going away: stop holding on to it. */
    public static void stopTelling(Runnable then) {
        if (waiting == then) waiting = null;
    }

    static void tellNow() {
        told();
    }

    private static void told() {
        final Runnable then = waiting;
        if (then == null) return;
        new android.os.Handler(android.os.Looper.getMainLooper()).post(then);
    }

    private static boolean apply(byte[] json) {
        try {
            JSONObject root = new JSONObject(new String(json, "UTF-8"));
            Frames.learn(root);

            Map<String, Verdict> said = new HashMap<String, Verdict>();
            JSONObject marks = root.optJSONObject("verdicts");
            if (marks != null) {
                java.util.Iterator<String> keys = marks.keys();
                while (keys.hasNext()) {
                    String uid = keys.next();
                    JSONObject one = marks.optJSONObject(uid);
                    if (one != null) said.put(uid, new Verdict(one.optBoolean("good", true), one.optString("reason", "")));
                }
            }

            verdicts = said;
            return true;
        } catch (Throwable error) {
            Diary.note("badges: unreadable, keeping the last ones -- " + error);
            return false;
        }
    }

    private static File file(Context context) {
        return new File(context.getFilesDir(), "margyt/badges.json");
    }

    // -------------------------------------------------------- their pictures

    private static final Map<String, Bitmap> pictures = new HashMap<String, Bitmap>();

    /** When each picture was last asked for, so a failure is not forever. */
    private static final Map<String, Long> asked = new HashMap<String, Long>();

    /** How long a picture that did not arrive is left alone. */
    private static final long AGAIN = 60000;

    /**
     * The picture a badge names, or null for the mod's own note.
     *
     * Answers from memory or from the cache on disk, and never waits: a
     * picture that is not here yet is fetched on a thread, and the badge draws
     * the note until the next time it is drawn.
     *
     * A fetch that fails is tried again a minute later rather than never: the
     * marker used to say "asked for" and nothing ever took it off, so one bad
     * minute of network left a badge as a note until the app was restarted.
     */
    public static Bitmap picture(final Context context, final String path) {
        if (path == null || path.length() == 0) return null;
        long now = android.os.SystemClock.elapsedRealtime();
        synchronized (pictures) {
            Bitmap known = pictures.get(path);
            if (known != null) return known;
            Long when = asked.get(path);
            if (when != null && now - when.longValue() < AGAIN) return null;
            asked.put(path, Long.valueOf(now));
        }

        final File cache = new File(context.getFilesDir(), "margyt/badges/" + name(path));
        byte[] have = Net.read(cache);
        if (have != null) {
            Bitmap drawn = remember(path, have);
            if (drawn != null) return drawn;
            // a cached file that will not decode is not a picture, and keeping
            // it meant the real one was never fetched again
            cache.delete();
        }

        Net.away("badge picture", new Runnable() {
            @Override
            public void run() {
                byte[] raw = Net.bytes(FILES + path);
                if (raw == null) return;
                Net.save(cache, raw);
                remember(path, raw);
            }
        });
        return null;
    }

    private static Bitmap remember(String path, byte[] raw) {
        try {
            Bitmap bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (bitmap == null) return null;
            // trimmed the way the mod's own note is trimmed. A badge is drawn
            // into a box the height of the line it sits in, so a picture with
            // empty margin around it comes out smaller than one without --
            // which is why the server's badges looked shrunken beside it.
            // spelled out, because `Badge` inside this class means the one
            // nested in it rather than the class that draws them
            bitmap = cat.narezany.margyt.Badge.crop(bitmap);
            synchronized (pictures) {
                pictures.put(path, bitmap);
            }
            return bitmap;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** A file name that is a path's, without being a path. */
    private static String name(String path) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            out.append(Character.isLetterOrDigit(c) || c == '.' ? c : '_');
        }
        String cleaned = out.toString();
        // "." and ".." are not names, they are places
        return cleaned.replace("..", "__");
    }

    static void trimMemory() {
        synchronized (pictures) { pictures.clear(); }
    }
}
