package cat.narezany.margyt;

import static cat.narezany.margyt.PartyRoom.B;
import static cat.narezany.margyt.PartyRoom.L;
import static cat.narezany.margyt.PartyRoom.P;
import static cat.narezany.margyt.PartyRoom.R;
import static cat.narezany.margyt.PartyRoom.ex;
import static cat.narezany.margyt.PartyRoom.npc;
import static cat.narezany.margyt.PartyRoom.r;
import static cat.narezany.margyt.PartyRoom.v;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class PartyRooms {
    private PartyRooms() {}

    private static final int MINT = PartyGame.MINT, GREEN = PartyGame.GREEN;
    private static final Map<String, Integer> HATS = new HashMap<>();

    static {
        HATS.put("grandma", 0);
        HATS.put("kid", 2);
        HATS.put("bear", 3);
        HATS.put("fox", 4);
        HATS.put("barista", 1);
        HATS.put("cat", 1);
        HATS.put("mizunya", 5);
    }

    private static PartyRoom.Def base(PartyWorld w, String room) {
        PartyGame g = w.game;
        var f = g.flags;
        switch (room) {
            case "bedroom":
            {
                return new PartyRoom.Def().size(640).floor(40, 200, 560, 240).music("home").bg("w_bedroom", "wood", r(40, 200, 560, 240), 40)
                        .props(B("window_day", 130, 150).id("window"),
                        B("poster_margy", 262, 150).id("poster"),
                        B("poster_space", 322, 150),
                        B("door_wood", 560, 202),
                        R("rug_mint", 330, 420),
                        P("bed", 100, 330).id("bed").fd(86),
                        P("lamp", 176, 236).fd(10),
                        P("shelf", 214, 236).fd(14),
                        P("desk_ban0", 430, 244).id("pc").fd(30).anim("desk_ban0", "desk_ban1").rate(1.6f),
                        P("chair", 436, 290).fd(12),
                        P("plant", 360, 240).fd(12),
                        R("basket", 330, 372))
                        .npcs(npc("cat", "tilcayo", 330, 368))
                        .exits(ex(r(535, 186, 50, 16), "flat", v(60, 300), "right", "pc_seen", "Сначала проверю почту. Что-то тревожно."),
                        ex(r(10, 392, 30, 40), "secret", v(420, 335), "left"));
            }
            case "flat":
            {
                return new PartyRoom.Def().size(960).floor(0, 200, 960, 200).music("home").bg("w_flat", "wood", r(0, 200, 960, 200), 60).floors("kitchen", 0, 200, 272, 200)
                        .props(B("window_day", 260, 140),
                        B("mirror", 580, 192).id("mirror"),
                        B("poster_red", 690, 150),
                        B("door_wood", 890, 202),
                        R("rug_red", 620, 370),
                        P("fridge", 46, 230).id("fridge").fd(18),
                        P("stove", 104, 230).id("stove").fd(16),
                        P("counter", 170, 230).fd(16),
                        P("plant_big", 240, 230).fd(12),
                        P("kitchen_table", 380, 326).id("note").fd(30),
                        P("chair_wood", 320, 318).fd(12),
                        P("chair_wood", 440, 318).fd(12),
                        P("lamp", 740, 232).fd(10),
                        P("shoes", 810, 226).id("shoes").fd(14),
                        P("plant", 940, 230).fd(12)).labels(L("СДЕЛАЙ САМ", 690, 112, 8, c(0.4f, 0.15f, 0.1f)), L("ВЫХОД", 890, 96, 11, c(0.85f, 0.8f, 0.65f)))
                        .exits(ex(r(-20, 200, 20, 200), "bedroom", v(560, 232), "down"),
                        ex(r(865, 186, 50, 16), "yard", v(150, 256), "down"));
            }
            case "yard":
            {
                return new PartyRoom.Def().size(1600).floor(0, 232, 1600, 168).music("street").outdoor("day")
                        .props(B("house_a", 150, 232),
                        B("house_b", 374, 232),
                        B("house_c", 598, 232),
                        B("house_a", 822, 232),
                        B("house_b", 1046, 232),
                        B("cafe_front", 1310, 232),
                        B("house_c", 1512, 232),
                        P("tree", 300, 252).fd(12),
                        P("bush", 236, 252).fd(12),
                        P("bin", 206, 262).fd(12),
                        P("bench", 560, 270).id("bench").fd(16),
                        P("flowerbed", 700, 258).fd(12),
                        P("lamp_post", 460, 252).fd(8),
                        P("tree", 980, 252).fd(12),
                        P("signpost", 1100, 262).id("sign_yard").fd(10),
                        P("bin", 1210, 262).fd(12),
                        P("lamp_post", 1180, 252).fd(8),
                        P("traffic_light", 1460, 252).id("yard_light").fd(8),
                        P("tree", 1560, 252).fd(12),
                        P("hydrant", 900, 392).fd(10)).light(1460, 252, "blink").labels(L("МЯТНЫЙ ЛАТТЕ", 1310, 85, 12, c(0.1f, 0.25f, 0.2f)), L("ДОМ   КАФЕ", 1100, 210, 9))
                        .npcs(npc("grandma", "npc_grandma", 630, 290), npc("kid", "npc_kid", 780, 330), npc("courier", "npc_courier", 1130, 300).show(!g.has("moderator_done")))
                        .exits(ex(r(126, 218, 46, 14), "flat", v(890, 232), "down"),
                        ex(r(1290, 218, 40, 14), "cafe", v(320, 420), "up"),
                        ex(r(1600, 232, 20, 168), "street2", v(60, 320), "right")).enc(g.has("met_kid") ? new String[]{"spam", "popup"} : new String[0]);
            }
            case "cafe":
            {
                return new PartyRoom.Def().size(640).floor(40, 200, 560, 240).music("home").bg("w_cafe", "cafe", r(40, 200, 560, 240), 40)
                        .props(B("window_lit", 112, 140),
                        B("window_lit", 528, 140),
                        B("menu_board", 320, 140),
                        B("pendant", 180, 92),
                        B("pendant", 460, 92),
                        P("plant_big", 66, 234).fd(12),
                        P("plant_big", 576, 234).fd(12),
                        P("bar_counter", 320, 262).id("barista").fd(28),
                        P("coffee_machine", 236, 222).solid(false),
                        P("pastry_case", 404, 222).solid(false),
                        P("cafe_table", 150, 330).fd(20),
                        P("chair_mint", 102, 330).fd(12),
                        P("chair_mint", 198, 330).fd(12),
                        P("cafe_table", 470, 372).id("cafe_table").fd(20),
                        P("chair_mint", 422, 372).fd(12)).labels(L("МЕНЮ", 320, 112, 12, MINT), L("латте 8", 320, 130, 10, PartyGfx.WHITE), L("круассан 14", 320, 144, 10, PartyGfx.WHITE), L("энергетик 20", 320, 158, 10, PartyGfx.WHITE)).light(180, 300, "warm").light(460, 300, "warm")
                        .npcs(npc("barista", "npc_barista", 320, 232), npc("bear", "npc_banned1", 526, 378)).disk(64, 392).diary(220, 300, 1)
                        .exits(ex(r(290, 440, 60, 20), "yard", v(1310, 256), "down"));
            }
            case "street2":
            {
                return new PartyRoom.Def().size(1280).floor(0, 232, 1280, 168).music("street").outdoor("day")
                        .props(B("house_c", 110, 232),
                        B("house_a", 650, 232),
                        B("tower_glass", 1000, 232),
                        B("billboard", 330, 232).id("billboard"),
                        B("door_glass", 1000, 232),
                        P("tree", 70, 252).fd(12),
                        P("tree", 530, 252).fd(12),
                        P("bush", 610, 252).fd(12),
                        P("bus_stop", 440, 266).fd(14),
                        P("lamp_post", 180, 252).fd(8),
                        P("lamp_post", 760, 252).fd(8),
                        P("traffic_light", 820, 252).id("yard_light").fd(8),
                        P("bin", 870, 262).fd(12),
                        P("flowerbed", 1180, 258).fd(12),
                        P((g.has("captcha_done") ? "turnstile_mint" : "turnstile_red"), 1000, 262).id("turnstile").solid(false)).light(820, 252, "blink").labels(L("ПУСТЬ ИИ", 330, 136, 18, c(0.2f, 0.3f, 0.8f)), L("СДЕЛАЕТ ВСЁ", 330, 158, 18, c(0.2f, 0.3f, 0.8f)), L("ЗА ТЕБЯ!", 330, 178, 14, c(0.8f, 0.2f, 0.3f)), L("ПОДДЕРЖКА", 1000, 124, 13, PartyGfx.WHITE), L("ДАТА-ЦЕНТР 5 км", 440, 212, 9, c(0.2f, 0.2f, 0.25f)))
                        .npcs(npc("smoker", "npc_operator", 640, 300)).trigger(950, 250, 100, 30, "captcha")
                        .exits(ex(r(-20, 232, 20, 168), "yard", v(1560, 320), "left"),
                        ex(r(975, 218, 50, 14), "lobby", v(480, 420), "up", "captcha_done", "Турникет не пускает. На экране: «Докажите, что вы не робот».")).enc("spam", "popup");
            }
            case "lobby":
            {
                List<PartyRoom.Npc> lobbyNpcs = new ArrayList<>(Arrays.asList(npc("fox", "npc_banned2", 700, 372)));
                if (g.has("captcha_spare")) {
                    lobbyNpcs.add(npc("captcha_npc", "captcha_npc", 380, 300));
                }
                return new PartyRoom.Def().size(960).floor(0, 200, 960, 240).music("office").bg("w_lobby", "lobby", r(0, 200, 960, 240), 60)
                        .props(B("poster_blue", 70, 150),
                        B("poster_red", 340, 150),
                        B((g.has("ticket_ok") ? "door_glass" : "door_metal"), 480, 202),
                        B("number_board", 730, 130),
                        R("rug_red", 480, 430),
                        P("plant_big", 30, 236).fd(12),
                        P("robot_desk", 210, 228).solid(false),
                        P("reception", 210, 262).id("reception").fd(28),
                        P("cooler", 890, 236).id("cooler").fd(12),
                        P("queue_chairs", 640, 330).id("chairs").fd(16),
                        P("queue_chairs", 790, 330).id("chairs").fd(16),
                        P("stanchion", 560, 286).fd(6),
                        P("stanchion", 660, 286).fd(6),
                        P("stanchion", 760, 286).fd(6),
                        P("stanchion", 860, 286).fd(6),
                        P("plant", 930, 430).fd(12)).rope(560, 660, 252).rope(660, 760, 252).rope(760, 860, 252).labels(L("МЫ РЯДОМ", 70, 112, 8, PartyGfx.WHITE), L("ВАШ ЗВОНОК", 340, 112, 7, c(0.3f, 0.1f, 0.1f)), L("ОБСЛУЖИВАЕТСЯ: 7", 730, 122, 13, c(1, 0.4f, 0.3f)), L("ВАШ НОМЕР: 4815162342", 730, 140, 10, c(0.8f, 0.8f, 0.8f)), L("ОПЕНСПЕЙС", 480, 96, 11, c(0.3f, 0.3f, 0.35f)))
                        .npcs(lobbyNpcs.toArray(new PartyRoom.Npc[0])).disk(60, 392)
                        .exits(ex(r(450, 440, 60, 20), "street2", v(1000, 266), "down"),
                        ex(r(455, 186, 50, 16), "support", v(60, 330), "right", "ticket_ok", "Дверь в опенспейс заперта. Табличка: «Только с талоном. Талон в терминале на ресепшене»."));
            }
            case "support":
            {
                return new PartyRoom.Def().size(1280).floor(0, 200, 1280, 220).music("office").bg("w_office", "office", r(0, 200, 1280, 220), 60)
                        .props(B("whiteboard", 300, 160),
                        B("clock", 640, 100),
                        B("window_day", 820, 150),
                        B("window_day", 920, 150),
                        B("door_wood", 1230, 202),
                        P("cabinet", 60, 236).fd(12),
                        P("cabinet", 110, 236).fd(12),
                        P("printer", 1060, 232).fd(12),
                        P("plant_big", 1140, 236).fd(12),
                        P("cooler", 530, 236).fd(12),
                        P("office_desk", 240, 290).fd(26),
                        P("office_desk_off", 460, 290).fd(26),
                        P("office_desk", 680, 290).id("op_desk").fd(26),
                        P("office_desk", 900, 290).fd(26),
                        P("office_desk_off", 240, 390).fd(26),
                        P("office_desk", 460, 390).fd(26),
                        P("office_desk", 1100, 380).id("case").fd(26),
                        P("plant", 1250, 410).fd(12)).labels(L("SLA: 999 дней", 300, 146, 9, c(0.2f, 0.3f, 0.7f)), L("МОДЕРАТОР", 1230, 96, 11, c(0.3f, 0.2f, 0.15f)), L("ДЕЛА", 1100, 298, 10, c(0.15f, 0.15f, 0.15f)))
                        .npcs(npc("op1", "npc_operator", 240, 262), npc("op2", "npc_operator", 900, 262), npc("op3", "npc_operator", 600, 404)).diary(790, 340, 2)
                        .exits(ex(r(-20, 200, 20, 220), "lobby", v(480, 232), "down"),
                        ex(r(1205, 186, 50, 16), "office", v(320, 420), "up")).enc("ticket", "popup");
            }
            case "office":
            {
                boolean modHere = !g.has("moderator_kill");
                return new PartyRoom.Def().size(640).floor(60, 200, 520, 240).music("office").bg("w_mod", "mod", r(60, 200, 520, 240), 40)
                        .props(B("clock", 320, 92),
                        B("banner", 250, 160),
                        B("banner", 390, 160),
                        B("door_metal", 520, 202),
                        R("rug_mod", 320, 420),
                        P("bookcase", 150, 236).id("binders").fd(14),
                        P("plant_big", 570, 240).fd(12),
                        P("big_desk", 320, 300).id("mod_desk").fd(34)).labels(L("СЛУЖЕБНЫЙ", 520, 88, 10, c(0.9f, 0.8f, 0.6f)), L("ПРАВИЛА ЕСТЬ ПРАВИЛА", 320, 60, 11, c(0.9f, 0.8f, 0.6f)))
                        .npcs(npc("owl", "npc_owl", 320, 262).show(modHere))
                        .exits(ex(r(290, 440, 60, 20), "support", v(1230, 232), "down"),
                        ex(r(495, 186, 50, 16), "outskirts", v(60, 320), "right", "pass", "Служебный выход. Заперт на пропуск."));
            }
            case "outskirts":
            {
                return new PartyRoom.Def().size(1600).floor(0, 232, 1600, 168).music("outskirts").outdoor("night")
                        .props(B("house_n", 106, 232),
                        B("house_n", 330, 232),
                        B("house_n", 640, 232),
                        B("house_n", 864, 232),
                        B("house_n", 1250, 232),
                        B("house_n", 1480, 232),
                        P("kiosk", 210, 250).id("kiosk").fd(14),
                        P("control_box", 500, 252).id("control_box").fd(10),
                        P("vending", 730, 252).id("vending").fd(12),
                        P("bus_stop", 1140, 268).id("stop").fd(14),
                        P("traffic_light", 300, 252).id("traffic").fd(8),
                        P("traffic_light", 900, 252).id("traffic").fd(8),
                        P("traffic_light", 1380, 252).id("traffic").fd(8),
                        P("lamp_post", 600, 252).fd(8),
                        P("lamp_post", 1000, 252).fd(8),
                        P("bin", 790, 262).fd(12),
                        P("tree_dark", 40, 252).fd(12)).light(300, 252, "puzzle", 0).light(900, 252, "puzzle", 1).light(1380, 252, "puzzle", 2).light(600, 252, "lamp").light(1000, 252, "lamp").light(730, 260, "cold").labels(L("ПЕЧАТЬ", 210, 160, 10, PartyGfx.WHITE), L("ОКРАИНА", 1140, 170, 10, c(0.9f, 0.9f, 0.9f)), L("7", 506, 218, 10, c(0.2f, 0.2f, 0.2f)))
                        .npcs(npc("electric", "npc_electric", 440, 300), npc("stray", "npc_stray", 1160, 300).show(!g.has("cat_friend"))).disk(580, 340)
                        .exits(ex(r(-20, 232, 20, 168), "office", v(520, 232), "down"),
                        ex(r(1600, 232, 20, 168), "dc_gate", v(60, 320), "right")).enc("hotfix", "hotfix", "popup");
            }
            case "dc_gate":
            {
                List<PartyRoom.Prop> gateProps = new ArrayList<>(Arrays.asList(B("dc_front", 1090, 232), P("tree_dark", 120, 252).fd(12), P("tree_dark", 420, 252).fd(12), P("bin", 480, 262).fd(12), P("booth", 600, 266).id("booth").fd(20), P("lamp_post", 800, 252).fd(8)));
                for (int k = 0; k < 25; k++) {
                    gateProps.add(0, B("fence", 18 + (k * 36), 232));
                }
                List<PartyRect> solids = new ArrayList<>();
                if (!g.has("gate_open")) {
                    solids.add(r(700, 232, 16, 168));
                }
                return new PartyRoom.Def().size(1280).floor(0, 232, 1280, 168).music("hall").outdoor("gate")
                        .props(gateProps).solids(solids.toArray(new PartyRect[0])).barrier(!g.has("gate_open")).light(800, 252, "lamp").labels(L("УЗЕЛ ДЦ-5", 1090, 140, 14, c(0.8f, 0.8f, 0.8f))).talk(690, 232, 36, 168, "gate")
                        .npcs(npc("guard", "npc_guard", 650, 310), npc("courier2", "npc_courier", 300, 330).show(g.has("moderator_done")), npc("cat2", "npc_stray", 980, 300).show(g.has("cat_friend"))).disk(500, 350)
                        .exits(ex(r(-20, 232, 20, 168), "outskirts", v(1550, 320), "left"),
                        ex(r(1062, 218, 56, 14), "corridor", v(60, 290), "right"));
            }
            case "corridor":
            {
                List<PartyRoom.Prop> cp = new ArrayList<>(Arrays.asList(B("plate", 175, 170).id("sign")));
                for (float x : new float[]{60.0f, 116.0f, 232.0f, 288.0f, 344.0f, 400.0f, 610.0f, 666.0f, 722.0f, 778.0f, 834.0f, 960.0f, 1016.0f, 1072.0f, 1128.0f, 1184.0f}) {
                    String rid = (x == 722.0f ? "rack" : ((x == 1016.0f ? "rack_panel" : "")));
                    cp.add(P("rack0", x, 250).id(rid).fd(14).anim("rack0", "rack1").rate(1.3f + ((x % 3.0f) * 0.4f)));
                }
                cp.add(P("robot0", 520, 290).id("bot").fd(12).anim("robot0", "robot1").rate(1.5f));
                List<PartyRoom.Npc> cnpcs = new ArrayList<>();
                if (g.has("hotfix_spare")) {
                    cnpcs.add(npc("hotfix_npc", "hotfix_npc", 880, 330));
                }
                return new PartyRoom.Def().size(1280).floor(0, 220, 1280, 150).music("hall").bg("w_server", "server", r(0, 220, 1280, 150), 70)
                        .props(cp)
                        .npcs(cnpcs.toArray(new PartyRoom.Npc[0])).labels(L("SSH", 175, 174, 14), L("ПАНЕЛЬ", 1016, 116, 9, GREEN)).disk(300, 320).trigger(860, 220, 40, 150, "bug")
                        .exits(ex(r(-20, 220, 20, 150), "dc_gate", v(1090, 256), "down"),
                        ex(r(1280, 220, 20, 150), "cooling", v(60, 300), "right", "racks_ok", "Дверь в холодильную на электрозамке. Табличка: «Сначала выровняй панель стоек. Все зелёные. С.»")).enc(g.has("bug_done") ? new String[]{"bug"} : new String[0]);
            }
            case "cooling":
            {
                boolean cool = g.has("cool");
                List<PartyRoom.Prop> vp = new ArrayList<>();
                for (int k = 0; k < 3; k++) {
                    String key = String.format("valve_%s", new String[]{"a", "b", "c"}[k]);
                    vp.add(B((g.flag(key) ? "valve_on" : "valve_off"), 300 + (k * 80), 206).id(key));
                }
                return new PartyRoom.Def().size(960).floor(0, 220, 960, 160).music("hall").bg("w_cool", "cool", r(0, 220, 960, 160), 70)
                        .props(vp)
                        .props(B("plate", 145, 170).id("cool_note"),
                        B("number_board", 600, 150).id("thermo"),
                        B("fan0", 700, 140).anim("fan0", "fan1").rate((cool ? 4.0f : 14.0f)),
                        B("fan0", 810, 140).anim("fan0", "fan1").rate((cool ? 4.5f : 15.0f)),
                        B((cool ? "door_open" : "door_metal"), 900, 222),
                        P("cooling_unit", 50, 256).fd(14),
                        P("cooling_unit", 560, 256).fd(14)).labels(L("ЗАПИСКА", 145, 174, 10), L("A", 300, 156, 12, PartyGfx.WHITE), L("B", 380, 156, 12, PartyGfx.WHITE), L("C", 460, 156, 12, PartyGfx.WHITE)).temp(600, 108).disk(40, 340).diary(760, 330, 3)
                        .exits(ex(r(-20, 220, 20, 160), "corridor", v(1230, 300), "left"),
                        ex(r(875, 206, 50, 16), "legacy", v(320, 420), "up", "cool", "Дверь не открывается. Табло: «ПЕРЕГРЕВ. Доступ закрыт»."));
            }
            case "legacy":
            {
                boolean open = g.flag("door_open");
                List<PartyRoom.Exit> exits = new ArrayList<>(Arrays.asList(ex(r(290, 440, 60, 20), "cooling", v(900, 244), "down")));
                if (open) {
                    exits.add(ex(r(295, 186, 50, 16), "hall", v(70, 300), "right"));
                }
                return new PartyRoom.Def().size(640).floor(40, 200, 560, 240).music("hall").bg("w_legacy", "legacy", r(40, 200, 560, 240), 40)
                        .props(B((open ? "door_open" : "door_wood"), 320, 202).id("door"),
                        B("plate", 520, 150).id("sign_legacy"),
                        B("clock", 180, 100),
                        P("shelf", 70, 236).fd(14),
                        P("cabinet", 120, 236).fd(12),
                        P("trash", 170, 236).id("trash").fd(12),
                        P("old_terminal", 446, 244).id("terminal").fd(22),
                        P("cabinet", 570, 236).fd(12),
                        P("papers", 180, 340).id("papers").fd(12),
                        P("crate", 90, 430).fd(22),
                        P("crate", 560, 430).fd(22)).labels(L("ЛЕГАСИ", 520, 154, 11)).disk(520, 380)
                        .exits(exits.toArray(new PartyRoom.Exit[0]));
            }
            case "secret":
            {
                return new PartyRoom.Def().size(640).floor(200, 230, 240, 170).music("").bg("w_red", "red", r(200, 230, 240, 170), 90)
                        .props().talk(230, 210, 180, 24, "charlie").talk(200, 210, 30, 24, "headwall").talk(410, 210, 30, 24, "headwall")
                        .exits(ex(r(440, 310, 40, 50), "bedroom", v(62, 420), "right"));
            }
            case "hall":
            {
                boolean spared = g.has("boss_spare");
                List<PartyRoom.Prop> hallProps = new ArrayList<>();
                for (int k = 0; k < 7; k++) {
                    hallProps.add(B((k % 2 == 0 ? "mon_a" : "mon_b"), 210 + (k * 200), 222).id(new String[]{"mon1", "", "mon2", "", "mon3", "", ""}[k]));
                }
                hallProps.add(P("self_desk", 1440, 272).fd(24));
                hallProps.add(P("can_pile", 1360, 300).fd(10));
                if (!g.has("boss_done")) {
                    hallProps.add(P("boss_seat", 1440, 250).draw(() -> PartyRooms.custom(w, "boss")).solid(false));
                }
                if (g.has("friday")) {
                    hallProps.add(B("door_open", 1560, 222));
                }
                List<PartyRoom.Exit> hallExits = new ArrayList<>(Arrays.asList(ex(r(-20, 220, 20, 140), "legacy", v(320, 232), "down")));
                if (g.has("friday")) {
                    hallExits.add(ex(r(1535, 206, 50, 16), "core", v(60, 300), "right"));
                }
                PartyRoom.Def hall = new PartyRoom.Def().size(1600).floor(0, 220, 1600, 140).music((spared && !g.has("friday") ? "" : "hall")).bg("w_hall", "hall", r(0, 220, 1600, 140), 70)
                        .props(hallProps)
                        .npcs(npc("selfnpc", "npc_self", 1500, 310).show(spared && !g.has("friday")), npc("cat2", "npc_stray", 1300, 330).show(g.has("cat_friend") && spared)).labels(g.has("friday") ? new PartyRoom.Label[]{L("ЯДРО", 1560, 116, 11, c(1, 0.4f, 0.4f))} : new PartyRoom.Label[0])
                        .exits(hallExits.toArray(new PartyRoom.Exit[0])).trigger(1230, 220, 30, 140, "boss").codeRain(true);
                if (spared) {
                    hall.disk = v(1300, 250);
                }
                return hall;
            }
            case "core":
            {
                return new PartyRoom.Def().size(960).floor(0, 220, 960, 160).music((!g.has("core_seen") ? "" : "hall")).bg("w_core", "core", r(0, 220, 960, 160), 40)
                        .props(P("crate_srv", 40, 250).fd(22),
                        P("crate_srv", 140, 250).fd(22),
                        P("rack0", 640, 250).fd(14).anim("rack0", "rack1").rate(3.0f)).solids(r(780, 226, 150, 56)).talk(300, 186, 300, 34, "counter")
                        .npcs(npc("selfnpc", "npc_self", 250, 300), npc("cat2", "npc_stray", 200, 350).show(g.has("cat_friend"))).disk(96, 330).trigger(690, 220, 24, 160, "autodeploy")
                        .exits(ex(r(-20, 220, 20, 160), "hall", v(1540, 300), "left"));
            }
        }
        return new PartyRoom.Def();
    }

    private static final List<String> LOW = Arrays.asList("SSH", "ЗАПИСКА", "ЛЕГАСИ", "ОБСЛУЖИВАЕТСЯ: 7", "ВАШ НОМЕР: 4815162342");

    private static int c(float r, float g, float b) { return PartyGfx.rgb(r, g, b); }

    static PartyRoom.Def def(PartyWorld w, String room) {
        PartyRoom.Def d = room.equals("party") ? party(w) : base(w, room);
        for (PartyRoom.Npc n : d.npcs) if (n.hat < 0 && HATS.containsKey(n.id)) n.hat(HATS.get(n.id));
        for (int k = 0; k < d.labels.size(); k++) {
            PartyRoom.Label l = d.labels.get(k);
            if (LOW.contains(l.s)) d.labels.set(k, L(l.s, l.x, l.y - 14, l.size, l.col));
            else if (room.equals("cafe")) d.labels.set(k, L(l.s, 236, l.y, l.size, l.col));
        }
        if (room.equals("cafe")) for (PartyRoom.Prop p : d.props) if (p.s.equals("menu_board")) p.p.x = 236;
        switch (room) {
            case "bedroom": d.talk(500, 372, 70, 40, "balloons"); break;
            case "flat": d.talk(400, 170, 160, 34, "garland"); break;
            case "yard": d.npcs(npc("mizunya", "npc_mizunya", 440, 310)); break;
            case "street2": d.npcs(npc("gorilla", "npc_gorilla", 160, 372)); break;
            case "cafe": menuUp(d); d.labels(L("торт 25 ★", 236, 130, 10, PartyGame.GOLD)); break;
        }
        if (room.equals("yard")) for (PartyRoom.Npc n : d.npcs) if (n.id.equals("mizunya")) n.hat(5);
        return d;
    }

    private static void menuUp(PartyRoom.Def d) {
        float[] ys = {82, 94, 106, 118};
        for (int k = 0; k < 4; k++) {
            PartyRoom.Label l = d.labels.get(k);
            d.labels.set(k, L(l.s, l.x, ys[k], l.size, l.col));
        }
    }

    private static PartyRoom.Def party(PartyWorld w) {
        PartyGame g = w.game;
        PartyRoom.Def d = new PartyRoom.Def().size(960).floor(0, 200, 960, 200).music("party").bg("w_flat", "wood", r(0, 200, 960, 200), 60)
                .floors("kitchen", 0, 200, 272, 200)
                .props(B("window_night", 260, 140), B("mirror", 580, 192), B("door_wood", 890, 202), R("rug_red", 480, 386),
                        P("fridge", 46, 230).id("p_fridge").fd(18), P("stove", 104, 230).fd(16), P("counter", 170, 230).fd(16),
                        P("lamp", 740, 232).fd(10), P("plant", 940, 230).fd(12),
                        P("kitchen_table", 480, 330).fd(34).draw(() -> table(w)))
                .solids(r(396, 292, 168, 38), r(800, 204, 56, 18)).talk(396, 286, 168, 56, "cake").talk(800, 200, 60, 34, "p_gifts").talk(400, 170, 160, 34, "p_banner");
        d.npcs(npc("p_grandma", "npc_grandma", 250, 262).hat(0), npc("p_kid", "npc_kid", 336, 366).hat(2), npc("p_barista", "npc_barista", 640, 274).hat(1),
                npc("p_bear", "npc_banned1", 700, 364).hat(3), npc("p_fox", "npc_banned2", 770, 300).hat(4), npc("p_guard", "npc_guard", 880, 352).hat(5),
                npc("p_courier", "npc_courier", 170, 362).hat(1), npc("p_owl", "npc_owl", 600, 372).hat(2).show(!g.flag("moderator_kill")),
                npc("p_smoker", "npc_operator", 236, 344).hat(4), npc("p_mizunya", "npc_mizunya", 820, 384).hat(5), npc("p_electric", "npc_electric", 340, 268).hat(3),
                npc("p_cat", "tilcayo", 480, 378).hat(5), npc("p_stray", "npc_stray", 540, 384).show(g.flag("cat_friend")),
                npc("p_boss", "npc_self", 480, 266).hat(3).show(PartyStory.friends(g)));
        d.exits(ex(r(865, 186, 50, 16), "party", v(890, 230), "down", "never", "Куда? Гости пришли. Сначала торт."));
        return d;
    }

    private static void table(PartyWorld w) {
        PartyGfx g = w.g;
        g.rect(400, 292, 160, 38, c(0.5f, 0.36f, 0.24f));
        g.rect(396, 288, 168, 14, c(0.98f, 0.95f, 0.9f));
        for (int k = 0; k < 5; k++) g.rect(396 + k * 34, 302, 10, 8, c(0.98f, 0.95f, 0.9f));
        for (float x : new float[]{414f, 532f}) {
            g.rect(x - 8, 290, 16, 6, c(0.86f, 0.86f, 0.92f));
            g.rect(x + 10, 284, 6, 10, PartyDeco.COLOURS[(int) x % 6]);
        }
        PartyDeco.cake(g, 480, 300, 2, !w.game.flag("cake_done"), w.t);
    }

    static void custom(PartyWorld w, String what) {
        if (!what.equals("boss")) return;
        PartyPaint.self(w, 1440, 244, 1f, (w.t % 4f) > 0.2f ? "-_-" : "o_o");
        PartyDeco.cake(w.g, 1376, 262, 1, true, w.t);
    }

    static void under(PartyWorld w, String room) {
        PartyGfx g = w.g;
        switch (room) {
            case "bedroom": for (int k = 0; k < 4; k++) g.rect(36 - (k % 2) * 2, 396 + k * 8, 2, 6, c(0.22f, 0.16f, 0.12f)); break;
            case "cafe": case "legacy": g.rect(290, 440, 60, 20, c(0.3f, 0.2f, 0.14f)); break;
            case "lobby": g.rect(450, 440, 60, 20, c(0.5f, 0.5f, 0.52f)); break;
            case "office": g.rect(290, 440, 60, 20, c(0.35f, 0.12f, 0.14f)); break;
            case "secret": {
                g.rect(440, 310, 40, 50, c(0.2f, 0.12f, 0.14f));
                android.graphics.Bitmap ct = w.tex("charlie");
                if (ct != null) {
                    float sw = ct.getWidth() * 0.72f, sh = ct.getHeight() * 0.72f, px = 320 - sw * 0.5f;
                    g.rect(px - 8, 102, sw + 16, sh + 16, c(0.85f, 0.66f, 0.25f));
                    g.frame(px - 8, 102, sw + 16, sh + 16, c(0.55f, 0.4f, 0.12f), 4f);
                    g.tex(ct, px, 110, sw, sh);
                }
                g.text("№1", 320, 214, 12, c(0.9f, 0.8f, 0.6f), true);
                break;
            }
            case "cooling":
                PartyPaint.pipe(g, 86, 0, 960, c(0.5f, 0.6f, 0.7f));
                PartyPaint.pipe(g, 104, 0, 960, c(0.4f, 0.5f, 0.62f));
                break;
            case "corridor":
                PartyPaint.cables(g, 372, 0, 1280);
                PartyPaint.pipe(g, 76, 0, 1280, c(0.35f, 0.38f, 0.42f));
                break;
            case "core": core(w); break;
        }
    }

    private static void core(PartyWorld w) {
        PartyGfx g = w.g;
        float t = w.t;
        g.rect(296, 52, 368, 118, c(0.25f, 0.25f, 0.3f));
        g.rect(300, 56, 360, 110, c(0.02f, 0.05f, 0.03f));
        float pct = Math.min(37f + t * 0.6f, 99f);
        g.text("МИГРАЦИЯ", 480, 84, 16, (t % 1f) < 0.5f ? c(1f, 0.4f, 0.4f) : c(0.7f, 0.2f, 0.2f), true);
        g.rect(320, 96, 320, 16, c(0.15f, 0.15f, 0.17f));
        g.rect(320, 96, 320 * pct / 100f, 16, c(0.9f, 0.3f, 0.3f));
        g.text((int) pct + "%   " + PartyTr.t("РЕВЬЮ: 0"), 480, 136, 14, c(0.85f, 0.85f, 0.85f), true);
        g.text(PartyTr.t("строк:") + " " + (4815162 + (int) (t * 1000f)), 480, 156, 12, PartyGfx.darkened(GREEN, 0.2f), true);
        g.rect(0, 190, 960, 26, c(0.2f, 0.2f, 0.24f));
        g.rect(0, 190, 960, 4, c(0.32f, 0.32f, 0.36f));
        for (int k = 0; k < 18; k++) {
            float bx = (k * 60f + t * 70f) % 1080f - 60f;
            g.tex(w.prop("crate"), bx, 170, 28, 28);
            g.text("✓", bx + 14, 188, 12, GREEN, true);
        }
    }

    static void behind(PartyWorld w, String room) {
        PartyGfx g = w.g;
        float t = w.t;
        if (w.def.temp != null) {
            int temp = PartyStory.temperature(w.game);
            g.text(temp + " °C", w.def.temp.x, w.def.temp.y + 22, 22, temp == 18 ? MINT : c(1f, 0.35f, 0.3f), true);
        }
        switch (room) {
            case "bedroom": PartyDeco.garland(g, 44, 596, 46, 24); break;
            case "flat":
                PartyDeco.garland(g, 270, 840, 66, 30);
                PartyDeco.banner(g, 480, 178, "С ДНЁМ РОЖДЕНИЯ", 12);
                break;
            case "yard":
                PartyDeco.balloon(g, 116, 176, 0, t, 40, 2);
                PartyDeco.balloon(g, 184, 180, 1, t, 36, 2);
                break;
            case "cafe": PartyDeco.garland(g, 44, 596, 46, 22); break;
            case "party":
                PartyDeco.garland(g, 0, 480, 66, 34);
                PartyDeco.garland(g, 480, 960, 66, 34);
                PartyDeco.banner(g, 480, 120, "С ДНЁМ РОЖДЕНИЯ, НАРЕЗАННЫЙ!", 15);
                for (int k = 0; k < 10; k++) PartyDeco.balloon(g, 230 + k * 64 + (k % 2) * 10, 166 - (k % 3) * 10, k, t, 30, 2);
                int[] cols = {PartyDeco.COLOURS[0], PartyDeco.COLOURS[1], PartyDeco.COLOURS[3], PartyDeco.COLOURS[2]};
                float[][] boxes = {{804, 200, 28, 22}, {832, 206, 24, 16}, {814, 186, 20, 14}, {838, 192, 18, 14}};
                for (int k = 0; k < 4; k++) {
                    float[] b = boxes[k];
                    g.rect(b[0], b[1], b[2], b[3], cols[k]);
                    g.rect(b[0] + b[2] * 0.5f - 2, b[1], 4, b[3], c(1f, 0.95f, 0.7f));
                    g.rect(b[0], b[1] + b[3] * 0.4f, b[2], 3, c(1f, 0.95f, 0.7f));
                }
                break;
        }
    }

    static void over(PartyWorld w, String room) {
        PartyGfx g = w.g;
        float t = w.t;
        switch (room) {
            case "bedroom":
                g.text("BAN", 432, 186, 16, (t % 1.2f) < 0.6f ? c(1f, 0.6f, 0.6f) : c(0.8f, 0.3f, 0.3f), true);
                PartyPaint.pool(g, 430, 230, 70, c(1f, 0.3f, 0.3f));
                for (int k = 0; k < 4; k++) PartyDeco.balloon(g, 512 + k * 16, 384 - (k % 2) * 14, k, t, 36, 2);
                break;
            case "core":
                if (!w.game.flag("autodeploy_done")) g.tex(w.tex("autodeploy_" + (int) (t * 3f) % 2), 780, 110 + (float) Math.sin(t * 2f) * 2f, 160, 160);
                PartyPaint.pool(g, 855, 280, 90, c(1f, 0.3f, 0.3f));
                break;
            case "party":
                for (int k = 0; k < 3; k++) {
                    PartyPaint.pool(g, 480 + (float) Math.sin(t * 1.3f + k * 2.1f) * 220, 330, 60, PartyDeco.COLOURS[(k * 2 + (int) (t * 0.5f)) % 6]);
                }
                break;
        }
    }
}
