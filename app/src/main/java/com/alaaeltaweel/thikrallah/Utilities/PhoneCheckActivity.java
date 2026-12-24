package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.alaaeltaweel.thikrallah.Fragments.PrefsGeneralFragment;
import com.alaaeltaweel.thikrallah.Notification.ThikrAlarmReceiver;

/** شاشة "ليه الأذان مش شغال؟". */
public class PhoneCheckActivity extends Activity {
    private static final int NAVY = 0xFF132038;
    private static final int GOLD = 0xFFD4AF37;
    private static final int CREAM = 0xFFF3EBD6;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle("ليه الأذان مش شغال؟");
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list.setPadding(dp(12), dp(16), dp(12), dp(16));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0B1224);
        scroll.setFitsSystemWindows(true);
        scroll.addView(list);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build(); // الحالة بتتحدث لما ترجع من الإعدادات
    }

    private void build() {
        list.removeAllViews();
        TextView title = text("ليه الأذان مش شغال؟", 21, GOLD);
        title.setGravity(Gravity.CENTER);
        list.addView(title);
        TextView sum = text(PhoneCheck.missing(this) == 0 ? "الأذونات كلها تمام" : "فيه أذونات ناقصة", 15, 0xFFC9BD9A);
        sum.setGravity(Gravity.CENTER);
        list.addView(sum);

        Uri me = Uri.parse("package:" + getPackageName());
        Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me);
        row("الإشعارات", PhoneCheck.notifications(this), Build.VERSION.SDK_INT >= 26
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()) : details);
        row("المنبهات الدقيقة", PhoneCheck.exactAlarms(this),
                new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", me));
        row("استثناء توفير البطارية", PhoneCheck.battery(this),
                new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", me));
        row("الظهور فوق التطبيقات", PhoneCheck.overlay(this),
                new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", me));
        row("الأذان بملء الشاشة", PhoneCheck.fullScreen(this),
                new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", me));
        row("الموقع (حدده من صفحة الأذان)", PhoneCheck.location(this), details);

        // التشغيل التلقائي: أندرويد ما بيسمحش نعرف حالته
        Intent auto = details;
        for (Intent i : PrefsGeneralFragment.POWERMANAGER_INTENTS) {
            if (getPackageManager().resolveActivity(i, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY) != null) {
                auto = i;
                break;
            }
        }
        add("!", 0xFFB8860B, "التشغيل التلقائي (راجعها بنفسك)", "فتح", auto);

        TextView test = text("جرب الأذان بعد دقيقة", 17, NAVY);
        test.setGravity(Gravity.CENTER);
        test.setPadding(0, dp(12), 0, dp(12));
        test.setBackground(shape(GOLD));
        test.setOnClickListener(v -> testAthan());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(16);
        list.addView(test, lp);
    }

    private void row(String name, boolean ok, Intent fix) {
        add(ok ? "✓" : "✗", ok ? 0xFF2E9E5B : 0xFFD9534F, name, ok ? null : "تفعيل", fix);
    }

    private void add(String mark, int color, String name, String action, Intent intent) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        row.setBackground(shape(NAVY));
        TextView m = text(mark, 16, 0xFFFFFFFF);
        m.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        m.setBackground(circle);
        row.addView(m, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView n = text(name, 16, CREAM);
        n.setPadding(dp(10), 0, dp(10), 0);
        row.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        if (action != null) {
            TextView b = text(action, 14, GOLD);
            b.setPadding(dp(14), dp(6), dp(14), dp(6));
            b.setBackground(shape(NAVY));
            b.setOnClickListener(v -> {
                try {
                    startActivity(intent);
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + getPackageName())));
                    } catch (Exception ignored) {
                    }
                }
            });
            row.addView(b);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        list.addView(row, lp);
    }

    private void testAthan() {
        Intent i = new Intent(this, ThikrAlarmReceiver.class)
                .putExtra("com.alaaeltaweel.thikrallah.datatype", "athan1")
                .putExtra("isTestTrigger", true);
        PendingIntent pi = PendingIntent.getBroadcast(this, 9912, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        long at = System.currentTimeMillis() + 60000L;
        if (PhoneCheck.exactAlarms(this)) {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, pi), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
        Toast.makeText(this, "اقفل الشاشة واستنى دقيقة", Toast.LENGTH_LONG).show();
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private GradientDrawable shape(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(1), GOLD);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
