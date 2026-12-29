package cat.narezany.margyt;

final class PartyShow {
    private PartyShow() {}

    private static final int MINT = PartyGame.MINT, GREEN = PartyGame.GREEN, GOLD = PartyGame.GOLD;
    static final String LOST = "Сборка упала.\nНарезанный, не сдавайся. Гости ждут.";
    static final String GIVING = "Вручаем праздничный колпак...";

    private static final String[][] INTRO = {
            {"24 ноября. У Нарезанного день рождения. Вечером придут гости, торт заказан.", "cake"},
            {"Раньше код писали руками. Потом он научился писать себя сам. Достаточно было попросить.", "prompt"},
            {"Нарезанный просил много. Игры, приложения, праздник. Читать, что получилось, было некогда.", "narez"},
            {"Этой ночью, в 03:14, он нажал «опубликовать» и лёг спать.", "push"},
            {"В 03:15 по всему району погасли светофоры.", "traffic"},
            {"А утром, прямо в день рождения, пришло письмо.", "error"},
    };
    private static final String[][] SPARE = {
            {"АВТОДЕПЛОЙ замирает на последнем шаге. Впервые за всю жизнь он чего-то ждёт.", "deploy_wait"},
            {"Теперь перед каждой выкладкой он ждёт одного слова от человека: «LGTM».", "review"},
            {"Селфкодинг отозвал жалобу. Модератор снял бан и долго перечитывал пункт 1.1.", "both"},
            {"Нарезанный открыл свои 8412 строк и прочитал их. Все. Нашёл сорок багов. Claude нашёл ещё двенадцать.", "narez"},
            {"Бабушка Зина больше не застревает в лифте. Говорит, кнопки теперь нажимаются «по-человечески».", "lights_ok"},
            {"Код по-прежнему может написать кто угодно. Но отвечать за него теперь есть кому.", "three"},
            {"«Слушай, — говоришь ты. — У меня сегодня день рождения. Приходи»", "cake"},
            {"Селфкодинг долго молчит. Потом кивает. Его сорок лет никуда не звали.", "both"},
    };
    private static final String[][] STOP = {
            {"Конвейер АВТОДЕПЛОЯ рассыпается на логи.", "deploy_dead"},
            {"Миграцию отменили. Старый код Селфкодинга работает дальше. Со всеми костылями.", "lights_ok"},
            {"Селфкодинг отозвал жалобу. Нарезанному вернули аккаунт.", "error_ok"},
            {"Город снова работает. На честном слове одного старого программиста и одного кота.", "both"},
            {"«Слушай, — говоришь ты. — У меня сегодня день рождения. Приходи»", "cake"},
            {"Селфкодинг долго молчит. Потом кивает. Его сорок лет никуда не звали.", "both"},
    };
    private static final String[][] KILL = {
            {"Селфкодинг рассыпается на строчки кода.", "dead"},
            {"Через минуту Нарезанному вернули аккаунт. Жалобу отзывать было некому. Её просто закрыли.", "error_ok"},
            {"В пятницу в полночь включат АВТОДЕПЛОЙ. Читать, что он выкатывает, будет некому.", "deploy"},
            {"Нарезанный написал Claude: «почини». Ответ пришёл быстро и вежливо.", "prompt_fix"},
            {"«Я помогу. Но кто из вас прочитает, что я напишу?»", "prompt_fix"},
            {"За окном вечер. Дома ждут гости и торт. Праздник будет. Только тише, чем хотелось.", "cake"},
    };

    static String[][] slides(PartyGame g, String mode) {
        if (mode.equals("ending")) return g.str("ending").equals("kill") ? KILL : g.str("ending").equals("stop") ? STOP : SPARE;
        if (!g.host.over()) return INTRO;
        String[][] late = new String[INTRO.length + 1][];
        late[0] = new String[]{"Говорят, раньше за это выдавали значок. Теперь нет. Но торт всё ещё есть.", "cake"};
        System.arraycopy(INTRO, 0, late, 1, INTRO.length);
        return late;
    }

    static String music(PartyGame g, String mode) {
        switch (mode) {
            case "title": return "title";
            case "intro": return "intro";
            case "ending": return g.str("ending").equals("kill") ? "bad" : "end";
            case "finale": return "party";
        }
        return "";
    }

    static void afterEnding(PartyGame g) { PartyStory.toParty(g); }

    static String tooLate(PartyGame g) { return g.host.over() ? "Значок за праздник больше не выдают. Но торт всё равно вкусный." : null; }

