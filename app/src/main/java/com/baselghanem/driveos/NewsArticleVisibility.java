package com.baselghanem.driveos;

/** News can coexist with dashboard directions, but never replaces Sakinah or enters PiP. */
final class NewsArticleVisibility {
    static boolean allowed(boolean dashboard,boolean pip,boolean sakinah){
        return dashboard&&!pip&&!sakinah;
    }
    static int sideWidth(int screenWidth,int screenHeight,int roomBesideNavigation,
                         int minimumWidth,int maximumWidth){
        return screenWidth>screenHeight&&roomBesideNavigation>=minimumWidth
            ?Math.min(roomBesideNavigation,maximumWidth):0;
    }
}
