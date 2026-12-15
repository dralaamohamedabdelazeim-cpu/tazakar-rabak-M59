package com.alaaeltaweel.thikrallah.Notification;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.ThikrMediaPlayerService;

 // ✅ نُقل هنا من AthanScreenActivity عشان الدعاء يشتغل بمعزل تام عن فتح الشاشة
public class DuaPlayerHelper {

    private static final String TAG = "DuaPlayerHelper";
    private static volatile MediaPlayer duaMediaPlayer;
    // ✅ قفل بمستوى "الحالة" مش بمستوى "الوقت" - بيتصفر بس لما أذان جديد فعلي يبدأ
    // (مش زي القفل القديم اللي كان بيعتمد على فرق 6 ثواني، وده كان بيسمح بتشغيل الدعاء
    // مرتين لو المسارات المختلفة اللي بتنادي الدالة دي حصلت بفارق أكتر من 6 ثواني)
    private static volatile boolean duaTriggeredForCurrentAthan = false;

    // ✅ ينادَى لما أذان جديد فعلي يبدأ (من ThikrMediaPlayerService.play) عشان يسمح للدعاء
    // بعده يشتغل، مهما كان عدد المرات اللي هتتنادى فيها playDuaAfterAthan لنفس الأذان ده
    public static void resetGuardForNewAthan() {
        duaTriggeredForCurrentAthan = false;
    }

