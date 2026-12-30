package cat.narezany.margyt;

import android.content.Context;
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

final class InkHead extends FrameLayout {

    interface Set { void set(boolean on); }

    private final class Drip {
        final FrameLayout cell;
        final ImageView icon;
        final TextView label;
        final String picture;
        final Ink.Spring heavy;
        final android.graphics.drawable.Drawable more, moreLit;
        boolean on, lit, held, side;
        float hold, wait;

        Drip(FrameLayout cell, ImageView icon, TextView label, String picture, boolean on, String mark) {
            this.cell = cell;
            this.more = mark == null ? null : Ink.glyph(getContext(), mark, Ink.dim());
            this.moreLit = mark == null ? null : Ink.glyph(getContext(), mark, Ink.milk());
            this.icon = icon;
            this.label = label;
            this.picture = picture;
            this.on = on;
            this.heavy = new Ink.Spring(on ? 1f : 0f, 150f, 9f);
        }

        void light() {
            boolean now = heavy.x > .5f;
            if (now == lit && icon.getDrawable() != null) return;
            lit = now;
            icon.setImageDrawable(Ink.glyph(getContext(), picture, now ? Ink.rim() : Ink.milk()));
            label.setTextColor(ground == 0 ? now ? 0xFFFFFFFF : 0xCCFFFFFF : now ? Ink.onPage() : Ink.onPageDim());
        }

        float middle() { return Ink.mix(40f, 72f, heavy.x) * d + hold * 4f * d; }
        float wide() { return (Ink.mix(31f, 33f, Ink.clamp(heavy.x, 0f, 1f)) + hold * 4f) * d; }
        float high() { return (Ink.mix(30f, 34f, Ink.clamp(heavy.x, 0f, 1f)) + hold * 4f) * d; }

        boolean step(float dt) {
            if (held) {
                wait += dt;
                if (wait > .09f) hold = Math.min(1f, hold + dt / Math.max(.12f, android.view.ViewConfiguration.getLongPressTimeout() / 1000f - .1f));
                return true;
            }
            hold = hold < .01f ? 0f : hold * (float) Math.exp(-11f * dt);
            return hold > 0f;
        }
    }

