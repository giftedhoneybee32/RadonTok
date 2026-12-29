package cat.narezany.margyt;

import android.view.View;
import android.view.ViewGroup;

final class InkPage {

    private static final int MOST = 14;

    private InkPage() {}

    static boolean owns(View view) {
        return Design.margy() && view instanceof ViewGroup && ((ViewGroup) view).getChildCount() > 0 && ((ViewGroup) view).getChildAt(0) instanceof InkHead;
    }

    static void leave(View view, float direction, Runnable replace) {
        ViewGroup column = (ViewGroup) view;
        float d = view.getResources().getDisplayMetrics().density;
        InkHead head = (InkHead) column.getChildAt(0);
        head.inside().animate().alpha(0f).setDuration(Thick.time(110L)).start();
        for (int i = 1; i < column.getChildCount(); i++) {
            View one = column.getChildAt(i);
            if (one.getVisibility() != View.VISIBLE) continue;
            one.animate().alpha(0f).translationY(-direction * 12f * d).setStartDelay(0L).setDuration(Thick.time(120L)).setInterpolator(Motion.IN).start();
        }
        view.animate().alpha(1f).setDuration(Thick.time(125L)).withEndAction(() -> {
            replace.run();
            enter(view, direction);
        }).start();
    }

    static void enter(View view, float direction) {
        if (!owns(view)) { view.setAlpha(1f); return; }
        ViewGroup column = (ViewGroup) view;
        float d = view.getResources().getDisplayMetrics().density;
        for (int i = 1, moved = 0; i < column.getChildCount() && moved < MOST; i++) {
            View one = column.getChildAt(i);
            if (one.getVisibility() != View.VISIBLE) continue;
            one.setAlpha(0f);
            one.setTranslationY(direction * 26f * d);
            one.animate().alpha(1f).translationY(0f).setStartDelay(Thick.time(22L * moved++)).setDuration(Thick.time(360L)).setInterpolator(Motion.EMPHASIZED).start();
        }
    }

    static void calm(View view) {
        view.animate().withEndAction(null).cancel();
        view.setAlpha(1f);
        view.setTranslationY(0f);
    }
}
