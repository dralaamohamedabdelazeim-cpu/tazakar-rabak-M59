package com.alaaeltaweel.thikrallah.library;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Html;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.cards.CardShare;
import com.alaaeltaweel.thikrallah.hisnulmuslim.HisnSource;
import com.alaaeltaweel.thikrallah.hisnulmuslim.database.ExternalDbOpenHelper;

/**
 * دعاء حسب حالتك: بتختار شعورك فتظهر لك الأدعية نفسها (من قاعدة حصن المسلم الموجودة في
 * التطبيق، بنصها وبمصدرها)، ومعاها نسخ ومشاركة كنص أو كصورة.
 */
public class FeelingsActivity extends AppCompatActivity {

    private static final class Feeling {
        final String name;
        final int[] duaIds; // أرقام الأدعية في جدول dua بقاعدة حصن المسلم

        Feeling(String name, int... duaIds) {
            this.name = name;
            this.duaIds = duaIds;
        }
    }

    private static final Feeling[] FEELINGS = {
            new Feeling("حزين أو مهموم", 120, 121, 122, 123, 124, 125),
            new Feeling("قلقان أو خايف", 245, 132, 129, 130),
            new Feeling("عليّ دين أو الأمور واقفة", 136, 137, 139),
            new Feeling("غضبان", 193),
            new Feeling("محتار في قرار", 74),
            new Feeling("تعبان أو مريض", 243, 147, 148),
            new Feeling("أذنبت وعايز أتوب", 248, 250),
            new Feeling("الوسواس بيضايقني", 138, 134, 135),
            new Feeling("فرحان وشاكر", 218, 198),
            new Feeling("مسافر", 207, 206, 216, 217),
            new Feeling("خايف من العين والحسد", 244),
            new Feeling("فقدت حد أو أصابتني مصيبة", 154, 162, 164),
    };

    private Feeling current; // null = شاشة اختيار الشعور

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        showFeelings();
    }

    private LinearLayout newPage(String title) {
        if (getSupportActionBar() != null) getSupportActionBar().setTitle(title);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = LibUi.dp(this, 12);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root);
        setContentView(sv);
        return root;
    }

    private void showFeelings() {
        current = null;
        LinearLayout root = newPage("دعاء حسب حالتك");
        root.addView(LibUi.text(this, "اختر اللي بتحس بيه، وهيظهرلك الدعاء المناسب بنصه ومصدره.", 15, LibUi.GREY));
        for (final Feeling f : FEELINGS) {
            Button b = LibUi.button(this, f.name);
            b.setTextSize(18);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 60));
            lp.topMargin = LibUi.dp(this, 8);
            root.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showDuas(f);
                }
            });
        }
    }

    private void showDuas(Feeling f) {
        current = f;
        LinearLayout root = newPage(f.name);
        SQLiteDatabase db = ExternalDbOpenHelper.getInstance(this).getDb();
        if (db == null) {
            root.addView(LibUi.text(this, "قاعدة الأدعية غير جاهزة، جرّب تاني بعد لحظات.", 16, LibUi.TEXT));
            return;
        }
        for (int id : f.duaIds) {
            Cursor c = null;
            try {
                c = db.rawQuery("SELECT ar_dua, en_reference FROM dua WHERE _id = ?",
                        new String[]{String.valueOf(id)});
                if (c.moveToFirst()) {
                    addDuaCard(root, f.name, Html.fromHtml(c.getString(0)).toString().trim(),
                            HisnSource.arabic(c.getString(1)));
                }
            } finally {
                if (c != null) c.close();
            }
        }
    }

    private void addDuaCard(LinearLayout root, final String feeling, final String text, final String source) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LibUi.rtl(card);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(LibUi.PANEL_BG);
        bg.setCornerRadius(LibUi.dp(this, 10));
        card.setBackground(bg);
        int p = LibUi.dp(this, 14);
        card.setPadding(p, p, p, p);

        card.addView(LibUi.text(this, text, 22, LibUi.TEXT));
        if (!source.isEmpty()) {
            card.addView(LibUi.text(this, source, 14, LibUi.GREY));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row);
        row.addView(smallButton("نسخ", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("dua", fullText(text, source)));
                Toast.makeText(FeelingsActivity.this, "تم النسخ", Toast.LENGTH_SHORT).show();
            }
        }));
        row.addView(smallButton("مشاركة نص", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, fullText(text, source));
                startActivity(Intent.createChooser(share, "مشاركة الدعاء"));
            }
        }));
        row.addView(smallButton("كصورة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CardShare.open(FeelingsActivity.this, feeling, text, source);
            }
        }));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = LibUi.dp(this, 8);
        card.addView(row, rp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = LibUi.dp(this, 10);
        root.addView(card, lp);
    }

    private static String fullText(String text, String source) {
        return source.isEmpty() ? text : text + "\n\n(" + source + ")";
    }

    private Button smallButton(String title, View.OnClickListener l) {
        Button b = LibUi.button(this, title);
        b.setTextSize(14);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LibUi.dp(this, 44), 1f);
        lp.setMargins(LibUi.dp(this, 3), 0, LibUi.dp(this, 3), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    @Override
    public void onBackPressed() {
        if (current != null) {
            showFeelings();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
