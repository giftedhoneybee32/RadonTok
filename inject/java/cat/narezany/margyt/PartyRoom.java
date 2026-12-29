package cat.narezany.margyt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class PartyRoom {
    private PartyRoom() {}

    static final class Talk {
        final PartyRect r;
        final String id;

        Talk(PartyRect r, String id) { this.r = r; this.id = id; }
    }

    static final class Npc {
        final String id, tex;
        final PartyVec p;
        boolean show = true;
        int hat = -1;
        Runnable draw;

        Npc(String id, String tex, float x, float y) { this.id = id; this.tex = tex; this.p = new PartyVec(x, y); }

        Npc show(boolean s) { show = s; return this; }
        Npc hat(int h) { hat = h; return this; }
        Npc draw(Runnable d) { draw = d; return this; }
    }

    static final class Prop {
        final String s;
        final PartyVec p;
        String id = "";
        boolean back, walk, solid = true;
        float fd = -1f, rate = 2f;
        String[] anim;
        Runnable draw;

        Prop(String s, float x, float y) { this.s = s; this.p = new PartyVec(x, y); }

        Prop id(String i) { id = i; return this; }
        Prop fd(float f) { fd = f; return this; }
        Prop solid(boolean on) { solid = on; return this; }
        Prop anim(String... a) { anim = a; return this; }
        Prop rate(float r) { rate = r; return this; }
        Prop draw(Runnable d) { draw = d; return this; }

        String frame(float t) { return anim == null ? s : anim[(int) (t * rate) % anim.length]; }
    }

    static final class Exit {
        final PartyRect r;
        final String to, face;
        final PartyVec at;
        String need;
        Object[] deny;

        Exit(PartyRect r, String to, PartyVec at, String face) { this.r = r; this.to = to; this.at = at; this.face = face; }
    }

    static final class Label {
        final String s;
        final float x, y, size;
        final int col;

        Label(String s, float x, float y, float size, int col) { this.s = s; this.x = x; this.y = y; this.size = size; this.col = col; }
    }

    static final class Light {
        final float x, y;
        final String kind;
        final int n;

        Light(float x, float y, String kind, int n) { this.x = x; this.y = y; this.kind = kind; this.n = n; }
    }

    static final class Def {
        float width = 640;
        PartyRect floor = new PartyRect(0, 0, 640, 480);
        String music = "", wall, ground, outdoor;
        float top = 40;
        PartyRect inside;
        final List<Object[]> floors = new ArrayList<>();
        final List<Prop> props = new ArrayList<>();
        final List<PartyRect> solids = new ArrayList<>(), ice = new ArrayList<>();
        final List<Talk> talk = new ArrayList<>(), triggers = new ArrayList<>();
        final List<Npc> npcs = new ArrayList<>();
        final List<Exit> exits = new ArrayList<>();
        final List<Label> labels = new ArrayList<>();
        final List<Light> lights = new ArrayList<>();
        final List<float[]> ropes = new ArrayList<>();
        PartyVec disk, diaryPos, temp;
        int diaryN;
        boolean codeRain, barrier;
        String[] enc = new String[0];

        Def size(float w) { width = w; return this; }
        Def floor(float x, float y, float w, float h) { floor = new PartyRect(x, y, w, h); return this; }
        Def music(String m) { music = m; return this; }
        Def outdoor(String kind) { outdoor = kind; return this; }
        Def bg(String wallTile, String floorTile, PartyRect r, float at) { wall = wallTile; ground = floorTile; inside = r; top = at; return this; }
        Def floors(String tile, float x, float y, float w, float h) { floors.add(new Object[]{tile, new PartyRect(x, y, w, h)}); return this; }
        Def props(Prop... p) { props.addAll(Arrays.asList(p)); return this; }
        Def props(List<Prop> p) { props.addAll(p); return this; }
        Def solids(PartyRect... r) { solids.addAll(Arrays.asList(r)); return this; }
        Def ice(float x, float y, float w, float h) { ice.add(new PartyRect(x, y, w, h)); return this; }
        Def talk(float x, float y, float w, float h, String id) { talk.add(new Talk(new PartyRect(x, y, w, h), id)); return this; }
        Def trigger(float x, float y, float w, float h, String id) { triggers.add(new Talk(new PartyRect(x, y, w, h), id)); return this; }
        Def npcs(Npc... n) { npcs.addAll(Arrays.asList(n)); return this; }
        Def exits(Exit... e) { exits.addAll(Arrays.asList(e)); return this; }
        Def labels(Label... l) { labels.addAll(Arrays.asList(l)); return this; }
        Def light(float x, float y, String kind) { return light(x, y, kind, 0); }
        Def light(float x, float y, String kind, int n) { lights.add(new Light(x, y, kind, n)); return this; }
        Def rope(float x0, float x1, float y) { ropes.add(new float[]{x0, x1, y}); return this; }
        Def disk(float x, float y) { disk = new PartyVec(x, y); return this; }
        Def diary(float x, float y, int n) { diaryPos = new PartyVec(x, y); diaryN = n; return this; }
        Def temp(float x, float y) { temp = new PartyVec(x, y); return this; }
        Def enc(String... e) { enc = e; return this; }
        Def codeRain(boolean on) { codeRain = on; return this; }
        Def barrier(boolean on) { barrier = on; return this; }
    }

    static PartyRect r(float x, float y, float w, float h) { return new PartyRect(x, y, w, h); }
    static PartyVec v(float x, float y) { return new PartyVec(x, y); }
    static Prop P(String s, float x, float y) { return new Prop(s, x, y); }

    static Prop B(String s, float x, float y) {
        Prop p = new Prop(s, x, y);
        p.back = true;
        return p;
    }

    static Prop R(String s, float x, float y) {
        Prop p = new Prop(s, x, y);
        p.walk = true;
        return p;
    }

    static Npc npc(String id, String tex, float x, float y) { return new Npc(id, tex, x, y); }
    static Label L(String s, float x, float y, float size, int col) { return new Label(s, x, y, size, col); }
    static Label L(String s, float x, float y, float size) { return new Label(s, x, y, size, PartyGfx.rgb(0.2f, 0.15f, 0.1f)); }

    static Exit ex(PartyRect rect, String to, PartyVec at, String face) { return new Exit(rect, to, at, face); }

    static Exit ex(PartyRect rect, String to, PartyVec at, String face, String need, Object... deny) {
        Exit e = new Exit(rect, to, at, face);
        e.need = need;
        e.deny = deny;
        return e;
    }
}
