package com.baselghanem.driveos;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

public final class JordanNewsFeedTest {
    private static String item(String headline,String url){
        return "<item><title>"+headline+"</title><description>لا تعرض نص المقال</description><guid>"+url+"</guid></item>";
    }
    public static void main(String[] args)throws Exception{
        String host="https://www.alwakeelnews.com";
        String local=item("عنوان محلي  &amp; مهم",host+"/Section_1/news");
        String assembly=item("تصريح جديد من مجلس النواب",host+"/Section_5/news");
        String international=item("خبر دولي",host+"/Section_11/news");
        String spoof=item("رابط ليس للمصدر","https://www.alwakeelnews.com.fake/Section_1/news");
        String similarlyNamed=item("قسم مختلف",host+"/Section_12/news");
        String xml="<rss version=\"2.0\"><channel><title>لا تستخدم عنوان المصدر نفسه</title>"+
            local+international+spoof+similarlyNamed+assembly+local+"</channel></rss>";
        List<String> h=JordanNewsFeed.parse(xml);
        if(!h.equals(Arrays.asList("عنوان محلي & مهم","تصريح جديد من مجلس النواب")))throw new AssertionError(h);
        java.util.List<NewsArticle> entries=JordanNewsFeed.articles(xml);
        if(!entries.get(0).url.equals(host+"/Section_1/news")||
            !entries.get(0).excerpt.equals("لا تعرض نص المقال"))
            throw new AssertionError("Canonical publisher identity and excerpt must be retained");
        if(!JordanNewsFeed.excerpt("<![CDATA[عنوان <strong>وصف</strong>]]>...<a href='x'>more</a>").equals("عنوان وصف"))
            throw new AssertionError("RSS wrapping and markup must not leak into excerpt");
        if(JordanNewsFeed.local("http://www.alwakeelnews.com/Section_1/news")||
            JordanNewsFeed.source("https://www.alwakeelnews.com@other.example/Section_1/news")||
            JordanNewsFeed.source("file:///Section_1/news")||
            JordanNewsFeed.source("https://www.alwakeelnews.com.evil.example/Section_1/news"))
            throw new AssertionError("Only exact publisher HTTPS origin is safe");
        try{
            JordanNewsFeed.parse("<!DOCTYPE rss SYSTEM 'file:///tmp/not-a-feed'><rss/>");
            throw new AssertionError("must reject DTD");
        }catch(java.io.IOException expected){}
        if(!JordanNewsFeed.parse("<html></html>").isEmpty())throw new AssertionError("not a feed");
        if(DriveHeaderMode.choose(false,false)!=DriveHeaderMode.BRAND||
            DriveHeaderMode.choose(false,true)!=DriveHeaderMode.NEWS||
            DriveHeaderMode.choose(true,true)!=DriveHeaderMode.SAKINAH||
            DriveHeaderMode.choose(true,false)!=DriveHeaderMode.SAKINAH)throw new AssertionError("priority");
        if(args.length!=0){
            List<String> live=JordanNewsFeed.parse(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
            if(live.size()<3||live.size()>JordanNewsFeed.MAX_HEADLINES)throw new AssertionError("publisher returned "+live.size()+" local headlines");
            System.out.println("Publisher RSS: "+live.size()+" usable local headlines");
        }
    }
}
