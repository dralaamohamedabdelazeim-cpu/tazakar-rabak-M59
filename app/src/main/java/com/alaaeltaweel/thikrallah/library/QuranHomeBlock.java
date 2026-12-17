package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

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
 * بلوك القرآن المتغير في الشاشة الرئيسية للتطبيق:
 * موصى به الآن (صباح / مساء / ليل) + آية اليوم + متابعة القراءة + قراءة مختارة (موضوع بيتبدل كل فتحة للتطبيق).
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
        final android.content.SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final int launch = sp.getInt(K_THEME_STEP, 0);
        box.removeAllViews();

        // 1) كروت حسب الوقت (صباح / مساء / ليل): الكارت نفسه هو الموضوع، من غير عنوان قسم
        final List<QuranThemes.Item> recs = QuranThemes.recommendedNow();
        if (!recs.isEmpty()) {
            for (int i = 0; i < recs.size(); i++) {
                final int index = i;
                QuranThemes.Item item = recs.get(i);
                LinearLayout card = gradientCard(ctx, 0xFF0B2B2C, 0xFF184D48);
                card.addView(text(ctx, item.title, 19, 0xFFFFFFFF, true));
                card.addView(text(ctx, item.subtitle, 14, 0xFFCFE6DE, false));
                card.setOnClickListener(v -> ctx.startActivity(
                        new Intent(ctx, QuranTopicsActivity.class)
                                .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                                .putExtra(QuranTopicsActivity.EXTRA_REC_INDEX, index)));
                add(box, card, 8);
            }
        }

        // 2) آية اليوم
        box.addView(title(ctx, "آية اليوم"));
        LinearLayout hero = gradientCard(ctx, 0xFF0F3D3E, 0xFF1F7A63);
        TextView refTv = text(ctx, "", 14, 0xFFF1DFA6, false);
        TextView ayahTv = text(ctx, "", 20, 0xFFFFFFFF, false);
        ayahTv.setGravity(Gravity.CENTER);
        ayahTv.setLineSpacing(0f, 1.3f);
        ayahTv.setMaxLines(5);
        ayahTv.setEllipsize(TextUtils.TruncateAt.END);
        ayahTv.setPadding(0, dp(ctx, 8), 0, dp(ctx, 8));
        hero.addView(refTv);
        hero.addView(ayahTv);
        hero.setOnClickListener(v -> ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                .putExtra(QuranTopicsActivity.EXTRA_SECTION, "daily")));
        add(box, hero, 8);
        Disposable dd = DailyAyahCard.bind(ctx, ayahTv, refTv, db, files);
        if (dd != null) {
            d.add(dd);
        }

        // 3) متابعة القراءة (آخر صفحة اتفتحت في المصحف)
        final LinearLayout contBox = new LinearLayout(ctx);
        contBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(contBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (bookmarks != null && quranInfo != null) {
            d.add(Single.fromCallable(() -> bookmarks.getRecentPages())
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(
                            pages -> showContinue(ctx, contBox, pages, quranInfo),
                            err -> { }));
        }

        // 4) قراءة مختارة: موضوع بيتبدل كل فتحة
        List<Integer> order = QuranThemes.rotationIndexes(!recs.isEmpty());
        if (!order.isEmpty()) {
            final int themeIndex = order.get(((launch % order.size()) + order.size()) % order.size());
            QuranThemes.Theme theme = QuranThemes.themes().get(themeIndex);
            box.addView(title(ctx, "قراءة مختارة"));
            int[][] pal = {{0xFF3D1C1C, 0xFF8A3636}, {0xFF123A5E, 0xFF2373A8},
                    {0xFF2D1F4F, 0xFF6444A8}, {0xFF14452F, 0xFF2E8B57}};
            int p = Math.abs(theme.title.hashCode()) % pal.length;
            LinearLayout head = gradientCard(ctx, pal[p][0], pal[p][1]);
            head.addView(text(ctx, theme.title, 20, 0xFFFFFFFF, true));
            head.addView(text(ctx, theme.subtitle, 14, 0xFFEFE7CF, false));
            head.addView(text(ctx, "اقرأ كل آيات الموضوع (" + ad(theme.refs.length) + " موضع) »",
                    14, 0xFFF1DFA6, false));
            head.setOnClickListener(v -> ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                    .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                    .putExtra(QuranTopicsActivity.EXTRA_THEME_INDEX, themeIndex)));
            add(box, head, 8);

            TextView other = text(ctx, "موضوع آخر", 15, 0xFF2A7771, true);
            other.setGravity(Gravity.CENTER);
            other.setPadding(0, dp(ctx, 12), 0, dp(ctx, 12));
            other.setOnClickListener(v -> {
                sp.edit().putInt(K_THEME_STEP, launch + 1).apply(); // بيفضل محفوظ لحد التبديل الجاي
                build(ctx, box, d, db, files, bookmarks, quranInfo);
            });
            add(box, other, 4);
        }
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
        LinearLayout card = gradientCard(ctx, 0xFF123A5E, 0xFF2373A8);
        card.addView(text(ctx, "تابع القراءة", 19, 0xFFFFFFFF, true));
        card.addView(text(ctx, "سورة " + sura + " — صفحة " + ad(page), 14, 0xFFDCEBF7, false));
        card.setOnClickListener(v -> {
            try {
                ctx.startActivity(new Intent(ctx, PagerActivity.class).putExtra("page", page));
            } catch (Exception ignored) {
                // المصحف مش متاح دلوقتي
            }
        });
        add(box, card, 8);
    }

    // ---------------------------------------------------------------- أدوات

    private static TextView title(Context ctx, String s) {
        TextView t = text(ctx, s, 17, 0xFF2A7771, true);
        t.setPadding(dp(ctx, 4), dp(ctx, 14), dp(ctx, 4), dp(ctx, 2));
        return t;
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

    private static LinearLayout gradientCard(Context ctx, int c1, int c2) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{c1, c2});
        bg.setCornerRadius(dp(ctx, 16));
        card.setBackground(bg);
        int p = dp(ctx, 16);
        card.setPadding(p, p, p, p);
        card.setClickable(true);
        card.setFocusable(true);
        return card;
    }

    private static void add(LinearLayout box, View v, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(v.getContext(), topDp);
        box.addView(v, lp);
        // حركة دخول خفيفة
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 16));
        v.animate().alpha(1f).translationY(0f).setDuration(280L).start();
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
