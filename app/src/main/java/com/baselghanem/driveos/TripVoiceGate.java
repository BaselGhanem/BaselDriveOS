package com.baselghanem.driveos;

import java.util.Locale;
import java.util.regex.Pattern;

/** Arrival needs explicit route evidence; a zero ETA or removed notification never counts. */
final class TripVoiceGate {
    private static final long MAX_ROUTE_GAP_MS=120_000;
    private static final Pattern ARABIC=Pattern.compile(
        "^(?:تم الوصول(?: (?:الى|إلى) (?:الوجهة|وجهتك))?|وصلت (?:الى|إلى) (?:الوجهة|وجهتك)|لقد وصلت (?:الى|إلى) (?:الوجهة|وجهتك))\\s*[.!؟]*$");
    private static final Pattern ENGLISH=Pattern.compile(
        "^(?:(?:you(?: have|'ve) )?arrived at (?:your|the) destination|you arrived|you have arrived|you've arrived|destination reached)\\s*[.!]*$");
    private long lastRoute=-1;
    private boolean reached;
    static boolean explicitArrival(String value){
        if(value==null)return false;
        String text=value.toLowerCase(Locale.ROOT).replace('’','\'').trim()
            .replaceAll("[\\u064B-\\u065F]", "").replaceAll("\\s+"," ");
        return ARABIC.matcher(text).matches()||ENGLISH.matcher(text).matches();
    }
    void route(long now,boolean newTrip){
        if(newTrip)reached=false;
        if(!reached)lastRoute=now;
    }
    boolean arrival(long now){
        if(reached||lastRoute<0||now<lastRoute||now-lastRoute>MAX_ROUTE_GAP_MS)return false;
        reached=true;lastRoute=-1;return true;
    }
    void clear(){lastRoute=-1;reached=false;}
    void lost(){lastRoute=-1;}
}
