package com.alaaeltaweel.thikrallah.Notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.preference.PreferenceManager;

import androidx.core.app.NotificationCompat;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.R;

/** إشعار الشروق: صوت القناة هو زقزقة العصافير، أو من غير صوت. */
public class SunriseReceiver extends BroadcastReceiver {
    public static final String PREF_SOUND = "sunriseSound";
    public static final int SOUND_BIRDS_1 = 0;
    public static final int SOUND_SILENT = 2;
    public static final int SOUND_NONE = 3; // بدون صوت وبدون إشعار

    @Override
    public void onReceive(Context context, Intent intent) {
        int choice = PreferenceManager.getDefaultSharedPreferences(context).getInt(PREF_SOUND, SOUND_BIRDS_1);
        if (choice == SOUND_NONE) {
            // مفيش إشعار النهاردة، بس نجدول شروق بكرة
            new MyAlarmsManager(context.getApplicationContext()).UpdateAllApplicableAlarms();
            return;
        }
        int raw = choice == SOUND_SILENT ? 0 : (choice == 1 ? R.raw.sunrise_birds2 : R.raw.sunrise_birds1);
        Uri sound = raw == 0 ? null : Uri.parse("android.resource://" + context.getPackageName()
                + "/raw/" + context.getResources().getResourceEntryName(raw));
        // قناة لكل اختيار، لأن صوت القناة مينفعش يتغير بعد إنشائها
        String channelId = "sunrise_" + choice;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String name = context.getString(R.string.sunrise) + " - "
                    + (choice == SOUND_SILENT ? "صامت" : "عصافير " + (choice + 1));
            NotificationChannel channel = new NotificationChannel(channelId, name,
                    choice == SOUND_SILENT ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_HIGH);
            channel.setSound(sound, sound == null ? null : new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION).build());
            manager.createNotificationChannel(channel);
        }
        PendingIntent open = PendingIntent.getActivity(context, 600, new Intent(context, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(context.getString(R.string.sunrise))
                .setContentText("أشرقت الشمس")
                .setContentIntent(open)
                .setAutoCancel(true);
        if (sound != null) builder.setSound(sound).setPriority(Notification.PRIORITY_HIGH);
        else builder.setPriority(Notification.PRIORITY_LOW);
        manager.notify(600, builder.build());
        // نجدول شروق بكرة
        new MyAlarmsManager(context.getApplicationContext()).UpdateAllApplicableAlarms();
    }
}
