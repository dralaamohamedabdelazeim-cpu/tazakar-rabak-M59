package com.alaaeltaweel.thikrallah.Notification;

import static android.content.Context.ALARM_SERVICE;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.preference.PreferenceManager;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.PrayTime;

import java.util.Calendar;
import java.util.Date;

public class MyAlarmsManager {
    String TAG = "MyAlarmsManager";
    public static final int requestCodeMorningAlarm = 8;
    public static final int requestCodeMulkAlarm = 26;
    public static final int requestCodeNightAlarm = 20;
    public static final int requestCodeRandomAlarm = 1;
    public static final int requestCodeKahfAlarm = 25;
    public static final int requestCodeAthan1 = 100;
    public static final int requestCodeAthan2 = 101;
    public static final int requestCodeAthan3 = 102;
    public static final int requestCodeAthan4 = 103;
    public static final int requestCodeAthan5 = 104;

    // ✅ request codes للتنبيه قبل الصلاة بـ 15 دقيقة
    public static final int requestCodePreAthan1 = 200;
    public static final int requestCodePreAthan2 = 201;
    public static final int requestCodePreAthan3 = 202;
    public static final int requestCodePreAthan4 = 203;
    public static final int requestCodePreAthan5 = 204;
    
   // ✅ الوضع الصامت أثناء الصلاة
    public static final int requestCodeSilentOn1 = 400;
    public static final int requestCodeSilentOn2 = 401;
    public static final int requestCodeSilentOn3 = 402;
    public static final int requestCodeSilentOn4 = 403;
    public static final int requestCodeSilentOn5 = 404;
    public static final int requestCodeSilentOff1 = 410;
    public static final int requestCodeSilentOff2 = 411;
    public static final int requestCodeSilentOff3 = 412;
    public static final int requestCodeSilentOff4 = 413;
    public static final int requestCodeSilentOff5 = 414;
     // ✅ الإقامة
    public static final int requestCodeIqama1 = 500;
    public static final int requestCodeIqama2 = 501;
    public static final int requestCodeIqama3 = 502;
    public static final int requestCodeIqama4 = 503;
    public static final int requestCodeIqama5 = 504;
   
    // ✅ رمضان
    public static final int requestCodeCannon = 300;
    public static final int requestCodeEidTakbeer = 310;
    public static final int requestCodeMesaharaty = 301;
    
    // ✅ الـ datatype للتنبيه قبل الصلاة
    public static final String DATA_TYPE_PRE_ATHAN = "pre_athan";

    boolean isPermissionRequested = false;
    AlarmManager alarmMgr;
    Context context;
    private SharedPreferences sharedPrefs;

    public MyAlarmsManager(Context icontext) {
        context = icontext;
    }

