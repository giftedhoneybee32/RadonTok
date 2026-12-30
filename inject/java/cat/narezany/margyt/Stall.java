package cat.narezany.margyt;

import android.content.Context;
import android.os.Build;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONObject;

import java.util.Map;

final class Stall {
    static final long REST = 1500L, STEP = 400L, STUCK = 4000L;
    private static final int MOST = 2, DEEP = 45;
    private static volatile int answered;
    private static boolean watching;

    private Stall() {}

    static synchronized void watch(Context context) {
        if (watching || context == null) return;
        watching = true;
        Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
        Thread watcher = new Thread(() -> look(app), "margyt-stall");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void look(Context app) {
        Handler main = new Handler(Looper.getMainLooper());
        Runnable answer = () -> answered++;
        int told = 0;
        while (told < MOST) {
            try {
                Thread.sleep(REST);
                if (Watch.here() == null || !CrashReports.enabled(app)) continue;
                int before = answered;
                main.post(answer);
                long asked = SystemClock.uptimeMillis();
                int looks = 0;
                StringBuilder seen = new StringBuilder();
                while (answered == before && Watch.here() != null) {
                    Thread.sleep(STEP);
                    looks++;
                    long waited = SystemClock.uptimeMillis() - asked;
                    if (!stuck(waited, looks) || Debug.isDebuggerConnected()) continue;
                    seen.append("main thread after ").append(waited).append(" ms, ").append(Looper.getMainLooper().getThread().getState()).append('\n');
                    stack(seen, Looper.getMainLooper().getThread().getStackTrace(), DEEP);
                    if (looks % 3 == 0 || looks > 14) {
                        others(seen);
                        tell(app, waited, seen.toString());
                        told++;
                        while (answered == before) Thread.sleep(REST);
                    }
                }
            } catch (InterruptedException gone) {
                return;
            } catch (Throwable error) {
                Diary.note("stall: " + error);
            }
        }
    }

    static boolean stuck(long waited, int looks) { return waited >= STUCK && looks >= STUCK / STEP / 2; }

    private static void stack(StringBuilder out, StackTraceElement[] stack, int most) {
        for (int i = 0; i < stack.length && i < most; i++) out.append(" at ").append(stack[i]).append('\n');
    }

    private static void others(StringBuilder out) {
        int shown = 0;
        for (Map.Entry<Thread, StackTraceElement[]> one : Thread.getAllStackTraces().entrySet()) {
            if (shown >= 4 || one.getKey() == Looper.getMainLooper().getThread() || one.getKey() == Thread.currentThread()) continue;
            boolean ours = false;
            for (StackTraceElement at : one.getValue()) if (at.getClassName().startsWith("cat.narezany.")) ours = true;
            if (!ours) continue;
            shown++;
            out.append("other thread, ").append(one.getKey().getState()).append('\n');
            stack(out, one.getValue(), 14);
        }
    }

    private static void tell(Context app, long waited, String seen) throws Exception {
        Runtime runtime = Runtime.getRuntime();
        JSONObject memory = new JSONObject().put("javaHeapMb", (runtime.totalMemory() - runtime.freeMemory()) >> 20).put("javaHeapMaxMb", runtime.maxMemory() >> 20)
                .put("nativeHeapMb", Debug.getNativeHeapAllocatedSize() >> 20).put("gcCount", Debug.getRuntimeStat("art.gc.gc-count"))
                .put("gcTimeMs", Debug.getRuntimeStat("art.gc.gc-time")).put("blockingGcCount", Debug.getRuntimeStat("art.gc.blocking-gc-count"))
                .put("blockingGcTimeMs", Debug.getRuntimeStat("art.gc.blocking-gc-time")).put("uptimeSeconds", (SystemClock.uptimeMillis() - BORN) / 1000)
                .put("screens", LeakWatch.report(false));
        JSONObject meta = new JSONObject().put("crash", new JSONObject().put("type", "Freeze").put("fatal", false).put("site", "stall").put("waitedMs", waited))
                .put("device", new JSONObject().put("manufacturer", Build.MANUFACTURER).put("model", Build.MODEL)).put("memory", memory)
                .put("mod", new JSONObject().put("version", Version.MOD).put("tiktok", Version.TIKTOK)).put("features", ExitReports.features(app)).put("handler", "stall");
        String id = java.util.UUID.randomUUID().toString();
        JSONObject body = new JSONObject().put("id", id).put("time", System.currentTimeMillis()).put("sdk", Build.VERSION.SDK_INT).put("version", Version.MOD).put("meta", meta);
        CrashReports.keep(id, body, "Freeze " + waited + " ms\n" + seen);
    }

    private static final long BORN = SystemClock.uptimeMillis();
}
