package com.baselghanem.driveos;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;

/** Advance an RTL track in reading order. Updates never replace a headline already on screen. */
final class NewsRoll {
    static final class Entry {
        final String title;
        final NewsArticle article;
        final int width;
        float left;
        Entry(NewsArticle article,int width,float left){this.article=article;this.title=article.title;this.width=width;this.left=left;}
    }
    private final ArrayDeque<Entry> track=new ArrayDeque<>();
    private List<NewsArticle> next=Collections.emptyList();
    private int cursor;
    private final ToIntFunction<String> measure;
    NewsRoll(ToIntFunction<String> measure){this.measure=measure;}
    void set(List<NewsArticle> items){
        if(next.equals(items))return;
        next=items;cursor=0;
        if(items.isEmpty())track.clear();
    }
    void reset(){track.clear();cursor=0;}
    Iterable<Entry> entries(){return track;}
    private NewsArticle nextArticle(){
        int size=next.size();
        for(int i=0;i<size;i++){
            NewsArticle article=next.get(cursor);
            cursor=(cursor+1)%size;
            boolean visible=false;
            for(Entry entry:track)if(entry.article.equals(article)){visible=true;break;}
            if(!visible||i==size-1)return article;
        }
        throw new IllegalStateException("No headline");
    }
    void move(float pixels,int viewWidth,int gap){
        if(next.isEmpty()||viewWidth<=0)return;
        for(Entry entry:track)entry.left+=Math.max(0,pixels);
        while(!track.isEmpty()&&track.peekFirst().left>=viewWidth+gap)track.removeFirst();
        if(track.isEmpty()){
            NewsArticle article=nextArticle();int width=Math.max(1,measure.applyAsInt(article.title));
            track.add(new Entry(article,width,viewWidth-width));
        }
        while(track.peekLast().left>gap){
            Entry tail=track.peekLast();NewsArticle article=nextArticle();int width=Math.max(1,measure.applyAsInt(article.title));
            track.addLast(new Entry(article,width,tail.left-gap-width));
        }
    }
}
