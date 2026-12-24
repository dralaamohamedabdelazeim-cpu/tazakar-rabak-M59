package com.alaaeltaweel.thikrallah.Notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * اتلغى التذكير التاني لأذكار الصباح والمساء علشان يفضل إشعار واحد بس
 * (اللي بيطلع من ThikrService في الميعاد اللي المستخدم محدده).
 */
public class AthkarReminderReceiver extends BroadcastReceiver {
    public static final String EXTRA_ATHKAR_TYPE = "athkar_type";
    public static final String CHANNEL_ID = "athkar_reminder_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        // مفيش إشعار ولا إعادة جدولة
    }
}
