package cat.narezany.margyt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

final class ChessBoard extends View {
    private static final String[] SHAPES={
        "M 13 35 Q 13 31 18 26 L 18 23 Q 10 18 16 12 Q 15 5 22 5 Q 29 5 28 12 Q 34 18 26 23 L 26 26 Q 31 31 31 35 Z",
        "M 9 35 Q 9 28 21 21 L 21 18 L 13 23 L 6 19 L 14 9 L 14 4 L 20 7 L 25 4 L 26 8 Q 36 11 35 35 Z",
        "M 12 35 Q 18 30 17 26 Q 6 20 20 9 Q 18 4 22 4 Q 26 4 24 9 L 27 12 L 21 19 L 29 14 Q 36 22 27 26 Q 26 30 32 35 Z",
        "M 12 35 L 14 17 L 9 14 L 9 6 L 15 6 L 15 11 L 19 11 L 19 6 L 25 6 L 25 11 L 29 11 L 29 6 L 35 6 L 35 14 L 30 17 L 32 35 Z",
        "M 11 35 L 6 12 L 15 20 L 14 8 L 20 18 L 22 5 L 25 18 L 31 8 L 30 20 L 38 12 L 33 35 Z",
        "M 12 35 L 12 29 Q 0 10 15 14 L 20 18 L 20 10 L 16 10 L 16 6 L 20 6 L 20 3 L 24 3 L 24 6 L 28 6 L 28 10 L 24 10 L 24 18 L 29 14 Q 44 10 32 29 L 32 35 Z"
    };
    private static final String[] LINES={
        "M 17 24 L 27 24",
        "M 15 14 L 16 14 M 29 17 Q 30 25 23 30",
        "M 16 26 L 28 26",
        "M 14 18 L 30 18",
        "M 11 26 L 33 26 M 12 30 L 32 30",
        "M 13 28 L 31 28 M 22 19 L 22 24"
    };
    private static final Path[] outlines=new Path[6], details=new Path[6];
    private static final Path base=path("M 9 38 L 11 34 L 33 34 L 35 38 Z");
    static {
        for(int i=0;i<6;i++){
            outlines[i]=path(SHAPES[i]);
            details[i]=path(LINES[i]);
        }
    }

    private static Path path(String data){
        String[] parts=data.split(" ");
        Path p=new Path();
        for(int i=0;i<parts.length;){
            String op=parts[i++];
            if(op.equals("Z")){p.close(); continue;}
            float x=Float.parseFloat(parts[i++]),y=Float.parseFloat(parts[i++]);
            if(op.equals("M"))p.moveTo(x,y);
            if(op.equals("L"))p.lineTo(x,y);
            if(op.equals("Q"))p.quadTo(x,y,Float.parseFloat(parts[i++]),Float.parseFloat(parts[i++]));
        }
        return p;
    }

    private static final class Palette {
        final int light,dark,white,black,detail,labels,lastLight,lastDark,selected,check;
        Palette(){
            int seed=Design.m3Seed();
            light=MaterialSeeds.tone(seed,10,0,94);
            dark=MaterialSeeds.tone(seed,32,0,65);
            white=MaterialSeeds.tone(seed,4,0,99);
            black=MaterialSeeds.tone(seed,10,0,11);
            detail=MaterialSeeds.tone(seed,14,0,82);
            labels=MaterialSeeds.tone(seed,19,0,17);
            lastLight=MaterialSeeds.tone(seed,43,86,86);
            lastDark=MaterialSeeds.tone(seed,48,86,71);
            selected=MaterialSeeds.tone(seed,52,170,76);
            check=Expressive.mix(Design.m3Error(false),Design.m3Error(true),.62f);
        }
    }

    private final Palette palette=new Palette();

    private static void piece(Canvas c,Paint pen,int id,float x,float y,float size,Palette colors){
        int saved=c.save();
        c.translate(x+size*.025f,y+size*.025f);
        c.scale(size*.95f/44,size*.95f/44);
        int i=Math.abs(id)-1;
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(id>0?colors.white:colors.black);
        c.drawPath(outlines[i],pen);
        c.drawPath(base,pen);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeWidth(1.8f);
        pen.setColor(colors.black);
        c.drawPath(outlines[i],pen);
        c.drawPath(base,pen);
        pen.setStrokeWidth(2.1f);
        if(id<0)pen.setColor(colors.detail);
        c.drawPath(details[i],pen);
        pen.setStyle(Paint.Style.FILL);
        c.restoreToCount(saved);
    }

