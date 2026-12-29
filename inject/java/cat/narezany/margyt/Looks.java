package cat.narezany.margyt;

import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.widget.TextView;

/** One shared colour mark plus separate slots for users with custom fonts. */
public final class Looks {

    static final int MOST = 65;

    private Looks() {}

    /** index in this run's table -> uid */
    private static final String[] slots = new String[MOST];
    private static volatile int taken = 1;

    public static int[] of(String uid) {
        return Account.self(uid) ? Gradient.current() : null;
    }

    // ------------------------------------------------------ the mark a name carries

    private static char first() {
        return Badges.looksFirst();
    }

    /** The character that stands for this account's gradient, if it has one. */
    public static synchronized String mark(String uid) {
        if (!Account.self(uid)) return "";
        if (Gradient.current() == null && NickFonts.mineWorn().isEmpty()) return "";
        for (int i = 1; i < taken; i++) {
            if (uid.equals(slots[i])) return String.valueOf((char) (first() + i));
        }
        if (taken == MOST) return "";
        slots[taken] = uid;
        return String.valueOf((char) (first() + taken++));
    }

    public static boolean isMark(char c) {
        return c >= first() && c < first() + MOST;
    }

    public static String font(char c) {
        int at = c - first();
        if (at <= 0 || at >= taken) return null;
        return NickFonts.of(slots[at]);
    }

    public static int[] colours(char c) {
        int at = c - first();
        return at > 0 && at < taken && Account.self(slots[at]) ? Gradient.current() : null;
    }

    // ------------------------------------------------------------ the drawing

    /** A tag of its own, so nothing here is mistaken for another part's. */
    // A character span is discarded with the old text when an inbox cell is recycled.
    static void span(TextView view,android.text.SpannableStringBuilder text,char mark){
        int end=text.length();
        while(end>0 && (text.charAt(end-1)==' '||Badges.isMark(text.charAt(end-1))))end--;
        final int[] palette=colours(mark);
        if(end==0||palette==null||palette.length<2)return;
        float width=view.getPaint().measureText(text.subSequence(0,end).toString());
        if(width<=0)return;
        final Shader shader=new LinearGradient(0,0,width,0,palette,null,Shader.TileMode.CLAMP);
        text.setSpan(new android.text.style.CharacterStyle(){
            @Override public void updateDrawState(android.text.TextPaint paint){
                if(colours(mark)==palette)paint.setShader(shader);
            }
        },0,end,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static final int PAINTED = 0x4D61726C;

    public static void paint(TextView view, int[] colours) {
        paint(view, colours, view == null ? null : view.getText());
    }

    /** `text` is what the view is about to show: measured instead of what it shows now. */
    public static void paint(TextView view, int[] colours, CharSequence text) {
        if (view == null || colours == null || colours.length < 2) return;
        try {
            float width = view.getPaint().measureText(String.valueOf(text == null ? view.getText() : text));
            if (width <= 0) width = view.getWidth();
            if (width <= 0) return;
            view.getPaint().setShader(new LinearGradient(
                    0, 0, width, 0, colours, null, Shader.TileMode.CLAMP));
            view.setTag(PAINTED, Boolean.TRUE);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Take a gradient off a view the mod painted earlier.
     *
     * Lists hand the same view to the next person down, so a gradient left on
     * one would follow somebody who never had it. Only views this painted are
     * touched, so TikTok's own shaders are left alone.
     */
    public static void clear(TextView view) {
        if (view == null) return;
        try {
            if (view.getTag(PAINTED) == null) return;
            view.getPaint().setShader(null);
            view.setTag(PAINTED, null);
        } catch (Throwable ignored) {
        }
    }
}
