package cat.narezany.margyt;

final class StopCross extends android.view.View{
    private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    StopCross(android.content.Context context){super(context);}
    @Override protected void onDraw(android.graphics.Canvas canvas){
        float unit=getResources().getDisplayMetrics().density,cx=getWidth()/2f,cy=getHeight()/2f,arm=5*unit;
        paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(isPressed()?0x3DFFFFFF:0x1FFFFFFF);canvas.drawCircle(cx,cy,15*unit,paint);
        paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);paint.setStrokeWidth(2*unit);paint.setColor(0xFFF2F0F5);
        canvas.drawLine(cx-arm,cy-arm,cx+arm,cy+arm,paint);canvas.drawLine(cx+arm,cy-arm,cx-arm,cy+arm,paint);
    }
    @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
}