    public void UpdateAllApplicableAlarms() {
        if (context == null) {
            return;
        }
        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        Long timestamp = Calendar.getInstance().getTimeInMillis();
        Long diff = timestamp - sharedPrefs.getLong("lastAlarmsUpdate", 0);
        if (diff < 3000) {
            Log.d(TAG, "last AlarmsUpdate less than 5 second" + diff);
            // الذكر العام ما يتعطلش بسبب فحص التكرار السريع: لو منبهه اشتغل ومحدش حجز اللي بعده، نحجزه فورًا
            // (زمان الحجز كان بيتخطى هنا فالسلسلة كانت بتقف وتتحجز تاني في وقت عشوائي مع أي تحديث تاني)
            ensureGeneralThikrArmed();
            return;
        }
        sharedPrefs.edit().putLong("lastAlarmsUpdate", timestamp).commit();
        alarmMgr = (AlarmManager) context.getSystemService(ALARM_SERVICE);
        Log.d("MyAlarmsManager", "UpdateAllApplicableAlarms called");
        setPeriodicAlarmManagerUpdates(alarmMgr);
        String[] MorningReminderTime = sharedPrefs.getString("daytReminderTime", "8:00").split(":", 3);
        String[] NightReminderTime = sharedPrefs.getString("nightReminderTime", "20:00").split(":", 3);
        String[] kahfReminderTime = sharedPrefs.getString("kahfReminderTime", "10:00").split(":", 3);
        String[] mulkReminderTime = sharedPrefs.getString("mulkReminderTime", "10:00").split(":", 3);
        String RandomReminderInterval = sharedPrefs.getString("RemindMeEvery", "60");
        boolean remindMeMorningThikr = sharedPrefs.getBoolean("remindMeMorningThikr", true);
        boolean remindMeNightThikr = sharedPrefs.getBoolean("remindMeNightThikr", true);
        boolean RemindmeThroughTheDay = sharedPrefs.getBoolean("RemindmeThroughTheDay", true);
        boolean Remindmekahf = sharedPrefs.getBoolean("remindMekahf", true);
        boolean Remindmemulk = sharedPrefs.getBoolean("remindMemulk", true);

        Intent launchIntent = new Intent("com.alaaeltaweel.thikrallah.Notification.ThikrAlarmReceiver");
        launchIntent.setClass(context, ThikrAlarmReceiver.class);

        Date dat = new Date();
        Calendar now = Calendar.getInstance();
        now.setTime(dat);

        // Mulk Reminder
        PendingIntent pendingIntentMulk = PendingIntent.getBroadcast(context, requestCodeMulkAlarm, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_QURAN_MULK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Remindmemulk) {
            Calendar calendar0 = Calendar.getInstance();
            calendar0.set(Calendar.HOUR_OF_DAY, Integer.parseInt(mulkReminderTime[0]));
            calendar0.set(Calendar.MINUTE, Integer.parseInt(mulkReminderTime[1]));
            calendar0.set(Calendar.SECOND, 0);
            if (calendar0.after(now)) {
                setAlarm(calendar0, pendingIntentMulk);
            } else {
                calendar0.add(Calendar.HOUR, 24);
                setAlarm(calendar0, pendingIntentMulk);
            }
        } else {
            alarmMgr.cancel(pendingIntentMulk);
        }

        // ✅ الفوائد اليومية: حديث / أسماء الله / دعاء / آية (أوقات متنوعة وبعيدة عن أوقات الصلاة)
        DailyHadithHelper.cancelLegacyAlarms(context, alarmMgr);
        boolean dailyContentOn = sharedPrefs.getBoolean(DailyHadithHelper.K_ENABLED, true)
                && !DailyHadithHelper.enabledTypes(sharedPrefs).isEmpty();
        int dailyCount = DailyHadithHelper.getCount(sharedPrefs);
        long[] contentTimesToday = null;
        long[] contentTimesTomorrow = null;
        if (dailyContentOn) {
            contentTimesToday = DailyHadithHelper.timesForDay(context, 0);
            contentTimesTomorrow = DailyHadithHelper.timesForDay(context, 1);
        }
        for (int contentSlot = 1; contentSlot <= DailyHadithHelper.MAX_SLOTS; contentSlot++) {
            Intent contentIntent = new Intent(context, ThikrAlarmReceiver.class);
            contentIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", DailyHadithHelper.DATA_TYPE);
            contentIntent.putExtra(DailyHadithHelper.EXTRA_SLOT, contentSlot);
            PendingIntent pendingIntentContent = PendingIntent.getBroadcast(context,
                    DailyHadithHelper.REQUEST_CODE_BASE + contentSlot - 1, contentIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (dailyContentOn && contentSlot <= dailyCount) {
                try {
                    long contentTime = contentTimesToday[contentSlot - 1];
                    if (contentTime <= System.currentTimeMillis()) {
                        contentTime = contentTimesTomorrow[contentSlot - 1];
                    }
                    // منبه دقيق (بالثانية) زي منبهات الأذان، للأوقات الثابتة والعشوائية
                    Calendar contentCal = Calendar.getInstance();
                    contentCal.setTimeInMillis(contentTime);
                    setAlarm(contentCal, pendingIntentContent);
                } catch (Exception e) {
                    Log.e(TAG, "Error setting daily content alarm " + contentSlot + ": " + e.getMessage());
                }
            } else {
                alarmMgr.cancel(pendingIntentContent);
            }
        }
        if (dailyContentOn) {
            DailyHadithHelper.prefetchAsync(context);
        }

        // Morning Reminder
        PendingIntent pendingIntentMorningThikr = PendingIntent.getBroadcast(context, requestCodeMorningAlarm, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_DAY_THIKR), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (remindMeMorningThikr) {
            Calendar calendar0 = Calendar.getInstance();
            calendar0.set(Calendar.HOUR_OF_DAY, Integer.parseInt(MorningReminderTime[0]));
            calendar0.set(Calendar.MINUTE, Integer.parseInt(MorningReminderTime[1]));
            calendar0.set(Calendar.SECOND, 0);
            if (calendar0.after(now)) {
                setAlarm(calendar0, pendingIntentMorningThikr);
            } else {
                calendar0.add(Calendar.HOUR, 24);
                setAlarm(calendar0, pendingIntentMorningThikr);
            }
        } else {
            alarmMgr.cancel(pendingIntentMorningThikr);
        }

        // Night Reminder
        PendingIntent pendingIntentNightThikr = PendingIntent.getBroadcast(context, requestCodeNightAlarm, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_NIGHT_THIKR), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (remindMeNightThikr) {
            Calendar calendar1 = Calendar.getInstance();
            calendar1.set(Calendar.HOUR_OF_DAY, Integer.parseInt(NightReminderTime[0]));
            calendar1.set(Calendar.MINUTE, Integer.parseInt(NightReminderTime[1]));
            calendar1.set(Calendar.SECOND, 0);
            if (calendar1.after(now)) {
                setAlarm(calendar1, pendingIntentNightThikr);
            } else {
                calendar1.add(Calendar.HOUR, 24);
                setAlarm(calendar1, pendingIntentNightThikr);
            }
        } else {
            alarmMgr.cancel(pendingIntentNightThikr);
        }

        // Random Reminder
        PendingIntent pendingIntentGeneral = PendingIntent.getBroadcast(context, requestCodeRandomAlarm, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_GENERAL_THIKR), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (RemindmeThroughTheDay) {
            long storedNextTime = sharedPrefs.getLong("next_general_thikr_scheduled_time", 0);
            String storedInterval = sharedPrefs.getString("next_general_thikr_scheduled_interval", "");
            boolean intervalChanged = !RandomReminderInterval.equals(storedInterval);

            if (storedNextTime > now.getTimeInMillis() && !intervalChanged) {
                Log.d("MyAlarmsManager", "General thikr already scheduled, skipping reschedule");
            } else {
                alarmMgr.cancel(pendingIntentGeneral);
                Calendar calendar1 = Calendar.getInstance();
             calendar1.setTime(dat);
             calendar1.add(Calendar.MINUTE, Integer.parseInt(RandomReminderInterval));
            
                // ✅ لو دلوقتي (وقت الحساب نفسه) واقع جوه فترة الراحة، اقفز لآخرها فورًا
                boolean quietTimeChoice = sharedPrefs.getBoolean("quiet_time_choice", true);
                if (quietTimeChoice) {
                    String[] qStart = sharedPrefs.getString("quiet_time_start", "22:00").split(":", 2);
                    String[] qEnd = sharedPrefs.getString("quiet_time_end", "22:00").split(":", 2);
                    int quietStartMin = Integer.parseInt(qStart[0]) * 60 + Integer.parseInt(qStart[1]);
                    int quietEndMin = Integer.parseInt(qEnd[0]) * 60 + Integer.parseInt(qEnd[1]);
                    int nowMin = calendar1.get(Calendar.HOUR_OF_DAY) * 60 + calendar1.get(Calendar.MINUTE);

                    boolean nowIsWithinQuiet;
                    if (quietStartMin > quietEndMin) {
                        // الفترة بتعدي منتصف الليل، زي 22:00 -> 06:00
                        nowIsWithinQuiet = (nowMin >= quietStartMin) || (nowMin < quietEndMin);
                    } else {
                        // فترة في نفس اليوم، زي 2:00 -> 10:00
                        nowIsWithinQuiet = (nowMin >= quietStartMin) && (nowMin < quietEndMin);
                    }

                    if (nowIsWithinQuiet) {
                        boolean crossesMidnight = quietStartMin > quietEndMin && nowMin >= quietStartMin;
                        calendar1 = Calendar.getInstance();
                        calendar1.set(Calendar.HOUR_OF_DAY, Integer.parseInt(qEnd[0]));
                        calendar1.set(Calendar.MINUTE, Integer.parseInt(qEnd[1]));
                        calendar1.set(Calendar.SECOND, 0);
                        if (crossesMidnight) {
                            calendar1.add(Calendar.DATE, 1);
                        }
                    }
                }
                
                this.setAlarm(calendar1, pendingIntentGeneral);
                sharedPrefs.edit()
                        .putLong("next_general_thikr_scheduled_time", calendar1.getTimeInMillis())
                        .putString("next_general_thikr_scheduled_interval", RandomReminderInterval)
                        .apply();
            }
        } else {
            alarmMgr.cancel(pendingIntentGeneral);
            sharedPrefs.edit().remove("next_general_thikr_scheduled_time").apply();
        }

        // Kahf Reminder
        PendingIntent pendingIntentKahf = PendingIntent.getBroadcast(context, requestCodeKahfAlarm, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_QURAN_KAHF), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Remindmekahf && Calendar.getInstance().get(Calendar.DAY_OF_MONTH) != sharedPrefs.getInt("lastKahfPlayed", -1)) {
            alarmMgr.cancel(pendingIntentKahf);
            Calendar calendar1 = Calendar.getInstance();
            calendar1.set(Calendar.DAY_OF_WEEK, Calendar.FRIDAY);
            calendar1.set(Calendar.HOUR_OF_DAY, Integer.parseInt(kahfReminderTime[0]));
            calendar1.set(Calendar.MINUTE, Integer.parseInt(kahfReminderTime[1]));
            calendar1.set(Calendar.SECOND, 0);
            if (calendar1.after(now)) {
                setAlarm(calendar1, pendingIntentKahf);
            } else {
                calendar1.add(Calendar.HOUR, 24 * 7);
                setAlarm(calendar1, pendingIntentKahf);
            }
        } else {
            alarmMgr.cancel(pendingIntentKahf);
        }

        updateAllPrayerAlarms();

         // ✅ جدولة المدفع والمسحراتي في رمضان
        updateRamadanAlarms();
        updateEidTakbeerAlarm();
    }

