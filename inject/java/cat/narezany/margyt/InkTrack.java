package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

final class InkTrack {

    private static final int ART = 0x7e0c0881;

    private InkTrack() {}

    private static int id(View view, String name) {
        return view.getResources().getIdentifier(name, "id", view.getContext().getPackageName());
    }

    static ImageView page(Activity activity) {
        final View root = activity.getWindow().getDecorView();
        final View head = root.findViewById(id(root, "ga_")), stage = root.findViewById(id(root, "fcl"));
        if (!(head instanceof LinearLayout) || !(stage instanceof FrameLayout)) return null;
        final float d = InkTok.d(root);
        final ImageView art = new ImageView(activity);
        art.setId(ART);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ((FrameLayout) stage).removeAllViews();
        stage.setBackgroundColor(InkTok.surface());
        ((FrameLayout) stage).addView(art, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(root.getWidth(), Math.round(360f * d)), Gravity.TOP));
        art.setForeground(new Shade(art));
        head.setPadding(head.getPaddingLeft(), Math.round(212f * d), head.getPaddingRight(), head.getPaddingBottom() + Math.round(30f * d));
        InkTok.bareInside(head);
        head.setBackground(new Body(head));
        InkTok.open(head, 3);
        View grid = root.findViewById(id(root, "gb5"));
        if (grid != null) grid.setBackgroundColor(InkTok.page());
        View row = root.findViewById(id(root, "pxv")), cover = row == null ? null : row.findViewById(id(root, "cover"));
        if (cover != null) cover.setVisibility(View.GONE);
        View title = row == null ? null : row.findViewById(id(root, "title"));
        if (title instanceof TextView) {
            TextView words = (TextView) title;
            words.setSingleLine(false);
            words.setMaxLines(2);
            words.setEllipsize(android.text.TextUtils.TruncateAt.END);
            words.setCompoundDrawables(null, null, null, null);
            InkTok.head(words, 33f);
            for (View up = words; up != null && up != row; up = InkTok.parent(up)) {
                ViewGroup.LayoutParams at = up.getLayoutParams();
                if (at != null && at.height > 0) {
                    at.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    up.setLayoutParams(at);
                }
            }
        }
        View bar = root.findViewById(id(root, "q48"));
        if (bar instanceof ViewGroup) buttons((ViewGroup) bar, 0, d);
        View story = root.findViewById(id(root, "wmh"));
        if (story != null) {
            story.setBackground(new Pad(story));
            milk(story, 0);
        }
        final int[] at = new int[2];
        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            private int from = Integer.MIN_VALUE;

