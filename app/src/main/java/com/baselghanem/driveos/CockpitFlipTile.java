package com.baselghanem.driveos;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

/** Two renderings of the same noncritical card, with a restrained Y-axis turn. */
final class CockpitFlipTile extends FrameLayout {
    private final View front,back;
    private boolean target;
    private int revision;
    CockpitFlipTile(Context context,View front,View back){
        super(context);
        this.front=front;this.back=back;
        setCameraDistance(4800*getResources().getDisplayMetrics().density);
        addView(front,new LayoutParams(-1,-2,Gravity.CENTER));
        addView(back,new LayoutParams(-1,-1));
        show(false);
    }
    void fillFront(boolean fill){
        if(fill)front.setLayoutParams(new LayoutParams(-1,-1,Gravity.CENTER));
    }
    private void show(boolean alternate){
        front.setVisibility(alternate?INVISIBLE:VISIBLE);
        back.setVisibility(alternate?VISIBLE:GONE);
    }
    void face(boolean alternate,boolean animate){
        if(!animate){
            ++revision;this.animate().cancel();target=alternate;
            setRotationY(0);setScaleX(1);setScaleY(1);show(alternate);return;
        }
        if(target==alternate)return;
        int run=++revision;
        this.animate().cancel();target=alternate;
        float sign=alternate?1:-1;
        this.animate().rotationY(68*sign).scaleX(.96f).scaleY(.96f).setDuration(220).withEndAction(()->{
            if(revision!=run)return;
            show(alternate);setRotationY(-68*sign);
            this.animate().rotationY(0).scaleX(1).scaleY(1).setDuration(270).start();
        }).start();
    }
}
