package cat.narezany.margyt;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.*;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class RadonThanksSpace extends ScrollView {
    private static final String CREATOR_TIKTOK = "https://www.tiktok.com/@giftedhoneybee33";
    private static final String CREATOR_TELEGRAM = "https://t.me/GiftedHoneyBeeBeeSwarmSimulator";
    private static final String OPENAI_TIKTOK = "https://www.tiktok.com/@openai";
    private static final String GEMINI_TIKTOK = "https://www.tiktok.com/@googlegemini";

    private static final String GEMINI_TELEGRAM = "";
    private static final String OPENAI_TELEGRAM = "";

    interface Open { void link(String url); }
    private final Activity activity;
    private final Open open;
    private final LinearLayout column;
    private final ValueAnimator clock = ValueAnimator.ofFloat(0, (float) (Math.PI * 2));
    private final Planet[] planets = new Planet[3];

    RadonThanksSpace(Activity activity, Open open) {
        super(activity);
        this.activity = activity;
        this.open = open;
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF102C48, 0xFF070C1D, 0xFF1C1435}));
        column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        addView(column, new ScrollView.LayoutParams(-1, -2));
        setTopInset(dp(56));
        TextView heading = label(Text.THANKS, 25, Color.WHITE);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 0, 0, dp(18));
        column.addView(heading);
        TextView hint = label("Нажми на планету для открытия соцсетей", 14, 0xFFE0ECFF);
        hint.setGravity(Gravity.CENTER);
        column.addView(hint);
        person(0, "GiftedHoneyBee33", "Создатель RadonTok", CREATOR_TIKTOK, CREATOR_TELEGRAM, 0xFF38BFF8);
        person(1, "@googlegemini", "Сопровождатель по созданию", GEMINI_TIKTOK, GEMINI_TELEGRAM, 0xFFAB91FF);
        person(2, "@openai", "Кодер Мода", OPENAI_TIKTOK, OPENAI_TELEGRAM, 0xFFFFB871);

        clock.setDuration(24000);
        clock.setRepeatCount(ValueAnimator.INFINITE);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a -> {
            float phase = (float) a.getAnimatedValue();
            for (Planet p : planets) {
                if (p.getParent() instanceof View && ((View) p.getParent()).getBottom() > getScrollY()
                        && ((View) p.getParent()).getTop() < getScrollY() + getHeight()) {
                    p.angle = phase * (2 + p.index) + 2 * p.index;
                    p.invalidate();
                }
            }
        });
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    void setTopInset(int top) { column.setPadding(dp(12), top, dp(12), dp(48)); }

    private TextView label(String text, int sp, int color) {
        TextView v = new TextView(activity);
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (sp >= 17) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    private void links(String name, String tiktokUrl, String telegramUrl) {
        Panel sheet = Panel.with(activity, Skin.forSettings(activity), name);
        sheet.primary("Открыть TikTok", () -> open.link(tiktokUrl));
        if (telegramUrl != null && !telegramUrl.trim().isEmpty())
            sheet.quiet("Открыть Telegram", () -> open.link(telegramUrl));
        sheet.show();
    }

    private void person(int i, String name, String role, String tiktokUrl, String telegramUrl, int color) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        Planet p = planets[i] = new Planet(i, color);
        p.setContentDescription(name + " · Открыть ссылки");
        p.setOnClickListener(v -> links(name, tiktokUrl, telegramUrl));
        row.addView(p, new LinearLayout.LayoutParams(dp(104), dp(104)));
        LinearLayout description = new LinearLayout(activity);
        description.setOrientation(LinearLayout.VERTICAL);
        description.setPadding(dp(6), 0, dp(8), 0);
        TextView nick = label(name, 17, Color.WHITE);
        nick.setPadding(0, dp(10), 0, dp(6));
        nick.setOnClickListener(v -> links(name, tiktokUrl, telegramUrl));
        nick.setOnLongClickListener(v -> {
            if (i == 0) links(name, tiktokUrl, telegramUrl);
            else open.link(tiktokUrl);
            return true;
        });
        description.addView(nick);
        description.addView(label(role, 14, color));
        row.addView(description, new LinearLayout.LayoutParams(0, -2, 1));
        column.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void sync() {
        if (clock == null || !isAttachedToWindow()) return;
        if (hasWindowFocus() && getWindowVisibility() == VISIBLE && isShown()) {
            if (clock.isPaused()) clock.resume();
            else if (!clock.isStarted()) clock.start();
        } else if (clock.isStarted() && !clock.isPaused()) clock.pause();
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); sync(); }
    @Override protected void onDetachedFromWindow() { clock.cancel(); super.onDetachedFromWindow(); }
    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); sync(); }
    @Override protected void onVisibilityChanged(View v, int state) { super.onVisibilityChanged(v, state); sync(); }
    @Override protected void onWindowVisibilityChanged(int state) { super.onWindowVisibilityChanged(state); sync(); }

    private final class Planet extends View {
        final int index;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF ring = new RectF(-39, -12, 39, 12);
        final Shader globe, halo;
        float angle;

        Planet(int i, int color) {
            super(activity);
            index = i;
            globe = new RadialGradient(-10, -13, 39, new int[]{0xFFFFFFFF, color, 0xFF182349},
                    new float[]{0f, .42f, 1f}, Shader.TileMode.CLAMP);
            halo = new RadialGradient(0, 0, 46, new int[]{color, color & 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            c.save();
            c.scale(getWidth() / 104f, getHeight() / 104f);
            float x = (float) Math.cos(angle), y = (float) Math.sin(angle);
            c.translate(52 + 4*x, 52 + 6*y);
            c.rotate(-26 + index * 23 + y * 5);
            paint.setShader(halo);
            paint.setAlpha(116);
            c.drawCircle(0, 0, 46, paint);
            paint.setShader(null);
            paint.setColor(0x779ECFFA);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.25f);
            c.drawOval(ring, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            if (y < 0) c.drawCircle(39*x, 12*y, 3, paint);
            paint.setShader(globe);
            c.drawCircle(0, 0, 25, paint);
            paint.setShader(null);
            paint.setColor(0xC0E4F6FF);
            paint.setStyle(Paint.Style.STROKE);
            c.drawArc(ring, 0, 180, false, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            if (y >= 0) c.drawCircle(39*x, 12*y, 3, paint);
            c.restore();
        }
    }
}
