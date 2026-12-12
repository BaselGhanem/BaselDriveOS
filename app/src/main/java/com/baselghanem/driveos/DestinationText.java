package com.baselghanem.driveos;

import java.net.URI;
import java.net.URLDecoder;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

final class DestinationText {
    private static final Pattern PAIR=Pattern.compile("^(-?[0-9]{1,3}(?:[.][0-9]+)?)\\s*,\\s*(-?[0-9]{1,3}(?:[.][0-9]+)?)$");
    private static final Pattern EXACT_PIN=Pattern.compile("!3d(-?[0-9]{1,3}(?:[.][0-9]+)?)!4d(-?[0-9]{1,3}(?:[.][0-9]+)?)(?:!|$)");
    private DestinationText(){}
    static String parse(String value){
        if(value==null)return "";
        String s=value.trim();if(s.length()>1500||s.isEmpty())return "";
        if(s.startsWith("https://"))try{
            URI u=new URI(s);String host=u.getHost(),path=u.getRawPath();
            if(host==null||!(host.equalsIgnoreCase("google.com")||host.equalsIgnoreCase("www.google.com")||host.equalsIgnoreCase("maps.google.com")))return "";
            if(!host.equalsIgnoreCase("maps.google.com")&&(path==null||!(path.equals("/maps")||path.startsWith("/maps/"))))return "";
            String query=u.getRawQuery();
            if(query!=null){
                for(String key:new String[]{"destination","query","q"}){
                    for(String pair:query.split("&")){
                        if(pair.startsWith(key+"="))return address(URLDecoder.decode(pair.substring(key.length()+1),"UTF-8"));
                    }
                }
            }
            if(path!=null){
                Matcher pin=EXACT_PIN.matcher(path);
                if(pin.find()){
                    String coords=pin.group(1)+","+pin.group(2);
                    if(!pin.find())return address(coords);
                }
            }
        }catch(Exception ignored){return "";}
        else return address(s);
        return "";
    }
    private static String address(String value){
        String v=value.trim().replaceAll("[\\p{Cf}]","").replaceAll("\\s+"," ");
        if(v.length()<4||v.length()>200||v.contains("://")||v.matches(".*[<>].*")||
            v.toLowerCase(Locale.ROOT).matches("home|work|البيت|المنزل|الشغل|العمل"))return "";
        Matcher m=PAIR.matcher(v);
        if(m.matches()){
            double a=Double.parseDouble(m.group(1)),b=Double.parseDouble(m.group(2));
            return Math.abs(a)<=90&&Math.abs(b)<=180?m.group(1)+","+m.group(2):"";
        }
        return v.matches(".*\\p{L}.*")?v:"";
    }
}
