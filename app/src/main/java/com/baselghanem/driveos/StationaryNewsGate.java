package com.baselghanem.driveos;

/** A run of fresh GPS zeros, rather than a dashboard's last displayed speed. */
final class StationaryNewsGate {
    static final long STOP_MS=10_000L, FRESH_MS=3_000L;
    private long first=-1,last=-1;
    void reset(){first=-1;last=-1;}
    void packet(double kmh,long ageSeconds,long now){
        if(kmh!=0||ageSeconds<0||ageSeconds>2){reset();return;}
        long sample=now-ageSeconds*1000L;
        if(sample<0||sample<=last)return;
        if(first<0||sample-last>FRESH_MS)first=sample;
        last=sample;
    }
    boolean ready(long now){
        return first>=0&&last-first>=STOP_MS&&now>=last&&now-last<=FRESH_MS;
    }
}
