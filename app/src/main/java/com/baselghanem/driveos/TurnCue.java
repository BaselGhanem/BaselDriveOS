package com.baselghanem.driveos;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative parser of explicit maneuver wording, not inferred directions or device bearing. */
final class TurnCue {
    enum Direction {
        LEFT("لف يسار"), RIGHT("لف يمين"), KEEP_LEFT("خليك يسار"), KEEP_RIGHT("خليك يمين"),
        STRAIGHT("كمل لقدام"), UTURN("استدر للخلف");
        final String label;
        Direction(String label) { this.label=label; }
    }
    final Direction direction;
    final String distance;
    private TurnCue(Direction direction,String distance) { this.direction=direction;this.distance=distance; }

    private static final String LENGTH="[0-9]+(?:[.,٫][0-9]+)?\\s*(?:kilometers?|kilometres?|meters?|metres?|miles?|yards?|feet|mi|km|m|ft|yd|كم|كيلومتر(?:ا|ات)?|متر(?:ا|ات)?|امتار|م)(?![\\p{L}0-9])";
    private static final Pattern PREFIX=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")(?:\\s*[,،:·–—-]\\s*|\\s+|$)");
    private static final Pattern EXACT=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")$");
    private static final Pattern POST=Pattern.compile("(?:^|\\s)(?:in|after|بعد)\\s+("+LENGTH+")(?:\\s*$|\\s*[،,.])");
    static TurnCue read(String title,String detail) {
        String t=norm(title), d=norm(detail);
        TurnCue first=one(t), second=one(d);
        if(first==null&&second==null) return null;
        if(first!=null&&second!=null&&first.direction!=second.direction) return null;
        TurnCue selected=first!=null?first:second;
        if(!selected.distance.isEmpty()) return selected;
        Matcher m=EXACT.matcher(first!=null?d:t);
        return m.matches()?new TurnCue(selected.direction,m.group(1)):selected;
    }
    private static TurnCue one(String s) {
        // Avoid guessing the roundabout exit, side of destination, or lane from a road name.
        Matcher a=PREFIX.matcher(s);
        String distance="";
        if(a.find()){distance=a.group(1);s=s.substring(a.end()).trim();}
        Direction direction=null;
        if(match(s,"(?:turn (?:sharp(?:ly)? )?left|(?:انعطف|لف|اتجه) (?:الي |ناحية |نحو )?(?:ال)?يسار(?:ا)?)"))direction=Direction.LEFT;
        else if(match(s,"(?:turn (?:sharp(?:ly)? )?right|(?:انعطف|لف|اتجه) (?:الي |ناحية |نحو )?(?:ال)?يمين(?:ا)?)"))direction=Direction.RIGHT;
        else if(match(s,"(?:turn slight(?:ly)? left|keep left|(?:الزم|ابق|خليك) (?:على |في )?(?:ال)?يسار)"))direction=Direction.KEEP_LEFT;
        else if(match(s,"(?:turn slight(?:ly)? right|keep right|(?:الزم|ابق|خليك) (?:على |في )?(?:ال)?يمين)"))direction=Direction.KEEP_RIGHT;
        else if(match(s,"(?:continue straight|proceed straight|go straight|استمر (?:في السير )?(?:بشكل )?مستقيما|تابع (?:السير )?مستقيما)"))direction=Direction.STRAIGHT;
        else if(match(s,"(?:make a u[ -]turn|u[ -]turn|استدر للخلف|قم بالدوران للخلف)"))direction=Direction.UTURN;
        if(direction==null)return null;
        Matcher later=POST.matcher(s);
        if(distance.isEmpty()&&later.find())distance=later.group(1);
        return new TurnCue(direction,distance);
    }
    private static boolean match(String s,String command) {
        return Pattern.compile("^"+command+"(?=$|[\\s،,:.!·])").matcher(s).find();
    }
    private static String norm(String s) {
        if(s==null)return "";
        String x=s.toLowerCase(Locale.ROOT).replaceAll("[\\p{Cf}\\u064b-\\u065f\\u0670ـ]","")
            .replaceAll("[أإآٱ]","ا").replace('ى','ي').replaceAll("[\\s\\u00a0\\u202f]+"," ").trim();
        StringBuilder out=new StringBuilder(x.length());
        for(int i=0;i<x.length();i++){
            char c=x.charAt(i);int n=Character.digit(c,10);
            out.append(n<0?c:(char)('0'+n));
        }
        return out.toString();
    }
}
