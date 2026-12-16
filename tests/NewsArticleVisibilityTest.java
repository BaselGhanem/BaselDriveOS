package com.baselghanem.driveos;

public final class NewsArticleVisibilityTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args) {
        check(NewsArticleVisibility.allowed(true,false,false)); // Does not depend on nav or GPS.
        check(!NewsArticleVisibility.allowed(false,false,false));
        check(!NewsArticleVisibility.allowed(true,true,false));
        check(!NewsArticleVisibility.allowed(true,false,true));
        check(NewsArticleVisibility.sideWidth(1020,580,570,280,650)==570);
        check(NewsArticleVisibility.sideWidth(1500,600,850,280,650)==650);
        check(NewsArticleVisibility.sideWidth(740,430,279,280,650)==0);
        check(NewsArticleVisibility.sideWidth(430,740,320,280,650)==0);
    }
}
