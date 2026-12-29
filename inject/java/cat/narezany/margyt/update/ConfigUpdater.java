package cat.narezany.margyt.update;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Keep a consistent snapshot for the lifetime of the process, just like the active SIM. */
public final class ConfigUpdater {
    private static volatile RadonConfig active;
    private static int stagedRevision;
    private ConfigUpdater() {}

    private static AtomicFile cache(Context context) {
        return new AtomicFile(new File(context.getFilesDir(), "radontok-data.json"));
    }

    static JSONObject settings(Context context) throws Exception {
        return new JSONObject(asset(context, "config.json"));
    }

    private static String asset(Context context, String name) throws IOException {
        return new String(read(context.getAssets().open("radontok/" + name), 256 * 1024), StandardCharsets.UTF_8);
    }

    static byte[] read(InputStream source, int limit) throws IOException {
        try (InputStream in = source; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                if (out.size() + n > limit) throw new IOException("OTA file too large");
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        }
    }

    public static RadonConfig current(Context context) {
        RadonConfig result = active;
        if (result != null) return result;
        if (context == null) return RadonConfig.FALLBACK;
        synchronized (ConfigUpdater.class) {
            if (active != null) return active;
            try {
                result = new RadonConfig(settings(context), new JSONArray(asset(context, "countries.json")),
                        new JSONArray(asset(context, "holidays.json")));
            } catch (Exception e) {
                Log.w("RadonTok", "Cannot load bundled settings", e);
                return RadonConfig.FALLBACK;
            }
            try {
                JSONObject saved = new JSONObject(new String(read(cache(context).openRead(), 1024 * 1024),
                        StandardCharsets.UTF_8));
                RadonConfig newer = parse(saved);
                if (newer.revision > result.revision) result = newer;
            } catch (FileNotFoundException firstRun) {
                // No data update yet.
            } catch (Exception e) {
                Log.w("RadonTok", "Using bundled data", e);
            }
            stagedRevision = result.revision;
            active = result;
            return result;
        }
    }

    private static RadonConfig parse(JSONObject data) throws Exception {
        return new RadonConfig(data.getJSONObject("config"), data.getJSONArray("countries"),
                data.getJSONArray("holidays"));
    }

    static boolean stage(Context context, UpdateManager source, JSONObject manifest) throws Exception {
        int revision = manifest.getInt("revision");
        current(context);
        if (revision <= stagedRevision) return false;
        JSONObject hashes = manifest.getJSONObject("files");
        JSONObject data = new JSONObject();
        for (String key : new String[]{"config", "countries", "holidays"}) {
            String name = key + ".json";
            byte[] bytes = source.raw("assets/radontok/" + name);
            UpdateManager.checkHash(new ByteArrayInputStream(bytes), hashes.getString(name));
            String json = new String(bytes, StandardCharsets.UTF_8);
            data.put(key, key.equals("config") ? new JSONObject(json) : new JSONArray(json));
        }
        if (parse(data).revision != revision) throw new IOException("Config revision mismatch");
        AtomicFile file = cache(context);
        FileOutputStream out = file.startWrite();
        try {
            out.write(data.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
            stagedRevision = revision;
            return true;
        } catch (Exception e) {
            file.failWrite(out);
            throw e;
        }
    }
}
