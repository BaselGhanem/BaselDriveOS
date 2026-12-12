package com.baselghanem.driveos;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative parser of explicit maneuver wording, not inferred directions or device bearing. */
final class TurnCue {
    enum Direction {
        LEFT("لف يسار"), RIGHT("لف يمين"), KEEP_LEFT("خليك يسار"), KEEP_RIGHT("خليك يمين"),
        SLIGHT_LEFT("ميل شوي لليسار"), SLIGHT_RIGHT("ميل شوي لليمين"),
        SHARP_LEFT("لفة حادة لليسار"), SHARP_RIGHT("لفة حادة لليمين"),
        MERGE_LEFT("ادمج عاليسار"), MERGE_RIGHT("ادمج عاليمين"), MERGE("ادمج مع السير"),
        EXIT_LEFT("خد المخرج عاليسار"), EXIT_RIGHT("خد المخرج عاليمين"), EXIT("خد المخرج"),
        ROUNDABOUT("دوار"), STRAIGHT("كمل دغري"), UTURN("استدر للخلف");
        final String label;
        Direction(String label) { this.label=label; }
        int horizontalSide(){
            switch(this){
                case LEFT: case SLIGHT_LEFT: case SHARP_LEFT: case KEEP_LEFT: case MERGE_LEFT: case EXIT_LEFT: return -1;
                case RIGHT: case SLIGHT_RIGHT: case SHARP_RIGHT: case KEEP_RIGHT: case MERGE_RIGHT: case EXIT_RIGHT: return 1;
                default:return 0;
            }
        }
    }
    final Direction direction;
    final String distance;
    final String exitNumber;
    private TurnCue(Direction direction,String distance,String exitNumber) { this.direction=direction;this.distance=distance;this.exitNumber=exitNumber; }
    String label() { return exitNumber.isEmpty()?direction.label:(direction==Direction.ROUNDABOUT?"دوار · مخرج ":"مخرج ")+exitNumber; }

