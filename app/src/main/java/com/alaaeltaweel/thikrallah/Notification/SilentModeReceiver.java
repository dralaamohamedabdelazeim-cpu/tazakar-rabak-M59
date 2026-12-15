package com.alaaeltaweel.thikrallah.Notification;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.preference.PreferenceManager;
import android.util.Log;

import com.alaaeltaweel.thikrallah.ThikrMediaPlayerService;
import com.alaaeltaweel.thikrallah.Utilities.SafeAlarm;

public class SilentModeReceiver extends BroadcastReceiver {
    private static final String TAG = "SilentModeReceiver";
    public static final String ACTION_SILENT_ON = "com.alaaeltaweel.thikrallah.SILENT_ON";
    public static final String ACTION_SILENT_OFF = "com.alaaeltaweel.thikrallah.SILENT_OFF";
    public static final String PREF_PREVIOUS_RINGER_MODE = "previousRingerModeBeforeSilent";
    public static final String PREF_SILENT_ACTIVE_BY_APP = "silentModeActiveByApp";

    // لو صوت الأذان/الإقامة/اقتربت الصلاة شغال وقت ميعاد الصامت، نستنى ونعيد المحاولة كل 10 ثواني لحد دقيقتين
    private static final String EXTRA_ATTEMPT = "silent_attempt";
    private static final String EXTRA_DELAYED_OFF = "silent_delayed_off";
    private static final String PREF_OFF_NOT_BEFORE = "silentOffNotBefore";
    private static final long RETRY_MS = 10_000L;
    private static final int MAX_ATTEMPTS = 12;
    public static final int RETRY_ON_CODE = 73101;
    public static final int DELAYED_OFF_CODE = 73102;

    private static boolean prayerSoundActive() {
        return ThikrMediaPlayerService.isAthanSoundActive
                || PrayerReminderSoundService.reminderSoundActive
                || DuaPlayerHelper.isDuaPlaying();
    }

    // ✅ بيلغي منبهات إعادة المحاولة والإنهاء المتأخر (73101/73102) - بتتنادى لما الميزة تتقفل
    public static void cancelExtraAlarms(Context context) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            int[] codes = {RETRY_ON_CODE, DELAYED_OFF_CODE};
            String[] actions = {ACTION_SILENT_ON, ACTION_SILENT_OFF};
            for (int k = 0; k < codes.length; k++) {
                Intent i = new Intent(context, SilentModeReceiver.class);
                i.setAction(actions[k]);
                PendingIntent pi = PendingIntent.getBroadcast(context, codes[k], i,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
                if (pi != null) {
                    am.cancel(pi);
                    pi.cancel();
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "cancelExtraAlarms failed", e);
        }
    }

    private static void dbg(Context context, String msg) {
        Log.d(TAG, msg);
        try { com.alaaeltaweel.thikrallah.Utilities.ThikrDebugLog.log(context, "الصامت: " + msg); } catch (Throwable ignored) { }
    }

    private static int durationMinutes(SharedPreferences prefs) {
        int minutes = 15;
        try { minutes = Integer.parseInt(prefs.getString("silentModeDurationMinutes", "15")); } catch (Exception ignored) { }
        return minutes < 1 ? 15 : minutes;
    }

    // ✅ منبه إنهاء إجباري: بيتحدد من وقت التفعيل الفعلي دايمًا، ومبيعتمدش على منبه الإنهاء الأصلي
    private static void scheduleForcedOff(Context context, SharedPreferences prefs) {
        long offAt = System.currentTimeMillis() + durationMinutes(prefs) * 60_000L;
        prefs.edit().putLong(PREF_OFF_NOT_BEFORE, offAt).commit();
        schedule(context, ACTION_SILENT_OFF, DELAYED_OFF_CODE, offAt, 0, true);
        dbg(context, "اتجدول إنهاء إجباري الساعة " + new java.util.Date(offAt));
    }

