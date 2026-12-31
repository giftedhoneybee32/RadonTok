package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class Tongue {
    private Tongue() {}

    static final String SITE = "https://id.narez.xyz";
    static final int STRINGS = 0x7F110000;
    private static final String PACKS = "tongue_packs", ON = "tongue_on", FALLS = "tongue_falls", ASKED = "tongue_asked";
    private static final String[] FORMS = {"zero", "one", "two", "few", "many", "other"};
    private static final long EVERY = 6L * 3600L * 1000L, EARLY = 15000L;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long BORN = System.currentTimeMillis();

    interface Found { void done(Pack pack, String trouble); }

    interface Said { void done(String trouble); }

    static final class Pack {
        String slug = "", name = "", about = "", author = "", icon = "";
        int rev;
        String[] codes = {}, names = {};

        static Pack of(JSONObject from) {
            Pack one = new Pack();
            one.slug = from.optString("slug");
            one.name = from.optString("name");
            one.about = from.optString("about");
            one.icon = from.optString("icon");
            one.rev = from.optInt("rev");
            JSONObject owner = from.optJSONObject("owner");
            one.author = owner == null ? from.optString("author") : owner.optString("display_name");
            JSONArray list = from.optJSONArray("targets");
            int count = list == null ? 0 : list.length();
            one.codes = new String[count];
            one.names = new String[count];
            for (int i = 0; i < count; i++) {
                JSONObject target = list.optJSONObject(i);
                one.codes[i] = target == null ? "" : target.optString("code");
                one.names[i] = target == null ? "" : target.optString("ru");
            }
            return one;
        }

        JSONObject json() throws Exception {
            JSONArray list = new JSONArray();
            for (int i = 0; i < codes.length; i++) list.put(new JSONObject().put("code", codes[i]).put("ru", names[i]));
            return new JSONObject().put("slug", slug).put("name", name).put("about", about).put("icon", icon).put("rev", rev)
                    .put("author", author).put("targets", list);
        }

        String fits(Locale locale) { return match(codes, locale); }

        String forWhom() {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < codes.length; i++) {
                if (i > 0) out.append(", ");
                String word = spoken(codes[i], names[i]);
                out.append(i == 0 || word.isEmpty() ? word : word.substring(0, 1).toLowerCase(Locale.ROOT) + word.substring(1));
            }
            return out.toString();
        }
    }

    static final class Book {
        private final byte[] raw;
        private final int[] where;
        private final CharSequence[] said;
        private final HashMap<Integer, Integer> many = new HashMap<>();
        private final int body;
        private final Object rules;
        final Map<String, String> own;
        final int count;

        Book(byte[] raw, Locale locale) {
            this.raw = raw;
            ByteBuffer in = ByteBuffer.wrap(raw);
            if (in.getInt() != 0x4D4C4E47 || in.get() != 1) throw new IllegalArgumentException("not a language");
            count = in.getInt();
            int plurals = in.getInt();
            if (count < 0 || plurals < 0 || count > 200000 || plurals > 20000) throw new IllegalArgumentException("language size");
            int[] ids = ints(in, count), at = ints(in, count), manyIds = ints(in, plurals), manyAt = ints(in, plurals);
            body = in.position();
            int top = -1;
            for (int id : ids) top = Math.max(top, id - STRINGS);
            if (top > 0xFFFF) throw new IllegalArgumentException("language numbers");
            where = new int[top + 1];
            said = new CharSequence[top + 1];
            for (int i = 0; i < count; i++) if (ids[i] >= STRINGS) where[ids[i] - STRINGS] = at[i] + 1;
            for (int i = 0; i < plurals; i++) many.put(manyIds[i], manyAt[i]);
            own = own(raw);
            rules = Build.VERSION.SDK_INT >= 24 && locale != null ? android.icu.text.PluralRules.forLocale(locale) : null;
        }

        private static Map<String, String> own(byte[] raw) {
            Map<String, String> out = new java.util.LinkedHashMap<>();
            if (raw.length < 25) return out;
            ByteBuffer in = ByteBuffer.wrap(raw);
            in.position(raw.length - 12);
            int from = in.getInt(), count = in.getInt();
            if (in.getInt() != 0x4D4F574E || from < 13 || from > raw.length - 12 || count < 0 || count > 20000) return out;
            in.position(from);
            for (int i = 0; i < count; i++) out.put(words(in), words(in));
            return out;
        }

        private static String words(ByteBuffer in) {
            byte[] part = new byte[in.getInt()];
            in.get(part);
            return new String(part, java.nio.charset.StandardCharsets.UTF_8);
        }

        private static int[] ints(ByteBuffer in, int count) {
            int[] out = new int[count];
            for (int i = 0; i < count; i++) out[i] = in.getInt();
            return out;
        }

        private int size(int at) {
            return (raw[at] & 255) << 24 | (raw[at + 1] & 255) << 16 | (raw[at + 2] & 255) << 8 | raw[at + 3] & 255;
        }

        private String read(int at, int size) { return new String(raw, at, size, java.nio.charset.StandardCharsets.UTF_8); }

        CharSequence text(int id) {
            int i = id - STRINGS;
            if (i < 0 || i >= where.length) return null;
            CharSequence known = said[i];
            if (known != null || where[i] == 0) return known;
            int at = body + where[i] - 1;
            String words = read(at + 5, size(at + 1));
            return said[i] = raw[at] == 1 ? styled(words) : words;
        }

        String plural(int id, int amount) {
            Integer from = many.get(id);
            if (from == null || Build.VERSION.SDK_INT < 24 || rules == null) return null;
            String wanted = ((android.icu.text.PluralRules) rules).select(amount), spare = null;
            int at = body + from, forms = raw[at++];
            for (int i = 0; i < forms; i++) {
                String form = FORMS[raw[at]];
                int size = size(at + 1);
                if (form.equals(wanted)) return read(at + 5, size);
                if (form.equals("other")) spare = read(at + 5, size);
                at += 5 + size;
            }
            return spare;
        }
    }

    private static final class Turn {
        final Locale locale;
        final Book book;
        Turn(Locale locale, Book book) { this.locale = locale; this.book = book; }
    }

    private static volatile Turn turn = new Turn(null, null);
    private static final Map<String, Turn> TURNS = new HashMap<>();
    static volatile Thread plain;
    static volatile HashMap<Integer, CharSequence> fresh;

    public static CharSequence text(Locale locale, int id) {
        try {
            Turn now = turn;
            if (now.locale != locale) now = turned(locale);
            if (now.book == null || plain != null && Thread.currentThread() == plain) return null;
            HashMap<Integer, CharSequence> edits = fresh;
            if (edits != null) {
                CharSequence edit = edits.get(id);
                if (edit != null) return edit.length() == 0 ? null : edit;
            }
            return now.book.text(id);
        } catch (Throwable error) {
            broken(error);
            return null;
        }
    }

    public static CharSequence plural(Locale locale, int id, int amount) {
        try {
            Turn now = turn;
            if (now.locale != locale) now = turned(locale);
            return now.book == null || plain != null && Thread.currentThread() == plain ? null : now.book.plural(id, amount);
        } catch (Throwable error) {
            broken(error);
            return null;
        }
    }

    private static Turn turned(Locale locale) {
        if (locale == null) return turn;
        String tag = locale.toString();
        Voice.hear(official());
        synchronized (TURNS) {
            Turn had = TURNS.get(tag);
            if (had != null) return turn = had.locale == locale ? had : new Turn(locale, had.book);
            Context context = Margy.context();
            if (context == null) return new Turn(locale, null);
            Turn made = new Turn(locale, opened(context, locale));
            TURNS.put(tag, made);
            return turn = made;
        }
    }

    static Map<String, String> ownWords() {
        Context context = Margy.context();
        if (context == null) return null;
        try {
            Locale locale = Voice.locale();
            synchronized (TURNS) {
                Turn had = TURNS.get(locale.toString());
                if (had == null) TURNS.put(locale.toString(), had = new Turn(locale, opened(context, locale)));
                return had.book == null ? new HashMap<>() : Voice.apart(had.book.own);
            }
        } catch (Throwable error) {
            Diary.note("mod words: " + error);
            return new HashMap<>();
        }
    }

    private static Locale official() {
        try {
            Object now = Class.forName("com.ss.android.ugc.aweme.nxreword.manager.NxRewordManager").getMethod("LIZIZ").invoke(null);
            return now instanceof Locale ? (Locale) now : null;
        } catch (Throwable error) {
            return null;
        }
    }

    private static void broken(Throwable error) {
        turn = new Turn(turn.locale, null);
        synchronized (TURNS) { TURNS.clear(); TURNS.put(String.valueOf(turn.locale), turn); }
        Diary.note("language: " + error);
    }

    static void again() {
        Voice.forget();
        synchronized (TURNS) { TURNS.clear(); turn = new Turn(null, null); }
    }

    private static Book opened(Context context, Locale locale) {
        try {
            File file;
            if (TongueDesk.on()) {
                String code = match(TongueDesk.codes(), locale);
                file = code.isEmpty() ? null : TongueDesk.draft(context, code);
            } else {
                Pack pack = active();
                String code = pack == null ? "" : pack.fits(locale);
                if (code.isEmpty()) return null;
                file = file(context, pack, code);
                if (!file.exists()) MAIN.postDelayed(() -> fetch(pack, null), 8000L);
            }
            return file == null || !file.exists() ? null : new Book(Net.read(file), locale);
        } catch (Throwable error) {
            Diary.note("language file: " + error);
            return null;
        }
    }

    static CharSequence styled(String words) {
        return Build.VERSION.SDK_INT >= 24 ? Html.fromHtml(words, 0) : Html.fromHtml(words);
    }

    static String match(String[] codes, Locale locale) {
        return locale == null ? "" : match(codes, locale.toLanguageTag());
    }

    static String match(String[] codes, String tag) {
        String[] parts = tag.replace('_', '-').split("-");
        String head = parts.length == 0 ? "" : parts[0].toLowerCase(Locale.ROOT);
        if (head.equals("iw")) head = "he";
        else if (head.equals("in")) head = "id";
        else if (head.equals("no")) head = "nb";
        else if (head.equals("tl")) head = "fil";
        List<String> rest = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) rest.add(parts[i].toUpperCase(Locale.ROOT));
        String near = "";
        if (head.equals("zh") && (rest.contains("TW") || rest.contains("HK") || rest.contains("MO") || rest.contains("HANT"))) near = "zh-TW";
        else if (head.equals("pt") && rest.contains("BR")) near = "pt-BR";
        else if (head.equals("es") && !rest.isEmpty() && !rest.contains("ES")) near = "es-419";
        else if (head.equals("fr") && rest.contains("CA")) near = "fr-CA";
        for (String code : codes) if (!near.isEmpty() && code.equals(near)) return code;
        for (String code : codes) if (!head.isEmpty() && code.equals(head)) return code;
        return "";
    }

    static String spoken(String code, String spare) {
        if (Text.language3() == 0) return spare;
        String said = Locale.forLanguageTag(code).getDisplayName(Locale.forLanguageTag(Text.language3() == 1 ? "uk" : "en"));
        return said.isEmpty() ? spare : said.substring(0, 1).toUpperCase(Locale.ROOT) + said.substring(1);
    }

    static Locale theirs() {
        Locale now = official(), kept = turn.locale;
        return now != null ? now : kept != null ? kept : Voice.locale();
    }

    static String theirName() {
        Locale own = theirs();
        String said = own.getDisplayLanguage(Locale.forLanguageTag(Text.language3() == 0 ? "ru" : Text.language3() == 1 ? "uk" : "en"));
        return said.toLowerCase(Locale.ROOT);
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, 0);
    }

    static List<Pack> packs() {
        List<Pack> out = new ArrayList<>();
        SharedPreferences prefs = prefs();
        if (prefs == null) return out;
        try {
            JSONArray list = new JSONArray(prefs.getString(PACKS, "[]"));
            for (int i = 0; i < list.length(); i++) out.add(Pack.of(list.getJSONObject(i)));
        } catch (Exception error) {
            Diary.note("languages: " + error);
        }
        return out;
    }

    private static void keep(List<Pack> packs) {
        SharedPreferences prefs = prefs();
        if (prefs == null) return;
        try {
            JSONArray list = new JSONArray();
            for (Pack one : packs) list.put(one.json());
            prefs.edit().putString(PACKS, list.toString()).apply();
        } catch (Exception error) {
            Diary.note("languages: " + error);
        }
    }

    static String activeSlug() {
        SharedPreferences prefs = prefs();
        return prefs == null ? "" : prefs.getString(ON, "");
    }

    static Pack active() {
        String slug = activeSlug();
        if (slug.isEmpty()) return null;
        for (Pack one : packs()) if (one.slug.equals(slug)) return one;
        return null;
    }

    static void activate(String slug) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putString(ON, slug == null ? "" : slug).remove(FALLS).apply();
        again();
    }

    static File file(Context context, Pack pack, String code) {
        return new File(folder(context), pack.slug + "-" + pack.rev + "-" + Version.TIKTOK + "-" + code + ".bin");
    }

    static File folder(Context context) {
        File folder = new File(context.getFilesDir(), "margyt-languages");
        folder.mkdirs();
        return folder;
    }

    static String slug(String typed) {
        String text = typed == null ? "" : typed.trim();
        int at = text.indexOf("get=");
        if (at >= 0) text = text.substring(at + 4);
        int cut = text.indexOf('&');
        if (cut >= 0) text = text.substring(0, cut);
        text = text.toLowerCase(Locale.ROOT);
        return text.matches("[a-z][a-z0-9_]*(\\.[a-z0-9_]+){2,4}") ? text : "";
    }

    static void find(final String slug, final Found then) {
        Net.away("language info", () -> {
            Pack pack = null;
            String trouble = Local.fixed("Нет связи с порталом переводчиков. Попробуй позже.");
            try {
                Net.Said said = Net.ask(SITE + "/api/lang/info?slug=" + slug);
                JSONObject body = said.body.isEmpty() ? new JSONObject() : new JSONObject(said.body);
                if (said.ok()) pack = Pack.of(body.getJSONObject("pack"));
                else if (said.code == 404) trouble = Local.fixed("Такого языка нет. Проверь ID.");
                else if (body.has("error")) trouble = body.getString("error");
            } catch (Throwable error) {
                Diary.note("language info: " + error);
            }
            final Pack found = pack;
            final String why = pack == null ? trouble : null;
            MAIN.post(() -> then.done(found, why));
        });
    }

    interface Shelf { void done(List<Pack> packs, String trouble); }

    static void library(final Shelf then) {
        final Locale locale = theirs();
        Net.away("language library", () -> {
            List<Pack> found = null;
            String trouble = Local.fixed("Нет связи с порталом переводчиков. Попробуй позже.");
            try {
                Net.Said said = Net.ask(SITE + "/api/lang/library?locale=" + locale.toString().replaceAll("[^A-Za-z0-9_-]", ""));
                if (said.ok()) {
                    JSONArray list = new JSONObject(said.body).getJSONArray("packs");
                    found = new ArrayList<>();
                    for (int i = 0; i < list.length(); i++) found.add(Pack.of(list.getJSONObject(i)));
                }
            } catch (Throwable error) {
                found = null;
                Diary.note("language library: " + error);
            }
            final List<Pack> packs = found;
            final String why = found == null ? trouble : null;
            MAIN.post(() -> then.done(packs, why));
        });
    }

    static Pack had(String slug) {
        for (Pack one : packs()) if (one.slug.equals(slug)) return one;
        return null;
    }

    static void update(final Pack pack, final Said then) {
        fetch(pack, trouble -> {
            if (trouble == null) {
                List<Pack> all = packs();
                for (int i = 0; i < all.size(); i++) if (all.get(i).slug.equals(pack.slug)) all.set(i, pack);
                keep(all);
                if (pack.slug.equals(activeSlug())) again();
                tidy();
            }
            then.done(trouble);
        });
    }

    interface Picture { void done(android.graphics.Bitmap bitmap); }

    static void picture(final String url, final Picture then) {
        Net.away("language picture", () -> {
            try {
                Context context = Margy.context();
                File kept = new File(context.getCacheDir(), "margyt-language-" + Integer.toHexString(url.hashCode()));
                byte[] raw = kept.exists() ? Net.read(kept) : Net.bytes(url);
                if (raw == null) return;
                if (!kept.exists()) Net.save(kept, raw);
                final android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length);
                if (bitmap != null) MAIN.post(() -> then.done(bitmap));
            } catch (Throwable error) {
                Diary.detail("language picture: " + error);
            }
        });
    }

    static byte[] unzip(byte[] raw) throws Exception {
        GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(raw));
        ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length * 4);
        byte[] part = new byte[16384];
        for (int got; (got = in.read(part)) > 0; ) {
            out.write(part, 0, got);
            if (out.size() > 24 << 20) throw new IllegalStateException("language too big");
        }
        return out.toByteArray();
    }

    private static boolean download(Context context, Pack pack, String code) throws Exception {
        File into = file(context, pack, code);
        if (into.exists()) return true;
        byte[] raw = Net.bytes(SITE + "/api/lang/file?slug=" + pack.slug + "&target=" + code + "&base=" + Version.TIKTOK);
        if (raw == null) return false;
        byte[] ready = unzip(raw);
        new Book(ready, null);
        return Net.save(into, ready);
    }

    static void fetch(final Pack pack, final Said then) {
        final Context context = Margy.context();
        final Locale locale = theirs();
        if (context == null) return;
        Net.away("language file", () -> {
            String trouble = null;
            try {
                String code = pack.fits(locale);
                if (code.isEmpty()) trouble = Local.fixed("Этот язык сделан для другого языка TikTok.");
                else if (!download(context, pack, code)) trouble = Local.fixed("Не получилось скачать язык. Попробуй позже.");
            } catch (Throwable error) {
                Diary.note("language file: " + error);
                trouble = Local.fixed("Не получилось скачать язык. Попробуй позже.");
            }
            final String why = trouble;
            if (then != null) MAIN.post(() -> then.done(why));
        });
    }

    static void install(final Pack pack, final Said then) {
        fetch(pack, trouble -> {
            if (trouble == null) {
                List<Pack> all = packs();
                for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).slug.equals(pack.slug)) all.remove(i);
                all.add(0, pack);
                keep(all);
                activate(pack.slug);
                tidy();
            }
            if (then != null) then.done(trouble);
        });
    }

    static void remove(String slug) {
        List<Pack> all = packs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).slug.equals(slug)) all.remove(i);
        keep(all);
        if (slug.equals(activeSlug())) activate("");
        tidy();
    }

    private static void tidy() {
        Context context = Margy.context();
        if (context == null) return;
        File[] files = folder(context).listFiles();
        if (files == null) return;
        List<Pack> all = packs();
        for (File one : files) {
            boolean wanted = one.getName().startsWith("draft-");
            for (Pack pack : all) wanted |= one.getName().startsWith(pack.slug + "-" + pack.rev + "-" + Version.TIKTOK + "-");
            if (!wanted) one.delete();
        }
    }

    static void start(Context context) {
        final SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, 0);
        if (prefs.getString(ON, "").isEmpty() && !TongueDesk.on()) return;
        MAIN.postDelayed(() -> { if (prefs.getInt(FALLS, 0) != 0) prefs.edit().remove(FALLS).apply(); }, EARLY);
        if (TongueDesk.on()) MAIN.postDelayed(TongueDesk::learn, 6000L);
        MAIN.postDelayed(TongueDesk::check, 20000L);
        long now = System.currentTimeMillis(), last = prefs.getLong(ASKED, 0L);
        if (now - last < EVERY && now >= last) return;
        MAIN.postDelayed(() -> {
            final Pack had = active();
            if (had == null) return;
            find(had.slug, (pack, trouble) -> {
                if (pack == null) return;
                prefs.edit().putLong(ASKED, System.currentTimeMillis()).apply();
                if (pack.rev <= had.rev) return;
                fetch(pack, why -> {
                    if (why != null) return;
                    List<Pack> all = packs();
                    for (int i = 0; i < all.size(); i++) if (all.get(i).slug.equals(pack.slug)) all.set(i, pack);
                    keep(all);
                });
            });
        }, 30000L);
    }

    static void fell(Context context) {
        if (turn.book == null || System.currentTimeMillis() - BORN > EARLY) return;
        SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, 0);
        int falls = prefs.getInt(FALLS, 0) + 1;
        SharedPreferences.Editor edit = prefs.edit().putInt(FALLS, falls);
        if (falls >= 2) edit.putString(ON, "").putInt(FALLS, 0).putBoolean(TongueDesk.ON, false);
        edit.commit();
    }
}
