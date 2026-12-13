package com.baselghanem.driveos;

/** At most one approach prompt and one immediate prompt per confirmed maneuver. */
final class SpokenTurnGate {
    enum Prompt { NONE, APPROACH, NOW, STRAIGHT }
    private TurnCue.Direction candidate, announced;
    private String candidateSource="",source="";
    private int confirmations, farther;
    private boolean approach, now;
    private long lastSpoken=-4000;
    Prompt offer(TurnCue cue,boolean canSpeakDistance,long time){
        if(cue==null){candidate=null;candidateSource="";confirmations=farther=0;return Prompt.NONE;}
        if(cue.direction!=candidate||!cue.sourceKey.equals(candidateSource)){
            candidate=cue.direction;candidateSource=cue.sourceKey;confirmations=0;farther=0;
        }
        confirmations++;
        double dist=cue.metres();
        boolean same=announced==cue.direction&&source.equals(cue.sourceKey);
        if(same&&cue.direction!=TurnCue.Direction.STRAIGHT&&dist>240&&!Double.isInfinite(dist)){
            if(time-lastSpoken>=7000&&++farther>=2){announced=null;source="";approach=now=false;}
            return Prompt.NONE;
        }
        farther=0;
        boolean immediate=cue.stage()==TurnCue.Stage.NOW;
        Prompt prompt=Prompt.NONE;
        if(cue.direction==TurnCue.Direction.STRAIGHT){
            if(!same&&confirmations>=2&&time-lastSpoken>=3500)prompt=Prompt.STRAIGHT;
        } else if(immediate) {
            if(!same||!now)prompt=Prompt.NOW;
        } else if(canSpeakDistance&&dist>25&&dist<=150&&confirmations>=2
                &&(!same||!approach&&!now)&&time-lastSpoken>=3500) {
            prompt=Prompt.APPROACH;
        }
        if(prompt!=Prompt.NONE){
            if(!same){announced=cue.direction;source=cue.sourceKey;approach=now=false;}
            if(prompt==Prompt.APPROACH)approach=true;else now=true;
            lastSpoken=time;
        }
        return prompt;
    }
    void reset(){candidate=announced=null;candidateSource=source="";confirmations=farther=0;approach=now=false;lastSpoken=-4000;}
}
