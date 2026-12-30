package cat.narezany.margyt;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * A Material 3 switch, drawn here.
 *
 * The platform's own Switch is the one from 2014 and looks it. Material's is a
 * library this build cannot add -- adding one means adding resources, and
 * adding resources means rewriting a 25 MB resource table -- so the shape is
 * drawn instead, to the Compose tokens: a 52 by 32 track with a 2dp outline
 * while off, a 16dp handle that grows to 24 when on and to 28 under the finger,
 * and a check on the handle when on, as Android's own settings draw it.
 */
public final class M3Switch extends View {

    /** Kept public so a screen that has to change its structure can wait for the motion. */
    public static final long ANIMATION_DURATION_MS = 300L;

    public interface OnChanged {
        void onChanged(boolean checked);
    }

    private static final int TRACK_WIDTH = 52;
    private static final int TRACK_HEIGHT = 32;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    // The off colours follow the card the switch sits on, not the wallpaper or
    // the system theme: only how light the card is matters.
    private boolean lightSurface;
    private int surface = 0xFF1D1D1D;
    private int customTrackOn;
    private int customThumbOn;

    private boolean checked;
    private float position;  // 0 off, 1 on
    private OnChanged listener;
    private ValueAnimator animator;
    private boolean interruptingAnimation;
    private boolean dragging;
    private float downX,downY,downPosition;
    private final GlassOptics glassTrack=new GlassOptics(),glassThumb=new GlassOptics();
    private final RectF glassBox=new RectF();

    public M3Switch(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
    }

    public void colours(int accent, int off, int surface) {
        lightSurface = luma(surface) > 0.55f;
        this.surface = surface;
        invalidate();
    }

    public void inverted(int trackOn, int thumbOn) {
        this.customTrackOn = trackOn;
        this.customThumbOn = thumbOn;
        invalidate();
    }

    public void setChecked(boolean value) {
        setChecked(value, false);
    }

    public void setChecked(boolean value, boolean animate) {
        if (checked == value && (position == (value ? 1f : 0f))) return;
        if (animator != null) {
            // Keep the interpolated position. Snapping to the old or new end
            // point here is visible when someone taps the row twice quickly.
            interruptingAnimation = true;
            animator.cancel();
            animator = null;
            interruptingAnimation = false;
        }
        checked = value;
        if (Design.margy()) {
            ink.to = flood.to = value ? 1f : 0f;
            if (!animate || !Motion.enabled(getContext())) {
                ink.snap();
                flood.snap();
                position = ink.x;
                invalidate();
                return;
            }
            ink.x = position;
            ink.v += value ? 2.4f : -2.4f;
            pour.wake();
            return;
        }
        if (!animate || !Motion.enabled(getContext())) {
            position = value ? 1f : 0f;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(position, value ? 1f : 0f);
        animator.setDuration(Design.controlsFluent() ? 180L : ANIMATION_DURATION_MS);
        animator.setInterpolator(Design.controlsFrosted()
                ? new android.view.animation.DecelerateInterpolator(1.4f)
                : M3Type.SPRING_SPATIAL);
        animator.addUpdateListener(a -> {
            position = (Float) a.getAnimatedValue();
            invalidate();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (!interruptingAnimation && animation == animator) {
                    position = checked ? 1f : 0f;
                    animator = null;
                    invalidate();
                }
            }
        });
        animator.start();
    }

    public boolean isChecked() {
        return checked;
    }

