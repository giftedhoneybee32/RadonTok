package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.LinkedHashMap;

/** Device-local totals. Getters can expose the same ad through several feed hooks. */
final class Blocked {
    private static final LinkedHashMap<String, Long> recent = new LinkedHashMap<>();
    private static long session;
    private static final String TOTAL = "blocked_total";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("radontok_stats", Context.MODE_PRIVATE);
    }

    static void hidden(Object post) {
        if (post == null) return;
        Object aid = NativeRead.get(post, "getAid");
        record("ad:" + (aid == null || aid.toString().isEmpty() ? System.identityHashCode(post) : aid));
    }

    static void skipped(String aid, long start) {
        record("segment:" + aid + ":" + start);
    }

    private static synchronized void record(String id) {
        Context c = Margy.context();
        if (c == null) return;
        long now = SystemClock.elapsedRealtime();
        Long last = recent.get(id);
        if (last != null && now - last < 30000) return;
        recent.remove(id);
        recent.put(id, now);
        if (recent.size() > 512) recent.remove(recent.keySet().iterator().next());
        session++;
        SharedPreferences p = prefs(c);
        p.edit().putLong(TOTAL, p.getLong(TOTAL, 0) + 1).apply();
    }

    /** Playful display only. One blocked item counts as one point. */
    static synchronized String geiger(Context context) {
        return Text.pick("За сеанс ", "За сеанс ", "Session ") + session
                + Text.pick("  ·  Всего ", "  ·  Усього ", "  ·  Total ") + prefs(context).getLong(TOTAL, 0)
                + Text.pick(" мкЗв", " мкЗв", " µSv");
    }

    static synchronized String summary(Context context) {
        return Text.pick("За сеанс ", "За сеанс ", "Session ") + session
                + Text.pick("   ·   Всего ", "   ·   Усього ", "   ·   All time ") + prefs(context).getLong(TOTAL, 0);
    }
}
