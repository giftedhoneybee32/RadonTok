package cat.narezany.margyt;

final class PartySettings implements PartyGame.Scene {
    private static final PartyRect PANEL = new PartyRect(70, 66, 500, 348);
    private static final String[] SPEEDS = {"медленно", "нормально", "быстро", "сразу"};
    private static final int MINT = PartyGame.MINT;

    private final PartyGame game;
    private int sel;
    private float t;

    PartySettings(PartyGame game) { this.game = game; }

    @Override
    public void update(float dt) {
        t += dt;
        if (t < 0.1f) return;
        PartyInput in = game.input;
        if (in.justPressed(PartyInput.UP)) {
            sel = (sel + 4) % 5;
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.DOWN)) {
            sel = (sel + 1) % 5;
            game.sfx.play("move");
        } else if (in.justPressed(PartyInput.LEFT)) {
            change(-1);
        } else if (in.justPressed(PartyInput.RIGHT)) {
            change(1);
        } else if (in.justPressed(PartyInput.OK)) {
            if (sel == 3) change(1);
            else if (sel == 4) close();
        } else if (in.justPressed(PartyInput.CANCEL) || in.justPressed(PartyInput.MENU)) {
            close();
        }
    }

    private void change(int d) {
        switch (sel) {
            case 0: game.cfgMusic = Math.max(0, Math.min(10, game.cfgMusic + d)); break;
            case 1: game.cfgSfx = Math.max(0, Math.min(10, game.cfgSfx + d)); break;
            case 2: game.cfgText = Math.max(0, Math.min(3, game.cfgText + d)); break;
            case 3: game.cfgShake = !game.cfgShake; break;
            default: return;
        }
        game.applySettings();
        game.sfx.play("move");
    }

    private void close() {
        game.saveSettings();
        game.sfx.play("ok");
        game.overlay = null;
        game.input.consume(PartyInput.OK);
        game.input.consume(PartyInput.CANCEL);
        game.input.consume(PartyInput.MENU);
    }

    @Override
    public void draw(PartyGfx g) {
        g.rect(0, 0, 640, 480, PartyGfx.rgba(0, 0, 0, 0.7f));
        g.rect(PANEL, PartyGfx.BLACK);
        g.frame(PANEL.grow(-3), PartyGfx.WHITE, 6f);
        g.text("НАСТРОЙКИ", 320, PANEL.y + 48, 26, MINT, true);
        String[] names = {"Музыка", "Звуки", "Скорость текста", "Тряска экрана", "Готово"};
        for (int k = 0; k < 5; k++) {
            float y = PANEL.y + 104 + k * 42;
            int col = k == sel ? MINT : PartyGfx.WHITE;
            if (k == sel) g.tex(game.tex("soul"), PANEL.x + 26, y - 15, 16, 16);
            g.text(names[k], PANEL.x + 54, y, 20, col, false);
            if (k < 2) {
                int v = k == 0 ? game.cfgMusic : game.cfgSfx;
                for (int b = 0; b < 10; b++) g.rect(PANEL.x + 250 + b * 20, y - 16, 15, 18, b < v ? MINT : PartyGfx.rgb(0.25f, 0.25f, 0.28f));
            } else if (k == 2) {
                g.text("◄ " + PartyTr.t(SPEEDS[game.cfgText]) + " ►", PANEL.x + 370, y, 18, col, true);
            } else if (k == 3) {
                g.text(game.cfgShake ? "◄ вкл ►" : "◄ выкл ►", PANEL.x + 370, y, 18, col, true);
            }
        }
        g.text("← → менять   Z выбрать   X назад", 320, PANEL.ey() - 20, 13, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
    }
}
