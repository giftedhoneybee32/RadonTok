package cat.narezany.margyt;

import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

final class PauseIcon {

    private static final long SETTLE = 450L, EVERY = 250L;
    private static String aid = "";
    private static long last = Long.MIN_VALUE, stoppedAt, checkedAt;
    private static int steps;

    private PauseIcon() {}

    static void stopped() {
        steps = 0;
        last = Long.MIN_VALUE;
        stoppedAt = SystemClock.uptimeMillis();
    }

    static boolean advanced(String id, long time, long now) {
        if (id == null) return false;
        if (!id.equals(aid) || time < last) {
            aid = id;
            steps = 0;
        } else if (time > last && last != Long.MIN_VALUE) {
            steps++;
        }
        last = time;
        return steps >= 2 && now - stoppedAt >= SETTLE;
    }

    static void playing(Object owner, String id, long time) {
        if (Looper.myLooper() != Looper.getMainLooper()) return;
        long now = SystemClock.uptimeMillis();
        if (!advanced(id, time, now) || now - checkedAt < EVERY) return;
        checkedAt = now;
        try {
            if (!id.equals(NativeRead.aid(NativeRead.get(owner, "LLJJLIIIJLLLLLLLZ")))) return;
            Object found = NativeRead.get(NativeRead.get(owner, "LLLIL"), "LLZZLLIL");
            if (!(found instanceof View)) return;
            View icon = (View) found;
            if (icon.getVisibility() != View.VISIBLE) return;
            icon.animate().cancel();
            icon.setVisibility(View.GONE);
            icon.setAlpha(0f);
        } catch (Throwable error) {
            Diary.detail("pause icon: " + error);
        }
    }
}
