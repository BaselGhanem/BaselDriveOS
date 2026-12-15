package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import com.google.zxing.common.BitMatrix;

/** A real, square black-on-white code; branding and scanner marks never touch it. */
final class CarPairCodeView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line=new Path();
    private BitMatrix code;
    private boolean linked;
    CarPairCodeView(Context c){super(c);describe();}
    void setCode(BitMatrix value){if(code!=value){code=value;describe();invalidate();}}
    boolean hasCode(){return code!=null;}
    void linked(boolean value){if(linked!=value){linked=value;describe();invalidate();}}
    private void describe(){
        setContentDescription(code!=null?"رمز QR لربط الهاتف بالسيارة":linked?"الهاتف متصل":"بانتظار عرض رمز الاقتران");
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),x=w/2,y=h/2,s=Math.min(w,h);
        if(s<=0)return;
        if(code!=null){
            float width=Math.min(w*.86f,h*.95f);
            int count=code.getWidth(),step=PairQrGrid.modulePixels((int)width,count);
            if(step<1)return;
            int size=step*count,left=Math.round(x-size*.5f),top=Math.round(y-size*.5f);
            float frame=Math.max(6,s*.045f);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xff16383d);
            c.drawRoundRect(left-2*frame,top-2*frame,left+size+2*frame,top+size+2*frame,frame*2,frame*2,paint);
            paint.setColor(0xfff6fffc);
            c.drawRoundRect(left-frame,top-frame,left+size+frame,top+size+frame,frame,frame,paint);
            paint.setAntiAlias(false);paint.setColor(0xffffffff);
            c.drawRect(left,top,left+size,top+size,paint);
            paint.setColor(0xff000000);
            for(int row=0;row<count;row++){
                int col=0;
                while(col<count){
                    if(!code.get(col,row)){col++;continue;}
                    int start=col++;
                    while(col<count&&code.get(col,row))col++;
                    c.drawRect(left+start*step,top+row*step,left+col*step,top+(row+1)*step,paint);
                }
            }
            paint.setAntiAlias(true);
            return;
        }
        // Static, wide illustration: two devices connected by one luminous path.
        float k=s*.72f;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,s*.007f));
        paint.setColor(0xff254956);
        c.drawCircle(x,y,k*.61f,paint);c.drawCircle(x,y,k*.79f,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff0b232b);
        c.drawRoundRect(x-k*.95f,y-k*.31f,x-k*.11f,y+k*.31f,k*.08f,k*.08f,paint);
        c.drawRoundRect(x+k*.38f,y-k*.52f,x+k*.89f,y+k*.52f,k*.08f,k*.08f,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(2,s*.015f));paint.setColor(0xff8af4dc);
        c.drawRoundRect(x-k*.95f,y-k*.31f,x-k*.11f,y+k*.31f,k*.08f,k*.08f,paint);
        c.drawRoundRect(x+k*.38f,y-k*.52f,x+k*.89f,y+k*.52f,k*.08f,k*.08f,paint);
        c.drawLine(x-k*.67f,y+k*.44f,x-k*.38f,y+k*.44f,paint);
        c.drawLine(x+k*.53f,y+k*.36f,x+k*.73f,y+k*.36f,paint);
        if(linked){
            line.reset();line.moveTo(x-k*.28f,y-k*.10f);line.lineTo(x-k*.08f,y+k*.08f);line.lineTo(x+k*.22f,y-k*.20f);
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(Math.max(2.5f,s*.024f));c.drawPath(line,paint);
        }else{
            paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<3;i++)c.drawCircle(x+k*(.015f+.10f*i),y,k*.016f,paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
