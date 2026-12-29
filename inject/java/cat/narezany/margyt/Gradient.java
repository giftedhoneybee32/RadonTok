package cat.narezany.margyt;

import android.graphics.Color;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

/** A single local palette for all names. An empty preference disables it. */
public final class Gradient {
    public static final int FEWEST = 2, MOST = 5;
    private static final String KEY = "radontok_name_gradient";
    private static final int[] DEFAULT = {Skin.CYAN, 0xFF7C4DFF};
    private static volatile int[] palette;
    private static volatile boolean loaded;

    private Gradient() {}

    static int[] current() {
        if (loaded) return palette;
        synchronized (Gradient.class) {
            if (loaded) return palette;
            Context context = Margy.context();
            if (context == null) return null;
            String value = context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).getString(KEY, null);
            if (value == null) palette = null;
            else if (!value.isEmpty()) {
                try {
                    String[] parts = value.split(",");
                    if (parts.length >= FEWEST && parts.length <= MOST) {
                        int[] colours = new int[parts.length];
                        for (int i = 0; i < parts.length; i++) colours[i] = Integer.parseInt(parts[i]);
                        palette = colours;
                    }
                } catch (NumberFormatException ignored) { palette = null; }
            }
            loaded = true;
            return palette;
        }
    }

    public static List<Integer> starting() {
        int[] selected = current();
        List<Integer> out = new ArrayList<>();
        for (int colour : selected == null ? DEFAULT : selected) out.add(colour);
        return out;
    }

    static boolean rainbowOn(){
        return current()!=null && rainbow().equals(starting());
    }

    static List<Integer> rainbow() {
        return new ArrayList<>(java.util.Arrays.asList(
                0xFFFF507A, 0xFFFFB535, 0xFF41D689, Skin.CYAN, 0xFFA478FF));
    }

    static synchronized void save(List<Integer> colours) {
        Context context = Margy.context();
        if (context == null) return;
        int[] next = null;
        StringBuilder value = new StringBuilder();
        if (colours != null) {
            if (colours.size() < FEWEST || colours.size() > MOST) return;
            next = new int[colours.size()];
            for (int i = 0; i < next.length; i++) {
                next[i] = colours.get(i);
                if (i > 0) value.append(',');
                value.append(next[i]);
            }
        }
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, value.toString()).apply();
        palette = next;
        loaded = true;
    }

    static void drop() { save(null); }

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
