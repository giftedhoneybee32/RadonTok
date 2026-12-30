package cat.narezany.margyt;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Debug;
import android.os.SystemClock;

import java.io.File;

final class HeapPull extends BroadcastReceiver {
    private static final String HEAP = "cat.narezany.margyt.HEAP", SCREENS = "cat.narezany.margyt.SCREENS";
    private static boolean armed;

    private HeapPull() {}

    static void arm(Context context) {
        if (!Version.DIAG || armed || context == null) return;
        armed = true;
        try {
            IntentFilter filter = new IntentFilter(HEAP);
            filter.addAction(SCREENS);
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(new HeapPull(), filter, Context.RECEIVER_EXPORTED);
            else context.registerReceiver(new HeapPull(), filter);
        } catch (Throwable error) {
            Diary.note("heap pull: " + error);
        }
    }

    @Override public void onReceive(Context context, Intent intent) {
        final boolean heap = HEAP.equals(intent.getAction());
        final File folder = context.getExternalFilesDir(null);
        if (folder == null) return;
        new Thread(() -> {
            try {
                if (heap) Runtime.getRuntime().gc();
                System.runFinalization();
                SystemClock.sleep(1500);
                Runtime.getRuntime().gc();
                SystemClock.sleep(500);
                Net.save(new File(folder, "margy-screens.json"), (LeakWatch.report(false) + "\n" + Births.report() + "\nburied " + Grave.buried).getBytes("UTF-8"));
                if (!heap) return;
                File file = new File(folder, "margy.hprof");
                file.delete();
                Debug.dumpHprofData(file.getAbsolutePath());
                Net.save(new File(folder, "margy.done"), String.valueOf(file.length()).getBytes("UTF-8"));
            } catch (Throwable error) {
                Diary.note("heap pull: " + error);
            }
        }, "margyt-heap").start();
    }
}
