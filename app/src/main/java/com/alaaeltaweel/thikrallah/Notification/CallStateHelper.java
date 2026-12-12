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

    private static volatile long lastLogMs = 0;

    private static void logWhy(Context ctx, String why) {
        // سطر واحد كل دقيقة بالكتير في سجل التطبيق، عشان نعرف ليه الصوت اتأجل
        long now = System.currentTimeMillis();
        if (now - lastLogMs < 60000) return;
        lastLogMs = now;
        com.alaaeltaweel.thikrallah.Utilities.ThikrDebugLog.log(ctx, "اتعتبرت مكالمة: " + why);
    }

    /**
     * مكالمة حقيقية:
     * 1) تليفون عادي أو رنين: (وضع IN_CALL / RINGTONE أو حالة TelephonyManager).
     * 2) مكالمة إنترنت (واتساب وغيره): لازم الشرطين مع بعض: وضع الصوت IN_COMMUNICATION
     *    + في صوت مكالمات (VOICE_COMMUNICATION) شغال فعلاً (أندرويد 8+).
     * فحص الصوت الشغال لوحده مش كفاية: أي تطبيق ممكن يسيب مشغّل بالنوع ده في الخلفية،
     * وده كان بيخلي الأذان والأذكار يتأجلوا أو يتكتموا من غير مكالمة.
     */
    public static boolean isRealCall(Context ctx) {
        try {
            if (isInCall(ctx, false, false)) {   // مكالمة تليفون / رنين
                String detail = "";
                try {
                    android.media.AudioManager am0 = (android.media.AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                    if (am0 != null) detail += "وضع الصوت=" + am0.getMode() + " ";
                    TelephonyManager tm0 = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
                    if (tm0 != null) detail += "حالة الاتصال=" + tm0.getCallState();
                } catch (Exception ignored) { }
                logWhy(ctx, "تليفون (" + detail.trim() + ")");
                return true;
            }
            android.media.AudioManager am = (android.media.AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return false;
            if (am.getMode() != android.media.AudioManager.MODE_IN_COMMUNICATION) return false;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                java.util.List<android.media.AudioPlaybackConfiguration> configs = am.getActivePlaybackConfigurations();
                if (configs != null) {
                    for (android.media.AudioPlaybackConfiguration c : configs) {
                        android.media.AudioAttributes a = c.getAudioAttributes();
                        if (a == null) continue;
                        int u = a.getUsage();
                        if (u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION
                                || u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING) {
                            logWhy(ctx, "مكالمة إنترنت (IN_COMMUNICATION + صوت مكالمات شغال)");
                            return true;
                        }
                    }
                }
                return false;   // وضع IN_COMMUNICATION من غير صوت مكالمات = تطبيق زي تيك توك، مش مكالمة
            }
            logWhy(ctx, "مكالمة إنترنت (IN_COMMUNICATION)");
            return true;   // أندرويد أقدم من 8: مفيش طريقة تانية
        } catch (Exception e) {
            return false;
        }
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
