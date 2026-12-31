package cat.narezany.margyt.holiday;

import android.content.Context;

import cat.narezany.margyt.Margy;
import cat.narezany.margyt.update.ConfigUpdater;
import java.util.Calendar;

public final class HolidayManager {
    public static final String KEY = "radontok_holidays";
    public static final String MANUAL = "rt_holiday_selected";
    private HolidayManager() {}

    public static boolean enabled(Context context) {
        return context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY, ConfigUpdater.current(context).holidaysEnabled);
    }

    public static void select(Context context, boolean auto, String id) {
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY, auto).putString(MANUAL, auto ? "" : id).apply();
    }

    public static HolidayTheme active(Context context) {
        boolean auto = enabled(context);
        String id = context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getString(MANUAL, "");
        if (!auto && id.isEmpty()) return null;
        Calendar now = Calendar.getInstance();
        String language = Margy.appLanguage();
        for (HolidayTheme theme : ConfigUpdater.current(context).holidays)
            if (auto ? theme.activeOn(language, now) : theme.id.equals(id)) return theme;
        return null;
    }
}
