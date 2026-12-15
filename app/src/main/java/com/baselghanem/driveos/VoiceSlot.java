package com.baselghanem.driveos;

/** Stable file and paired-transfer keys. Existing maneuver recordings retain their old names. */
enum VoiceSlot {
    LEFT, RIGHT, KEEP_LEFT, KEEP_RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT, SHARP_LEFT, SHARP_RIGHT,
    MERGE_LEFT, MERGE_RIGHT, MERGE, EXIT_LEFT, EXIT_RIGHT, EXIT, ROUNDABOUT, STRAIGHT, UTURN,
    AFTER_150_METRES, AFTER_100_METRES, TRIP_START, TRIP_ARRIVAL;

    static VoiceSlot maneuver(TurnCue.Direction d){return valueOf(d.name());}
    static VoiceSlot exactPrefix(double metres){
        if(metres==150d)return AFTER_150_METRES;
        if(metres==100d)return AFTER_100_METRES;
        return null;
    }
    String label(){
        if(this==TRIP_START)return "بداية الرحلة";
        if(this==TRIP_ARRIVAL)return "الوصول · الحمد لله عالسلامة";
        if(this==AFTER_150_METRES)return "بعد 150 متر";
        if(this==AFTER_100_METRES)return "بعد 100 متر";
        return TurnCue.Direction.valueOf(name()).label;
    }
}