    static View icon(Context ctx,int id){
        Palette colors=new Palette();
        return new View(ctx){
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                float s=Math.min(getWidth(),getHeight());
                piece(c,pen,id,(getWidth()-s)/2,(getHeight()-s)/2,s,colors);
            }
        };
    }

    interface Pick { void choose(int from,int to,int move); }
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Pick pick;
    private ChessRules position;
    private int selected=-1,press=-1,team;
    private boolean turn,check;
    private ArrayList<Integer> moves;
    private final Path mask=new Path();

    private final int slop;
    private ChessRules previous;
    private android.animation.ValueAnimator travel,hints;
    private float fraction=1f, dots,downX,downY,dragX,dragY,dropX,dropY;
    private boolean dragging;
    private int beforePress=-1,dropped=-1,hover=-1;
    private final String[] ranks={"1","2","3","4","5","6","7","8"};
    private final String[] files={"a","b","c","d","e","f","g","h"};
    private final boolean[] legalDestination=new boolean[64];

    ChessBoard(Context ctx,Pick pick){
        super(ctx);
        this.pick=pick;
        setClickable(true);
        pen.setTypeface(Typeface.DEFAULT_BOLD);
        slop=android.view.ViewConfiguration.get(ctx).getScaledTouchSlop();
    }

    private void stop(){
        if(travel!=null)travel.cancel();
        if(hints!=null)hints.cancel();
        previous=null;
        fraction=1f;
        dropped=-1;
    }

    @Override protected void onDetachedFromWindow(){
        stop();
        super.onDetachedFromWindow();
    }

    void show(ChessRules b,int color,boolean enabled){
        boolean same=position!=null&&position.last==b.last&&position.side==b.side&&java.util.Arrays.equals(position.cells,b.cells);
        boolean slide=!same&&position!=null&&b.last>=0&&color==team&&position.side!=b.side
            &&position.cells[ChessRules.from(b.last)]!=0&&isAttachedToWindow()&&Motion.enabled(getContext());
        if(!same){
            if(travel!=null)travel.cancel();
            previous=slide?position:null;
            if(dropped!=b.last)dropped=-1;
            fraction=slide?0f:1f;
        }
        position=b;team=color;turn=enabled;
        moves=b.legal();check=b.check();
        dragging=false;press=-1;select(-1);
        if(slide){
            travel=android.animation.ValueAnimator.ofFloat(0,1);
            travel.setDuration(dropped>=0?125:230);
            travel.setInterpolator(Motion.BOTH);
            travel.addUpdateListener(t->{
                fraction=(float)t.getAnimatedValue();
                if(fraction>=1f){previous=null;dropped=-1;}
                invalidate();
            });
            travel.start();
        }else if(!same)dropped=-1;
        invalidate();
    }

    private void select(int square){
        if(hints!=null)hints.cancel();
        selected=square;
        java.util.Arrays.fill(legalDestination,false);
        dots=0f;
        if(square>=0){
            for(int m:moves)if(ChessRules.from(m)==square)legalDestination[ChessRules.to(m)]=true;
            if(Motion.enabled(getContext())){
                hints=android.animation.ValueAnimator.ofFloat(0,1);
                hints.setDuration(145);hints.setInterpolator(Motion.OUT);
                hints.addUpdateListener(t->{dots=(float)t.getAnimatedValue();invalidate();});
                hints.start();
            }else dots=1f;
        }
        invalidate();
    }

    @Override protected void onMeasure(int w,int h){
        int size=MeasureSpec.getSize(w);
        setMeasuredDimension(size,size);
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        mask.reset();
        float radius=w*.036f;
        mask.addRoundRect(new RectF(0,0,w,h),radius,radius,Path.Direction.CW);
    }

    private int at(int col,int row){
        return team>0?(7-row)*8+col:row*8+7-col;
    }

    private float x(int square){return team>0?square%8:7-square%8;}
    private float y(int square){return team>0?7-square/8:square/8;}

    private int hit(MotionEvent e){
        if(e.getX()<0||e.getY()<0||e.getX()>=getWidth()||e.getY()>=getHeight())return -1;
        return at((int)(e.getX()*8/getWidth()),(int)(e.getY()*8/getHeight()));
    }

    @Override public boolean onTouchEvent(MotionEvent e){
        if(!turn||position==null)return true;
        int target=hit(e);
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            if(previous!=null&&travel!=null)travel.end();
            press=target;beforePress=selected;dropped=-1;
            downX=e.getX();downY=e.getY();
            if(press>=0&&position.cells[press]*team>0){
                getParent().requestDisallowInterceptTouchEvent(true);
                if(press!=selected)select(press);
            }
        }else if(action==MotionEvent.ACTION_MOVE&&press>=0&&press==selected){
            float dx=e.getX()-downX,dy=e.getY()-downY;
            if(dragging||dx*dx+dy*dy>slop*slop){
                dragging=true;hover=target;
                dragX=e.getX();dragY=e.getY()-getWidth()*.055f;
                invalidate();
            }
        }else if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){
            dragging=false;press=-1;select(-1);
        }else if(action==MotionEvent.ACTION_UP&&press>=0){
            boolean dragged=dragging;
            dragging=false;press=-1;
            performClick();
            if(target>=0&&selected>=0&&legalDestination[target]){
                for(int m:moves)if(ChessRules.from(m)==selected&&ChessRules.to(m)==target){
                    int source=selected;
                    if(dragged&&ChessRules.promote(m)==0){
                        dropped=m;
                        dropX=dragX*8f/getWidth()-.5f;
                        dropY=dragY*8f/getWidth()-.5f;
                    }
                    turn=false;select(-1);
                    if(Motion.haptics())performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    pick.choose(source,target,m);
                    break;
                }
            }else if(target<0||target!=selected||(!dragged&&target==beforePress))select(-1);
            invalidate();
        }
        return true;
    }

    @Override public boolean performClick(){super.performClick();return true;}

    private void moving(Canvas c,float size,int start,int finish,boolean primary){
        float f=fraction;
        float startX=primary&&dropped>=0?dropX:x(start);
        float startY=primary&&dropped>=0?dropY:y(start);
        float centerX=startX+(x(finish)-startX)*f+.5f;
        float centerY=startY+(y(finish)-startY)*f+.5f;
        float scale=primary&&dropped>=0?1f+.24f*(1-f):1f+.085f*4*f*(1-f);
        int id=f<.72f?previous.cells[start]:position.cells[finish];
        piece(c,pen,id,(centerX-scale/2)*size,(centerY-scale/2)*size,size*scale,palette);
    }

    @Override protected void onDraw(Canvas c){
        if(position==null)return;
        int saved=c.save();
        c.clipPath(mask);
        float size=getWidth()/8f;
        pen.setTextSize(size*.19f);
        int last=position.last,from=ChessRules.from(last),to=ChessRules.to(last);
        boolean sliding=previous!=null;
        boolean castle=sliding&&Math.abs(previous.cells[from])==ChessRules.K&&Math.abs(from-to)==2;
        int rook=castle?(to+from)/2:-1;
        for(int row=0;row<8;row++)for(int col=0;col<8;col++){
            int t=at(col,row);
            float left=col*size,top=row*size;
            boolean pale=(row+col)%2==0;
            int color=pale?palette.light:palette.dark;
            if(last>=0&&(from==t||to==t))color=pale?palette.lastLight:palette.lastDark;
            if(check&&position.cells[t]==position.side*ChessRules.K)color=palette.check;
            if(t==selected||dragging&&t==hover&&legalDestination[t])color=palette.selected;
            pen.setColor(color);
            c.drawRect(left,top,left+size+.5f,top+size+.5f,pen);
            pen.setColor(palette.labels);
            if(col==0)c.drawText(ranks[t/8],left+size*.045f,top+size*.21f,pen);
            if(row==7)c.drawText(files[t%8],left+size*.82f,top+size*.94f,pen);
        }
        for(int t=0;t<64;t++){
            float left=x(t)*size,top=y(t)*size;
            int man=position.cells[t];
            if(sliding&&(t==to||t==rook))continue;
            if(man!=0&&t!=selected)piece(c,pen,man,left,top,size,palette);
            if(legalDestination[t]){
                pen.setColor((palette.labels&0xffffff)|0x98000000);
                boolean capture=man!=0||t==position.ep&&Math.abs(position.cells[selected])==ChessRules.P;
                if(capture){pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(size*.075f);}
                c.drawCircle(left+size/2,top+size/2,size*dots*(capture?.45f:.135f),pen);
                pen.setStyle(Paint.Style.FILL);
            }
        }
        if(sliding){
            int removed=to==previous.ep&&Math.abs(previous.cells[from])==ChessRules.P?to-8*previous.side:to;
            if(previous.cells[removed]!=0){
                float scale=Math.min(1f,(1-fraction)*1.6f);
                piece(c,pen,previous.cells[removed],(x(removed)+.5f-scale/2)*size,(y(removed)+.5f-scale/2)*size,size*scale,palette);
            }
            if(castle)moving(c,size,to>from?from+3:from-4,rook,false);
            moving(c,size,from,to,true);
        }
        c.restoreToCount(saved);
        if(selected>=0){
            float cx=dragging?dragX:(x(selected)+.5f)*size;
            float cy=dragging?dragY:(y(selected)+.5f-.045f*dots)*size;
            float w=size*(dragging?1.24f:1+.105f*dots);
            piece(c,pen,position.cells[selected],cx-w/2,cy-w/2,w,palette);
        }
    }
}
