package com.alaaeltaweel.thikrallah.Fragments;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;

import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.PrayTime;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/** خلفية لكل صفحات التطبيق حسب الوقت (فجر / نهار / عصر / مغرب / عشاء). */
public final class TimeBackground implements Application.ActivityLifecycleCallbacks {

    // صفحات القراءة الطويلة بتفضل سادة علشان العين
    private static final List<String> PLAIN = Arrays.asList(
            "PagerActivity", "TafsirActivity", "HadithListActivity", "DuaDetailActivity",
            "BookmarksDetailActivity", "WorshipGuideActivity", "HajjGuideActivity",
            "SearchActivity", "CrashReportActivity",
            "AthanScreenActivity",
            "PhoneCheckActivity"); // شاشة الأذان ليها صورتها، من غير خلفية الوقت

    private static final int[] PHOTOS = {
            R.drawable.prayer_bg_0, R.drawable.prayer_bg_sunrise, R.drawable.prayer_bg_1, R.drawable.prayer_bg_2,
            R.drawable.prayer_bg_3, R.drawable.prayer_bg_4};

    private final SparseArray<Bitmap> cache = new SparseArray<>();

    @Override
    public void onActivityResumed(Activity activity) {
        if (PLAIN.contains(activity.getClass().getSimpleName())) return;
        try {
            final View content = activity.findViewById(android.R.id.content);
            if (content == null) return;
            int period = currentPeriod(activity.getApplicationContext());
            Drawable old = content.getBackground();
            if (!(old instanceof Photo) || ((Photo) old).period != period) {
                Bitmap bitmap = cache.get(period);
                if (bitmap == null) {
                    bitmap = BitmapFactory.decodeResource(activity.getResources(), PHOTOS[period]);
                    cache.put(period, bitmap);
                }
                if (bitmap == null) return;
                // طبقة خفيفة بلون الصفحة، فالكلام يفضل واضح في الوضع الفاتح والليلي
                int page = ContextCompat.getColor(activity, R.color.page_background);
                content.setBackground(new Photo(bitmap, period, (page & 0x00FFFFFF) | 0xA6000000));
            }
            boolean first = !(content.getTag() instanceof Look);
            content.setTag(new Look(activity));
            if (first) {
                // القوائم والشاشات اللي بتتحمل بعد الفتح
                content.getViewTreeObserver().addOnGlobalLayoutListener(
                        () -> clear(content, (Look) content.getTag()));
            }
            clear(content, (Look) content.getTag());
        } catch (Exception e) {
            android.util.Log.e("TimeBackground", "apply failed", e);
        }
    }

    // الألوان والرسمة بتتحمل مرة واحدة كل ما الصفحة تظهر، مش مع كل عنصر
    private static final class Look {
        final int page;
        final int card;
        final Drawable.ConstantState appBg;

        Look(Context context) {
            page = ContextCompat.getColor(context, R.color.page_background);
            card = ContextCompat.getColor(context, R.color.card_white);
            Drawable drawable = ContextCompat.getDrawable(context, R.drawable.app_bg);
            appBg = drawable == null ? null : drawable.getConstantState();
        }
    }

    // يشيل لون الخلفية السادة ويخلي اللوحات نص شفافة
    private static void clear(View view, Look look) {
        if (view instanceof CardView) {
            CardView card = (CardView) view;
            int color = card.getCardBackgroundColor().getDefaultColor();
            if (color == look.card) {
                card.setCardElevation(0);
                card.setCardBackgroundColor((color & 0x00FFFFFF) | 0xD8000000);
            }
        } else if (view.getId() != android.R.id.content) {
            Drawable background = view.getBackground();
            boolean plain = background instanceof ColorDrawable
                    && ((ColorDrawable) background).getColor() == look.page;
            boolean app = background != null && look.appBg != null
                    && look.appBg.equals(background.getConstantState());
            if (plain || app) view.setBackground(null);
        }
        if (view instanceof ViewGroup && !(view instanceof androidx.appcompat.widget.Toolbar)
                && !(view instanceof android.webkit.WebView)) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) clear(group.getChildAt(i), look);
        }
    }

    /** 0 الفجر، 1 الشروق، 2 الظهر، 3 العصر، 4 المغرب، 5 العشاء. */
    private static int currentPeriod(Context context) {
        try {
            if (Double.parseDouble(MainActivity.getLatitude(context)) != 0.0
                    || Double.parseDouble(MainActivity.getLongitude(context)) != 0.0) {
                String[] times = PrayTime.instancePrayTime(context).getPrayerTimes(context);
                int now = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) * 60
                        + Calendar.getInstance().get(Calendar.MINUTE);
                int[] starts = {0, 1, 2, 3, 5, 6}; // فجر، شروق، ظهر، عصر، مغرب، عشاء
                int period = 5;
                for (int i = 0; i < starts.length; i++) {
                    if (now >= minutes(times[starts[i]])) period = i;
                }
                return period;
            }
        } catch (Exception e) {
            android.util.Log.e("TimeBackground", "times failed", e);
        }
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 4 && hour < 6) return 0;
        if (hour >= 6 && hour < 12) return 1;
        if (hour >= 12 && hour < 15) return 2;
        if (hour >= 15 && hour < 17) return 3;
        if (hour >= 17 && hour < 19) return 4;
        return 5;
    }

    private static int minutes(String time) {
        String t = time.trim().toLowerCase(java.util.Locale.US);
        boolean pm = t.contains("pm");
        boolean am = t.contains("am");
        String[] parts = t.replace("am", "").replace("pm", "").trim().split(":");
        int hour = Integer.parseInt(parts[0].trim());
        if (pm && hour != 12) hour += 12;
        if (am && hour == 12) hour = 0;
        return hour * 60 + Integer.parseInt(parts[1].trim());
    }

    private static final class Photo extends Drawable {
        final int period;
        private final Bitmap bitmap;
        private final int scrim;
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

        Photo(Bitmap bitmap, int period, int scrim) {
            this.bitmap = bitmap;
            this.period = period;
            this.scrim = scrim;
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float scale = Math.max((float) b.width() / bitmap.getWidth(), (float) b.height() / bitmap.getHeight());
            float w = bitmap.getWidth() * scale;
            float h = bitmap.getHeight() * scale;
            float left = b.left + (b.width() - w) / 2f;
            float top = b.top + (b.height() - h) / 2f;
            canvas.save();
            canvas.clipRect(b);
            canvas.drawBitmap(bitmap, null, new RectF(left, top, left + w, top + h), paint);
            canvas.drawColor(scrim);
            canvas.restore();
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle state) { }

    @Override
    public void onActivityStarted(Activity activity) { }

    @Override
    public void onActivityPaused(Activity activity) { }

    @Override
    public void onActivityStopped(Activity activity) { }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle state) { }

    @Override
    public void onActivityDestroyed(Activity activity) { }
}
