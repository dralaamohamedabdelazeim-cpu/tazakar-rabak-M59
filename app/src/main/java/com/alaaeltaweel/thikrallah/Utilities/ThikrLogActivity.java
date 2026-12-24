package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import androidx.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** شاشة تشخيص الأذكار العامة: حالة الإعدادات والنظام + سجل آخر الخطوات. بتتشارك بزرار واحد. */
public class ThikrLogActivity extends Activity {

    private TextView body;

    private String snapshot() {
        StringBuilder sb = new StringBuilder();
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
            long now = System.currentTimeMillis();
            sb.append("الوقت الآن: ").append(ThikrDebugLog.fmt(now)).append("\n");
            sb.append("الجهاز: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
                    .append(" | أندرويد ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\n");
            sb.append("--- الإعدادات المحفوظة ---\n");
            sb.append("الذكر العام مفعّل: ").append(sp.getBoolean("RemindmeThroughTheDay", true)).append("\n");
            sb.append("الفاصل (دقيقة): ").append(sp.getString("RemindMeEvery", "?")).append("\n");
            sb.append("نوع التذكير: ").append(sp.getString("RemindmeThroughTheDayType", "?")).append(" (1 صوت+كتابة، 2 صوت فقط، 3 كتابة فقط)\n");
            sb.append("وقت عدم التذكير مفعّل: ").append(sp.getBoolean("quiet_time_choice", true))
                    .append(" من ").append(sp.getString("quiet_time_start", "22:00"))
                    .append(" إلى ").append(sp.getString("quiet_time_end", "22:00")).append("\n");
            sb.append("لا تذكير بعد الأذان بنصف ساعة: ").append(sp.getBoolean("quiet_time_after_athan_choice", true)).append("\n");
            long next = sp.getLong("next_general_thikr_scheduled_time", 0);
            sb.append("الميعاد الجاي المخزّن: ").append(next == 0 ? "لا يوجد" : ThikrDebugLog.fmt(next)).append("\n");
            long last = sp.getLong("last_general_thikr_time", 0);
            sb.append("آخر ذكر اتشغّل: ").append(last == 0 ? "لسه ما اشتغلش" : ThikrDebugLog.fmt(last)).append("\n\n");

            sb.append("--- حالة الهاتف ---\n");
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int rm = am.getRingerMode();
                sb.append("وضع الرنين: ").append(rm == AudioManager.RINGER_MODE_NORMAL ? "عادي" : rm == AudioManager.RINGER_MODE_VIBRATE ? "اهتزاز (الذكر مش هيشتغل)" : "صامت (الذكر مش هيشتغل)").append("\n");
                sb.append("صوت الإشعارات: ").append(am.getStreamVolume(AudioManager.STREAM_NOTIFICATION))
                        .append(" من ").append(am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)).append("\n");
                sb.append("صوت الوسائط: ").append(am.getStreamVolume(AudioManager.STREAM_MUSIC))
                        .append(" من ").append(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).append("\n");
                sb.append("وضع الصوت في النظام (mode): ").append(am.getMode()).append(" (0 عادي، 2 رنين، 3 مكالمة، 4 مكالمة إنترنت)\n");
            }
            if (Build.VERSION.SDK_INT >= 31) {
                AlarmManager alm = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                sb.append("إذن المنبهات الدقيقة: ").append(alm != null && alm.canScheduleExactAlarms()).append("\n");
            }
            if (Build.VERSION.SDK_INT >= 23) {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                sb.append("مستثنى من توفير البطارية: ").append(pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())).append("\n");
            }
            if (Build.VERSION.SDK_INT >= 23) {
                android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) sb.append("وضع عدم الإزعاج (1 = مفتوح للكل): ").append(nm.getCurrentInterruptionFilter()).append("\n");
            }
        } catch (Throwable t) {
            sb.append("\n(تعذّر قراءة بعض الحالات: ").append(t).append(")\n");
        }
        sb.append("\n--- مواعيد الأذان ---\n").append(PhoneCheck.report(this));
        // --- فحص المكالمات والأصوات الشغالة دلوقتي (عشان نعرف لو الأذان/الأذكار بيتأجلوا بسبب فحص المكالمة) ---
        try {
            sb.append("\n--- فحص المكالمات الآن ---\n");
            sb.append("نتيجة isRealCall: ").append(com.alaaeltaweel.thikrallah.Notification.CallStateHelper.isRealCall(this)).append("\n");
            sb.append("نتيجة الفحص القديم (وضع الصوت فقط): ").append(com.alaaeltaweel.thikrallah.Notification.CallStateHelper.isInCall(this, true)).append("\n");
            if (Build.VERSION.SDK_INT >= 26) {
                AudioManager am2 = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                java.util.List<android.media.AudioPlaybackConfiguration> cfgs = am2 != null ? am2.getActivePlaybackConfigurations() : null;
                sb.append("عدد المشغّلات الشغالة: ").append(cfgs == null ? 0 : cfgs.size()).append("\n");
                if (cfgs != null) {
                    for (android.media.AudioPlaybackConfiguration c : cfgs) {
                        android.media.AudioAttributes a = c.getAudioAttributes();
                        sb.append(" - usage=").append(a == null ? "null" : a.getUsage()).append(" (2 = مكالمة إنترنت، 3 = إشارة مكالمة)\n");
                    }
                }
            }
            String steps = ThikrDebugLog.read(this);
            if (steps != null && steps.length() > 0) {
                sb.append("\n--- سجل الخطوات ---\n").append(steps).append("\n");
            }
        } catch (Throwable t) {
            sb.append("\n(تعذّر فحص المكالمات: ").append(t).append(")\n");
        }
        sb.append("\n(نهاية التشخيص)\n");
        return sb.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 40, 24, 24);

        TextView title = new TextView(this);
        title.setText("تشخيص الأذكار العامة");
        title.setTextSize(19);
        title.setTextColor(0xFFD4AF37);
        title.setBackground(box());
        title.setPadding(32, 24, 32, 24);
        root.addView(title);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button share = new Button(this);
        share.setText("مشاركة");
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, snapshot());
                startActivity(Intent.createChooser(send, "مشاركة التشخيص"));
            }
        });
        style(share);
        row.addView(share, new LinearLayout.LayoutParams(0, -2, 1f));

        Button copy = new Button(this);
        copy.setText("نسخ");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("thikr", snapshot()));
            }
        });
        style(copy);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));

        Button refresh = new Button(this);
        refresh.setText("تحديث");
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                body.setText(snapshot());
            }
        });
        style(refresh);
        row.addView(refresh, new LinearLayout.LayoutParams(0, -2, 1f));

        Button clear = new Button(this);
        clear.setText("مسح السجل");
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ThikrDebugLog.clear(ThikrLogActivity.this);
                body.setText(snapshot());
            }
        });
        style(clear);
        row.addView(clear, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(row);

        body = new TextView(this);
        body.setTextSize(15);
        body.setTextColor(0xFFF3EBD6);
        body.setLineSpacing(0f, 1.25f);
        body.setPadding(32, 24, 32, 24);
        body.setTextIsSelectable(true);
        body.setText(snapshot());
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        scroll.setBackground(box()); // خلفية غامقة ثابتة علشان الكلام يبان على أي صورة
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private static android.graphics.drawable.GradientDrawable box() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(0xEE132038);
        d.setCornerRadius(36);
        d.setStroke(2, 0xFFD4AF37);
        return d;
    }

    private static void style(Button b) {
        b.setBackground(box());
        b.setTextColor(0xFFD4AF37);
    }
}
