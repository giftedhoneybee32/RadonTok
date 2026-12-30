package cat.narezany.margyt;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.Arrays;
import java.util.Map;

final class Glyphs {
    private Glyphs() {}

    static final String KEY = "glyphs", MUSIC = "glyphs_music";
    static final int MANY = 8, BRIGHT = 4095;
    private static final String SERVICE = "com.nothing.thirdparty", FACE = "com.nothing.thirdparty.IGlyphService";
    private static final int FRAME = 1, OPEN = 2, CLOSE = 3, REGISTER = 5, REGISTER_MATRIX = 6, MATRIX = 9, CLOSE_MATRIX = 10;
    private static final long STEP = 33L, REST = 20000L;

    static final class Phone {
        final String device;
        final int size, side;
        final int[][] zones;
        final int[] bar;

        Phone(String device, int size, int side, int[][] zones, int[] bar) {
            this.device = device;
            this.size = size;
            this.side = side;
            this.zones = zones;
            this.bar = bar;
        }
    }

    static int[] run(int from, int to) {
        int[] out = new int[to - from + 1];
        for (int i = 0; i < out.length; i++) out[i] = from + i;
        return out;
    }

    static Phone phone(String maker, String model) {
        if (maker == null || model == null || !maker.equalsIgnoreCase("nothing")) return null;
        if (model.equals("A063")) return new Phone("A063", 15, 0, new int[][] {{0}, {1}, {2}, {3}, {4}, {5}, {6}, run(7, 14)}, run(7, 14));
        if (model.equals("A065") || model.equals("AIN065"))
            return new Phone(model, 33, 0, new int[][] {{0}, {1}, {2}, run(3, 10), run(11, 18), {19, 20}, {21, 22, 23}, {24}, run(25, 32)}, run(3, 18));
        if (model.equals("A142") || model.equals("A142P")) return new Phone(model, 26, 0, new int[][] {run(0, 7), run(8, 15), run(16, 23), {24}, {25}}, run(0, 23));
        if (model.equals("A069P")) return new Phone("A069P", 169, 13, null, null);
        if (model.equals("A069")) return new Phone("A069", 6, 0, new int[][] {{0}, {1}, {2}, {3}, {4}, {5}}, run(0, 5));
        if (model.contains("A059")) return new Phone("A059", 36, 0, new int[][] {run(0, 6), run(7, 13), run(14, 19), run(20, 25), run(26, 30), run(31, 35)}, run(0, 19));
        if (model.contains("A024")) return new Phone("A024", 625, 25, null, null);
        if (model.contains("A009P")) return new Phone("A009P", 4, 0, new int[][] {{0}, {1}, {2}, {3}}, run(0, 3));
        return null;
    }

    private static final Phone HERE = phone(Build.MANUFACTURER, Build.MODEL);
    private static Boolean on, music;
    private static volatile boolean refused;

    static boolean here() { return HERE != null && !Version.LITE; }

