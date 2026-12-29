package cat.narezany.margyt;

import android.graphics.Bitmap;

final class PartyPaint {
    private PartyPaint() {}

    private static final int MINT = PartyGame.MINT, GREEN = PartyGame.GREEN, YELLOW = c(1f, 0.8f, 0.2f);

    static int c(float r, float g, float b) { return PartyGfx.rgb(r, g, b); }

    static void back(PartyWorld w) {
        PartyRoom.Def d = w.def;
        PartyGfx g = w.g;
        g.rect(0, 0, d.width, 480, PartyGfx.BLACK);
        if (d.outdoor != null) {
            outdoor(w, d);
        } else if (d.wall != null) {
            PartyRect fl = d.inside;
            g.tiled(w.prop("tile_" + d.wall), fl.x, d.top, fl.w, fl.y - d.top);
            g.rect(fl.x, d.top, fl.w, 6, PartyGfx.rgba(0, 0, 0, 0.35f));
            g.tiled(w.prop("tile_" + d.ground), fl.x, fl.y, fl.w, fl.h);
            for (Object[] pair : d.floors) {
                PartyRect r = (PartyRect) pair[1];
                g.tiled(w.prop("tile_" + pair[0]), r.x, r.y, r.w, r.h);
            }
            g.rect(fl.x, fl.y - 6, fl.w, 6, PartyGfx.rgba(0, 0, 0, 0.3f));
            g.rect(fl.x, fl.y, fl.w, 4, PartyGfx.rgba(0, 0, 0, 0.18f));
        }
    }

    private static void outdoor(PartyWorld w, PartyRoom.Def d) {
        PartyGfx g = w.g;
        float t = w.t, wide = d.width;
        boolean day = d.outdoor.equals("day"), snow = d.outdoor.equals("snow");
        int top = day ? c(0.95f, 0.6f, 0.45f) : snow ? c(0.05f, 0.07f, 0.17f) : c(0.03f, 0.04f, 0.1f);
        int bot = day ? c(0.45f, 0.62f, 0.92f) : snow ? c(0.2f, 0.24f, 0.42f) : c(0.14f, 0.12f, 0.24f);
        for (int k = 0; k < 8; k++) g.rect(0, k * 30, wide, 30, PartyGfx.lerp(top, bot, k / 7f));
        if (day) {
            for (int k = 0; k < 4; k++) {
                float cx = (80f + k * 470f + t * 6f) % (wide + 200f) - 100f;
                float[][] puffs = {{0, 0, 16}, {18, -6, 20}, {38, 0, 14}};
                for (float[] p : puffs) g.rect(cx + p[0] - p[2], 34 + k * 8 + p[1] - p[2] * 0.6f, p[2] * 2, p[2] * 1.2f, PartyGfx.rgba(1, 1, 1, 0.75f));
            }
        } else {
            for (int k = 0; k < 70; k++) {
                float s = k % 5 != 0 ? 2f : 4f;
                g.rect((k * 157f) % wide, (k * 41f) % 120f + 4, s, s, PartyGfx.rgba(1, 1, 1, 0.35f + 0.4f * Math.max(0f, (float) Math.sin(t * 1.5f + k))));
            }
            g.rect(wide * 0.8f, 26, 36, 36, c(0.95f, 0.93f, 0.8f));
            g.rect(wide * 0.8f + 12, 22, 30, 30, PartyGfx.lerp(top, bot, 0.1f));
        }
        float fy = d.floor.y;
        g.tiled(w.prop(day ? "tile_sidewalk" : snow ? "tile_snow" : "tile_sidewalk_night"), 0, fy, wide, 400 - fy);
        g.rect(0, fy, wide, 6, snow ? PartyGfx.rgba(1, 1, 1, 0.5f) : PartyGfx.rgba(0, 0, 0, 0.25f));
        g.tiled(w.prop(snow ? "tile_road_snow" : "tile_asphalt"), 0, 400, wide, 80);
        g.rect(0, 396, wide, 8, day ? c(0.62f, 0.62f, 0.64f) : snow ? c(0.78f, 0.84f, 0.95f) : c(0.36f, 0.36f, 0.4f));
        if (!snow) for (float x = 0f; x < wide; x += 80f) g.rect(x, 438, 40, 4, PartyGfx.rgba(0.9f, 0.9f, 0.8f, day ? 0.85f : 0.5f));
        if (snow) return;
        float c1 = (t * 150f) % (wide + 300f) - 150f, c2 = wide + 150f - (t * 105f + 500f) % (wide + 300f);
        if (!day) g.poly(PartyGfx.rgba(1f, 0.95f, 0.7f, 0.12f), c1 + 100, 426, c1 + 230, 412, c1 + 230, 450, c1 + 100, 434);
        g.tex(w.prop(day ? "car_red" : "car_night"), c1, 408, 100, 48);
        g.flipped(w.prop(day ? "car_blue" : "car_night"), c2, 430, 100, 48);
    }

