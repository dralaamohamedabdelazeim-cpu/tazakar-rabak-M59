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
            boolean inComm = am.getMode() == android.media.AudioManager.MODE_IN_COMMUNICATION;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                boolean voipPlayback = hasVoipPlayback(am);
                boolean voipRecording = hasVoipRecording(am);
                // مكالمة إنترنت: (وضع IN_COMMUNICATION + صوت أو مايك مكالمات) أو (صوت ومايك مكالمات مع بعض حتى لو الوضع ما اتغيّرش)
                if ((inComm && (voipPlayback || voipRecording)) || (voipPlayback && voipRecording)) {
                    logWhy(ctx, "مكالمة إنترنت (وضع=" + am.getMode() + " صوت=" + voipPlayback + " مايك=" + voipRecording + ")");
                    return true;
                }
                logSnapshot(ctx, am);
                return false;
            }
            if (inComm) {
                logWhy(ctx, "مكالمة إنترنت (IN_COMMUNICATION)");
                return true;   // أندرويد أقدم من 8: مفيش طريقة تانية
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean hasVoipPlayback(android.media.AudioManager am) {
        try {
            java.util.List<android.media.AudioPlaybackConfiguration> configs = am.getActivePlaybackConfigurations();
            if (configs != null) {
                for (android.media.AudioPlaybackConfiguration c : configs) {
                    android.media.AudioAttributes a = c.getAudioAttributes();
                    if (a == null) continue;
                    int u = a.getUsage();
                    if (u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION
                            || u == android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING) return true;
                }
            }
        } catch (Exception ignored) { }
        return false;
    }

    // مايك شغال بمصدر "مكالمات" (VOICE_COMMUNICATION) = تطبيق مكالمات بيسجل صوتك دلوقتي
    private static boolean hasVoipRecording(android.media.AudioManager am) {
        try {
            if (android.os.Build.VERSION.SDK_INT < 24) return false;
            java.util.List<android.media.AudioRecordingConfiguration> rc = am.getActiveRecordingConfigurations();
            if (rc != null) {
                for (android.media.AudioRecordingConfiguration c : rc) {
                    if (c.getClientAudioSource() == android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION) return true;
                }
            }
        } catch (Exception ignored) { }
        return false;
    }

    private static volatile long lastSnapMs = 0;

    // تشخيص: لما الفحص يقول "مفيش مكالمة" ولسه في حاجة مشبوهة في الصوت، نسجّل الحالة عشان نعرف ليه
    private static void logSnapshot(Context ctx, android.media.AudioManager am) {
        try {
            long now = System.currentTimeMillis();
            if (now - lastSnapMs < 60000) return;
            StringBuilder sb = new StringBuilder();
            int mode = am.getMode();
            sb.append("وضع=").append(mode);
            int recCount = 0;
            if (android.os.Build.VERSION.SDK_INT >= 24) {
                java.util.List<android.media.AudioRecordingConfiguration> rc = am.getActiveRecordingConfigurations();
                if (rc != null) {
                    recCount = rc.size();
                    sb.append(" مايك=[");
                    for (android.media.AudioRecordingConfiguration c : rc) sb.append(c.getClientAudioSource()).append(' ');
                    sb.append("]");
                }
            }
            java.util.List<android.media.AudioPlaybackConfiguration> pc = am.getActivePlaybackConfigurations();
            if (pc != null) {
                sb.append(" تشغيل=[");
                for (android.media.AudioPlaybackConfiguration c : pc) {
                    android.media.AudioAttributes a = c.getAudioAttributes();
                    if (a != null) sb.append(a.getUsage()).append(' ');
                }
                sb.append("]");
            }
            if (mode == android.media.AudioManager.MODE_NORMAL && recCount == 0) return;   // مفيش حاجة مشبوهة
            lastSnapMs = now;
            com.alaaeltaweel.thikrallah.Utilities.ThikrDebugLog.log(ctx, "مفيش مكالمة بالفحص، حالة الصوت: " + sb);
        } catch (Throwable ignored) { }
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
