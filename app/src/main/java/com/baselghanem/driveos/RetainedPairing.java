package com.baselghanem.driveos;

/** Lifecycle policy only. Authentication and pin checks remain in the existing socket code. */
final class RetainedPairing {
    static final String PAUSE="pause";
    static final String LEGACY_STOP="stop";
    private RetainedPairing(){}
    static boolean pauseAction(String action){return PAUSE.equals(action)||LEGACY_STOP.equals(action);}
    static boolean valid(String s){return s!=null&&s.matches("[0-9.]{7,15}:[0-9a-f]{64}:[0-9a-f]{32}");}
    static String candidate(String scanned,String active,String remembered,boolean paused){
        if(scanned!=null)return valid(scanned)?scanned:null;
        if(paused)return null;
        if(valid(active))return active;
        return valid(remembered)?remembered:null;
    }
}
