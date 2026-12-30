package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

final class InkSheet implements InkWeather.Cloud {

    private static final float SHOULDER = 36f, REST = 26f;

    private final View card;
    private final boolean centered;
    private final float d;
    private final Ink.Spring y = new Ink.Spring(0, 120, 17), bulge = new Ink.Spring(REST, 150, 8),
            w = new Ink.Spring(1f, 190, 16), h = new Ink.Spring(1f, 150, 14), hop = new Ink.Spring(0, 170, 12),
            aim = new Ink.Spring(.5f, 210, 19), lift = new Ink.Spring(0f, 170, 9), wide = new Ink.Spring(1f, 165, 17), level = new Ink.Spring(0f, 150, 16);
    private float time, dropY, dropV, brewed, hub, goal;
    private boolean brewing, draining;
    private Runnable land;
    private int flight;
    private View rain;
    private boolean held, out;
    private Runnable end;
    private ImageView cat;
    private long moved;

    private final Ink.Loop loop = new Ink.Loop() {
        @Override boolean step(float dt) { return InkSheet.this.step(dt); }
    };

    InkSheet(View card, boolean centered) {
        this.card = card;
        this.centered = centered;
        this.d = card.getResources().getDisplayMetrics().density;
        leaning.x = leaning.to = InkWeather.now() * .19f;
        InkWeather.add(this, card);
        card.setBackground(centered ? new Drop() : new Dome());
        if (card instanceof ViewGroup) ((ViewGroup) card).setClipChildren(true);
        if (!centered) card.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (ob <= ot || t == ot || flight != 0 || held || out || !Motion.enabled(v.getContext())) return;
            y.x += (ot - t) / d;
            bulge.v += Ink.clamp((ot - t) / d * .5f, -120f, 160f);
            v.setTranslationY(y.x * d);
            loop.wake();
        });
    }

    static View wrap(View card, boolean perch, InkSheet sheet) {
        float d = card.getResources().getDisplayMetrics().density;
        FrameLayout box = new FrameLayout(card.getContext());
        int side = Math.round(18 * d);
        android.graphics.Bitmap picture = null;
        if (perch) {
            try { picture = TilcayoRun.picture(card.getContext(), "classic"); } catch (Throwable ignored) { }
        }
        int wide = Math.round(92 * d), tall = picture == null ? 0 : Math.round(wide * picture.getHeight() / (float) picture.getWidth());
        int above = picture == null ? side : tall - Math.round(8 * d);
        box.setPadding(side, above, side, side);
        box.setClipToPadding(false);
        box.setClipChildren(false);
        box.addView(card, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (picture != null) {
            ImageView cat = new ImageView(card.getContext());
            cat.setImageBitmap(picture);
            cat.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(wide, tall, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            at.topMargin = -above;
            box.addView(cat, at);
            cat.setAlpha(0f);
            sheet.cat = cat;
        }
        return box;
    }

    void rain(FrameLayout root) {
        rain = new Rain(root.getContext());
        root.setClipChildren(false);
        root.addView(rain, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void landed() {
        flight = 0;
        wide.x = wide.to = 1f;
        wide.v = 0f;
        level.snap();
        fade(1f);
        card.setTranslationY(y.x * d);
        if (rain != null) rain.setVisibility(View.GONE);
        card.invalidate();
    }

    void touch(float rawX, float rawY, boolean down, boolean up) {
        if (centered || out || !Motion.enabled(card.getContext()) || card.getWidth() <= 0) return;
        int[] at = new int[2];
        card.getLocationOnScreen(at);
        if (up) {
            aim.to = .5f;
            lift.to = 0f;
        } else {
            aim.to = Ink.clamp((rawX - at[0]) / card.getWidth(), .12f, .88f);
            float near = 1f - Ink.clamp((rawY - at[1]) / Math.max(1f, card.getHeight()), 0f, 1f);
            lift.to = Ink.mix(7f, 24f, near);
            if (down) lift.v += Ink.mix(60f, 190f, near);
        }
        if (flight == 0) loop.wake();
    }

    void enter() {
        time = 0;
        out = false;
        if (!Motion.enabled(card.getContext())) {
            card.setTranslationY(0f);
            fade(1f);
            if (cat != null) cat.setAlpha(1f);
            return;
        }
        if (centered) {
            w.x = .12f;
            h.x = .16f;
            hop.x = -130f;
            fade(0f);
        } else if (rain != null) {
            y.x = y.to = 0f;
            y.v = 0f;
            bulge.x = REST;
            flight = 1;
            dropY = -14f;
            dropV = 480f;
            wide.x = 0f;
            wide.v = 0f;
            draining = false;
            fade(0f);
            rain.setVisibility(View.VISIBLE);
        } else {
            y.x = 900f;
            bulge.x = -10f;
        }
        card.setAlpha(1f);
        if (!centered && rain == null) card.setTranslationY(card.getResources().getDisplayMetrics().heightPixels);
        card.post(() -> {
            if (!centered && rain == null) {
                y.x = card.getHeight() / d + 40f;
                card.setTranslationY(y.x * d);
            }
            loop.wake();
        });
    }

    void pull(float rawX, float distance) {
        if (flight != 0) landed();
        int[] at = new int[2];
        card.getLocationOnScreen(at);
        long now = android.os.SystemClock.uptimeMillis();
        float before = y.x, dt = Math.max(.008f, Math.min(.05f, (now - moved) / 1000f));
        moved = now;
        held = true;
        aim.to = Ink.clamp((rawX - at[0]) / Math.max(1f, card.getWidth()), .12f, .88f);
        y.x = distance > 0 ? distance / d : distance / d * .22f;
        y.v = y.v * .5f + (y.x - before) / dt * .5f;
        card.setTranslationY(y.x * d);
        loop.wake();
    }

    void back() {
        held = false;
        y.to = 0f;
        y.v *= .4f;
        bulge.v = -160f;
        aim.to = .5f;
        lift.to = 0f;
        loop.wake();
    }

    void leave(Runnable done) {
        held = false;
        if (!Motion.enabled(card.getContext())) { done.run(); return; }
        if (flight == 1 || flight == 2) {
            flight = 0;
            rain.setVisibility(View.GONE);
            done.run();
            return;
        }
        if (flight == 3) {
            brewing = false;
            draining = true;
            end = done;
            loop.wake();
            return;
        }
        out = true;
        end = done;
        time = 0;
        if (centered) {
            w.to = .12f;
            h.to = .16f;
            w.c = 26f;
            h.c = 24f;
        } else {
            y.to = card.getHeight() / d + 90f;
            y.c = 19f;
        }
        loop.wake();
    }

    void stop() {
        loop.stop();
        end = null;
    }

    private final java.util.WeakHashMap<View, Float> clear = new java.util.WeakHashMap<>();
    private float shown = 1f;

    private void fade(float amount) {
        if (!(card instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) card;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            Float own = clear.get(child);
            if (own == null || shown >= 1f) clear.put(child, own = child.getAlpha());
            child.setAlpha(own * amount);
        }
        shown = amount;
    }

    boolean blind() { return !centered && flight != 0 && shown < .5f && !brewing; }

    void brew() {
        if (rain == null || !Motion.enabled(card.getContext())) return;
        brewing = true;
        brewed = 0f;
    }

    void ready() {
        if (!brewing) return;
        brewing = false;
        time = 0f;
        bulge.v += 240f;
        aim.to = .5f;
        lift.to = 0f;
        loop.wake();
    }

    boolean soar(float goalPx, Runnable landing) {
        if (centered || rain == null || out || !Motion.enabled(card.getContext())) return false;
        if (flight != 0) landed();
        int[] at = new int[2];
        rain.getLocationOnScreen(at);
        goal = (goalPx - at[1]) / d;
        land = landing;
        out = true;
        flight = 4;
        time = 0f;
        hub = (card.getTop() + card.getTranslationY() + (rain.getHeight() - card.getTop()) * .44f) / d;
        wide.x = 0f;
        wide.v = 0f;
        wide.to = 1f;
        wide.k = 175f;
        wide.c = 21f;
        rain.setVisibility(View.VISIBLE);
        loop.wake();
        return true;
    }

    private boolean gather(float dt) {
        if (flight == 4) {
            wide.step(dt);
            fade(Ink.clamp(1f - time / .09f, 0f, 1f));
            if (wide.x > .93f) {
                flight = 5;
                time = 0f;
                dropY = hub;
            }
        } else {
            float p = Ink.clamp(time / .31f, 0f, 1f), before = dropY;
            dropY = Ink.mix(hub, goal, p * p * (3f - 2f * p));
            dropV = (dropY - before) / Math.max(.001f, dt);
            if (p >= 1f) {
                flight = 6;
                rain.setVisibility(View.GONE);
                Runnable done = land;
                land = null;
                if (done != null) done.run();
                return false;
            }
        }
        card.invalidate();
        rain.invalidate();
        return card.isAttachedToWindow();
    }

    private float full() { return Math.max(60f, (rain.getHeight() - card.getTop()) / d - REST); }

    private void finish() {
        Runnable done = end;
        end = null;
        if (done != null) done.run();
    }

    private boolean step(float dt) {
        time += dt;
        boolean busy;
        if (centered) {
            w.step(dt);
            h.step(dt);
            if (!out && time > .34f) hop.step(dt);
            if (hop.x > 0f && hop.v > 60f) { h.v -= .55f; hop.v *= -.28f; hop.x = 0f; }
            fade(Ink.clamp((w.x - .8f) / .18f, 0f, 1f));
            if (cat != null) {
                cat.setAlpha(out ? Ink.clamp((w.x - .7f) / .2f, 0f, 1f) : Ink.clamp((time - .34f) * 9f, 0f, 1f));
                cat.setTranslationY((hop.x - (h.x - 1f) * card.getHeight() / d / 2f) * d);
            }
            if (out && time > .24f) { card.setAlpha(0f); finish(); return false; }
            busy = !w.still(.002f) || !h.still(.002f) || time < .4f || !hop.still(.3f);
            if (!busy) { w.snap(); h.snap(); hop.snap(); }
        } else if (flight >= 4) {
            return gather(dt);
        } else if (flight != 0) {
            return fly(dt);
        } else {
            if (!held) y.step(dt);
            else y.v *= .86f;
            bulge.step(dt);
            aim.step(dt);
            lift.step(dt);
            leaning.step(dt);
            card.setTranslationY(y.x * d);
            if (out && y.x > card.getHeight() / d + 34f) { finish(); return false; }
            busy = !leaning.still(.0012f) || held || out || !y.still(.2f) || !bulge.still(.1f) || !aim.still(.002f) || !lift.still(.1f);
            if (!busy) { y.snap(); bulge.snap(); aim.snap(); lift.snap(); card.setTranslationY(0f); }
        }
        card.invalidate();
        return busy && card.isAttachedToWindow();
    }

    private boolean fly(float dt) {
        float floor = rain.getHeight() / d - 74f;
        if (rain.getHeight() <= 0) return card.isAttachedToWindow();
        if (flight == 1) {
            dropY += dropV * dt;
            dropV = Math.max(300f, dropV - 900f * dt);
            if (dropY > 26f) { flight = 2; dropV = 620f; time = 0f; }
        } else if (flight == 2) {
            dropV += 29000f * dt;
            dropY += dropV * dt;
            if (dropY >= floor) {
                dropY = floor;
                flight = 3;
                time = 0f;
                wide.x = 0f;
                wide.to = 1f;
                wide.v = 2.2f;
                level.x = rain.getHeight() / d - dropY + 24f;
                level.v = -300f;
                bulge.x = REST + 34f;
                bulge.v = 0f;
                aim.x = aim.to;
            }
        } else {
            wide.step(dt);
            float whole = full();
            if (draining) {
                level.to = -80f;
                level.k = 120f;
                level.c = 19f;
            } else if (brewing) {
                brewed += dt;
                level.to = 88f + rain.getHeight() / d * .34f * (1f - (float) Math.exp(-brewed / 3.4f));
                level.k = 70f;
                level.c = 14f;
                aim.to = .5f + .27f * (float) Math.sin(brewed * 2.1f);
                lift.to = 9f + 6f * (float) Math.sin(brewed * 3.1f);
                time = 0f;
            } else {
                level.to = whole;
                level.k = 150f;
                level.c = 17f;
            }
            level.step(dt);
            bulge.step(dt);
            aim.step(dt);
            lift.step(dt);
            if (draining) {
                fade(Math.min(shown, Ink.clamp(level.x / whole, 0f, 1f)));
                if (level.x < -36f) {
                    flight = 0;
                    rain.setVisibility(View.GONE);
                    fade(0f);
                    finish();
                    return false;
                }
            } else fade(brewing ? 0f : Ink.clamp((Math.min(wide.x, level.x / whole) - .74f) / .2f, 0f, 1f));
            card.setTranslationY(Math.max(0f, 1f - level.x / whole) * 60f * d);
            if (!brewing && !draining && (wide.still(.004f) && level.still(.5f) || time > 1.2f)) {
                landed();
                return !bulge.still(.1f) || !lift.still(.1f) || !aim.still(.002f);
            }
        }
        rain.invalidate();
        return card.isAttachedToWindow();
    }

    private final Ink.Spring leaning = new Ink.Spring(0f, 46f, 5.2f);

    @Override public boolean seen() { return card.isAttachedToWindow() && card.isShown() && card.getWidth() > 0; }

    @Override public void lean(float x, float kick) {
        leaning.to = x * .19f;
        if (kick != 0f) lift.v -= kick * 150f;
        loop.wake();
    }

    @Override public boolean drip() { return false; }

    private float swell() { return bulge.x + lift.x; }

    private final class Rain extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Rain(android.content.Context context) {
            super(context);
            paint.setColor(Ink.body());
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            if (flight == 0) return;
            float cx = getWidth() / 2f;
            if (flight == 4) {
                float a = Ink.clamp(wide.x, 0f, 1.05f), from = card.getTop() + card.getTranslationY() + REST * d;
                float half = Ink.mix(card.getWidth() / 2f, 23f * d, a), up = Ink.mix(from, (hub - 32f) * d, a), bottom = Ink.mix(getHeight() + 40f * d, (hub + 32f) * d, Math.min(1f, a * 1.12f));
                float shoulder = Math.min(Ink.mix(SHOULDER, 32f, Ink.clamp(a, 0f, 1f)) * d, (bottom - up) * .5f);
                Ink.blob(path, cx - half, up, cx + half, bottom, shoulder, swell() * d * Math.max(0f, 1f - a), cx, Math.min(half, Ink.mix(1f, 23f * d, Ink.clamp(a * 1.4f, 0f, 1f))));
                canvas.drawPath(path, paint);
                return;
            }
            if (flight == 5) {
                float stretch = Ink.clamp(Math.abs(dropV) / 5200f, 0f, .55f), rx = 23f * (1f - stretch * .45f) * d, ry = 31f * (1f + stretch) * d;
                canvas.drawOval(cx - rx, dropY * d - ry, cx + rx, dropY * d + ry, paint);
                return;
            }
            if (flight == 6) return;
            if (flight == 1) {
                float far = Ink.clamp((dropY + 10f) / 40f, 0f, 1f);
                Ink.neck(path, cx, -2f * d, Ink.mix(24f, 44f, far) * d, Ink.mix(20f, 9f, far * far) * d, dropY * d, 21f * d, 23f * d);
                canvas.drawPath(path, paint);
                return;
            }
            if (flight == 2) {
                float stretch = Ink.clamp(dropV / 9000f, 0f, .5f), scar = 16f * (float) Math.exp(-time * 16f) * (float) Math.cos(time * 40f);
                if (Math.abs(scar) > .5f) {
                    path.reset();
                    path.moveTo(cx - 36f * d, 0f);
                    path.cubicTo(cx - 14f * d, 0f, cx - 8f * d, scar * d, cx, scar * d);
                    path.cubicTo(cx + 8f * d, scar * d, cx + 14f * d, 0f, cx + 36f * d, 0f);
                    path.close();
                    canvas.drawPath(path, paint);
                }
                float rx = 21f * (1f - stretch * .5f) * d, ry = 22f * (1f + stretch) * d;
                canvas.drawOval(cx - rx, dropY * d - ry, cx + rx, dropY * d + ry, paint);
                return;
            }
            float high = getHeight();
            float a = Math.max(0f, wide.x), b = Ink.clamp(a, 0f, 1f), cardWide = card.getWidth(), left = card.getLeft();
            float half = Ink.mix(24f * d, cardWide / 2f, a), up = high - level.x * d;
            float middle = Ink.mix(cx, left + cardWide / 2f, a), bottom = Ink.mix((dropY + 24f) * d, high + 40f * d, Ink.clamp(a * 2.4f, 0f, 1f));
            float shoulder = Math.min(Ink.mix(24f, SHOULDER, Ink.clamp(b, 0f, 1f)) * d * (1f + 1.6f * Math.max(0f, 1f - a)), Math.max(8f * d, (bottom - up) * .5f));
            float round = Math.min(half, Ink.mix(24f * d, 1f, Ink.clamp(a * 1.5f - .4f, 0f, 1f)));
            Ink.blob(path, middle - half, up, middle + half, bottom, shoulder, swell() * d * Ink.clamp(b, 0f, 1f), Ink.mix(middle, left + cardWide * aim.x, a), round);
            canvas.drawPath(path, paint);
        }
    }

    private abstract static class Shape extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();

        Shape() { paint.setColor(Ink.body()); }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private final class Dome extends Shape {
        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty() || flight != 0) return;
            float swell = swell() + Ink.clamp(-y.v * .035f, -52f, 62f);
            Ink.dome(path, b.width(), b.height() + 1200f * d, REST * d, SHOULDER * d, swell * d, b.width() * Ink.clamp(aim.x + leaning.x, .1f, .9f));
            canvas.drawPath(path, paint);
        }
    }

    private final class Drop extends Shape {
        private final float[] radii = new float[8];

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float ww = Math.max(44f * d, b.width() * w.x), hh = Math.max(44f * d, b.height() * h.x);
            float cx = b.exactCenterX(), cy = b.exactCenterY(), most = Math.min(ww, hh) / 2f;
            float small = Math.min(30f * d, most), big = Math.min(Math.min(56f * d, b.height() * .32f), most);
            radii[0] = radii[1] = radii[2] = radii[3] = small;
            radii[4] = radii[5] = radii[6] = radii[7] = big;
            path.reset();
            path.addRoundRect(cx - ww / 2f, cy - hh / 2f, cx + ww / 2f, cy + hh / 2f, radii, Path.Direction.CW);
            canvas.drawPath(path, paint);
        }
    }
}
