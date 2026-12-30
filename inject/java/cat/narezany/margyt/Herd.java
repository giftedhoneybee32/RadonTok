package cat.narezany.margyt;

import android.view.View;

import java.util.ArrayList;

final class Herd<T> {
    private final ArrayList<T> live = new ArrayList<>();

    void add(T item, View host) {
        if (item == null) return;
        if (host == null) { join(item); return; }
        host.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { join(item); }
            @Override public void onViewDetachedFromWindow(View view) { live.remove(item); }
        });
        if (host.isAttachedToWindow()) join(item);
    }

    private void join(T item) { if (!live.contains(item)) live.add(item); }

    void drop(T item) { live.remove(item); }

    boolean isEmpty() { return live.isEmpty(); }

    ArrayList<T> now() { return new ArrayList<>(live); }
}
