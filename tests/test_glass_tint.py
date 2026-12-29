import pathlib
import subprocess
import tempfile
import unittest

JAVA=pathlib.Path(__file__).resolve().parents[1]/"inject/java/cat/narezany/margyt"

class GlassTintTest(unittest.TestCase):
    def test_tint_and_feed_bounds(self):
        with tempfile.TemporaryDirectory() as tmp:
            out=pathlib.Path(tmp)
            context=out/"Context.java"
            context.write_text("""
package android.content;
public class Context{
    public Integer level;
    public int writes;
    public Context getSharedPreferences(String name,int flags){return this;}
    public int getInt(String key,int fallback){return level==null?fallback:level;}
    public Context edit(){return this;}
    public Context putInt(String key,int value){level=value;return this;}
    public void apply(){writes++;}
}
""")
            harness=out/"GlassCheck.java"
            harness.write_text("""
package cat.narezany.margyt;
import android.content.Context;
class Margy{
    static Context screen;
    static String PREFS="local";
    static Context context(){return screen;}
}
public class GlassCheck{
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        check(GlassTint.get()==50);
        Context c=Margy.screen=new Context();
        check(GlassTint.get()==50);
        GlassTint.set(c,60);
        GlassTint.set(c,60);
        check(c.writes==1&&c.level==60);
        GlassTint.reload();
        check(GlassTint.get()==60);
        GlassTint.set(c,-3);
        check(c.level==0&&GlassTint.get()==0);
        GlassTint.set(c,110);
        check(c.level==100&&GlassTint.get()==100);
        c.level=17;
        GlassTint.reload();
        check(GlassTint.get()==17);
        float previous=0;
        for(int i=0;i<=100;i++){
            float radius=GlassTint.blur(i);
            check(radius>previous&&radius<=16.01f);
            previous=radius;
            float[] dark=GlassTint.matrix(i,true);
            float[] light=GlassTint.matrix(i,false);
            check(dark[18]==1&&dark[19]==0&&light[18]==1&&light[19]==0);
            check(dark[4]<=light[4]&&dark[9]<=light[9]);
            if(i==0)check(dark[4]==0&&light[4]==0&&dark[0]>1&&dark[1]<0);
            if(i==100)check(dark[0]>0&&dark[0]<1&&dark[4]>0&&light[4]>dark[4]);
        }
        check(GlassTint.blur(0)<1f&&Math.abs(GlassTint.blur(50)-3.2f)<.01f&&GlassTint.blur(100)>15f&&GlassTint.blur(0)==GlassTint.blur(-5));
        check(GlassTint.blur(110)==GlassTint.blur(100));
        for(int width:new int[]{320,360,412,480,1080,1440}){
            int h=width*2,bar=width/8;
            for(int shift=-h/3;shift<=bar*2;shift++){
                boolean overlap=GlassStrip.intersects(0,shift-h,width,shift,0,0,width,bar);
                check(overlap==(shift>0));
                check(GlassStrip.crossing(shift,h+shift,h)==(shift>0));
                check(GlassStrip.crossing(h+shift,2*h+shift,h)==(h+shift<h-1));
            }
            check(!GlassStrip.intersects(0,-h,width,0,0,0,width,bar));
            check(!GlassStrip.intersects(width,-h,width*2,bar,0,0,width,bar));
            check(!GlassStrip.intersects(0,bar,width,h,0,0,width,bar));
            check(!GlassStrip.crossing(0,h,h));
            check(!GlassStrip.crossing(-h,-1,h));
            check(GlassStrip.crossing(h-20,2*h-20,h));
            check(GlassStrip.crossing(0,h+20,h));
        }
    }
}
""")
            subprocess.run(["javac","-d",tmp,str(context),str(harness),str(JAVA/"GlassTint.java"),str(JAVA/"GlassStrip.java")],check=True)
            subprocess.run(["java","-cp",tmp,"cat.narezany.margyt.GlassCheck"],check=True)