    // ===================== تكبيرات العيد =====================
    /** بعد الصلاة = وقت الأذان + المدة دي (تقريباً الإقامة + الصلاة) */
    private static final int TAKBEER_AFTER_ATHAN_MINUTES = 25;
    /** صلاة العيد = الشروق + المدة دي */
    private static final int EID_PRAYER_AFTER_SUNRISE_MINUTES = 20;

    private int readMinutes(String key, int fallback) {
        try {
            int v = Integer.parseInt(sharedPrefs.getString(key, String.valueOf(fallback)));
            return v < 0 || v > 180 ? fallback : v;
        } catch (Exception e) {
            return fallback;
        }
    }

    /** تاريخ هجري (أم القرى + تعديل المستخدم) ليوم ميلادي: {شهر 1-12، يوم} */
    private int[] hijriOf(Calendar day) {
        android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar();
        ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
        Calendar noon = (Calendar) day.clone();
        noon.set(Calendar.HOUR_OF_DAY, 12);
        int offset = 0;
        try {
            offset = Integer.parseInt(sharedPrefs.getString("hijri_offset", "0"));
        } catch (Exception ignored) {
        }
        noon.add(Calendar.DAY_OF_MONTH, offset);
        ic.setTime(noon.getTime());
        return new int[]{ic.get(android.icu.util.Calendar.MONTH) + 1, ic.get(android.icu.util.Calendar.DAY_OF_MONTH)};
    }

