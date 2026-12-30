package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

final class InkTabs extends LinearLayout {

    interface Picked { void at(int index); }

    private final TextView[] names;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Ink.Spring left = new Ink.Spring(0, 210f, 22f), right = new Ink.Spring(0, 210f, 22f);
    private final float d;
    private final boolean big;
    private int chosen;
    private boolean placed;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            left.step(dt);
            right.step(dt);
            boolean busy = !left.still(.4f) || !right.still(.4f);
            if (!busy) { left.snap(); right.snap(); }
            invalidate();
            return busy && isAttachedToWindow();
        }
    };

    InkTabs(Context context, String[] labels, int chosen, boolean big, Picked picked) {
        super(context);
        this.d = getResources().getDisplayMetrics().density;
        this.chosen = chosen;
        this.big = big;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setWillNotDraw(false);
        setPadding(0, Math.round(4 * d), 0, Math.round(14 * d));
        names = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView name = new TextView(context);
            name.setText(labels[i]);
            name.setSingleLine(true);
            name.setGravity(Gravity.CENTER);
            name.setMinHeight(Math.round(44 * d));
            if (big) Ink.head(name, labels.length > 4 ? 19.5f : 23);
            else {
                name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
                name.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
                name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
            name.setFocusable(true);
            name.setOnClickListener(v -> {
                if (index == this.chosen) return;
                choose(index);
                picked.at(index);
            });
            names[i] = name;
            LayoutParams at = big ? new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    : new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (big && i > 0) {
                addView(new View(context), new LayoutParams(0, 1, 1f));
            }
            addView(name, at);
        }
        paint();
    }

    private void paint() {
        for (int i = 0; i < names.length; i++) {
            names[i].setTextColor(i == chosen ? Ink.milk() : Ink.dim());
            names[i].setSelected(i == chosen);
        }
    }

    void choose(int index) {
        chosen = index;
        paint();
        aim();
        if (Motion.enabled(getContext())) {
            boolean forward = right.to > right.x;
            right.k = forward ? 330f : 170f;
            left.k = forward ? 170f : 330f;
            loop.wake();
        } else { left.snap(); right.snap(); invalidate(); }
    }

    private void aim() {
        if (chosen < 0 || chosen >= names.length) return;
        TextView name = names[chosen];
        float half = Math.min(name.getWidth(), name.getLayout() == null ? name.getWidth() : name.getLayout().getLineWidth(0)) / 2f;
        float cx = name.getLeft() + name.getWidth() / 2f;
        left.to = cx - half;
        right.to = cx + half;
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        aim();
        if (!placed || changed) { left.snap(); right.snap(); placed = true; }
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        loop.stop();
    }

    @Override protected void onDraw(Canvas canvas) {
        float y = getHeight() - 7f * d, q = 2f * d;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(4f * d);
        paint.setColor(Ink.wire());
        canvas.drawLine(getPaddingLeft() + q, y, getWidth() - getPaddingRight() - q, y, paint);
        if (chosen < 0 || right.x <= left.x) return;
        paint.setColor(Ink.rim());
        canvas.drawLine(left.x + q, y, right.x - q, y, paint);
    }
}
