package com.alaaeltaweel.thikrallah.library;

import android.graphics.Paint;
import android.os.Build;

/**
 * تنظيف نص الآيات قبل عرضه: بيبدّل الحروف المتشابهة اللي بتيجي بترميز مختلف (زي الياء الفارسية)
 * وبيشيل الحروف اللي الخط مالوش رسمة لها، لأنها بتظهر كدايرة منقطة.
 */
final class QuranTextFix {

    private QuranTextFix() {
    }

    static String clean(String s, Paint paint) {
        if (s == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\u06CC': // ی -> ي
                    c = '\u064A';
                    break;
                case '\u06A9': // ک -> ك
                    c = '\u0643';
                    break;
                case '\u200B':
                case '\u200C':
                case '\uFEFF':
                case '\u25CC':
                    continue;
                default:
                    break;
            }
            if (paint != null && Build.VERSION.SDK_INT >= 23 && isArabicLetterOrMark(c)
                    && !paint.hasGlyph(String.valueOf(c))) {
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static boolean isArabicLetterOrMark(char c) {
        if (c >= '\u0660' && c <= '\u0669') {
            return false; // الأرقام الهندية: الخط الاحتياطي بيعرضها
        }
        return (c >= '\u0600' && c <= '\u06FF') || (c >= '\u0750' && c <= '\u077F')
                || (c >= '\u08A0' && c <= '\u08FF');
    }
}
