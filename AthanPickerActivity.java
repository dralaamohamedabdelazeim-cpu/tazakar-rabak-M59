package com.alaaeltaweel.thikrallah.Notification;

import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.alaaeltaweel.thikrallah.R;

import java.util.ArrayList;

/**
 * شاشة اختيار الأذان لصلاة: كارت لكل صوت، فيه دايرة الاختيار وزرار ▶ لمعاينة الصوت.
 * بتكتب نفس إعداد القايمة القديمة (xxx_reminder_type) فمفيش حاجة تانية في التطبيق بتتغير.
 */
public class AthanPickerActivity extends AppCompatActivity {

    public static final String EXTRA_KEY = "pref_key";
    public static final String EXTRA_TITLE = "pref_title";

    private SharedPreferences prefs;
    private String key;
    private String current;
    private MediaPlayer player;
    private String playingValue;

    private final ArrayList<String> values = new ArrayList<>();
    private final ArrayList<RadioButton> radios = new ArrayList<>();
    private final ArrayList<TextView> playButtons = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        key = getIntent().getStringExtra(EXTRA_KEY);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (key == null) {
            finish();
            return;
        }
        current = prefs.getString(key, "9");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(title == null ? "اختيار الأذان" : title);
        }
        setContentView(buildUi(title));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onPause() {
        stopPreview();
        super.onPause();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int color(int res) {
        return ContextCompat.getColor(this, res);
    }

    private View buildUi(String title) {
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, dp(8), 0, dp(24));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView head = new TextView(this);
        head.setText(title == null ? "اختيار الأذان" : title);
        head.setTextColor(color(R.color.text_primary));
        head.setTextSize(20);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setPadding(dp(20), dp(12), dp(20), dp(4));
        root.addView(head);

        String[] names = getResources().getStringArray(R.array.athan_notification_types);
        String[] vals = getResources().getStringArray(R.array.athan_notification_types_values);
        int n = Math.min(names.length, vals.length);
        for (int i = 0; i < n; i++) {
            int v;
            try {
                v = Integer.parseInt(vals[i]);
            } catch (NumberFormatException e) {
                continue;
            }
            if (v == 1) {
                root.addView(section("بدون أذان"));
            } else if (v == 3) {
                root.addView(section("الأذان"));
            } else if (v == 14) {
                root.addView(section("التكبير"));
            }
            root.addView(row(names[i], vals[i]));
        }
        return scroll;
    }

    private TextView section(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color(R.color.brand_teal));
        t.setTextSize(17);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(20), dp(16), dp(20), dp(4));
        return t;
    }

    private View row(String name, final String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_bg);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60));
        lp.setMargins(dp(14), dp(6), dp(14), 0);
        row.setLayoutParams(lp);
        row.setClickable(true);

        RadioButton rb = new RadioButton(this);
        rb.setClickable(false);
        rb.setFocusable(false);
        rb.setChecked(value.equals(current));
        rb.setButtonTintList(ColorStateList.valueOf(color(R.color.brand_gold)));
        row.addView(rb);
        radios.add(rb);
        values.add(value);

        TextView label = new TextView(this);
        label.setText(name);
        label.setTextColor(color(R.color.text_primary));
        label.setTextSize(16);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setPadding(dp(8), 0, dp(8), 0);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView play = new TextView(this);
        play.setGravity(Gravity.CENTER);
        play.setTextSize(15);
        play.setTextColor(color(R.color.brand_gold));
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0x00000000);
        d.setStroke(dp(2), color(R.color.brand_gold));
        play.setBackground(d);
        play.setText("▶");
        if ("1".equals(value)) {
            play.setVisibility(View.GONE); // الاهتزاز مالوش صوت يتسمع
        }
        playButtons.add(play);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(40), dp(40));
        row.addView(play, plp);

        play.setOnClickListener(v -> togglePreview(value));
        row.setOnClickListener(v -> {
            select(value);
            if (!"1".equals(value)) {
                startPreview(value);
            } else {
                stopPreview();
            }
        });
        return row;
    }

    private void select(String value) {
        current = value;
        prefs.edit().putString(key, value).apply();
        for (int i = 0; i < radios.size(); i++) {
            radios.get(i).setChecked(values.get(i).equals(value));
        }
        try {
            new MyAlarmsManager(getApplicationContext()).UpdateAllApplicableAlarms();
        } catch (Exception ignored) {
            // الإعداد اتحفظ، والمنبهات هتتحدث في أول فرصة
        }
    }

    private void togglePreview(String value) {
        if (value.equals(playingValue)) {
            stopPreview();
        } else {
            startPreview(value);
        }
    }

    private void startPreview(String value) {
        stopPreview();
        try {
            AssetFileDescriptor afd = getAssets().openFd("athan/" + value + ".mp3");
            MediaPlayer p = new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            p.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            float vol = Math.max(0.1f, Math.min(1f, prefs.getInt("athan_volume", 100) / 100f));
            p.setVolume(vol, vol);
            p.setOnCompletionListener(mp -> stopPreview());
            p.prepare();
            p.start();
            player = p;
            playingValue = value;
            refreshPlayButtons();
        } catch (Exception e) {
            stopPreview();
        }
    }

    private void stopPreview() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
                // مش شغّال أصلاً
            }
            player.release();
            player = null;
        }
        playingValue = null;
        refreshPlayButtons();
    }

    private void refreshPlayButtons() {
        for (int i = 0; i < playButtons.size(); i++) {
            playButtons.get(i).setText(values.get(i).equals(playingValue) ? "■" : "▶");
        }
    }
}
