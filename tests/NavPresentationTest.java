package com.baselghanem.driveos;
public final class NavPresentationTest {
    static void check(boolean v,String what){if(!v)throw new AssertionError(what);}
    static TurnCue read(String distance,String instruction){
        TurnCue c=TurnCue.read(distance,instruction);
        if(c==null)throw new AssertionError(distance+" / "+instruction);
        return c;
    }
    public static void main(String[] args){
        String turn="Turn right onto Airport Road";
        NavPresentation p=new NavPresentation();
        NavPresentation colors=new NavPresentation();
        check(colors.update(read("120 m",turn),0)==TurnCue.Stage.NEAR,"120 m amber");
        check(colors.update(read("52 m",turn),1000)==TurnCue.Stage.NEAR,"52 m amber");
        TurnCue earlyRed=read("50 m",turn);
        check(colors.update(earlyRed,2000)==TurnCue.Stage.NOW&&earlyRed.stage()==TurnCue.Stage.NEAR,"50 m: red on screen, still not turn now");
        check(colors.update(read("60 m",turn),3000)==TurnCue.Stage.NOW,"jitter does not change red back to amber");
        check(colors.update(read("70 m",turn),4000)==TurnCue.Stage.NEAR,"larger distance safely resets red");
        check(read("25 m",turn).stage()==TurnCue.Stage.NOW,"25 m: immediate command");
        check(colors.update(read("0 m","Continue straight"),5000)==TurnCue.Stage.NORMAL,"never red for straight");
        TurnCue slip=read("2.1 km · Take the slip road on the right to Al-Shahid St.","Arrive at 5:01 pm");
        TripGate gate=new TripGate();
        gate.observe(true,0);
        check(gate.panel(true,true,slip!=null)==TripGate.Panel.LIVE,"Screenshot: guidance stays live");
        check(NavPresentation.continueFirst(slip)&&slip.direction==TurnCue.Direction.EXIT_RIGHT,"Screenshot: straight first, right exit ahead");
        check(!NavPresentation.continueFirst(read("300 m","Take the slip road on the right to Al-Shahid St.")),"Nearer exit: show right arrow");

        String leftText="650 m • Keep left to stay on Q. Nour St.";
        TurnCue stayLeft=read(leftText,"Arrive at 6:56 pm");
        check(stayLeft.direction==TurnCue.Direction.KEEP_LEFT&&stayLeft.direction.horizontalSide()==-1&&stayLeft.metres()==650,
            "Screenshot: parse the current keep-left cue with its distance");
        check(!NavPresentation.continueFirst(stayLeft)&&TurnCue.following(leftText,"Arrive at 6:56 pm")==null,
            "Screenshot: left lane stays current, not a fake straight then left sequence");
        String rightText="1.2 km · Keep right to continue on Airport Road, then turn left";
        TurnCue stayRight=read(rightText,"");
        TurnCue thenLeft=TurnCue.following(rightText,"");
        check(stayRight.direction==TurnCue.Direction.KEEP_RIGHT&&!NavPresentation.continueFirst(stayRight)&&
            thenLeft!=null&&thenLeft.direction==TurnCue.Direction.LEFT,"Right lane is current; genuine next turn retained");
        check(!NavPresentation.continueFirst(read("650 m","خليك على اليسار")),"Arabic keep-left stays current");
        TurnCue straight=read("650 m","Continue straight on Airport Road, then keep left");
        TurnCue thenKeepLeft=TurnCue.following("650 m","Continue straight on Airport Road, then keep left");
        check(straight.direction==TurnCue.Direction.STRAIGHT&&thenKeepLeft!=null&&
            thenKeepLeft.direction==TurnCue.Direction.KEEP_LEFT,"Genuine straight remains current with separate next keep-left");

        TurnCue far=read("1 km",turn);
        check(NavPresentation.continueFirst(far)&&far.direction==TurnCue.Direction.RIGHT,"1 km: continue now, right retained as upcoming");
        check(!NavPresentation.continueFirst(read("300 m",turn)),"300 m: show the turn");
        check(!NavPresentation.continueFirst(read("",turn)),"No fake straight when distance unknown");
        check(p.update(far,0)==TurnCue.Stage.NORMAL,"green");
        check(p.update(read("120 m",turn),2500)==TurnCue.Stage.NEAR,"orange");
        check(p.update(read("",turn),5000)==TurnCue.Stage.NEAR,"temporary missing distance cannot jump to green");
        check(p.update(read("25 m",turn),7500)==TurnCue.Stage.NOW,"red");
        check(p.update(read("",turn),10000)==TurnCue.Stage.NOW,"red survives distance disappearing for same cue");
        check(p.update(read("58 m",turn),12000)==TurnCue.Stage.NOW,"red survives GPS jitter");
        check(p.update(read("",turn),17000)==TurnCue.Stage.NORMAL,"expired data cannot maintain red");
        check(p.update(read("0 m",turn),19500)==TurnCue.Stage.NOW,"zero m");
        check(p.update(read("", "Turn right onto Mecca Street"),22000)==TurnCue.Stage.NORMAL,"same turn direction, different road: do not carry red");
        check(p.update(read("Now",turn),24500)==TurnCue.Stage.NOW,"now marker");
        check(p.update(read("1 km",turn),27000)==TurnCue.Stage.NORMAL,"new measured distant turn clears red");
        check(p.update(read("0.025 km",turn),29500)==TurnCue.Stage.NOW,"kilometres close to zero");
        check(p.update(null,30000)==TurnCue.Stage.NORMAL,"navigation stops");
        TurnCue round=read("90 m","At the roundabout, take the 2nd exit");
        check(round.direction==TurnCue.Direction.ROUNDABOUT&&"2".equals(round.exitNumber),"roundabout exit number");
        check(read("90 m","At the roundabout").exitNumber.isEmpty(),"do not invent an exit number");
        System.out.println("PASS: straight approach, green/amber/red, missing distance, reroute and roundabout");
    }
}
