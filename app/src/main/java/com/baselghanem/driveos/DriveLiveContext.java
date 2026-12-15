package com.baselghanem.driveos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import javax.net.ssl.HttpsURLConnection;

/** Dashboard climate and prayer data. Only a coarse weather grid leaves the car. */
final class DriveLiveContext {
    private static final String WEATHER = "https://api.open-meteo.com/v1/forecast?current=temperature_2m,apparent_temperature,weather_code,is_day&timeformat=unixtime";
    private static final double AMMAN_LAT = 31.95, AMMAN_LON = 35.93;
    // Old vehicle firmware commonly has pre-2022 Jordan time-zone rules.
    private static final TimeZone JORDAN = TimeZone.getTimeZone("GMT+03:00");
    private static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final long MINUTE = 60_000L;
    private static final long WEATHER_PERIOD = 15 * MINUTE;
    private final SharedPreferences prefs;
    private final Runnable onChanged;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running, busy, hasFix;
    private double latitude = AMMAN_LAT, longitude = AMMAN_LON;
    private long retryAfter, weatherFetched;
    private String weatherGrid = "";
    private Weather weather;

    DriveLiveContext(Context context, Runnable onChanged) {
        prefs = context.getSharedPreferences("drive_weather", Context.MODE_PRIVATE);
        this.onChanged = onChanged;
        try {
            weather = parseWeather(prefs.getString("data", ""));
            weatherFetched = prefs.getLong("fetched", 0);
            weatherGrid = prefs.getString("grid", "");
        } catch (Exception ignored) {}
    }

    // Call on the main thread with a current, authenticated phone fix. Do not pass chat location.
    void setLocation(double lat, double lon) {
        if (Double.isNaN(lat) || Double.isNaN(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180) return;
        hasFix = true;
        latitude = lat;
        longitude = lon;
    }

    private final Runnable pulse = new Runnable() {
        public void run() {
            if (!running) return;
            refresh();
            onChanged.run();
            if (running) handler.postDelayed(this, 30_000);
        }
    };

    void start() {
        if (running) return;
        running = true;
        handler.post(pulse);
    }

    void stop() {
        running = false;
        handler.removeCallbacks(pulse);
    }

    int weatherCode() { return weatherUsable()?weather.code:-1; }
    int weatherDay() { return weatherUsable()?weather.day:-1; }

    String weatherTitle() {
        if (!weatherUsable()) return "الطقس";
        return Math.round(weather.temp) + "°  " + condition(weather.code);
    }

    String weatherDetail() {
        if (!weatherUsable()) return "بانتظار بيانات الطقس";
        long ageMinutes = Math.max(0, (System.currentTimeMillis() - weather.observed) / MINUTE);
        return (hasFix ? "قرب الموقع" : "عمان") + " · المحسوسة " + Math.round(weather.feels) + "°"
                + (ageMinutes >= 30 ? " · " + clock(weather.observed) : "");
    }

    static final class PrayerDisplay {
        final PrayerScene scene;
        final String name,time,detail;
        PrayerDisplay(PrayerScene scene,String name,String time,String detail){
            this.scene=scene;this.name=name;this.time=time;this.detail=detail;
        }
    }
    PrayerDisplay prayerDisplay(long now) {
        Prayer next=nextPrayer(now);
        if(next==null)return new PrayerDisplay(PrayerScene.UNKNOWN,"—","","تعذر حساب المواقيت");
        long left=(next.at-now+MINUTE-1)/MINUTE;
        String remaining="باقي "+(left>=60?left/60+" س ":"")+left%60+" د";
        return new PrayerDisplay(PrayerScene.fromSlot(next.slot),NAMES[next.slot],clock(next.at),
                remaining+(hasFix?" · تقريبي":" · عمان تقريبي"));
    }

    private boolean weatherUsable() {
        if (weather == null || !grid().equals(weatherGrid)) return false;
        long age = System.currentTimeMillis() - weather.observed;
        return age >= -15 * MINUTE && age <= 180 * MINUTE;
    }

    private TimeZone zone() {
        return !hasFix || (latitude >= 29 && latitude <= 33.5 && longitude >= 34.5 && longitude <= 40)
                ? JORDAN : TimeZone.getDefault();
    }

    private Prayer nextPrayer(long now) {
        Calendar day = Calendar.getInstance(zone(), Locale.US);
        day.setTimeInMillis(now);
        for (int i = 0; i < 2; i++, day.add(Calendar.DATE, 1)) {
            Prayer next = null;
            long[] slots = prayerTimes(day, latitude, longitude);
            for (int p = 0; p < slots.length; p++) {
                if (slots[p] > now && (next == null || slots[p] < next.at)) next = new Prayer(p, slots[p]);
            }
            if (next != null) return next;
        }
        return null;
    }

    // Solar approximation; Jordan convention: Fajr/Isha 18°, Maghrib five minutes after sunset,
    // standard Asr shadow factor 1. Not an official local adjusted timetable.
    static long[] prayerTimes(Calendar date, double latitude, double longitude) {
        Calendar noonDate = (Calendar) date.clone();
        noonDate.set(Calendar.HOUR_OF_DAY, 12);
        noonDate.set(Calendar.MINUTE, 0);
        noonDate.set(Calendar.SECOND, 0);
        noonDate.set(Calendar.MILLISECOND, 0);
        Calendar midnight = (Calendar) noonDate.clone();
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        double y = 2 * Math.PI / noonDate.getActualMaximum(Calendar.DAY_OF_YEAR) * (noonDate.get(Calendar.DAY_OF_YEAR) - 1);
        double eq = 229.18 * (0.000075 + 0.001868 * Math.cos(y) - 0.032077 * Math.sin(y)
                - 0.014615 * Math.cos(2*y) - 0.040849 * Math.sin(2*y));
        double dec = 0.006918 - 0.399912 * Math.cos(y) + 0.070257 * Math.sin(y)
                - 0.006758 * Math.cos(2*y) + 0.000907 * Math.sin(2*y)
                - 0.002697 * Math.cos(3*y) + 0.00148 * Math.sin(3*y);
        double lat = Math.toRadians(latitude);
        double noon = 720 - 4 * longitude - eq + noonDate.getTimeZone().getOffset(noonDate.getTimeInMillis()) / (double) MINUTE;
        double twilight = hourAngle(lat, dec, -18);
        double sunset = hourAngle(lat, dec, -0.833);
        double asrAltitude = Math.toDegrees(Math.atan(1 / (1 + Math.tan(Math.abs(lat - dec)))));
        double asr = hourAngle(lat, dec, asrAltitude);
        double[] times = {noon - twilight, noon + 1, noon + asr, noon + sunset + 5, noon + twilight};
        long[] result = new long[5];
        for (int i = 0; i < times.length; i++) {
            if (!Double.isNaN(times[i]) && times[i] >= 0 && times[i] < 1440) {
                int minute = (int) Math.round(times[i]);
                Calendar slot = (Calendar) midnight.clone();
                slot.set(Calendar.HOUR_OF_DAY, minute / 60);
                slot.set(Calendar.MINUTE, minute % 60);
                result[i] = slot.getTimeInMillis();
            }
        }
        return result;
    }

    private static double hourAngle(double lat, double dec, double altitude) {
        double cos = (Math.sin(Math.toRadians(altitude)) - Math.sin(lat)*Math.sin(dec))
                / (Math.cos(lat)*Math.cos(dec));
        return Math.toDegrees(Math.acos(cos)) * 4;
    }

    private String grid() {
        return String.format(Locale.US, "&latitude=%.1f&longitude=%.1f", latitude, longitude);
    }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (busy || SystemClock.elapsedRealtime() < retryAfter) return;
        final String grid = grid();
        if (weatherFetched <= now && now - weatherFetched < (grid.equals(weatherGrid) ? WEATHER_PERIOD : 2 * MINUTE)) return;
        busy = true;
        new Thread(() -> {
            try {
                String raw = get(WEATHER + grid);
                Weather parsed = parseWeather(raw);
                long received = System.currentTimeMillis();
                prefs.edit().putString("data", raw).putLong("fetched", received).putString("grid", grid).apply();
                handler.post(() -> {
                    weather = parsed;
                    weatherFetched = received;
                    weatherGrid = grid;
                    if (running) onChanged.run();
                });
            } catch (Exception ignored) {
                // Previous data is retained and labeled, then expires.
            } finally {
                handler.post(() -> {
                    busy = false;
                    retryAfter = SystemClock.elapsedRealtime() + 2 * MINUTE;
                });
            }
        }, "DriveLiveContext").start();
    }

