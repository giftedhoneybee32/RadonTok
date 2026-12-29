package cat.narezany.margyt;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;

final class AssetBytes {
    final byte[] bytes;
    final InputStream remainder;

    private AssetBytes(byte[] bytes, InputStream remainder) {
        this.bytes = bytes;
        this.remainder = remainder;
    }

    static AssetBytes read(InputStream source, int limit) {
        ByteArrayOutputStream held = new ByteArrayOutputStream();
        byte[] block = new byte[8192];
        try {
            for (int n; (n = source.read(block)) != -1;) {
                held.write(block, 0, n);
                if (held.size() > limit) return new AssetBytes(held.toByteArray(), source);
            }
        } catch (IOException error) {
            return new AssetBytes(held.toByteArray(), source);
        }
        try { source.close(); } catch (IOException ignored) {}
        return new AssetBytes(held.toByteArray(), null);
    }

    InputStream original() {
        InputStream prefix = new ByteArrayInputStream(bytes);
        return remainder == null ? prefix : new SequenceInputStream(prefix, remainder);
    }
}
