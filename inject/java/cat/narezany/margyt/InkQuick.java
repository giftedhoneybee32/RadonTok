package cat.narezany.margyt;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

final class InkQuick extends Dialog {

    private interface Moved { String at(int value, boolean live); }

    private static final int SHADE = 0x80;

    private final Activity activity;
    private final Skin skin;
    private final InkHead head;
    private final ColorDrawable veil = new ColorDrawable(0xFF000000);
    private final float d;
    private final int slop;
    private android.animation.ValueAnimator shade;
    private float shaded, downX, downY, lastY;
    private long lastAt;
    private float speed;
    private boolean closing, dragging, sideways;
    private SeekBar loud;

    static void show(Activity activity) {
        new InkQuick(activity).show();
    }

    static void drips(InkHead head, Activity activity, Skin skin, Runnable sponsor) {
        head.drip("visibility_off", Local.of("Призрак"), Ghost.on(Ghost.KEY), on -> Ghost.set(Ghost.KEY, on),
                () -> about(activity, skin, Local.of("Призрак"), Local.of("Никто не увидит, что ты в сети, читаешь или печатаешь, смотрел историю или профиль. «В сети» спрячется после перезапуска TikTok.")), "info");
        head.drip("bolt", Local.of("Быстрый"), DevicePerformance.light(), DevicePerformance::setLight,
                () -> about(activity, skin, Local.of("Быстрый режим"), Local.of("Убирает живое размытие, вращение аватарок, градиенты и тяжёлую анимацию. Помогает, когда телефон греется или TikTok тормозит.")), "info");
        head.drip("fast_forward", Local.of("Спонсор-блок"), SponsorBlock.enabled(), on -> SponsorBlock.set(SponsorBlock.KEY_ON, on), sponsor, "tune");
        if (MotionCues.available(activity)) head.drip("animation", Local.of("Укачивание"), MotionCues.enabled(), on -> MotionCues.setEnabled(activity, on),
                () -> about(activity, skin, Local.of("Укачивание"), Local.of("Точки по краям экрана двигаются вместе с машиной, как на iPhone. Глазам становится понятно, что ты едешь, и меньше укачивает.")), "info");
    }

    private static void about(Activity activity, Skin skin, String title, String words) {
        Panel.with(activity, skin, title).text(words).primary(Local.of("Понятно"), null).show();
    }

