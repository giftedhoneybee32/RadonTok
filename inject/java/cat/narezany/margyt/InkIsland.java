package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import java.lang.ref.WeakReference;

final class InkIsland {

    private static Dialog window, stop, saying;
    private static InkDrop drop, word;
    private static WeakReference<Activity> owner = new WeakReference<>(null);
    private static boolean begun;
    private static volatile long got, whole;

    private InkIsland() {}

    private static long coming;
    private static InkDrop waiting;

    static float expect(Activity activity) {
        float d = activity.getResources().getDisplayMetrics().density;
        coming = android.os.SystemClock.uptimeMillis() + 1600L;
        return (top(activity) + 38f) * d;
    }

    static void landed() {
        coming = 0L;
        InkDrop ready = waiting;
        waiting = null;
        if (ready != null && ready == drop) ready.arrive();
        else if (drop != null) drop.bump();
    }

    static void size(long done, long total) {
        got = done;
        whole = total;
    }

    private static float top(Activity activity) {
        float d = activity.getResources().getDisplayMetrics().density;
        int px = 0;
        try {
            android.view.WindowInsets insets = activity.getWindow().getDecorView().getRootWindowInsets();
            if (insets != null) px = android.os.Build.VERSION.SDK_INT >= 30
                    ? insets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.displayCutout()).top
                    : insets.getStableInsetTop();
        } catch (Throwable ignored) {
        }
        return Ink.clamp(px / d, 24f, 60f);
    }

    private static Dialog open(Activity activity, View view, int height, boolean touch) {
        Dialog dialog = new Dialog(activity);
        Window win = dialog.getWindow();
        if (win == null) return null;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.setDimAmount(0f);
        win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        win.setWindowAnimations(0);
        win.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
                | (touch ? 0 : WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE));
        dialog.setContentView(view, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dialog.setCanceledOnTouchOutside(false);
        win.getDecorView().setPadding(0, 0, 0, 0);
        WindowManager.LayoutParams at = win.getAttributes();
        at.width = touch ? height : ViewGroup.LayoutParams.MATCH_PARENT;
        at.height = height;
        at.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        if (android.os.Build.VERSION.SDK_INT >= 28) at.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            at.setFitInsetsTypes(0);
            win.setDecorFitsSystemWindows(false);
        }
        win.setAttributes(at);
        return dialog;
    }

    static void progress(Activity activity, String line, int percent) {
        try {
            if (drop != null && window != null && window.isShowing() && owner.get() == activity && !drop.leaving()) {
                feed(line, percent);
                return;
            }
            hide();
            float d = activity.getResources().getDisplayMetrics().density, top = top(activity);
            final InkDrop made = new InkDrop(activity, top, 0f);
            Dialog dialog = open(activity, made, Math.round(InkDrop.height(top) * d), false);
            if (dialog == null) return;
            drop = made;
            window = dialog;
            owner = new WeakReference<>(activity);
            made.onGone(() -> { if (drop == made) hide(); });
            made.onSettled(InkIsland::cross);
            dialog.show();
            boolean calm = begun || !Motion.enabled(activity);
            begun = true;
            feed(line, percent);
            if (android.os.SystemClock.uptimeMillis() < coming) {
                waiting = made;
                made.postDelayed(() -> { if (waiting == made) landed(); }, 1700L);
            } else if (calm) { made.resume(percent < 0 ? .08f : percent / 100f); made.post(InkIsland::cross); }
            else made.start();
        } catch (Throwable error) {
            Diary.note("ink progress: " + error);
        }
    }

    private static void feed(String line, int percent) {
        InkDrop now = drop;
        if (now == null) return;
        String second = whole > 0 && got <= whole && percent >= 0
                ? megabytes(got) + Local.of(" из ") + megabytes(whole) + Local.of(" МБ") : percent >= 0 ? percent + "%" : "";
        boolean can = !DownloadTasks.cancellable().isEmpty();
        now.words(line, second, can);
        now.goal(percent < 0 ? .08f : percent / 100f);
        if (now.barred()) cross();
    }

    private static String megabytes(long bytes) {
        float value = bytes / 1048576f;
        return value < 10f ? String.format(java.util.Locale.ROOT, "%.1f", value).replace('.', Text.language3() == 2 ? '.' : ',') : String.valueOf(Math.round(value));
    }

    private static void cross() {
        Activity activity = owner.get();
        boolean wanted = drop != null && drop.barred() && activity != null && !activity.isFinishing() && !DownloadTasks.cancellable().isEmpty();
        if (!wanted) { uncross(); return; }
        if (stop != null) return;
        try {
            float d = activity.getResources().getDisplayMetrics().density;
            View tap = new View(activity);
            tap.setContentDescription(Local.of("Отменить"));
            tap.setOnClickListener(v -> Screen.stop());
            int side = Math.round(46 * d);
            Dialog dialog = open(activity, tap, side, true);
            if (dialog == null) return;
            WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
            at.x = Math.round((drop.right() - 28f) * d);
            at.y = Math.round(drop.centre() * d) - side / 2;
            dialog.getWindow().setAttributes(at);
            stop = dialog;
            dialog.show();
        } catch (Throwable error) {
            Diary.note("ink stop: " + error);
        }
    }

    private static void uncross() {
        Dialog old = stop;
        stop = null;
        close(old);
    }

    static void done(String note) {
        begun = false;
        got = whole = 0;
        uncross();
        if (drop == null) return;
        if (waiting == drop) landed();
        drop.finish(note);
    }

    static void gone() {
        begun = false;
        got = whole = 0;
        uncross();
        if (drop == null) return;
        if (waiting == drop) { waiting = null; hide(); return; }
        if (Motion.enabled(drop.getContext())) drop.retreat();
        else hide();
    }

    static void hide() {
        uncross();
        Dialog old = window;
        window = null;
        drop = null;
        owner = new WeakReference<>(null);
        close(old);
    }

    static void hush() {
        Dialog old = saying;
        saying = null;
        word = null;
        close(old);
    }

    static boolean say(Activity activity, String text, long life) {
        try {
            hush();
            android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            float d = metrics.density, top = top(activity);
            boolean busy = drop != null && window != null && window.isShowing();
            final InkDrop made = new InkDrop(activity, top, busy ? 64f : 0f);
            made.message(text, metrics.widthPixels / d);
            final Dialog dialog = open(activity, made, Math.round((InkDrop.height(top) + 64f) * d), false);
            if (dialog == null) return false;
            saying = dialog;
            word = made;
            made.onGone(() -> { if (saying == dialog) hush(); else close(dialog); });
            dialog.show();
            if (Motion.enabled(activity)) {
                made.start();
                made.postDelayed(made::retreat, life + 700L);
            } else {
                made.resume(0f);
                made.postDelayed(() -> { if (saying == dialog) hush(); }, life + 300L);
            }
            return true;
        } catch (Throwable error) {
            Diary.note("ink say: " + error);
            return false;
        }
    }

    private static void close(Dialog dialog) {
        try { if (dialog != null && dialog.isShowing()) dialog.dismiss(); } catch (Throwable ignored) { }
    }

    static void tasks(final Activity activity){
        if(activity==null||activity.isFinishing())return;
        Panel panel=Panel.with(activity,Skin.remembered(activity),Local.of("Задачи"));
        java.util.List<DownloadTasks.Task> all=DownloadTasks.snapshot();
        if(all.isEmpty())panel.text(Local.of("Нет сетевых задач"));
        for(int i=all.size()-1;i>=0;i--){final DownloadTasks.Task t=all.get(i);
            String state=t.state+(t.percent>=0&&t.cancel?", "+t.percent+"%":"");
            panel.item(t.cancel?"close":t.retry?"restore":"check",t.label,t.cancel?state+". "+Local.of("Отменить"):t.retry?state+". "+Local.of("Повторить"):state,null,()->{if(t.cancel){DownloadTasks.cancel(t.key);Screen.progressGone(t.key);}else if(t.retry)DownloadTasks.retry(t.key);});
        }
        panel.quiet(Text.CLOSE,null).show();
    }
}
