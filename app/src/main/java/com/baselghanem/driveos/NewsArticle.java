package com.baselghanem.driveos;

import java.util.Objects;

/** Immutable identity follows a headline, including while an old feed item exits the ticker. */
final class NewsArticle {
    final String title,url,excerpt;
    NewsArticle(String title,String url,String excerpt){this.title=title;this.url=url;this.excerpt=excerpt;}
    static NewsArticle preview(String title){return new NewsArticle(title,"","");}
    @Override public boolean equals(Object value){
        if(!(value instanceof NewsArticle))return false;
        NewsArticle other=(NewsArticle)value;
        return title.equals(other.title)&&url.equals(other.url)&&excerpt.equals(other.excerpt);
    }
    @Override public int hashCode(){return Objects.hash(title,url,excerpt);}
}
