package com.baselghanem.driveos;

/** Suppresses transient colour regressions on the same instruction, never carries across new roads/turns. */
final class NavPresentation {
    static final double TURN_PREVIEW_METRES=300;
    static final double RED_PREVIEW_METRES=50;
    private static final double RED_HOLD_METRES=65;
    private static final long HOLD_MS=8500;
    private String source="";
    private TurnCue.Direction direction;
    private TurnCue.Stage stage=TurnCue.Stage.NORMAL;
    private long confirmedAt=-1;

    static boolean continueFirst(TurnCue route){
        // A keep cue identifies the lane/fork to follow, not an upcoming turn
        // after a long straight leg. Keep its direction visible from the start.
        if(route.direction==TurnCue.Direction.KEEP_LEFT||route.direction==TurnCue.Direction.KEEP_RIGHT)return false;
        double metres=route.metres();
        return route.stage()==TurnCue.Stage.NORMAL&&route.direction!=TurnCue.Direction.STRAIGHT&&
            !Double.isInfinite(metres)&&metres>TURN_PREVIEW_METRES;
    }
    void clear(){direction=null;source="";confirmedAt=-1;stage=TurnCue.Stage.NORMAL;}
    TurnCue.Stage update(TurnCue cue,long now){
        if(cue==null){clear();return TurnCue.Stage.NORMAL;}
        if(direction!=cue.direction||!source.equals(cue.sourceKey)){
            clear();direction=cue.direction;source=cue.sourceKey;
        }
        double metres=cue.metres();
        TurnCue.Stage measured=cue.stage();
        if(cue.direction!=TurnCue.Direction.STRAIGHT&&metres<=RED_PREVIEW_METRES)measured=TurnCue.Stage.NOW;
        boolean recent=confirmedAt>=0&&now>=confirmedAt&&now-confirmedAt<=HOLD_MS;
        if(measured==TurnCue.Stage.NOW){confirmedAt=now;stage=measured;return stage;}
        if(recent&&Double.isInfinite(metres))return stage;
        if(recent&&stage==TurnCue.Stage.NOW&&metres<=RED_HOLD_METRES)return stage;
        if(recent&&stage==TurnCue.Stage.NEAR&&metres>120&&metres<=145)return stage;
        stage=measured;
        confirmedAt=Double.isInfinite(metres)?-1:now;
        return stage;
    }
}
