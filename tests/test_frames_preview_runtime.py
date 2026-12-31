"""Exercise the actual frame preview with shape changes and a rotating mask."""
import pathlib
import shutil
import subprocess
import tempfile
import unittest

from test_settings_safety_runtime import method

ROOT = pathlib.Path(__file__).resolve().parents[1]


class FramesPreviewRuntimeTest(unittest.TestCase):
    @unittest.skipUnless(shutil.which('javac') and shutil.which('java'), 'JDK required')
    def test_selected_shape_frame_and_stationary_photo(self):
        frame = method('Frames.java', '    public static final class Frame {')
        border = method('Frames.java', '    private static final class Border {')
        worn = method('Frames.java', '    static String mineWorn() {')
        preview = method('Frames.java', '    static final class Preview extends View {')
        sources = {
            'android/content/Context.java': 'package android.content;public class Context{}',
            'android/view/View.java': '''package android.view;public class View{
 public int width=320,height=190;android.content.Context context;
 public View(android.content.Context c){context=c;}public android.content.Context getContext(){return context;}
 public static class Metrics {public float density=2;public Metrics getDisplayMetrics(){return this;}}
 public Metrics getResources(){return new Metrics();}
 public int getWidth(){return width;}public int getHeight(){return height;}public void invalidate(){}
 public void postDelayed(Runnable r,long ms){}protected void onDraw(android.graphics.Canvas c){}
}''',
            'android/graphics/RectF.java': '''package android.graphics;public class RectF{
 public float left,top,right,bottom;public void set(float l,float t,float r,float b){left=l;top=t;right=r;bottom=b;}
 public float width(){return right-left;}
}''',
            'android/graphics/Rect.java': '''package android.graphics;public class Rect{
 public int left,top,right,bottom;public void set(int l,int t,int r,int b){left=l;top=t;right=r;bottom=b;}
}''',
            'android/graphics/Matrix.java': '''package android.graphics;public class Matrix{
 public float sx,sy,x,y,angle;public void setScale(float a,float b){sx=a;sy=b;x=y=angle=0;}
 public void postTranslate(float a,float b){x+=a;y+=b;}public void postRotate(float a,float x,float y){angle+=a;}
}''',
            'android/graphics/Path.java': '''package android.graphics;public class Path{
 public String shape;public float angle;public void rewind(){shape=null;angle=0;}
 public void transform(Matrix m,Path p){p.addPath(this,m);}
 public void addPath(Path p,Matrix m){shape=p.shape;angle=m.angle;}
}''',
            'android/graphics/Shader.java': '''package android.graphics;public class Shader{
 public enum TileMode{CLAMP}public Matrix matrix;public void setLocalMatrix(Matrix m){matrix=m;}
}''',
            'android/graphics/BitmapShader.java': 'package android.graphics;public class BitmapShader extends Shader{public BitmapShader(Bitmap b,TileMode a,TileMode c){}}',
            'android/graphics/Paint.java': '''package android.graphics;public class Paint{
 public static int ANTI_ALIAS_FLAG=1,FILTER_BITMAP_FLAG=2;Shader shader;
 public enum Style{STROKE}public enum Join{ROUND}
 public float width;public int color;
 public void setStyle(Style style){}public void setStrokeJoin(Join join){}public void setStrokeWidth(float w){width=w;}
 public Paint(int flags){}public void setColor(int c){color=c;}public void setShader(Shader s){shader=s;}public Shader getShader(){return shader;}
}''',
            'android/graphics/Bitmap.java': '''package android.graphics;public class Bitmap{
 public String name;int width,height;public Bitmap(String n,int w,int h){name=n;width=w;height=h;}
 public int getWidth(){return width;}public int getHeight(){return height;}
}''',
            'android/graphics/Canvas.java': '''package android.graphics;public class Canvas{
 public String mask,bitmap,clipped;public float maskAngle,bitmapAngle,shaderAngle,angle,cx,cy;
 public boolean noteClipped;public double minX,minY,maxX,maxY;
 public int save(){return 1;}public void restoreToCount(int n){angle=0;clipped=null;}
 public void rotate(float a,float x,float y){angle=a;cx=x;cy=y;}
 public boolean clipPath(Path p){clipped=p.shape;return true;}
 public void drawCircle(float x,float y,float r,Paint p){throw new AssertionError("hardcoded circle");}
 public String frameClip;public int stroke;
 public void drawPath(Path path,Paint p){
  mask=path.shape;maskAngle=path.angle+angle;
  if(p.getShader()!=null)shaderAngle=p.getShader().matrix.angle+angle;
  if(p.width>0){stroke=p.color;frameClip=clipped;}
 }
 public void drawBitmap(Bitmap b,Rect from,Rect to,Paint p){
  if(b.name.equals("note"))noteClipped=clipped!=null;
 }
 public void drawBitmap(Bitmap b,Rect from,RectF to,Paint p){
  frameClip=clipped;
  bitmap=b.name;bitmapAngle=angle;if(b.name.equals("note"))noteClipped=clipped!=null;
  minX=minY=Double.POSITIVE_INFINITY;maxX=maxY=Double.NEGATIVE_INFINITY;
  double a=Math.toRadians(angle),co=Math.cos(a),si=Math.sin(a);
  for(float x:new float[]{to.left,to.right})for(float y:new float[]{to.top,to.bottom}){
   double px=cx+(x-cx)*co-(y-cy)*si,py=cy+(x-cx)*si+(y-cy)*co;
   minX=Math.min(minX,px);maxX=Math.max(maxX,px);minY=Math.min(minY,py);maxY=Math.max(maxY,py);
  }
 }
}''',
            'cat/narezany/margyt/AvatarShape.java': '''package cat.narezany.margyt;class AvatarShape{
 static String shape="circle";static boolean spin;static int redraws;
 static String chosen(){return shape;}static boolean turning(){return spin;}static float angle(){return 37;}
 static android.graphics.Path chosenUnit(){android.graphics.Path p=new android.graphics.Path();p.shape=shape;return p;}
 static void again(Object who){redraws++;}
}''',
            'cat/narezany/margyt/Badges.java': 'package cat.narezany.margyt;class Badges{static android.graphics.Bitmap note(){return new android.graphics.Bitmap("note",64,64);}}',
            'cat/narezany/margyt/Frames.java': '''package cat.narezany.margyt;
import android.content.Context;import android.view.View;import android.graphics.*;import java.util.Map;
public class Frames{
 static Bitmap own=new Bitmap("face",400,200);
 static Bitmap face(View v){return own;}
 static final String OUTLINE="local:outline",CUSTOM="local:custom";
 static final Frame outline=new Frame(OUTLINE,"",1,0,"","",new java.util.HashMap<>());
 static final Frame custom=new Frame(CUSTOM,"",1,0,"","",new java.util.HashMap<>());
 static class Accent {static int colour(){return 0xff3cf6d5;}}
 static class FrameFile {
  static boolean present=true;
  static boolean exists(){return present;}
  static Bitmap image(Context c){return new Bitmap("user",512,512);}
  static void clear(){}
 }
 static class LocalProfile {
  static String value=CUSTOM;
  static String get(String option,String fallback){return value;}
  static void set(String option,String id){value=id;}
 }
''' + frame + border + worn + preview + '}',
            'cat/narezany/margyt/Check.java': '''package cat.narezany.margyt;
import android.graphics.*;import java.util.*;
public class Check{
 static void ck(boolean v,String s){if(!v)throw new AssertionError(s);}
 public static void main(String[] args){
  String[] shapes={"circle","rounded","square","cookie","clover","burst","sun","pentagon","hexagon","heart"};
  Map<String,String> pictures=new HashMap<>();for(String shape:shapes)pictures.put(shape,"glow_"+shape);
  Frames.Frame frame=new Frames.Frame("supporter","default",1.55f,0,"","",pictures);
  Frames.Preview preview=new Frames.Preview(new android.content.Context(),0);
  ck(Frames.mineWorn().equals(Frames.CUSTOM),"file is present");
  Frames.FrameFile.present=false;
  ck(Frames.mineWorn().isEmpty() && Frames.LocalProfile.value.isEmpty(),"missing file clears preference");
  Frames.LocalProfile.value="local:glow";
  ck(Frames.mineWorn().isEmpty(),"old selections are cleared");
  Frames.LocalProfile.value=Frames.OUTLINE;
  ck(Frames.mineWorn().equals(Frames.OUTLINE),"outline needs no file");
  Frames.FrameFile.present=true;
  for(int size:new int[]{40,320})for(String shape:shapes)for(boolean spin:new boolean[]{false,true})for(Frames.Frame selected:new Frames.Frame[]{null,Frames.custom,Frames.outline}){
   preview.set(selected);
   preview.width=size;preview.height=size==40?40:190;AvatarShape.shape=shape;AvatarShape.spin=spin;
   Canvas canvas=new Canvas();int redraws=AvatarShape.redraws;preview.onDraw(canvas);
   ck(shape.equals(canvas.mask),"preview avatar follows selected "+shape);
   ck(canvas.maskAngle==(spin?37:0),"mask rotation");
   if(selected!=null)ck(shape.equals(canvas.frameClip),"mask and frame use same shape");
   if(selected==Frames.custom){
    ck("user".equals(canvas.bitmap),"custom frame drawn");
    ck(canvas.bitmapAngle==canvas.maskAngle,"mask and frame rotate together");
   }else if(selected==Frames.outline)ck(canvas.stroke==0xff3cf6d5,"solid accent stroke");
   else ck(canvas.stroke==0&&canvas.bitmap==null,"no frame");
   ck(canvas.shaderAngle==0,"the photo does not rotate");
   ck(AvatarShape.redraws==redraws+(spin?1:0),"only spinning previews request animation");
   if(selected==Frames.custom)ck(canvas.minX>=-1&&canvas.minY>=-1&&canvas.maxX<=preview.width+1&&canvas.maxY<=preview.height+1,"full rotating frame fits the showcase");
  }
  Frames.own=null;AvatarShape.spin=false;preview.onDraw(new Canvas());Canvas empty=new Canvas();preview.onDraw(empty);
  ck(empty.noteClipped,"fallback icon is clipped to the selected avatar shape");
  ck(("glow_"+AvatarShape.shape).equals(frame.picture()),"remote picture uses shape");
  pictures.remove(AvatarShape.shape);ck("default".equals(frame.picture()),"missing artwork falls back to default");
 }
}''',
        }
        with tempfile.TemporaryDirectory() as folder:
            paths = []
            for name, content in sources.items():
                path = pathlib.Path(folder) / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(content)
                paths.append(str(path))
            built = subprocess.run(['javac', '-d', folder, *paths], capture_output=True, text=True)
            self.assertEqual(0, built.returncode, built.stderr)
            ran = subprocess.run(['java', '-cp', folder, 'cat.narezany.margyt.Check'], capture_output=True, text=True)
            self.assertEqual(0, ran.returncode, ran.stderr)
