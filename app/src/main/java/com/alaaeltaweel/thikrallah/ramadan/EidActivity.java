package com.alaaeltaweel.thikrallah.ramadan;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.alaaeltaweel.thikrallah.Notification.MyAlarmsManager;
import com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService;
import com.alaaeltaweel.thikrallah.R;

import net.time4j.CalendarUnit;
import net.time4j.PlainDate;
import net.time4j.SystemClock;
import net.time4j.calendar.HijriCalendar;

/**
 * شاشة تكبيرات العيد: العيد القادم وكم يوم باقي، وإعدادات التكبير، وتجربة الصوت.
 * بتستخدم نفس مفاتيح الإعدادات اللي بتقراها الجدولة (MyAlarmsManager).
 */
public class EidActivity extends AppCompatActivity {

    private static int TEXT, TEXT2, GOLD, TEAL, PAGE_BG, CARD, STROKE;

    private SharedPreferences prefs;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TEXT = ContextCompat.getColor(this, R.color.text_primary);
        TEXT2 = ContextCompat.getColor(this, R.color.text_secondary);
        GOLD = ContextCompat.getColor(this, R.color.brand_gold);
        TEAL = ContextCompat.getColor(this, R.color.eid_primary);
        PAGE_BG = ContextCompat.getColor(this, R.color.eid_bg);
        CARD = ContextCompat.getColor(this, R.color.eid_card);
        STROKE = ContextCompat.getColor(this, R.color.eid_stroke);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("تكبيرات العيد");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        com.alaaeltaweel.thikrallah.Utilities.ScreenTheme.apply(this,
                ContextCompat.getColor(this, R.color.eid_toolbar), PAGE_BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(PAGE_BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(24));
        sv.addView(root);
        setContentView(sv);
        build();
    }

    private void build() {
        root.removeAllViews();
        buildHeader();
        buildNextEidCard();
        buildSettingsCard();
        buildTestCard();
        buildNoteCard();
    }

    private void buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView intro = text("تكبيرات العيد بتشتغل بعد الصلوات في أيام العيد وعند صلاة العيد، وبتتظبط تلقائياً حسب مواقيت موقعك.", 16, TEXT);
        intro.setLineSpacing(0f, 1.4f);
        row.addView(intro, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView deco = text("🌙🕌", 40, TEXT);
        deco.setGravity(Gravity.CENTER);
        row.addView(deco);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        root.addView(row, lp);
    }

    /** العيد القادم (فطر أو أضحى) وعدد الأيام الباقية، بنفس تاريخ التطبيق الهجري (أم القرى + التعديل) */
    private void buildNextEidCard() {
        LinearLayout card = card();
        try {
            int offset = 0;
            try {
                offset = Integer.parseInt(prefs.getString("hijri_offset", "0"));
            } catch (Exception ignored) {
            }
            PlainDate today = SystemClock.inLocalView().today();
            int hy = today.transform(HijriCalendar.class, HijriCalendar.VARIANT_UMALQURA).getYear();
            String bestName = null;
            PlainDate best = null;
            for (int y = hy; y <= hy + 1; y++) {
                int[][] eids = {{10, 1}, {12, 10}};
                String[] names = {"عيد الفطر", "عيد الأضحى"};
                for (int i = 0; i < 2; i++) {
                    PlainDate d = HijriCalendar.of(HijriCalendar.VARIANT_UMALQURA, y, eids[i][0], eids[i][1])
                            .transform(PlainDate.class).minus(offset, CalendarUnit.DAYS);
                    if (!d.isBefore(today) && (best == null || d.isBefore(best))) {
                        best = d;
                        bestName = names[i];
                    }
                }
            }
            if (best == null) throw new IllegalStateException("no eid");
            long left = CalendarUnit.DAYS.between(today, best);
            TextView title = text(left == 0 ? "النهارده " + bestName + " 🎉" : "باقي " + left + " يوم على " + bestName, 22, GOLD);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(text("الموعد المتوقع: " + best.getDayOfMonth() + "/" + best.getMonth() + "/" + best.getYear()
                    + " ميلادي (حسب تاريخ التطبيق الهجري)", 14, TEXT2));
        } catch (Exception e) {
            card.addView(text("تعذّر حساب موعد العيد القادم.", 16, TEXT));
        }
        root.addView(card, cardParams());
    }

    private void buildSettingsCard() {
        final boolean master = prefs.getBoolean("eid_takbeer_enabled", true);
        LinearLayout card = card();
        card.addView(switchRow("تكبيرات العيد", "تشغيل أو إيقاف كل التكبيرات", "eid_takbeer_enabled", true, true));
        card.addView(divider());
        card.addView(switchRow("عيد الفطر", "من مغرب آخر يوم رمضان لحد صلاة العيد", "eid_takbeer_fitr", true, master));
        card.addView(divider());
        card.addView(switchRow("عيد الأضحى", "من فجر يوم عرفة لحد عصر 13 ذو الحجة", "eid_takbeer_adha", true, master));
        card.addView(divider());
        card.addView(switchRow("التكبير بعد الصلوات", "يشتغل بعد كل صلاة في أيام العيد", "eid_takbeer_after_enabled", true, master));
        card.addView(divider());
        card.addView(choiceRow("وقته بعد الأذان", "eid_takbeer_after_minutes", "25",
                R.array.eid_after_minutes_entries, R.array.eid_after_minutes_values,
                master && prefs.getBoolean("eid_takbeer_after_enabled", true)));
        card.addView(divider());
        card.addView(switchRow("تكبير صلاة العيد", "يشتغل صباح يوم العيد", "eid_takbeer_prayer_enabled", true, master));
        card.addView(divider());
        card.addView(choiceRow("وقته بعد الشروق", "eid_takbeer_prayer_minutes", "20",
                R.array.eid_prayer_minutes_entries, R.array.eid_prayer_minutes_values,
                master && prefs.getBoolean("eid_takbeer_prayer_enabled", true)));
        root.addView(card, cardParams());
    }

