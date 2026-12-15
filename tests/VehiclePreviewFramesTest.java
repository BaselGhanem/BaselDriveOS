package com.baselghanem.driveos;

public final class VehiclePreviewFramesTest {
    public static void main(String[] args){
        for(VehiclePreviewFrames.Mode m:VehiclePreviewFrames.Mode.values()){
            if(VehiclePreviewFrames.route(m)!=(m==VehiclePreviewFrames.Mode.NAV))throw new AssertionError(m);
            if(m!=VehiclePreviewFrames.Mode.NAV&&VehiclePreviewFrames.speed(m,0)!=0)throw new AssertionError("only demo route moves");
        }
        for(int i=0;i<VehiclePreviewFrames.APPROACH.length;i++){
            TurnCue cue=TurnCue.read(VehiclePreviewFrames.navTitle(i),VehiclePreviewFrames.navDetail(i,"18:23"));
            if(cue==null)throw new AssertionError("no drawable maneuver in frame "+i);
            if(i<6&&cue.direction!=TurnCue.Direction.KEEP_LEFT||i==6&&cue.direction!=TurnCue.Direction.LEFT)
                throw new AssertionError(cue.direction);
            if(Math.abs(cue.metres()-VehiclePreviewFrames.APPROACH[i])>.1)throw new AssertionError(cue.metres());
            if(!TurnCue.trip(VehiclePreviewFrames.navTitle(i),VehiclePreviewFrames.navDetail(i,"18:23")).eta.equals("18:23"))
                throw new AssertionError("missing arrival estimate");
        }
    }
}
