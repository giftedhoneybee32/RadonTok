package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

final class InkGift extends Drawable {

    private final Presents.One one;
    private final int light, deep;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private Drawable mark;

    InkGift(Presents.One one, Presents.Kind kind) {
        this.one = one;
        Presents.Look backdrop = one == null ? null : Presents.backdrop(one.backdrop), pattern = one == null ? null : Presents.pattern(one.pattern);
        int tint = GiftSheets.tint(kind, Ink.rim());
        light = backdrop != null ? backdrop.top : Expressive.mix(tint, 0xFFFFFFFF, .22f);
        deep = backdrop != null ? backdrop.bottom : Expressive.mix(tint, 0xFF000000, .16f);
        if (pattern != null) mark = SettingsGlyph.make(pattern.id, NavBar.bright(deep) > .5f ? 0xFF000000 : 0xFFFFFFFF);
    }

    static FrameLayout drop(Context c, Presents.One one, Presents.Kind kind, int wide, int tall, int picture) {
        float d = c.getResources().getDisplayMetrics().density;
        FrameLayout drop = new FrameLayout(c);
        drop.setBackground(new InkGift(one, kind));
        ImageView art = new ImageView(c);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (kind != null && kind.picture() != null) Covers.into(art, kind.picture());
        else art.setImageDrawable(Ink.glyph(c, "redeem_fill", Ink.BLACK));
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(Math.round(picture * d), Math.round(picture * d), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        at.bottomMargin = Math.round(tall * .1f * d);
        drop.addView(art, at);
        LinearLayout.LayoutParams where = new LinearLayout.LayoutParams(Math.round(wide * d), Math.round(tall * d));
        where.gravity = Gravity.CENTER_HORIZONTAL;
        drop.setLayoutParams(where);
        return drop;
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        Ink.tear(path, b.exactCenterX(), b.top, b.width(), b.height());
        paint.setShader(new RadialGradient(b.exactCenterX(), b.top + b.height() * .5f, Math.max(1f, b.height() * .62f), light, deep, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);
        paint.setShader(null);
        if (mark == null) return;
        int saved = canvas.save();
        canvas.clipPath(path);
        float cx = b.exactCenterX(), cy = b.top + b.height() * .58f, unit = Math.min(b.width(), b.height());
        int[] rings = {7, 11};
        float[] radius = {unit * .36f, unit * .52f}, size = {unit * .10f, unit * .08f};
        for (int ring = 0; ring < rings.length; ring++) {
            for (int i = 0; i < rings[ring]; i++) {
                double angle = 2 * Math.PI * i / rings[ring] + ring * .3 - Math.PI / 2;
                float x = cx + (float) Math.cos(angle) * radius[ring], y = cy + (float) Math.sin(angle) * radius[ring];
                int half = Math.round(size[ring] / 2);
                mark.setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
                mark.setAlpha(ring == 0 ? 80 : 55);
                mark.draw(canvas);
            }
        }
        canvas.restoreToCount(saved);
    }

    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
