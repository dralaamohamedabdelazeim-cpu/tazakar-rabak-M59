package com.alaaeltaweel.thikrallah.Utilities;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;

/**
 * جدولة منبه دقيق بأمان. على أندرويد 12 فما فوق لو إذن "المنبهات الدقيقة" مش ممنوح،
 * setExactAndAllowWhileIdle بترمي SecurityException وتقفل التطبيق (حتى وقت الفتح).
 * هنا بنجرب الدقيق الأول، ولو اترفض بنرجع لمنبه تقريبي بدل ما التطبيق يقع.
 */
public final class SafeAlarm {
    private SafeAlarm() {
    }

    public static void setExactAndAllowWhileIdle(AlarmManager am, int type, long triggerAtMillis, PendingIntent pi) {
        if (am == null || pi == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(type, triggerAtMillis, pi);
            } else {
                am.setExact(type, triggerAtMillis, pi);
            }
        } catch (SecurityException e) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(type, triggerAtMillis, pi);
                } else {
                    am.set(type, triggerAtMillis, pi);
                }
            } catch (Exception ignored) {
            }
        } catch (Exception ignored) {
        }
    }
}
