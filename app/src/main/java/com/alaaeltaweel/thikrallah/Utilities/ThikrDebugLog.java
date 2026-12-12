package com.alaaeltaweel.thikrallah.Utilities;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * سجل صغير بيكتب خطوات الذكر العام (وصل المنبه؟ اتخطى ليه؟ اشتغل الصوت؟).
 * بيتخزن في ملف إعدادات منفصل عشان مايشغّلش مستمعي الإعدادات العادية.
 */
public final class ThikrDebugLog {
    private static final String FILE = "thikr_debug_log";
    private static final String KEY = "log";
    private static final int MAX_LINES = 80;

    private ThikrDebugLog() {
    }

    public static String fmt(long ms) {
        return new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date(ms));
    }

    public static synchronized void log(Context context, String msg) {
        try {
            if (context == null) return;
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
            String old = sp.getString(KEY, "");
            String line = fmt(System.currentTimeMillis()) + "  " + msg;
            String all = old.length() == 0 ? line : old + "\n" + line;
            String[] lines = all.split("\n");
            int from = Math.max(0, lines.length - MAX_LINES);
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < lines.length; i++) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(lines[i]);
            }
            sp.edit().putString(KEY, sb.toString()).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String read(Context context) {
        try {
            return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clear(Context context) {
        try {
            context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().remove(KEY).apply();
        } catch (Throwable ignored) {
        }
    }
}
