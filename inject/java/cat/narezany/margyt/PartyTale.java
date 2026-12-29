package cat.narezany.margyt;

import android.content.res.AssetFileDescriptor;
import android.graphics.Typeface;
import android.media.MediaPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

final class PartyTale {
    private PartyTale() {}

    static final String ASSETS = "margyt/party/";
    static final String PREFS = "margyt_party";
    static final String FIRST = "bedroom";
    static final String[] ENDINGS = {"spare", "stop", "kill"};
    static final String HERO = "НАРЕЗАННЫЙ";
    static final String FONT = "DejaVuSansMono-Bold.ttf";
    static final Map<String, Object[]> ITEMS = new HashMap<>();
    static final Map<String, Integer> LOOPS = new HashMap<>();
    static final String[][] CHAPTERS = {{"", ""}, {"Глава 1", "Утро после"}, {"Глава 2", "Поддержка"}, {"Глава 3", "Окраина"},
            {"Глава 4", "Дата-центр"}, {"Глава 5", "Пятница"}, {"Финал", "День рождения"}};
    private static final Map<String, Object[]> ROOMS = new HashMap<>();

    static {
        item("Тако", 12, "Ты ешь тако. Хрустит. +12 HP.");
        item("Арбуз", 20, "Ты ешь арбуз. Целиком. +20 HP.");
        item("Сосиска", 8, "Ты ешь сосиску из мусорки. Не думай об этом. +8 HP.");
        item("Пирожок", 15, "Бабушкин пирожок с капустой. Тепло на душе. +15 HP.");
        item("Латте", 15, "Мятный латте. Бодрит. +15 HP.");
        item("Круассан", 24, "Круассан хрустит на весь мир. +24 HP.");
        item("Энергетик", 30, "Энергетик. Сердце стучит в такт клавиатуре. +30 HP.");
        item("Шаурма", 22, "Шаурма из автомата. Тёплая. Подозрительно тёплая. +22 HP.");
        item("Термос", 40, "Чай Петровича из термоса. С лимоном и чем-то ещё. +40 HP.");
        item("Торт", 40, "Кусок праздничного торта. Со свечкой. Свечку не ешь. +40 HP.");
        item("Конфета", 10, "Конфета из праздничного пакетика. +10 HP.");
        LOOPS.put("boss", 5581);
        LOOPS.put("boss2", 5333);
        LOOPS.put("deploy", 5455);
        LOOPS.put("deploy2", 5455);
        LOOPS.put("title", 9600);
        room("bedroom", 1, "Спальня");
        room("flat", 1, "Квартира");
        room("yard", 1, "Двор");
        room("cafe", 1, "Кофейня");
        room("street2", 1, "Бизнес-центр");
        room("secret", 1, "???");
        room("lobby", 2, "Холл поддержки");
        room("support", 2, "Опенспейс");
        room("office", 2, "Кабинет модератора");
        room("outskirts", 3, "Окраина");
        room("dc_gate", 3, "Ворота дата-центра");
        room("corridor", 4, "Серверная");
        room("cooling", 4, "Холодильная");
        room("legacy", 4, "Легаси");
        room("hall", 4, "Зал");
        room("core", 5, "Ядро");
        room("party", 6, "Праздник");
    }

    private static void item(String name, int heal, String said) { ITEMS.put(name, new Object[]{heal, said}); }
    private static void room(String id, int chapter, String name) { ROOMS.put(id, new Object[]{chapter, name}); }

    static int chapter(String room) { return ROOMS.containsKey(room) ? (Integer) ROOMS.get(room)[0] : 1; }
    static String roomName(String room) { return ROOMS.containsKey(room) ? (String) ROOMS.get(room)[1] : ""; }

    static InputStream open(String name) throws IOException { return Margy.context().getAssets().open(ASSETS + name); }

    static void music(MediaPlayer player, String name) throws IOException {
        try (AssetFileDescriptor fd = Margy.context().getAssets().openFd(ASSETS + "music/" + name + ".ogg")) {
            player.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
        }
    }

    static Typeface font() { return Typeface.createFromAsset(Margy.context().getAssets(), ASSETS + FONT); }

    static String lang() { return Text.pick("ru", "uk", "en"); }

    static void note(String said) { Diary.note("party: " + said); }

    static void begin(PartyGame g) {
        g.money = 10;
        g.room = FIRST;
        g.spawn = new PartyVec(250, 300);
    }

    static void battleDone(PartyGame g, String enemy, String result) {
        g.put(enemy + "_" + result, true);
        boolean flee = result.equals("flee");
        if (!flee) g.put(enemy + "_done", true);
        if (enemy.equals("boss")) {
            if (result.equals("kill")) {
                ending(g, "kill");
                return;
            }
            g.maxHp += 10;
            g.hp = g.maxHp;
            g.room = "hall";
            g.spawn = new PartyVec(1330, 300);
            g.facing = "right";
        } else if (enemy.equals("autodeploy")) {
            ending(g, result.equals("spare") ? "spare" : "stop");
            return;
        } else if (!flee && (enemy.equals("captcha") || enemy.equals("moderator"))) {
            g.maxHp += 6;
            g.hp = g.maxHp;
        }
        g.startWorld();
    }

    private static void ending(PartyGame g, String kind) {
        g.put("ending", kind);
        g.saveGame();
        g.showScreen("ending");
    }

    static String[] mates(PartyGame g, String room) { return new String[0]; }

    static String fightMusic(String enemy, int turn, int hp, int max, int mercy) {
        if (enemy.equals("autodeploy") && (mercy >= 2 || hp < max * 0.5f)) return "deploy2";
        if (enemy.equals("boss") && hp < max * 0.6f) return "boss2";
        return null;
    }

    static String ally(PartyBattle b) { return null; }
    static PartyRect arena(PartyBattle b, String attack) { return null; }
    static void pattern(PartyBattle b, String attack, float dt) {}
    static boolean hazardLook(PartyBattle b, PartyGfx g, PartyBattle.Hazard l) { return false; }
    static void fightOver(PartyBattle b, PartyGfx g) {}

    static PartyText.Line shopLine(String shop, String what) {
        boolean cafe = shop.startsWith("Кофейня");
        if (what.equals("bye")) {
            return cafe ? PartyStory.P("Бариста", "Заходи ещё! Латте само себя не выпьет.") : new PartyText.Line("Автомат урчит тебе вслед.");
        }
        return cafe ? PartyStory.P("Бариста", "Не хватает донатов. Может, стрим запустишь?")
                : new PartyText.Line("Автомат: «НЕДОСТАТОЧНО СРЕДСТВ». Он почти сочувствует.");
    }
}
