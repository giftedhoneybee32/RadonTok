package cat.narezany.margyt;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;

final class Bubbles {
    private Bubbles() {}

    private static final int ORIGINAL = 0x4D427562;

    static void bound(ViewGroup root) {
        try {
            View holder = holder(root, 0);
            if (holder == null) return;
            boolean wanted = Design.frosted() && ChatM3.isEnabled();
            Drawable now = holder.getBackground();
            Object kept = holder.getTag(ORIGINAL);
            if (!wanted) {
                if (now instanceof Face && kept instanceof Drawable) holder.setBackground((Drawable) kept);
                return;
            }
            if (now instanceof Face) return;
            GradientDrawable shape = shape(now);
            int colour = colour(now, shape);
            if (colour == 0 || (colour >>> 24) < 0x40) return;
            float[] radii = radii(shape, holder);
            holder.setTag(ORIGINAL, now);
            holder.setBackground(Face.of(Face.SURFACE, colour, radii));
        } catch (Throwable error) {
            Diary.detail("bubbles: " + error);
        }
    }

    private static View holder(View view, int depth) {
        if (view == null || depth > 2) return null;
        Drawable background = view.getBackground();
        if (background instanceof Face || colour(background, shape(background)) != 0) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = holder(group.getChildAt(i), depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static GradientDrawable shape(Drawable drawable) {
        if (drawable instanceof GradientDrawable) return (GradientDrawable) drawable;
        if (drawable instanceof LayerDrawable) {
            LayerDrawable layers = (LayerDrawable) drawable;
            for (int i = 0; i < layers.getNumberOfLayers(); i++) {
                if (layers.getId(i) == android.R.id.mask) continue;
                GradientDrawable found = shape(layers.getDrawable(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    static int solid(Drawable drawable) {
        return colour(drawable, shape(drawable));
    }

    private static int colour(Drawable drawable, GradientDrawable shape) {
        if (drawable instanceof ColorDrawable) return ((ColorDrawable) drawable).getColor();
        if (shape == null || android.os.Build.VERSION.SDK_INT < 24) return 0;
        android.content.res.ColorStateList fill = shape.getColor();
        if (fill != null) return fill.getDefaultColor();
        int[] colours = shape.getColors();
        return colours != null && colours.length > 0 ? colours[0] : 0;
    }

    private static float[] radii(GradientDrawable shape, View view) {
        float fallback = 18f * view.getResources().getDisplayMetrics().density;
        if (shape != null && android.os.Build.VERSION.SDK_INT >= 24) {
            float[] given = null;
            try {
                given = shape.getCornerRadii();
            } catch (RuntimeException ignored) {
            }
            if (given != null && given.length == 8) return given.clone();
            float one = shape.getCornerRadius();
            if (one > 0) fallback = one;
        }
        return new float[]{fallback, fallback, fallback, fallback, fallback, fallback, fallback, fallback};
    }
}
