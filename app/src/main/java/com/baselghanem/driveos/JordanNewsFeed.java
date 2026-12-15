package com.baselghanem.driveos;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Parse plain headlines from the publisher's feed; discard articles and non-Jordan sections. */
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
        if(xml.length()>LIMIT||xml.contains("<!DOCTYPE"))throw new IOException("Invalid RSS");
        LinkedHashSet<String> titles=new LinkedHashSet<>();
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        org.xml.sax.XMLReader reader=factory.newSAXParser().getXMLReader();
        reader.setEntityResolver((publicId,systemId)->{throw new SAXException("External entity");});
        reader.setContentHandler(new DefaultHandler(){
            private int depth,item,fieldDepth;
            private String field="",title="",guid="";
            private StringBuilder value=new StringBuilder();
            private boolean rss;
            @Override public void startElement(String uri,String tag,String q,Attributes attrs){
                depth++;
                if(depth==1)rss=uri.isEmpty()&&"rss".equals(tag);
                if(rss&&depth==3&&uri.isEmpty()&&"item".equals(tag)){item=depth;title="";guid="";}
                if(item>0&&depth==item+1&&uri.isEmpty()&&("title".equals(tag)||"guid".equals(tag))){
                    field=tag;fieldDepth=depth;value.setLength(0);
                }
            }
            @Override public void characters(char[] ch,int start,int len){
                if(fieldDepth>0&&value.length()+len<=1500)value.append(ch,start,len);
            }
            @Override public void endElement(String uri,String tag,String q){
                if(fieldDepth==depth){
                    if("title".equals(field))title=clean(value.toString());else guid=value.toString();
                    fieldDepth=0;field="";
                }
                if(item==depth){
                    if(titles.size()<MAX_HEADLINES&&local(guid)&&title.length()>=5&&title.length()<=220&&!title.contains("<"))titles.add(title);
                    item=0;
                }
                depth--;
            }
        });
        reader.parse(new InputSource(new StringReader(xml)));
        return new ArrayList<>(titles);
    }
}
