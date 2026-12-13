package com.baselghanem.driveos;
public final class SpeedHoldTest{
    private static void expect(SpeedHold g,long t,SpeedHold.State state,String value){
        SpeedHold.Reading r=g.at(t);
        if(r.state!=state||!r.valueText().equals(value))throw new AssertionError(r.state+" "+r.valueText()+" at "+t);
    }
    public static void main(String[] x){
        SpeedHold g=new SpeedHold();
        expect(g,1000,SpeedHold.State.UNKNOWN,"غير متاح");
        g.packet(52,0,2000);expect(g,2000,SpeedHold.State.LIVE,"52");
        g.missing();expect(g,2100,SpeedHold.State.LAST,"52");
        g.packet(52,5,7000);expect(g,7000,SpeedHold.State.LAST,"52");
        expect(g,12001,SpeedHold.State.UNKNOWN,"غير متاح");
        g.packet(0,0,13000);expect(g,13000,SpeedHold.State.STOPPED,"—");
        g.packet(50,3,14000);expect(g,14000,SpeedHold.State.STOPPED,"—");
        g.missing();expect(g,14500,SpeedHold.State.LAST,"0");
        g.packet(32,0,15000);expect(g,15000,SpeedHold.State.LIVE,"32");
        g.clear();expect(g,15001,SpeedHold.State.UNKNOWN,"غير متاح");
        System.out.println("PASS: labelled short hold, source age and expiry, measured zero, out-of-order sample, reconnect");
    }
}
