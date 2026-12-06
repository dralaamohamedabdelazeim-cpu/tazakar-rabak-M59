package com.alaaeltaweel.thikrallah.Utilities;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

/** يلوّن شريط العنوان وشريط الحالة وخلفية الشاشة بألوان خاصة بالشاشة (متناسقة مع ألوان التطبيق) */
public final class ScreenTheme {
    private ScreenTheme() {}

    public static void apply(AppCompatActivity activity, int toolbarColor, int backgroundColor) {
        ActionBar bar = activity.getSupportActionBar();
        if (bar != null) bar.setBackgroundDrawable(new ColorDrawable(toolbarColor));
        Window window = activity.getWindow();
        window.setStatusBarColor(darken(toolbarColor, 0.82f));
        window.getDecorView().setBackgroundColor(backgroundColor);
    }

    private static int darken(int color, float factor) {
        return Color.rgb((int) (Color.red(color) * factor), (int) (Color.green(color) * factor),
                (int) (Color.blue(color) * factor));
    }
}
