package com.baselghanem.driveos;

/** A reconnect or one missing notification is not a new trip. */
final class TripGate {
    private static final long IDLE_MS=8_000L;
    private boolean active,seen;
    private long idleSince=-1;
    boolean active(){return active;}
    boolean observe(boolean route,long now){
        if(!seen){seen=true;active=route;idleSince=-1;return false;}
        if(route){
            boolean started=!active;
            active=true;idleSince=-1;return started;
        }
        if(active){
            if(idleSince<0)idleSince=now;
            if(now-idleSince>=IDLE_MS)active=false;
        }
        return false;
    }
    void lost(){idleSince=-1;}
}
