package cat.narezany.margyt;

import android.os.SystemClock;

final class Pace {
    private final long least;
    private final int share;
    private long next;

    Pace(long leastMs, int share) {
        this.least = leastMs * 1_000_000L;
        this.share = share;
    }

    boolean ready() { return SystemClock.elapsedRealtimeNanos() >= next; }

    long rest(long atLeastMs) {
        long left = (next - SystemClock.elapsedRealtimeNanos()) / 1_000_000L;
        return Math.max(atLeastMs, left);
    }

    long start() { return SystemClock.elapsedRealtimeNanos(); }

    void done(long started) {
        long now = SystemClock.elapsedRealtimeNanos();
        next = after(started, now, least, share);
    }

    static long after(long started, long now, long least, int share) {
        return now + Math.max(least, Math.min((now - started) * share, 1_500_000_000L));
    }
}
