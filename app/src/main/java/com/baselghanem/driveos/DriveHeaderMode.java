package com.baselghanem.driveos;

enum DriveHeaderMode {
    BRAND, NEWS, SAKINAH;
    static DriveHeaderMode choose(boolean playing,boolean headlines){
        return playing?SAKINAH:headlines?NEWS:BRAND;
    }
}
