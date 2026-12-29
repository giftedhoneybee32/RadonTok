package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class PartyGame {
    interface Scene {
        void update(float dt);
        void draw(PartyGfx g);
    }

    interface Host {
        void close();
        void claimBadge(java.util.function.Consumer<String> answer);
        boolean over();
    }

    static final int MAX_ITEMS = 8, SLOTS = 3;
    static final int MINT = PartyGfx.rgb(0.44f, 0.87f, 0.72f);
    static final int GREEN = PartyGfx.rgb(0.35f, 1.0f, 0.55f);
    static final int GOLD = PartyGfx.rgb(1.0f, 0.82f, 0.36f);
    static final Map<String, Object[]> ITEM_DATA = PartyTale.ITEMS;

    final Context context;
    final Typeface font;
    final PartySfx sfx = new PartySfx();
    final PartyMusic music = new PartyMusic();
    final PartyInput input = new PartyInput();
    final PartyText box;
    final Random rng = new Random();
    final Map<String, Bitmap> tex = new HashMap<>();
    final Host host;

    Scene scene, overlay;
    long frame;

    int cfgMusic = 7, cfgSfx = 8, cfgText = 1, lastSlot = 1;
    boolean cfgShake = true;

    int slot = 1;
    float playTime;
    int hp = 30, maxHp = 30, money = 0;
    List<String> items = new ArrayList<>();
    Map<String, Object> flags = new HashMap<>();
    String room = "";
    PartyVec spawn = new PartyVec(250, 300);
    String facing = "down";

    PartyGame(Context context, Host host) {
        this.context = context;
        this.host = host;
        Typeface f;
        try {
            f = PartyTale.font();
        } catch (Throwable error) {
            f = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        }
        font = f;
        PartyDeco.game = this;
        box = new PartyText(this);
        sfx.load(context);
        loadSettings();
        moveOldSave();
        showScreen("title");
    }

    Bitmap tex(String name) {
        if (tex.containsKey(name)) return tex.get(name);
        Bitmap b = null;
        try (InputStream in = PartyTale.open(name + ".png")) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            b = BitmapFactory.decodeStream(in, null, o);
        } catch (Throwable ignored) {
        }
        tex.put(name, b);
        return b;
    }

    void playMusic(String n) { music.play(n, 0f); }
    void playMusic(String n, float fade) { music.play(n, fade); }

    void pause() {
        input.releaseAll();
        music.pause();
    }

    void resume() { music.resume(); }

    void release() {
        music.release();
        sfx.release();
    }

    void update(float dt) {
        frame++;
        input.frame();
        music.update(dt);
        if (overlay != null) {
            overlay.update(dt);
            return;
        }
        if (scene instanceof PartyWorld || scene instanceof PartyBattle) playTime += dt;
        if (scene != null) scene.update(dt);
        box.update(dt);
    }

    void draw(PartyGfx g) {
        g.rect(0, 0, 640, 480, PartyGfx.BLACK);
        if (scene != null) scene.draw(g);
        box.draw(g);
        if (overlay != null) overlay.draw(g);
    }

    void back() {
        if (overlay == null && scene instanceof PartyScreens && ((PartyScreens) scene).mode.equals("title")) {
            host.close();
            return;
        }
        input.press(PartyInput.CANCEL);
        input.release(PartyInput.CANCEL);
    }

    void showScreen(String mode) { scene = new PartyScreens(this, mode); }

    void openSettings() { overlay = new PartySettings(this); }

    float textSpeed() { return new float[]{0.6f, 1f, 1.7f, 100f}[Math.max(0, Math.min(3, cfgText))]; }

    private SharedPreferences prefs() { return context.getSharedPreferences(PartyTale.PREFS, Context.MODE_PRIVATE); }

    private void loadSettings() {
        SharedPreferences p = prefs();
        cfgMusic = p.getInt("music", 7);
        cfgSfx = p.getInt("sfx", 8);
        cfgText = p.getInt("text", 1);
        cfgShake = p.getBoolean("shake", true);
        lastSlot = p.getInt("last_slot", 1);
        applySettings();
    }

    void applySettings() {
        music.master = 0.45f * cfgMusic / 7f;
        music.refresh();
        sfx.master = cfgSfx / 8f;
    }

    void saveSettings() {
        prefs().edit().putInt("music", cfgMusic).putInt("sfx", cfgSfx).putInt("text", cfgText).putBoolean("shake", cfgShake)
                .putInt("last_slot", lastSlot).apply();
    }

    private void moveOldSave() {
        SharedPreferences p = prefs();
        if (p.contains("save") && !p.contains("slot_1")) p.edit().putString("slot_1", p.getString("save", "{}")).remove("save").apply();
    }

    boolean slotExists(int s) { return prefs().contains("slot_" + s); }

    boolean hasSave() {
        for (int s = 1; s <= SLOTS; s++) if (slotExists(s)) return true;
        return false;
    }

    int continueSlot() {
        if (slotExists(lastSlot)) return lastSlot;
        for (int s = 1; s <= SLOTS; s++) if (slotExists(s)) return s;
        return 1;
    }

    JSONObject slotInfo(int s) {
        if (!slotExists(s)) return null;
        try {
            return new JSONObject(prefs().getString("slot_" + s, "{}"));
        } catch (Throwable error) {
            return null;
        }
    }

    void deleteSlot(int s) { prefs().edit().remove("slot_" + s).apply(); }

    static String timeText(double sec) {
        int m = (int) sec / 60;
        return m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60;
    }

    void newGame(int s) {
        slot = s;
        playTime = 0f;
        hp = 30;
        maxHp = 30;
        items = new ArrayList<>();
        flags = new HashMap<>();
        facing = "down";
        PartyTale.begin(this);
        lastSlot = s;
        saveSettings();
        showScreen("intro");
    }

    void loadGame(int s) {
        JSONObject o = slotInfo(s);
        if (o == null) {
            newGame(s);
            return;
        }
        try {
            slot = s;
            maxHp = o.optInt("max_hp", 30);
            hp = maxHp;
            items = new ArrayList<>();
            JSONArray it = o.optJSONArray("items");
            if (it != null) for (int i = 0; i < it.length(); i++) items.add(it.getString(i));
            money = o.optInt("money", 0);
            flags = new HashMap<>();
            JSONObject f = o.optJSONObject("flags");
            if (f != null) {
                for (Iterator<String> k = f.keys(); k.hasNext(); ) {
                    String key = k.next();
                    flags.put(key, f.get(key));
                }
            }
            room = o.optString("room", "");
            spawn = new PartyVec((float) o.optDouble("x", 250), (float) o.optDouble("y", 300));
            playTime = (float) o.optDouble("time", 0);
            facing = "down";
            lastSlot = s;
            saveSettings();
            startWorld();
        } catch (Throwable error) {
            PartyTale.note("load: " + error);
            newGame(s);
        }
    }

    void saveGame() {
        try {
            JSONObject o = new JSONObject();
            o.put("max_hp", maxHp);
            o.put("items", new JSONArray(items));
            o.put("money", money);
            JSONObject f = new JSONObject();
            for (Map.Entry<String, Object> e : flags.entrySet()) f.put(e.getKey(), e.getValue());
            o.put("flags", f);
            o.put("room", room);
            o.put("x", spawn.x);
            o.put("y", spawn.y);
            o.put("time", playTime);
            o.put("date", android.text.format.DateFormat.format("dd.MM.yyyy HH:mm", System.currentTimeMillis()).toString());
            prefs().edit().putString("slot_" + slot, o.toString()).apply();
            lastSlot = slot;
            saveSettings();
        } catch (Throwable error) {
            PartyTale.note("save: " + error);
        }
    }

    void startWorld() {
        PartyWorld w = new PartyWorld(this);
        scene = w;
        w.enter(room, spawn, facing);
    }

    void startBattle(String enemy) { scene = new PartyBattle(this, enemy); }

    void battleDone(String enemy, String result) { PartyTale.battleDone(this, enemy, result); }

    void gameOver() { showScreen("gameover"); }

    void put(String k, Object v) { flags.put(k, v); }

    boolean has(String k) { return flags.containsKey(k); }

    boolean flag(String k) {
        Object v = flags.get(k);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).intValue() != 0;
        return v != null;
    }

    int num(String k) {
        Object v = flags.get(k);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    String str(String k) {
        Object v = flags.get(k);
        return v == null ? "" : String.valueOf(v);
    }

    float randf(float a, float b) { return a + rng.nextFloat() * (b - a); }
    int randi(int n) { return n <= 0 ? 0 : rng.nextInt(n); }
}
