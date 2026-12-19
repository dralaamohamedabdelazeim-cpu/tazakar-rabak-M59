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

    // ---------------- جلسة الورد + علامة الورد ----------------
    private static final String K_WIRD_PAGE = "wird_page";
    private static long sessionRequestedAt;
    private static java.lang.ref.WeakReference<Object> sessionHost;
    private static long sessionBoundAt;
    /** أول ثواني بعد فتح المصحف بنتجاهل فيها تغيّر الصفحة: المصحف ممكن يبلّغ بصفحة قديمة وهو بيجهّز. */
    private static final long GRACE_MS = 3000L;

    /** الكارت بينادي عليها قبل ما يفتح المصحف: المصحف اللي هيتفتح بعدها هو اللي بيتحسب من الورد. */
    public static void requestSession() {
        sessionRequestedAt = System.currentTimeMillis();
    }

    /** المصحف بينادي عليها أول ما يشتغل. لو الكارت هو اللي فتحه، بنفتكر المصحف ده. */
    public static void onMushafBound(Object host) {
        if (sessionRequestedAt > 0 && System.currentTimeMillis() - sessionRequestedAt < 15000L) {
            sessionHost = new java.lang.ref.WeakReference<>(host);
            sessionBoundAt = System.currentTimeMillis();
        }
        sessionRequestedAt = 0;
    }

    public static boolean isWirdHost(Object host) {
        return host != null && sessionHost != null && sessionHost.get() == host;
    }

    /** نسجّل تغيّر الصفحة في الورد بس لو المصحف ده فتحه الكارت، وعدّت فترة التجهيز بتاعته. */
    public static boolean shouldRecord(Object host) {
        return isWirdHost(host) && System.currentTimeMillis() - sessionBoundAt >= GRACE_MS;
    }

    /** علامة الورد: آخر صفحة وصلت لها في قراءة الورد (0 = لسه ما بدأتش). */
    public static int wirdPage(Context ctx) {
        try {
            return Math.max(0, sp(ctx).getInt(K_WIRD_PAGE, 0));
        } catch (Exception e) {
            return 0;
        }
    }

    public static void setWirdPage(Context ctx, int page) {
        try {
            sp(ctx).edit().putInt(K_WIRD_PAGE, Math.max(1, Math.min(604, page))).apply();
        } catch (Exception ignored) {
        }
    }

    /** بتتنادى كل ما صفحة تتفتح في مصحف الورد. */
    public static void recordPage(Context ctx, int page) {
        if (ctx == null || page < 1) {
            return;
        }
        setWirdPage(ctx, page);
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

    /** الهدف اليومي اللي اخترته (الافتراضي ٥). */
    public static int goal(Context ctx) {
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

    public static void setGoal(Context ctx, int goal) {
        try {
            sp(ctx).edit().putInt(K_GOAL, Math.max(1, goal)).apply();
        } catch (Exception ignored) {
        }
    }
}
