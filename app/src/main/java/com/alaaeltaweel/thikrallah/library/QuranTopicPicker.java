package com.alaaeltaweel.thikrallah.library;

import android.content.Context;

import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranApplication;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.common.QuranText;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.component.application.ApplicationComponent;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.SuraAyah;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import org.json.JSONObject;

import java.util.List;

/**
 * اختيار آية "بموضوعها" (من نفس قايمة آية اليوم: أدعية، حلول، أخلاق...) لإشعارات فوائد اليوم.
 * بتقرأ النص من قاعدة نص القرآن المحمّلة، فبتشتغل من غير إنترنت. لازم تتنادي من خيط خلفي.
 */
public final class QuranTopicPicker {

    private QuranTopicPicker() {
    }

    /** بترجّع null لو نص القرآن مش محمّل. نفس (اليوم، رقم الإشعار) بيدّي نفس الآية دايمًا. */
    public static JSONObject pick(Context app, long day, int slot) throws Exception {
        List<QuranTopicsData.DailyEntry> pool = QuranTopicsData.dailyPool();
        if (pool.isEmpty()) {
            return null;
        }
        ApplicationComponent comp = ((QuranApplication) app.getApplicationContext()).getApplicationComponent();
        QuranFileUtils files = comp.quranFileUtils();
        ArabicDatabaseUtils db = comp.arabicDatabaseUtils();
        if (files == null || db == null || !files.hasArabicSearchDatabase(app)) {
            return null;
        }
        long n = pool.size();
        long start = (day * 7919L + (slot - 1) * 104729L) % n;
        if (start < 0) {
            start += n;
        }
        for (int attempt = 0; attempt < 12; attempt++) {           // نتخطى الآيات الطويلة
            int idx = (int) ((start + attempt) % n);
            QuranTopicsData.Ref ref = pool.get(idx).ref;
            if (ref.to - ref.from > 3) {
                continue;
            }
            List<QuranText> verses = db.getVerses(new SuraAyah(ref.sura, ref.from),
                    new SuraAyah(ref.sura, ref.to)).blockingGet();
            if (verses == null || verses.isEmpty()) {
                continue;
            }
            StringBuilder sb = new StringBuilder();
            for (QuranText q : verses) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(ArabicDatabaseUtils.getAyahWithoutBasmallah(q.getSura(), q.getAyah(), q.getText()))
                        .append(" \uFD3F").append(ad(q.getAyah())).append("\uFD3E");
            }
            String[] names = app.getResources().getStringArray(R.array.sura_names);
            String suraName = (ref.sura >= 1 && ref.sura <= names.length) ? names[ref.sura - 1] : String.valueOf(ref.sura);
            String where = "سورة " + suraName + " : "
                    + (ref.from == ref.to ? ad(ref.from) : ad(ref.from) + "-" + ad(ref.to));
            JSONObject rec = new JSONObject();
            rec.put("type", "topic");
            rec.put("id", "t" + idx);
            rec.put("text", sb.toString());
            rec.put("topic", ref.label == null ? "" : ref.label);
            rec.put("source", where);
            return rec;
        }
        return null;
    }

    private static String ad(int v) {
        String s = String.valueOf(v);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append((char) ('\u0660' + (s.charAt(i) - '0')));
        }
        return sb.toString();
    }
}
