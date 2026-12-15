package com.baselghanem.driveos;
public final class SpeedCounterMotionTest {
    private static SpeedHold.Reading reading(SpeedHold.State s,double v){return new SpeedHold.Reading(s,v);}
    public static void main(String[] args){
        SpeedHold.Reading a=reading(SpeedHold.State.LIVE,42.1),b=reading(SpeedHold.State.LIVE,64.8);
        if(SpeedCounterMotion.direction(a,b)!=1||SpeedCounterMotion.direction(b,a)!=-1)
            throw new AssertionError("slide direction");
        if(SpeedCounterMotion.direction(a,reading(SpeedHold.State.LIVE,42.4))!=0||
                SpeedCounterMotion.direction(b,reading(SpeedHold.State.STOPPED,0))!=0||
                SpeedCounterMotion.direction(b,reading(SpeedHold.State.LAST,65))!=0||
                SpeedCounterMotion.direction(reading(SpeedHold.State.UNKNOWN,Double.NaN),a)!=0)
            throw new AssertionError("changes in availability or sub-unit jitter do not animate");
        if(!(SpeedCounterMotion.offset(1,0)>SpeedCounterMotion.offset(1,70)&&
                SpeedCounterMotion.offset(1,140)==0&&SpeedCounterMotion.offset(-1,70)<0))
            throw new AssertionError("settles within 140 ms");
    }
}