    private InkQuick(Activity activity) {
        super(activity, android.R.style.Theme_Translucent_NoTitleBar);
        this.activity = activity;
        this.skin = Skin.remembered(activity);
        d = activity.getResources().getDisplayMetrics().density;
        slop = android.view.ViewConfiguration.get(activity).getScaledTouchSlop();
        int statusId = activity.getResources().getIdentifier("status_bar_height", "dimen", "android");
        int status = statusId > 0 ? activity.getResources().getDimensionPixelSize(statusId) : dp(28);

        FrameLayout root = new FrameLayout(activity);
        root.setClipChildren(false);
        veil.setAlpha(0);
        root.setBackground(veil);
        root.setOnClickListener(v -> close());
        head = new InkHead(activity, status, 40, 26);
        head.over();
        head.setClickable(true);

        LinearLayout bar = new LinearLayout(activity);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(24), dp(8), dp(12), 0);
        TextView title = new TextView(activity);
        title.setText(Local.of("Быстрая панель"));
        title.setTextColor(Ink.milk());
        Ink.head(title, 33);
        title.setSingleLine(true);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView gear = new ImageView(activity);
        gear.setImageDrawable(Ink.glyph(activity, "settings", Ink.milk()));
        gear.setScaleType(ImageView.ScaleType.FIT_CENTER);
        gear.setPadding(dp(11), dp(11), dp(11), dp(11));
        gear.setContentDescription(Local.of("Все настройки MargyT"));
        gear.setOnClickListener(v -> settings(null));
        Motion.touch(gear);
        bar.addView(gear, new LinearLayout.LayoutParams(dp(48), dp(48)));
        head.inside().addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));

        AudioManager sound = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
        if (sound != null) {
            final int most = Math.max(1, sound.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            loud = slider(Local.of("Громкость"), most, sound.getStreamVolume(AudioManager.STREAM_MUSIC), (value, live) -> {
                if (live) try { sound.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0); } catch (Throwable ignored) { }
                return Math.round(value * 100f / most) + "%";
            });
        }
        drips(head, activity, skin, () -> settings("sponsor"));
        root.addView(head, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        setContentView(root);

        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setWindowAnimations(0);
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(0);
            window.setNavigationBarColor(0);
            if (android.os.Build.VERSION.SDK_INT >= 28) window.getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                    window.setDecorFitsSystemWindows(false);
                    Ink.deep(window);
                }
            else window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            Ink.bars(window);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        Ink.dress(root);
        head.pour();
        setOnShowListener(dialog -> {
            head.pour();
            shade(1f);
        });
    }

    private int dp(float value) { return Math.round(value * d); }

    @Override public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (loud == null || !InkVolume.mine(event)) return super.dispatchKeyEvent(event);
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
            AudioManager sound = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            sound.adjustStreamVolume(AudioManager.STREAM_MUSIC, event.getKeyCode() == android.view.KeyEvent.KEYCODE_VOLUME_UP ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
            loud.setProgress(sound.getStreamVolume(AudioManager.STREAM_MUSIC), true);
        }
        return true;
    }

    private SeekBar slider(String name, int most, int now, Moved moved) {
        LinearLayout line = new LinearLayout(activity);
        line.setPadding(dp(24), dp(10), dp(24), 0);
        TextView label = new TextView(activity);
        label.setText(name);
        label.setTextColor(Ink.milk());
        Ink.name(label);
        line.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView value = new TextView(activity);
        value.setTextColor(Ink.rim());
        value.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16);
        value.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        value.setText(moved.at(now, false));
        line.addView(value);
        head.inside().addView(line);
        SeekBar bar = new SeekBar(activity);
        bar.setMax(most);
        bar.setProgress(Math.max(0, Math.min(most, now)));
        bar.setContentDescription(name);
        Expressive.slider(bar, Ink.rim(), Ink.wire());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek, int progress, boolean user) {
                value.setText(moved.at(progress, user));
            }
            @Override public void onStartTrackingTouch(SeekBar seek) { sideways = true; }
            @Override public void onStopTrackingTouch(SeekBar seek) { }
        });
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        at.leftMargin = at.rightMargin = dp(12);
        head.inside().addView(bar, at);
        return bar;
    }

    private void settings(String shelf) {
        close();
        Intent intent = new Intent(activity, SettingsActivity.class);
        if (shelf != null) intent.putExtra("margyt_shelf", shelf);
        activity.startActivity(intent);
    }

    private void shade(float to) {
        if (shade != null) shade.cancel();
        shade = android.animation.ValueAnimator.ofFloat(shaded, to);
        shade.setDuration(280L);
        shade.addUpdateListener(a -> dim((Float) a.getAnimatedValue()));
        shade.start();
    }

    private void dim(float amount) {
        shaded = amount;
        veil.setAlpha(Math.round(SHADE * amount));
    }

    void close() {
        if (closing) return;
        closing = true;
        shade(0f);
        head.drain(() -> {
            try {
                if (!activity.isDestroyed()) super.dismiss();
            } catch (Throwable ignored) {
            }
        });
    }

    @Override public void onBackPressed() { close(); }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (closing) return true;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = lastY = event.getRawY();
                lastAt = event.getEventTime();
                speed = 0f;
                dragging = sideways = false;
                break;
            case MotionEvent.ACTION_MOVE: {
                float dy = event.getRawY() - downY, dx = Math.abs(event.getRawX() - downX);
                if (!dragging && !sideways) {
                    if (dx > slop && dx > Math.abs(dy)) sideways = true;
                    else if (dy < -slop * 1.5f) {
                        dragging = true;
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        downY = event.getRawY();
                        dy = 0f;
                    }
                }
                float dt = Math.max(1f, event.getEventTime() - lastAt) / 1000f;
                speed = speed * .5f + (event.getRawY() - lastY) / dt * .5f;
                lastY = event.getRawY();
                lastAt = event.getEventTime();
                if (dragging) {
                    float full = Math.max(1f, head.getHeight()), amount = 1f + (dy > 0 ? dy * .2f : dy) / full;
                    head.lift(amount);
                    dim(Ink.clamp(amount, 0f, 1f));
                    return true;
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    if (shaded < .78f || speed < -700f * d) close();
                    else {
                        head.settleDown();
                        shade(1f);
                    }
                    return true;
                }
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }
}
