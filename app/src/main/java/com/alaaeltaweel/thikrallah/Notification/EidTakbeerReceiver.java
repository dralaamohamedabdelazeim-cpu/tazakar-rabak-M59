package com.alaaeltaweel.thikrallah.Notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/** منبه تكبيرات العيد: بيشغل التكبير وبعدين بيجدول أقرب موعد جاي */
public class EidTakbeerReceiver extends BroadcastReceiver {
    private static final String TAG = "EidTakbeerReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String kind = intent.getStringExtra(PrayerReminderSoundService.EXTRA_KIND);
        String prayer = intent.getStringExtra(PrayerReminderSoundService.EXTRA_PRAYER);
        try {
            if (kind != null) {
                Intent serviceIntent = new Intent(context, PrayerReminderSoundService.class)
                        .putExtra(PrayerReminderSoundService.EXTRA_KIND, kind)
                        .putExtra(PrayerReminderSoundService.EXTRA_PRAYER, prayer == null ? "eid" : prayer);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    com.alaaeltaweel.thikrallah.Utilities.SafeStart.foreground(context, serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "start takbeer failed: " + e.getMessage());
        }
        try {
            new MyAlarmsManager(context.getApplicationContext()).updateEidTakbeerAlarm();
        } catch (Exception e) {
            Log.e(TAG, "reschedule failed: " + e.getMessage());
        }
    }
}
