package cat.narezany.margyt;

import android.view.View;
import android.view.ViewGroup;
import java.util.WeakHashMap;

/** Track new children without depending on the host's (often obfuscated) AndroidX listener. */
final class ListRows implements View.OnLayoutChangeListener, View.OnAttachStateChangeListener,
        android.view.ViewTreeObserver.OnScrollChangedListener {
    interface Added { void onRow(View row); }
    private final ViewGroup list;
    private final Added added;
    private final WeakHashMap<View, Boolean> visible = new WeakHashMap<>();
    private boolean pass;
    private android.view.ViewTreeObserver observer;

    static void watch(ViewGroup list, Added added) {
        ListRows rows = new ListRows(list, added);
        list.addOnAttachStateChangeListener(rows);
        if (list.isAttachedToWindow()) rows.onViewAttachedToWindow(list);
    }

    private ListRows(ViewGroup list, Added added) {
        this.list = list;
        this.added = added;
    }

    @Override public void onViewAttachedToWindow(View v) {
        scan(false);
        list.addOnLayoutChangeListener(this);
        observer = list.getViewTreeObserver();
        observer.addOnScrollChangedListener(this);
    }

    @Override public void onViewDetachedFromWindow(View v) {
        if (observer != null && observer.isAlive()) observer.removeOnScrollChangedListener(this);
        list.removeOnLayoutChangeListener(this);
        observer = null;
        visible.clear();
    }

    @Override public void onScrollChanged() { if (list.isShown()) scan(true); }

    @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        scan(true);
    }

    private void scan(boolean notify) {
        pass = !pass;
        for (int i = 0; i < list.getChildCount(); i++) {
            View row = list.getChildAt(i);
            if (visible.put(row, pass) == null && notify) added.onRow(row);
        }
        java.util.Iterator<Boolean> it = visible.values().iterator();
        while (it.hasNext()) if (it.next() != pass) it.remove();
    }
}
