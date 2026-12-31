package cat.narezany.margyt;

import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

/** Device-only nickname gradient editor. */
public final class Gradient {

    /** How many colours a gradient may have, matching the server. */
    public static final int FEWEST = 2;
    public static final int MOST = 5;

    /** What is offered before anybody has chosen anything. */
    private static final int[] SUGGESTED = {0xFFFF6FA5, 0xFF7B61FF};

    private Gradient() {}

    /** The effective colours for this account. */
    public static int[] mine() {
        String uid = Account.id();
        int[] have = uid == null ? LocalProfile.gradient(null) : Looks.of(uid);
        return have == null ? null : have.clone();
    }

    /** What the picker starts from. */
    public static List<Integer> starting() {
        List<Integer> out = new ArrayList<Integer>();
        int[] have = mine();
        if (have != null) {
            for (int colour : have) out.add(colour);
        } else {
            for (int colour : SUGGESTED) out.add(colour);
        }
        return out;
    }

    static void save(List<Integer> colours) {
        LocalProfile.set("gradient", android.text.TextUtils.join(",", colours));
        Badges.tellNow();
    }

    static void drop() {
        LocalProfile.set("gradient", "");
        Badges.tellNow();
    }

    static String hex(int colour) {
        return String.format("%06X", colour & 0xFFFFFF);
    }

    /** One colour from hue, saturation and value, which is what the picker holds. */
    public static int from(int hue, int saturation, int value) {
        return Color.HSVToColor(new float[]{hue % 360, saturation / 100f, value / 100f});
    }

    public static int[] hsv(int colour) {
        float[] out = new float[3];
        Color.colorToHSV(colour, out);
        return new int[]{(int) out[0], Math.round(out[1] * 100), Math.round(out[2] * 100)};
    }
}
