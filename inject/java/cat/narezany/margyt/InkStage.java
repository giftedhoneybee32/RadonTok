package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;

final class InkStage {

    private static final int TINTED = 0x7e0c0851;

    private static WeakReference<Shutter> shutter = new WeakReference<>(null);
    private static WeakReference<Floor> floor = new WeakReference<>(null);

    private InkStage() {}

    static void frame() {
        Shutter one = shutter.get();
        if (one != null) one.check();
        ViewGroup row = strip.get();
        if (row != null && row.isAttachedToWindow() && row.isShown()) lit(row, 0);
        Floor low = floor.get();
        if (low != null) low.check();
    }

    static void camera(View reel) {
        View stage = InkTok.parent(reel);
        if (stage == null || stage.getWidth() == 0) return;
        if (!(stage.getBackground() instanceof Shutter)) {
            Shutter made = new Shutter(stage, reel);
            stage.setBackground(made);
            shutter = new WeakReference<>(made);
            InkTok.open(stage, 2);
        }
        View root = reel.getRootView();
        darken(stage);
        View done = root.findViewById(InkTok.id(reel, "d5b")), undo = root.findViewById(InkTok.id(reel, "m9i"));
        disc(done, "check", Ink.rim(), 0xFFFFFFFF);
        disc(undo, "backspace", Ink.nightHush(), Ink.nightMilk());
        View clock = root.findViewById(InkTok.id(reel, "tv_progress"));
        if (clock instanceof TextView) {
            InkTok.head(clock, 25f);
            ((TextView) clock).setShadowLayer(7f * InkTok.d(reel), 0f, 1f * InkTok.d(reel), 0xB0000000);
        }
        View old = root.findViewById(InkTok.id(reel, "e9g")), shot = root.findViewById(InkTok.id(reel, "u_c"));
        if (old != null && shot != null && old.getAlpha() != 0f) old.setAlpha(0f);
        if (clock != null && shot != null && clock.getHeight() > 0 && clock.getParent() == shot.getParent()) {
            float d = InkTok.d(reel), want = shot.getTop() + shot.getHeight() / 2f + 72f * d - clock.getTop();
            if (Math.abs(clock.getTranslationY() - want) > 1f) clock.setTranslationY(want);
        }
    }

    private static void darken(View stage) {
        int wanted = InkTok.id(stage, "video_record_new_scene_root");
        View up = stage;
        while (wanted != 0 && up != null && up.getId() != wanted) up = InkTok.parent(up);
        if (up == null || wanted == 0) { InkTok.night(stage, 6); return; }
        for (int i = 0; i < 4; i++) {
            View over = InkTok.parent(up);
            if (!(over instanceof ViewGroup) || ((ViewGroup) over).getChildCount() > 2 || over.getId() == android.R.id.content || over.getParent() == over.getRootView()) break;
            up = over;
        }
        InkTok.night(up, 9);
        for (View over = up; over != null; over = InkTok.parent(over)) blacken(over);
    }

    private static final java.util.WeakHashMap<View, android.graphics.drawable.Drawable> BEFORE = new java.util.WeakHashMap<>();

    private static void blacken(View view) {
        android.graphics.drawable.Drawable back = view.getBackground();
        if (back == null || BEFORE.containsKey(view) || !InkTok.plain(back) && !(back instanceof ViceGradient)) return;
        BEFORE.put(view, back);
        view.setBackgroundColor(InkTok.NIGHT);
    }

    private static void lighten() {
        for (View view : BEFORE.keySet().toArray(new View[0])) {
            android.graphics.drawable.Drawable back = view == null ? null : BEFORE.get(view);
            if (back != null && view.getBackground() instanceof android.graphics.drawable.ColorDrawable && ((android.graphics.drawable.ColorDrawable) view.getBackground()).getColor() == InkTok.NIGHT) view.setBackground(back);
        }
        BEFORE.clear();
    }

    private static void disc(View view, String glyph, int fill, int ink) {
        if (!(view instanceof ImageView) || Boolean.TRUE.equals(view.getTag(TINTED))) return;
        view.setTag(TINTED, Boolean.TRUE);
        ImageView icon = (ImageView) view;
        icon.setImageDrawable(new Disc(view, glyph, fill, ink));
        icon.setImageTintList(null);
        icon.clearColorFilter();
    }

    private static final class Disc extends InkTok.Shape {
        private final android.graphics.drawable.Drawable mark;
        private final boolean halo;

        Disc(View host, String glyph, int fill, int ink) {
            super(host, fill);
            mark = Ink.glyph(host.getContext(), glyph, ink);
            halo = "check".equals(glyph);
        }