    private Calendar timeOn(Calendar day, String hhmm, int addMinutes) {
        String[] p = hhmm.split(":", 3);
        Calendar c = (Calendar) day.clone();
        c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(p[0].trim()));
        c.set(Calendar.MINUTE, Integer.parseInt(p[1].trim()));
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.MINUTE, addMinutes);
        return c;
    }

    /**
     * بيجدول أقرب تكبير جاي (منبه واحد بس، وبعد ما يشتغل بيجدول اللي بعده):
     * - الفطر: بعد المغرب والعشاء ليلة العيد، وبعد الفجر يوم العيد، وتكبير صلاة العيد.
     * - الأضحى: بعد كل الصلوات من فجر عرفة (9) لحد عصر آخر أيام التشريق (13)، وتكبير صلاة العيد يوم 10.
     */
    public void updateEidTakbeerAlarm() {
        if (context == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N) return;
        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        alarmMgr = (AlarmManager) context.getSystemService(ALARM_SERVICE);
        if (alarmMgr == null) return;

        Intent intent = new Intent(context, EidTakbeerReceiver.class);
        PendingIntent cancelPi = PendingIntent.getBroadcast(context, requestCodeEidTakbeer, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmMgr.cancel(cancelPi);
        if (!sharedPrefs.getBoolean("eid_takbeer_enabled", true)) return;
        final boolean fitrOn = sharedPrefs.getBoolean("eid_takbeer_fitr", true);
        final boolean adhaOn = sharedPrefs.getBoolean("eid_takbeer_adha", true);
        final boolean afterOn = sharedPrefs.getBoolean("eid_takbeer_after_enabled", true);
        final boolean prayerOn = sharedPrefs.getBoolean("eid_takbeer_prayer_enabled", true);
        final int afterMinutes = readMinutes("eid_takbeer_after_minutes", TAKBEER_AFTER_ATHAN_MINUTES);
        final int prayerMinutes = readMinutes("eid_takbeer_prayer_minutes", EID_PRAYER_AFTER_SUNRISE_MINUTES);

        try {
            PrayTime prayers = PrayTime.instancePrayTime(context);
            long nowMs = System.currentTimeMillis();
            Calendar best = null;
            String bestKind = null;
            String bestPrayer = null;
            String[] keys = {"fajr", null, "dhuhr", "asr", null, "maghrib", "isha"};

            for (int d = 0; d <= 3; d++) {
                Calendar day = Calendar.getInstance();
                day.add(Calendar.DAY_OF_MONTH, d);
                int[] h = hijriOf(day);
                Calendar next = (Calendar) day.clone();
                next.add(Calendar.DAY_OF_MONTH, 1);
                int[] hn = hijriOf(next);
                String[] times = prayers.getPrayerTimesForDate(context, day);
                if (times == null || times.length < 7) continue;

                boolean fitrEve = fitrOn && h[0] == 9 && hn[0] == 10 && hn[1] == 1;   // آخر يوم رمضان
                boolean fitrDay = fitrOn && h[0] == 10 && h[1] == 1;
                boolean adhaDay = adhaOn && h[0] == 12 && h[1] >= 9 && h[1] <= 13;

                for (int i = 0; i < keys.length; i++) {
                    String key = keys[i];
                    if (key == null) continue;
                    boolean want;
                    if (fitrEve) want = key.equals("maghrib") || key.equals("isha");
                    else if (fitrDay) want = key.equals("fajr");
                    else if (adhaDay) want = h[1] < 13 || key.equals("fajr") || key.equals("dhuhr") || key.equals("asr");
                    else want = false;
                    if (!want || !afterOn) continue;
                    Calendar t = timeOn(day, times[i], afterMinutes);
                    if (t.getTimeInMillis() > nowMs && (best == null || t.before(best))) {
                        best = t; bestKind = PrayerReminderSoundService.KIND_TAKBEER_AFTER; bestPrayer = key;
                    }
                }
                // تكبير صلاة العيد: الشروق + 20 دقيقة
                if (prayerOn && (fitrDay || (adhaOn && h[0] == 12 && h[1] == 10))) {
                    Calendar t = timeOn(day, times[1], prayerMinutes);
                    if (t.getTimeInMillis() > nowMs && (best == null || t.before(best))) {
                        best = t; bestKind = PrayerReminderSoundService.KIND_TAKBEER_PRAYER; bestPrayer = "eid";
                    }
                }
            }
            if (best == null) {
                Log.d(TAG, "No Eid takbeer in the next days");
                return;
            }
            intent.putExtra(PrayerReminderSoundService.EXTRA_KIND, bestKind);
            intent.putExtra(PrayerReminderSoundService.EXTRA_PRAYER, bestPrayer);
            PendingIntent pi = PendingIntent.getBroadcast(context, requestCodeEidTakbeer, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            setAlarm(best, pi);
            Log.d(TAG, "Eid takbeer alarm set: " + bestKind + " at " + best.getTime());
        } catch (Exception e) {
            Log.e(TAG, "updateEidTakbeerAlarm failed: " + e.getMessage());
        }
    }

    // ===================== ✅ رمضان: مدفع ومسحراتي =====================
    private void updateRamadanAlarms() {
        if (context == null || alarmMgr == null) return;

        // تحقق إن دلوقتي رمضان
        android.icu.util.IslamicCalendar islamicCalendar = new android.icu.util.IslamicCalendar();
        int hijriMonth = islamicCalendar.get(android.icu.util.Calendar.MONTH);
        boolean isRamadan = (hijriMonth == 8);

        Intent cannonIntent = new Intent(context, RamadanAlarmReceiver.class);
        cannonIntent.setAction(RamadanSoundService.ACTION_CANNON);
        PendingIntent pendingCannon = PendingIntent.getBroadcast(context, requestCodeCannon,
                cannonIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent mesaharatyIntent = new Intent(context, RamadanAlarmReceiver.class);
        mesaharatyIntent.setAction(RamadanSoundService.ACTION_MESAHARATY);
        PendingIntent pendingMesaharaty = PendingIntent.getBroadcast(context, requestCodeMesaharaty,
                mesaharatyIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        alarmMgr.cancel(pendingCannon);
        alarmMgr.cancel(pendingMesaharaty);

        if (!isRamadan) {
            Log.d(TAG, "Not Ramadan, Ramadan alarms cancelled");
            return;
        }

        boolean cannonEnabled = sharedPrefs.getBoolean("ramadan_cannon_enabled", true);
        boolean mesaharatyEnabled = sharedPrefs.getBoolean("ramadan_mesaharaty_enabled", true);

        Date dat = new Date();
        Calendar now = Calendar.getInstance();
        now.setTime(dat);

        // ✅ المدفع — وقت المغرب
        if (cannonEnabled) {
            PrayTime prayers = PrayTime.instancePrayTime(context);
            String[] times = prayers.getPrayerTimes(context);
            if (times != null && times.length >= 6) {
                try {
                    String[] maghribTime = times[5].split(":", 3);
                    Calendar cannonCal = Calendar.getInstance();
                    cannonCal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(maghribTime[0]));
                    cannonCal.set(Calendar.MINUTE, Integer.parseInt(maghribTime[1]));
                    cannonCal.add(Calendar.SECOND, -30);
                    if (!cannonCal.after(now)) {
                        cannonCal.add(Calendar.HOUR, 24);
                    }
                    setAlarm(cannonCal, pendingCannon);
                    Log.d(TAG, "Cannon alarm set at: " + cannonCal.getTime());
                } catch (Exception e) {
                    Log.e(TAG, "Error setting cannon alarm: " + e.getMessage());
                }
            }
        }

        // ✅ المسحراتي — الوقت اللي يحدده المستخدم
        if (mesaharatyEnabled) {
            String mesaharatyTimeStr = sharedPrefs.getString("mesaharaty_time", "03:00");
            try {
                String[] mesaharatyTimeParts = mesaharatyTimeStr.split(":", 3);
                Calendar mesaharatyCal = Calendar.getInstance();
                mesaharatyCal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(mesaharatyTimeParts[0]));
                mesaharatyCal.set(Calendar.MINUTE, Integer.parseInt(mesaharatyTimeParts[1]));
                mesaharatyCal.set(Calendar.SECOND, 0);
                if (!mesaharatyCal.after(now)) {
                    mesaharatyCal.add(Calendar.HOUR, 24);
                }
                setAlarm(mesaharatyCal, pendingMesaharaty);
                Log.d(TAG, "Mesaharaty alarm set at: " + mesaharatyCal.getTime());
            } catch (Exception e) {
                Log.e(TAG, "Error setting mesaharaty alarm: " + e.getMessage());
            }
        }
    }
    
    @SuppressLint("NewApi")
    private void setAlarm(Calendar time, PendingIntent pendingIntent) {
        Long timeInMilliseconds = getFutureTimeIfTimeInPast(time.getTimeInMillis());
        Date dat = new Date();
        Calendar now = Calendar.getInstance();
        now.setTime(dat);
        Log.d("MyAlarmsManager", "setting alarm. is after?" + time.after(now) + " now is " + now.getTime() + " alarm is " + time.getTime());
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
            alarmMgr.set(AlarmManager.RTC_WAKEUP, timeInMilliseconds, pendingIntent);
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            alarmMgr.setExact(AlarmManager.RTC_WAKEUP, timeInMilliseconds, pendingIntent);
        } else {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmMgr.canScheduleExactAlarms()) {
                setAlarmClockHighPriority(timeInMilliseconds, pendingIntent);
            } else {
                // ✅ من غير إذن المنبهات الدقيقة كان مفيش أي منبه بيتسجل خالص (صمت تام).
                // دلوقتي بنسجله تقريبي على الأقل، وبنطلب الإذن لو احنا جوه Activity
                alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMilliseconds, pendingIntent);
                requestExactAlarmPermission();
            }
        }
    }
    private void setSilentAlarm(Calendar time, PendingIntent pendingIntent) {
    long timeInMs = time.getTimeInMillis();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMs, pendingIntent);
    } else {
        alarmMgr.setExact(AlarmManager.RTC_WAKEUP, timeInMs, pendingIntent);
    }
    }
