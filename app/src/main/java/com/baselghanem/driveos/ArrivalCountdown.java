package com.baselghanem.driveos;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A local countdown to a minute-granularity estimate, never an arrival event. */
final class ArrivalCountdown {
    private static final Pattern DURATION=Pattern.compile("([0-9]{1,3})\\s*(hours?|hrs?|h|min(?:ute)?s?|ساعات|ساعة|س|دقائق|دقيقة|د)(?![\\p{L}0-9])");
    private boolean active;
    private long deadline=-1;
    private String key="",eta="",firstEta="";
    private int firstEtaMinute=-1,currentEtaMinute=-1;
    void sync(boolean route,TurnCue.Trip trip,int hour,int minute,int second,long now){
        if(!route){clear();return;}
        active=true;
        eta=trip.eta;
        int explicit=minutes(trip.remaining);
        int byClock=TurnCue.estimatedMinutes(eta,hour,minute);
        if(byClock>=0){
            currentEtaMinute=(hour*60+minute+byClock)%1440;
            if(firstEtaMinute<0){firstEtaMinute=currentEtaMinute;firstEta=eta;}
        }else currentEtaMinute=-1;
        // Repeated snapshots do not restart the timer. If the absolute ETA changes
        // but the duration field still disagrees, show the newly reported ETA.
        String next=eta+"/"+explicit;
        if(!next.equals(key)){
            if(explicit>=0&&(byClock<0||Math.abs(explicit-byClock)<=1))
                deadline=now+explicit*60_000L;
            else if(byClock>=0)
                deadline=now+Math.max(0,byClock*60-second)*1000L;
            else deadline=-1;
            key=next;
        }
    }
    static int minutes(String remaining){
        int sum=0;boolean found=false;Matcher m=DURATION.matcher(remaining);
        while(m.find()){
            found=true;int n=Integer.parseInt(m.group(1));String u=m.group(2);
            sum+=(u.startsWith("h")||u.startsWith("س"))?n*60:n;
        }
        return found&&sum<=480?sum:-1;
    }
    int seconds(long now){return deadline<0?-1:(int)Math.max(0,(deadline-now+999)/1000);}
    String primary(long now){
        int left=seconds(now);
        if(left<0)return active?"الوقت غير متاح":"ما في رحلة نشطة";
        return left>=3600?String.format(Locale.US,"%d:%02d:%02d",left/3600,left/60%60,left%60):
            String.format(Locale.US,"%02d:%02d",left/60,left%60);
    }
    String detail(long now){
        if(!active)return "ابدأ رحلة على الهاتف";
        String arrival=eta.isEmpty()?"":"الوصول المتوقع "+eta;
        String note=estimateNote(now);
        if(arrival.isEmpty())return note;
        String delta=deltaDetail();
        return arrival+(note.isEmpty()?"":" · "+note)+(delta.isEmpty()?"":"\n"+delta);
    }
    String initialEstimate(){return firstEta;}
    String currentEstimate(){return eta;}
    String estimateNote(long now){
        if(!active)return "ابدأ رحلة على الهاتف";
        int left=seconds(now);
        return left==0?"بانتظار تحديث الخرائط":left>0?"":"بانتظار وقت الوصول";
    }
    int estimateDifference(){
        if(firstEtaMinute<0||currentEtaMinute<0)return Integer.MIN_VALUE;
        int difference=currentEtaMinute-firstEtaMinute;
        if(difference>720)difference-=1440;
        if(difference<-720)difference+=1440;
        return difference;
    }
    boolean hasEstimateChange(){int value=estimateDifference();return value!=Integer.MIN_VALUE&&value!=0;}
    String deltaDetail(){
        int difference=estimateDifference();
        if(!hasEstimateChange())return "";
        return "اول تقدير "+firstEta+" · "+(difference>0?"تأخير ":"ابكر بـ")+Math.abs(difference)+" د";
    }
    void pause(){deadline=-1;key="";eta="";currentEtaMinute=-1;}
    void clear(){active=false;pause();firstEta="";firstEtaMinute=-1;}
}
