package com.baselghanem.driveos;

/** Brief positional cue on the actual rounded reading; never fabricates intermediate readings. */
final class SpeedCounterMotion {
    static final int DURATION_MS=140;

    static int direction(SpeedHold.Reading previous,SpeedHold.Reading next){
        if(previous.state!=SpeedHold.State.LIVE||next.state!=SpeedHold.State.LIVE)return 0;
        return Long.compare(Math.round(next.value),Math.round(previous.value));
    }
    static float offset(int direction,long elapsed){
        if(direction==0||elapsed>=DURATION_MS)return 0;
        float remaining=1f-Math.max(0,elapsed)/(float)DURATION_MS;
        return direction*remaining*remaining*.12f;
    }
}
