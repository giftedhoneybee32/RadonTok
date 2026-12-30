package cat.narezany.margyt;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import org.xmlpull.v1.XmlPullParser;

import java.lang.reflect.Method;

public final class Births {
    private Births() {}

    private static final int KNOWN = 0x7e0c08ee, SEEN = 0x7e0c08f0;
    private static final int DEEPEST = 60;
    private static volatile boolean armed;

    private static final View.OnAttachStateChangeListener ARRIVAL = new View.OnAttachStateChangeListener() {
        @Override public void onViewAttachedToWindow(View view) {
            try { InkTok.arrived(view); } catch (RuntimeException error) { Diary.detail("birth: " + error); }
        }

        @Override public void onViewDetachedFromWindow(View view) { }
    };

    private static volatile boolean handed;

    static boolean armed() { return armed || handed; }

    static void arm() {
        if (armed || Version.LITE) return;
        try {
            Method inflate = LayoutInflater.class.getMethod("inflate", XmlPullParser.class, ViewGroup.class, boolean.class);
            armed = Lsp.hook(inflate, new Lsp.Callback() {
                @Override void afterCall(Lsp.Frame frame) {
                    Object made = frame.getResult();
                    if (made instanceof View) handed((View) made);
                }
            });
        } catch (Throwable error) {
            Diary.note("births: " + error);
        }
    }

    public static void handed(View made) {
        handed = true;
        try {
            if (made == null || !InkTok.wanted()) return;
            int now = made instanceof ViewGroup ? ((ViewGroup) made).getChildCount() : 0;
            Object had = made.getTag(SEEN);
            if (had instanceof Integer) {
                int before = (Integer) had;
                if (before == now) return;
                for (int i = Math.max(0, before); i < now; i++) scan(((ViewGroup) made).getChildAt(i), 1);
            } else scan(made, 0);
            made.setTag(SEEN, now);
        } catch (Throwable error) {
            Diary.detail("birth: " + error);
        }
    }

    public static void ready(View made) {
        if (made != null && made.getTag(SEEN) == null) late++;
        handed(made);
    }

    public static void again(View made) {
        try {
            if (made != null && InkTok.wanted()) scan(made, 0);
        } catch (Throwable error) {
            Diary.detail("birth: " + error);
        }
    }

    private static void scan(View view, int depth) {
        if (view == null || depth > DEEPEST) return;
        try {
            int id = view.getId();
            if (id >>> 24 == 0x7f && InkTok.known(view.getContext(), id)) mark(view);
        } catch (RuntimeException error) {
            if (wrong == null) wrong = view.getClass().getName() + ": " + error;
        }
        if (!(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) scan(group.getChildAt(i), depth + 1);
    }

    private static final java.util.Map<String, Integer> MISSED = new java.util.TreeMap<>();
    private static String wrong;
    static int caught, late;

    static void missed(String role, View view) {
        if (!Version.DIAG || MISSED.size() > 80) return;
        int up = 0;
        View at = view;
        while (at != null && at.getTag(SEEN) == null) { at = InkTok.parent(at); up++; }
        String key = role + "/" + view.getClass().getSimpleName() + (at == null ? " no root" : " +" + up + " in " + at.getClass().getSimpleName());
        Integer had = MISSED.get(key);
        MISSED.put(key, had == null ? 1 : had + 1);
    }

    static String report() { return "armed " + armed + ", caught " + caught + ", late " + late + ", wrong " + wrong + ", missed " + MISSED; }

    static boolean marked(View view) { return view.getTag(KNOWN) != null; }

    static void mark(View view) {
        if (marked(view)) return;
        view.setTag(KNOWN, Boolean.TRUE);
        caught++;
        view.addOnAttachStateChangeListener(ARRIVAL);
        if (view.isAttachedToWindow()) InkTok.arrived(view);
    }
}
