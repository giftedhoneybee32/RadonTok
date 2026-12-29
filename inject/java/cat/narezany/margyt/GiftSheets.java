package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputFilter;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

final class GiftSheets {
    private GiftSheets() {}

    static final class Colours {
        final boolean dark;
        final int ground, surface, surface2, ink, soft, primary, onPrimary, tonal, onTonal;

        Colours(Context context) {
            Skin skin = Skin.remembered(context);
            dark = skin.dark();
            ground = Design.m3SurfaceLow(skin);
            surface = Design.m3SurfaceHighest(skin);
            surface2 = Expressive.mix(surface, Design.m3OnSurface(skin), 0.1f);
            ink = Design.m3OnSurface(skin);
            soft = Design.m3OnSurfaceVariant(skin);
            primary = Design.m3Primary(skin);
            onPrimary = Design.m3OnPrimary(skin);
            tonal = Design.m3TonalContainer(skin);
            onTonal = Design.m3OnTonalContainer(skin);
        }
    }

    static int dp(Context context, float v) {
        return TuneParts.dp(context, v);
    }

    static LinearLayout.LayoutParams lp(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w == -1 ? ViewGroup.LayoutParams.MATCH_PARENT : w == -2 ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(c, w),
                h == -1 ? ViewGroup.LayoutParams.MATCH_PARENT : h == -2 ? ViewGroup.LayoutParams.WRAP_CONTENT : dp(c, h));
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static TextView text(Context c, String words, int colour, float sp, boolean bold) {
        TextView view = TuneViews.text(c, words, colour, sp, bold);
        if (bold) view.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        return view;
    }

    static String counted(long n, String ru1, String ru2, String ru5, String uk1, String uk2, String uk5, String en1, String en5) {
        int language = Text.language3();
        long tail = Math.abs(n) % 100, last = tail % 10;
        int form = tail >= 11 && tail <= 14 ? 2 : last == 1 ? 0 : last >= 2 && last <= 4 ? 1 : 2;
        String word = language == 2 ? (n == 1 ? en1 : en5) : language == 1 ? (form == 0 ? uk1 : form == 1 ? uk2 : uk5) : (form == 0 ? ru1 : form == 1 ? ru2 : ru5);
        return number(n) + " " + word;
    }

    static String presentsCount(long n) {
        return counted(n, "подарок", "подарка", "подарков", "подарунок", "подарунки", "подарунків", "gift", "gifts");
    }

