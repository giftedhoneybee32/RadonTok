package cat.narezany.margyt.holiday;

import android.content.Context;
import android.os.Build;
import cat.narezany.margyt.Margy;
import cat.narezany.margyt.update.ConfigUpdater;
import java.util.Calendar;

public final class HolidayManager {
    public static final String KEY = "radontok_holidays";
    private HolidayManager() {}

    public static boolean enabled(Context context) {
        return context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY, ConfigUpdater.current(context).holidaysEnabled);
    }

    public static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, enabled).apply();
    }

    public static HolidayTheme active(Context context) {
        if (!enabled(context)) return null;
        int month, day;
        if (Build.VERSION.SDK_INT >= 26) {
            java.time.LocalDate now = java.time.LocalDate.now();
            month = now.getMonthValue();
            day = now.getDayOfMonth();
        } else {
            Calendar now = Calendar.getInstance();
            month = now.get(Calendar.MONTH) + 1;
            day = now.get(Calendar.DAY_OF_MONTH);
        }
        for (HolidayTheme theme : ConfigUpdater.current(context).holidays)
            if (theme.matches(month, day)) return theme;
        return null;
    }
}
