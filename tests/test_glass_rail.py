import pathlib
import subprocess
import tempfile
import unittest

ROOT=pathlib.Path(__file__).resolve().parents[1]
JAVA=ROOT/"inject/java/cat/narezany/margyt"
FILES={
"android/graphics/drawable/Drawable.java":"package android.graphics.drawable;public class Drawable{}",
"android/view/ViewTreeObserver.java":"""
package android.view;
public class ViewTreeObserver{
    public interface OnGlobalLayoutListener{void onGlobalLayout();}
    public boolean isAlive(){return true;}
    public void addOnGlobalLayoutListener(OnGlobalLayoutListener l){}
    public void removeOnGlobalLayoutListener(OnGlobalLayoutListener l){}
}""",
"android/view/View.java":"""
package android.view;
import android.graphics.drawable.Drawable;
public class View{
    public interface OnAttachStateChangeListener{void onViewAttachedToWindow(View v);void onViewDetachedFromWindow(View v);}
    public static final int VISIBLE=0,GONE=8;
    public ViewGroup parent;
    public int visibility=0,pb;
    public void setVisibility(int v){visibility=v;}
    public int getPaddingLeft(){return 0;}
    public int getPaddingTop(){return 0;}
    public int getPaddingRight(){return 0;}
    public int getPaddingBottom(){return pb;}
    public void setPadding(int l,int t,int r,int b){pb=b;}
    public int id,y;
    public boolean click,shown=true;
    public Drawable bg=new Drawable();
    public ViewGroup.MarginLayoutParams params=new ViewGroup.MarginLayoutParams();
    public View(int key,int top,int height){id=key;y=top;params.height=height;}
    public void addOnAttachStateChangeListener(OnAttachStateChangeListener l){}
    public void removeOnAttachStateChangeListener(OnAttachStateChangeListener l){}
    public ViewTreeObserver getViewTreeObserver(){return new ViewTreeObserver();}
    public boolean isAttachedToWindow(){return true;}
    public boolean isShown(){return shown;}
    public boolean isClickable(){return click;}
    public boolean isLongClickable(){return false;}
    public int getWidth(){return 412;}
    public int getHeight(){return params.height;}
    public int getId(){return id;}
    public int getVisibility(){return shown?visibility:8;}
    public float getAlpha(){return 1;}
    public Object getParent(){return parent;}
    public Drawable getBackground(){return bg;}
    public void setBackground(Drawable d){bg=d;}
    public ViewGroup.LayoutParams getLayoutParams(){return params;}
    public void setLayoutParams(ViewGroup.LayoutParams p){params=(ViewGroup.MarginLayoutParams)p;}
    public void getLocationInWindow(int[] out){out[0]=0;out[1]=y;}
}""",
"android/view/ViewGroup.java":"""
package android.view;
public class ViewGroup extends View{
    public static class LayoutParams{public int height;}
    public static class MarginLayoutParams extends LayoutParams{public int bottomMargin;}
    java.util.List<View> children=new java.util.ArrayList<>();
    public ViewGroup(int id,int y,int h){super(id,y,h);}
    public void add(View v){v.parent=this;children.add(v);}
    public View getChildAt(int i){return children.get(i);}
    public int getChildCount(){return children.size();}
}""",
"android/widget/LinearLayout.java":"""
package android.widget;
public class LinearLayout extends android.view.ViewGroup{
    public static final int VERTICAL=1;
    public LinearLayout(int id,int y,int h){super(id,y,h);}
    public int getOrientation(){return VERTICAL;}
}""",
"com/ss/VerticalViewPager.java":"""
package com.ss;
public class VerticalViewPager extends android.view.ViewGroup{
    public int margin=0;
    public VerticalViewPager(int id,int y,int h){super(id,y,h);}
    public int getPageMargin(){return margin;}
    public void setPageMargin(int m){margin=m;}
}""",
"cat/narezany/margyt/RailCheck.java":"""
package cat.narezany.margyt;
import android.view.*;
import android.graphics.drawable.Drawable;
public class RailCheck{
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        for(boolean wrap:new boolean[]{true,false}){
            GlassRail rail=new GlassRail();
            ViewGroup root=new ViewGroup(0x7f0a4fba,0,915);
            ViewGroup body=new ViewGroup(0x7f0a8417,0,915);
            ViewGroup page=new ViewGroup(0x7f0a2fb2,0,915);
            ViewGroup feed=new ViewGroup(0x7f0a7f3e,0,868);
            ViewGroup bar=new ViewGroup(0x7f0a4fb5,868,47);
            ViewGroup outer=new ViewGroup(0x7f0a8463,868,47);
            ViewGroup inner=new ViewGroup(0x7f0a8462,868,47);
            View line=new View(0x7f0a0ef8,867,1);
            View strip=new View(15,868,47);
            View control=new View(17,868,47);
            control.click=true;
            ViewGroup alternate=new ViewGroup(0x7f0a4fa6,868,47);
            alternate.add(new View(88,868,47));
            body.add(alternate);
            View unrelated=new View(18,501,47);
            root.add(body);root.add(line);body.add(page);page.add(feed);
            feed.params.bottomMargin=47;
            page.add(strip);page.add(control);page.add(unrelated);
            if(wrap){root.add(outer);outer.add(inner);inner.add(bar);}
            else root.add(bar);
            Drawable original=line.bg;
            rail.sync(bar,1,0,500);
            check(alternate.bg==null&&line.bg==null&&feed.params.bottomMargin==47&&strip.bg==null);
            check(control.bg!=null&&unrelated.bg!=null&&page.bg!=null&&body.bg!=null);
            check(bar.getHeight()==47&&outer.getHeight()==47&&inner.getHeight()==47&&(!wrap||inner.bg==null&&outer.bg==null));
            Drawable updated=new Drawable();
            strip.bg=updated;
            rail.sync(bar,1,4,510);
            check(strip.bg==null);
            rail.restore();
            check(alternate.bg!=null&&strip.bg==updated&&line.bg==original&&feed.params.bottomMargin==47);
            check(inner.bg!=null&&outer.bg!=null&&bar.getHeight()==47);
            rail.sync(bar,1,0,860);
            feed.params.bottomMargin=77;
            rail.onViewDetachedFromWindow(bar);
            check(feed.params.bottomMargin==77&&line.bg==original);
            bar.id=36;
            rail.sync(bar,1,1,1250);
            check(line.bg==original&&bar.getHeight()==47);
        }
        GlassRail rail=new GlassRail();
        ViewGroup root=new ViewGroup(0x7f0a4fba,0,915);
        ViewGroup body=new ViewGroup(0x7f0a8417,0,915);
        android.widget.LinearLayout column=new android.widget.LinearLayout(0x7f0a0001,0,915);
        ViewGroup wrapper=new ViewGroup(0x7f0aa02c,0,868);
        com.ss.VerticalViewPager pager=new com.ss.VerticalViewPager(0x7f0aa116,0,868);
        View first=new View(1,0,868),second=new View(2,868,868);
        View spacer=new View(0x7f0a0ef2,868,47);
        ViewGroup bar=new ViewGroup(0x7f0a4fb5,868,47);
        root.add(body);body.add(column);column.add(wrapper);wrapper.add(pager);pager.add(first);pager.add(second);column.add(spacer);root.add(bar);
        Drawable black=spacer.bg;
        rail.sync(bar,1,0,500);
        check(spacer.visibility==View.VISIBLE&&spacer.bg==null&&pager.margin==47&&first.pb==0);
        pager.margin=0;
        spacer.bg=black;
        rail.sync(bar,1,0,520);
        check(pager.margin==47&&spacer.bg==null);
        rail.restore();
        check(pager.margin==0&&spacer.bg==black&&spacer.visibility==View.VISIBLE);
        check(UiStyle.builtIn(UiStyle.GLASS)==UiStyle.LIQUID);
        check(UiStyle.builtIn(UiStyle.MD3)==UiStyle.MATERIAL);
        check(UiStyle.builtIn(UiStyle.FLUENT)==UiStyle.ACRYLIC);
    }
}"""
}

class Rail(unittest.TestCase):
    def test_scoped_cleanup_and_restore(self):
        with tempfile.TemporaryDirectory() as tmp:
            out=pathlib.Path(tmp)
            for path,source in FILES.items():
                target=out/path
                target.parent.mkdir(parents=True,exist_ok=True)
                target.write_text(source)
            subprocess.run(["javac","-d",tmp,str(JAVA/"GlassRail.java"),str(JAVA/"UiStyle.java"),*[str(out/file) for file in FILES]],check=True)
            subprocess.run(["java","-cp",tmp,"cat.narezany.margyt.RailCheck"],check=True)
