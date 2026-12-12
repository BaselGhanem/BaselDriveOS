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
        no("Take the third exit at the roundabout","300 m");
        no("Your destination is on the right","Left Street");
        no("Left Lane Pharmacy","450 m");
        no("Turn right","Turn left");
        no("","");no("Airport Road","30 min • 24 km");
        System.out.println("PASS: explicit turns, distances, ambiguity, ETA and misleading-text rejection");
    }
}