    private void buildTestCard() {
        LinearLayout card = card();
        TextView t = text("🔊  تجربة الصوت", 18, TEXT);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(t);
        card.addView(text("بيشغل التكبير فوراً بمستوى صوت الأذان، ولو دوست \"إيقاف الصوت\" بيقف.", 13, TEXT2));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(testButton("تكبير صلاة العيد", PrayerReminderSoundService.KIND_TAKBEER_PRAYER), weight());
        row.addView(testButton("التكبير بعد الصلاة", PrayerReminderSoundService.KIND_TAKBEER_AFTER), weight());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        card.addView(row, lp);

        // زر إيقاف الصوت جوه الشاشة (من غير ما تحتاج تنزّل الإشعارات وتوسّعها)
        Button stop = new Button(this);
        stop.setAllCaps(false);
        stop.setText("⏹  إيقاف الصوت");
        stop.setTextColor(0xFFFFFFFF);
        stop.setBackgroundColor(0xFFB3261E);
        stop.setOnClickListener(v -> {
            Context c = getApplicationContext();
            // نفس اللي بيعمله زر "إيقاف الصوت" في الإشعار
            c.sendBroadcast(new Intent(c, com.alaaeltaweel.thikrallah.Notification.ThikrAlarmReceiver.class)
                    .setAction(PrayerReminderSoundService.ACTION_STOP));
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        sp.topMargin = dp(8);
        sp.leftMargin = dp(4);
        sp.rightMargin = dp(4);
        card.addView(stop, sp);
        root.addView(card, cardParams());
    }

    private void buildNoteCard() {
        TextView note = text("المواعيد تقريبية: التكبير بعد الصلاة بيشتغل بعد الأذان بالمدة اللي تحددها، وتكبير صلاة العيد بعد الشروق. "
                + "لو العيد عندكم مختلف عن تاريخ التطبيق، عدّل \"تعديل التاريخ الهجري\" من الإعدادات.", 13, TEXT2);
        note.setLineSpacing(0f, 1.3f);
        root.addView(note, cardParams());
    }

    private Button testButton(final String title, final String kind) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(title);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(TEAL);
        b.setOnClickListener(v -> {
            Context c = getApplicationContext();
            Intent intent = new Intent(c, PrayerReminderSoundService.class)
                    .putExtra(PrayerReminderSoundService.EXTRA_KIND, kind)
                    .putExtra(PrayerReminderSoundService.EXTRA_PRAYER, "eid");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(intent);
            else c.startService(intent);
        });
        return b;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        return lp;
    }

    private View switchRow(String title, String subtitle, final String key, boolean def, boolean enabled) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(title, 17, enabled ? TEXT : TEXT2);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(t);
        info.addView(text(subtitle, 13, TEXT2));
        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        SwitchCompat sw = new SwitchCompat(this);
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setEnabled(enabled);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            prefs.edit().putBoolean(key, isChecked).apply();
            reschedule();
            build(); // يحدّث حالة باقي الخيارات
        });
        row.addView(sw);
        return row;
    }

    private View choiceRow(String title, final String key, final String def,
                           final int entriesRes, final int valuesRes, boolean enabled) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(text(title, 16, enabled ? TEXT : TEXT2), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final String[] entries = getResources().getStringArray(entriesRes);
        final String[] values = getResources().getStringArray(valuesRes);
        String current = prefs.getString(key, def);
        int idx = 0;
        for (int i = 0; i < values.length; i++) if (values[i].equals(current)) idx = i;
        final int selected = idx;
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(entries[idx]);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(enabled ? TEAL : STROKE);
        b.setEnabled(enabled);
        b.setOnClickListener(v -> new AlertDialog.Builder(EidActivity.this)
                .setTitle(title)
                .setSingleChoiceItems(entries, selected, (d, which) -> {
                    prefs.edit().putString(key, values[which]).apply();
                    d.dismiss();
                    reschedule();
                    build();
                })
                .show());
        row.addView(b, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        return row;
    }

    private void reschedule() {
        try {
            new MyAlarmsManager(getApplicationContext()).UpdateAllApplicableAlarms();
        } catch (Exception ignored) {
        }
    }

    private View divider() {
        View line = new View(this);
        line.setBackgroundColor(STROKE);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        llp.topMargin = dp(12);
        llp.bottomMargin = dp(12);
        line.setLayoutParams(llp);
        return line;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), STROKE);
        c.setBackground(bg);
        c.setElevation(dp(2));
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        return c;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        return lp;
    }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        return t;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
