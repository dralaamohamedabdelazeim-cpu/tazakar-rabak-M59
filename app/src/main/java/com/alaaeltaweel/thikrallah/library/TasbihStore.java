package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** بيانات السبحة: قايمة الأذكار وفضلها، وعدّادات كل ذكر (الحالي واليوم والمجموع). */
final class TasbihStore {

    private TasbihStore() {}

    static final String PREFS = "tasbih2";

    static final String[] NAMES = {
            "سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله",
            "الصلاة على النبي", "لا حول ولا قوة", "سبحان الله وبحمده",
            "سبحان الله العظيم", "تسبيح حر"};

    static final String[] TEXTS = {
            "سُبْحَانَ اللهِ",
            "الْحَمْدُ لِلَّهِ",
            "اللهُ أَكْبَرُ",
            "لَا إِلَهَ إِلَّا اللهُ",
            "أَسْتَغْفِرُ اللهَ وَأَتُوبُ إِلَيْهِ",
            "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ",
            "سُبْحَانَ اللهِ وَبِحَمْدِهِ",
            "سُبْحَانَ اللهِ الْعَظِيمِ وَبِحَمْدِهِ",
            "اذكر الله كما تشاء"};

    static final String[] FADL = {
            "سبحان الله والحمد لله تملآن ما بين السماء والأرض",
            "الحمد لله تملأ الميزان",
            "من أحبّ الكلام إلى الله",
            "أفضل الذكر لا إله إلا الله",
            "كان النبي ﷺ يستغفر الله في اليوم أكثر من سبعين مرة",
            "من صلّى عليّ صلاة صلّى الله عليه بها عشرًا",
            "كنز من كنوز الجنة",
            "من قالها مئة مرة حُطّت خطاياه ولو كانت مثل زبد البحر",
            "كلمتان خفيفتان على اللسان، ثقيلتان في الميزان",
            "بدون هدف، اذكر الله بقدر ما تشاء"};

    /** التسبيح الحر: آخر واحد في القايمة، من غير هدف */
    static final int FREE = NAMES.length - 1;

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int defaultTarget(int i) {
        if (i == FREE) return 0;
        return i <= 2 ? 33 : 100;
    }

    static int target(Context c, int i) {
        return prefs(c).getInt("target_" + i, defaultTarget(i));
    }

    static int count(Context c, int i) {
        return prefs(c).getInt("count_" + i, 0);
    }

    static int rounds(Context c, int i) {
        return prefs(c).getInt("rounds_" + i, 0);
    }

    static long total(Context c, int i) {
        return prefs(c).getLong("total_" + i, 0L);
    }

    static String todayKey() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    static int today(Context c, int i) {
        SharedPreferences p = prefs(c);
        return todayKey().equals(p.getString("today_date_" + i, "")) ? p.getInt("today_" + i, 0) : 0;
    }

    static int lastIndex(Context c) {
        int i = prefs(c).getInt("last", -1);
        return i >= 0 && i < NAMES.length ? i : -1;
    }

    static void setLast(Context c, int i) {
        prefs(c).edit().putInt("last", i).apply();
    }

    /** تسبيحة واحدة. بترجّع true لو الذكر وصل للهدف (والعدّاد رجع صفر). */
    static boolean record(Context c, int i) {
        SharedPreferences p = prefs(c);
        int t = target(c, i);
        int n = count(c, i) + 1;
        boolean done = t > 0 && n >= t;
        SharedPreferences.Editor e = p.edit();
        e.putInt("today_" + i, today(c, i) + 1);
        e.putString("today_date_" + i, todayKey());
        e.putLong("total_" + i, total(c, i) + 1);
        if (done) {
            e.putInt("count_" + i, 0);
            e.putInt("rounds_" + i, rounds(c, i) + 1);
        } else {
            e.putInt("count_" + i, n);
        }
        e.apply();
        return done;
    }
}
