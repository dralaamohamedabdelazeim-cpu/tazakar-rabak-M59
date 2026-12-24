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
        if (Build.VERSION.SDK_INT < 35) return;
        // شاشة المصحف بتتحكم في ملء الشاشة بنفسها
        if (activity.getClass().getSimpleName().equals("PagerActivity")) return;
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

    @Override public void onActivityCreated(Activity a, Bundle b) { }
    @Override public void onActivityResumed(Activity a) { }
    @Override public void onActivityPaused(Activity a) { }
    @Override public void onActivityStopped(Activity a) { }
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
    @Override public void onActivityDestroyed(Activity a) { }
}
