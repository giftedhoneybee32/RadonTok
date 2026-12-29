package cat.narezany.margyt;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class Presents {
    private Presents() {}

    static final class Kind {
        String id, title, image, colour;
        int total;
        boolean collectible = true;

        String picture() {
            return image == null || image.isEmpty() ? null : Badges.SERVER + "/icon/" + image;
        }
    }

    static final class One {
        long id;
        String kind, from, origin, caption, backdrop, pattern, fromName, fromHandle, fromAvatar;
        String owner;
        int num, owners;
        long got;
        boolean pinned, worn, hidden, plain, anon;

        boolean collectible() {
            if (plain) return false;
            Kind known = kind(kind);
            return known == null || known.collectible;
        }

        boolean upgraded() {
            return backdrop != null && !backdrop.isEmpty();
        }

        String shown() {
            Kind known = kind(kind);
            if (known != null && known.total > 0 && num > known.total) return known.total + "+" + (num - known.total);
            return String.valueOf(num);
        }
    }

    static final class Person {
        String uid, username, nickname, avatar;
    }

    static One read(JSONObject one) {
        One present = new One();
        present.id = one.optLong("id");
        present.kind = one.optString("kind");
        present.num = one.optInt("num");
        present.got = one.optLong("got");
        present.from = one.optString("from");
        present.origin = one.optString("origin");
        present.caption = one.optString("caption");
        present.backdrop = one.optString("backdrop");
        present.pattern = one.optString("pattern");
        present.owners = one.optInt("owners");
        present.pinned = one.optBoolean("pinned");
        present.worn = one.optBoolean("worn");
        present.hidden = one.optBoolean("hidden");
        present.plain = !one.optBoolean("collectible", true);
        present.anon = one.optBoolean("anon");
        present.owner = one.optString("owner", null);
        JSONObject face = one.optJSONObject("from_face");
        if (face != null) {
            present.fromName = face.optString("name");
            present.fromHandle = face.optString("handle");
            present.fromAvatar = face.optString("avatar");
        }
        return present;
    }

    static final class Look {
        String id, name;
        int top, bottom;
        double chance;
    }

    private static volatile Map<String, Look> backdrops = new ConcurrentHashMap<>();
    private static volatile Map<String, Look> patterns = new ConcurrentHashMap<>();

    static Look backdrop(String id) {
        return id == null ? null : backdrops.get(id);
    }

    static Look pattern(String id) {
        return id == null ? null : patterns.get(id);
    }

    interface Got<T> {
        void got(T value, String trouble);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile Map<String, Kind> kinds = new ConcurrentHashMap<>();
    private static volatile long kindsAt;
    private static final Map<String, List<One>> owned = new ConcurrentHashMap<>();
    private static final Map<String, Long> ownedAt = new ConcurrentHashMap<>();

    static Kind kind(String id) {
        return kinds.get(id);
    }

    private static String localised(JSONObject one, String field) {
        String language = Locale.getDefault().getLanguage();
        String own = one.optString(field + "_" + language, "");
        if (own.length() > 0) return own;
        if (!"en".equals(language)) {
            String ru = one.optString(field + "_ru", "");
            if (ru.length() > 0 && ("ru".equals(language) || "be".equals(language) || "uk".equals(language))) return ru;
        }
        String plain = one.optString(field, "");
        return plain.length() > 0 ? plain : one.optString(field + "_ru", "");
    }

    static void loadKinds(boolean force, final Runnable then) {
        if (!force && !kinds.isEmpty() && System.currentTimeMillis() - kindsAt < 5 * 60000L) {
            if (then != null) MAIN.post(then);
            return;
        }
        Net.away("presents kinds", () -> {
            try {
                String said = Net.text(Badges.SERVER + "/presents/kinds");
                if (said != null) {
                    JSONArray list = new JSONObject(said).optJSONArray("kinds");
                    Map<String, Kind> made = new ConcurrentHashMap<>();
                    for (int i = 0; list != null && i < list.length(); i++) {
                        JSONObject one = list.optJSONObject(i);
                        if (one == null) continue;
                        Kind kind = new Kind();
                        kind.id = one.optString("id");
                        kind.title = localised(one, "title");
                        if (kind.title.isEmpty()) kind.title = kind.id;
                        kind.image = one.optString("image");
                        kind.colour = one.optString("colour");
                        kind.total = one.optInt("total");
                        kind.collectible = one.optBoolean("collectible", true);
                        made.put(kind.id, kind);
                    }
                    kinds = made;
                    kindsAt = System.currentTimeMillis();
                    JSONObject looks = new JSONObject(said).optJSONObject("looks");
                    if (looks != null) {
                        Map<String, Look> fresh = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());
                        JSONArray drops = looks.optJSONArray("backdrops");
                        for (int i = 0; drops != null && i < drops.length(); i++) {
                            JSONObject one = drops.optJSONObject(i);
                            Look look = new Look();
                            look.id = one.optString("id");
                            look.name = one.optString("name");
                            look.top = 0xFF000000 | Integer.parseInt(one.optString("top", "888888"), 16);
                            look.bottom = 0xFF000000 | Integer.parseInt(one.optString("bottom", "444444"), 16);
                            look.chance = one.optDouble("chance");
                            fresh.put(look.id, look);
                        }
                        backdrops = fresh;
                        Map<String, Look> marks = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());
                        JSONArray pats = looks.optJSONArray("patterns");
                        for (int i = 0; pats != null && i < pats.length(); i++) {
                            JSONObject one = pats.optJSONObject(i);
                            Look look = new Look();
                            look.id = one.optString("id");
                            look.name = one.optString("name");
                            look.chance = one.optDouble("chance");
                            marks.put(look.id, look);
                        }
                        patterns = marks;
                    }
                }
            } catch (Throwable error) {
                Diary.note("presents kinds: " + error);
            }
            if (then != null) MAIN.post(then);
        });
    }

    static void load(final String uid, boolean force, final Got<List<One>> then) {
        Long at = ownedAt.get(uid);
        List<One> have = owned.get(uid);
        if (!force && have != null && at != null && System.currentTimeMillis() - at < 2 * 60000L) {
            MAIN.post(() -> then.got(have, null));
            return;
        }
        loadKinds(false, null);
        Net.away("presents of", () -> {
            List<One> out = null;
            String trouble = null;
            try {
                String said = null;
                String token = Mine.token();
                if (uid.equals(Account.id()) && !token.isEmpty()) {
                    Net.Said answer = Net.talk(Badges.SERVER + "/presents/own", new JSONObject().put("uid", uid).put("token", token).toString());
                    if (answer.ok()) said = answer.body;
                }
                if (said == null) said = Net.text(Badges.SERVER + "/presents?uid=" + uid);
                if (said == null) trouble = Local.of("Нет связи с сервером");
                else {
                    out = new ArrayList<>();
                    JSONObject root = new JSONObject(said);
                    JSONArray list = root.optJSONArray("presents");
                    for (int i = 0; list != null && i < list.length(); i++) {
                        JSONObject one = list.optJSONObject(i);
                        if (one != null) out.add(read(one));
                    }
                    owned.put(uid, out);
                    ownedAt.put(uid, System.currentTimeMillis());
                }
            } catch (Throwable error) {
                Diary.note("presents of: " + error);
                trouble = Local.of("Не получилось загрузить подарки");
            }
            final List<One> done = out;
            final String said = trouble;
            loadKinds(false, () -> then.got(done, said));
        });
    }

    static void give(final long present, final String to, final boolean anon, final Got<Boolean> then) {
        post("/presents/give", body -> body.put("present", present).put("to", to).put("anon", anon), (answer, trouble) -> {
            String uid = Account.id();
            if (uid != null) ownedAt.remove(uid);
            ownedAt.remove(to);
            then.got(answer != null, trouble);
        });
    }

    private static void changed(String... others) {
        String uid = Account.id();
        if (uid != null) ownedAt.remove(uid);
        for (String one : others) if (one != null) ownedAt.remove(one);
    }

    static void pin(final long present, final boolean on, final Got<JSONObject> then) {
        post("/presents/pin", body -> body.put("present", present).put("on", on), (answer, trouble) -> {
            changed();
            then.got(answer, trouble);
        });
    }

    static void wear(final long present, final boolean on, final Got<JSONObject> then) {
        post("/presents/wear", body -> body.put("present", present).put("on", on), (answer, trouble) -> {
            changed();
            if (answer != null) Badges.refresh();
            then.got(answer, trouble);
        });
    }

    static void hide(final long present, final boolean on, final Got<JSONObject> then) {
        post("/presents/hide", body -> body.put("present", present).put("on", on), (answer, trouble) -> {
            changed();
            if (answer != null) Badges.refresh();
            then.got(answer, trouble);
        });
    }

    static void who(final String name, final Got<Person> then) {
        Net.away("presents who", () -> {
            Person out = null;
            String trouble = null;
            try {
                String said = Net.text(Badges.SERVER + "/presents/who?name=" + java.net.URLEncoder.encode(name, "UTF-8"));
                if (said != null && said.contains("\"uid\"")) {
                    JSONObject root = new JSONObject(said);
                    out = new Person();
                    out.uid = root.optString("uid");
                    out.username = root.optString("username");
                    out.nickname = root.optString("nickname");
                    out.avatar = root.optString("avatar");
                } else trouble = Local.of("Такого аккаунта нет");
            } catch (Throwable error) {
                Diary.note("presents who: " + error);
                trouble = Local.of("Не получилось найти");
            }
            final Person done = out;
            final String words = trouble;
            MAIN.post(() -> then.got(done, words));
        });
    }

    private interface Fill {
        void fill(JSONObject body) throws Exception;
    }

    private static void post(final String path, final Fill fill, final Got<JSONObject> then) {
        final String uid = Account.id();
        final String token = Mine.token();
        if (uid == null || token.isEmpty()) {
            MAIN.post(() -> then.got(null, Mine.PROVE));
            return;
        }
        Net.away("presents post", () -> {
            JSONObject result = null;
            String trouble = Local.of("Повторите попытку позже");
            try {
                JSONObject body = new JSONObject().put("uid", uid).put("token", token);
                JSONObject face = new JSONObject();
                face.put("name", Account.profileName() == null ? "" : Account.profileName());
                face.put("handle", Account.profileHandle() == null ? "" : Account.profileHandle());
                face.put("avatar", Account.profileAvatar() == null ? "" : Account.profileAvatar());
                body.put("face", face);
                fill.fill(body);
                Net.Said said = Net.talk(Badges.SERVER + path, body.toString());
                if (said.ok()) {
                    result = new JSONObject(said.body);
                }
                else if (Mine.asksForProof(said)) trouble = Mine.PROVE;
                else if (said.code == 410) trouble = Local.of("Подарки этого вида закончились");
                else if (said.code == 409 && path.endsWith("/pin")) trouble = Local.of("Закрепить можно не больше 6 подарков");
                else if (said.code == 429) trouble = Local.of("Подожди немного и попробуй ещё раз");
                else if (said.code == 403) trouble = Local.of("Это не твоё");
                else if (said.code == 412) trouble = Local.of("Сначала улучши подарок");
                else if (said.code == 406) trouble = Local.of("Этот подарок не коллекционный");
            } catch (Throwable error) {
                Diary.note("presents " + path + ": " + error);
            }
            final JSONObject done = result;
            final String words = trouble;
            MAIN.post(() -> then.got(done, done == null ? words : null));
        });
    }

    static void trimMemory() {
        owned.clear(); ownedAt.clear();
    }
}
