package com.baselghanem.driveos;

/** Actual contour draws in, settles, then eases away. Labels never animate with this loop. */
final class ManeuverMotion {
    static final long CYCLE=2700;
    private ManeuverMotion(){}
    static float body(long t){return ease(t/640f);}
    static float context(long t){return ease((t-180)/800f);}
    static float head(long t){return ease((t-530)/240f);}
    static float opacity(long t){return 1-ease((t-2170)/510f);}
    private static float ease(float t){
        float x=Math.max(0f,Math.min(1f,t));
        return x*x*(3f-2f*x);
    }
}
