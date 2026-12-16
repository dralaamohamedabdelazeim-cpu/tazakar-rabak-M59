package com.alaaeltaweel.thikrallah.library;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranDataProvider;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.SuraAyah;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.QuranDownloadService;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.DefaultDownloadReceiver;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.QuranDownloadNotifier;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.service.util.ServiceIntentHelper;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import io.reactivex.disposables.CompositeDisposable;

/**
 * مواضيع من القرآن (أدعية، حلول، أخلاق، خطايا كبرى). القايمة بتعرض المواضيع، والموضوع بيعرض آياته
 * بنصها من قاعدة المصحف اللي في التطبيق (لو محمّلة)، ومعاها فتح الآية في المصحف ونسخ ومشاركة.
 */
public class QuranTopicsActivity extends AppCompatActivity
        implements DefaultDownloadReceiver.SimpleDownloadListener {

    public static final String EXTRA_SECTION = "section";

    private static final String DOWNLOAD_KEY = "TOPICS_ARABIC_TEXT_DOWNLOAD_KEY";

    @Inject
    ArabicDatabaseUtils arabicDatabaseUtils;
    @Inject
    QuranFileUtils quranFileUtils;

    private DefaultDownloadReceiver downloadReceiver;
    private boolean downloadStarted = false;

    private QuranTopicsData.Section section;
    private QuranTopicsData.Topic current; // null = قايمة المواضيع
    private String[] suraNames;
    private Typeface ayahFont;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private int pageToken = 0;
    private boolean isDaily = false;
    private int dailyOffset = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ((QuranApplication) getApplication()).getApplicationComponent().inject(this);
        LibUi.init(this);
        String sectionId = getIntent().getStringExtra(EXTRA_SECTION);
        isDaily = "daily".equals(sectionId);
        section = QuranTopicsData.byId(sectionId);
        if (section == null && !isDaily) {
            finish();
            return;
        }
        suraNames = getResources().getStringArray(R.array.sura_names);
        try {
            ayahFont = Typeface.createFromAsset(getAssets(), "uthmanic_hafs_ver12.otf");
        } catch (Exception e) {
            ayahFont = null;
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        if (isDaily) {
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
        if (isDaily) {
            showDaily();
        } else if (current != null) {
            showTopic(current);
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

    private void addWithMargin(LinearLayout root, LinearLayout card, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = LibUi.dp(this, topDp);
        root.addView(card, lp);
    }

    private void showTopics() {
        current = null;
        LinearLayout root = newPage(section.title);
        root.addView(LibUi.text(this, section.intro, 15, LibUi.GREY));
        for (final QuranTopicsData.Topic t : section.topics) {
            LinearLayout card = newCard();
            card.setClickable(true);
            TextView title = LibUi.text(this, t.title, 19, LibUi.TEXT);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(title);
            card.addView(LibUi.text(this, subtitle(t), 14, LibUi.GREY));
            card.setOnClickListener(v -> showTopic(t));
            addWithMargin(root, card, 10);
        }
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
        List<QuranTopicsData.DailyEntry> pool = QuranTopicsData.dailyPool();
        if (pool.isEmpty()) {
            return;
        }
        long day = c.get(java.util.Calendar.YEAR) * 366L + c.get(java.util.Calendar.DAY_OF_YEAR);
        int idx = (int) (((day + dailyOffset) * 7919L) % pool.size());
        addRefCard(root, pool.get(idx).ref);

        LinearLayout card = newCard();
        card.setClickable(true);
        card.addView(LibUi.text(this, "آية أخرى", 17, LibUi.TEXT));
        card.setOnClickListener(v -> {
            dailyOffset++;
            showDaily();
        });
        addWithMargin(root, card, 10);
    }

    private void showTopic(QuranTopicsData.Topic t) {
        current = t;
        LinearLayout root = newPage(t.title);
        if (!quranFileUtils.hasArabicSearchDatabase(this)) {
            addDownloadBanner(root);
        }
        for (QuranTopicsData.Ref ref : t.refs) {
            addRefCard(root, ref);
        }
    }

    private void addRefCard(LinearLayout root, final QuranTopicsData.Ref ref) {
        LinearLayout card = newCard();

        if (ref.label != null) {
            TextView label = LibUi.text(this, ref.label, 16, LibUi.GOLD);
            label.setTypeface(Typeface.DEFAULT_BOLD);
            card.addView(label);
        }
        final String refText = refText(ref);
        TextView head = LibUi.text(this, refText, 15, LibUi.GOLD);
        card.addView(head);

        final TextView ayahTv = LibUi.text(this, "جارٍ تحميل نص الآية…", 14, LibUi.GREY);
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
        loaded[0] = sb.toString();
        target.setText(loaded[0]);
        target.setTextColor(LibUi.TEXT);
        target.setTextSize(24);
        target.setLineSpacing(0f, 1.3f);
        if (ayahFont != null) {
            target.setTypeface(ayahFont);
        }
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

    private Button smallButton(String title, android.view.View.OnClickListener l) {
        Button b = LibUi.button(this, title);
        b.setTextSize(13);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LibUi.dp(this, 44), 1f);
        lp.setMargins(LibUi.dp(this, 3), 0, LibUi.dp(this, 3), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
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
        ArrayList<String> names = new ArrayList<>();
        for (QuranTopicsData.Ref r : t.refs) {
            String n = suraName(r.sura);
            if (!names.contains(n)) {
                names.add(n);
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("عدد المواضع: ").append(ad(t.refs.length)).append(" — في ");
        for (int i = 0; i < Math.min(2, names.size()); i++) {
            if (i > 0) {
                sb.append("، ");
            }
            sb.append(names.get(i));
        }
        if (names.size() > 2) {
            sb.append(" و").append(ad(names.size() - 2)).append(" أخرى");
        }
        return sb.toString();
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
        if (current != null) {
            showTopics();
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
