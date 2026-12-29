package cat.narezany.margyt;

import android.graphics.Path;

final class InkGoo {

    private static final int MOST = 40;
    private final float[] x = new float[MOST], y = new float[MOST], w = new float[MOST], h = new float[MOST], r = new float[MOST], k = new float[MOST];
    private int n, points;
    private float[] field = new float[0], px = new float[256], py = new float[256];
    private int[] next = new int[0], starts = new int[256], loops = new int[32];
    private int many;

    void clear() { n = 0; }

    void box(float cx, float cy, float halfW, float halfH, float round, float melt) {
        if (n >= MOST || halfW < 1f || halfH < 1f) return;
        x[n] = cx;
        y[n] = cy;
        w[n] = halfW;
        h[n] = halfH;
        r[n] = Math.min(round, Math.min(halfW, halfH));
        k[n++] = melt;
    }

    void ball(float cx, float cy, float round, float melt) { box(cx, cy, round, round, round, melt); }

    private float at(float px, float py) {
        float d = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float qx = Math.abs(px - x[i]) - w[i] + r[i], qy = Math.abs(py - y[i]) - h[i] + r[i], e;
            if (qx <= 0f || qy <= 0f) e = Math.max(qx, qy) - r[i];
            else e = (float) Math.sqrt(qx * qx + qy * qy) - r[i];
            if (i == 0) { d = e; continue; }
            float s = k[i], m = Math.max(s - Math.abs(d - e), 0f);
            d = Math.min(d, e);
            if (s > 0f) d -= m * m / s * .25f;
        }
        return d;
    }

    boolean trace(Path out, float cell) {
        out.reset();
        points = many = 0;
        if (n == 0) return false;
        float l = Float.MAX_VALUE, t = l, right = -l, bottom = -l;
        for (int i = 0; i < n; i++) {
            l = Math.min(l, x[i] - w[i]);
            t = Math.min(t, y[i] - h[i]);
            right = Math.max(right, x[i] + w[i]);
            bottom = Math.max(bottom, y[i] + h[i]);
        }
        float pad = cell * 4f;
        l -= pad;
        t -= pad;
        right += pad;
        bottom += pad;
        while ((right - l) / cell * ((bottom - t) / cell) > 14000f) cell *= 1.3f;
        int nx = (int) Math.ceil((right - l) / cell) + 1, ny = (int) Math.ceil((bottom - t) / cell) + 1, all = nx * ny;
        if (field.length < all) {
            field = new float[all];
            next = new int[all * 2];
        }
        for (int j = 0, a = 0; j < ny; j++) {
            float yy = t + j * cell;
            for (int i = 0; i < nx; i++, a++) field[a] = at(l + i * cell, yy);
        }
        java.util.Arrays.fill(next, 0, all * 2, -1);
        int begun = 0;
        for (int j = 0; j < ny - 1; j++) for (int i = 0; i < nx - 1; i++) {
            int a = j * nx + i, c = (field[a] < 0f ? 1 : 0) | (field[a + 1] < 0f ? 2 : 0) | (field[a + nx + 1] < 0f ? 4 : 0) | (field[a + nx] < 0f ? 8 : 0);
            if (c == 0 || c == 15) continue;
            int top = a << 1, side = (a + 1 << 1) | 1, low = (a + nx) << 1, left = (a << 1) | 1, from, to, from2 = -1, to2 = -1;
            switch (c) {
                case 1: from = left; to = top; break;
                case 2: from = top; to = side; break;
                case 3: from = left; to = side; break;
                case 4: from = side; to = low; break;
                case 5: from = left; to = top; from2 = side; to2 = low; break;
                case 6: from = top; to = low; break;
                case 7: from = left; to = low; break;
                case 8: from = low; to = left; break;
                case 9: from = low; to = top; break;
                case 10: from = top; to = side; from2 = low; to2 = left; break;
                case 11: from = low; to = side; break;
                case 12: from = side; to = left; break;
                case 13: from = side; to = top; break;
                default: from = top; to = left; break;
            }
            next[from] = to;
            if (from2 >= 0) next[from2] = to2;
            if (begun + 2 >= starts.length) starts = java.util.Arrays.copyOf(starts, starts.length * 2);
            starts[begun++] = from;
            if (from2 >= 0) starts[begun++] = from2;
        }
        for (int s = 0; s < begun; s++) {
            int edge = starts[s];
            if (next[edge] < 0) continue;
            int first = points;
            while (edge >= 0 && next[edge] >= 0) {
                int then = next[edge];
                next[edge] = -1;
                int a = edge >> 1, i = a % nx, j = a / nx;
                boolean down = (edge & 1) == 1;
                float f = field[a], g = down ? field[a + nx] : field[a + 1], q = f == g ? .5f : f / (f - g);
                if (points + 1 >= px.length) {
                    px = java.util.Arrays.copyOf(px, px.length * 2);
                    py = java.util.Arrays.copyOf(py, py.length * 2);
                }
                px[points] = l + (down ? i : i + q) * cell;
                py[points++] = t + (down ? j + q : j) * cell;
                edge = then;
            }
            points = tidy(first, cell * .5f);
            if (points - first < 5) { points = first; continue; }
            if (many + 2 >= loops.length) loops = java.util.Arrays.copyOf(loops, loops.length * 2);
            loops[many++] = first;
            loops[many++] = points;
        }
        for (int m = 0; m < many; m += 2) {
            int a = loops[m], b = loops[m + 1];
            out.moveTo(px[a], py[a]);
            for (int i = a; i < b; i++) curve(out, i, a, b);
            out.close();
        }
        return many > 0;
    }

    private void curve(Path out, int i, int a, int b) {
        int n = b - a, before = a + (i - a + n - 1) % n, next = a + (i - a + 1) % n, after = a + (i - a + 2) % n;
        float k = 1f / 6f;
        out.cubicTo(px[i] + (px[next] - px[before]) * k, py[i] + (py[next] - py[before]) * k,
                px[next] - (px[after] - px[i]) * k, py[next] - (py[after] - py[i]) * k, px[next], py[next]);
    }

    private int tidy(int first, float near) {
        int to = first;
        for (int i = first; i < points; i++) {
            if (to > first && Math.abs(px[i] - px[to - 1]) + Math.abs(py[i] - py[to - 1]) < near) {
                px[to - 1] = (px[i] + px[to - 1]) / 2f;
                py[to - 1] = (py[i] + py[to - 1]) / 2f;
                continue;
            }
            px[to] = px[i];
            py[to++] = py[i];
        }
        if (to - first > 3 && Math.abs(px[first] - px[to - 1]) + Math.abs(py[first] - py[to - 1]) < near) to--;
        for (int pass = 0; pass < 2 && to - first > 6; pass++) {
            float x0 = px[first], y0 = py[first], lx = px[to - 1], ly = py[to - 1];
            for (int i = first; i < to; i++) {
                float cx = px[i], cy = py[i], nx = i + 1 == to ? x0 : px[i + 1], ny = i + 1 == to ? y0 : py[i + 1];
                px[i] = cx * .6f + (lx + nx) * .2f;
                py[i] = cy * .6f + (ly + ny) * .2f;
                lx = cx;
                ly = cy;
            }
        }
        return to;
    }

    void low(Path out, float over, float under, float cx, float half) {
        for (int m = 0; m < many; m += 2) {
            int a = loops[m], b = loops[m + 1], size = b - a, from = 0;
            while (from < size && inside(a + from, over, under, cx, half)) from++;
            boolean on = false;
            for (int s = 0; s <= size; s++) {
                int i = a + (from + s) % size, j = a + (from + s + 1) % size;
                if (s < size && inside(i, over, under, cx, half)) {
                    if (!on) out.moveTo(px[i], py[i]);
                    if (inside(j, over, under, cx, half)) curve(out, i, a, b);
                    on = true;
                } else on = false;
            }
        }
    }

    private boolean inside(int i, float over, float under, float cx, float half) {
        return py[i] > over && py[i] < under && Math.abs(px[i] - cx) < half;
    }

    static float ease(float t) {
        t = Ink.clamp(t, 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
