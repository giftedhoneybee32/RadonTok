package cat.narezany.margyt;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class PartyScreens implements PartyGame.Scene {
    private static final int MINT = PartyGame.MINT, GREEN = PartyGame.GREEN;

    final PartyGame game;
    String mode;
    float t;
    int slide;
    String badge;
    final PartyDeco.Confetti confetti = new PartyDeco.Confetti(640, 480, 6f);
    final List<Object[]> rain = new ArrayList<>();
    private int sel, csel = 1;
    private float shown;
    private String[][] slides = new String[0][];
    private final List<float[]> shards = new ArrayList<>();
    private boolean asked, loading;
    private String confirm = "";

    PartyScreens(PartyGame game, String mode) {
        this.game = game;
        this.mode = mode;
        String code = "01{};<>/=";
        for (int k = 0; k < 46; k++) {
            rain.add(new Object[]{game.randf(0, 640), game.randf(0, 480), game.randf(30, 90), String.valueOf(code.charAt(game.randi(9)))});
        }
        switch (mode) {
            case "intro":
            case "ending":
                slides = PartyShow.slides(game, mode);
                break;
            case "gameover":
                game.sfx.play("hurt");
                break;
            case "finale":
                confetti.rate = 30f;
                confetti.burst(320, 200, 120);
                game.sfx.play("tada");
                break;
        }
        game.playMusic(PartyShow.music(game, mode), mode.equals("gameover") ? 0f : 0.8f);
    }

    private List<String> titleOpts() {
        List<String> o = new ArrayList<>();
        if (game.hasSave()) o.add("Продолжить");
        o.add("Новая игра");
        if (game.hasSave()) o.add("Загрузить");
        o.add("Настройки");
        o.add("Выйти");
        return o;
    }

    @Override
    public void update(float dt) {
        t += dt;
        PartyInput in = game.input;
        confetti.update(dt);
        for (Object[] r : rain) r[1] = ((Float) r[1] + (Float) r[2] * dt) % 500f;
        switch (mode) {
            case "title": title(in); break;
            case "slots": slots(in); break;
            case "intro":
            case "ending": slides(dt); break;
            case "finale":
                if (!asked && t > 1.2f) {
                    asked = true;
                    String late = PartyShow.tooLate(game);
                    if (late != null) badge = late;
                    else game.host.claimBadge(said -> badge = said);
                }
                if (in.justPressed(PartyInput.OK) && t > 3f && badge != null) {
                    game.sfx.play("ok");
                    mode = "credits";
                    t = 0f;
                }
                break;
            case "credits":
                if (in.justPressed(PartyInput.OK) && t > 2f) game.showScreen("title");
                break;
            case "gameover": lost(in, dt); break;
        }
    }

    private void title(PartyInput in) {
        List<String> opts = titleOpts();
        sel = Math.min(sel, opts.size() - 1);
        if (in.justPressed(PartyInput.UP)) {
            sel = (sel - 1 + opts.size()) % opts.size();
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.DOWN)) {
            sel = (sel + 1) % opts.size();
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.OK) && t > 0.5f) {
            game.sfx.play("ok");
            switch (opts.get(sel)) {
                case "Продолжить": game.loadGame(game.continueSlot()); break;
                case "Новая игра":
                    if (game.hasSave()) toSlots(false);
                    else game.newGame(1);
                    break;
                case "Загрузить": toSlots(true); break;
                case "Настройки": game.openSettings(); break;
                default: game.host.close();
            }
        }
    }

    private void toSlots(boolean load) {
        mode = "slots";
        loading = load;
        sel = load ? game.continueSlot() - 1 : 0;
        if (!load) {
            for (int s = 1; s <= PartyGame.SLOTS; s++) {
                if (!game.slotExists(s)) {
                    sel = s - 1;
                    break;
                }
            }
        }
        confirm = "";
        t = 0f;
    }

    private void slots(PartyInput in) {
        int s = sel + 1;
        if (!confirm.isEmpty()) {
            if (in.justPressed(PartyInput.LEFT) || in.justPressed(PartyInput.RIGHT)) {
                csel = 1 - csel;
                game.sfx.play("move");
            } else if (in.justPressed(PartyInput.CANCEL)) {
                confirm = "";
            } else if (in.justPressed(PartyInput.OK)) {
                boolean yes = csel == 0, over = confirm.equals("overwrite");
                confirm = "";
                game.sfx.play(yes && !over ? "shatter" : "ok");
                if (!yes) return;
                game.deleteSlot(s);
                if (over) {
                    game.newGame(s);
                } else if (!game.hasSave()) {
                    mode = "title";
                    sel = 0;
                }
            }
            return;
        }
        if (in.justPressed(PartyInput.UP)) {
            sel = (sel + PartyGame.SLOTS - 1) % PartyGame.SLOTS;
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.DOWN)) {
            sel = (sel + 1) % PartyGame.SLOTS;
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.CANCEL)) {
            game.sfx.play("ok");
            mode = "title";
            sel = 0;
        } else if (in.justPressed(PartyInput.MENU) && game.slotExists(s)) {
            ask("delete");
        } else if (in.justPressed(PartyInput.OK) && t > 0.15f) {
            if (loading && !game.slotExists(s)) {
                game.sfx.play("miss");
            } else if (loading) {
                game.sfx.play("ok");
                game.loadGame(s);
            } else if (game.slotExists(s)) {
                ask("overwrite");
            } else {
                game.sfx.play("ok");
                game.newGame(s);
            }
        }
    }

    private void ask(String what) {
        confirm = what;
        csel = 1;
        game.sfx.play("warn");
    }

    private void lost(PartyInput in, float dt) {
        if (t > 0.8f && t - dt <= 0.8f) game.sfx.play("crack");
        if (t > 1.6f && shards.isEmpty()) {
            game.sfx.play("shatter");
            for (int k = 0; k < 8; k++) shards.add(new float[]{320, 220, game.randf(-160, 160), game.randf(-260, -60)});
        }
        for (float[] s : shards) {
            s[3] += 500f * dt;
            s[0] += s[2] * dt;
            s[1] += s[3] * dt;
        }
        if (t > 3f) shown += 30f * game.textSpeed() * dt;
        if (in.justPressed(PartyInput.OK) && t > 3.5f) {
            game.sfx.play("ok");
            if (game.slotExists(game.slot)) game.loadGame(game.slot);
            else game.newGame(game.slot);
        }
    }

    private void slides(float dt) {
        PartyInput in = game.input;
        String txt = PartyTr.t(slides[slide][0]);
        int before = (int) shown;
        shown = Math.min(shown + 26f * game.textSpeed() * dt, txt.length());
        if ((int) shown != before && (int) shown % 2 == 0) game.sfx.play("blip_sys");
        if (!in.justPressed(PartyInput.OK) && !in.justPressed(PartyInput.CANCEL)) return;
        if (shown < txt.length()) {
            shown = txt.length();
            return;
        }
        shown = 0f;
        t = 0f;
        if (slide + 1 < slides.length) slide++;
        else if (mode.equals("intro")) game.startWorld();
        else PartyShow.afterEnding(game);
    }

    void codeRain(PartyGfx g, float a) {
        for (Object[] r : rain) g.text((String) r[3], (Float) r[0], (Float) r[1], 14, PartyGfx.alpha(GREEN, a * (0.3f + 0.7f * ((Float) r[2] % 1f))), true);
    }

    @Override
    public void draw(PartyGfx g) {
        g.rect(0, 0, 640, 480, PartyGfx.BLACK);
        switch (mode) {
            case "title": {
                PartyShow.title(g, this);
                List<String> opts = titleOpts();
                for (int k = 0; k < opts.size(); k++) {
                    float y = 288f + k * 34f;
                    String name = PartyTr.t(opts.get(k));
                    g.text(name, 320, y, 24, k == sel ? MINT : PartyGfx.WHITE, true);
                    if (k == sel) g.tex(game.tex("soul"), 320 - g.width(name, 24) * 0.5f - 28, y - 17, 16, 16);
                }
                g.text("Z выбрать   X назад   стрелки ходить", 320, 466, 13, PartyGfx.rgb(0.45f, 0.45f, 0.45f), true);
                break;
            }
            case "slots": drawSlots(g); break;
            case "intro":
            case "ending": {
                PartyRect r = new PartyRect(170, 40, 300, 230);
                g.rect(r, PartyGfx.rgb(0.06f, 0.06f, 0.08f));
                PartyShow.picture(g, this, slides[slide][1], r);
                g.frame(r, PartyGfx.WHITE, 3f);
                String txt = PartyTr.t(slides[slide][0]);
                float y = 340f;
                for (String ln : g.wrap(txt.substring(0, Math.min((int) shown, txt.length())), 560, 22)) {
                    g.text(ln, 40, y, 22, PartyGfx.WHITE, false);
                    y += 32f;
                }
                break;
            }
            case "finale": {
                PartyShow.finale(g, this);
                if (badge == null) {
                    g.text(t > 1.2f ? PartyShow.GIVING : "", 320, 400, 18, PartyGfx.rgb(0.75f, 0.75f, 0.75f), true);
                } else {
                    float y = 392;
                    for (String ln : g.wrap(PartyTr.t(badge), 560, 18)) {
                        g.text(ln, 320, y, 18, PartyGfx.WHITE, true);
                        y += 24;
                    }
                    if (t > 3f) g.text("Z", 320, 470, 18, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
                }
                break;
            }
            case "credits":
                codeRain(g, 0.08f);
                PartyShow.credits(g, this);
                if (t > 2f) g.text("Z", 320, 450, 18, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
                break;
            case "gameover": drawLost(g); break;
        }
    }

    private void drawLost(PartyGfx g) {
        android.graphics.Bitmap soul = game.tex("soul");
        if (t < 0.8f) {
            g.tex(soul, 304, 204, 32, 32);
        } else if (t < 1.6f) {
            g.texRegion(soul, 298, 204, 16, 32, 0, 0, 8, 16);
            g.texRegion(soul, 322, 204, 16, 32, 8, 0, 8, 16);
            g.line(320, 204, 316, 236, PartyGfx.BLACK, 3f);
        }
        for (float[] s : shards) g.rect(s[0], s[1], 6, 6, MINT);
        if (t <= 3f) return;
        String msg = PartyTr.t(PartyShow.LOST);
        float y = 330f;
        for (String ln : g.wrap(msg.substring(0, Math.min((int) shown, msg.length())), 540, 24)) {
            g.text(ln, 320, y, 24, PartyGfx.WHITE, true);
            y += 34f;
        }
    }

    private void drawSlots(PartyGfx g) {
        codeRain(g, 0.06f);
        int grey = PartyGfx.rgb(0.45f, 0.45f, 0.45f), light = PartyGfx.rgb(0.75f, 0.75f, 0.78f);
        g.text(loading ? "ЗАГРУЗИТЬ" : "НОВАЯ ИГРА: ВЫБЕРИ СЛОТ", 320, 52, 24, MINT, true);
        for (int k = 0; k < PartyGame.SLOTS; k++) {
            PartyRect r = new PartyRect(70, 78 + k * 112, 500, 100);
            boolean on = k == sel;
            g.rect(r, on ? PartyGfx.rgb(0.04f, 0.06f, 0.06f) : PartyGfx.BLACK);
            g.frame(r.grow(-2), on ? MINT : PartyGfx.rgb(0.6f, 0.6f, 0.6f), on ? 4f : 2f);
            g.text(PartyTr.t("СЛОТ") + " " + (k + 1), r.x + 20, r.y + 30, 18, on ? MINT : PartyGfx.WHITE, false);
            if (on) g.tex(game.tex("soul"), r.x - 26, r.y + 42, 16, 16);
            JSONObject o = game.slotInfo(k + 1);
            if (o == null) {
                g.text("пусто", r.x + 20, r.y + 66, 18, grey, false);
                continue;
            }
            String[] ch = PartyTale.CHAPTERS[PartyTale.chapter(o.optString("room"))];
            g.text(PartyTr.t(ch[0]) + ". " + PartyTr.t(ch[1]), r.x + 130, r.y + 30, 18, PartyGfx.WHITE, false);
            g.text(PartyTale.roomName(o.optString("room")), r.x + 20, r.y + 60, 16, light, false);
            g.text("HP " + o.optInt("max_hp", 30) + "   ₽ " + o.optInt("money"), r.x + 20, r.y + 86, 14, PartyGfx.rgb(0.6f, 0.6f, 0.62f), false);
            g.text(PartyGame.timeText(o.optDouble("time", 0)), r.ex() - 80, r.y + 60, 16, light, false);
            g.text(o.optString("date"), r.ex() - 150, r.y + 86, 12, grey, false);
        }
        g.text("Z выбрать   X назад   C удалить", 320, 460, 13, grey, true);
        if (confirm.isEmpty()) return;
        PartyRect r = new PartyRect(130, 180, 380, 120);
        g.rect(r, PartyGfx.BLACK);
        g.frame(r.grow(-3), PartyGfx.WHITE, 6f);
        g.text(PartyTr.t(confirm.equals("overwrite") ? "Перезаписать слот" : "Удалить слот") + " " + (sel + 1) + "?", 320, r.y + 44, 20, PartyGfx.WHITE, true);
        g.text("Это не отменить.", 320, r.y + 70, 14, PartyGfx.rgb(0.6f, 0.6f, 0.6f), true);
        for (int k = 0; k < 2; k++) {
            float x = 250 + k * 140;
            g.text(k == 0 ? "Да" : "Нет", x, r.ey() - 18, 20, k == csel ? MINT : PartyGfx.WHITE, true);
            if (k == csel) g.tex(game.tex("soul"), x - 40, r.ey() - 34, 16, 16);
        }
    }
}
