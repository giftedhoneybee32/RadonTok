package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.ss.android.ugc.aweme.models.MessageBubbleStyle;

import java.util.ArrayList;
import java.util.List;

final class SpeechSpare {
    private SpeechSpare() {}

    interface Picked { void at(String id); }

    static void show(Activity activity, List<MessageBubbleStyle> theirs, String now, Picked then) {
        Skin skin = Skin.of(activity.getWindow().getDecorView());
        final float d = activity.getResources().getDisplayMetrics().density;
        final String[] chosen = {now == null ? "" : now};
        final boolean[] done = {false};
        List<String> ids = new ArrayList<>(), names = new ArrayList<>();
        List<MessageBubbleStyle> styles = new ArrayList<>();
        ids.add("");
        names.add(Local.of("Обычный"));
        styles.add(null);
        for (MessageBubbleStyle one : theirs) { ids.add(one.resourceId); names.add(one.title == null ? "" : one.title); styles.add(one); }
        if (!ids.contains(chosen[0])) chosen[0] = "";

        Panel panel = Panel.with(activity, skin, Local.of("Запасной пузырь"));
        panel.text(Local.of("Его увидят те, у кого нет MargyT."));
        LinearLayout grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        final List<View> cells = new ArrayList<>();
        final Runnable paint = () -> { for (int i = 0; i < cells.size(); i++) cells.get(i).setBackground(back(skin, d, ids.get(i).equals(chosen[0]))); };
        LinearLayout row = null;
        for (int i = 0; i < ids.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(activity);
                LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(104 * d));
                if (i > 0) at.topMargin = Math.round(10 * d);
                grid.addView(row, at);
            }
            final String id = ids.get(i);
            View cell = cell(activity, skin, d, names.get(i), styles.get(i));
            cell.setSelected(id.equals(chosen[0]));
            cell.setOnClickListener(v -> {
                chosen[0] = id;
                paint.run();
                for (int k = 0; k < cells.size(); k++) cells.get(k).setSelected(ids.get(k).equals(id));
            });
            Motion.press(cell);
            cells.add(cell);
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            if (i % 3 > 0) at.leftMargin = Math.round(10 * d);
            row.addView(cell, at);
        }
        for (int i = ids.size(); i % 3 != 0; i++) {
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, 1, 1f);
            at.leftMargin = Math.round(10 * d);
            row.addView(new View(activity), at);
        }
        paint.run();
        final int most = Math.round(330 * d);
        ScrollView scroll = new ScrollView(activity) {
            @Override protected void onMeasure(int width, int height) { super.onMeasure(width, MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST)); }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(grid);
        panel.view(scroll);
        panel.primary(Local.of("Готово"), () -> { if (!done[0]) { done[0] = true; then.at(chosen[0]); } });
        panel.quiet(Local.of("Назад"), null);
        panel.show();
        panel.dialog().setOnDismissListener(gone -> { if (!done[0]) { done[0] = true; then.at(null); } });
    }

    private static GradientDrawable back(Skin skin, float d, boolean on) {
        GradientDrawable out = new GradientDrawable();
        float top = 18 * d, low = (Design.margy() ? 26 : 18) * d;
        out.setCornerRadii(new float[] {top, top, top, top, low, low, low, low});
        out.setColor(Design.margy() ? Ink.hush() : Expressive.mix(skin.card, skin.text, .07f));
        if (on) out.setStroke(Math.round(2.5f * d), Design.margy() ? Ink.rim() : Accent.colour());
        return out;
    }

    private static View cell(Context context, Skin skin, float d, String name, MessageBubbleStyle style) {
        FrameLayout cell = new FrameLayout(context);
        ImageView face = new ImageView(context);
        face.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(Math.round(78 * d), Math.round(48 * d), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        at.topMargin = Math.round(15 * d);
        if (style == null) {
            GradientDrawable plain = new GradientDrawable();
            plain.setColor(0xFF0098EA);
            plain.setCornerRadius(18 * d);
            at.height = Math.round(36 * d);
            at.width = Math.round(66 * d);
            at.topMargin = Math.round(21 * d);
            face.setBackground(plain);
        } else if (style.urlPrefix != null && style.data != null) {
            String key = style.data.thumbnailImageKey;
            if (key == null || key.isEmpty()) key = style.data.bubbleImageKey;
            if (key != null) Tongue.picture(style.urlPrefix + key, face::setImageBitmap);
        }
        cell.addView(face, at);
        TextView words = new TextView(context);
        words.setText(name);
        words.setTextColor(skin.text);
        words.setTextSize(13);
        words.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.setSingleLine(true);
        words.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.setGravity(Gravity.CENTER);
        words.setPadding(Math.round(6 * d), 0, Math.round(6 * d), 0);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        low.bottomMargin = Math.round(9 * d);
        cell.addView(words, low);
        cell.setContentDescription(name);
        return cell;
    }
}
