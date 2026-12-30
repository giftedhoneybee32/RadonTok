package cat.narezany.margyt;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONObject;

final class ExitReports {
    private static final String STORE = "margyt-exit-reports";
    private static final String SESSION = java.util.UUID.randomUUID().toString();

    private ExitReports() {}

    static boolean enabled(Context app) {
        return CrashReports.enabled(app) && app.getSharedPreferences(STORE, 0).getBoolean("allow", false);
    }

    static synchronized void set(Context app, boolean allow) {
        SharedPreferences store = app.getSharedPreferences(STORE, 0);
        store.edit().clear().apply();
        if (allow && CrashReports.enabled(app)) arm(store);
        else CrashReports.discardExtra();
    }

    private static void arm(SharedPreferences store) {
        store.edit().putBoolean("allow", true).putString("session", SESSION)
                .putString("version", Version.MOD).putInt("pid", android.os.Process.myPid())
                .putLong("since", System.currentTimeMillis()).apply();
    }

    static String session() { return SESSION; }

    static JSONObject features(Context app) throws Exception {
        SharedPreferences p = app.getSharedPreferences(Margy.PREFS, 0);
        return new JSONObject().put("art", Version.ART)
                .put("badges", p.getBoolean(Badges.KEY, true))
                .put("dim", p.getBoolean(Dim.KEY_ON, false))
                .put("comments", p.getBoolean(CommentStyle.KEY, true))
                .put("feed", p.getBoolean(Md3.KEY_FEED, false))
                .put("inbox", p.getBoolean(Md3.KEY_INBOX, true))
                .put("profile", p.getBoolean(Md3.KEY_PROFILE, true));
    }

    static void collect(Context app) throws Exception {
        if (Build.VERSION.SDK_INT < 30 || !enabled(app)) return;
        String old;
        int pid;
        long since;
        long now = System.currentTimeMillis();
        synchronized (ExitReports.class) {
            SharedPreferences p = app.getSharedPreferences(STORE, 0);
            if (!enabled(app)) return;
            old = p.getString("session", "");
            if (SESSION.equals(old)) return;
            pid = p.getInt("pid", 0);
            since = p.getLong("since", 0);
            boolean same = Version.MOD.equals(p.getString("version", ""));
            arm(p);
            if (!same || pid <= 0 || since <= 0 || since >= now || !old.matches("[a-f0-9-]{36}")) return;
        }
        if (!CrashReports.recorded(old)) Api30.collect(app, old, pid, since, now);
    }

    private static final class Api30 {
        static String category(int reason) {
            switch (reason) {
                case ApplicationExitInfo.REASON_CRASH_NATIVE: return "NativeCrash";
                case ApplicationExitInfo.REASON_CRASH: return "JavaCrashWithoutStack";
                case ApplicationExitInfo.REASON_ANR: return "ANR";
                case ApplicationExitInfo.REASON_LOW_MEMORY: return "LowMemoryKill";
                default: return null;
            }
        }

        private static String trace(ApplicationExitInfo event) {
            try {
                boolean anr = event.getReason() == ApplicationExitInfo.REASON_ANR;
                if (!anr && event.getReason() != ApplicationExitInfo.REASON_CRASH_NATIVE) return " (Android exit record, no stack)";
                String said = ExitTrace.read(event.getTraceInputStream(), anr);
                return said.isEmpty() ? " (Android exit record, no stack)" : "\n" + said;
            } catch (Throwable error) {
                return " (Android exit record, no stack)";
            }
        }

        static void collect(Context app, String id, int pid, long since, long now) throws Exception {
            ActivityManager manager = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
            if (manager == null) return;
            String name = app.getPackageName();
            for (ApplicationExitInfo event : manager.getHistoricalProcessExitReasons(name, pid, 8)) {
                long time = event.getTimestamp();
                if (event.getPid() != pid || !name.equals(event.getProcessName()) || time < since || time >= now) continue;
                String type = category(event.getReason());
                if (type == null || !enabled(app)) return;
                JSONObject crash = new JSONObject().put("type", type).put("fatal", true).put("site", "ApplicationExitInfo");
                JSONObject memory = new JSONObject().put("pssMb", event.getPss() / 1024).put("rssMb", event.getRss() / 1024);
                JSONObject mod = new JSONObject().put("version", Version.MOD).put("tiktok", Version.TIKTOK);
                JSONObject meta = new JSONObject().put("crash", crash).put("memory", memory)
                        .put("mod", mod).put("handler", "ApplicationExitInfo").put("importance", event.getImportance());
                JSONObject body = new JSONObject().put("id", id).put("time", time).put("sdk", Build.VERSION.SDK_INT)
                        .put("version", Version.MOD).put("meta", meta).put("stack", type + trace(event));
                synchronized (ExitReports.class) {
                    if (enabled(app) && !CrashReports.recorded(id)) CrashReports.keep(id, body, body.getString("stack"));
                }
                return;
            }
        }
    }
}
