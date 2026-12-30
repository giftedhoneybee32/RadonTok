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
            Shot.look(stage.getContext());
        }
        View root = reel.getRootView();
        darken(stage);
        disc(root.findViewById(InkTok.id(reel, "d5b")), "check", Ink.rim(), Ink.onRim());
        disc(root.findViewById(InkTok.id(reel, "m9i")), "backspace", 0, Ink.nightMilk());
        View clock = root.findViewById(InkTok.id(reel, "tv_progress")), close = root.findViewById(InkTok.id(reel, "lab"));
        if (clock instanceof TextView) {
            InkTok.head(clock, 19f);
            ((TextView) clock).setTextColor(Ink.nightMilk());
        }
        if (close != null) InkTok.pill(close, Ink.BLACK, 22f);
        View tabs = root.findViewById(InkTok.id(reel, "ctu"));
        if (tabs != null) titles(tabs, 0);
    }

    private static void titles(View view, int depth) {
        if (view instanceof TextView) {
            TextView words = (TextView) view;
            if (words.isAllCaps()) words.setAllCaps(false);
            InkTok.head(words, 19f);
            return;
        }
        if (view instanceof ViewGroup && depth < 7) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) titles(((ViewGroup) view).getChildAt(i), depth + 1);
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

    private static final java.util.Map<View, android.graphics.drawable.Drawable> BEFORE = new ViewMap<>();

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

        Disc(View host, String glyph, int fill, int ink) {
            super(host, fill);
            mark = Ink.glyph(host.getContext(), glyph, ink);
        }

        @Override public int getIntrinsicWidth() { return Math.round(42f * d); }
        @Override public int getIntrinsicHeight() { return Math.round(42f * d); }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float r = Math.min(b.width(), b.height()) / 2f;
            if (paint.getColor() >>> 24 != 0) canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, paint);
            int half = Math.round(r * .58f), x = Math.round(b.exactCenterX()), y = Math.round(b.exactCenterY());
            mark.setBounds(x - half, y - half, x + half, y + half);
            mark.draw(canvas);
        }
    }

    private static WeakReference<ViewGroup> strip = new WeakReference<>(null);

    static void modes(View view) {
        if (!(view instanceof ViewGroup)) return;
        strip = new WeakReference<>((ViewGroup) view);
        View mark = view.findViewById(InkTok.id(view, "xmu"));
        if (mark != null && mark.getBackground() != null) mark.setBackground(null);
    }

    private static void lit(ViewGroup group, int depth) {
        if (depth > 8) return;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                if (NavBar.bright(((TextView) child).getCurrentTextColor()) < .35f) ((TextView) child).setTextColor(0xFFFFFFFF);
                float d = InkTok.d(child);
                if (((TextView) child).getShadowRadius() == 0f) ((TextView) child).setShadowLayer(5f * d, 0f, d, 0xB0000000);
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

    static void link(Path out, float x0, float y0, float half0, float x1, float y1, float half1, float waist) {
        float dx = x1 - x0, dy = y1 - y0, far = (float) Math.hypot(dx, dy);
        if (far < 1f || waist <= 0f) return;
        float ux = dx / far, uy = dy / far, nx = -uy, ny = ux, mx = (x0 + x1) / 2f, my = (y0 + y1) / 2f, bend = far * .3f;
        out.moveTo(x0 + nx * half0, y0 + ny * half0);
        out.cubicTo(x0 + nx * waist + ux * bend * .4f, y0 + ny * waist + uy * bend * .4f, mx + nx * waist - ux * bend * .5f, my + ny * waist - uy * bend * .5f, mx + nx * waist, my + ny * waist);
        out.cubicTo(mx + nx * waist + ux * bend * .5f, my + ny * waist + uy * bend * .5f, x1 + nx * waist - ux * bend * .4f, y1 + ny * waist - uy * bend * .4f, x1 + nx * half1, y1 + ny * half1);
        out.lineTo(x1 - nx * half1, y1 - ny * half1);
        out.cubicTo(x1 - nx * waist - ux * bend * .4f, y1 - ny * waist - uy * bend * .4f, mx - nx * waist + ux * bend * .5f, my - ny * waist + uy * bend * .5f, mx - nx * waist, my - ny * waist);
        out.cubicTo(mx - nx * waist - ux * bend * .5f, my - ny * waist - uy * bend * .5f, x0 - nx * waist + ux * bend * .4f, y0 - ny * waist + uy * bend * .4f, x0 - nx * half0, y0 - ny * half0);
        out.close();
    }

    private static final class Shutter extends InkTok.Shape {
        private static final float RING = 46f, WIDE = 50f, AWAY = 94f, DROP = 24f, LIFT = 74f;

        private final WeakReference<View> reel;
        private final int[] at = new int[2], spot = new int[2];
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG), core = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Ink.Spring part = new Ink.Spring(0f, 60f, 15f), roll = new Ink.Spring(0f, 190f, 20f), out = new Ink.Spring(0f, 150f, 15f), swell = new Ink.Spring(0f, 150f, 18f);
        private final Ink.Loop loop = new Ink.Loop() {
            @Override boolean step(float dt) {
                part.step(dt);
                roll.step(dt);
                out.step(dt);
                swell.step(dt);
                invalidateSelf();
                View view = host.get();
                return view != null && view.isAttachedToWindow() && (!part.still(.001f) || !roll.still(.002f) || !out.still(.002f) || !swell.still(.002f));
            }
        };
        private final android.view.TouchDelegate[] reach = new android.view.TouchDelegate[1];
        private WeakReference<View> preview = new WeakReference<>(null), reaching = new WeakReference<>(null);
        private String said = "";
        private float cx, cy, pillX, pillY, pillHalf, floorY = Float.NaN, lineX = Float.NaN, lineY, seen;
        private boolean shown, pill;

        Shutter(View host, View reel) {
            super(host, Ink.BLACK);
            this.reel = new WeakReference<>(reel);
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeCap(Paint.Cap.ROUND);
            rim.setStrokeWidth(5f * d);
        }

        private View find(View stage, String name) { return stage.getRootView().findViewById(InkTok.id(stage, name)); }

        private static boolean here(View view) { return view != null && view.isShown() && view.getWidth() > 0; }

        private float middle(View view, int axis) {
            view.getLocationInWindow(spot);
            return spot[axis] - at[axis] + (axis == 0 ? view.getWidth() : view.getHeight()) / 2f;
        }

        void check() {
            View stage = host.get(), hold = reel.get();
            if (stage == null || hold == null || !stage.isAttachedToWindow() || !hold.isShown()) {
                if (!BEFORE.isEmpty()) lighten();
                return;
            }
            View shot = hold.findViewById(InkTok.id(stage, "u_c")), old = hold.findViewById(InkTok.id(stage, "e9g"));
            boolean was = shown;
            shown = shot != null && here(shot);
            if (!shown) { if (was) invalidateSelf(); return; }
            if (old != null && old.getAlpha() != 0f) old.setAlpha(0f);
            if (shot.getAlpha() != 0f) shot.setAlpha(0f);
            read(stage, hold);
            stage.getLocationInWindow(at);
            cx = middle(shot, 0);
            cy = middle(shot, 1);
            View names = find(stage, "xmx"), mark = find(stage, "xmu"), undo = find(stage, "m9i"), done = find(stage, "d5b"), clock = hold.findViewById(InkTok.id(stage, "tv_progress"));
            boolean named = here(names) && names.getAlpha() > .05f, timed = !named && here(clock), paused = here(undo) || here(done), rolling = timed && !paused;
            pill = named || timed;
            if (named) {
                float up = -7f * d;
                if (names.getTranslationY() != up) names.setTranslationY(up);
                boolean marked = here(mark);
                pillX = marked ? middle(mark, 0) : cx;
                pillY = marked ? middle(mark, 1) : cy - LIFT * d;
                pillHalf = marked ? mark.getWidth() / 2f + d : 31f * d;
            } else if (timed) {
                pillX = cx;
                pillY = cy - LIFT * d;
                pillHalf = Math.max(40f * d, clock.getWidth() / 2f + 16f * d);
                float want = clock.getTranslationY() + pillY - middle(clock, 1);
                if (Math.abs(clock.getTranslationY() - want) > 1f) clock.setTranslationY(want);
            }
            aim(roll, rolling ? 1f : 0f, stage);
            aim(out, paused ? 1f : 0f, stage);
            aim(swell, timed || paused ? 1f : 0f, stage);
            side(stage, undo, -1f);
            side(stage, done, 1f);
            View prop = find(stage, "hhv");
            if (prop != null) {
                float shift = -14f * d * Ink.clamp(out.x, 0f, 1f);
                if (Math.abs(prop.getTranslationX() - shift) > .5f) prop.setTranslationX(shift);
            }
            delegate(undo, paused && here(undo));
            floor(stage);
            line(stage);
            zoom(stage, named);
            float sum = cx + cy * 3f + (pill ? pillX * 5f + pillY * 7f + pillHalf * 11f : 0f) + (Float.isNaN(lineX) ? 0f : lineX * 13f + lineY) + (Float.isNaN(floorY) ? 0f : floorY);
            if (sum != seen || !was) {
                seen = sum;
                invalidateSelf();
            }
        }

        private void aim(Ink.Spring spring, float to, View stage) {
            if (spring.to == to) return;
            spring.to = to;
            if (!Motion.enabled(stage.getContext())) spring.snap();
            loop.wake();
        }

        private void side(View stage, View view, float way) {
            if (!here(view)) return;
            float o = Ink.clamp(out.x, 0f, 1.15f), x = cx + way * AWAY * d * o;
            float toX = view.getTranslationX() + x - middle(view, 0), toY = view.getTranslationY() + cy - middle(view, 1), shade = Ink.clamp(o * 1.6f - .6f, 0f, 1f);
            if (Math.abs(view.getTranslationX() - toX) > .5f) {
                view.setTranslationX(toX);
                InkTok.open(view, 5);
            }
            if (Math.abs(view.getTranslationY() - toY) > .5f) view.setTranslationY(toY);
            if (Math.abs(view.getAlpha() - shade) > .01f) view.setAlpha(shade);
        }

        private void delegate(View undo, boolean on) {
            View had = reaching.get();
            if (!on) {
                if (had != null && had.getTouchDelegate() == reach[0]) had.setTouchDelegate(null);
                reaching = new WeakReference<>(null);
                return;
            }
            if (had != null) return;
            View stage = host.get(), wide = InkTok.parent(undo);
            while (wide != null && stage != null && wide.getWidth() < stage.getWidth() * .9f) wide = InkTok.parent(wide);
            if (wide == null || out.x < .9f) return;
            wide.getLocationInWindow(spot);
            float x = cx + at[0] - spot[0] - AWAY * d, y = cy + at[1] - spot[1], r = 28f * d;
            reach[0] = new android.view.TouchDelegate(new Rect(Math.round(x - r), Math.round(y - r), Math.round(x + r), Math.round(y + r)), undo);
            wide.setTouchDelegate(reach[0]);
            reaching = new WeakReference<>(wide);
        }

        private WeakReference<InkZoom> lens = new WeakReference<>(null);
        private long zoomed;

        private void zoom(View stage, boolean named) {
            long time = android.os.SystemClock.uptimeMillis();
            if (time - zoomed < 90L) return;
            zoomed = time;
            float now = Shot.now();
            InkZoom one = lens.get();
            if (one == null || one.getParent() != stage) {
                if (now <= 0f || !named || !(stage instanceof android.widget.FrameLayout)) return;
                one = new InkZoom(stage.getContext());
                ((ViewGroup) stage).addView(one, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.TOP | android.view.Gravity.LEFT));
                lens = new WeakReference<>(one);
            }
            float x = cx - InkZoom.WIDE * d / 2f, y = cy - LIFT * d - 50f * d - InkZoom.TALL * d / 2f;
            if (Math.abs(one.getTranslationX() - x) > .5f) one.setTranslationX(x);
            if (Math.abs(one.getTranslationY() - y) > .5f) one.setTranslationY(y);
            one.tell(now, named);
        }

        private void floor(View stage) {
            View film = preview.get();
            if (film == null || !film.isAttachedToWindow()) {
                film = film(stage.getRootView(), 0);
                if (film == null) return;
                preview = new WeakReference<>(film);
            }
            film.getLocationInWindow(spot);
            float now = spot[1] - at[1] + film.getHeight();
            floorY = now > cy + 40f * d ? now : Float.NaN;
        }

        private static View film(View view, int depth) {
            if (view instanceof android.view.SurfaceView || view instanceof android.view.TextureView) return view.getWidth() > 0 && view.getHeight() > view.getWidth() ? view : null;
            if (!(view instanceof ViewGroup) || depth > 12) return null;
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View found = film(((ViewGroup) view).getChildAt(i), depth + 1);
                if (found != null) return found;
            }
            return null;
        }

        private void line(View stage) {
            View tabs = find(stage, "ctu"), chosen = here(tabs) ? selected(tabs, 0) : null;
            if (chosen == null) { lineX = Float.NaN; return; }
            lineX = middle(chosen, 0);
            lineY = middle(chosen, 1) + 17f * d;
        }

        private static View selected(View view, int depth) {
            if (view instanceof TextView) return view.isSelected() ? view : null;
            if (!(view instanceof ViewGroup) || depth > 8) return null;
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View found = selected(((ViewGroup) view).getChildAt(i), depth + 1);
                if (found != null) return found;
            }
            return null;
        }

        private float limit(View stage) {
            View strip = find(stage, "xmx"), chosen = strip == null ? null : selected(strip, 0);
            if (!(chosen instanceof TextView)) return 60f;
            StringBuilder digits = new StringBuilder();
            CharSequence words = ((TextView) chosen).getText();
            for (int i = 0; i < words.length(); i++) if (Character.isDigit(words.charAt(i))) digits.append(words.charAt(i));
            if (digits.length() == 0 || digits.length() > 4) return 60f;
            float many = Float.parseFloat(digits.toString());
            return many <= 10f ? many * 60f : many;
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
            Rect b = getBounds();
            if (b.isEmpty()) return;
            if (!Float.isNaN(floorY) && floorY < b.height()) canvas.drawRect(0f, floorY, b.width(), b.height() + 90f * d, paint);
            if (!Float.isNaN(lineX)) {
                core.setColor(Ink.rim());
                canvas.drawRoundRect(lineX - 26f * d, lineY - 2f * d, lineX + 26f * d, lineY + 2f * d, 2f * d, 2f * d, core);
            }
            if (!shown) return;
            float grown = Ink.clamp(swell.x, 0f, 1.1f), r = Ink.mix(RING, WIDE, grown) * d, tall = 17f * d;
            path.rewind();
            path.setFillType(Path.FillType.WINDING);
            path.addCircle(cx, cy, r, Path.Direction.CW);
            canvas.drawPath(path, paint);
            if (pill) {
                canvas.drawRoundRect(pillX - pillHalf, pillY - tall, pillX + pillHalf, pillY + tall, tall, tall, paint);
                float off = Math.abs(pillX - cx), waist = 7f * d * Ink.clamp(1.25f - off / (16f * d), 0f, 1f), between = (pillX + cx) / 2f;
                if (waist > d) {
                    path.rewind();
                    link(path, between, pillY + tall - 3f * d, 13f * d, between, cy - r + 5f * d, 16f * d, waist);
                    canvas.drawPath(path, paint);
                }
            }
            float o = Ink.clamp(out.x, 0f, 1.15f);
            if (o > .02f) for (int way = -1; way <= 1; way += 2) {
                float x = cx + way * AWAY * d * o, small = DROP * d * Ink.clamp(.55f + o * .45f, 0f, 1f);
                canvas.drawCircle(x, cy, small, paint);
                if (Math.abs(x - cx) > r * .8f) {
                    path.rewind();
                    link(path, cx + way * (r - 5f * d), cy, 20f * d, x - way * (small - 4f * d), cy, 13f * d, Ink.mix(16f, 5.500f, Ink.clamp(o, 0f, 1f)) * d);
                    canvas.drawPath(path, paint);
                }
            }
            if (grown > .02f) {
                float ring = r - 8f * d;
                rim.setColor(Ink.nightWire());
                rim.setAlpha(Math.round(255f * Ink.clamp(grown, 0f, 1f)));
                canvas.drawCircle(cx, cy, ring, rim);
                if (part.x > .003f) {
                    rim.setColor(Ink.rim());
                    canvas.drawArc(cx - ring, cy - ring, cx + ring, cy + ring, -90f, 360f * Ink.clamp(part.x, 0f, 1f), false, rim);
                }
            }
            float q = Ink.clamp(roll.x, 0f, 1.1f), half = Ink.mix(Ink.mix(31f, 29f, grown), 17f, q) * d, corner = Ink.mix(half, 11f * d, Ink.clamp(q, 0f, 1f));
            core.setColor(Ink.rim());
            canvas.drawRoundRect(cx - half, cy - half, cx + half, cy + half, corner, corner, core);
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
