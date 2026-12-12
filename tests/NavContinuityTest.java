package com.baselghanem.driveos;
public final class NavContinuityTest {
    static void check(boolean x,String label){if(!x)throw new AssertionError(label);}
    public static void main(String[] args){
        TripGate s=new TripGate();
        check(s.panel(true,true,false)==TripGate.Panel.IDLE,"cold start");
        s.observe(false,0);
        check(s.observe(true,2500),"one genuine start");
        check(s.panel(true,true,true)==TripGate.Panel.LIVE,"live guidance");
        check(s.panel(true,true,false)==TripGate.Panel.WAITING_MAPS,"active but no drawable turn");
        s.observe(false,5000);s.observe(false,12000);
        check(s.panel(true,true,false)==TripGate.Panel.WAITING_MAPS,"transient blank packets");
        s.lost();
        check(s.panel(false,false,false)==TripGate.Panel.WAITING_PHONE,"disconnected during trip");
        check(s.panel(true,false,false)==TripGate.Panel.WAITING_ACCESS,"no permission is not end of trip");
        check(!s.observe(true,13000),"restored connection must not restart trip");
        check(s.panel(true,true,true)==TripGate.Panel.LIVE,"show fresh cue");
        s.observe(false,14000);s.observe(false,22000);s.observe(false,36001);
        check(s.panel(true,true,false)==TripGate.Panel.IDLE,"stable observed end restores speed view");
        check(s.observe(true,38000),"next genuine trip");
        s.clear();
        check(s.panel(false,false,false)==TripGate.Panel.IDLE,"manual unpair clears trip");
        System.out.println("PASS: live, missing turn, reconnect, access failure, and confirmed idle");
    }
}
