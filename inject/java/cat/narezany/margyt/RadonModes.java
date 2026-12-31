package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;

/** Temporary groups of overrides. Normal restores the settings from before the preset. */
final class RadonModes {
    private static final String MODE = "mode", SAVED = "saved_";
    private static final String[] STEALTH = {Ghost.KEY, Ghost.ONLINE, Ghost.READ, Ghost.TYPING,
            Ghost.STORIES, Ghost.PROFILES, Ghost.VIEWS};
    private static final String[] CLEAN = {Feed.KEY, AdWords.HIDE, SponsorBlock.KEY_ON,
            SponsorBlock.KEY_SKIP, SponsorBlock.KEY_WORDS};

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("radontok_modes", Context.MODE_PRIVATE);
    }

    private static boolean get(String key) {
        if (key.equals(Feed.KEY)) return Feed.isEnabled();
        if (key.equals(AdWords.HIDE)) return AdWords.hides();
        if (key.equals(SponsorBlock.KEY_ON)) return SponsorBlock.enabled();
        if (key.equals(SponsorBlock.KEY_SKIP)) return SponsorBlock.skipOn();
        if (key.equals(SponsorBlock.KEY_WORDS)) return SponsorBlock.wordsOn();
        return Ghost.on(key);
    }

    private static void set(String key, boolean value) {
        if (get(key) == value) return;
        if (key.equals(Feed.KEY)) Feed.setEnabled(value);
        else if (key.equals(AdWords.HIDE)) AdWords.set(key, value);
        else if (key.startsWith("sb_")) SponsorBlock.set(key, value);
        else Ghost.set(key, value);
    }

    private static String[] keys(int mode) { return mode == 1 ? STEALTH : CLEAN; }

    static int active(Context context) {
        int mode = prefs(context).getInt(MODE, 0);
        if (mode != 0) for (String key : keys(mode)) if (!get(key)) return -1;
        return mode;
    }

    static void select(Context context, int mode) {
        SharedPreferences p = prefs(context);
        int before = p.getInt(MODE, 0);
        SharedPreferences.Editor edit = p.edit();
        if (before != 0 && before != mode) {
            for (String key : keys(before)) {
                if (get(key)) set(key, p.getBoolean(SAVED + key, true));
                edit.remove(SAVED + key);
            }
        }
        if (mode != 0) for (String key : keys(mode)) {
            if (before != mode) edit.putBoolean(SAVED + key, get(key));
            set(key, true);
        }
        edit.putInt(MODE, mode).apply();
    }
}
