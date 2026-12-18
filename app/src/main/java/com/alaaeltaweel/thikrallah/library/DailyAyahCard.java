package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.TextView;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.common.QuranText;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.SuraAyah;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import java.util.Calendar;
import java.util.List;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

/** تحميل نص "آية اليوم" في TextViews جاهزة (بتتستخدم في الشاشة الرئيسية). */
final class DailyAyahCard {

    private DailyAyahCard() {
    }

    /** آية اليوم. بيرجّع Disposable (ممكن null) عشان يتلغي لما الشاشة تتقفل. */
    static Disposable bind(final Context ctx, TextView ayahTv, TextView refTv,
                           ArabicDatabaseUtils db, QuranFileUtils files) {
        QuranTopicsData.Ref r = todayRef();
        if (r != null) { // من غير الـ label (فيه اسم القسم والموضوع)، زي ما كانت
            r = new QuranTopicsData.Ref("", r.sura, r.from, r.to);
        }
        return bindRef(ctx, ayahTv, refTv, r, false, db, files);
    }

    /** نفس الفكرة لأي مرجع (مثلًا آية الكرسي). firstOnly = أول آية بس (للسور الطويلة). */
    static Disposable bindRef(final Context ctx, TextView ayahTv, TextView refTv,
                              QuranTopicsData.Ref ref, boolean firstOnly,
                              ArabicDatabaseUtils db, QuranFileUtils files) {
        if (ref == null) {
            return null;
        }
        final int to = firstOnly ? ref.from : ref.to;
        String[] names = ctx.getResources().getStringArray(R.array.sura_names);
        String suraName = (ref.sura >= 1 && ref.sura <= names.length) ? names[ref.sura - 1] : String.valueOf(ref.sura);
        String where = "سورة " + suraName + " : "
                + (ref.from == to ? ad(ref.from) : ad(ref.from) + "-" + ad(to));
        refTv.setText(ref.label != null && !ref.label.isEmpty() ? ref.label + " • " + where : where);

        if (db == null || files == null || !files.hasArabicSearchDatabase(ctx)) {
            ayahTv.setText("اضغط هنا لتحميل نص الآيات وقراءتها");
            return null;
        }
        ayahTv.setText("جارٍ تحميل نص الآية…");
        return db.getVerses(new SuraAyah(ref.sura, ref.from), new SuraAyah(ref.sura, to))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        list -> showText(ctx, ayahTv, list),
                        err -> ayahTv.setText("اضغط هنا للقراءة"));
    }

    private static void showText(Context ctx, TextView target, List<QuranText> verses) {
        if (verses == null || verses.isEmpty()) {
            target.setText("اضغط هنا للقراءة");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (QuranText q : verses) {
            String text = ArabicDatabaseUtils.getAyahWithoutBasmallah(q.getSura(), q.getAyah(), q.getText());
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(text).append(" \uFD3F").append(ad(q.getAyah())).append("\uFD3E");
        }
        applyQuranText(ctx, target, sb.toString());
    }

    /** بيعرض نص قرآني بالخط المختار (نسخ/عثماني) وبعد إصلاح علامات الخط. */
    static void applyQuranText(Context ctx, TextView target, String raw) {
        Paint probe = new Paint();
        try {
            String key = ctx.getSharedPreferences("quran_topics_prefs", Context.MODE_PRIVATE)
                    .getString("font2", "naskh");
            String asset = "hafs".equals(key) ? "fonts/uthmanic_hafs.ttf" : "fonts/scheherazade_new.ttf";
            Typeface tf = Typeface.createFromAsset(ctx.getAssets(), asset);
            probe.setTypeface(tf);
            target.setTypeface(tf);
        } catch (Exception ignored) {
            // نكمل بالخط الافتراضي
        }
        target.setText(QuranTextFix.clean(raw, probe));
    }

    /** نفس اختيار آية اليوم في QuranTopicsActivity (من غير "آية أخرى"). */
    static QuranTopicsData.Ref todayRef() {
        List<QuranTopicsData.DailyEntry> pool = QuranTopicsData.dailyPool();
        if (pool.isEmpty()) {
            return null;
        }
        Calendar c = Calendar.getInstance();
        long day = c.get(Calendar.YEAR) * 366L + c.get(Calendar.DAY_OF_YEAR);
        int idx = (int) ((day * 7919L) % pool.size());
        return pool.get(idx).ref;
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
