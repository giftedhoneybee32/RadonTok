package cat.narezany.margyt;

import android.app.Activity;
import android.view.View;
import android.view.Window;

final class SystemBars {
    private SystemBars() {}

    static boolean is(View view) {
        int id = view == null ? 0 : view.getId();
        return id == android.R.id.navigationBarBackground || id == android.R.id.statusBarBackground;
    }

    static int under(int colour) {
        if (colour >>> 24 != 0xFF || !neutral(colour)) return colour;
        return 0xFF000000 | (NavBar.bright(colour) > .5f ? Ink.body() : Ink.nightBody());
    }

    private static boolean neutral(int colour) {
        int r = colour >> 16 & 255, g = colour >> 8 & 255, b = colour & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 48;
    }

    static int asked(Window window, int colour, int otherwise) {
        try {
            return InkTok.wanted() && NavBar.over(window.getDecorView()) ? under(colour) : otherwise;
        } catch (RuntimeException error) {
            return otherwise;
        }
    }

    static void keep(View bar) {
        Activity activity = Ink.activity(bar.getContext());
        Window window = activity == null ? null : activity.getWindow();
        if (window == null) return;
        int now = window.getNavigationBarColor(), want = under(now);
        if (want != now) window.setNavigationBarColor(want);
        if (android.os.Build.VERSION.SDK_INT >= 29 && window.isNavigationBarContrastEnforced()) window.setNavigationBarContrastEnforced(false);
    }
}
