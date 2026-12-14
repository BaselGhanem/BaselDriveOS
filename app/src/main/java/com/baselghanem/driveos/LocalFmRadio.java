package com.baselghanem.driveos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Opens an explicitly selected, launcher-visible FM app on the head unit. */
final class LocalFmRadio {
    private static final String COMPONENT="fm_launcher_component";
    private static final Pattern FM=Pattern.compile("(^|[^a-z0-9])fm([^a-z0-9]|$)");
    private final Activity activity;
    private final SharedPreferences prefs;

    LocalFmRadio(Activity activity){
        this.activity=activity;
        prefs=activity.getSharedPreferences("drive_car_options",0);
    }

    boolean hasSupportedLauncher(){
        if(!BuildConfig.IS_CAR)return false;
        String remembered=prefs.getString(COMPONENT,"");
        for(Target target:launchers())
            if((target.suggested&&target.system)||target.component.flattenToString().equals(remembered))return true;
        return false;
    }

    void open(){open(true);}
    void openSupported(){open(false);}

    private void open(boolean allowOther){
        if(!BuildConfig.IS_CAR)return;
        List<Target> installed=launchers();
        String remembered=prefs.getString(COMPONENT,"");
        for(Target target:installed){
            if(target.component.flattenToString().equals(remembered)){
                if(launch(target))return;
                prefs.edit().remove(COMPONENT).apply();
                break;
            }
        }
        choose(installed,false,allowOther);
    }

    void change(){
        if(BuildConfig.IS_CAR)choose(launchers(),false,true);
    }

    private void choose(List<Target> installed,boolean showAll,boolean allowOther){
        List<Target> choices=new ArrayList<>();
        for(Target target:installed)
            if(showAll||(target.suggested&&(allowOther||target.system)))choices.add(target);
        if(choices.isEmpty()){
            if(allowOther&&!showAll&&!installed.isEmpty()){
                CockpitMotion.show(new AlertDialog.Builder(activity)
                    .setTitle("راديو السيارة FM")
                    .setMessage("ما لقينا تطبيق راديو باسم معروف. اذا الراديو بيظهر بقائمة تطبيقات الشاشة، اختاره من التطبيقات.")
                    .setPositiveButton("عرض تطبيقات الشاشة",(d,w)->choose(installed,true,true))
                    .setNegativeButton("الغاء",null));
                return;
            }
            CockpitMotion.show(new AlertDialog.Builder(activity)
                .setTitle("راديو السيارة FM")
                .setMessage("الشاشة ما عرضت تطبيق راديو منفصل ممكن نفتحه من هون. فيك تستخدم زر الراديو الاصلي اذا موجود.")
                .setPositiveButton("تمام",null));
            return;
        }
        Collections.sort(choices,Comparator.comparing((Target t)->!t.suggested)
            .thenComparing(t->!t.system).thenComparing(t->t.label,String.CASE_INSENSITIVE_ORDER)
            .thenComparing(t->t.component.flattenToString()));
        String[] labels=new String[choices.size()];
        for(int i=0;i<choices.size();i++){
            Target target=choices.get(i);
            boolean same=false;
            for(int j=0;j<choices.size();j++)
                if(j!=i&&target.label.equals(choices.get(j).label)){same=true;break;}
            labels[i]=same?target.label+" • "+target.component.getPackageName():target.label;
        }
        AlertDialog.Builder dialog=new AlertDialog.Builder(activity)
            .setTitle(showAll?"اختار تطبيق FM من الشاشة":"اختار تطبيق راديو السيارة")
            .setItems(labels,(d,index)->{
                Target target=choices.get(index);
                if(launch(target))prefs.edit().putString(COMPONENT,target.component.flattenToString()).apply();
            }).setNegativeButton("الغاء",null);
        if(allowOther&&!showAll&&choices.size()<installed.size())
            dialog.setNeutralButton("باقي التطبيقات",(d,w)->choose(installed,true,true));
        CockpitMotion.show(dialog);
    }

    private List<Target> launchers(){
        PackageManager pm=activity.getPackageManager();
        List<Target> list=new ArrayList<>();
        Set<ComponentName> seen=new HashSet<>();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        try{
            for(ResolveInfo info:pm.queryIntentActivities(query,0)){
                ActivityInfo ai=info.activityInfo;
                if(ai==null||!ai.exported||!ai.enabled||ai.applicationInfo==null||!ai.applicationInfo.enabled||
                    ai.packageName.equals(activity.getPackageName()))continue;
                ComponentName component=new ComponentName(ai.packageName,ai.name);
                if(!seen.add(component))continue;
                CharSequence text=info.loadLabel(pm);
                String label=text==null||text.toString().trim().isEmpty()?ai.packageName:text.toString().trim();
                boolean system=(ai.applicationInfo.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
                list.add(new Target(component,label,system,looksLikeRadio(label,ai.packageName)));
            }
        }catch(RuntimeException ignored){ /* Unsupported launcher visibility: fail closed. */ }
        return list;
    }

    static boolean looksLikeRadio(String label,String packageName){
        String l=label.toLowerCase(Locale.ROOT);
        String p=packageName.toLowerCase(Locale.ROOT);
        return l.contains("radio")||l.contains("rádio")||l.contains("радио")||l.contains("راديو")||
            l.contains("مذياع")||l.contains("收音机")||l.contains("ラジオ")||FM.matcher(l).find()||
            p.contains("fmradio")||p.endsWith(".radio")||p.contains(".radio.")||p.endsWith(".fm");
    }

    private boolean launch(Target target){
        try{
            activity.startActivity(Intent.makeMainActivity(target.component));
            return true;
        }catch(RuntimeException unavailable){
            Toast.makeText(activity,"تعذر فتح التطبيق. اختار تطبيق الراديو الاصلي.",Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    private static final class Target {
        final ComponentName component;
        final String label;
        final boolean system,suggested;
        Target(ComponentName component,String label,boolean system,boolean suggested){
            this.component=component;this.label=label;this.system=system;this.suggested=suggested;
        }
    }
}
