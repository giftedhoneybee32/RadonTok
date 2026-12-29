package cat.narezany.margyt;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;

final class InkLoad {

    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();

    static {
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private InkLoad() {}

    private static double reach(double a, double t) {
        return 1 + .075 * Math.sin(2 * a + 2.3 * t) + .05 * Math.sin(3 * a - 1.9 * t);
    }

    static void draw(Canvas canvas, int width, int height, int colour, int fill) {
        double t = SystemClock.uptimeMillis() / 1000.0;
        float size = Math.min(width, height), cx = width / 2f, cy = height / 2f, r = size * .36f;
        path.rewind();
        for (int i = 0; i < 72; i++) {
            double a = Math.PI * 2 * i / 72;
            float far = (float) (r * reach(a, t)), x = cx + far * (float) Math.cos(a), y = cy + far * (float) Math.sin(a);
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawPath(path, paint);
        double head = (t * 4.6) % (Math.PI * 2) + .9 * Math.sin(t * 2.3), length = 2.5 + 1.35 * Math.sin(t * 2.3 + 1.2);
        int steps = Math.max(2, (int) Math.ceil(length / .08));
        path.rewind();
        for (int i = 0; i <= steps; i++) {
            double a = head - length + length * i / steps;
            float far = (float) (r * reach(a, t)), x = cx + far * (float) Math.cos(a), y = cy + far * (float) Math.sin(a);
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, size * .105f));
        paint.setColor(colour | 0xFF000000);
        canvas.drawPath(path, paint);
    }
}
