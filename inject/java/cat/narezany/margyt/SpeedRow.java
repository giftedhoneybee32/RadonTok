package cat.narezany.margyt;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

final class SpeedRow {
    private static final float[] RATES = {0.5f, 1f, 1.5f, 2f, 3f};
    private static String label(float rate) {
        return (rate == (int) rate ? Integer.toString((int) rate) : Float.toString(rate)) + "×";
    }
    private static final int TAG=0x7e0c6511;
    private static WeakReference<TextView> hint=new WeakReference<>(null);
    private static String original, applied;

    private static String normalized(CharSequence text){
        return text.toString().trim().replace('×','x').replace('х','x').replace(',','.').replace(" ","");
    }
    static void bind(TextView v,CharSequence text){
        // 47.9.3 inflates either res/b/b3z.xml or common_feed_playback_speed.
        if(v==null||(v.getId()!=0x7f0a7e04 && v.getId()!=0x7f0a7e09))return;
        v.post(()->{
            if(!(v.getParent() instanceof LinearLayout))return;
            LinearLayout g=(LinearLayout)v.getParent();
            if(g.getId()!=0x7f0a7e11 && g.getId()!=0x7f0a5f83)return;
            if(g.getTag(TAG)!=null||g.getChildCount()!=4)return;
            if(!(g.getChildAt(1) instanceof TextView))return;
            install(g,(TextView)g.getChildAt(1));
        });
    }
    private static void install(ViewGroup g,TextView sample){
        if(!(g.getParent() instanceof ViewGroup)||g instanceof android.widget.AdapterView)return;
        int normal=sample.getCurrentTextColor();
        float dp=g.getResources().getDisplayMetrics().density;
        LinearLayout row=new LinearLayout(g.getContext());
        row.setMinimumHeight((int)(40*dp));
        int pad=(int)(2*dp);
        row.setPadding(pad,pad,pad,pad);
        row.setTag(TAG,true);
        for(int i=0;i<RATES.length;i++){
            TextView t=new TextView(g.getContext());
            t.setText(label(RATES[i]));
            t.setGravity(Gravity.CENTER);
            t.setSingleLine();
            t.setPadding(0,0,0,0);
            t.setTextSize(12);
            if(android.os.Build.VERSION.SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,2);
            float rate=RATES[i];
            t.setOnClickListener(v->{
                PlayerTools.setSpeed(rate);
                if(PlayerTools.applyHoldRate())paint(row,normal,dp);
                else Screen.say(Text.PLAYER_NOT_READY);
            });
            row.addView(t,new LinearLayout.LayoutParams(0,-1,1f));
        }
        paint(row,normal,dp);
        g.addView(row,new LinearLayout.LayoutParams(-1,-1));
        row.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){paint(row,normal,dp);}
            public void onViewDetachedFromWindow(View v){}
        });
        g.setTag(TAG,row);
        for(int i=0;i<g.getChildCount();i++){
            View child=g.getChildAt(i);
            if(child!=row)child.setVisibility(View.GONE);
        }
    }
    private static void paint(LinearLayout row,int normal,float dp){
        int accent=Accent.colour();
        for(int i=0;i<RATES.length;i++){
            TextView t=(TextView)row.getChildAt(i);
            boolean on=RATES[i]==PlayerTools.speed();
            t.setSelected(on);
            GradientDrawable bg=new GradientDrawable();
            bg.setCornerRadius(7*dp);
            bg.setColor(on?accent:0);
            t.setBackground(bg);
            t.setTextColor(on?((299*Color.red(accent)+587*Color.green(accent)+114*Color.blue(accent))>135000?Color.BLACK:Color.WHITE):normal);
        }
    }
    static void restore(){
        TextView t=hint.get();
        if(t!=null&&applied.equals(t.getText().toString()))t.setText(original);
        hint.clear();
    }
    static void indicator(View target,float rate){
        View root=target.getRootView();
        TextView t=find(root,root.getHeight()/3,new int[]{3500});
        if(t==null)return;
        hint=new WeakReference<>(t);
        original=t.getText().toString();
        applied=original.replaceFirst("2([.,]0)? *[xх×]",label(rate));
        t.setText(applied);
    }
    private static TextView find(View v,int end,int[] budget){
        if(--budget[0]<0||v.getVisibility()!=View.VISIBLE)return null;
        if(v instanceof TextView){
            TextView t=(TextView)v;
            String s=normalized(t.getText());
            if(s.length()<=32&&(s.startsWith("2x")||s.startsWith("2.0x"))){
                int[] pos=new int[2];t.getLocationInWindow(pos);
                if(pos[1]>=0&&pos[1]<end)return t;
            }
        }else if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=g.getChildCount()-1;i>=0;i--){
                TextView t=find(g.getChildAt(i),end,budget);
                if(t!=null)return t;
            }
        }
        return null;
    }
}
