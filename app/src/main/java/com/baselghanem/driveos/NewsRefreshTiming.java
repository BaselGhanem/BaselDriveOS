package com.baselghanem.driveos;

final class NewsRefreshTiming {
    static final long REFRESH_MS=60_000L;
    static final long MAX_BACKOFF_MS=600_000L;
    static long afterResult(boolean ok,int failures,long requested){
        if(ok)return REFRESH_MS;
        long backoff=Math.min(MAX_BACKOFF_MS,REFRESH_MS*(1L<<Math.min(4,Math.max(0,failures))));
        return Math.max(backoff,requested);
    }
    static long retryAfter(String seconds){
        if(seconds==null)return 0;
        try{return Math.max(0,Math.min(3600,Long.parseLong(seconds.trim())))*1000;}
        catch(NumberFormatException ignored){return 0;}
    }
}
