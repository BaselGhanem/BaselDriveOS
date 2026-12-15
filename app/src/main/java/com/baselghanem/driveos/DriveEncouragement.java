package com.baselghanem.driveos;

/** Small personal dashboard jokes. No network, audio, or user interaction. */
final class DriveEncouragement {
    private static final String[] DAY={
        "يا باسل، حتى الزحمة بدها Pivot.",
        "يا باسل، الطريق مش شيت. ما بده Refresh.",
        "يا باسل، كل الطرق بتودي لملف اسمه Final 7.",
        "يا باسل، القهوة اليوم فوق التارجت.",
        "يا باسل، الخريطة اقنعتك اسرع من اي داشبورد.",
        "يا باسل، لو الزحمة بتتفلتر كنت وصلت.",
        "يا باسل، حتى اللفة الها KPI. المهم ما نعيدها.",
        "يا باسل، القهوة الوحيدة اللي ما بدها موافقة.",
        "يا باسل، هيدا التقرير ما بده اجتماعين.",
        "يا باسل، حتى الـExcel قال لك مش كل شي معادلة."
    };
    private static final String[] NIGHT={
        "يا باسل، اخر تعديل لليوم. منعرف هالكذبة.",
        "يا باسل، سكرت اللابتوب ولا بس طفيت الشاشة؟",
        "يا باسل، حتى الـPower BI بدو ينام.",
        "يا باسل، القمر شغال Dark Mode من زمان.",
        "يا باسل، بكرا منسمي الملف Final عن جد.",
        "يا باسل، خلص استنى لبكرا. حتى SAP نام.",
        "يا باسل، الليلة التارجت مخدة.",
        "يا باسل، العشا اهم من آخر Refresh.",
        "يا باسل، وقت النوم مش وقت تحلل مبيعات المخدة.",
        "يا باسل، حلم الليلة بلا جداول. اذا قدرت."
    };
    static boolean isNight(int hour){return hour<6||hour>=18;}
    static long slot(int day,int hour,int minute,int second){
        return 1920L*day+(3600*hour+60*minute+second)/45;
    }
    static String message(int day,int hour,int minute,int second){
        String[] pool=isNight(hour)?NIGHT:DAY;
        return pool[(int)((slot(day,hour,minute,second)+day)%pool.length)];
    }
}
