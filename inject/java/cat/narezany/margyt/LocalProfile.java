package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;

/** Cosmetic overrides stay on this device. An empty value explicitly clears a remote style. */
final class LocalProfile {
    private LocalProfile() {}

    static boolean own(String uid) {
        return uid != null && !uid.isEmpty() && uid.equals(Account.id());
    }

    private static SharedPreferences prefs() {
        Context c = Margy.context();
        return c == null ? null : c.getSharedPreferences("radontok_profile", Context.MODE_PRIVATE);
    }

    private static String key(String option) {
        String uid = Account.id();
        return option + ":" + (uid == null ? "" : uid);
    }

    static String get(String option, String fallback) {
        SharedPreferences p = prefs();
        return p == null ? fallback : p.getString(key(option), fallback);
    }

    static void set(String option, String value) {
        SharedPreferences p = prefs();
        if (p != null) p.edit().putString(key(option), value).apply();
    }

    private static String last;
    private static int[] colours;

    static synchronized int[] gradient(int[] fallback) {
        String saved = get("gradient", null);
        if (saved == null) return fallback;
        if (saved.isEmpty()) return null;
        if (!saved.equals(last)) {
            String[] parts = saved.split(",");
            if (parts.length < 2 || parts.length > 5) return fallback;
            int[] parsed = new int[parts.length];
            try {
                for (int i = 0; i < parts.length; i++) parsed[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) { return fallback; }
            colours = parsed;
            last = saved;
        }
        return colours;
    }
}
