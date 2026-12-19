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
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.alaaeltaweel.thikrallah.Notification.DailyHadithHelper;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.RecentPage;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranInfo;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.database.BookmarksDBAdapter;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.ui.PagerActivity;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import org.json.JSONObject;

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
        // اللي عليه الدور بيتحسب من الوقت نفسه (كل ساعتين بالظبط)، مش من عدد مرات فتح التطبيق
        long nowMs = System.currentTimeMillis();
        final int launch = (int) ((nowMs + java.util.TimeZone.getDefault().getOffset(nowMs)) / CHANGE_EVERY_MS);

        final int cText = color(ctx, R.color.text_primary);
        final int cGold = color(ctx, R.color.brand_gold);

        final List<QuranThemes.Item> recs = QuranThemes.recommendedNow(ctx);

        // 1) كارت واحد: صفحات الأذكار حسب الوقت + فائدة اليوم
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.date_card_bg);
        int pad = dp(ctx, 14);
        card.setPadding(pad, pad, pad, pad);
        box.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // صفحات بتتسحب جنب بعض: الأذكار حسب الوقت الأول (لو في وقتها)، وآية اليوم بعدها
        final List<View> slides = new java.util.ArrayList<>();
        for (int i = 0; i < recs.size(); i++) {
            final int index = i;
            QuranThemes.Item it = recs.get(i);
            QuranTopicsData.Ref first = it.topic.refs.length > 0 ? it.topic.refs[0] : null;
            slides.add(ayahPage(ctx, it.title, "اقرأ الكل ‹", first, true, d, db, files, v ->
                    ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                            .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                            .putExtra(QuranTopicsActivity.EXTRA_REC_INDEX, index))));
        }
        slides.add(benefitPage(ctx, d, db, files));

        final WrapPager pager = new WrapPager(ctx);
        pager.setOffscreenPageLimit(slides.size());
        pager.setAdapter(new ViewsAdapter(slides));
        card.addView(pager, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (slides.size() > 1) {
            final LinearLayout dots = new LinearLayout(ctx);
            dots.setOrientation(LinearLayout.HORIZONTAL);
            dots.setGravity(Gravity.CENTER);
            final TextView[] dv = new TextView[slides.size()];
            for (int i = 0; i < dv.length; i++) {
                dv[i] = text(ctx, "●", 9, cGold, false);
                dv[i].setPadding(dp(ctx, 3), dp(ctx, 4), dp(ctx, 3), 0);
                dots.addView(dv[i]);
            }
            final Runnable paint = () -> {
                for (int i = 0; i < dv.length; i++) {
                    dv[i].setAlpha(i == pager.getCurrentItem() ? 1f : 0.3f);
                }
            };
            paint.run();
            pager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
                @Override
                public void onPageSelected(int position) {
                    paint.run();
                }
            });
            card.addView(dots, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // الورد اليومي: شريط ثابت مستقل عن الكروت اللي بتتغير
        final int[] wirdPage = {DailyWird.wirdPage(ctx)};
        final TextView[] wirdWhere = new TextView[1];
        final LinearLayout[] wirdChips = new LinearLayout[1];
        box.addView(wirdBar(ctx, wirdPage, wirdWhere, quranInfo, wirdChips, bookmarks));

        // 2) قراءة مختارة: صف كروت بتتسحب أفقي (الأول حسب الوقت، وبعدها المواضيع بالدوران)
        box.addView(heading(ctx, "من القرآن الكريم", cGold));
        HorizontalScrollView hs = new HorizontalScrollView(ctx);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(strip);
        // كل العناصر (المواضيع ثم الأقسام). الترتيب بيدور كل ساعتين، واللي عليه الدور بيبقى في النص وأكبر.
        final List<Entry> entries = new java.util.ArrayList<>();
        List<Integer> order = QuranThemes.rotationIndexes(!recs.isEmpty());
        List<QuranThemes.Theme> all = QuranThemes.themes();
        for (int themeIndex : order) {
            QuranThemes.Theme t = all.get(themeIndex);
            entries.add(new Entry(t.title, t.subtitle,
                    new Intent(ctx, QuranTopicsActivity.class)
                            .putExtra(QuranTopicsActivity.EXTRA_SECTION, "topic")
                            .putExtra(QuranTopicsActivity.EXTRA_THEME_INDEX, themeIndex)));
        }
        for (QuranTopicsData.Section sc : QuranTopicsData.SECTIONS) {
            if ("selected".equals(sc.id)) { // مش مطلوبة
                continue;
            }
            entries.add(new Entry(sc.title, sc.intro,
                    new Intent(ctx, QuranTopicsActivity.class)
                            .putExtra(QuranTopicsActivity.EXTRA_SECTION, sc.id)));
        }
        final int n = entries.size();
        // اللي في النص هو الكبير والأزهى. أول ما تفتح بيبقى في النص اللي عليه الدور (بيتغير كل ساعتين)،
        // ولو سحبت لكارت تاني وبقى في النص، هو اللي يكبر.
        final int start = n == 0 ? 0 : ((launch % n) + n) % n;
        for (int k = 0; k < n; k++) {
            final Entry e = entries.get(k);
            strip.addView(stripCard(ctx, e.title, e.sub, v -> ctx.startActivity(e.intent)));
        }
        strip.setGravity(Gravity.CENTER_VERTICAL);
        // مساحة على الجانبين عشان أي كارت (حتى الأول والأخير) يقدر يبقى في النص
        final int sidePad = Math.max(0, (ctx.getResources().getDisplayMetrics().widthPixels
                - dp(ctx, 16) - dp(ctx, CARD_W)) / 2);
        strip.setPadding(sidePad, dp(ctx, 14), sidePad, dp(ctx, 14));
        strip.setClipChildren(false);
        hs.setClipChildren(false);
        hs.setOnScrollChangeListener((v, x, y, ox, oy) -> highlightCenter(hs, strip));
        hs.addOnLayoutChangeListener((v, l, t, r, bt, ol, ot, orr, ob) -> highlightCenter(hs, strip));
        // بعد ما الصباع يرفع: نوقف على أقرب كارت للنص
        final Runnable[] snap = new Runnable[1];
        final int[] lastX = {Integer.MIN_VALUE};
        snap[0] = () -> {
            int x = hs.getScrollX();
            if (x != lastX[0]) {
                lastX[0] = x;
                hs.postDelayed(snap[0], 60);
                return;
            }
            int best = x;
            int bestDist = Integer.MAX_VALUE;
            for (int i = 0; i < strip.getChildCount(); i++) {
                View c = strip.getChildAt(i);
                int target = c.getLeft() + c.getWidth() / 2 - hs.getWidth() / 2;
                if (Math.abs(target - x) < bestDist) {
                    bestDist = Math.abs(target - x);
                    best = target;
                }
            }
            hs.smoothScrollTo(best, 0);
        };
        hs.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == android.view.MotionEvent.ACTION_UP
                    || ev.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                lastX[0] = Integer.MIN_VALUE;
                hs.postDelayed(snap[0], 60);
            }
            return false;
        });
        // أول ما الشريط يتعرض: نوقف على اللي عليه الدور في النص
        hs.post(() -> {
            if (n > 0) {
                View c = strip.getChildAt(start);
                hs.scrollTo(c.getLeft() + c.getWidth() / 2 - hs.getWidth() / 2, 0);
                highlightCenter(hs, strip);
            }
        });
        box.addView(hs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // "الورد اليومي" (الشريط الثابت فوق): مكان آخر قراءة بيتحدّث لما يتحمل
        if (bookmarks != null && quranInfo != null) {
            d.add(Single.fromCallable(() -> bookmarks.getRecentPages())
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(pages -> {
                        if (pages == null || pages.isEmpty()) {
                            return;
                        }
                        // لو الورد لسه ما بدأش: أول مرة بنفتح على آخر صفحة قريتها
                        if (DailyWird.wirdPage(ctx) == 0) {
                            wirdPage[0] = pages.get(0).getPage();
                        }
                    }, err -> { }));
            // علاماتك المرجعية (آخر ٣) تحت الورد
            d.add(Single.fromCallable(() -> bookmarks.getBookmarks(BookmarksDBAdapter.SORT_DATE_ADDED))
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(list -> fillWirdChips(ctx, wirdChips[0], list, quranInfo), err -> { }));
        }

        // ظهور هادي
        box.setAlpha(0f);
        box.animate().alpha(1f).setDuration(250L).start();
    }

    /**
     * صفحة "فائدة اليوم": آية أو حديث أو اسم من أسماء الله أو دعاء، بتتغير كل ساعتين بجدول مستقل عن الإشعارات،
     * على أنواع فوائد اليوم المفعّلة في الإعدادات. لو مفيش نوع مفعّل بنعرض آية اليوم المختارة.
     */
    private static View benefitPage(final Context ctx, final CompositeDisposable d,
                                    final ArabicDatabaseUtils db, final QuranFileUtils files) {
        final LinearLayout p = new LinearLayout(ctx);
        p.setOrientation(LinearLayout.VERTICAL);
        final TextView label = text(ctx, "فائدة اليوم", 13, color(ctx, R.color.brand_gold), true);
        p.addView(label);
        final TextView refTv = text(ctx, "", 12, color(ctx, R.color.text_primary), false);
        refTv.setAlpha(0.7f);
        refTv.setMaxLines(2);
        refTv.setEllipsize(TextUtils.TruncateAt.END);
        p.addView(refTv);
        final TextView body = text(ctx, "…", 18, color(ctx, R.color.text_primary), false);
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(0f, 1.3f);
        body.setMinLines(3);
        body.setMaxLines(4);
        body.setEllipsize(TextUtils.TruncateAt.END);
        body.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));
        p.addView(body);
        p.setOnClickListener(v -> openDaily(ctx));

        d.add(Single.fromCallable(() -> {
            JSONObject r = DailyHadithHelper.currentContent(ctx);
            return r == null ? new JSONObject() : r;     // Single مابيقبلش null
        }).subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(rec -> {
                    if (rec.length() == 0) {
                        showFallbackAyah(ctx, d, label, refTv, body, db, files);
                    } else {
                        showBenefit(ctx, p, refTv, body, rec);
                    }
                }, err -> showFallbackAyah(ctx, d, label, refTv, body, db, files)));
        return p;
    }

    private static void showFallbackAyah(Context ctx, CompositeDisposable d, TextView label, TextView refTv,
                                         TextView body, ArabicDatabaseUtils db, QuranFileUtils files) {
        label.setText("آية اليوم");
        Disposable dd = DailyAyahCard.bind(ctx, body, refTv, db, files);
        if (dd != null) {
            d.add(dd);
        }
    }

    private static void showBenefit(final Context ctx, LinearLayout page, TextView refTv, TextView body,
                                    JSONObject rec) {
        String type = rec.optString("type", "hadith");
        String text = rec.optString("text", "");
        String source = rec.optString("source", "");
        String kind;
        boolean quran = false;
        if ("names".equals(type)) {
            kind = "من أسماء الله الحسنى: " + rec.optString("name", "");
        } else if ("dua".equals(type)) {
            kind = "دعاء وذكر";
        } else if ("ayah".equals(type) || "topic".equals(type)) {
            kind = "آية من القرآن الكريم";
            quran = true;
            String topic = rec.optString("topic", "");
            if (!topic.isEmpty()) {
                kind = topic;
            }
        } else {
            kind = rec.optBoolean("friday", false) ? "حديث يوم الجمعة" : "حديث";
        }
        refTv.setText(source.isEmpty() ? kind : kind + " • " + source);
        if (quran) {
            DailyAyahCard.applyQuranText(ctx, body, text);
        } else {
            body.setTypeface(Typeface.DEFAULT);
            body.setText(text);
        }
        final String k = kind;
        final String src = source;
        final String txt = text;
        final boolean q = quran;
        page.setOnClickListener(v -> showFull(ctx, k, src, txt, q));
    }

    /** نافذة بالنص كامل، مع نسخ ومشاركة. */
    private static void showFull(final Context ctx, String kind, String source, String text, boolean quran) {
        try {
            final String full = source.isEmpty() ? text : text + "\n\n" + source;
            ScrollView sv = new ScrollView(ctx);
            TextView tv = new TextView(ctx);
            if (quran) {
                DailyAyahCard.applyQuranText(ctx, tv, text);
                if (!source.isEmpty()) {
                    tv.append("\n\n" + source);
                }
            } else {
                tv.setText(full);
            }
            tv.setTextSize(19);
            tv.setLineSpacing(0f, 1.3f);
            tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            tv.setPadding(dp(ctx, 22), dp(ctx, 14), dp(ctx, 22), dp(ctx, 8));
            sv.addView(tv);
            new android.app.AlertDialog.Builder(ctx)
                    .setTitle(kind)
                    .setView(sv)
                    .setPositiveButton("مشاركة", (dlg, w) -> {
                        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, full);
                        Intent chooser = Intent.createChooser(send, "مشاركة");
                        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        ctx.startActivity(chooser);
                    })
                    .setNeutralButton("نسخ", (dlg, w) -> {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("text", full));
                            android.widget.Toast.makeText(ctx, "تم النسخ", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("إغلاق", null)
                    .show();
        } catch (Exception ignored) {
            // لو السياق مش شاشة، مانعملش حاجة
        }
    }

    /** صفحة: عنوان دهبي + المرجع + نص الآية (+ سطر "اقرأ الكل" اختياري). */
    private static View ayahPage(Context ctx, String title, String footer,
                                 QuranTopicsData.Ref ref, boolean firstOnly, CompositeDisposable d,
                                 ArabicDatabaseUtils db, QuranFileUtils files, View.OnClickListener l) {
        LinearLayout p = new LinearLayout(ctx);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setOnClickListener(l);
        p.addView(text(ctx, title, 13, color(ctx, R.color.brand_gold), true));
        TextView refTv = text(ctx, "", 12, color(ctx, R.color.text_primary), false);
        refTv.setAlpha(0.7f);
        p.addView(refTv);
        TextView ayahTv = text(ctx, "", 19, color(ctx, R.color.text_primary), false);
        ayahTv.setGravity(Gravity.CENTER);
        ayahTv.setLineSpacing(0f, 1.3f);
        ayahTv.setMinLines(3);
        ayahTv.setMaxLines(4);
        ayahTv.setEllipsize(TextUtils.TruncateAt.END);
        ayahTv.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));
        p.addView(ayahTv);
        if (footer != null) {
            p.addView(text(ctx, footer, 12, color(ctx, R.color.brand_gold), true));
        }
        Disposable dd = DailyAyahCard.bindRef(ctx, ayahTv, refTv, ref, firstOnly, db, files);
        if (dd != null) {
            d.add(dd);
        }
        return p;
    }

    /** ViewPager ارتفاعه بيتظبط على أطول صفحة (عشان wrap_content). */
    private static final class WrapPager extends ViewPager {
        WrapPager(Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int max = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View ch = getChildAt(i);
                ch.measure(MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                max = Math.max(max, ch.getMeasuredHeight());
            }
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(max, MeasureSpec.EXACTLY));
        }
    }

    private static final class ViewsAdapter extends PagerAdapter {
        private final List<View> pages;

        ViewsAdapter(List<View> pages) {
            this.pages = pages;
        }

        @Override
        public int getCount() {
            return pages.size();
        }

        @Override
        public boolean isViewFromObject(View v, Object o) {
            return v == o;
        }

        @Override
        public Object instantiateItem(ViewGroup c, int pos) {
            View v = pages.get(pos);
            c.addView(v);
            return v;
        }

        @Override
        public void destroyItem(ViewGroup c, int pos, Object o) {
            c.removeView((View) o);
        }
    }

    private static TextView heading(Context ctx, String s, int gold) {
        TextView t = text(ctx, s, 14, gold, true);
        t.setPadding(dp(ctx, 4), dp(ctx, 14), 0, dp(ctx, 6));
        return t;
    }

    private static final int CARD_W = 200;
    private static final int CARD_H = 108;

    private static final class Entry {
        final String title;
        final String sub;
        final Intent intent;

        Entry(String title, String sub, Intent intent) {
            this.title = title;
            this.sub = sub;
            this.intent = intent;
        }
    }

    /** كارت عادي في الشريط (التمييز بيتحط عليه لما يبقى في النص). */
    /** شريط "الورد اليومي" الثابت: مكان آخر قراءة + تقدم النهارده. الضغط بيفتح المصحف، وزرار "تعديل" بيغيّر الهدف. */
    private static String wirdWhereText(Context ctx, QuranInfo quranInfo, int page) {
        if (page <= 0) {
            return "ابدأ وردك اليوم";
        }
        String sura = "";
        try {
            int[] bounds = quranInfo.getPageBounds(page);
            String[] names = ctx.getResources().getStringArray(R.array.sura_names);
            sura = (bounds[0] >= 1 && bounds[0] <= names.length) ? "سورة " + names[bounds[0] - 1] + " — " : "";
        } catch (Exception ignored) {
            // الاسم مش مهم لدرجة نوقّع الكارت
        }
        return "🔖 " + sura + "صفحة " + ad(page);
    }

    private interface PagePicked {
        void on(int page);
    }

    /** قايمة علاماتك المرجعية: تختار واحدة وتبقى هي علامة الورد. */
    private static void pickWirdBookmark(final Context ctx, final BookmarksDBAdapter bookmarks,
                                         final QuranInfo quranInfo, final PagePicked onPick) {
        if (bookmarks == null) {
            return;
        }
        Single.fromCallable(() -> bookmarks.getBookmarks(BookmarksDBAdapter.SORT_DATE_ADDED))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(list -> {
                    String[] names = ctx.getResources().getStringArray(R.array.sura_names);
                    final java.util.List<Integer> pages = new java.util.ArrayList<>();
                    final java.util.List<String> labels = new java.util.ArrayList<>();
                    for (com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.bookmark.Bookmark b : list) {
                        int page = b.getPage();
                        if (page < 1 || pages.contains(page) || pages.size() >= 40) {
                            continue;
                        }
                        String sura = "";
                        try {
                            int sIdx = quranInfo.getPageBounds(page)[0];
                            if (sIdx >= 1 && sIdx <= names.length) {
                                sura = "سورة " + names[sIdx - 1] + " — ";
                            }
                        } catch (Exception ignored) {
                            // الاسم مش ضروري
                        }
                        pages.add(page);
                        labels.add(sura + "صفحة " + ad(page));
                    }
                    try {
                        android.app.AlertDialog.Builder dlg = new android.app.AlertDialog.Builder(ctx)
                                .setTitle("علامة الورد");
                        if (pages.isEmpty()) {
                            dlg.setMessage("مفيش علامات مرجعية لسه. ضيف علامة من المصحف بالأيقونة اللي فوق، وبعدين اختارها من هنا.")
                                    .setPositiveButton("تمام", null);
                        } else {
                            dlg.setItems(labels.toArray(new String[0]),
                                    (d2, which) -> onPick.on(pages.get(which)));
                        }
                        dlg.show();
                    } catch (Exception ignored) {
                        // مفيش شاشة نعرض عليها
                    }
                }, err -> { });
    }

    /** بيفتح المصحف على صفحة، والمصحف ده بيتحسب من الورد. */
    private static void openWirdMushaf(Context ctx, int page) {
        try {
            Intent it = new Intent(ctx, PagerActivity.class);
            if (page > 0) {
                it.putExtra("page", page);
            }
            DailyWird.requestSession();
            ctx.startActivity(it);
        } catch (Exception ignored) {
            // المصحف مش متاح دلوقتي
        }
    }

    /** آخر ٣ علامات مرجعية كأزرار صغيرة تحت شريط الورد. */
    private static void fillWirdChips(final Context ctx, LinearLayout row,
                                      java.util.List<com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.bookmark.Bookmark> list,
                                      QuranInfo quranInfo) {
        if (row == null || list == null) {
            return;
        }
        row.removeAllViews();
        java.util.Set<Integer> pages = new java.util.LinkedHashSet<>();
        for (com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.bookmark.Bookmark b : list) {
            if (b.getPage() >= 1) {
                pages.add(b.getPage());
            }
            if (pages.size() >= 3) {
                break;
            }
        }
        if (pages.isEmpty()) {
            row.setVisibility(View.GONE);
            return;
        }
        String[] names = ctx.getResources().getStringArray(R.array.sura_names);
        int gold = color(ctx, R.color.brand_gold);
        for (final int page : pages) {
            String sura = "";
            try {
                int sIdx = quranInfo.getPageBounds(page)[0];
                if (sIdx >= 1 && sIdx <= names.length) {
                    sura = names[sIdx - 1] + " ";
                }
            } catch (Exception ignored) {
                // الاسم مش ضروري
            }
            TextView chip = text(ctx, "🔖 " + sura + ad(page), 11, gold, true);
            chip.setGravity(Gravity.CENTER);
            chip.setMaxLines(1);
            chip.setEllipsize(TextUtils.TruncateAt.END);
            chip.setPadding(dp(ctx, 6), dp(ctx, 5), dp(ctx, 6), dp(ctx, 5));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(dp(ctx, 14));
            bg.setStroke(dp(ctx, 1), gold);
            chip.setBackground(bg);
            chip.setOnClickListener(v -> openWirdMushaf(ctx, page));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(ctx, 3), 0, dp(ctx, 3), 0);
            row.addView(chip, lp);
        }
        row.setVisibility(View.VISIBLE);
    }

    private static View wirdBar(final Context ctx, final int[] pageRef, TextView[] whereOut,
                                final QuranInfo quranInfo, LinearLayout[] chipsOut,
                                final BookmarksDBAdapter bookmarks) {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.date_card_bg);
        c.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> {
            try {
                Intent it = new Intent(ctx, PagerActivity.class);
                int target = DailyWird.wirdPage(ctx) > 0 ? DailyWird.wirdPage(ctx) : pageRef[0];
                if (target > 0) {
                    it.putExtra("page", target);
                }
                DailyWird.requestSession(); // المصحف ده بس هو اللي بيتحسب من الورد
                ctx.startActivity(it);
            } catch (Exception ignored) {
                // المصحف مش متاح دلوقتي
            }
        });

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = text(ctx, "الورد اليومي", 16, color(ctx, R.color.text_primary), true);
        t.setMaxLines(1);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView edit = text(ctx, "تعديل", 12, color(ctx, R.color.brand_gold), true);
        edit.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 2), dp(ctx, 4));
        head.addView(edit);
        c.addView(head);

        final TextView where = text(ctx, wirdWhereText(ctx, quranInfo, DailyWird.wirdPage(ctx)), 12,
                color(ctx, R.color.text_primary), false);
        where.setAlpha(0.75f);
        where.setMaxLines(1);
        where.setEllipsize(TextUtils.TruncateAt.END);
        whereOut[0] = where;
        c.addView(where);

        final TextView prog = text(ctx, "", 12, color(ctx, R.color.brand_gold), true);
        prog.setMaxLines(1);
        prog.setPadding(0, dp(ctx, 6), 0, 0);
        c.addView(prog);

        final android.widget.ProgressBar bar = new android.widget.ProgressBar(ctx, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color(ctx, R.color.brand_gold)));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                androidx.core.graphics.ColorUtils.setAlphaComponent(color(ctx, R.color.text_primary), 50)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 6));
        blp.topMargin = dp(ctx, 4);
        c.addView(bar, blp);

        LinearLayout chips = new LinearLayout(ctx);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setVisibility(View.GONE);
        LinearLayout.LayoutParams clpChips = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clpChips.topMargin = dp(ctx, 10);
        c.addView(chips, clpChips);
        chipsOut[0] = chips;

        final Runnable refresh = () -> {
            int goal = DailyWird.goal(ctx);
            int done = DailyWird.pagesToday(ctx);
            bar.setMax(goal);
            bar.setProgress(Math.min(done, goal));
            prog.setText(done >= goal ? "✓ أتممت وردك اليوم"
                    : "قرأت " + ad(done) + " من " + pagesWord(goal));
        };
        refresh.run();
        View.OnClickListener editGoal = v -> {
            String[] labels = new String[DailyWird.CHOICES.length + 2];
            for (int i = 0; i < DailyWird.CHOICES.length; i++) {
                labels[i] = pagesWord(DailyWird.CHOICES[i]) + " في اليوم";
            }
            labels[DailyWird.CHOICES.length] = "🔖 اختر علامة الورد من علاماتك المرجعية";
            labels[DailyWird.CHOICES.length + 1] = "✏️ أو اكتب رقم صفحة";
            try {
                new android.app.AlertDialog.Builder(ctx)
                        .setTitle("الورد اليومي: هدفك كل يوم")
                        .setItems(labels, (dlg, which) -> {
                            if (which < DailyWird.CHOICES.length) {
                                DailyWird.setGoal(ctx, DailyWird.CHOICES[which]);
                                refresh.run();
                                return;
                            }
                            if (which == DailyWird.CHOICES.length) {
                                pickWirdBookmark(ctx, bookmarks, quranInfo, page -> {
                                    DailyWird.setWirdPage(ctx, page);
                                    pageRef[0] = page;
                                    where.setText(wirdWhereText(ctx, quranInfo, page));
                                });
                                return;
                            }
                            final android.widget.EditText input = new android.widget.EditText(ctx);
                            input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                            input.setHint("رقم الصفحة (١ إلى ٦٠٤)");
                            new android.app.AlertDialog.Builder(ctx)
                                    .setTitle("علامة الورد")
                                    .setView(input)
                                    .setPositiveButton("حفظ", (d2, w2) -> {
                                        try {
                                            int n = Integer.parseInt(input.getText().toString().trim());
                                            if (n >= 1 && n <= 604) {
                                                DailyWird.setWirdPage(ctx, n);
                                                pageRef[0] = n;
                                                where.setText(wirdWhereText(ctx, quranInfo, n));
                                            }
                                        } catch (NumberFormatException ignored) {
                                            // رقم مش صحيح: مافيش تغيير
                                        }
                                    })
                                    .setNegativeButton("إلغاء", null)
                                    .show();
                        })
                        .show();
            } catch (Exception ignored) {
                // مفيش شاشة نعرض عليها
            }
        };
        edit.setOnClickListener(editGoal);
        c.setOnLongClickListener(v -> {
            editGoal.onClick(v);
            return true;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 10);
        c.setLayoutParams(lp);
        return c;
    }

    private static String pagesWord(int n) {
        if (n == 1) {
            return "صفحة واحدة";
        }
        if (n == 2) {
            return "صفحتين";
        }
        return ad(n) + (n <= 10 ? " صفحات" : " صفحة");
    }

    private static View stripCard(Context ctx, String title, String sub, View.OnClickListener l) {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackgroundResource(R.drawable.date_card_bg);
        c.setTag(Boolean.FALSE);
        c.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(l);
        TextView t = text(ctx, title, 16, color(ctx, R.color.text_primary), true);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(t);
        TextView st = text(ctx, sub, 12, color(ctx, R.color.text_primary), false);
        st.setAlpha(0.75f);
        st.setMaxLines(2);
        st.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(st);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, CARD_W), dp(ctx, CARD_H));
        lp.setMargins(dp(ctx, 10), 0, dp(ctx, 10), 0);
        c.setLayoutParams(lp);
        return c;
    }

    /**
     * اللي في نص الشاشة: أكبر وأزهى (خلفية فيها دهبي وإطار دهبي أسمك).
     * اللي بعيد: أصغر شوية وأخف، بنفس لون وإطار باقي الكروت.
     */
    private static void highlightCenter(HorizontalScrollView hs, LinearLayout strip) {
        Context ctx = hs.getContext();
        float center = hs.getScrollX() + hs.getWidth() / 2f;
        int nearest = -1;
        float nearestDist = Float.MAX_VALUE;
        for (int i = 0; i < strip.getChildCount(); i++) {
            View c = strip.getChildAt(i);
            float dist = Math.abs(c.getLeft() + c.getWidth() / 2f - center);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = i;
            }
            float d = Math.min(1f, dist / Math.max(1, c.getWidth()));
            float sc = 0.88f + 0.22f * (1f - d);
            c.setScaleX(sc);
            c.setScaleY(sc);
            c.setAlpha(0.6f + 0.4f * (1f - d));
        }
        for (int i = 0; i < strip.getChildCount(); i++) {
            View c = strip.getChildAt(i);
            boolean on = i == nearest;
            if (!Boolean.valueOf(on).equals(c.getTag())) {
                c.setTag(on);
                if (on) {
                    int gold = color(ctx, R.color.brand_gold);
                    android.graphics.drawable.GradientDrawable bg =
                            new android.graphics.drawable.GradientDrawable();
                    bg.setColor(androidx.core.graphics.ColorUtils.blendARGB(
                            color(ctx, R.color.panel_background_color), gold, 0.32f));
                    bg.setStroke(dp(ctx, 3), gold);
                    bg.setCornerRadius(dp(ctx, 16));
                    c.setBackground(bg);
                } else {
                    c.setBackgroundResource(R.drawable.date_card_bg);
                }
            }
        }
    }

    private static void openDaily(Context ctx) {
        ctx.startActivity(new Intent(ctx, QuranTopicsActivity.class)
                .putExtra(QuranTopicsActivity.EXTRA_SECTION, "daily"));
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
