package com.alaaeltaweel.thikrallah.Notification;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * شاشة الإقامة: بتظهر لما المستخدم يختار "شاشة كاملة" في "طريقة عرض الإقامة".
 * الصوت شغّال من PrayerReminderSoundService، والشاشة دي للعرض بس.
 */
public class IqamaScreenActivity extends Activity {

    public static final String EXTRA_PRAYER = "prayer_name";
    // أطول إقامة عندنا حوالي 13 ثانية، فبتقفل بعدها بـ 5 ثواني
    private static final long AUTO_CLOSE_MS = 18 * 1000L;

    private static final int BG = Color.parseColor("#0B1324");
    private static final int GOLD = Color.parseColor("#D4AF37");

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView prayerView;

    private final Runnable autoClose = this::finish;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        setContentView(buildUi());
        bindPrayer(getIntent());
        handler.postDelayed(autoClose, AUTO_CLOSE_MS);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bindPrayer(intent);
        handler.removeCallbacks(autoClose);
        handler.postDelayed(autoClose, AUTO_CLOSE_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(autoClose);
        super.onDestroy();
    }

    private void bindPrayer(Intent intent) {
        String key = intent != null ? intent.getStringExtra(EXTRA_PRAYER) : null;
        prayerView.setText("صلاة " + prayerName(key));
    }

    private static String prayerName(String key) {
        if (key == null) return "";
        switch (key) {
            case "fajr": return "الفجر";
            case "dhuhr": return "الظهر";
            case "asr": return "العصر";
            case "maghrib": return "المغرب";
            case "isha": return "العشاء";
            default: return "";
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));

        TextView head = new TextView(this);
        head.setText("حان وقت الإقامة");
        head.setTextColor(GOLD);
        head.setTextSize(20);
        head.setGravity(Gravity.CENTER);
        root.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        prayerView = new TextView(this);
        prayerView.setTextColor(Color.WHITE);
        prayerView.setTextSize(40);
        prayerView.setTypeface(Typeface.DEFAULT_BOLD);
        prayerView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(16);
        root.addView(prayerView, plp);

        TextView sub = new TextView(this);
        sub.setText("سَوُّوا صفوفكم، فإن تسوية الصف من تمام الصلاة");
        sub.setTextColor(Color.parseColor("#B8C2D6"));
        sub.setTextSize(16);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(20);
        root.addView(sub, slp);

        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        b1.topMargin = dp(48);
        root.addView(button("إيقاف الصوت وإغلاق", true, v -> {
            try {
                startService(new Intent(this, PrayerReminderSoundService.class)
                        .setAction(PrayerReminderSoundService.ACTION_STOP));
            } catch (Exception ignored) {
                // الصوت هيخلص لوحده
            }
            finish();
        }), b1);

        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        b2.topMargin = dp(12);
        root.addView(button("إغلاق", false, v -> finish()), b2);
        return root;
    }

    private TextView button(String label, boolean filled, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(filled ? BG : GOLD);
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(26));
        if (filled) {
            d.setColor(GOLD);
        } else {
            d.setColor(Color.TRANSPARENT);
            d.setStroke(dp(2), GOLD);
        }
        t.setBackground(d);
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }
}
