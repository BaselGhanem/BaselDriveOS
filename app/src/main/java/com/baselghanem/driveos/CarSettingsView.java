package com.baselghanem.driveos;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.google.zxing.common.BitMatrix;
import java.util.Locale;

/** Full-viewport cockpit pairing workspace and separate dashboard gate. */
final class CarSettingsView {
    private static final int BG=0xff08151d, PANEL=0xff102632, BORDER=0xff345663,
        TEXT=0xfff1f8fc, MUTED=0xffbfd4dc, MINT=0xff9cf0da, INK=0xff09251f;
    final ScrollView root;
    final Button qrButton,reconnect,back,stop,shareDiagnostics,update;
    final android.widget.Switch tripVoiceMute;
    final TextView status,gateStatus,connectionBadge;
    final FrameLayout gate;
    final CarPairCodeView qr;
    private final TextView scanTitle,timer,guideTitle,gateTitle,gateHelp;
    private final TextView diagnosticsText,deviceNote;
    private final Button[] tabs=new Button[4];
    private final View[] panes=new View[4];
    private int selected;
    private final Context c;
    private final Typeface face;
    private final boolean preview;
    private boolean linked,saved;
    private long expires;
    private final Runnable clock=new Runnable(){
        @Override public void run(){
            if(!qr.hasCode())return;
            long left=expires-SystemClock.elapsedRealtime();
            if(left<=0){
                code(null,0);
                message("انتهت صلاحية الرمز. اضغط عرض الرمز لتجديده.");
                return;
            }
            long seconds=(left+999)/1000;
            timer.setText(String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60));
            root.postDelayed(this,Math.max(30,(left-1)%1000+1));
        }
    };

    CarSettingsView(Context c,Runnable wifi,Runnable openSetup,Runnable exit){
        this(c,wifi,openSetup,exit,false);
    }

    CarSettingsView(Context c,Runnable wifi,Runnable openSetup,Runnable exit,boolean preview){
        this.c=c;this.preview=preview;
        Typeface loaded=Typeface.DEFAULT;
        try{loaded=Typeface.createFromAsset(c.getAssets(),"Almarai-Regular.ttf");}catch(RuntimeException ignored){}
        face=loaded;
        int w=c.getResources().getConfiguration().screenWidthDp,h=c.getResources().getConfiguration().screenHeightDp;
        boolean wide=w>=455&&w>h;
        boolean compact=wide&&h<440;
        int margin=compact?11:18, size=compact?(w<560?14:15):18;
        root=new ScrollView(c);root.setFillViewport(true);root.setBackground(surface(0xff102b36,BG,0,0));
        rtl(root);
        LinearLayout page=col();
        page.setPadding(dp(margin),dp(compact?8:14),dp(margin),dp(compact?8:14));
        root.addView(page,new ScrollView.LayoutParams(-1,-2));

        LinearLayout title=row();title.setGravity(Gravity.CENTER_VERTICAL);
        back=button("رجوع",false,compact);back.setMinWidth(dp(compact?72:92));title.addView(back);
        TextView section=text("الاعدادات",size,TEXT,true);
        section.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);section.setPadding(dp(10),0,dp(10),0);
        title.addView(section,new LinearLayout.LayoutParams(0,-2,1));
        TextView brand=text("BASEL DRIVE OS",compact?12:15,MINT,true);
        brand.setLetterSpacing(.10f);brand.setTextDirection(View.TEXT_DIRECTION_LTR);title.addView(brand);
        put(page,title,0);
        tripVoiceMute=new android.widget.Switch(c);
        tripVoiceMute.setText("كتم صوت بداية الرحلة والوصول");
        tripVoiceMute.setTextColor(TEXT);
        tripVoiceMute.setTextSize(compact?14:17);
        tripVoiceMute.setTypeface(face);
        tripVoiceMute.setMinHeight(dp(48));
        tripVoiceMute.setPadding(dp(8),0,dp(8),0);
        tripVoiceMute.setEnabled(!preview);
        put(page,tripVoiceMute,6);
        LinearLayout tabBar=row();
        String[] names={"الاقتران","التحديثات","تشخيص الشاشة","قطع الربط"};
        for(int i=0;i<tabs.length;i++){
            final int index=i;
            tabs[i]=button(names[i],false,compact);
            tabs[i].setOnClickListener(v->select(index));
            addAction(tabBar,tabs[i],true,i==0?0:6);
        }
        put(page,tabBar,compact?6:10);

        LinearLayout body=wide?row():col();
        LinearLayout.LayoutParams bodySlot=new LinearLayout.LayoutParams(-1,wide?0:-2,wide?1:0);
        bodySlot.topMargin=dp(compact?8:12);page.addView(body,bodySlot);

        LinearLayout guide=col();guide.setGravity(Gravity.CENTER_VERTICAL);
        guide.setPadding(dp(margin),dp(compact?7:15),dp(margin),dp(compact?7:15));
        guide.setBackground(surface(0xff1b3541,0xff10242e,BORDER,19));
        guideTitle=text("اربط هاتفك",compact?27:35,TEXT,true);
        guide.addView(guideTitle,new LinearLayout.LayoutParams(-1,-2));
        connectionBadge=text("",size,MINT,true);put(guide,connectionBadge,compact?3:6);
        put(guide,step("01","وصل الشاشة على Hotspot الهاتف",size),compact?6:13);
        put(guide,step("02","افتح Companion على الهاتف",size),compact?4:8);
        status=text("اعمل الاقتران والسيارة واقفة.",compact?13:16,MUTED,false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setMaxLines(2);status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        put(guide,status,compact?5:10);
        LinearLayout actions=wide?row():col();
        Button wifiButton=button("شبكة Wi-Fi",false,compact);wifiButton.setOnClickListener(v->wifi.run());
        reconnect=button("اعادة الاتصال",false,compact);
        qrButton=button("عرض رمز QR",true,compact);
        addAction(actions,wifiButton,wide,0);
        addAction(actions,reconnect,wide,compact?4:6);
        addAction(actions,qrButton,wide,compact?4:6);
        put(guide,actions,compact?6:11);

        LinearLayout stage=col();
        stage.setPadding(dp(margin),dp(compact?6:12),dp(margin),dp(compact?6:12));
        stage.setBackground(surface(0xff163541,0xff0a1d27,0xff39616a,19));
        LinearLayout scanHead=row();scanHead.setGravity(Gravity.CENTER_VERTICAL);
        scanTitle=text("",compact?18:23,TEXT,true);
        scanHead.addView(scanTitle,new LinearLayout.LayoutParams(0,-2,1));
        TextView badge=text("QR",compact?13:17,MINT,true);badge.setLetterSpacing(.12f);scanHead.addView(badge);
        put(stage,scanHead,0);
        qr=new CarPairCodeView(c);
        stage.addView(qr,wide?new LinearLayout.LayoutParams(-1,0,1):
                new LinearLayout.LayoutParams(-1,dp(Math.min(345,Math.max(190,w-36)))));
        timer=text("",size,MINT,true);timer.setGravity(Gravity.CENTER);timer.setTextDirection(View.TEXT_DIRECTION_LTR);
        put(stage,timer,0);
        if(wide){
            guide.setMinimumHeight(dp(compact?204:280));
            stage.setMinimumHeight(dp(compact?204:280));
            LinearLayout.LayoutParams column=new LinearLayout.LayoutParams(0,-1,1);
            column.setMarginEnd(dp(compact?8:12));body.addView(guide,column);
            body.addView(stage,new LinearLayout.LayoutParams(0,-1,1.17f));
        }else{put(body,guide,0);put(body,stage,10);}

        panes[0]=body;
        LinearLayout release=tabPane(page,margin,"تحديثات Drive OS",(preview?"اصدار السيارة المعروض: "+VehiclePreviewFrames.CAR_VERSION:"اصدار السيارة الحالي: "+BuildConfig.VERSION_NAME));
        update=button("فحص التحديثات",true,compact);put(release,update,12);
        panes[1]=release;
        LinearLayout diagnostic=tabPane(page,margin,"تشخيص الشاشة","مواصفات الشاشة والاشياء اللي ممكن تحتاج تفحصها.");
        diagnosticsText=text("",compact?14:17,MUTED,false);
        diagnosticsText.setLineSpacing(dp(4),1f);put(diagnostic,diagnosticsText,10);
        shareDiagnostics=button("مشاركة التقرير",false,compact);put(diagnostic,shareDiagnostics,14);
        panes[2]=diagnostic;
        LinearLayout unlink=tabPane(page,margin,"قطع ربط الهاتف","قطع الربط بيمسح الاقتران المحفوظ. اذا انقطع الـWi-Fi بس، استعمل اعادة الاتصال من تبويب الاقتران.");
        deviceNote=text("",size,MINT,true);put(unlink,deviceNote,10);
        stop=button("قطع ربط الهاتف",false,compact);put(unlink,stop,12);
        panes[3]=unlink;

        gate=new FrameLayout(c);gate.setBackground(surface(0xff122b37,BG,0,0));rtl(gate);gate.setVisibility(View.GONE);
        ScrollView modalScroll=new ScrollView(c);
        gate.addView(modalScroll,new FrameLayout.LayoutParams(dp(Math.min(560,w-20)),-2,Gravity.CENTER));
        LinearLayout modal=col();
        modal.setBackground(surface(PANEL,0xff0b2027,BORDER,18));
        modal.setPadding(dp(20),dp(13),dp(20),dp(13));
        modalScroll.addView(modal,new ScrollView.LayoutParams(-1,-2));
        put(modal,text("اتصال الهاتف",16,MINT,true),0);
        gateTitle=text("اربط هاتفك للمتابعة",wide?31:25,TEXT,true);
        gateTitle.setFocusableInTouchMode(true);put(modal,gateTitle,3);
        gateHelp=text("لوحة القيادة بتفتح اول ما يرجع اتصال Companion.",17,MUTED,false);put(modal,gateHelp,4);
        gateStatus=text("بانتظار الهاتف",16,TEXT,true);gateStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);put(modal,gateStatus,5);
        Button setup=button("فتح شاشة الاقتران",true,compact);setup.setOnClickListener(v->openSetup.run());put(modal,setup,9);
        Button dismiss=button("خروج من Drive OS",false,compact);dismiss.setOnClickListener(v->exit.run());put(modal,dismiss,6);
        gate.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(gate.getVisibility()==View.VISIBLE&&!gate.hasFocus())gateTitle.requestFocus();
        });
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){if(qr.hasCode()){root.removeCallbacks(clock);clock.run();}}
            public void onViewDetachedFromWindow(View v){root.removeCallbacks(clock);}
        });
        select(0);connection(false,false);
    }

    boolean pairingSelected(){return selected==0;}
    void openPairing(){select(0);}
    private void select(int index){
        selected=index;
        for(int i=0;i<tabs.length;i++){
            boolean active=i==index;
            panes[i].setVisibility(active?View.VISIBLE:View.GONE);
            tabs[i].setSelected(active);
            tabs[i].setBackground(buttonBackground(active));
            tabs[i].setTextColor(active?INK:TEXT);
        }
        if(index==2&&diagnosticsText.length()==0)
            diagnosticsText.setText(preview?"النتائج بتظهر هون لما تفحص شاشة السيارة. ما قرأنا بيانات الموبايل.":Diagnostics.report(c));
        root.post(()->root.scrollTo(0,0));
    }
    private LinearLayout tabPane(LinearLayout parent,int margin,String title,String detail){
        LinearLayout pane=col();
        pane.setGravity(Gravity.TOP|Gravity.RIGHT);
        pane.setPadding(dp(margin),dp(margin),dp(margin),dp(margin));
        pane.setBackground(surface(0xff163541,0xff0a1d27,BORDER,19));
        put(pane,text(title,27,TEXT,true),0);put(pane,text(detail,17,MUTED,false),9);
        put(parent,pane,10);return pane;
    }
    void connection(boolean connected,boolean saved){
        this.linked=connected;this.saved=saved;
        guideTitle.setText(saved?"الهاتف محفوظ":"اربط هاتفك");
        gateTitle.setText(saved?"بانتظار الهاتف المحفوظ":"اربط هاتفك للمتابعة");
        gateHelp.setText(saved?"شغل Hotspot على نفس الهاتف وافتح Companion. ما في داعي لرمز QR.":"بعد اول مسح للرمز، الهاتف بينحفظ والاتصال بيرجع تلقائيا.");
        connectionBadge.setText(linked?"●  الهاتف متصل":saved?"◌  بانتظار رجوع الاتصال":"◌  غير مقترن");
        connectionBadge.setTextColor(linked?MINT:0xffffd5a1);
        qr.linked(linked);
        deviceNote.setText(saved?"الهاتف مربوط":"ما في اقتران محفوظ");
        stop.setEnabled(saved);stop.setAlpha(saved?1f:.45f);
        reconnect.setVisibility(!linked&&saved&&!qr.hasCode()?View.VISIBLE:View.GONE);
        qrButton.setText(saved?"ربط هاتف جديد":"عرض رمز QR");
        updateStage();
    }
    void code(BitMatrix value,long deadline){
        root.removeCallbacks(clock);
        qr.setCode(value);expires=deadline;
        updateStage();
        if(value!=null&&root.isAttachedToWindow())clock.run();
    }
    private void updateStage(){
        boolean shown=qr.hasCode();
        scanTitle.setText(shown?"امسح الرمز من Companion":linked?"اقتران ناجح":"رمز الاقتران");
        timer.setText(shown?"":linked?"الربط محفوظ":saved?"الربط الحالي محفوظ":"بيظهر الرمز هون");
        qrButton.setText(shown?"تجديد الرمز":saved?"اقتران جديد":"عرض رمز QR");
    }
    void message(String value){
        if(!value.contentEquals(status.getText()))status.setText(value);
        if(!value.contentEquals(gateStatus.getText()))gateStatus.setText(value);
    }
    private int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private void rtl(View v){v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);}
    private GradientDrawable surface(int light,int dark,int stroke,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{light,dark});
        d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private LinearLayout col(){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);rtl(v);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.HORIZONTAL);rtl(v);return v;}
    private void put(LinearLayout parent,View child,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);parent.addView(child,p);
    }
    private void addAction(LinearLayout parent,View child,boolean wide,int gap){
        if(!wide){put(parent,child,gap);return;}
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMarginStart(dp(gap));parent.addView(child,p);
    }
    private LinearLayout step(String number,String words,int typeSize){
        LinearLayout step=row();step.setGravity(Gravity.CENTER_VERTICAL);
        TextView n=text(number,typeSize,MINT,true);n.setGravity(Gravity.CENTER);
        n.setTextDirection(View.TEXT_DIRECTION_LTR);
        n.setBackground(surface(0xff24444b,0xff17333b,BORDER,8));
        step.addView(n,new LinearLayout.LayoutParams(dp(typeSize*2),dp(typeSize*1.7f)));
        TextView copy=text(words,typeSize,TEXT,true);
        copy.setPaddingRelative(dp(8),0,0,0);step.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        return step;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView v=new TextView(c);v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);v.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);v.setPadding(0,dp(2),0,dp(2));
        v.setTypeface(face,bold?Typeface.BOLD:Typeface.NORMAL);return v;
    }
    private RippleDrawable buttonBackground(boolean primary){
        return new RippleDrawable(ColorStateList.valueOf(0x3860e5d2),
            primary?surface(0xffc5ffeb,0xff8de0ca,0,11):surface(0xff274353,0xff182f3d,BORDER,11),null);
    }
    private Button button(String label,boolean primary,boolean compact){
        Button b=new Button(c);b.setText(label);b.setMinHeight(dp(compact?45:52));b.setAllCaps(false);
        b.setMinimumWidth(0);b.setMinWidth(0);b.setTextSize(compact?15:17);b.setTypeface(face,Typeface.BOLD);
        b.setTextColor(primary?INK:TEXT);
        b.setBackground(buttonBackground(primary));
        b.setOnFocusChangeListener((v,has)->b.setAlpha(has?.88f:1f));
        b.setPadding(dp(6),dp(7),dp(6),dp(7));return b;
    }
}