    static LinearLayout anonRow(Context c, Colours k, boolean[] state) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 16), dp(c, 8), dp(c, 12), dp(c, 8));
        row.setMinimumHeight(dp(c, 52));
        GradientDrawable back = new GradientDrawable();
        back.setColor(k.surface);
        back.setCornerRadius(dp(c, 20));
        row.setBackground(back);
        ImageView mask = new ImageView(c);
        mask.setImageDrawable(SettingsGlyph.make("visibility_off", k.primary));
        row.addView(mask, lp(c, 22, 22, 0, 0, 12, 0));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(text(c, Local.of("Анонимно"), k.ink, 15, true));
        TextView hint = text(c, Local.of("Твоего имени не будет в отправителе"), k.soft, 12, false);
        hint.setSingleLine(false);
        words.addView(hint);
        row.addView(words, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        M3Switch toggle = new M3Switch(c);
        toggle.colours(k.primary, k.soft, k.surface);
        toggle.setChecked(state[0], false);
        toggle.setOnChanged(checked -> state[0] = checked);
        row.addView(toggle, lp(c, 52, 32, 10, 0, 0, 0));
        row.setOnClickListener(v -> toggle.setChecked(!state[0], true));
        return row;
    }

    static String number(long value) {
        return String.format(java.util.Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    static final class Sheet {
        final Dialog dialog;
        final LinearLayout body;
        final Colours colours;
        private final LinearLayout card;

        Sheet(Activity activity) {
            colours = new Colours(activity);
            dialog = new Dialog(activity, android.R.style.Theme_Translucent_NoTitleBar);
            FrameLayout root = new FrameLayout(activity);
            root.setBackgroundColor(0x8C000000);
            root.setAlpha(0f);
            root.setOnClickListener(v -> close());
            final ScrollView[] scrollHolder = new ScrollView[1];
            final float slop = android.view.ViewConfiguration.get(activity).getScaledTouchSlop();
            card = new LinearLayout(activity) {
                private float downY, lastY;
                private boolean dragging, fromGrab;
                private android.view.VelocityTracker speed;

                @Override
                public boolean onInterceptTouchEvent(android.view.MotionEvent event) {
                    switch (event.getActionMasked()) {
                        case android.view.MotionEvent.ACTION_DOWN:
                            downY = lastY = event.getRawY();
                            dragging = false;
                            fromGrab = event.getY() < dp(activity, 30);
                            if (speed != null) speed.recycle();
                            speed = android.view.VelocityTracker.obtain();
                            speed.addMovement(event);
                            return false;
                        case android.view.MotionEvent.ACTION_MOVE:
                            float dy = event.getRawY() - downY;
                            boolean top = scrollHolder[0] == null || scrollHolder[0].getScrollY() <= 0;
                            if (dy > slop && (fromGrab || top)) {
                                dragging = true;
                                lastY = event.getRawY();
                                return true;
                            }
                            return false;
                        default:
                            return false;
                    }
                }

                @Override
                public boolean onTouchEvent(android.view.MotionEvent event) {
                    if (speed != null) speed.addMovement(event);
                    switch (event.getActionMasked()) {
                        case android.view.MotionEvent.ACTION_DOWN:
                            downY = lastY = event.getRawY();
                            fromGrab = event.getY() < dp(activity, 30);
                            dragging = fromGrab;
                            if (speed != null) speed.recycle();
                            speed = android.view.VelocityTracker.obtain();
                            speed.addMovement(event);
                            return true;
                        case android.view.MotionEvent.ACTION_MOVE:
                            if (!dragging) {
                                if (event.getRawY() - downY > slop) dragging = true;
                                else return true;
                            }
                            float moved = Math.max(0f, getTranslationY() + event.getRawY() - lastY);
                            lastY = event.getRawY();
                            setTranslationY(moved);
                            if (getParent() instanceof View) ((View) getParent()).setAlpha(Math.max(0.35f, 1f - moved / Math.max(1f, getHeight())));
                            return true;
                        case android.view.MotionEvent.ACTION_UP:
                        case android.view.MotionEvent.ACTION_CANCEL:
                            float fling = 0f;
                            if (speed != null) {
                                speed.computeCurrentVelocity(1000);
                                fling = speed.getYVelocity();
                                speed.recycle();
                                speed = null;
                            }
                            if (dragging && (getTranslationY() > getHeight() * 0.25f || fling > dp(activity, 900))) close();
                            else {
                                animate().translationY(0).setDuration(220).setInterpolator(new DecelerateInterpolator(2f)).start();
                                if (getParent() instanceof View) ((View) getParent()).animate().alpha(1f).setDuration(220).start();
                            }
                            dragging = false;
                            return true;
                        default:
                            return true;
                    }
                }
            };
            card.setOrientation(LinearLayout.VERTICAL);
            card.setClickable(true);
            GradientDrawable back = new GradientDrawable();
            float r = dp(activity, 28);
            back.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            back.setColor(colours.ground);
            card.setBackground(back);
            View grab = new View(activity);
            GradientDrawable grabShape = new GradientDrawable();
            grabShape.setColor(colours.dark ? 0xFF5A5A5A : 0xFFBDBDBD);
            grabShape.setCornerRadius(dp(activity, 2));
            grab.setBackground(grabShape);
            LinearLayout.LayoutParams grabAt = lp(activity, 36, 4, 0, 10, 0, 12);
            grabAt.gravity = Gravity.CENTER_HORIZONTAL;
            card.addView(grab, grabAt);
            ScrollView scroll = new ScrollView(activity);
            scrollHolder[0] = scroll;
            scroll.setVerticalScrollBarEnabled(false);
            body = new LinearLayout(activity);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(dp(activity, 16), 0, dp(activity, 16), dp(activity, 20));
            scroll.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            FrameLayout.LayoutParams cardAt = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
            cardAt.topMargin = dp(activity, 48);
            root.addView(card, cardAt);
            final int cardBottom = card.getPaddingBottom();
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                int ime = 0, nav = 0;
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    ime = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom;
                    nav = insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
                } else {
                    nav = insets.getSystemWindowInsetBottom();
                }
                view.setPadding(0, 0, 0, ime > nav ? ime : 0);
                card.setPadding(card.getPaddingLeft(), card.getPaddingTop(), card.getPaddingRight(), cardBottom + (ime > nav ? 0 : nav));
                return insets;
            });
            dialog.setContentView(root);
            dialog.setOnShowListener(d -> {
                root.animate().alpha(1f).setDuration(200).start();
                card.setTranslationY(card.getHeight() > 0 ? card.getHeight() : dp(activity, 600));
                card.animate().translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator(2.2f)).start();
            });
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(0));
                window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                window.setNavigationBarColor(colours.ground);
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                if (android.os.Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false);
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }
            dialog.setCancelable(true);
        }

        void show() {
            dialog.show();
        }

        void close() {
            card.animate().translationY(card.getHeight()).setDuration(220).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        try {
                            dialog.dismiss();
                        } catch (Throwable ignored) {
                        }
                    }).start();
        }
    }

    static FrameLayout hero(Context c, Presents.One one, Presents.Kind kind, Colours colours, int heightDp, int pictureDp) {
        FrameLayout hero = new FrameLayout(c);
        Presents.One shown = one;
        if (shown == null) {
            shown = new Presents.One();
            shown.kind = kind == null ? "" : kind.id;
        }
        hero.setBackground(new PresentsTab.Art(shown, kind, colours.surface, colours.primary, true));
        final float r = dp(c, 24);
        hero.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
        hero.setClipToOutline(true);
        ImageView picture = new ImageView(c);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (kind != null && kind.picture() != null) Covers.into(picture, kind.picture());
        else picture.setImageDrawable(SettingsGlyph.make("redeem_fill", colours.primary));
        hero.addView(picture, new FrameLayout.LayoutParams(dp(c, pictureDp), dp(c, pictureDp), Gravity.CENTER));
        hero.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, heightDp)));
        return hero;
    }

    static TextView button(Context c, String words, int fill, int ink, View.OnClickListener tap) {
        TextView button = text(c, words, ink, 16, true);
        button.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(c, 26));
        button.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(TuneParts.alpha(ink, 0.18f)), shape, null));
        button.setOnClickListener(tap);
        Motion.touch(button);
        return button;
    }

    static LinearLayout tableRow(Context c, Colours k, String key, View value, int index, int count) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, 44));
        row.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        GradientDrawable back = new GradientDrawable();
        float big = dp(c, 20), small = dp(c, 4);
        float top = index == 0 ? big : small, bottom = index == count - 1 ? big : small;
        back.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
        back.setColor(k.surface);
        row.setBackground(back);
        TextView name = text(c, key, k.soft, 14, false);
        row.addView(name, new LinearLayout.LayoutParams(dp(c, 92), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(value, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    static LinearLayout valueLine(Context c) {
        LinearLayout line = new LinearLayout(c);
        line.setGravity(Gravity.CENTER_VERTICAL);
        return line;
    }

    static TextView chip(Context c, Colours k, String words) {
        TextView chip = text(c, words, k.soft, 12, false);
        chip.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(k.surface2);
        shape.setCornerRadius(dp(c, 10));
        chip.setBackground(shape);
        return chip;
    }

    static void details(final Activity activity, final Presents.One one, final boolean own, final Runnable changed) {
        final Sheet sheet = new Sheet(activity);
        Colours k = sheet.colours;
        Presents.Kind kind = Presents.kind(one.kind);
        FrameLayout top = hero(activity, one, kind, k, 180, 120);
        if (own) {
            FrameLayout eye = new FrameLayout(activity);
            GradientDrawable round = new GradientDrawable();
            round.setShape(GradientDrawable.OVAL);
            round.setColor(0x4D000000);
            eye.setBackground(round);
            ImageView glyph = new ImageView(activity);
            glyph.setImageDrawable(SettingsGlyph.make(one.hidden ? "visibility_off" : "visibility", 0xFFFFFFFF));
            eye.addView(glyph, new FrameLayout.LayoutParams(dp(activity, 20), dp(activity, 20), Gravity.CENTER));
            FrameLayout.LayoutParams eyeAt = new FrameLayout.LayoutParams(dp(activity, 36), dp(activity, 36), Gravity.TOP | Gravity.END);
            eyeAt.topMargin = dp(activity, 10);
            eyeAt.rightMargin = dp(activity, 10);
            top.addView(eye, eyeAt);
            eye.setOnClickListener(v -> {
                eye.setAlpha(0.6f);
                Presents.hide(one.id, !one.hidden, (answer, trouble) -> {
                    eye.setAlpha(1f);
                    if (answer != null) {
                        sheet.close();
                        Screen.say(one.hidden ? Local.of("Подарок снова виден всем") : Local.of("Подарок скрыт из профиля"));
                        if (changed != null) changed.run();
                    } else if (Mine.PROVE.equals(trouble)) {
                        sheet.close();
                        Screen.say("Действие недоступно");
                    } else Screen.say(trouble);
                });
            });
            Motion.touch(eye);
        }
        sheet.body.addView(top);
        TextView title = text(activity, kind == null ? one.kind : kind.title, k.ink, 22, true);
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(false);
        sheet.body.addView(title, lp(activity, -1, -2, 0, 10, 0, 0));
        String sub = !one.collectible() ? Local.of("Подарок")
                : (kind != null && kind.total > 0 ? Local.of("Коллекционный подарок") : Local.of("Подарок")) + " · №" + one.shown()
                + (kind != null && kind.total > 0 ? " " + Local.of("из") + " " + kind.total : "");
        TextView subtitle = text(activity, sub, k.soft, 13, false);
        subtitle.setGravity(Gravity.CENTER);
        sheet.body.addView(subtitle, lp(activity, -1, -2, 0, 1, 0, 12));
        if (own) sheet.body.addView(GiftActions.actions(activity, sheet, one, changed), lp(activity, -1, -2, 0, 0, 0, 12));
        java.util.List<Object[]> rows = new java.util.ArrayList<>();
        if ((one.fromName == null || one.fromName.isEmpty()) && one.from != null && one.from.equals(Account.id())) {
            one.fromName = Account.profileName();
            one.fromHandle = Account.profileHandle();
            one.fromAvatar = Account.profileAvatar();
        }
        if (one.from == null || one.from.isEmpty()) {
            String origin = "admin".equals(one.origin) ? "RadonTok" : null;
            if (origin != null) rows.add(new Object[]{Local.of("От"), text(activity, origin, k.ink, 15, true)});
        }
        if (one.anon) {
            LinearLayout who = valueLine(activity);
            ImageView mask = new ImageView(activity);
            mask.setImageDrawable(SettingsGlyph.make("visibility_off", k.soft));
            who.addView(mask, lp(activity, 22, 22, 0, 0, 8, 0));
            who.addView(text(activity, Local.of("Аноним"), k.ink, 15, true));
            rows.add(new Object[]{Local.of("От"), who});
        }
        if (one.from != null && !one.from.isEmpty()) {
            LinearLayout who = valueLine(activity);
            ImageView face = TuneViews.cover(activity, 28, 14, k.surface2);
            if (one.fromAvatar != null && !one.fromAvatar.isEmpty()) Covers.into(face, one.fromAvatar);
            who.addView(face);
            String name = one.fromName != null && !one.fromName.isEmpty() ? one.fromName
                    : one.fromHandle != null && !one.fromHandle.isEmpty() ? "@" + one.fromHandle : Local.of("Профиль");
            who.addView(text(activity, name, k.primary, 15, true), lp(activity, -2, -2, 8, 0, 0, 0));
            who.setOnClickListener(v -> openProfile(activity, one.from));
            rows.add(new Object[]{Local.of("От"), who});
        }
        if (one.caption != null && !one.caption.isEmpty()) {
            TextView words = text(activity, one.caption, k.ink, 15, false);
            words.setSingleLine(false);
            words.setEllipsize(null);
            rows.add(new Object[]{Local.of("Подпись"), words});
        }
        Presents.Look backdrop = Presents.backdrop(one.backdrop), pattern = Presents.pattern(one.pattern);
        if (backdrop != null) {
            LinearLayout line = valueLine(activity);
            View swatch = new View(activity);
            GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{backdrop.top, backdrop.bottom});
            shape.setCornerRadius(dp(activity, 6));
            swatch.setBackground(shape);
            line.addView(swatch, lp(activity, 18, 18, 0, 0, 8, 0));
            line.addView(text(activity, backdrop.name, k.ink, 15, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            line.addView(chip(activity, k, percent(backdrop.chance)));
            rows.add(new Object[]{Local.of("Фон"), line});
        }
        if (pattern != null) {
            LinearLayout line = valueLine(activity);
            ImageView mark = new ImageView(activity);
            mark.setImageDrawable(SettingsGlyph.make(pattern.id, k.primary));
            line.addView(mark, lp(activity, 18, 18, 0, 0, 8, 0));
            line.addView(text(activity, pattern.name, k.ink, 15, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            line.addView(chip(activity, k, percent(pattern.chance)));
            rows.add(new Object[]{Local.of("Узор"), line});
        }
        if (one.owners > 1) rows.add(new Object[]{Local.of("Владельцы"), text(activity, String.valueOf(one.owners), k.ink, 15, false)});
        if (one.got > 0) rows.add(new Object[]{Local.of("Получен"), text(activity,
                new java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale.getDefault()).format(new java.util.Date(one.got * 1000L)), k.ink, 15, false)});
        LinearLayout table = new LinearLayout(activity);
        table.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < rows.size(); i++) {
            LinearLayout row = tableRow(activity, k, (String) rows.get(i)[0], (View) rows.get(i)[1], i, rows.size());
            LinearLayout.LayoutParams at = lp(activity, -1, -2, 0, i == 0 ? 0 : 2, 0, 0);
            table.addView(row, at);
        }
        sheet.body.addView(table);
        sheet.show();
    }

    static String percent(double chance) {
        return (chance == Math.floor(chance) ? String.valueOf((int) chance) : String.valueOf(chance)).replace('.', ',') + "%";
    }

    static void openProfile(Activity activity, String uid) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("snssdk1233://user/profile/" + uid));
            intent.setPackage(activity.getPackageName());
            activity.startActivity(intent);
        } catch (Throwable error) {
            Diary.note("gift sender profile: " + error);
        }
    }
}
