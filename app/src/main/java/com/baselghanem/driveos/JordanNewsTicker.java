package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import java.util.Collections;
import java.util.List;

/** One shaped headline at a time, without bouncing, blinking, or sound. */
final class JordanNewsTicker extends View {
    private final TextPaint paint=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private List<String> headlines=Collections.emptyList();
    private StaticLayout line;
    private int current;
    private float travel;
    private long started,duration;
    private boolean motion;
    JordanNewsTicker(Context c,Typeface face){
        super(c);paint.setColor(0xffe6f5f4);paint.setTypeface(face);
        paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,23,getResources().getDisplayMetrics()));
    }
    void headlines(List<String> values){
        if(headlines.equals(values))return;
        String last=headlines.isEmpty()?"":headlines.get(current);
        headlines=values;
        current=Math.max(0,values.indexOf(last));rebuild();
    }
    private int available(){return getWidth()-getPaddingLeft()-getPaddingRight();}
    private void rebuild(){
        int width=available();line=null;travel=0;motion=CockpitMotion.enabled();
        if(width<=0){invalidate();return;}
        String text=headlines.isEmpty()?"":headlines.get(current);
        if(text.isEmpty()){setContentDescription(null);invalidate();return;}
        setContentDescription(text);
        float preferred=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,23,getResources().getDisplayMetrics());
        paint.setTextSize(preferred);
        float vertical=getHeight()-getPaddingTop()-getPaddingBottom()-2;
        float height=paint.getFontMetrics().bottom-paint.getFontMetrics().top;
        if(vertical>0&&height>vertical)paint.setTextSize(preferred*vertical/height);
        if(!motion)text=TextUtils.ellipsize(text,paint,width,TextUtils.TruncateAt.END).toString();
        int measured=(int)Math.ceil(Layout.getDesiredWidth(text,paint))+2;
        line=StaticLayout.Builder.obtain(text,0,text.length(),paint,Math.max(1,measured))
            .setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(true).setMaxLines(1).build();
        travel=motion?Math.max(0,measured-width):0;
        float density=getResources().getDisplayMetrics().density;
        duration=travel>0?Math.max(6500,Math.round(3600+travel*1000/(34*density))):6500;
        started=SystemClock.uptimeMillis();invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){rebuild();}
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE&&paint!=null)rebuild();
    }
    @Override protected void onVisibilityChanged(View changed,int visibility){
        super.onVisibilityChanged(changed,visibility);if(visibility==VISIBLE&&paint!=null)rebuild();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(line==null||!isShown())return;
        if(motion!=CockpitMotion.enabled())rebuild();
        if(line==null)return;
        long elapsed=SystemClock.uptimeMillis()-started;
        if(elapsed>=duration&&headlines.size()>1){
            current=(current+1)%headlines.size();rebuild();elapsed=0;if(line==null)return;
        }
        float progress=travel<=0?0:Math.max(0,Math.min(1,(elapsed-1700f)/(duration-3600f)));
        int left=getPaddingLeft(),right=getWidth()-getPaddingRight();
        c.save();c.clipRect(left,0,right,getHeight());
        float x=right-line.getWidth()+progress*travel;
        c.translate(travel==0?Math.max(left,x):x,(getHeight()-line.getHeight())*.5f);
        line.draw(c);c.restore();
        if(travel>0&&elapsed<duration-1900){
            if(elapsed<1700)postInvalidateDelayed(1700-elapsed);else postInvalidateOnAnimation();
        }else if(headlines.size()>1)postInvalidateDelayed(Math.max(20,duration-elapsed));
    }
}
