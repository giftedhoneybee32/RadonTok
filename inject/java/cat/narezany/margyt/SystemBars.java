package cat.narezany.margyt;

import android.app.Activity;
import android.view.View;
import android.view.Window;

final class SystemBars {
    private SystemBars() {}

    // One owner per edge. Combining IME and system bars must never sum their heights.
    static android.graphics.Rect safe(android.view.WindowInsets insets) {
        android.graphics.Rect area = new android.graphics.Rect();
        if (insets == null) return area;
        int sdk = android.os.Build.VERSION.SDK_INT;
        if (sdk >= 30) {
            android.graphics.Insets edges = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout()
                    | android.view.WindowInsets.Type.mandatorySystemGestures()
                    | android.view.WindowInsets.Type.ime());
            area.set(edges.left, edges.top, edges.right, edges.bottom);
        } else {
            area.set(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            if (sdk >= 28 && insets.getDisplayCutout() != null) {
                android.view.DisplayCutout cut = insets.getDisplayCutout();
                area.left = Math.max(area.left, cut.getSafeInsetLeft());
                area.right = Math.max(area.right, cut.getSafeInsetRight());
                area.top = Math.max(area.top, cut.getSafeInsetTop());
                area.bottom = Math.max(area.bottom, cut.getSafeInsetBottom());
            }
            if (sdk >= 29) area.bottom = Math.max(area.bottom, insets.getMandatorySystemGestureInsets().bottom);
        }
        return area;
    }

    static void fit(View content) {
        int left = content.getPaddingLeft(), top = content.getPaddingTop();
        int right = content.getPaddingRight(), bottom = content.getPaddingBottom();
        content.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Rect area = safe(insets);
            view.setPadding(left + area.left, top + area.top, right + area.right, bottom + area.bottom);
            return insets;
        });
        content.requestApplyInsets();
    }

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
