package com.alaaeltaweel.thikrallah;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.alaaeltaweel.thikrallah.Fragments.PrefsThikrFragment;

/** شاشة مستقلة لقسم واحد من إعدادات التذكير (الفوائد اليومية، أذكار المساء، ...) */
public class SettingsSectionActivity extends AppCompatActivity {
    public static final String EXTRA_SECTION_TITLE = "section_title";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String title = getIntent().getStringExtra(EXTRA_SECTION_TITLE);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title == null ? "" : title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        int bg = androidx.core.content.ContextCompat.getColor(this, R.color.sec_bg);
        com.alaaeltaweel.thikrallah.Utilities.ScreenTheme.apply(this,
                androidx.core.content.ContextCompat.getColor(this, R.color.sec_toolbar), bg);
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(bg);
        container.setId(View.generateViewId());
        setContentView(container);
        if (savedInstanceState == null) {
            PrefsThikrFragment fragment = new PrefsThikrFragment();
            Bundle args = new Bundle();
            args.putString(EXTRA_SECTION_TITLE, title);
            fragment.setArguments(args);
            getSupportFragmentManager().beginTransaction().replace(container.getId(), fragment).commit();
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
