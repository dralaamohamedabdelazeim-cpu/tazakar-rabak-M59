package com.alaaeltaweel.thikrallah.Notification;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.PrayTime;

/**
 * ضبط مواقيت الأذان بالدقايق لكل صلاة. القيم بتتحفظ في prayer_adjust_<الصلاة>
 * وبتتطبق على كل حاجة بتحسب المواقيت (الأذان والإقامة والتنبيهات والشاشة الرئيسية).
 */
public class PrayerTimesAdjustActivity extends AppCompatActivity {

    private static final int MAX_MINUTES = 30;
    // ترتيب PrayTime: 0 فجر، 1 شروق، 2 ظهر، 3 عصر، 4 غروب (مش ظاهر)، 5 مغرب، 6 عشاء
    private static final int[] INDEX = {0, 1, 2, 3, 5, 6};
    private static final String[] NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};

    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateAlarms = () -> {
        try {
            new MyAlarmsManager(getApplicationContext()).UpdateAllApplicableAlarms();
        } catch (Exception ignored) {
            // هتتحدث في أول فرصة
        }
    };

    private final TextView[] timeViews = new TextView[INDEX.length];
    private final TextView[] valueViews = new TextView[INDEX.length];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("ضبط مواقيت الأذان");
        }
        setContentView(buildUi());
        refresh();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        // لو في تغيير لسه مستني، نطبّقه دلوقتي
        if (handlerHasPending) {
            handler.removeCallbacks(updateAlarms);
            updateAlarms.run();
        }
        super.onDestroy();
    }

    private boolean handlerHasPending = false;

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int res) {
        return ContextCompat.getColor(this, res);
    }

    private String key(int row) {
        return "prayer_adjust_" + PrayTime.ADJUST_KEYS[INDEX[row]];
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, dp(8), 0, dp(24));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView head = new TextView(this);
        head.setText("ضبط مواقيت الأذان");
        head.setTextColor(color(R.color.text_primary));
        head.setTextSize(20);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setPadding(dp(20), dp(12), dp(20), dp(2));
        root.addView(head);

        TextView hint = new TextView(this);
        hint.setText("زوّد أو نقّص دقايق لكل صلاة لو مواعيد مسجدك تختلف عن الحساب. الأذان والإقامة والتنبيهات بتتحرك معاها.");
        hint.setTextColor(color(R.color.text_secondary));
        hint.setTextSize(13);
        hint.setPadding(dp(20), 0, dp(20), dp(4));
        root.addView(hint);

        for (int i = 0; i < INDEX.length; i++) {
            root.addView(row(i));
        }

        TextView reset = new TextView(this);
        reset.setText("العودة للوضع الافتراضي");
        reset.setGravity(Gravity.CENTER);
        reset.setTextColor(0xFFD32F2F);
        reset.setTextSize(15);
        reset.setTypeface(Typeface.DEFAULT_BOLD);
        reset.setPadding(0, dp(14), 0, dp(14));
        reset.setOnClickListener(v -> {
            SharedPreferences.Editor e = prefs.edit();
            for (int i = 0; i < INDEX.length; i++) e.putInt(key(i), 0);
            e.apply();
            refresh();
            scheduleAlarmsUpdate();
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(12);
        root.addView(reset, rlp);
        return scroll;
    }

    private View row(final int i) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_bg);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(72));
        lp.setMargins(dp(14), dp(6), dp(14), 0);
        row.setLayoutParams(lp);

        TextView name = new TextView(this);
        name.setText(NAMES[i]);
        name.setTextColor(color(R.color.text_primary));
        name.setTextSize(17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.addView(stepButton("+", v -> change(i, +1)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        TextView value = new TextView(this);
        value.setGravity(Gravity.CENTER);
        value.setTextColor(color(R.color.brand_gold));
        value.setTextSize(17);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        mid.addView(value);
        TextView time = new TextView(this);
        time.setGravity(Gravity.CENTER);
        time.setTextColor(color(R.color.text_secondary));
        time.setTextSize(13);
        mid.addView(time);
        valueViews[i] = value;
        timeViews[i] = time;
        row.addView(mid, new LinearLayout.LayoutParams(dp(84), ViewGroup.LayoutParams.WRAP_CONTENT));

        row.addView(stepButton("−", v -> change(i, -1)));
        return row;
    }

    private TextView stepButton(String label, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(22);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(color(R.color.brand_gold));
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0x00000000);
        d.setStroke(dp(2), color(R.color.brand_gold));
        t.setBackground(d);
        t.setOnClickListener(l);
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        return t;
    }

    private void change(int i, int delta) {
        int v = prefs.getInt(key(i), 0) + delta;
        v = Math.max(-MAX_MINUTES, Math.min(MAX_MINUTES, v));
        prefs.edit().putInt(key(i), v).apply();
        refresh();
        scheduleAlarmsUpdate();
    }

    private void scheduleAlarmsUpdate() {
        handlerHasPending = true;
        handler.removeCallbacks(updateAlarms);
        handler.postDelayed(() -> {
            handlerHasPending = false;
            updateAlarms.run();
        }, 1200);
    }

    private void refresh() {
        String[] times = null;
        try {
            times = PrayTime.instancePrayTime(this).getPrayerTimes(this);
        } catch (Exception ignored) {
            // لو الموقع مش محدد مثلاً: بنعرض الدقايق بس
        }
        for (int i = 0; i < INDEX.length; i++) {
            int v = prefs.getInt(key(i), 0);
            valueViews[i].setText(v == 0 ? "٠" : (v > 0 ? "+" + v : String.valueOf(v)).replace('-', '−') + " د");
            String t = (times != null && INDEX[i] < times.length) ? times[INDEX[i]] : "";
            timeViews[i].setText(t);
        }
    }
}
