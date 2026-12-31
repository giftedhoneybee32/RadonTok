package cat.narezany.margyt;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.VectorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import java.util.HashMap;
import java.util.Map;

/** Untinted vector states can be shared. Each row owns its tint and pressed state. */
final class RadonIcon extends ImageView {
    static final String KEY = "rt_icon_style";
    static final String[] STYLES = {"Radon Outline", "Duotone", "Minimal"};
    private static final Map<String, Drawable.ConstantState> shapes = new HashMap<>();
    private final String name;
    private final int tint;
    private final boolean rowIcon;
    private String displayed;

    static int style(Context context) {
        return Math.max(0, Math.min(2, context.getSharedPreferences(Margy.PREFS, 0).getInt(KEY, 0)));
    }

    RadonIcon(Context context, String name, int tint, int size) {
        this(context, name, tint, size, false);
    }

    RadonIcon(Context context, String name, int tint, int size, boolean rowIcon) {
        super(context);
        this.rowIcon = rowIcon;
        this.name = name;
        this.tint = tint;
        int style = style(context);
        setScaleType(ScaleType.FIT_CENTER);
        int space = Math.round(size * (style == 2 ? .25f : .19f));
        setPadding(space, space, space, space);
        if (style == 1) {
            GradientDrawable back = new GradientDrawable();
            back.setShape(GradientDrawable.OVAL);
            back.setColor((tint & 0xFFFFFF) | 0x22000000);
            setBackground(back);
        }
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        display(name);
    }

    private void display(String key) {
        Drawable.ConstantState state = shapes.get(key);
        if (!shapes.containsKey(key)) {
            try (XmlResourceParser reader = getResources().getAssets()
                    .openXmlResourceParser("assets/radontok/outline/" + key + ".xml")) {
                VectorDrawable vector = (VectorDrawable) Drawable.createFromXml(getResources(), reader);
                state = vector.getConstantState();
            } catch (Exception error) {
                if (!(error instanceof java.io.FileNotFoundException)) Diary.note("outline " + key + ": " + error);
            }
            shapes.put(key, state);
        }
        Drawable image = state == null ? SettingsGlyph.make(key, tint) : state.newDrawable(getResources()).mutate();
        if (image == null && !key.equals("settings")) { display("settings"); return; }
        if (image != null) image.setTint(tint);
        setImageDrawable(image);
        displayed = key;
    }

    // A slider nests the leading icon inside a second layout. Traverse visual
    // order once, skipping hidden pages and separators, before the first draw.
    static String distinguish(View view, String previous) {
        if (view.getVisibility() != VISIBLE) return previous;
        if (view instanceof RadonIcon) {
            RadonIcon icon = (RadonIcon) view;
            if (!icon.rowIcon) return previous;
            String key = icon.name.equals(previous) ? companion(icon.name) : icon.name;
            if (!key.equals(icon.displayed)) icon.display(key);
            return icon.displayed;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                previous = distinguish(group.getChildAt(i), previous);
        }
        return previous;
    }

    private static String companion(String name) {
        switch (name) {
            case "eye_open": case "visibility_off": return "lock";
            case "tune": return "settings";
            case "palette": return "gradient";
            case "search": return "article";
            case "chat": return "chat_bubble";
            case "volume_up": return "graphic_eq";
            default: return "tune";
        }
    }
}
