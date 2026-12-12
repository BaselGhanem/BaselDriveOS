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
    private final Typeface arabic;
    private final float scale;
    private final Gauge gauge;
    private final FrameLayout cuePanel;
    private final TurnArrow cueArrow;
    private final TextView cueCaption,cueText,cueDistance,cueSpeed,gpsSource;
    private TurnCue.Direction previousDirection;
    private TextView clock,date,battery,state,tripTitle,tripDetail,weatherTitle,weatherDetail,prayerTitle,prayerDetail,navTitle,navDetail;
    private BatteryGlyph batteryGlyph;
    private WeatherGlyph weatherGlyph;
    private DriveLiveContext live;
    private JSONObject latest=new JSONObject();
    private final SimpleDateFormat clockFmt=new SimpleDateFormat("HH:mm:ss",Locale.US);
    private final SimpleDateFormat dateFmt=localDate();
    private static SimpleDateFormat localDate(){
        java.text.DateFormatSymbols symbols=new java.text.DateFormatSymbols(new Locale("ar","JO"));
        symbols.setMonths(new String[]{"يناير","فبراير","مارس","ابريل","مايو","يونيو","يوليو","اغسطس","سبتمبر","اكتوبر","نوفمبر","ديسمبر",""});
        return new SimpleDateFormat("EEEE، d MMMM",symbols);
    }

    DriveDashboard(Activity a,Runnable setup,Runnable update,Runnable maps,Runnable disconnect){
        this.a=a;
        int w=a.getResources().getConfiguration().screenWidthDp;
        int h=a.getResources().getConfiguration().screenHeightDp;
        boolean wide=w>=700 && w>h;
        scale=wide?Math.max(.72f,Math.min(1.27f,Math.min(w/1020f,h/580f))):1f;
        Typeface font=Typeface.DEFAULT;
        try{font=Typeface.createFromAsset(a.getAssets(),"Almarai-Regular.ttf");}catch(RuntimeException ignored){}
        arabic=font;
        root=column();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setPadding(dp(18),dp(12),dp(18),dp(12));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff132b33,0xff09151c,0xff071014}));
        LinearLayout header=row();
        header.setPadding(dp(6),0,dp(6),0);
        TextView brand=text("BASEL  /  DRIVE OS",20,WHITE,true);
        brand.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
        brand.setLetterSpacing(.10f);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(46),1));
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
        LinearLayout.LayoutParams scene=wide?new LinearLayout.LayoutParams(0,-1,1.1f):new LinearLayout.LayoutParams(-1,dp(292));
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
        cueCaption=text("اللفة الجاية",14,MUTED,true);cueCaption.setGravity(Gravity.CENTER);cueStack.addView(cueCaption);
        cueArrow=new TurnArrow(a);cueStack.addView(cueArrow,new LinearLayout.LayoutParams(-1,0,1));
        cueText=text("",27,WHITE,true);cueText.setGravity(Gravity.CENTER);cueText.setMaxLines(1);cueStack.addView(cueText);
        cueDistance=text("",25,TEAL,true);cueDistance.setGravity(Gravity.CENTER);cueDistance.setMaxLines(1);cueStack.addView(cueDistance);
        cueSpeed=text("",15,MUTED,true);cueSpeed.setGravity(Gravity.CENTER);cueSpeed.setMaxLines(1);cueStack.addView(cueSpeed);
        visual.addView(cuePanel,new FrameLayout.LayoutParams(-1,-1));cuePanel.setVisibility(View.GONE);
        scenic.addView(visual,new LinearLayout.LayoutParams(-1,0,1));
        cardAction(scenic,"⌖   الملاحة المباشرة",this::navigation,dp(60),true);

        LinearLayout center=column();
        LinearLayout.LayoutParams cp=wide?new LinearLayout.LayoutParams(0,-1,1.35f):new LinearLayout.LayoutParams(-1,-2);
        if(wide)cp.leftMargin=dp(12);else cp.topMargin=dp(12);body.addView(center,cp);
        LinearLayout hero=card(0xff193638,0xff0b1d22);
        hero.addView(text("الملاحة من الهاتف",14,TEAL,true));
        navTitle=text("لا توجد رحلة نشطة",24,WHITE,true);navTitle.setMaxLines(2);hero.addView(navTitle);
        navDetail=text("ابدأ الرحلة على Google Maps",14,MUTED,false);navDetail.setMaxLines(3);hero.addView(navDetail);
        hero.setOnClickListener(v->navigation());
        center.addView(hero,wide?new LinearLayout.LayoutParams(-1,0,1.1f):new LinearLayout.LayoutParams(-1,-2));

        LinearLayout quick=row();LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(-1,dp(67));qp.topMargin=dp(10);
        center.addView(quick,qp);
        TextView less=button("−",()->volume(AudioManager.ADJUST_LOWER),false);
        less.setContentDescription("توطية الصوت");less.setTextSize(26*scale);
        TextView more=button("+",()->volume(AudioManager.ADJUST_RAISE),false);
        more.setContentDescription("تعلية الصوت");more.setTextSize(26*scale);
        LinearLayout.LayoutParams volumeA=new LinearLayout.LayoutParams(0,-1,.8f);volumeA.rightMargin=dp(4);quick.addView(less,volumeA);
        LinearLayout.LayoutParams volumeB=new LinearLayout.LayoutParams(0,-1,.8f);volumeB.rightMargin=dp(4);quick.addView(more,volumeB);
        action(quick,"▦  التطبيقات",this::apps,false);
        LinearLayout location=card(0xff14272f,0xff0a161a);
        location.addView(text("باقي للوصول",14,TEAL,true));
        tripTitle=text("ما في رحلة نشطة",20,WHITE,true);tripTitle.setMaxLines(2);location.addView(tripTitle);
        tripDetail=text("المعلومات بتظهر حسب اللي بترسله خرائط Google",13,MUTED,false);tripDetail.setMaxLines(2);location.addView(tripDetail);
        LinearLayout.LayoutParams loc=wide?new LinearLayout.LayoutParams(-1,0,.95f):new LinearLayout.LayoutParams(-1,-2);
        loc.topMargin=dp(10); center.addView(location,loc);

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
                CockpitMotion.reset(header,rail,scenic,center,right);
            }
        });
        live=new DriveLiveContext(a,this::refreshLive);
        live.start();refreshLive();
        tick.run();
    }

    private final Runnable tick=new Runnable(){public void run(){
        if(a.isFinishing())return;
        Date now=new Date();clock.setText(clockFmt.format(now));date.setText(dateFmt.format(now));
        root.postDelayed(this,1000-System.currentTimeMillis()%1000);
    }};
    View view(){return root;}
    void close(){root.removeCallbacks(tick);if(live!=null)live.stop();}
    void offline(String status){
        latest=new JSONObject();state.setText("○  "+status);state.setTextColor(0xffffd298);battery.setText("—%");batteryGlyph.update(-1,false);
        tripTitle.setText("بانتظار اتصال الهاتف");tripDetail.setText("بتظهر معلومات الرحلة بعد الاتصال");gauge.update(Double.NaN);navTitle.setText("بانتظار الهاتف");navDetail.setText("تتم المزامنة عند الاتصال");showCue(null);
    }
    void data(JSONObject d){
        latest=d; state.setText("●  مزامنة مباشرة");state.setTextColor(TEAL);
        int p=d.optInt("battery",-1);battery.setText(p>=0&&p<=100?p+"%":"—%");
        batteryGlyph.update(p,d.optBoolean("charging"));
        if(d.has("lat")&&d.has("lon")&&live!=null&&d.optLong("ageSeconds",Long.MAX_VALUE)<=60)
            live.setLocation(d.optDouble("lat"),d.optDouble("lon"));
        gauge.update(d.optDouble("speedKmh",Double.NaN));
        refreshNavigation();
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
        boolean active=!n.isEmpty()||!detail.isEmpty();
        tripTitle.setText(!trip.eta.isEmpty()?"الوصول  "+trip.eta:!trip.remaining.isEmpty()?trip.remaining:active?"ما وصل وقت الوصول":"ما في رحلة نشطة");
        String remaining=trip.remaining;
        if(remaining.isEmpty()&&!trip.eta.isEmpty()){
            java.util.Calendar now=java.util.Calendar.getInstance();
            int min=TurnCue.estimatedMinutes(trip.eta,now.get(java.util.Calendar.HOUR_OF_DAY),now.get(java.util.Calendar.MINUTE));
            if(min>=0)remaining="باقي تقريبا "+(min>=60?(min/60)+" س ":"")+(min%60)+" د";
        }
        String next=cue!=null&&!cue.distance.isEmpty()?"المناورة الجاية بعد "+cue.distance:"";
        String info=remaining;
        if(!next.isEmpty())info+=(info.isEmpty()?"":"\n")+next;
        tripDetail.setText(info.isEmpty()?(active?"المعلومات بتظهر عند توفرها":"ابدأ رحلة على الهاتف"):info);
        if(TurnCue.arrivalOnly(detail))navDetail.setText("");
        else navDetail.setText(detail.isEmpty()?(active?"من خرائط Google":latest.optBoolean("navAccess")?"ابدأ رحلة في خرائط Google على الهاتف":"من Companion، فعل ارشادات الخرائط"):detail);
        showCue(cue);
    }
    private void showCue(TurnCue cue){
        cuePanel.setVisibility(cue==null?View.GONE:View.VISIBLE);
        gauge.setVisibility(cue==null?View.VISIBLE:View.GONE);
        gpsSource.setVisibility(cue==null?View.VISIBLE:View.GONE);
        if(cue==null){cueArrow.update(null,false);previousDirection=null;return;}
        boolean near=cue.isNear();
        TurnCue.Direction direction=cue.direction;
        boolean isExit=direction==TurnCue.Direction.EXIT||direction==TurnCue.Direction.EXIT_LEFT||direction==TurnCue.Direction.EXIT_RIGHT;
        cueCaption.setText(near?(isExit?"المخرج قرب":"اللفة قربت"):(isExit?"المخرج الجاي":"اللفة الجاية"));
        if(previousDirection!=direction){
            CockpitMotion.enter(cueText,4,0);
            previousDirection=direction;
        }
        cueCaption.setTextColor(near?0xffffcc74:MUTED);
        cueDistance.setTextColor(near?0xffffcc74:TEAL);
        cueArrow.update(cue.direction,near);
        cueText.setText(cue.label());
        double speed=latest.optDouble("speedKmh",Double.NaN);
        cueSpeed.setText("السرعة  "+(Double.isNaN(speed)||Double.isInfinite(speed)||speed<0?"—":Math.round(speed)+" كم/س"));
        cueDistance.setText(cue.distance.isEmpty()?"":"بعد "+cue.distance);
        cueDistance.setVisibility(cue.distance.isEmpty()?View.GONE:View.VISIBLE);
    }
    private static final class TurnArrow extends View{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape=new Path();
        private final Matrix shineMatrix=new Matrix();
        private final Path leftBranch=new Path(),rightBranch=new Path(),approach=new Path(),traveler=new Path();
        private final PathMeasure pathMeasure=new PathMeasure();
        private final RadialGradient aura=new RadialGradient(0,.05f,.75f,new int[]{0x263ef3df,0x083ef3df,0x003ef3df},null,Shader.TileMode.CLAMP);
        private LinearGradient shine;
        private TurnCue.Direction direction;
        private boolean near;
        private int baseColor=TEAL;
        private static boolean motionEnabled(){return CockpitMotion.enabled();}
        TurnArrow(Context context){
            super(context);setLayoutDirection(View.LAYOUT_DIRECTION_LTR);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            approach.moveTo(0,.35f);approach.lineTo(0,.09f);
            leftBranch.moveTo(0,.35f);leftBranch.lineTo(0,.09f);
            leftBranch.cubicTo(0,-.08f,-.30f,-.09f,-.40f,-.30f);
            rightBranch.moveTo(0,.35f);rightBranch.lineTo(0,.09f);
            rightBranch.cubicTo(0,-.08f,.30f,-.09f,.40f,-.30f);
        }
        private void exitRoad(Canvas c,boolean moving){
            p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);p.setShader(aura);
            c.drawOval(-.75f,-.52f,.75f,.52f,p);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xff25464e);p.setStrokeWidth(.136f);
            c.drawPath(leftBranch,p);c.drawPath(rightBranch,p);
            p.setColor(0xff729ca3);p.setStrokeWidth(.018f);
            c.drawPath(leftBranch,p);c.drawPath(rightBranch,p);
            Path confirmed=direction==TurnCue.Direction.EXIT_LEFT?leftBranch:direction==TurnCue.Direction.EXIT_RIGHT?rightBranch:approach;
            p.setColor(baseColor);p.setStrokeWidth(.060f);c.drawPath(confirmed,p);
            if(confirmed!=approach){
                float side=direction==TurnCue.Direction.EXIT_LEFT?-1f:1f;
                c.drawLine(.40f*side,-.30f,.26f*side,-.28f,p);
                c.drawLine(.40f*side,-.30f,.40f*side,-.16f,p);
            }
            if(moving){
                float phase=(android.os.SystemClock.uptimeMillis()%2200L)/2200f;
                pathMeasure.setPath(confirmed,false);
                float len=pathMeasure.getLength();
                float center=len*phase;
                traveler.rewind();
                pathMeasure.getSegment(Math.max(0,center-len*.17f),Math.min(len,center+len*.17f),traveler,true);
                p.setColor(near?0xffffedc8:0xffcefff7);
                p.setAlpha(Math.round(215f*(float)Math.sin(Math.PI*phase)));
                p.setStrokeWidth(.036f);c.drawPath(traveler,p);
                p.setAlpha(255);
            }
        }
        void update(TurnCue.Direction d,boolean nextNear){
            if(shine==null||near!=nextNear){
                near=nextNear;baseColor=near?0xffffcc74:TEAL;
                int glint=near?0xffffe3aa:0xffa6fff4;
                shine=new LinearGradient(0,-.38f,0,.38f,new int[]{baseColor,baseColor,glint,baseColor,baseColor},null,Shader.TileMode.CLAMP);
                invalidate();
            }
            if(direction==d)return;
            direction=d;animate().cancel();setAlpha(1f);setTranslationY(0f);invalidate();
            if(d==null||!isShown())return;
            if(!motionEnabled())return;
            setAlpha(.80f);setTranslationY(4f*getResources().getDisplayMetrics().density);
            animate().alpha(1f).translationY(0f).setDuration(190)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
        @Override protected void onDraw(Canvas c){
            if(direction==null)return;
            float z=Math.min(getWidth(),getHeight())*.8f;
            if(z<=0)return;
            c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(z,z);
            boolean animateShine=motionEnabled()&&isShown()&&getWindowVisibility()==View.VISIBLE&&isAttachedToWindow();
            p.setColor(baseColor);p.setShader(null);
            if(animateShine){
                float progress=(android.os.SystemClock.uptimeMillis()%3600L)/3600f;
                shineMatrix.setTranslate(0,1.28f-2.56f*progress);
                shine.setLocalMatrix(shineMatrix);p.setShader(shine);
            }
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.10f);
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
            if(direction==TurnCue.Direction.EXIT||direction==TurnCue.Direction.EXIT_LEFT||direction==TurnCue.Direction.EXIT_RIGHT){
                p.setShader(null);
                exitRoad(c,animateShine);
            }else if(direction==TurnCue.Direction.STRAIGHT){
                c.drawLine(0,.39f,0,-.39f,p);c.drawLine(0,-.39f,-.18f,-.21f,p);c.drawLine(0,-.39f,.18f,-.21f,p);
            }else if(direction==TurnCue.Direction.UTURN){
                Path a=shape;a.rewind();a.moveTo(-.28f,.36f);a.lineTo(-.28f,-.06f);a.cubicTo(-.28f,-.51f,.27f,-.51f,.27f,-.06f);a.lineTo(.27f,.32f);
                a.moveTo(.10f,.16f);a.lineTo(.27f,.34f);a.lineTo(.44f,.16f);c.drawPath(a,p);
            }else if(direction==TurnCue.Direction.ROUNDABOUT){
                c.drawCircle(0,-.06f,.28f,p);c.drawLine(0,.38f,0,.22f,p);
                c.drawLine(-.09f,.35f,0,.22f,p);c.drawLine(.09f,.35f,0,.22f,p);
            }else if(direction==TurnCue.Direction.MERGE){
                c.drawLine(0,.39f,0,-.39f,p);c.drawLine(-.28f,.35f,0,.05f,p);
                c.drawLine(.28f,.35f,0,.05f,p);
                c.drawLine(0,-.39f,-.16f,-.23f,p);c.drawLine(0,-.39f,.16f,-.23f,p);
            }else if(direction==TurnCue.Direction.SLIGHT_LEFT||direction==TurnCue.Direction.SLIGHT_RIGHT||
                     direction==TurnCue.Direction.SHARP_LEFT||direction==TurnCue.Direction.SHARP_RIGHT||
                     direction==TurnCue.Direction.MERGE_LEFT||direction==TurnCue.Direction.MERGE_RIGHT){
                c.scale(direction.horizontalSide(),1);
                boolean sharp=direction==TurnCue.Direction.SHARP_LEFT||direction==TurnCue.Direction.SHARP_RIGHT;
                boolean merge=direction==TurnCue.Direction.MERGE_LEFT||direction==TurnCue.Direction.MERGE_RIGHT;
                Path a=shape;a.rewind();a.moveTo(-.21f,.34f);a.lineTo(-.21f,-.02f);
                if(sharp){a.lineTo(-.21f,-.27f);a.lineTo(.34f,.08f);c.drawPath(a,p);c.drawLine(.34f,.08f,.15f,.12f,p);c.drawLine(.34f,.08f,.30f,-.12f,p);}
                else {
                    a.lineTo(.28f,-.38f);c.drawPath(a,p);
                    if(merge)c.drawLine(.27f,.27f,.04f,-.16f,p);
                    c.drawLine(.28f,-.38f,.02f,-.38f,p);c.drawLine(.28f,-.38f,.25f,-.12f,p);}
            }else{
                c.scale(direction.horizontalSide(),1);
                Path a=shape;a.rewind();a.moveTo(-.30f,.34f);
                if(direction==TurnCue.Direction.KEEP_LEFT||direction==TurnCue.Direction.KEEP_RIGHT){a.lineTo(-.30f,.12f);a.lineTo(.34f,-.36f);}
                else{a.lineTo(-.30f,-.12f);a.quadTo(-.30f,-.23f,-.18f,-.23f);a.lineTo(.36f,-.23f);}
                if(direction==TurnCue.Direction.KEEP_LEFT||direction==TurnCue.Direction.KEEP_RIGHT){a.moveTo(.08f,-.36f);a.lineTo(.34f,-.36f);a.lineTo(.34f,-.10f);}
                else{a.moveTo(.17f,-.42f);a.lineTo(.36f,-.23f);a.lineTo(.17f,-.04f);}
                c.drawPath(a,p);
            }
            c.restore();p.setShader(null);
            if(animateShine)postInvalidateDelayed(50);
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
    private void apps(){
        org.json.JSONArray all=latest.optJSONArray("phoneApps");
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        Intent sakina=a.getPackageManager().getLaunchIntentForPackage("com.baselghanem.sakinah");
        if(sakina!=null)labels.add("سكينة • تشغيل على الشاشة");
        if(all!=null)for(int i=0;i<all.length();i++){String name=all.optString(i,"");if(!name.isEmpty())labels.add(name+" • الهاتف");}
        if(labels.isEmpty()){CockpitMotion.show(new AlertDialog.Builder(a).setTitle("تطبيقات الهاتف").setMessage("بانتظار مزامنة التطبيقات من الهاتف").setPositiveButton("اغلاق",null));return;}
        CockpitMotion.show(new AlertDialog.Builder(a).setTitle("تطبيقاتي • التطبيقات المتاحة").setItems(labels.toArray(new String[0]),(d,i)->{
            if(i==0&&sakina!=null){try{a.startActivity(sakina);}catch(RuntimeException ex){Toast.makeText(a,"تعذر فتح سكينة",Toast.LENGTH_SHORT).show();}}
            else Toast.makeText(a,"مثبت على الهاتف؛ التشغيل عن بعد غير متاح حاليا",Toast.LENGTH_SHORT).show();
        }).setNegativeButton("اغلاق",null));
    }
    private void volume(int direction){
        AudioManager am=(AudioManager)a.getSystemService(Context.AUDIO_SERVICE);
        if(am==null)return;
        try{am.adjustStreamVolume(AudioManager.STREAM_MUSIC,direction,0);}
        catch(RuntimeException ex){Toast.makeText(a,"تعذر تعديل صوت الوسائط",Toast.LENGTH_SHORT).show();}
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
        private float displayedArc,arcStart,arcTarget;
        private long arcAt;
        Gauge(Context c){super(c);setContentDescription("سرعة الهاتف غير متاحة");}
        void update(double next){
            double sane=Double.isNaN(next)||Double.isInfinite(next)||next<0?Double.NaN:next;
            if(Double.compare(speed,sane)==0)return;
            speed=sane;
            arcStart=displayedArc;
            arcTarget=Double.isNaN(speed)?0:(float)Math.min(speed/160d,1d)*260;
            arcAt=android.os.SystemClock.uptimeMillis();
            if(Double.isNaN(speed)||speed==0)displayedArc=arcTarget;
            setContentDescription(Double.isNaN(speed)?"سرعة الهاتف غير متاحة":"السرعة من الهاتف "+Math.round(speed)+" كم في الساعة");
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
            p.setTypeface(numberTypeface);p.setTextSize(r*.70f);
            c.drawText(Double.isNaN(speed)?"—":String.format(Locale.US,"%.0f",speed),cx,cy+r*.16f,p);
            p.setColor(MUTED);p.setTextSize(r*.18f);c.drawText("كم/س",cx,cy+r*.43f,p);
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
