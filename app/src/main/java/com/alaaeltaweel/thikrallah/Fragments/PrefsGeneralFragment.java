package com.alaaeltaweel.thikrallah.Fragments;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.Notification.MyAlarmsManager;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.TimePreference;

import timber.log.Timber;

public class PrefsGeneralFragment extends PreferenceFragmentCompat implements OnSharedPreferenceChangeListener {
    Context mContext;

    // ✅ نفس قائمة شاشات الشركات الموجودة في MainActivity - نسخة محلية عشان الزرار يشتغل
    // بغض النظر عن نوع الـ Activity المضيفة لشاشة الإعدادات
    public static final Intent[] POWERMANAGER_INTENTS = {
            new Intent().setComponent(new ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            new Intent().setComponent(new ComponentName("com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity")),
            new Intent().setComponent(new ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")),
            new Intent().setComponent(new ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")),
            new Intent().setComponent(new ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            new Intent().setComponent(new ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")),
            new Intent().setComponent(new ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
            new Intent().setComponent(new ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")),
            new Intent().setComponent(new ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")),
            new Intent().setComponent(new ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
            new Intent().setComponent(new ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")),
            new Intent().setComponent(new ComponentName("com.htc.pitroad", "com.htc.pitroad.landingpage.activity.LandingPageActivity")),
            new Intent().setComponent(new ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.MainActivity")),
            new Intent().setComponent(new ComponentName("com.transsion.phonemanager", "com.transsion.phonemanager.ui.activity.PowerSecondActivity")),
            new Intent().setComponent(new ComponentName("com.transsion.phonemanager", "com.itel.autobootmanager.ui.AutoBootMgrActivity")),
            new Intent().setComponent(new ComponentName("com.transsion.phonemanager", "com.transsion.phonemanager.ui.activity.AutoBootManagerActivity"))};

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.preferences_general);
        initSummary(getPreferenceScreen());
        mContext = this.getContext();

        // ✅ زرار "تحسين إعدادات الجهاز" - شغال بنفسه من غير ما يعتمد على نوع الـ Activity المضيفة
        Preference deviceOptimizationPref = findPreference("device_optimization_button");
        if (deviceOptimizationPref != null) {
            deviceOptimizationPref.setOnPreferenceClickListener(preference -> {
                startActivity(new android.content.Intent(requireContext(),
                        com.alaaeltaweel.thikrallah.Utilities.PhoneCheckActivity.class));
                return true;
            });
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        MainActivity.setLocale(context);
    }

    private void updatePrefSummary(Preference pref) {
        // ✅ تفضيل "المظهر" (app_theme_mode) ليه SummaryProvider جاهز (useSimpleSummaryProvider في الـ XML)،
        // ومكتبة androidx.preference بترمي IllegalStateException لو حاولنا نعمل setSummary يدوي عليه.
        // ده كان بيعمل Crash فوري أول ما تتفتح شاشة الإعدادات. نسيب الـ SummaryProvider يشتغل لوحده.
        if (pref == null || pref.getSummaryProvider() != null) {
            return;
        }
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this.getActivity().getApplicationContext());
        if (pref instanceof ListPreference) {
            Timber.tag("prefs").d("pref is instance of listpreference");
            ListPreference listPref = (ListPreference) pref;
            pref.setSummary(listPref.getEntry());
        }
        if (pref instanceof TimePreference) {
            Timber.tag("prefs").d("pref is instance of TimePreference");
            String time = sharedPreferences.getString(pref.getKey(), "00:00");
            String AMPM = "AM";
            int hour = TimePreference.getHour(time);
            if (hour > 12) {
                hour = hour - 12;
                AMPM = "PM";
            }
            if (hour == 0) {
                hour = 12;
            }
            String hourString = "";
            if (hour < 10) {
                hourString = "0" + hour;
            } else {
                hourString = "" + hour;
            }
            int minutes = TimePreference.getMinute(time);
            String minutesString = "";
            if (minutes < 10) {
                minutesString = "0" + minutes;
            } else {
                minutesString = "" + minutes;
            }
            pref.setSummary(hourString + ":" + minutesString + " " + AMPM);
        }
    }

    private void initSummary(PreferenceScreen p) {
        if (p != null) {
            for (int i = 0; i < ((PreferenceGroup) p).getPreferenceCount(); i++) {
                initSummary(((PreferenceGroup) p).getPreference(i));
            }
        } else {
            updatePrefSummary(p);
        }
    }

    private void initSummary(Preference p) {
        if (p instanceof PreferenceGroup) {
            PreferenceGroup pGrp = (PreferenceGroup) p;
            for (int i = 0; i < pGrp.getPreferenceCount(); i++) {
                initSummary(pGrp.getPreference(i));
            }
        } else {
            updatePrefSummary(p);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        getPreferenceManager().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        // ✅ بعض الأجهزة بتنادي الدالة دي أحيانًا بمفتاح فاضي (null) - مثلاً لو كل الإعدادات
        // اتمسحت مرة واحدة - من غير الشرط ده كان بيعمل Crash فوري
        if (key == null) {
            return;
        }
        if (key.equalsIgnoreCase("volume")) {
            return;
        }
        if (key.equals(com.alaaeltaweel.thikrallah.Utilities.ThemeHelper.KEY)) {
            com.alaaeltaweel.thikrallah.Utilities.ThemeHelper.apply(getActivity().getApplicationContext());
            return;
        }
        MyAlarmsManager manager = new MyAlarmsManager(this.getActivity().getApplicationContext());
        manager.UpdateAllApplicableAlarms();
        Preference pref = findPreference(key);
        updatePrefSummary(pref);
        if (key.equalsIgnoreCase("language")) {
            Intent intent = new Intent();
            intent.setClass(this.getActivity(), MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("FromPreferenceActivity", true);
            this.startActivity(intent);
        }
    }
}
