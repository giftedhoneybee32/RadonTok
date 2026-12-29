package cat.narezany.margyt;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;

import cat.narezany.margyt.textanim.Main;

/**
 * Typing animation: «Анимация текста» 12.8 by @mihailkotovski and @mishabotov, which was a
 * ttcuz plugin, built into MargyT in place of the old TypingAnim. The switch stays the old
 * one (typing_anim); everything else is the animation's own settings screen.
 *
 * Bind existing fields on resume and newly added fields through the view and focus hooks.
 */
final class TextAnim {

    private TextAnim() {}

    private static Main main;

    static boolean on() {
        return !Version.LITE && TypingAnim.on(TypingAnim.ON);
    }

    private static Main main() {
        if (main == null) {
            Main created = new Main();
            created.onStart();
            main = created;
        }
        return main;
    }

    static void resumed(Activity activity) {
        if (!on()) return;
        try {
            Main plugin = main();
            Main.enabled = true;
            plugin.onActivityResumed(activity);
            View content = activity.findViewById(android.R.id.content);
            if (content instanceof android.view.ViewGroup)
                plugin.onScreen(activity, (android.view.ViewGroup) content);
            View focused = activity.getCurrentFocus();
            if (focused instanceof EditText) plugin.onView(focused);
        } catch (Throwable error) {
            Diary.note("text animation: " + error);
        }
    }

    static void field(View view) {
        if (!(view instanceof EditText) || main == null || !Main.enabled) return;
        try { main.onView(view); } catch (RuntimeException ignored) {}
    }

    static void destroyed(Activity activity) {
        if (main == null) return;
        try { main.onActivityDestroyed(activity); } catch (Throwable ignored) {}
    }

    /** The switch in the settings: off lets go of every field at once. */
    static void set(boolean on) {
        TypingAnim.set(TypingAnim.ON, on);
        Main.enabled = on;
        if (on) {
            Activity activity = Watch.here();
            if (activity != null) resumed(activity);
        } else if (main != null) {
            try { main.onStop(); } catch (RuntimeException error) { Diary.note("text animation stop: " + error); } finally { main = null; }
        }
    }

    static boolean openSettings(Activity activity) {
        try {
            return main().onOpenSettings(activity);
        } catch (Throwable error) {
            Diary.note("text animation settings: " + error);
            return false;
        }
    }
}
