package com.baselghanem.driveos;

public final class TripVoiceGateTest {
    public static void main(String[] args){
        String[] accepted={"You've arrived","You have arrived at your destination","Destination reached.","لقد وصلت إلى وجهتك","تم الوصول إلى الوجهة"};
        String[] rejected={"Arrive at 17:30","ETA 00:00","تبقى 0 دقيقة","لقد وصلت تقريبا","0 min","Navigation ended",""};
        for(String s:accepted)if(!TripVoiceGate.explicitArrival(s))throw new AssertionError(s);
        for(String s:rejected)if(TripVoiceGate.explicitArrival(s))throw new AssertionError(s);
        TripVoiceGate g=new TripVoiceGate();
        if(g.arrival(1))throw new AssertionError("no preceding route");
        g.route(2,true);
        if(!g.arrival(3)||g.arrival(4))throw new AssertionError("once only");
        g.route(5,false);
        if(g.arrival(6))throw new AssertionError("old session can't rearms");
        g.route(100,true);g.lost();
        if(g.arrival(200))throw new AssertionError("never report arrival on disconnect");
        g.route(1000,true);
        if(g.arrival(200000))throw new AssertionError("stale route");
        g.clear();g.route(200001,true);
        if(!g.arrival(200002))throw new AssertionError("next trip arrival");
    }
}