@SuppressLint("NewApi")
private void setAlarmClockHighPriority(long timeInMilliseconds, PendingIntent operationIntent) {
    Intent showIntent = new Intent(context, MainActivity.class);
    showIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent showPendingIntent = PendingIntent.getActivity(context, 0,
            showIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

    AlarmManager.AlarmClockInfo alarmClockInfo =
            new AlarmManager.AlarmClockInfo(timeInMilliseconds, showPendingIntent);
    alarmMgr.setAlarmClock(alarmClockInfo, operationIntent);
}
    private boolean requestExactAlarmPermission() {
        Log.d(TAG, "requestExactAlarmPermission");
        if (!(context instanceof Activity)) {
            return false;
        } else {
            AlarmManager alarmManager = (AlarmManager) this.context.getSystemService(ALARM_SERVICE);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                return true;
            } else {
                if (alarmManager.canScheduleExactAlarms()) {
                    return true;
                } else {
                    if (isPermissionRequested == true) {
                        return false;
                    } else {
                        isPermissionRequested = true;
                        AlertDialog.Builder builder = new AlertDialog.Builder(this.context);
                        builder.setTitle(this.context.getResources().getString(R.string.exact_alarm_title))
                                .setMessage(this.context.getResources().getString(R.string.exact_alarm_message))
                                .setPositiveButton(R.string.dialog_ok, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialogInterface, int i) {
                                        Intent intent = new Intent();
                                        intent.setAction(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                                        intent.setData(Uri.parse("package:" + context.getPackageName()));
                                        context.startActivity(intent);
                                    }
                                })
                                .setCancelable(false)
                                .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialog, int which) {
                                    }
                                })
                                .create().show();
                    }
                }
                return false;
            }
        }
    }

    /** لو ميعاد الذكر العام فات (اشتغل) ولسه مفيش ميعاد بعده، احجزه فورًا. */
    private void ensureGeneralThikrArmed() {
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            if (!sp.getBoolean("RemindmeThroughTheDay", true)) {
                return;
            }
            long next = sp.getLong("next_general_thikr_scheduled_time", 0);
            if (next > System.currentTimeMillis()) {
                return;   // لسه في ميعاد جاي محجوز
            }
            rescheduleGeneralThikrNow();
        } catch (Exception e) {
            Log.e(TAG, "ensureGeneralThikrArmed failed: " + e.getMessage());
        }
    }

    /**
     * يحجز الذكر العام الجاي بعد (المدة اللي المستخدم اختارها) من دلوقتي بالظبط،
     * من غير ما يتأثر بفحص التكرار السريع. بيتنادى بعد كل ذكر اشتغل (منبه أو فتح شاشة).
     */
    public void rescheduleGeneralThikrNow() {
        try {
            if (context == null) {
                return;
            }
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            if (!sp.getBoolean("RemindmeThroughTheDay", true)) {
                return;
            }
            alarmMgr = (AlarmManager) context.getSystemService(ALARM_SERVICE);
            String intervalStr = sp.getString("RemindMeEvery", "60");
            int interval;
            try {
                interval = Integer.parseInt(intervalStr);
            } catch (Exception e) {
                interval = 60;
                intervalStr = "60";
            }
            if (interval < 1) {
                interval = 60;
                intervalStr = "60";
            }
            Intent launchIntent = new Intent("com.alaaeltaweel.thikrallah.Notification.ThikrAlarmReceiver");
            launchIntent.setClass(context, ThikrAlarmReceiver.class);
            PendingIntent pendingIntentGeneral = PendingIntent.getBroadcast(context, requestCodeRandomAlarm,
                    launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_GENERAL_THIKR),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            alarmMgr.cancel(pendingIntentGeneral);

            Calendar next = Calendar.getInstance();
            next.add(Calendar.MINUTE, interval);

            // لو الميعاد الجاي واقع في فترة الراحة، نقفز لآخرها (نفس منطق التحديث الكامل)
            if (sp.getBoolean("quiet_time_choice", true)) {
                String[] qStart = sp.getString("quiet_time_start", "22:00").split(":", 2);
                String[] qEnd = sp.getString("quiet_time_end", "22:00").split(":", 2);
                int quietStartMin = Integer.parseInt(qStart[0]) * 60 + Integer.parseInt(qStart[1]);
                int quietEndMin = Integer.parseInt(qEnd[0]) * 60 + Integer.parseInt(qEnd[1]);
                int targetMin = next.get(Calendar.HOUR_OF_DAY) * 60 + next.get(Calendar.MINUTE);
                boolean within;
                if (quietStartMin > quietEndMin) {
                    within = (targetMin >= quietStartMin) || (targetMin < quietEndMin);
                } else {
                    within = (targetMin >= quietStartMin) && (targetMin < quietEndMin);
                }
                if (within) {
                    boolean crossesMidnight = quietStartMin > quietEndMin && targetMin >= quietStartMin;
                    next = Calendar.getInstance();
                    next.set(Calendar.HOUR_OF_DAY, Integer.parseInt(qEnd[0]));
                    next.set(Calendar.MINUTE, Integer.parseInt(qEnd[1]));
                    next.set(Calendar.SECOND, 0);
                    if (crossesMidnight) {
                        next.add(Calendar.DATE, 1);
                    }
                }
            }
            setAlarm(next, pendingIntentGeneral);
            sp.edit()
                    .putLong("next_general_thikr_scheduled_time", next.getTimeInMillis())
                    .putString("next_general_thikr_scheduled_interval", intervalStr)
                    .commit();
        } catch (Exception e) {
            Log.e(TAG, "rescheduleGeneralThikrNow failed: " + e.getMessage());
        }
    }

    void setPeriodicAlarmManagerUpdates(AlarmManager alarmmnager) {
        if (context == null) {
            return;
        }
        Intent launchIntent = new Intent(context, ThikrBootReceiver.class);
        launchIntent.setAction("com.alaaeltaweel.thikrallah.Notification.ThikrBootReceiver.android.action.broadcast");
        Date dat = new Date();
        Calendar now = Calendar.getInstance();
        now.setTime(dat);

        PendingIntent intent = PendingIntent.getBroadcast(context, 100, launchIntent, PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar1 = Calendar.getInstance();
        calendar1.set(Calendar.HOUR_OF_DAY, 1);
        calendar1.set(Calendar.MINUTE, 15);
        calendar1.set(Calendar.SECOND, 0);

        if (calendar1.after(now)) {
            alarmmnager.setRepeating(AlarmManager.RTC_WAKEUP, calendar1.getTimeInMillis(), 12 * 60 * 60 * 1000, intent);
        } else {
            calendar1.add(Calendar.HOUR, 24);
            alarmmnager.setRepeating(AlarmManager.RTC_WAKEUP, calendar1.getTimeInMillis(), 12 * 60 * 60 * 1000, intent);
        }
        // ✅ Watchdog — يعيد تشغيل AthanTimerService لو مات
        Intent watchdogIntent = new Intent(context, ThikrBootReceiver.class);
        watchdogIntent.putExtra("isWatchdog", true);
        PendingIntent watchdogPending = PendingIntent.getBroadcast(
            context, 9999, watchdogIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmmnager.setRepeating(AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + (60 * 60 * 1000),
            60 * 60 * 1000, watchdogPending);
    }

    private Long getFutureTimeIfTimeInPast(Long time) {
        Long remainingTime = time - System.currentTimeMillis();
        if (remainingTime < 0) {
            return time + 24 * 60 * 60 * 1000;
        } else {
            return time;
        }
    }

    private void updateAllPrayerAlarms() {
        if (context == null) {
            return;
        }
        double latitude = Double.parseDouble(MainActivity.getLatitude(context));
        double longitude = Double.parseDouble(MainActivity.getLongitude(context));
        if (latitude == 0 && longitude == 0) {
            return;
        }
        updatePrayerAlarms(requestCodeAthan1, requestCodePreAthan1, requestCodeSilentOn1, requestCodeSilentOff1, requestCodeIqama1, "isFajrReminder", 0, MainActivity.DATA_TYPE_ATHAN1, "fajr");
        updatePrayerAlarms(requestCodeAthan2, requestCodePreAthan2, requestCodeSilentOn2, requestCodeSilentOff2, requestCodeIqama2, "isDuhrReminder", 2, MainActivity.DATA_TYPE_ATHAN2, "dhuhr");
        updatePrayerAlarms(requestCodeAthan3, requestCodePreAthan3, requestCodeSilentOn3, requestCodeSilentOff3, requestCodeIqama3, "isAsrReminder", 3, MainActivity.DATA_TYPE_ATHAN3, "asr");
        updatePrayerAlarms(requestCodeAthan4, requestCodePreAthan4, requestCodeSilentOn4, requestCodeSilentOff4, requestCodeIqama4, "isMaghribReminder", 5, MainActivity.DATA_TYPE_ATHAN4, "maghrib");
        updatePrayerAlarms(requestCodeAthan5, requestCodePreAthan5, requestCodeSilentOn5, requestCodeSilentOff5, requestCodeIqama5, "isIshaaReminder", 6, MainActivity.DATA_TYPE_ATHAN5, "isha");
    }
    private void updatePrayerAlarms(int requestCode, int preRequestCode, int silentOnCode, int silentOffCode, int iqamaCode, String isReminderPreference, int prayerPosition, String datatype, String prayerName) {
        if (context == null) {
            return;
        }
        PrayTime prayers = PrayTime.instancePrayTime(context);
        prayers.setTimeFormat(PrayTime.TIME_FORMAT_Time24);
        String[] prayerTimes = prayers.getPrayerTimes(context);

        if (prayerTimes[prayerPosition].equalsIgnoreCase(prayers.getInvalidTime())) {
            return;
        }
        boolean isAthanReminder = sharedPrefs.getBoolean(isReminderPreference, true);
        boolean isPreAthanReminder = sharedPrefs.getBoolean("isPreAthanReminder_" + prayerName, true);

        Intent launchIntent = new Intent(context, ThikrAlarmReceiver.class);

        Date dat = new Date();
        Calendar now = Calendar.getInstance();
        now.setTime(dat);

        // ✅ الأذان
        PendingIntent pendingIntentAthan = PendingIntent.getBroadcast(context, requestCode, launchIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", datatype), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmMgr.cancel(pendingIntentAthan);
        if (isAthanReminder) {
            Calendar calendar0 = Calendar.getInstance();
            calendar0.set(Calendar.HOUR_OF_DAY, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[0]));
            calendar0.set(Calendar.MINUTE, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[1]));
            calendar0.set(Calendar.SECOND, 0);
            if (calendar0.after(now)) {
                setAlarm(calendar0, pendingIntentAthan);
            } else {
                calendar0.add(Calendar.HOUR, 24);
                setAlarm(calendar0, pendingIntentAthan);
            }
        }

        // ✅ تنبيه قبل الصلاة بـ 15 دقيقة
        Intent preAthanIntent = new Intent(context, ThikrAlarmReceiver.class);
        preAthanIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", DATA_TYPE_PRE_ATHAN + "_" + prayerName);
        preAthanIntent.putExtra("prayer_name", prayerName);

        PendingIntent pendingIntentPreAthan = PendingIntent.getBroadcast(context, preRequestCode, preAthanIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmMgr.cancel(pendingIntentPreAthan);

        if (isAthanReminder && isPreAthanReminder) {
            Calendar calendarPre = Calendar.getInstance();
            calendarPre.set(Calendar.HOUR_OF_DAY, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[0]));
            calendarPre.set(Calendar.MINUTE, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[1]));
            calendarPre.set(Calendar.SECOND, 0);
            int preAthanMinutes;
try {
    preAthanMinutes = Integer.parseInt(sharedPrefs.getString("preAthanMinutes_" + prayerName, "15"));
    if (preAthanMinutes < 1) preAthanMinutes = 15;
} catch (NumberFormatException e) {
    preAthanMinutes = 15;
}
calendarPre.add(Calendar.MINUTE, -preAthanMinutes);

            if (calendarPre.after(now)) {
                setAlarm(calendarPre, pendingIntentPreAthan);
                Log.d(TAG, "pre-athan reminder set for " + prayerName + " at " + calendarPre.getTime());
            } else {
                calendarPre.add(Calendar.HOUR, 24);
                setAlarm(calendarPre, pendingIntentPreAthan);
            }
        }
        // ✅ الوضع الصامت أثناء الصلاة
        boolean isSilentModeEnabled = sharedPrefs.getBoolean("isSilentModeDuringPrayer", true);
        
        int silentDurationMinutes;
try {
    silentDurationMinutes = Integer.parseInt(sharedPrefs.getString("silentModeDurationMinutes", "15"));
    if (silentDurationMinutes < 1) silentDurationMinutes = 15;
} catch (NumberFormatException e) {
    silentDurationMinutes = 15;
}

        
Intent silentOnIntent = new Intent(context, SilentModeReceiver.class);
silentOnIntent.setAction(SilentModeReceiver.ACTION_SILENT_ON);
PendingIntent pendingSilentOn = PendingIntent.getBroadcast(context, silentOnCode, silentOnIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

Intent silentOffIntent = new Intent(context, SilentModeReceiver.class);
silentOffIntent.setAction(SilentModeReceiver.ACTION_SILENT_OFF);
PendingIntent pendingSilentOff = PendingIntent.getBroadcast(context, silentOffCode, silentOffIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

if (isAthanReminder && isSilentModeEnabled) {
    int iqamaMinutesForSilent;
    try {
        iqamaMinutesForSilent = Integer.parseInt(sharedPrefs.getString("iqamaMinutes_" + prayerName, "10"));
        if (iqamaMinutesForSilent < 1) iqamaMinutesForSilent = 10;
    } catch (NumberFormatException e) {
        iqamaMinutesForSilent = 10;
    }

    Calendar calendarSilentOnToday = Calendar.getInstance();
    calendarSilentOnToday.set(Calendar.HOUR_OF_DAY, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[0]));
    calendarSilentOnToday.set(Calendar.MINUTE, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[1]));
    calendarSilentOnToday.set(Calendar.SECOND, 0);
    calendarSilentOnToday.add(Calendar.MINUTE, iqamaMinutesForSilent);
    calendarSilentOnToday.add(Calendar.SECOND, 60); // ✅ هامش بسيط عشان صوت الإقامة ياخد فرصته الأول قبل ما الصمت يتفعل

    Calendar calendarSilentOffToday = (Calendar) calendarSilentOnToday.clone();
    calendarSilentOffToday.add(Calendar.MINUTE, silentDurationMinutes);

    if (now.after(calendarSilentOnToday) && now.before(calendarSilentOffToday)) {
        // ✅ بعد ريستارت الجهاز أو قتل التطبيق منبه الإنهاء بيضيع، والموبايل كان بيفضل صامت لحد تاني يوم.
        // تسجيل نفس المنبه تاني آمن (نفس الـ PendingIntent بيستبدل القديم)
        setAlarm(calendarSilentOffToday, pendingSilentOff);
        Log.d(TAG, "Inside active silent window for " + prayerName + ", re-armed OFF alarm");
    } else {
        alarmMgr.cancel(pendingSilentOn);
        alarmMgr.cancel(pendingSilentOff);

        Calendar calendarSilentOn = (Calendar) calendarSilentOnToday.clone();
        if (!calendarSilentOn.after(now)) {
            calendarSilentOn.add(Calendar.DAY_OF_YEAR, 1);
        }
        setAlarm(calendarSilentOn, pendingSilentOn);

        Calendar calendarSilentOff = (Calendar) calendarSilentOn.clone();
        calendarSilentOff.add(Calendar.MINUTE, silentDurationMinutes);
        setAlarm(calendarSilentOff, pendingSilentOff);

        Log.d(TAG, "Silent window for " + prayerName + ": " + calendarSilentOn.getTime() + " -> " + calendarSilentOff.getTime());
    }
} else {
    alarmMgr.cancel(pendingSilentOn);
    alarmMgr.cancel(pendingSilentOff);
}
        // ✅ الإقامة
        boolean isIqamaEnabled = sharedPrefs.getBoolean("isIqamaReminder_" + prayerName, false);
        int iqamaSound = sharedPrefs.getInt("iqamaSoundChoice_" + prayerName, 1);

        Intent iqamaIntent = new Intent(context, ThikrAlarmReceiver.class);
        iqamaIntent.putExtra("com.alaaeltaweel.thikrallah.datatype", "iqama");
        iqamaIntent.putExtra("prayer_name", prayerName);
        iqamaIntent.putExtra("iqama_sound", iqamaSound);
        PendingIntent pendingIqama = PendingIntent.getBroadcast(context, iqamaCode, iqamaIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmMgr.cancel(pendingIqama);

        if (isAthanReminder && isIqamaEnabled) {
            int iqamaMinutes;
            try {
                iqamaMinutes = Integer.parseInt(sharedPrefs.getString("iqamaMinutes_" + prayerName, "10"));
                if (iqamaMinutes < 1) iqamaMinutes = 10;
            } catch (NumberFormatException e) {
                iqamaMinutes = 10;
            }
            Calendar calendarIqama = Calendar.getInstance();
            calendarIqama.set(Calendar.HOUR_OF_DAY, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[0]));
            calendarIqama.set(Calendar.MINUTE, Integer.parseInt(prayerTimes[prayerPosition].split(":", 3)[1]));
            calendarIqama.set(Calendar.SECOND, 0);
            calendarIqama.add(Calendar.MINUTE, iqamaMinutes);
            if (!calendarIqama.after(now)) calendarIqama.add(Calendar.HOUR, 24);
            setAlarm(calendarIqama, pendingIqama);
            }
    }
}
