package com.baselghanem.driveos;

import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;

/** Pixel-identical typography and Arabic shaping for the two mutually exclusive header modes. */
final class HeadlineStyle {
    private HeadlineStyle(){}
    static void attach(TextPaint paint,Typeface face){
        paint.setColor(0xffe6f5f4);paint.setTypeface(face);
    }
    static void fit(View view,TextPaint paint){
        float size=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,23,view.getResources().getDisplayMetrics());
        paint.setTextSize(size);
        Paint.FontMetrics metrics=paint.getFontMetrics();
        float height=metrics.bottom-metrics.top,vertical=view.getHeight()-view.getPaddingTop()-view.getPaddingBottom()-2;
        if(vertical>0&&height>vertical)paint.setTextSize(size*vertical/height);
    }
    static StaticLayout shape(String text,TextPaint paint){
        int width=Math.max(1,(int)Math.ceil(Layout.getDesiredWidth(text,paint))+2);
        return StaticLayout.Builder.obtain(text,0,text.length(),paint,width)
            .setTextDirection(TextDirectionHeuristics.RTL).setIncludePad(true).setMaxLines(1).build();
    }
}
