package com.baselghanem.driveos;

/** Presentation only. A remembered speed is never reported as live or consumed by guidance. */
final class SpeedHold {
    static final long LIVE_MS=4000, EXPIRES_MS=10000;
    enum State { LIVE, STOPPED, LAST, UNKNOWN }
    static final class Reading {
        final State state;
        final double value;
        Reading(State state,double value){this.state=state;this.value=value;}
        String valueText(){
            if(state==State.UNKNOWN)return "غير متاح";
            if(state==State.STOPPED)return "—";
            return Long.toString(Math.round(value));
        }
        String unitText(){
            if(state==State.STOPPED)return "متوقف";
            if(state==State.LAST)return "آخر قراءة · كم/س";
            return state==State.LIVE?"كم/س":"";
        }
        String description(){
            if(state==State.UNKNOWN)return "قراءة السرعة غير متاحة";
            if(state==State.STOPPED)return "متوقف، صفر كيلومتر في الساعة";
            return (state==State.LAST?"آخر قراءة للسرعة ":"السرعة ")+Math.round(value)+" كم في الساعة";
        }
    }
    private static final Reading UNKNOWN=new Reading(State.UNKNOWN,Double.NaN);
    private long sampleTime=Long.MIN_VALUE;
    private double speed=Double.NaN;
    private boolean hasCurrentPacketSpeed;
    void packet(double kmh,long ageSeconds,long now){
        if(Double.isNaN(kmh)||Double.isInfinite(kmh)||kmh<0||ageSeconds<0||ageSeconds>EXPIRES_MS/1000){
            missing();return;
        }
        long estimated=now-ageSeconds*1000;
        // Reject samples older than an already rendered reading, including late packets after zero.
        if(estimated<sampleTime)return;
        // Repeated GPS values may alternate around the same 1 s age boundary.
        // A fix called stale by the phone cannot extend the retained measurement beyond its own age.
        sampleTime=estimated;
        speed=kmh;
        hasCurrentPacketSpeed=true;
    }
    void missing(){hasCurrentPacketSpeed=false;}
    void clear(){sampleTime=Long.MIN_VALUE;speed=Double.NaN;missing();}
    Reading at(long now){
        if(Double.isNaN(speed)||now<sampleTime||now-sampleTime>EXPIRES_MS)return UNKNOWN;
        if(!hasCurrentPacketSpeed||now-sampleTime>LIVE_MS)return new Reading(State.LAST,speed);
        return new Reading(speed==0?State.STOPPED:State.LIVE,speed);
    }
}
