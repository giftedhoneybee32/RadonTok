package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

public final class InkSay extends InkTok.Shape {

    static final int MESSAGE = 0x7e0c08e9;
    private static final int SAID = 0x7e0c08ea, FOOT = 0x7e0c08eb;
    private static final Paint LOOSE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final java.util.IdentityHashMap<Class<?>, Boolean> KIND = new java.util.IdentityHashMap<>();

    private final Rect box = new Rect(), spot = new Rect();
    private final Path edge = new Path(), part = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Ink.Spring sent = new Ink.Spring(0f, 26f, 9f), glow = new Ink.Spring(0f, 60f, 14f);
    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) {
            sent.step(dt);
            glow.step(dt);
            if (sent.to >= 1f && sent.x > .97f) glow.to = 0f;
            invalidateSelf();
            View view = host.get();
            return view != null && view.isAttachedToWindow() && !(sent.still(.004f) && glow.still(.01f));
        }
    };
    private final float[] keys = new float[18], next = new float[18];
    private boolean on, own, above, below, face, reacted, sending, mineAsked;
    private Object asked;
    private float l, t, r, b, faceX, faceY, faceR, dropL, dropT, dropR, dropB, nextL, nextT, nextR;

    private InkSay(View host) {
        super(host, InkTok.surface());
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeCap(Paint.Cap.ROUND);
    }

    static int mine() { return NavBar.mix(InkTok.surface(), Ink.rim(), Ink.light() ? .26f : .24f); }

    private static int body(boolean own) { return own ? mine() : InkTok.surface(); }

    static boolean bubble(Drawable back) {
        if (back == null) return false;
        Boolean known = KIND.get(back.getClass());
        if (known != null) return known;
        boolean native0 = false;
        for (Class<?> type = back.getClass(); type != null && type != Drawable.class; type = type.getSuperclass()) if (type.getName().endsWith(".0NLC")) native0 = true;
        KIND.put(back.getClass(), native0);
        return native0;
    }

    public static boolean hides(Drawable bubble, Canvas canvas) {
        try {
            if (!InkTok.wanted()) return false;
            Object owner = bubble.getCallback();
            if (!(owner instanceof View)) return false;
            InkSay said = over((View) owner);
            if (said != null) return said.on;
            Rect b = bubble.getBounds();
            if (b.isEmpty()) return false;
            float d = InkTok.d((View) owner), q = Math.min(21f * d, b.height() / 2f);
            LOOSE.setColor(InkTok.surface());
            canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, q, q, LOOSE);
            return true;
        } catch (Throwable error) {
            Diary.detail("ink say: " + error);
            return false;
        }
    }

    private static InkSay over(View view) {
        View up = view;
        for (int i = 0; i < 12 && up != null; i++) {
            Object held = up.getTag(SAID);
            if (held instanceof InkSay) return (InkSay) held;
            up = InkTok.parent(up);
        }
        return null;
    }

    private static View body(View view, int depth) {
        if (view.getVisibility() != View.VISIBLE || view.getWidth() == 0) return null;
        if (bubble(view.getBackground())) return view;
        if (!(view instanceof ViewGroup) || depth > 5) return null;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = body(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static View direct(ViewGroup row, int id) {
        for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i).getId() == id) return row.getChildAt(i);
        return null;
    }

    static void list(ViewGroup list, int item) {
        ArrayList<InkSay> rows = new ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) {
            View row = list.getChildAt(i);
            if (!(row instanceof ViewGroup) || row.getId() != item || row.getVisibility() != View.VISIBLE) continue;
            Object held = row.getTag(SAID);
            InkSay said = held instanceof InkSay ? (InkSay) held : new InkSay(row);
            if (held == null) row.setTag(SAID, said);
            if (row.getBackground() != said) row.setBackground(said);
            try {
                said.read((ViewGroup) row);
            } catch (RuntimeException error) {
                said.on = false;
                Diary.detail("ink say read: " + error);
            }
            rows.add(said);
        }
        for (InkSay one : rows) one.meet(rows);
        for (InkSay one : rows) one.settle();
    }

    private void read(ViewGroup row) {
        on = face = reacted = false;
        View hold = direct(row, InkTok.id(row, "fb4")), back = direct(row, InkTok.id(row, "l3v"));
        if (hold == null || hold.getWidth() == 0) return;
        View inside = body(hold, 0);
        boolean whole = inside == null && back != null && bubble(back.getBackground());
        on = inside != null || whole;
        Object message = row.getTag(MESSAGE);
        if (message == null) own = row.getWidth() - hold.getRight() < hold.getLeft();
        else if (message != asked) {
            asked = message;
            own = mineAsked = !MessageTimes.incoming(message);
        } else own = mineAsked;
        if (inside == null) box.set(0, 0, hold.getWidth(), hold.getHeight());
        else box.set(0, 0, inside.getWidth(), inside.getHeight());
        row.offsetDescendantRectToMyCoords(inside == null ? hold : inside, box);
        l = box.left + hold.getTranslationX();
        t = box.top + hold.getTranslationY();
        r = box.right + hold.getTranslationX();
        b = box.bottom + hold.getTranslationY();
        View quote = direct(row, InkTok.id(row, "u53"));
        if (quote != null && quote.getVisibility() == View.VISIBLE && quote.getWidth() > 0) {
            View plate = quote.findViewById(InkTok.id(row, "l2d")), bar = quote.findViewById(InkTok.id(row, "l2j"));
            if (bar != null && bar.getAlpha() != 0f) bar.setAlpha(0f);
            if (plate != null && plate.getWidth() > 0 && plate.getVisibility() == View.VISIBLE) {
                if (!(InkPress.real(plate) instanceof Quote)) plate.setBackground(new Quote(plate));
                ((Quote) InkPress.real(plate)).own(own);
                if (on) {
                    spot.set(0, 0, plate.getWidth(), plate.getHeight());
                    row.offsetDescendantRectToMyCoords(plate, spot);
                    if (spot.bottom <= box.top + 4f * d) {
                        t = Math.min(t, spot.top - 6f * d);
                        l = Math.min(l, spot.left - 7f * d);
                        r = Math.max(r, spot.right + 7f * d);
                    }
                }
            }
        }
        View avatar = direct(row, InkTok.id(row, "bv8"));
        View picture = avatar == null ? null : avatar.findViewById(InkTok.id(row, "bti"));
        if (picture != null && picture.getVisibility() == View.VISIBLE && picture.getWidth() > 0 && picture.getAlpha() > .05f && avatar.getVisibility() == View.VISIBLE && !own) {
            face = on;
            faceX = (avatar.getLeft() + avatar.getRight()) / 2f + avatar.getTranslationX();
            faceY = (avatar.getTop() + avatar.getBottom()) / 2f + avatar.getTranslationY();
            faceR = avatar.getWidth() / 2f + 4f * d;
        }
        View drop = direct(row, InkTok.id(row, "ocw"));
        if (drop != null && drop.getVisibility() == View.VISIBLE && drop.getWidth() > 0) {
            reacted = true;
            float more = 1f * d;
            dropL = drop.getLeft() + drop.getTranslationX() - more;
            dropT = drop.getTop() + drop.getTranslationY() - more;
            dropR = drop.getRight() + drop.getTranslationX() + more;
            dropB = drop.getBottom() + drop.getTranslationY() + more;
        }
        if (on && own) {
            View words = hold.findViewById(InkTok.id(row, "l2t"));
            if (words instanceof TextView && ((TextView) words).getCurrentTextColor() != Ink.milk()) ((TextView) words).setTextColor(Ink.milk());
            state(message);
        } else if (sending) {
            sending = false;
            glow.to = 0f;
            glow.snap();
        }
    }

    private void state(Object message) {
        Object held = message == null ? null : NativeRead.get(message, "getMsgStatus");
        if (!(held instanceof Number)) return;
        int code = ((Number) held).intValue();
        boolean now = code == 0 || code == 1;
        if (now == sending) return;
        sending = now;
        if (now) {
            sent.x = 0f;
            sent.v = 0f;
            sent.to = .82f;
            glow.to = 1f;
        } else if (code == 3) glow.to = 0f;
        else {
            sent.to = 1f;
            sent.k = 90f;
        }
        loop.wake();
    }

    private void meet(ArrayList<InkSay> rows) {
        above = below = false;
        View row = host.get();
        if (!on || row == null) return;
        for (InkSay one : rows) {
            if (one == this || !one.on || one.own != own) continue;
            View other = one.host.get();
            if (other == null) continue;
            float gap = other.getTop() + one.t - (row.getTop() + b), over = row.getTop() + t - (other.getTop() + one.b);
            if (gap > -8f * d && gap < 34f * d && Math.abs(other.getTop() - row.getBottom()) < 3f * d) {
                below = true;
                nextL = one.l;
                nextR = one.r;
                nextT = other.getTop() - row.getTop() + one.t;
            }
            if (over > -8f * d && over < 34f * d && Math.abs(row.getTop() - other.getBottom()) < 3f * d) above = true;
        }
    }

    private void settle() {
        View row = host.get();
        if (row == null) return;
        time(row);
        next[0] = on ? 1f : 0f;
        next[1] = own ? 1f : 0f;
        next[2] = below ? 1f : 0f;
        next[3] = face ? 1f : 0f;
        next[4] = reacted ? 1f : 0f;
        next[5] = l;
        next[6] = t;
        next[7] = r;
        next[8] = b;
        next[9] = faceX;
        next[10] = faceY;
        next[11] = dropL;
        next[12] = dropT;
        next[13] = dropR;
        next[14] = dropB;
        next[15] = below ? nextL : 0f;
        next[16] = below ? nextT : 0f;
        next[17] = below ? nextR : 0f;
        if (java.util.Arrays.equals(keys, next)) return;
        System.arraycopy(next, 0, keys, 0, keys.length);
        invalidateSelf();
    }

    private void time(View row) {
        TextView label = MessageTimes.label(row);
        if (label == null) return;
        float shown = below ? 0f : .65f;
        if (label.getAlpha() != shown) label.setAlpha(shown);
        label.measure(View.MeasureSpec.makeMeasureSpec(row.getWidth(), View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int w = label.getMeasuredWidth(), h = label.getMeasuredHeight(), gap = Math.round(8f * d);
        boolean fits = own ? l - gap - w >= 0f : r + gap + w <= row.getWidth();
        MessageTimes.under(row, !fits && !below);
        if (!fits) return;
        int x = Math.round(own ? l - gap - w : r + gap), y = Math.round(b - h - 5f * d);
        if (label.getLeft() == x && label.getTop() == y && label.getWidth() == w && label.getHeight() == h) return;
        label.layout(x, y, x + w, y + h);
        row.invalidate();
    }

    @Override public boolean getPadding(Rect padding) { return false; }

    @Override public void draw(Canvas canvas) {
        if (reacted && !on) {
            paint.setColor(InkTok.surface());
            float q = (dropB - dropT) / 2f;
            canvas.drawRoundRect(dropL, dropT, dropR, dropB, q, q, paint);
        }
        if (!on || r - l < 2f || b - t < 2f) return;
        float q = Math.min(21f * d, (b - t) / 2f);
        paint.setColor(body(own));
        canvas.drawRoundRect(l, t, r, b, q, q, paint);
        if (below) neck(canvas);
        if (face && !below) lobe(canvas);
        if (reacted) hang(canvas);
        if (glow.x > .02f) shine(canvas, q);
    }

    private void neck(Canvas canvas) {
        float near = own ? Math.min(r, nextR) - 5f * d : Math.max(l, nextL) + 5f * d, side = own ? -1f : 1f, far = near + side * Ink.clamp(Math.min(r - l, nextR - nextL) / d - 27f, 8f, 24f) * d;
        float edge0 = own ? r : l, edge1 = own ? nextR : nextL, mid = (b + nextT) / 2f;
        path.reset();
        path.moveTo(edge0, b - 19f * d);
        path.cubicTo(edge0, b - 7f * d, near, b - 5f * d, near, mid);
        path.cubicTo(near, nextT + 5f * d, edge1, nextT + 7f * d, edge1, nextT + 19f * d);
        path.lineTo(far + side * 9f * d, nextT + 12f * d);
        path.lineTo(far + side * 9f * d, nextT + .5f * d);
        path.cubicTo(far + side * 3f * d, nextT + .5f * d, far, nextT - .5f * d, far, mid);
        path.cubicTo(far, b + .5f * d, far + side * 3f * d, b - .5f * d, far + side * 9f * d, b - .5f * d);
        path.lineTo(far + side * 9f * d, b - 12f * d);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void lobe(Canvas canvas) {
        canvas.drawCircle(faceX, faceY, faceR, paint);
        float from = faceX + faceR * .66f, high = faceR * .75f, to = l + 9f * d, waist = 6.5f * d, mid = (faceX + faceR + l) / 2f;
        float y = Math.min(faceY, b - 13f * d);
        path.reset();
        path.moveTo(from, faceY - high);
        path.cubicTo(mid - 1f * d, faceY - 7.5f * d, mid - 1f * d, y - waist, mid, y - waist);
        path.cubicTo(l - .5f * d, y - waist, l + .3f * d, y - 9f * d, l + .3f * d, y - 17f * d);
        path.lineTo(to, y - 17f * d);
        path.lineTo(to, b - 5f * d);
        path.cubicTo(l + 4f * d, b - 7f * d, l, y + waist, mid, y + waist);
        path.cubicTo(mid - 1f * d, y + waist, mid - 1f * d, faceY + 7.5f * d, from, faceY + high);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void hang(Canvas canvas) {
        float q = (dropB - dropT) / 2f, cy = (dropT + dropB) / 2f, first = dropL + q, last = dropR - q;
        canvas.drawRoundRect(dropL, dropT, dropR, dropB, q, q, paint);
        if (cy <= b - q * .5f || dropT > b) return;
        float out = 8f * d, low = Math.max(cy, b + 5f * d), slim = q * .93f;
        boolean flat = dropL - out >= l + 11f * d, plain = dropR + out <= r - 11f * d;
        path.reset();
        if (flat) {
            path.moveTo(dropL - out, b - 6f * d);
            path.lineTo(dropL - out, b - .5f * d);
            path.cubicTo(dropL - 1f * d, b - .5f * d, dropL, b + 3f * d, first - slim, low);
        } else {
            path.moveTo(first - slim, b - 15f * d);
            path.lineTo(first - slim, low);
        }
        path.lineTo(first, cy);
        path.lineTo(last, cy);
        path.lineTo(last + slim, low);
        if (plain) {
            path.cubicTo(dropR, b + 3f * d, dropR + 1f * d, b - .5f * d, dropR + out, b - .5f * d);
            path.lineTo(dropR + out, b - 6f * d);
        } else path.lineTo(last + slim, b - 15f * d);
        path.close();
        canvas.drawPath(path, paint);
    }

    private void shine(Canvas canvas, float q) {
        float c = q * .55f;
        edge.reset();
        edge.moveTo(l, b - q);
        edge.cubicTo(l, b - q + c, l + q - c, b, l + q, b);
        edge.lineTo(r - q, b);
        edge.cubicTo(r - q + c, b, r, b - q + c, r, b - q);
        measure.setPath(edge, false);
        float whole = measure.getLength(), skip = q * .4f;
        part.reset();
        measure.getSegment(skip, skip + Math.max(1f, (whole - skip * 2f) * Ink.clamp(sent.x, 0f, 1f)), part, true);
        path.reset();
        path.addRoundRect(l, t, r, b, q, q, Path.Direction.CW);
        int kept = canvas.save();
        canvas.clipPath(path);
        rim.setColor(Ink.rim());
        rim.setStrokeWidth(6.5f * d * Ink.clamp(glow.x, 0f, 1f));
        canvas.drawPath(part, rim);
        canvas.restoreToCount(kept);
    }

    static void day(View view) {
        if (!(view instanceof TextView)) return;
        TextView text = (TextView) view;
        float size = 12.5f * view.getResources().getDisplayMetrics().scaledDensity;
        if (Math.abs(text.getTextSize() - size) > .5f) text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        if (text.getCurrentTextColor() != Ink.onPageDim()) text.setTextColor(Ink.onPageDim());
    }

    private static final class Quote extends InkTok.Shape {
        private boolean own;

        Quote(View host) { super(host, InkTok.surface()); }

        void own(boolean now) {
            if (own == now) return;
            own = now;
            invalidateSelf();
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float q = Math.min(14f * d, b.height() / 2f), up = 5f * d, x = b.left + 8f * d;
            paint.setColor(own ? NavBar.mix(mine(), Ink.BLACK, Ink.light() ? .07f : .26f) : Ink.hush());
            canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, q, q, paint);
            paint.setColor(Ink.rim());
            float tall = Math.min(b.height() - up * 2f, 26f * d), top = b.exactCenterY() - tall / 2f;
            canvas.drawRoundRect(x - 1.5f * d, top, x + 1.5f * d, top + tall, 1.5f * d, 1.5f * d, paint);
        }
    }

    private static final ArrayList<WeakReference<Foot>> FEET = new ArrayList<>();

    static void foot(View slot) {
        if (!(slot.getParent() instanceof ViewGroup)) return;
        stand(slot, false);
        View chips = direct((ViewGroup) slot.getParent(), InkTok.id(slot, "a70"));
        if (chips != null) stand(chips, true);
    }

    private static void stand(View view, boolean chips) {
        Object held = view.getTag(FOOT);
        Foot foot = held instanceof Foot ? (Foot) held : new Foot(view, chips);
        if (held == null) {
            view.setTag(FOOT, foot);
            FEET.add(new WeakReference<>(foot));
            InkTok.open(view, 2);
            if (view instanceof ViewGroup) ((ViewGroup) view).setClipChildren(false);
        }
        if (view.getBackground() != foot) view.setBackground(foot);
    }

    static void frame() {
        for (int i = FEET.size() - 1; i >= 0; i--) {
            Foot foot = FEET.get(i).get();
            View view = foot == null ? null : foot.host.get();
            if (view == null) { FEET.remove(i); continue; }
            if (view.isAttachedToWindow() && view.isShown()) foot.check((ViewGroup) view);
        }
    }

    private static final class Foot extends InkTok.Shape {
        private final boolean chips;
        private final Rect field = new Rect(), camera = new Rect(), send = new Rect();
        private final int[] seen = new int[14], now = new int[14];
        private int hole;
        private WeakReference<View> button = new WeakReference<>(null);
        private final Ink.Spring grow = new Ink.Spring(0f, 210f, 15f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                grow.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && !grow.still(.004f);
            }
        };

        Foot(View host, boolean chips) {
            super(host, InkTok.surface());
            this.chips = chips;
        }

        private boolean spot(ViewGroup root, View view, Rect out) {
            out.setEmpty();
            if (view == null || !view.isShown() || view.getWidth() == 0) return false;
            out.set(0, 0, view.getWidth(), view.getHeight());
            try {
                root.offsetDescendantRectToMyCoords(view, out);
            } catch (IllegalArgumentException gone) {
                out.setEmpty();
                return false;
            }
            return true;
        }

        private static View sender(View view, int depth) {
            if (view.getVisibility() != View.VISIBLE) return null;
            if (view.getBackground() != null && view.getBackground().getClass().getName().endsWith(".0Mxi")) return view;
            if (!(view instanceof ViewGroup) || depth > 7) return null;
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View found = sender(((ViewGroup) view).getChildAt(i), depth + 1);
                if (found != null) return found;
            }
            return null;
        }

        void check(ViewGroup root) {
            if (root.getTranslationZ() < 0f) root.setTranslationZ(0f);
            hole = 0;
            if (!chips) {
                View panel = root.findViewById(InkTok.id(root, "r4p"));
                Rect gap = new Rect();
                if (spot(root, panel, gap) && gap.height() > 96f * d) hole = gap.top;
                View line = root.findViewById(InkTok.id(root, "lly")), tail = root.findViewById(InkTok.id(root, "lmc")), eye = root.findViewById(InkTok.id(root, "nfp"));
                spot(root, line, field);
                Rect last = new Rect();
                View go = button.get();
                if (go == null || !go.isAttachedToWindow()) {
                    go = sender(root, 0);
                    if (go != null) {
                        button = new WeakReference<>(go);
                        go.setBackground(null);
                        if (go instanceof com.bytedance.tux.icon.TuxIconView) ((com.bytedance.tux.icon.TuxIconView) go).setTintColor(Ink.onRim());
                    }
                } else if (go.getBackground() != null && go.getBackground().getClass().getName().endsWith(".0Mxi")) go.setBackground(null);
                boolean ready = spot(root, go, send) && go.getAlpha() > .3f;
                if (!field.isEmpty()) {
                    if (ready) field.right = Math.min(field.right, send.left - Math.round(4f * d));
                    else if (spot(root, tail, last)) field.right = Math.min(field.right, last.left - Math.round(3f * d));
                }
                spot(root, eye, camera);
                float to = ready ? 1f : 0f;
                if (grow.to != to) {
                    grow.to = to;
                    if (Motion.enabled(root.getContext())) loop.wake();
                    else grow.snap();
                }
            }
            now[0] = field.left;
            now[1] = field.top;
            now[2] = field.right;
            now[3] = field.bottom;
            now[4] = camera.left;
            now[5] = camera.top;
            now[6] = camera.right;
            now[7] = send.left;
            now[8] = send.top;
            now[9] = send.right;
            now[10] = crest() ? 1 : 0;
            now[11] = InkTok.surface();
            now[12] = hole;
            if (java.util.Arrays.equals(seen, now)) return;
            System.arraycopy(now, 0, seen, 0, now.length);
            invalidateSelf();
        }

        private boolean crest() {
            View view = host.get();
            if (chips) return true;
            if (view == null || !(view.getParent() instanceof ViewGroup)) return true;
            View row = direct((ViewGroup) view.getParent(), InkTok.id(view, "a70"));
            return row == null || row.getVisibility() != View.VISIBLE || row.getHeight() < 4f * d;
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float w = b.width(), rise = 13f * d, side = 4f * d;
            paint.setColor(InkTok.surface());
            path.reset();
            if (crest()) {
                path.moveTo(0f, side);
                path.cubicTo(w * .19f, side, w * .29f, side - rise, w * .5f, side - rise);
                path.cubicTo(w * .71f, side - rise, w * .81f, side, w, side);
            } else {
                path.moveTo(0f, -1f);
                path.lineTo(w, -1f);
            }
            float floor = hole > 0 ? hole : b.height() + 1f, round = 17f * d;
            path.lineTo(w, floor);
            path.lineTo(0f, floor);
            path.close();
            if (hole > 0) {
                path.moveTo(0f, floor - 1f);
                path.lineTo(round, floor - 1f);
                path.cubicTo(round * .45f, floor - 1f, 0f, floor + round * .45f, 0f, floor + round);
                path.close();
                path.moveTo(w, floor - 1f);
                path.lineTo(w, floor + round);
                path.cubicTo(w, floor + round * .45f, w - round * .45f, floor - 1f, w - round, floor - 1f);
                path.close();
            }
            canvas.drawPath(path, paint);
            if (chips) return;
            paint.setColor(Ink.hush());
            if (!field.isEmpty()) {
                float q = Math.min(23f * d, field.height() / 2f);
                canvas.drawRoundRect(field.left, field.top, field.right, field.bottom, q, q, paint);
            }
            if (!camera.isEmpty()) canvas.drawCircle(camera.exactCenterX(), camera.exactCenterY(), 21.5f * d, paint);
            if (send.isEmpty() || grow.x < .02f) return;
            float x = send.exactCenterX(), y = send.exactCenterY(), q = 21f * d * Math.max(0f, grow.x), tip = x - q - 17f * d * Ink.clamp(grow.x, 0f, 1.15f);
            path.reset();
            path.moveTo(tip, y);
            path.cubicTo(tip + 9f * d, y, x - q * .98f, y - q, x, y - q);
            path.arcTo(x - q, y - q, x + q, y + q, 270f, 180f, false);
            path.cubicTo(x - q * .98f, y + q, tip + 9f * d, y, tip, y);
            path.close();
            paint.setColor(Ink.rim());
            canvas.drawPath(path, paint);
        }
    }
}
