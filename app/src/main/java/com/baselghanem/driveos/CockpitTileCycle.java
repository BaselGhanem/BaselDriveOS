package com.baselghanem.driveos;

/** A deliberate 12 second wait after parking; one alternate face at a time. */
final class CockpitTileCycle {
    private static final long CYCLE=72000, ZERO=12000, OPEN=7000, SPACING=22000;
    private long parkedAt=-1;
    void reset(){parkedAt=-1;}
    int active(long now,boolean safe){
        if(!safe){reset();return -1;}
        if(parkedAt<0||now<parkedAt)parkedAt=now;
        long elapsed=now-parkedAt;
        if(elapsed<ZERO)return -1;
        long phase=(elapsed-ZERO)%CYCLE;
        int card=(int)(phase/SPACING);
        return card<3&&phase%SPACING<OPEN?card:-1;
    }
}
