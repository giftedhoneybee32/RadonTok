package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;
import android.view.animation.AnimationUtils;

import java.util.ArrayList;
import java.util.WeakHashMap;

/**
 * The shape a round picture is cut to.
 *
 * TikTok does not cut avatars round itself: the image loader does, and it
 * does it in three drawables that all come to the same line -- add a circle
 * to a path, then fill the path with the picture. The build sends that one
 * call here, and what is added instead is whatever shape was chosen. The
 * picture is still drawn by the loader, with its own smoothing and its own
 * border, which now follows the shape because it is built by the same call.
 *
 * It is every picture the loader cuts round, not only faces: the loader does
 * not know what it is drawing, and nearly everything round in the app is an
 * avatar.
 */
public final class AvatarShape {

    private AvatarShape() {}

    static final String KEY = "avatar_shape";
    static final String[] ALL = {
            "circle", "rounded", "square", "cookie", "clover", "burst", "sun",
            "pentagon", "hexagon", "heart"};

    /** How finely an outline given as a distance in each direction is traced. */
    private static final int POINTS = 144;

    /** -1 until the setting has been read. */
    private static volatile int chosen = -1;
    private static final Path[] UNIT = new Path[ALL.length];
    private static final Matrix PLACE = new Matrix();

    static int rounding(Context c){
        if(index()==0)return 100;
        if(index()==2)return 0;
        return c.getSharedPreferences(Margy.PREFS,0).getInt("rt_radius",44);
    }

    static void rounding(Context c,int value){
        c.getSharedPreferences(Margy.PREFS,0).edit().putInt("rt_radius",value).apply();
        UNIT[1]=null;
        choose(c,value==100?"circle":value==0?"square":"rounded");
    }

    static String chosen() {
        return ALL[index()];
    }