    private static final String LENGTH="[0-9]+(?:[.,٫][0-9]+)?\\s*(?:kilometers?|kilometres?|meters?|metres?|miles?|yards?|feet|mi|km|m|ft|yd|كم|كيلومتر(?:ا|ات)?|متر(?:ا|ات)?|امتار|م)(?![\\p{L}0-9])";
    private static final Pattern PREFIX=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")(?:\\s*[,،:·–—-]\\s*|\\s+|$)");
    private static final Pattern EXACT=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")$");
    private static final Pattern POST=Pattern.compile("(?:^|\\s)(?:in|after|بعد)\\s+("+LENGTH+")(?:\\s*$|\\s*[،,.])");
    private static final Pattern NUMBERED_EXIT=Pattern.compile("(?:\\bexit[ #]+([0-9]{1,3})\\b|\\b([0-9]{1,3})(?:st|nd|rd|th) exit\\b)");
    private static final Pattern REMAINING=Pattern.compile(
        "(?:\\b(?:remaining time|time left|remaining distance|distance left|eta|arrival)\\s*[:：]?\\s*|(?:^|[ •|])(?:الوقت المتبقي|المسافة المتبقية|الوصول المتوقع|باقي)\\s*[:：]?\\s*)([^•|]{1,42})");
    private static final Pattern SAFE_PROGRESS=Pattern.compile("(?:[0-9]{1,2}:[0-9]{2}(?: [ap]m)?|[0-9]+(?:[.,٫][0-9]+)?\\s*(?:min(?:ute)?s?|hr?s?|hours?|km|mi|m|دقيقة|دقائق|د|ساعة|ساعات|كم|متر|م))(?:\\s*[،,·+]?\\s*(?:[0-9]{1,2}:[0-9]{2}(?: [ap]m)?|[0-9]+(?:[.,٫][0-9]+)?\\s*(?:min(?:ute)?s?|hr?s?|hours?|km|mi|m|دقيقة|دقائق|د|ساعة|ساعات|كم|متر|م)))*");
    static String routeProgress(String title,String detail) {
        StringBuilder result=new StringBuilder();
        for(String part:new String[]{norm(title),norm(detail)}){
            Matcher m=REMAINING.matcher(part);
            while(m.find()){
                String v=m.group(1).trim();
                if(!SAFE_PROGRESS.matcher(v).matches()||result.indexOf(v)>=0)continue;
                if(result.length()>0)result.append(" · ");
                result.append(v);
                if(result.length()>55)return result.toString();
            }
        }
        return result.toString();
    }
    private static final Pattern MEASURE=Pattern.compile("^([0-9]+(?:[.,٫][0-9]+)?)\\s*([a-z\\p{InArabic}]+)$");
    boolean isNear() {
        if(direction==Direction.STRAIGHT)return false;
        Matcher m=MEASURE.matcher(norm(distance));
        if(!m.matches())return false;
        String digits=m.group(1);
        if(digits.matches("[0-9]+[.,][0-9]{3}"))return false; // ambiguous decimal vs thousands separator
        double n;
        try{n=Double.parseDouble(digits.replace(',','.').replace('٫','.'));}
        catch(NumberFormatException e){return false;}
        switch(m.group(2)){
            case "m": case "meter": case "meters": case "metre": case "metres":
            case "م": case "متر": case "مترا": case "امتار": break;
            case "km": case "kilometer": case "kilometers": case "kilometre": case "kilometres":
            case "كم": case "كيلومتر": case "كيلومترا": case "كيلومترات": n*=1000;break;
            case "ft": case "feet": n*=.3048;break;
            case "yd": case "yard": case "yards": n*=.9144;break;
            case "mi": case "mile": case "miles": n*=1609.344;break;
            default:return false;
        }
        return !Double.isInfinite(n)&&n>=0&&n<=120;
    }
    static TurnCue read(String title,String detail) {
        String t=norm(title), d=norm(detail);
        TurnCue first=one(t), second=one(d);
        if(first==null&&second==null) return null;
        if(first!=null&&second!=null&&first.direction!=second.direction) return null;
        TurnCue selected=first!=null?first:second;
        if(!selected.distance.isEmpty()) return selected;
        Matcher m=EXACT.matcher(first!=null?d:t);
        return m.matches()?new TurnCue(selected.direction,m.group(1),selected.exitNumber):selected;
    }
    private static TurnCue one(String s) {
        // Avoid guessing the roundabout exit, side of destination, or lane from a road name.
        Matcher a=PREFIX.matcher(s);
        String distance="";
        if(a.find()){distance=a.group(1);s=s.substring(a.end()).trim();}
        Direction direction=null;
        String exitNumber="";
        Matcher exit=NUMBERED_EXIT.matcher(s);
        if(exit.find())exitNumber=exit.group(1)!=null?exit.group(1):exit.group(2);
        if(match(s,"(?:at the roundabout|enter the roundabout|roundabout|عند الدوار|ادخل الدوار|الدوار)")||
           match(s,"take the (?:[0-9]+(?:st|nd|rd|th)|first|second|third|fourth) exit at the roundabout"))direction=Direction.ROUNDABOUT;
        else if (match(s,"(?:take (?:the )?left (?:exit|ramp)|exit left|خد المخرج (?:عاليسار|الايسر)|اسلك المخرج (?:الايسر|الي اليسار))"))direction=Direction.EXIT_LEFT;
        else if (match(s,"(?:take (?:the )?right (?:exit|ramp)|exit right|خد المخرج (?:عاليمين|الايمن)|اسلك المخرج (?:الايمن|الي اليمين))"))direction=Direction.EXIT_RIGHT;
        else if (match(s,"(?:take (?:the )?exit|take the [0-9]+(?:st|nd|rd|th) exit|اسلك المخرج|خد المخرج)"))direction=Direction.EXIT;
        else if (match(s,"(?:merge left|ادمج (?:مع السير )?(?:عاليسار|الي اليسار))"))direction=Direction.MERGE_LEFT;
        else if (match(s,"(?:merge right|ادمج (?:مع السير )?(?:عاليمين|الي اليمين))"))direction=Direction.MERGE_RIGHT;
        else if (match(s,"(?:merge onto|ادمج مع السير)"))direction=Direction.MERGE;
        else if(match(s,"(?:(?:turn )?slight(?:ly)? left|(?:انعطف|انحرف|مل) (?:قليلا|قليلا نحو) (?:الي |نحو )?(?:ال)?يسار(?:ا)?)"))direction=Direction.SLIGHT_LEFT;
        else if(match(s,"(?:(?:turn )?slight(?:ly)? right|(?:انعطف|انحرف|مل) (?:قليلا|قليلا نحو) (?:الي |نحو )?(?:ال)?يمين(?:ا)?)"))direction=Direction.SLIGHT_RIGHT;
        else if(match(s,"(?:(?:turn )?sharp(?:ly)? left|انعطف (?:بحدة|بشكل حاد) (?:الي |نحو )?(?:ال)?يسار(?:ا)?)"))direction=Direction.SHARP_LEFT;
        else if(match(s,"(?:(?:turn )?sharp(?:ly)? right|انعطف (?:بحدة|بشكل حاد) (?:الي |نحو )?(?:ال)?يمين(?:ا)?)"))direction=Direction.SHARP_RIGHT;
        else if(match(s,"(?:turn left|(?:انعطف|لف|اتجه) (?:الي |ناحية |نحو )?(?:ال)?يسار(?:ا)?)"))direction=Direction.LEFT;
        else if(match(s,"(?:turn right|(?:انعطف|لف|اتجه) (?:الي |ناحية |نحو )?(?:ال)?يمين(?:ا)?)"))direction=Direction.RIGHT;
        else if(match(s,"(?:keep left|(?:الزم|ابق|خليك) (?:على |علي |في )?(?:ال)?يسار)"))direction=Direction.KEEP_LEFT;
        else if(match(s,"(?:keep right|(?:الزم|ابق|خليك) (?:على |علي |في )?(?:ال)?يمين)"))direction=Direction.KEEP_RIGHT;
        else if(match(s,"(?:continue straight|proceed straight|go straight|head straight|استمر (?:في السير )?(?:بشكل )?مستقيما|تابع (?:السير )?مستقيما)"))direction=Direction.STRAIGHT;
        else if(match(s,"(?:make a u[ -]turn|u[ -]turn|استدر للخلف|قم بالدوران للخلف)"))direction=Direction.UTURN;
        if(direction==null)return null;
        Matcher later=POST.matcher(s);
        if(distance.isEmpty()&&later.find())distance=later.group(1);
        return new TurnCue(direction,distance,exitNumber);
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
