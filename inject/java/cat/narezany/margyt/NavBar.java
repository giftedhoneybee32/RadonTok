package cat.narezany.margyt;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.Window;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * The bottom bar as one rounded capsule: icons in a row, and the tab you are
 * on opened out into a pill with its name beside the icon.
 *
 * TikTok's bar is not replaced. Its tabs stay where they are and go on doing
 * everything they do -- the double tap that refreshes the feed, the hold that
 * switches accounts, the hold the mod adds to the inbox. What changes is what
 * is seen: the bar draws this over itself, its own tabs are clipped down to
 * nothing, and the strip of colour it lay on is put away for as long as the
 * capsule is worn, so the capsule floats on whatever is behind the bar. And
 * because a tab that is open is wider than one that is not, each of
 * TikTok's tabs is moved and stretched, out of sight, to lie under the place
 * its icon is drawn, so a touch lands on the tab it looks like it lands on.
 *
 * Nothing here is known by a name of TikTok's. The bar is the row of equal,
 * clickable groups at the bottom of the screen with one of them selected; a
 * tab's name, its number and its dot are read off the views TikTok puts in
 * it, in whatever language they are in. The first tab is home, the last is
 * the profile, the one before it the inbox and the one in the middle with no
 * name is the button that makes a video. A tab that is none of those keeps
 * the icon TikTok gave it.
 */
final class NavBar {

    private NavBar() {}

    static final String KEY = "nav_capsule";
    /** Whether the bar stays in sight, dimmed like the rest, while the screen saver is on. */
    static final String KEY_KEEP = "nav_keep_dimmed";
    /** How long a touch where the bar was brings it back for. */
    private static final long PEEK = 5000L;

    static boolean isKept() {
        SharedPreferences prefs = prefs();
        return prefs != null && prefs.getBoolean(KEY_KEEP, false);
    }

