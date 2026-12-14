package com.baselghanem.driveos;
public final class TurnCueTest {
    static void ok(String title,String detail,TurnCue.Direction expected,String distance){
        TurnCue c=TurnCue.read(title,detail);
        if(c==null||c.direction!=expected||!distance.equals(c.distance))
            throw new AssertionError(title+" / "+detail+" expected "+expected+" "+distance);
    }
    static void no(String title,String detail){if(TurnCue.read(title,detail)!=null)throw new AssertionError(title+" / "+detail);}
    static void stage(String title,String detail,TurnCue.Stage expected){
        TurnCue cue=TurnCue.read(title,detail);
        if(cue==null||cue.stage()!=expected)throw new AssertionError(title+" / "+detail+" stage "+expected);
    }
    static void next(String title,String detail,TurnCue.Direction expected){
        TurnCue cue=TurnCue.following(title,detail);
        if((cue==null?null:cue.direction)!=expected)throw new AssertionError(title+" / "+detail+" next "+expected);
    }
    public static void main(String[] args){
        if(TurnCue.read("Make a U-turn left","").uTurnSide()!=-1
           ||TurnCue.read("Make a U-turn to the right","").uTurnSide()!=1
           ||TurnCue.read("Make a U-turn on Right St","").uTurnSide()!=0)
            throw new AssertionError("only explicit U-turn sides affect the display");
        String farExit="2.1 km · Take the slip road on the right to Al-Shahid St.";
        ok(farExit,"",TurnCue.Direction.EXIT_RIGHT,"2.1 km");
        ok(farExit,"Arrive at 5:01 pm",TurnCue.Direction.EXIT_RIGHT,"2.1 km");
        ok("120 m","Take the slip road on the left to Main St.",TurnCue.Direction.EXIT_LEFT,"120 m");
        ok("25 m","Use the right-hand slip road",TurnCue.Direction.EXIT_RIGHT,"25 m");
        ok("600 m","Take exit 12 on the left",TurnCue.Direction.EXIT_LEFT,"600 m");
        ok("Take the ramp on the right","",TurnCue.Direction.EXIT_RIGHT,"");
        stage("120 m","Take the slip road on the right",TurnCue.Stage.NEAR);
        stage("25 m","Take the slip road on the right",TurnCue.Stage.NOW);
        no("2.1 km","Slip road on the right is closed");
        no("2.1 km","Your destination is on the right");
        no("Take the slip road on the right","Take the slip road on the left");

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
        if(!"وصول 18:25".equals(TurnCue.routeProgress("","الوصول المتوقع: 18:25")))throw new AssertionError("ETA");
        if(!"وصول 17:35".equals(TurnCue.routeProgress("Turn left","17:35 ETA")))throw new AssertionError("ETA suffix");
        if(!"وصول 5:48 م".equals(TurnCue.routeProgress("بعد 300 م انعطف الي اليمين","وقت الوصول ٥:٤٨ م")))throw new AssertionError("Arabic ETA");
        if(!"وصول 17:34 · 20 min · 14 km".equals(TurnCue.routeProgress("Turn right","Airport Road • 20 min · 14 km · 17:34")))throw new AssertionError("Complete trip summary");
        String reported="4.5 km • Take the exit towards Sibawayh St";
        String reportedEta="Arrive 5:48 pm";
        TurnCue.Trip real=TurnCue.trip(reported,reportedEta);
        if(!"5:48 pm".equals(real.eta)||!real.remaining.isEmpty()||!TurnCue.arrivalOnly(reportedEta))
            throw new AssertionError("Reported screenshot ETA");
        ok(reported,reportedEta,TurnCue.Direction.EXIT,"4.5 km");
        if(TurnCue.estimatedMinutes(real.eta,17,29)!=19)throw new AssertionError("Clock difference should be 19 minutes");
        if(TurnCue.estimatedMinutes("12:10 am",23,55)!=15)throw new AssertionError("Cross midnight");
        if(TurnCue.estimatedMinutes("5:48 pm",18,0)!=-1)throw new AssertionError("Past ETA should not produce a countdown");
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
        stage("121 m","Turn right",TurnCue.Stage.NORMAL);
        stage("120 m","Turn right",TurnCue.Stage.NEAR);
        stage("26 m","Turn right",TurnCue.Stage.NEAR);
        stage("25 m","Turn right",TurnCue.Stage.NOW);
        stage("0 m","Turn right",TurnCue.Stage.NOW);
        stage("Now • Turn right","",TurnCue.Stage.NOW);
        stage("Turn left now","",TurnCue.Stage.NOW);
        stage("الآن","انعطف الى اليمين",TurnCue.Stage.NOW);
        stage("Turn right onto Now Street","",TurnCue.Stage.NORMAL);
        stage("Now","Continue straight",TurnCue.Stage.NORMAL);
        stage("25 m • Take the exit","",TurnCue.Stage.NOW);
        ok("150 m • Turn right, then turn left","",TurnCue.Direction.RIGHT,"150 m");
        next("Turn right • Then turn left","",TurnCue.Direction.LEFT);
        next("Turn right","Then: take the right exit",TurnCue.Direction.EXIT_RIGHT);
        next("انعطف الى اليمين، بعدها انعطف الى اليسار","",TurnCue.Direction.LEFT);
        next("Turn right","Some Road • Arrive 5:48 pm",null);
        next("Main Road","Then turn left",null);
        for(TurnCue.Direction d:TurnCue.Direction.values()){
            int side=d.name().endsWith("LEFT")?-1:d.name().endsWith("RIGHT")?1:0;
            if(side!=d.horizontalSide())throw new AssertionError("Arrow side "+d);
        }
        System.out.println("PASS: explicit turns, distances, ambiguity, ETA and misleading-text rejection");
    }
}
