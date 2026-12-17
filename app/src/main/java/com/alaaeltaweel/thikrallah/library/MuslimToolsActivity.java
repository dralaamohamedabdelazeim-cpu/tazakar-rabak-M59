package com.alaaeltaweel.thikrallah.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.cards.CardShare;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranDataActivity;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Calendar;

/** قسم "أدعية وعبادات": دعاء حسب الحالة، متابعة الختمة والعبادات، دليل الحج والعمرة، ومشاركة كصورة */
public class MuslimToolsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("أدعية وعبادات");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(LibUi.PAGE_BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = LibUi.dp(this, 12);
        root.setPadding(p, p, p, p);
        LibUi.rtl(root);
        sv.addView(root);
        setContentView(sv);

        addButton(root, "دعاء حسب حالتك", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MuslimToolsActivity.this, FeelingsActivity.class));
            }
        });
        addButton(root, "متابعة الختمة والعبادات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MuslimToolsActivity.this, WorshipTrackerActivity.class));
            }
        });
        addButton(root, "دليل الحج والعمرة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MuslimToolsActivity.this, HajjGuideActivity.class));
            }
        });

        root.addView(LibUi.sectionTitle(this, "من القرآن الكريم"));
        addTopicsButton(root, "القرآن الكريم — الرئيسية", "home");
        addTopicsButton(root, "آية اليوم", "daily");
        addTopicsButton(root, "الأدعية القرآنية", "duas");
        addTopicsButton(root, "حلول من القرآن", "solutions");
        addTopicsButton(root, "الأخلاق في القرآن", "akhlaq");
        addTopicsButton(root, "الخطايا الكبرى", "sins");
        addTopicsButton(root, "قصص الأنبياء في القرآن", "prophets");
        addTopicsButton(root, "قراءة مختارة", "selected");

        root.addView(LibUi.sectionTitle(this, "مشاركة كصورة"));
        addButton(root, "حديث اليوم كصورة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareTodayHadithAsCard();
            }
        });
        addButton(root, "آية كصورة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MuslimToolsActivity.this)
                        .setTitle("مشاركة آية كصورة")
                        .setMessage("افتح المصحف، واضغط على الآية، ثم اختر \"مشاركة كصورة\" من قايمة المشاركة.")
                        .setPositiveButton("فتح المصحف", (d, w) ->
                                startActivity(new Intent(MuslimToolsActivity.this, QuranDataActivity.class)))
                        .setNegativeButton("إغلاق", null)
                        .show();
            }
        });
    }

    private void addTopicsButton(LinearLayout root, String title, final String sectionId) {
        addButton(root, title, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MuslimToolsActivity.this, QuranTopicsActivity.class)
                        .putExtra(QuranTopicsActivity.EXTRA_SECTION, sectionId));
            }
        });
    }

    private void addButton(LinearLayout root, String title, View.OnClickListener l) {
        Button b = LibUi.button(this, title);
        b.setTextSize(18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 60));
        lp.topMargin = LibUi.dp(this, 8);
        root.addView(b, lp);
        b.setOnClickListener(l);
    }

    /** حديث اليوم من مجموعة الأحاديث الموجودة في التطبيق، بنفس ترتيب اليوم (يتغير كل يوم) */
    private void shareTodayHadithAsCard() {
        try {
            InputStream in = getAssets().open("daily_hadith_pool.json");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            JSONArray pool = new JSONArray(out.toString("UTF-8"));
            Calendar c = Calendar.getInstance();
            int index = (c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR)) % pool.length();
            JSONArray item = pool.getJSONArray(index);
            CardShare.open(this, "حديث اليوم", item.getString(0), item.getString(1));
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تحميل الحديث", Toast.LENGTH_SHORT).show();
        }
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