    private final LinearLayout inside;
    private final java.util.List<Drip> drips = new java.util.ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), ring = new Path(), cut = new Path();
    private final android.graphics.PathMeasure measure = new android.graphics.PathMeasure();
    private final Ink.Spring pour = new Ink.Spring(1f, 95f, 15f), sway = new Ink.Spring(0f, 120f, 8f), splash = new Ink.Spring(0f, 190f, 10f);
    private int ground = Ink.page();
    private float splashAt, splashWide, before;
    private Runnable emptied;
    private final float d, depth;
    private final int extra;
    private float tall;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            pour.step(dt);
            sway.to = 0f;
            sway.step(dt);
            splash.step(dt);
            if (emptied != null && pour.x < .02f) {
                Runnable done = emptied;
                emptied = null;
                done.run();
                return false;
            }
            boolean busy = !pour.still(.002f) || !sway.still(.2f) || !splash.still(.2f);
            for (Drip one : drips) {
                one.heavy.step(dt);
                busy |= !one.heavy.still(.004f);
                busy |= one.step(dt);
            }
            if (!busy) settle();
            place();
            invalidate();
            return busy && isAttachedToWindow();
        }
    };

    InkHead(Context context, int statusBar, float depthDp, int extraDp) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        depth = depthDp * d;
        extra = Math.round(extraDp * d);
        setWillNotDraw(false);
        inside = new LinearLayout(context);
        inside.setOrientation(LinearLayout.VERTICAL);
        inside.setPadding(0, statusBar, 0, 0);
        addView(inside, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeWidth(5f * d);
        setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    LinearLayout inside() { return inside; }

    void over() { ground = 0; }

    float tall() { return tall * Math.max(0f, pour.x); }

    void from(float height) {
        if (!Motion.enabled(getContext()) || height <= 0f) return;
        before = height;
    }

    void splash(float x, float half) {
        if (!Motion.enabled(getContext())) return;
        splashAt = x;
        splashWide = Math.max(46f * d, half * 1.3f + 16f * d);
        splash.v = (290f + Math.min(330f, half / d * 2.6f)) * d;
        loop.wake();
    }

    float edge(float x) {
        float h = tall * pour.x;
        return lowAt(getWidth(), h, Ink.clamp(depth, 4f * d, Math.max(5f * d, h * .3f)), x);
    }

    void drain(Runnable done) {
        if (!Motion.enabled(getContext())) { done.run(); return; }
        emptied = done;
        pour.k = 150f;
        pour.c = 22f;
        pour.to = -.12f;
        loop.wake();
    }

    void lift(float amount) {
        pour.x = Ink.clamp(amount, .05f, 1.06f);
        pour.v = 0f;
        pour.to = 1f;
        place();
        invalidate();
    }

    void settleDown() { loop.wake(); }

    static View cap(Context context, int height) {
        View cap = new View(context);
        android.graphics.drawable.GradientDrawable shape = new Design.FixedGradient();
        float r = 20f * context.getResources().getDisplayMetrics().density;
        shape.setCornerRadii(new float[] {0, 0, 0, 0, r, r, r, r});
        shape.setColor(Ink.body());
        cap.setBackground(shape);
        cap.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height, Gravity.TOP));
        return cap;
    }

    void drip(String picture, String title, boolean on, Set set, Runnable about, String mark) {
        FrameLayout cell = new FrameLayout(getContext());
        ImageView icon = new ImageView(getContext());
        cell.addView(icon, new LayoutParams(Math.round(28 * d), Math.round(28 * d), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        TextView label = new TextView(getContext());
        label.setText(title);
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        label.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        label.setSingleLine(true);
        label.setGravity(Gravity.CENTER);
        label.setIncludeFontPadding(false);
        label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        cell.addView(label, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
        label.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            float need = label.getPaint().measureText(title), room = r - l - 2f * d;
            if (r - l == or - ol || room <= 0f || need <= room) return;
            label.setTextScaleX(label.getTextScaleX() * Math.max(.72f, room / need));
        });
        final Drip one = new Drip(cell, icon, label, picture, on, about == null ? null : mark);
        drips.add(one);
        cell.setClickable(true);
        cell.setFocusable(true);
        say(one, title);
        cell.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    one.side = about != null && Math.hypot(event.getX() - v.getWidth() / 2f - (one.wide() + d) * .74f,
                            event.getY() - one.middle() - (one.high() + d) * .74f) < 17f * d;
                    one.held = about != null;
                    one.wait = 0f;
                    if (one.held && Motion.enabled(getContext())) loop.wake();
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    one.held = false;
                    break;
                default:
                    break;
            }
            return false;
        });
        cell.setOnClickListener(v -> {
            if (one.side) { about.run(); return; }
            one.on = !one.on;
            one.heavy.to = one.on ? 1f : 0f;
            one.heavy.v += one.on ? 7f : -4f;
            say(one, title);
            set.set(one.on);
            if (Motion.enabled(getContext())) loop.wake();
            else { one.heavy.snap(); place(); invalidate(); }
        });
        if (about != null) cell.setOnLongClickListener(v -> {
            one.held = false;
            one.hold = 1f;
            v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            about.run();
            return true;
        });
        addView(cell, new LayoutParams(1, 1));
    }

    private static void say(Drip one, String title) {
        one.cell.setContentDescription(title + ", " + (one.on ? Local.of("включено") : Local.of("выключено")));
    }

    void pour() {
        if (!Motion.enabled(getContext())) return;
        pour.x = 0f;
        pour.v = 0f;
        sway.x = 40f * d;
        loop.wake();
    }

    private void settle() {
        pour.snap();
        sway.snap();
        splash.snap();
        for (Drip one : drips) {
            one.heavy.snap();
            one.hold = 0f;
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        inside.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        tall = inside.getMeasuredHeight() + extra;
        if (before > 0f) {
            pour.x = Ink.clamp(before / tall, .2f, 6f);
            pour.v = 0f;
            pour.k = 210f;
            pour.c = 21f;
            pour.to = 1f;
            before = 0f;
            loop.wake();
        }
        int cell = Math.round(Math.min(96 * d, width / (float) Math.max(1, drips.size())));
        for (Drip one : drips) one.cell.measure(MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round(136 * d), MeasureSpec.EXACTLY));
        setMeasuredDimension(width, Math.round(tall + (drips.isEmpty() ? 14 * d : 138 * d)));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        inside.layout(0, 0, getMeasuredWidth(), inside.getMeasuredHeight());
        for (int i = 0; i < drips.size(); i++) {
            View cell = drips.get(i).cell;
            int left = Math.round(at(i) - cell.getMeasuredWidth() / 2f), top = Math.round(tall);
            cell.layout(left, top, left + cell.getMeasuredWidth(), top + cell.getMeasuredHeight());
        }
        place();
    }

    private float at(int index) {
        int n = drips.size();
        float side = n == 4 ? .146f : .2f;
        return getMeasuredWidth() * (n == 1 ? .5f : Ink.mix(side, 1f - side, index / (float) (n - 1)));
    }

    private void place() {
        float shown = pour.x;
        for (Drip one : drips) {
            float y = one.middle();
            one.icon.setTranslationY(y - 14f * d + (shown - 1f) * tall);
            one.icon.setScaleX(1f + one.hold * .12f);
            one.icon.setScaleY(1f + one.hold * .12f);
            one.label.setTranslationY(115f * d + (ground == 0 ? (shown - 1f) * tall : 0f));
            one.light();
            one.cell.setAlpha(ground == 0 ? Ink.clamp((shown - .55f) / .35f, 0f, 1f) : shown > .9f ? 1f : 0f);
        }
        if (ground == 0) inside.setTranslationY(Math.min(0f, shown - 1f) * tall);
        else inside.setAlpha(shown > .9f ? 1f : 0f);
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        loop.stop();
        settle();
    }

    private final android.graphics.drawable.Drawable wet = new android.graphics.drawable.ColorDrawable(0) {
        @Override public void invalidateSelf() { InkHead.this.invalidate(); }
    };
    private InkTide tide;

    private float heart() { return .5f + (tide == null ? 0f : Ink.clamp(tide.tilt() * .8f, -.09f, .09f)); }

    private float lowAt(float w, float h, float deep, float x) {
        float c = heart() * w;
        return x <= c ? Ink.bellyAt(2f * c, h, deep, x) : Ink.bellyAt(2f * (w - c), h, deep, w - x);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = tall * pour.x;
        if (h <= 1f) return;
        if (tide == null) tide = new InkTide(this, .5f, true, wet);
        paint.setColor(Ink.body());
        float deep = Ink.clamp(depth + sway.x + pour.v * tall * .03f, 4f * d, Math.max(5f * d, h * .3f));
        Ink.belly(path, w, h, deep, heart() * w);
        canvas.drawPath(path, paint);
        tide.rain(canvas, paint, heart() * w, h, Ink.body(), 0f);
        paint.setColor(Ink.body());
        if (splash.x > .5f) {
            float base = splashWide, l = Math.max(0f, splashAt - base), r = Math.min(w, splashAt + base);
            float peak = lowAt(w, h, deep, splashAt) + splash.x;
            path.reset();
            path.moveTo(l, 0f);
            path.lineTo(l, lowAt(w, h, deep, l));
            path.cubicTo(Ink.mix(l, splashAt, .5f), lowAt(w, h, deep, Ink.mix(l, splashAt, .5f)), Ink.mix(l, splashAt, .52f), peak, splashAt, peak);
            path.cubicTo(Ink.mix(r, splashAt, .52f), peak, Ink.mix(r, splashAt, .5f), lowAt(w, h, deep, Ink.mix(r, splashAt, .5f)), r, lowAt(w, h, deep, r));
            path.lineTo(r, 0f);
            path.close();
            canvas.drawPath(path, paint);
        }
        float grow = Ink.clamp((pour.x - .72f) / .28f, 0f, 1.12f);
        if (grow <= 0f) return;
        line.setColor(Ink.rim());
        for (int i = 0; i < drips.size(); i++) {
            Drip one = drips.get(i);
            float v = one.heavy.x, a = Ink.clamp(v, 0f, 1f), x = at(i);
            float y = h + Ink.mix(-24f * d, one.middle(), grow);
            float rx = one.wide(), ry = one.high();
            Ink.drip(path, w, h, deep, x, 46f * d, Ink.clamp(Ink.mix(19f, 7f, v), 4f, 24f) * d, y, rx, ry);
            canvas.drawPath(path, paint);
            if (a > .05f && one.hold < .3f) {
                line.setColor(Ink.rim());
                line.setAlpha(Math.round(255 * (1f - one.hold / .3f)));
                float rr = 30.5f * d;
                ring.reset();
                ring.arcTo(x - rr, y + 4f * d - 31.5f * d, x + rr, y + 4f * d + 31.5f * d, 178f, -176f, true);
                measure.setPath(ring, false);
                cut.reset();
                measure.getSegment(0, measure.getLength() * a, cut, true);
                canvas.drawPath(cut, line);
            }
            if (one.hold > .02f) {
                float q = rx - 3f * d, u = ry - 3f * d;
                line.setColor(Ink.milk());
                line.setAlpha(255);
                canvas.drawArc(x - q, y - u, x + q, y + u, -90f, 360f * one.hold, false, line);
            }
            if (one.more == null) continue;
            float cx = x + (rx + d) * .74f, cy = y + (ry + d) * .74f, r = (9.5f + 5f * one.hold) * d * Math.min(1f, grow), g = (7f + 3f * one.hold) * d * Math.min(1f, grow);
            if (ground != 0) {
                paint.setColor(ground);
                canvas.drawCircle(cx, cy, r + 3f * d * Math.min(1f, grow), paint);
            }
            paint.setColor(Ink.body());
            canvas.drawCircle(cx, cy, r, paint);
            android.graphics.drawable.Drawable mark = one.hold > .15f ? one.moreLit : one.more;
            mark.setBounds(Math.round(cx - g), Math.round(cy - g), Math.round(cx + g), Math.round(cy + g));
            mark.draw(canvas);
        }
    }
}
