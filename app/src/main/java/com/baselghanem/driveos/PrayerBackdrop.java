package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Static layers, rebuilt only if the next prayer changes (or the card is resized). */
final class PrayerBackdrop extends View {
    private static final float[][] STARS={{.07f,.17f},{.15f,.43f},{.24f,.13f},{.32f,.32f},
        {.45f,.18f},{.56f,.09f},{.62f,.28f},{.73f,.12f},{.83f,.25f},{.91f,.14f}};
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds=new RectF();
    private final Path rounded=new Path(),land=new Path(),crescent=new Path(),cut=new Path();
    private PrayerScene scene=PrayerScene.UNKNOWN;
    private Shader sky,glow;
    private float x,y,r;
    PrayerBackdrop(Context context){
        super(context);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void setScene(PrayerScene next){
        if(scene==next)return;
        scene=next;prepare(getWidth(),getHeight());invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){prepare(w,h);}
    private void prepare(int w,int h){
        if(w<=0||h<=0)return;
        float radius=Math.min(20*getResources().getDisplayMetrics().density,h*.25f);
        bounds.set(0,0,w,h);rounded.reset();rounded.addRoundRect(bounds,radius,radius,Path.Direction.CW);
        x=w*(scene==PrayerScene.ASR?.64f:scene==PrayerScene.DHUHR?.46f:.28f);
        y=h*scene.height;r=Math.min(w,h)*.19f;
        sky=new LinearGradient(0,0,w,h,new int[]{scene.horizon,scene.sky,scene.sky},
            new float[]{0,.64f,1},Shader.TileMode.CLAMP);
        glow=new RadialGradient(x,y,r*3,new int[]{withAlpha(scene.light,112),withAlpha(scene.light,0)},null,Shader.TileMode.CLAMP);
        crescent.reset();cut.reset();
        crescent.addCircle(x,y,r,Path.Direction.CW);
        cut.addCircle(x+r*.42f,y-r*.31f,r*.84f,Path.Direction.CW);
        crescent.op(cut,Path.Op.DIFFERENCE);
    }
    @Override protected void onDraw(Canvas c){
        if(sky==null)return;
        float w=getWidth(),h=getHeight();
        c.save();c.clipPath(rounded);
        ink.setShader(sky);c.drawRect(bounds,ink);
        ink.setShader(glow);c.drawRect(bounds,ink);ink.setShader(null);
        if(scene.stars){
            ink.setColor(withAlpha(scene.light,154));
            for(int i=0;i<STARS.length;i++)c.drawCircle(w*STARS[i][0],h*STARS[i][1],h*(i%3==0?.015f:.009f),ink);
        }
        ink.setColor(withAlpha(scene.light,scene==PrayerScene.UNKNOWN?0:185));
        if(scene==PrayerScene.ISHA)c.drawPath(crescent,ink);
        else if(scene!=PrayerScene.FAJR)c.drawCircle(x,y,r,ink);
        else c.drawOval(x-r*1.35f,y-r*.14f,x+r*1.35f,y+r*.14f,ink);
        if(scene.ridges||scene==PrayerScene.ASR){
            ridge(c,w,h,.74f,.12f,0xff29263c);
            ridge(c,w,h,.88f,.09f,0xff171d30);
        }
        ink.setColor(0x67071019);c.drawRect(bounds,ink);
        c.restore();
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(Math.max(2,h*.015f));
        ink.setColor(withAlpha(scene.light,91));c.drawPath(rounded,ink);ink.setStyle(Paint.Style.FILL);
    }
    private void ridge(Canvas c,float w,float h,float base,float rise,int shade){
        land.reset();land.moveTo(0,h*base);
        land.cubicTo(w*.18f,h*(base-rise),w*.25f,h*(base+rise),w*.48f,h*base);
        land.cubicTo(w*.65f,h*(base-rise*1.1f),w*.84f,h*(base+rise*.62f),w,h*(base-rise*.42f));
        land.lineTo(w,h);land.lineTo(0,h);land.close();
        ink.setColor(shade);c.drawPath(land,ink);
    }
    private static int withAlpha(int color,int alpha){return (color&0xffffff)|(alpha<<24);}
}