    static void choose(Context context, String shape) {
        int found = 0;
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(shape)) found = i;
        if (found == 1) {
            android.content.SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, 0);
            int radius = prefs.getInt("rt_radius", 44);
            if (radius <= 0 || radius >= 100) prefs.edit().putInt("rt_radius", 44).apply();
            UNIT[1] = null;
        }
        chosen = found;
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY, ALL[found]).apply();
        Frames.refresh();
    }

    static void reloadSettings() {
        UNIT[1] = null;
        chosen = -1;
        spin = -1;
    }

    static int index() {
        int known = chosen;
        if (known >= 0) return known;
        Context context = Margy.context();
        if (context == null) return 0;  // too early to know; a circle, and ask again
        int found = 0;
        try {
            SharedPreferences prefs = context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
            String name = prefs.getString(KEY, ALL[0]);
            for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(name)) found = i;
        } catch (Throwable ignored) { }
        chosen = found;
        return found;
    }

    /** What the image loader calls where it used to add a circle to its path. */
    public static void addCircle(Path path, float x, float y, float radius, Path.Direction direction) {
        int shape = index();
        boolean slop = MaterialSlop.on();
        if ((shape > 0 || slop) && radius > 0) {
            try {
                Path unit = slop ? MaterialSlop.avatar() : unit(shape);
                synchronized (PLACE) {
                    PLACE.setScale(radius, radius);
                    PLACE.postTranslate(x, y);
                    path.addPath(unit, PLACE);
                    if (slop) {
                        Path original = new Path();
                        original.addPath(unit, PLACE);
                        synchronized (SHAPED) { SLOPPED.put(path, original); }
                    }
                }
                synchronized (SHAPED) {
                    SHAPED.put(path, new float[]{x, y, radius});
                    CUT.remove(path);
                    KEPT.remove(path);
                }
                return;
            } catch (Throwable error) {
                // a shape that cannot be drawn is a circle
            }
        }
        path.addCircle(x, y, radius, direction);
    }

    // ------------------------------------------------------- the story ring

    private static final Path RING = new Path();
    private static final Path PART = new Path();
    private static final Paint FILLED = new Paint();
    private static final Matrix RING_PLACE = new Matrix();
    private static final RectF INBOX_RING = new RectF();

    /**
     * What the view that draws a story ring calls where it used to draw an arc.
     *
     * The ring is not a picture and is not cut out of anything: it is a view
     * of its own over the avatar that strokes an arc round an oval, all the
     * way round for one story and in pieces for several or while one loads.
     * So the arc is what takes the avatar's shape -- the outline of the
     * chosen shape fitted to the same oval, or as much of it as the arc swept,
     * drawn with the same paint and so in the same colours.
     */
    public static void drawArc(Canvas canvas, RectF oval, float start, float sweep,
                               boolean useCentre, Paint paint) {
        Object who = takeOwner();
        if (oval != null && !useCentre && InboxMd3.storyRing(who)) {
            synchronized (RING) {
                float nativeStroke = paint.getStrokeWidth();
                float stroke = 2f * ((View) who).getResources().getDisplayMetrics().density;
                INBOX_RING.set(oval);
                float inset = (stroke - nativeStroke) / 2f;
                INBOX_RING.inset(inset, inset);
                paint.setStrokeWidth(stroke);
                try { storyArc(canvas, INBOX_RING, start, sweep, false, paint, who); }
                finally { paint.setStrokeWidth(nativeStroke); }
            }
            return;
        }
        storyArc(canvas, oval, start, sweep, useCentre, paint, who);
    }

    private static void storyArc(Canvas canvas, RectF oval, float start, float sweep,
                                 boolean useCentre, Paint paint, Object who) {
        int shape = index();
        boolean slop = MaterialSlop.on();
        if ((shape > 0 || slop) && !useCentre && oval != null && sweep != 0) {
            try {
                synchronized (RING) {
                    RING.rewind();
                    RING_PLACE.setScale(oval.width() / 2f, oval.height() / 2f);
                    RING_PLACE.postTranslate(oval.centerX(), oval.centerY());
                    RING.addPath(slop ? MaterialSlop.avatar() : unit(shape), RING_PLACE);
                    // the ring turns with the avatar, so the two stay one shape
                    float turn = 0;
                    if (spins() || slop) {
                        turn = angle();
                        RING_PLACE.setRotate(turn, oval.centerX(), oval.centerY());
                        RING.transform(RING_PLACE);
                        again(who);
                    }
                    if (Math.abs(sweep) >= 359.5f) {
                        Path around = slop ? null : outline(shape, oval.width() / 2f, oval.height() / 2f, paint);
                        if (around == null) { canvas.drawPath(RING, paint); return; }
                        RING_PLACE.setTranslate(oval.centerX(), oval.centerY());
                        if (turn != 0f) RING_PLACE.preRotate(turn);
                        around.transform(RING_PLACE, RING);
                        FILLED.set(paint);
                        FILLED.setStyle(Paint.Style.FILL);
                        canvas.drawPath(RING, FILLED);
                        return;
                    }
                    // a piece of it: as far round the outline as the arc was round the circle.
                    // An arc is measured from three o'clock; the outlines here begin at the top.
                    android.graphics.PathMeasure measure = new android.graphics.PathMeasure(RING, true);
                    float length = measure.getLength();
                    float from = start + (sweep < 0 ? sweep : 0) + 90f - turn;
                    from = ((from % 360f) + 360f) % 360f / 360f * length;
                    float span = Math.min(Math.abs(sweep), 360f) / 360f * length;
                    PART.rewind();
                    if (from + span <= length) {
                        measure.getSegment(from, from + span, PART, true);
                    } else {
                        measure.getSegment(from, length, PART, true);
                        measure.getSegment(0, from + span - length, PART, true);
                    }
                    canvas.drawPath(PART, paint);
                    return;
                }
            } catch (Throwable error) {
                // a ring left round is better than no ring
            }
        }
        canvas.drawArc(oval, start, sweep, useCentre, paint);
    }

    // ------------------------------------------------------------ the spin

    static final String SPIN_KEY = "avatar_spin";
    /** One turn of the shape takes this long. */
    private static final long TURN = 9000;

    /** -1 until the setting has been read. */
    private static volatile int spin = -1;

    /**
     * Paths the loader asked for a circle in, and where: the centre and the
     * radius. Only these turn -- a thumbnail cut with rounded corners is in
     * the same drawables and must stay as it is. The loader empties a path
     * before it builds it again, and that call comes here too, so a path
     * that is not a shape any more is forgotten.
     */
    private static final WeakHashMap<Path, float[]> SHAPED = new WeakHashMap<>();
    private static final WeakHashMap<Path, Path> SLOPPED = new WeakHashMap<>();
    private static final WeakHashMap<Path, Path> CUT = new WeakHashMap<>();
    private static final WeakHashMap<Path, Kept> KEPT = new WeakHashMap<>();

    private static final class Kept {
        float at = Float.NaN;
        int shape;
        final Path path = new Path();
    }

    private static Path kept(Path path) {
        if (MaterialSlop.on() || !turning()) return turned(path);
        float at = angle();
        int shape = index();
        Kept had;
        synchronized (SHAPED) { had = KEPT.get(path); }
        if (had != null && had.at == at && had.shape == shape) return had.path;
        Path made = turned(path);
        if (made == path) return path;
        if (had == null) {
            had = new Kept();
            synchronized (SHAPED) { KEPT.put(path, had); }
        }
        had.path.set(made);
        had.at = at;
        had.shape = shape;
        return had.path;
    }

    static boolean spins() {
        int known = spin;
        if (known < 0) {
            Context context = Margy.context();
            if (context == null) return false;
            try {
                known = !DevicePerformance.light() && context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE)
                        .getBoolean(SPIN_KEY, false) ? 1 : 0;
            } catch (Throwable error) {
                known = 0;
            }
            spin = known;
        }
        return known == 1;
    }

    static void setSpin(Context context, boolean on) {
        spin = on ? 1 : 0;
        context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(SPIN_KEY, on).apply();
    }

    /** How far round the shape is now, in degrees. Every avatar on the screen is at the same place. */
    private static float turn;
    private static long ticked, scrolled, held;

    static void moving() {
        long now = SystemClock.uptimeMillis();
        if (now - scrolled > STILL) held = now;
        scrolled = now;
    }

    private static final long STILL = 140L, LONGEST = 2500L;

    static boolean rests(long now, long scrolled, long held) { return now - scrolled < STILL && now - held < LONGEST; }

    private static void advance(long now) {
        turn = (turn + Math.min(60L, Math.max(0L, now - ticked)) * 360f / TURN) % 360f;
        ticked = now;
    }

    private static final java.util.LinkedHashMap<Long, Path> OUTLINES = new java.util.LinkedHashMap<>();

    static synchronized Path outline(int shape, float across, float down, Paint paint) {
        long key = ((long) shape << 56) ^ ((long) Math.round(across * 4f) << 36) ^ ((long) Math.round(down * 4f) << 16) ^ Math.round(paint.getStrokeWidth() * 16f);
        Path known = OUTLINES.get(key);
        if (known != null) return known;
        Matrix size = new Matrix();
        size.setScale(across, down);
        Path line = new Path(), made = new Path();
        unit(shape).transform(size, line);
        if (paint.getStrokeWidth() <= 0f || !paint.getFillPath(line, made)) return null;
        if (OUTLINES.size() > 40) OUTLINES.clear();
        OUTLINES.put(key, made);
        return made;
    }

    static float angle() {
        if (!posted) advance(SystemClock.uptimeMillis());
        return turn;
    }

    /** Whether there is anything to turn: a circle turned is the same circle. */
    static boolean turning() {
        return MaterialSlop.on() || (index() > 0 && spins());
    }

    /** What the image loader calls where it used to empty a path. */
    public static void reset(Path path) {
        synchronized (SHAPED) {
            SHAPED.remove(path);
            SLOPPED.remove(path);
            CUT.remove(path);
            KEPT.remove(path);
        }
        path.reset();
    }

    private static Object owner;

    /**
     * Who is about to draw: called just before each of the calls below, by
     * the drawable or the view that makes it. A turned shape has to be drawn
     * again on the next frame, and the call itself has no way to say whose
     * it is.
     */
    public static void owner(Object who) {
        owner = who;
    }

    private static Object takeOwner() {
        Object who = owner;
        owner = null;
        return who;
    }

    private static final Path TURNED = new Path();
    private static final Path PLACED = new Path();
    private static final Matrix TURN_PLACE = new Matrix();
    private static final RectF WHOLE = new RectF();
    private static final RectF SHAPE = new RectF();

    /**
     * The path as it is to be drawn now: the same path, or a copy with the
     * shape in it turned round its centre. Only the outline turns. The
     * picture is the paint's, laid on the canvas, so it stays still and the
     * shape moves over it.
     */
    private static Path turned(Path path) {
        if (!turning()) return path;
        float[] at;
        Path slopped;
        synchronized (SHAPED) {
            at = SHAPED.get(path);
            slopped = SLOPPED.get(path);
        }
        if (at == null) return path;
        if (MaterialSlop.on()) {
            if (slopped == null) return path;
            TURN_PLACE.setScale(at[2], at[2]);
            TURN_PLACE.postTranslate(at[0], at[1]);
            PLACED.rewind();
            PLACED.addPath(MaterialSlop.avatar(), TURN_PLACE);
            TURN_PLACE.setRotate(angle(), at[0], at[1]);
            PLACED.transform(TURN_PLACE);
            path.computeBounds(WHOLE, true);
            slopped.computeBounds(SHAPE, true);
            if (Math.abs(WHOLE.left - SHAPE.left) < 1 && Math.abs(WHOLE.top - SHAPE.top) < 1
                    && Math.abs(WHOLE.right - SHAPE.right) < 1 && Math.abs(WHOLE.bottom - SHAPE.bottom) < 1) {
                TURNED.set(PLACED);
            } else {
                around(path, slopped);
            }
            return TURNED;
        }
        TURN_PLACE.setScale(at[2], at[2]);
        TURN_PLACE.postTranslate(at[0], at[1]);
        PLACED.rewind();
        PLACED.addPath(unit(index()), TURN_PLACE);
        TURN_PLACE.setRotate(angle(), at[0], at[1]);
        path.computeBounds(WHOLE, true);
        PLACED.computeBounds(SHAPE, true);
        if (Math.abs(WHOLE.left - SHAPE.left) < 1 && Math.abs(WHOLE.top - SHAPE.top) < 1
                && Math.abs(WHOLE.right - SHAPE.right) < 1 && Math.abs(WHOLE.bottom - SHAPE.bottom) < 1) {
            TURNED.set(path);
            TURNED.transform(TURN_PLACE);
        } else {
            Path rest;
            synchronized (SHAPED) { rest = CUT.get(path); }
            if (rest == null) rest = cut(path, PLACED);
            PLACED.transform(TURN_PLACE);
            join(rest);
        }
        return TURNED;
    }

    private static void around(Path path, Path standing) {
        Path rest;
        synchronized (SHAPED) { rest = CUT.get(path); }
        join(rest == null ? cut(path, standing) : rest);
    }

    private static Path cut(Path path, Path standing) {
        Path rest = new Path(path);
        rest.op(standing, Path.Op.XOR);
        synchronized (SHAPED) { CUT.put(path, rest); }
        return rest;
    }

    private static void join(Path rest) {
        TURNED.rewind();
        TURNED.addPath(rest);
        TURNED.addPath(PLACED);
        TURNED.setFillType(Path.FillType.EVEN_ODD);
    }

    /** What the image loader calls where it used to fill or stroke its path. */
    public static void drawPath(Canvas canvas, Path path, Paint paint) {
        Object who = takeOwner();
        synchronized (TURNED) {
            Path drawn = path;
            try {
                drawn = kept(path);
            } catch (Throwable error) {
                // a shape that cannot turn is drawn standing
            }
            canvas.drawPath(drawn, paint);
            if (drawn != path) again(who);
        }
    }

    /** The same, for the loader that cuts the picture by clipping to the path. */
    public static boolean clipPath(Canvas canvas, Path path) {
        Object who = takeOwner();
        synchronized (TURNED) {
            Path drawn = path;
            try {
                drawn = kept(path);
            } catch (Throwable error) {
                // a shape that cannot turn is drawn standing
            }
            boolean left = canvas.clipPath(drawn);
            if (drawn != path) again(who);
            return left;
        }
    }

    private static final WeakHashMap<Object, Boolean> WAITING = new WeakHashMap<>();
    private static boolean posted;

    /**
     * Something with a turned shape is to be drawn again on the next frame.
     * Whatever was not drawn this frame -- scrolled away, closed -- is not
     * asked again, so the turning stops by itself once nothing is on screen.
     */
    static void again(Object who) {
        if (who == null || Looper.myLooper() != Looper.getMainLooper()) return;
        WAITING.put(who, Boolean.TRUE);
        if (posted) return;
        posted = true;
        // a whole turn takes nine seconds: thirty steps a second look as smooth as a hundred and twenty,
        // and on a 120 Hz screen every frame was redrawing every avatar on it
        Choreographer.getInstance().postFrameCallbackDelayed(TICK, 30L);
    }

    private static final Choreographer.FrameCallback TICK = new Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            long now = SystemClock.uptimeMillis();
            if (rests(now, scrolled, held)) {
                ticked = now;
                Choreographer.getInstance().postFrameCallbackDelayed(TICK, 50L);
                return;
            }
            advance(now);
            posted = false;
            if (!turning()) {
                WAITING.clear();
                return;
            }
            ArrayList<Object> due = new ArrayList<>(WAITING.keySet());
            WAITING.clear();
            for (Object who : due) {
                try {
                    if (who instanceof View) ((View) who).invalidate();
                    else if (who instanceof Drawable) ((Drawable) who).invalidateSelf();
                } catch (Throwable ignored) { }
            }
        }
    };

    /** The shape avatars are in at the moment, in a square two across. */
    static Path chosenUnit() {
        return unit(index());
    }

    /** A shape in a square two across, centred on nothing. Built once and never changed. */
    static Path unit(int shape) {
        Path known = UNIT[shape];
        if (known != null) return known;
        Path made = new Path();
        switch (ALL[shape]) {
            case "rounded":
                Context context=Margy.context();
                float radius=context==null?.44f:context.getSharedPreferences(Margy.PREFS,0).getInt("rt_radius",44)/100f;
                made.addRoundRect(new RectF(-1,-1,1,1),radius,radius,Path.Direction.CW);
                break;
            case "square":
                made.addRect(-1, -1, 1, 1, Path.Direction.CW);
                break;
            case "heart":
                // Two circles that overlap at the top and a point at the
                // bottom, filling the square from edge to edge. Drawn as one
                // curve it left a quarter of the picture unused, and what was
                // left of a face in it was small.
                made.arcTo(new RectF(-1f, -1f, 0.1f, 0.1f), -35.1f, -174.9f, true);
                made.cubicTo(-0.70f, 0.25f, -0.28f, 0.70f, 0f, 1f);
                made.cubicTo(0.28f, 0.70f, 0.70f, 0.25f, 0.926f, -0.175f);
                made.arcTo(new RectF(-0.1f, -1f, 1f, 0.1f), 30f, -174.9f, false);
                made.close();
                break;
            case "circle":
                made.addCircle(0, 0, 1, Path.Direction.CW);
                break;
            default:
                for (int i = 0; i < POINTS; i++) {
                    double around = 2 * Math.PI * i / POINTS - Math.PI / 2;
                    float reach = reach(ALL[shape], around + Math.PI / 2);
                    float px = (float) (reach * Math.cos(around)), py = (float) (reach * Math.sin(around));
                    if (i == 0) made.moveTo(px, py);
                    else made.lineTo(px, py);
                }
                made.close();
        }
        UNIT[shape] = made;
        return made;
    }

    /** How far from the centre a shape reaches in a direction, out of 1. Up is zero. */
    static float reach(String shape, double around) {
        switch (shape) {
            case "cookie": return 0.92f + 0.08f * (float) Math.cos(9 * around);
            case "clover": return 0.84f + 0.16f * (float) Math.cos(4 * around + Math.PI);
            case "burst": return 0.90f + 0.10f * (float) Math.cos(12 * around);
            case "sun": return 0.87f + 0.13f * (float) Math.cos(8 * around);
            case "pentagon": return sided(5, around);
            case "hexagon": return sided(6, around);
            default: return 1f;
        }
    }

    /** A polygon with its corners taken off, one corner pointing up. */
    private static float sided(int sides, double around) {
        double slice = 2 * Math.PI / sides;
        double within = around % slice;
        if (within < 0) within += slice;
        double flat = Math.cos(Math.PI / sides) / Math.cos(within - slice / 2);
        // the corner is where `flat` reaches 1; a soft minimum against a
        // little less than that rounds it without moving the sides
        double cap = 0.93, sharp = 36.0;
        double soft = -Math.log(Math.exp(-sharp * flat) + Math.exp(-sharp * cap)) / sharp;
        return (float) (soft / cap);
    }

    /** A shape filled with one colour, for the list it is chosen from. */
    static Bitmap picture(String shape, int size, int colour) {
        int which = 0;
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(shape)) which = i;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(colour);
        Path placed = new Path();
        Matrix place = new Matrix();
        place.setScale(size / 2f - 1, size / 2f - 1);
        place.postTranslate(size / 2f, size / 2f);
        placed.addPath(unit(which), place);
        canvas.drawPath(placed, paint);
        return bitmap;
    }

    static String nameOf(String shape) {
        switch (shape) {
            case "rounded": return Text.SHAPE_ROUNDED;
            case "square": return Text.SHAPE_SQUARE;
            case "cookie": return Text.SHAPE_COOKIE;
            case "clover": return Text.SHAPE_CLOVER;
            case "burst": return Text.SHAPE_BURST;
            case "sun": return Text.SHAPE_SUN;
            case "pentagon": return Text.SHAPE_PENTAGON;
            case "hexagon": return Text.SHAPE_HEXAGON;
            case "heart": return Text.SHAPE_HEART;
            default: return Text.SHAPE_CIRCLE;
        }
    }
}