    public static synchronized boolean playDuaAfterAthan(Context context) {
        if (duaTriggeredForCurrentAthan) {
            // ✅ نداء مكرر لنفس الأذان: نرجّع الحقيقة (الدعاء شغال فعلًا ولا لأ)، مش true دايمًا،
            // عشان الخدمة ما تفضلش شغالة من غير سبب لو الدعاء مقفول أو اتخطى
            return duaMediaPlayer != null;
        }
        duaTriggeredForCurrentAthan = true;
        boolean isDuaEnabled = androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(context).getBoolean("isDuaAfterAthan", false);
        if (!isDuaEnabled) return false;

        // ✅ منع الدعاء لو في مكالمة شغالة دلوقتي
        if (isInCallNow(context)) {
            Log.d(TAG, "مكالمة شغالة - تم تخطي الدعاء بعد الأذان");
            return false;
        }

        // ✅ وقف أي ذكر عام شغال دلوقتي - الدعاء له الأولوية
        Bundle stopThikrData = new Bundle();
        stopThikrData.putInt("ACTION", ThikrMediaPlayerService.MEDIA_PLAYER_STOP);
        safeStartService(context, new Intent(context, ThikrMediaPlayerService.class).putExtras(stopThikrData));

        // وقف أي تشغيل سابق قبل ما نبدأ واحد جديد
        if (duaMediaPlayer != null) {
            try {
                if (duaMediaPlayer.isPlaying()) duaMediaPlayer.stop();
            } catch (IllegalStateException ignored) {}
            duaMediaPlayer.release();
            duaMediaPlayer = null;
        }

        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.requestAudioFocus(null,
                AudioManager.STREAM_ALARM,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        }
        // ✅ نبني الـ MediaPlayer يدويًا (بدل MediaPlayer.create الافتراضي) عشان نحطه
        // على نفس قناة صوت الأذان (الإشعارات) مش قناة الميديا، عشان يتبع نفس مستوى الصوت
        final MediaPlayer player = new MediaPlayer();
        android.content.res.AssetFileDescriptor afd = null;
        boolean prepared = false;
        try {
            player.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            afd = context.getResources().openRawResourceFd(R.raw.dua_after_athan);
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            player.prepare();
            prepared = true;
        } catch (Exception e) {
            Log.e(TAG, "فشل تحميل ملف الدعاء dua_after_athan.mp3: " + e.getMessage());
        } finally {
            if (afd != null) {
                try { afd.close(); } catch (Exception ignored) {}
            }
        }
        if (!prepared) {
            // ✅ نحرر المشغّل عشان ما يتسربش
            try { player.release(); } catch (Exception ignored) {}
            if (am != null) am.abandonAudioFocus(null);
            return false;
        }
        duaMediaPlayer = player;
        // ✅ لو الأذان كان مكتوم (بالقلب أو زرار الصوت)، الدعاء يفضل مكتوم كمان بدل ما يرجع عالي فجأة
        // ولو مش مكتوم، الدعاء بيشتغل بنفس مستوى "صوت الأذان" اللي المستخدم حدده في الإعدادات
        if (ThikrMediaPlayerService.lastAthanWasMuted) {
            try { duaMediaPlayer.setVolume(0f, 0f); } catch (Exception ignored) {}
        } else {
            float duaVolume = getAthanVolumeFloat(context);
            try { duaMediaPlayer.setVolume(duaVolume, duaVolume); } catch (Exception ignored) {}
        }
        // ✅ لو المشغّل فشل أثناء التشغيل: نفضّيه، عشان isDuaPlaying() ما يفضلش true للأبد ويوقف الأذكار العامة
        duaMediaPlayer.setOnErrorListener((mp, what, extra) -> {
            Log.e(TAG, "خطأ في مشغّل الدعاء: " + what + "/" + extra);
            try { mp.release(); } catch (Exception ignored) {}
            if (duaMediaPlayer == mp) duaMediaPlayer = null;
            if (am != null) am.abandonAudioFocus(null);
            android.app.NotificationManager nmErr = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nmErr != null) nmErr.cancel(9911);
            notifyDuaEnded(context);
            return true;
        });
        duaMediaPlayer.setOnCompletionListener(mp -> {
            try { mp.release(); } catch (Exception ignored) {}
            if (duaMediaPlayer == mp) duaMediaPlayer = null;
            if (am != null) am.abandonAudioFocus(null); // ✅ سيب الميكروفون بعد ما الدعاء يخلص
            android.app.NotificationManager nmDone = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nmDone != null) nmDone.cancel(9911);
            notifyDuaEnded(context); // ✅ خلاص، الخدمة تقدر تقفل نفسها دلوقتي
        });
        try {
            player.start();
        } catch (Exception e) {
            Log.e(TAG, "فشل بدء الدعاء: " + e.getMessage());
            try { player.release(); } catch (Exception ignored) {}
            duaMediaPlayer = null;
            if (am != null) am.abandonAudioFocus(null);
            return false;
        }
        showDuaStopNotification(context);

        // ✅ نخلي الخدمة تفضل محمية (foreground) طول ما الدعاء شغال، عشان أندرويد ميقفلهاش قبل ما يخلص
        Bundle duaStartedData = new Bundle();
        duaStartedData.putInt("ACTION", ThikrMediaPlayerService.MEDIA_PLAYER_DUA_STARTED);
        safeStartService(context, new Intent(context, ThikrMediaPlayerService.class).putExtras(duaStartedData));

        return true;
    }

    public static void stopDua(Context context) {
        if (duaMediaPlayer != null) {
            try { if (duaMediaPlayer.isPlaying()) duaMediaPlayer.stop(); } catch (Exception ignored) {}
            try { duaMediaPlayer.release(); } catch (Exception ignored) {}
            duaMediaPlayer = null;
        }
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
      if (am != null) am.abandonAudioFocus(null);// ✅ سيب الميكروفون هنا كمان لو المستخدم وقف الدعاء يدوي
        android.app.NotificationManager nm = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(9911);
        notifyDuaEnded(context); // ✅ خلاص، الخدمة تقدر تقفل نفسها دلوقتي
    }

    // ✅ يبعت للخدمة إنها تقدر تقفل نفسها بأمان دلوقتي
    private static void notifyDuaEnded(Context context) {
        Bundle duaEndedData = new Bundle();
        duaEndedData.putInt("ACTION", ThikrMediaPlayerService.MEDIA_PLAYER_DUA_ENDED);
        safeStartService(context, new Intent(context, ThikrMediaPlayerService.class).putExtras(duaEndedData));
    }

    // ✅ startService ممكن ترمي IllegalStateException على أندرويد 8+ لو التطبيق في الخلفية - ما نسيبهاش توقع الدعاء/التطبيق
    private static void safeStartService(Context context, Intent intent) {
        try {
            context.startService(intent);
        } catch (Exception e) {
            Log.e(TAG, "startService failed: " + e.getMessage());
        }
    }

    public static boolean isDuaPlaying() {
        return duaMediaPlayer != null;
    }

    // ✅ نفس معادلة حساب مستوى صوت الأذان (خطية 1:1) المستخدمة في ThikrMediaPlayerService
    // عشان الدعاء يتبع نفس المستوى بالظبط
    private static float getAthanVolumeFloat(Context context) {
        android.content.SharedPreferences prefs = androidx.preference.PreferenceManager
                .getDefaultSharedPreferences(context);
        int athanVolumeLevel = prefs.getInt("athan_volume", 100);
        float vol = athanVolumeLevel / 100f;
        if (vol < 0f) vol = 0f;
        else if (vol > 1f) vol = 1f;
        return vol;
    }

    // ✅ التحقق من وجود مكالمة هاتفية دلوقتي
    private static boolean isInCallNow(Context context) {
        return CallStateHelper.isRealCall(context);
    }

    private static void showDuaStopNotification(Context context) {
        android.app.NotificationManager nm = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        android.app.Notification notif = buildDuaNotification(context);
        if (nm != null && notif != null) {
            nm.notify(9911, notif);
        }
    }

    // ✅ نفس إشعار الدعاء، لكن كدالة قابلة لإعادة الاستخدام (مع startForeground برضو)
    public static android.app.Notification buildDuaNotification(Context context) {
        // ✅ معرّف قناة جديد (v4) عشان التغيير يتطبق حتى على اللي مثبتين التطبيق بالفعل -
        // أندرويد مبيسمحش بتغيير إعدادات قناة موجودة بالكود بعد إنشائها أول مرة
        String channelId = "dua_stop_channel_v4";
        android.app.NotificationManager nm = (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                channelId, "الدعاء بعد الأذان", android.app.NotificationManager.IMPORTANCE_DEFAULT);
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            // ✅ من غير صوت خالص - عشان مايتضاربش مع صوت الدعاء نفسه اللي التطبيق بيشغله
            channel.setSound(null, null);
            nm.createNotificationChannel(channel);
        }
        Intent stopIntent = new Intent(context, ThikrAlarmReceiver.class);
        stopIntent.setAction("com.alaaeltaweel.thikrallah.STOP_DUA");
        PendingIntent stopPi = PendingIntent.getBroadcast(context, 9911, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("الدعاء بعد الأذان")
            .setContentText("جاري تشغيل الدعاء - اضغط للإيقاف")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(0, "إيقاف", stopPi)
            .setContentIntent(stopPi)
            // ✅ من غير setFullScreenIntent خالص - ده كان سبب توقف الذكر العام قبل كده
            .build();
    }
}
