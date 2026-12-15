package com.baselghanem.driveos;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Automotive settings and a separate modal surface for an unlinked dashboard. */
final class CarSettingsView {
    private static final int BACK=0xff0b151e, PANEL=0xff142635, BORDER=0xff304c5d,
        TEXT=0xfff1f8fc, MUTED=0xffbfcede, MINT=0xff9cead8, INK=0xff092521;
    final ScrollView root;
    final Button qrButton, reconnect, back, stop, diagnostics, update;
    final ImageView qr;
    final TextView status, gateStatus, connectionBadge;
    final FrameLayout gate;
    private final Context c;

    CarSettingsView(Context c, Runnable wifi, Runnable openSetup, Runnable exit) {
        this.c=c;
        int w=Math.max(240,c.getResources().getConfiguration().screenWidthDp);
        int h=c.getResources().getConfiguration().screenHeightDp;
        boolean wide=w>=520;
        root=new ScrollView(c);root.setFillViewport(true);root.setBackgroundColor(BACK);rtl(root);
        LinearLayout page=col();page.setPadding(dp(wide?16:12),dp(12),dp(wide?16:12),dp(12));
        root.addView(page,new ScrollView.LayoutParams(-1,-2));
        LinearLayout title=row();LinearLayout heads=col();
        heads.addView(text("BASEL DRIVE OS",12,MINT,true));
        heads.addView(text("الاعدادات",wide?26:23,TEXT,true));
        title.addView(heads,new LinearLayout.LayoutParams(0,-2,1));
        back=button("رجوع",false);back.setMinWidth(dp(76));title.addView(back,new LinearLayout.LayoutParams(-2,-2));
        page.addView(title);gap(page,8);
        LinearLayout body=wide?row():col();page.addView(body,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout link=panel();
        link.addView(text("ربط الهاتف",20,TEXT,true));
        connectionBadge=text("غير متصل",14,MINT,true);link.addView(connectionBadge);
        link.addView(text("وصل الشاشة على Hotspot الهاتف، وافتح Companion. اعمل الربط والسيارة واقفة.",14,MUTED,false));
        status=text("بانتظار الهاتف",14,TEXT,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(dp(9),dp(7),dp(9),dp(7));status.setBackground(bg(0xff203847,BORDER,8));put(link,status,7);
        Button wifiButton=button("اعدادات Wi-Fi",false);wifiButton.setOnClickListener(v->wifi.run());put(link,wifiButton,7);
        reconnect=button("اعادة محاولة الاتصال",false);put(link,reconnect,6);

        LinearLayout scan=panel();
        scan.addView(text("رمز الاقتران",20,TEXT,true));
        scan.addView(text("بالـCompanion، اضغط مسح الرمز ووجه كاميرا الهاتف للشاشة.",14,MUTED,false));
        qrButton=button("عرض رمز QR",true);put(scan,qrButton,7);
        qr=new ImageView(c);qr.setScaleType(ImageView.ScaleType.FIT_CENTER);qr.setVisibility(View.GONE);
        qr.setContentDescription("رمز QR لربط الهاتف بالسيارة");
        int qrSide=Math.max(112,Math.min(246,Math.min(wide?w/2-65:w-60,h-143)));
        LinearLayout.LayoutParams square=new LinearLayout.LayoutParams(dp(qrSide),dp(qrSide));
        square.topMargin=dp(7);square.gravity=Gravity.CENTER_HORIZONTAL;scan.addView(qr,square);
        if(wide){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMarginEnd(dp(10));body.addView(link,lp);body.addView(scan,new LinearLayout.LayoutParams(0,-2,1));
        }else{put(body,link,0);put(body,scan,9);}

        LinearLayout extras=wide?row():col();
        stop=button("قطع الربط",false);diagnostics=button("تشخيص الجهاز",false);update=button("فحص التحديثات",false);
        for(Button b:new Button[]{stop,diagnostics,update}){
            if(wide){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMarginEnd(dp(6));extras.addView(b,p);}
            else put(extras,b,4);
        }
        put(page,extras,9);

        gate=new FrameLayout(c);gate.setBackgroundColor(0xff0b151e);rtl(gate);
        gate.setVisibility(View.GONE);
        ScrollView modalScroll=new ScrollView(c);
        FrameLayout.LayoutParams modalLayout=new FrameLayout.LayoutParams(Math.min(dp(500),dp(w-20)),-2,Gravity.CENTER);
        gate.addView(modalScroll,modalLayout);
        LinearLayout modal=panel();modal.setPadding(dp(15),dp(12),dp(15),dp(12));modalScroll.addView(modal,new ScrollView.LayoutParams(-1,-2));
        modal.addView(text("اتصال الهاتف",12,MINT,true));
        TextView gateTitle=text("اربط هاتفك للمتابعة",wide?24:22,TEXT,true);
        gateTitle.setFocusableInTouchMode(true);modal.addView(gateTitle);
        modal.addView(text("لوحة القيادة مقفلة لغاية ما يرجع اتصال Companion. اركن السيارة قبل الربط.",14,MUTED,false));
        gateStatus=text("بانتظار الهاتف",14,TEXT,true);gateStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);put(modal,gateStatus,3);
        Button setup=button("فتح اعدادات الربط",true);setup.setOnClickListener(v->openSetup.run());put(modal,setup,7);
        Button dismissApp=button("خروج من Drive OS",false);dismissApp.setOnClickListener(v->exit.run());put(modal,dismissApp,4);
        gate.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(gate.getVisibility()==View.VISIBLE&&!gate.hasFocus())gateTitle.requestFocus();
        });
    }

    void connection(boolean linked, boolean saved) {
        connectionBadge.setText(linked?"متصل بالهاتف":saved?"بانتظار رجوع الاتصال":"غير مقترن");
        connectionBadge.setTextColor(linked?MINT:0xffffd898);
        stop.setVisibility(linked?View.VISIBLE:View.GONE);
        diagnostics.setVisibility(linked?View.VISIBLE:View.GONE);
        update.setVisibility(linked?View.VISIBLE:View.GONE);
        reconnect.setVisibility(!linked&&saved?View.VISIBLE:View.GONE);
    }
    void message(String value) {
        if(!value.contentEquals(status.getText())) status.setText(value);
        if(!value.contentEquals(gateStatus.getText())) gateStatus.setText(value);
    }
    private int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private void rtl(View v){v.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);}
    private GradientDrawable bg(int fill,int stroke,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private LinearLayout col(){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);rtl(v);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.TOP);rtl(v);return v;}
    private LinearLayout panel(){LinearLayout v=col();v.setBackground(bg(PANEL,BORDER,11));v.setPadding(dp(12),dp(9),dp(12),dp(9));return v;}
    private void gap(LinearLayout l,int d){l.addView(new View(c),new LinearLayout.LayoutParams(-1,dp(d)));}
    private void put(LinearLayout l,View v,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(margin);l.addView(v,p);}
    private TextView text(String s,int size,int color,boolean bold){
        TextView v=new TextView(c);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTextDirection(View.TEXT_DIRECTION_LOCALE);v.setPadding(0,dp(2),0,dp(3));if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private Button button(String label,boolean primary){
        Button b=new Button(c);b.setText(label);b.setMinHeight(dp(44));b.setAllCaps(false);b.setTextSize(15);
        b.setTextColor(primary?INK:Color.WHITE);b.setBackground(bg(primary?MINT:0xff223748,primary?0:BORDER,8));b.setPadding(dp(9),dp(6),dp(9),dp(6));return b;
    }
}
