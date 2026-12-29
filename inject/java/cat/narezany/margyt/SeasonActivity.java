package cat.narezany.margyt;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.function.Consumer;

public final class SeasonActivity extends Activity implements SeasonHost {
    private SeasonGame game;
    private TextView wait;
    private boolean front, loading;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (Build.VERSION.SDK_INT >= 28) {
                getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
        } catch (Throwable ignored) {
        }
        if (!Season.open()) {
            finish();
            return;
        }
        wait = new TextView(this);
        wait.setGravity(Gravity.CENTER);
        wait.setTextColor(0xFFDDEBFF);
        wait.setTextSize(18);
        wait.setBackgroundColor(Color.BLACK);
        wait.setOnClickListener(v -> begin());
        setContentView(wait);
        immersive();
        begin();
    }

    private void begin() {
        if (loading || game != null) return;
        loading = true;
        if (Season.ready(this)) {
            start();
            return;
        }
        percent(0);
        Net.away("season: download", () -> {
            Throwable trouble = null;
            try {
                Season.fetch(getApplicationContext(), done -> runOnUiThread(() -> percent(done)));
            } catch (Throwable error) {
                Diary.note("season: " + error);
                trouble = error;
            }
            final boolean fine = trouble == null;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (fine) {
                    start();
                } else {
                    loading = false;
                    wait.setText(Text.pick("Не скачалось. Проверь интернет и нажми на экран.", "Не завантажилось. Перевір інтернет і натисни на екран.", "It didn't download. Check your connection and tap the screen."));
                }
            });
        });
    }

    private void percent(int done) {
        if (game == null) wait.setText(Text.pick("Загружаю игру… ", "Завантажую гру… ", "Loading the game… ") + done + "%");
    }

    private void start() {
        loading = false;
        try {
            SeasonGame one = Season.load(this);
            View view = one.open(this, Season.folder(this), this);
            game = one;
            setContentView(view);
            immersive();
            if (front) game.resume();
            Diary.note("season: the game is open");
        } catch (Throwable error) {
            Diary.note("season: " + error);
            wait.setText(Text.pick("Игра не запустилась: ", "Гра не запустилась: ", "The game didn't start: ") + error.getClass().getSimpleName());
        }
    }

    private void immersive() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.hide(WindowInsets.Type.systemBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive();
    }

    @Override
    protected void onResume() {
        super.onResume();
        front = true;
        if (game != null) game.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        front = false;
        if (game != null) game.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (game != null) game.release();
    }

    @Override
    public void onBackPressed() {
        if (game != null) game.back();
        else super.onBackPressed();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        return game != null && game.key(code, true, event.getRepeatCount()) || super.onKeyDown(code, event);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent event) {
        return game != null && game.key(code, false, 0) || super.onKeyUp(code, event);
    }

    @Override
    public void close() { finish(); }

    @Override
    public void finish(Consumer<String> answer) { Season.finish(answer); }

    @Override
    public boolean over() { return Season.expired(); }

    @Override
    public String language() { return Text.pick("ru", "uk", "en"); }

    @Override
    public void note(String said) { Diary.note("season: " + said); }
}
