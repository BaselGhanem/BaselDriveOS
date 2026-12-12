package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Nonmodal travel card; it never covers the actual turn, distance, speed, or ETA. */
final class TravelPrayer {
    private final FrameLayout card;
    private final Runnable dismiss;
    TravelPrayer(Context c,float scale){
        card=new FrameLayout(c);
        card.setVisibility(View.GONE);
        card.setFocusable(false);card.setClickable(false);
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff27312f,0xff101e24,0xff0b151a});
        float density=c.getResources().getDisplayMetrics().density;
        bg.setCornerRadius(20*density);bg.setStroke(Math.max(1,(int)density),0xffaa8d53);card.setBackground(bg);
        card.addView(new Ornament(c),new FrameLayout.LayoutParams(-1,-1));
        LinearLayout copy=new LinearLayout(c);copy.setOrientation(LinearLayout.VERTICAL);copy.setGravity(Gravity.CENTER);
        copy.setPadding((int)(14*density),0,(int)(14*density),0);
        card.addView(copy,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        TextView title=new TextView(c);title.setText("دعاء الركوب");title.setGravity(Gravity.CENTER);
        title.setTextColor(0xffefd690);title.setTextSize(28*scale);title.setSingleLine(true);
        TextView verse=new TextView(c);verse.setText("سبحان الذي سخر لنا هذا وما كنا له مقرنين\nوإنا إلى ربنا لمنقلبون");
        verse.setTextDirection(View.TEXT_DIRECTION_RTL);verse.setGravity(Gravity.CENTER);
        verse.setTextColor(0xfffff3d3);verse.setTextSize(17*scale);verse.setMaxLines(5);
        try{
            Typeface regular=Typeface.createFromAsset(c.getAssets(),"Almarai-Regular.ttf");
            verse.setTypeface(regular);title.setTypeface(regular,Typeface.BOLD);
            title.setTypeface(Typeface.createFromAsset(c.getAssets(),"AMoshref-Thulth.ttf"));
        }catch(RuntimeException ignored){}
        if(Build.VERSION.SDK_INT>=26){
            title.setAutoSizeTextTypeUniformWithConfiguration(13,Math.max(16,(int)(28*scale)),1,android.util.TypedValue.COMPLEX_UNIT_SP);
            verse.setAutoSizeTextTypeUniformWithConfiguration(11,Math.max(12,(int)(17*scale)),1,android.util.TypedValue.COMPLEX_UNIT_SP);
        }
        copy.addView(title,new LinearLayout.LayoutParams(-1,0,1.2f));
        copy.addView(verse,new LinearLayout.LayoutParams(-1,0,2.15f));
        dismiss=()->{
            if(CockpitMotion.enabled()&&card.isShown())card.animate().cancel();
            if(CockpitMotion.enabled()&&card.isShown())
                card.animate().alpha(0f).setStartDelay(0).setDuration(240).withEndAction(this::hide).start();
            else hide();
        };
    }
    View view(){return card;}
    void show(){
        if(!card.isAttachedToWindow())return;
        card.removeCallbacks(dismiss);card.animate().cancel();card.setVisibility(View.VISIBLE);
        CockpitMotion.enter(card,5,0);card.postDelayed(dismiss,6200);
    }
    void hide(){
        card.removeCallbacks(dismiss);card.animate().cancel();card.setVisibility(View.GONE);
        card.setAlpha(1f);card.setTranslationY(0);
    }
    private static final class Ornament extends View{
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path p=new Path();
        Ornament(Context c){super(c);}
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
            float d=Math.min(w,h);
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(Math.max(1,d*.007f));pen.setColor(0x70e6bf73);
            float a=d*.074f; c.drawRoundRect(a,a,w-a,h-a,d*.08f,d*.08f,pen);
            pen.setColor(0x48d5ab68);
            for(int i=0;i<4;i++){
                c.save();c.translate(i%2==0?a:w-a,i<2?a:h-a);
                c.scale(i%2==0?1:-1,i<2?1:-1);
                for(int k=0;k<3;k++){
                    float r=d*(.07f+k*.034f);
                    p.rewind();p.moveTo(0,r*1.7f);p.quadTo(r*.64f,r*.38f,r*1.68f,0);c.drawPath(p,pen);
                }c.restore();
            }
            float y=h-a;float mid=w*.50f;
            pen.setColor(0xc5efca81);p.rewind();p.moveTo(mid-6*d/100,y);p.lineTo(mid,y-d*.028f);
            p.lineTo(mid+d*.06f,y);p.lineTo(mid,y+d*.028f);p.close();c.drawPath(p,pen);
        }
    }
}
