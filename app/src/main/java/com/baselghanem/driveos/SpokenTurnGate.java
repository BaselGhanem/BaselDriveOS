package com.baselghanem.driveos;

/** One announcement per real maneuver, with hysteresis across intermittent snapshots. */
final class SpokenTurnGate {
    private TurnCue.Direction announced,candidate;
    private String source="",candidateSource="";
    private long spokeAt;
    private int confirmations, farther;

    boolean offer(TurnCue cue,long now){
        if(cue==null){candidate=null;confirmations=0;farther=0;return false;}
        if(cue.direction!=candidate||!cue.sourceKey.equals(candidateSource)){
            candidate=cue.direction;candidateSource=cue.sourceKey;confirmations=0;
        }
        confirmations++;
        boolean same=announced==cue.direction&&source.equals(cue.sourceKey);
        // An explicit distance reset can be two consecutive generic instructions on unnamed streets.
        if(same&&cue.direction!=TurnCue.Direction.STRAIGHT&&now-spokeAt>=7000&&
            cue.metres()>240&&cue.metres()<Double.POSITIVE_INFINITY){
            if(++farther>=2){announced=null;source="";farther=0;}
            return false;
        }
        farther=0;
        if(same||now-spokeAt<3500&&announced!=null)return false;
        if(cue.direction!=TurnCue.Direction.STRAIGHT&&!cue.isNear())return false;
        if(confirmations<2&&cue.stage()!=TurnCue.Stage.NOW)return false;
        announced=cue.direction;source=cue.sourceKey;spokeAt=now;
        return true;
    }

    void reset(){announced=null;candidate=null;source="";candidateSource="";farther=0;confirmations=0;spokeAt=0;}
}
