package com.alaaeltaweel.thikrallah.Notification;

import android.content.Context;
import android.media.AudioManager;
import android.telephony.TelephonyManager;

/**
 * فحص موحّد: هل في مكالمة دلوقتي؟
 * - وضع الصوت في النظام (من غير أي إذن): مكالمة عادية أو رنين مكالمة، ومكالمات الإنترنت (واتساب وغيره) لو includeVoip
 * - حالة الاتصال من TelephonyManager (محتاجة إذن READ_PHONE_STATE في أندرويد 12+، ولو مفيش إذن بنتجاهلها)
 */
public class CallStateHelper {
    public static boolean isInCall(Context ctx, boolean includeVoip) {
        return isInCall(ctx, includeVoip, false);
    }

    /**
     * scanPlayback: فحص إضافي لنوع الصوت الشغال من تطبيقات تانية (مكالمات ماسنجر وغيره اللي مبتغيّرش وضع الصوت).
     * بنستخدمه مع الأذان بس، عشان ممكن يدّي نتيجة غلط لو تطبيق سايب صوت مكالمات في الخلفية.
     */
    public static boolean isInCall(Context ctx, boolean includeVoip, boolean scanPlayback) {
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int mode = am.getMode();
                if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_RINGTONE) return true;
                if (includeVoip && mode == AudioManager.MODE_IN_COMMUNICATION) return true;
                // مكالمات الإنترنت أحياناً مبتغيّرش وضع الصوت، فنشوف نوع الصوت الشغال من تطبيقات تانية
                if (includeVoip && scanPlayback && android.os.Build.VERSION.SDK_INT >= 26) {
                    java.util.List<android.media.AudioPlaybackConfiguration> configs = am.getActivePlaybackConfigurations();
                    if (configs != null) {
                        for (android.media.AudioPlaybackConfiguration c : configs) {
                            android.media.AudioAttributes a = c.getAudioAttributes();
                            if (a == null) continue;
                            int u = a.getUsage();
                            if (u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION
                                    || u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING) {
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) { }
        try {
            TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null && tm.getCallState() != TelephonyManager.CALL_STATE_IDLE) return true;
        } catch (Exception ignored) { }   // SecurityException لو الإذن مش ممنوح
        return false;
    }
}
