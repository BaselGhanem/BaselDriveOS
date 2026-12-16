package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.StaticLayout;
import android.text.TextPaint;

import android.view.View;

/** Clips a single intact, shaped Arabic verse to the header, advancing with Sakinah's audio clock. */
final class SakinahTicker extends View {
    static final class Sample {
        final String key,text;
        final long elapsed,duration;
        final float rate;
        Sample(String key,String text,long elapsed,long duration,float rate) {
            this.key=key;this.text=text;this.elapsed=elapsed;this.duration=duration;this.rate=rate;
        }
    }
    private final TextPaint paint=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private StaticLayout line;
    private Sample sample;
    private long sampledAt;
    SakinahTicker(Context context,Typeface face) {
        super(context);
        HeadlineStyle.attach(paint,face);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void render(Sample next) {
        Sample previous=sample;
        sample=next;sampledAt=SystemClock.uptimeMillis();
        if(next==null){line=null;invalidate();return;}
        if(previous==null || !previous.key.equals(next.key) || !previous.text.equals(next.text) || line==null) {
            layoutVerse(next.text);
        }
        invalidate();
    }
    static float progress(long elapsed,long duration) {
        return duration<=0?0f:Math.max(0f,Math.min(1f,(elapsed-.05f*duration)/(.89f*duration)));
    }
    private void layoutVerse(String text) {
        line=HeadlineStyle.shape(text,paint);
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh) {
        super.onSizeChanged(w,h,ow,oh);
        HeadlineStyle.fit(this,paint);
        if(sample!=null)layoutVerse(sample.text);
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Sample s=sample;
        if(s==null||line==null)return;
        int left=getPaddingLeft(),right=getWidth()-getPaddingRight(),width=right-left;
        if(width<=0)return;
        float pan=Math.max(0,line.getWidth()-width);
        long since=Math.max(0,SystemClock.uptimeMillis()-sampledAt);
        boolean animate=CockpitMotion.enabled();
        long elapsed=Math.min(s.duration,s.elapsed+(animate?Math.round(Math.min(410,since)*s.rate):0));
        float progress=animate?progress(elapsed,s.duration):0f;
        float x=pan>0?right-line.getWidth()+pan*progress:left+(width-line.getWidth())/2f;
        float y=(getHeight()-line.getHeight())/2f;
        int saved=canvas.save();
        canvas.clipRect(left,0,right,getHeight());
        canvas.translate(x,y);
        line.draw(canvas);
        canvas.restoreToCount(saved);
        if(animate&&pan>0&&elapsed<s.duration&&progress<1f&&since<410&&isShown())postInvalidateOnAnimation();
    }
}

