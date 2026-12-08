package com.baselghanem.driveos;

import android.Manifest;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.StatFs;
import android.util.DisplayMetrics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only snapshot. Declared capabilities are never reported as tested. */
public final class Diagnostics {
    private Diagnostics() {}

    public enum Status {
        AVAILABLE("متاح"), DECLARED("معلن من الجهاز، غير مختبر"),
        PERMISSION_REQUIRED("يتطلب اذنا"), NOT_DECLARED("غير معلن من الجهاز"),
        RESTRICTED("مقيد"), NOT_TESTED("لم يختبر");
        public final String label;
        Status(String label) { this.label = label; }
    }

    public static final class Entry {
        public final String name;
        public final Status status;
        public final String detail;
        Entry(String name, Status status, String detail) {
            this.name = name; this.status = status; this.detail = detail;
        }
    }

    public static List<Entry> collect(Context context) {
        List<Entry> entries = new ArrayList<>();
        PackageManager pm = context.getPackageManager();
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        int orientation = context.getResources().getConfiguration().orientation;
        add(entries, "الجهاز", Status.AVAILABLE, clean(Build.MANUFACTURER) + " " + clean(Build.MODEL));
        add(entries, "اندرويد", Status.AVAILABLE, clean(Build.VERSION.RELEASE) + " / API " + Build.VERSION.SDK_INT);
        add(entries, "المعالج", Status.AVAILABLE, clean(android.text.TextUtils.join(", ", Build.SUPPORTED_ABIS)) + " / " + Runtime.getRuntime().availableProcessors() + " cores");
        add(entries, "مساحة عرض التطبيق", Status.AVAILABLE, metrics.widthPixels + " × " + metrics.heightPixels + " px · " + metrics.densityDpi + " dpi · " + (orientation == Configuration.ORIENTATION_LANDSCAPE ? "افقي" : orientation == Configuration.ORIENTATION_PORTRAIT ? "عمودي" : "غير محدد"));
        ActivityManager activity = context.getSystemService(ActivityManager.class);
        if (activity != null) {
            ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
            activity.getMemoryInfo(memory);
            add(entries, "الذاكرة", Status.AVAILABLE, mib(memory.availMem) + " متاح من " + mib(memory.totalMem) + (activity.isLowRamDevice() ? " · جهاز محدود الذاكرة" : ""));
            addGraphicsDetails(entries, activity);
        }
        try {
            StatFs storage = new StatFs(context.getFilesDir().getAbsolutePath());
            add(entries, "التخزين الداخلي", Status.AVAILABLE, mib(storage.getAvailableBytes()) + " متاح من " + mib(storage.getTotalBytes()));
        } catch (RuntimeException ex) {
            add(entries, "التخزين الداخلي", Status.NOT_TESTED, "تعذرت قراءة المساحة");
        }
        feature(entries, pm, "Bluetooth", PackageManager.FEATURE_BLUETOOTH);
        feature(entries, pm, "Bluetooth LE", PackageManager.FEATURE_BLUETOOTH_LE);
        feature(entries, pm, "Wi-Fi", PackageManager.FEATURE_WIFI);
        feature(entries, pm, "Wi-Fi Direct", PackageManager.FEATURE_WIFI_DIRECT);
        feature(entries, pm, "GPS", PackageManager.FEATURE_LOCATION_GPS);
        feature(entries, pm, "الميكروفون", PackageManager.FEATURE_MICROPHONE);
        feature(entries, pm, "دعم اخراج الصوت", PackageManager.FEATURE_AUDIO_OUTPUT);
        feature(entries, pm, "USB Host", PackageManager.FEATURE_USB_HOST);
        feature(entries, pm, "Android Automotive", PackageManager.FEATURE_AUTOMOTIVE);
        SensorManager sensors = context.getSystemService(SensorManager.class);
        if (sensors != null) add(entries, "المستشعرات الظاهرة للتطبيق", Status.AVAILABLE, String.valueOf(sensors.getSensorList(Sensor.TYPE_ALL).size()));
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (audio != null) add(entries, "مخارج الصوت المرئية", Status.AVAILABLE, audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).length + " · جودة التوجيه غير مختبرة");
        permission(entries, context, "اذن الموقع التقريبي", Manifest.permission.ACCESS_COARSE_LOCATION);
        permission(entries, context, "اذن الموقع الدقيق", Manifest.permission.ACCESS_FINE_LOCATION);
        permission(entries, context, "اذن الميكروفون", Manifest.permission.RECORD_AUDIO);
        permission(entries, context, "اذن جهات الاتصال", Manifest.permission.READ_CONTACTS);
        if (Build.VERSION.SDK_INT >= 31) {
            permission(entries, context, "اذن اتصال بلوتوث", Manifest.permission.BLUETOOTH_CONNECT);
            permission(entries, context, "اذن اكتشاف بلوتوث", Manifest.permission.BLUETOOTH_SCAN);
        }
        if (Build.VERSION.SDK_INT >= 33) {
            permission(entries, context, "اذن اجهزة Wi-Fi القريبة", Manifest.permission.NEARBY_WIFI_DEVICES);
            permission(entries, context, "اذن اشعارات التطبيق", Manifest.permission.POST_NOTIFICATIONS);
        }
        PowerManager power = context.getSystemService(PowerManager.class);
        if (power != null) add(entries, "تحسين البطارية", Status.AVAILABLE, power.isIgnoringBatteryOptimizations(context.getPackageName()) ? "التطبيق مستثنى من تحسين البطارية" : "التطبيق غير مستثنى؛ قيود الشركة المصنّعة غير مختبرة");
        add(entries, "المكالمات عبر Bluetooth HFP", Status.NOT_TESTED, "يلزم اختبار جهاز فعلي؛ لا يفترض وصول التطبيق لخدمة المصنع");
        add(entries, "MediaProjection", Status.NOT_TESTED, "تتطلب موافقة النظام لكل جلسة؛ لم يبدأ تسجيل الشاشة");
        add(entries, "MediaSession", Status.NOT_TESTED, "صلاحية التحكم في تطبيقات اخرى غير مثبتة");
        add(entries, "وضع المشغل الافتراضي", Status.NOT_TESTED, "يعتمد على نشاط HOME واختيار المستخدم وقيود الجهاز");
        add(entries, "ZLink", Status.NOT_TESTED, "اسم الحزمة يختلف حسب الشركة؛ عدم ظهوره ليس دليلا على عدم التثبيت");
        return Collections.unmodifiableList(entries);
    }

    /** Safe by construction: no contacts, coordinates, network identifiers or credentials. */
    public static String report(Context context) {
        StringBuilder result = new StringBuilder("BASEL DRIVE OS | تقرير التوافق\n");
        for (Entry entry : collect(context)) {
            result.append(entry.name).append(": ").append(entry.status.label)
                    .append(" · ").append(entry.detail).append('\n');
        }
        return result.toString();
    }

    /** Opens Android's chooser only on an explicit action in the caller. */
    public static Intent shareIntent(Context context) {
        Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, report(context));
        return Intent.createChooser(intent, "مشاركة تقرير التوافق");
    }

    private static void addGraphicsDetails(List<Entry> entries, ActivityManager activity) {
        android.content.pm.ConfigurationInfo config = activity.getDeviceConfigurationInfo();
        if (config != null) add(entries, "OpenGL ES المعلن", Status.DECLARED, config.getGlEsVersion());
    }
    private static void feature(List<Entry> entries, PackageManager pm, String label, String feature) {
        boolean declared = pm.hasSystemFeature(feature);
        add(entries, label, declared ? Status.DECLARED : Status.NOT_DECLARED, declared ? "مصرح به في Android" : "قد يلزم التحقق من جهاز المصنع");
    }
    private static void permission(List<Entry> entries, Context context, String label, String permission) {
        boolean granted = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
        add(entries, label, granted ? Status.AVAILABLE : Status.PERMISSION_REQUIRED, granted ? "ممنوح" : "غير ممنوح او غير مضاف في هذه النسخة");
    }
    private static void add(List<Entry> entries, String name, Status status, String detail) {
        entries.add(new Entry(name, status, detail));
    }
    private static String mib(long bytes) { return (bytes / 1048576L) + " MiB"; }
    private static String clean(String value) { return value == null ? "غير معروف" : value.replaceAll("\\p{Cntrl}", " ").trim(); }
}