    private String clock(long when) {
        SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.US);
        format.setTimeZone(zone());
        return format.format(when);
    }

    private static Weather parseWeather(String raw) throws Exception {
        JSONObject c = new JSONObject(raw).getJSONObject("current");
        long sample = c.getLong("time");
        if (sample < 1_000_000_000L || sample > 5_000_000_000L) throw new IllegalArgumentException("time");
        double temperature = c.getDouble("temperature_2m"), feels = c.getDouble("apparent_temperature");
        if (Double.isNaN(temperature) || temperature < -100 || temperature > 100 ||
            Double.isNaN(feels) || feels < -100 || feels > 100) throw new IllegalArgumentException("temperature");
        return new Weather(sample * 1000, temperature, feels, c.getInt("weather_code"), c.optInt("is_day",-1));
    }

    private static String condition(int code) {
        switch (code) {
            case 0: return "صحو";
            case 1: case 2: return "غائم جزئيا";
            case 3: return "غائم";
            case 45: case 48: return "ضباب";
            case 51: case 53: case 55: case 56: case 57: return "رذاذ";
            case 61: case 63: case 65: case 66: case 67: case 80: case 81: case 82: return "مطر";
            case 71: case 73: case 75: case 77: case 85: case 86: return "ثلوج";
            case 95: case 96: case 99: return "عواصف رعدية";
            default: return "";
        }
    }

    private static String get(String url) throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(7000);
        connection.setReadTimeout(7000);
        connection.setInstanceFollowRedirects(false);
        try {
            if (connection.getResponseCode() != 200) throw new IllegalStateException("HTTP");
            try (InputStream in = connection.getInputStream(); ByteArrayOutputStream body = new ByteArrayOutputStream()) {
                byte[] bytes = new byte[4096];
                int read;
                while ((read = in.read(bytes)) != -1) {
                    if (body.size() + read > 512 * 1024) throw new IllegalStateException("Response too large");
                    body.write(bytes, 0, read);
                }
                return new String(body.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static final class Weather {
        final long observed;
        final double temp, feels;
        final int code, day;
        Weather(long at, double t, double f, int c, int d) { observed = at; temp = t; feels = f; code = c; day = d; }
    }

    private static final class Prayer {
        final int slot;
        final long at;
        Prayer(int slot,long at){this.slot=slot;this.at=at;}
    }
}

