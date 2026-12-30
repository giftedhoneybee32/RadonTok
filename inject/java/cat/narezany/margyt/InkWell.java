package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;

final class InkWell extends FrameLayout implements InkWeather.Cloud {

    static final int BUTTON = 0x7e0c0891;
    static final int MAIN = 1, SIDE = 2;

    private final View card;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path(), line = new Path();
    private final InkGoo goo = new InkGoo();
    private final Ink.Spring p = new Ink.Spring(0f, 135f, 15.5f), q = new Ink.Spring(0f, 115f, 13.5f), drop = new Ink.Spring(0f, 380f, 24f), hop = new Ink.Spring(-150f, 170f, 12f);
    private final Ink.Spring tall = new Ink.Spring(0f, 190f, 17f);
    private final ArrayList<Hang> hangs = new ArrayList<>();
    private final float d;
    private ImageView cat;
    private float fromX, fromY, time, wide = 326f;
    private boolean out, begun, ready;
    private Hang gone;
    private Runnable end;

    private static final class Hang {
        TextView view;
        boolean main, held;
        float half, shift, fall, speed, downX, downY;
        final Ink.Spring y = new Ink.Spring(0f, 150f, 8.5f), px = new Ink.Spring(0f, 300f, 14f), py = new Ink.Spring(0f, 300f, 14f);
    }

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return InkWell.this.step(dt); }
    };

    InkWell(Context context, View card, boolean perch) {
        super(context);
        this.card = card;
        d = context.getResources().getDisplayMetrics().density;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        rim.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        card.setBackground(null);
        card.setClickable(true);
        ArrayList<TextView> found = new ArrayList<>();
        seek(card, found, 0);
        if (found.size() <= 2) for (TextView one : found) hang(one);
        addView(card, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        for (Hang one : hangs) addView(one.view, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        InkWeather.add(this, this);
        if (perch) {
            android.graphics.Bitmap picture = null;
            try { picture = TilcayoRun.picture(context, "classic"); } catch (Throwable ignored) { }
            if (picture != null) {
                cat = new ImageView(context);
                cat.setImageBitmap(picture);
                cat.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                addView(cat, new LayoutParams(Math.round(92f * d), Math.round(92f * d * picture.getHeight() / picture.getWidth())));
                cat.setAlpha(0f);
            }
        }
        card.setAlpha(0f);
    }

    static void wide(View view, float dp, int depth) {
        if (view instanceof InkWell) {
            ((InkWell) view).wide = dp;
            view.requestLayout();
            return;
        }
        if (view instanceof ViewGroup && depth > 0) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) wide(((ViewGroup) view).getChildAt(i), dp, depth - 1);
    }

    private static void seek(View view, ArrayList<TextView> into, int depth) {
        if (view instanceof TextView && view.getTag(BUTTON) != null) { into.add((TextView) view); return; }
        if (!(view instanceof ViewGroup) || depth > 8) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) seek(((ViewGroup) view).getChildAt(i), into, depth + 1);
    }

    private void hang(TextView view) {
        ViewGroup was = (ViewGroup) view.getParent();
        if (was != null) {
            was.removeView(view);
            if (was != card && was.getChildCount() == 0) was.setVisibility(GONE);
        }
        final Hang one = new Hang();
        one.view = view;
        one.main = Integer.valueOf(MAIN).equals(view.getTag(BUTTON));
        view.setBackground(null);
        view.setStateListAnimator(null);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, 0, 0, 0);
        view.setMinWidth(0);
        view.setMinimumWidth(0);
        view.setMinHeight(0);
        view.setMinimumHeight(0);
        String[] rows = view.getText().toString().split("\n");
        view.setSingleLine(rows.length < 2);
        if (rows.length > 1) view.setMaxLines(2);
        view.setTypeface(Ink.text(getContext(), 700));
        view.setLetterSpacing(0f);
        view.setTextSize(rows.length > 1 ? 13f : one.main ? 16.5f : 15f);
        view.setTextColor(one.main ? Ink.light() ? Ink.milk() : 0xFFFFFFFF : Ink.dim());
        Fonts.keep(view);
        view.setAlpha(0f);
        float words = 0f;
        for (String row : rows) words = Math.max(words, view.getPaint().measureText(row));
        one.half = Math.max(one.main ? 58f * d : 46f * d, words / 2f + 25f * d);
        view.setOnTouchListener((v, event) -> feel(one, event));
        hangs.add(one);
    }

    private boolean feel(Hang one, MotionEvent event) {
        if (out) return true;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                one.held = true;
                one.downX = event.getRawX();
                one.downY = event.getRawY();
                one.py.to = 7f * d;
                loop.wake();
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - one.downX, dy = event.getRawY() - one.downY, far = (float) Math.hypot(dx, dy), pull = far < 1f ? 0f : Math.min(38f * d, far * .55f) / far;
                one.px.to = dx * pull;
                one.py.to = dy * pull + 7f * d;
                loop.wake();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                one.held = false;
                one.px.to = leaning;
                one.py.to = 0f;
                float dy = event.getRawY() - one.downY;
                if (dy < -70f * d || !one.view.isEnabled()) { loop.wake(); return true; }
                gone = one;
                one.view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                one.view.performClick();
                if (!out) gone = null;
                loop.wake();
                return true;
            }
            default:
                one.held = false;
                one.px.to = leaning;
                one.py.to = 0f;
                loop.wake();
                return true;
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec), h = MeasureSpec.getSize(heightSpec), side = Math.min(Math.round(wide * d), w - Math.round(36f * d));
        setMeasuredDimension(w, h);
        card.measure(MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round(h * .74f), MeasureSpec.AT_MOST));
        for (Hang one : hangs) one.view.measure(MeasureSpec.makeMeasureSpec(Math.round(one.half * 2f), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.round(52f * d), MeasureSpec.EXACTLY));
        if (cat != null) cat.measure(MeasureSpec.makeMeasureSpec(cat.getLayoutParams().width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(cat.getLayoutParams().height, MeasureSpec.EXACTLY));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t, tail = hangs.isEmpty() ? 0 : Math.round(62f * d), x = (w - card.getMeasuredWidth()) / 2, y = (h - card.getMeasuredHeight() - tail) / 2;
        card.layout(x, y, x + card.getMeasuredWidth(), y + card.getMeasuredHeight());
        float room = 0f;
        for (Hang one : hangs) room += one.half * 2f;
        if (hangs.size() == 2) {
            Hang main = hangs.get(0).main ? hangs.get(0) : hangs.get(1), other = main == hangs.get(0) ? hangs.get(1) : hangs.get(0);
            float gap = 24f * d, all = room + gap;
            other.shift = -all / 2f + other.half;
            main.shift = all / 2f - main.half;
        } else if (hangs.size() == 1) hangs.get(0).shift = 0f;
        for (Hang one : hangs) one.view.layout(0, 0, one.view.getMeasuredWidth(), one.view.getMeasuredHeight());
        if (cat != null) cat.layout((w - cat.getMeasuredWidth()) / 2, y - cat.getMeasuredHeight() + Math.round(7f * d), (w + cat.getMeasuredWidth()) / 2, y + Math.round(7f * d));
        if (!begun && w > 0) begin();
        else if (begun && !out) {
            if (tall.to != card.getHeight()) {
                tall.to = card.getHeight();
                if (!Motion.enabled(getContext())) tall.snap();
            }
            loop.wake();
        }
    }

    private float leaning;
    private final Ink.Spring body2 = new Ink.Spring(0f, 60f, 6f);

    @Override public boolean seen() { return isAttachedToWindow() && isShown() && begun && !out; }

    @Override public boolean drip() { return false; }

    @Override public void lean(float x, float kick) {
        leaning = x * 34f * d;
        body2.to = x * 14f * d;
        for (Hang one : hangs) if (!one.held) {
            one.px.to = leaning;
            one.py.v += kick * 160f * d;
        }
        loop.wake();
    }

    void enter() {
        ready = true;
        if (getWidth() > 0) begin();
    }

    private void begin() {
        if (begun || !ready) return;
        begun = true;
        tall.x = tall.to = card.getHeight();
        int[] at = new int[2];
        getLocationOnScreen(at);
        boolean fresh = SystemClock.uptimeMillis() - InkMenu.touched < 1500L && InkMenu.touchY > 0f;
        fromX = fresh ? Ink.clamp(InkMenu.touchX - at[0], 22f * d, getWidth() - 22f * d) : getWidth() / 2f;
        fromY = fresh ? Ink.clamp(InkMenu.touchY - at[1], 40f * d, getHeight() - 40f * d) : card.getTop() - 90f * d;
        drop.to = 1f;
        if (!Motion.enabled(getContext())) {
            time = 1f;
            for (Ink.Spring one : new Ink.Spring[]{p, q, drop}) { one.to = 1f; one.snap(); }
            hop.to = 0f;
            hop.snap();
            for (Hang one : hangs) { one.y.to = 1f; one.y.snap(); }
        }
        loop.wake();
    }

    void leave(Runnable done) {
        end = done;
        if (out) return;
        out = true;
        time = 0f;
        if (!Motion.enabled(getContext()) || !begun) { finish(); return; }
        if (gone != null) {
            gone.speed = -60f * d;
            gone.fall = .5f;
        }
        loop.wake();
    }

    private void finish() {
        Runnable done = end;
        end = null;
        if (done != null) done.run();
    }

    private boolean step(float dt) {
        time += dt;
        if (!out && time > .08f) p.to = q.to = 1f;
        if (out && time > (gone == null ? 0f : .12f)) for (Ink.Spring one : new Ink.Spring[]{p, q}) {
            one.k = 230f;
            one.c = 29f;
            one.to = 0f;
        }
        p.step(dt);
        q.step(dt);
        drop.step(dt);
        tall.step(dt);
        body2.step(dt);
        boolean busy = !body2.still(.25f) || !tall.still(.4f) || out || time < .6f || !p.still(.002f) || !q.still(.002f);
        for (Hang one : hangs) {
            one.y.to = p.x > .8f && !out || one == gone ? 1f : 0f;
            one.y.step(dt);
            one.px.step(dt);
            one.py.step(dt);
            if (one == gone && out) {
                one.speed += 2600f * d * dt;
                one.fall += one.speed * dt;
            }
            busy |= one.held || !one.y.still(.003f) || !one.px.still(.3f) || !one.py.still(.3f);
        }
        if (cat != null) {
            if (!out && p.x > .9f) hop.to = 0f;
            if (hop.to == 0f && !out) hop.step(dt);
            if (hop.x > 0f && hop.v > 60f) { hop.v *= -.28f; hop.x = 0f; q.v -= .5f; }
            busy |= !hop.still(.3f) && !out;
        }
        place();
        invalidate();
        if (out && p.x < .02f && (gone == null || gone.fall > getHeight() - card.getBottom() || time > .55f)) { finish(); return false; }
        return busy && isAttachedToWindow();
    }

    private float boxX, boxY, halfW, halfH, tailY;

    private void place() {
        float a = Math.max(0f, p.x), b = Math.max(0f, q.x), e = InkGoo.ease(a), tx = fromX, ty = fromY, midX = card.getLeft() + card.getWidth() / 2f, midY = card.getTop() + card.getHeight() / 2f;
        if (out && gone != null) {
            tx = midX + gone.shift;
            ty = card.getBottom() + 46f * d + gone.fall * .82f;
        }
        boxX = Ink.mix(tx, midX, e) + body2.x * e;
        boxY = Ink.mix(ty, midY, e);
        halfW = card.getWidth() / 2f * a;
        halfH = tall.x / 2f * b;
        float s = out ? Ink.clamp((a - .72f) / .25f, 0f, 1f) : Ink.clamp((b - .62f) / .35f, 0f, 1f);
        card.setAlpha(s);
        card.setTranslationX(boxX - midX);
        card.setTranslationY(boxY - midY + (1f - s) * 10f * d);
        for (Hang one : hangs) {
            float down = Ink.clamp(one.y.x, 0f, 1.5f), drip = (one.main ? 46f : 35f) * d * down, cx = boxX + one.shift * Ink.clamp(a, 0f, 1f) + one.px.x, cy = boxY + halfH + drip + one.py.x + one.fall - 10f * d * (1f - down), size = Ink.clamp(one.y.x, 0f, 1f);
            one.view.setAlpha((one == gone && out ? 1f - Ink.clamp(one.fall / (240f * d), 0f, 1f) : Ink.clamp((size - .5f) * 2f, 0f, 1f)) * (one.view.isEnabled() ? 1f : .5f));
            one.view.setTranslationX(cx - one.view.getWidth() / 2f);
            one.view.setTranslationY(cy - one.view.getHeight() / 2f - 1f * d);
        }
        if (cat != null) {
            cat.setAlpha(out ? s : Ink.clamp((hop.x + 150f) / 40f, 0f, 1f));
            cat.setTranslationX(boxX - midX);
            cat.setTranslationY(hop.x * d + boxY - midY - (halfH - card.getHeight() / 2f));
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!begun || card.getWidth() == 0) return;
        float a = Math.max(0f, p.x), e = InkGoo.ease(a);
        goo.clear();
        if (a > .02f) goo.box(boxX, boxY, Math.max(1.1f, halfW), Math.max(1.1f, halfH), Ink.mix(20f, 42f, Ink.clamp(a, 0f, 1f)) * d, 40f * d);
        if (!out) {
            float left = 1f - InkGoo.ease((a - .05f) / .7f), join = Ink.clamp(a * 2.2f, 0f, 1f) * left, way = Math.min(1f, e * 1.6f);
            goo.ball(fromX, fromY, 20f * d * Math.max(0f, drop.x) * left, 46f * d);
            for (float z : new float[]{.3f, .58f, .8f}) goo.ball(Ink.mix(fromX, boxX, z * way), Ink.mix(fromY, boxY - halfH * .4f, z * way), Ink.mix(6f, 17f, z) * d * join, 46f * d);
        }
        for (Hang one : hangs) {
            float size = Ink.clamp(one.y.x, 0f, 1f);
            if (size < .03f) continue;
            boolean flies = one == gone && out;
            float cx = one.view.getTranslationX() + one.view.getWidth() / 2f, cy = one.view.getTranslationY() + one.view.getHeight() / 2f + 1f * d, r = 25f * d * size, thin = flies ? 1f - Ink.clamp(one.speed / (3600f * d), 0f, .3f) : 1f;
            float drip = (one.main ? 46f : 35f) * d * Ink.clamp(one.y.x, 0f, 1.5f);
            goo.box(cx, cy, one.half * size * thin, r * (2f - thin), r, (flies ? 18f : 30f) * d);
            if (!flies || one.fall < 18f * d)
                goo.box(cx - one.px.x * .6f, boxY + halfH + drip * .3f + one.py.x * .4f, (one.main ? 20f : 16f) * d * size * (1f - Ink.clamp(one.fall / (18f * d), 0f, 1f)), drip * .5f, 9f * d, 22f * d);
        }
        if (!goo.trace(body, 3.7f * d)) return;
        paint.setColor(InkTok.surface());
        rim.setStrokeWidth(3f * d);
        rim.setColor(Ink.dark() ? Ink.wire() : Ink.tint(.12f, .82f));
        canvas.drawPath(body, rim);
        canvas.drawPath(body, paint);
        line.reset();
        for (Hang one : hangs) if (one.main && one.y.x > .3f) {
            float cx = one.view.getTranslationX() + one.view.getWidth() / 2f, cy = one.view.getTranslationY() + one.view.getHeight() / 2f, r = 25f * d;
            goo.low(line, cy + r * .28f, cy + r * 1.7f, cx, one.half + 6f * d);
        }
        if (hangs.isEmpty() && a > .6f) goo.low(line, boxY + halfH - 26f * d, boxY + halfH + 20f * d, boxX, halfW * Ink.clamp((a - .6f) / .4f, 0f, 1f));
        int kept = canvas.save();
        canvas.clipPath(body);
        rim.setStrokeWidth(9f * d);
        rim.setColor(Ink.rim());
        canvas.drawPath(line, rim);
        canvas.restoreToCount(kept);
    }

    boolean onCard(float x, float y) {
        if (x >= card.getLeft() && x <= card.getRight() && y >= card.getTop() && y <= card.getBottom()) return true;
        for (Hang one : hangs) if (Math.abs(x - one.view.getTranslationX() - one.view.getWidth() / 2f) < one.half + 8f * d && Math.abs(y - one.view.getTranslationY() - one.view.getHeight() / 2f) < 34f * d) return true;
        return false;
    }
}
