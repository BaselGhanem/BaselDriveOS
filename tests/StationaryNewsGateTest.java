package com.baselghanem.driveos;

public final class StationaryNewsGateTest {
    public static void main(String[] args){
        StationaryNewsGate gate=new StationaryNewsGate();
        if(gate.ready(0))throw new AssertionError("Never open with unknown speed");
        gate.packet(0,2,2000);
        if(gate.ready(2000))throw new AssertionError("One zero does not establish stationary");
        for(long t=2000;t<=12_000;t+=2000)gate.packet(0,0,t);
        if(!gate.ready(12_000))throw new AssertionError("Continuous fresh zeros open");
        if(gate.ready(15_001))throw new AssertionError("Stale motion status closes");
        gate.packet(8,0,12_500);
        if(gate.ready(12_500))throw new AssertionError("Motion closes immediately");
        gate.packet(0,0,13_000);
        gate.packet(Double.NaN,0,13_500);
        gate.packet(0,0,14_000);
        gate.packet(0,0,24_000);
        if(gate.ready(24_000))throw new AssertionError("Gaps cannot establish stationary");
        gate.reset();
        if(gate.ready(24_000))throw new AssertionError("Offline clears stationarity");
    }
}
