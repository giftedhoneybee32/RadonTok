package cat.narezany.margyt.textanim;

import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.text.Editable;
import android.text.Layout;
import android.text.NoCopySpan;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import android.text.style.UpdateAppearance;
import android.widget.EditText;

final class Glide {
    static final long TIME = 260L;
    static final int LONGEST = 40;

    static class Hidden extends CharacterStyle implements UpdateAppearance, NoCopySpan {
        private static PorterDuffColorFilter nothing;
        boolean hides = true;

        @Override
        public void updateDrawState(TextPaint paint) {
            if (!hides) return;
            if (nothing == null) nothing = new PorterDuffColorFilter(0, PorterDuff.Mode.SRC);
            paint.setColorFilter(nothing);
            paint.setAlpha(0);
        }
    }

    private Hidden veil;
    private long began;
    private float fromX, fromY;
    private int wasAt = -1, wasLine;
    private float wasX, wasY;

    static int wordStart(CharSequence text, int at) {
        int i = Math.max(0, Math.min(at, text.length()));
        while (i > 0 && !Character.isWhitespace(text.charAt(i - 1))) i--;
        return i;
    }

    static int wordEnd(CharSequence text, int at) {
        int i = Math.max(0, at);
        while (i < text.length() && !Character.isWhitespace(text.charAt(i))) i++;
        return i;
    }

    static float left(EditText view, Layout layout, int at) { return view.getCompoundPaddingLeft() + layout.getPrimaryHorizontal(at); }

    static float base(EditText view, Layout layout, int line) { return view.getTotalPaddingTop() + layout.getLineBaseline(line); }

    void before(EditText view, CharSequence text, int start, long now) {
        wasAt = -1;
        Layout layout = view.getLayout();
        if (layout == null || layout.getText().length() != text.length()) return;
        int at = wordStart(text, start);
        if (at >= text.length() || Character.isWhitespace(text.charAt(at))) return;
        wasAt = at;
        wasLine = layout.getLineForOffset(at);
        wasX = left(view, layout, at);
        wasY = base(view, layout, wasLine);
        if (veil != null && text instanceof Spanned && ((Spanned) text).getSpanStart(veil) == at) {
            float rest = rest(now);
            wasX += (fromX - wasX) * rest;
            wasY += (fromY - wasY) * rest;
        }
    }

    boolean after(EditText view, Editable text, long now) {
        int at = wasAt;
        wasAt = -1;
        if (veil != null) {
            int from = text.getSpanStart(veil), to = from < 0 ? -1 : wordEnd(text, from);
            if (from < 0 || to <= from || wordStart(text, from) != from) stop(text);
            else if (text.getSpanEnd(veil) != to) text.setSpan(veil, from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        Layout layout = view.getLayout();
        if (at < 0 || layout == null || at >= text.length() || layout.getText().length() != text.length() || wordStart(text, at) != at) return false;
        int end = wordEnd(text, at), line = layout.getLineForOffset(at);
        if (end <= at || end - at > LONGEST || line == wasLine || layout.getLineForOffset(end - 1) != line || layout.isRtlCharAt(at)
                || text.getSpans(at, end, ReplacementSpan.class).length > 0) return false;
        stop(text);
        veil = new Hidden();
        began = now;
        fromX = wasX;
        fromY = wasY;
        text.setSpan(veil, at, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return true;
    }

    void stop(Editable text) {
        if (veil == null) return;
        veil.hides = false;
        if (text != null && text.getSpanStart(veil) >= 0) text.removeSpan(veil);
        veil = null;
    }

    boolean running() { return veil != null; }

    boolean done(long now) { return now - began >= TIME; }

    float rest(long now) {
        float left = 1f - Math.max(0f, Math.min(1f, (now - began) / (float) TIME));
        return left * left * left;
    }

    int start(Editable text) { return veil == null ? -1 : text.getSpanStart(veil); }

    int end(Editable text) { return veil == null ? -1 : text.getSpanEnd(veil); }

    float shiftX(float x, long now) { return (fromX - x) * rest(now); }

    float shiftY(float y, long now) { return (fromY - y) * rest(now); }

    static boolean dress(EditText view, Editable text, int from, int to, TextPaint into) {
        into.set(view.getPaint());
        into.setColor(view.getCurrentTextColor());
        for (CharacterStyle style : text.getSpans(from, to, CharacterStyle.class)) {
            if (style instanceof ReplacementSpan) return false;
            if (!(style instanceof Hidden)) style.updateDrawState(into);
        }
        return true;
    }

    void settled(EditText view, Layout layout, Editable text, Canvas canvas, TextPaint paint) {
        int from = start(text), to = Math.min(end(text), layout.getText().length());
        for (int i = from; i >= 0 && i < to; ) {
            int next = Math.max(i + 1, text.nextSpanTransition(i, to, CharacterStyle.class));
            if (text.getSpans(i, next, AnimatedSpan.class).length == 0 && dress(view, text, i, next, paint))
                canvas.drawText(text, i, next, left(view, layout, i), base(view, layout, layout.getLineForOffset(i)), paint);
            i = next;
        }
    }
}
