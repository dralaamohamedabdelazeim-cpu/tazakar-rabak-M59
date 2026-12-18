package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.RecentPage;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranInfo;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.database.BookmarksDBAdapter;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.ui.PagerActivity;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import java.util.List;

import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

/**
 * بلوك القرآن في الشاشة الرئيسية: كارت واحد مدمج بنفس ستايل باقي الشاشة (نفس ألوان وإطار كارت التاريخ):
 *  - أزرار صغيرة حسب الوقت (صباح / مساء / ليل)
 *  - آية اليوم
 *  - صف "تابع القراءة" وصف "قراءة مختارة" (الموضوع بيتبدل كل ساعتين، وفيه زرار تبديل)
 * الألوان كلها من موارد التطبيق (فاتح/غامق) مش ألوان ثابتة.
 */
public final class QuranHomeBlock {

    private QuranHomeBlock() {
    }

    private static final String PREFS = "quran_home_prefs";
    private static final String K_THEME_STEP = "theme_step";       // رقم الموضوع الحالي في الدوران
    private static final String K_LAST_CHANGE = "theme_last_change"; // آخر مرة اتبدّل فيها الموضوع تلقائي
    private static final long CHANGE_EVERY_MS = 2L * 60 * 60 * 1000; // ساعتين

    /**
     * بيتنادى مرة واحدة كل ما الشاشة الرئيسية تتفتح: لو عدّى ساعتين أو أكتر من آخر تبديل،
     * بنبدّل موضوع القراءة المختارة. لو فتحت التطبيق كذا مرة ورا بعض، الموضوع بيفضل ثابت.
     */
    public static void onAppOpened(Context ctx) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            long last = sp.getLong(K_LAST_CHANGE, 0L);
            if (last == 0L || now - last >= CHANGE_EVERY_MS || now < last) {
                sp.edit().putInt(K_THEME_STEP, sp.getInt(K_THEME_STEP, 0) + 1)
                        .putLong(K_LAST_CHANGE, now).apply();
            }
        } catch (Exception ignored) {
            // لو حصل أي خطأ، الموضوع الحالي يفضل زي ما هو
        }
    }

    /** @return Disposable لازم الفراجمنت يلغيه في onDestroyView */
    public static Disposable bind(Context ctx, LinearLayout box, ArabicDatabaseUtils db,
                                  QuranFileUtils files, BookmarksDBAdapter bookmarks,
                                  QuranInfo quranInfo) {
        CompositeDisposable d = new CompositeDisposable();
        build(ctx, box, d, db, files, bookmarks, quranInfo);
        return d;
    }

    private static void build(final Context ctx, final LinearLayout box, final CompositeDisposable d,
                              final ArabicDatabaseUtils db, final QuranFileUtils files,
                              final BookmarksDBAdapter bookmarks, final QuranInfo quranInfo) {
        d.clear();
        box.removeAllViews();
        final android.content.SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final int launch = sp.getInt(K_THEME_STEP, 0);

        final int cText = color(ctx, R.color.text_primary);
        final int cGold = color(ctx, R.color.brand_gold);

        final List<QuranThemes.Item> recs = QuranThemes.recommendedNow();

        // 1) كارت واحد: آية اليوم + تابع القراءة
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.date_card_bg);
        int pad = dp(ctx, 14);
        card.setPadding(pad, pad, pad, pad);
        box.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView label = text(ctx, "آية اليوم", 13, cGold, true);
        card.addView(label);
        TextView refTv = text(ctx, "", 12, cText, false);
        refTv.setAlpha(0.7f);
        card.addView(refTv);
        TextView ayahTv = text(ctx, "", 19, cText, false);
        ayahTv.setGravity(Gravity.CENTER);
        ayahTv.setLineSpacing(0f, 1.3f);
        ayahTv.setMaxLines(4);
        ayahTv.setEllipsize(TextUtils.TruncateAt.END);
        ayahTv.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));
        ayahTv.setOnClickListener(v -> openDaily(ctx));
        refTv.setOnClickListener(v -> openDaily(ctx));
        label.setOnClickListener(v -> openDaily(ctx));
        card.addView(ayahTv);
        Disposable dd = DailyAyahCard.bind(ctx, ayahTv, refTv, db, files);
        if (dd != null) {
            d.add(dd);
        }

        final LinearLayout contBox = new LinearLayout(ctx);
        contBox.setOrientation(LinearLayout.VERTICAL);
        card.addView(divider(ctx, cGold));
        card.addView(contBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (bookmarks != null && quranInfo != null) {
            d.add(Single.fromCallable(() -> bookmarks.getRecentPages())
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(
                            pages -> showContinue(ctx, contBox, pages, quranInfo),
                            err -> { }));
        }

        // 2) قراءة مختارة: صف كروت بتتسحب أفقي (الأول حسب الوقت، وبعدها المواضيع بالدوران)
        box.addView(heading(ctx, "قراءة مختارة", cGold));
        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(strip);
        for (int i = 0; i < recs.size(); i++) {
            final int index = i;
            strip.addView(stripCard(ctx, recs.get(i).title, recs.get(i).subtitle, v ->
                    ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                            .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                            .putExtra(QuranTopicsActivity.EXTRA_REC_INDEX, index))));
        }
        List<Integer> order = QuranThemes.rotationIndexes(!recs.isEmpty());
        List<QuranThemes.Theme> all = QuranThemes.themes();
        for (int k = 0; k < order.size(); k++) {
            final int themeIndex = order.get((((launch + k) % order.size()) + order.size()) % order.size());
            QuranThemes.Theme t = all.get(themeIndex);
            strip.addView(stripCard(ctx, t.title, t.subtitle, v ->
                    ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                            .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                            .putExtra(QuranTopicsActivity.EXTRA_THEME_INDEX, themeIndex))));
        }
        box.addView(hs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 3) أقسام القرآن: شبكة من عمودين
        box.addView(heading(ctx, "أقسام القرآن", cGold));
        java.util.ArrayList<QuranTopicsData.Section> secList = new java.util.ArrayList<>();
        for (QuranTopicsData.Section sc : QuranTopicsData.SECTIONS) {
            if (!"selected".equals(sc.id)) { // موجودة فوق في "قراءة مختارة"
                secList.add(sc);
            }
        }
        QuranTopicsData.Section[] secs = secList.toArray(new QuranTopicsData.Section[0]);
        for (int i = 0; i < secs.length; i += 2) {
            LinearLayout line = new LinearLayout(ctx);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < i + 2; j++) {
                if (j < secs.length) {
                    final String id = secs[j].id;
                    String title = secs[j].title;
                    line.addView(tile(ctx, title, v -> ctx.startActivity(
                            new Intent(ctx, QuranTopicsActivity.class)
                                    .putExtra(QuranTopicsActivity.EXTRA_SECTION, id))));
                }
            }
            box.addView(line, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // ظهور هادي
        box.setAlpha(0f);
        box.animate().alpha(1f).setDuration(250L).start();
    }

    private static TextView heading(Context ctx, String s, int gold) {
        TextView t = text(ctx, s, 14, gold, true);
        t.setPadding(dp(ctx, 4), dp(ctx, 14), 0, dp(ctx, 6));
        return t;
    }

    /** كارت في صف القراءة المختارة. */
    private static View stripCard(Context ctx, String title, String sub, View.OnClickListener l) {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackgroundResource(R.drawable.date_card_bg);
        c.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(l);
        TextView t = text(ctx, title, 15, color(ctx, R.color.text_primary), true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(t);
        TextView st = text(ctx, sub, 12, color(ctx, R.color.text_primary), false);
        st.setAlpha(0.65f);
        st.setMaxLines(2);
        st.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(st);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 170), dp(ctx, 104));
        lp.setMargins(dp(ctx, 4), 0, dp(ctx, 4), 0);
        c.setLayoutParams(lp);
        return c;
    }

    /** مربع قسم في الشبكة: نص بس بنفس الإطار والألوان. */
    private static View tile(Context ctx, String title, View.OnClickListener l) {
        TextView t = text(ctx, title, 14, color(ctx, R.color.text_primary), true);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setBackgroundResource(R.drawable.date_card_bg);
        t.setPadding(dp(ctx, 8), dp(ctx, 8), dp(ctx, 8), dp(ctx, 8));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(ctx, 60), 1f);
        lp.setMargins(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
        t.setLayoutParams(lp);
        return t;
    }

    private static void openDaily(Context ctx) {
        ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                .putExtra(QuranTopicsActivity.EXTRA_SECTION, "daily"));
    }

    private static void showContinue(final Context ctx, LinearLayout box, List<RecentPage> pages,
                                     QuranInfo quranInfo) {
        box.removeAllViews();
        if (pages == null || pages.isEmpty()) {
            return;
        }
        final int page = pages.get(0).getPage();
        int[] b = quranInfo.getPageBounds(page);
        String[] names = ctx.getResources().getStringArray(R.array.sura_names);
        String sura = (b[0] >= 1 && b[0] <= names.length) ? names[b[0] - 1] : String.valueOf(b[0]);
        box.addView(row(ctx, "تابع القراءة", "سورة " + sura + " — صفحة " + ad(page), v -> {
            try {
                ctx.startActivity(new Intent(ctx, PagerActivity.class).putExtra("page", page));
            } catch (Exception ignored) {
                // المصحف مش متاح دلوقتي
            }
        }));
    }

    // ---------------------------------------------------------------- أدوات

    /** صف: عنوان صغير دهبي + القيمة تحته + سهم في الآخر. */
    private static LinearLayout row(Context ctx, String label, String value, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 8), 0, dp(ctx, 8));
        TypedValue tv = new TypedValue();
        if (ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) {
            row.setBackgroundResource(tv.resourceId);
        }
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(l);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(ctx, label, 12, color(ctx, R.color.brand_gold), true));
        TextView val = text(ctx, value, 15, color(ctx, R.color.text_primary), false);
        val.setMaxLines(1);
        val.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(val);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = text(ctx, "‹", 24, color(ctx, R.color.brand_gold), false);
        arrow.setGravity(Gravity.CENTER);
        row.addView(arrow);
        return row;
    }

    private static View divider(Context ctx, int gold) {
        View v = new View(ctx);
        v.setBackgroundColor(gold);
        v.setAlpha(0.35f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        lp.topMargin = dp(ctx, 6);
        lp.bottomMargin = dp(ctx, 2);
        v.setLayoutParams(lp);
        return v;
    }

    private static TextView text(Context ctx, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    private static int color(Context ctx, int res) {
        return ContextCompat.getColor(ctx, res);
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static String ad(int n) {
        String s = String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append((char) ('\u0660' + (s.charAt(i) - '0')));
        }
        return sb.toString();
    }
}
