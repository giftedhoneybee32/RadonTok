package cat.narezany.margyt;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

final class ImageCache extends LruCache<String, Bitmap> {
    ImageCache(int megabytes) {
        super(MemoryGuard.budget(megabytes * 1024 * 1024));
    }

    @Override protected int sizeOf(String key, Bitmap value) {
        return value.getAllocationByteCount();
    }

    static int sample(int width, int height, int limit) {
        if (width <= 0 || height <= 0 || limit <= 0) return 0;
        int scale = 1;
        while ((long) Math.max(width, height) > (long) limit * scale) {
            if (scale >= 1 << 29) return 0;
            scale *= 2;
        }
        return scale;
    }

    static Bitmap decode(byte[] raw, int limit) {
        if (raw == null || raw.length == 0) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(raw, 0, raw.length, options);
        options.inSampleSize = sample(options.outWidth, options.outHeight, limit);
        if (options.inSampleSize == 0) return null;
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(raw, 0, raw.length, options);
    }
}
