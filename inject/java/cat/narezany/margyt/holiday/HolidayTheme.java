package cat.narezany.margyt.holiday;

import org.json.JSONObject;

/** Inclusive annual interval. The first matching entry wins. */
public final class HolidayTheme {
    public final String id;
    public final int tint, page, secondary, detail;
    public final String locale, ru, en;
    private final int start, end;

    public HolidayTheme(JSONObject item) throws Exception {
        id = item.getString("id");
        String color = item.getString("tint");
        if (!id.matches("[a-z0-9_]{1,48}") || !color.matches("#[0-9a-fA-F]{6}"))
            throw new IllegalArgumentException("Invalid holiday");
        tint = 0xff000000 | Integer.parseInt(color.substring(1), 16);
        locale = item.optString("locale", "en");
        ru = item.optString("ru", id);
        en = item.optString("en", id);
        page = android.graphics.Color.parseColor(item.optString("page", "#14171B"));
        secondary = android.graphics.Color.parseColor(item.optString("secondary", color));
        detail = android.graphics.Color.parseColor(item.optString("detail", "#FFFFFF"));
        start = date(item.getString("start"));
        end = date(item.getString("end"));
    }

    private static int date(String value) {
        if (!value.matches("[0-9]{2}-[0-9]{2}")) throw new IllegalArgumentException(value);
        int m = Integer.parseInt(value.substring(0, 2)), d = Integer.parseInt(value.substring(3));
        int[] days = {0,31,29,31,30,31,30,31,31,30,31,30,31};
        if (m < 1 || m > 12 || d < 1 || d > days[m]) throw new IllegalArgumentException(value);
        return m * 100 + d;
    }

    public boolean activeOn(String language, java.util.Calendar now) {
        if (!locale.equals(language)) return false;
        if ("thanksgiving".equals(id) && now.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.THURSDAY)
            return false;
        return matches(now.get(java.util.Calendar.MONTH) + 1, now.get(java.util.Calendar.DAY_OF_MONTH));
    }

    public boolean matches(int month, int day) {
        int date = month * 100 + day;
        return start <= end ? date >= start && date <= end : date >= start || date <= end;
    }
}
