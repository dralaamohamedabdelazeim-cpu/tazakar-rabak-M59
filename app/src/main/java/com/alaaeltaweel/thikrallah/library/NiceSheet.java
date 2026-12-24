package com.alaaeltaweel.thikrallah.library;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** نافذة بألوان التطبيق (كحلي ودهبي) للحديث ولفائدة اليوم. */
final class NiceSheet {
    static final int NAVY = 0xFF132038;
    static final int GOLD = 0xFFD4AF37;
    static final int CREAM = 0xFFF3EBD6;
    static final int DIM = 0xFFB9B3A1;

    final Dialog dialog;
    final TextView body;
    private final LinearLayout box;
    private final LinearLayout buttons;
    private final LinearLayout tools;
    private final Context ctx;

    NiceSheet(Context ctx, String title, String subtitle, boolean bottom) {
        this.ctx = ctx;
        dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable bg = shape(NAVY, 24);
        if (bottom) {
            float r = dp(26);
            bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        }
        box.setBackground(bg);

        LinearLayout head = new LinearLayout(ctx);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView t = label(title, 19, GOLD);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(t);
        if (subtitle != null && !subtitle.isEmpty()) titles.addView(label(subtitle, 13, DIM));
        if (!bottom) {
            titles.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setGravity(Gravity.CENTER);
        }
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        tools = new LinearLayout(ctx);
        head.addView(tools);
        box.addView(head);

        View line = new View(ctx);
        line.setBackgroundColor(0x66D4AF37);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.setMargins(0, dp(10), 0, dp(6));
        box.addView(line, lp);

        body = label("", 20, CREAM);
        body.setTextIsSelectable(true);
        body.setPadding(0, dp(6), 0, dp(6));
        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(body);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        buttons = new LinearLayout(ctx);
        buttons.setPadding(0, dp(10), 0, 0);
        box.addView(buttons);
        dialog.setContentView(box);
        this.bottom = bottom;
    }

    private final boolean bottom;

    void addButton(String text, boolean filled, boolean close, Runnable action) {
        TextView b = pill(text, filled);
        b.setOnClickListener(v -> {
            if (close) dialog.dismiss();
            if (action != null) action.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        buttons.addView(b, lp);
    }

    /** زرار صغير في رأس النافذة (تكبير وتصغير الخط). */
    void addTool(String text, Runnable action) {
        TextView b = pill(text, false);
        b.setPadding(dp(12), dp(4), dp(12), dp(4));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(3), 0, dp(3), 0);
        tools.addView(b, lp);
    }

    void show() {
        dialog.show();
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        android.util.DisplayMetrics m = ctx.getResources().getDisplayMetrics();
        WindowManager.LayoutParams p = w.getAttributes();
        p.gravity = bottom ? Gravity.BOTTOM : Gravity.CENTER;
        p.width = bottom ? ViewGroup.LayoutParams.MATCH_PARENT : m.widthPixels - dp(28);
        p.height = (int) (m.heightPixels * (bottom ? 0.82f : 0.70f));
        w.setAttributes(p);
    }

    /** السند بلون أهدى، والكلام اللي بين علامتي التنصيص بالدهبي. */
    static CharSequence styleHadith(String text) {
        SpannableString s = new SpannableString(text);
        // ندور على "النبي" أو "رسول الله" من غير التشكيل
        StringBuilder plain = new StringBuilder();
        int[] map = new int[text.length()];
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670' || c == '\u0640') continue;
            map[plain.length()] = i;
            plain.append(c);
        }
        int a = plain.indexOf("النبي");
        int b = plain.indexOf("رسول الله");
        int at = a < 0 ? b : (b < 0 ? a : Math.min(a, b));
        if (at > 0) s.setSpan(new ForegroundColorSpan(DIM), 0, map[at], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        int open = text.indexOf('"');
        while (open >= 0) {
            int end = text.indexOf('"', open + 1);
            if (end < 0) break;
            s.setSpan(new ForegroundColorSpan(0xFFF0CF6A), open, end + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new StyleSpan(Typeface.BOLD), open, end + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            open = text.indexOf('"', end + 1);
        }
        return s;
    }

    /** خط أ: شهرزاد. */
    static Typeface naskh(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "fonts/scheherazade_new.ttf");
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    private TextView label(String text, float sp, int color) {
        TextView t = new TextView(ctx);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        return t;
    }

    private TextView pill(String text, boolean filled) {
        TextView b = label(text, 15, filled ? NAVY : GOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), dp(10), dp(8), dp(10));
        b.setBackground(shape(filled ? GOLD : NAVY, 16));
        return b;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), GOLD);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
