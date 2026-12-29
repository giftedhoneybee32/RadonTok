package cat.narezany.margyt;

import android.content.Context;
import android.content.res.Resources;

/**
 * Calls of TikTok's own that fail in a way the mod can stand in for.
 *
 * Nine in ten of the crash reports from every version of the mod were one
 * crash, and it is TikTok's: when a message arrives while the app is open,
 * the code that shows the banner for it asks for a string that is not in
 * the apk. It is in a part of TikTok that Google Play delivers separately
 * and that an apk installed by hand does not have. A banner with nothing
 * written where that string would go is a small loss; the app closing every
 * time somebody writes is not.
 */
public final class Safely {

    private Safely() {}

    private static volatile boolean told;

    public static Object getTag(android.view.View view, int key) {
        try {
            return view.getTag(key);
        } catch (ArrayIndexOutOfBoundsException brokenTags) {
            return null;
        }
    }

    public static void setTag(android.view.View view, int key, Object value) {
        try {
            view.setTag(key, value);
        } catch (ArrayIndexOutOfBoundsException brokenTags) {
        }
    }

    public static void addView(android.view.ViewGroup group, android.view.View child) {
        if (free(group, child)) group.addView(child);
    }

    public static void addView(android.view.ViewGroup group, android.view.View child, int index) {
        if (free(group, child)) group.addView(child, index);
    }

    private static boolean free(android.view.ViewGroup group, android.view.View child) {
        if (child == null) return true;
        android.view.ViewParent parent = child.getParent();
        if (parent == null) return true;
        if (parent == group) return false;
        if (parent instanceof android.view.ViewGroup) ((android.view.ViewGroup) parent).removeView(child);
        return child.getParent() == null;
    }

    public static String getString(Context context, int id) {
        try {
            return context.getString(id);
        } catch (Resources.NotFoundException missing) {
            return missing(id);
        }
    }

    public static String getString(Context context, int id, Object... args) {
        try {
            return context.getString(id, args);
        } catch (Resources.NotFoundException missing) {
            return missing(id);
        }
    }

    public static String getString(Resources resources, int id) {
        try {
            return resources.getString(id);
        } catch (Resources.NotFoundException missing) {
            return missing(id);
        }
    }

    public static String getString(Resources resources, int id, Object... args) {
        try {
            return resources.getString(id, args);
        } catch (Resources.NotFoundException missing) {
            return missing(id);
        }
    }

    private static String missing(int id) {
        if (!told) {
            told = true;
            Diary.note("TikTok asked for a string this apk does not have: 0x" + Integer.toHexString(id));
        }
        return "";
    }
}
