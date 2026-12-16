package com.baselghanem.driveos;
public final class CockpitTileCycleTest {
    private static void check(CockpitTileCycle c,long t,boolean safe,int expected){
        if(c.active(t,safe)!=expected)throw new AssertionError("Unexpected active face at "+t);
    }
    public static void main(String[] args){
        CockpitTileCycle c=new CockpitTileCycle();
        check(c,0,false,-1);check(c,100,true,-1);check(c,2599,true,-1);
        check(c,2600,true,0);check(c,6099,true,0);check(c,6100,true,-1);
        check(c,10100,true,1);check(c,17600,true,2);
        check(c,25100,true,-1);check(c,26600,true,0);
        check(c,26601,false,-1);check(c,26602,true,-1);check(c,29102,true,0);
    }
}
