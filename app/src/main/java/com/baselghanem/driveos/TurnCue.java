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
    private final boolean immediate;
    final String sourceKey;
    private TurnCue(Direction direction,String distance,String exitNumber,boolean immediate,String sourceKey) {
        this.direction=direction;this.distance=distance;this.exitNumber=exitNumber;this.immediate=immediate;this.sourceKey=sourceKey;
    }
    int uTurnSide(){
        if(direction!=Direction.UTURN)return 0;
        String prefix="(?:make a u[ -]turn|u[ -]turn|استدر للخلف|قم بالدوران للخلف)";
        if(match(sourceKey,prefix+" (?:to the )?(?:left|(?:الي |نحو )?(?:ال)?يسار)"))return -1;
        if(match(sourceKey,prefix+" (?:to the )?(?:right|(?:الي |نحو )?(?:ال)?يمين)"))return 1;
        return 0;
    }
    String label() { return exitNumber.isEmpty()?direction.label:(direction==Direction.ROUNDABOUT?"دوار · مخرج ":"مخرج ")+exitNumber; }

    private static final String LENGTH="[0-9]+(?:[.,٫][0-9]+)?\\s*(?:kilometers?|kilometres?|meters?|metres?|miles?|yards?|feet|mi|km|m|ft|yd|كم|كيلومتر(?:ا|ات)?|متر(?:ا|ات)?|امتار|م)(?![\\p{L}0-9])";
    private static final Pattern PREFIX=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")(?:\\s*[,،:·•–—-]\\s*|\\s+|$)");
    private static final Pattern EXACT=Pattern.compile("^(?:(?:in|after|بعد)\\s+)?("+LENGTH+")$");
    private static final Pattern POST=Pattern.compile("(?:^|\\s)(?:in|after|بعد)\\s+("+LENGTH+")(?:\\s*$|\\s*[،,.])");
    private static final Pattern NUMBERED_EXIT=Pattern.compile("(?:\\bexit[ #]+([0-9]{1,3})\\b|\\b([0-9]{1,3})(?:st|nd|rd|th) exit\\b)");
    private static final Pattern REMAINING=Pattern.compile(
        "(?:\\b(?:remaining time|time left|remaining distance|distance left|eta|arrival)\\s*[:：]?\\s*|(?:^|[ •|])(?:الوقت المتبقي|المسافة المتبقية|الوصول المتوقع|باقي)\\s*[:：]?\\s*)([^•|]{1,42})");
    private static final Pattern SAFE_PROGRESS=Pattern.compile("(?:[0-9]{1,2}:[0-9]{2}(?: [ap]m)?|[0-9]+(?:[.,٫][0-9]+)?\\s*(?:min(?:ute)?s?|hr?s?|hours?|km|mi|m|دقيقة|دقائق|د|ساعة|ساعات|كم|متر|م))(?:\\s*[،,·+]?\\s*(?:[0-9]{1,2}:[0-9]{2}(?: [ap]m)?|[0-9]+(?:[.,٫][0-9]+)?\\s*(?:min(?:ute)?s?|hr?s?|hours?|km|mi|m|دقيقة|دقائق|د|ساعة|ساعات|كم|متر|م)))*");
    private static final String CLOCK="(?:[01]?[0-9]|2[0-3])[:：][0-5][0-9](?:[ ]*(?:a\\.?m\\.?|p\\.?m\\.?|صباحا|مساء|ص|م))?";
    private static final String ETA_LABEL="(?:eta|arrival(?: time)?|arrive(?:s)?(?: at)?|time of arrival|وقت الوصول(?: المتوقع)?|(?:موعد|زمن) الوصول|الوصول(?: المتوقع)?|تصل (?:الساعة|عند))";
    private static final Pattern ETA_PREFIX=Pattern.compile("(?:^|[^\\p{L}0-9])"+ETA_LABEL+"[ ]*[:：،,]?[ ]*("+CLOCK+")(?![0-9])");
    private static final Pattern ETA_SUFFIX=Pattern.compile("(?:^|[^0-9])("+CLOCK+")[ ]*[:：،,]?[ ]*"+ETA_LABEL+"(?![\\p{L}])");
    private static final String DURATION="[0-9]+[ ]*(?:min(?:ute)?s?|hours?|h(?:rs?)?|دقائق|دقيقة|د|ساعات|ساعة|س)";
    private static final String SEP="[ ]*[•·|][ ]*";
    // A clock in a delimited, three-part navigation summary is only used when it appears with both journey duration and distance.
    private static final Pattern RICH_SUMMARY=Pattern.compile("(?:^|[•·|][ ]*)("+DURATION+")"+SEP+"("+LENGTH+")"+SEP+"("+CLOCK+")(?=$|[ ]*[•·|])");
    static final class Trip {
        final String eta,remaining;
        Trip(String eta,String remaining){this.eta=eta;this.remaining=remaining;}
        String summary(){
            return (eta.isEmpty()?"":"وصول "+eta)+(remaining.isEmpty()?"":(eta.isEmpty()?"":" · ")+remaining);
        }
    }
    static String routeProgress(String title,String detail){return trip(title,detail).summary();}
    static boolean arrivalOnly(String detail){
        String x=norm(detail);
        return ETA_PREFIX.matcher(x).matches()||ETA_SUFFIX.matcher(x).matches();
    }
    static Trip trip(String title,String detail) {
        String eta="",remaining="";
        for(String part:new String[]{norm(title),norm(detail)}){
            Matcher m=ETA_PREFIX.matcher(part);
            if(eta.isEmpty()&&m.find())eta=m.group(1);
            m=ETA_SUFFIX.matcher(part);
            if(eta.isEmpty()&&m.find())eta=m.group(1);
            m=RICH_SUMMARY.matcher(part);
            if(m.find()){
                if(eta.isEmpty())eta=m.group(3);
                remaining=m.group(1)+" · "+m.group(2);
            }
            m=REMAINING.matcher(part);
            while(m.find()){
                String v=m.group(1).trim();
                if(!SAFE_PROGRESS.matcher(v).matches()||v.matches(CLOCK)||remaining.contains(v))continue;
                remaining+=(remaining.isEmpty()?"":" · ")+v;
                if(remaining.length()>48)break;
            }
        }
        return new Trip(eta,remaining);
    }
    private static final Pattern ETA_PARTS=Pattern.compile("^([0-9]{1,2})[:：]([0-9]{2})[ ]*(.*)$");
    static int estimatedMinutes(String eta,int localHour,int localMinute){
        Matcher m=ETA_PARTS.matcher(norm(eta));
        if(!m.matches())return -1;
        int h=Integer.parseInt(m.group(1)), minute=Integer.parseInt(m.group(2));
        if(h>23||minute>59)return -1;
        String marker=m.group(3).replace(".","");
        if(!marker.isEmpty()){
            if(h<1||h>12)return -1;
            if(marker.equals("am")||marker.equals("ص")||marker.equals("صباحا"))h%=12;
            else if(marker.equals("pm")||marker.equals("م")||marker.equals("مساء"))h=h%12+12;
            else return -1;
        }
        int delta=(h-localHour)*60+minute-localMinute;
        if(delta<0&&localHour>=20&&h<=4)delta+=24*60;
        return delta>=0&&delta<=8*60?delta:-1;
    }
    private static final Pattern MEASURE=Pattern.compile("^([0-9]+(?:[.,٫][0-9]+)?)\\s*([a-z\\p{InArabic}]+)$");
    enum Stage { NORMAL, NEAR, NOW }
    boolean isNear() { return stage()!=Stage.NORMAL; }
    Stage stage() {
        if(direction==Direction.STRAIGHT)return Stage.NORMAL;
        if(immediate)return Stage.NOW;
        double meters=metres();
        return meters<=25?Stage.NOW:meters<=120?Stage.NEAR:Stage.NORMAL;
    }
    double metres() {
        Matcher m=MEASURE.matcher(norm(distance));
        if(!m.matches())return Double.POSITIVE_INFINITY;
        String digits=m.group(1);
        if(digits.matches("[1-9][0-9]*[.,][0-9]{3}"))return Double.POSITIVE_INFINITY; // ambiguous decimal vs thousands separator
        double n;
        try{n=Double.parseDouble(digits.replace(',','.').replace('٫','.'));}
        catch(NumberFormatException e){return Double.POSITIVE_INFINITY;}
        switch(m.group(2)){
            case "m": case "meter": case "meters": case "metre": case "metres":
            case "م": case "متر": case "مترا": case "امتار": break;
            case "km": case "kilometer": case "kilometers": case "kilometre": case "kilometres":
            case "كم": case "كيلومتر": case "كيلومترا": case "كيلومترات": n*=1000;break;
            case "ft": case "feet": n*=.3048;break;
            case "yd": case "yard": case "yards": n*=.9144;break;
            case "mi": case "mile": case "miles": n*=1609.344;break;
            default:return Double.POSITIVE_INFINITY;
        }
        return Double.isNaN(n)||n<0?Double.POSITIVE_INFINITY:n;
    }
    private static final String NOW_WORD="(?:now|الان|هلق|هلا|دلوقتي)";
    private static final Pattern NOW_PREFIX=Pattern.compile("^"+NOW_WORD+"\\s*[:：،,•·|–—-]\\s*");
    private static final Pattern NOW_PART=Pattern.compile("(?:^|[•·|])\\s*"+NOW_WORD+"\\s*(?=$|[•·|])");
    private static final Pattern NOW_SUFFIX=Pattern.compile("^(?:turn (?:right|left)|(?:لف|انعطف) (?:الي )?(?:ال)?(?:يمين|يسار)(?:ا)?|take (?:the )?(?:(?:left|right) )?exit|(?:خد|اسلك) المخرج) "+NOW_WORD+"[.!]?$");
    private static final Pattern THEN=Pattern.compile("(?:^|[\\s•·|،,;؛])(?:then|next maneuver|ثم|وبعدها|بعدها)\\s*[:：،,–—-]?\\s+");
    private static String primary(String text){
        Matcher m=THEN.matcher(text);
        return m.find()?text.substring(0,m.start()).replaceFirst("[\\s•·|،,;؛]+$",""):text;
    }
    static TurnCue following(String title,String detail){
        if(read(title,detail)==null)return null;
        for(String raw:new String[]{title,detail}){
            String s=norm(raw);
            Matcher m=THEN.matcher(s);
            if(m.find()){
                String next=primary(s.substring(m.end())).split("[•·|]",2)[0].trim();
                TurnCue cue=one(next);
                if(cue!=null)return cue;
            }
        }
        return null;
    }
    static TurnCue read(String title,String detail) {
        String t=primary(norm(title)), d=primary(norm(detail));
        TurnCue first=one(NOW_PREFIX.matcher(t).replaceFirst("")), second=one(NOW_PREFIX.matcher(d).replaceFirst(""));
        if(first==null&&second==null)return null;
        if(first!=null&&second!=null&&first.direction!=second.direction)return null;
        TurnCue selected=first!=null?first:second;
        String other=first!=null?d:t, dist=selected.distance;
        if(dist.isEmpty()&&first!=null&&second!=null)dist=second.distance;
        if(dist.isEmpty()){
            Matcher m=EXACT.matcher(other);
            if(m.matches())dist=m.group(1);
        }
        boolean immediate=NOW_PREFIX.matcher(t).find()||NOW_PREFIX.matcher(d).find()||
            NOW_PART.matcher(t).find()||NOW_PART.matcher(d).find()||
            NOW_SUFFIX.matcher(t).matches()||NOW_SUFFIX.matcher(d).matches();
        return new TurnCue(selected.direction,dist,selected.exitNumber,immediate,selected.sourceKey);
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
        else if (match(s,"(?:(?:take|use) (?:the )?left(?:[- ]hand)? (?:exit|ramp|slip road)|(?:take|use) (?:the )?(?:exit(?: [0-9]{1,3})?|ramp|slip road) on (?:the )?left|exit left|خد المخرج (?:عاليسار|الايسر)|اسلك المخرج (?:الايسر|الي اليسار))"))direction=Direction.EXIT_LEFT;
        else if (match(s,"(?:(?:take|use) (?:the )?right(?:[- ]hand)? (?:exit|ramp|slip road)|(?:take|use) (?:the )?(?:exit(?: [0-9]{1,3})?|ramp|slip road) on (?:the )?right|exit right|خد المخرج (?:عاليمين|الايمن)|اسلك المخرج (?:الايمن|الي اليمين))"))direction=Direction.EXIT_RIGHT;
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
        if(later.find()){
            if(distance.isEmpty())distance=later.group(1);
            s=s.substring(0,later.start()).trim();
        }
        s=s.split("[•|·]",2)[0].trim();
        if(NOW_SUFFIX.matcher(s).matches())s=s.substring(0,s.lastIndexOf(' ')).trim();
        return new TurnCue(direction,distance,exitNumber,false,s.replaceAll("[\\s.!،,:]+$",""));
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
