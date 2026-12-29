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

    private static final Map<String, Font> fonts = new LinkedHashMap<>();
    private static final Map<String, Typeface> faces = new ConcurrentHashMap<>();
    static {
        fonts.put("hand", new Font("hand","Caveat","caveat.ttf",1.14f));
        for (String id : new String[]{"lilita","lobster","minecraft","mono","poster","russo"})
            fonts.put(id,new Font(id,Character.toUpperCase(id.charAt(0))+id.substring(1),"nick_"+id+".ttf",1f));
    }
    static List<Font> all() { return new ArrayList<>(fonts.values()); }
    static String mineWorn() {
        Context c = Margy.context();
        if (c == null) return "";
        String id = c.getSharedPreferences(Margy.PREFS,0).getString("rt_nick_font","");
        return fonts.containsKey(id) ? id : "";
    }
    static String of(String uid) {
        String font = Account.self(uid) ? mineWorn() : "";
        return font.isEmpty() ? null : font;
    }
    static float scale(String id) { return fonts.containsKey(id) ? fonts.get(id).scale : 1f; }
    static Typeface typeface(String id) {
        Font f = fonts.get(id);
        if (f == null) return null;
        Typeface result = faces.get(id);
        if (result == null) {
            try {
                result = Typeface.createFromAsset(Margy.context().getAssets(),"margyt/fonts/"+f.file);
                faces.put(id,result);
            } catch (RuntimeException ignored) { return null; }
        }
        return result;
    }
    static void wear(String id) {
        Margy.context().getSharedPreferences(Margy.PREFS,0).edit().putString("rt_nick_font",id).apply();
    }
}
