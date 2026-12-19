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
    private static boolean fixed(String key){return "home".equals(key)||"work".equals(key);}
    static java.util.List<FavoritePlaces> saved(Context c){
        try{return FavoritePlaces.read(new org.json.JSONArray(prefs(c).getString("favorites","[]")),true);}
        catch(org.json.JSONException ignored){return new java.util.ArrayList<>();}
    }
    private static String address(Context c,String slot){
        if(fixed(slot))return prefs(c).getString(slot,"");
        FavoritePlaces o=FavoritePlaces.find(saved(c),slot);return o==null?"":o.address;
    }
    private static String label(Context c,String key){
        if(fixed(key))return "home".equals(key)?"البيت":"الشغل";
        FavoritePlaces o=FavoritePlaces.find(saved(c),key);return o==null?"وجهة محفوظة":o.name;
    }
    static boolean has(Context c,String slot){return !address(c,slot).isEmpty();}
    static org.json.JSONArray summaries(Context c){return FavoritePlaces.json(saved(c),false);}
    private static void write(Activity a,java.util.List<FavoritePlaces> items){
        prefs(a).edit().putString("favorites",FavoritePlaces.json(items,true).toString()).apply();
    }
    static void favorites(Activity a){
        java.util.List<FavoritePlaces> items=saved(a);
        String[] lines=new String[items.size()];for(int i=0;i<lines.length;i++)lines[i]=items.get(i).display();
        AlertDialog.Builder list=new AlertDialog.Builder(a).setTitle("الاماكن المفضلة")
            .setNegativeButton("رجوع",(d,w)->settings(a));
        if(lines.length>0)list.setItems(lines,(d,w)->editFavorite(a,items.get(w)));
        else list.setMessage("ما في اماكن مفضلة محفوظة");
        if(items.size()<FavoritePlaces.LIMIT)list.setPositiveButton("اضافة مكان",(d,w)->editFavorite(a,null));
        list.show();
    }
    private static void editFavorite(Activity a,FavoritePlaces existing){
        LinearLayout form=new LinearLayout(a);form.setOrientation(LinearLayout.VERTICAL);form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad=Math.round(a.getResources().getDisplayMetrics().density*18);form.setPadding(pad,0,pad,0);
        EditText n=field(a,form,"اسم المكان",existing==null?"":existing.name);
        n.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        EditText addr=field(a,form,"العنوان او احداثيات الدبوس",existing==null?"":existing.address);
        android.widget.Spinner icon=new android.widget.Spinner(a);
        icon.setContentDescription("ايقونة المكان");
        android.widget.ArrayAdapter<String> options=new android.widget.ArrayAdapter<>(a,android.R.layout.simple_spinner_item,FavoritePlaces.ICON_NAMES);
        options.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);icon.setAdapter(options);
        icon.setSelection(existing==null?0:FavoritePlaces.iconIndex(existing.icon));form.addView(icon,new LinearLayout.LayoutParams(-1,-2));
        android.widget.ScrollView scroll=new android.widget.ScrollView(a);scroll.addView(form);
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(existing==null?"اضافة مكان مفضل":"تعديل مكان مفضل").setView(scroll)
            .setNegativeButton("الغاء",(d,w)->favorites(a)).setPositiveButton("حفظ",null);
        if(existing!=null)b.setNeutralButton("حذف",(d,w)->new AlertDialog.Builder(a).setTitle("حذف "+existing.name+"؟")
            .setNegativeButton("الغاء",(x,y)->favorites(a)).setPositiveButton("حذف",(x,y)->{
              java.util.List<FavoritePlaces> updated=saved(a);FavoritePlaces removed=FavoritePlaces.find(updated,existing.id);if(removed!=null)updated.remove(removed);write(a,updated);favorites(a);}).show());
        AlertDialog dialog=b.create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String inputName=FavoritePlaces.name(n.getText().toString()),target=DestinationText.parse(addr.getText().toString());
            if(inputName.isEmpty()){n.setError("اكتب اسم المكان");return;}
            if(target.isEmpty()){addr.setError("اكتب عنوان او احداثيات صحيحة");return;}
            java.util.List<FavoritePlaces> updated=saved(a);
            FavoritePlaces before=existing==null?null:FavoritePlaces.find(updated,existing.id);
            if(existing!=null&&before==null)return;
            if(before==null&&updated.size()>=FavoritePlaces.LIMIT)return;
            String id=before!=null&&before.address.equals(target)?before.id:java.util.UUID.randomUUID().toString().replace("-","");
            FavoritePlaces item=new FavoritePlaces(id,inputName,FavoritePlaces.icon(icon.getSelectedItemPosition()),target);
            if(before==null)updated.add(item);else updated.set(updated.indexOf(before),item);
            write(a,updated);dialog.dismiss();favorites(a);
        }));
        dialog.show();
    }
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
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("البيت والشغل").setView(fields)
            .setNeutralButton("المفضلة",(x,y)->favorites(a))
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
        if(!has(c,slot))return "missing";
        if(!MapsNavigation.allowed(c))return "access";
        if(MapsNavigation.read()!=null)return "active";
        if(maps(address(c,slot)).resolveActivity(c.getPackageManager())==null)return "no_maps";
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
        b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle("ابدأ الملاحة: "+label(c,slot))
            .setContentText("اكبس لفتح خرائط Google").setVisibility(Notification.VISIBILITY_PRIVATE)
            .setContentIntent(pi).setAutoCancel(true).setOnlyAlertOnce(true);
        try{nm.notify(NOTIFICATION,b.build());return "confirm";}catch(RuntimeException ignored){return "foreground";}
    }
    static boolean open(Activity a,String slot){
        if(!has(a,slot)||!CompanionSync.linked||CompanionSync.remembered(a)==null||!MapsNavigation.allowed(a)||MapsNavigation.read()!=null)return false;
        try{a.startActivity(maps(address(a,slot)));return true;}
        catch(RuntimeException ignored){Toast.makeText(a,"تعذر فتح خرائط Google",Toast.LENGTH_SHORT).show();return false;}
    }
    static void cancel(Context c){
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(nm!=null)nm.cancel(NOTIFICATION);
    }
}
