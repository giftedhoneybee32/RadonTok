package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;

class Face extends GradientDrawable {
    static final int SURFACE = 0, CONTROL = 1, FLAT = 2;

    final int role;
    float top, bottom;
    private int colour;
    private boolean pressed;
    private final RectF box = new RectF();

    Face(int role, int colour, float top, float bottom) {
        this.role = role;
        this.top = top;
        this.bottom = bottom;
        setColor(colour);
        setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
    }

    static Face surface(int colour, float top, float bottom) {
        return new Face(SURFACE, colour, top, bottom);
    }

    static Face control(int colour, float radius) {
        return new Face(CONTROL, colour, radius, radius);
    }

    static Face of(int role, int colour, float[] radii) {
        Face face = new Face(role, colour, radii[0], radii[4]);
        face.setCornerRadii(radii);
        return face;
    }

    @Override public void setColor(int argb) {
        colour = argb;
        super.setColor(argb);
    }

    private float[] corners;

    @Override public void setCornerRadii(float[] radii) {
        corners = radii == null ? null : radii.clone();
        if (radii != null && radii.length == 8) {
            top = radii[0];
            bottom = radii[4];
        }
        super.setCornerRadii(radii);
    }

    @Override public void setCornerRadius(float radius) {
        corners = null;
        top = bottom = radius;
        super.setCornerRadius(radius);
    }

    @Override public ConstantState getConstantState() {
        return new State(role, colour, top, bottom, corners);
    }

    @Override public android.graphics.drawable.Drawable mutate() {
        return this;
    }

    private static final class State extends ConstantState {
        final int role, colour;
        final float top, bottom;
        final float[] corners;

        State(int role, int colour, float top, float bottom, float[] corners) {
            this.role = role;
            this.colour = colour;
            this.top = top;
            this.bottom = bottom;
            this.corners = corners == null ? null : corners.clone();
        }

        @Override public android.graphics.drawable.Drawable newDrawable() {
            Face face = new Face(role, colour, top, bottom);
            if (corners != null) face.setCornerRadii(corners);
            return face;
        }

        @Override public android.graphics.drawable.Drawable newDrawable(android.content.res.Resources resources) {
            return newDrawable();
        }

        @Override public int getChangingConfigurations() {
            return 0;
        }
    }

    int colour() {
        return colour;
    }

    @Override public boolean isStateful() {
        return true;
    }

    @Override protected boolean onStateChange(int[] state) {
        boolean now = false;
        for (int s : state) if (s == android.R.attr.state_pressed) { now = true; break; }
        boolean changed = super.onStateChange(state);
        if (now != pressed) { pressed = now; invalidateSelf(); return true; }
        return changed;
    }

    @Override public void draw(Canvas canvas) {
        if (Design.frosted() && Color.alpha(colour) > 0) {
            Rect bounds = getBounds();
            box.set(bounds);
            float unit = density();
            float t = top, b = bottom;
            if (Design.glass()) {
                if (role == CONTROL) t = b = box.height() / 2f;
            } else {
                float most = (role == CONTROL ? 4f : 8f) * unit;
                if (t > 0) t = Math.min(t, most);
                if (b > 0) b = Math.min(b, most);
            }
            int open = role == SURFACE ? (top == 0f ? 1 : bottom == 0f ? 2 : 0) : 0;
            paint(canvas, box, t, b, colour, role == FLAT, pressed, unit, open);
            return;
        }
        super.draw(canvas);
    }

    private float density() {
        Callback callback = getCallback();
        for (int i = 0; i < 4 && callback != null; i++) {
            if (callback instanceof android.view.View)
                return ((android.view.View) callback).getResources().getDisplayMetrics().density;
            callback = callback instanceof android.graphics.drawable.Drawable ? ((android.graphics.drawable.Drawable) callback).getCallback() : null;
        }
        return android.content.res.Resources.getSystem().getDisplayMetrics().density;
    }

