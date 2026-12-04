package com.alaaeltaweel.thikrallah.library;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.hisnulmuslim.DuaDetailActivity;

/**
 * دعاء حسب حالتك: بتختار شعورك أو موقفك، وبيفتحلك الأدعية المناسبة من حصن المسلم
 * (نفس النصوص الموجودة في التطبيق، من غير أي إضافة).
 */
public class FeelingsActivity extends AppCompatActivity {

    private static final class Group {
        final int id;
        final String title;

        Group(int id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    private static final class Feeling {
        final String name;
        final Group[] groups;

        Feeling(String name, Group... groups) {
            this.name = name;
            this.groups = groups;
        }
    }

    // أرقام المجموعات هي نفسها أرقام أبواب حصن المسلم داخل التطبيق
    private static final Feeling[] FEELINGS = {
            new Feeling("حزين أو مهموم",
                    new Group(34, "دعاء الهم والحزن"), new Group(35, "دعاء الكرب"),
                    new Group(46, "إذا وقع ما لا ترضاه أو غُلبت على أمرك")),
            new Feeling("قلقان أو خايف",
                    new Group(126, "ما يقال عند الفزع"), new Group(39, "إذا خفت قوماً"),
                    new Group(37, "من خاف ظلم السلطان")),
            new Feeling("عليّ دين أو الأمور واقفة",
                    new Group(41, "دعاء قضاء الدين"), new Group(43, "دعاء من استصعب عليه أمر")),
            new Feeling("غضبان",
                    new Group(82, "دعاء الغضب"), new Group(45, "دعاء طرد الشيطان ووساوسه")),
            new Feeling("محتار في قرار",
                    new Group(26, "دعاء صلاة الاستخارة"), new Group(43, "دعاء من استصعب عليه أمر")),
            new Feeling("تعبان أو مريض",
                    new Group(124, "إذا أحسست وجعاً في جسدك"), new Group(49, "الدعاء للمريض في عيادته"),
                    new Group(51, "دعاء المريض الذي يئس من حياته")),
            new Feeling("أذنبت وعايز أتوب",
                    new Group(44, "ما يقول ويفعل من أذنب ذنباً"), new Group(129, "الاستغفار والتوبة")),
            new Feeling("الوسواس بيضايقني",
                    new Group(42, "الوسوسة في الصلاة والقراءة"), new Group(45, "دعاء طرد الشيطان ووساوسه"),
                    new Group(40, "من أصابه شك في الإيمان")),
            new Feeling("فرحان وشاكر",
                    new Group(106, "إذا أتاك أمر يسرّك أو تكرهه"), new Group(122, "عند التعجب والأمر السار"),
                    new Group(87, "الدعاء لمن صنع إليك معروفاً")),
            new Feeling("مسافر",
                    new Group(96, "دعاء السفر"), new Group(95, "دعاء الركوب"),
                    new Group(104, "إذا نزلت منزلاً في سفر"), new Group(105, "ذكر الرجوع من السفر")),
            new Feeling("خايف من العين والحسد",
                    new Group(125, "من خشي أن يصيب شيئاً بعينه")),
            new Feeling("فقدت حد أو أصابتني مصيبة",
                    new Group(53, "دعاء من أصيب بمصيبة"), new Group(57, "دعاء التعزية"),
                    new Group(59, "الدعاء بعد دفن الميت")),
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("دعاء حسب حالتك");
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

        root.addView(LibUi.text(this, "اختر اللي بتحس بيه، وهيظهرلك الأدعية المناسبة من حصن المسلم.", 15, LibUi.GREY));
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
                    open(f);
                }
            });
        }
    }

    private void open(final Feeling f) {
        if (f.groups.length == 1) {
            openGroup(f.groups[0]);
            return;
        }
        String[] titles = new String[f.groups.length];
        for (int i = 0; i < titles.length; i++) {
            titles[i] = f.groups[i].title;
        }
        new AlertDialog.Builder(this)
                .setTitle(f.name)
                .setItems(titles, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openGroup(f.groups[which]);
                    }
                })
                .show();
    }

    private void openGroup(Group g) {
        Intent intent = new Intent(this, DuaDetailActivity.class);
        intent.putExtra("dua_id", g.id);
        intent.putExtra("dua_title", g.title);
        startActivity(intent);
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
