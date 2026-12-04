package com.alaaeltaweel.thikrallah.library;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.hisnulmuslim.DuaDetailActivity;

/**
 * دليل الحج والعمرة: ملخص مبسط للخطوات، مع أزرار تفتح أدعية المناسك من حصن المسلم.
 * ملخص عام للتوعية، وللحالات الخاصة والتفاصيل يُرجع لأهل العلم أو لإرشادات الحملة.
 */
public class HajjGuideActivity extends AppCompatActivity {

    private static final String[][] SECTIONS = {
            {"العمرة خطوة بخطوة",
                    "١) الإحرام من الميقات: اغتسل وتنظّف وتطيّب في بدنك قبل الإحرام، وللرجل الإزار والرداء، "
                            + "والمرأة تلبس ما شاءت من الثياب الساترة، وتتجنب النقاب والقفازين. انوِ العمرة وقل: «لبيك اللهم عمرة».\n\n"
                            + "٢) التلبية: «لبيك اللهم لبيك، لبيك لا شريك لك لبيك، إن الحمد والنعمة لك والملك، لا شريك لك»، "
                            + "وكررها إلى أن تبدأ الطواف.\n\n"
                            + "٣) الطواف: سبعة أشواط حول الكعبة، تبدأ من الحجر الأسود وتنتهي عنده، والكعبة عن يسارك. "
                            + "وللرجل الاضطباع، والرَّمَل في الأشواط الثلاثة الأولى. وبين الركن اليماني والحجر الأسود: "
                            + "«ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة وقنا عذاب النار».\n\n"
                            + "٤) صلاة ركعتين بعد الطواف خلف مقام إبراهيم إن تيسّر، وإلا ففي أي مكان من المسجد، ثم الشرب من ماء زمزم.\n\n"
                            + "٥) السعي: سبعة أشواط بين الصفا والمروة، تبدأ بالصفا وتنتهي بالمروة (الذهاب شوط والرجوع شوط).\n\n"
                            + "٦) الحلق أو التقصير: للرجل الحلق أو التقصير والحلق أفضل، وللمرأة تقصير قدر أنملة من شعرها. وبذلك تمت العمرة."},
            {"الحج يوماً بيوم",
                    "يوم التروية (٨ ذو الحجة): الإحرام بالحج (للمتمتع من مكان إقامته في مكة)، والتلبية، "
                            + "ثم التوجه إلى منى والمبيت بها، وصلاة الظهر والعصر والمغرب والعشاء والفجر فيها، "
                            + "تُقصر الرباعية بدون جمع.\n\n"
                            + "يوم عرفة (٩ ذو الحجة): بعد شروق الشمس التوجه إلى عرفة، وجمع الظهر والعصر جمع تقديم مع القصر، "
                            + "والوقوف بعرفة إلى غروب الشمس مع الإكثار من الدعاء والتلبية والتهليل. "
                            + "وبعد الغروب الانصراف إلى مزدلفة.\n\n"
                            + "مزدلفة: جمع المغرب والعشاء جمع تأخير مع قصر العشاء، والمبيت بها، وصلاة الفجر ثم الدعاء عند "
                            + "المشعر الحرام حتى الإسفار، ثم الانصراف إلى منى قبل طلوع الشمس (ويجوز للضعفة بعد منتصف الليل).\n\n"
                            + "يوم النحر (١٠ ذو الحجة): رمي جمرة العقبة بسبع حصيات مع التكبير عند كل حصاة، ثم ذبح الهدي، "
                            + "ثم الحلق أو التقصير، ثم طواف الإفاضة والسعي للمتمتع. والترتيب بين هذه الأعمال "
                            + "فيه سعة بحمد الله.\n\n"
                            + "أيام التشريق (١١ و١٢ و١٣ ذو الحجة): المبيت بمنى، ورمي الجمرات الثلاث كل يوم بعد الزوال "
                            + "(الصغرى ثم الوسطى ثم الكبرى) كل جمرة بسبع حصيات مع التكبير، والدعاء بعد الأولى والثانية. "
                            + "ومن تعجّل في يومين (١١ و١٢) خرج من منى قبل غروب شمس ١٢، ومن تأخر فرمى يوم ١٣ فهو أفضل.\n\n"
                            + "طواف الوداع: عند مغادرة مكة، ويسقط عن الحائض والنفساء."},
            {"محظورات الإحرام",
                    "• قص الشعر أو الأظافر.\n• استعمال الطيب في البدن أو الثياب بعد الإحرام.\n"
                            + "• تغطية الرأس ولبس المخيط للرجل، ولبس النقاب والقفازين للمرأة.\n"
                            + "• قتل الصيد أو التعرض له.\n• عقد النكاح.\n• الجماع ومقدماته.\n"
                            + "• الفسوق والجدال: قال تعالى ﴿فَلَا رَفَثَ وَلَا فُسُوقَ وَلَا جِدَالَ فِي الْحَجِّ﴾."},
            {"نصائح عملية",
                    "• اجعل نيّتك خالصة لله، وتعلّم المناسك قبل السفر من مصدر موثوق.\n"
                            + "• احتفظ بالأوراق والتصاريح معك دائماً.\n• اشرب الماء كثيراً وتجنب التعرض الطويل للشمس.\n"
                            + "• في الزحام ارفق بغيرك ولا تؤذِ أحداً.\n• اكتب أرقام الحملة ومكان السكن في ورقة معك."},
    };

    // أدعية المناسك من حصن المسلم: {رقم الباب، العنوان}
    private static final Object[][] DUAS = {
            {115, "التلبية"},
            {116, "التكبير عند الحجر الأسود"},
            {117, "الدعاء بين الركن اليماني والحجر الأسود"},
            {118, "الدعاء على الصفا والمروة"},
            {119, "دعاء يوم عرفة"},
            {120, "الدعاء عند المشعر الحرام"},
            {121, "التكبير عند رمي الجمار"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("دليل الحج والعمرة");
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

        root.addView(LibUi.text(this,
                "ملخص مبسط للتوعية. للحالات الخاصة والتفاصيل الفقهية ارجع لأهل العلم أو لإرشادات حملتك.", 13, LibUi.GREY));

        for (final String[] sec : SECTIONS) {
            final Button head = LibUi.button(this, sec[0] + "  ▾");
            head.setTextSize(18);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 58));
            hlp.topMargin = LibUi.dp(this, 10);
            root.addView(head, hlp);

            final TextView body = LibUi.text(this, sec[1], 16, LibUi.TEXT);
            body.setLineSpacing(0f, 1.35f);
            body.setTextIsSelectable(true);
            int bp = LibUi.dp(this, 14);
            body.setPadding(bp, bp, bp, bp);
            body.setBackgroundColor(LibUi.PANEL_BG);
            body.setVisibility(View.GONE);
            root.addView(body);

            head.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean show = body.getVisibility() != View.VISIBLE;
                    body.setVisibility(show ? View.VISIBLE : View.GONE);
                    head.setText(sec[0] + (show ? "  ▴" : "  ▾"));
                }
            });
        }

        root.addView(LibUi.sectionTitle(this, "أدعية المناسك (من حصن المسلم)"));
        for (final Object[] d : DUAS) {
            Button b = LibUi.button(this, (String) d[1]);
            b.setTextSize(16);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, LibUi.dp(this, 54));
            lp.topMargin = LibUi.dp(this, 6);
            root.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(HajjGuideActivity.this, DuaDetailActivity.class);
                    intent.putExtra("dua_id", (Integer) d[0]);
                    intent.putExtra("dua_title", (String) d[1]);
                    startActivity(intent);
                }
            });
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
