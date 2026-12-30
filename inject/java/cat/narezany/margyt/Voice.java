package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Voice {
    private Voice() {}

    private static final String SEEN = "voice_seen", STORE = "key_language_sp_key", KEY = "key_current_locale";
    private static final Pattern CODE = Pattern.compile("(?<![A-Za-z])[a-z]{2,3}(?:-[A-Za-z]{2,4}){0,2}(?![A-Za-z])");
    private static final char SAME = '\u200B';
    private static volatile Locale chosen;
    private static volatile Map<String, String> own;
    private static volatile String heard = "";

    static Locale locale() {
        Locale known = chosen;
        if (known != null) return known;
        Context context = Margy.context();
        if (context == null) return Locale.getDefault();
        try {
            SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, 0);
            String tag = prefs.getString(SEEN, "");
            if (tag.isEmpty()) tag = stored(context);
            return chosen = tag.isEmpty() ? Locale.getDefault() : parse(tag);
        } catch (Throwable error) {
            Diary.note("mod language: " + error);
            return Locale.getDefault();
        }
    }

    static String language() { return locale().getLanguage(); }

    static Locale parse(String tag) {
        String[] parts = tag.replace('-', '_').split("_");
        if (parts[0].equals("zh")) return new Locale("zh", tag.contains("Hant") || tag.contains("TW") || tag.contains("HK") ? "TW" : "CN");
        return parts.length > 1 ? new Locale(parts[0], parts[parts.length - 1]) : new Locale(parts[0]);
    }

    private static String stored(Context context) {
        File home = context.getFilesDir().getParentFile();
        String found = after(read(new File(home, "shared_prefs/" + STORE + ".xml")));
        if (!found.isEmpty()) return found;
        File[] kept = new File(context.getFilesDir(), "keva/repo/" + STORE).listFiles();
        if (kept != null) for (File one : kept) {
            found = after(read(one));
            if (!found.isEmpty()) return found;
        }
        return "";
    }

    private static String read(File file) {
        try {
            return file.isFile() && file.length() < 1 << 20 ? new String(java.nio.file.Files.readAllBytes(file.toPath()), "ISO-8859-1") : "";
        } catch (Exception error) {
            return "";
        }
    }

    static String after(String raw) {
        int at = raw.lastIndexOf(KEY);
        if (at < 0) return "";
        Matcher code = CODE.matcher(raw.substring(at + KEY.length(), Math.min(raw.length(), at + KEY.length() + 48)));
        return code.find() ? code.group() : "";
    }

    static void hear(Locale now) {
        if (now == null) return;
        String tag = now.toString();
        if (tag.equals(heard) || now.getLanguage().isEmpty()) return;
        heard = tag;
        Context context = Margy.context();
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, 0);
        if (!tag.equals(prefs.getString(SEEN, ""))) prefs.edit().putString(SEEN, tag).apply();
        Locale mine = locale();
        if (mine.getLanguage().equals(now.getLanguage())) return;
        Diary.note("TikTok speaks " + tag + ", the mod started in " + mine);
        new Handler(Looper.getMainLooper()).post(SettingsActivity::restartOwed);
    }

    static String said(String words) {
        if (words == null) return null;
        Map<String, String> map = own;
        if (map == null) {
            map = Tongue.ownWords();
            if (map == null) return words;
            own = map;
        }
        if (map.isEmpty()) return words;
        String mine = map.get(words);
        return mine == null ? words : mine;
    }

    static void forget() { own = null; }

    static Map<String, String> apart(Map<String, String> from) {
        Map<String, String> out = new LinkedHashMap<>();
        HashSet<String> used = new HashSet<>();
        for (Map.Entry<String, String> one : from.entrySet()) {
            String words = one.getValue() + SAME;
            while (!used.add(words)) words += SAME;
            out.put(one.getKey(), words);
        }
        return out;
    }

    static String source(String shown) {
        String wanted = TongueDesk.tidy(shown);
        if (wanted.isEmpty()) return "";
        Map<String, String> map = own;
        if (map != null) for (Map.Entry<String, String> one : map.entrySet()) if (TongueDesk.tidy(one.getValue()).equals(wanted)) return one.getKey();
        for (String russian : Local.words()) {
            String words = Local.fixed(russian);
            if (TongueDesk.tidy(words).equals(wanted)) return words;
        }
        for (Field field : Text.class.getDeclaredFields()) {
            if (field.getType() != String.class || !Modifier.isStatic(field.getModifiers())) continue;
            try {
                field.setAccessible(true);
                String words = (String) field.get(null);
                if (words != null && TongueDesk.tidy(words).equals(wanted)) return words;
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    static String key(String source) {
        try {
            byte[] sum = java.security.MessageDigest.getInstance("SHA-1").digest(("m\0" + source).getBytes("UTF-8"));
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < 6; i++) out.append(String.format(Locale.ROOT, "%02x", sum[i]));
            return out.toString();
        } catch (Exception error) {
            return "";
        }
    }
}
