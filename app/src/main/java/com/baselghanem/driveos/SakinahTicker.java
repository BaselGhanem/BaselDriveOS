package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.util.TypedValue;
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
    private static final float VERSE_SIZE_SP=26f;
    private final TextPaint paint=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private StaticLayout line;
    private Sample sample;
    private long sampledAt;
    SakinahTicker(Context context) {
        super(context);
        paint.setColor(0xffe5d3a7);
        paint.setTextSize(preferredSize());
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
    private float preferredSize() {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,VERSE_SIZE_SP,getResources().getDisplayMetrics());
    }
    private void layoutVerse(String text) {
        int width=Math.max(1,(int)Math.ceil(Layout.getDesiredWidth(text,paint))+3);
        line=StaticLayout.Builder.obtain(text,0,text.length(),paint,width)
            .setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(true).setMaxLines(1).build();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh) {
        super.onSizeChanged(w,h,ow,oh);
        float desired=preferredSize();
        paint.setTextSize(desired);
        android.graphics.Paint.FontMetrics fm=paint.getFontMetrics();
        float lineHeight=fm.bottom-fm.top, available=h-getPaddingTop()-getPaddingBottom()-2;
        if(available>0 && lineHeight>available)paint.setTextSize(desired*available/lineHeight);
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
        boolean animate=Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled();
        long elapsed=Math.min(s.duration,s.elapsed+(animate?Math.round(Math.min(410,since)*s.rate):0));
        float progress=progress(elapsed,s.duration);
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

