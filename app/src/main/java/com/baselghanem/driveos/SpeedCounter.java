package com.baselghanem.driveos;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

/** Transparent, high-contrast numbers shared by the idle and navigation panels. */
final class SpeedCounter {
    private final View view;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint.FontMetrics metrics=new Paint.FontMetrics();
    private final Typeface digits=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    private final Typeface labels=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private SpeedHold.Reading reading=new SpeedHold().at(0);
    private int direction;
    private long at;
    SpeedCounter(View view){this.view=view;ink.setTextAlign(Paint.Align.CENTER);}
    void update(SpeedHold.Reading next){
        if(reading.state==next.state&&
                (next.state==SpeedHold.State.UNKNOWN||Math.round(reading.value)==Math.round(next.value)))return;
        direction=view.isShown()&&CockpitMotion.enabled()?SpeedCounterMotion.direction(reading,next):0;
        at=SystemClock.uptimeMillis();reading=next;
        view.setContentDescription(next.description());view.invalidate();
    }
    void draw(Canvas c,float width,float height,float maxDigitSize){
        if(width<=0||height<=0)return;
        boolean unknown=reading.state==SpeedHold.State.UNKNOWN;
        boolean stopped=reading.state==SpeedHold.State.STOPPED;
        String value=unknown?"—":stopped?"0":reading.valueText();
        long elapsed=SystemClock.uptimeMillis()-at;
        float offset=CockpitMotion.enabled()&&view.isShown()?SpeedCounterMotion.offset(direction,elapsed):0;
        if(offset!=0)view.postInvalidateOnAnimation();
        float digitSize=Math.min(maxDigitSize,height*.71f);
        ink.setTypeface(digits);ink.setTextSize(digitSize);
        float measured=ink.measureText(value);
        if(measured>width*.88f){digitSize*=width*.88f/measured;ink.setTextSize(digitSize);}
        ink.getFontMetrics(metrics);
        float center=width*.5f;
        float baseline=height*.40f-(metrics.ascent+metrics.descent)*.5f;
        boolean last=reading.state==SpeedHold.State.LAST;
        ink.setColor(last?0xffffbd75:unknown?0xffabc3c7:0xffeff9f8);
        ink.setShadowLayer(height*.045f,0,height*.016f,0xb5001218);
        c.drawText(value,center,baseline+digitSize*offset,ink);
        ink.clearShadowLayer();
        ink.setTextSize(Math.min(height*.23f,width*.085f));ink.setTypeface(labels);
        ink.setColor(last?0xffffd8b0:0xffbad4d7);
        String unit=unknown?"السرعة غير متاحة":stopped?"متوقف · كم/س":reading.unitText();
        c.drawText(unit,center,height*.91f,ink);
    }
}
