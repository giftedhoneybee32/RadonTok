package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

final class Envelope extends View {
    private static final int PAPER = 0xFFF6EFE1, PAPER_EDGE = 0xFFD9CDB4, INK = 0xFF2E2A33, FLAP = 0xFFE5D9BF, WAX = 0xFFB02A2A;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pix = new Paint();
    private final Typeface hand;
    private final Bitmap stamp;
    private final String date, title, from;
    private final Path path = new Path();

    Envelope(Context c, Typeface hand, Bitmap stamp, String date, String title, String from) {
        super(c);
        this.hand = hand;
        this.stamp = stamp;
        this.date = date;
        this.title = title;
        this.from = from;
        pix.setFilterBitmap(false);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
        float r = 4 * d;
        RectF body = new RectF(d, d, w - d, h - 2 * d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x22000000);
        c.drawRoundRect(body.left, body.top + 2 * d, body.right, body.bottom + 2 * d, r, r, p);
        p.setColor(PAPER);
        c.drawRoundRect(body, r, r, p);
        p.setColor(FLAP);
        path.reset();
        path.moveTo(body.left + r, body.top);
        path.lineTo(body.right - r, body.top);
        path.lineTo(w * 0.5f, body.top + body.height() * 0.55f);
        path.close();
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(PAPER_EDGE);
        c.drawLine(body.left, body.bottom, w * 0.5f - body.height() * 0.1f, body.top + body.height() * 0.5f, p);
        c.drawLine(body.right, body.bottom, w * 0.5f + body.height() * 0.1f, body.top + body.height() * 0.5f, p);
        c.drawPath(path, p);
        c.drawRoundRect(body, r, r, p);
        float sx = w * 0.5f, sy = body.top + body.height() * 0.55f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(WAX);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            c.drawCircle(sx + (float) Math.cos(a) * 9 * d, sy + (float) Math.sin(a) * 9 * d, 4.5f * d, p);
        }
        c.drawCircle(sx, sy, 11 * d, p);
        p.setColor(0xFF8E1F1F);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        c.drawCircle(sx, sy, 7.5f * d, p);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(11 * d);
        p.setColor(0xFFE9B9A8);
        c.drawText("Н", sx, sy + 4 * d, p);
        float sw = 34 * d, sh = 40 * d, stx = body.right - sw - 10 * d, sty = body.top + 10 * d;
        p.setColor(0xFFFFFFFF);
        c.drawRect(stx, sty, stx + sw, sty + sh, p);
        p.setColor(0xFFE8F4EE);
        c.drawRect(stx + 3 * d, sty + 3 * d, stx + sw - 3 * d, sty + sh - 3 * d, p);
        p.setColor(PAPER);
        for (float x = stx; x <= stx + sw; x += 4 * d) {
            c.drawCircle(x, sty, 1.3f * d, p);
            c.drawCircle(x, sty + sh, 1.3f * d, p);
        }
        for (float y = sty; y <= sty + sh; y += 4 * d) {
            c.drawCircle(stx, y, 1.3f * d, p);
            c.drawCircle(stx + sw, y, 1.3f * d, p);
        }
        if (stamp != null) {
            float cw = sw - 10 * d, ch = cw * stamp.getHeight() / stamp.getWidth();
            c.drawBitmap(stamp, null, new RectF(stx + 5 * d, sty + sh - ch - 6 * d, stx + 5 * d + cw, sty + sh - 6 * d), pix);
        }
        p.setTextSize(6.5f * d);
        p.setTypeface(Typeface.MONOSPACE);
        p.setColor(0xFF5C8C7A);
        c.drawText(date, stx + sw * 0.5f, sty + 10 * d, p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(hand);
        p.setColor(INK);
        p.setTextSize(20 * d);
        c.drawText(title, body.left + 16 * d, body.bottom - 30 * d, p);
        p.setTextSize(15 * d);
        p.setColor(0xCC2E2A33);
        c.drawText(from, body.left + 18 * d, body.bottom - 12 * d, p);
    }
}
