package com.baselghanem.driveos;

/** Trip lifetime is independent of whether this packet contains a drawable turn. */
final class TripGate {
    static final long IDLE_MS=22_000L;
    enum Panel { IDLE, LIVE, WAITING_MAPS, WAITING_PHONE, WAITING_ACCESS }
    private boolean active,seen;
    private long idleSince=-1;
    private int idleSamples;
    boolean active(){return active;}
    boolean observe(boolean route,long now){
        if(!seen){seen=true;active=route;lost();return false;}
        if(route){
            boolean started=!active;
            active=true;lost();return started;
        }
        if(active){
            if(idleSince<0)idleSince=now;
            idleSamples++;
            if(now-idleSince>=IDLE_MS&&idleSamples>=3){active=false;lost();}
        }
        return false;
    }
    Panel panel(boolean connected,boolean readable,boolean hasCue){
        if(!active)return Panel.IDLE;
        if(!connected)return Panel.WAITING_PHONE;
        if(!readable)return Panel.WAITING_ACCESS;
        return hasCue?Panel.LIVE:Panel.WAITING_MAPS;
    }
    void lost(){idleSince=-1;idleSamples=0;}
    void clear(){active=false;seen=false;lost();}
}
