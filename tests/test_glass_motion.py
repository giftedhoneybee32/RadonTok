import pathlib
import subprocess
import tempfile
import unittest

ROOT=pathlib.Path(__file__).resolve().parents[1]
SOURCE=ROOT/"inject/java/cat/narezany/margyt/GlassMotion.java"

class Motion(unittest.TestCase):
    def test_drag_release_and_frame_gaps(self):
        harness="""
package cat.narezany.margyt;

public class MotionCheck {
    static void check(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
    }

    static void run(int hz,float unit){
        GlassMotion m=new GlassMotion();
        float start=52*unit,end=360*unit;
        check(!m.advance(0,start,false,true,unit),"initial");
        float rest=m.lensHalfWidth(76.8f*unit,unit);
        check(Math.abs(rest-35.4f*unit)<.01f,"rest width");
        boolean stretched=false;
        boolean swayed=false;
        for(int frame=1;frame<=hz;frame++){
            int t=Math.round(1000f*frame/hz);
            float target=start+(end-start)*Math.min(1,t/300f);
            m.advance(t,target,true,true,unit);
            check(m.lift>=0&&m.lift<=1.12f,"overshoot");
            check(m.stretch>=0&&m.stretch<=.301f,"stretch");
            if(m.stretch>.16f)stretched=true;
            if(m.direction>.5f)swayed=true;
            check(Math.abs(m.direction)<=1&&m.rise<1.15f,"liquid shape");
            if(t>600)check(Math.abs(m.x-end)<unit,"follow");
        }
        check(stretched&&swayed,"speed");
        check(m.lift==1&&m.stretch==0,"rest");
        check(Math.abs(m.lensHalfWidth(76.8f*unit,unit)-1.5f*rest)<.01f,"held width");
        float half=m.lensHalfHeight(20.5f*unit,unit);
        check(Math.abs(half-30f*unit)<.01f,"held height");
        float cy=23.5f*unit;
        float pad=16*unit;
        check(cy-half<0&&cy+half>47*unit,"overflow");
        check(cy+pad-half>0&&cy+pad+half<(47*unit+2*pad),"not cropped in layer");
        check(Math.abs((cy+pad-half+cy+pad+half)/2-pad-cy)<.01f,"centered");
        boolean moved=true;
        boolean reversed=false;
        for(int frame=1;frame<=hz;frame++){
            int t=1000+Math.round(1000f*frame/hz);
            moved=m.advance(t,start,false,true,unit);
            if(m.direction<-.3f)reversed=true;
            check(Math.abs(m.x-start)<=(end-start),"bounded");
        }
        check(reversed,"reversed");
        check(!moved&&m.x==start&&m.lift==0,"settled");
        m.advance(9800,end,true,true,unit);
        check(m.x>start&&m.x<end,"long gap");
        check(!m.advance(9900,end,false,false,unit)&&m.x==end&&m.lift==0,"disabled");
        m.advance(9999,Float.NaN,true,true,unit);
        check(Float.isNaN(m.x)&&m.lift==0,"reset");
    }

    public static void main(String[] args){
        for(int hz:new int[]{24,30,60,90,120,144})for(float scale:new float[]{1,2.625f,3.5f})run(hz,scale);
        for(int n=3;n<=6;n++){
            float half=384f/(2*n);
            check(GlassMotion.center(-20,14,398,n)==14+half,"left");
            check(GlassMotion.center(480,14,398,n)==398-half,"right");
            check(GlassMotion.center(200,14,398,n)==200,"middle");
        }
    }
}
"""
        with tempfile.TemporaryDirectory() as tmp:
            path=pathlib.Path(tmp)/"MotionCheck.java"
            path.write_text(harness)
            subprocess.run(["javac","-d",tmp,str(SOURCE),str(path)],check=True)
            subprocess.run(["java","-cp",tmp,"cat.narezany.margyt.MotionCheck"],check=True)
