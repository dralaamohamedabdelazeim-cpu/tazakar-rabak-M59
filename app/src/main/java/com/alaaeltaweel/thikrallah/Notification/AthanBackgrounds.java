package com.alaaeltaweel.thikrallah.Notification;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.alaaeltaweel.thikrallah.R;

/** صور خلفية شاشة الأذان والنافذة العائمة، حسب اختيار المستخدم في إعدادات الأذان */
public final class AthanBackgrounds {
    public static final String PREF_KEY = "athan_screen_style";
    public static final String STYLE_FATHER = "father";
    public static final String STYLE_NATURE = "nature";

    private static final int[] FATHER = {
            R.drawable.father_bg, R.drawable.father_bg2, R.drawable.father_bg3,
            R.drawable.father_bg4, R.drawable.father_bg6, R.drawable.father_bg7
    };

    private static final int[] NATURE = {
            R.drawable.athan_nature_1, R.drawable.athan_nature_2, R.drawable.athan_nature_3,
            R.drawable.athan_nature_4, R.drawable.athan_nature_5, R.drawable.athan_nature_6,
            R.drawable.athan_nature_7, R.drawable.athan_nature_8, R.drawable.athan_nature_9,
            R.drawable.athan_nature_10, R.drawable.athan_nature_11, R.drawable.athan_nature_12,
            R.drawable.athan_nature_13
    };

    private AthanBackgrounds() {}

    private static boolean isNature(Context context) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(context);
        return STYLE_NATURE.equals(p.getString(PREF_KEY, STYLE_FATHER));
    }

    public static int[] photos(Context context) {
        return isNature(context) ? NATURE : FATHER;
    }

    /** شفافية الصورة في شاشة الأذان: صور المناظر لازم تبان أكتر */
    public static float alpha(Context context) {
        return isNature(context) ? 0.6f : 0.18f;
    }
}
