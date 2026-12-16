package com.baselghanem.driveos;

/** Keep active directions and Sakinah above articles; article availability is independent of GPS speed. */
final class NewsArticleVisibility {
    static boolean allowed(boolean dashboard,boolean pip,boolean sakinah,boolean navigation){
        return dashboard&&!pip&&!sakinah&&!navigation;
    }
}
