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
    private final boolean preview;
    private final Runnable previewHome,previewNav;
    private java.util.List<NewsArticle> previewHeadlines=java.util.Collections.emptyList();
    private final LinearLayout root;
    private final FrameLayout shell;
    private final SakinahPanel sakinah;
    private final SakinahTicker sakinahVerse;
    private final TextView brand,tripVoiceButton;
    private boolean previewTripMuted;
    private Runnable tripVoiceChanged=()->{};
    private final JordanNews news;
    private final JordanNewsTicker headlines;
    private final NewsArticleDialog newsArticle;
    private final View navigationSurface;
    private final LinearLayout newsBar,verseBar;
    private final TextView tickerSource;
    private final FrameLayout headerContent;
    private boolean sakinahPlaying;
    private final LinearLayout pipCard;
    private final TurnArrow pipArrow;
    private final TextView pipTitle,pipDistance,pipEta;
    private boolean inPip;
    private int shownUTurnSide;
    private final Typeface arabic;
    private final float scale;
    private final int turnTextSize;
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
    private final SpeedCounterView cueSpeedometer;
    private TurnCue.Direction previousDirection;
    private TextView clock,date,battery,tripTitle,tripDetail,weatherTitle,weatherDetail,prayerTitle,prayerDetail,navTitle,navDetail;
    private final TextView expectedEta,initialEta,etaChange,encouragement,prayerTime;
    private final View etaChangeCell;
    private final PrayerBackdrop prayerBackdrop;
    private final CockpitTileCycle tileCycle=new CockpitTileCycle();
    private final CockpitFlipTile clockTile,weatherTile,prayerTile;
    private final TextView clockBack,weatherBack,prayerBack,prayerBackDetail;
    private final SimpleDateFormat fullDateFmt=new SimpleDateFormat("dd / MM / yyyy",Locale.US);

    private long encouragementSlot=Long.MIN_VALUE;
    private final DriveJokeFeed jokeFeed;
    private BatteryGlyph batteryGlyph;
    private WeatherGlyph weatherGlyph;
    private DriveLiveContext live;
    private JSONObject latest=new JSONObject();
    private final TripGate trips=new TripGate();
    private final TripVoiceGate tripVoice=new TripVoiceGate();
    private final NavPresentation presentation=new NavPresentation();
    private final TravelPrayer travelPrayer;
    private final SpokenTurns spokenTurns;
    private final SupportedApps supportedApps=new SupportedApps();
    private final LinearLayout shortcuts;
    private final TextView homeRoute,workRoute,favoriteRoute,shortcutNote;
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

    DriveDashboard(Activity a,Runnable setup,Runnable maps,java.util.function.Consumer<String> go){
        this(a,setup,go,null,null);
    }

    DriveDashboard(Activity a,Runnable setup,java.util.function.Consumer<String> go,Runnable previewHome,Runnable previewNav){
        this.a=a;this.previewHome=previewHome;this.previewNav=previewNav;
        preview=previewHome!=null;spokenTurns=new SpokenTurns(a);
        jokeFeed=preview?null:new DriveJokeFeed(a);
        arrivalStore=preview?null:a.getSharedPreferences("local_trip_estimate",Context.MODE_PRIVATE);
        int w=preview?VehiclePreviewFrames.WIDTH_DP:a.getResources().getConfiguration().screenWidthDp;
        int h=preview?VehiclePreviewFrames.HEIGHT_DP:a.getResources().getConfiguration().screenHeightDp;
        boolean wide=w>=700 && w>h;
        turnTextSize=wide&&h<430?31:37;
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
        headerContent=new FrameLayout(a);
        header.addView(headerContent,new LinearLayout.LayoutParams(0,dp(46),1));
        brand=text("BASEL  /  DRIVE OS",20,WHITE,true);
        brand.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);brand.setLetterSpacing(.10f);
        headerContent.addView(brand,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout tickerBar=row();tickerBar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        tickerBar.setPadding(0,0,dp(7),0);
        newsBar=row();verseBar=row();
        FrameLayout tickerViewport=new FrameLayout(a);
        tickerBar.addView(tickerViewport,new LinearLayout.LayoutParams(0,-1,1));
        newsArticle=new NewsArticleDialog(a,arabic,this::canReadNews,trips::active,
            ()->navigationSurface(),this::articleNavigationStatus);
        headlines=new JordanNewsTicker(a,arabic,this::openNewsArticle);
        headlines.setPadding(dp(6),0,dp(8),0);
        newsBar.addView(headlines,new LinearLayout.LayoutParams(-1,-1));
        sakinahVerse=new SakinahTicker(a,arabic);
        sakinahVerse.setPadding(dp(6),0,dp(8),0);
        verseBar.addView(sakinahVerse,new LinearLayout.LayoutParams(-1,-1));
        tickerViewport.addView(newsBar,new FrameLayout.LayoutParams(-1,-1));
        tickerViewport.addView(verseBar,new FrameLayout.LayoutParams(-1,-1));
        tickerSource=text("",13,TEAL,true);
        tickerSource.setGravity(Gravity.CENTER);tickerSource.setPadding(dp(8),0,dp(8),0);
        tickerSource.setBackground(panel(8,0xff163938,0xff102725,0xff2e4b4c));
        tickerBar.addView(tickerSource,new LinearLayout.LayoutParams(-2,dp(30)));
        tickerSource.setVisibility(View.GONE);newsBar.setVisibility(View.GONE);verseBar.setVisibility(View.GONE);
        headerContent.addView(tickerBar,new FrameLayout.LayoutParams(-1,-1));
        sakinah=new SakinahPanel(a,shell,root,this::showSakinahVerse);
        news=preview?null:new JordanNews(a,this::refreshHeader);
        LinearLayout batteryChip=row();
        batteryChip.setBackground(panel(8,0xff163232,0xff0a1a1b,0xff2e4b4c));
        batteryChip.setPadding(dp(8),0,dp(8),0);
        batteryGlyph=new BatteryGlyph(a);
        batteryChip.addView(batteryGlyph,new LinearLayout.LayoutParams(dp(26),dp(20)));
        battery=text("—%",14,WHITE,true);battery.setTextDirection(View.TEXT_DIRECTION_LTR);battery.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-1);bp.leftMargin=dp(6);batteryChip.addView(battery,bp);
        LinearLayout.LayoutParams chip=new LinearLayout.LayoutParams(-2,dp(34));chip.leftMargin=dp(7);header.addView(batteryChip,chip);
        tripVoiceButton=text("",w<455?12:14,WHITE,true);
        tripVoiceButton.setGravity(Gravity.CENTER);
        tripVoiceButton.setPadding(dp(9),0,dp(9),0);
        tripVoiceButton.setFocusable(true);
        tripVoiceButton.setOnClickListener(v->setTripVoiceMuted(!tripVoiceMuted()));
        LinearLayout.LayoutParams voiceSlot=new LinearLayout.LayoutParams(-2,dp(46));
        voiceSlot.leftMargin=dp(7);header.addView(tripVoiceButton,voiceSlot);
        renderTripVoiceButton();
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
        railAction(rail,wide,"⌂","الرئيسية",true,()->{if(preview)this.previewHome.run();else if(!wide)((ScrollView)body.getParent()).smoothScrollTo(0,0);else body.requestFocus();});
        railAction(rail,wide,"⌖","خرائط",false,this::navigation);
        railAction(rail,wide,"▦","التطبيقات",false,this::apps);
        railAction(rail,wide,"⚙","الاعدادات",false,setup);

        LinearLayout scenic=column();
        LinearLayout.LayoutParams scene=wide?new LinearLayout.LayoutParams(0,-1,1.23f):new LinearLayout.LayoutParams(-1,dp(332));
        if(wide)scene.leftMargin=dp(12);else scene.topMargin=dp(12);body.addView(scenic,scene);
        FrameLayout visual=new FrameLayout(a);navigationSurface=visual;
        gauge=new Gauge(a);
        visual.addView(gauge,new FrameLayout.LayoutParams(-1,-1));
        gpsSource=text("GPS  •  من الهاتف",12,0xffdcf5f4,true);
        gpsSource.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams sy=new FrameLayout.LayoutParams(-1,dp(31),Gravity.BOTTOM);visual.addView(gpsSource,sy);
        cuePanel=new FrameLayout(a);cuePanel.setBackground(panel(20,0xff103337,0xff071a20,0xff39736e));
        LinearLayout cueStack=column();cueStack.setGravity(Gravity.CENTER);cueStack.setPadding(dp(8),dp(10),dp(8),dp(12));
        cuePanel.addView(cueStack,new FrameLayout.LayoutParams(-1,-1));
        cueText=text("",wide&&h<430?31:37,WHITE,true);
        cueText.setIncludeFontPadding(false);cueText.setGravity(Gravity.CENTER);
        cueText.setMaxLines(2);cueText.setEllipsize(android.text.TextUtils.TruncateAt.END);cueStack.addView(cueText);
        cueDistance=text("",25,TEAL,true);cueDistance.setGravity(Gravity.CENTER);cueDistance.setMaxLines(1);cueStack.addView(cueDistance);
        cueArrow=new TurnArrow(a);cueStack.addView(cueArrow,new LinearLayout.LayoutParams(-1,0,1));
        cueWait=text("◌",45,TEAL,true);cueWait.setGravity(Gravity.CENTER);cueWait.setVisibility(View.GONE);
        cueWait.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        cueStack.addView(cueWait,new LinearLayout.LayoutParams(-1,0,1));
        cueSpeedometer=new SpeedCounterView(a);
        cueStack.addView(cueSpeedometer,new LinearLayout.LayoutParams(-1,dp(wide&&h<430?62:78)));
        cueNext=text("",14,0xffc3dfdf,true);cueNext.setGravity(Gravity.CENTER);cueNext.setMaxLines(1);
        cueNext.setEllipsize(android.text.TextUtils.TruncateAt.END);cueNext.setVisibility(View.GONE);cueStack.addView(cueNext);
        visual.addView(cuePanel,new FrameLayout.LayoutParams(-1,-1));cuePanel.setVisibility(View.GONE);
        scenic.addView(visual,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout center=column();
        LinearLayout.LayoutParams cp=wide?new LinearLayout.LayoutParams(0,-1,1.35f):new LinearLayout.LayoutParams(-1,-2);
        if(wide)cp.leftMargin=dp(12);else cp.topMargin=dp(12);body.addView(center,cp);
        LinearLayout hero=card(0xff282843,0xff111522);
        hero.setBackground(panel(20,0xff282843,0xff111522,0xff494866));
        hero.setGravity(Gravity.TOP);
        navTitle=text("لا توجد رحلة نشطة",wide&&h<430?25:33,WHITE,true);
        navTitle.setIncludeFontPadding(false);navTitle.setMaxLines(2);
        navTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);hero.addView(navTitle);
        navDetail=text("ابدأ الرحلة على Google Maps",16,MUTED,false);
        navDetail.setMaxLines(2);navDetail.setEllipsize(android.text.TextUtils.TruncateAt.END);hero.addView(navDetail);
        hero.setOnClickListener(v->navigation());
        shortcuts=column();shortcuts.setGravity(Gravity.CENTER_VERTICAL);shortcuts.setVisibility(View.GONE);
        LinearLayout places=row();places.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        homeRoute=button("⌂  البيت",()->requestShortcut("home",go),true);
        workRoute=button("▤  الشغل",()->requestShortcut("work",go),false);
        LinearLayout.LayoutParams leftPlace=new LinearLayout.LayoutParams(0,dp(42),1);leftPlace.leftMargin=dp(6);
        places.addView(homeRoute,leftPlace);places.addView(workRoute,new LinearLayout.LayoutParams(0,dp(42),1));
        favoriteRoute=button("★  المفضلة",()->{
            if(!phoneOnline||trips.active()||!latest.optBoolean("navAccess"))return;
            java.util.List<FavoritePlaces> items=FavoritePlaces.read(latest.optJSONArray("favorites"),false);
            if(items.isEmpty())return;
            String[] labels=new String[items.size()];for(int i=0;i<labels.length;i++)labels[i]=items.get(i).display();
            new AlertDialog.Builder(a).setTitle("الاماكن المفضلة").setItems(labels,(d,i)->requestShortcut(items.get(i).id,go))
                .setNegativeButton("الغاء",null).show();
        },false);
        places.addView(favoriteRoute,new LinearLayout.LayoutParams(0,dp(42),1));
        shortcuts.addView(places,new LinearLayout.LayoutParams(-1,-2));
        shortcutNote=text("",12,MUTED,false);shortcutNote.setMaxLines(2);shortcuts.addView(shortcutNote);
        hero.addView(shortcuts,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams encouragementSpace=new LinearLayout.LayoutParams(-1,-2);
        encouragementSpace.topMargin=dp(6);
        encouragement=text("",22,0xffd2f7ef,true);
        encouragement.setIncludeFontPadding(false);encouragement.setMaxLines(2);
        encouragement.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hero.addView(encouragement,encouragementSpace);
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
        TextView radio=button("راديو FM",()->{if(preview)previewNotice();else fm.open();},false);
        radio.setContentDescription("راديو السيارة FM، كبسة مطولة لتغيير التطبيق");
        radio.setOnLongClickListener(v->{if(preview)previewNotice();else fm.change();return true;});
        LinearLayout.LayoutParams radioSize=new LinearLayout.LayoutParams(0,-1,1);
        radioSize.leftMargin=dp(3);radioSize.rightMargin=dp(3);
        quick.addView(radio,radioSize);
        LinearLayout location=card(0xff33271b,0xff171713);
        location.setBackground(panel(20,0xff33271b,0xff171713,0xff725839));
        location.setPadding(dp(10),dp(6),dp(10),dp(6));
        LinearLayout countdownRow=row();countdownRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView arrivalLabel=arrivalLine("باقي للوصول",18,0xfff0cc98,true);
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
        etaChangeCell=(View)etaChange.getParent();
        etaChangeCell.setVisibility(View.GONE);
        tripDetail=arrivalLine("ابدأ رحلة على الهاتف",13,MUTED,false);
        LinearLayout.LayoutParams noteSpace=new LinearLayout.LayoutParams(-1,-2);noteSpace.topMargin=dp(3);
        location.addView(tripDetail,noteSpace);
        LinearLayout.LayoutParams loc=wide?new LinearLayout.LayoutParams(-1,0,1.12f):new LinearLayout.LayoutParams(-1,-2);
        loc.topMargin=dp(8);center.addView(location,loc);

        LinearLayout right=column();
        LinearLayout.LayoutParams rp=wide?new LinearLayout.LayoutParams(0,-1,.94f):new LinearLayout.LayoutParams(-1,-2);
        if(wide)rp.leftMargin=dp(12);else rp.topMargin=dp(12);body.addView(right,rp);
        LinearLayout time=premiumTile(0xff282117,0xff131417,0xff705a37);
        time.setGravity(Gravity.CENTER);
        clock=glanceLine("--:--:--",52,0xffffdfaa,true,Gravity.CENTER);
        clock.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));clock.setTextDirection(View.TEXT_DIRECTION_LTR);
        fitLine(clock,30,52);
        addLine(time,clock);
        date=glanceLine("",21,0xffe1c8a7,true,Gravity.CENTER);fitLine(date,15,21);addLine(time,date);
        LinearLayout calendarFace=premiumTile(0xff2e271e,0xff131417,0xff705a37);
        clockBack=tileValue(calendarFace,"التاريخ الميلادي",0xffffdfaa,31);
        clockBack.setTextDirection(View.TEXT_DIRECTION_LTR);
        clockTile=new CockpitFlipTile(a,time,calendarFace);clockTile.fillFront(wide);
        right.addView(clockTile,wide?new LinearLayout.LayoutParams(-1,0,1.04f):new LinearLayout.LayoutParams(-1,-2));

        LinearLayout weather=premiumTile(0xff12302c,0xff101a1c,0xff3d665b);
        LinearLayout weatherRow=row();
        weatherGlyph=new WeatherGlyph(a);weatherRow.addView(weatherGlyph,new LinearLayout.LayoutParams(dp(51),dp(51)));
        weatherTitle=glanceLine("الطقس",28,WHITE,true,Gravity.CENTER);fitLine(weatherTitle,17,28);
        weatherRow.addView(weatherTitle,new LinearLayout.LayoutParams(0,-2,1));weather.addView(weatherRow);
        weatherDetail=glanceLine("جاري التحقق",17,0xffd1efe8,true,Gravity.CENTER);fitLine(weatherDetail,12,17);addLine(weather,weatherDetail);
        LinearLayout.LayoutParams wp=wide?new LinearLayout.LayoutParams(-1,0,.77f):new LinearLayout.LayoutParams(-1,-2);wp.topMargin=dp(8);
        LinearLayout weatherFace=premiumTile(0xff173631,0xff101a1c,0xff3d665b);
        weatherBack=tileValue(weatherFace,"درجة الحرارة المحسوسة",0xffb3eee0,30);
        weatherTile=new CockpitFlipTile(a,weather,weatherFace);weatherTile.fillFront(wide);
        right.addView(weatherTile,wp);

        FrameLayout prayerCard=new FrameLayout(a);
        prayerBackdrop=new PrayerBackdrop(a);
        prayerCard.addView(prayerBackdrop,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout prayer=column();prayer.setGravity(Gravity.CENTER_VERTICAL);
        prayer.setPadding(dp(13),dp(7),dp(13),dp(7));
        addLine(prayer,glanceLine("الصلاة القادمة",15,0xffe4eff3,true,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        LinearLayout prayerMain=row();prayerMain.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        prayerTitle=glanceLine("—",28,WHITE,true,Gravity.RIGHT|Gravity.CENTER_VERTICAL);fitLine(prayerTitle,18,28);
        prayerMain.addView(prayerTitle,new LinearLayout.LayoutParams(0,-2,1));
        prayerTime=glanceLine("",27,WHITE,true,Gravity.LEFT|Gravity.CENTER_VERTICAL);fitLine(prayerTime,17,27);
        prayerTime.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        prayerTime.setTextDirection(View.TEXT_DIRECTION_LTR);
        prayerMain.addView(prayerTime,new LinearLayout.LayoutParams(0,-2,1));
        prayer.addView(prayerMain,new LinearLayout.LayoutParams(-1,-2));
        prayerDetail=glanceLine("جاري التحقق",16,0xffe0e9ef,true,Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        fitLine(prayerDetail,12,16);addLine(prayer,prayerDetail);
        prayerCard.addView(prayer,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout.LayoutParams pp=wide?new LinearLayout.LayoutParams(-1,0,1.05f):new LinearLayout.LayoutParams(-1,dp(116));
        pp.topMargin=dp(8);
        LinearLayout prayerFace=premiumTile(0xff322234,0xff19131e,0xff74566e);
        prayerBack=tileValue(prayerFace,"باقي للصلاة",0xfff5d6ec,27);
        prayerBackDetail=glanceLine("",14,0xffd5bcd1,true,Gravity.CENTER);
        fitLine(prayerBackDetail,11,14);addLine(prayerFace,prayerBackDetail);
        prayerTile=new CockpitFlipTile(a,prayerCard,prayerFace);prayerTile.fillFront(true);
        right.addView(prayerTile,pp);
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){
                CockpitMotion.enter(header,5,0);
                CockpitMotion.enter(rail,5,25);
                CockpitMotion.enter(scenic,7,40);
                CockpitMotion.enter(center,7,65);
                CockpitMotion.enter(right,7,90);
            }
            public void onViewDetachedFromWindow(View v){
                CockpitMotion.reset(header,rail,scenic,center,right);resetTileFaces();travelPrayer.hide();
            }
        });
        if(!preview){
            live=new DriveLiveContext(a,this::refreshLive);
            live.start();refreshLive();news.start();
        }
        tick.run();
    }

    private final Runnable tick=new Runnable(){public void run(){
        if(a.isFinishing())return;
        Date now=new Date();clock.setText(clockFmt.format(now));date.setText(dateFmt.format(now));clockBack.setText(fullDateFmt.format(now));
        renderSpeed();
        refreshTileFaces();
        java.util.Calendar cal=java.util.Calendar.getInstance();cal.setTime(now);
        updateEncouragement(cal.get(java.util.Calendar.DAY_OF_YEAR),cal.get(java.util.Calendar.HOUR_OF_DAY),cal.get(java.util.Calendar.MINUTE),cal.get(java.util.Calendar.SECOND));
        if(phoneOnline)renderArrival();
        root.postDelayed(this,1000-System.currentTimeMillis()%1000);
    }};
    View view(){return shell;}
    boolean canEnterNavigationPip(){return trips.active()&&!inPip&&shell.isAttachedToWindow()&&shell.isShown();}
    boolean inNavigationPip(){return inPip;}
    void navigationPip(boolean active){
        inPip=active;
        if(active)resetTileFaces();
        if(active){newsArticle.close();travelPrayer.hide();sakinah.hide();shell.bringChildToFront(pipCard);}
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
        pipArrow.update(direction,stage,exit,shownUTurnSide);
        pipArrow.setVisibility(direction==null?View.GONE:View.VISIBLE);
        pipTitle.setText(title);pipDistance.setText(distance);pipDistance.setTextColor(TurnArrow.accent(stage));
        pipDistance.setVisibility(distance.isEmpty()?View.GONE:View.VISIBLE);
        pipEta.setText(eta);pipEta.setVisibility(eta.isEmpty()?View.GONE:View.VISIBLE);
    }
    void closeNewsArticle(){newsArticle.close();}
    void clearTrip(){trips.clear();tripVoice.clear();presentation.clear();spokenTurns.clear();speedHold.clear();newsArticle.check();arrivalCountdown.clear();arrivalLogged=false;renderSpeed();}
    boolean tripVoiceMuted(){return preview?previewTripMuted:spokenTurns.tripVoiceMuted();}
    void onTripVoiceChanged(Runnable changed){tripVoiceChanged=changed;}
    void setTripVoiceMuted(boolean muted){
        if(tripVoiceMuted()==muted)return;
        if(preview)previewTripMuted=muted;else spokenTurns.setTripVoiceMuted(muted);
        renderTripVoiceButton();tripVoiceChanged.run();
    }
    private void renderTripVoiceButton(){
        boolean muted=tripVoiceMuted();
        tripVoiceButton.setText(muted?"التسجيلات مكتومة":"ميوت الرحلة");
        tripVoiceButton.setContentDescription(muted?"تشغيل تسجيلات بداية الرحلة والوصول":"كتم تسجيلات بداية الرحلة والوصول");
        tripVoiceButton.setSelected(muted);
        tripVoiceButton.setTextColor(muted?0xffffe3cf:WHITE);
        tripVoiceButton.setBackground(panel(10,muted?0xff503327:0xff183638,muted?0xff2d211c:0xff0e2427,muted?0xffaa7056:0xff42706d));
    }
    void close(){newsArticle.close();if(news!=null)news.close();sakinah.close();spokenTurns.close();travelPrayer.hide();root.removeCallbacks(tick);if(live!=null)live.stop();}
    void offline(String status){
        trips.lost();tripVoice.lost();spokenTurns.suspend();phoneOnline=false;requestSlot="";travelPrayer.hide();shortcuts.setVisibility(View.GONE);
        latest=new JSONObject();battery.setText("—%");batteryGlyph.update(-1,false);
        arrivalCountdown.pause();largeCountdown=false;tripTitle.setTextSize(20*scale);tripTitle.setTextDirection(View.TEXT_DIRECTION_LOCALE);tripTitle.setText("بانتظار اتصال الهاتف");tripDetail.setText("بتظهر معلومات الرحلة بعد الاتصال");tripDetail.setVisibility(View.VISIBLE);clearArrivalStats();speedHold.missing();newsArticle.check();renderSpeed();navTitle.setText("بانتظار الهاتف");navTitle.setVisibility(View.VISIBLE);navDetail.setText("تتم المزامنة عند الاتصال");showCue(null,null,trips.panel(false,false,false));
    }
    void data(JSONObject d){
        latest=d;phoneOnline=true;
        int p=d.optInt("battery",-1);battery.setText(p>=0&&p<=100?p+"%":"—%");
        batteryGlyph.update(p,d.optBoolean("charging"));
        if(d.has("lat")&&d.has("lon")&&live!=null&&d.optLong("ageSeconds",Long.MAX_VALUE)<=60)
            live.setLocation(d.optDouble("lat"),d.optDouble("lon"));
        double speed=d.optDouble("speedKmh",Double.NaN);
        long age=d.optLong("ageSeconds",Long.MAX_VALUE),now=android.os.SystemClock.elapsedRealtime();
        speedHold.packet(speed,age,now);
        renderSpeed();
        refreshNavigation();refreshTileFaces();newsArticle.check();
    }

    private void renderSpeed(){
        SpeedHold.Reading speed=speedHold.at(android.os.SystemClock.elapsedRealtime());
        gauge.update(speed);cueSpeedometer.update(speed);
    }

    private void rememberArrival(boolean active,long wallTime){
        if(preview)return;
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
    private void updateEncouragement(int day,int hour,int minute,int second){
        long slot=DriveEncouragement.slot(day,hour,minute,second);
        if(jokeFeed!=null)jokeFeed.maybeRefresh();
        if(slot==encouragementSlot)return;
        boolean first=encouragementSlot==Long.MIN_VALUE;
        encouragementSlot=slot;
        encouragement.setText(jokeFeed==null?DriveEncouragement.message(day,hour,minute,second):jokeFeed.message(day,hour,minute,second));
        boolean parked=speedHold.at(android.os.SystemClock.elapsedRealtime()).state==SpeedHold.State.STOPPED;
        if(!first&&parked&&!trips.active()&&!inPip&&encouragement.isShown())CockpitMotion.enter(encouragement,3,0);
        else CockpitMotion.reset(encouragement);
    }

    private TextView arrivalLine(String value,int size,int color,boolean bold){
        TextView t=text(value,size,color,bold);t.setMaxLines(1);t.setIncludeFontPadding(false);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);return t;
    }
    private TextView arrivalStat(LinearLayout row,String label){
        LinearLayout cell=column();
        cell.setPadding(dp(4),dp(4),dp(4),dp(4));
        cell.setBackground(panel(8,0xff362c22,0xff1c1b17,0xff5d4a35));
        TextView name=arrivalLine(label,16,0xffd0e8e8,true);name.setGravity(Gravity.CENTER);fitLine(name,11,16);
        TextView value=arrivalLine("—",30,WHITE,true);value.setGravity(Gravity.CENTER);
        value.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        value.setTextDirection(View.TEXT_DIRECTION_LTR);fitLine(value,17,30);
        cell.addView(name,new LinearLayout.LayoutParams(-1,-2));cell.addView(value,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);
        row.addView(cell,lp);return value;
    }
    private void clearArrivalStats(){
        arrivalValue(expectedEta,"");arrivalValue(initialEta,"");arrivalValue(etaChange,"");
        etaChangeCell.setVisibility(View.GONE);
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
        boolean changed=arrivalCountdown.hasEstimateChange();
        etaChangeCell.setVisibility(changed?View.VISIBLE:View.GONE);
        if(changed){
            arrivalValue(etaChange,(delta>0?"+":"−")+Math.abs(delta)+" د");
            etaChange.setContentDescription((delta>0?"تأخير ":"ابكر بـ")+Math.abs(delta)+" دقيقة");
            etaChange.setTextColor(delta>0?0xffffcf99:TEAL);
        }
        if(!title.contentEquals(tripTitle.getText()))tripTitle.setText(title);
        if(!detail.contentEquals(tripDetail.getText()))tripDetail.setText(detail);
        tripDetail.setVisibility(detail.isEmpty()?View.GONE:View.VISIBLE);
    }
    void previewContext(PrayerScene scene,String name,String time,String remaining,boolean verse){
        if(!preview)return;
        previewHeadlines=java.util.Arrays.asList(NewsArticle.preview("عنوان تجريبي: نشاطات ثقافية في عمان"),
            NewsArticle.preview("عنوان تجريبي: فعاليات للشباب في المحافظات"),
            NewsArticle.preview("عنوان تجريبي: افتتاح معرض للمنتجات المحلية"));
        weatherTitle.setText("18°  صافي");weatherDetail.setText("عمان · المحسوسة 16°");weatherGlyph.update(0,1);
        prayerBackdrop.setScene(scene);prayerTitle.setText(name);prayerTime.setText(time);prayerDetail.setText(remaining);
        updateTileDetails();
        showSakinahVerse(verse,verse?new SakinahTicker.Sample("112:1","قُلْ هُوَ اللَّهُ أَحَدٌ",950,6000,1f):null);
    }
    private void resetTileFaces(){
        tileCycle.reset();clockTile.face(false,false);weatherTile.face(false,false);prayerTile.face(false,false);
    }
    private void refreshTileFaces(){
        long now=android.os.SystemClock.elapsedRealtime();
        boolean safe=preview||phoneOnline&&!latest.optBoolean("navActive",false)&&speedHold.at(now).state==SpeedHold.State.STOPPED;
        safe=safe&&!trips.active()&&!inPip&&root.isShown()&&root.hasWindowFocus()&&CockpitMotion.enabled();
        if(!safe){resetTileFaces();return;}
        int active=tileCycle.active(now,true);
        clockTile.face(active==0,true);
        weatherTile.face(active==1&&weatherBack.length()>0,true);
        prayerTile.face(active==2&&prayerBack.length()>0,true);
    }
    private void updateTileDetails(){
        String felt=weatherDetail.getText().toString();
        int start=felt.indexOf("المحسوسة ");
        if(start<0)weatherBack.setText("");
        else{
            String value=felt.substring(start+"المحسوسة ".length());
            int suffix=value.indexOf(" · ");weatherBack.setText(suffix<0?value:value.substring(0,suffix));
        }
        String remaining=prayerDetail.getText().toString();
        int detail=remaining.indexOf(" · ");
        String headline=detail<0?remaining:remaining.substring(0,detail);
        prayerBack.setText(headline.startsWith("باقي ")?headline.substring(5):"");
        prayerBackDetail.setText(detail<0?"":remaining.substring(detail+3));
    }

    private void refreshLive(){
        if(live==null)return;
        weatherTitle.setText(live.weatherTitle());weatherDetail.setText(live.weatherDetail());weatherGlyph.update(live.weatherCode(),live.weatherDay());
        DriveLiveContext.PrayerDisplay next=live.prayerDisplay(System.currentTimeMillis());
        prayerBackdrop.setScene(next.scene);
        prayerTitle.setText(next.name);prayerTime.setText(next.time);prayerDetail.setText(next.detail);
        updateTileDetails();
    }
    private void refreshNavigation(){
        String n=latest.optString("navTitle","");
        navTitle.setText(n.isEmpty()?"لا توجد معلومات ملاحة":n);
        String detail=latest.optString("navDetail","");
        TurnCue.Trip trip=TurnCue.trip(n,detail);
        TurnCue cue=TurnCue.read(n,detail);
        boolean detected=latest.optBoolean("navActive",!n.isEmpty()||!detail.isEmpty());
        boolean access=latest.optBoolean("navAccess",detected);
        boolean arrived=access&&(latest.optBoolean("navArrived")||
                TripVoiceGate.explicitArrival(n)||TripVoiceGate.explicitArrival(detail));
        if(arrived){detected=false;cue=null;}
        long now=android.os.SystemClock.elapsedRealtime();
        boolean started=false;
        if(detected||access)started=trips.observe(detected,now);
        else trips.lost();
        if(detected&&access)tripVoice.route(now,started);
        if(!access)tripVoice.lost();
        boolean active=trips.active();
        TripGate.Panel panel=trips.panel(true,access,cue!=null);
        if(n.isEmpty()&&active)navTitle.setText("");
        navTitle.setVisibility(navTitle.length()==0?View.GONE:View.VISIBLE);
        if(started){
            requestSlot="";
            if(!inPip&&!preview)travelPrayer.show();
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
        boolean voice=!preview&&latest.optBoolean("voiceEnabled");
        if(arrived){
            if(tripVoice.arrival(now))spokenTurns.arrived(voice);
        }else{
            if(started&&voice)spokenTurns.requestTripStart();
            spokenTurns.update(active,voice,detected&&panel==TripGate.Panel.LIVE?cue:null);
            if(!active)tripVoice.clear();
        }
        showCue(cue,TurnCue.following(n,detail),panel);
    }
    private void requestShortcut(String slot,java.util.function.Consumer<String> go){
        if(!phoneOnline||trips.active()||!latest.optBoolean("destProtocol")||!latest.optBoolean("navAccess"))return;
        if(!FavoritePlaces.available(latest,slot)){
            Toast.makeText(a,"هالوجهة مش محفوظة في Companion",Toast.LENGTH_SHORT).show();return;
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
        homeRoute.setVisibility(latest.optBoolean("hasHome")?View.VISIBLE:View.GONE);
        workRoute.setVisibility(latest.optBoolean("hasWork")?View.VISIBLE:View.GONE);
        favoriteRoute.setVisibility(FavoritePlaces.read(latest.optJSONArray("favorites"),false).isEmpty()?View.GONE:View.VISIBLE);
        homeRoute.setEnabled(supported&&access);workRoute.setEnabled(supported&&access);favoriteRoute.setEnabled(supported&&access);
        homeRoute.setAlpha(supported&&access&&latest.optBoolean("hasHome")?1f:.55f);
        workRoute.setAlpha(supported&&access&&latest.optBoolean("hasWork")?1f:.55f);
        String note= !supported?"حدث Companion للربط":!access?"فعل ارشادات Google Maps من Companion":
            homeRoute.getVisibility()==View.GONE&&workRoute.getVisibility()==View.GONE&&favoriteRoute.getVisibility()==View.GONE?"احفظ وجهة من Companion":"الوجهات محفوظة على التلفون";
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
        cueText.setTextSize(turnTextSize*scale);cueDistance.setTextSize(25*scale);
        TurnCue.Stage stage=presentation.update(cue,android.os.SystemClock.elapsedRealtime());
        boolean forward=NavPresentation.continueFirst(cue);
        boolean now=cue.stage()==TurnCue.Stage.NOW;
        TurnCue.Direction direction=forward?TurnCue.Direction.STRAIGHT:cue.direction;
        boolean circle=direction==TurnCue.Direction.ROUNDABOUT;
        int accent=TurnArrow.accent(stage);
        cueDistance.setTextColor(accent);
        shownUTurnSide=direction==TurnCue.Direction.UTURN?cue.uTurnSide():0;
        cueArrow.update(direction,stage,circle?cue.exitNumber:"",shownUTurnSide);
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
    /** Lumen Path: a steady, layered maneuver glyph. It never predicts lane geometry. */
    private static final class TurnArrow extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path route=new Path(), ghost=new Path(), body=new Path(), tip=new Path();
        private final PathMeasure measure=new PathMeasure();
        private final float[] endpoint=new float[2], tangent=new float[2];
        private TurnCue.Direction direction;
        private String exitNumber="";
        private int uTurnSide;
        private final boolean compact;
        private long changedAt=-1;
        private final Typeface exitFace=Typeface.create("sans-serif-medium",Typeface.NORMAL);
        private TurnCue.Stage stage=TurnCue.Stage.NORMAL;
        static int accent(TurnCue.Stage stage){
            return stage==TurnCue.Stage.NOW?0xffff6874:stage==TurnCue.Stage.NEAR?0xffffb45e:0xff55edbe;
        }
        TurnArrow(Context c){this(c,false);}
        TurnArrow(Context c,boolean compact){super(c);this.compact=compact;setLayoutDirection(View.LAYOUT_DIRECTION_LTR);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        void update(TurnCue.Direction d,TurnCue.Stage next,String exit){update(d,next,exit,0);}
        void update(TurnCue.Direction d,TurnCue.Stage next,String exit,int side){
            String number=d==TurnCue.Direction.ROUNDABOUT&&exit.matches("[1-9][0-9]{0,2}")?exit:"";
            if(direction==d&&stage==next&&exitNumber.equals(number)&&uTurnSide==side)return;
            boolean changed=direction!=d||uTurnSide!=side;
            direction=d;stage=next;exitNumber=number;uTurnSide=side;
            if(changed&&d!=null){
                build(d);
                changedAt=!compact&&CockpitMotion.enabled()&&isShown()&&hasWindowFocus()&&isAttachedToWindow()
                    ?android.os.SystemClock.uptimeMillis():-1;
            }else if(d==null)changedAt=-1;
            invalidate();
        }
        private void build(TurnCue.Direction d){
            route.rewind();ghost.rewind();body.rewind();tip.rewind();
            float x=d.horizontalSide();
            boolean head=true;
            switch(d){
                case LEFT: case RIGHT:
                    route.moveTo(-.22f*x,.36f);route.lineTo(-.22f*x,-.03f);
                    route.quadTo(-.22f*x,-.23f,-.02f*x,-.23f);route.lineTo(.39f*x,-.23f);break;
                case SLIGHT_LEFT: case SLIGHT_RIGHT:
                    route.moveTo(-.18f*x,.35f);route.lineTo(-.18f*x,.06f);
                    route.cubicTo(-.18f*x,-.07f,.08f*x,-.14f,.32f*x,-.34f);break;
                case SHARP_LEFT: case SHARP_RIGHT:
                    route.moveTo(-.23f*x,.36f);route.lineTo(-.23f*x,-.24f);
                    route.quadTo(-.23f*x,-.35f,-.10f*x,-.27f);route.lineTo(.33f*x,.04f);break;
                case KEEP_LEFT: case KEEP_RIGHT:
                    route.moveTo(0,.35f);route.cubicTo(0,.09f,.22f*x,.07f,.30f*x,-.34f);
                    ghost.moveTo(0,.26f);ghost.cubicTo(0,.10f,-.20f*x,.03f,-.29f*x,-.29f);break;
                case EXIT_LEFT: case EXIT_RIGHT:
                    route.moveTo(-.12f*x,.35f);route.cubicTo(-.12f*x,.10f,-.04f*x,.01f,.37f*x,-.34f);
                    ghost.moveTo(-.12f*x,.23f);ghost.lineTo(-.12f*x,-.35f);break;
                case EXIT:
                    route.moveTo(0,.35f);route.lineTo(0,.10f);head=false;break;
                case MERGE_LEFT: case MERGE_RIGHT:
                    route.moveTo(-.29f*x,.35f);route.cubicTo(-.24f*x,.21f,.10f*x,.08f,.10f*x,-.10f);
                    route.lineTo(.10f*x,-.35f);break;
                case MERGE:
                    route.moveTo(0,.35f);route.lineTo(0,-.35f);break;
                case ROUNDABOUT:
                    route.addCircle(0,-.10f,.24f,Path.Direction.CW);
                    route.moveTo(0,.40f);route.lineTo(0,.14f);head=false;break;
                case UTURN:
                    float side=uTurnSide==0?1:uTurnSide;
                    route.moveTo(-.22f*side,.35f);route.lineTo(-.22f*side,-.09f);
                    route.cubicTo(-.22f*side,-.43f,.22f*side,-.43f,.22f*side,-.09f);route.lineTo(.22f*side,.29f);break;
                case STRAIGHT:
                    route.moveTo(0,.35f);route.lineTo(0,-.36f);break;
            }
            if(!head){body.set(route);return;}
            measure.setPath(route,false);float length=measure.getLength();
            if(length<=.11f||!measure.getPosTan(length,endpoint,tangent)){body.set(route);return;}
            measure.getSegment(0,length-.092f,body,true);
            float x0=endpoint[0],y0=endpoint[1],tx=tangent[0],ty=tangent[1];
            float bx=x0-tx*.192f,by=y0-ty*.192f;
            tip.moveTo(x0,y0);
            tip.lineTo(bx-ty*.124f,by+tx*.124f);
            tip.lineTo(x0-tx*.147f,y0-ty*.147f);
            tip.lineTo(bx+ty*.124f,by-tx*.124f);
            tip.close();
        }
        private void layer(Canvas c,int color,float width,float edge){
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawPath(body,p);
            if(tip.isEmpty())return;
            p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(edge);c.drawPath(tip,p);
        }
        @Override protected void onDraw(Canvas c){
            if(direction==null)return;
            float size=Math.min(getWidth(),getHeight())*.96f;if(size<=0)return;
            c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(size,size);
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            if(!ghost.isEmpty()){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.052f);p.setColor(0xff537b7d);c.drawPath(ghost,p);
            }
            final int accent=accent(stage);
            int edge=stage==TurnCue.Stage.NOW?0xff933744:stage==TurnCue.Stage.NEAR?0xff986234:0xff2c8b79;
            int core=stage==TurnCue.Stage.NOW?0xffffe7ea:stage==TurnCue.Stage.NEAR?0xfffff1dc:0xffebfff7;
            int haloAlpha=23;
            long elapsed=android.os.SystemClock.uptimeMillis()-changedAt;
            if(changedAt>=0&&elapsed>=0&&elapsed<220&&CockpitMotion.enabled()&&hasWindowFocus()){
                // A short emphasis once per new shape; the road and head remain solid throughout.
                float progress=elapsed/220f;
                haloAlpha+=Math.round(31*(1-progress)*(1-progress));
                postInvalidateOnAnimation();
            }
            layer(c,(accent&0x00ffffff)|(haloAlpha<<24),.174f,.046f);
            layer(c,edge,.122f,.026f);
            layer(c,accent,.092f,.014f);
            p.setColor(core);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.046f);c.drawPath(body,p);
            if(!tip.isEmpty()){
                c.save();c.translate(endpoint[0],endpoint[1]);c.scale(.75f,.75f);c.translate(-endpoint[0],-endpoint[1]);
                p.setStrokeWidth(.009f);p.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(tip,p);c.restore();
            }
            if(!exitNumber.isEmpty()){
                p.setColor(core);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(exitFace);p.setTextSize(exitNumber.length()>2?.15f:.18f);
                c.drawText(exitNumber,0,-.10f-(p.ascent()+p.descent())/2,p);
            }
            c.restore();
        }
    }
    private void navigation(){
        if(preview){previewNav.run();return;}
        CockpitMotion.show(new AlertDialog.Builder(a).setTitle("الملاحة من Google Maps").setMessage(navTitle.getText()+"\n"+navDetail.getText()).setPositiveButton("اغلاق",null));
    }

    boolean closeSakinah(){return sakinah.hide();}
    private void showSakinahVerse(boolean playing,SakinahTicker.Sample verse){
        sakinahPlaying=playing;
        sakinahVerse.render(playing?verse:null);
        refreshHeader();
    }
    private boolean canReadNews(){
        return NewsArticleVisibility.allowed(root.isShown(),inPip,sakinahPlaying);
    }
    private View navigationSurface(){return navigationSurface;}
    private String[] articleNavigationStatus(){
        String maneuver=cueText.isShown()?cueText.getText().toString():navTitle.getText().toString();
        String distance=cueDistance.isShown()?cueDistance.getText().toString():"";
        SpeedHold.Reading speed=speedHold.at(android.os.SystemClock.elapsedRealtime());
        return new String[]{maneuver.isEmpty()?"الملاحة":maneuver,
            (distance.isEmpty()?"":distance+"  |  ")+speed.description()};
    }
    private void openNewsArticle(NewsArticle article){
        if(canReadNews())newsArticle.open(article,preview);
    }
    private void refreshHeader(){
        newsArticle.check();
        java.util.List<NewsArticle> items=preview?previewHeadlines:news.visible();
        DriveHeaderMode mode=DriveHeaderMode.choose(sakinahPlaying,!items.isEmpty());
        headlines.headlines(items);
        visibility(newsBar,mode==DriveHeaderMode.NEWS);
        visibility(verseBar,mode==DriveHeaderMode.SAKINAH);
        visibility(tickerSource,mode!=DriveHeaderMode.BRAND);
        String source=mode==DriveHeaderMode.SAKINAH?"سكينة":preview?"مثال":"الوكيل";
        if(!source.contentEquals(tickerSource.getText())){
            tickerSource.setText(source);
            tickerSource.setContentDescription(mode==DriveHeaderMode.SAKINAH?"تلاوة سكينة":preview?"عنوان تجريبي":JordanNewsFeed.SOURCE);
        }
        visibility(brand,mode==DriveHeaderMode.BRAND);
    }
    private static void visibility(View view,boolean show){
        int next=show?View.VISIBLE:View.GONE;
        if(view.getVisibility()!=next)view.setVisibility(next);
    }
    private Intent sakinahLauncher(){
        try{return a.getPackageManager().getLaunchIntentForPackage("com.baselghanem.sakinah");}
        catch(RuntimeException unavailable){return null;}
    }
    private void previewNotice(){Toast.makeText(a,"هيدي معاينة، ما بتغير شي بالهاتف او السيارة",Toast.LENGTH_SHORT).show();}
    private void apps(){
        if(preview){
            new AlertDialog.Builder(a).setTitle("التطبيقات المدعومة")
                .setMessage("سكينة · راديو FM\nظهور التطبيقات الفعلية بيعتمد على شاشة السيارة.")
                .setPositiveButton("اغلاق",null).show();
            return;
        }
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
        if(preview){previewNotice();return;}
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
    private LinearLayout premiumTile(int light,int dark,int edge){
        LinearLayout l=card(light,dark);l.setGravity(Gravity.CENTER);
        GradientDrawable surface=panel(20,light,dark,edge);surface.setStroke(dp(1),edge);
        l.setBackground(surface);return l;
    }
    private TextView tileValue(LinearLayout layout,String label,int color,int size){
        addLine(layout,glanceLine(label,14,color,true,Gravity.CENTER));
        TextView value=glanceLine("",size,color,true,Gravity.CENTER);
        fitLine(value,15,size);addLine(layout,value);return value;
    }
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
    private TextView glanceLine(String value,int size,int color,boolean bold,int gravity){
        TextView view=arrivalLine(value,size,color,bold);view.setGravity(gravity);return view;
    }
    private void fitLine(TextView view,int min,int max){
        if(android.os.Build.VERSION.SDK_INT>=26)view.setAutoSizeTextTypeUniformWithConfiguration(
            Math.max(9,Math.round(min*scale)),Math.max(10,Math.round(max*scale)),1,
            android.util.TypedValue.COMPLEX_UNIT_SP);
    }
    private void addLine(LinearLayout parent,TextView view){parent.addView(view,new LinearLayout.LayoutParams(-1,-2));}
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

    private static final class SpeedCounterView extends View {
        private final SpeedCounter counter=new SpeedCounter(this);
        SpeedCounterView(Context context){super(context);setContentDescription("سرعة الهاتف غير متاحة");}
        void update(SpeedHold.Reading next){counter.update(next);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            counter.draw(c,getWidth(),getHeight(),getHeight()*.67f);
        }
    }

    private static final class Gauge extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final SpeedCounter counter=new SpeedCounter(this);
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
        Gauge(Context c){super(c);setContentDescription("سرعة الهاتف غير متاحة");}
        void update(SpeedHold.Reading next){counter.update(next);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight();if(w<1||h<1)return;
            float cx=w*.50f;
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

            c.save();
            c.translate(0,h*.08f);
            counter.draw(c,w,h*.54f,Math.min(w*.46f,h*.38f));
            c.restore();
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