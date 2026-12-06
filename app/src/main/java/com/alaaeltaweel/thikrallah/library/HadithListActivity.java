package com.alaaeltaweel.thikrallah.library;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import java.util.ArrayList;

/** أحاديث كتاب معيّن، أو نتائج بحث. الضغط على الحديث يفتحه كامل. */
public class HadithListActivity extends AppCompatActivity {

    private String bookId;
    // حجم نص الحديث (بيتغير من A+ / A- فوق ويتحفظ)
    private float textSp = 20f;
    private SharedPreferences prefs;
    private HadithData data;
    private ArrayList<Integer> indices = new ArrayList<>();
    private TextView statusText;
    private ListView listView;
    private int chapterId = -1;
    private String query;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LibUi.init(this);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        textSp = prefs.getFloat("hadith_text_sp", 20f);
        bookId = getIntent().getStringExtra("book");
        if (bookId == null) {
            bookId = HadithData.BOOK_IDS[0];
        }
        chapterId = getIntent().getIntExtra("chapterId", -1);
        query = getIntent().getStringExtra("query");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(HadithData.bookName(bookId));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(LibUi.PAGE_BG);
        LibUi.rtl(root);

        statusText = LibUi.text(this, "جاري التحميل…", 16, LibUi.GREY);
        int p = LibUi.dp(this, 12);
        statusText.setPadding(p, p * 2, p, p);
        root.addView(statusText);

        listView = new ListView(this);
        listView.setDivider(new ColorDrawable(androidx.core.graphics.ColorUtils.setAlphaComponent(LibUi.GOLD, 0x33)));
        listView.setDividerHeight(1);
        root.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                HadithData d = null;
                ArrayList<Integer> found = new ArrayList<>();
                try {
                    d = HadithData.load(app, bookId);
                    if (query != null) {
                        found = d.search(query);
                    } else {
                        found = d.indicesInChapter(chapterId);
                    }
                } catch (Exception e) {
                    d = null;
                } catch (OutOfMemoryError e) {
                    d = null;
                }
                final HadithData fd = d;
                final ArrayList<Integer> ff = found;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        show(fd, ff);
                    }
                });
            }
        }).start();
    }

    private void show(HadithData d, ArrayList<Integer> found) {
        if (d == null) {
            statusText.setText("تعذّر فتح الكتاب. جرّب تقفل التطبيق وتفتحه تاني.");
            return;
        }
        data = d;
        indices = found;
        if (getSupportActionBar() != null) {
            if (query != null) {
                getSupportActionBar().setTitle("نتائج: " + query);
                String sub = HadithData.bookName(bookId) + " - " + found.size() + " نتيجة";
                if (found.size() >= HadithData.MAX_RESULTS) {
                    sub += " (أول " + HadithData.MAX_RESULTS + ")";
                }
                getSupportActionBar().setSubtitle(sub);
            } else {
                getSupportActionBar().setTitle(d.chapterName(chapterId));
                getSupportActionBar().setSubtitle(HadithData.bookName(bookId));
            }
        }
        if (found.isEmpty()) {
            statusText.setText("مفيش نتائج.");
            return;
        }
        statusText.setVisibility(View.GONE);

        final ArrayList<String> rows = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            int idx = found.get(i);
            String t = d.texts[idx];
            String preview = t.length() > 170 ? t.substring(0, 170) + "…" : t;
            rows.add("حديث رقم " + d.numbers[idx] + "\n" + preview);
        }
        listView.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(LibUi.TEXT);
                tv.setTextSize(textSp * 0.8f);
                tv.setTextDirection(View.TEXT_DIRECTION_RTL);
                int pad = LibUi.dp(getContext(), 12);
                tv.setPadding(pad, pad, pad, pad);
                return tv;
            }
        });
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showHadith(indices.get(position));
            }
        });
    }

    private void showHadith(int idx) {
        final String title = HadithData.bookName(bookId) + " - حديث رقم " + data.numbers[idx];
        final String body = data.texts[idx];

        ScrollView sv = new ScrollView(this);
        TextView tv = LibUi.text(this, body, textSp, LibUi.TEXT);
        tv.setLineSpacing(0f, 1.4f);
        tv.setTextIsSelectable(true);
        int pad = LibUi.dp(this, 16);
        tv.setPadding(pad, pad, pad, pad);
        sv.addView(tv);
        LibUi.rtl(sv);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(sv)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("نسخ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("hadith", body + "\n\n(" + title + ")"));
                            Toast.makeText(HadithListActivity.this, "تم النسخ", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("مشاركة", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        new AlertDialog.Builder(HadithListActivity.this)
                                .setTitle("مشاركة الحديث")
                                .setItems(new String[]{"كنص", "كصورة"}, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int choice) {
                                        if (choice == 1) {
                                            com.alaaeltaweel.thikrallah.cards.CardShare.open(
                                                    HadithListActivity.this, "حديث شريف", body, title);
                                            return;
                                        }
                                        Intent share = new Intent(Intent.ACTION_SEND);
                                        share.setType("text/plain");
                                        share.putExtra(Intent.EXTRA_TEXT, body + "\n\n(" + title + ")");
                                        startActivity(Intent.createChooser(share, "مشاركة الحديث"));
                                    }
                                })
                                .show();
                    }
                })
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "A+").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        menu.add(0, 2, 1, "A-").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        }
        if (id == 1 || id == 2) {
            textSp += (id == 1) ? 2f : -2f;
            if (textSp < 14f) textSp = 14f;
            if (textSp > 40f) textSp = 40f;
            prefs.edit().putFloat("hadith_text_sp", textSp).apply();
            if (listView != null && listView.getAdapter() instanceof BaseAdapter) {
                ((BaseAdapter) listView.getAdapter()).notifyDataSetChanged();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
