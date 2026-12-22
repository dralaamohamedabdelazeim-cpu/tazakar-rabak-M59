package com.alaaeltaweel.thikrallah.library;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.cards.CardShare;

/** أدعية من القرآن الكريم ومن السنة الصحيحة، كل دعاء بمصدره، مع نسخ ومشاركة كنص أو كصورة. */
public class DuaCollectionActivity extends AppCompatActivity {

    // {الدعاء، المصدر}
    private static final String[][] QURAN = {
            {"﴿رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ﴾", "سورة البقرة: ٢٠١"},
            {"﴿رَبَّنَا لَا تُؤَاخِذْنَا إِنْ نَسِينَا أَوْ أَخْطَأْنَا﴾", "سورة البقرة: ٢٨٦"},
            {"﴿رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ﴾", "سورة آل عمران: ٨"},
            {"﴿رَبِّ اشْرَحْ لِي صَدْرِي * وَيَسِّرْ لِي أَمْرِي﴾", "سورة طه: ٢٥ - ٢٦"},
            {"﴿وَقُلْ رَبِّ زِدْنِي عِلْمًا﴾", "سورة طه: ١١٤"},
            {"﴿رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِنْ ذُرِّيَّتِي رَبَّنَا وَتَقَبَّلْ دُعَاءِ﴾", "سورة إبراهيم: ٤٠"},
            {"﴿رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ﴾", "سورة إبراهيم: ٤١"},
            {"﴿رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا﴾", "سورة الإسراء: ٢٤"},
            {"﴿رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا﴾", "سورة الفرقان: ٧٤"},
            {"﴿رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَى وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَصْلِحْ لِي فِي ذُرِّيَّتِي﴾", "سورة الأحقاف: ١٥"},
            {"﴿لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ﴾", "سورة الأنبياء: ٨٧"},
            {"﴿رَبِّ إِنِّي لِمَا أَنْزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ﴾", "سورة القصص: ٢٤"},
            {"﴿رَبَّنَا ظَلَمْنَا أَنْفُسَنَا وَإِنْ لَمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ﴾", "سورة الأعراف: ٢٣"},
            {"﴿حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ﴾", "سورة التوبة: ١٢٩"},
    };

    private static final String[][] SUNNA = {
            {"«يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ»", "رواه الترمذي"},
            {"«اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى»", "رواه مسلم"},
            {"«اللَّهُمَّ أَصْلِحْ لِي دِينِي الَّذِي هُوَ عِصْمَةُ أَمْرِي، وَأَصْلِحْ لِي دُنْيَايَ الَّتِي فِيهَا مَعَاشِي، وَأَصْلِحْ لِي آخِرَتِي الَّتِي فِيهَا مَعَادِي، وَاجْعَلِ الْحَيَاةَ زِيَادَةً لِي فِي كُلِّ خَيْرٍ، وَاجْعَلِ الْمَوْتَ رَاحَةً لِي مِنْ كُلِّ شَرٍّ»", "رواه مسلم"},
            {"«اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ»", "رواه البخاري"},
            {"«اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ»", "رواه أبو داود والنسائي"},
            {"«اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي»", "رواه الترمذي وابن ماجه"},
            {"«اللَّهُمَّ آتِ نَفْسِي تَقْوَاهَا، وَزَكِّهَا أَنْتَ خَيْرُ مَنْ زَكَّاهَا، أَنْتَ وَلِيُّهَا وَمَوْلَاهَا»", "رواه مسلم"},
            {"«اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عِلْمٍ لَا يَنْفَعُ، وَمِنْ قَلْبٍ لَا يَخْشَعُ، وَمِنْ نَفْسٍ لَا تَشْبَعُ، وَمِنْ دَعْوَةٍ لَا يُسْتَجَابُ لَهَا»", "رواه مسلم"},
            {"«اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ»", "رواه الترمذي"},
            {"«رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ»", "رواه أبو داود والترمذي"},
            {"«اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدِّينِ وَالدُّنْيَا وَالْآخِرَةِ»", "رواه أبو داود وابن ماجه"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("أدعية من القرآن والسنة");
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

        root.addView(LibUi.sectionTitle(this, "أدعية من القرآن الكريم"));
        for (String[] d : QURAN) addDuaCard(root, d[0], d[1]);
        root.addView(LibUi.sectionTitle(this, "أدعية من السنة النبوية"));
        for (String[] d : SUNNA) addDuaCard(root, d[0], d[1]);
    }

    private void addDuaCard(LinearLayout root, final String text, final String source) {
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
        card.addView(LibUi.text(this, source, 14, LibUi.GREY));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LibUi.rtl(row);
        row.addView(smallButton("نسخ", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("dua", fullText(text, source)));
                Toast.makeText(DuaCollectionActivity.this, "تم النسخ", Toast.LENGTH_SHORT).show();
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
                CardShare.open(DuaCollectionActivity.this, "", text, source);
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
        return text + "\n\n(" + source + ")";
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
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