    static void title(PartyGfx g, PartyScreens s) {
        float t = s.t;
        PartyGame game = s.game;
        s.codeRain(g, 0.12f);
        for (int k = 0; k < 6; k++) {
            PartyDeco.balloon(g, 30 + k * 18 + (k % 2) * 6, 70 + (k % 3) * 14 + (float) Math.sin(t + k) * 4, k, t, 60, 2);
            PartyDeco.balloon(g, 610 - k * 18 - (k % 2) * 6, 70 + (k % 3) * 14 + (float) Math.cos(t + k) * 4, k + 3, t, 60, 2);
        }
        s.confetti.draw(g);
        boolean glitch = Math.sin(t * 23f) > 0.93f;
        g.text("НАРЕЗАННЫЙ", 320, 96, 52, MINT, true);
        g.text("против", 320, 134, 22, PartyGfx.rgb(0.7f, 0.7f, 0.7f), true);
        float off = glitch ? game.randf(-4, 4) : 0f;
        if (glitch) g.text("СЕЛФКОДИНГА", 320 + off + 3, 188, 52, PartyGfx.rgba(1f, 0.2f, 0.3f, 0.7f), true);
        g.text("СЕЛФКОДИНГА", 320 + off, 188, 52, GREEN, true);
        g.text("★ ДЕНЬ РОЖДЕНИЯ ★", 320, 226, 22, GOLD, true);
        g.tex(game.tex("narez_right_0"), 60, 300, 72, 96);
        PartyDeco.hatOn(g, game.tex("narez_right_0"), 60, 300, 3, 0);
        g.tex(game.tex("boss_head"), 476, 300, 112, 92);
        g.text((t % 1f) < 0.5f ? "_" : "", 532, 352, 28, GREEN, true);
        g.text("v0.3", 610, 466, 11, PartyGfx.rgb(0.3f, 0.3f, 0.3f), true);
    }

    static void finale(PartyGfx g, PartyScreens s) {
        s.confetti.draw(g);
        PartyDeco.cake(g, 320, 250, 4, false, s.t);
        g.text("С ДНЁМ РОЖДЕНИЯ,", 320, 300, 34, GOLD, true);
        g.text("НАРЕЗАННЫЙ!", 320, 342, 44, MINT, true);
    }

