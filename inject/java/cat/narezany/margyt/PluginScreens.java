package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class PluginScreens {

    private static final Map<Class<?>, Field[]> known = new HashMap<>();

    private PluginScreens() {}

    static int forget(Object plugin, Activity activity, View decor) {
        int dropped = 0;
        for (Field field : maps(plugin.getClass())) {
            try {
                Object value = field.get(Modifier.isStatic(field.getModifiers()) ? null : plugin);
                if (!(value instanceof WeakHashMap)) continue;
                WeakHashMap<?, ?> map = (WeakHashMap<?, ?>) value;
                List<Object> gone = new ArrayList<>();
                for (Object key : map.keySet()) if (belongs(key, activity, decor)) gone.add(key);
                for (Object key : gone) {
                    map.remove(key);
                    dropped++;
                }
            } catch (Throwable ignored) {
            }
        }
        return dropped;
    }

    private static Field[] maps(Class<?> type) {
        Field[] ready = known.get(type);
        if (ready != null) return ready;
        List<Field> found = new ArrayList<>();
        for (Class<?> each = type; each != null && each != Object.class; each = each.getSuperclass()) {
            for (Field field : each.getDeclaredFields()) {
                if (!Map.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    found.add(field);
                } catch (Throwable ignored) {
                }
            }
        }
        ready = found.toArray(new Field[0]);
        known.put(type, ready);
        return ready;
    }

    private static boolean belongs(Object key, Activity activity, View decor) {
        if (key == activity) return true;
        if (!(key instanceof View)) return false;
        View view = (View) key;
        if (decor != null && (view == decor || view.getRootView() == decor)) return true;
        Context context = view.getContext();
        for (int depth = 0; depth < 12 && context instanceof ContextWrapper; depth++) {
            if (context == activity) return true;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return false;
    }
}
