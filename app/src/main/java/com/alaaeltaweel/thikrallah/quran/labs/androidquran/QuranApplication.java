package com.alaaeltaweel.thikrallah.quran.labs.androidquran;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;

import androidx.annotation.NonNull;

import com.alaaeltaweel.thikrallah.quran.labs.androidquran.component.application.ApplicationComponent;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.component.application.DaggerApplicationComponent;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.module.application.ApplicationModule;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.RecordingLogTree;

import net.time4j.android.ApplicationStarter;

import java.util.Locale;

import timber.log.Timber;

public class QuranApplication extends Application {
  private ApplicationComponent applicationComponent;

  @Override
  public void onCreate() {
    super.onCreate();
    // شاشة تقرير الأخطاء بتشتغل في عملية منفصلة، فمانحمّلش فيها باقي التطبيق
    if (com.alaaeltaweel.thikrallah.Utilities.CrashReporter.isCrashProcess()) return;
    com.alaaeltaweel.thikrallah.Utilities.CrashReporter.install(this);
    try { com.alaaeltaweel.thikrallah.Utilities.ThemeHelper.apply(this); } catch (Exception e) { android.util.Log.e("QuranApplication", "theme apply failed", e); }
    try { Timber.plant(new RecordingLogTree()); } catch (Exception e) { android.util.Log.e("QuranApplication", "timber failed", e); }
    registerActivityLifecycleCallbacks(new com.alaaeltaweel.thikrallah.Fragments.TimeBackground());
    registerActivityLifecycleCallbacks(new com.alaaeltaweel.thikrallah.Utilities.EdgeInsets());
    this.applicationComponent = initializeInjector();
    try { ApplicationStarter.initialize(this, true); } catch (Exception e) { android.util.Log.e("QuranApplication", "time4j init failed", e); }

  }

  protected ApplicationComponent initializeInjector() {
    return DaggerApplicationComponent.builder()
        .applicationModule(new ApplicationModule(this))
        .build();
  }

  public ApplicationComponent getApplicationComponent() {
    return this.applicationComponent;
  }

  public void refreshLocale(@NonNull Context context, boolean force) {
   // final String language = QuranSettings.getInstance(this).isArabicNames() ? "ar" : null;
    final String language = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).getString("language", null);

    final Locale locale;
    if ("ar".equals(language)) {
      locale = new Locale("ar");
    } else if (force) {
      // get the system locale (since we overwrote the default locale)
      locale = Resources.getSystem().getConfiguration().locale;
    } else {
      // nothing to do...
      return;
    }

    updateLocale(context, locale);
    final Context appContext = context.getApplicationContext();
    if (context != appContext) {
      updateLocale(appContext, locale);
    }
  }

  private void updateLocale(@NonNull Context context, @NonNull Locale locale) {
    final Resources resources = context.getResources();
    Configuration config = resources.getConfiguration();
    config.locale = locale;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      config.setLayoutDirection(config.locale);
    }
    resources.updateConfiguration(config, resources.getDisplayMetrics());
  }
}
