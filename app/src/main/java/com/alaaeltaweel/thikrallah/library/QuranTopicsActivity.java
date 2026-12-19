package com.alaaeltaweel.thikrallah.library;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.cards.CardShare;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranApplication;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranForwarderActivity;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.common.QuranText;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.dao.RecentPage;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranDataProvider;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranInfo;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.database.BookmarksDBAdapter;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.SuraAyah;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.QuranDownloadService;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.DefaultDownloadReceiver;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.QuranDownloadNotifier;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.ServiceIntentHelper;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.ui.PagerActivity;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;

/**
 * مواضيع من القرآن (أدعية، حلول، أخلاق، خطايا كبرى). القايمة بتعرض المواضيع، والموضوع بيعرض آياته
 * بنصها من قاعدة المصحف اللي في التطبيق (لو محمّلة)، ومعاها فتح الآية في المصحف ونسخ ومشاركة.
 */
public class QuranTopicsActivity extends AppCompatActivity
        implements DefaultDownloadReceiver.SimpleDownloadListener {

    public static final String EXTRA_SECTION = "section";
    public static final String EXTRA_REC_INDEX = "recIndex";     // من "موصى به الآن" في الرئيسية
    public static final String EXTRA_THEME_INDEX = "themeIndex"; // من "قراءة مختارة" في الرئيسية

    private static final String DOWNLOAD_KEY = "TOPICS_ARABIC_TEXT_DOWNLOAD_KEY";

    @Inject
    ArabicDatabaseUtils arabicDatabaseUtils;
    @Inject
    QuranFileUtils quranFileUtils;
    @Inject
    QuranInfo quranInfo;
    @Inject
    BookmarksDBAdapter bookmarksDBAdapter;

    private DefaultDownloadReceiver downloadReceiver;
    private boolean downloadStarted = false;

    private QuranTopicsData.Section section;
    private QuranTopicsData.Topic current; // null = قايمة المواضيع
    private QuranTopicsData.Topic surahList; // موضوع كله سور (زي "سور مختارة"): بيتعرض قايمة، وكل سورة لوحدها
    private QuranTopicsData.Ref openedSurah; // السورة المفتوحة حاليًا من القايمة دي (null = القايمة نفسها)
    private String[] suraNames;
    private Typeface hafsFont;
    private Typeface naskhFont;
    private int ayahSize = 24;
    private String fontKey = "naskh";
    private boolean sortAlpha = false;
    private String query = "";
    private static final String PREFS = "quran_topics_prefs";
    private final CompositeDisposable disposables = new CompositeDisposable();
    private int pageToken = 0;
    private boolean isDaily = false;
    private int themeOffset = 0; // زرار "موضوع آخر" في قراءة مختارة
    private boolean isTopicMode = false; // موضوع جاي من الشاشة الرئيسية للتطبيق
    private boolean isHome = false; // الشاشة الرئيسية للقرآن: آية اليوم + سجل القراءة + قراءة مختارة + التذكير
    private int dailyOffset = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ((QuranApplication) getApplication()).getApplicationComponent().inject(this);
        LibUi.init(this);
        String sectionId = getIntent().getStringExtra(EXTRA_SECTION);
        isDaily = "daily".equals(sectionId);
        isHome = "home".equals(sectionId);
        isTopicMode = "topic".equals(sectionId);
        section = QuranTopicsData.byId(sectionId);
        if (section != null && "prophets".equals(section.id)) {
            try {
                section = QuranTopicsData.withAllProphets(section, readAsset("quran_prophets.json"));
            } catch (Exception e) {
                // لو الملف مش موجود نكمل بالقايمة المختصرة اللي في الكود
            }
        }
        if (section == null && !isDaily && !isHome && !isTopicMode) {
            finish();
            return;
        }
        suraNames = getResources().getStringArray(R.array.sura_names);
        loadPrefs();
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        if (isTopicMode) {
            QuranTopicsData.Topic topic = null;
            int rec = getIntent().getIntExtra(EXTRA_REC_INDEX, -1);
            int th = getIntent().getIntExtra(EXTRA_THEME_INDEX, -1);
            if (rec >= 0) {
                List<QuranThemes.Item> items = QuranThemes.recommendedNow(this);
                if (rec < items.size()) {
                    topic = items.get(rec).topic;
                }
            } else if (th >= 0) {
                List<QuranThemes.Theme> all = QuranThemes.themes();
                if (th < all.size()) {
                    topic = all.get(th).asTopic();
                }
            }
            if (topic == null) {
                finish();
                return;
            }
            showTopic(topic);
        } else if (isHome) {
            showHome();
        } else if (isDaily) {
            showDaily();
        } else {
            showTopics();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // لو رجع من تحميل خلص في الخلفية، نعيد رسم الصفحة عشان النص يظهر
        if (downloadStarted && quranFileUtils.hasArabicSearchDatabase(this)) {
            downloadStarted = false;
            refreshAfterDownload();
        }
    }

    @Override
    protected void onPause() {
        if (downloadReceiver != null) {
            downloadReceiver.setListener(null);
            LocalBroadcastManager.getInstance(this).unregisterReceiver(downloadReceiver);
            downloadReceiver = null;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        disposables.dispose();
        super.onDestroy();
    }

    // ---------------------------------------------------------------- تحميل قاعدة نص الآيات

    private void addDownloadBanner(LinearLayout root) {
        LinearLayout card = newCard();
        card.addView(LibUi.text(this,
                "عشان يظهر نص الآيات هنا، حمّل قاعدة النص العربي مرة واحدة (حجمها صغير).",
                14, LibUi.TEXT));
        Button b = LibUi.button(this, "تحميل نص الآيات");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 48));
        lp.topMargin = LibUi.dp(this, 8);
        b.setOnClickListener(v -> downloadArabicText());
        card.addView(b, lp);
        addWithMargin(root, card, 0);
    }

    private void downloadArabicText() {
        try {
            if (downloadReceiver == null) {
                downloadReceiver = new DefaultDownloadReceiver(this,
                        QuranDownloadService.DOWNLOAD_TYPE_ARABIC_SEARCH_DB);
                LocalBroadcastManager.getInstance(this).registerReceiver(
                        downloadReceiver,
                        new IntentFilter(QuranDownloadNotifier.ProgressIntent.INTENT_NAME));
            }
            downloadReceiver.setListener(this);

            String url = quranFileUtils.getArabicSearchDatabaseUrl();
            Intent intent = ServiceIntentHelper.getDownloadIntent(this, url,
                    quranFileUtils.getQuranDatabaseDirectory(this),
                    "نص الآيات", DOWNLOAD_KEY,
                    QuranDownloadService.DOWNLOAD_TYPE_ARABIC_SEARCH_DB);
            String extension = url.endsWith(".zip") ? ".zip" : "";
            intent.putExtra(QuranDownloadService.EXTRA_OUTPUT_FILE_NAME,
                    QuranDataProvider.QURAN_ARABIC_DATABASE + extension);
            downloadStarted = true;
            startService(intent);
        } catch (Exception e) {
            Toast.makeText(this, "تعذّر بدء التحميل", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void handleDownloadSuccess() {
        downloadStarted = false;
        Toast.makeText(this, "تم تحميل نص الآيات", Toast.LENGTH_SHORT).show();
        refreshAfterDownload();
    }

    private void refreshAfterDownload() {
        if (surahList != null && openedSurah != null) {
            showOneSurah(openedSurah);
        } else if (current != null) {
            showTopic(current);
        } else if (isHome) {
            showHome();
        } else if (isDaily) {
            showDaily();
        }
    }

    @Override
    public void handleDownloadFailure(int errId) {
        downloadStarted = false;
        Toast.makeText(this, "فشل التحميل، تأكد من الإنترنت وجرّب تاني", Toast.LENGTH_LONG).show();
    }

    // ---------------------------------------------------------------- الشاشات

    private LinearLayout newPage(String title) {
        disposables.clear();
        pageToken++;
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = LibUi.dp(this, 12);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root);
        setContentView(sv);
        return root;
    }

    private LinearLayout newCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LibUi.rtl(card);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(LibUi.PANEL_BG);
        bg.setCornerRadius(LibUi.dp(this, 10));
        card.setBackground(bg);
        int p = LibUi.dp(this, 14);
        card.setPadding(p, p, p, p);
        return card;
    }

    /** كارت بخلفية متدرجة (للشاشة الرئيسية). */
    private LinearLayout newGradientCard(int c1, int c2) {
        LinearLayout card = newCard();
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{c1, c2});
        bg.setCornerRadius(LibUi.dp(this, 16));
        card.setBackground(bg);
        card.setElevation(LibUi.dp(this, 3));
        return card;
    }

    private int fxIndex = 0;

    /** حركة دخول (ظهور + طلوع خفيف واحد ورا التاني) وتأثير ضغط. بتشتغل في الشاشة الرئيسية بس. */
    private void fx(final android.view.View v) {
        if (!isHome) {
            return;
        }
        int i = Math.min(fxIndex++, 8);
        v.setAlpha(0f);
        v.setTranslationY(LibUi.dp(this, 24));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(i * 70L).setDuration(320L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
        if (v.isClickable()) {
            v.setOnTouchListener((view, e) -> {
                int a = e.getAction();
                if (a == android.view.MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.97f).scaleY(0.97f).setStartDelay(0L).setDuration(90L).start();
                } else if (a == android.view.MotionEvent.ACTION_UP
                        || a == android.view.MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setStartDelay(0L).setDuration(120L).start();
                }
                return false; // نسيب الضغط يكمّل للـ onClick
            });
        }
    }

    private void addWithMargin(LinearLayout root, LinearLayout card, int topDp) {
        fx(card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = LibUi.dp(this, topDp);
        root.addView(card, lp);
    }

    private void showTopics() {
        current = null;
        LinearLayout root = newPage(section.title);
        root.addView(LibUi.text(this, section.intro, 15, LibUi.GREY));
        root.addView(LibUi.text(this, ad(section.topics.length) + " موضوع", 13, LibUi.GOLD));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(bar);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LibUi.rtl(list);

        final EditText box = new EditText(this);
        box.setHint("ابحث في المواضيع…");
        box.setSingleLine(true);
        box.setTextColor(LibUi.TEXT);
        box.setHintTextColor(LibUi.GREY);
        box.setTextSize(15);
        box.setText(query);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(LibUi.PANEL_BG);
        boxBg.setCornerRadius(LibUi.dp(this, 10));
        box.setBackground(boxBg);
        int bp = LibUi.dp(this, 10);
        box.setPadding(bp, bp, bp, bp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LibUi.dp(this, 46), 2.2f);
        blp.setMargins(LibUi.dp(this, 3), 0, LibUi.dp(this, 3), 0);
        bar.addView(box, blp);
        final Button sortBtn = smallButton(sortAlpha ? "ترتيب: أ-ي" : "ترتيب: الأصلي", null);
        sortBtn.setOnClickListener(v -> {
            sortAlpha = !sortAlpha;
            sortBtn.setText(sortAlpha ? "ترتيب: أ-ي" : "ترتيب: الأصلي");
            renderTopicList(list);
        });
        bar.addView(sortBtn);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = LibUi.dp(this, 10);
        root.addView(bar, barLp);
        root.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        box.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                renderTopicList(list);
            }
        });
        renderTopicList(list);
    }

    private void renderTopicList(LinearLayout list) {
        list.removeAllViews();
        String q = normalize(query);
        ArrayList<QuranTopicsData.Topic> shown = new ArrayList<>();
        for (QuranTopicsData.Topic t : section.topics) {
            if (q.isEmpty() || normalize(t.title).contains(q)
                    || (t.en != null && t.en.toLowerCase().contains(q))) {
                shown.add(t);
            }
        }
        if (sortAlpha) {
            final java.text.Collator col = java.text.Collator.getInstance(new java.util.Locale("ar"));
            java.util.Collections.sort(shown, (x, y) -> col.compare(normalize(x.title), normalize(y.title)));
        }
        if (shown.isEmpty()) {
            list.addView(LibUi.text(this, "لا توجد نتائج", 15, LibUi.GREY));
            return;
        }
        for (final QuranTopicsData.Topic t : shown) {
            LinearLayout card = newCard();
            card.setClickable(true);
            TextView title = LibUi.text(this, t.title, 19, LibUi.TEXT);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(LibUi.text(this, subtitle(t), 14, LibUi.GREY));
            card.setOnClickListener(v -> showTopic(t));
            addWithMargin(list, card, 10);
        }
    }

    /** توحيد الحروف وإزالة التشكيل عشان البحث يلاقي بأي كتابة. */
    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670' || c == '\u0640') {
                continue;
            }
            if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') {
                c = '\u0627';
            } else if (c == '\u0649' || c == '\u06CC') {
                c = '\u064A';
            } else if (c == '\u0629') {
                c = '\u0647';
            }
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString().trim();
    }

    private void showDaily() {
        current = null;
        LinearLayout root = newPage("آية اليوم");
        java.util.Calendar c = java.util.Calendar.getInstance();
        String date = ad(c.get(java.util.Calendar.DAY_OF_MONTH)) + "/"
                + ad(c.get(java.util.Calendar.MONTH) + 1) + "/" + ad(c.get(java.util.Calendar.YEAR));
        root.addView(LibUi.text(this, "آية اليوم — " + date, 16, LibUi.GOLD));
        if (!quranFileUtils.hasArabicSearchDatabase(this)) {
            addDownloadBanner(root);
        }
        addStyleBar(root);
        QuranTopicsData.Ref today = dailyRef();
        if (today == null) {
            return;
        }
        addRefCard(root, today);

        LinearLayout card = newCard();
        card.setClickable(true);
        card.addView(LibUi.text(this, "آية أخرى", 17, LibUi.TEXT));
        card.setOnClickListener(v -> {
            dailyOffset++;
            showDaily();
        });
        addWithMargin(root, card, 10);
    }

    /** آية اليوم: بتتغير كل يوم، و"آية أخرى" بتزوّد dailyOffset. */
    private QuranTopicsData.Ref dailyRef() {
        List<QuranTopicsData.DailyEntry> pool = QuranTopicsData.dailyPool();
        if (pool.isEmpty()) {
            return null;
        }
        java.util.Calendar c = java.util.Calendar.getInstance();
        long day = c.get(java.util.Calendar.YEAR) * 366L + c.get(java.util.Calendar.DAY_OF_YEAR);
        int idx = (int) (((day + dailyOffset) * 7919L) % pool.size());
        return pool.get(idx).ref;
    }

    // ---------------------------------------------------------------- الشاشة الرئيسية للقرآن

    private void showHome() {
        current = null;
        fxIndex = 0;
        LinearLayout root = newPage("القرآن الكريم");
        if (!quranFileUtils.hasArabicSearchDatabase(this)) {
            addDownloadBanner(root);
        }
        addStyleBar(root);

        // 0) موصى به الآن (بيتغير حسب الوقت: صباح / مساء / ليل)
        String heading = QuranThemes.recommendationHeading();
        if (heading != null) {
            root.addView(LibUi.sectionTitle(this, heading));
            for (final QuranThemes.Item item : QuranThemes.recommendedNow(this)) {
                LinearLayout card = newGradientCard(0xFF0B2B2C, 0xFF184D48);
                card.setClickable(true);
                TextView t1 = LibUi.text(this, item.title, 19, 0xFFFFFFFF);
                t1.setTypeface(Typeface.DEFAULT_BOLD);
                card.addView(t1);
                card.addView(LibUi.text(this, item.subtitle, 14, 0xFFCFE6DE));
                card.setOnClickListener(v -> showTopic(item.topic));
                addWithMargin(root, card, 8);
            }
        }

        // 1) آية اليوم
        root.addView(LibUi.sectionTitle(this, "آية اليوم"));
        QuranTopicsData.Ref today = dailyRef();
        if (today != null) {
            addRefCard(root, today, true);
        }

        // 2) سجل القراءة (بيتحمّل من قاعدة الصفحات الأخيرة في الخلفية)
        root.addView(LibUi.sectionTitle(this, "سجل القراءة"));
        final LinearLayout historyBox = new LinearLayout(this);
        historyBox.setOrientation(LinearLayout.VERTICAL);
        LibUi.rtl(historyBox);
        root.addView(historyBox, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        loadHistory(historyBox);

        // 3) قراءة مختارة: موضوع بيتغير كل يوم (رقية، رزق، أدعية، أذكار...) + زرار "موضوع آخر"
        root.addView(LibUi.sectionTitle(this, "قراءة مختارة"));
        final QuranThemes.Theme theme = QuranThemes.themeOfToday(themeOffset);
        int[][] pal = {{0xFF3D1C1C, 0xFF8A3636}, {0xFF123A5E, 0xFF2373A8},
                {0xFF2D1F4F, 0xFF6444A8}, {0xFF14452F, 0xFF2E8B57}};
        int p = Math.abs(theme.title.hashCode()) % pal.length;
        LinearLayout head = newGradientCard(pal[p][0], pal[p][1]);
        head.setClickable(true);
        TextView ht = LibUi.text(this, theme.title, 20, 0xFFFFFFFF);
        ht.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(ht);
        head.addView(LibUi.text(this, theme.subtitle, 14, 0xFFEFE7CF));
        head.addView(LibUi.text(this, "اقرأ كل آيات الموضوع (" + ad(theme.refs.length) + " موضع) »",
                14, 0xFFF1DFA6));
        head.setOnClickListener(v -> showTopic(theme.asTopic()));
        addWithMargin(root, head, 8);

        int n = Math.min(3, theme.refs.length);
        for (int i = 0; i < n; i++) {
            final QuranTopicsData.Ref ref = theme.refs[i];
            LinearLayout card = newCard();
            card.setClickable(true);
            TextView title = LibUi.text(this, ref.label != null ? ref.label : refText(ref), 17, LibUi.TEXT);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(LibUi.text(this, refText(ref), 13, LibUi.GOLD));
            card.setOnClickListener(v -> openInMushaf(ref));
            addWithMargin(root, card, 8);
        }

        LinearLayout other = newCard();
        other.setClickable(true);
        other.addView(LibUi.text(this, "موضوع آخر", 16, LibUi.GOLD));
        other.setOnClickListener(v -> {
            themeOffset++;
            showHome();
        });
        addWithMargin(root, other, 8);

        LinearLayout all = newCard();
        all.setClickable(true);
        all.addView(LibUi.text(this, "عرض كل القراءات المختارة", 16, LibUi.GOLD));
        all.setOnClickListener(v -> startActivity(new Intent(this, QuranTopicsActivity.class)
                .putExtra(EXTRA_SECTION, "selected")));
        addWithMargin(root, all, 8);
    }

    private void loadHistory(final LinearLayout box) {
        final int token = pageToken;
        final TextView loading = LibUi.text(this, "جارٍ تحميل السجل…", 14, LibUi.GREY);
        box.addView(loading);
        disposables.add(Single.fromCallable(() -> bookmarksDBAdapter.getRecentPages())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        list -> {
                            if (token == pageToken && !isFinishing()) {
                                bindHistory(box, list);
                            }
                        },
                        err -> {
                            if (token == pageToken && !isFinishing()) {
                                bindHistory(box, null);
                            }
                        }));
    }

    private void bindHistory(LinearLayout box, List<RecentPage> pages) {
        box.removeAllViews();
        if (pages == null || pages.isEmpty()) {
            box.addView(LibUi.text(this,
                    "لسه ما قرأتش في المصحف. افتح أي صفحة وهتظهر هنا عشان تكمّل منها.",
                    14, LibUi.GREY));
            return;
        }
        int n = Math.min(5, pages.size());
        for (int i = 0; i < n; i++) {
            final int page = pages.get(i).getPage();
            int[] b = quranInfo.getPageBounds(page); // {سورة البداية، آية البداية، سورة النهاية، آية النهاية}
            String title = "سورة " + suraName(b[0]);
            String range;
            if (b[0] == b[2]) {
                range = "الآيات: من " + ad(b[1]) + " إلى " + ad(b[3]);
            } else {
                range = "من " + suraName(b[0]) + " " + ad(b[1]) + " إلى " + suraName(b[2]) + " " + ad(b[3]);
            }
            LinearLayout card = newCard();
            card.setClickable(true);
            TextView t = LibUi.text(this, title + " — صفحة " + ad(page), 17, LibUi.TEXT);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(t);
            card.addView(LibUi.text(this, range, 14, LibUi.GREY));
            if (i == 0) {
                card.addView(LibUi.text(this, "متابعة القراءة »", 14, LibUi.GOLD));
            }
            card.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(this, PagerActivity.class).putExtra("page", page));
                } catch (Exception e) {
                    Toast.makeText(this, "تعذّر فتح المصحف", Toast.LENGTH_SHORT).show();
                }
            });
            addWithMargin(box, card, i == 0 ? 0 : 8);
        }
    }

    private static final int PAGE_SIZE = 30;

    private void showTopic(QuranTopicsData.Topic t) {
        if (isSurahList(t)) {
            showSurahList(t);
            return;
        }
        surahList = null;
        openedSurah = null;
        current = t;
        fxIndex = 0;
        LinearLayout root = newPage(t.title);
        if (!quranFileUtils.hasArabicSearchDatabase(this)) {
            addDownloadBanner(root);
        }
        addStyleBar(root);
        root.addView(LibUi.text(this, ad(t.refs.length) + " موضع", 13, LibUi.GOLD));
        addRefCards(root, t, 0);
    }

    /** موضوع كله سور كاملة (كل مرجع بيبدأ من الآية 1 واسمه "سورة ...")؟ */
    private static boolean isSurahList(QuranTopicsData.Topic t) {
        if (t.refs.length < 2) {
            return false;
        }
        for (QuranTopicsData.Ref r : t.refs) {
            if (r.label == null || !r.label.startsWith("سورة ") || r.from != 1) {
                return false;
            }
        }
        return true;
    }

    /** قايمة السور: كارت لكل سورة، والضغط عليها بيفتحها لوحدها. */
    private void showSurahList(final QuranTopicsData.Topic t) {
        current = t;
        surahList = t;
        openedSurah = null;
        LinearLayout root = newPage(t.title);
        root.addView(LibUi.text(this, ad(t.refs.length) + " سور، اختر السورة اللي تقرأها", 13, LibUi.GOLD));
        for (final QuranTopicsData.Ref ref : t.refs) {
            LinearLayout card = newCard();
            card.setClickable(true);
            TextView title = LibUi.text(this, ref.label, 19, LibUi.TEXT);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(LibUi.text(this, ad(ref.to - ref.from + 1) + " آية", 14, LibUi.GREY));
            card.setOnClickListener(v -> showOneSurah(ref));
            addWithMargin(root, card, 10);
        }
    }

    /** سورة واحدة من القايمة (نصها وأزرارها). الرجوع بيرجّعك للقايمة. */
    private void showOneSurah(QuranTopicsData.Ref ref) {
        openedSurah = ref;
        fxIndex = 0;
        LinearLayout root = newPage(ref.label);
        if (!quranFileUtils.hasArabicSearchDatabase(this)) {
            addDownloadBanner(root);
        }
        addStyleBar(root);
        addSurahNav(root, ref);
        addRefCard(root, ref);
    }

    /** تنقل بين السور من جوه السورة المفتوحة: السابقة / القايمة / التالية. */
    private void addSurahNav(LinearLayout root, QuranTopicsData.Ref ref) {
        if (surahList == null) {
            return;
        }
        int idx = -1;
        for (int i = 0; i < surahList.refs.length; i++) {
            if (surahList.refs[i] == ref) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return;
        }
        final QuranTopicsData.Ref prev = idx > 0 ? surahList.refs[idx - 1] : null;
        final QuranTopicsData.Ref next = idx < surahList.refs.length - 1 ? surahList.refs[idx + 1] : null;
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(nav);
        Button b1 = smallButton(prev == null ? "السابقة" : "السابقة: " + shortName(prev), v -> {
            if (prev != null) {
                showOneSurah(prev);
            }
        });
        b1.setEnabled(prev != null);
        b1.setAlpha(prev != null ? 1f : 0.4f);
        nav.addView(b1);
        nav.addView(smallButton("القايمة", v -> showSurahList(surahList)));
        Button b3 = smallButton(next == null ? "التالية" : "التالية: " + shortName(next), v -> {
            if (next != null) {
                showOneSurah(next);
            }
        });
        b3.setEnabled(next != null);
        b3.setAlpha(next != null ? 1f : 0.4f);
        nav.addView(b3);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = LibUi.dp(this, 8);
        root.addView(nav, lp);
    }

    private static String shortName(QuranTopicsData.Ref r) {
        return r.label != null && r.label.startsWith("سورة ") ? r.label.substring(5) : String.valueOf(r.label);
    }

    /** المواضيع الطويلة (زي موسى) بتتعرض على دفعات عشان الشاشة ما تتقلش. */
    private void addRefCards(final LinearLayout root, final QuranTopicsData.Topic t, int start) {
        int end = Math.min(t.refs.length, start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            addRefCard(root, t.refs[i]);
        }
        if (end < t.refs.length) {
            final int next = end;
            final LinearLayout more = newCard();
            more.setClickable(true);
            more.addView(LibUi.text(this, "عرض المزيد (" + ad(t.refs.length - end) + " متبقي)", 17, LibUi.TEXT));
            more.setOnClickListener(v -> {
                root.removeView(more);
                addRefCards(root, t, next);
            });
            addWithMargin(root, more, 10);
        }
    }

    private String readAsset(String name) throws java.io.IOException {
        java.io.InputStream in = getAssets().open(name);
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString("UTF-8");
        } finally {
            in.close();
        }
    }

    private void addRefCard(LinearLayout root, final QuranTopicsData.Ref ref) {
        addRefCard(root, ref, false);
    }

    private void addRefCard(LinearLayout root, final QuranTopicsData.Ref ref, boolean hero) {
        LinearLayout card = hero ? newGradientCard(0xFF0F3D3E, 0xFF1F7A63) : newCard();
        final int softGold = 0xFFF1DFA6;

        if (ref.label != null) {
            TextView label = LibUi.text(this, ref.label, 16, hero ? softGold : LibUi.GOLD);
            label.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(label);
        }
        final String refText = refText(ref);
        TextView head = LibUi.text(this, refText, 15, hero ? softGold : LibUi.GOLD);
        card.addView(head);

        final TextView ayahTv = LibUi.text(this, "جارٍ تحميل نص الآية…", 14,
                hero ? 0xFFCFE6DE : LibUi.GREY);
        if (hero) {
            ayahTv.setTag("hero");
        }
        ayahTv.setPadding(0, LibUi.dp(this, 8), 0, LibUi.dp(this, 8));
        card.addView(ayahTv);

        final String[] loaded = new String[1];

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row);
        row.addView(smallButton("في المصحف", v -> openInMushaf(ref)));
        row.addView(smallButton("نسخ", v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("ayah", fullText(loaded[0], refText)));
            }
            Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
        }));
        row.addView(smallButton("مشاركة", v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, fullText(loaded[0], refText));
            startActivity(Intent.createChooser(share, "مشاركة الآية"));
        }));
        row.addView(smallButton("كصورة", v -> {
            if (loaded[0] == null) {
                Toast.makeText(this, "نص الآية غير متاح هنا، افتحها من المصحف", Toast.LENGTH_SHORT).show();
            } else {
                CardShare.open(this, "", loaded[0], refText);
            }
        }));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = LibUi.dp(this, 4);
        card.addView(row, rp);
        addWithMargin(root, card, 10);

        loadText(ref, ayahTv, loaded);
    }

    // ---------------------------------------------------------------- نص الآية

    private void loadText(final QuranTopicsData.Ref ref, final TextView target, final String[] loaded) {
        final int token = pageToken;
        disposables.add(arabicDatabaseUtils
                .getVerses(new SuraAyah(ref.sura, ref.from), new SuraAyah(ref.sura, ref.to))
                .subscribe(
                        list -> runOnUiThread(() -> {
                            if (token == pageToken && !isFinishing()) {
                                bindText(target, loaded, list);
                            }
                        }),
                        err -> runOnUiThread(() -> {
                            if (token == pageToken && !isFinishing()) {
                                bindText(target, loaded, null);
                            }
                        })));
    }

    private void bindText(TextView target, String[] loaded, List<QuranText> verses) {
        if (verses == null || verses.isEmpty()) {
            loaded[0] = null;
            target.setText("نص الآية غير محمّل في الجهاز. اضغط \"في المصحف\" لقراءتها.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (QuranText q : verses) {
            // قاعدة النص بتضيف البسملة قبل أول آية في السورة، وإحنا مش عايزينها هنا
            String text = ArabicDatabaseUtils.getAyahWithoutBasmallah(q.getSura(), q.getAyah(), q.getText());
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(text).append(" \uFD3F").append(ad(q.getAyah())).append("\uFD3E");
        }
        Typeface font = currentFont();
        Paint probe = new Paint();
        if (font != null) {
            probe.setTypeface(font);
            target.setTypeface(font);
        }
        // تنظيف الحروف اللي الخط مش بيعرضها (بتظهر كدايرة منقطة)
        loaded[0] = QuranTextFix.clean(sb.toString(), probe);
        target.setText(loaded[0]);
        boolean hero = "hero".equals(target.getTag());
        target.setTextColor(hero ? 0xFFFFFFFF : LibUi.TEXT);
        target.setTextSize(hero ? ayahSize + 2 : ayahSize);
        if (hero) {
            target.setGravity(android.view.Gravity.CENTER);
        }
        target.setLineSpacing(0f, 1.3f);
    }

    private void openInMushaf(QuranTopicsData.Ref ref) {
        try {
            Intent i = new Intent(this, QuranForwarderActivity.class);
            i.setData(Uri.parse("quran://" + ref.sura + "/" + ref.from));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "تعذّر فتح المصحف", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- أدوات

    // ---------------------------------------------------------------- الخط والحجم

    private void loadPrefs() {
        android.content.SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        ayahSize = sp.getInt("size", 24);
        // المفتاح "font2": الافتراضي نسخ، والعثماني بيتختار يدوي بس
        fontKey = sp.getString("font2", "naskh");
    }

    private void stylePrefsChanged() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putInt("size", ayahSize).putString("font2", fontKey).apply();
        refreshAfterDownload();
    }

    private Typeface currentFont() {
        try {
            if ("naskh".equals(fontKey)) {
                if (naskhFont == null) {
                    naskhFont = Typeface.createFromAsset(getAssets(), "fonts/scheherazade_new.ttf");
                }
                return naskhFont;
            }
            if (hafsFont == null) {
                hafsFont = Typeface.createFromAsset(getAssets(), "fonts/uthmanic_hafs.ttf");
            }
            return hafsFont;
        } catch (Exception e) {
            return null;
        }
    }

    /** شريط تكبير/تصغير الخط وتبديل نوعه (بيتحفظ). */
    private void addStyleBar(LinearLayout root) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row);
        row.addView(smallButton("أ+", v -> {
            ayahSize = Math.min(40, ayahSize + 2);
            stylePrefsChanged();
        }));
        row.addView(smallButton("أ-", v -> {
            ayahSize = Math.max(18, ayahSize - 2);
            stylePrefsChanged();
        }));
        row.addView(smallButton("naskh".equals(fontKey) ? "الخط: نسخ" : "الخط: عثماني", v -> {
            fontKey = "naskh".equals(fontKey) ? "hafs" : "naskh";
            stylePrefsChanged();
        }));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = LibUi.dp(this, 8);
        root.addView(row, lp);
    }

    private Button smallButton(String title, android.view.View.OnClickListener l) {
        Button b = LibUi.button(this, title);
        b.setTextSize(13);
        // سطر واحد من غير قص: "في المصحف" أطول من الباقي فبياخد عرض أكبر
        b.setSingleLine(true);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(LibUi.dp(this, 6), 0, LibUi.dp(this, 6), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LibUi.dp(this, 44),
                title.length() > 6 ? 1.8f : 1f);
        lp.setMargins(LibUi.dp(this, 3), 0, LibUi.dp(this, 3), 0);
        b.setLayoutParams(lp);
        if (l != null) {
            b.setOnClickListener(l);
        }
        return b;
    }

    private String suraName(int sura) {
        return (sura >= 1 && sura <= suraNames.length) ? suraNames[sura - 1] : String.valueOf(sura);
    }

    private String refText(QuranTopicsData.Ref r) {
        String ayat = r.from == r.to ? ad(r.from) : ad(r.from) + "-" + ad(r.to);
        return "سورة " + suraName(r.sura) + " : " + ayat;
    }

    private String subtitle(QuranTopicsData.Topic t) {
        QuranTopicsData.Ref[] src = t.subRefs != null ? t.subRefs : t.refs;
        ArrayList<String> names = new ArrayList<>();
        for (QuranTopicsData.Ref r : src) {
            String n = suraName(r.sura);
            if (!names.contains(n)) {
                names.add(n);
            }
        }
        String where = "في " + names.get(0);
        if (names.size() > 2) {
            where += " و " + ad(names.size() - 1) + " أخرى";
        }
        if (t.en != null) {
            return "English : " + t.en + "\n" + where;
        }
        int count = t.refs.length;
        String countText;
        if (count == 1) {
            countText = ad(1) + " موضع";
        } else if (count == 2) {
            countText = ad(2) + " موضعان";
        } else if (count <= 10) {
            countText = ad(count) + " مواضع";
        } else {
            countText = ad(count) + " موضعًا";
        }
        return countText + "\n" + where;
    }

    private static String fullText(String text, String ref) {
        return text == null ? ref : text + "\n\n[" + ref + "]";
    }

    /** أرقام عربية-هندية */
    private static String ad(int n) {
        String s = String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append((char) ('\u0660' + (s.charAt(i) - '0')));
        }
        return sb.toString();
    }

    @Override
    public void onBackPressed() {
        if (surahList != null && openedSurah != null) {
            showSurahList(surahList);
            return;
        }
        if (current != null) {
            if (isTopicMode) {
                super.onBackPressed();
            } else if (isHome) {
                showHome();
            } else {
                showTopics();
            }
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
