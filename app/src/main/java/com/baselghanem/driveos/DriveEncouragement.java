package com.baselghanem.driveos;

/** Short, silent dashboard copy. Stable for each local quarter-hour. */
final class DriveEncouragement {
    private static final String[] DAY={
        "يا باسل، خطوة واضحة بتكفي لتبلش.",
        "يا باسل، ركز عاللي بإيدك اليوم.",
        "يا باسل، اللي عم تبنيه بيكبر خطوة خطوة.",
        "يا باسل، خليك ثابت. مش لازم تستعجل.",
        "يا باسل، خلي اليوم ابسط من مبارح.",
        "يا باسل، شغلة وحدة منيحة بتفرق."
    };
    private static final String[] NIGHT={
        "يا باسل، خفف عن حالك. بكرا نهار جديد.",
        "يا باسل، مش لازم تخلص كل شي الليلة.",
        "يا باسل، الراحة كمان جزء من التقدم.",
        "يا باسل، خلي باقي الليل على مهلك.",
        "يا باسل، اللي ما لحقته اليوم بينطر لبكرا.",
        "يا باسل، عملت اللي عليك. ريح بالك."
    };
    static boolean isNight(int hour){return hour<6||hour>=18;}
    static String message(int dayOfYear,int hour,int minute){
        String[] pool=isNight(hour)?NIGHT:DAY;
        return pool[(dayOfYear+hour*4+minute/15)%pool.length];
    }
}
