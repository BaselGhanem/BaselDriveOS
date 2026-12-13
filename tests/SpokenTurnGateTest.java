package com.baselghanem.driveos;
public final class SpokenTurnGateTest {
  private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
  private static void want(SpokenTurnGate g,SpokenTurnGate.Prompt match,String text,boolean dist,long now){
    TurnCue cue=text==null?null:TurnCue.read(text,"");
    if(text!=null&&cue==null)throw new AssertionError("unrecognized test cue");
    if(g.offer(cue,dist,now)!=match)throw new AssertionError(text+" expected "+match);
  }
  public static void main(String[] args){
    SpokenTurnGate g=new SpokenTurnGate();
    varSample(g);
    check(VoiceSlot.exactPrefix(150)==VoiceSlot.AFTER_150_METRES,"150 m recording");
    check(VoiceSlot.exactPrefix(100)==VoiceSlot.AFTER_100_METRES,"100 m recording");
    check(VoiceSlot.exactPrefix(92)==null,"do not round to a recording");
    check(VoiceSlot.maneuver(TurnCue.Direction.RIGHT).name().equals("RIGHT"),"preserve older stored clips");
    System.out.println("PASS: distance-qualified voice, exact recorded prefixes, approach/now dedup, and safe missing audio");
  }
  private static void varSample(SpokenTurnGate g){
    SpokenTurnGate.Prompt none=SpokenTurnGate.Prompt.NONE;
    want(g,none,"Turn right in 700 m",true,1000);
    want(g,SpokenTurnGate.Prompt.APPROACH,"Turn right in 150 m",true,3500);
    want(g,none,"Turn right in 100 m",true,6000);
    want(g,none,"Turn right in 50 m",true,8500);
    want(g,SpokenTurnGate.Prompt.NOW,"Turn right in 25 m",true,10000);
    want(g,none,"Turn right now",true,11500);
    want(g,none,null,false,12500);
    want(g,none,"Turn right in 14 m",true,14000);
    want(g,none,"Turn right in 400 m",true,18000);
    want(g,none,"Turn right in 390 m",true,20000);
    want(g,SpokenTurnGate.Prompt.APPROACH,"Turn right in 100 m",true,22000);
    want(g,SpokenTurnGate.Prompt.NOW,"Turn left now",true,26000);
    g.reset();
    want(g,none,"Turn right in 150 m",false,1000);
    want(g,none,"Turn right in 100 m",false,3500);
    want(g,none,"Turn right",false,5500);
    want(g,SpokenTurnGate.Prompt.NOW,"Turn right now",false,8500);
    g.reset();
    want(g,none,"Continue straight",true,1000);
    want(g,SpokenTurnGate.Prompt.STRAIGHT,"Continue straight",true,3500);
  }
}