            @Override public boolean onPreDraw() {
                if (!head.isAttachedToWindow()) return true;
                head.getLocationInWindow(at);
                if (from == Integer.MIN_VALUE || at[1] > from) from = at[1];
                float up = Math.max(-art.getHeight(), at[1] - from);
                if (art.getTranslationY() != up) art.setTranslationY(up);
                return true;
            }
        });
        return art;
    }

    private static void milk(View view, int depth) {
        if (view instanceof TextView) ((TextView) view).setTextColor(Ink.milk());
        if (view instanceof ViewGroup && depth < 4) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) milk(((ViewGroup) view).getChildAt(i), depth + 1);
    }

    private static void buttons(ViewGroup group, int depth, float d) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ImageView && child.getWidth() > 34f * d && depth < 4) child.setBackground(new Round(child));
            else if (child.getId() == id(child, "tv_search_sug_word")) {
                View box = InkTok.parent(child), outer = InkTok.parent(box);
                if (outer != null && outer.getHeight() == box.getHeight()) outer.setBackground(null);
                InkTok.pill(box, InkTok.surface(), 24f);
                View glass = box.findViewById(id(child, "mp4"));
                if (glass instanceof ImageView) ((ImageView) glass).setColorFilter(Ink.rim(), android.graphics.PorterDuff.Mode.SRC_IN);
            } else if (child instanceof ViewGroup) buttons((ViewGroup) child, depth + 1, d);
        }
    }

    private static final class Shade extends InkTok.Shape {
        Shade(View host) { super(host, 0xFF000000); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float deep = 104f * d;
            if (paint.getShader() == null) paint.setShader(new android.graphics.LinearGradient(0f, 0f, 0f, deep, 0x99000000, 0, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRect(b.left, b.top, b.right, b.top + deep, paint);
        }
    }

    private static final class Round extends InkTok.Shape {
        Round(View host) { super(host, InkTok.surface()); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), 19f * d, paint);
        }
    }

    private static final class Pad extends InkTok.Shape {
        private final Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);

        Pad(View host) {
            super(host, InkTok.surface());
            hair.setStyle(Paint.Style.STROKE);
            hair.setStrokeWidth(1.6f * d);
            hair.setColor(Ink.wire());
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float x = 8f * d, y = 6f * d, r = b.height() / 2f - y;
            canvas.drawRoundRect(b.left + x, b.top + y, b.right - x, b.bottom - y, r, r, paint);
            canvas.drawRoundRect(b.left + x, b.top + y, b.right - x, b.bottom - y, r, r, hair);
        }
    }

    private static final class Body extends InkTok.Shape {
        private final InkTide tide, low;

        Body(View host) {
            super(host, InkTok.surface());
            tide = new InkTide(host, .42f, false, this);
            low = new InkTide(host, .5f, true, this);
            tide.arrive();
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width(), top = 200f * d, side = b.height() - 25f * d, depth = 20f * d + low.out() * .8f;
            tide.edge = top;
            low.edge = b.height() - 12f * d;
            path.reset();
            float bulge = 44f * d + tide.out(), x = tide.at() * w, rest = w - x, right = side + depth, c = low.at() * w;
            path.moveTo(0f, top);
            path.cubicTo(x * .36f, top, x * .5f, top - bulge, x, top - bulge);
            path.cubicTo(x + rest * .42f, top - bulge, x + rest * .62f, top, w, top - 14f * d);
            path.lineTo(w, side);
            path.cubicTo(w - (w - c) * .37f, side, w - (w - c) * .5f, right, c, right);
            path.cubicTo(c * .5f, right, c * .37f, side, 0f, side);
            path.close();
            canvas.drawPath(path, paint);
        }
    }

    interface Seek { void to(float part); }

    static final class Bars extends View {
        private static final int MANY = 52;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), words = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] tall = new float[MANY];
        private final float d;
        private final Seek seek;
        private float part, drag, live;
        private boolean held, playing;
        private long length;

        Bars(Context context, String seed, Seek seek) {
            super(context);
            this.seek = seek;
            d = context.getResources().getDisplayMetrics().density;
            paint.setStrokeCap(Paint.Cap.ROUND);
            words.setTypeface(Ink.text(context, 600));
            words.setTextSize(12.5f * context.getResources().getDisplayMetrics().scaledDensity);
            java.util.Random dice = new java.util.Random(seed == null ? 7 : seed.hashCode());
            float beat = .9f + dice.nextFloat() * .7f, slow = .2f + dice.nextFloat() * .35f;
            for (int i = 0; i < MANY; i++) tall[i] = .16f + .84f * (float) (Math.abs(Math.sin(i * beat)) * (.45f + .55f * Math.abs(Math.cos(i * slow))) * (.75f + .25f * dice.nextFloat()));
        }

        boolean dragging() { return held; }
        void duration(long ms) { if (length != ms) { length = ms; invalidate(); } }
        void progress(float value) { if (part != value) { part = value; invalidate(); } }
        void playing(boolean on) { if (playing != on) { playing = on; invalidate(); } }

        @Override protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), Math.round(74f * d));
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float at = Ink.clamp((event.getX() - 8f * d) / Math.max(1f, getWidth() - 16f * d), 0f, 1f);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    held = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    drag = at;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    drag = at;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    drag = at;
                    part = at;
                    held = false;
                    seek.to(at);
                    performClick();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    held = false;
                    invalidate();
                    return true;
                default:
                    return true;
            }
        }

        @Override public boolean performClick() { return super.performClick(); }

        @Override protected void onDraw(Canvas canvas) {
            float left = 8f * d, step = (getWidth() - 16f * d) / MANY, middle = 25f * d, most = 42f * d, now = held ? drag : part;
            float want = playing && !held ? 1f : 0f;
            live += (want - live) * .08f;
            double time = SystemClock.uptimeMillis() / 1000.0;
            paint.setStrokeWidth(Math.min(4.2f * d, step * .58f));
            for (int i = 0; i < MANY; i++) {
                float x = left + step * (i + .5f), near = held ? Math.max(0f, 1f - Math.abs(i / (float) MANY - drag) * 9f) : 0f;
                float h = most * tall[i] * (1f + live * .22f * (float) Math.sin(time * 7.3 + i * .9)) * (1f + near * .35f);
                h = Ink.clamp(h, 5f * d, 48f * d);
                paint.setColor((i + .5f) / MANY <= now ? Ink.rim() : Ink.wire());
                canvas.drawLine(x, middle - h / 2f + 2f * d, x, middle + h / 2f - 2f * d, paint);
            }
            if (length > 0) {
                words.setColor(Ink.dim());
                String from = TuneViews.time((long) (now * length)), to = TuneViews.time(length);
                canvas.drawText(from, left, 68f * d, words);
                canvas.drawText(to, getWidth() - left - words.measureText(to), 68f * d, words);
            }
            if (playing || Math.abs(live - want) > .01f) postInvalidateOnAnimation();
        }
    }

    static final class Play extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float d;
        private final Ink.Spring fat = new Ink.Spring(1f, 260f, 10f), shape = new Ink.Spring(0f, 230f, 15f);
        private float part;
        private boolean waiting;
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                fat.step(dt);
                shape.step(dt);
                invalidate();
                return isAttachedToWindow() && (!fat.still(.003f) || !shape.still(.003f));
            }
        };

        Play(Context context) {
            super(context);
            d = context.getResources().getDisplayMetrics().density;
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeCap(Paint.Cap.ROUND);
            rim.setStrokeWidth(5f * d);
            setClickable(true);
        }

        void state(boolean playing, boolean waiting, float part) {
            this.part = part;
            this.waiting = waiting;
            float want = playing ? 1f : 0f;
            if (shape.to != want) {
                shape.to = want;
                loop.wake();
            }
            invalidate();
        }

        @Override public void setPressed(boolean down) {
            super.setPressed(down);
            fat.to = down ? .88f : 1f;
            loop.wake();
        }

        @Override protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = (Math.min(getWidth(), getHeight()) / 2f - 4f * d) * fat.x;
            path.reset();
            path.addOval(cx - r, cy - r, cx + r, cy + r * 1.04f, Path.Direction.CW);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Ink.hush());
            canvas.drawPath(path, paint);
            float q = r - 2.5f * d;
            rim.setColor(Ink.wire());
            canvas.drawCircle(cx, cy, q, rim);
            rim.setColor(Ink.rim());
            if (waiting) {
                float turn = SystemClock.uptimeMillis() % 1100L / 1100f * 360f, long0 = 70f + 50f * (float) Math.sin(turn / 57.3f);
                canvas.drawArc(cx - q, cy - q, cx + q, cy + q, turn - 90f, long0, false, rim);
                postInvalidateOnAnimation();
            } else if (part > .002f) canvas.drawArc(cx - q, cy - q, cx + q, cy + q, -90f, 360f * Ink.clamp(part, 0f, 1f), false, rim);
            float t = Ink.clamp(shape.x, 0f, 1f), s = 14f * d * fat.x;
            paint.setColor(Ink.milk());
            path.reset();
            float x0 = cx - Ink.mix(s * .62f, s * .72f, t), x1 = cx + Ink.mix(s * .95f, s * .72f, t), halfway = (x0 + x1) / 2f, gap = 3f * d * t, dip = Ink.mix(s * .5f, 0f, t);
            path.moveTo(x0, cy - s);
            path.lineTo(halfway - gap, cy - s + dip);
            path.lineTo(halfway - gap, cy + s - dip);
            path.lineTo(x0, cy + s);
            path.close();
            path.moveTo(halfway + gap, cy - s + dip);
            path.lineTo(x1, cy - s * t);
            path.lineTo(x1, cy + s * t);
            path.lineTo(halfway + gap, cy + s - dip);
            path.close();
            paint.setStyle(Paint.Style.FILL_AND_STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(3f * d);
            canvas.drawPath(path, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    static LinearLayout choice(Context context, String glyph, String words, View.OnClickListener tap) {
        final float d = context.getResources().getDisplayMetrics().density;
        final LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(0, Math.round(9f * d), 0, Math.round(9f * d));
        ImageView icon = new ImageView(context);
        icon.setImageDrawable(Ink.glyph(context, glyph, Ink.rim()));
        cell.addView(icon, new LinearLayout.LayoutParams(Math.round(27f * d), Math.round(27f * d)));
        TextView name = new TextView(context);
        name.setText(words);
        name.setTextColor(Ink.milk());
        name.setTypeface(Ink.text(context, 600));
        name.setTextSize(12.5f);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        Fonts.keep(name);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        at.topMargin = Math.round(5f * d);
        cell.addView(name, at);
        cell.setOnClickListener(v -> {
            icon.setScaleX(.72f);
            icon.setScaleY(.72f);
            icon.animate().scaleX(1f).scaleY(1f).setDuration(380L).setInterpolator(new android.view.animation.OvershootInterpolator(4f)).start();
            tap.onClick(v);
        });
        return cell;
    }

    static void say(LinearLayout cell, String words) { ((TextView) cell.getChildAt(1)).setText(words); }
}
