package com.baselghanem.driveos;
import java.util.Arrays;
import java.util.Collections;

public final class NewsRollTest {
    public static void main(String[] args){
        NewsRoll roll=new NewsRoll(title->title.equals("طويل")?390:94);
        NewsArticle original=new NewsArticle("طويل","https://www.alwakeelnews.com/Section_1/first","");
        roll.set(Arrays.asList(original,NewsArticle.preview("ثاني"),NewsArticle.preview("ثالث")));
        roll.move(0,260,30);
        NewsRoll.Entry beginning=roll.entries().iterator().next();
        if(beginning.left!=-130||!beginning.title.equals("طويل"))throw new AssertionError("RTL beginning starts near right edge");
        roll.move(100,260,30);
        if(beginning.left!=-30)throw new AssertionError("must scroll even a single long headline");
        roll.set(Arrays.asList(NewsArticle.preview("جديد"),NewsArticle.preview("ثاني"),NewsArticle.preview("ثالث")));
        roll.move(100,260,30);
        java.util.Iterator<NewsRoll.Entry> onScreen=roll.entries().iterator();
        if(beginning.article!=original||onScreen.next()!=beginning||!onScreen.next().title.equals("جديد"))throw new AssertionError("new headline follows visible one");
        roll.move(260,260,30);
        if(roll.entries().iterator().next()==beginning)throw new AssertionError("old headline exits");
        roll.set(Collections.singletonList(NewsArticle.preview("واحد")));
        roll.reset();roll.move(0,260,30);float x=roll.entries().iterator().next().left;roll.move(25,260,30);
        if(roll.entries().iterator().next().left<=x)throw new AssertionError("short titles move too");
        roll.set(Collections.emptyList());if(roll.entries().iterator().hasNext())throw new AssertionError("empty feed resets roll");
        if(NewsRefreshTiming.afterResult(true,0,0)!=60_000||
            NewsRefreshTiming.afterResult(false,1,0)!=120_000||
            NewsRefreshTiming.afterResult(false,4,0)!=600_000||
            NewsRefreshTiming.afterResult(false,1,NewsRefreshTiming.retryAfter("900"))!=900_000)
            throw new AssertionError("refresh and backoff");
    }
}