    // ✅ شبكة أمان: لو الصامت شغال ومفيش منبه إنهاء (ريستارت/قتل التطبيق/منبه ضاع) نرجّع جدولته
    public static void ensureEndScheduled(Context context) {
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            if (!prefs.getBoolean(PREF_SILENT_ACTIVE_BY_APP, false)) return;
            long notBefore = prefs.getLong(PREF_OFF_NOT_BEFORE, 0);
            long at = Math.max(notBefore, System.currentTimeMillis() + 5_000L);
            schedule(context, ACTION_SILENT_OFF, DELAYED_OFF_CODE, at, 0, true);
            dbg(context, "الصامت شغال: اتأكدنا إن في منبه إنهاء الساعة " + new java.util.Date(at));
        } catch (Exception e) {
            Log.e(TAG, "ensureEndScheduled failed", e);
        }
    }

    private static void schedule(Context context, String action, int requestCode, long atMillis, int attempt, boolean delayedOff) {
        try {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            Intent i = new Intent(context, SilentModeReceiver.class);
            i.setAction(action);
            i.putExtra(EXTRA_ATTEMPT, attempt);
            i.putExtra(EXTRA_DELAYED_OFF, delayedOff);
            PendingIntent pi = PendingIntent.getBroadcast(context, requestCode, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            SafeAlarm.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, atMillis, pi);
        } catch (Exception e) {
            Log.e(TAG, "schedule failed", e);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || intent.getAction() == null) return;

        AudioManager audioManager =
            (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null) return;

        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

        // ✅ تغيير وضع الرنين محتاج إذن "عدم الإزعاج" خاص - لو المستخدم فعّل الميزة من غير
        // ما يمنح الإذن ده، setRingerMode() كانت بترمي Crash. دلوقتي بنتأكد الأول ونطلع بهدوء
        if (ACTION_SILENT_ON.equals(intent.getAction())) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null || !nm.isNotificationPolicyAccessGranted()) {
                Log.w(TAG, "DND access not granted - skipping ringer mode change to avoid crash");
                return;
            }
        }

        if (ACTION_SILENT_ON.equals(intent.getAction())) {
            // ✅ لو الميزة اتقفلت بعد جدولة المحاولة، ما نفعّلش الصمت
            if (!prefs.getBoolean("isSilentModeDuringPrayer", true)) {
                Log.d(TAG, "Silent mode feature disabled - ignoring SILENT_ON");
                return;
            }
            // لو صوت صلاة شغال دلوقتي، ما نقطعوش: نستنى ونعيد المحاولة بعد 10 ثواني (لحد دقيقتين)
            int attempt = intent.getIntExtra(EXTRA_ATTEMPT, 0);
            if (prayerSoundActive() && attempt < MAX_ATTEMPTS) {
                Log.d(TAG, "Prayer sound active, delaying silent mode (attempt " + (attempt + 1) + ")");
                schedule(context, ACTION_SILENT_ON, RETRY_ON_CODE, System.currentTimeMillis() + RETRY_MS, attempt + 1, false);
                return;
            }
            boolean alreadyActive = prefs.getBoolean(PREF_SILENT_ACTIVE_BY_APP, false);
            if (alreadyActive) {
                // ✅ إحنا فعلنا الصمت بالفعل ولسه ما رجعناهوش - متسجلش وضع جديد فوق المسجل الأصلي
                Log.d(TAG, "Silent mode already active by app, keeping original saved mode");
                try { audioManager.setRingerMode(AudioManager.RINGER_MODE_VIBRATE); } catch (Exception e) { Log.e(TAG, "setRingerMode failed", e); }
                scheduleForcedOff(context, prefs);   // ✅ نتأكد إن في إنهاء للنافذة الجديدة
                return;
            }
            int currentMode = audioManager.getRingerMode();
            if (currentMode == AudioManager.RINGER_MODE_SILENT) {
                // ✅ المستخدم أصلًا على "صامت تمامًا" - منحوّلوش لاهتزاز ومنسجلش حاجة نرجعها
                Log.d(TAG, "Ringer already SILENT - leaving it untouched");
                prefs.edit().putLong(PREF_OFF_NOT_BEFORE, 0).commit();
                return;
            }
            prefs.edit()
                .putInt(PREF_PREVIOUS_RINGER_MODE, currentMode)
                .putBoolean(PREF_SILENT_ACTIVE_BY_APP, true)
                .commit();
            try { audioManager.setRingerMode(AudioManager.RINGER_MODE_VIBRATE); } catch (Exception e) { Log.e(TAG, "setRingerMode failed", e); }
            Log.d(TAG, "Silent mode ON, previous mode was " + currentMode);
            dbg(context, "اشتغل (محاولة " + attempt + ")، الوضع السابق=" + currentMode);
            // ✅ دايمًا نجدول إنهاء إجباري من وقت التفعيل الفعلي (مش بس لو التفعيل اتأخر)
            scheduleForcedOff(context, prefs);
        } else if (ACTION_SILENT_OFF.equals(intent.getAction())) {
            // لو التفعيل اتأخر، منبه الإنهاء الأصلي بيجي بدري: نتجاهله ونسيب المنبه المتأخر هو اللي ينهي
            long notBefore = prefs.getLong(PREF_OFF_NOT_BEFORE, 0);
            boolean delayedOff = intent.getBooleanExtra(EXTRA_DELAYED_OFF, false);
            if (!delayedOff && notBefore > System.currentTimeMillis() + 3000) {
                dbg(context, "تجاهلنا الإنهاء الأصلي، مستنيين الإنهاء الإجباري");
                return;
            }
            prefs.edit().putLong(PREF_OFF_NOT_BEFORE, 0).commit();
            // ✅ لو إحنا مش اللي فعّلنا الصمت (منبه إنهاء زيادة أو متأخر)، متغيرش وضع الرنين بوضع قديم
            if (!prefs.getBoolean(PREF_SILENT_ACTIVE_BY_APP, false)) {
                dbg(context, "طلب إنهاء اتجاهل: الصامت مكنش شغال من التطبيق");
                return;
            }
            int previousMode = prefs.getInt(PREF_PREVIOUS_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL);
            try {
                audioManager.setRingerMode(previousMode);
                // ✅ اتشال setMode: مش شغلة التطبيق يغيّر وضع الصوت في النظام (ممكن يبوّظ مكالمة بترن)
            } catch (Exception e) {
                // ✅ حتى لو الاسترجاع فشل (مثلًا الإذن اتشال) بنصفّر العلم عشان ما نفضلش عالقين
                Log.e(TAG, "setRingerMode failed", e);
            }
            prefs.edit().putBoolean(PREF_SILENT_ACTIVE_BY_APP, false).commit();
            dbg(context, "اتنهى، رجّعنا الوضع " + previousMode);
        }
        // ✅ اتشال فرع STOP_SOUND: كان بيخلي صوت المنبه (ALARM) صفر بشكل دائم أول ما المستخدم يضغط
        // على إشعار اقتربت الصلاة/الإقامة، وبعدها كل التنبيهات اللي بتشتغل على صوت المنبه تبقى صامتة.
    }
}
