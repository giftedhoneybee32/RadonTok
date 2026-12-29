package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class InkPlayer extends LinearLayout {

    static final float TALL = 62f;
    private static final float BODY = 54f;

    private final Tune tune;
    private final float d;
    private final TextView time;
    private final ImageView state;
    private final TuneParts.Spinner spinner;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path(), edge = new Path(), line = new Path(), bead = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final float[] at = new float[2], way = new float[2];
    private final Ink.Spring flow = new Ink.Spring(0f, 70f, 13f), hang = new Ink.Spring(0f, 150f, 8f), sag = new Ink.Spring(0f, 120f, 9f);
    private float part, wanted = -1f, downX, downY, lastX;
    private long beat;
    private boolean scrub;
    private final int slop;
    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            boolean run = playing();
            long now = System.currentTimeMillis();
            if (run && now > beat) {
                beat = now + 900L;
                hang.v += 22f;
                sag.v += 9f;
            }
            flow.step(dt);
            hang.step(dt);
            sag.step(dt);
            float want = scrub || wanted >= 0f ? wanted : share();
            part += (want - part) * Math.min(1f, dt * (scrub ? 26f : 6f));
            tell();
            invalidate();
            return isAttachedToWindow() && isShown() && (run || scrub || Math.abs(want - part) > .002f || !flow.still(.004f) || !hang.still(.05f) || !sag.still(.05f));
        }
    };
    private final TunePlayer.Listener watch = this::changed;

    InkPlayer(Context context, Tune tune, String name, View.OnClickListener gear) {
        super(context);
        this.tune = tune;
        d = context.getResources().getDisplayMetrics().density;
        slop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();
        setWillNotDraw(false);
        setClipChildren(false);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(px(13f), 0, px(9f), px(TALL - BODY));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
        rim.setStrokeJoin(Paint.Join.ROUND);
        ImageView art = TuneViews.cover(context, 44, 22, Ink.hush());
        if (tune != null) Covers.into(art, tune.cover);
        addView(art);
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        TextView title = TuneViews.text(context, name, Ink.milk(), 15.5f, true);
        words.addView(title);
        time = TuneViews.text(context, "", Ink.dim(), 12.5f, false);
        words.addView(time);
        LayoutParams middle = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        middle.leftMargin = px(13f);
        middle.rightMargin = px(6f);
        addView(words, middle);
        FrameLayout box = new FrameLayout(context);
        state = new ImageView(context);
        FrameLayout.LayoutParams centre = new FrameLayout.LayoutParams(px(28f), px(28f), Gravity.CENTER);
        box.addView(state, centre);
        spinner = new TuneParts.Spinner(context);
        spinner.colour(Ink.milk());
        box.addView(spinner, new FrameLayout.LayoutParams(px(24f), px(24f), Gravity.CENTER));
        addView(box, new LayoutParams(px(42f), px(42f)));
        if (tune != null) addView(gear == null ? heart(context) : tool(context, "settings", gear), new LayoutParams(px(40f), px(40f)));
        if (tune != null) setOnClickListener(view -> TunePlayer.toggle(tune));
        changed();
    }

    private int px(float dp) { return Math.round(dp * d); }

    private ImageView tool(Context context, String name, View.OnClickListener act) {
        ImageView view = new ImageView(context);
        view.setImageDrawable(Ink.glyph(context, name, Ink.dim()));
        view.setPadding(px(8.5f), px(8.5f), px(8.5f), px(8.5f));
        view.setOnClickListener(act);
        return view;
    }

    private ImageView heart(Context context) {
        ImageView view = tool(context, "favorite", null);
        love(view);
        view.setOnClickListener(tap -> {
            Tunes.toggle(tune);
            love(view);
            Screen.say(Tunes.isLiked(tune) ? Local.of("Трек в твоей музыке") : Local.of("Трек убран из твоей музыки"));
        });
        return view;
    }

    private void love(ImageView view) {
        boolean liked = Tunes.isLiked(tune);
        view.setImageDrawable(SettingsGlyph.make(liked ? "favorite_fill" : "favorite", liked ? Ink.rim() : Ink.dim()));
    }

    private boolean mine() { return tune != null && TunePlayer.isCurrent(tune); }

    private boolean playing() { return mine() && TunePlayer.playing(); }

    private float share() {
        long whole = mine() ? TunePlayer.duration() : 0L;
        return whole <= 0L ? 0f : Ink.clamp(TunePlayer.position() / (float) whole, 0f, 1f);
    }

    private void tell() {
        String said;
        if (tune == null) said = "";
        else if (scrub && mine() && TunePlayer.duration() > 0L) said = TuneViews.time(Math.round(wanted * (double) TunePlayer.duration())) + " / " + TuneViews.time(TunePlayer.duration());
        else if (mine() && TunePlayer.duration() > 0L) said = TuneViews.time(TunePlayer.position()) + " / " + TuneViews.time(TunePlayer.duration());
        else said = tune.artist != null && !tune.artist.isEmpty() ? tune.artist : tune.duration > 0L ? TuneViews.time(tune.duration) : "";
        if (!said.contentEquals(time.getText())) time.setText(said);
        time.setVisibility(said.isEmpty() ? GONE : VISIBLE);
    }

    private void changed() {
        boolean waiting = tune == null || mine() && TunePlayer.loading();
        spinner.setVisibility(waiting ? VISIBLE : GONE);
        state.setVisibility(waiting ? INVISIBLE : VISIBLE);
        state.setImageDrawable(SettingsGlyph.make(playing() ? "pause_fill" : "play_arrow", Ink.milk()));
        if (wanted >= 0f && !scrub && mine() && !TunePlayer.loading() && TunePlayer.duration() > 0L) {
            float to = wanted;
            part = to;
            wanted = -1f;
            TunePlayer.seek(Math.round(to * (double) TunePlayer.duration()));
        }
        flow.to = scrub ? 1.2f : mine() && TunePlayer.duration() > 0L || wanted >= 0f ? 1f : 0f;
        if (!Motion.enabled(getContext())) {
            flow.snap();
            part = share();
        }
        tell();
        loop.wake();
    }

    private float along(float x) {
        float skip = BODY * d * .25f;
        return Ink.clamp((x - skip) / Math.max(1f, getWidth() - skip * 2f), 0f, 1f);
    }

    private void hold(boolean on) {
        for (android.view.ViewParent up = getParent(); up != null; up = up.getParent()) up.requestDisallowInterceptTouchEvent(on);
    }

    private boolean sideways(android.view.MotionEvent event) {
        float x = Math.abs(event.getX() - downX), y = Math.abs(event.getY() - downY);
        return x > slop && x > y * 1.2f;
    }

    private void grab(float x) {
        scrub = true;
        wanted = along(x);
        lastX = x;
        flow.to = 1.2f;
        setPressed(false);
        cancelLongPress();
        hold(true);
        loop.wake();
    }

    @Override public boolean onInterceptTouchEvent(android.view.MotionEvent event) {
        if (tune == null) return false;
        switch (event.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                scrub = false;
                if (downY > 34f * d) hold(true);
                return false;
            case android.view.MotionEvent.ACTION_MOVE:
                if (!sideways(event)) return false;
                grab(event.getX());
                return true;
            default:
                return false;
        }
    }

    @Override public boolean onTouchEvent(android.view.MotionEvent event) {
        if (tune == null) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case android.view.MotionEvent.ACTION_MOVE:
                if (!scrub && sideways(event)) grab(event.getX());
                if (!scrub) {
                    if (Math.abs(event.getY() - downY) > slop) hold(false);
                    return super.onTouchEvent(event);
                }
                wanted = along(event.getX());
                hang.v += Ink.clamp((event.getX() - lastX) / d, -6f, 6f) * 1.6f;
                lastX = event.getX();
                loop.wake();
                return true;
            case android.view.MotionEvent.ACTION_UP:
                hold(false);
                if (!scrub) return super.onTouchEvent(event);
                wanted = along(event.getX());
                scrub = false;
                if (!mine()) TunePlayer.toggle(tune);
                changed();
                return true;
            case android.view.MotionEvent.ACTION_CANCEL:
                hold(false);
                if (!scrub) return super.onTouchEvent(event);
                scrub = false;
                wanted = -1f;
                changed();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        TunePlayer.listen(watch);
        changed();
    }

    @Override protected void onDetachedFromWindow() {
        TunePlayer.unlisten(watch);
        loop.stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = BODY * d, r = h / 2f, cy = r, cx = w / 2f, deep = h + (7f + Ink.clamp(sag.x, -2f, 3f)) * d, reach = Math.max(w * .5f - r * 1.16f, w * .16f), side = cy + (deep - cy) * .64f;
        shape.reset();
        shape.moveTo(0f, cy);
        shape.arcTo(0f, 0f, h, h, 180f, 90f, false);
        shape.lineTo(w - r, 0f);
        shape.arcTo(w - h, 0f, w, h, 270f, 90f, false);
        shape.cubicTo(w, side, cx + reach, deep, cx, deep);
        shape.cubicTo(cx - reach, deep, 0f, side, 0f, cy);
        shape.close();
        paint.setColor(InkTok.surface());
        canvas.drawPath(shape, paint);
        if (flow.x < .02f) return;
        edge.reset();
        edge.moveTo(0f, cy);
        edge.cubicTo(0f, side, cx - reach, deep, cx, deep);
        edge.cubicTo(cx + reach, deep, w, side, w, cy);
        measure.setPath(edge, false);
        float whole = measure.getLength(), skip = r * .5f, head = skip + (whole - skip * 2f) * part;
        line.reset();
        measure.getSegment(skip, Math.max(skip + 1f, head), line, true);
        int kept = canvas.save();
        canvas.clipPath(shape);
        rim.setColor(Ink.rim());
        rim.setStrokeWidth(8f * d * Ink.clamp(flow.x, 0f, 1.2f));
        canvas.drawPath(line, rim);
        canvas.restoreToCount(kept);
        if (!measure.getPosTan(head, at, way)) return;
        float fall = (8f + Ink.clamp(hang.x, -2.5f, 4f)) * Ink.clamp(flow.x, 0f, 1.1f);
        bead.reset();
        bead.moveTo(-17f * d, -2.6f * d);
        bead.cubicTo(-8f * d, -.6f * d, -7.5f * d, fall * d, 0f, fall * d);
        bead.cubicTo(6.4f * d, fall * d, 4.8f * d, 1.6f * d, 3.9f * d, -2.4f * d);
        bead.close();
        paint.setColor(Ink.rim());
        kept = canvas.save();
        canvas.translate(at[0], at[1]);
        canvas.rotate((float) Math.toDegrees(Math.atan2(way[1], way[0])));
        canvas.drawPath(bead, paint);
        canvas.restoreToCount(kept);
    }
}
