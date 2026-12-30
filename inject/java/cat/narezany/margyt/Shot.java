package cat.narezany.margyt;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Range;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Shot {
    private Shot() {}

    private static boolean looked;

    public static boolean sharp(boolean theirs) { return theirs || !Version.LITE && !DevicePerformance.light(); }

    static void look(Context from) {
        if (looked || Version.LITE || from == null) return;
        looked = true;
        final Context context = from.getApplicationContext();
        Net.away("camera list", () -> {
            try {
                CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
                Set<String> ids = new LinkedHashSet<>(Arrays.asList(manager.getCameraIdList()));
                JSONArray open = new JSONArray(ids), all = new JSONArray();
                for (int i = 0; i < 10; i++) ids.add(String.valueOf(i));
                for (String id : ids) all.put(one(manager, id));
                File folder = context.getExternalFilesDir(null);
                if (folder != null) Net.save(new File(folder, "margy-camera.json"), new JSONObject().put("model", Build.MODEL).put("open", open).put("all", all).toString().getBytes("UTF-8"));
            } catch (Throwable error) {
                Diary.note("camera list: " + error);
            }
        });
    }

    private static final String TRIED = "camera_wide_tried";
    private static final int RUNNING = 3, PATIENCE = 3;

    private static volatile WeakReference<Object> camera = new WeakReference<>(null);
    private static volatile String mainId, wideId;
    private static volatile float low = 1f, high = 1f;
    private static volatile boolean measured, behind, swapped, sour, proved;
    private static volatile long swappedAt;

    private static Range<Float> zoom(CameraCharacteristics about) {
        return Build.VERSION.SDK_INT < 30 ? null : about.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
    }

    private static boolean faces(CameraCharacteristics about, int way) {
        Integer facing = about.get(CameraCharacteristics.LENS_FACING);
        return facing != null && facing == way;
    }

    static String pick(String id, float from, String[] others, float[] lows) {
        if (from < 1f) return id;
        String best = null;
        float least = .95f;
        for (int i = 0; i < others.length; i++) if (!others[i].equals(id) && lows[i] > 0f && lows[i] < least) { best = others[i]; least = lows[i]; }
        return best;
    }

    private static void measure(CameraManager manager, String id) throws Exception {
        measured = true;
        mainId = id;
        Range<Float> own = zoom(manager.getCameraCharacteristics(id));
        if (own == null) return;
        low = own.getLower();
        high = own.getUpper();
        String[] others = new String[8];
        float[] lows = new float[others.length], highs = new float[others.length];
        for (int i = 0; i < others.length; i++) {
            others[i] = String.valueOf(i);
            try {
                CameraCharacteristics about = manager.getCameraCharacteristics(others[i]);
                Range<Float> range = faces(about, CameraCharacteristics.LENS_FACING_BACK) ? zoom(about) : null;
                if (range != null) { lows[i] = range.getLower(); highs[i] = range.getUpper(); }
            } catch (Throwable closed) {
                lows[i] = 0f;
            }
        }
        String found = pick(id, low, others, lows);
        if (found == null || found.equals(id)) return;
        wideId = found;
        int at = Arrays.asList(others).indexOf(found);
        low = lows[at];
        high = highs[at];
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        return context == null ? null : context.getSharedPreferences(Margy.PREFS, 0);
    }

    private static String stamp() { return Version.MOD + "/" + Version.TIKTOK + ":"; }

    private static int tried(SharedPreferences prefs) {
        String kept = prefs.getString(TRIED, "");
        return kept.startsWith(stamp()) ? Integer.parseInt(kept.substring(stamp().length())) : 0;
    }

    public static String camera(Object from, String id) {
        try {
            camera = new WeakReference<>(from);
            swapped = false;
            Context context = Margy.context();
            SharedPreferences prefs = prefs();
            if (id == null || context == null || prefs == null || Version.LITE) return id;
            CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            behind = faces(manager.getCameraCharacteristics(id), CameraCharacteristics.LENS_FACING_BACK);
            if (!behind) return id;
            if (!measured) measure(manager, id);
            if (!id.equals(mainId) || low >= 1f) return id;
            if (wideId != null) {
                long now = SystemClock.elapsedRealtime();
                if (!proved && swappedAt != 0L && now - swappedAt < 6000L) sour = true;
                int tried = tried(prefs);
                if (sour || tried >= PATIENCE) { Diary.note("camera: wide is off, " + tried); return id; }
                prefs.edit().putString(TRIED, stamp() + (tried + 1)).commit();
                swappedAt = now;
                proved = false;
                swapped = true;
                Object handler = value(from, "LJ");
                if (handler instanceof Handler) for (long wait : new long[] {900L, 2500L, 5000L}) ((Handler) handler).postDelayed(Shot::now, wait);
            }
            Object settings = value(from, "LIZIZ");
            Field wide = field(settings, "LLJLLL");
            if (wide != null) wide.setBoolean(settings, true);
            for (String limit : new String[] {"LLLZ", "LLLLZLLLI"}) {
                Field held = field(settings, limit);
                if (held != null && held.getType() == float.class) held.setFloat(settings, -1f);
            }
            return swapped ? wideId : id;
        } catch (Throwable error) {
            Diary.note("camera choice: " + error);
            swapped = false;
            return id;
        }
    }

    private static final java.util.Map<String, Field> FIELDS = new java.util.concurrent.ConcurrentHashMap<>();

    private static Field field(Object from, String name) {
        if (from == null) return null;
        String key = from.getClass().getName() + "#" + name;
        Field known = FIELDS.get(key);
        if (known != null) return known;
        for (Class<?> type = from.getClass(); type != null; type = type.getSuperclass()) try {
            Field found = type.getDeclaredField(name);
            found.setAccessible(true);
            FIELDS.put(key, found);
            return found;
        } catch (NoSuchFieldException up) {
            continue;
        }
        return null;
    }

    private static Object value(Object from, String name) throws Exception {
        Field found = field(from, name);
        return found == null ? null : found.get(from);
    }

    private static boolean running(Object from) throws Exception { return Integer.valueOf(RUNNING).equals(value(from, "LJJLIIIJJIZ")); }

    static float least() { return low; }

    static float most() { return high; }

    static float now() {
        try {
            Object from = camera.get();
            if (from == null || !behind || Build.VERSION.SDK_INT < 30 || !running(from)) return 0f;
            if (swapped && !proved) {
                proved = true;
                SharedPreferences prefs = prefs();
                if (prefs != null) prefs.edit().remove(TRIED).apply();
                Diary.note("camera: " + wideId + " instead of " + mainId);
            }
            if (low >= 1f || wideId != null && !swapped) return 0f;
            Object zoom = value(value(from, "LJJLIIJ"), "LJIIZILJ");
            return zoom instanceof Float ? Math.max(low, (Float) zoom) : 0f;
        } catch (Throwable error) {
            return 0f;
        }
    }

    private static Method zooms;
    private static volatile int turn;
    private static volatile String trouble = "";

    static void zoom(final float to) {
        final Object from = camera.get();
        final float start = now();
        if (from == null || start <= 0f) return;
        try {
            Object handler = value(from, "LJ");
            if (zooms == null || !zooms.getDeclaringClass().isInstance(from))
                for (Method one : from.getClass().getMethods())
                    if (one.getName().equals("p3") && one.getParameterTypes().length == 2 && one.getParameterTypes()[0] == float.class) { zooms = one; one.setAccessible(true); }
            if (!(handler instanceof Handler) || zooms == null) return;
            Object mode = value(from, "LJJLIIJ");
            Field range = field(mode, "LJIJ");
            final Object limits = range == null ? null : range.get(mode);
            if (range != null && (!(limits instanceof Range) || ((Range<?>) limits).getLower() instanceof Float && (Float) ((Range<?>) limits).getLower() > low)) range.set(mode, new Range<>(low, high));
            final int mine = ++turn, steps = Math.max(1, Math.min(7, Math.round(Math.abs(to - start) / .13f)));
            for (int i = 1; i <= steps; i++) {
                final float at = i == steps ? to : start * (float) Math.pow(to / start, i / (float) steps);
                ((Handler) handler).postDelayed(() -> {
                    if (mine != turn) return;
                    try { if (running(from)) zooms.invoke(from, at, null); } catch (Throwable error) { trouble = String.valueOf(error.getCause() == null ? error : error.getCause()); Diary.note("zoom: " + trouble); }
                }, (i - 1) * 34L);
            }
            ((Handler) handler).postDelayed(() -> {
                if (mine != turn) return;
                float reached = now();
                String second = reached > 0f && Math.abs(reached - to) > .11f ? straight(from, to) : "";
                told(from, to, start, reached, String.valueOf(limits), second);
            }, steps * 34L + 160L);
        } catch (Throwable error) {
            Diary.note("zoom: " + error);
        }
    }

    private static String straight(Object from, float to) {
        try {
            Object mode = value(from, "LJJLIIJ"), builder = value(mode, "LIZLLL");
            if (!(builder instanceof android.hardware.camera2.CaptureRequest.Builder) || Build.VERSION.SDK_INT < 30) return "no request";
            ((android.hardware.camera2.CaptureRequest.Builder) builder).set(android.hardware.camera2.CaptureRequest.CONTROL_ZOOM_RATIO, to);
            for (Method one : mode.getClass().getMethods()) {
                if (!one.getName().equals("LJJJJJL") || one.getParameterTypes().length != 1 || one.getParameterTypes()[0] != android.hardware.camera2.CaptureRequest.Builder.class) continue;
                one.setAccessible(true);
                Object done = one.invoke(mode, builder);
                boolean well = Boolean.TRUE.equals(value(done, "LIZ"));
                Field held = field(mode, "LJIIZILJ");
                if (well && held != null) held.setFloat(mode, to);
                return well ? "straight" : "refused: " + value(done, "LIZIZ");
            }
            return "no way in";
        } catch (Throwable error) {
            return String.valueOf(error.getCause() == null ? error : error.getCause());
        }
    }

    private static void told(Object from, float asked, float before, float reached, String limits, String second) {
        try {
            Context context = Margy.context();
            File folder = context == null ? null : context.getExternalFilesDir(null);
            if (folder == null) return;
            byte[] said = new JSONObject().put("camera", swapped ? wideId : mainId).put("running", running(from)).put("asked", asked).put("before", before).put("reached", reached).put("after", now()).put("second", second)
                    .put("limits", limits).put("own", low + ".." + high).put("trouble", trouble).toString().getBytes("UTF-8");
            Net.away("camera report", () -> Net.save(new File(folder, "margy-zoom.json"), said));
        } catch (Throwable error) {
            Diary.note("zoom report: " + error);
        }
    }

    private static JSONObject one(CameraManager manager, String id) throws Exception {
        JSONObject out = new JSONObject().put("id", id);
        try {
            CameraCharacteristics about = manager.getCameraCharacteristics(id);
            out.put("facing", String.valueOf(about.get(CameraCharacteristics.LENS_FACING)));
            out.put("focal", Arrays.toString(about.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)));
            out.put("fps", Arrays.toString(about.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)));
            if (Build.VERSION.SDK_INT >= 30) out.put("zoom", String.valueOf(about.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)));
        } catch (Throwable error) {
            out.put("closed", error.getClass().getSimpleName() + ": " + error.getMessage());
        }
        return out;
    }
}
