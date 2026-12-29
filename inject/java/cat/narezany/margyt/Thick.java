package cat.narezany.margyt;

import android.content.Context;

final class Thick {

    static final int USUAL = 50;
    private static final String KEY = "ink_thickness";
    private static final float WATER = .3f, HONEY = 2.6f;

    private static int chosen = -1;
    private static float now = 1f;

    private Thick() {}

    static int chosen() {
        if (chosen >= 0) return chosen;
        Context context = Margy.context();
        if (context == null) return USUAL;
        take(context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getInt(KEY, USUAL));
        return chosen;
    }

    static void choose(int value) {
        take(value);
        Context context = Margy.context();
        if (context != null) context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, chosen).apply();
    }

    static void take(int value) {
        chosen = Math.max(0, Math.min(100, value));
        now = of(chosen);
    }

    static float of(int value) {
        if (Math.abs(value - USUAL) <= 3) return 1f;
        float at = value / 50f;
        return at < 1f ? WATER + (1f - WATER) * at : 1f + (HONEY - 1f) * (at - 1f);
    }

    static String word(int value) {
        if (value < 22) return "как вода";
        if (value < 47) return "пожиже";
        if (value <= 53) return "обычная";
        if (value < 80) return "погуще";
        return "как мёд";
    }

    static float now() {
        if (chosen < 0) chosen();
        return Design.margy() ? now : 1f;
    }

    static float drag(float k, float c) { return drag(k, c, now()); }

    static float drag(float k, float c, float thick) {
        if (thick == 1f || k <= 0f) return c;
        float edge = 2f * (float) Math.sqrt(k), own = c / edge;
        if (thick < 1f) {
            float loose = own < .62f ? .13f + .43f * Math.max(0f, Math.min(1f, (own - .42f) / .2f)) : .5f + (own - .5f) * .5f;
            return edge * Math.max(Math.min(own, loose), own * thick);
        }
        float heavy = own < .5f ? 1.2f : 1.6f;
        return edge * Math.min(Math.max(own, heavy), own * thick);
    }

    static long time(long usual) {
        float thick = now();
        if (thick == 1f) return usual;
        return Math.round(usual * (thick < 1f ? .75f + .25f * (thick - WATER) / (1f - WATER) : 1f + .7f * (thick - 1f) / (HONEY - 1f)));
    }
}
