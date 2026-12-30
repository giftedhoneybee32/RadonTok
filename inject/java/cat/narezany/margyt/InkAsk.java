package cat.narezany.margyt;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

final class InkAsk {

    private static final int DONE = 0x7e0c08a1;

    private InkAsk() {}

    private static java.lang.ref.WeakReference<View> hidden = new java.lang.ref.WeakReference<>(null), over = new java.lang.ref.WeakReference<>(null);

    static void frame() {
        View area = hidden.get(), well = over.get();
        if (area == null || well == null || !well.isAttachedToWindow()) return;
        if (area.getVisibility() == View.VISIBLE) area.setVisibility(View.INVISIBLE);
    }

    private static WeakReference<View> newcomer = new WeakReference<>(null);

    static void came(View view) { newcomer = new WeakReference<>(view); }

    static boolean near(View root) {
        View view = newcomer.get();
        return view != null && view.isAttachedToWindow() && view.getRootView() == root;
    }

    static void look(View root) {
        int id = InkTok.id(root, "visual_area");
        View area = id == 0 || root.findViewById(id) == null ? null : InkTok.seen(root, id);
        if (!(area instanceof ViewGroup) || !area.isShown() || area.getWidth() == 0 || area.getHeight() == 0 || area.getTag(DONE) != null) return;
        area.setTag(DONE, Boolean.TRUE);
        View row = area.findViewById(InkTok.id(root, "a6p"));
        ArrayList<View> buttons = new ArrayList<>();
        ArrayList<TextView> words = new ArrayList<>();
        boolean plain = row != null && root instanceof FrameLayout && root.getWidth() > area.getWidth() * 1.1f;
        if (plain) {
            taps(row, buttons, 0);
            plain = read(area, row, words, 0) && !words.isEmpty() && words.size() <= 3 && !buttons.isEmpty() && buttons.size() <= 2;
        }
        for (View one : buttons) plain &= label(one, 0) != null;
        if (!plain) { paint(area); return; }
        build((FrameLayout) root, area, words, buttons);
    }

    private static void paint(View area) {
        InkTok.bareInside(area);
        InkTok.ground(area, InkTok.surface());
        int id = InkTok.id(area, "fdw");
        View text = id == 0 ? null : area.findViewById(id);
        if (text instanceof TextView && ((TextView) text).length() < 60) InkTok.head(text, 22f);
    }

    private static void taps(View view, ArrayList<View> into, int depth) {
        if (view.getVisibility() != View.VISIBLE || depth > 8) return;
        if (view.isClickable() && view.getHeight() > 20f * InkTok.d(view) && label(view, 0) != null) { into.add(view); return; }
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) taps(((ViewGroup) view).getChildAt(i), into, depth + 1);
    }

    private static String label(View view, int depth) {
        if (view instanceof TextView && ((TextView) view).length() > 0) return ((TextView) view).getText().toString().trim();
        if (view instanceof ViewGroup && depth < 6) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            String found = label(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        CharSequence said = depth == 0 ? view.getContentDescription() : null;
        return said == null || said.length() == 0 ? null : said.toString();
    }

    private static boolean read(View view, View skip, ArrayList<TextView> into, int depth) {
        if (view == skip || view.getVisibility() != View.VISIBLE || view.getHeight() == 0) return true;
        if (view instanceof EditText || view instanceof CompoundButton) return false;
        if (view instanceof TextView) {
            if (((TextView) view).length() > 0) into.add((TextView) view);
            return true;
        }
        if (view instanceof ImageView) return ((ImageView) view).getDrawable() == null || view.getHeight() < 8f * InkTok.d(view);
        if (view.getClass().getName().contains("ompose")) return false;
        if (view instanceof ViewGroup && depth < 14) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) if (!read(((ViewGroup) view).getChildAt(i), skip, into, depth + 1)) return false;
        return true;
    }

    private static void build(FrameLayout root, View area, ArrayList<TextView> words, ArrayList<View> buttons) {
        Context context = root.getContext();
        float d = InkTok.d(root);
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Math.round(26f * d), Math.round(30f * d), Math.round(26f * d), Math.round(32f * d));
        int ink = Ink.dark() ? Ink.milk() : Ink.tint(.45f, .13f);
        for (int i = 0; i < words.size(); i++) {
            TextView one = new TextView(context);
            one.setText(words.get(i).getText());
            one.setGravity(Gravity.CENTER_HORIZONTAL);
            boolean title = i == 0 && words.get(i).length() <= 90;
            if (title) {
                Ink.head(one, words.get(i).length() > 42 ? 22.5f : 26f);
                one.setTextColor(ink);
            } else {
                one.setTypeface(Ink.text(context, 500));
                one.setTextSize(15.5f);
                one.setTextColor(i == 0 ? ink : Ink.dim());
                one.setLineSpacing(0f, 1.12f);
                Fonts.keep(one);
            }
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) at.topMargin = Math.round(8f * d);
            card.addView(one, at);
        }
        final InkWell[] well = new InkWell[1];
        View main = main(buttons);
        for (final View tap : buttons) {
            TextView one = new TextView(context);
            one.setText(label(tap, 0));
            one.setTag(InkWell.BUTTON, tap == main ? InkWell.MAIN : InkWell.SIDE);
            one.setOnClickListener(v -> {
                well[0].leave(() -> { });
                root.postDelayed(() -> { if (tap.isAttachedToWindow()) tap.performClick(); }, 230L);
            });
            card.addView(one);
        }
        well[0] = new InkWell(context, card, false);
        hidden = new java.lang.ref.WeakReference<>(area);
        over = new java.lang.ref.WeakReference<>(well[0]);
        area.setVisibility(View.INVISIBLE);
        root.addView(well[0], new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        well[0].enter();
    }

    private static View main(ArrayList<View> buttons) {
        if (buttons.size() == 1) return buttons.get(0);
        View best = null;
        float most = -1f;
        for (View one : buttons) {
            TextView text = text(one, 0);
            float[] hsv = new float[3];
            if (text != null) android.graphics.Color.colorToHSV(text.getCurrentTextColor(), hsv);
            float loud = hsv[1] + (one.getLeft() > 0 ? .02f : 0f) + (text != null && text.getTypeface() != null && text.getTypeface().isBold() ? .05f : 0f);
            if (loud > most) {
                most = loud;
                best = one;
            }
        }
        return best;
    }

    private static TextView text(View view, int depth) {
        if (view instanceof TextView) return (TextView) view;
        if (view instanceof ViewGroup && depth < 6) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            TextView found = text(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }
}
