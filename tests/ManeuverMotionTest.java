package com.baselghanem.driveos;
public final class ManeuverMotionTest {
    public static void main(String[] args){
        if(ManeuverMotion.body(0)!=0f||ManeuverMotion.head(0)!=0f||ManeuverMotion.context(0)!=0f)
            throw new AssertionError("Nothing is pre-drawn at the start");
        if(ManeuverMotion.body(350)<=.25f||ManeuverMotion.body(350)>=.9f||ManeuverMotion.head(350)!=0f)
            throw new AssertionError("Body draws before the tip");
        if(ManeuverMotion.body(770)!=1f||ManeuverMotion.head(770)!=1f||ManeuverMotion.opacity(1000)!=1f)
            throw new AssertionError("Full direction holds for readability");
        if(ManeuverMotion.opacity(2400)<=0f||ManeuverMotion.opacity(2400)>=1f||ManeuverMotion.opacity(ManeuverMotion.CYCLE-1)!=0f)
            throw new AssertionError("Gently returns before next loop");
        for(long t=1;t<ManeuverMotion.CYCLE;t++)
            if(ManeuverMotion.body(t)<ManeuverMotion.body(t-1)||ManeuverMotion.head(t)<ManeuverMotion.head(t-1)||
               ManeuverMotion.opacity(t)>ManeuverMotion.opacity(t-1))
                throw new AssertionError("No jump or extra pulses");
        System.out.println("PASS: line reveal, head timing, hold and reset");
    }
}
