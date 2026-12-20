package com.alaaeltaweel.thikrallah.library;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * السبحة: قايمة الأذكار. تحت كل ذكر فضله وعدّاد "المجموع" و"اليوم"،
 * والضغط على الذكر بيفتح سبحته.
 */
public class TasbihListActivity extends AppCompatActivity {

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("السبحة");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = LibUi.dp(this, 12);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build(); // نحدّث الأرقام بعد الرجوع من السبحة
    }

    private void build() {
        root.removeAllViews();
        final Context c = this;

        int last = TasbihStore.lastIndex(c);
        if (last >= 0) {
            root.addView(continueCard(last));
        }
        for (int i = 0; i < TasbihStore.NAMES.length; i++) {
            root.addView(dhikrCard(i));
        }
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = LibUi.dp(this, 10);
        return lp;
    }

    private GradientDrawable shape(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(LibUi.dp(this, 18));
        g.setStroke(LibUi.dp(this, 1), stroke);
        return g;
    }

    /** كارت "كمّل" بيفتح آخر ذكر اتسبّح بيه */
    private TextView continueCard(final int i) {
        TextView t = LibUi.text(this, "كمّل: " + TasbihStore.NAMES[i]
                + "   (" + TasbihStore.count(this, i) + " من "
                + (TasbihStore.target(this, i) > 0 ? String.valueOf(TasbihStore.target(this, i)) : "مفتوح") + ")",
                16, android.graphics.Color.parseColor("#1B1405"));
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        int pd = LibUi.dp(this, 14);
        t.setPadding(pd, pd, pd, pd);
        t.setBackground(shape(LibUi.GOLD, LibUi.GOLD));
        t.setOnClickListener(v -> open(i));
        t.setLayoutParams(cardLp());
        return t;
    }

    private LinearLayout dhikrCard(final int i) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pd = LibUi.dp(this, 14);
        card.setPadding(pd, pd, pd, pd);
        card.setBackground(shape(LibUi.PANEL_BG, LibUi.GREY));
        card.setClickable(true);
        card.setOnClickListener(v -> open(i));
        LibUi.rtl(card);

        TextView fadl = LibUi.text(this, TasbihStore.FADL[i], 13, LibUi.GREY);
        fadl.setGravity(Gravity.CENTER);
        card.addView(fadl, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView text = LibUi.text(this, TasbihStore.TEXTS[i], 21, LibUi.TEXT);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = LibUi.dp(this, 10);
        tlp.bottomMargin = LibUi.dp(this, 10);
        card.addView(text, tlp);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(stats);
        stats.addView(stat("المجموع", String.valueOf(TasbihStore.total(this, i))), statLp());
        stats.addView(stat("اليوم", String.valueOf(TasbihStore.today(this, i))), statLp());
        card.addView(stats, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.setLayoutParams(cardLp());
        return card;
    }

    private LinearLayout stat(String label, String value) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        TextView a = LibUi.text(this, label, 13, LibUi.GREY);
        a.setGravity(Gravity.CENTER);
        TextView b = LibUi.text(this, value, 18, LibUi.TEXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        l.addView(a);
        l.addView(b);
        return l;
    }

    private LinearLayout.LayoutParams statLp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private void open(int i) {
        startActivity(new Intent(this, TasbihActivity.class).putExtra(TasbihActivity.EXTRA_IDX, i));
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