        @Override public int getIntrinsicWidth() { return Math.round(44f * d); }
        @Override public int getIntrinsicHeight() { return Math.round(44f * d); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float r = Math.min(b.width(), b.height()) / 2f;
            if (halo) {
                int was = paint.getColor();
                paint.setColor(0xB3000000);
                canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, paint);
                paint.setColor(was);
                r *= .84f;
            }
            canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, paint);
            int half = Math.round(r * .56f), x = Math.round(b.exactCenterX()), y = Math.round(b.exactCenterY());
            mark.setBounds(x - half, y - half, x + half, y + half);
            mark.draw(canvas);
        }
    }

    private static WeakReference<ViewGroup> strip = new WeakReference<>(null);

    static void modes(View view) {
        if (!(view instanceof ViewGroup)) return;
        strip = new WeakReference<>((ViewGroup) view);
        View mark = view.findViewById(InkTok.id(view, "xmu"));
        if (mark != null && !InkCard.marked(mark)) mark.setBackground(InkCard.mark(mark, Ink.nightHush(), 4f));
    }

    private static void lit(ViewGroup group, int depth) {
        if (depth > 8) return;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                if (NavBar.bright(((TextView) child).getCurrentTextColor()) < .35f) ((TextView) child).setTextColor(0xFFFFFFFF);
            } else if (child instanceof ViewGroup) lit((ViewGroup) child, depth + 1);
        }
    }

    static void music(View view) {
        InkTok.pill(view, Ink.BLACK, 24f);
        tint(view, 0);
        View words = view.findViewById(InkTok.id(view, "tv_top_text"));
        if (words != null) InkTok.roomy(words, 4);
    }

    private static void tint(View view, int depth) {
        if (view instanceof ImageView && view.getTag(TINTED) == null) {
            view.setTag(TINTED, Boolean.TRUE);
            ((ImageView) view).setColorFilter(Ink.rim(), PorterDuff.Mode.SRC_IN);
        }
        if (view instanceof ViewGroup && depth < 4) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) tint(((ViewGroup) view).getChildAt(i), depth + 1);
    }

    private static final class Shutter extends InkTok.Shape {
        private final WeakReference<View> reel;
        private final int[] at = new int[2], spot = new int[2];
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Ink.Spring part = new Ink.Spring(0f, 60f, 15f);
        private final InkTide tide;
        private final Ink.Spring low = new Ink.Spring(0f, 105f, 17f), form = new Ink.Spring(1f, 130f, 19f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                part.step(dt);
                low.step(dt);
                form.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && (!part.still(.001f) || !low.still(.002f) || !form.still(.002f));
            }
        };
        private String said = "";
        private boolean rolling;
        private float rowAt = Float.NaN;

        Shutter(View host, View reel) {
            super(host, Ink.BLACK);
            this.reel = new WeakReference<>(reel);
            tide = new InkTide(host, .5f, false, this);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeCap(Paint.Cap.ROUND);
            rim.setStrokeWidth(6f * d);
            tide.arrive();
        }

        private int seen = Integer.MIN_VALUE;
        private boolean titled;

        void check() {
            View stage = host.get(), hold = reel.get();
            if (stage == null || hold == null || !stage.isAttachedToWindow() || !hold.isShown()) {
                if (!BEFORE.isEmpty()) lighten();
                return;
            }
            read(stage, hold);
            View shot = hold.findViewById(InkTok.id(stage, "u_c")), names = stage.getRootView().findViewById(InkTok.id(stage, "xmx"));
            if (shot == null) return;
            shot.getLocationInWindow(spot);
            boolean named = names != null && names.isShown() && names.getAlpha() > .05f;
            View done = hold.getRootView().findViewById(InkTok.id(stage, "d5b")), clock = hold.findViewById(InkTok.id(stage, "tv_progress"));
            View undo = hold.getRootView().findViewById(InkTok.id(stage, "m9i"));
            boolean now = !named && clock != null && clock.isShown() && (undo == null || !undo.isShown());
            float want = named ? 1f : 0f;
            if (form.to != want) {
                form.to = want;
                loop.wake();
            }
            if (now != rolling) {
                rolling = now;
                low.to = now ? 1f : 0f;
                if (!Motion.enabled(stage.getContext())) low.snap();
                loop.wake();
            }
            if (spot[1] == seen && named == titled) return;
            seen = spot[1];
            titled = named;
            invalidateSelf();
        }

        private float limit(View stage) {
            View strip = stage.getRootView().findViewById(InkTok.id(stage, "xmx"));
            String chosen = strip == null ? null : chosen(strip, 0);
            if (chosen == null) return 60f;
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < chosen.length(); i++) if (Character.isDigit(chosen.charAt(i))) digits.append(chosen.charAt(i));
            if (digits.length() == 0) return 60f;
            float many = Float.parseFloat(digits.toString());
            return many <= 10f ? many * 60f : many;
        }

        private static String chosen(View view, int depth) {
            if (view instanceof TextView) return view.isSelected() ? ((TextView) view).getText().toString() : null;
            if (!(view instanceof ViewGroup) || depth > 8) return null;
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                String found = chosen(((ViewGroup) view).getChildAt(i), depth + 1);
                if (found != null) return found;
            }
            return null;
        }

        private void read(View stage, View hold) {
            View clock = hold.findViewById(InkTok.id(stage, "tv_progress"));
            String now = clock instanceof TextView && clock.isShown() ? ((TextView) clock).getText().toString() : "";
            if (now.equals(said)) return;
            said = now;
            float seconds = 0f;
            try {
                for (String piece : now.split(":")) seconds = seconds * 60f + Float.parseFloat(piece.trim());
            } catch (NumberFormatException none) { seconds = 0f; }
            part.to = Ink.clamp(seconds / limit(stage), 0f, 1f);
            loop.wake();
        }

        @Override public void draw(Canvas canvas) {
            View stage = host.get(), hold = reel.get();
            Rect b = getBounds();
            if (stage == null || hold == null || b.isEmpty()) return;
            View shot = hold.findViewById(InkTok.id(stage, "u_c"));
            if (shot == null || shot.getWidth() == 0 || !hold.isShown()) return;
            stage.getLocationInWindow(at);
            shot.getLocationInWindow(spot);
            float cx = spot[0] - at[0] + shot.getWidth() / 2f, cy = spot[1] - at[1] + shot.getHeight() / 2f, r = 47f * d, w = b.width();
            View names = stage.getRootView().findViewById(InkTok.id(stage, "xmx"));
            boolean named = names != null && names.isShown() && names.getAlpha() > .05f;
            float row = cy - r - 36f * d;
            if (named) {
                names.getLocationInWindow(spot);
                row = rowAt = spot[1] - at[1] + 9f * d;
            } else if (!Float.isNaN(rowAt)) row = rowAt;
            float away = Ink.clamp(low.x, 0f, 1.1f) * (b.height() + 60f * d - (cy - r - 40f * d));
            float f = Ink.clamp(form.x, 0f, 1f), peak = Ink.mix(cy - r - 30f * d, row - 26f * d, f) - tide.out() + away, side = Ink.mix(cy - 18f * d, row + 3f * d, f) + away;
            tide.edge = peak;
            float lean = Ink.mix(cx, tide.at() * w, .35f), wide = Ink.mix(.06f, .02f, f), arm = Ink.mix(.33f, .36f, f), dip = Ink.mix(3f, 9f, f) * d;
            if (low.x < .985f) {
                path.reset();
                path.moveTo(0f, side);
                path.cubicTo(w * wide, side - dip, lean - w * arm, peak, lean, peak);
                path.cubicTo(lean + w * arm, peak, w - w * wide, side - dip, w, side);
                path.lineTo(w, b.height() + 90f * d + away);
                path.lineTo(0f, b.height() + 90f * d + away);
                path.close();
                canvas.drawPath(path, paint);
            }
            rim.setColor(low.x > .5f ? 0x66FFFFFF : Ink.nightWire());
            canvas.drawCircle(cx, cy, r, rim);
            if (part.x > .003f) {
                rim.setColor(Ink.rim());
                canvas.drawArc(cx - r, cy - r, cx + r, cy + r, -90f, 360f * Ink.clamp(part.x, 0f, 1f), false, rim);
            }
        }
    }

    static void words(View view) {
        if (!(view.getBackground() instanceof Words)) view.setBackground(new Words(view));
        names(view);
        View face = view.findViewById(InkTok.id(view, "p_z"));
        if (face == null) face = view.findViewById(InkTok.id(view, "kuu"));
        if (face != null && face.getTranslationX() == 0f) face.setTranslationX(-6f * InkTok.d(view));
    }

    private static void names(View view) {
        View name = view.findViewById(InkTok.id(view, "q2f"));
        if (name instanceof TextView && ((TextView) name).getCurrentTextColor() != Ink.rim()) ((TextView) name).setTextColor(Ink.rim());
    }

    static void host(View bar) {
        InkTok.pill(bar, Ink.nightBody(), 28f);
        View name = bar.findViewById(InkTok.id(bar, "user_name"));
        if (name != null) InkTok.head(name, 17.5f);
    }

    static void tools(View bar) {
        View stage = InkTok.parent(bar);
        if (stage == null || stage.getWidth() == 0) return;
        android.app.Activity screen = Ink.activity(stage.getContext());
        if (screen != null && screen.getClass().getName().contains("LivePlay")) InkTok.night(stage.getRootView(), 14);
        if (!(stage.getForeground() instanceof Floor) && !(stage.getBackground() instanceof Floor)) {
            Floor made = new Floor(stage, bar);
            stage.setBackground(made);
            floor = new WeakReference<>(made);
            InkTok.open(stage, 14);
        }
        for (int i = 0; bar instanceof ViewGroup && i < ((ViewGroup) bar).getChildCount(); i++) {
            View one = ((ViewGroup) bar).getChildAt(i);
            if (one instanceof ViewGroup && ((ViewGroup) one).getChildCount() > 0 && ((ViewGroup) one).getChildAt(0).getBackground() != null) ((ViewGroup) one).getChildAt(0).setBackground(null);
        }
    }

    static void goal(View view) {
        InkTok.pill(view, 0xE6000000, 20f);
    }

    private static final class Floor extends InkTok.Shape {
        private final WeakReference<View> bar;
        private final int[] at = new int[2], spot = new int[2];
        private final InkTide tide;

        Floor(View host, View bar) {
            super(host, Ink.BLACK);
            this.bar = new WeakReference<>(bar);
            tide = new InkTide(host, .5f, false, this);
            tide.arrive();
        }

        private int seen = Integer.MIN_VALUE;

        void check() {
            View tools = bar.get();
            if (tools == null || !tools.isAttachedToWindow()) return;
            tools.getLocationInWindow(spot);
            int now = tools.isShown() ? spot[1] : -1;
            if (now == seen) return;
            seen = now;
            invalidateSelf();
        }

        @Override public void draw(Canvas canvas) {
            View stage = host.get(), tools = bar.get();
            Rect b = getBounds();
            if (stage == null || tools == null || !tools.isShown() || tools.getHeight() == 0) return;
            stage.getLocationInWindow(at);
            tools.getLocationInWindow(spot);
            float top = spot[1] - at[1] - 2f * d;
            tide.edge = top;
            canvas.save();
            canvas.translate(0f, top);
            Ink.dome(path, b.width(), b.height() - top + 90f * d, 0f, 15f * d, 5f * d + tide.out() * .8f, b.width() * tide.at());
            canvas.drawPath(path, paint);
            canvas.restore();
        }
    }

    private static final class Words extends InkTok.Shape {
        private final Ink.Spring grown = new Ink.Spring(0f, 190f, 13f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                grown.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && !grown.still(.01f);
            }
        };
        private int kept;

        Words(View host) {
            super(host, 0xD9000000);
            grown.to = 1f;
            if (Motion.enabled(host.getContext())) loop.wake();
            else grown.x = 1f;
        }

        @Override public void draw(Canvas canvas) {
            View view = host.get();
            if (!(view instanceof ViewGroup)) return;
            int[] span = {Integer.MAX_VALUE, 0, Integer.MAX_VALUE, 0};
            reach((ViewGroup) view, 0, 0, span, 3);
            if (span[1] <= span[0] || span[3] <= span[2]) return;
            int width = span[1] - span[0];
            if (kept != 0 && Math.abs(width - kept) > 2) kept = width;
            else if (kept == 0) kept = width;
            float q = Ink.clamp(grown.x, 0f, 1.12f), l = span[0] - 10f * d, t = span[2] - 4f * d, r = l + (span[1] + 12f * d - l) * q, b = span[3] + 6f * d, round = Math.min(18f * d, (b - t) / 2f);
            path.reset();
            path.addRoundRect(l, t, Math.max(l + round * 2f, r), b, new float[]{round, round, round, round, round, round, 5f * d, 5f * d}, Path.Direction.CW);
            canvas.drawPath(path, paint);
        }

        private static void reach(ViewGroup group, int x, int y, int[] span, int depth) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || child.getWidth() == 0) continue;
                int left = x + child.getLeft(), top = y + child.getTop();
                if (child instanceof TextView) {
                    TextView text = (TextView) child;
                    if (text.length() == 0 || text.getLayout() == null) continue;
                    float wide = 0f;
                    for (int k = 0; k < text.getLineCount(); k++) wide = Math.max(wide, text.getLayout().getLineWidth(k));
                    int high = text.getLayout().getHeight(), from = top + text.getCompoundPaddingTop() + Math.max(0, (text.getHeight() - text.getCompoundPaddingTop() - text.getCompoundPaddingBottom() - high) / 2);
                    span[0] = Math.min(span[0], left + text.getCompoundPaddingLeft());
                    span[1] = Math.max(span[1], left + text.getCompoundPaddingLeft() + Math.round(wide));
                    span[2] = Math.min(span[2], from);
                    span[3] = Math.max(span[3], from + high);
                } else if (child instanceof ViewGroup && depth > 0) reach((ViewGroup) child, left, top, span, depth - 1);
            }
        }
    }
}
