package cat.narezany.margyt;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Theme the app-owned part of cold start without holding the system splash or blocking input. */
final class RadonSplash {
    private static boolean started;

    static void created(Activity activity) {
        if (started || !activity.getClass().getName().equals(Shots.ENTRY)
                && !activity.getClass().getName().endsWith(".MainActivity")) return;
        started = true;
        if (!RadonStyle.get().splash) return;
        android.view.View decor = activity.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup)) return;
        ViewGroup root = (ViewGroup)decor;
        Bitmap icon = Launcher.preview(Launcher.chosen());
        if (icon == null) return;
        Skin skin = Skin.forSettings(activity);
        FrameLayout overlay = new FrameLayout(activity);
        overlay.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{skin.page, skin.card, skin.page}));
        ImageView mark = new ImageView(activity);
        mark.setImageBitmap(icon);
        float density = activity.getResources().getDisplayMetrics().density;
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(skin.card);
        tile.setCornerRadius(28 * density);
        mark.setBackground(tile);
        mark.setClipToOutline(true);
        int size = Math.round(112 * density);
        overlay.addView(mark, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        root.addView(overlay, new ViewGroup.LayoutParams(-1, -1));
        overlay.postOnAnimation(() -> {
            Runnable remove = () -> root.removeView(overlay);
            if (Motion.enabled(activity))
                overlay.animate().alpha(0f).setStartDelay(90L).setDuration(220L).withEndAction(remove).start();
            else remove.run();
        });
    }
}
