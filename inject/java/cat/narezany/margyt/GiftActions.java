package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

final class GiftActions {
    private GiftActions() {}

    private static int dp(Context c, float v) {
        return GiftSheets.dp(c, v);
    }

    private static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        return GiftSheets.lp(c, w, h, l, t, r, b);
    }

    static LinearLayout mini(Context c, GiftSheets.Colours k, Presents.One one) {
        Presents.Kind kind = Presents.kind(one.kind);
        LinearLayout card = new LinearLayout(c);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        GradientDrawable back = new GradientDrawable();
        back.setColor(k.surface);
        back.setCornerRadius(dp(c, 22));
        card.setBackground(back);
        FrameLayout art = new FrameLayout(c);
        art.setBackground(new PresentsTab.Art(one, kind, k.surface2, k.primary, false));
        ImageView picture = new ImageView(c);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (kind != null && kind.picture() != null) Covers.into(picture, kind.picture());
        art.addView(picture, new FrameLayout.LayoutParams(dp(c, 52), dp(c, 52), Gravity.CENTER));
        card.addView(art, lp(c, 64, 64, 0, 0, 14, 0));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(GiftSheets.text(c, (kind == null ? one.kind : kind.title) + (one.collectible() ? " №" + one.shown() : ""), k.ink, 16, true));
        StringBuilder sub = new StringBuilder();
        Presents.Look backdrop = Presents.backdrop(one.backdrop), pattern = Presents.pattern(one.pattern);
        if (backdrop != null) sub.append(backdrop.name);
        if (pattern != null) sub.append(sub.length() > 0 ? " · " : "").append(pattern.name);
        if (sub.length() > 0) words.addView(GiftSheets.text(c, sub.toString(), k.soft, 13, false), lp(c, -2, -2, 0, 2, 0, 0));
        card.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return card;
    }

    private static LinearLayout field(Context c, GiftSheets.Colours k, String label, View prefix, EditText input) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 8));
        GradientDrawable back = new GradientDrawable();
        back.setColor(k.surface);
        back.setCornerRadius(dp(c, 18));
        back.setStroke(dp(c, 2), k.primary);
        box.setBackground(back);
        box.addView(GiftSheets.text(c, label, k.primary, 12, true));
        LinearLayout line = new LinearLayout(c);
        line.setGravity(Gravity.CENTER_VERTICAL);
        if (prefix != null) line.addView(prefix);
        input.setBackground(null);
        input.setPadding(dp(c, prefix != null ? 8 : 0), dp(c, 2), 0, dp(c, 2));
        input.setTextColor(k.ink);
        input.setHintTextColor(k.soft);
        Fonts.apply(input);
        line.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(line);
        box.setOnClickListener(v -> input.requestFocus());
        return box;
    }

    private static TextView title(Context c, GiftSheets.Colours k, String words) {
        TextView title = GiftSheets.text(c, words, k.ink, 22, true);
        title.setGravity(Gravity.CENTER);
        return title;
    }

    private static TextView subtitle(Context c, GiftSheets.Colours k, String words) {
        TextView line = GiftSheets.text(c, words, k.soft, 14, false);
        line.setGravity(Gravity.CENTER);
        line.setSingleLine(false);
        return line;
    }

    private static LinearLayout iconButton(Context c, String words, String glyph, int fill, int ink, View.OnClickListener tap) {
        LinearLayout button = new LinearLayout(c);
        button.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(c, 26));
        button.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(TuneParts.alpha(ink, 0.18f)), shape, null));
        ImageView icon = new ImageView(c);
        icon.setImageDrawable(SettingsGlyph.make(glyph, ink));
        button.addView(icon, lp(c, 22, 22, 0, 0, 8, 0));
        button.addView(GiftSheets.text(c, words, ink, 16, true));
        button.setOnClickListener(tap);
        Motion.touch(button);
        return button;
    }

    private static void scrollTo(Activity activity, View field) {
        field.postDelayed(() -> {
            View up = field;
            while (up.getParent() instanceof View && !(up.getParent() instanceof android.widget.ScrollView)) up = (View) up.getParent();
            if (up.getParent() instanceof android.widget.ScrollView) ((android.widget.ScrollView) up.getParent()).smoothScrollTo(0, field.getBottom() + dp(activity, 200));
        }, 350);
    }

    static void give(final Activity activity, final Presents.One one, final String toUid, final Runnable changed) {
        final GiftSheets.Sheet sheet = new GiftSheets.Sheet(activity);
        final GiftSheets.Colours k = sheet.colours;
        sheet.body.addView(title(activity, k, Local.of("Передать подарок")));
        sheet.body.addView(subtitle(activity, k, Local.of("Улучшенный подарок можно отдать кому угодно")), lp(activity, -1, -2, 0, 4, 0, 16));
        sheet.body.addView(mini(activity, k, one));
        final String[] target = {toUid};
        final LinearLayout person = new LinearLayout(activity);
        person.setGravity(Gravity.CENTER_VERTICAL);
        person.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));
        GradientDrawable personBack = new GradientDrawable();
        personBack.setColor(k.tonal);
        personBack.setCornerRadius(dp(activity, 20));
        person.setBackground(personBack);
        person.setVisibility(View.GONE);
        final TextView status = GiftSheets.text(activity, "", k.soft, 13, false);
        status.setGravity(Gravity.CENTER);
        status.setVisibility(View.GONE);
        final LinearLayout[] send = new LinearLayout[1];
        if (toUid == null) {
            final EditText input = new EditText(activity);
            input.setSingleLine(true);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            input.setHint(Local.of("ник"));
            TextView at = GiftSheets.text(activity, "@", k.soft, 18, false);
            LinearLayout box = field(activity, k, Local.of("Ник в TikTok"), at, input);
            sheet.body.addView(box, lp(activity, -1, -2, 0, 14, 0, 0));
            input.setOnFocusChangeListener((v, focused) -> {
                if (focused) scrollTo(activity, v);
            });
            final Handler wait = new Handler(Looper.getMainLooper());
            final Runnable[] pending = new Runnable[1];
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    target[0] = null;
                    person.setVisibility(View.GONE);
                    if (send[0] != null) send[0].setAlpha(0.5f);
                    if (pending[0] != null) wait.removeCallbacks(pending[0]);
                    final String name = s.toString().trim().replace("@", "");
                    if (name.length() < 2) {
                        status.setVisibility(View.GONE);
                        return;
                    }
                    status.setText(Local.of("Ищу…"));
                    status.setVisibility(View.VISIBLE);
                    pending[0] = () -> Presents.who(name, (found, trouble) -> {
                        if (!name.equals(input.getText().toString().trim().replace("@", ""))) return;
                        if (found == null) {
                            status.setText(trouble);
                            return;
                        }
                        String me = Account.id();
                        if (me != null && me.equals(found.uid)) {
                            status.setText(Local.of("Это твой аккаунт"));
                            return;
                        }
                        status.setVisibility(View.GONE);
                        target[0] = found.uid;
                        showPerson(activity, k, person, found.nickname, found.username, found.avatar);
                        if (send[0] != null) send[0].setAlpha(1f);
                    });
                    wait.postDelayed(pending[0], 700);
                }
            });
        } else showPerson(activity, k, person, Local.of("Этот профиль"), null, null);
        sheet.body.addView(person, lp(activity, -1, -2, 0, 10, 0, 0));
        sheet.body.addView(status, lp(activity, -1, -2, 0, 10, 0, 0));
        final boolean[] anon = {false};
        sheet.body.addView(GiftSheets.anonRow(activity, k, anon), lp(activity, -1, -2, 0, 10, 0, 0));
        final boolean[] busy = {false};
        send[0] = iconButton(activity, Local.of("Передать"), "send", k.primary, k.onPrimary, v -> {
            if (target[0] == null || busy[0]) return;
            busy[0] = true;
            send[0].setAlpha(0.6f);
            Presents.give(one.id, target[0], anon[0], (ok, trouble) -> {
                busy[0] = false;
                send[0].setAlpha(1f);
                if (ok) {
                    sheet.close();
                    Screen.say(Local.of("Подарок передан"));
                    if (changed != null) changed.run();
                } else if (Mine.PROVE.equals(trouble)) {
                    sheet.close();
                    Screen.say("Действие недоступно");
                } else Screen.say(trouble);
            });
        });
        if (toUid == null) send[0].setAlpha(0.5f);
        sheet.body.addView(send[0], lp(activity, -1, 52, 0, 16, 0, 0));
        sheet.body.addView(GiftSheets.button(activity, Local.of("Отмена"), k.surface, k.ink, v -> sheet.close()), lp(activity, -1, 48, 0, 8, 0, 0));
        TextView note = GiftSheets.text(activity, Local.of("Подарок уйдёт сразу, вернуть его сможет только новый владелец"), k.soft, 13, false);
        note.setSingleLine(false);
        note.setGravity(Gravity.CENTER);
        sheet.body.addView(note, lp(activity, -1, -2, 8, 12, 8, 0));
        sheet.show();
    }

    private static void showPerson(Context c, GiftSheets.Colours k, LinearLayout person, String name, String handle, String avatar) {
        person.removeAllViews();
        ImageView face = TuneViews.cover(c, 40, 20, k.surface2);
        if (avatar != null && !avatar.isEmpty()) Covers.into(face, avatar);
        else face.setImageDrawable(SettingsGlyph.make("account_circle", k.onTonal));
        person.addView(face, lp(c, 40, 40, 0, 0, 12, 0));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(GiftSheets.text(c, name == null || name.isEmpty() ? (handle == null ? "" : handle) : name, k.onTonal, 15, true));
        if (handle != null && !handle.isEmpty()) words.addView(GiftSheets.text(c, "@" + handle, TuneParts.alpha(k.onTonal, 0.8f), 13, false));
        person.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView check = new ImageView(c);
        check.setImageDrawable(SettingsGlyph.make("check_circle", k.onTonal));
        person.addView(check, lp(c, 22, 22, 8, 0, 0, 0));
        person.setVisibility(View.VISIBLE);
    }

    static LinearLayout actions(final Activity activity, final GiftSheets.Sheet sheet, final Presents.One one, final Runnable changed) {
        final GiftSheets.Colours k = sheet.colours;
        LinearLayout grid = new LinearLayout(activity);
        final boolean collectible = one.collectible();
        int[] which = collectible ? new int[]{0, 1, 2} : new int[]{0};
        String[] allGlyphs = {"push_pin", "badge", "send"};
        String[] allWords = {
                one.pinned ? Local.of("Открепить") : Local.of("Закрепить"),
                one.worn ? Local.of("Снять") : Local.of("Носить"),
                Local.of("Передать")};

        boolean[] allOn = {one.pinned, one.worn, false};
        for (int i = 0; i < which.length; i++) {
            final int index = which[i];
            String[] glyphs = allGlyphs, words = allWords;
            boolean[] on = allOn;
            LinearLayout tile = new LinearLayout(activity);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(0, dp(activity, 10), 0, dp(activity, 9));
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(on[i] ? k.tonal : k.surface);
            shape.setCornerRadius(dp(activity, 18));
            tile.setBackground(shape);
            ImageView icon = new ImageView(activity);
            icon.setImageDrawable(SettingsGlyph.make(glyphs[index], on[index] ? k.onTonal : k.primary));
            tile.addView(icon, lp(activity, 24, 24, 0, 0, 0, 5));
            TextView label = GiftSheets.text(activity, words[index], on[index] ? k.onTonal : k.ink, 12, true);
            label.setGravity(Gravity.CENTER);
            tile.addView(label, lp(activity, -1, -2, 2, 0, 2, 0));
            boolean locked = (index == 2 || (index == 1 && !one.worn)) && !one.upgraded();
            if (locked) tile.setAlpha(0.5f);
            tile.setOnClickListener(v -> {
                if (locked) {
                    Screen.say(index == 1 ? Local.of("Носить можно только улучшенный подарок") : Local.of("Передать можно только улучшенный подарок"));
                    return;
                }
                act(activity, sheet, one, index, tile, changed);
            });
            Motion.touch(tile);
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) at.leftMargin = dp(activity, 8);
            grid.addView(tile, at);
        }
        return grid;
    }

    private static void act(final Activity activity, final GiftSheets.Sheet sheet, final Presents.One one, int index, final View tile, final Runnable changed) {
        Presents.Got<org.json.JSONObject> after = (answer, trouble) -> {
            tile.setAlpha(1f);
            if (answer != null) {
                sheet.close();
                if (changed != null) changed.run();
            } else if (Mine.PROVE.equals(trouble)) {
                sheet.close();
                Screen.say("Действие недоступно");
            } else Screen.say(trouble);
        };
        switch (index) {
            case 0:
                tile.setAlpha(0.6f);
                Presents.pin(one.id, !one.pinned, after);
                break;
            case 1:
                tile.setAlpha(0.6f);
                Presents.wear(one.id, !one.worn, (answer, trouble) -> {
                    if (answer != null) Screen.say(one.worn ? Local.of("Подарок снят") : Local.of("Подарок теперь рядом с ником"));
                    after.got(answer, trouble);
                });
                break;
            case 2:
                sheet.close();
                give(activity, one, null, changed);
                break;
        }
    }
}
