package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class NickFonts {
    private NickFonts() {}

    static final class Font {
        final String id, title, file;
        final float scale;

        Font(String id, String title, String file, float scale) {
            this.id = id;
            this.title = title;
            this.file = file;
            this.scale = scale;
        }
    }

    private static volatile Map<String, Font> fonts = new LinkedHashMap<>();
    private static volatile Map<String, String> worn = new HashMap<>();
    private static final Map<String, Typeface> faces = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> fetching = new ConcurrentHashMap<>();
    private static final Map<String, Font> bundled = new LinkedHashMap<>();
    static {
        for (String id : new String[]{"poster", "lilita", "lobster", "minecraft", "mono", "russo", "hand"}) {
            String name = id.equals("hand") ? "Caveat" : Character.toUpperCase(id.charAt(0)) + id.substring(1);
            bundled.put(id, new Font(id, name, "", id.equals("hand") ? 1.15f : 1f));
        }
    }

    static void learn(JSONObject root) {
        try {
            JSONArray list = root.optJSONArray("fonts");
            if (list != null) {
                Map<String, Font> built = new LinkedHashMap<>();
                for (int i = 0; i < list.length(); i++) {
                    JSONObject one = list.optJSONObject(i);
                    if (one == null) continue;
                    String id = one.optString("id", "");
                    if (id.isEmpty()) continue;
                    built.put(id, new Font(id, localised(one), one.optString("file", ""), (float) one.optDouble("scale", 1.0)));
                }
                fonts = built;
            }
            JSONObject who = root.optJSONObject("nick_fonts");
            Map<String, String> said = new HashMap<>();
            if (who != null) {
                java.util.Iterator<String> keys = who.keys();
                while (keys.hasNext()) {
                    String uid = keys.next();
                    said.put(uid, who.optString(uid, ""));
                }
            }
            worn = said;
            for (Font font : fonts.values()) if (!font.file.isEmpty()) fetch(font);
        } catch (Throwable error) {
            Diary.note("nick fonts: " + error);
        }
    }

    private static String localised(JSONObject one) {
        int language = Text.language3();
        String wanted = language == 0 ? one.optString("title_ru", "") : language == 1 ? one.optString("title_uk", "") : one.optString("title", "");
        if (!wanted.isEmpty()) return wanted;
        String ru = one.optString("title_ru", "");
        return ru.isEmpty() ? one.optString("title", one.optString("id", "")) : ru;
    }

    static List<Font> all() {
        Map<String, Font> choices = new LinkedHashMap<>(bundled);
        for (Font font : fonts.values())
            if (font.file.isEmpty() || cached(Margy.context(), font).isFile()) choices.putIfAbsent(font.id, font);
        return new ArrayList<>(choices.values());
    }

    static Font byId(String id) {
        return bundled.containsKey(id) ? bundled.get(id) : fonts.get(id);
    }

    static String of(String uid) {
        if (uid == null) return null;
        String id = LocalProfile.own(uid) ? LocalProfile.get("font", worn.get(uid)) : worn.get(uid);
        return id == null || id.isEmpty() || byId(id) == null ? null : id;
    }

    static float scale(String id) {
        Font font = byId(id);
        return font == null ? 1f : font.scale;
    }

    static Typeface typeface(String id) {
        if (id == null) return null;
        Typeface have = faces.get(id);
        if (have != null) return have;
        Font font = byId(id);
        Context context = Margy.context();
        if (font == null || context == null) return null;
        try {
            Typeface made;
            if (font.file.isEmpty()) {
                String asset = "hand".equals(id) ? "margyt/fonts/caveat.ttf" : "margyt/fonts/nick_" + id + ".ttf";
                made = Typeface.createFromAsset(context.getAssets(), asset);
            } else {
                File file = cached(context, font);
                if (!file.isFile()) {
                    fetch(font);
                    return null;
                }
                made = Typeface.createFromFile(file);
            }
            if (made != null) faces.put(id, made);
            return made;
        } catch (Throwable error) {
            Diary.note("nick font " + id + ": " + error);
            return null;
        }
    }

    private static File cached(Context context, Font font) {
        File dir = new File(context.getFilesDir(), "margyt_nick_fonts");
        String name = font.file.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(dir, name);
    }

    private static void fetch(final Font font) {
        final Context context = Margy.context();
        if (context == null || fetching.containsKey(font.id)) return;
        final File file = cached(context, font);
        if (file.isFile()) return;
        fetching.put(font.id, Boolean.TRUE);
        Net.away("nick font", () -> {
            try {
                String bare = font.file.contains("?") ? font.file.substring(0, font.file.indexOf('?')) : font.file;
                byte[] raw = Net.bytes(Badges.SERVER + "/font/" + bare);
                if (raw != null && raw.length > 1000) {
                    File dir = file.getParentFile();
                    if (dir != null) dir.mkdirs();
                    File part = new File(file.getPath() + ".part");
                    try (FileOutputStream out = new FileOutputStream(part)) {
                        out.write(raw);
                    }
                    if (part.renameTo(file)) Badges.refresh();
                }
            } catch (Throwable error) {
                Diary.note("nick font fetch " + font.id + ": " + error);
            } finally {
                fetching.remove(font.id);
            }
        });
    }

    static String mineWorn() {
        return LocalProfile.get("font", worn.getOrDefault(Account.id(), ""));
    }

    static void wear(String id) {
        LocalProfile.set("font", id);
        Badges.tellNow();
    }
}
