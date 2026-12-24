package com.alaaeltaweel.thikrallah.Utilities;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/**
 * تشغيل خدمة من الخلفية بأمان: أندرويد 12 فما فوق ممكن يرفض
 * (ForegroundServiceStartNotAllowedException) ويقفل التطبيق.
 */
public final class SafeStart {
    private SafeStart() {
    }

    public static void foreground(Context context, Intent intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException e) {
            Log.e("SafeStart", "service start refused", e);
        }
    }
}
