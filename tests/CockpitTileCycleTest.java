package com.baselghanem.driveos;
public final class CockpitTileCycleTest {
    private static void check(CockpitTileCycle c,long t,boolean safe,int expected){
        if(c.active(t,safe)!=expected)throw new AssertionError("Unexpected active face at "+t);
    }
    public static void main(String[] args){
        CockpitTileCycle c=new CockpitTileCycle();
        check(c,0,false,-1);check(c,100,true,-1);check(c,12099,true,-1);
        check(c,12100,true,0);check(c,19100,true,-1);
        check(c,34100,true,1);check(c,56100,true,2);
        check(c,56101,false,-1);check(c,56102,true,-1);
        check(c,68102,true,0);check(c,68103,false,-1);
    }
}
