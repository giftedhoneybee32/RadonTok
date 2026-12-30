package cat.narezany.margyt;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

final class ArtTrial {
    private static final long PROVED = 6000L;

    private ArtTrial() {}

    private static File file(Context context) { return new File(context.getFilesDir(), "margyt-art-trial"); }

    private static String key() { return Version.MOD + "|" + Build.FINGERPRINT; }

    static boolean allowed(Context context) {
        try {
            int failed = failed(read(file(context)), key());
            return failed == 0 || failed == 1 && !fell(context);
        } catch (Throwable error) {
            return true;
        }
    }

    static int failed(String said, String key) {
        if (said == null) return 0;
        int cut = said.indexOf('\n');
        if (cut < 0 || !said.substring(cut + 1).equals(key)) return 0;
        try { return Integer.parseInt(said.substring(0, cut)); } catch (NumberFormatException broken) { return 0; }
    }

    private static boolean fell(Context context) {
        if (Build.VERSION.SDK_INT < 30) return true;
        try {
            ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            List<ApplicationExitInfo> past = manager.getHistoricalProcessExitReasons(null, 0, 1);
            return !past.isEmpty() && past.get(0).getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE;
        } catch (Throwable error) {
            return true;
        }
    }

    static void begin(Context context) {
        try {
            File file = file(context);
            Files.write(file.toPath(), (failed(read(file), key()) + 1 + "\n" + key()).getBytes("UTF-8"));
            new Handler(Looper.getMainLooper()).postDelayed(() -> file.delete(), PROVED);
        } catch (Throwable error) {
            Diary.note("art trial: " + error);
        }
    }

    private static String read(File file) throws Exception {
        return file.exists() ? new String(Files.readAllBytes(file.toPath()), "UTF-8") : null;
    }
}
