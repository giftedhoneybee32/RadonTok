package cat.narezany.margyt.update;

import android.content.Context;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import org.json.JSONObject;

/** Only the copy shipped inside the APK can choose the repository and trust key. */
public final class UpdateManager {
    private final String rawBase, repository;
    private final PublicKey key;

    public static UpdateManager configured(Context context) {
        try {
            JSONObject github = ConfigUpdater.settings(context).getJSONObject("github");
            String repo = github.getString("repository"), branch = github.getString("branch");
            String encoded = github.getString("publicKey");
            if (!repo.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_-][A-Za-z0-9_.-]*")
                    || !branch.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]*") || encoded.isEmpty()) return null;
            return new UpdateManager(repo, branch, KeyFactory.getInstance("RSA").generatePublic(
                    new X509EncodedKeySpec(Base64.decode(encoded, Base64.DEFAULT))));
        } catch (Exception invalid) {
            return null;
        }
    }

    private UpdateManager(String repo, String branch, PublicKey key) {
        repository = repo;
        rawBase = "https://raw.githubusercontent.com/" + repo + "/" + branch + "/";
        this.key = key;
    }

    byte[] raw(String path) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(rawBase + path).openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            if (conn.getResponseCode() != 200) throw new IOException("GitHub HTTP " + conn.getResponseCode());
            return ConfigUpdater.read(conn.getInputStream(), 256 * 1024);
        } finally {
            conn.disconnect();
        }
    }

    public UpdateManifest check(Context context) throws Exception {
        byte[] bytes = raw("version.json");
        verify(key, bytes, raw("version.json.sig"));
        JSONObject root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        UpdateManifest result = new UpdateManifest(repository, root);
        JSONObject data = root.optJSONObject("config");
        if (data != null) result.staged = ConfigUpdater.stage(context, this, data);
        return result;
    }

    static void verify(PublicKey key, byte[] bytes, byte[] signature) throws Exception {
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(key);
        verifier.update(bytes);
        if (!verifier.verify(signature)) throw new SignatureException("Invalid release signature");
    }

    static void checkHash(InputStream input, String expected) throws Exception {
        try (InputStream in = input) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
            StringBuilder actual = new StringBuilder();
            for (byte b : digest.digest()) actual.append(Integer.toHexString((b & 255) + 256).substring(1));
            if (!actual.toString().equalsIgnoreCase(expected)) throw new IOException("SHA-256 mismatch");
        }
    }
}
