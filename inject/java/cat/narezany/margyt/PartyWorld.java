package cat.narezany.margyt;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class PartyWorld implements PartyGame.Scene {
    private static final float SPEED = 150f;
    private static final int MINT = PartyGame.MINT, GREEN = PartyGame.GREEN;

    final PartyGame game;
    PartyGfx g;
    String id = "";
    PartyRoom.Def def;
    PartyVec pos = new PartyVec(0, 0);
    String facing = "down";
    float walkT, cam, t;
    float fade = 1f;
    PartyRoom.Exit leaving;
    float encT = -1f;
    String encEnemy = "";
    float encDist, encNext = 900f;
    boolean locked;
    int quiz;
    String menu = "";
    int msel;
    private Object[][] shop = new Object[0][];
    private String shopName = "";
    private float cardT = -1f;
    private int card;
    private boolean[] panel;
    private String panelKey = "", panelDone = "", panelTitle = "";
    private Runnable panelThen;
    private PartyVec slide;
    final List<PartyTail> tails = new ArrayList<>();
    final PartyDeco.Confetti confetti = new PartyDeco.Confetti(640, 480, 0f);

    PartyWorld(PartyGame game) { this.game = game; }

    Bitmap tex(String n) { return game.tex(n); }
    Bitmap prop(String n) { return game.tex("props/" + n); }

    void enter(String room, PartyVec at, String face) {
        id = room;
        def = PartyRooms.def(this, room);
        pos = at.copy();
        facing = face;
        fade = 1f;
        leaving = null;
        slide = null;
        encDist = 0f;
        encNext = game.randf(700f, 1300f);
        tails.clear();
        gather();
        game.room = room;
        game.spawn = at.copy();
        game.playMusic(def.music);
        cam = clampCam();
        int ch = PartyTale.chapter(room);
        if (ch > game.num("chapter")) {
            game.put("chapter", ch);
            card = ch;
            cardT = 0f;
        }
        PartyStory.onEnter(this, room);
    }

    void cardOff() { cardT = -1f; }

    void refresh() { def = PartyRooms.def(this, id); }

    private float clampCam() { return Math.max(0f, Math.min(def.width - 640f, pos.x - 320f)); }

    @Override
    public void update(float dt) {
        t += dt;
        confetti.update(dt);
        PartyInput in = game.input;
        if (leaving != null) {
            fade = Math.min(fade + dt * 5f, 1f);
            if (fade >= 1f) enter(leaving.to, leaving.at, leaving.face);
            return;
        }
        fade = Math.max(fade - dt * 4f, 0f);
        if (cardT >= 0f) {
            cardT += dt;
            if (cardT > 3.2f) cardT = -1f;
        }
        if (encT >= 0f) {
            encT += dt;
            if (encT > 0.9f) game.startBattle(encEnemy);
            return;
        }
        if (!menu.isEmpty()) {
            menuInput();
            return;
        }
        if (game.box.active || locked) {
            walkT = 0f;
            for (PartyTail one : tails) one.still();
            return;
        }
        if (in.justPressed(PartyInput.MENU)) {
            menu = "main";
            msel = 0;
            game.sfx.play("ok");
            return;
        }
        PartyVec v = new PartyVec(in.axisX(), in.axisY());
        PartyVec before = pos.copy();
        if (slide != null) v = slide;
        if (!v.zero()) {
            if (Math.abs(v.x) > Math.abs(v.y)) facing = v.x > 0 ? "right" : "left";
            else if (v.y != 0f) facing = v.y > 0 ? "down" : "up";
            if (slide == null && onIce(pos)) {
                slide = Math.abs(v.x) >= Math.abs(v.y) ? new PartyVec(Math.signum(v.x), 0) : new PartyVec(0, Math.signum(v.y));
                v = slide;
                game.sfx.play("slide");
            }
            PartyVec step = v.normalized().mul(SPEED * (slide != null ? 1.9f : 1f) * dt);
            move(step.x, 0);
            move(0, step.y);
            walkT = slide != null ? 0f : walkT + dt;
            encDist += pos.dist(before);
            if (slide != null && (pos.dist(before) < 0.2f || !onIce(pos))) slide = null;
        } else {
            walkT = 0f;
        }
        gather();
        PartyVec leader = pos;
        for (PartyTail one : tails) {
            one.follow(leader, dt);
            leader = one.at;
        }
        PartyRect feet = feet(pos);
        for (PartyRoom.Exit e : def.exits) {
            if (e.r.intersects(feet)) {
                if (e.need != null && !game.flag(e.need)) {
                    pos = pos.sub(v.normalized().mul(14f));
                    slide = null;
                    say(e.deny);
                    return;
                }
                leaving = e;
                return;
            }
        }
        for (PartyRoom.Talk tr : new ArrayList<>(def.triggers)) if (tr.r.intersects(feet)) PartyStory.trigger(this, tr.id);
        if (in.justPressed(PartyInput.OK) && slide == null) {
            PartyRect probe;
            switch (facing) {
                case "down": probe = feet.moved(0, 22); break;
                case "up": probe = feet.moved(0, -26); break;
                case "left": probe = feet.moved(-22, -6); break;
                default: probe = feet.moved(22, -6);
            }
            for (PartyRoom.Talk k : talks()) {
                if (k.r.intersects(probe)) {
                    game.sfx.play("ok");
                    PartyStory.talk(this, k.id);
                    return;
                }
            }
            for (PartyTail one : tails) {
                if (new PartyRect(one.at.x - 22, one.at.y - 34, 44, 44).intersects(probe)) {
                    game.sfx.play("ok");
                    PartyStory.talk(this, "mate_" + one.who);
                    return;
                }
            }
        }
        if (def.enc.length > 0 && encDist > encNext && !game.box.active && encT < 0f && leaving == null && slide == null) {
            encDist = 0f;
            encNext = game.randf(900f, 1500f);
            encounter(def.enc[game.randi(def.enc.length)]);
        }
        cam = clampCam();
    }

    void gather() {
        String[] want = PartyTale.mates(game, id);
        boolean same = want.length == tails.size();
        for (int k = 0; same && k < want.length; k++) same = tails.get(k).who.equals(want[k]);
        if (same) return;
        List<PartyTail> had = new ArrayList<>(tails);
        tails.clear();
        PartyVec leader = pos;
        for (String who : want) {
            PartyTail kept = null;
            for (PartyTail one : had) if (one.who.equals(who)) kept = one;
            if (kept == null) kept = new PartyTail(who, leader.add(facing.equals("right") ? -30 : facing.equals("left") ? 30 : -26, facing.equals("down") ? -4 : 4), leader, facing);
            tails.add(kept);
            leader = kept.at;
        }
    }

    private boolean onIce(PartyVec p) {
        for (PartyRect r : def.ice) if (r.has(p)) return true;
        return false;
    }

    private PartyRect rect(PartyRoom.Prop pr) {
        Bitmap b = prop(pr.frame(t));
        float w = b == null ? 40 : b.getWidth() * 2, h = b == null ? 40 : b.getHeight() * 2;
        return new PartyRect(pr.p.x - w * 0.5f, pr.p.y - h, w, h);
    }

    private PartyRect foot(PartyRoom.Prop pr) {
        PartyRect r = rect(pr);
        float fd = pr.fd >= 0 ? pr.fd : Math.max(10f, Math.min(34f, r.h * 0.3f));
        return new PartyRect(r.x + 4, r.ey() - fd, r.w - 8, fd);
    }

    private List<PartyRoom.Talk> talks() {
        List<PartyRoom.Talk> out = new ArrayList<>();
        for (PartyRoom.Npc n : def.npcs) if (n.show) out.add(new PartyRoom.Talk(new PartyRect(n.p.x - 26, n.p.y - 46, 52, 64), n.id));
        if (def.disk != null) out.add(new PartyRoom.Talk(new PartyRect(def.disk.x - 4, def.disk.y - 4, 40, 40), "disk"));
        if (def.diaryPos != null && !game.has("diary_" + def.diaryN)) {
            out.add(new PartyRoom.Talk(new PartyRect(def.diaryPos.x - 6, def.diaryPos.y - 6, 44, 44), "diary"));
        }
        out.addAll(def.talk);
        for (PartyRoom.Prop pr : def.props) {
            if (pr.id.isEmpty()) continue;
            PartyRect r = rect(pr);
            out.add(new PartyRoom.Talk(pr.back ? new PartyRect(r.x + 4, def.floor.y - 30, r.w - 8, 34) : foot(pr).grow(10, 14, 10, 12), pr.id));
        }
        return out;
    }

    private static PartyRect feet(PartyVec p) { return new PartyRect(p.x - 12, p.y - 10, 24, 10); }

    private void move(float dx, float dy) {
        PartyVec np = pos.add(dx, dy);
        PartyRect f = feet(np), here = feet(pos);
        boolean inExit = false;
        for (PartyRoom.Exit e : def.exits) if (e.r.grow(2).intersects(f)) inExit = true;
        if (!inExit && !def.floor.encloses(f)) return;
        for (PartyRect s : def.solids) if (s.intersects(f) && !s.intersects(here)) return;
        for (PartyRoom.Prop pr : def.props) {
            if (pr.back || pr.walk || !pr.solid) continue;
            PartyRect s = foot(pr);
            if (s.intersects(f) && !s.intersects(here)) return;
        }
        for (PartyRoom.Npc n : def.npcs) {
            if (!n.show) continue;
            PartyRect s = new PartyRect(n.p.x - 14, n.p.y - 10, 28, 12);
            if (s.intersects(f) && !s.intersects(here)) return;
        }
        pos = np;
    }

    void say(List<PartyText.Line> lines, Runnable cb) { game.box.say(lines, cb); }
    void say(Object... lines) { game.box.say(PartyText.of(lines), null); }

    void encounter(String enemy) {
        game.spawn = pos.copy();
        game.facing = facing;
        encT = 0f;
        encEnemy = enemy;
        game.playMusic("");
        game.sfx.play("glitch");
    }

    void saveHere() {
        game.hp = game.maxHp;
        game.spawn = pos.copy();
        game.facing = facing;
        game.saveGame();
        game.sfx.play("save");
    }

    void openShop(String title, Object[][] list) {
        shop = list;
        shopName = title;
        menu = "shop";
        msel = 0;
    }

    void openPanel(String key, String done, String title, int[] mixed, Runnable then) {
        panelKey = key;
        panelDone = done;
        panelTitle = title;
        panelThen = then;
        panel = new boolean[9];
        Object kept = game.flags.get(key);
        if (kept != null) {
            String s = String.valueOf(kept);
            for (int k = 0; k < 9 && k < s.length(); k++) panel[k] = s.charAt(k) == '1';
        } else {
            Arrays.fill(panel, true);
            for (int c : mixed) press(c);
        }
        keepPanel();
        menu = "panel";
        msel = 4;
    }

    private void keepPanel() {
        StringBuilder s = new StringBuilder();
        for (boolean on : panel) s.append(on ? '1' : '0');
        game.put(panelKey, s.toString());
    }

    private void press(int c) {
        int[] all = {c, c - 3, c + 3, c % 3 > 0 ? c - 1 : -1, c % 3 < 2 ? c + 1 : -1};
        for (int k : all) if (k >= 0 && k < 9) panel[k] = !panel[k];
    }

    private void panelInput() {
        PartyInput in = game.input;
        int was = msel;
        if (in.justPressed(PartyInput.LEFT) && msel % 3 > 0) msel--;
        else if (in.justPressed(PartyInput.RIGHT) && msel % 3 < 2) msel++;
        else if (in.justPressed(PartyInput.UP) && msel >= 3) msel -= 3;
        else if (in.justPressed(PartyInput.DOWN) && msel < 6) msel += 3;
        else if (in.justPressed(PartyInput.CANCEL) || in.justPressed(PartyInput.MENU)) menu = "";
        else if (in.justPressed(PartyInput.OK)) {
            press(msel);
            keepPanel();
            game.sfx.play("door", 1.4f);
            boolean all = true;
            for (boolean on : panel) all &= on;
            if (all) {
                game.put(panelDone, true);
                menu = "";
                game.sfx.play("save");
                refresh();
                if (panelThen != null) panelThen.run();
            }
        }
        if (msel != was) game.sfx.play("move");
    }

    private void menuInput() {
        if (menu.equals("panel")) {
            panelInput();
            return;
        }
        PartyInput in = game.input;
        List<String> opts = menuOpts();
        if (in.justPressed(PartyInput.UP) && !opts.isEmpty()) {
            msel = (msel - 1 + opts.size()) % opts.size();
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.DOWN) && !opts.isEmpty()) {
            msel = (msel + 1) % opts.size();
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.CANCEL) || in.justPressed(PartyInput.MENU)) {
            menu = menu.equals("items") ? "main" : "";
            msel = 0;
        } else if (in.justPressed(PartyInput.OK) && !opts.isEmpty()) {
            game.sfx.play("ok");
            switch (menu) {
                case "main":
                    if (msel == 0) {
                        if (game.items.isEmpty()) {
                            game.sfx.play("miss");
                        } else {
                            menu = "items";
                            msel = 0;
                        }
                    } else {
                        menu = "";
                        if (msel == 1) game.openSettings();
                    }
                    break;
                case "items": {
                    String it = game.items.remove(msel);
                    Object[] d = PartyGame.ITEM_DATA.get(it);
                    if (d == null) d = new Object[]{5, "Ты ешь это. +5 HP."};
                    game.hp = Math.min(game.hp + (Integer) d[0], game.maxHp);
                    game.sfx.play("heal");
                    menu = "";
                    say(d[1]);
                    break;
                }
                case "shop":
                    buy();
                    break;
            }
        }
    }

    private void buy() {
        if (msel >= shop.length) {
            menu = "";
            say(PartyTale.shopLine(shopName, "bye"));
            return;
        }
        int price = (Integer) shop[msel][1];
        if (game.money < price) {
            game.sfx.play("miss");
            menu = "";
            say(PartyText.of(PartyTale.shopLine(shopName, "poor")), () -> menu = "shop");
        } else if (game.items.size() >= PartyGame.MAX_ITEMS) {
            game.sfx.play("miss");
            menu = "";
            say(PartyText.of("Карманы полны."), () -> menu = "shop");
        } else {
            game.money -= price;
            game.items.add((String) shop[msel][0]);
            game.sfx.play("item");
        }
    }

    private List<String> menuOpts() {
        List<String> out = new ArrayList<>();
        switch (menu) {
            case "main": return Arrays.asList("ВЕЩИ", "НАСТРОЙКИ", "ЗАКРЫТЬ");
            case "items": return game.items;
            case "shop":
                for (Object[] s : shop) out.add(PartyTr.t((String) s[0]) + "  " + s[1] + " ₽");
                out.add("Уйти");
                break;
        }
        return out;
    }

    @Override
    public void draw(PartyGfx gfx) {
        g = gfx;
        g.transform(-cam, 0);
        PartyPaint.back(this);
        PartyRooms.under(this, id);
        for (PartyRoom.Prop pr : def.props) if (pr.back) drawProp(pr);
        for (PartyRoom.Prop pr : def.props) if (pr.walk) drawProp(pr);
        PartyPaint.labels(this);
        PartyRooms.behind(this, id);
        List<Object[]> ents = new ArrayList<>();
        for (PartyRoom.Prop pr : def.props) if (!pr.back && !pr.walk) ents.add(new Object[]{pr.p.y, (Runnable) () -> drawProp(pr)});
        for (PartyRoom.Npc n : def.npcs) if (n.show) ents.add(new Object[]{n.p.y, (Runnable) () -> drawNpc(n)});
        if (def.disk != null) ents.add(new Object[]{def.disk.y + 32f, (Runnable) () -> g.tex(tex("disk"), def.disk.x, def.disk.y + (float) Math.sin(t * 3f) * 2f, 32, 32)});
        if (def.diaryPos != null && !game.has("diary_" + def.diaryN)) {
            ents.add(new Object[]{def.diaryPos.y + 32f, (Runnable) () -> g.tex(tex("diary"), def.diaryPos.x, def.diaryPos.y + (float) Math.sin(t * 2.5f) * 2f, 32, 32)});
        }
        for (PartyTail one : tails) ents.add(new Object[]{one.at.y, (Runnable) () -> drawMate(one)});
        ents.add(new Object[]{pos.y, (Runnable) this::drawPlayer});
        ents.sort((a, b) -> Float.compare((Float) a[0], (Float) b[0]));
        for (Object[] en : ents) ((Runnable) en[1]).run();
        PartyPaint.lights(this);
        PartyRooms.over(this, id);
        g.transform(0, 0);
        confetti.draw(g);
        if (!menu.isEmpty()) drawMenu();
        if (encT >= 0f) {
            g.rect(0, 0, 640, 480, PartyGfx.BLACK);
            if ((int) (encT * 8f) % 2 == 0 || encT > 0.5f) {
                PartyVec sp = new PartyVec(pos.x - cam, pos.y - 30).lerp(new PartyVec(320, 360), Math.max(0f, Math.min(1f, (encT - 0.5f) / 0.4f)));
                g.tex(tex("soul"), sp.x - 8, sp.y - 8, 16, 16);
            }
        }
        if (fade > 0f) g.rect(0, 0, 640, 480, PartyGfx.alpha(PartyGfx.BLACK, fade));
        if (cardT >= 0f && card > 0) drawCard();
    }

    private void drawCard() {
        float a = Math.max(0f, Math.min(1f, Math.min(cardT / 0.5f, (3.2f - cardT) / 0.6f)));
        String[] ch = PartyTale.CHAPTERS[card];
        g.rect(0, 60, 640, 84, PartyGfx.rgba(0, 0, 0, 0.75f * a));
        g.line(120, 72, 520, 72, PartyGfx.alpha(MINT, a), 2f);
        g.line(120, 132, 520, 132, PartyGfx.alpha(MINT, a), 2f);
        g.text(PartyTr.t(ch[0]).toUpperCase(java.util.Locale.ROOT), 320, 96, 16, PartyGfx.rgba(0.7f, 0.7f, 0.7f, a), true);
        g.text(ch[1], 320, 124, 26, PartyGfx.rgba(1, 1, 1, a), true);
    }

    private void drawProp(PartyRoom.Prop pr) {
        if (pr.draw != null) {
            pr.draw.run();
            return;
        }
        g.tex(prop(pr.frame(t)), rect(pr));
    }

    private void drawNpc(PartyRoom.Npc n) {
        if (n.draw != null) {
            n.draw.run();
            return;
        }
        Bitmap tx = tex(n.tex);
        if (tx == null) return;
        float bob = (float) Math.sin(t * 2f + n.p.x), w = tx.getWidth() * 2, h = tx.getHeight() * 2;
        float x = n.p.x - tx.getWidth(), y = n.p.y - (h - 2 + bob);
        g.tex(tx, x, y, w, h);
        if (n.hat >= 0) PartyDeco.hatOn(g, tx, x, y, 2, n.hat);
    }

    private void drawMate(PartyTail m) {
        Bitmap walks = tex(m.who + "_" + m.face + "_" + (m.moves ? 1 + (int) (m.walk * 6f) % 2 : 0));
        Bitmap tx = walks != null ? walks : tex(m.who);
        if (tx == null) return;
        float bob = walks != null ? 0f : m.moves ? Math.abs((float) Math.sin(m.walk * 11f)) * 3f : 0f;
        float w = tx.getWidth() * 2, h = tx.getHeight() * 2, x = m.at.x - tx.getWidth(), y = m.at.y - (h - 2 + bob);
        if (walks == null && m.face.equals("left")) g.flipped(tx, x, y, w, h);
        else g.tex(tx, x, y, w, h);
        PartyDeco.mateHat(g, game, m.who, tx, x, y);
    }

    private void drawPlayer() {
        if (game.box.curFace().equals("claude")) {
            g.tex(tex("narez_down_0"), pos.x - 24, pos.y - 62, 48, 64);
            PartyDeco.heroHat(g, game, tex("narez_down_0"), pos.x - 24, pos.y - 62, 2);
            g.tex(prop("laptop"), pos.x - 24, pos.y - 40, 48, 36);
            return;
        }
        int f = walkT > 0f ? 1 + (int) (walkT * 6f) % 2 : slide != null ? 1 : 0;
        Bitmap b = tex("narez_" + facing + "_" + f);
        g.tex(b, pos.x - 24, pos.y - 62, 48, 64);
        PartyDeco.heroHat(g, game, b, pos.x - 24, pos.y - 62, 2);
    }

    private void drawMenu() {
        if (menu.equals("panel")) {
            PartyRect r = new PartyRect(180, 70, 280, 300);
            g.rect(r, PartyGfx.BLACK);
            g.frame(r.grow(-3), PartyGfx.WHITE, 6f);
            g.text(panelTitle, 320, 104, 18, MINT, true);
            for (int k = 0; k < 9; k++) {
                PartyRect c = new PartyRect(214 + (k % 3) * 74, 124 + (k / 3) * 66, 62, 54);
                int col = panel[k] ? GREEN : PartyGfx.rgb(0.9f, 0.25f, 0.2f);
                g.rect(c, PartyGfx.rgb(0.1f, 0.1f, 0.12f));
                g.rect(c.grow(-8), PartyGfx.darkened(col, 0.15f));
                g.rect(c.x + 10, c.y + 10, 14, 6, PartyGfx.lightened(col, 0.4f));
                if (k == msel) g.frame(c.grow(2), PartyGfx.WHITE, 3f);
            }
            g.text("лампа меняет себя и соседей", 320, 340, 12, PartyGfx.rgb(0.6f, 0.6f, 0.6f), true);
            g.text("Z нажать   X отойти", 320, 358, 12, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
            return;
        }
        PartyRect stat = new PartyRect(24, 24, 200, 120);
        plate(stat);
        g.text(PartyTale.HERO, 40, 56, 18, PartyGfx.WHITE, false);
        g.text("LV 1   " + PartyGame.timeText(game.playTime), 40, 84, 16, PartyGfx.WHITE, false);
        g.text("HP " + game.hp + "/" + game.maxHp, 40, 108, 16, PartyGfx.WHITE, false);
        g.text("₽  " + game.money, 40, 132, 16, PartyGfx.rgb(1f, 0.85f, 0.4f), false);
        List<String> opts = menuOpts();
        PartyRect r = menu.equals("main") ? new PartyRect(24, 156, 200, 30 + opts.size() * 30) : new PartyRect(240, 24, 360, 40 + opts.size() * 30);
        if (menu.equals("main")) {
            PartyRect gr = new PartyRect(24, r.ey() + 12, 200, 64);
            plate(gr);
            g.text(PartyTale.CHAPTERS[Math.max(1, game.num("chapter"))][0], 40, gr.y + 26, 14, MINT, false);
            g.text(PartyTale.roomName(id), 40, gr.y + 48, 14, PartyGfx.rgb(0.7f, 0.7f, 0.7f), false);
        }
        plate(r);
        if (menu.equals("shop")) {
            g.text(shopName, r.x + 24, r.y + 30, 16, MINT, false);
            r = r.moved(0, 22);
        }
        for (int k = 0; k < opts.size(); k++) {
            float y = r.y + 40 + k * 30;
            g.text(opts.get(k), r.x + 44, y, 18, k == msel ? MINT : PartyGfx.WHITE, false);
            if (k == msel) g.tex(tex("soul"), r.x + 18, y - 15, 16, 16);
        }
    }

    private void plate(PartyRect r) {
        g.rect(r, PartyGfx.BLACK);
        g.frame(r.grow(-2), PartyGfx.WHITE, 4f);
    }
}
