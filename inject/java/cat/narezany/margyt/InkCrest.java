package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

final class InkCrest {

    static final float REACH = 64f, HIGH = 18f, LOW = 8.5f, HELD = 27f;

    private final float d;
    private final Ink.Spring at = new Ink.Spring(0f, 165f, 17f), up = new Ink.Spring(HIGH, 190f, 13f),
            film = new Ink.Spring(0f, 130f, 20f), thick = new Ink.Spring(5f, 260f, 20f);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), line = new Path(), body = new Path();
    private float lineX = Float.NaN, lineH, lineWide, bodyX = Float.NaN, bodyH, bodyWide, bodyDeep;
    private float run, runTo, askedRun = Float.NaN, askedAt, askedUp, askedFilm, askedThick;
    private long asked;
    private boolean placed;

    InkCrest(float density) {
        d = density;
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    boolean step(float dt, float gone, float tab, boolean video, float progress, boolean held, boolean pulled, boolean crowded, float wide, boolean animate, boolean calm) {
        at.to = held ? Ink.clamp(progress, 0f, 1f) * wide : tab;
        up.to = held ? HELD : pulled ? 24f : crowded ? LOW : HIGH;
        film.to = video ? 1f : 0f;
        thick.to = held ? 8f : 5f;
        if (video) {
            float gap = progress - run;
            runTo = progress;
            if (held || !animate || Math.abs(gap) < .0004f || calm && Math.abs(gap) > .06f) run = progress;
            else run += gap * (1f - (float) Math.exp(-(calm ? gone : dt) * (gap < 0f ? 8f : 12f)));
        }
        if (calm) film.snap();
        if (!placed || !animate) {
            placed = true;
            at.snap();
            up.snap();
            film.snap();
            thick.snap();
            return false;
        }
        at.k = held ? 420f : pulled ? 340f : 165f;
        at.c = held ? 34f : pulled ? 27f : 17f;
        at.step(dt);
        up.step(dt);
        film.step(dt);
        thick.step(dt);
        boolean busy = !at.still(.3f) || !up.still(.05f) || !film.still(.004f) || !thick.still(.03f);
        if (!busy) {
            at.snap();
            up.snap();
            film.snap();
            thick.snap();
        }
        return busy || held || video && Math.abs(runTo - run) > .06f;
    }

    boolean reshaped() { return at.x != askedAt || up.x != askedUp || film.x != askedFilm || thick.x != askedThick; }

    boolean behind(float wide, boolean calm) { return !(Math.abs(run - askedRun) * wide < (calm ? 2f : 1f)); }

    boolean chasing(float wide, boolean calm) { return Math.abs(runTo - run) * wide >= (calm ? 2f : 1f); }

    long wait(long now, boolean calm) { return Math.max(0L, (calm ? 120L : 33L) - (now - asked)); }

    void ask(long now) {
        asked = now;
        askedRun = run;
        askedAt = at.x;
        askedUp = up.x;
        askedFilm = film.x;
        askedThick = thick.x;
    }

    private float peak() {
        float rush = Ink.clamp(Math.abs(at.v) / (d * 2600f), 0f, .45f);
        return Math.max(0f, up.x) * (1f - rush) * d;
    }

    private static float cubic(float a, float b, float c, float e, float t) {
        float u = 1f - t;
        return u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * c + t * t * t * e;
    }

    static float height(float away, float high) {
        float m = Math.abs(away);
        if (m >= REACH) return 0f;
        float lo = 0f, hi = 1f;
        for (int i = 0; i < 16; i++) {
            float t = (lo + hi) / 2f;
            if (cubic(REACH, 37f, 35f, 0f, t) > m) lo = t; else hi = t;
        }
        return cubic(0f, 0f, high, high, lo);
    }

    float near(float x) { return height((x - at.x) / d, 1f); }

    float lift(float x) {
        return height((x - at.x) / d, peak() / d) * d;
    }

    private void edge(Path path, float x, float h, float wide) {
        float r = REACH * d;
        path.reset();
        path.moveTo(Math.min(-4f * d, x - r), 0f);
        path.lineTo(x - r, 0f);
        path.cubicTo(x - 37f * d, 0f, x - 35f * d, -h, x, -h);
        path.cubicTo(x + 35f * d, -h, x + 37f * d, 0f, x + r, 0f);
        path.lineTo(Math.max(wide + 4f * d, x + r), 0f);
    }

    private Path line(float wide) {
        float x = at.x, h = peak();
        if (x == lineX && h == lineH && wide == lineWide) return line;
        lineX = x;
        lineH = h;
        lineWide = wide;
        edge(line, x, h, wide);
        return line;
    }

    private Path body(float wide, float deep) {
        float x = at.x, h = peak();
        if (x == bodyX && h == bodyH && wide == bodyWide && deep == bodyDeep) return body;
        bodyX = x;
        bodyH = h;
        bodyWide = wide;
        bodyDeep = deep;
        edge(body, x, h, wide);
        body.lineTo(Math.max(wide + 4f * d, x + REACH * d), deep);
        body.lineTo(Math.min(-4f * d, x - REACH * d), deep);
        body.close();
        return body;
    }

    void pool(Canvas canvas, float base, float wide, float bottom, int colour) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colour);
        canvas.save();
        canvas.translate(0f, base);
        canvas.drawPath(body(wide, bottom - base), paint);
        canvas.restore();
    }

    void marks(Canvas canvas, float base, float wide, SponsorBlock.Span[] spans) {
        float seen = Ink.clamp(film.x, 0f, 1f);
        if (seen <= .01f || spans.length == 0) return;
        canvas.save();
        canvas.translate(0f, base);
        Path line = line(wide);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStrokeWidth(Math.max(3f, thick.x) * d);
        for (SponsorBlock.Span span : spans) {
            float from = span.from * wide, to = Math.max(from + 3f * d, span.to * wide);
            paint.setColor((span.colour & 0xFFFFFF) | Math.round((span.colour >>> 24) * seen) << 24);
            canvas.save();
            canvas.clipRect(from, -HELD * 2f * d, to, 12f * d);
            canvas.drawPath(line, paint);
            canvas.restore();
        }
        canvas.restore();
    }

    void rim(Canvas canvas, float base, float wide, int colour) {
        float seen = Ink.clamp(film.x, 0f, 1f);
        canvas.save();
        canvas.translate(0f, base);
        if (seen > .01f) {
            Path line = line(wide);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setStrokeWidth(3f * d);
            paint.setColor(0xFFFFFF | Math.round(56 * seen) << 24);
            canvas.drawPath(line, paint);
            float end = Ink.clamp(run, 0f, 1f) * wide, bold = thick.x * d;
            if (end > .5f) {
                paint.setColor((colour & 0xFFFFFF) | Math.round(255 * seen) << 24);
                paint.setStrokeWidth(bold);
                canvas.save();
                canvas.clipRect(-4f * d, -HELD * 2f * d, end, 12f * d);
                canvas.drawPath(line, paint);
                canvas.restore();
                paint.setStyle(Paint.Style.FILL);
                canvas.save();
                canvas.clipRect(end, -HELD * 2f * d, end + bold, 12f * d);
                canvas.drawCircle(end, -lift(end), bold / 2f, paint);
                canvas.restore();
            }
        }
        if (seen < .99f) {
            float x = at.x, h = peak(), w = REACH * d, th = 5f * d * Ink.clamp(h / (10f * d), 0f, 1f);
            path.reset();
            path.moveTo(x - w, 0f);
            path.cubicTo(x - w * .58f, 0f, x - w * .55f, -h, x, -h);
            path.cubicTo(x + w * .55f, -h, x + w * .58f, 0f, x + w, 0f);
            path.cubicTo(x + w * .58f, 1.5f * d, x + w * .48f, -h + th, x, -h + th);
            path.cubicTo(x - w * .48f, -h + th, x - w * .58f, 1.5f * d, x - w, 0f);
            path.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((colour & 0xFFFFFF) | Math.round(255 * (1f - seen)) << 24);
            canvas.drawPath(path, paint);
        }
        canvas.restore();
    }
}
