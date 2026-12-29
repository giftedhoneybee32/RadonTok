package cat.narezany.margyt;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.util.ArrayList;

final class InkFlow extends LinearLayout {

    private int room;
    private int[] xs = new int[0], ys = new int[0];

    InkFlow(Context context) { super(context); }

    void room(int now) {
        if (room == now) return;
        room = now;
        requestLayout();
    }

    @Override public void addView(View child, int index, ViewGroup.LayoutParams params) {
        super.addView(child, index < 0 ? -1 : Math.min(index, getChildCount()), params);
    }

    @Override protected void onMeasure(int width, int height) {
        if (room <= 0) {
            super.onMeasure(width, height);
            return;
        }
        float d = InkTok.d(this);
        int gap = Math.round(6f * d), line = Math.round(7f * d), y = 0;
        int count = getChildCount();
        if (xs.length < count) {
            xs = new int[count];
            ys = new int[count];
        }
        ArrayList<Integer> left = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            child.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            if (child.getMeasuredWidth() > 0 && child.getMeasuredHeight() > 0) left.add(i);
            else xs[i] = ys[i] = 0;
        }
        while (!left.isEmpty()) {
            int x = 0, tall = 0;
            for (int i = 0; i < left.size(); i++) {
                View child = getChildAt(left.get(i));
                if (x > 0 && x + child.getMeasuredWidth() > room) continue;
                xs[left.get(i)] = x;
                ys[left.get(i)] = y;
                x += child.getMeasuredWidth() + gap;
                tall = Math.max(tall, child.getMeasuredHeight());
                left.remove(i--);
            }
            y += tall + (left.isEmpty() ? 0 : line);
        }
        setMeasuredDimension(room, y);
    }

    @Override protected void onLayout(boolean changed, int a, int b, int c, int e) {
        if (room <= 0) {
            super.onLayout(changed, a, b, c, e);
            return;
        }
        for (int i = 0; i < getChildCount() && i < xs.length; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) child.layout(xs[i], ys[i], xs[i] + child.getMeasuredWidth(), ys[i] + child.getMeasuredHeight());
        }
    }
}
