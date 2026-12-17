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

    /** بيرجّع Disposable (ممكن null) عشان يتلغي لما الشاشة تتقفل. */
    static Disposable bind(final Context ctx, TextView ayahTv, TextView refTv,
                           ArabicDatabaseUtils db, QuranFileUtils files) {
        final QuranTopicsData.Ref ref = todayRef();
        if (ref == null) {
            return null;
        }
        String[] names = ctx.getResources().getStringArray(R.array.sura_names);
        String suraName = (ref.sura >= 1 && ref.sura <= names.length) ? names[ref.sura - 1] : String.valueOf(ref.sura);
        refTv.setText("سورة " + suraName + " : "
                + (ref.from == ref.to ? ad(ref.from) : ad(ref.from) + "-" + ad(ref.to)));

        if (db == null || files == null || !files.hasArabicSearchDatabase(ctx)) {
            ayahTv.setText("اضغط هنا لتحميل نص الآيات وقراءة آية اليوم");
            return null;
        }
        ayahTv.setText("جارٍ تحميل نص الآية…");
        return db.getVerses(new SuraAyah(ref.sura, ref.from), new SuraAyah(ref.sura, ref.to))
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        list -> showText(ctx, ayahTv, list),
                        err -> ayahTv.setText("اضغط هنا لقراءة آية اليوم"));
    }

    private static void showText(Context ctx, TextView target, List<QuranText> verses) {
        if (verses == null || verses.isEmpty()) {
            target.setText("اضغط هنا لقراءة آية اليوم");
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
        target.setText(QuranTextFix.clean(sb.toString(), probe));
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
