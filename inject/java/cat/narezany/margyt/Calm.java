package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.view.FrameMetrics;
import android.view.View;
import android.view.Window;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.ref.WeakReference;

final class Calm {

    static final String MEASURED = "calm_measured", POWER = "calm_power";
    static final float ENOUGH = 4.8f;
    private static final int WATCHED = 0x7e0c08ed, FRAMES = 500;
    private static final long SLOW = 42_000_000L, WARM = 20_000L, SWIPE = 160L;

    private static volatile Boolean chosen;
    private static volatile long moved;
    private static WeakReference<View> pager = new WeakReference<>(null);
    private static int at;
    private static boolean metered;

    private Calm() {}

    static boolean on() {
        if (DevicePerformance.light()) return true;
        Boolean known = chosen;
        if (known != null) return known;
        Context context = Margy.context();
        if (context == null) return false;
        boolean answer = false;
        try {
            SharedPreferences kept = context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
            answer = !kept.contains(DevicePerformance.KEY)
                    && (kept.getBoolean(MEASURED, false) || DevicePerformance.limited(context) || weak(kept));
        } catch (Throwable error) {
            Diary.detail("calm: " + error);
        }
        chosen = answer;
        return answer;
    }

    static void forget() { chosen = null; }

    static boolean swiping() { return SystemClock.uptimeMillis() - moved < SWIPE; }

    static void feed(View view) {
        if (pager.get() == view) return;
        pager = new WeakReference<>(view);
        at = view.getScrollY();
    }

    static void attach(Activity activity) {
        if (activity == null || !activity.getClass().getName().endsWith(".MainActivity")) return;
        try {
            Window window = activity.getWindow();
            View root = window.getDecorView();
            if (root.getTag(WATCHED) != null) return;
            root.setTag(WATCHED, Boolean.TRUE);
            root.getViewTreeObserver().addOnScrollChangedListener(Calm::scrolled);
            if (Build.VERSION.SDK_INT >= 24 && Design.margy() && !metered && !on()) {
                metered = true;
                Meter.start(window);
            }
        } catch (Throwable error) {
            Diary.detail("calm: " + error);
        }
    }

    private static void scrolled() {
        View view = pager.get();
        if (view == null) return;
        int now = view.getScrollY();
        if (now == at) return;
        at = now;
        moved = SystemClock.uptimeMillis();
    }

    private static boolean weak(SharedPreferences kept) {
        float known = kept.getFloat(POWER, -1f);
        if (known >= 0f) return known > 0f && known < ENOUGH;
        StringBuilder text = new StringBuilder();
        try (BufferedReader in = new BufferedReader(new FileReader("/proc/cpuinfo"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) text.append(line).append('\n');
        } catch (Throwable error) {
            return false;
        }
        float[] speeds = new float[16];
        for (int i = 0; i < speeds.length; i++) speeds[i] = speed(i);
        float power = power(text.toString(), speeds);
        kept.edit().putFloat(POWER, power).apply();
        Diary.detail("calm: power " + power);
        return power > 0f && power < ENOUGH;
    }

    private static float speed(int core) {
        try (BufferedReader in = new BufferedReader(new FileReader("/sys/devices/system/cpu/cpu" + core + "/cpufreq/cpuinfo_max_freq"))) {
            return Long.parseLong(in.readLine().trim()) / 1e6f;
        } catch (Throwable none) {
            return 0f;
        }
    }

    static float power(String info, float[] speeds) {
        int core = -1, maker = 0;
        float best = 0f;
        for (String line : info.split("\n")) {
            int split = line.indexOf(':');
            if (split < 0) continue;
            String name = line.substring(0, split).trim(), value = line.substring(split + 1).trim();
            try {
                if (name.equals("processor")) core = Integer.parseInt(value);
                else if (name.equals("CPU implementer")) maker = Integer.decode(value);
                else if (name.equals("CPU part")) {
                    float speed = core >= 0 && core < speeds.length && speeds[core] > 0f ? speeds[core] : 2f;
                    best = Math.max(best, speed * worth(maker, Integer.decode(value)));
                }
            } catch (NumberFormatException odd) {
                return 0f;
            }
        }
        return best;
    }

    private static float worth(int maker, int part) {
        if (maker == 0x41) switch (part) {
            case 0xd04: return .8f;
            case 0xd03: return 1f;
            case 0xd05: return 1.1f;
            case 0xd46: return 1.2f;
            case 0xd80: return 1.3f;
            case 0xd07: return 1.5f;
            case 0xd08:
            case 0xd09: return 1.7f;
            case 0xd0a: return 2f;
            default: return 3f;
        }
        if (maker == 0x51) switch (part) {
            case 0x201:
            case 0x205:
            case 0x211: return 1.6f;
            case 0x800: return 1.7f;
            case 0x801: return 1f;
            case 0x802: return 2f;
            case 0x803:
            case 0x805: return 1.1f;
            default: return 3f;
        }
        return 3f;
    }

    private static final class Meter implements Window.OnFrameMetricsAvailableListener {
        private final HandlerThread thread;
        private final long since = SystemClock.uptimeMillis();
        private int all, slow;
        private boolean done;

        private Meter(HandlerThread thread) { this.thread = thread; }

        static void start(Window window) {
            HandlerThread thread = new HandlerThread("margyt-calm", android.os.Process.THREAD_PRIORITY_BACKGROUND);
            thread.start();
            window.addOnFrameMetricsAvailableListener(new Meter(thread), new Handler(thread.getLooper()));
        }

        @Override public void onFrameMetricsAvailable(Window window, FrameMetrics frame, int dropped) {
            if (done || !swiping() || SystemClock.uptimeMillis() - since < WARM) return;
            if (frame.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return;
            all++;
            if (frame.getMetric(FrameMetrics.TOTAL_DURATION) > SLOW) slow++;
            if (all < FRAMES) return;
            done = true;
            final boolean heavy = heavy(all, slow);
            Diary.detail("calm: " + slow + " slow of " + all);
            new Handler(Looper.getMainLooper()).post(() -> {
                try { window.removeOnFrameMetricsAvailableListener(this); } catch (RuntimeException gone) { }
                thread.quitSafely();
                if (heavy) keep();
            });
        }
    }

    static boolean heavy(int all, int slow) { return all > 0 && slow * 100 >= all * 12; }

    private static void keep() {
        Context context = Margy.context();
        if (context == null) return;
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit().putBoolean(MEASURED, true).apply();
        forget();
    }
}
