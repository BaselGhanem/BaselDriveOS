package com.baselghanem.driveos;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;

/** Advance an RTL track in reading order. Updates never replace a headline already on screen. */
final class NewsRoll {
    static final class Entry {
        final String title;
        final int width;
        float left;
        Entry(String title,int width,float left){this.title=title;this.width=width;this.left=left;}
    }
    private final ArrayDeque<Entry> track=new ArrayDeque<>();
    private List<String> next=Collections.emptyList();
    private int cursor;
    private final ToIntFunction<String> measure;
    NewsRoll(ToIntFunction<String> measure){this.measure=measure;}
    void set(List<String> items){
        if(next.equals(items))return;
        next=items;cursor=0;
        if(items.isEmpty())track.clear();
    }
    void reset(){track.clear();cursor=0;}
    Iterable<Entry> entries(){return track;}
    private String nextTitle(){
        int size=next.size();
        for(int i=0;i<size;i++){
            String title=next.get(cursor);
            cursor=(cursor+1)%size;
            boolean visible=false;
            for(Entry entry:track)if(entry.title.equals(title)){visible=true;break;}
            if(!visible||i==size-1)return title;
        }
        throw new IllegalStateException("No headline");
    }
    void move(float pixels,int viewWidth,int gap){
        if(next.isEmpty()||viewWidth<=0)return;
        for(Entry entry:track)entry.left+=Math.max(0,pixels);
        while(!track.isEmpty()&&track.peekFirst().left>=viewWidth+gap)track.removeFirst();
        if(track.isEmpty()){
            String title=nextTitle();int width=Math.max(1,measure.applyAsInt(title));
            track.add(new Entry(title,width,viewWidth-width));
        }
        while(track.peekLast().left>gap){
            Entry tail=track.peekLast();String title=nextTitle();int width=Math.max(1,measure.applyAsInt(title));
            track.addLast(new Entry(title,width,tail.left-gap-width));
        }
    }
}
