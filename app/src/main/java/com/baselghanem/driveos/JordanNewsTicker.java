package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import java.util.ArrayList;
import java.util.function.Consumer;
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
    private List<NewsArticle> headlines=Collections.emptyList();
    private final List<Hit> hits=new ArrayList<>();
    private final Consumer<NewsArticle> openArticle;
    private final int touchSlop;
    private float downX,downY;
    private NewsArticle pressed,actionArticle;
    private static final class Hit {
        final NewsArticle article;final float left,right,top,bottom;
        Hit(NewsArticle article,float left,float right,float top,float bottom){
            this.article=article;this.left=left;this.right=right;this.top=top;this.bottom=bottom;
        }
        boolean contains(float x,float y){return x>=left&&x<right&&y>=top&&y<bottom;}
    }
    private StaticLayout still;
    private long tick,stillSince;
    private int current;
    private boolean motion;
    private String described="";
    JordanNewsTicker(Context c,Typeface face,Consumer<NewsArticle> openArticle){
        super(c);this.openArticle=openArticle;touchSlop=ViewConfiguration.get(c).getScaledTouchSlop();
        setOnClickListener(v->{if(actionArticle!=null)openArticle.accept(actionArticle);});
        setFocusable(true);HeadlineStyle.attach(paint,face);separator.setColor(0xff70cbc0);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    void headlines(List<NewsArticle> values){
        if(headlines.equals(values))return;
        NewsArticle old=headlines.isEmpty()?null:headlines.get(current);
        headlines=values;current=Math.max(0,headlines.indexOf(old));roll.set(values);
        still=null;
        if(values.isEmpty()){hits.clear();pressed=null;describe(null);}
        invalidate();
    }
    private void describe(NewsArticle article){
        actionArticle=article;String value=article==null?"":article.title;
        if(value.equals(described))return;
        described=value;setContentDescription(value.isEmpty()?null:value);
    }
    private StaticLayout layout(String text){
        StaticLayout cached=lines.get(text);
        if(cached!=null)return cached;
        StaticLayout shaped=HeadlineStyle.shape(text,paint);
        lines.put(text,shaped);return shaped;
    }
    private int available(){return getWidth()-getPaddingLeft()-getPaddingRight();}
    private void reset(){
        lines.clear();hits.clear();roll.reset();still=null;tick=0;stillSince=0;motion=CockpitMotion.enabled();
        HeadlineStyle.fit(this,paint);
        invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){reset();}
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);tick=0;
        if(visibility==VISIBLE)invalidate();
    }
    @Override protected void onVisibilityChanged(View changed,int visibility){
        super.onVisibilityChanged(changed,visibility);tick=0;
        if(visibility!=VISIBLE&&hits!=null){hits.clear();pressed=null;describe(null);}
        if(visibility==VISIBLE)invalidate();
    }
    private void drawLine(Canvas canvas,StaticLayout line,float x,NewsArticle article){
        float top=(getHeight()-line.getHeight())*.5f;
        hits.add(new Hit(article,Math.max(getPaddingLeft(),x),
            Math.min(getWidth()-getPaddingRight(),x+line.getWidth()),top,top+line.getHeight()));
        int saved=canvas.save();
        canvas.translate(x,(getHeight()-line.getHeight())*.5f);
        line.draw(canvas);canvas.restoreToCount(saved);
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);hits.clear();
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
            NewsArticle lead=null;
            for(NewsRoll.Entry e:roll.entries()){
                if(e.left<width&&e.left+e.width>0){
                    if(lead==null)lead=e.article;
                    drawLine(canvas,layout(e.title),left+e.left,e.article);
                }
                float dot=left+e.left-gap*.5f;
                if(dot>left&&dot<left+width)canvas.drawCircle(dot,getHeight()*.5f,2*density,separator);
            }
            describe(lead);
            postInvalidateDelayed(32);
        }else{
            if(still==null||now-stillSince>=STILL_MS&&headlines.size()>1){
                if(still!=null)current=(current+1)%headlines.size();
                NewsArticle article=headlines.get(current);
                still=layout(TextUtils.ellipsize(article.title,paint,Math.max(1,width-2),TextUtils.TruncateAt.END).toString());
                describe(article);stillSince=now;
            }
            drawLine(canvas,still,left+Math.max(0,width-still.getWidth()),headlines.get(current));
            if(headlines.size()>1)postInvalidateDelayed(Math.max(30,STILL_MS-now+stillSince));
        }
        canvas.restoreToCount(saved);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        float x=event.getX(),y=event.getY();
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                pressed=null;
                for(Hit hit:hits)if(hit.contains(x,y)){pressed=hit.article;break;}
                if(pressed==null)return false;
                downX=x;downY=y;return true;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(x-downX)>touchSlop||Math.abs(y-downY)>touchSlop)pressed=null;
                return true;
            case MotionEvent.ACTION_UP:
                NewsArticle tapped=pressed;pressed=null;
                if(tapped!=null&&Math.abs(x-downX)<=touchSlop&&Math.abs(y-downY)<=touchSlop){
                    NewsArticle lead=actionArticle;actionArticle=tapped;performClick();actionArticle=lead;
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed=null;return true;
            default:return true;
        }
    }
}
