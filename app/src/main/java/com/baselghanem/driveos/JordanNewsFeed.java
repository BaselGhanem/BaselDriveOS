package com.baselghanem.driveos;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Parse Jordan headlines, verified canonical URLs and brief excerpts from the publisher feed. */
final class JordanNewsFeed {
    static final String URL="https://www.alwakeelnews.com/rss";
    static final String SOURCE="الوكيل الاخباري";
    static final int LIMIT=256*1024, MAX_HEADLINES=12;
    static String clean(String s){
        return s.replaceAll("[\\p{Cc}\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]"," ")
            .replaceAll("[\\s\\u00A0]+"," ").trim();
    }
    static boolean local(String guid){
        try{
            URI u=URI.create(guid.trim());
            if(!"https".equals(u.getScheme())||!"www.alwakeelnews.com".equals(u.getRawAuthority()))return false;
            String path=u.getRawPath();
            return path!=null&&(path.startsWith("/Section_1/")||path.startsWith("/Section_5/")||path.startsWith("/Section_69/"));
        }catch(IllegalArgumentException ignored){return false;}
    }
    static List<String> parse(String xml)throws Exception{
        List<String> titles=new ArrayList<>();
        for(NewsArticle article:articles(xml))titles.add(article.title);
        return titles;
    }
    static boolean source(String url){
        try{
            URI u=URI.create(url);
            return "https".equals(u.getScheme())&&"www.alwakeelnews.com".equals(u.getRawAuthority());
        }catch(IllegalArgumentException ignored){return false;}
    }
    static String excerpt(String encoded){
        String s=encoded.trim();
        if(s.startsWith("<![CDATA["))s=s.substring(9);
        int end=s.indexOf("]]>");
        if(end>=0)s=s.substring(0,end);
        s=clean(s.replaceAll("<[^>]*>"," ").replace("&nbsp;"," ").replace("&amp;","&"));
        if(s.length()>280)s=s.substring(0,280).trim()+"…";
        return s;
    }
    static List<NewsArticle> articles(String xml)throws Exception{
        if(xml.length()>LIMIT||xml.contains("<!DOCTYPE"))throw new IOException("Invalid RSS");
        LinkedHashMap<String,NewsArticle> titles=new LinkedHashMap<>();
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        org.xml.sax.XMLReader reader=factory.newSAXParser().getXMLReader();
        reader.setEntityResolver((publicId,systemId)->{throw new SAXException("External entity");});
        reader.setContentHandler(new DefaultHandler(){
            private int depth,item,fieldDepth;
            private String field="",title="",guid="",description="",encoded="";
            private StringBuilder value=new StringBuilder();
            private boolean rss;
            @Override public void startElement(String uri,String tag,String q,Attributes attrs){
                depth++;
                if(depth==1)rss=uri.isEmpty()&&"rss".equals(tag);
                if(rss&&depth==3&&uri.isEmpty()&&"item".equals(tag)){item=depth;title="";guid="";description="";encoded="";}
                if(item>0&&depth==item+1&&(uri.isEmpty()&&("title".equals(tag)||"guid".equals(tag)||"description".equals(tag))
                    ||"http://purl.org/rss/1.0/modules/content/".equals(uri)&&"encoded".equals(tag))){
                    field=tag;fieldDepth=depth;value.setLength(0);
                }
            }
            @Override public void characters(char[] ch,int start,int len){
                if(fieldDepth>0&&value.length()+len<=1500)value.append(ch,start,len);
            }
            @Override public void endElement(String uri,String tag,String q){
                if(fieldDepth==depth){
                    switch(field){
                        case "title":title=clean(value.toString());break;
                        case "guid":guid=value.toString().trim();break;
                        case "description":description=excerpt(value.toString());break;
                        case "encoded":encoded=excerpt(value.toString());break;
                        default:break;
                    }
                    fieldDepth=0;field="";
                }
                if(item==depth){
                    if(titles.size()<MAX_HEADLINES&&local(guid)&&title.length()>=5&&title.length()<=220&&!title.contains("<"))titles.putIfAbsent(title,
                        new NewsArticle(title,guid,!encoded.isEmpty()?encoded:description.equals(title)?"":description));
                    item=0;
                }
                depth--;
            }
        });
        reader.parse(new InputSource(new StringReader(xml)));
        return new ArrayList<>(titles.values());
    }
}