    static void setKept(boolean kept) {
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY_KEEP, kept).apply();
    }

    private static final int HOME = 0, FRIENDS = 1, CREATE = 2, INBOX = 3, PROFILE = 4, OTHER = 5, MUSIC = 6;
    private static final String[] MUSIC_WORDS = {"музыка", "music", "музика"};
    private static final String MUSIC_OFF = "M486-333q41 0 70-28.42T585-431v-252h86q12.75 0 21.38-8.68 8.62-8.67 8.62-21.5 0-12.82-8.62-21.32-8.63-8.5-21.38-8.5h-96q-12.75 0-21.37 8.62Q545-725.75 545-713v207q-11-9-26.32-14T486-525q-39.06 0-66.03 27.37-26.97 27.36-26.97 67Q393-391 419.97-362q26.97 29 66.03 29ZM260-200q-24 0-42-18t-18-42v-560q0-24 18-42t42-18h560q24 0 42 18t18 42v560q0 24-18 42t-42 18H260Zm0-60h560v-560H260v560ZM140-80q-24 0-42-18t-18-42v-590q0-12.75 8.68-21.38 8.67-8.62 21.5-8.62 12.82 0 21.32 8.62 8.5 8.63 8.5 21.38v590h590q12.75 0 21.38 8.68 8.62 8.67 8.62 21.5 0 12.82-8.62 21.32Q742.75-80 730-80H140Zm120-740v560-560Z";
    private static final String MUSIC_ON = "M486-333q41 0 70-28.42T585-431v-252h86q12.75 0 21.38-8.68 8.62-8.67 8.62-21.5 0-12.82-8.62-21.32-8.63-8.5-21.38-8.5h-96q-12.75 0-21.37 8.62Q545-725.75 545-713v207q-11-9-26.32-14T486-525q-39.06 0-66.03 27.37-26.97 27.36-26.97 67Q393-391 419.97-362q26.97 29 66.03 29ZM260-200q-24 0-42-18t-18-42v-560q0-24 18-42t42-18h560q24 0 42 18t18 42v560q0 24-18 42t-42 18H260ZM140-80q-24 0-42-18t-18-42v-590q0-12.75 8.68-21.38 8.67-8.62 21.5-8.62 12.82 0 21.32 8.62 8.5 8.63 8.5 21.38v590h590q12.75 0 21.38 8.68 8.62 8.67 8.62 21.5 0 12.82-8.62 21.32Q742.75-80 730-80H140Z";
    private static final String[] FRIEND_WORDS = {"друзья", "friends", "друзі"};

    // Google's Material Symbols, the rounded set, as they are published: a square of 960 with its top at -960.
    private static final String HOME_ON = "M160-200v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23"
            + ".5 56.5T720-120H600q-17 0-28.5-11.5T560-160v-200q0-17-11.5-28.5T520-400h-80q-17 0-28.5 11.5T400-360v"
            + "200q0 17-11.5 28.5T360-120H240q-33 0-56.5-23.5T160-200Z";
    private static final String HOME_OFF = "M240-200h120v-200q0-17 11.5-28.5T400-440h160q17 0 28.5 11.5T600-400v200h120v-360L480-740 240-560v360"
            + "Zm-80 0v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23."
            + "5 56.5T720-120H560q-17 0-28.5-11.5T520-160v-200h-80v200q0 17-11.5 28.5T400-120H240q-33 0-56.5-23.5T1"
            + "60-200Zm320-270Z";
    private static final String FRIENDS_ON = "M40-272q0-34 17.5-62.5T104-378q62-31 126-46.5T360-440q66 0 130 15.5T616-378q29 15 46.5 43.5T680-272v"
            + "32q0 33-23.5 56.5T600-160H120q-33 0-56.5-23.5T40-240v-32Zm698 112q11-18 16.5-38.5T760-240v-40q0-44-2"
            + "4.5-84.5T666-434q51 6 96 20.5t84 35.5q36 20 55 44.5t19 53.5v40q0 33-23.5 56.5T840-160H738ZM360-480q-"
            + "66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47Zm400-160q0 66-47 113t-"
            + "113 47q-11 0-28-2.5t-28-5.5q27-32 41.5-71t14.5-81q0-42-14.5-81T544-792q14-5 28-6.5t28-1.5q66 0 113 4"
            + "7t47 113Z";
    private static final String FRIENDS_OFF = "M40-272q0-34 17.5-62.5T104-378q62-31 126-46.5T360-440q66 0 130 15.5T616-378q29 15 46.5 43.5T680-272v"
            + "32q0 33-23.5 56.5T600-160H120q-33 0-56.5-23.5T40-240v-32Zm800 112H738q11-18 16.5-38.5T760-240v-40q0-"
            + "44-24.5-84.5T666-434q51 6 96 20.5t84 35.5q36 20 55 44.5t19 53.5v40q0 33-23.5 56.5T840-160ZM360-480q-"
            + "66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47Zm400-160q0 66-47 113t-"
            + "113 47q-11 0-28-2.5t-28-5.5q27-32 41.5-71t14.5-81q0-42-14.5-81T544-792q14-5 28-6.5t28-1.5q66 0 113 4"
            + "7t47 113ZM120-240h480v-32q0-11-5.5-20T580-306q-54-27-109-40.5T360-360q-56 0-111 13.5T140-306q-9 5-14"
            + ".5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T440-640q0-33-23.5-56.5T360-720q-33 0-56.5 23.5T280-640q0 33"
            + " 23.5 56.5T360-560Zm0 320Zm0-400Z";
    private static final String INBOX_ON = "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5"
            + " 56.5T800-160H160Zm320-287q5 0 10.5-1.5T501-453l283-177q8-5 12-12.5t4-16.5q0-20-17-30t-35 1L480-520 "
            + "212-688q-18-11-35-.5T160-659q0 10 4 17.5t12 11.5l283 177q5 3 10.5 4.5T480-447Z";
    private static final String INBOX_OFF = "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5"
            + " 56.5T800-160H160Zm640-480L501-453q-5 3-10.5 4.5T480-447q-5 0-10.5-1.5T459-453L160-640v400h640v-400Z"
            + "M480-520l320-200H160l320 200ZM160-640v10-59 1-32 32-.5 58.5-10 400-400Z";
    private static final String PROFILE_ON = "M480-480q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM160-240v-32"
            + "q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-272v32q0 33"
            + "-23.5 56.5T720-160H240q-33 0-56.5-23.5T160-240Z";
    private static final String PROFILE_OFF = "M480-480q-66 0-113-47t-47-113q0-66 47-113t113-47q66 0 113 47t47 113q0 66-47 113t-113 47ZM160-240v-32"
            + "q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-272v32q0 33"
            + "-23.5 56.5T720-160H240q-33 0-56.5-23.5T160-240Zm80 0h480v-32q0-11-5.5-20T700-306q-54-27-109-40.5T480"
            + "-360q-56 0-111 13.5T260-306q-9 5-14.5 14t-5.5 20v32Zm240-320q33 0 56.5-23.5T560-640q0-33-23.5-56.5T4"
            + "80-720q-33 0-56.5 23.5T400-640q0 33 23.5 56.5T480-560Zm0-80Zm0 400Z";
    /** The icon of each kind of tab, open and not. */
    private static final String[][] OUTLINES = {
            {HOME_OFF, HOME_ON}, {FRIENDS_OFF, FRIENDS_ON}, null, {INBOX_OFF, INBOX_ON}, {PROFILE_OFF, PROFILE_ON}, null, {MUSIC_OFF, MUSIC_ON}};
    private static final Path[][] DRAWN = new Path[OUTLINES.length][2];

    /** How long a tab takes to open, in milliseconds. */
    private static final long OPENING = 350L;
    /** How often the colour under the bar is looked at again. */
    private static final long LOOK_AGAIN = 400L;
    private static final int TRIES = 20;
    private static final long BETWEEN = 600L;

    // -------------------------------------------------------------- the switch

    /** Asked on every frame: read from the preferences once, then kept until it is changed here. */
    private static volatile Boolean enabled;

    static boolean isEnabled() {
        if (Version.LITE) return false;
        Boolean known = enabled;
        if (known != null) return known;
        SharedPreferences prefs = prefs();
        if (prefs == null) return true;
        boolean value = prefs.getBoolean(KEY, true);
        enabled = value;
        return value;
    }

    /** After a backup is restored: read the setting again. */
    static void refreshStyle() {
        for (View bar : BARS.keySet()) {
            Capsule c = capsuleOf(bar);
            if (c != null) c.readAt = 0;
            bar.invalidate();
        }
    }

    static void reloadSettings() {
        RadonStyle.reset();
        enabled = null;
    }

    static void setEnabled(boolean on) {
        enabled = on;
        SharedPreferences prefs = prefs();
        if (prefs != null) prefs.edit().putBoolean(KEY, on).apply();
    }

    private static SharedPreferences prefs() {
        Context context = Margy.context();
        if (context == null) return null;
        try {
            return context.getSharedPreferences(Margy.PREFS, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Whether this is a bar the capsule is on, and so one whose background is not to be put back. */
    static boolean wears(View view) {
        Capsule capsule = capsuleOf(view);
        return capsule != null && capsule.worn;
    }

    // ----------------------------------------------------------- finding the bar

    /**
     * The bars the capsule is on. The capsule itself is on the bar, as a tag:
     * it is a drawable, and a drawable keeps the view it is drawn on, so as a
     * value here it kept every bar and its screen alive for good.
     */
    private static final WeakHashMap<View, Boolean> BARS = new WeakHashMap<View, Boolean>();
    private static final int CAPSULE = 0x4D41634E;  // "MAcN"

    private static Capsule capsuleOf(View bar) {
        Object held = bar == null ? null : bar.getTag(CAPSULE);
        return held instanceof Capsule ? (Capsule) held : null;
    }
    private static WeakReference<ViewTreeObserver> watched = new WeakReference<ViewTreeObserver>(null);
    private static WeakReference<View> screen = new WeakReference<View>(null);
    private static long looked;

    private static WeakReference<View> tracked=new WeakReference<>(null);
    private static final int[] location=new int[2];
    private static float downX,downY;
    private static int slop;

    // Observe the original stream. Cancel the native press only after a horizontal drag.
    static boolean drag(Window window,Window.Callback base,Activity activity,MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            View old=tracked.get();
            Capsule prior=capsuleOf(old);
            if(prior!=null)prior.dragging=false;
            tracked.clear();
            if(!Design.glass()||!isEnabled())return false;
            for(View bar:BARS.keySet()){
                Capsule c=capsuleOf(bar);
                if(c==null||!c.worn||c.away>.5f||!bar.isShown()||bar.getRootView()!=window.getDecorView())continue;
                bar.getLocationOnScreen(location);
                float x=event.getRawX()-location[0], y=event.getRawY()-location[1];
                if(y<0||y>=bar.getHeight()||x<0||x>=bar.getWidth()||MusicTab.covered(bar,event))continue;
                tracked=new WeakReference<>(bar);
                downX=event.getRawX();downY=event.getRawY();
                slop=android.view.ViewConfiguration.get(activity).getScaledTouchSlop();
                break;
            }
            return false;
        }
        View bar=tracked.get();
        Capsule c=capsuleOf(bar);
        if(c==null)return false;
        if(action==MotionEvent.ACTION_CANCEL||event.getPointerCount()!=1||!bar.isShown()
                ||!c.worn||!Design.glass()||bar.getRootView()!=window.getDecorView()){
            boolean used=c.dragging;
            c.dragging=false;tracked.clear();c.invalidateSelf();bar.invalidate();
            return used;
        }
        if(!c.dragging){
            float dx=Math.abs(event.getRawX()-downX),dy=Math.abs(event.getRawY()-downY);
            if(action==MotionEvent.ACTION_UP||dy>slop&&dy>=dx){tracked.clear();return false;}
            if(action!=MotionEvent.ACTION_MOVE||dx<=slop||dx<=dy)return false;
            MotionEvent cancel=MotionEvent.obtain(event);
            try{
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                if(!MusicTab.touch(activity,cancel)&&!PresentsTab.touch(activity,cancel))base.dispatchTouchEvent(cancel);
            }finally{cancel.recycle();}
            c.dragging=true;
        }
        bar.getLocationOnScreen(location);
        float x=event.getRawX()-location[0], y=event.getRawY()-location[1];
        float low=Float.MAX_VALUE,high=-Float.MAX_VALUE;
        View hit=null;
        for(Tab tab:c.tabs){
            float center=(tab.left+tab.right)*.5f;
            low=Math.min(low,center);high=Math.max(high,center);
            if(x>=tab.left&&x<tab.right&&tab.view.isEnabled()&&tab.view.isShown())hit=tab.view;
        }
        if(high>=low)c.dropX=Math.max(low,Math.min(x,high));
        c.dropAt=SystemClock.uptimeMillis();
        c.invalidateSelf();bar.postInvalidateOnAnimation();
        if(action==MotionEvent.ACTION_UP){
            c.dragging=false;tracked.clear();
            if(y>=0&&y<bar.getHeight()&&hit!=null)MusicTab.click(hit);
        }
        return true;
    }

    static void peek(android.view.MotionEvent event) {
        if (event.getActionMasked() != android.view.MotionEvent.ACTION_DOWN) return;
        for (View bar : BARS.keySet()) {
            Capsule c = capsuleOf(bar);
            if (c == null || !c.worn || c.awayTo < 1f || !bar.isShown()) continue;
            int[] xy = new int[2];
            bar.getLocationOnScreen(xy);
            float y = event.getRawY() - xy[1];
            if (y >= 0 && y < bar.getHeight()) {
                c.peekUntil = SystemClock.uptimeMillis() + PEEK;
                bar.invalidate();
                bar.postDelayed(bar::invalidate, PEEK + 50L);
            }
        }
    }

    private static final ViewTreeObserver.OnPreDrawListener EVERY_FRAME = () -> {
        try {
            boolean on = isEnabled(), any = false;
            for (View bar : BARS.keySet().toArray(new View[0])) {
                Capsule capsule = capsuleOf(bar);
                if (capsule == null || !bar.isAttachedToWindow()) continue;
                any = true;
                if (on) capsule.settle((ViewGroup) bar);
                else capsule.leave((ViewGroup) bar);
            }
            // TikTok builds the bar again now and then without the screen changing
            View root = screen.get();
            long now = SystemClock.uptimeMillis();
            if (on && !any && root != null && now - looked > 2000L) {
                looked = now;
                look(root, TRIES);
            }
        } catch (Throwable ignored) {
            // a bar taken apart in the middle of a frame is looked at again on the next
        }
        return true;
    };

    /** A screen came up. The bar is put together after it, so it is looked for more than once. */
    static void attach(Activity activity) {
        try {
            if (isEnabled()){
                if(Design.glass()&&activity.getClass().getName().endsWith(".MainActivity"))TouchHook.hook(activity);
                look(activity.getWindow().getDecorView(), 0);
            }
        } catch (Throwable error) {
            Diary.detail("nav bar: " + error);
        }
    }

    private static void look(final View root, final int attempt) {
        try {
            ViewGroup bar = find(root, root, 0);
            if (bar != null) {
                if (capsuleOf(bar) == null) {
                    bar.setTag(CAPSULE, new Capsule(bar.getResources().getDisplayMetrics().density));
                    BARS.put(bar, Boolean.TRUE);
                    Diary.detail("nav bar: " + bar.getChildCount() + " tabs");
                }
                screen = new WeakReference<View>(root);
                ViewTreeObserver next = root.getViewTreeObserver(), old = watched.get();
                if (next != old && next.isAlive()) {
                    if (old != null && old.isAlive()) old.removeOnPreDrawListener(EVERY_FRAME);
                    next.addOnPreDrawListener(EVERY_FRAME);
                    watched = new WeakReference<ViewTreeObserver>(next);
                }
                bar.invalidate();
            } else if (attempt < TRIES) {
                // No asking whether the window is up: on a cold start it is not
                // yet when the screen says it has come, and a wait posted to a
                // view is kept until it is.
                root.postDelayed(() -> look(root, attempt + 1), BETWEEN);
            }
        } catch (Throwable error) {
            Diary.detail("nav bar: " + error);
        }
    }

    static ViewGroup bar(View root) { return find(root, root, 0); }

    private static ViewGroup find(View view, View root, int depth) {
        if (!(view instanceof ViewGroup) || depth > 30 || view.getVisibility() != View.VISIBLE) return null;
        ViewGroup group = (ViewGroup) view;
        if (isBar(group, root)) return group;
        for (int i = 0; i < group.getChildCount(); i++) {
            ViewGroup found = find(group.getChildAt(i), root, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    /** A row of equal clickable groups across the bottom of the screen, one of them selected. */
    private static boolean isBar(ViewGroup group, View root) {
        int wide = group.getWidth(), tall = group.getHeight();
        if (tall <= 0 || wide < root.getWidth() * 0.9f || tall > root.getHeight() * 0.15f) return false;
        int[] at = new int[2], origin = new int[2];
        group.getLocationOnScreen(at);
        root.getLocationOnScreen(origin);
        if (at[1] - origin[1] < root.getHeight() * 0.8f) return false;
        int tabs=0,named=0,span=0;
        for(int i=0;i<group.getChildCount();i++){
            View child=group.getChildAt(i);
            if(!slot(child))continue;
            if(child.getWidth()>wide*.45f||child.getHeight()<tall*.45f)return false;
            span+=child.getWidth();
            tabs++;
            if(name((ViewGroup)child)!=null||child.getContentDescription()!=null)named++;
        }
        return tabs>=3&&tabs<=6&&named>=2&&span>=wide*.8f&&span<=wide*1.1f;
    }

    private static boolean slot(View v){
        return v instanceof ViewGroup && v.getVisibility()==View.VISIBLE &&
               (v.isClickable()||v.hasOnClickListeners())&&!TabBadges.counter(v);
    }

    private static boolean active(ViewGroup tab){
        if(MusicTab.showing())return MusicTab.chosen(tab);
        if(tab.isSelected()||tab.isActivated())return true;
        TextView title=nameView(tab);
        return title!=null&&(title.isSelected()||title.isActivated());
    }

    // ------------------------------------------------------- reading a tab

    /** What a tab is called: the first text in it that is not a number. */
    private static String name(ViewGroup tab) {
        TextView t=nameView(tab);
        return t==null?null:t.getText().toString();
    }

    private static TextView nameView(ViewGroup tab) {
        for (int i = 0; i < tab.getChildCount(); i++) {
            View child=tab.getChildAt(i);
            if(TabBadges.counter(child))continue;
            if(child instanceof ViewGroup){
                TextView t=nameView((ViewGroup)child);
                if(t!=null)return t;
            }
            if (!(child instanceof TextView)) continue;
            CharSequence text = ((TextView) child).getText();
            if (text != null && text.length() > 0 && TabCount.of(text) == 0) return (TextView) child;
        }
        return null;
    }

    /** The number on a tab, while it is one that is being shown. */
    private static String count(ViewGroup tab) {
        for (int i = 0; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof TextView) || child.getVisibility() != View.VISIBLE) continue;
            if (child.getAlpha() < 0.05f || child.getWidth() == 0) continue;
            CharSequence text = ((TextView) child).getText();
            if (TabCount.of(text) > 0) return text.toString().trim();
        }
        return null;
    }

    /** The small dot TikTok puts on a tab for something new that has no number. */
    private static boolean dot(ViewGroup tab, float unit) {
        for (int i = 1; i < tab.getChildCount(); i++) {
            View child = tab.getChildAt(i);
            if (!(child instanceof ImageView) || child.getVisibility() != View.VISIBLE) continue;
            if (child.getAlpha() < 0.05f) continue;
            if (child.getWidth() > 0 && child.getWidth() <= 16 * unit && child.getHeight() <= 16 * unit) return true;
        }
        return false;
    }

    private static int kind(ViewGroup tab, int index, int count) {
        String name = name(tab);
        if (name == null && count % 2 == 1 && index == count / 2) return CREATE;
        if (index == 0) return HOME;
        if (index == count - 1) return PROFILE;
        if (index == count - 2 && count >= 4) return INBOX;
        if (MusicTab.isTab(tab)) return MUSIC;
        if (name != null) {
            String said = name.trim().toLowerCase(Locale.ROOT);
            for (String word : MUSIC_WORDS) if (word.equals(said)) return MUSIC;
            for (String word : FRIEND_WORDS) if (word.equals(said)) return FRIENDS;
        }
        return OTHER;
    }

    private static volatile Bitmap portrait;
    private static volatile String portraitOf;
    private static String asked;
    private static long askedAt;

    /**
     * The signed-in person's avatar, small. TikTok's own address for it, which
     * the mod remembers from the profile; fetched once, away from the main
     * thread, and again when the address changes. Null until it is here.
     */
    private static Bitmap face(final View bar) {
        final String address = Account.profileAvatar();
        if (address == null || !address.startsWith("https://")) return null;
        if (address.equals(portraitOf)) return portrait;
        long now = SystemClock.uptimeMillis();
        if (address.equals(asked) && now - askedAt < 60000L) return portrait;
        asked = address;
        askedAt = now;
        Net.away("nav avatar", () -> {
            try {
                byte[] raw = Net.bytes(address);
                if (raw == null) return;
                android.graphics.BitmapFactory.Options how = new android.graphics.BitmapFactory.Options();
                how.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, how);
                how.inSampleSize = 1;
                while (Math.max(how.outWidth, how.outHeight) / how.inSampleSize > 256) how.inSampleSize *= 2;
                how.inJustDecodeBounds = false;
                Bitmap decoded = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, how);
                if (decoded == null) return;
                portrait = decoded;
                portraitOf = address;
                bar.postInvalidate();
            } catch (Throwable error) {
                Diary.detail("nav bar: avatar: " + error);
            }
        });
        return portrait;
    }

    private static Path outline(int kind, boolean open) {
        if (OUTLINES[kind] == null) return null;
        Path known = DRAWN[kind][open ? 1 : 0];
        if (known != null) return known;
        final Path path = new Path();
        NavPlan.trace(OUTLINES[kind][open ? 1 : 0], new NavPlan.Pen() {
            @Override public void move(float x, float y) { path.moveTo(x, y); }
            @Override public void line(float x, float y) { path.lineTo(x, y); }
            @Override public void curve(float x1, float y1, float x2, float y2, float x, float y) {
                path.cubicTo(x1, y1, x2, y2, x, y);
            }
            @Override public void close() { path.close(); }
        });
        DRAWN[kind][open ? 1 : 0] = path;
        return path;
    }

    // ----------------------------------------------------------- one tab, drawn

    private static final class Tab {
        ViewGroup view;
        int kind;
        String name;
        float nameWide;
        String count;
        boolean dot;
        /** How far open it is, nought to one, and where that is heading. */
        float open, from, to;
        long since;
        /** How faint the screen saver has made it. */
        float shown = 1f;
        float left, right;
    }

    // ----------------------------------------------------------- the capsule

    private static final class Capsule extends Drawable {
        private WeakReference<View> glassHost=new WeakReference<View>(null);
        private float dropX = Float.NaN;
        private long dropAt;
        private final float unit;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint words = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final RectF box = new RectF(), body = new RectF();
        private final android.graphics.Rect NOTHING = new android.graphics.Rect(-2, -2, -1, -1);
        private final PathInterpolator ease = new PathInterpolator(0.2f, 0f, 0f, 1f);
        private Tab[] tabs = new Tab[0];
        private boolean worn;
        private int ground = Color.BLACK, accent;
        private Drawable sampledFrom;
        private long sampledAt;
        /** Until when the bar is back in sight after a touch where it was. */
        private long peekUntil;
        /** How far out of sight the screen saver has put the bar, nought to one, and where that is heading. */
        private float away, awayFrom, awayTo;
        private long awaySince;
        /** The background TikTok gave the bar, kept while the capsule is worn. */
        private Drawable own;
        private boolean ownKept;
        private Bitmap face;
        private android.graphics.BitmapShader faceShader;
        private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final android.graphics.Matrix faceFit = new android.graphics.Matrix();
        private Bitmap pixel;
        private Canvas pixelCanvas;
        private int wide, tall;

        Capsule(float unit) {
            this.unit = unit;
            line.setStyle(Paint.Style.STROKE);
            words.setTextSize(12f * unit);
            small.setTextSize(11f * unit);
            small.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            small.setTextAlign(Paint.Align.CENTER);
        }

        /** Before every frame: what TikTok's bar says now, and whether that is what is drawn. */
        private long readAt;
        private boolean animates = true;
        private static final long READ_EVERY = 250L;

        void settle(ViewGroup bar) {
            if (glassHost.get() != bar) glassHost=new WeakReference<View>(bar);
            long now = SystemClock.uptimeMillis();
            boolean changed = gather(bar);
            boolean moving = false;
            boolean read = changed || now - readAt >= READ_EVERY;
            if (read) {
                readAt = now;
                animates = Motion.enabled(bar.getContext());
            }
            boolean animated = animates;
            for (Tab tab : tabs) {
                float target = active(tab.view) ? 1f : 0f;
                if (target != tab.to) {
                    tab.from = tab.open;
                    tab.to = target;
                    tab.since = now;
                }
                if (tab.open != tab.to) {
                    float passed = animated && worn ? (now - tab.since) / Math.max(1f, Motion.time(OPENING)) : 1f;
                    float curved = Design.frosted()
                            ? ease.getInterpolation(Math.max(0f, passed))
                            : M3Type.spatialSpring(Math.max(0f, passed));
                    tab.open = passed >= 1f ? tab.to : tab.from + (tab.to - tab.from) * curved;
                    changed = true;
                    if (tab.open != tab.to) moving = true;
                }
                // What a tab says is read four times a second rather than on
                // every frame: each reading walks the tab and makes a string or
                // two, and at 120 frames a second that was thousands of them a
                // second for words that change a few times a day.
                if (!read) {
                    float shown = Math.max(0f, Math.min(1f, tab.view.getAlpha()));
                    if (Math.abs(shown - tab.shown) > 0.004f) {
                        tab.shown = shown;
                        changed = true;
                    }
                    continue;
                }
                String name = name(tab.view);
                if (name == null && tab.kind != CREATE) {
                    CharSequence said = tab.view.getContentDescription();
                    if (said != null && said.length() > 0 && said.length() <= 24) name = said.toString();
                }
                if (name == null ? tab.name != null : !name.equals(tab.name)) {
                    tab.name = name;
                    TextView from = nameView(tab.view);
                    words.setTypeface(from != null && from.getTypeface() != null ? from.getTypeface()
                            : Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    tab.nameWide = name == null ? 0f : words.measureText(name);
                    changed = true;
                }
                String count = tab.kind==FRIENDS?null:count(tab.view);
                if (count == null ? tab.count != null : !count.equals(tab.count)) {
                    tab.count = count;
                    changed = true;
                }
                boolean dot = tab.kind!=FRIENDS && count == null && dot(tab.view, unit);
                if (dot != tab.dot) {
                    tab.dot = dot;
                    changed = true;
                }
                float shown = Math.max(0f, Math.min(1f, tab.view.getAlpha()));
                if (Math.abs(shown - tab.shown) > 0.004f) {
                    tab.shown = shown;
                    changed = true;
                }
            }
            // With the screen saver's eye shut the bar is not dimmed like the
            // rest: it goes altogether, and cannot be touched where it was.
            boolean dimmed = false;
            for (Tab tab : tabs) if (tab.shown < 0.99f) dimmed = true;
            // ...unless it is kept, or the place it was has just been touched
            float out = dimmed && Dim.isEnabled() && !isKept() && now >= peekUntil ? 1f : 0f;
            if (out != awayTo) {
                awayFrom = away;
                awayTo = out;
                awaySince = now;
            }
            if (away != awayTo) {
                float passed = animated && worn ? (now - awaySince) / Math.max(1f, Motion.time(200L)) : 1f;
                away = passed >= 1f ? awayTo : awayFrom + (awayTo - awayFrom) * Math.max(0f, passed);
                changed = true;
                if (away != awayTo) moving = true;
            }
            // whatever TikTok or the theme has painted behind the tabs since the last frame is put away
            Drawable painted = bar.getBackground();
            if (painted != null) {
                own = painted;
                ownKept = true;
                bar.setBackground(null);
                changed = true;
            }
            Bitmap picture = face(bar);
            if (picture != face) {
                face = picture;
                faceShader = picture == null ? null : new android.graphics.BitmapShader(picture,
                        android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
                changed = true;
            }
            int under = under(bar, now), tint = Accent.colour();
            if (under != ground || tint != accent) {
                ground = under;
                accent = tint;
                changed = true;
            }
            if (bar.getWidth() != wide || bar.getHeight() != tall) {
                wide = bar.getWidth();
                tall = bar.getHeight();
                setBounds(0, 0, wide, tall);
                changed = true;
            }
            if (!worn) {
                bar.getOverlay().add(this);
                worn = true;
                changed = true;
            }
            if (changed) arrange(bar);
            if(place())changed=true;
            if(changed||moving)invalidateSelf();
            if (moving) bar.postInvalidateOnAnimation();
            else if (changed) bar.invalidate();
        }

        /** The mod's bar was switched off: TikTok's is given back as it was. */
        void leave(ViewGroup bar) {
            if (!worn) return;
            worn = false;
            bar.getOverlay().remove(this);
            for (Tab tab : tabs) release(tab.view);
            tabs = new Tab[0];
            if (ownKept && bar.getBackground() == null) bar.setBackground(own);
            own = null;
            ownKept = false;
            sampledFrom = null;
            bar.invalidate();
        }

        private void release(ViewGroup tab) {
            for (int i = 0; i < tab.getChildCount(); i++) {
                View part = tab.getChildAt(i);
                if (NOTHING.equals(part.getClipBounds())) part.setClipBounds(null);
            }
            ViewGroup.LayoutParams saved = sizes.remove(tab);
            if (saved != null) tab.setLayoutParams(saved);
        }

        private final java.util.Map<View, ViewGroup.LayoutParams> sizes = new java.util.WeakHashMap<>();

        private void fitTab(ViewGroup bar, ViewGroup tab) {
            if (!(bar instanceof android.widget.LinearLayout)
                    || ((android.widget.LinearLayout) bar).getOrientation() != android.widget.LinearLayout.HORIZONTAL
                    || !(tab.getLayoutParams() instanceof android.widget.LinearLayout.LayoutParams)) return;
            android.widget.LinearLayout.LayoutParams old = (android.widget.LinearLayout.LayoutParams) tab.getLayoutParams();
            if (old.weight == 1f && old.width == 0 && old.height == -1) return;
            if (!sizes.containsKey(tab)) sizes.put(tab, old);
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(old);
            lp.width = 0;
            lp.weight = 1f;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            tab.setLayoutParams(lp);
        }

        // Resume settling toward the selected tab on release or cancellation.
        private boolean dragging;
        private boolean settleDrop() {
            if(dragging)return false;
            Tab chosen = null;
            for (Tab one : tabs) if (one.to>0 && one.kind != CREATE) chosen = one;
            float goal = chosen != null ? (chosen.left + chosen.right) / 2f : dropX;
            long now = SystemClock.uptimeMillis();
            float dt = dropAt == 0 ? 16f : Math.min(64f, now - dropAt);
            dropAt = now;
            if (Float.isNaN(dropX)) dropX = goal;
            if (Float.isNaN(goal)) return false;
            // the indicator slides between fixed tabs
            float k = !animates ? 1f : 1f - (float) Math.exp(-dt / Math.max(1f, Motion.time(90L)));
            dropX += (goal - dropX) * k;
            boolean moving = Math.abs(goal - dropX) > 0.5f;
            if (!moving) dropX = goal;
            return moving;
        }

        /** The tabs TikTok has in the bar at the moment. True when they are not the ones known. */
        private boolean gather(ViewGroup bar) {
            int count = 0;
            boolean same = true;
            for (int i = 0; i < bar.getChildCount(); i++) {
                View child = bar.getChildAt(i);
                if(!slot(child))continue;
                if (count >= tabs.length || tabs[count].view != child) same = false;
                count++;
            }
            if (same && count == tabs.length) return false;
            for (Tab old : tabs) release(old.view);
            Tab[] next = new Tab[count];
            int at = 0;
            for (int i = 0; i < bar.getChildCount(); i++) {
                View child = bar.getChildAt(i);
                if(!slot(child))continue;
                Tab tab = new Tab();
                tab.view = (ViewGroup) child;
                tab.kind=kind(tab.view,at,count);
                tab.open=tab.from=tab.to=active(tab.view)?1f:0f;
                fitTab(bar, tab.view);
                next[at++] = tab;
            }
            tabs=next;
            dropX=Float.NaN;
            dropAt=0;
            return true;
        }

        /**
         * The colour the capsule's own colours are mixed from: whatever is
         * painted under the bar on the page now showing, so that a light
         * page has a light capsule and a dark one a dark, and the black strip
         * TikTok keeps under a video has a dark one whatever the theme.
         *
         * It used to be the colour TikTok gave the bar, and then the colour
         * of the bar's own ancestors; but the bar is not part of the page it
         * is seen over, and both were dark on a light profile.
         */
        private int under(View bar, long now) {
            if (now - sampledAt < LOOK_AGAIN) return ground;
            sampledAt = now;
            return Md3.under(bar) | 0xFF000000;
        }

        /** Where everything goes along the bar, for how far open each tab is now. */
        private void arrange(ViewGroup bar) {
            if (tabs.length == 0) return;
            float top = tabs[0].view.getTop(), bottom = tabs[0].view.getBottom();
            if (bottom <= top) {
                top = 0f;
                bottom = tall;
            }
            body.set(0f, top, wide, bottom);
            if (Design.glass()) {
                float half = Math.min(bottom - top - 6f * unit, 58f * unit) / 2f;
                float mid = (top + bottom) / 2f;
                body.set(5f * unit, mid - half, wide - 5f * unit, mid + half);
            }
        }

        private boolean place() {
            boolean moved=false;
            for (Tab tab : tabs) {
                ViewGroup view = tab.view;
                float x=view.getX();
                if(tab.left!=x||tab.right!=x+view.getWidth())moved=true;
                tab.left=x;
                tab.right=x+view.getWidth();
                // Never clip the clickable parent: Android may reject hits outside its clip.
                for (int i = 0; i < view.getChildCount(); i++) {
                    View part = view.getChildAt(i);
                    if (part.getClipBounds() == null) part.setClipBounds(NOTHING);
                    if (part instanceof TextView || part instanceof android.widget.ImageView
                            || TabBadges.counter(part)) {
                        if (part.isClickable()) part.setClickable(false);
                        if (part.isFocusable()) part.setFocusable(false);
                        if (part.isLongClickable()) part.setLongClickable(false);
                    }
                }
            }
            return moved;
        }

        @Override
        public void draw(Canvas canvas) {
            if(GlassBackdrop.capturing)return;
            if (tabs.length == 0 || body.isEmpty() || away >= 1f) return;
            int veil = away > 0f ? canvas.saveLayerAlpha(body.left - unit, body.top - 8f * unit, body.right + unit,
                    body.bottom + unit, Math.round(255f * (1f - away))) : -1;
            int ink = Md3.ink(ground);
            int shell = mix(ground, ink, 0.07f), edge = mix(ground, ink, 0.15f);
            int pill = mix(shell, accent | 0xFF000000, 0.30f);
            int lit = accent | 0xFF000000;
            int quiet = mix(shell, ink, 0.80f);

            if (Design.glass()) {
                boolean moving = settleDrop();
                glassBar(canvas, ink, shell, lit);
                if (moving) {
                    View host = glassHost.get();
                    if (host != null) host.postInvalidateOnAnimation();
                }
                if (veil >= 0) canvas.restoreToCount(veil);
                return;
            }
            if (Design.fluent()) {
                taskbar(canvas, ink, shell);
                if (veil >= 0) canvas.restoreToCount(veil);
                return;
            }
            boolean dark = bright(ground) < 0.5f;
            int barSurface = Design.m3SurfaceContainer(dark);
            int activePill = Design.m3TonalContainer(dark);
            int activeIcon=accent | 0xFF000000;
            int activeText=activeIcon;
            int inactiveColor = Design.m3OnSurfaceVariant(dark);
            int primaryFill = Design.m3Primary(dark);
            int onPrimaryInk = Design.m3OnPrimary(dark);
            int badgeBg = Design.m3Error(dark);
            int badgeFg = Design.m3OnError(dark);

            surface(canvas, barSurface);

            float rowH = body.height();
            boolean compact = rowH < 54f * unit;
            float icon = (compact ? 22f : 24f) * unit;
            float pillH = Math.min(32f * unit, Math.max(26f * unit, rowH - 18f * unit));
            float labelSize = (compact ? 11f : 12f) * unit;
            float gap = (compact ? 2f : 3f) * unit;
            float contentH = RadonStyle.get().icons ? pillH : pillH + gap + labelSize;
            float pillTop = Math.max(body.top + 3f * unit, body.centerY() - contentH / 2f);
            float pillCenterY = pillTop + pillH / 2f;

            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) {
                    saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom,
                            Math.round(seen * 255f));
                }
                float slotW = tab.right - tab.left;
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE) {
                    m3Create(canvas, centre, body.centerY(), primaryFill, onPrimaryInk);
                } else {
                    float clamped = Math.max(0f, Math.min(1f, tab.open));
                    if (tab.open > 0.01f) {
                        float fullW = Math.min(56f * unit, Math.max(40f * unit, slotW - 12f * unit));
                        float scale = tab.to > 0.5f
                                ? Math.max(0.25f, 0.25f + 0.75f * tab.open)
                                : Math.max(0.5f, 0.5f + 0.5f * tab.open);
                        float halfW = (fullW / 2f) * scale;
                        box.set(centre - halfW, pillTop, centre + halfW, pillTop + pillH);
                        fill.setColor(activePill);
                        float pillAlpha = tab.to > 0.5f ? Math.min(1f, clamped * 2.2f) : clamped;
                        fill.setAlpha(Math.round(255f * pillAlpha));
                        canvas.drawRoundRect(box, pillH / 2f, pillH / 2f, fill);
                        fill.setAlpha(255);
                    }
                    int iconColor = mix(inactiveColor, activeIcon, clamped);
                    float pop = tab.to > 0.5f && clamped > 0.01f && clamped < 0.99f
                            ? 1f + 0.12f * (float) Math.sin(clamped * Math.PI) : 1f;
                    float iconLeft = centre - icon / 2f;
                    float iconTop = pillCenterY - icon / 2f;
                    if (pop != 1f) {
                        int popSave = canvas.save();
                        canvas.scale(pop, pop, centre, pillCenterY);
                        emblem(canvas, tab, iconLeft, iconTop, icon, iconColor);
                        canvas.restoreToCount(popSave);
                    } else {
                        emblem(canvas, tab, iconLeft, iconTop, icon, iconColor);
                    }
                    if (!RadonStyle.get().icons && tab.name != null) {
                        words.setTextSize(labelSize);
                        words.setTypeface(Typeface.create("sans-serif-medium", clamped > 0.5f ? Typeface.BOLD : Typeface.NORMAL));
                        words.setColor(mix(inactiveColor, activeText, clamped));
                        words.setTextAlign(Paint.Align.CENTER);
                        float maxTextW = Math.max(16f * unit, slotW - 6f * unit);
                        String drawn = android.text.TextUtils.ellipsize(tab.name, words, maxTextW, android.text.TextUtils.TruncateAt.END).toString();
                        Paint.FontMetrics fm = words.getFontMetrics();
                        float baseline = pillTop + pillH + gap - fm.ascent;
                        if (baseline + fm.descent > body.bottom - unit) baseline = body.bottom - unit - fm.descent;
                        canvas.drawText(drawn, centre, baseline, words);
                        words.setTextAlign(Paint.Align.LEFT);
                    }
                    if (tab.count != null) {
                        float high = 16f * unit;
                        float across = Math.max(high, small.measureText(tab.count) + 8f * unit);
                        float bLeft = Math.min(tab.right - across - 2f * unit, centre + 4f * unit);
                        float bTop = Math.max(body.top + unit, iconTop - 3f * unit);
                        m3BadgeNumber(canvas, tab.count, bLeft, bTop, badgeBg, badgeFg);
                    } else if (tab.dot) {
                        float dx = Math.min(tab.right - 4f * unit, centre + icon / 2f - 1f * unit);
                        float dy = Math.max(body.top + 4f * unit, iconTop + 3f * unit);
                        m3BadgeDot(canvas, dx, dy, badgeBg);
                    }
                }
                if (saved >= 0) canvas.restoreToCount(saved);
            }
            if (veil >= 0) canvas.restoreToCount(veil);
        }

        private GlassOptics barOptics;
        private void surface(Canvas canvas, int colour) {
            RadonStyle style = RadonStyle.get();
            if (style.bar == 100) return;
            float r = Math.min(body.height()/2f, style.radius*unit);
            View host = glassHost.get();
            int layer = style.bar == 0 ? -1 : canvas.saveLayerAlpha(body, (100-style.bar)*255/100);
            try {
                if (style.blur && host != null && canvas.isHardwareAccelerated()
                        && !DevicePerformance.light() && !CommentStyle.anyOpen()) {
                    if (barOptics == null) barOptics = new GlassOptics();
                    barOptics.draw(canvas, host, body, r, r, colour, 0);
                } else {
                    fill.setColor(colour);
                    canvas.drawRoundRect(body, r, r, fill);
                }
            } finally {
                if (layer >= 0) canvas.restoreToCount(layer);
            }
        }

        private void taskbar(Canvas canvas, int ink, int shell) {
            surface(canvas, shell);
            boolean dark = NavBar.bright(ground) < .5f;
            boolean labels = !RadonStyle.get().icons;
            float middle = body.centerY() - (labels ? 6f*unit : 0f), icon = 24f * unit, tile = 36f * unit;
            int quiet = mix(ground, ink, 0.86f);
            int indicator = readable(accent | 0xFF000000, ground, ink, 2.2f);
            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom, Math.round(seen * 255f));
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE) {
                    float half = 15f * unit;
                    box.set(centre - half, middle - half, centre + half, middle + half);
                    fill.setColor(accent | 0xFF000000);
                    canvas.drawRoundRect(box, 4f * unit, 4f * unit, fill);
                    line.setColor(Md3.ink(accent | 0xFF000000));
                    line.setStrokeWidth(2f * unit);
                    line.setStrokeCap(Paint.Cap.ROUND);
                    float arm = 6f * unit;
                    canvas.drawLine(centre - arm, middle, centre + arm, middle, line);
                    canvas.drawLine(centre, middle - arm, centre, middle + arm, line);
                    line.setStrokeCap(Paint.Cap.BUTT);
                } else {
                    if (tab.open > 0.01f) {
                        box.set(centre - tile / 2f, middle - tile / 2f, centre + tile / 2f, middle + tile / 2f);
                        fill.setColor(dark ? 0xFFFFFFFF : 0xFF000000);
                        fill.setAlpha(Math.round((dark ? 22f : 14f) * Math.min(1f, tab.open * 1.4f)));
                        canvas.drawRoundRect(box, 4f * unit, 4f * unit, fill);
                        float pill = (6f + 10f * tab.open) * unit, thick = 3f * unit;
                        box.set(centre - pill / 2f, middle + tile / 2f - thick - unit, centre + pill / 2f, middle + tile / 2f - unit);
                        fill.setColor(indicator);
                        fill.setAlpha(Math.round(255f * Math.min(1f, tab.open * 1.6f)));
                        canvas.drawRoundRect(box, thick / 2f, thick / 2f, fill);
                    }
                    int colour = mix(quiet, ink, tab.open);
                    emblem(canvas, tab, centre - icon / 2f, middle - icon / 2f - 2f * unit * tab.open, icon, colour);
                    if (labels && tab.name != null) {
                        words.setTextAlign(Paint.Align.CENTER);
                        words.setColor(colour);
                        words.setTextSize(10f * unit);
                        canvas.drawText(android.text.TextUtils.ellipsize(tab.name, words,
                                Math.max(1f, tab.right - tab.left - 4*unit),
                                android.text.TextUtils.TruncateAt.END).toString(), centre, body.bottom - 3*unit, words);
                    }
                    if (tab.count != null) number(canvas, tab.count, centre + icon / 2f - 9f * unit, middle - icon / 2f - 5f * unit, shell);
                    else if (tab.dot) spot(canvas, centre + icon / 2f - 2f * unit, middle - icon / 2f + 3f * unit, shell);
                }
                if (saved >= 0) canvas.restoreToCount(saved);
            }
        }

        /**
         * The bar as Apple's liquid glass tab bar: a capsule of glass, each tab an icon with its
         * name under it, and the chosen one in a lighter drop of glass, in the accent colour.
         */
        private void glassBar(Canvas canvas, int ink, int shell, int lit) {
            surface(canvas, shell);
            boolean dark = NavBar.bright(ground) < .5f;
            int quiet = mix(ground, ink, 0.86f);
            float icon = 24f * unit, label = 10.5f * unit;
            boolean peeking = SystemClock.uptimeMillis() < peekUntil;
            if (!Float.isNaN(dropX) && tabs.length > 0) {
                // the drop: always on the chosen tab, sliding to the next one, fading as it grows into the lens
                float each = (body.width() - 8f * unit) / tabs.length;
                float halfW = each / 2f - 2f * unit, halfH = body.height() / 2f - 4f * unit;
                box.set(dropX - halfW, body.centerY() - halfH, dropX + halfW, body.centerY() + halfH);
                fill.setColor(dark ? 0xFFFFFFFF : 0xFF000000);
                fill.setAlpha(Math.round((dark ? 34f : 20f)));
                canvas.drawRoundRect(box, halfH, halfH, fill);
            }
            for (Tab tab : tabs) {
                int saved = -1;
                float seen = peeking ? 1f : tab.shown;
                if (seen < 0.99f) saved = canvas.saveLayerAlpha(tab.left, body.top, tab.right, body.bottom, Math.round(seen * 255f));
                float centre = (tab.left + tab.right) / 2f;
                if (tab.kind == CREATE) {
                    create(canvas, centre, body.centerY(), ink, lit);
                    if (saved >= 0) canvas.restoreToCount(saved);
                    continue;
                }
                float lift = Float.isNaN(dropX) ? tab.open
                        : Math.max(0f, 1f - Math.abs(centre - dropX) / Math.max(1f, tab.right - tab.left));
                int colour = mix(quiet, lit, lift);
                boolean named = !RadonStyle.get().icons && tab.name != null && tab.name.length() > 0;
                float iconTop = named ? body.centerY() - (icon + 2f * unit + label) / 2f : body.centerY() - icon / 2f;
                emblem(canvas, tab, centre - icon / 2f, iconTop, icon, colour);
                if (named) {
                    words.setTextSize(label);
                    words.setColor(colour);
                    words.setAlpha(255);
                    String name = tab.name;
                    float room = tab.right - tab.left - 4f * unit;
                    if (words.measureText(name) > room) {
                        int keep = words.breakText(name, true, room - words.measureText("…"), null);
                        name = name.substring(0, Math.max(0, keep)) + "…";
                    }
                    Paint.FontMetrics metrics = words.getFontMetrics();
                    canvas.drawText(name, centre - words.measureText(name) / 2f, iconTop + icon + 2f * unit - metrics.ascent, words);
                    words.setTextSize(13f * unit);
                }
                if (tab.count != null) number(canvas, tab.count, centre + icon / 2f - 6f * unit, iconTop - 4f * unit, shell);
                else if (tab.dot) spot(canvas, centre + icon / 2f - 2f * unit, iconTop + 3f * unit, shell);
                if (saved >= 0) canvas.restoreToCount(saved);
            }
        }

        /** The icon of a tab: one of the mod's, or TikTok's own for a tab the mod has none for. */
        private void emblem(Canvas canvas, Tab tab, float left, float top, float size, int colour) {
            Path path = outline(tab.kind, tab.open > 0.5f);
            int saved = canvas.save();
            if (tab.kind == PROFILE && faceShader != null) {
                // the person whose profile it is, in the shape their avatars are in
                float half = size * 0.56f;
                Path shape = AvatarShape.chosenUnit();
                canvas.translate(left + size / 2f, top + size / 2f);
                if (tab.open > 0.01f) {
                    canvas.save();
                    canvas.scale(half + 2f * unit * tab.open, half + 2f * unit * tab.open);
                    fill.setColor(colour);
                    canvas.drawPath(shape, fill);
                    canvas.restore();
                }
                canvas.scale(half, half);
                float side = Math.min(face.getWidth(), face.getHeight());
                faceFit.setTranslate(-face.getWidth() / 2f, -face.getHeight() / 2f);
                faceFit.postScale(2f / side, 2f / side);
                faceShader.setLocalMatrix(faceFit);
                facePaint.setShader(faceShader);
                canvas.drawPath(shape, facePaint);
            } else if (path != null) {
                canvas.translate(left, top);
                canvas.scale(size / 960f, size / 960f);
                canvas.translate(0f, 960f);
                fill.setColor(colour);
                canvas.drawPath(path, fill);
            } else if (tab.view.getChildCount() > 0) {
                View own = tab.view.getChildAt(0);
                if (own.getWidth() > 0 && own.getHeight() > 0) {
                    float scale = size * 1.25f / own.getHeight();
                    canvas.translate(left + size / 2f - own.getWidth() * scale / 2f,
                            top + size / 2f - own.getHeight() * scale / 2f);
                    canvas.scale(scale, scale);
                    try {
                        own.draw(canvas);
                    } catch (Throwable ignored) {
                        // a view that will not draw anywhere but its own place leaves a gap, not a crash
                    }
                }
            }
            canvas.restoreToCount(saved);
        }

        /** The button that makes a video: TikTok's two-coloured lozenge, in the colours of the theme. */
        private void create(Canvas canvas, float centre, float middle, int ink, int lit) {
            float half = 15f * unit, round = 11f * unit;
            fill.setColor(lit);
            box.set(centre - 24f * unit, middle - half, centre + 24f * unit, middle + half);
            canvas.drawRoundRect(box, round, round, fill);
            fill.setColor(ink);
            box.set(centre - 20f * unit, middle - half, centre + 20f * unit, middle + half);
            canvas.drawRoundRect(box, round, round, fill);
            line.setStrokeWidth(2.4f * unit);
            line.setColor(bright(ink) < 0.5f ? 0xFFFFFFFF : 0xFF161823);
            line.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(centre - 6.5f * unit, middle, centre + 6.5f * unit, middle, line);
            canvas.drawLine(centre, middle - 6.5f * unit, centre, middle + 6.5f * unit, line);
            line.setStrokeCap(Paint.Cap.BUTT);
        }

        /** The number of unread things, on the corner of an icon. */
        /** The room a tab's number takes beside its name: nothing for a tab with no number. */
        private float badge(Tab tab) {
            return tab.count == null ? 0f : Math.max(16f * unit, small.measureText(tab.count) + 8f * unit) + 4f * unit;
        }

        private void m3Create(Canvas canvas, float centre, float middle, int bg, int fg) {
            float halfW = 24f * unit, halfH = 17f * unit, round = 12f * unit;
            fill.setColor(bg);
            box.set(centre - halfW, middle - halfH, centre + halfW, middle + halfH);
            canvas.drawRoundRect(box, round, round, fill);
            line.setStrokeWidth(2.2f * unit);
            line.setColor(fg);
            line.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(centre - 6.5f * unit, middle, centre + 6.5f * unit, middle, line);
            canvas.drawLine(centre, middle - 6.5f * unit, centre, middle + 6.5f * unit, line);
            line.setStrokeCap(Paint.Cap.BUTT);
        }

        private void m3BadgeNumber(Canvas canvas, String count, float left, float up, int bg, int fg) {
            float high = 16f * unit, across = Math.max(high, small.measureText(count) + 8f * unit);
            box.set(left, up, left + across, up + high);
            fill.setColor(bg);
            canvas.drawRoundRect(box, high / 2f, high / 2f, fill);
            small.setColor(fg);
            Paint.FontMetrics metrics = small.getFontMetrics();
            canvas.drawText(count, box.centerX(), box.centerY() - (metrics.ascent + metrics.descent) / 2f, small);
        }

        private void m3BadgeDot(Canvas canvas, float x, float y, int bg) {
            fill.setColor(bg);
            canvas.drawCircle(x, y, 3f * unit, fill);
        }

        private void number(Canvas canvas, String count, float left, float up, int around) {
            int bg = accent | 0xFF000000;
            int fg = bright(accent) < 0.6f ? 0xFFFFFFFF : 0xFF161823;
            m3BadgeNumber(canvas, count, left, up, bg, fg);
        }

        private void spot(Canvas canvas, float x, float y, int around) {
            m3BadgeDot(canvas, x, y, accent | 0xFF000000);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // From LotusTok (pikmis): contrast as WCAG measures it, for the MD3 chat's colours.
    private static float luminance(int colour) {
        float[] channel = {Color.red(colour) / 255f, Color.green(colour) / 255f, Color.blue(colour) / 255f};
        for (int i = 0; i < 3; i++) {
            channel[i] = channel[i] <= 0.03928f ? channel[i] / 12.92f : (float) Math.pow((channel[i] + 0.055f) / 1.055f, 2.4f);
        }
        return 0.2126f * channel[0] + 0.7152f * channel[1] + 0.0722f * channel[2];
    }

    static float contrast(int one, int other) {
        float a = luminance(one), b = luminance(other);
        return (Math.max(a, b) + 0.05f) / (Math.min(a, b) + 0.05f);
    }

    /** A colour moved toward another, a tenth at a time, until it reads on what it lies on at least as well as is asked. */
    static int readable(int colour, int on, int toward, float least) {
        for (int step = 0; step < 10 && contrast(colour, on) < least; step++) colour = mix(colour, toward, 0.1f);
        return colour;
    }

    static float bright(int colour) {
        return (0.299f * Color.red(colour) + 0.587f * Color.green(colour) + 0.114f * Color.blue(colour)) / 255f;
    }

    static int mix(int from, int to, float how) {
        if (how <= 0f) return from;
        if (how >= 1f) return to;
        return Color.argb(255,
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * how),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * how),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * how));
    }
}
