package com.baselghanem.driveos;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;

public final class DestinationLaunchActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        long remaining=getIntent().getLongExtra("expires",0)-SystemClock.elapsedRealtime();
        if(!BuildConfig.IS_CAR&&remaining>0&&remaining<=25_000L)
            PhoneDestinations.open(this,getIntent().getStringExtra("slot"));
        finish();
    }
}
