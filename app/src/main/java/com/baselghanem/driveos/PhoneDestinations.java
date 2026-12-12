package com.baselghanem.driveos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

final class PhoneDestinations {
    private static final int NOTIFICATION=2311;
    private static final String CHANNEL="drive_trip_request";
    private static MainActivity foreground;
    private PhoneDestinations(){}
    static void visible(MainActivity a){foreground=a;}
    static void hidden(MainActivity a){if(foreground==a)foreground=null;}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("drive_destinations",0);}
    private static boolean isSlot(String key){return "home".equals(key)||"work".equals(key);}
    private static String label(String key){return "home".equals(key)?"البيت":"الشغل";}
    static boolean has(Context c,String slot){return isSlot(slot)&&!prefs(c).getString(slot,"").isEmpty();}
    private static Intent maps(String address){
        return new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+Uri.encode(address)+"&mode=d"))
            .setPackage("com.google.android.apps.maps").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    static void settings(Activity a){
        LinearLayout fields=new LinearLayout(a);fields.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(a.getResources().getDisplayMetrics().density*20);
        fields.setPadding(pad,pad/2,pad,0);fields.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView note=new TextView(a);
        note.setText("انسخ عنوان البيت والشغل من حساب Google والصق كل واحد بمكانه. بتقدر كمان تلصق احداثيات الدبوس او رابط خرائط كامل فيه العنوان. العناوين بتضل بهالتلفون.");
        note.setTextSize(15);fields.addView(note);
        EditText h=field(a,fields,"عنوان البيت",prefs(a).getString("home",""));
        EditText w=field(a,fields,"عنوان الشغل",prefs(a).getString("work",""));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("اختصارات البيت والشغل").setView(fields)
            .setPositiveButton("حفظ",null).setNegativeButton("الغاء",null).create();
        dialog.setOnShowListener(d->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String hv=h.getText().toString().trim(),wv=w.getText().toString().trim();
                String home=DestinationText.parse(hv),work=DestinationText.parse(wv);
                if(!hv.isEmpty()&&home.isEmpty()){h.setError("الصق العنوان نفسه او احداثيات الدبوس، مش رابط مختصر");return;}
                if(!wv.isEmpty()&&work.isEmpty()){w.setError("الصق العنوان نفسه او احداثيات الدبوس، مش رابط مختصر");return;}
                prefs(a).edit().putString("home",home).putString("work",work).apply();
                dialog.dismiss();
                if((!home.isEmpty()||!work.isEmpty())&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                    new AlertDialog.Builder(a).setTitle("تأكيد فتح الخرائط")
                        .setMessage("اذا Companion بالخلفية، اشعار واحد بخليك تفتح الملاحة من التلفون. اذا هو قدامك، الزر من السيارة بيفتحها دغري.")
                        .setPositiveButton("السماح بالاشعار",(di,j)->a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},28))
                        .setNegativeButton("لاحقا",null).show();
            });
        });dialog.show();
    }
    private static EditText field(Activity a,LinearLayout fields,String hint,String existing){
        EditText t=new EditText(a);t.setTextSize(16);t.setSingleLine(true);t.setHint(hint);t.setText(existing);
        t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);fields.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    static String launch(Context c,String slot){
        if(!isSlot(slot)||!has(c,slot))return "missing";
        if(!MapsNavigation.allowed(c))return "access";
        if(MapsNavigation.read()!=null)return "active";
        if(maps(prefs(c).getString(slot,"")).resolveActivity(c.getPackageManager())==null)return "no_maps";
        KeyguardManager keyguard=(KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
        MainActivity a=foreground;
        if(a!=null&&a.hasWindowFocus()&&(keyguard==null||!keyguard.isKeyguardLocked())){
            return open(a,slot)?"opened":"no_maps";
        }
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm==null||(Build.VERSION.SDK_INT>=24&&!nm.areNotificationsEnabled())||
            (Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED))return "foreground";
        if(Build.VERSION.SDK_INT>=26){
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"فتح الملاحة من السيارة",NotificationManager.IMPORTANCE_DEFAULT));
            if(nm.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)return "foreground";
        }
        Intent tap=new Intent(c,DestinationLaunchActivity.class).putExtra("slot",slot)
            .putExtra("expires",SystemClock.elapsedRealtime()+25_000L);
        PendingIntent pi=PendingIntent.getActivity(c,2311,tap,PendingIntent.FLAG_CANCEL_CURRENT|PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_ONE_SHOT);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL).setTimeoutAfter(25_000L):new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle("ابدأ الملاحة: "+label(slot))
            .setContentText("اكبس لفتح خرائط Google").setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(pi).setAutoCancel(true).setOnlyAlertOnce(true);
        try{nm.notify(NOTIFICATION,b.build());return "confirm";}catch(RuntimeException ignored){return "foreground";}
    }
    static boolean open(Activity a,String slot){
        if(!has(a,slot)||!CompanionSync.linked||CompanionSync.remembered(a)==null||!MapsNavigation.allowed(a)||MapsNavigation.read()!=null)return false;
        try{a.startActivity(maps(prefs(a).getString(slot,"")));return true;}
        catch(RuntimeException ignored){Toast.makeText(a,"تعذر فتح خرائط Google",Toast.LENGTH_SHORT).show();return false;}
    }
    static void cancel(Context c){
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null)nm.cancel(NOTIFICATION);
    }
}
