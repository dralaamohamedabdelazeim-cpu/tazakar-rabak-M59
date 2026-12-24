package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;

/**
 * متابعة الختمة والعبادات: ختمة القرآن بعداد صفحات وخطة يومية،
 * وقايمة عبادات اليوم (الصيام، القيام، الورد...) مع عدّاد أيام الصيام.
 * كل البيانات بتتحفظ على الجهاز بس.
 */
public class WorshipTrackerActivity extends AppCompatActivity {

    private static final int TOTAL_PAGES = 604;
    private static final String PREFS = "worship_tracker";
    private static final String[] ITEMS = {
            "صيام اليوم", "الصلوات في أوقاتها", "قيام الليل أو التراويح",
            "ورد القرآن", "أذكار الصباح والمساء", "الصدقة"};
    private static final int BIT_FAST = 1; // أول عنصر = الصيام

    private SharedPreferences prefs;
    private LinearLayout root;
    private Calendar day = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("متابعة الختمة والعبادات");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = LibUi.dp(this, 12);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root);
        setContentView(sv);
        build();
    }

    private void build() {
        root.removeAllViews();
        buildKhatma();
        buildDaily();
    }

    // ===================== الختمة =====================

    private void buildKhatma() {
        final int pages = prefs.getInt("khatma_pages", 0);
        final int targetDays = prefs.getInt("khatma_target_days", 30);
        final int done = prefs.getInt("khatma_done", 0);

        root.addView(LibUi.sectionTitle(this, "ختمة القرآن"));
        LinearLayout card = card();

        int percent = Math.round(pages * 100f / TOTAL_PAGES);
        TextView status = LibUi.text(this, "قرأت " + ar(pages) + " من " + ar(TOTAL_PAGES) + " صفحة (" + ar(percent) + "٪)", 18, LibUi.TEXT);
        status.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        card.addView(status);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(TOTAL_PAGES);
        bar.setProgress(pages);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 14));
        blp.topMargin = LibUi.dp(this, 8);
        blp.bottomMargin = LibUi.dp(this, 8);
        card.addView(bar, blp);

        if (pages >= TOTAL_PAGES) {
            card.addView(LibUi.text(this, "ما شاء الله! أتممت الختمة. تقبّل الله منك.", 16, LibUi.GOLD));
        } else {
            long start = prefs.getLong("khatma_start", 0L);
            int elapsed = 0;
            if (start > 0) {
                elapsed = (int) ((System.currentTimeMillis() - start) / 86400000L);
            }
            int daysLeft = Math.max(1, targetDays - elapsed);
            int perDay = (int) Math.ceil((TOTAL_PAGES - pages) / (double) daysLeft);
            String plan = "هدفك: ختمة في " + ar(targetDays) + " يوم. المطلوب يومياً حوالي "
                    + ar(perDay) + " صفحة (باقي " + ar(daysLeft) + " يوم).";
            card.addView(LibUi.text(this, plan, 14, LibUi.GREY));
        }
        if (done > 0) {
            card.addView(LibUi.text(this, "عدد الختمات اللي أتممتها: " + ar(done), 14, LibUi.GREY));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row);
        row.addView(smallButton("+١ صفحة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPages(1);
            }
        }));
        row.addView(smallButton("+٥", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPages(5);
            }
        }));
        row.addView(smallButton("+٢٠ (جزء)", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPages(20);
            }
        }));
        row.addView(smallButton("−١", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPages(-1);
            }
        }));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = LibUi.dp(this, 10);
        card.addView(row, rlp);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row2);
        row2.addView(smallButton("ضبط رقم الصفحة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askNumber("الصفحة اللي وصلت لها (0 إلى 604)", prefs.getInt("khatma_pages", 0), TOTAL_PAGES,
                        new NumberCallback() {
                            @Override
                            public void onNumber(int n) {
                                setPages(n);
                            }
                        });
            }
        }));
        row2.addView(smallButton("مدة الختمة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askNumber("عدد أيام الختمة", prefs.getInt("khatma_target_days", 30), 365, new NumberCallback() {
                    @Override
                    public void onNumber(int n) {
                        prefs.edit().putInt("khatma_target_days", Math.max(1, n)).apply();
                        build();
                    }
                });
            }
        }));
        row2.addView(smallButton("ختمة جديدة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmNew();
            }
        }));
        card.addView(row2);
        root.addView(card, cardParams());
    }

    private void addPages(int delta) {
        setPages(prefs.getInt("khatma_pages", 0) + delta);
    }

    private void setPages(int pages) {
        int p = Math.max(0, Math.min(TOTAL_PAGES, pages));
        SharedPreferences.Editor e = prefs.edit();
        int old = prefs.getInt("khatma_pages", 0);
        if (prefs.getLong("khatma_start", 0L) == 0L && p > 0) {
            e.putLong("khatma_start", System.currentTimeMillis());
        }
        if (p >= TOTAL_PAGES && old < TOTAL_PAGES) {
            e.putInt("khatma_done", prefs.getInt("khatma_done", 0) + 1);
        }
        e.putInt("khatma_pages", p).apply();
        build();
    }

    private void confirmNew() {
        new AlertDialog.Builder(this)
                .setTitle("ختمة جديدة")
                .setMessage("هيتم تصفير عدّاد الصفحات وتبدأ ختمة جديدة.")
                .setPositiveButton("ابدأ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        prefs.edit().putInt("khatma_pages", 0).putLong("khatma_start", 0L).apply();
                        build();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ===================== عبادات اليوم =====================

    private String dayKey() {
        return "day_" + new SimpleDateFormat("yyyyMMdd", Locale.US).format(day.getTime());
    }

    private void buildDaily() {
        root.addView(LibUi.sectionTitle(this, "عبادات اليوم"));
        LinearLayout card = card();

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LibUi.rtl(nav);
        nav.addView(smallButton("اليوم السابق", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                day.add(Calendar.DAY_OF_MONTH, -1);
                build();
            }
        }));
        TextView date = LibUi.text(this, new SimpleDateFormat("EEEE d MMMM yyyy", new Locale("ar")).format(day.getTime()), 15, LibUi.TEXT);
        date.setGravity(android.view.Gravity.CENTER);
        nav.addView(date, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        nav.addView(smallButton("اليوم التالي", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar today = Calendar.getInstance();
                if (day.before(today) && !sameDay(day, today)) {
                    day.add(Calendar.DAY_OF_MONTH, 1);
                    build();
                }
            }
        }));
        card.addView(nav);

        final int mask = prefs.getInt(dayKey(), 0);
        for (int i = 0; i < ITEMS.length; i++) {
            final int bit = 1 << i;
            CheckBox cb = new CheckBox(this);
            cb.setText(ITEMS[i]);
            cb.setTextSize(17);
            cb.setTextColor(LibUi.TEXT);
            cb.setChecked((mask & bit) != 0);
            cb.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    int cur = prefs.getInt(dayKey(), 0);
                    cur = isChecked ? (cur | bit) : (cur & ~bit);
                    prefs.edit().putInt(dayKey(), cur).apply();
                    refreshStats();
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = LibUi.dp(this, 4);
            card.addView(cb, clp);
        }
        statsView = LibUi.text(this, "", 14, LibUi.GREY);
        statsView.setPadding(0, LibUi.dp(this, 12), 0, 0);
        card.addView(statsView);
        refreshStats();
        root.addView(card, cardParams());
    }

    private TextView statsView;

    private void refreshStats() {
        int fastDays = 0;
        Map<String, ?> all = prefs.getAll();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            if (e.getKey().startsWith("day_") && e.getValue() instanceof Integer
                    && (((Integer) e.getValue()) & BIT_FAST) != 0) {
                fastDays++;
            }
        }
        // أيام الصيام المتتالية لحد النهاردة
        int streak = 0;
        Calendar c = Calendar.getInstance();
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
        for (int i = 0; i < 400; i++) {
            int m = prefs.getInt("day_" + f.format(c.getTime()), 0);
            if ((m & BIT_FAST) != 0) {
                streak++;
                c.add(Calendar.DAY_OF_MONTH, -1);
            } else if (i == 0) {
                c.add(Calendar.DAY_OF_MONTH, -1); // النهاردة لسه ما اتسجلش
            } else {
                break;
            }
        }
        statsView.setText("أيام الصيام المسجلة: " + ar(fastDays) + "   |   متتالية: " + ar(streak));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    // ===================== أدوات =====================

    private interface NumberCallback {
        void onNumber(int n);
    }

    private void askNumber(String title, int current, final int max, final NumberCallback cb) {
        final EditText input = new EditText(new android.view.ContextThemeWrapper(this, com.alaaeltaweel.thikrallah.R.style.TazakarDialog));
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(current));
        input.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int n = 0;
                        try {
                            n = Integer.parseInt(input.getText().toString().trim());
                        } catch (NumberFormatException ignored) {
                            n = 0;
                        }
                        cb.onNumber(Math.max(0, Math.min(max, n)));
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private Button smallButton(String text, View.OnClickListener l) {
        Button b = LibUi.button(this, text);
        b.setTextSize(13);
        b.setOnClickListener(l);
        b.setLayoutParams(new LinearLayout.LayoutParams(0, LibUi.dp(this, 46), 1f));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        LibUi.rtl(c);
        c.setBackgroundColor(LibUi.PANEL_BG);
        int p = LibUi.dp(this, 14);
        c.setPadding(p, p, p, p);
        return c;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = LibUi.dp(this, 8);
        return lp;
    }

    private static String ar(int n) {
        StringBuilder sb = new StringBuilder();
        for (char ch : String.valueOf(n).toCharArray()) {
            sb.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + (ch - '0')) : ch);
        }
        return sb.toString();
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
