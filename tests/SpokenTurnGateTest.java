package com.baselghanem.driveos;
public final class SpokenTurnGateTest {
  private static void expect(boolean want,boolean actual,String name){if(want!=actual)throw new AssertionError(name);}
  private static TurnCue cue(String text){return TurnCue.read(text,"");}
  public static void main(String[] args){
    SpokenTurnGate gate=new SpokenTurnGate();
    expect(false,gate.offer(cue("Turn right in 700 m"),1000),"far");
    expect(true,gate.offer(cue("Turn right in 90 m"),3500),"near with prior matching cue");
    expect(false,gate.offer(cue("Turn right now"),6000),"no repeat at Now");
    expect(false,gate.offer(cue("Turn right in 14 m"),8500),"same");
    expect(false,gate.offer(null,11000),"lost");
    expect(false,gate.offer(cue("Turn right in 20 m"),13500),"same after reconnect");
    expect(false,gate.offer(cue("Turn right in 400 m"),16000),"far reset first");
    expect(false,gate.offer(cue("Turn right in 390 m"),18500),"far reset confirm");
    expect(true,gate.offer(cue("Turn right in 16 m"),24000),"same generic turn on next street");
    expect(true,gate.offer(cue("Turn left now"),28000),"left on next street");
    expect(false,gate.offer(cue("Continue straight"),30500),"confirm straight");
    expect(true,gate.offer(cue("Continue straight"),33000),"straight");
    gate.reset();
    expect(true,gate.offer(cue("Take the right exit now"),35000),"exit separate");
    System.out.println("PASS: real current maneuvers, approach safety, repeated turn, disconnect dedup and reset");
  }
}
