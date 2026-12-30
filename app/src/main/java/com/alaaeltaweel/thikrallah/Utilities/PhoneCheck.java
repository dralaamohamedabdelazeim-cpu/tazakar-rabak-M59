package com.alaaeltaweel.thikrallah.Utilities;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.provider.Settings;

import androidx.core.app.NotificationManagerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** فحص أذونات الأذان + سجل مواعيد الأذان (اشتغل في وقته / اتأخر / ما وصلش). */
public final class PhoneCheck {
    private static final String FILE = "athan_watch";
    private static final String LOG = "log";
    private static final long LATE = 5 * 60 * 1000L;

    private PhoneCheck() {
    }

    // ───── الأذونات ─────
    public static boolean notifications(Context c) {
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    public static boolean exactAlarms(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return am == null || am.canScheduleExactAlarms();
    }

    public static boolean battery(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(c.getPackageName());
    }

    /** هواتف أندرويد جو (الذاكرة القليلة) من أندرويد 10 النظام قافل فيها الإذن ده نهائي. */
    public static boolean overlayBlocked(Context c) {
        if (Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(c)) return false;
        android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        return am != null && am.isLowRamDevice();
    }

    public static boolean overlay(Context c) {
        // لو الهاتف مش بيدعمه، ما نعتبرهوش إذن ناقص
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c) || overlayBlocked(c);
    }

    public static boolean fullScreen(Context c) {
        if (Build.VERSION.SDK_INT < 34) return true;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm == null || nm.canUseFullScreenIntent();
    }

    public static boolean location(Context c) {
        String lat = com.alaaeltaweel.thikrallah.MainActivity.getLatitude(c);
        return !"0.0".equals(lat) && !"0".equals(lat);
    }

    /** رقم بيوصف الأذونات الناقصة (صفر = كله تمام). */
    public static int missing(Context c) {
        boolean[] ok = {notifications(c), exactAlarms(c), battery(c), overlay(c), fullScreen(c)};
        int mask = 0;
        for (int i = 0; i < ok.length; i++) if (!ok[i]) mask |= 1 << i;
        return mask;
    }

    // ───── سجل مواعيد الأذان ─────
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static synchronized void scheduled(Context c, String type, long time) {
        flush(c, type);
        prefs(c).edit().putLong(type, time).apply();
    }

    public static synchronized void forget(Context c, String type) {
        prefs(c).edit().remove(type).apply();
    }

    /** بترجع true لو المنبه وصل بعد الميعاد بأكتر من 5 دقايق (ساعتها مفيش أذان، إشعار بس). */
    public static synchronized boolean fired(Context c, String type) {
        long expected = prefs(c).getLong(type, 0);
        long delay = System.currentTimeMillis() - expected;
        if (expected == 0 || delay < -60000L) return false;
        long minutes = Math.max(0, delay / 60000L);
        add(c, name(type) + " " + date(expected) + (minutes < 2 ? " ← اشتغل في ميعاده" : " ← اتأخر " + minutes + " دقيقة"));
        forget(c, type);
        if (delay <= LATE) return false;
        if (delay <= 30 * 60 * 1000L) notifyMissed(c, type, expected);
        return true;
    }

    /** أي أذان فات ميعاده ومنبهه ما وصلش. */
    private static void flush(Context c, String type) {
        long expected = prefs(c).getLong(type, 0);
        if (expected == 0 || System.currentTimeMillis() - expected < LATE) return;
        long boot = System.currentTimeMillis() - SystemClock.elapsedRealtime();
        add(c, name(type) + " " + date(expected) + (expected < boot
                ? " ← ما اشتغلش (الموبايل كان مقفول أو بيعيد التشغيل)" : " ← ما وصلش المنبه"));
        // إشعار من غير صوت، بس لو الأذان لسه قريب (أقل من نص ساعة)
        if (System.currentTimeMillis() - expected < 30 * 60 * 1000L) notifyMissed(c, type, expected);
        forget(c, type);
    }

    public static synchronized String report(Context c) {
        for (int i = 1; i <= 5; i++) flush(c, "athan" + i);
        String log = prefs(c).getString(LOG, "");
        return log.isEmpty() ? "لسه مفيش أذان اتسجل\n" : log;
    }

    public static void notifyMissed(Context c, String type, long expected) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new android.app.NotificationChannel(
                    "missed_athan", "أذان فات ميعاده", NotificationManager.IMPORTANCE_LOW));
        }
        android.app.PendingIntent open = android.app.PendingIntent.getActivity(c, 610,
                new android.content.Intent(c, com.alaaeltaweel.thikrallah.MainActivity.class),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
        String time = new SimpleDateFormat("h:mm a", new Locale("ar")).format(new Date(expected));
        nm.notify(610, new androidx.core.app.NotificationCompat.Builder(c, "missed_athan")
                .setSmallIcon(com.alaaeltaweel.thikrallah.R.drawable.ic_launcher)
                .setContentTitle("ميعاد " + name(type) + " عدى")
                .setContentText("كان الساعة " + time)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }

    private static void add(Context c, String line) {
        String[] old = (line + "\n" + prefs(c).getString(LOG, "")).split("\n");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < old.length && i < 40; i++) sb.append(old[i]).append('\n');
        prefs(c).edit().putString(LOG, sb.toString()).apply();
    }

    private static String name(String type) {
        String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        for (int i = 0; i < 5; i++) if (type.equals("athan" + (i + 1))) return "أذان " + names[i];
        return type;
    }

    private static String date(long t) {
        return new SimpleDateFormat("MM-dd HH:mm", Locale.US).format(new Date(t));
    }
}