    static void labels(PartyWorld w) {
        PartyRoom.Def d = w.def;
        PartyGfx g = w.g;
        for (PartyRoom.Label l : d.labels) g.text(l.s, l.x, l.y, l.size, l.col, true);
        for (float[] r : d.ropes) g.line(r[0], r[2], r[1], r[2], c(0.6f, 0.15f, 0.2f), 4f);
        if (d.codeRain) {
            for (int k = 0; k < 40; k++) {
                float x = (k * 97f) % d.width, y = 80f + (w.t * (20f + k % 5 * 6f) + k * 31f) % 140f;
                g.text(k % 2 == 0 ? "0" : "1", x, y, 12, PartyGfx.alpha(GREEN, 0.22f), true);
            }
        }
        if (d.barrier) {
            g.rect(700, 232, 16, 168, c(0.9f, 0.85f, 0.2f));
            for (int k = 0; k < 6; k++) g.rect(700, 242 + k * 28, 16, 12, c(0.9f, 0.2f, 0.2f));
            g.frame(700, 232, 16, 168, c(0.1f, 0.08f, 0.06f), 2f);
        }
    }

    static void lights(PartyWorld w) {
        for (PartyRoom.Light l : w.def.lights) {
            switch (l.kind) {
                case "blink": lamp(w, l.x, l.y, 1, (w.t % 1f) < 0.5f ? YELLOW : 0); break;
                case "puzzle": {
                    String st = PartyStory.light(w.game, l.n);
                    if (st.equals("yellow")) lamp(w, l.x, l.y, 1, (w.t % 1f) < 0.5f ? YELLOW : 0);
                    else lamp(w, l.x, l.y, st.equals("red") ? 0 : 2, st.equals("red") ? c(1f, 0.25f, 0.2f) : GREEN);
                    break;
                }
                case "lamp": pool(w.g, l.x, l.y + 60, 70, c(1f, 0.9f, 0.6f)); break;
                case "warm": pool(w.g, l.x, l.y, 80, c(1f, 0.85f, 0.5f)); break;
                case "cold": pool(w.g, l.x, l.y, 60, c(0.5f, 0.8f, 1f)); break;
                case "mint": pool(w.g, l.x, l.y, 60, MINT); break;
                case "red": pool(w.g, l.x, l.y, 70, c(1f, 0.3f, 0.3f)); break;
            }
        }
    }

    private static void lamp(PartyWorld w, float px, float py, int k, int col) {
        if (col == 0) return;
        float y = py - 132 + 12 + 14 * k;
        w.g.rect(px - 5, y - 3, 10, 6, col);
        w.g.rect(px - 3, y - 5, 6, 10, col);
        pool(w.g, px, y, 22, col);
    }

    static void pool(PartyGfx g, float x, float y, float rad, int col) {
        for (int k = 0; k < 4; k++) g.circle(x, y, rad * (1f - k * 0.2f), PartyGfx.alpha(col, 0.05f));
    }

    static void pipe(PartyGfx g, float y, float x0, float x1, int col) {
        g.rect(x0, y, x1 - x0, 10, col);
        g.line(x0, y + 2, x1, y + 2, PartyGfx.lightened(col, 0.3f), 2f);
        for (float x = x0 + 40f; x < x1; x += 120f) g.rect(x, y - 2, 6, 14, PartyGfx.darkened(col, 0.3f));
    }

    static void cables(PartyGfx g, float y, float x0, float x1) {
        int[] cols = {c(0.15f, 0.15f, 0.18f), c(0.2f, 0.25f, 0.5f), c(0.5f, 0.2f, 0.2f)};
        for (int k = 0; k < 3; k++) {
            int n = (int) ((x1 - x0) / 20f) + 1;
            float[] pts = new float[n * 2];
            for (int i = 0; i < n; i++) {
                pts[i * 2] = x0 + i * 20f;
                pts[i * 2 + 1] = y + k * 5 + (float) Math.sin(pts[i * 2] * 0.03f + k) * 3f;
            }
            g.polyline(pts, cols[k], 3f);
        }
    }

    static void self(PartyWorld w, float x, float y, float scale, String face) {
        PartyGfx g = w.g;
        float bob = (float) Math.sin(w.t * 2f) * 2f * scale;
        g.tex(w.tex("boss_body"), x - 60 * scale, y - 100 * scale + bob, 120 * scale, 110 * scale);
        g.tex(w.tex("boss_arm_l"), x - 52 * scale, y - 70 * scale + bob, 40 * scale, 60 * scale);
        g.tex(w.tex("boss_arm_r"), x + 12 * scale, y - 70 * scale + bob, 40 * scale, 60 * scale);
        g.tex(w.tex("boss_head"), x - 28 * scale, y - 118 * scale + bob * 1.5f, 56 * scale, 46 * scale);
        g.text(face, x, y - 92 * scale + bob * 1.5f, 14 * scale, GREEN, true);
    }

    static void sprite(PartyGfx g, Bitmap b, float x, float y) {
        if (b != null) g.tex(b, x - b.getWidth(), y - b.getHeight() * 2, b.getWidth() * 2, b.getHeight() * 2);
    }
}
