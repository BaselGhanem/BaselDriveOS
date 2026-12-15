package com.baselghanem.driveos;

/** Static, fictional readings for the physical car layout. */
final class VehiclePreviewFrames {
    static final int WIDTH_DP=1024, HEIGHT_DP=600;
    static final String CAR_VERSION="0.5.21-test";
    static final int[] APPROACH={650,370,170,100,50,10,260};
    static final int[] SPEED={54,47,41,36,26,18,29};
    enum Mode { HOME, NAV, SAKINAH, SETTINGS }
    static boolean route(Mode mode){return mode==Mode.NAV;}
    static String navTitle(int frame){
        int i=Math.floorMod(frame,APPROACH.length);
        return APPROACH[i]+" m • "+(i==6?"Turn left onto Jabal Amman St":"Keep left to stay on Q. Nour St.");
    }
    static String navDetail(int frame,String eta){
        return "8 min • 3.2 km • "+eta;
    }
    static int speed(Mode mode,int frame){
        return mode==Mode.NAV?SPEED[Math.floorMod(frame,SPEED.length)]:0;
    }
}
