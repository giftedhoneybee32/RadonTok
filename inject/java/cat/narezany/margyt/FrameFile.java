package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** An imported frame belongs to one local profile. No persistent gallery permission is needed. */
final class FrameFile {
    static final int PICK = 0x5246;
    private static final int MAX_BYTES = 12 * 1024 * 1024;
    private static File cachedFile;
    private static Bitmap cached;

    private FrameFile() {}

    static void pick(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("image/*").putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/png", "image/webp"});
        try {
            activity.startActivityForResult(intent, PICK);
        } catch (android.content.ActivityNotFoundException e) {
            Screen.say(Text.pick("Нет приложения для выбора файла", "Немає застосунку для вибору файлу", "No file picker installed"));
        }
    }

    private static File file(Context context) {
        String uid = Account.id();
        String key = uid == null || uid.isEmpty() ? "local" : Uri.encode(uid);
        return new File(context.getFilesDir(), "radon-frame-" + key + ".img");
    }

    static boolean exists() {
        Context c = Margy.context();
        return c != null && file(c).isFile();
    }

    static synchronized void clear() {
        cached = null;
        cachedFile = null;
    }

    static synchronized Bitmap image(Context context) {
        File f = file(context);
        if (!f.equals(cachedFile)) {
            cached = decode(f);
            cachedFile = f;
        }
        return cached;
    }

    private static Bitmap decode(File file) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), options);
        if (!("image/png".equals(options.outMimeType) || "image/webp".equals(options.outMimeType))
                || options.outWidth <= 0 || options.outHeight <= 0) return null;
        int edge = Math.max(options.outWidth, options.outHeight);
        if (edge > 16384) return null;
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (edge / options.inSampleSize > 1024) options.inSampleSize *= 2;
        return BitmapFactory.decodeFile(file.getPath(), options);
    }

    static void importImage(Activity activity, Uri uri, Runnable changed) {
        Context context = activity.getApplicationContext();
        File target = file(context);
        Net.away("local frame", () -> {
            boolean ok = save(context, uri, target);
            activity.runOnUiThread(() -> {
                if (!target.equals(file(context))) return;
                if (ok) Frames.wear(Frames.CUSTOM);
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (ok) changed.run();
                else Screen.say(Text.pick("Выберите PNG или WebP до 12 МБ", "Виберіть PNG або WebP до 12 МБ", "Choose a PNG or WebP up to 12 MB"));
            });
        });
    }

    // Validate before replacing a working frame. The temporary file stays in private storage.
    private static boolean save(Context context, Uri uri, File target) {
        File temp = null;
        try {
            temp = File.createTempFile("frame-", ".tmp", context.getFilesDir());
            try (InputStream input = context.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (input == null) return false;
                byte[] buffer = new byte[16384];
                int total = 0;
                for (int n; (n = input.read(buffer)) != -1;) {
                    total += n;
                    if (total > MAX_BYTES) return false;
                    out.write(buffer, 0, n);
                }
            }
            Bitmap image = decode(temp);
            if (image == null) return false;
            synchronized (FrameFile.class) {
                if (!temp.renameTo(target)) return false;
                cached = image;
                cachedFile = target;
            }
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        } finally {
            if (temp != null) temp.delete();
        }
    }
}
