package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class OwnLike {
    private OwnLike() {}

    static final String KEY = "own_like";
    private static final int SIDE = 512;
    private static volatile Boolean on;
    private static volatile Bitmap picture;
    private static final Map<View, Integer> RESTING = new ViewMap<>();
    private static final Map<View, Worn> WORN = new ViewMap<>();
    private static long looked;

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, 0);
    }

    static File file(Context context) { return new File(context.getFilesDir(), "margyt-like.png"); }

    static boolean chosen() {
        Context context = Margy.context();
        return context != null && file(context).exists();
    }

    static boolean on() {
        Boolean known = on;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null || Version.LITE) return false;
        return on = prefs.getBoolean(KEY, false) && picture() != null;
    }

    static void set(boolean value) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY, value).apply();
        on = null;
        if (!on()) undress();
    }

    static Bitmap picture() {
        Bitmap known = picture;
        if (known != null) return known;
        Context context = Margy.context();
        if (context == null || !file(context).exists()) return null;
        return picture = BitmapFactory.decodeFile(file(context).getPath());
    }

    static boolean take(Context context, Uri from) {
        try {
            BitmapFactory.Options read = new BitmapFactory.Options();
            read.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(from)) { BitmapFactory.decodeStream(in, null, read); }
            if (read.outWidth <= 0 || read.outHeight <= 0) return false;
            int sample = 1;
            while (Math.max(read.outWidth, read.outHeight) / (sample * 2) >= SIDE) sample *= 2;
            read = new BitmapFactory.Options();
            read.inSampleSize = sample;
            read.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap got;
            try (InputStream in = context.getContentResolver().openInputStream(from)) { got = BitmapFactory.decodeStream(in, null, read); }
            if (got == null) return false;
            int turn = turned(context, from);
            if (turn != 0) {
                android.graphics.Matrix matrix = new android.graphics.Matrix();
                matrix.setRotate(turn);
                got = Bitmap.createBitmap(got, 0, 0, got.getWidth(), got.getHeight(), matrix, true);
            }
            got = trimmed(got);
            float scale = Math.min(1f, SIDE / (float) Math.max(got.getWidth(), got.getHeight()));
            if (scale < 1f) got = Bitmap.createScaledBitmap(got, Math.max(1, Math.round(got.getWidth() * scale)), Math.max(1, Math.round(got.getHeight() * scale)), true);
            try (FileOutputStream out = new FileOutputStream(file(context))) { got.compress(Bitmap.CompressFormat.PNG, 100, out); }
            picture = got;
            on = null;
            looked = 0L;
            return true;
        } catch (Throwable error) {
            Diary.note("own like: " + error);
            return false;
        }
    }

    private static int turned(Context context, Uri from) {
        try (InputStream in = context.getContentResolver().openInputStream(from)) {
            int way = new android.media.ExifInterface(in).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
            return way == 6 ? 90 : way == 3 ? 180 : way == 8 ? 270 : 0;
        } catch (Throwable none) {
            return 0;
        }
    }

    static Bitmap trimmed(Bitmap from) {
        if (!from.hasAlpha()) return from;
        int w = from.getWidth(), h = from.getHeight();
        int[] row = new int[w];
        int left = w, top = -1, right = -1, bottom = -1;
        for (int y = 0; y < h; y++) {
            from.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if (row[x] >>> 24 < 12) continue;
                if (top < 0) top = y;
                bottom = y;
                left = Math.min(left, x);
                right = Math.max(right, x);
            }
        }
        return right < left || top < 0 ? from : Bitmap.createBitmap(from, left, top, right - left + 1, bottom - top + 1);
    }

    static boolean heart(ImageView view) {
        if (!on() || view == null) return false;
        Bitmap mine = picture();
        if (mine == null) return false;
        Drawable now = view.getDrawable();
        if (!(now instanceof Big) || ((Big) now).mine != mine) {
            int usual = Math.round(110 * view.getResources().getDisplayMetrics().density);
            int w = now == null ? -1 : now.getIntrinsicWidth(), h = now == null ? -1 : now.getIntrinsicHeight();
            view.setImageDrawable(new Big(mine, w > 0 ? w : usual, h > 0 ? h : usual));
        }
        view.clearColorFilter();
        view.setImageTintList(null);
        return true;
    }

    private static final class Big extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Bitmap mine;
        private final int w, h;

        Big(Bitmap mine, int w, int h) {
            this.mine = mine;
            this.w = w;
            this.h = h;
        }

        @Override public int getIntrinsicWidth() { return w; }
        @Override public int getIntrinsicHeight() { return h; }
        @Override public void draw(Canvas canvas) { canvas.drawBitmap(mine, null, fit(mine.getWidth(), mine.getHeight(), getBounds()), paint); }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static void tick() {
        boolean own = on(), lamps = Glyphs.on();
        if (!own && !WORN.isEmpty()) undress();
        if (!own && !lamps) return;
        long now = SystemClock.uptimeMillis();
        if (now - looked < 48L) return;
        looked = now;
        try {
            for (View like : FeedRail.likes()) {
                if (!like.isAttachedToWindow() || !like.isShown()) continue;
                View icon = heartOf(like, 0);
                if (icon == null) continue;
                boolean liked = icon.isSelected();
                Glyphs.painted(icon, liked);
                if (own) dress(like, icon, liked);
            }
        } catch (Throwable error) {
            Diary.note("own like: " + error);
        }
    }

    private static View heartOf(View view, int depth) {
        if (view == null || depth > 6 || view.getVisibility() != View.VISIBLE) return null;
        if (view instanceof ImageView) return view.getWidth() > 0 ? view : null;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = heartOf(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static void dress(View like, View icon, boolean liked) {
        Worn worn = WORN.get(like);
        boolean plays = Boolean.TRUE.equals(NativeRead.get(icon, "isAnimating"));
        if (!plays) RESTING.put(icon, icon.getWidth());
        if (!liked) {
            if (worn != null) { worn.off(like); WORN.remove(like); }
            return;
        }
        if (worn == null) {
            worn = new Worn();
            like.getOverlay().add(worn);
            WORN.put(like, worn);
        }
        Integer side = RESTING.get(icon);
        worn.on(like, icon, side == null ? icon.getWidth() : Math.min(side, icon.getWidth()));
    }

    private static void undress() {
        for (View like : new ArrayList<>(WORN.keySet())) {
            Worn worn = WORN.get(like);
            if (worn != null) worn.off(like);
        }
        WORN.clear();
    }

    static RectF fit(int width, int height, Rect box) {
        float k = Math.min(box.width() / (float) width, box.height() / (float) height);
        float w = width * k / 2f, h = height * k / 2f;
        return new RectF(box.exactCenterX() - w, box.exactCenterY() - h, box.exactCenterX() + w, box.exactCenterY() + h);
    }

    static float pop(float t) {
        if (t >= 1f) return 1f;
        return 1f - (float) (Math.exp(-5.0 * t) * Math.cos(2.0 * Math.PI * 1.3 * t));
    }

    private static final class Worn extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        private final long born = SystemClock.uptimeMillis();
        private View hidden, over;

        void on(View like, View icon, int side) {
            over = like;
            if (hidden != icon) show();
            hidden = icon;
            if (icon.getAlpha() != 0f) icon.setAlpha(0f);
            int[] at = new int[2], base = new int[2];
            icon.getLocationInWindow(at);
            like.getLocationInWindow(base);
            Rect was = new Rect(getBounds());
            int x = at[0] - base[0] + Math.round(icon.getWidth() * icon.getScaleX() / 2f), y = at[1] - base[1] + Math.round(icon.getHeight() * icon.getScaleY() / 2f);
            int half = Math.round(side * .46f);
            setBounds(x - half, y - half, x + half, y + half);
            if (!was.equals(getBounds())) like.invalidate();
        }

        void off(View like) {
            like.getOverlay().remove(this);
            show();
        }

        private void show() {
            if (hidden != null && hidden.getAlpha() == 0f) hidden.setAlpha(1f);
            hidden = null;
        }

        @Override public void draw(Canvas canvas) {
            Bitmap mine = picture();
            if (mine == null || getBounds().width() <= 0) return;
            float t = (SystemClock.uptimeMillis() - born) / 480f, size = pop(t);
            canvas.save();
            canvas.scale(size, size, getBounds().exactCenterX(), getBounds().exactCenterY());
            canvas.drawBitmap(mine, null, fit(mine.getWidth(), mine.getHeight(), getBounds()), paint);
            canvas.restore();
            if (t < 1f && over != null) over.postInvalidateOnAnimation();
        }

        @Override public void setAlpha(int alpha) { }
        @Override public void setColorFilter(ColorFilter filter) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
