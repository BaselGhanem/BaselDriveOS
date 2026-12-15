package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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
import java.util.LinkedHashMap;
import java.util.List;

/** A continuous Arabic news crawl, with an accessible still mode when animations are disabled. */
final class JordanNewsTicker extends View {
    private static final long STILL_MS=6500;
    private final TextPaint paint=new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
    private final Paint separator=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinkedHashMap<String,StaticLayout> lines=new LinkedHashMap<String,StaticLayout>(32,.75f,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,StaticLayout> e){return size()>32;}
    };
    private final NewsRoll roll=new NewsRoll(t->layout(t).getWidth());
    private List<String> headlines=Collections.emptyList();
    private StaticLayout still;
    private long tick,stillSince;
    private int current;
    private boolean motion;
    private String described="";
    JordanNewsTicker(Context c,Typeface face){
        super(c);paint.setColor(0xffe6f5f4);paint.setTypeface(face);separator.setColor(0xff70cbc0);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    void headlines(List<String> values){
        if(headlines.equals(values))return;
        String old=headlines.isEmpty()?"":headlines.get(current);
        headlines=values;current=Math.max(0,headlines.indexOf(old));roll.set(values);
        still=null;
        if(values.isEmpty())describe("");
        invalidate();
    }
    private void describe(String value){
        if(value.equals(described))return;
        described=value;setContentDescription(value.isEmpty()?null:value);
    }
    private StaticLayout layout(String text){
        StaticLayout cached=lines.get(text);
        if(cached!=null)return cached;
        int width=Math.max(1,(int)Math.ceil(Layout.getDesiredWidth(text,paint))+2);
        StaticLayout shaped=StaticLayout.Builder.obtain(text,0,text.length(),paint,width)
            .setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(true).setMaxLines(1).build();
        lines.put(text,shaped);return shaped;
    }
    private int available(){return getWidth()-getPaddingLeft()-getPaddingRight();}
    private void reset(){
        lines.clear();roll.reset();still=null;tick=0;stillSince=0;motion=CockpitMotion.enabled();
        float size=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,23,getResources().getDisplayMetrics());
        paint.setTextSize(size);
        Paint.FontMetrics metrics=paint.getFontMetrics();
        float height=metrics.bottom-metrics.top,vertical=getHeight()-getPaddingTop()-getPaddingBottom()-2;
        if(vertical>0&&height>vertical)paint.setTextSize(size*vertical/height);
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){reset();}
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);tick=0;
        if(visibility==VISIBLE)invalidate();
    }
    @Override protected void onVisibilityChanged(View changed,int visibility){
        super.onVisibilityChanged(changed,visibility);tick=0;
        if(visibility==VISIBLE)invalidate();
    }
    private void drawLine(Canvas canvas,StaticLayout line,float x){
        int saved=canvas.save();
        canvas.translate(x,(getHeight()-line.getHeight())*.5f);
        line.draw(canvas);canvas.restoreToCount(saved);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        int width=available();if(width<=0||headlines.isEmpty()||!isShown())return;
        if(motion!=CockpitMotion.enabled())reset();
        long now=SystemClock.uptimeMillis();
        int left=getPaddingLeft();
        int saved=canvas.save();canvas.clipRect(left,0,left+width,getHeight());
        if(motion){
            float density=getResources().getDisplayMetrics().density;
            float step=tick==0?0:Math.min(90L,Math.max(0L,now-tick))*.046f*density;
            tick=now;
            int gap=Math.round(30*density);
            roll.move(step,width,gap);
            String lead="";
            for(NewsRoll.Entry e:roll.entries()){
                if(e.left<width&&e.left+e.width>0){
                    if(lead.isEmpty())lead=e.title;
                    drawLine(canvas,layout(e.title),left+e.left);
                }
                float dot=left+e.left-gap*.5f;
                if(dot>left&&dot<left+width)canvas.drawCircle(dot,getHeight()*.5f,2*density,separator);
            }
            describe(lead);
            postInvalidateDelayed(32);
        }else{
            if(still==null||now-stillSince>=STILL_MS&&headlines.size()>1){
                if(still!=null)current=(current+1)%headlines.size();
                String title=headlines.get(current);
                still=layout(TextUtils.ellipsize(title,paint,Math.max(1,width-2),TextUtils.TruncateAt.END).toString());
                describe(title);stillSince=now;
            }
            drawLine(canvas,still,left+Math.max(0,width-still.getWidth()));
            if(headlines.size()>1)postInvalidateDelayed(Math.max(30,STILL_MS-now+stillSince));
        }
        canvas.restoreToCount(saved);
    }
}
