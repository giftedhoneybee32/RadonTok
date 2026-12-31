package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;

/** Cosmetic aliases stay local. Keep the actual region and SIM configuration untouched. */
final class RadonExtras {
    static final String KEY = "rt_extras", PLACE = "rt_local_region";
    static final String[] IDS = {"lab", "hive", "isotope"};

    private RadonExtras() {}

    static boolean enabled(Context context) {
        return context.getSharedPreferences(Margy.PREFS, 0).getBoolean(KEY, false);
    }

    static void enable(Context context, boolean on) {
        SharedPreferences.Editor edit = context.getSharedPreferences(Margy.PREFS, 0).edit().putBoolean(KEY, on);
        if (!on) edit.remove(PLACE);
        edit.apply();
    }

    static String selected(Context context) {
        if (!enabled(context)) return "";
        String id = context.getSharedPreferences(Margy.PREFS, 0).getString(PLACE, "");
        return valid(id) ? id : "";
    }

    static boolean valid(String id) {
        return "".equals(id) || java.util.Arrays.asList(IDS).contains(id);
    }

    static void choose(Context context, String id) {
        SharedPreferences.Editor edit = context.getSharedPreferences(Margy.PREFS, 0).edit();
        if (!enabled(context) || id.isEmpty() || !valid(id)) edit.remove(PLACE);
        else edit.putString(PLACE, id);
        edit.apply();
    }

    static String name(String id) {
        if ("lab".equals(id)) return Text.pick("Лаборатория 86", "Лабораторія 86", "Lab 86");
        if ("hive".equals(id)) return Text.pick("Медовая орбита", "Медова орбіта", "Honey Orbit");
        if ("isotope".equals(id)) return Text.pick("Радоноград", "Радоноград", "Radon City");
        return "";
    }
}
