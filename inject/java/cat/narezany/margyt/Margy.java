package cat.narezany.margyt;

import android.app.Application;
import cat.narezany.margyt.update.ConfigUpdater;
import cat.narezany.margyt.update.RadonConfig;
import android.content.Context;
import android.content.SharedPreferences;

/**
 * The mod's settings, and the one piece of context it needs to read them.
 *
 * Nothing calls an init() from the app's startup: there is no hook to put one
 * in without patching TikTok's Application class, and that class moves between
 * releases. The context comes from ActivityThread instead, which every Android
 * process has had since 2008 and which is what Application itself is built on.
 */
public final class Margy {

    private Margy() {}

    public static final String PREFS = "margyt";
    public static final String KEY_ENABLED = "region_enabled";
    public static final String KEY_COUNTRY = "region_country";

    public static String[][] countries() {
        return ConfigUpdater.current(context()).countries;
    }

    public static final int ISO = 0, MCCMNC = 1, CARRIER = 2, LABEL = 3;

    /** The country's name in the language the phone speaks, the English one where it has none. */
    public static String name(String[] row) {
        try {
            String shown = new java.util.Locale("", row[ISO].toUpperCase(java.util.Locale.ROOT))
                    .getDisplayCountry(java.util.Locale.getDefault());
            if (shown != null && shown.length() > 0 && !shown.equalsIgnoreCase(row[ISO])) return shown;
        } catch (Throwable ignored) {
        }
        return row[LABEL];
    }

    private static volatile Context sContext;

    // ------------------------------------------------------------- context

    public static Context context() {
        Context known = sContext;
        if (known != null) return known;
        try {
            Class<?> thread = Class.forName("android.app.ActivityThread");
            Object app = thread.getMethod("currentApplication").invoke(null);
            if (app instanceof Application) {
                sContext = (Context) app;
                warmLikes();
            }
        } catch (Throwable ignored) {
            // too early in startup, or a stripped-down runtime: fall back to
            // the defaults until someone asks again
        }
        return sContext;
    }

    private static volatile boolean likesWarmed;

    /** Recolour the like animations once at start, off the UI thread. */
    private static void warmLikes() {
        if (likesWarmed) return;
        likesWarmed = true;
        try { Accent.prewarmLikeAnimations(null); } catch (Throwable ignored) { }
    }

    /** Set from the settings screen, where a context is never in doubt. */
    public static void attach(Context context) {
        if (context != null) {
            sContext = context.getApplicationContext();
            warmLikes();
        }
    }

    private static SharedPreferences prefs() {
        Context context = context();
        if (context == null) return null;
        try {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ------------------------------------------------------------ settings

    public static boolean isEnabled() {
        SharedPreferences p = prefs();
        return p != null && p.getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(boolean enabled) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static String iso() {
        SharedPreferences p = prefs();
        String iso = p == null ? null : p.getString(KEY_COUNTRY, null);
        return row(iso)[ISO];
    }

    public static void setIso(String iso) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(KEY_COUNTRY, iso).apply();
    }

    /** The row for `iso`, or the default one when the list has never heard of it. */
    public static String[] row(String iso) {
        RadonConfig config = ConfigUpdater.current(context());
        for (String[] country : config.countries) {
            if (country[ISO].equals(iso)) return country;
        }
        return config.defaultCountry;
    }

    private static volatile String[] frozen;
    private static volatile Boolean frozenOn;

    /**
     * The row the mod reports, decided once per run.
     *
     * A phone's SIM does not change country while an app is open. Reading the
     * setting on every call meant ours did. The settings already ask for a
     * restart when something changes.
     */
    public static String[] current() {
        String[] known = frozen;
        if (known != null) return known;
        known = row(iso());
        frozen = known;
        return known;
    }

    /** True when the mod should be answering for the device at all. */
    public static boolean active() {
        if (context() == null) return false;
        Boolean known = frozenOn;
        if (known != null) return known;
        boolean on = isEnabled();
        frozenOn = on;
        return on;
    }
}
