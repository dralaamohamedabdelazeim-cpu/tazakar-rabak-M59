package com.alaaeltaweel.thikrallah.library;

import android.graphics.Paint;
import android.os.Build;

/**
 * تنظيف نص الآيات قبل عرضه: بيبدّل الحروف المتشابهة اللي بتيجي بترميز مختلف (زي الياء الفارسية)
 * وبيشيل الحروف اللي الخط مالوش رسمة لها، لأنها بتظهر كدايرة منقطة.
 */
public final class QuranTextFix {

    private QuranTextFix() {
    }

    public static String clean(String s, Paint paint) {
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
            if (paint != null && isBrokenMark(c, paint)) {
                if (c == '\u06DF') {
                    c = '\u06E0'; // الصفر الصغير: بديل سليم في الخط العثماني
                } else {
                    continue;
                }
            }
            if (paint != null && Build.VERSION.SDK_INT >= 23 && isArabicLetterOrMark(c)
                    && !paint.hasGlyph(String.valueOf(c))) {
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /**
     * الخط العثماني بيرسم بعض العلامات (الصفر الصغير ۟ وغيرها) كدايرة كبيرة واخدة مكان حرف كامل.
     * بنكتشفها من عرضها: العلامة الطبيعية عرضها صفر تقريباً.
     */
    private static boolean isBrokenMark(char c, Paint paint) {
        if (c != '\u06DF' && c != '\u06E3' && c != '\u06EB' && c != '\u065F') {
            return false;
        }
        return paint.measureText(String.valueOf(c)) > paint.getTextSize() * 0.5f;
    }

    private static boolean isArabicLetterOrMark(char c) {
        if (c >= '\u0660' && c <= '\u0669') {
            return false; // الأرقام الهندية: الخط الاحتياطي بيعرضها
        }
        return (c >= '\u0600' && c <= '\u06FF') || (c >= '\u0750' && c <= '\u077F')
                || (c >= '\u08A0' && c <= '\u08FF');
    }
}
