package com.baselghanem.driveos;
public final class TurnCueTest {
    static void ok(String title,String detail,TurnCue.Direction expected,String distance){
        TurnCue c=TurnCue.read(title,detail);
        if(c==null||c.direction!=expected||!distance.equals(c.distance))
            throw new AssertionError(title+" / "+detail+" expected "+expected+" "+distance);
    }
    static void no(String title,String detail){if(TurnCue.read(title,detail)!=null)throw new AssertionError(title+" / "+detail);}
    public static void main(String[] args){
        ok("300 m","Turn right onto Airport Road",TurnCue.Direction.RIGHT,"300 m");
        ok("بعد ٣٥٠ م، انعطف إلى اليسار","",TurnCue.Direction.LEFT,"350 م");
        ok("Turn left in 1.2 km","",TurnCue.Direction.LEFT,"1.2 km");
        ok("الزم اليمين","٢ كم",TurnCue.Direction.KEEP_RIGHT,"2 كم");
        ok("Continue straight","Main Street",TurnCue.Direction.STRAIGHT,"");
        ok("Make a U-turn","",TurnCue.Direction.UTURN,"");
        ok("Take the third exit at the roundabout","300 m",TurnCue.Direction.ROUNDABOUT,"300 m");
        ok("Slight right","250 m",TurnCue.Direction.SLIGHT_RIGHT,"250 m");
        ok("Turn slightly left","",TurnCue.Direction.SLIGHT_LEFT,"");
        ok("انحرف قليلا يمينا","400 م",TurnCue.Direction.SLIGHT_RIGHT,"400 م");
        ok("Sharp left","",TurnCue.Direction.SHARP_LEFT,"");
        ok("Keep right","",TurnCue.Direction.KEEP_RIGHT,"");
        ok("Take the right exit","",TurnCue.Direction.EXIT_RIGHT,"");
        ok("Merge onto Airport Road","",TurnCue.Direction.MERGE,"");
        ok("Merge left","",TurnCue.Direction.MERGE_LEFT,"");
        ok("At the roundabout, take the 2nd exit","",TurnCue.Direction.ROUNDABOUT,"");
        if(!"2".equals(TurnCue.read("At the roundabout, take the 2nd exit","").exitNumber))throw new AssertionError("Exit number");
        if(!"20 min · 14 km".equals(TurnCue.routeProgress("Turn right","Remaining time: 20 min • Remaining distance: 14 km")))throw new AssertionError("Remaining summary");
        if(!"18:25".equals(TurnCue.routeProgress("","الوصول المتوقع: 18:25")))throw new AssertionError("ETA");
        if(!TurnCue.routeProgress("400 m","Turn left").isEmpty())throw new AssertionError("Maneuver distance must not be trip distance");
        if(!TurnCue.routeProgress("","30 min • 24 km").isEmpty())throw new AssertionError("Unlabeled numbers");
        no("Slight breeze from the right","Amman Road");
        no("Your destination is on the right","Left Street");
        no("Left Lane Pharmacy","450 m");
        no("Turn right","Turn left");
        no("","");no("Airport Road","30 min • 24 km");
        if(TurnCue.read("500 m","Turn right").isNear())throw new AssertionError("Far turn");
        if(!TurnCue.read("120 m","Turn right").isNear())throw new AssertionError("Close turn");
        if(!TurnCue.read("بعد ١٠٠ متر انعطف الى اليمين","").isNear())throw new AssertionError("Arabic distance");
        if(!TurnCue.read("0.1 km","Turn left").isNear())throw new AssertionError("km conversion");
        if(TurnCue.read("1,200 m","Turn left").isNear())throw new AssertionError("Ambiguous units");
        if(TurnCue.read("Turn left","").isNear())throw new AssertionError("Unknown distance");
        if(TurnCue.read("50 m","Continue straight").isNear())throw new AssertionError("Do not warn straight");
        for(TurnCue.Direction d:TurnCue.Direction.values()){
            int side=d.name().endsWith("LEFT")?-1:d.name().endsWith("RIGHT")?1:0;
            if(side!=d.horizontalSide())throw new AssertionError("Arrow side "+d);
        }
        System.out.println("PASS: explicit turns, distances, ambiguity, ETA and misleading-text rejection");
    }
}
