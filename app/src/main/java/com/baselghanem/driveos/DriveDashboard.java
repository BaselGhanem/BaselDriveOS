package com.baselghanem.driveos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class DriveDashboard {
    private static final int INK=0xff081214, TEAL=0xff68f5e6, WHITE=0xffeff9f8, MUTED=0xffabc3c7;
    private final Activity a;
    private final LinearLayout root;
    private final FrameLayout shell;
    private final SakinahPanel sakinah;
    private final SakinahTicker sakinahVerse;
    private final TextView brand;
    private final boolean wideHeader;
    private final LinearLayout pipCard;
    private final TurnArrow pipArrow;
    private final TextView pipTitle,pipDistance,pipEta;
    private boolean inPip;
    private final Typeface arabic;
    private final float scale;
    private final Gauge gauge;
    private final SpeedHold speedHold=new SpeedHold();
    private final ArrivalCountdown arrivalCountdown=new ArrivalCountdown();
    private boolean largeCountdown;
    private final android.content.SharedPreferences arrivalStore;
    private boolean arrivalLogged;
    private String savedFirstEta="",savedLatestEta="";
    private final FrameLayout cuePanel;
    private final TurnArrow cueArrow;
    private final TextView cueText,cueDistance,cueNext,cueWait,gpsSource;
    private final CompactSpeedometer cueSpeedometer;
    private TurnCue.Direction previousDirection;
    private TextView clock,date,battery,state,tripTitle,tripDetail,weatherTitle,weatherDetail,prayerTitle,prayerDetail,navTitle,navDetail;
    private final TextView expectedEta,initialEta,etaChange,encouragement,encouragementLabel;
    private long encouragementSlot=Long.MIN_VALUE;
    private BatteryGlyph batteryGlyph;
    private WeatherGlyph weatherGlyph;
    private DriveLiveContext live;
    private JSONObject latest=new JSONObject();
    private final TripGate trips=new TripGate();
    private final NavPresentation presentation=new NavPresentation();
    private final TravelPrayer travelPrayer;
    private final SpokenTurns spokenTurns;
    private final SupportedApps supportedApps=new SupportedApps();
    private final LinearLayout shortcuts;
    private final TextView homeRoute,workRoute,shortcutNote;
    private boolean phoneOnline;
    private long requestAt;
    private String requestSlot="";
    private final SimpleDateFormat clockFmt=new SimpleDateFormat("HH:mm:ss",Locale.US);
    private final SimpleDateFormat dateFmt=localDate();
    private static SimpleDateFormat localDate(){
        java.text.DateFormatSymbols symbols=new java.text.DateFormatSymbols(new Locale("ar","JO"));
        symbols.setMonths(new String[]{"يناير","فبراير","مارس","ابريل","مايو","يونيو","يوليو","اغسطس","سبتمبر","اكتوبر","نوفمبر","ديسمبر",""});
        return new SimpleDateFormat("EEEE، d MMMM",symbols);
    }

    DriveDashboard(Activity a,Runnable setup,Runnable update,Runnable maps,Runnable disconnect,java.util.function.Consumer<String> go){
        this.a=a;spokenTurns=new SpokenTurns(a);
        arrivalStore=a.getSharedPreferences("local_trip_estimate",Context.MODE_PRIVATE);
        int w=a.getResources().getConfiguration().screenWidthDp;
        int h=a.getResources().getConfiguration().screenHeightDp;
        boolean wide=w>=700 && w>h;
        scale=wide?Math.max(.72f,Math.min(1.27f,Math.min(w/1020f,h/580f))):1f;
        Typeface font=Typeface.DEFAULT;
        try{font=Typeface.createFromAsset(a.getAssets(),"Almarai-Regular.ttf");}catch(RuntimeException ignored){}
        arabic=font;
        root=column();
        shell=new FrameLayout(a);
        shell.addView(root,new FrameLayout.LayoutParams(-1,-1));
        pipCard=row();pipCard.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);pipCard.setPadding(dp(7),dp(4),dp(10),dp(4));pipCard.setBackgroundColor(0xff081214);pipCard.setVisibility(View.GONE);
        shell.addView(pipCard,new FrameLayout.LayoutParams(-1,-1));
        pipArrow=new TurnArrow(a,true);
        pipCard.addView(pipArrow,new LinearLayout.LayoutParams(0,-1,.43f));
        LinearLayout pipCopy=column();pipCopy.setGravity(Gravity.CENTER_VERTICAL);
        pipCard.addView(pipCopy,new LinearLayout.LayoutParams(0,-1,.57f));
        pipTitle=pipLine("الملاحة",19,WHITE,true);pipCopy.addView(pipTitle,new LinearLayout.LayoutParams(-1,-2));
        pipDistance=pipLine("",18,TEAL,true);pipCopy.addView(pipDistance,new LinearLayout.LayoutParams(-1,-2));
        pipEta=pipLine("",12,MUTED,false);pipCopy.addView(pipEta,new LinearLayout.LayoutParams(-1,-2));

        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setPadding(dp(18),dp(12),dp(18),dp(12));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff132b33,0xff09151c,0xff071014}));
        LinearLayout header=row();
        header.setPadding(dp(6),0,dp(6),0);
        wideHeader=w>=600 && w>h;
        brand=text("BASEL  /  DRIVE OS",20,WHITE,true);
        brand.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
        brand.setLetterSpacing(.10f);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(46),1));
        sakinahVerse=new SakinahTicker(a);
        sakinahVerse.setPadding(dp(12),0,dp(12),0);
        sakinahVerse.setVisibility(View.GONE);
        header.addView(sakinahVerse,new LinearLayout.LayoutParams(0,dp(46),1));
        sakinah=new SakinahPanel(a,shell,root,this::showSakinahVerse);
        state=text("بانتظار الاقتران",14,TEAL,true);
        state.setPadding(dp(15),0,dp(15),0);state.setGravity(Gravity.CENTER);
        state.setBackground(panel(8,0xff163938,0xff102725,0xff2e4b4c));
        header.addView(state,new LinearLayout.LayoutParams(-2,dp(34)));
        LinearLayout batteryChip=row();
        batteryChip.setBackground(panel(8,0xff163232,0xff0a1a1b,0xff2e4b4c));
        batteryChip.setPadding(dp(8),0,dp(8),0);
        batteryGlyph=new BatteryGlyph(a);
        batteryChip.addView(batteryGlyph,new LinearLayout.LayoutParams(dp(26),dp(20)));
        battery=text("—%",14,WHITE,true);battery.setTextDirection(View.TEXT_DIRECTION_LTR);battery.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-1);bp.leftMargin=dp(6);batteryChip.addView(battery,bp);
        LinearLayout.LayoutParams chip=new LinearLayout.LayoutParams(-2,dp(34));chip.leftMargin=dp(7);header.addView(batteryChip,chip);
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout body=wide?row():column();
        body.setGravity(Gravity.TOP);
        ScrollView scroll=null;
        if(wide)root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        else {
            scroll=new ScrollView(a);scroll.setFillViewport(false);scroll.addView(body);
            root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        }
        LinearLayout rail=wide?column():row();
        rail.setBackground(panel(20,0xff142429,0xff081418,0xff32484a));
        rail.setPadding(dp(6),dp(8),dp(6),dp(8));
        if(wide)body.addView(rail,new LinearLayout.LayoutParams(dp(72),-1));
        else body.addView(rail,new LinearLayout.LayoutParams(-1,dp(74)));
        railAction(rail,wide,"⌂","الرئيسية",true,()->{if(!wide)((ScrollView)body.getParent()).smoothScrollTo(0,0);else body.requestFocus();});
        railAction(rail,wide,"⌖","خرائط",false,this::navigation);
        railAction(rail,wide,"▦","التطبيقات",false,this::apps);
        railAction(rail,wide,"⚙","الاعدادات",false,()->settings(setup,update,disconnect));

        LinearLayout scenic=column();
        LinearLayout.LayoutParams scene=wide?new LinearLayout.LayoutParams(0,-1,1.23f):new LinearLayout.LayoutParams(-1,dp(332));
        if(wide)scene.leftMargin=dp(12);else scene.topMargin=dp(12);body.addView(scenic,scene);
        FrameLayout visual=new FrameLayout(a);
        gauge=new Gauge(a);
        visual.addView(gauge,new FrameLayout.LayoutParams(-1,-1));
        gpsSource=text("GPS  •  من الهاتف",12,0xffdcf5f4,true);
        gpsSource.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams sy=new FrameLayout.LayoutParams(-1,dp(31),Gravity.BOTTOM);visual.addView(gpsSource,sy);
        cuePanel=new FrameLayout(a);cuePanel.setBackground(panel(20,0xff102e34,0xff08171e,0xff35656b));
        LinearLayout cueStack=column();cueStack.setGravity(Gravity.CENTER);cueStack.setPadding(dp(8),dp(10),dp(8),dp(12));
        cuePanel.addView(cueStack,new FrameLayout.LayoutParams(-1,-1));
        cueSpeedometer=new CompactSpeedometer(a);
        cueStack.addView(cueSpeedometer,new LinearLayout.LayoutParams(dp(108),dp(wide&&h<430?62:74)));
        cueArrow=new TurnArrow(a);cueStack.addView(cueArrow,new LinearLayout.LayoutParams(-1,0,1));
        cueWait=text("◌",45,TEAL,true);cueWait.setGravity(Gravity.CENTER);cueWait.setVisibility(View.GONE);
        cueWait.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cueStack.addView(cueWait,new LinearLayout.LayoutParams(-1,0,1));
        cueText=text("",27,WHITE,true);cueText.setGravity(Gravity.CENTER);cueText.setMaxLines(1);cueStack.addView(cueText);
        cueDistance=text("",25,TEAL,true);cueDistance.setGravity(Gravity.CENTER);cueDistance.setMaxLines(1);cueStack.addView(cueDistance);
        cueNext=text("",14,0xffc3dfdf,true);cueNext.setGravity(Gravity.CENTER);cueNext.setMaxLines(1);
        cueNext.setEllipsize(android.text.TextUtils.TruncateAt.END);cueNext.setVisibility(View.GONE);cueStack.addView(cueNext);
        visual.addView(cuePanel,new FrameLayout.LayoutParams(-1,-1));cuePanel.setVisibility(View.GONE);
        scenic.addView(visual,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout center=column();
        LinearLayout.LayoutParams cp=wide?new LinearLayout.LayoutParams(0,-1,1.35f):new LinearLayout.LayoutParams(-1,-2);
        if(wide)cp.leftMargin=dp(12);else cp.topMargin=dp(12);body.addView(center,cp);
        LinearLayout hero=card(0xff193638,0xff0b1d22);
        hero.addView(text("الملاحة من الهاتف",14,TEAL,true));
        navTitle=text("لا توجد رحلة نشطة",24,WHITE,true);navTitle.setMaxLines(2);hero.addView(navTitle);
        navDetail=text("ابدأ الرحلة على Google Maps",14,MUTED,false);navDetail.setMaxLines(3);hero.addView(navDetail);
        hero.setOnClickListener(v->navigation());
        shortcuts=column();shortcuts.setGravity(Gravity.CENTER_VERTICAL);shortcuts.setVisibility(View.GONE);
        LinearLayout places=row();places.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        homeRoute=button("⌂  البيت",()->requestShortcut("home",go),true);
        workRoute=button("▤  الشغل",()->requestShortcut("work",go),false);
        LinearLayout.LayoutParams leftPlace=new LinearLayout.LayoutParams(0,dp(42),1);leftPlace.leftMargin=dp(6);
        places.addView(homeRoute,leftPlace);places.addView(workRoute,new LinearLayout.LayoutParams(0,dp(42),1));
        shortcuts.addView(places,new LinearLayout.LayoutParams(-1,-2));
        shortcutNote=text("",12,MUTED,false);shortcutNote.setMaxLines(2);shortcuts.addView(shortcutNote);
        hero.addView(shortcuts,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout encouragementCard=column();
        encouragementCard.setPadding(dp(8),dp(4),dp(8),dp(4));
        encouragementCard.setBackground(panel(10,0xff132b30,0xff0b161e,0xff294247));
        LinearLayout.LayoutParams encouragementSpace=new LinearLayout.LayoutParams(-1,-2);encouragementSpace.topMargin=dp(6);
        hero.addView(encouragementCard,encouragementSpace);
        encouragementLabel=text("",12,TEAL,true);encouragementLabel.setIncludeFontPadding(false);encouragementCard.addView(encouragementLabel);
        encouragement=text("",16,WHITE,true);encouragement.setIncludeFontPadding(false);
        encouragement.setMaxLines(2);encouragement.setEllipsize(android.text.TextUtils.TruncateAt.END);
        encouragementCard.addView(encouragement);
        travelPrayer=new TravelPrayer(a,scale);
        FrameLayout motionHero=new FrameLayout(a);
        FrameLayout.LayoutParams heroBox=new FrameLayout.LayoutParams(-1,wide?-1:-2);
        motionHero.addView(hero,heroBox);
        motionHero.addView(travelPrayer.view(),new FrameLayout.LayoutParams(-1,-1));
        center.addView(motionHero,wide?new LinearLayout.LayoutParams(-1,0,1.06f):new LinearLayout.LayoutParams(-1,-2));

        LinearLayout quick=row();LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,dp(55));qp.topMargin=dp(8);
        center.addView(quick,qp);
        TextView less=button("−",()->volume(AudioManager.ADJUST_LOWER),false);
        less.setContentDescription("توطية الصوت");less.setTextSize(26*scale);
        TextView more=button("+",()->volume(AudioManager.ADJUST_RAISE),false);
        more.setContentDescription("تعلية الصوت");more.setTextSize(26*scale);
        LinearLayout.LayoutParams volumeA=new LinearLayout.LayoutParams(0,-1,.8f);volumeA.rightMargin=dp(4);quick.addView(less,volumeA);
        LinearLayout.LayoutParams volumeB=new LinearLayout.LayoutParams(0,-1,.8f);volumeB.rightMargin=dp(4);quick.addView(more,volumeB);
        LocalFmRadio fm=new LocalFmRadio(a);
        supportedApps.add("سكينة • مشغل داخل Basel Drive",()->true,()->{
            if(!sakinah.open())Toast.makeText(a,"تعذر فتح مشغل سكينة",Toast.LENGTH_SHORT).show();
        });
        supportedApps.add("تطبيق سكينة المنفصل",()->sakinahLauncher()!=null,()->{
            try{Intent open=sakinahLauncher();if(open==null)throw new IllegalStateException();a.startActivity(open);}
            catch(RuntimeException unavailable){Toast.makeText(a,"تعذر فتح تطبيق سكينة",Toast.LENGTH_SHORT).show();}
        });
        supportedApps.add("راديو السيارة FM",fm::hasSupportedLauncher,fm::openSupported);
        TextView radio=button("راديو FM",fm::open,false);
        radio.setContentDescription("راديو السيارة FM، كبسة مطولة لتغيير التطبيق");
        radio.setOnLongClickListener(v->{fm.change();return true;});
        LinearLayout.LayoutParams radioSize=new LinearLayout.LayoutParams(0,-1,1);
        radioSize.leftMargin=dp(3);radioSize.rightMargin=dp(3);
        quick.addView(radio,radioSize);
        LinearLayout location=card(0xff1b343a,0xff0a1922);
        location.setPadding(dp(10),dp(6),dp(10),dp(6));
        LinearLayout countdownRow=row();countdownRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView arrivalLabel=arrivalLine("باقي للوصول",16,TEAL,true);
        countdownRow.addView(arrivalLabel,new LinearLayout.LayoutParams(0,-2,1));
        tripTitle=arrivalLine("ما في رحلة نشطة",20,WHITE,true);
        tripTitle.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        tripTitle.setGravity(Gravity.CENTER);countdownRow.addView(tripTitle,new LinearLayout.LayoutParams(0,-2,1.45f));
        location.addView(countdownRow,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout arrivalStats=row();arrivalStats.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams statsSpace=new LinearLayout.LayoutParams(-1,-2);statsSpace.topMargin=dp(3);
        location.addView(arrivalStats,statsSpace);
        expectedEta=arrivalStat(arrivalStats,"الوصول المتوقع");
        initialEta=arrivalStat(arrivalStats,"اول تقدير");
        etaChange=arrivalStat(arrivalStats,"فرق الوقت");
        tripDetail=arrivalLine("ابدأ رحلة على الهاتف",13,MUTED,false);
        LinearLayout.LayoutParams noteSpace=new LinearLayout.LayoutParams(-1,-2);noteSpace.topMargin=dp(3);
        location.addView(tripDetail,noteSpace);
        LinearLayout.LayoutParams loc=wide?new LinearLayout.LayoutParams(-1,0,1.12f):new LinearLayout.LayoutParams(-1,-2);
        loc.topMargin=dp(8);center.addView(location,loc);

        LinearLayout right=column();
        LinearLayout.LayoutParams rp=wide?new LinearLayout.LayoutParams(0,-1,.94f):new LinearLayout.LayoutParams(-1,-2);
        if(wide)rp.leftMargin=dp(12);else rp.topMargin=dp(12);body.addView(right,rp);
        LinearLayout time=card(0xff162d31,0xff0b1c21);
        time.addView(text("الوقت المحلي",14,TEAL,true));
        clock=text("--:--:--",33,WHITE,true);clock.setMaxLines(1);clock.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));clock.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);clock.setTextDirection(View.TEXT_DIRECTION_LTR);
        time.addView(clock);
        date=text("—",15,MUTED,false);time.addView(date);
        right.addView(time,wide?new LinearLayout.LayoutParams(-1,0,1.1f):new LinearLayout.LayoutParams(-1,-2));

        LinearLayout weather=card(0xff193638,0xff0b1d22);
        LinearLayout weatherRow=row();
        weatherGlyph=new WeatherGlyph(a);weatherRow.addView(weatherGlyph,new LinearLayout.LayoutParams(dp(39),dp(39)));
        weatherTitle=text("طقس عمان",18,WHITE,true);weatherRow.addView(weatherTitle,new LinearLayout.LayoutParams(0,-2,1));weather.addView(weatherRow);
        weatherDetail=text("جاري التحقق",13,MUTED,false);weather.addView(weatherDetail);
        LinearLayout.LayoutParams wp=wide?new LinearLayout.LayoutParams(-1,0,.88f):new LinearLayout.LayoutParams(-1,-2);wp.topMargin=dp(8);right.addView(weather,wp);
        LinearLayout prayer=card(0xff142c29,0xff0b1b1a);
        prayerTitle=text("الصلاة القادمة",18,WHITE,true);prayer.addView(prayerTitle);
        prayerDetail=text("جاري التحقق",13,MUTED,false);prayer.addView(prayerDetail);
        LinearLayout.LayoutParams pp=wide?new LinearLayout.LayoutParams(-1,0,.88f):new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(8);right.addView(prayer,pp);
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){
                CockpitMotion.enter(header,5,0);
                CockpitMotion.enter(rail,5,25);
                CockpitMotion.enter(scenic,7,40);
                CockpitMotion.enter(center,7,65);
                CockpitMotion.enter(right,7,90);
            }
            public void onViewDetachedFromWindow(View v){
                CockpitMotion.reset(header,rail,scenic,center,right);travelPrayer.hide();
            }
        });
        live=new DriveLiveContext(a,this::refreshLive);
        live.start();refreshLive();
        tick.run();
    }

    private final Runnable tick=new Runnable(){public void run(){
        if(a.isFinishing())return;
        Date now=new Date();clock.setText(clockFmt.format(now));date.setText(dateFmt.format(now));
        renderSpeed();
        java.util.Calendar cal=java.util.Calendar.getInstance();cal.setTime(now);
        updateEncouragement(cal.get(java.util.Calendar.DAY_OF_YEAR),cal.get(java.util.Calendar.HOUR_OF_DAY),cal.get(java.util.Calendar.MINUTE));
        if(phoneOnline)renderArrival();
        root.postDelayed(this,1000-System.currentTimeMillis()%1000);
    }};
    View view(){return shell;}
    boolean canEnterNavigationPip(){return trips.active()&&!inPip&&shell.isAttachedToWindow()&&shell.isShown();}
    boolean inNavigationPip(){return inPip;}
    void navigationPip(boolean active){
        inPip=active;
        if(active){travelPrayer.hide();sakinah.hide();shell.bringChildToFront(pipCard);}
        root.setVisibility(active?View.GONE:View.VISIBLE);
        if(!active)root.bringToFront();
        pipCard.setVisibility(active?View.VISIBLE:View.GONE);
    }
    private TextView pipLine(String value,int size,int color,boolean bold){
        TextView t=text(value,size,color,bold);
        t.setPadding(0,0,0,0);t.setIncludeFontPadding(false);t.setMaxLines(1);
        t.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if(android.os.Build.VERSION.SDK_INT>=26)t.setAutoSizeTextTypeUniformWithConfiguration(9,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    private void updatePip(TurnCue.Direction direction,TurnCue.Stage stage,String exit,String title,String distance,String eta){
        pipArrow.update(direction,stage,exit);
        pipArrow.setVisibility(direction==null?View.GONE:View.VISIBLE);
        pipTitle.setText(title);pipDistance.setText(distance);pipDistance.setTextColor(TurnArrow.accent(stage));
        pipDistance.setVisibility(distance.isEmpty()?View.GONE:View.VISIBLE);
        pipEta.setText(eta);pipEta.setVisibility(eta.isEmpty()?View.GONE:View.VISIBLE);
    }
    void clearTrip(){trips.clear();presentation.clear();spokenTurns.clear();speedHold.clear();arrivalCountdown.clear();arrivalLogged=false;renderSpeed();}
    void close(){sakinah.close();spokenTurns.close();travelPrayer.hide();root.removeCallbacks(tick);if(live!=null)live.stop();}
    void offline(String status){
        trips.lost();spokenTurns.suspend();phoneOnline=false;requestSlot="";travelPrayer.hide();shortcuts.setVisibility(View.GONE);
        latest=new JSONObject();state.setText("○  "+status);state.setTextColor(0xffffd298);battery.setText("—%");batteryGlyph.update(-1,false);
        arrivalCountdown.pause();largeCountdown=false;tripTitle.setTextSize(20*scale);tripTitle.setTextDirection(View.TEXT_DIRECTION_LOCALE);tripTitle.setText("بانتظار اتصال الهاتف");tripDetail.setText("بتظهر معلومات الرحلة بعد الاتصال");clearArrivalStats();speedHold.missing();renderSpeed();navTitle.setText("بانتظار الهاتف");navDetail.setText("تتم المزامنة عند الاتصال");showCue(null,null,trips.panel(false,false,false));
    }
    void data(JSONObject d){
        latest=d;phoneOnline=true; state.setText("●  مزامنة مباشرة");state.setTextColor(TEAL);
        int p=d.optInt("battery",-1);battery.setText(p>=0&&p<=100?p+"%":"—%");
        batteryGlyph.update(p,d.optBoolean("charging"));
        if(d.has("lat")&&d.has("lon")&&live!=null&&d.optLong("ageSeconds",Long.MAX_VALUE)<=60)
            live.setLocation(d.optDouble("lat"),d.optDouble("lon"));
        speedHold.packet(d.optDouble("speedKmh",Double.NaN),d.optLong("ageSeconds",Long.MAX_VALUE),android.os.SystemClock.elapsedRealtime());
        renderSpeed();
        refreshNavigation();
    }

    private void renderSpeed(){
        SpeedHold.Reading speed=speedHold.at(android.os.SystemClock.elapsedRealtime());
        gauge.update(speed);cueSpeedometer.update(speed);
    }

    private void rememberArrival(boolean active,long wallTime){
        if(!active){arrivalLogged=false;return;}
        if(!arrivalLogged){
            arrivalLogged=true;savedFirstEta=savedLatestEta="";
            arrivalStore.edit().putLong("trip_seen_at",wallTime).remove("first_eta")
                .remove("latest_eta").remove("updated_at").apply();
        }
        String first=arrivalCountdown.initialEstimate(),current=arrivalCountdown.currentEstimate();
        if(current.isEmpty()||first.equals(savedFirstEta)&&current.equals(savedLatestEta))return;
        savedFirstEta=first;savedLatestEta=current;
        arrivalStore.edit().putString("first_eta",first).putString("latest_eta",current)
            .putLong("updated_at",wallTime).apply();
    }
    private void updateEncouragement(int day,int hour,int minute){
        long slot=day*96L+hour*4L+minute/15;
        if(slot==encouragementSlot)return;
        encouragementSlot=slot;
        encouragementLabel.setText(DriveEncouragement.isNight(hour)?"كلمة لباسل • ليلا":"كلمة لباسل • نهارا");
        encouragement.setText(DriveEncouragement.message(day,hour,minute));
    }

    private TextView arrivalLine(String value,int size,int color,boolean bold){
        TextView t=text(value,size,color,bold);t.setMaxLines(1);t.setIncludeFontPadding(false);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);return t;
    }
    private TextView arrivalStat(LinearLayout row,String label){
        LinearLayout cell=column();
        cell.setPadding(dp(4),dp(4),dp(4),dp(4));
        cell.setBackground(panel(8,0xff142e34,0xff102229,0xff365358));
        TextView name=arrivalLine(label,12,0xffd0e8e8,true);name.setGravity(Gravity.CENTER);
        TextView value=arrivalLine("—",17,WHITE,true);value.setGravity(Gravity.CENTER);
        if(android.os.Build.VERSION.SDK_INT>=26)value.setAutoSizeTextTypeUniformWithConfiguration(
            Math.max(10,Math.round(12*scale)),Math.max(11,Math.round(17*scale)),1,android.util.TypedValue.COMPLEX_UNIT_SP);
        cell.addView(name,new LinearLayout.LayoutParams(-1,-2));cell.addView(value,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);
        row.addView(cell,lp);return value;
    }
    private void clearArrivalStats(){
        arrivalValue(expectedEta,"");arrivalValue(initialEta,"");arrivalValue(etaChange,"");
        etaChange.setTextColor(WHITE);
    }
    private static void arrivalValue(TextView view,String value){
        String display=value.isEmpty()?"—":value;
        if(!display.contentEquals(view.getText()))view.setText(display);
    }
    private void renderArrival(){
        long now=android.os.SystemClock.elapsedRealtime();
        boolean large=arrivalCountdown.seconds(now)>=0;
        if(large!=largeCountdown){
            largeCountdown=large;
            tripTitle.setTextSize((large?39:16)*scale);
            tripTitle.setTextDirection(large?View.TEXT_DIRECTION_LTR:View.TEXT_DIRECTION_LOCALE);
        }
        String title=arrivalCountdown.primary(now),detail=arrivalCountdown.estimateNote(now);
        arrivalValue(expectedEta,arrivalCountdown.currentEstimate());arrivalValue(initialEta,arrivalCountdown.initialEstimate());
        int delta=arrivalCountdown.estimateDifference();
        arrivalValue(etaChange,delta==Integer.MIN_VALUE?"":delta==0?"بلا فرق":(delta>0?"تأخير ":"ابكر ")+Math.abs(delta)+" د");
        etaChange.setTextColor(delta==Integer.MIN_VALUE||delta==0?WHITE:delta>0?0xffffcf99:TEAL);
        if(!title.contentEquals(tripTitle.getText()))tripTitle.setText(title);
        if(!detail.contentEquals(tripDetail.getText()))tripDetail.setText(detail);
    }
    private void refreshLive(){
        if(live==null)return;
        weatherTitle.setText(live.weatherTitle());weatherDetail.setText(live.weatherDetail());weatherGlyph.update(live.weatherCode(),live.weatherDay());
        prayerTitle.setText(live.prayerTitle());prayerDetail.setText(live.prayerDetail());
    }
    private void refreshNavigation(){
        String n=latest.optString("navTitle","");
        navTitle.setText(n.isEmpty()?"لا توجد معلومات ملاحة":n);
        String detail=latest.optString("navDetail","");
        TurnCue.Trip trip=TurnCue.trip(n,detail);
        TurnCue cue=TurnCue.read(n,detail);
        boolean detected=latest.optBoolean("navActive",!n.isEmpty()||!detail.isEmpty());
        boolean access=latest.optBoolean("navAccess",detected);
        boolean started=false;
        if(detected||access)started=trips.observe(detected,android.os.SystemClock.elapsedRealtime());
        else trips.lost();
        boolean active=trips.active();
        TripGate.Panel panel=trips.panel(true,access,cue!=null);
        if(n.isEmpty()&&active)navTitle.setText("بانتظار تحديث الملاحة");
        if(started){
            requestSlot="";
            if(!inPip)travelPrayer.show();
        }
        if(!active)travelPrayer.hide();
        updateShortcuts(active);
        java.util.Calendar wall=java.util.Calendar.getInstance();
        arrivalCountdown.sync(active,trip,wall.get(java.util.Calendar.HOUR_OF_DAY),
            wall.get(java.util.Calendar.MINUTE),wall.get(java.util.Calendar.SECOND),android.os.SystemClock.elapsedRealtime());
        rememberArrival(active,wall.getTimeInMillis());
        renderArrival();
        if(TurnCue.arrivalOnly(detail))navDetail.setText("");
        else navDetail.setText(detail.isEmpty()?(active?"من خرائط Google":latest.optBoolean("navAccess")?"ابدأ رحلة في خرائط Google على الهاتف":"من Companion، فعل ارشادات الخرائط"):detail);
        spokenTurns.update(active,latest.optBoolean("voiceEnabled"),detected&&panel==TripGate.Panel.LIVE?cue:null);
        showCue(cue,TurnCue.following(n,detail),panel);
    }
    private void requestShortcut(String slot,java.util.function.Consumer<String> go){
        if(!phoneOnline||trips.active()||!latest.optBoolean("destProtocol")||!latest.optBoolean("navAccess"))return;
        if(!latest.optBoolean("home".equals(slot)?"hasHome":"hasWork")){
            Toast.makeText(a,"احفظ عنوان "+("home".equals(slot)?"البيت":"الشغل")+" في Companion اول مرة",Toast.LENGTH_SHORT).show();return;
        }
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-requestAt<3100&&requestAt!=0)return;
        requestAt=now;requestSlot=slot;
        go.accept(slot);shortcutNote.setText("عم ينوصل طلب الملاحة للتلفون");
    }
    private void updateShortcuts(boolean active){
        shortcuts.setVisibility(phoneOnline&&!active?View.VISIBLE:View.GONE);
        if(!phoneOnline||active)return;
        boolean supported=latest.optBoolean("destProtocol"),access=latest.optBoolean("navAccess");
        homeRoute.setEnabled(supported&&access);workRoute.setEnabled(supported&&access);
        homeRoute.setAlpha(supported&&access&&latest.optBoolean("hasHome")?1f:.55f);
        workRoute.setAlpha(supported&&access&&latest.optBoolean("hasWork")?1f:.55f);
        String note= !supported?"حدث Companion للربط":!access?"فعل ارشادات Google Maps من Companion":
            !latest.optBoolean("hasHome")||!latest.optBoolean("hasWork")?"احفظ العناوين مرة واحدة على التلفون":"الوجهات محفوظة على التلفون";
        if(!requestSlot.isEmpty()){
            switch(latest.optString("destResult")){
                case "confirm":note="اكبس على اشعار الملاحة بالتلفون";break;
                case "opened":note="انفتحت خرائط Google على التلفون";break;
                case "foreground":note="افتح Companion او اسمح باشعار الملاحة";break;
                case "no_maps":note="تعذر فتح خرائط Google على التلفون";break;
                case "active":note="في رحلة ملاحة جارية";break;
                case "missing":note="هالعنوان بعده مش محفوظ";break;
                case "access":note="فعل ارشادات الخرائط على التلفون";break;
                default:if(android.os.SystemClock.elapsedRealtime()-requestAt<6700)note="عم ينوصل طلب الملاحة للتلفون";else requestSlot="";
            }
            if(android.os.SystemClock.elapsedRealtime()-requestAt>12000)requestSlot="";
        }
        shortcutNote.setText(note);
    }
    private void showCue(TurnCue cue,TurnCue following,TripGate.Panel panel){
        boolean idle=panel==TripGate.Panel.IDLE;
        boolean liveCue=panel==TripGate.Panel.LIVE&&cue!=null;
        cuePanel.setVisibility(idle?View.GONE:View.VISIBLE);
        gauge.setVisibility(idle?View.VISIBLE:View.GONE);
        gpsSource.setVisibility(idle?View.VISIBLE:View.GONE);
        cueArrow.setVisibility(liveCue?View.VISIBLE:View.GONE);
        cueWait.setVisibility(!idle&&!liveCue?View.VISIBLE:View.GONE);
        if(!liveCue){
            updatePip(null,TurnCue.Stage.NORMAL,"",idle?"ما في رحلة نشطة":panel==TripGate.Panel.WAITING_PHONE?"انقطع الربط":panel==TripGate.Panel.WAITING_ACCESS?"الوصول للخرائط غير متاح":"بانتظار توجيه الخرائط","","");
            cueArrow.update(null,TurnCue.Stage.NORMAL,"");previousDirection=null;
            cueNext.setVisibility(View.GONE);
            if(idle){presentation.clear();return;}
            cueText.setText(panel==TripGate.Panel.WAITING_PHONE?"انقطع الربط مع الهاتف":
                panel==TripGate.Panel.WAITING_ACCESS?"الوصول للخرائط غير متاح":"بانتظار توجيه الخرائط");
            cueText.setTextSize(19*scale);
            cueDistance.setText(panel==TripGate.Panel.WAITING_PHONE?"عم نحاول نرجع الاتصال":"بيرجع السهم لما يوصل توجيه جديد");
            cueDistance.setTextSize(14*scale);cueDistance.setTextColor(TEAL);
            cueDistance.setVisibility(View.VISIBLE);
            return;
        }
        cueText.setTextSize(27*scale);cueDistance.setTextSize(25*scale);
        TurnCue.Stage stage=presentation.update(cue,android.os.SystemClock.elapsedRealtime());
        boolean forward=NavPresentation.continueFirst(cue);
        boolean now=cue.stage()==TurnCue.Stage.NOW;
        TurnCue.Direction direction=forward?TurnCue.Direction.STRAIGHT:cue.direction;
        boolean circle=direction==TurnCue.Direction.ROUNDABOUT;
        int accent=TurnArrow.accent(stage);
        cueDistance.setTextColor(accent);
        cueArrow.update(direction,stage,circle?cue.exitNumber:"");
        String pipArrival=TurnCue.trip(latest.optString("navTitle",""),latest.optString("navDetail","")).eta;
        updatePip(direction,stage,circle?cue.exitNumber:"",forward?"كمل دغري":cue.label(),cue.distance,pipArrival.isEmpty()?"":"الوصول "+pipArrival);
        if(previousDirection!=direction){
            CockpitMotion.enter(cueText,4,0);
            previousDirection=direction;
        }
        cueText.setText(forward?"كمل دغري":cue.label());
        cueDistance.setText(cue.distance.isEmpty()?"":(now?"":"بعد ")+cue.distance);
        cueDistance.setVisibility(cue.distance.isEmpty()?View.GONE:View.VISIBLE);
        cueNext.setVisibility(forward||following!=null?View.VISIBLE:View.GONE);
        if(forward)cueNext.setText("الجاي: "+cue.label());
        else if(following!=null)cueNext.setText("بعدها: "+following.label());
    }
    private static final class TurnArrow extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path route=new Path(), ghost=new Path(), tip=new Path(), stroke=new Path(), contextStroke=new Path();
        private final PathMeasure measure=new PathMeasure(), contextMeasure=new PathMeasure();
        private final float[] endGeometry=new float[6];
        private final float[] endpoint=new float[2], tangent=new float[2];
        private final RadialGradient aura=new RadialGradient(0,.03f,.72f,
            new int[]{0x203ef3df,0x083ef3df,0x003ef3df},null,Shader.TileMode.CLAMP);
        private TurnCue.Direction direction;
        private String exitNumber="";
        private final Typeface exitFace=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        private TurnCue.Stage stage=TurnCue.Stage.NORMAL;
        private long start;
        private float length,contextLength;
        static int accent(TurnCue.Stage stage){
            return stage==TurnCue.Stage.NOW?0xffff6874:stage==TurnCue.Stage.NEAR?0xffffb45e:0xff55edbe;
        }
        private final boolean still;
        TurnArrow(Context c){this(c,false);}
        TurnArrow(Context c,boolean still){super(c);this.still=still;setLayoutDirection(View.LAYOUT_DIRECTION_LTR);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void update(TurnCue.Direction d,TurnCue.Stage nextStage,String exitNumber){
            if(!this.exitNumber.equals(exitNumber)){this.exitNumber=exitNumber;invalidate();}
            if(stage!=nextStage){stage=nextStage;invalidate();}
            if(direction==d)return;
            direction=d;
            if(d!=null)build(d);
            start=android.os.SystemClock.uptimeMillis();invalidate();
        }
        private static void exitBranch(Path p,float side,boolean move){
            if(move)p.moveTo(0,.34f);
            p.lineTo(0,.10f);
            p.cubicTo(0,-.07f,.28f*side,-.10f,.40f*side,-.31f);
        }
        private void build(TurnCue.Direction d){
            route.rewind();ghost.rewind();tip.rewind();
            float x=d.horizontalSide();
            boolean arrow=true;
            switch(d){
                case LEFT: case RIGHT:
                    route.moveTo(-.25f*x,.34f);route.lineTo(-.25f*x,-.06f);
                    route.quadTo(-.25f*x,-.22f,-.08f*x,-.22f);route.lineTo(.37f*x,-.22f);break;
                case SLIGHT_LEFT: case SLIGHT_RIGHT:
                    route.moveTo(-.22f*x,.35f);route.lineTo(-.22f*x,.08f);
                    route.quadTo(-.22f*x,-.04f,-.12f*x,-.12f);route.lineTo(.29f*x,-.39f);break;
                case SHARP_LEFT: case SHARP_RIGHT:
                    route.moveTo(-.23f*x,.36f);route.lineTo(-.23f*x,-.24f);
                    route.quadTo(-.23f*x,-.36f,-.10f*x,-.27f);route.lineTo(.33f*x,.04f);break;
                case KEEP_LEFT: case KEEP_RIGHT:
                    route.moveTo(0,.35f);route.lineTo(0,.12f);
                    route.cubicTo(0,-.06f,.27f*x,-.10f,.33f*x,-.37f);
                    ghost.moveTo(0,.12f);ghost.lineTo(0,-.37f);break;
                case EXIT_LEFT: case EXIT_RIGHT:
                    route.moveTo(0,.34f);exitBranch(route,x,false);
                    ghost.moveTo(0,.10f);ghost.lineTo(0,-.37f);break;
                case EXIT:
                    exitBranch(ghost,-1,true);exitBranch(ghost,1,true);
                    route.moveTo(0,.34f);route.lineTo(0,.10f);arrow=false;break;
                case MERGE_LEFT: case MERGE_RIGHT:
                    route.moveTo(-.30f*x,.33f);route.cubicTo(-.13f*x,.22f,.09f*x,.08f,.09f*x,-.12f);
                    route.lineTo(.09f*x,-.40f);
                    ghost.moveTo(.09f*x,.33f);ghost.lineTo(.09f*x,-.40f);break;
                case MERGE:
                    ghost.moveTo(-.31f,.34f);ghost.quadTo(-.16f,.21f,0,.06f);
                    ghost.moveTo(.31f,.34f);ghost.quadTo(.16f,.21f,0,.06f);
                    route.moveTo(0,.35f);route.lineTo(0,-.39f);break;
                case ROUNDABOUT:
                    ghost.addCircle(0,-.065f,.264f,Path.Direction.CW);
                    ghost.moveTo(0,-.33f);ghost.lineTo(0,-.45f);
                    ghost.moveTo(-.264f,-.065f);ghost.quadTo(-.36f,-.065f,-.46f,-.108f);
                    ghost.moveTo(.264f,-.065f);ghost.quadTo(.36f,-.065f,.46f,-.108f);
                    route.moveTo(0,.44f);route.lineTo(0,.207f);arrow=false;break;
                case UTURN:
                    route.moveTo(-.24f,.35f);route.lineTo(-.24f,-.07f);
                    route.cubicTo(-.24f,-.46f,.24f,-.46f,.24f,-.07f);route.lineTo(.24f,.31f);break;
                case STRAIGHT:
                    route.moveTo(0,.35f);route.lineTo(0,-.37f);break;
            }
            measure.setPath(route,false);length=measure.getLength();
            contextMeasure.setPath(ghost,false);
            contextLength=0f;
            do {contextLength+=contextMeasure.getLength();} while(contextMeasure.nextContour());
            if(arrow&&length>0&&measure.getPosTan(length,endpoint,tangent)){
                float x0=endpoint[0],y0=endpoint[1],tx=tangent[0],ty=tangent[1];
                float bx=x0-tx*.17f,by=y0-ty*.17f;
                endGeometry[0]=x0;endGeometry[1]=y0;
                endGeometry[2]=bx-ty*.125f;endGeometry[3]=by+tx*.125f;
                endGeometry[4]=bx+ty*.125f;endGeometry[5]=by-tx*.125f;
                tip.moveTo(endGeometry[2],endGeometry[3]);tip.lineTo(x0,y0);tip.lineTo(endGeometry[4],endGeometry[5]);
            }
        }
        @Override protected void onDraw(Canvas c){
            if(direction==null||length<=0)return;
            float z=Math.min(getWidth(),getHeight())*.89f;
            if(z<=0)return;
            c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(z,z);
            boolean moving=!still&&CockpitMotion.enabled()&&isShown()&&hasWindowFocus()&&getWindowVisibility()==View.VISIBLE&&isAttachedToWindow();
            int color=accent(stage);
            p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setShader(aura);
            c.drawOval(-.69f,-.47f,.69f,.50f,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            if(direction==TurnCue.Direction.ROUNDABOUT){
                p.setColor(0xff29474f);p.setStrokeWidth(.126f);c.drawPath(ghost,p);
                p.setColor(0xff5a7e83);p.setStrokeWidth(.022f);c.drawCircle(0,-.065f,.324f,p);
                p.setStyle(Paint.Style.FILL);
                if(!exitNumber.isEmpty()){
                    p.setColor(color);p.setTextAlign(Paint.Align.CENTER);
                    p.setTypeface(exitFace);p.setTextSize(exitNumber.length()>2?.175f:.225f);
                    c.drawText(exitNumber,0,.012f,p);
                }else{
                    p.setColor(0xff57767c);c.drawCircle(0,-.065f,.036f,p);
                }
                p.setStyle(Paint.Style.STROKE);
            }
            if(!moving){
                p.setColor(0xff5c8790);p.setStrokeWidth(.065f);c.drawPath(ghost,p);
                p.setColor(color);p.setStrokeWidth(.090f);c.drawPath(route,p);c.drawPath(tip,p);
            }else{
                long t=(android.os.SystemClock.uptimeMillis()-start)%ManeuverMotion.CYCLE;
                float body=ManeuverMotion.body(t),head=ManeuverMotion.head(t),opacity=ManeuverMotion.opacity(t);
                // Keep a readable reference at urgent distances, without replacing the drawing animation.
                if(stage!=TurnCue.Stage.NORMAL){
                    p.setColor(color);p.setAlpha(stage==TurnCue.Stage.NOW?150:100);
                    p.setStrokeWidth(.053f);c.drawPath(route,p);c.drawPath(tip,p);
                    p.setColor(0xff4b6770);p.setStrokeWidth(.045f);c.drawPath(ghost,p);
                }
                float contextual=ManeuverMotion.context(t);
                if(contextLength>0&&contextual>0){
                    contextStroke.rewind();contextMeasure.setPath(ghost,false);
                    // Reveal each optional lane symmetrically. No side is implied for an unqualified exit.
                    do{
                        float size=contextMeasure.getLength();
                        if(size>0)contextMeasure.getSegment(0,size*contextual,contextStroke,true);
                    }while(contextMeasure.nextContour());
                    p.setColor(0xff6f939c);p.setAlpha(Math.round(175f*opacity));p.setStrokeWidth(.064f);
                    c.drawPath(contextStroke,p);
                }
                if(body>0&&opacity>0){
                    stroke.rewind();measure.getSegment(0,length*body,stroke,true);
                    p.setColor(color);p.setAlpha(Math.round(40f*opacity));p.setStrokeWidth(.155f);c.drawPath(stroke,p);
                    p.setAlpha(Math.round((stage==TurnCue.Stage.NORMAL?228:255)*opacity));
                    p.setStrokeWidth(.074f+.016f*body);c.drawPath(stroke,p);
                }
                if(!tip.isEmpty()&&head>0&&opacity>0){
                    float x0=endGeometry[0],y0=endGeometry[1];
                    p.setColor(color);p.setAlpha(Math.round(248f*opacity));p.setStrokeWidth(.090f);
                    c.drawLine(x0,y0,x0+(endGeometry[2]-x0)*head,y0+(endGeometry[3]-y0)*head,p);
                    c.drawLine(x0,y0,x0+(endGeometry[4]-x0)*head,y0+(endGeometry[5]-y0)*head,p);
                }
            }
            c.restore();
            if(moving)postInvalidateDelayed(33);
        }
        @Override public void onWindowFocusChanged(boolean hasFocus){
            super.onWindowFocusChanged(hasFocus);invalidate();
        }
    }
    private void navigation(){
        CockpitMotion.show(new AlertDialog.Builder(a).setTitle("الملاحة من Google Maps").setMessage(navTitle.getText()+"\n"+navDetail.getText()).setPositiveButton("اغلاق",null));
    }

    private void settings(Runnable setup,Runnable update,Runnable disconnect){
        String[] options={"الاقتران والاجهزة","فحص التحديثات","تشخيص الشاشة","قطع الاتصال"};
        CockpitMotion.show(new AlertDialog.Builder(a).setTitle("اعدادات المقصورة").setItems(options,(dialog,i)->{
            if(i==0)setup.run();
            if(i==1)update.run();
            if(i==2)new AlertDialog.Builder(a).setTitle("تشخيص الشاشة").setMessage(Diagnostics.report(a)).setPositiveButton("اغلاق",null).show();
            if(i==3)new AlertDialog.Builder(a).setTitle("قطع الاتصال؟").setMessage("تتوقف مزامنة بطارية الهاتف والموقع.").setNegativeButton("الغاء",null).setPositiveButton("قطع الاتصال",(d,w)->disconnect.run()).show();
        }).setNegativeButton("اغلاق",null));
    }
    boolean closeSakinah(){return sakinah.hide();}
    private void showSakinahVerse(SakinahTicker.Sample verse){
        boolean show=wideHeader&&verse!=null;
        sakinahVerse.render(show?verse:null);
        boolean wasShown=sakinahVerse.getVisibility()==View.VISIBLE;
        if(show==wasShown)return;
        LinearLayout.LayoutParams params=(LinearLayout.LayoutParams)brand.getLayoutParams();
        params.width=show?LinearLayout.LayoutParams.WRAP_CONTENT:0;
        params.weight=show?0:1;
        brand.setLayoutParams(params);
        sakinahVerse.setVisibility(show?View.VISIBLE:View.GONE);
    }
    private Intent sakinahLauncher(){
        try{return a.getPackageManager().getLaunchIntentForPackage("com.baselghanem.sakinah");}
        catch(RuntimeException unavailable){return null;}
    }
    private void apps(){
        java.util.List<SupportedApps.Entry> available=supportedApps.available();
        if(available.isEmpty()){
            CockpitMotion.show(new AlertDialog.Builder(a).setTitle("التطبيقات المدعومة")
                .setMessage("ما في تطبيق مدعوم متاح على هالشاشة هلأ.").setPositiveButton("اغلاق",null));
            return;
        }
        String[] labels=new String[available.size()];
        for(int i=0;i<labels.length;i++)labels[i]=available.get(i).title;
        CockpitMotion.show(new AlertDialog.Builder(a).setTitle("التطبيقات المدعومة")
            .setItems(labels,(dialog,i)->available.get(i).launch.run()).setNegativeButton("اغلاق",null));
    }
    private long lastVolumeNotice=-5000;
    private void volumeNotice(String message){
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-lastVolumeNotice<3000)return;
        lastVolumeNotice=now;
        Toast.makeText(a,message,Toast.LENGTH_SHORT).show();
    }
    private void volume(int direction){
        AudioManager am=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
        if(am==null)return;
        final int stream=AudioManager.STREAM_MUSIC;
        try{
            if(am.isVolumeFixed()){
                volumeNotice("الشاشة بتتحكم بالصوت من كبساتها الجانبية");
                return;
            }
            final int before=am.getStreamVolume(stream);
            final int min=android.os.Build.VERSION.SDK_INT>=28?am.getStreamMinVolume(stream):0;
            final int max=am.getStreamMaxVolume(stream);
            am.adjustStreamVolume(stream,direction,AudioManager.FLAG_SHOW_UI);
            if((direction==AudioManager.ADJUST_RAISE&&before<max)||(direction==AudioManager.ADJUST_LOWER&&before>min)){
                root.postDelayed(()->{
                    if(!root.isAttachedToWindow())return;
                    try{
                        if(am.getStreamVolume(stream)==before)
                            volumeNotice("صوت اندرويد ما تغير. جرب كبسات الشاشة الجانبية");
                    }catch(RuntimeException ignored){}
                },350);
            }
        }catch(RuntimeException ex){volumeNotice("تعذر تعديل صوت الوسائط");}
    }

    private static final class BatteryGlyph extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private int level=-1;private boolean charging;
        BatteryGlyph(Context c){super(c);}
        void update(int n,boolean c){
            level=n>=0&&n<=100?n:-1;charging=c&&level>=0;
            setContentDescription(level<0?"بطارية الهاتف غير متاحة":"بطارية الهاتف "+level+" بالمئة"+(charging?"، قيد الشحن":""));
            invalidate();
        }
        protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/30f,getHeight()/22f);
            p.setColor(MUTED);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawRoundRect(1.2f,4,26,18,3,3,p);
            p.setStyle(Paint.Style.FILL);c.drawRoundRect(27,8,29.2f,14,1,1,p);
            if(level>=0){p.setColor(level<=20?0xffffd298:TEAL);c.drawRoundRect(3.4f,6.2f,3.4f+20.2f*level/100f,15.8f,1,1,p);}
            if(charging){p.setColor(INK);p.setStrokeWidth(2);c.drawLine(15,6,12,11,p);c.drawLine(12,11,16,11,p);c.drawLine(16,11,13,16,p);}
            c.restore();
        }
    }
    private static final class WeatherGlyph extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private int code=-1,day=-1;
        WeatherGlyph(Context c){super(c);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void update(int c,int d){if(code!=c||day!=d){code=c;day=d;invalidate();}}
        protected void onDraw(Canvas c){
            c.save();float z=Math.min(getWidth(),getHeight())/48f;c.translate(getWidth()/2f,getHeight()/2f);c.scale(z,z);
            p.setStyle(Paint.Style.FILL);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);
            if(code<0){p.setColor(MUTED);c.drawLine(-7,0,7,0,p);c.restore();return;}
            if(code<=2){
                float x=code==0?0:-7,y=code==0?0:-6;
                if(day==0){p.setColor(0xffb8d8ff);c.drawCircle(x,y,9,p);p.setColor(0xff152d30);c.drawCircle(x+4,y-4,8,p);}
                else if(day==1){p.setColor(0xffffd47a);c.drawCircle(x,y,7,p);
                    for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(x+(float)Math.cos(a)*10,y+(float)Math.sin(a)*10,x+(float)Math.cos(a)*13,y+(float)Math.sin(a)*13,p);}
                }else{p.setColor(0xffd2e4ed);c.drawCircle(x,y,7,p);}
            }
            if(code>0){
                p.setColor(0xffcfdee8);c.drawCircle(-8,3,6,p);c.drawCircle(0,0,8,p);c.drawCircle(8,3,6,p);c.drawRoundRect(-13,3,13,10,5,5,p);
                if(code==45||code==48){p.setColor(MUTED);c.drawLine(-12,14,12,14,p);c.drawLine(-8,18,8,18,p);}
                else if((code>=71&&code<=77)||code==85||code==86){p.setColor(WHITE);for(int x=-8;x<=8;x+=8){c.drawLine(x-2,16,x+2,16,p);c.drawLine(x,14,x,18,p);}}
                else if(code>=95){p.setColor(0xffffd47a);Path b=new Path();b.moveTo(2,10);b.lineTo(-4,17);b.lineTo(1,17);b.lineTo(-2,23);b.lineTo(7,14);b.lineTo(3,14);b.close();c.drawPath(b,p);}
                else if(code>=51){p.setColor(0xff6bcafa);for(int x=-8;x<=8;x+=8)c.drawLine(x,14,x-2,code<61?17:20,p);}
            }
            c.restore();
        }
    }

    private int dp(float x){return Math.round(x*scale*a.getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout card(int light,int dark){
        LinearLayout l=column();l.setPadding(dp(13),dp(8),dp(13),dp(8));l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBackground(panel(20,light,dark,0xff365358));return l;
    }
    private GradientDrawable panel(int radius,int light,int dark,int stroke){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{light,dark});
        g.setCornerRadius(dp(radius));g.setStroke(dp(1),0xff294247);return g;
    }
    private TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(a);t.setText(s);t.setTextColor(color);t.setTextSize(size*scale);
        t.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        t.setTypeface(arabic,bold?Typeface.BOLD:Typeface.NORMAL);t.setIncludeFontPadding(true);
        t.setPadding(0,dp(1),0,dp(1));return t;
    }
    private TextView button(String s,Runnable click,boolean main){
        TextView t=text(s,16,main?0xffd8fffc:WHITE,true);t.setGravity(Gravity.CENTER);
        GradientDrawable bg=panel(13,main?0xff156563:0xff1a3336,main?0xff103737:0xff101f23,main?0xff5bddcf:0xff3c565a);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4270f6e8),bg,null));
        t.setOnClickListener(v->{CockpitMotion.press(t);click.run();});t.setFocusable(true);
        t.setOnFocusChangeListener((v,f)->t.setTextColor(f?TEAL:main?0xffd8fffc:WHITE));return t;
    }
    private void railAction(LinearLayout l,boolean vertical,String icon,String label,boolean selected,Runnable click){
        TextView b=button(icon+"\n"+label,click,selected);b.setTextSize(13*scale);b.setContentDescription(label);
        LinearLayout.LayoutParams p=vertical?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(0,-1,1);
        p.setMargins(dp(2),dp(3),dp(2),dp(3));l.addView(b,p);
    }
    private void action(LinearLayout row,String label,Runnable click,boolean main){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);
        p.leftMargin=dp(3);p.rightMargin=dp(3);
        row.addView(button(label,click,main),p);
    }
    private void cardAction(LinearLayout l,String label,Runnable click,int height,boolean main){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height);p.topMargin=dp(10);l.addView(button(label,click,main),p);
    }

    private static final class CompactSpeedometer extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds=new RectF();
        private static final Typeface NUMBERS=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        private SpeedHold.Reading reading=new SpeedHold().at(0);
        CompactSpeedometer(Context context){super(context);setContentDescription(reading.description());}
        void update(SpeedHold.Reading next){
            if(reading.state==next.state&&Double.compare(reading.value,next.value)==0)return;
            reading=next;setContentDescription(reading.description());invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            float h=getHeight(),w=getWidth(),r=Math.min(w*.36f,h*.45f),x=w*.5f,y=h*.52f;
            if(r<=1)return;
            bounds.set(x-r,y-r,x+r,y+r);
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xff345158);paint.setStrokeWidth(r*.075f);
            canvas.drawArc(bounds,145,250,false,paint);
            if(reading.state==SpeedHold.State.LIVE&&reading.value>0){
                paint.setColor(TEAL);
                canvas.drawArc(bounds,145,(float)Math.min(reading.value/160d,1d)*250,false,paint);
            }
            paint.setStrokeWidth(r*.033f);
            for(int t=0;t<=10;t++){
                double theta=Math.toRadians(145+t*25);
                float xx=(float)Math.cos(theta), yy=(float)Math.sin(theta);
                paint.setColor(t%5==0?0xff81b4b6:0xff527379);
                canvas.drawLine(x+xx*r*.78f,y+yy*r*.78f,x+xx*r*.88f,y+yy*r*.88f,paint);
            }
            paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(NUMBERS);
            paint.setTextSize(r*(reading.state==SpeedHold.State.UNKNOWN?.38f:.80f));
            paint.setColor(reading.state==SpeedHold.State.LAST?0xffffb45e:WHITE);
            canvas.drawText(reading.valueText(),x,y+r*.18f,paint);
            paint.setTextSize(r*(reading.state==SpeedHold.State.LAST?.25f:.31f));paint.setColor(MUTED);
            canvas.drawText(reading.unitText(),x,y+r*.57f,paint);
        }
    }

    private static final class Gauge extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval=new RectF();
        private final Typeface numberTypeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        private final float[] left={0,.60f,.15f,.55f,.22f,.58f,.32f,.51f,.45f,.60f,.49f,.58f,.62f,.65f,0,.72f};
        private final float[] right={.44f,.65f,.54f,.59f,.66f,.55f,.74f,.57f,.84f,.49f,.92f,.54f,1,.50f,1,.74f,.44f,.74f};
        private final float[] road={0,1,.46f,.66f,.54f,.66f,1,1};
        private final float[] car={-1,.70f,-.88f,.15f,-.62f,-.03f,-.44f,-.32f,.44f,-.32f,.62f,-.03f,.88f,.15f,1,.70f,.86f,.93f,-.86f,.93f};
        private final float[] windshield={-.60f,.05f,-.42f,-.23f,.42f,-.23f,.60f,.05f};
        private final Path polygon=new Path();
        private Shader sky,horizon;
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            super.onSizeChanged(w,h,oldW,oldH);
            sky=h>0?new LinearGradient(0,0,0,h,new int[]{0xff102329,0xff0c1920,0xff34434c,0xff101b20,0xff061014},new float[]{0,.34f,.56f,.67f,1},Shader.TileMode.CLAMP):null;
            horizon=w>0&&h>0?new RadialGradient(w*.51f,h*.61f,w*.53f,new int[]{0x987ab4a5,0x406c9d91,0x006c9d91},null,Shader.TileMode.CLAMP):null;
        }
        private double speed=Double.NaN;
        private SpeedHold.Reading reading=new SpeedHold().at(0);
        private float displayedArc,arcStart,arcTarget;
        private long arcAt;
        Gauge(Context c){super(c);setContentDescription("سرعة الهاتف غير متاحة");}
        void update(SpeedHold.Reading next){
            if(reading.state==next.state&&Double.compare(reading.value,next.value)==0)return;
            reading=next;speed=next.state==SpeedHold.State.LIVE?next.value:Double.NaN;
            arcStart=displayedArc;
            arcTarget=Double.isNaN(speed)?0:(float)Math.min(speed/160d,1d)*260;
            arcAt=android.os.SystemClock.uptimeMillis();
            if(Double.isNaN(speed)||speed==0)displayedArc=arcTarget;
            setContentDescription(reading.description());
            invalidate();
        }
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight();if(w<1||h<1)return;
            float cx=w*.50f,cy=h*.39f,r=Math.min(w*.39f,h*.33f);
            p.setStyle(Paint.Style.FILL);
            p.setShader(sky);
            c.drawRoundRect(0,0,w,h,24,24,p);
            if(horizon!=null){p.setShader(horizon);c.drawRoundRect(0,0,w,h,24,24,p);}
            p.setShader(null);
            poly(c,w,h,left,0xff13252a);
            poly(c,w,h,right,0xff152c31);
            poly(c,w,h,road,0xff172d34);
            stroke(c,0,h,w*.46f,h*.66f,0xff2baead,2);stroke(c,w,h,w*.54f,h*.66f,0xff2baead,2);
            for(int i=0;i<5;i++){
                float z=i/5f, q=(i+.32f)/5f;
                stroke(c,cx,h*(.68f+.32f*z*z),cx,h*(.68f+.32f*q*q),0xff6cadac,2);
            }

            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
            oval.set(cx-r,cy-r,cx+r,cy+r);
            p.setStrokeWidth(r*.10f);p.setColor(0xff254b52);c.drawArc(oval,140,260,false,p);
            p.setStrokeWidth(r*.022f);p.setColor(0xff73baba);c.drawArc(oval,142,256,false,p);
            for(int i=0;i<=26;i++){
                double ang=Math.toRadians(140+i*10);
                float s=(float)Math.sin(ang),co=(float)Math.cos(ang);
                stroke(c,cx+co*r*.82f,cy+s*r*.82f,cx+co*r*.91f,cy+s*r*.91f,(i%5==0?0xff8dcecd:0xff426269),i%5==0?2:1);
            }
            if(!Double.isNaN(speed)&&speed>0){
                float fraction=Math.min(1f,(android.os.SystemClock.uptimeMillis()-arcAt)/210f);
                boolean animated=CockpitMotion.enabled()&&isShown()&&getWindowVisibility()==View.VISIBLE;
                displayedArc=animated?arcStart+(arcTarget-arcStart)*fraction*(2-fraction):arcTarget;
                float sweep=displayedArc;
                if(animated&&fraction<1f)postInvalidateDelayed(33);
                p.setStrokeWidth(r*.11f);p.setColor(0xff15645f);c.drawArc(oval,140,sweep,false,p);
                p.setStrokeWidth(r*.060f);p.setColor(TEAL);c.drawArc(oval,140,sweep,false,p);
            }
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setColor(WHITE);
            p.setTypeface(numberTypeface);p.setTextSize(r*(reading.state==SpeedHold.State.UNKNOWN?.34f:.70f));
            p.setColor(reading.state==SpeedHold.State.LAST?0xffffb45e:WHITE);
            c.drawText(reading.valueText(),cx,cy+r*.16f,p);
            p.setColor(MUTED);p.setTextSize(r*.18f);c.drawText(reading.unitText(),cx,cy+r*.43f,p);
            c.save();c.translate(cx,h*.78f);float k=Math.min(w*.105f,h*.13f);c.scale(k,k);
            poly(c,1,1,car,0xff23474f);
            poly(c,1,1,windshield,0xff0a171e);
            stroke(c,-.74f,.48f,.74f,.48f,0xfffb6e72,.065f);
            stroke(c,-.63f,.83f,.63f,.83f,0xff68f5e6,.023f);
            c.restore();
        }
        private void poly(Canvas c,float w,float h,float[] xy,int color){
            polygon.rewind();polygon.moveTo(xy[0]*w,xy[1]*h);
            for(int i=2;i<xy.length;i+=2)polygon.lineTo(xy[i]*w,xy[i+1]*h);
            polygon.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(polygon,p);
        }
        private void stroke(Canvas c,float x,float y,float x2,float y2,int color,float size){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(size);p.setColor(color);c.drawLine(x,y,x2,y2,p);
        }
    }
}