    public void setOnChanged(OnChanged listener) {
        this.listener = listener;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!isEnabled()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX=event.getX();downY=event.getY();downPosition=position;dragging=false;
                setPressed(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                {
                    float delta=event.getX()-downX;
                    if(!dragging && Math.abs(delta)>dp(4) && Math.abs(delta)>Math.abs(event.getY()-downY)){
                        dragging=true;if(animator!=null){interruptingAnimation=true;animator.cancel();animator=null;interruptingAnimation=false;}
                        if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if(dragging&&Design.margy())pour.wake();
                    if(dragging){position=Math.max(0,Math.min(1,downPosition+delta/dp(20)*(getLayoutDirection()==LAYOUT_DIRECTION_RTL?-1:1)));invalidate();}
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);
                if(dragging){dragging=false;setChecked(checked,true);}
                return true;
            case MotionEvent.ACTION_UP:
                boolean inside = event.getX() >= 0 && event.getX() < getWidth()
                        && event.getY() >= 0 && event.getY() < getHeight();
                setPressed(false);
                if(dragging){
                    dragging=false;boolean next=position>=.5f;boolean changed=next!=checked;
                    setChecked(next,true);if(changed && listener!=null)listener.onChanged(next);super.performClick();return true;
                }
                if (inside) performClick();
                return true;
            default:
                return true;
        }
    }

    /**
     * The one place the switch changes, so everything that can press it works.
     *
     * TalkBack and a keyboard call this and never touch the screen; the toggle
     * used to live in the touch handler, where neither of them could reach it.
     */
    @Override
    public boolean performClick() {
        if (!isEnabled()) return false;
        setChecked(!checked, true);
        if (listener != null) listener.onChanged(checked);
        super.performClick();
        return true;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(dp(Design.controlsFluent()?42:TRACK_WIDTH), dp(Design.controlsFluent()?22:TRACK_HEIGHT));
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        // the handle grows while held, and nothing else redraws it then
        invalidate();
    }

    private final android.graphics.Path tick = new android.graphics.Path();

    /** The Material 3 switch. */
    @Override
    protected void onDraw(Canvas canvas) {
        if(Design.margy()){drawInk(canvas);return;}
        if(Design.controlsFluent()){drawFluent(canvas);return;}
        if(Design.controlsGlass()&&getContext() instanceof SettingsActivity){drawIos(canvas);return;}
        if(Design.controlsGlass()){drawGlass(canvas);return;}
        float w = getWidth(), h = getHeight();
        float clamped = Math.max(0f, Math.min(1f, position));
        float eased = clamped * clamped * (3f - 2f * clamped);
        boolean dark = !lightSurface;
        int accent = customTrackOn != 0 ? customTrackOn : Design.m3Primary(dark);
        int onAccent = customThumbOn != 0 ? customThumbOn : Design.m3OnPrimary(dark);
        int track = Design.m3SurfaceHighest(dark);
        int outline = Design.m3Outline(dark);

        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(blend(track, accent, eased));
        box.set(0, 0, w, h);
        canvas.drawRoundRect(box, h / 2f, h / 2f, paint);
        if (eased < 1f) {
            float half = dp(1f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2f));
            paint.setColor(withAlpha(outline, Math.round(255 * (1f - eased))));
            box.set(half, half, w - half, h - half);
            canvas.drawRoundRect(box, h / 2f - half, h / 2f - half, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        float along = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? 1f - position : position;
        float cx = h / 2f + (w - h) * along, cy = h / 2f;
        float size = isPressed() ? 28f : 16f + 8f * eased;
        paint.setColor(blend(outline, onAccent, eased));
        canvas.drawCircle(cx, cy, dp(size) / 2f, paint);

        if (eased > 0.5f) {
            // a 16dp check in the selected handle
            float k = dp(16f) / 24f;
            tick.reset();
            tick.moveTo(cx - 6.5f * k, cy + 0.5f * k);
            tick.lineTo(cx - 2f * k, cy + 5f * k);
            tick.lineTo(cx + 7f * k, cy - 4.5f * k);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(withAlpha(accent, Math.round(255 * Math.min(1f, (eased - 0.5f) * 2f))));
            canvas.drawPath(tick, paint);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    /**
     * The accent, unless it would vanish into the card: some devices feed a
     * white accent back in, and a white track on a white card cannot be told
     * from nothing. Then "on" is black on a light card and white on a dark one.
     */
    private int on(int accent) {
        if (Math.abs(luma(accent) - luma(surface)) >= 0.2f) return accent;
        return lightSurface ? 0xFF111111 : 0xFFFFFFFF;
    }

    private static float luma(int colour) {
        return (0.299f * Color.red(colour) + 0.587f * Color.green(colour) + 0.114f * Color.blue(colour)) / 255f;
    }

    private static int withAlpha(int colour, int alpha) {
        return (colour & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    private final Ink.Spring ink=new Ink.Spring(0f,150f,11.5f),flood=new Ink.Spring(0f,95f,16f);
    private final Ink.Loop pour=new Ink.Loop(){
        @Override boolean step(float dt){
            if(!dragging){ink.step(dt);position=ink.x;}
            else{ink.x=position;ink.v=0f;flood.to=position;}
            flood.step(dt);
            boolean busy=dragging||!ink.still(.004f)||!flood.still(.004f);
            if(!busy){ink.snap();flood.snap();position=ink.x;}
            invalidate();
            return busy&&isAttachedToWindow();
        }
    };

    @Override protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();
        if(!Design.margy())return;
        pour.stop();
        ink.snap();flood.snap();position=ink.x;
    }

    private float inkPress;
    private final android.graphics.Path inkTrack=new android.graphics.Path(),inkFill=new android.graphics.Path();
    private void drawInk(Canvas canvas){
        float d=getResources().getDisplayMetrics().density,cy=getHeight()/2f,r=14f*d,l=(getWidth()-48f*d)/2f,right=l+48f*d;
        float p=position,on=Math.max(0f,Math.min(1f,flood.x));
        inkPress+=((isPressed()?1f:0f)-inkPress)*.3f;
        float pull=Math.min(1f,Math.abs(ink.v)/6.5f);
        boolean mirror=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
        if(mirror){canvas.save();canvas.scale(-1f,1f,getWidth()/2f,cy);}
        float from=l-Math.max(0f,-p)*28f*d,to=right+Math.max(0f,p-1f)*28f*d,x=l+r+(right-l-r*2f)*p;
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);
        box.set(from,cy-r,to,cy+r);
        inkTrack.reset();inkTrack.addRoundRect(box,r,r,android.graphics.Path.Direction.CW);
        paint.setColor(Ink.wire());canvas.drawPath(inkTrack,paint);
        float knob=(8.2f+2f*on+1.4f*inkPress)*d,rx=knob*(1f+pull*.40f),ry=knob*(1f-pull*.26f);
        int lit=customTrackOn!=0?customTrackOn:Ink.rim();
        if(on>=.995f){paint.setColor(lit);canvas.drawPath(inkTrack,paint);}
        else if(on>.01f){
            float edge=Ink.mix(from-4f*d,to+9f*d,on);
            inkFill.reset();inkFill.moveTo(from,cy-r-d);inkFill.lineTo(edge-9f*d,cy-r-d);
            inkFill.cubicTo(edge+3f*d,cy-r*.8f,edge+3f*d,cy+r*.8f,edge-9f*d,cy+r+d);inkFill.lineTo(from,cy+r+d);inkFill.close();
            inkFill.op(inkTrack,android.graphics.Path.Op.INTERSECT);
            paint.setColor(lit);canvas.drawPath(inkFill,paint);
        }
        paint.setColor(blend(Ink.dim(),customThumbOn!=0?customThumbOn:0xFF000000,on*1.6f-.3f));
        box.set(x-rx,cy-ry,x+rx,cy+ry);canvas.drawOval(box,paint);
        if(mirror)canvas.restore();
        if(isPressed()?inkPress<.98f:inkPress>.02f)postInvalidateOnAnimation();
    }

    private void drawFluent(Canvas canvas){
        if(GlassBackdrop.capturing)return;
        box.set(dp(1),dp(1),getWidth()-dp(1),getHeight()-dp(1));
        paint.setStyle(Paint.Style.FILL);paint.setShader(null);
        paint.setColor(blend(lightSurface?0xffe5e5e5:0xff383838,Accent.colour(),position));
        canvas.drawRoundRect(box,dp(11),dp(11),paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));
        paint.setColor(lightSurface?0x70404040:0x70ffffff);canvas.drawRoundRect(box,dp(11),dp(11),paint);
        paint.setStyle(Paint.Style.FILL);
        float p=getLayoutDirection()==LAYOUT_DIRECTION_RTL?1-position:position;
        float x=dp(11)+(getWidth()-dp(22))*p;
        paint.setColor(blend(lightSurface?0xff555555:0xffdedede,0xffffffff,position));
        canvas.drawCircle(x,getHeight()/2f,dp(isPressed()?7.4f:6.5f),paint);
    }

    private void drawIos(Canvas canvas){
        float w=getWidth(),h=getHeight();
        float eased=position*position*(3f-2f*position);
        int off=lightSurface?0xFFE9E9EA:0xFF39393D;
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);
        paint.setColor(blend(off,Accent.colour(),eased));
        box.set(0,0,w,h);
        canvas.drawRoundRect(box,h/2f,h/2f,paint);
        float inset=dp(2f),knob=h-inset*2,stretch=isPressed()?dp(7f):0f;
        float p=getLayoutDirection()==LAYOUT_DIRECTION_RTL?1-position:position;
        float left=inset+(w-inset*2-knob-stretch)*p;
        box.set(left,inset,left+knob+stretch,inset+knob);
        paint.setColor(0x26000000);
        box.offset(0,dp(1f));canvas.drawRoundRect(box,knob/2f,knob/2f,paint);box.offset(0,-dp(1f));
        paint.setColor(0xFFFFFFFF);
        canvas.drawRoundRect(box,knob/2f,knob/2f,paint);
    }

    private void drawGlass(Canvas canvas){
        if(GlassBackdrop.capturing)return;
        glassBox.set(dp(1),dp(1),getWidth()-dp(1),getHeight()-dp(1));
        int off=lightSurface?0xffd4d8df:0xff343a43;
        glassTrack.draw(canvas,this,glassBox,glassBox.height()/2f,glassBox.height()/2f,off,isPressed()?.6f:0);
        paint.setShader(null);paint.setColor(withAlpha(Accent.colour(),Math.round(230*position)));
        canvas.drawRoundRect(glassBox,glassBox.height()/2f,glassBox.height()/2f,paint);
        float p=getLayoutDirection()==LAYOUT_DIRECTION_RTL?1-position:position;
        float centre=dp(16)+(getWidth()-dp(32))*p;
        float half=dp(isPressed()?14.2f:13f);
        glassBox.set(centre-half,dp(3),centre+half,getHeight()-dp(3));
        glassThumb.draw(canvas,this,glassBox,dp(13),dp(13),0xffffffff,isPressed()?1:0);
        paint.setColor(0xafffffff);canvas.drawRoundRect(glassBox,dp(13),dp(13),paint);
    }

    private static int blend(int from, int to, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return Color.argb(
                Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t),
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
