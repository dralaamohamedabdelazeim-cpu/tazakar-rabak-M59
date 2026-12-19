package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * الورد اليومي: بنحسب كام صفحة مختلفة فتحتها النهارده في المصحف، ونقارنها بهدفك (عدد صفحات في اليوم).
 * التخزين بسيط: يوم النهارده + مجموعة أرقام الصفحات. أول ما اليوم يتغير بيبدأ العد من الصفر.
 */
public final class DailyWird {

    private static final String PREFS = "daily_wird";
    private static final String K_DAY = "day";
    private static final String K_PAGES = "pages";
    private static final String K_GOAL = "goal";
    public static final int DEFAULT_GOAL = 5;
    /** الاختيارات اللي بتظهر في قايمة تغيير الهدف. */
    public static final int[] CHOICES = {1, 2, 3, 5, 10, 20};

    private DailyWird() {
    }

    private static SharedPreferences sp(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    /** بتتنادى كل ما صفحة تتفتح في المصحف. */
    public static void recordPage(Context ctx, int page) {
        if (ctx == null || page < 1) {
            return;
        }
        try {
            SharedPreferences p = sp(ctx);
            String today = today();
            boolean sameDay = today.equals(p.getString(K_DAY, ""));
            Set<String> set = new HashSet<>();
            if (sameDay) {
                Set<String> old = p.getStringSet(K_PAGES, null);
                if (old != null) {
                    set.addAll(old);
                }
            }
            if (set.add(String.valueOf(page)) || !sameDay) {
                p.edit().putString(K_DAY, today).putStringSet(K_PAGES, set).apply();
                markDoneIfReached(ctx);
            }
        } catch (Exception ignored) {
            // العد مش مهم لدرجة إنه يوقّع المصحف
        }
    }

    /** عدد الصفحات المختلفة اللي اتفتحت النهارده. */
    public static int pagesToday(Context ctx) {
        try {
            SharedPreferences p = sp(ctx);
            if (!today().equals(p.getString(K_DAY, ""))) {
                return 0;
            }
            Set<String> set = p.getStringSet(K_PAGES, null);
            return set == null ? 0 : set.size();
        } catch (Exception e) {
            return 0;
        }
    }

    /** الهدف اليومي: لو فيه ختمة شغالة بنستخدم المطلوب منها، وإلا الهدف اليدوي. */
    public static int goal(Context ctx) {
        int k = khatmaPerDay(ctx);
        if (k > 0) {
            return k;
        }
        return manualGoal(ctx);
    }

    public static int manualGoal(Context ctx) {
        try {
            int g = sp(ctx).getInt(K_GOAL, DEFAULT_GOAL);
            return g >= 1 ? g : DEFAULT_GOAL;
        } catch (Exception e) {
            return DEFAULT_GOAL;
        }
    }

    // ---------------- الربط مع "متابعة الختمة والعبادات" (WorshipTrackerActivity) ----------------
    private static final String TRACKER = "worship_tracker";
    private static final int TOTAL_PAGES = 604;
    private static final int BIT_WIRD = 1 << 3; // "ورد القرآن" هو العنصر الرابع في عبادات اليوم

    private static SharedPreferences tracker(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(TRACKER, Context.MODE_PRIVATE);
    }

    /** المطلوب يوميًا من الختمة الشغالة (نفس حساب شاشة الختمة). 0 لو مفيش ختمة شغالة. */
    public static int khatmaPerDay(Context ctx) {
        try {
            SharedPreferences t = tracker(ctx);
            int pages = t.getInt("khatma_pages", 0);
            long start = t.getLong("khatma_start", 0L);
            if (start <= 0L || pages <= 0 || pages >= TOTAL_PAGES) {
                return 0;
            }
            int targetDays = Math.max(1, t.getInt("khatma_target_days", 30));
            int elapsed = (int) ((System.currentTimeMillis() - start) / 86400000L);
            int daysLeft = Math.max(1, targetDays - elapsed);
            return (int) Math.ceil((TOTAL_PAGES - pages) / (double) daysLeft);
        } catch (Exception e) {
            return 0;
        }
    }

    public static int khatmaDays(Context ctx) {
        try {
            return Math.max(1, tracker(ctx).getInt("khatma_target_days", 30));
        } catch (Exception e) {
            return 30;
        }
    }

    /** لو خلّصت هدف النهارده، بنعلّم "ورد القرآن" في عبادات اليوم (بنعلّم بس، ومابنشيلش علامة أبدًا). */
    public static void markDoneIfReached(Context ctx) {
        try {
            if (pagesToday(ctx) < goal(ctx)) {
                return;
            }
            SharedPreferences t = tracker(ctx);
            String key = "day_" + today();
            int cur = t.getInt(key, 0);
            if ((cur & BIT_WIRD) == 0) {
                t.edit().putInt(key, cur | BIT_WIRD).apply();
            }
        } catch (Exception ignored) {
        }
    }

    public static void setGoal(Context ctx, int goal) {
        try {
            sp(ctx).edit().putInt(K_GOAL, Math.max(1, goal)).apply();
        } catch (Exception ignored) {
        }
    }
}
