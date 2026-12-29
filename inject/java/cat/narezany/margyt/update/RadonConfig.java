package cat.narezany.margyt.update;

import cat.narezany.margyt.holiday.HolidayTheme;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** One validated generation of the three data files. */
public final class RadonConfig {
    public final int revision;
    public final String[][] countries;
    public final String[] defaultCountry;
    public final List<String> pinned;
    public final boolean holidaysEnabled;
    public final List<HolidayTheme> holidays;

    public static final RadonConfig FALLBACK = new RadonConfig();

    private RadonConfig() {
        revision = 0;
        defaultCountry = new String[]{"us", "310410", "AT&T", "United States"};
        countries = new String[][]{defaultCountry};
        pinned = Collections.singletonList("us");
        holidaysEnabled = false;
        holidays = Collections.emptyList();
    }

    public RadonConfig(JSONObject config, JSONArray rows, JSONArray events) throws Exception {
        revision = config.getInt("revision");
        if (config.getInt("schema") != 1 || revision < 1 || rows.length() > 250 || events.length() > 100)
            throw new IllegalArgumentException("Unsupported RadonTok data");
        Set<String> valid = new HashSet<>(Arrays.asList(Locale.getISOCountries()));
        Map<String, String[]> byIso = new HashMap<>();
        countries = new String[rows.length()][];
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String iso = row.getString("iso"), code = row.getString("mccmnc");
            if (!iso.matches("[a-z]{2}") || !valid.contains(iso.toUpperCase(Locale.ROOT))
                    || byIso.containsKey(iso) || !code.matches("[0-9]{5,6}"))
                throw new IllegalArgumentException("Invalid country " + iso);
            countries[i] = new String[]{iso, code, label(row, "carrier"), label(row, "name")};
            byIso.put(iso, countries[i]);
        }
        defaultCountry = byIso.get(config.getString("defaultRegion"));
        if (defaultCountry == null) throw new IllegalArgumentException("Missing default region");
        JSONArray pins = config.getJSONArray("pinnedRegions");
        List<String> first = new ArrayList<>();
        for (int i = 0; i < pins.length(); i++) {
            String iso = pins.getString(i);
            if (!byIso.containsKey(iso) || first.contains(iso)) throw new IllegalArgumentException("Invalid pin");
            first.add(iso);
        }
        pinned = Collections.unmodifiableList(first);
        holidaysEnabled = config.getBoolean("holidayThemes");
        List<HolidayTheme> themes = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < events.length(); i++) {
            HolidayTheme theme = new HolidayTheme(events.getJSONObject(i));
            if (!ids.add(theme.id)) throw new IllegalArgumentException("Duplicate holiday");
            themes.add(theme);
        }
        holidays = Collections.unmodifiableList(themes);
    }

    private static String label(JSONObject row, String key) throws Exception {
        String value = row.getString(key).trim();
        if (value.isEmpty() || value.length() > 100) throw new IllegalArgumentException(key);
        return value;
    }
}
