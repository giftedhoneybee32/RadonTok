package cat.narezany.margyt.update;

import java.util.Locale;
import org.json.JSONObject;

public final class UpdateManifest {
    public final String version, title, notes;
    final String url, sha256;
    boolean staged;

    UpdateManifest(String repository, JSONObject json) throws Exception {
        version = json.getString("version");
        if (!version.matches("[0-9]{1,9}([.][0-9]{1,9}){1,3}")) throw new IllegalArgumentException("Invalid version");
        title = local(json, "title");
        notes = local(json, "notes");
        url = json.optString("url", "");
        sha256 = json.optString("sha256", "");
        if (!url.isEmpty()) {
            String base = "https://github.com/" + repository + "/releases/download/";
            if (!url.startsWith(base) || !url.substring(base.length()).matches(
                    "[A-Za-z0-9_-][A-Za-z0-9_.-]*/[A-Za-z0-9_-][A-Za-z0-9_.-]*[.]apk")
                    || !sha256.matches("[0-9a-fA-F]{64}"))
                throw new IllegalArgumentException("Invalid APK release");
        }
    }

    private static String local(JSONObject json, String key) {
        String value = json.optString(key + "_" + Locale.getDefault().getLanguage(), "");
        return value.isEmpty() ? json.optString(key, "") : value;
    }

    public boolean hasApk() { return !url.isEmpty(); }
    public boolean configStaged() { return staged; }
}
