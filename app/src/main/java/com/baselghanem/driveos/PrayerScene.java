package com.baselghanem.driveos;

/** Palette and sky geometry tied to the actual next prayer, not the wall-clock theme. */
enum PrayerScene {
    FAJR(0xff121d41,0xff533b68,0xfff8a8c4,.73f,true,true),
    DHUHR(0xff133956,0xff2d6580,0xffffe59b,.24f,false,false),
    ASR(0xff372f38,0xff715334,0xffffcf81,.50f,false,false),
    MAGHRIB(0xff291934,0xff66334c,0xffffa06a,.79f,false,true),
    ISHA(0xff201728,0xff3b2944,0xfff6d6e5,.29f,true,false),
    UNKNOWN(0xff182735,0xff30414f,0xff9bb6c9,.5f,false,false);

    final int sky,horizon,light;
    final float height;
    final boolean stars,ridges;
    PrayerScene(int sky,int horizon,int light,float height,boolean stars,boolean ridges){
        this.sky=sky;this.horizon=horizon;this.light=light;this.height=height;this.stars=stars;this.ridges=ridges;
    }
    static PrayerScene fromSlot(int slot){
        switch(slot){
            case 0:return FAJR;
            case 1:return DHUHR;
            case 2:return ASR;
            case 3:return MAGHRIB;
            case 4:return ISHA;
            default:return UNKNOWN;
        }
    }
}
