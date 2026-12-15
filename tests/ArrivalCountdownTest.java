package com.baselghanem.driveos;
public final class ArrivalCountdownTest {
    private static void eq(ArrivalCountdown a,long now,String expected){
        String actual=a.primary(now);
        if(!actual.equals(expected))throw new AssertionError(actual+" vs "+expected);
    }
    public static void main(String[] args){
        ArrivalCountdown a=new ArrivalCountdown();
        TurnCue.Trip explicit=new TurnCue.Trip("5:01 pm","9 min · 2.1 km");
        a.sync(true,explicit,16,52,0,1000);eq(a,1000,"09:00");eq(a,2250,"08:59");
        a.sync(true,explicit,16,52,11,12000);eq(a,12000,"08:49");
        a.sync(true,new TurnCue.Trip("5:01 pm","8 min · 2 km"),16,53,0,61000);eq(a,61000,"08:00");
        a.sync(true,new TurnCue.Trip("5:01 pm","2.1 km"),16,52,7,2000);eq(a,2000,"08:53");
        eq(a,545000,"00:00");
        if(!a.estimateNote(545000).isEmpty())throw new AssertionError("hide expired estimate caption without claiming arrival");
        a.sync(false,explicit,17,1,10,555000);eq(a,555000,"ما في رحلة نشطة");
        a.sync(true,new TurnCue.Trip("12:04 am",""),23,59,30,600000);eq(a,600000,"04:30");
        a.clear();
        a.sync(true,new TurnCue.Trip("5:15 pm","9 min"),17,6,0,700000);eq(a,700000,"09:00");
        a.sync(true,new TurnCue.Trip("5:30 pm","9 min"),17,6,10,710000);eq(a,710000,"23:50");
        a.sync(true,new TurnCue.Trip("5:30 pm","9 min"),17,7,0,760000);eq(a,760000,"23:00");
        if(a.estimateDifference()!=15||!a.deltaDetail().contains("تأخير 15 د"))throw new AssertionError("5:15 to 5:30");
        a.pause();
        a.sync(true,new TurnCue.Trip("5:12 pm","5 min"),17,7,0,760000);
        if(a.estimateDifference()!=-3||!a.deltaDetail().contains("ابكر بـ3 د"))throw new AssertionError("keep original after reconnect");
        a.sync(false,new TurnCue.Trip("",""),17,7,0,760000);
        a.sync(true,new TurnCue.Trip("5:25 pm","18 min"),17,7,0,760000);
        if(a.hasEstimateChange()||!a.deltaDetail().isEmpty())throw new AssertionError("hide equal ETA");
        if(!a.estimateNote(760000).isEmpty())throw new AssertionError("no estimate caption for a running timer");
        a.sync(true,new TurnCue.Trip("","18 min"),17,7,0,760000);
        if(a.hasEstimateChange())throw new AssertionError("hide difference if latest ETA is absent");
        a.sync(true,new TurnCue.Trip("5:30 pm",""),17,7,0,760000);
        if(!a.hasEstimateChange()||a.estimateDifference()!=5)throw new AssertionError("show delta when ETA returns");
        a.sync(true,new TurnCue.Trip("5:25 pm",""),17,7,0,760000);
        if(a.hasEstimateChange())throw new AssertionError("hide delta again when ETA returns to baseline");
        a.clear();
        a.sync(true,new TurnCue.Trip("11:59 pm",""),23,55,0,1000);
        a.sync(true,new TurnCue.Trip("12:04 am",""),23,56,0,61000);
        if(a.estimateDifference()!=5)throw new AssertionError("small ETA change across midnight");
        a.pause();
        if(a.hasEstimateChange())throw new AssertionError("no delta on disconnect");
        System.out.println("PASS: countdown ticks, repeat does not reset, ETA fallback, midnight, no false arrival");
    }
}