    static void credits(PartyGfx g, PartyScreens s) {
        String kind = s.game.str("ending");
        int grey = PartyGfx.rgb(0.7f, 0.7f, 0.7f);
        g.text("КОНЕЦ", 320, 120, 52, kind.equals("kill") ? PartyGfx.rgb(0.6f, 0.6f, 0.6f) : kind.equals("stop") ? GOLD : MINT, true);
        g.text(kind.equals("kill") ? "тихий" : kind.equals("stop") ? "хороший" : "лучший", 320, 158, 22, grey, true);
        g.text("НАРЕЗАННЫЙ ПРОТИВ СЕЛФКОДИНГА", 320, 226, 22, PartyGfx.WHITE, true);
        g.text("издание ко дню рождения, 24.11", 320, 256, 16, GOLD, true);
        g.text("сделал Нарезанный, спасибо, что пришёл", 320, 292, 18, grey, true);
        g.text(PartyTr.t("время в игре:") + " " + PartyGame.timeText(s.game.playTime), 320, 324, 16, PartyGfx.rgb(0.55f, 0.55f, 0.55f), true);
        if (kind.equals("stop")) g.text("есть концовка лучше: АВТОДЕПЛОЙ можно не ломать, а прочитать", 320, 380, 13, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
        if (kind.equals("kill")) g.text("есть концовка лучше: Селфкодинга можно выслушать", 320, 380, 13, PartyGfx.rgb(0.5f, 0.5f, 0.5f), true);
    }

    static void picture(PartyGfx g, PartyScreens s, String id, PartyRect r) {
        PartyGame game = s.game;
        PartyVec c = r.center();
        float t = s.t;
        int red = PartyGfx.rgb(1f, 0.45f, 0.45f);
        switch (id) {
            case "cake": PartyDeco.cake(g, c.x, c.y + 70, 4, true, t); break;
            case "prompt": g.text("> напиши мне игру_", c.x, c.y, 22, GREEN, true); break;
            case "prompt_fix":
                g.text("> почини", c.x - 60, c.y - 40, 20, GREEN, true);
                g.text("Я помогу. Но кто из вас", c.x, c.y + 10, 16, MINT, true);
                g.text("прочитает, что я напишу?", c.x, c.y + 34, 16, MINT, true);
                break;
            case "narez":
                g.tex(game.tex("narez_down_0"), c.x - 48, c.y - 64, 96, 128);
                PartyDeco.hatOn(g, game.tex("narez_down_0"), c.x - 48, c.y - 64, 4, 0);
                break;
            case "push": {
                String[] lines = {"$ git push --force", "+8412 −3 строк", "\"claude сам всё сделал\"", "03:14  ✓ опубликовано"};
                for (int k = 0; k < 4; k++) g.text(lines[k], r.x + 20, r.y + 60 + k * 34, 17, k < 3 ? GREEN : MINT, false);
                g.text("z z z", c.x + 90, r.ey() - 20, 16, PartyGfx.rgb(0.6f, 0.6f, 0.9f), true);
                break;
            }
            case "traffic":
            case "lights_ok":
                g.rect(r.x, r.ey() - 50, r.w, 50, PartyGfx.rgb(0.12f, 0.12f, 0.14f));
                for (int k = 0; k < 3; k++) {
                    float x = r.x + 50 + k * 100;
                    g.rect(x - 2, r.y + 70, 4, 110, PartyGfx.rgb(0.25f, 0.25f, 0.28f));
                    g.rect(x - 14, r.y + 40, 28, 70, PartyGfx.rgb(0.1f, 0.1f, 0.12f));
                    int[] cols = {PartyGfx.rgb(0.9f, 0.2f, 0.2f), PartyGfx.rgb(0.9f, 0.75f, 0.2f), GREEN};
                    for (int l = 0; l < 3; l++) {
                        boolean on = id.equals("lights_ok") ? l == (int) (t + k) % 3 : l == 1 && (t + k * 0.3f) % 1f < 0.5f;
                        g.circle(x, r.y + 54 + l * 21, 8, on ? cols[l] : PartyGfx.rgb(0.15f, 0.15f, 0.15f));
                    }
                }
                for (int k = 0; k < 30; k++) g.rect(r.x + (k * 37f) % 300f, r.y + (k * 23f) % 40f + 4, 2, 2, PartyGfx.rgba(1, 1, 1, 0.4f));
                break;
            case "error":
                g.text("✉", c.x, c.y - 40, 40, PartyGfx.rgb(0.9f, 0.9f, 0.9f), true);
                g.text("Your account has", c.x, c.y + 10, 22, red, true);
                g.text("been suspended.", c.x, c.y + 38, 22, red, true);
                break;
            case "error_ok": g.text("Account restored", c.x, c.y + 10, 26, MINT, true); break;
            case "deploy":
            case "deploy_wait":
            case "deploy_dead": {
                float a = id.equals("deploy_dead") ? Math.max(0f, Math.min(1f, 1f - t / 3f)) : 1f;
                g.rect(r.x + 10, c.y + 50, r.w - 20, 14, PartyGfx.rgba(0.3f, 0.3f, 0.34f, a));
                for (int k = 0; k < 6; k++) {
                    g.rect(r.x + 20 + (k * 50f + (id.equals("deploy_wait") ? 0f : t * 60f)) % (r.w - 50), c.y + 30, 30, 20, PartyGfx.rgba(0.9f, 0.85f, 0.3f, a * 0.9f));
                }
                g.tex(game.tex("autodeploy"), c.x - 70, c.y - 110, 140, 140, PartyGfx.rgba(1, 1, 1, a));
                if (id.equals("deploy_wait")) g.text("ждёт LGTM", c.x, r.ey() - 16, 16, MINT, true);
                break;
            }
            case "review":
                g.text("Ревью #1", c.x, r.y + 40, 18, PartyGfx.WHITE, true);
                g.text("+ проверено человеком", c.x, c.y - 20, 16, GREEN, true);
                g.text("+ тесты прошли", c.x, c.y + 6, 16, GREEN, true);
                g.text("LGTM ✓", c.x, c.y + 60, 30, MINT, true);
                break;
            case "both":
                g.tex(game.tex("narez_right_0"), c.x - 120, c.y - 50, 72, 96);
                g.tex(game.tex("boss_head"), c.x + 10, c.y - 46, 112, 92);
                g.text("^_^", c.x + 66, c.y - 2, 22, GREEN, true);
                break;
            case "three":
                g.tex(game.tex("narez_right_0"), c.x - 136, c.y - 40, 60, 80);
                g.tex(game.tex("boss_head"), c.x - 50, c.y - 36, 90, 74);
                g.text("^_^", c.x - 5, c.y + 2, 18, GREEN, true);
                g.tex(game.tex("face_claude"), c.x + 62, c.y - 36, 72, 72);
                break;
            case "dead": {
                float a = Math.max(0f, Math.min(1f, 1f - t / 3f));
                g.tex(game.tex("boss_head"), c.x - 84, c.y - 69, 168, 138, PartyGfx.alpha(PartyGfx.WHITE, a));
                for (int k = 0; k < 20; k++) {
                    g.text(k % 2 == 0 ? "0" : "1", c.x - 120 + (k * 37f) % 240f, c.y - 80 + (t * 60f + k * 23f) % 180f, 16, PartyGfx.alpha(GREEN, a * 0.8f), true);
                }
                break;
            }
        }
    }
}