    static boolean refused() { return refused; }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
    }

    static boolean on() {
        if (!here()) return false;
        if (on != null) return on;
        SharedPreferences p = prefs();
        if (p == null) return false;
        return on = p.getBoolean(KEY, false);
    }

    static void set(boolean value) {
        on = value;
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(KEY, value).apply();
        BeatHaptics.update();
        if (!here()) return;
        if (value) flash(); else hand().post(Glyphs::leave);
    }

    static boolean music() {
        if (!on()) return false;
        if (music != null) return music;
        SharedPreferences p = prefs();
        if (p == null) return false;
        return music = p.getBoolean(MUSIC, false);
    }

    static void setMusic(boolean value) {
        music = value;
        SharedPreferences p = prefs();
        if (p != null) p.edit().putBoolean(MUSIC, value).apply();
        BeatHaptics.update();
    }

    private static final Map<View, Boolean> HEARTS = new ViewMap<>();
    private static final int[] AT = new int[2];
    private static long touchedAt;
    private static float downX, downY, tapX, tapY;

    static void touched(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = event.getRawX();
            downY = event.getRawY();
        } else if (action == MotionEvent.ACTION_UP && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) < 36f) {
            tapX = downX;
            tapY = downY;
            touchedAt = SystemClock.uptimeMillis();
        }
    }

    private static boolean tapped(View icon) {
        if (SystemClock.uptimeMillis() - touchedAt > 1200L) return false;
        icon.getLocationOnScreen(AT);
        float near = 40f * icon.getResources().getDisplayMetrics().density;
        return tapX > AT[0] - near && tapX < AT[0] + icon.getWidth() + near && tapY > AT[1] - near && tapY < AT[1] + icon.getHeight() + near;
    }

    static void painted(View icon, boolean liked) {
        if (icon == null || !on()) return;
        Boolean was = HEARTS.put(icon, liked);
        if (was != null && !was && liked && tapped(icon)) flash();
    }

    private static volatile long flashedAt;
    private static volatile float flashing = -1f, wanted;
    private static volatile boolean loading;

    static void flash() {
        long now = SystemClock.uptimeMillis();
        if (!on() || now - flashedAt < 700L) return;
        flashedAt = now;
        flashing = 0f;
        wake();
    }

    static void progress(int percent) {
        if (!on()) return;
        wanted = Math.max(.02f, Math.min(1f, percent / 100f));
        loading = true;
        wake();
    }

    static void finished(boolean well) {
        if (!loading) return;
        loading = false;
        if (!well) return;
        flashedAt = 0L;
        flash();
    }

    private static final float[] peaks = new float[MANY];
    private static volatile float[] bands = new float[MANY];
    private static volatile long bandsAt;

    static void sound(byte[] fft, int rate) {
        int n = fft.length;
        float bin = rate / 1000f / n;
        if (bin <= 0f) return;
        float[] from = {60f, 7000f, 160f, 380f, 800f, 1700f, 3600f, 30f}, to = {160f, 13000f, 380f, 800f, 1700f, 3600f, 7000f, 75f}, now = new float[MANY];
        for (int i = 0; i < MANY; i++) {
            float sum = 0f;
            int count = 0;
            for (int k = Math.max(1, (int) (from[i] / bin)); k < n / 2 && k * bin <= to[i]; k++) {
                float re = fft[2 * k], im = fft[2 * k + 1];
                sum += Math.sqrt(re * re + im * im);
                count++;
            }
            float loud = count == 0 ? 0f : sum / count;
            peaks[i] = Math.max(2.5f, Math.max(loud, peaks[i] * .992f));
            float part = Math.max(0f, Math.min(1f, (loud / peaks[i] - .34f) / .60f));
            now[i] = (float) Math.pow(part, 1.5f);
        }
        bands = now;
        bandsAt = SystemClock.uptimeMillis();
        wake();
    }

    static int[] lamps(Phone phone, float flash, float part, float[] heard) {
        int[] out = new int[phone.size];
        for (int z = 0; z < phone.zones.length; z++) {
            float burst = 0f;
            if (flash >= 0f) {
                float off = flash - (.24f + z * .085f);
                burst = off <= 0f ? Math.min(1f, flash / .06f) : (float) Math.exp(-off / .11f);
            }
            float power = Math.max(burst, heard[z % MANY]);
            for (int lamp : phone.zones[z]) out[lamp] = Math.max(out[lamp], level(power));
        }
        if (part > 0f) for (int i = 0; i < phone.bar.length; i++) {
            float filled = Math.max(0f, Math.min(1f, part * phone.bar.length - i));
            out[phone.bar[i]] = Math.max(out[phone.bar[i]], level(filled));
        }
        return out;
    }

    static int level(float power) { return power < .02f ? 0 : Math.round(BRIGHT * Math.min(1f, power)); }

    static int[] picture(Phone phone, float flash, float part, float[] heard) {
        int side = phone.side;
        int[] out = new int[side * side];
        float half = (side - 1) / 2f;
        float beat = flash < 0f ? 0f : (float) (1.0 + .22 * Math.sin(Math.min(1f, flash / .5f) * Math.PI * 2)) * Math.min(1f, flash / .12f);
        float fade = flash < 0f ? 0f : Math.max(0f, Math.min(1f, (1.3f - flash) / .35f));
        for (int y = 0; y < side; y++) for (int x = 0; x < side; x++) {
            float dx = (x - half) / half, dy = (y - half) / half, power = 0f;
            if (beat > .05f && fade > 0f) {
                float hx = dx * 1.55f / beat, hy = -dy * 1.55f / beat + .12f, a = hx * hx + hy * hy - 1f;
                if (a * a * a - hx * hx * hy * hy * hy <= 0f) power = fade;
            }
            if (part > 0f) {
                double far = Math.hypot(dx, dy), turn = (Math.atan2(dx, -dy) / (Math.PI * 2) + 1) % 1;
                if (far > .78 && far < 1.02) power = Math.max(power, turn <= part ? 1f : .12f);
            }
            if (flash < 0f && part <= 0f) {
                int column = Math.min(MANY - 1, x * MANY / side);
                float tall = heard[column] * side;
                if (Math.abs(y - half) <= tall / 2f && tall > .6f) power = Math.max(power, .35f + .65f * heard[column]);
            }
            out[y * side + x] = level(power);
        }
        return out;
    }

    private static HandlerThread thread;
    private static Handler hand;

    private static synchronized Handler hand() {
        if (hand == null) {
            thread = new HandlerThread("margyt-glyphs", android.os.Process.THREAD_PRIORITY_DISPLAY);
            thread.start();
            hand = new Handler(thread.getLooper());
        }
        return hand;
    }

    private static volatile boolean going;
    private static IBinder remote;
    private static boolean bound, ready, open;
    private static long beganAt, stepped;
    private static float filled;
    private static final float[] heard = new float[MANY];
    private static int[] last;

    private static final ServiceConnection LINK = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            hand().post(() -> {
                remote = service;
                register();
                wake();
            });
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            hand().post(() -> { remote = null; ready = open = false; });
        }
    };

    private static final Runnable LEAVE = Glyphs::leave;

    private static void wake() {
        if (going) return;
        going = true;
        hand().post(Glyphs::step);
    }

    private static boolean connect() {
        if (ready) return true;
        if (bound) return false;
        Context context = Margy.context();
        if (context == null || refused) return false;
        beganAt = SystemClock.uptimeMillis();
        try {
            Intent to = new Intent("com.nothing.thirdparty.bind_glyphservice").setComponent(new ComponentName(SERVICE, "com.nothing.thirdparty.GlyphService"));
            bound = context.bindService(to, LINK, Context.BIND_AUTO_CREATE);
            if (!bound) { refused = true; Diary.note("glyphs: no service"); }
        } catch (Throwable error) {
            refused = true;
            Diary.note("glyphs: " + error);
        }
        return false;
    }

    private static void register() {
        try {
            Parcel said = HERE.side > 0 ? call(REGISTER_MATRIX, HERE.device) : call(REGISTER, "test", HERE.device);
            ready = said.readInt() != 0;
            said.recycle();
            refused = !ready;
            Diary.note("glyphs: " + HERE.device + (ready ? " ready" : " refused"));
        } catch (Throwable error) {
            refused = true;
            Diary.note("glyphs: " + error);
        }
    }

    private static Parcel call(int code, String... words) throws Exception {
        Parcel in = Parcel.obtain(), out = Parcel.obtain();
        try {
            in.writeInterfaceToken(FACE);
            for (String word : words) in.writeString(word);
            remote.transact(code, in, out, 0);
            out.readException();
            return out;
        } finally {
            in.recycle();
        }
    }

    private static void show(int[] frame) throws Exception {
        if (Arrays.equals(frame, last)) return;
        last = frame;
        if (HERE.side == 0 && !open) { call(OPEN).recycle(); open = true; }
        Parcel in = Parcel.obtain(), out = Parcel.obtain();
        try {
            in.writeInterfaceToken(FACE);
            in.writeIntArray(frame);
            remote.transact(HERE.side > 0 ? MATRIX : FRAME, in, out, 0);
            out.readException();
            open = true;
        } finally {
            in.recycle();
            out.recycle();
        }
    }

    private static void step() {
        hand().removeCallbacks(LEAVE);
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(.1f, stepped == 0L ? .033f : (now - stepped) / 1000f);
        stepped = now;
        if (!on() || Watch.here() == null) { rest(); return; }
        if (!connect()) {
            if (refused || now - beganAt > 3000L) { rest(); return; }
            hand().postDelayed(Glyphs::step, STEP);
            return;
        }
        float flash = flashing;
        if (flash >= 0f) {
            flash += dt;
            flashing = flash > 1.35f ? -1f : flash;
        }
        filled += ((loading ? wanted : 0f) - filled) * Math.min(1f, dt * 9f);
        boolean fresh = music() && now - bandsAt < 400L;
        float[] loud = bands;
        boolean busy = flashing >= 0f || loading || fresh;
        for (int i = 0; i < MANY; i++) {
            float want = fresh ? loud[i] : 0f;
            heard[i] += (want - heard[i]) * Math.min(1f, dt * (want > heard[i] ? 34f : 9f));
            busy |= heard[i] > .02f;
        }
        try {
            float part = loading ? filled : 0f;
            show(HERE.side > 0 ? picture(HERE, flashing, part, heard) : lamps(HERE, flashing, part, heard));
        } catch (Throwable error) {
            Diary.note("glyphs: " + error);
            ready = open = false;
            rest();
            return;
        }
        if (busy) hand().postDelayed(Glyphs::step, STEP); else rest();
    }

    private static void rest() {
        going = false;
        stepped = 0L;
        flashing = -1f;
        Arrays.fill(heard, 0f);
        dark();
        hand().removeCallbacks(LEAVE);
        hand().postDelayed(LEAVE, REST);
    }

    private static void dark() {
        last = null;
        if (!open || remote == null) return;
        open = false;
        try {
            call(HERE.side > 0 ? CLOSE_MATRIX : CLOSE).recycle();
        } catch (Throwable error) {
            Diary.detail("glyphs: " + error);
        }
    }

    private static void leave() {
        if (going) return;
        dark();
        if (bound) {
            try { Margy.context().unbindService(LINK); } catch (Throwable ignored) { }
        }
        bound = ready = false;
        remote = null;
    }
}
