package com.baselghanem.driveos;

public final class NewsArticleVisibilityTest {
    public static void main(String[] args) {
        assert NewsArticleVisibility.allowed(true,false,false,false); // No GPS availability or speed requirement.
        assert !NewsArticleVisibility.allowed(false,false,false,false);
        assert !NewsArticleVisibility.allowed(true,true,false,false);
        assert !NewsArticleVisibility.allowed(true,false,true,false);
        assert !NewsArticleVisibility.allowed(true,false,false,true);
    }
}
