package cat.narezany.margyt;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;


/**
 * The birthday game's screen: the 640x480 picture in the middle, sideways, a pad on the left and the buttons on the
 * right in the empty strips beside it. Keys work too.
 */
public final class PartyActivity extends Activity implements PartyGame.Host {
    private PartyGame game;
    private PartyStage stage;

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
        game = new PartyGame(this, this);
        stage = new PartyStage(this, game);
        setContentView(stage);
        immersive();
        Diary.note("party: the birthday game is open");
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
                stage.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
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
        game.resume();
        stage.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stage.stop();
        game.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stage.stop();
        game.release();
    }

    @Override
    public void onBackPressed() {
        game.back();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent event) {
        int a = PartyStage.action(code);
        if (a < 0) return super.onKeyDown(code, event);
        if (event.getRepeatCount() == 0) game.input.press(a);
        return true;
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent event) {
        int a = PartyStage.action(code);
        if (a < 0) return super.onKeyUp(code, event);
        game.input.release(a);
        return true;
    }


    // ------------------------------------------------------------ PartyGame.Host

    @Override
    public void close() {
        finish();
    }

    @Override
    public boolean over() {
        return Party.expired();
    }

    /** The party hat, from the server; says in words what happened. */
    @Override
    public void claimBadge(java.util.function.Consumer<String> answer) {
        try {
            Mine.takeParty((ok, trouble) -> {
                if (ok) answer.accept("Значок «Праздничный колпак» теперь твой! Он уже в профиле MargyT.");
                else if (Mine.PROVE.equals(trouble)) answer.accept("Чтобы получить значок, подтверди свой аккаунт в настройках MargyT, раздел «Значки». Потом зайди сюда ещё раз: праздник сохранён.");
                else if ("early".equals(trouble)) answer.accept("Значок выдают с 24 ноября. Приходи в день рождения!");
                else answer.accept("Значок не выдался: " + (trouble == null || trouble.isEmpty() ? "нет связи с сервером" : trouble) + ". Зайди сюда ещё раз позже.");
            });
        } catch (Throwable error) {
            Diary.note("party badge: " + error);
            answer.accept("Значок не выдался. Зайди сюда ещё раз позже.");
        }
    }

}
