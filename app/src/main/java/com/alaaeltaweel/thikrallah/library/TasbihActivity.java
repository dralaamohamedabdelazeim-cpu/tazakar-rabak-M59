package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;


/**
 * السبحة: عدّاد دائري كبير بهدف لكل ذكر، مع إجمالي اليوم والإجمالي العام.
 * كل البيانات بتتحفظ على الجهاز بس.
 */
public class TasbihActivity extends AppCompatActivity {

    static final String EXTRA_IDX = "dhikr_idx";

    private SharedPreferences prefs;
    private int idx;
    private RingView ring;
    private TextView dhikrText, statsText, targetBtn, resetBtn, vibBtn, volBtn;
    private TextView fadlText;
    private boolean vibrateOn, volumeKeysOn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        prefs = TasbihStore.prefs(this);
        idx = Math.max(0, Math.min(TasbihStore.NAMES.length - 1, getIntent().getIntExtra(EXTRA_IDX, 0)));
        TasbihStore.setLast(this, idx);
        vibrateOn = prefs.getBoolean("vibrate", true);
        volumeKeysOn = prefs.getBoolean("volume_keys", false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(TasbihStore.NAMES[idx]);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = LibUi.dp(this, 14);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // فضل الذكر
        fadlText = LibUi.text(this, TasbihStore.FADL[idx], 14, LibUi.GREY);
        fadlText.setGravity(Gravity.CENTER);
        root.addView(fadlText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // نص الذكر
        dhikrText = LibUi.text(this, "", 22, LibUi.TEXT);
        dhikrText.setGravity(Gravity.CENTER);
        dhikrText.setTypeface(Typeface.DEFAULT_BOLD);
        int pd = LibUi.dp(this, 16);
        dhikrText.setPadding(pd, pd, pd, pd);
        dhikrText.setBackground(shape(LibUi.PANEL_BG, LibUi.GREY, 18, 1));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = LibUi.dp(this, 12);
        root.addView(dhikrText, dlp);

        // الدايرة
        ring = new RingView(this);
        int rs = LibUi.dp(this, 270);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(rs, rs);
        rlp.topMargin = LibUi.dp(this, 16);
        rlp.bottomMargin = LibUi.dp(this, 12);
        root.addView(ring, rlp);

        // الإحصائيات
        statsText = LibUi.text(this, "", 14, LibUi.GREY);
        statsText.setGravity(Gravity.CENTER);
        root.addView(statsText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // الأزرار: صفين
        LinearLayout row1 = actionRow();
        targetBtn = actionButton();
        resetBtn = actionButton();
        row1.addView(targetBtn, actionLp());
        row1.addView(resetBtn, actionLp());
        LinearLayout row2 = actionRow();
        vibBtn = actionButton();
        volBtn = actionButton();
        row2.addView(vibBtn, actionLp());
        row2.addView(volBtn, actionLp());
        root.addView(row1);
        root.addView(row2);

        targetBtn.setOnClickListener(v -> chooseTarget());
        resetBtn.setOnClickListener(v -> confirmReset());
        vibBtn.setOnClickListener(v -> {
            vibrateOn = !vibrateOn;
            prefs.edit().putBoolean("vibrate", vibrateOn).apply();
            refresh();
        });
        volBtn.setOnClickListener(v -> {
            volumeKeysOn = !volumeKeysOn;
            prefs.edit().putBoolean("volume_keys", volumeKeysOn).apply();
            refresh();
        });

        setContentView(sv);
        refresh();
    }

    // ===================== البيانات =====================

    private void tap() {
        int t = TasbihStore.target(this, idx);
        boolean done = TasbihStore.record(this, idx);
        if (done) {
            if (vibrateOn) vibrate(350);
            Toast.makeText(this, "ما شاء الله، أتممت " + t + " ✓", Toast.LENGTH_SHORT).show();
        } else if (vibrateOn) {
            ring.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
        refresh();
    }

    private void vibrate(long ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(ms);
            }
        } catch (Exception ignored) {
            // الاهتزاز مش مهم
        }
    }

    // ===================== الشاشة =====================

    private void refresh() {
        int t = TasbihStore.target(this, idx);
        int c = TasbihStore.count(this, idx);
        ring.set(c, t);
        dhikrText.setText(TasbihStore.TEXTS[idx]);
        targetBtn.setText(t > 0 ? "الهدف: " + t : "الهدف: مفتوح");
        resetBtn.setText("تصفير العدّاد");
        vibBtn.setText(vibrateOn ? "الاهتزاز: يعمل" : "الاهتزاز: متوقف");
        volBtn.setText(volumeKeysOn ? "أزرار الصوت: تعدّ" : "أزرار الصوت: عادية");
        int rounds = TasbihStore.rounds(this, idx);
        statsText.setText("اليوم: " + TasbihStore.today(this, idx)
                + "   •   المجموع: " + TasbihStore.total(this, idx)
                + (rounds > 0 ? "   •   دورات مكتملة: " + rounds : ""));
    }

    private void chooseTarget() {
        final int[] vals = {33, 100, 1000, 0, -1};
        String[] labels = {"33", "100", "1000", "مفتوح (بدون هدف)", "رقم آخر…"};
        new AlertDialog.Builder(this)
                .setTitle("هدف هذا الذكر")
                .setItems(labels, (DialogInterface d, int which) -> {
                    if (vals[which] == -1) {
                        askCustomTarget();
                    } else {
                        setTarget(vals[which]);
                    }
                })
                .show();
    }

    private void askCustomTarget() {
        final EditText et = new EditText(new android.view.ContextThemeWrapper(this, com.alaaeltaweel.thikrallah.R.style.TazakarDialog));
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setHint("مثال: 70");
        int pad = LibUi.dp(this, 20);
        et.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(this)
                .setTitle("اكتب الهدف")
                .setView(et)
                .setPositiveButton("حفظ", (d, w) -> {
                    try {
                        int v = Integer.parseInt(et.getText().toString().trim());
                        if (v > 0 && v <= 100000) setTarget(v);
                    } catch (Exception ignored) {
                        // رقم غلط، نتجاهله
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void setTarget(int t) {
        SharedPreferences.Editor e = prefs.edit();
        e.putInt("target_" + idx, t);
        if (t > 0 && TasbihStore.count(this, idx) >= t) e.putInt("count_" + idx, 0);
        e.apply();
        refresh();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setMessage("تصفير عدّاد هذا الذكر؟")
                .setPositiveButton("تصفير", (d, w) -> {
                    prefs.edit().putInt("count_" + idx, 0).apply();
                    refresh();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ===================== مساعدات الشكل =====================

    private GradientDrawable shape(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(LibUi.dp(this, radiusDp));
        g.setStroke(LibUi.dp(this, strokeDp), stroke);
        return g;
    }

    private LinearLayout actionRow() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(l);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    private TextView actionButton() {
        TextView t = LibUi.text(this, "", 14, LibUi.TEXT);
        t.setGravity(Gravity.CENTER);
        int ph = LibUi.dp(this, 8);
        int pv = LibUi.dp(this, 12);
        t.setPadding(ph, pv, ph, pv);
        t.setBackground(shape(LibUi.PANEL_BG, LibUi.GREY, 14, 1));
        return t;
    }

    private LinearLayout.LayoutParams actionLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(LibUi.dp(this, 4), LibUi.dp(this, 6), LibUi.dp(this, 4), LibUi.dp(this, 2));
        return lp;
    }

    // ===================== أزرار الصوت والرجوع =====================

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (volumeKeysOn && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event.getRepeatCount() == 0) tap();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (volumeKeysOn && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ===================== الدايرة =====================

    /** دايرة كبيرة: العدد في النص وقوس بيتملي لحد الهدف. الضغط عليها = تسبيحة. */
    private class RingView extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private int count, target;

        RingView(Context c) {
            super(c);
            track.setStyle(Paint.Style.STROKE);
            track.setColor(LibUi.GREY);
            track.setAlpha(70);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(LibUi.GOLD);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(LibUi.PANEL_BG);
            num.setColor(LibUi.TEXT);
            num.setTextAlign(Paint.Align.CENTER);
            num.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            num.setTextSize(LibUi.dp(c, 70));
            sub.setColor(LibUi.GREY);
            sub.setTextAlign(Paint.Align.CENTER);
            sub.setTextSize(LibUi.dp(c, 15));
            setClickable(true);
            setContentDescription("اضغط للتسبيح");
        }

        void set(int count, int target) {
            this.count = count;
            this.target = target;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float stroke = LibUi.dp(getContext(), 12);
            float r = Math.min(cx, cy) - stroke;
            track.setStrokeWidth(stroke);
            arc.setStrokeWidth(stroke);
            c.drawCircle(cx, cy, r, track);
            if (target > 0 && count > 0) {
                oval.set(cx - r, cy - r, cx + r, cy + r);
                c.drawArc(oval, -90f, 360f * Math.min(count, target) / target, false, arc);
            }
            c.drawCircle(cx, cy, r - stroke * 1.2f, fill);
            float ty = cy - (num.descent() + num.ascent()) / 2f - LibUi.dp(getContext(), 8);
            c.drawText(String.valueOf(count), cx, ty, num);
            String s = target > 0 ? "من " + target : "اضغط للتسبيح";
            c.drawText(s, cx, cy + r * 0.55f, sub);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
                    return true;
                case MotionEvent.ACTION_UP:
                    animate().scaleX(1f).scaleY(1f).setDuration(90).start();
                    performClick();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animate().scaleX(1f).scaleY(1f).setDuration(90).start();
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }

        @Override
        public boolean performClick() {
            super.performClick();
            tap();
            return true;
        }
    }
}
