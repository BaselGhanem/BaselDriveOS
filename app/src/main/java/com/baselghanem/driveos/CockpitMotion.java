package com.baselghanem.driveos;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;

final class CockpitMotion {
    private static final DecelerateInterpolator EASE=new DecelerateInterpolator(1.6f);
    private CockpitMotion(){}
    static boolean enabled(){
        return Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled();
    }
    static void enter(View v,int offsetDp,long delay){
        v.animate().cancel();
        v.setTranslationY(0);
        v.setAlpha(1f);
        if(!enabled()||!v.isAttachedToWindow())return;
        v.setAlpha(.84f);
        v.setTranslationY(offsetDp*v.getResources().getDisplayMetrics().density);
        v.animate().alpha(1f).translationY(0).setStartDelay(delay).setDuration(260).setInterpolator(EASE).start();
    }
    static void press(View v){
        if(!enabled())return;
        v.animate().cancel();
        v.setScaleX(.97f);v.setScaleY(.97f);
        v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(155).setInterpolator(EASE).start();
    }
    static void reset(View... views){
        for(View v:views){
            v.animate().cancel();
            v.setAlpha(1f);v.setTranslationY(0);v.setScaleX(1f);v.setScaleY(1f);
        }
    }
    static void show(AlertDialog.Builder builder){
        AlertDialog dialog=builder.show();
        Window window=dialog.getWindow();
        if(window==null)return;
        View content=window.findViewById(android.R.id.content);
        if(content!=null)content.post(()->{if(dialog.isShowing())enter(content,7,0);});
    }
}
