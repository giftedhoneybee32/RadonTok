package cat.narezany.margyt;

import android.graphics.PorterDuff;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

final class InkTalk {

    private static final int BACK = 0x7e0c0831;

    private InkTalk() {}

    static void list(ViewGroup list) {
        int item = InkTok.id(list, "x1q"), hold = InkTok.id(list, "fb4");
        if (item == 0 || hold == 0) return;
        keep(list);
        InkRise.list(list, InkRise.RISE);
        fresh(list, item, hold);
        InkSay.list(list, item);
    }

    private static final int COUNT = 0x7e0c0833;
    private static java.lang.reflect.Method adapter, size;

    private static void fresh(ViewGroup list, int item, int holdId) {
        int now;
        try {
            if (adapter == null) adapter = list.getClass().getMethod("getAdapter");
            Object held = adapter.invoke(list);
            if (held == null) return;
            if (size == null) size = held.getClass().getMethod("getItemCount");
            now = (Integer) size.invoke(held);
        } catch (Throwable none) { return; }
        Object before = list.getTag(COUNT);
        if (before instanceof Integer && (Integer) before == now) return;
        list.setTag(COUNT, now);
        if (!(before instanceof Integer) || now <= (Integer) before || now - (Integer) before > 3 || list.canScrollVertically(1)) return;
        View last = null;
        for (int i = 0; i < list.getChildCount(); i++) {
            View one = list.getChildAt(i);
            if (one.getId() == item && one.getHeight() > 0 && (last == null || one.getBottom() > last.getBottom())) last = one;
        }
        if (!(last instanceof ViewGroup)) return;
        View hold = direct((ViewGroup) last, holdId);
        if (hold == null || hold.getWidth() == 0) return;
        boolean own = last.getWidth() - hold.getRight() < hold.getLeft();
        last.setPivotX(own ? hold.getRight() : hold.getLeft());
        last.setPivotY(hold.getBottom());
        InkRise.start(last, InkRise.POP, 1, 0f);
    }

    private static View direct(ViewGroup row, int id) {
        for (int i = 0; i < row.getChildCount(); i++) if (row.getChildAt(i).getId() == id) return row.getChildAt(i);
        return null;
    }

    static void keep(ViewGroup list) {
        list.setClipChildren(false);
        InkTok.open(list, 3);
        android.graphics.Rect now = list.getClipBounds();
        int over = Math.round(14f * InkTok.d(list));
        if (now == null || now.right != list.getWidth() || now.bottom != list.getHeight() || now.top != -over) list.setClipBounds(new android.graphics.Rect(0, -over, list.getWidth(), list.getHeight()));
    }

    static void plus(View holder) {
        if (!(holder instanceof ViewGroup) || ((ViewGroup) holder).getChildCount() == 0 || !(((ViewGroup) holder).getChildAt(0) instanceof ImageView)) return;
        ImageView icon = (ImageView) ((ViewGroup) holder).getChildAt(0);
        if (icon.getTag(BACK) != null) return;
        icon.setTag(BACK, Boolean.TRUE);
        icon.setColorFilter(Ink.rim(), PorterDuff.Mode.SRC_IN);
        icon.setScaleX(1.24f);
        icon.setScaleY(1.24f);
    }

    static void status(View view) {
        if (!(view instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View one = ((ViewGroup) view).getChildAt(i);
            if (one instanceof TextView && ((TextView) one).getCurrentTextColor() != Ink.rim()) ((TextView) one).setTextColor(Ink.rim());
        }
    }
}
