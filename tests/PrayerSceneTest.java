package com.baselghanem.driveos;

public final class PrayerSceneTest {
    public static void main(String[] args){
        PrayerScene[] scenes={PrayerScene.FAJR,PrayerScene.DHUHR,PrayerScene.ASR,PrayerScene.MAGHRIB,PrayerScene.ISHA};
        java.util.Set<Integer> colors=new java.util.HashSet<>();
        for(int i=0;i<scenes.length;i++){
            if(PrayerScene.fromSlot(i)!=scenes[i]||!colors.add(scenes[i].sky))
                throw new AssertionError("wrong or repeated prayer scene: "+i);
        }
        if(PrayerScene.fromSlot(-1)!=PrayerScene.UNKNOWN||PrayerScene.fromSlot(5)!=PrayerScene.UNKNOWN)
            throw new AssertionError("missing prayer should use neutral artwork");
        if(!(PrayerScene.DHUHR.height<PrayerScene.ASR.height&&PrayerScene.ASR.height<PrayerScene.MAGHRIB.height))
            throw new AssertionError("sun elevations");
        if(!(PrayerScene.FAJR.stars&&PrayerScene.ISHA.stars&&!PrayerScene.DHUHR.stars))
            throw new AssertionError("night scene");
    }
}
