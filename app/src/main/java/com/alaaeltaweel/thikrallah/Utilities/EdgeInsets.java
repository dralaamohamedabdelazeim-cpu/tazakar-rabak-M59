package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Activity;
import android.app.Application;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * أندرويد 15 فما فوق بيفرد الشاشة تحت شريط الحالة وأزرار الموبايل.
 * هنا بنسيب مكان ليهم في كل الشاشات علشان مفيش حاجة تستخبى.
 */
public class EdgeInsets implements Application.ActivityLifecycleCallbacks {
    private static final int BARS_COLOR = 0xFF0B1224;

    @Override
    public void onActivityStarted(Activity activity) {
        // شاشة المصحف بتتحكم في ملء الشاشة بنفسها
        if (activity.getClass().getSimpleName().equals("PagerActivity")) return;
        keepContentBelowTitle(activity);
        if (Build.VERSION.SDK_INT < 35) return;
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        View root = decor.getChildAt(0);
        if (root == null) return;
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            if (i.top > 0) {
                decor.setBackground(new ColorDrawable(BARS_COLOR));
                WindowCompat.getInsetsController(activity.getWindow(), decor).setAppearanceLightStatusBars(false);
                WindowCompat.getInsetsController(activity.getWindow(), decor).setAppearanceLightNavigationBars(false);
            }
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    /** على أي إصدار: لو شريط العنوان مغطي أول المحتوى، ننزل المحتوى تحته. */
    private void keepContentBelowTitle(Activity activity) {
        final View content = activity.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) return;
        if (content.getTag(content.getId()) != null) return; // متركب قبل كده
        content.setTag(content.getId(), Boolean.TRUE);
        content.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            int barId = activity.getResources().getIdentifier("action_bar_container", "id", activity.getPackageName());
            View bar = barId == 0 ? null : activity.getWindow().getDecorView().findViewById(barId);
            ViewGroup frame = (ViewGroup) content;
            if (bar == null || !bar.isShown() || bar.getHeight() == 0 || frame.getChildCount() == 0) return;
            View child = frame.getChildAt(0);
            int[] barAt = new int[2];
            int[] contentAt = new int[2];
            bar.getLocationInWindow(barAt);
            content.getLocationInWindow(contentAt);
            // مكان أول سطر من غير الإزاحة اللي إحنا ضفناها
            int firstLine = contentAt[1] + child.getTop() - content.getPaddingTop() + child.getPaddingTop();
            int need = Math.max(0, barAt[1] + bar.getHeight() - firstLine);
            if (need > content.getResources().getDisplayMetrics().heightPixels / 3) return;
            if (need != content.getPaddingTop()) {
                content.setPadding(content.getPaddingLeft(), need,
                        content.getPaddingRight(), content.getPaddingBottom());
                if (need > 0) {
                    ThikrDebugLog.log(activity, "العنوان كان مغطي " + need + " بكسل في "
                            + activity.getClass().getSimpleName() + "، اتظبط");
                }
            }
        });
    }

    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityResumed(Activity a) { }
    @Override public void onActivityPaused(Activity a) { }
    @Override public void onActivityStopped(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { }
}
