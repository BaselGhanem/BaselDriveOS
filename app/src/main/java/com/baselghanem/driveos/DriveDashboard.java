package com.baselghanem.driveos;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class DriveDashboard {
 private final Activity a;
 private final LinearLayout root;
 private TextView clock, date, battery, charging, gps, speed, state, age;
 private final int teal=0xff54d9cf, white=0xfff2f6f7, muted=0xff8fa8b4;
 DriveDashboard(Activity a,Runnable setup,Runnable update,Runnable maps,Runnable disconnect){
  this.a=a;root=column();root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setPadding(dp(26),dp(20),dp(26),dp(20));root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff13282d,0xff0a111a,0xff080b10}));
  LinearLayout top=row();root.addView(top,new LinearLayout.LayoutParams(-1,-2));LinearLayout brand=column();top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  TextView logo=text("BASEL  DRIVE OS",25,white,true);logo.setLetterSpacing(.10f);brand.addView(logo);brand.addView(text("Designed by Basel Ghanem",13,muted,false));
  state=text("●  بانتظار الهاتف",16,teal,true);state.setGravity(Gravity.CENTER);state.setPadding(dp(18),dp(10),dp(18),dp(10));state.setBackground(bg(0xff193d3e,20));top.addView(state);
  LinearLayout content=row();LinearLayout.LayoutParams fill=new LinearLayout.LayoutParams(-1,0,1);fill.topMargin=dp(16);fill.bottomMargin=dp(12);root.addView(content,fill);
  LinearLayout hero=panel();content.addView(hero,new LinearLayout.LayoutParams(0,-1,1.35f));hero.addView(text("مساحتك الشخصية",17,teal,true));clock=text("--:--",72,white,true);hero.addView(clock);date=text("—",20,muted,false);hero.addView(date);hero.addView(new View(a),new LinearLayout.LayoutParams(1,0,1));
  hero.addView(text("سرعة GPS  •  من الهاتف",16,muted,false));speed=text("— كم/س",36,white,true);hero.addView(speed);
  LinearLayout cards=column();LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-1,1);right.setMarginStart(dp(12));content.addView(cards,right);
  LinearLayout power=panel();cards.addView(power,new LinearLayout.LayoutParams(-1,0,1));power.addView(text("بطارية الهاتف",16,muted,false));battery=text("—",45,white,true);power.addView(battery);charging=text("بانتظار الاتصال",16,teal,false);power.addView(charging);
  LinearLayout location=panel();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,0,1);lp.topMargin=dp(12);cards.addView(location,lp);location.addView(text("الموقع من الهاتف",16,muted,false));gps=text("غير متاح",24,white,true);location.addView(gps);age=text("—",14,muted,false);location.addView(age);
  LinearLayout bar=row();root.addView(bar,new LinearLayout.LayoutParams(-1,-2));addAction(bar,"الملاحة على الهاتف",maps,true);addAction(bar,"الاقتران",setup,false);addAction(bar,"التحديثات",update,false);addAction(bar,"قطع الاتصال",disconnect,false);
  tick.run();
 }
 private final Runnable tick=new Runnable(){public void run(){if(a.isFinishing())return;Date now=new Date();clock.setText(new SimpleDateFormat("HH:mm",Locale.US).format(now));date.setText(new SimpleDateFormat("EEEE، d MMMM yyyy",new Locale("ar","JO")).format(now));root.postDelayed(this,1000);}};
 View view(){return root;}
 void close(){root.removeCallbacks(tick);}
 void offline(String status){state.setText("●  "+status);state.setTextColor(0xfff5ca86);battery.setText("—");charging.setText("غير متصل");gps.setText("غير متاح");age.setText("—");speed.setText("— كم/س");}
 void data(JSONObject d){state.setText("●  متصل بشكل امن");state.setTextColor(teal);int p=d.optInt("battery",-1);battery.setText(p>=0&&p<=100?p+"%":"—");charging.setText(d.optBoolean("charging")?"قيد الشحن":"من بطارية الهاتف");
  if(d.has("lat")&&d.has("lon")){gps.setText("موقع متاح");age.setText("عمر القراءة: "+d.optLong("ageSeconds")+" ث");}else{gps.setText("غير متاح");age.setText("الموقع غير مصرح او قديم");}speed.setText(d.has("speedKmh")?String.format(Locale.US,"%.0f كم/س",d.optDouble("speedKmh")):"— كم/س");}
 private int dp(int x){return (int)(x*a.getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout column(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private LinearLayout panel(){LinearLayout l=column();l.setPadding(dp(22),dp(16),dp(22),dp(16));l.setBackground(bg(0xff15242c,24));return l;}
 private GradientDrawable bg(int c,int radius){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(radius));return g;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(a);t.setText(s);t.setTextColor(color);t.setTextSize(size);t.setIncludeFontPadding(false);t.setPadding(0,dp(3),0,dp(3));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private void addAction(LinearLayout l,String name,Runnable click,boolean main){Button b=new Button(a);b.setText(name);b.setTextColor(white);b.setTextSize(16);b.setAllCaps(false);b.setBackground(bg(main?0xff087e80:0xff20343c,15));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(60),1);p.setMarginStart(dp(6));p.setMarginEnd(dp(6));l.addView(b,p);b.setOnClickListener(v->click.run());}
}
