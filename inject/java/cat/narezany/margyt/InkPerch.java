package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class InkPerch extends FrameLayout {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Ink.Spring sag = new Ink.Spring(9f, 260f, 9f);
    private final LinearLayout card;
    private final ImageView cat;
    private final float d;
    private final int edge, head, catWide, catTall;
    private float lift, speed;
    private boolean flying;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            sag.step(dt);
            if (flying) {
                speed += 1500f * dt;
                lift += speed * dt;
                if (lift >= 0f && speed > 0f) {
                    lift = 0f;
                    flying = false;
                    sag.to = 9f;
                    sag.v = speed * .5f;
                }
            }
            boolean busy = flying || !sag.still(.05f);
            if (!busy) sag.snap();
            cat.setTranslationY((lift + (flying ? 0f : sag.x - 9f)) * d);
            invalidate();
            return busy && isAttachedToWindow();
        }
    };

    InkPerch(Context context, String title, Bitmap picture, int edge, Runnable open) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        this.edge = edge;
        head = Math.round(50 * d);
        catWide = picture == null ? 0 : Math.round(92 * d);
        catTall = picture == null ? 0 : Math.round(catWide * picture.getHeight() / (float) picture.getWidth());
        setWillNotDraw(false);
        setPadding(0, Math.max(Math.round(12 * d), catTall - head - Math.round(9 * d)), 0, Math.round(6 * d));
        setClipToPadding(false);
        setClipChildren(false);
        TextView name = new TextView(context);
        name.setText(title);
        name.setTextColor(Ink.onPage());
        Ink.head(name, 31);
        LayoutParams nameAt = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameAt.leftMargin = edge + Math.round(10 * d);
        name.setOnClickListener(v -> open.run());
        addView(name, nameAt);
        card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        LayoutParams cardAt = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardAt.topMargin = head;
        cardAt.leftMargin = cardAt.rightMargin = edge;
        addView(card, cardAt);
        cat = new ImageView(context);
        cat.setImageBitmap(picture);
        cat.setContentDescription(Local.of("Тилкайо"));
        cat.setOnClickListener(v -> jump());
        LayoutParams catAt = new LayoutParams(Math.max(1, catWide), Math.max(1, catTall), Gravity.TOP | Gravity.END);
        catAt.rightMargin = edge + Math.round(28 * d);
        catAt.topMargin = head + Math.round(9 * d) - catTall;
        addView(cat, catAt);
        setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    LinearLayout card() { return card; }

    void jump() {
        if (!Motion.enabled(getContext()) || flying) return;
        flying = true;
        speed = -520f;
        sag.to = 0f;
        loop.wake();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        loop.stop();
    }

    @Override protected void onDraw(Canvas canvas) {
        float l = card.getLeft(), t = card.getTop(), w = card.getWidth(), h = card.getHeight();
        if (w <= 0) return;
        float x = cat.getLeft() + cat.getWidth() / 2f - l, s = catWide == 0 ? 0f : sag.x * d;
        float r = 20f * d, big = 38f * d;
        path.reset();
        path.moveTo(r, 0);
        path.lineTo(x - 58f * d, 0);
        path.cubicTo(x - 34f * d, 0, x - 34f * d, s, x, s);
        float end = Math.min(x + 52f * d, w - r);
        path.cubicTo(x + 34f * d, s, x + 30f * d, 0, end, 0);
        path.lineTo(w - r, 0);
        path.arcTo(w - r * 2f, 0, w, r * 2f, 270f, 90f, false);
        path.lineTo(w, h - big);
        path.arcTo(w - big * 2f, h - big * 2f, w, h, 0f, 90f, false);
        path.lineTo(big, h);
        path.arcTo(0, h - big * 2f, big * 2f, h, 90f, 90f, false);
        path.lineTo(0, r);
        path.arcTo(0, 0, r * 2f, r * 2f, 180f, 90f, false);
        path.close();
        paint.setColor(Ink.body());
        canvas.save();
        canvas.translate(l, t);
        canvas.drawPath(path, paint);
        canvas.restore();
    }
}
