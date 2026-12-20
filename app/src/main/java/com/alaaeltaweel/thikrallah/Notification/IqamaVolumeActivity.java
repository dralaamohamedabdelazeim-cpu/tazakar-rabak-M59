package com.alaaeltaweel.thikrallah.Notification;

import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.alaaeltaweel.thikrallah.R;

/**
 * مستوى صوت الإقامة لكل صلاة لوحدها. بيتحفظ في iqama_volume_<الصلاة>،
 * ولو مفيش قيمة محفوظة الإقامة بتشتغل زي الأول (٧٠٪ من مستوى صوت الأذان).
 */
public class IqamaVolumeActivity extends AppCompatActivity {

    private static final String[] KEYS = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    private static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final long PREVIEW_MS = 4000L;

    private SharedPreferences prefs;
    private MediaPlayer player;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable stopper = this::stopPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("مستوى صوت الإقامة");
        }
        setContentView(buildUi());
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

    private int currentLevel(String key) {
        int saved = prefs.getInt("iqama_volume_" + key, -1);
        if (saved >= 0) return Math.min(100, saved);
        return Math.round(prefs.getInt("athan_volume", 100) * 0.7f);
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, dp(8), 0, dp(24));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView head = new TextView(this);
        head.setText("مستوى صوت الإقامة");
        head.setTextColor(color(R.color.text_primary));
        head.setTextSize(20);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setPadding(dp(20), dp(12), dp(20), dp(2));
        root.addView(head);

        TextView hint = new TextView(this);
        hint.setText("حرّك الشريط وهتسمع الإقامة بالمستوى ده");
        hint.setTextColor(color(R.color.text_secondary));
        hint.setTextSize(13);
        hint.setPadding(dp(20), 0, dp(20), dp(4));
        root.addView(hint);

        for (int i = 0; i < KEYS.length; i++) {
            root.addView(card(KEYS[i], NAMES[i]));
        }
        return scroll;
    }

    private View card(final String key, String name) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card_bg);
        card.setPadding(dp(18), dp(12), dp(18), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(14), dp(8), dp(14), 0);
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(top);

        TextView title = new TextView(this);
        title.setText("إقامة صلاة " + name);
        title.setTextColor(color(R.color.text_primary));
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView value = new TextView(this);
        value.setTextColor(color(R.color.brand_gold));
        value.setTextSize(16);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(value);

        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        int level = currentLevel(key);
        bar.setProgress(level);
        value.setText(level + "٪");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(6);
        card.addView(bar, blp);

        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                value.setText(progress + "٪");
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                stopPreview();
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                int level = Math.max(5, sb.getProgress());
                prefs.edit().putInt("iqama_volume_" + key, level).apply();
                preview(key, level);
            }
        });
        return card;
    }

    private void preview(String key, int level) {
        stopPreview();
        try {
            int choice = prefs.getInt("iqamaSoundChoice_" + key, 1);
            int res = choice == 2 ? R.raw.iqama_2 : choice == 3 ? R.raw.iqama_3 : R.raw.iqama_1;
            MediaPlayer p = new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            AssetFileDescriptor afd = getResources().openRawResourceFd(res);
            p.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            float v = Math.max(0f, Math.min(1f, level / 100f));
            p.setVolume(v, v);
            p.setOnCompletionListener(mp -> stopPreview());
            p.prepare();
            p.start();
            player = p;
            handler.postDelayed(stopper, PREVIEW_MS);
        } catch (Exception e) {
            stopPreview();
        }
    }

    private void stopPreview() {
        handler.removeCallbacks(stopper);
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
                // مش شغّال أصلاً
            }
            player.release();
            player = null;
        }
    }
}
