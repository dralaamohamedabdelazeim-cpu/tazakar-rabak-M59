package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.ListPreference;

/** اختيار "ذكرني بالله كل" على شكل مربعات، تلاتة في كل صف. */
public final class IntervalGridDialog {
    private static final int NAVY = 0xFF132038;
    private static final int GOLD = 0xFFD4AF37;
    private static final int CREAM = 0xFFF3EBD6;

    private IntervalGridDialog() {
    }

    public static void show(Context c, ListPreference pref) {
        CharSequence[] entries = pref.getEntries();
        CharSequence[] values = pref.getEntryValues();
        if (entries == null || values == null) return;

        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Typeface font = Typeface.DEFAULT;
        try {
            font = Typeface.createFromAsset(c.getAssets(), "fonts/scheherazade_new.ttf");
        } catch (Exception ignored) {
        }

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 14));
        box.setBackground(shape(c, NAVY, 24));
        box.addView(label(c, String.valueOf(pref.getTitle()), 22, GOLD, font));

        int selected = pref.findIndexOfValue(pref.getValue());
        LinearLayout row = null;
        for (int i = 0; i < entries.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(c);
                box.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            boolean on = i == selected;
            // "15 دقيقة" ← الرقم كبير والوحدة تحته
            String[] parts = entries[i].toString().trim().split(" ", 2);
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(0, dp(c, 6), 0, dp(c, 6));
            cell.setBackground(shape(c, on ? GOLD : NAVY, 16));
            cell.addView(label(c, parts[0], 22, on ? NAVY : CREAM, font));
            if (parts.length > 1) cell.addView(label(c, parts[1], 14, on ? NAVY : CREAM, font));
            final String value = values[i].toString();
            cell.setOnClickListener(v -> {
                if (pref.callChangeListener(value)) pref.setValue(value);
                dialog.dismiss();
            });
            row.addView(cell, cellParams(c));
        }
        // خانات فاضية علشان آخر صف يفضل بنفس المقاس
        for (int i = entries.length; i % 3 != 0 && row != null; i++) {
            row.addView(new View(c), cellParams(c));
        }

        TextView cancel = label(c, "إلغاء", 18, GOLD, font);
        cancel.setBackground(shape(c, NAVY, 16));
        cancel.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(c, 4), dp(c, 10), dp(c, 4), 0);
        box.addView(cancel, lp);

        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        dialog.setContentView(scroll);
        dialog.show();
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(c.getResources().getDisplayMetrics().widthPixels - dp(c, 28), -2);
        }
    }

    private static LinearLayout.LayoutParams cellParams(Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1f);
        p.setMargins(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        return p;
    }

    private static TextView label(Context c, String text, float sp, int color, Typeface font) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(font);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setPadding(0, dp(c, 3), 0, dp(c, 3));
        return t;
    }

    private static GradientDrawable shape(Context c, int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        d.setStroke(dp(c, 1), GOLD);
        return d;
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
