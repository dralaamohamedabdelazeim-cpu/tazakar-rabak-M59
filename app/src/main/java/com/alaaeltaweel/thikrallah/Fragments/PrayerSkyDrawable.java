package com.alaaeltaweel.thikrallah.Fragments;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Random;

/**
 * خلفية صفحة الأذان: تدرّج ألوان + شمس أو قمر ونجوم حسب الصلاة. كله رسم بالكود (من غير صور).
 * tab: 0 فجر، 1 ظهر، 2 عصر، 3 مغرب، 4 عشاء.
 */
class PrayerSkyDrawable extends Drawable {

    private final int tab;
    private final int top, mid, bottom;
    private final float d;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;
    private final Bitmap photo;      // صورة الصلاة (لو موجودة)، وإلا بنرسم السما بالكود
    private final float focusY;     // أي جزء رأسي من الصورة يبان (0 فوق .. 1 تحت)
    private final Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    PrayerSkyDrawable(Context c, int tab, int top, int mid, int bottom, Bitmap photo, float focusY) {
        this.photo = photo;
        this.focusY = focusY;
        this.tab = tab;
        this.top = top;
        this.mid = mid;
        this.bottom = bottom;
        this.d = c.getResources().getDisplayMetrics().density;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        float w = b.width();

        if (photo != null) {
            drawPhoto(canvas, b);
            return;
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                new int[]{top, mid, bottom}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        paint.setAlpha(alpha);
        canvas.drawRect(b, paint);
        paint.setShader(null);

        switch (tab == 0 ? 0 : tab == 1 ? 3 : tab - 1) {
            case 0: // الفجر: هلال متناقص ونجوم قليلة خافتة
                stars(canvas, w, 10, 0.45f);
                crescent(canvas, w * 0.80f, 72 * d, 22 * d, 0xFFF3E9D2, true);
                break;
            case 1: // الظهر: شمس عالية
                sun(canvas, w * 0.80f, 66 * d, 26 * d, 0xFFFFF3B0, 0xFFFFFFFF, true);
                break;
            case 2: // العصر: شمس ذهبية أنزل شوية
                sun(canvas, w * 0.82f, 86 * d, 30 * d, 0xFFFFD27A, 0xFFFFB347, true);
                break;
            case 3: // المغرب: شمس كبيرة قريبة من الأفق
                sun(canvas, w * 0.80f, 112 * d, 36 * d, 0xFFFFB066, 0xFFFF5A2A, false);
                break;
            default: // العشاء: قمر ونجوم كتير
                stars(canvas, w, 30, 1f);
                crescent(canvas, w * 0.80f, 72 * d, 24 * d, 0xFFFFF6D8, false);
                break;
        }
    }

    /** صورة خلفية للصفحة كلها (center-crop) وفوقها تعتيم خفيف. */
    private void drawPhoto(Canvas canvas, Rect b) {
        float w = b.width();
        float bannerH = b.height(); // الصورة مالية الصفحة كلها

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(bottom);
        paint.setAlpha(alpha);
        canvas.drawRect(b, paint);

        float bw = photo.getWidth(), bh = photo.getHeight();
        float destRatio = w / bannerH, srcRatio = bw / bh;
        float srcW, srcH, srcL, srcT;
        if (srcRatio > destRatio) {
            srcH = bh;
            srcW = bh * destRatio;
            srcL = (bw - srcW) / 2f;
            srcT = 0;
        } else {
            srcW = bw;
            srcH = bw / destRatio;
            srcL = 0;
            srcT = (bh - srcH) * focusY;
        }
        photoPaint.setAlpha(alpha);
        canvas.drawBitmap(photo, new Rect((int) srcL, (int) srcT, (int) (srcL + srcW), (int) (srcT + srcH)),
                new RectF(b.left, b.top, b.right, b.top + bannerH), photoPaint);

        // تعتيم خفيف فوق الصورة عشان الكتابة تبان، وتلاشي تدريجي في لون الصفحة تحت
        paint.setShader(new LinearGradient(0, b.top, 0, b.top + bannerH,
                new int[]{0x66000000, 0x11000000, 0x22000000, 0x99000000}, new float[]{0f, 0.30f, 0.70f, 1f}, Shader.TileMode.CLAMP));
        paint.setAlpha(alpha);
        canvas.drawRect(b.left, b.top, b.right, b.top + bannerH, paint);
        paint.setShader(null);
    }

    private void glow(Canvas c, float cx, float cy, float r, int color) {
        int clear = color & 0x00FFFFFF;
        int strong = (color & 0x00FFFFFF) | (0x80 << 24);
        paint.setShader(new RadialGradient(cx, cy, r, new int[]{strong, clear},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        paint.setAlpha(alpha);
        c.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
    }

    private void sun(Canvas c, float cx, float cy, float r, int core, int glowColor, boolean rays) {
        glow(c, cx, cy, r * 3.6f, glowColor);
        if (rays) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(2.2f * d);
            paint.setColor(core);
            paint.setAlpha((int) (alpha * 0.55f));
            for (int i = 0; i < 12; i++) {
                double a = Math.toRadians(i * 30);
                float x1 = cx + (float) Math.cos(a) * r * 1.35f;
                float y1 = cy + (float) Math.sin(a) * r * 1.35f;
                float x2 = cx + (float) Math.cos(a) * r * 1.85f;
                float y2 = cy + (float) Math.sin(a) * r * 1.85f;
                c.drawLine(x1, y1, x2, y2, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setColor(core);
        paint.setAlpha(alpha);
        c.drawCircle(cx, cy, r, paint);
    }

    private void crescent(Canvas c, float cx, float cy, float r, int color, boolean flip) {
        glow(c, cx, cy, r * 3.2f, 0xFFBFD4FF);
        Path moon = new Path();
        moon.addCircle(cx, cy, r, Path.Direction.CW);
        Path cut = new Path();
        float off = (flip ? -1f : 1f) * r * 0.48f;
        cut.addCircle(cx + off, cy - r * 0.12f, r * 0.86f, Path.Direction.CW);
        moon.op(cut, Path.Op.DIFFERENCE);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setAlpha(alpha);
        c.drawPath(moon, paint);
    }

    private void stars(Canvas c, float w, int count, float strength) {
        Random rnd = new Random(7);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        for (int i = 0; i < count; i++) {
            float x = rnd.nextFloat() * w;
            float y = (8 + rnd.nextFloat() * 190) * d;
            float r = (0.7f + rnd.nextFloat() * 1.3f) * d;
            float a = (0.35f + rnd.nextFloat() * 0.65f) * strength;
            paint.setAlpha((int) (alpha * a));
            c.drawCircle(x, y, r, paint);
        }
        paint.setAlpha(alpha);
    }

    @Override
    public void setAlpha(int a) {
        alpha = a;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
