package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Random;
import java.util.WeakHashMap;

final class InkWeather implements SensorEventListener {

    interface Cloud {
        boolean seen();
        void lean(float x, float kick);
        boolean drip();
    }

    private static final InkWeather ONE = new InkWeather();
    private static final WeakHashMap<Cloud, Boolean> CLOUDS = new WeakHashMap<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Random LUCK = new Random();
    private static final long BEAT = 2600L;

    private static SensorManager sensors;
    private static boolean awake, listening, primed;
    private static float slowX, slowY, lean, told;

    private InkWeather() {}

    static void add(Cloud cloud) {
        CLOUDS.put(cloud, Boolean.TRUE);
        MAIN.removeCallbacks(CHECK);
        MAIN.postDelayed(CHECK, 220L);
    }

    private static final Runnable CHECK = () -> { if (awake && !listening) listen(!seen().isEmpty()); };

    static float now() { return lean; }

    private static final Runnable TICK = new Runnable() {
        @Override public void run() {
            if (!awake) return;
            MAIN.postDelayed(this, BEAT);
            ArrayList<Cloud> seen = seen();
            listen(!seen.isEmpty());
            if (seen.isEmpty() || LUCK.nextFloat() > .4f) return;
            java.util.Collections.shuffle(seen, LUCK);
            for (Cloud one : seen) if (one.drip()) return;
        }
    };

    private static ArrayList<Cloud> seen() {
        ArrayList<Cloud> out = new ArrayList<>();
        for (Cloud one : CLOUDS.keySet().toArray(new Cloud[0])) if (one != null && one.seen()) out.add(one);
        return out;
    }

    static void resumed(Activity activity) {
        MAIN.removeCallbacks(TICK);
        awake = Design.margy() && !Version.LITE && Motion.enabled(activity) && !Calm.on() && !saving(activity);
        if (!awake) { listen(false); return; }
        if (sensors == null) sensors = (SensorManager) activity.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        MAIN.postDelayed(TICK, 700L);
    }

    static void paused() {
        awake = false;
        MAIN.removeCallbacks(TICK);
        listen(false);
    }

    private static boolean saving(Context context) {
        try {
            android.os.PowerManager power = (android.os.PowerManager) context.getSystemService(Context.POWER_SERVICE);
            return power != null && power.isPowerSaveMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void listen(boolean on) {
        if (on == listening || sensors == null) return;
        try {
            if (on) {
                Sensor sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                if (sensor == null) return;
                primed = false;
                listening = sensors.registerListener(ONE, sensor, SensorManager.SENSOR_DELAY_UI);
            } else {
                listening = false;
                sensors.unregisterListener(ONE);
            }
        } catch (Throwable error) {
            Diary.detail("ink weather: " + error);
        }
    }

    @Override public void onSensorChanged(SensorEvent event) {
        float x = event.values[0] / 9.81f, y = event.values[1] / 9.81f;
        if (!primed) {
            primed = true;
            slowX = x;
            slowY = y;
        }
        float jolt = y - slowY;
        slowX += (x - slowX) * .22f;
        slowY += (y - slowY) * .22f;
        lean = Ink.clamp(-slowX * 1.15f, -.6f, .6f);
        float kick = Math.abs(jolt) > .07f ? Ink.clamp(jolt, -.7f, .7f) : 0f;
        if (Math.abs(lean - told) < .014f && kick == 0f) return;
        told = lean;
        for (Cloud one : CLOUDS.keySet().toArray(new Cloud[0])) if (one != null && one.seen()) one.lean(lean, kick);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
