package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** شاشة بسيطة جدًا (من غير أي موارد أو اعتماد على باقي التطبيق) بتعرض تقرير الكراش وبتسمح بمشاركته. */
public class CrashReportActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final String report = getIntent().getStringExtra(CrashReporter.EXTRA_REPORT) == null
                ? "" : getIntent().getStringExtra(CrashReporter.EXTRA_REPORT);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 48, 32, 32);

        TextView title = new TextView(this);
        title.setText("التطبيق وقف بسبب خطأ. اضغط \"مشاركة التقرير\" وابعته للمطور.");
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        Button share = new Button(this);
        share.setText("مشاركة التقرير");
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, report);
                startActivity(Intent.createChooser(send, "مشاركة التقرير"));
            }
        });
        root.addView(share);

        Button copy = new Button(this);
        copy.setText("نسخ");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("crash", report));
            }
        });
        root.addView(copy);

        Button close = new Button(this);
        close.setText("إغلاق");
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        root.addView(close);

        TextView body = new TextView(this);
        body.setText(report);
        body.setTextSize(11);
        body.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }
}
