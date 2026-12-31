package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** A single background layer. Positions are calculated without allocating per frame. */
final class SettingsSnow extends View {
    static final String KEY = "rt_settings_snow";
    private static final int COUNT = 26;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private long start;
    private boolean resumed, running;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            invalidate();
            postDelayed(this, 50);
        }
    };

    SettingsSnow(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(density);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setVisibility(GONE);
    }

    void update(boolean enabled, int colour) {
        paint.setColor(colour);
        setVisibility(enabled ? VISIBLE : GONE);
        schedule();
    }

    void resume(boolean value) {
        resumed = value;
        schedule();
    }

    private void schedule() {
        boolean next = resumed && isAttachedToWindow() && getWindowVisibility() == VISIBLE && isShown();
        if (next == running) return;
        running = next;
        if (next) {
            start = SystemClock.uptimeMillis();
            post(tick);
        } else removeCallbacks(tick);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); schedule(); }
    @Override protected void onDetachedFromWindow() {
        running = false;
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        schedule();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!running) return;
        float seconds = (SystemClock.uptimeMillis() - start) * .001f;
        float height = getHeight() + 16 * density;
        for (int i = 0; i < COUNT; i++) {
            float x = getWidth() * ((i * 43 + 4) % 101) / 101f
                    + (float) Math.sin(seconds * .6 + i) * 9 * density;
            float y = (height * ((i * 69 + 7) % 103) / 103f
                    + seconds * density * (11 + i % 9)) % height - 8 * density;
            float r = density * (1.8f + i % 4 * .6f);
            paint.setAlpha(50 + i % 5 * 13);
            canvas.drawLine(x, y - r, x, y + r, paint);
            canvas.drawLine(x - .866f*r, y - .5f*r, x + .866f*r, y + .5f*r, paint);
            canvas.drawLine(x - .866f*r, y + .5f*r, x + .866f*r, y - .5f*r, paint);
        }
    }
}
