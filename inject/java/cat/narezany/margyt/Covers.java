package cat.narezany.margyt;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Covers {
    private Covers() {}

    interface Got {
        void got(Bitmap picture);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ImageCache cache = new ImageCache(12);

    static void trimMemory() { cache.evictAll(); }

    private static final Map<String, List<Got>> waiting = new HashMap<>();
    private static final java.util.concurrent.ExecutorService workers =
            java.util.concurrent.Executors.newFixedThreadPool(3, task -> {
                Thread thread = new Thread(task, "margyt-cover");
                thread.setDaemon(true);
                thread.setPriority(Thread.MIN_PRIORITY);
                return thread;
            });
    private static final int TAG = 0x7e0c0a01;

    static Bitmap cached(String url) {
        return url == null ? null : cache.get(url);
    }

    static void get(final String url, final Got got) {
        if (url == null || url.isEmpty()) {
            got.got(null);
            return;
        }
        Bitmap have = cache.get(url);
        if (have != null) {
            got.got(have);
            return;
        }
        synchronized (waiting) {
            List<Got> list = waiting.get(url);
            if (list != null) {
                list.add(got);
                return;
            }
            list = new ArrayList<>();
            list.add(got);
            waiting.put(url, list);
        }
        workers.execute(() -> {
            Bitmap picture = null;
            try {
                byte[] raw = url.startsWith(Badges.SERVER) ? Net.bytes(url) : OnlineMusic.fetch(url, null, null, null);
                if (raw == null) throw new IllegalStateException("no picture");
                picture = ImageCache.decode(raw, 768);
                if (picture == null && android.os.Build.VERSION.SDK_INT >= 28) {
                    try {
                        picture = android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(raw)),
                                (decoder, info, source) -> {
                                    decoder.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                                    int sample = ImageCache.sample(info.getSize().getWidth(), info.getSize().getHeight(), 768);
                                    if (sample > 1) decoder.setTargetSampleSize(sample);
                                });
                    } catch (Throwable error) {
                        Diary.detail("cover heic: " + error);
                    }
                }
                if (picture != null) cache.put(url, picture);
            } catch (Throwable error) {
                Diary.detail("cover: " + error);
            }
            final Bitmap done = picture;
            final List<Got> list;
            synchronized (waiting) {
                list = waiting.remove(url);
            }
            MAIN.post(() -> {
                if (list != null) for (Got one : list) one.got(done);
            });
        });
    }

    static void into(final ImageView view, final String url) {
        view.setTag(TAG, url);
        Bitmap have = cached(url);
        if (have != null) {
            view.setImageBitmap(have);
            return;
        }
        view.setImageDrawable(null);
        java.lang.ref.WeakReference<ImageView> target = new java.lang.ref.WeakReference<>(view);
        get(url, picture -> {
            ImageView current = target.get();
            if (picture != null && current != null && url != null && url.equals(current.getTag(TAG))) current.setImageBitmap(picture);
        });
    }
}