    static final class Bar extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint();

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            boolean dark = Themes.isDark();
            paint.setColor(dark ? 0x08FFFFFF : 0x99FFFFFF);
            canvas.drawRect(b, paint);
            paint.setColor(dark ? 0x17FFFFFF : 0x14000000);
            float line = Math.max(1f, android.content.res.Resources.getSystem().getDisplayMetrics().density * .75f);
            canvas.drawRect(b.left, b.bottom - line, b.right, b.bottom, paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static final class Hug extends android.graphics.drawable.Drawable {
        private final java.lang.ref.WeakReference<android.view.View> host;
        private final java.lang.ref.WeakReference<android.view.View>[] parts;
        private final int colour;
        private final RectF box = new RectF();

        @SuppressWarnings("unchecked")
        Hug(android.view.View host, int colour, android.view.View... parts) {
            this.host = new java.lang.ref.WeakReference<>(host);
            this.colour = colour;
            this.parts = new java.lang.ref.WeakReference[parts.length];
            for (int i = 0; i < parts.length; i++) this.parts[i] = new java.lang.ref.WeakReference<>(parts[i]);
        }

        private static float textRight(android.view.View view, android.view.View host) {
            if (view == null || !view.isShown()) return 0f;
            float width = view.getWidth();
            android.view.View shown = view;
            if (view instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    if (group.getChildAt(i).getVisibility() == android.view.View.VISIBLE) { shown = group.getChildAt(i); break; }
                }
            }
            if (shown instanceof android.widget.TextView) {
                android.widget.TextView text = (android.widget.TextView) shown;
                CharSequence words = text.getText();
                width = text.getCompoundPaddingLeft() + (words == null ? 0f : text.getPaint().measureText(words, 0, words.length()))
                        + text.getCompoundPaddingRight();
            }
            float x = 0f;
            for (android.view.View step = shown; step != null && step != host; ) {
                x += step.getLeft() + step.getTranslationX();
                Object parent = step.getParent();
                step = parent instanceof android.view.View ? (android.view.View) parent : null;
            }
            return x + width;
        }

        @Override public void draw(Canvas canvas) {
            android.view.View view = host.get();
            if (view == null) return;
            Rect b = getBounds();
            float unit = view.getResources().getDisplayMetrics().density;
            float right = 0f;
            for (java.lang.ref.WeakReference<android.view.View> part : parts) right = Math.max(right, textRight(part.get(), view));
            right = right <= 0f ? b.right : Math.min(b.right, b.left + right + 16f * unit);
            box.set(b.left, b.top + 2f * unit, right, b.bottom - 2f * unit);
            paint(canvas, box, box.height() / 2f, box.height() / 2f, colour, false, false, unit);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static final class Separator extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint();
        private final int inset;

        Separator(int inset) {
            this.inset = inset;
        }

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            paint.setColor(Themes.isDark() ? 0x1AFFFFFF : 0x1F000000);
            float line = Math.max(1f, android.content.res.Resources.getSystem().getDisplayMetrics().density * .5f);
            canvas.drawRect(b.left + inset, b.bottom - line, b.right, b.bottom, paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static final class Unread extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float unit = android.content.res.Resources.getSystem().getDisplayMetrics().density;
            paint.setColor(Themes.isDark() ? 0x0BFFFFFF : 0x08000000);
            canvas.drawRect(b, paint);
            paint.setColor(Accent.colour() | 0xFF000000);
            float tall = Math.min(b.height() * .4f, 18f * unit);
            canvas.drawRoundRect(b.left + 2f * unit, b.exactCenterY() - tall / 2f, b.left + 5f * unit, b.exactCenterY() + tall / 2f, 1.5f * unit, 1.5f * unit, paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static final class Underline extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        @Override public void draw(Canvas canvas) {
            Rect b = getBounds();
            float unit = android.content.res.Resources.getSystem().getDisplayMetrics().density;
            paint.setColor(Accent.colour() | 0xFF000000);
            float half = 8f * unit;
            canvas.drawRoundRect(b.exactCenterX() - half, b.bottom - 3f * unit, b.exactCenterX() + half, b.bottom, 1.5f * unit, 1.5f * unit, paint);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    private static final Paint FILL = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint LINE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path SHAPE = new Path();
    private static final float[] RADII = new float[8];
    private static final RectF EDGE = new RectF();

    static boolean tinted(int colour) {
        float[] hsv = new float[3];
        Color.colorToHSV(colour, hsv);
        return hsv[1] > 0.28f && hsv[2] > 0.25f;
    }

    static void paint(Canvas canvas, RectF box, float top, float bottom, int colour, boolean flat, boolean pressed, float unit) {
        paint(canvas, box, top, bottom, colour, flat, pressed, unit, 0);
    }

    private static final RectF OUTER = new RectF();

    static void paint(Canvas canvas, RectF box, float top, float bottom, int colour, boolean flat, boolean pressed, float unit, int open) {
        if (box.width() <= 0 || box.height() <= 0) return;
        if (open > 0) {
            int saved = canvas.save();
            canvas.clipRect(box);
            float reach = Math.max(top, bottom) + unit * 4f;
            OUTER.set(box.left, open == 1 ? box.top - reach : box.top, box.right, open == 2 ? box.bottom + reach : box.bottom);
            paint(canvas, OUTER, open == 1 ? 0f : top, open == 2 ? 0f : bottom, colour, flat, pressed, unit, -1);
            canvas.restoreToCount(saved);
            return;
        }
        top = Math.min(top, box.height() / 2f);
        bottom = Math.min(bottom, box.height() / 2f);
        RADII[0] = RADII[1] = RADII[2] = RADII[3] = top;
        RADII[4] = RADII[5] = RADII[6] = RADII[7] = bottom;
        SHAPE.rewind();
        SHAPE.addRoundRect(box, RADII, Path.Direction.CW);
        boolean dark = Themes.isDark();
        boolean accent = tinted(colour);
        FILL.setStyle(Paint.Style.FILL);
        FILL.setShader(null);
        LINE.setStyle(Paint.Style.STROKE);
        LINE.setShader(null);
        if (Design.glass()) {
            int base = accent ? (colour & 0xFFFFFF) | (dark ? 0xA6000000 : 0xB3000000)
                    : dark ? 0x1CFFFFFF : 0xA6FFFFFF;
            FILL.setColor(base);
            canvas.drawPath(SHAPE, FILL);
            if (flat) {
                if (pressed) {
                    FILL.setColor(dark ? 0x1FFFFFFF : 0x14000000);
                    canvas.drawPath(SHAPE, FILL);
                }
                return;
            }
            FILL.setShader(new LinearGradient(0, box.top, 0, box.bottom,
                    new int[]{dark ? 0x24FFFFFF : 0x40FFFFFF, 0x00FFFFFF, dark ? 0x0AFFFFFF : 0x14FFFFFF},
                    new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(SHAPE, FILL);
            FILL.setShader(null);
            if (pressed) {
                FILL.setColor(dark ? 0x1FFFFFFF : 0x14000000);
                canvas.drawPath(SHAPE, FILL);
            }
            float in = unit * 0.5f;
            EDGE.set(box.left + in, box.top + in, box.right - in, box.bottom - in);
            LINE.setStrokeWidth(Math.max(1f, unit));
            LINE.setShader(new LinearGradient(EDGE.left, EDGE.top, EDGE.right * .35f + EDGE.left * .65f, EDGE.bottom,
                    new int[]{dark ? 0x8CFFFFFF : 0xE6FFFFFF, dark ? 0x1AFFFFFF : 0x33FFFFFF, dark ? 0x40FFFFFF : 0x80FFFFFF},
                    new float[]{0f, .55f, 1f}, Shader.TileMode.MIRROR));
            RADII[0] = RADII[1] = RADII[2] = RADII[3] = Math.max(0, top - in);
            RADII[4] = RADII[5] = RADII[6] = RADII[7] = Math.max(0, bottom - in);
            SHAPE.rewind();
            SHAPE.addRoundRect(EDGE, RADII, Path.Direction.CW);
            canvas.drawPath(SHAPE, LINE);
            LINE.setShader(null);
            if (!dark) {
                LINE.setStrokeWidth(Math.max(1f, unit * .6f));
                LINE.setColor(0x14000000);
                RADII[0] = RADII[1] = RADII[2] = RADII[3] = top;
                RADII[4] = RADII[5] = RADII[6] = RADII[7] = bottom;
                SHAPE.rewind();
                SHAPE.addRoundRect(box, RADII, Path.Direction.CW);
                canvas.drawPath(SHAPE, LINE);
            }
            return;
        }
        int base = accent ? (colour | 0xFF000000) : dark ? 0x10FFFFFF : 0xB3FFFFFF;
        FILL.setColor(base);
        canvas.drawPath(SHAPE, FILL);
        if (pressed) {
            FILL.setColor(dark ? 0x0FFFFFFF : 0x0A000000);
            canvas.drawPath(SHAPE, FILL);
        }
        if (!flat) {
            float in = Math.max(1f, unit) / 2f;
            EDGE.set(box.left + in, box.top + in, box.right - in, box.bottom - in);
            LINE.setStrokeWidth(Math.max(1f, unit));
            LINE.setShader(new LinearGradient(0, EDGE.top, 0, EDGE.bottom,
                    new int[]{accent ? 0x33FFFFFF : dark ? 0x1FFFFFFF : 0x14000000, accent ? 0x26000000 : dark ? 0x12FFFFFF : 0x24000000},
                    null, Shader.TileMode.CLAMP));
            RADII[0] = RADII[1] = RADII[2] = RADII[3] = Math.max(0, top - in);
            RADII[4] = RADII[5] = RADII[6] = RADII[7] = Math.max(0, bottom - in);
            SHAPE.rewind();
            SHAPE.addRoundRect(EDGE, RADII, Path.Direction.CW);
            canvas.drawPath(SHAPE, LINE);
            LINE.setShader(null);
        }
    }
}
