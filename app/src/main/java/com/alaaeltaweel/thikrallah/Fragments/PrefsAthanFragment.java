package com.alaaeltaweel.thikrallah.Fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.Notification.AthanTimerService;
import com.alaaeltaweel.thikrallah.Notification.MyAlarmsManager;
import com.alaaeltaweel.thikrallah.Notification.ThikrService;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.ThikrMediaPlayerService;
import com.alaaeltaweel.thikrallah.Utilities.TimePreference;

import timber.log.Timber;

public class PrefsAthanFragment extends PreferenceFragmentCompat implements OnSharedPreferenceChangeListener {
	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		// Load the preferences from an XML resource
		addPreferencesFromResource(R.xml.preferences_athan);
		initSummary(getPreferenceScreen());
		setupAnnounceAll();
		setupEidTest();
		setupEidCurtain();
	}

	private static final String[] EID_KEYS = {
			"eid_takbeer_enabled", "eid_takbeer_fitr", "eid_takbeer_adha", "eid_takbeer_after_enabled",
			"eid_takbeer_after_minutes", "eid_takbeer_prayer_enabled", "eid_takbeer_prayer_minutes",
			"eid_test_prayer", "eid_test_after"};

	/** ستارة تكبيرات العيد: عنوان واحد بيفتح ويقفل كل الخيارات (مقفولة في الأول) */
	private void setupEidCurtain() {
		final Preference header = findPreference("eid_header");
		if (header == null) return;
		final java.util.List<Preference> rows = new java.util.ArrayList<>();
		for (String key : EID_KEYS) {
			Preference row = findPreference(key);
			if (row != null) {
				row.setVisible(false);
				rows.add(row);
			}
		}
		final boolean[] open = {false};
		header.setOnPreferenceClickListener(preference -> {
			open[0] = !open[0];
			for (Preference row : rows) row.setVisible(open[0]);
			header.setTitle(open[0] ? "تكبيرات العيد  ⌃" : "تكبيرات العيد  ⌄");
			return true;
		});
	}

	/** أزرار تجربة التكبير: بتشغل التكبير فوراً */
	private void setupEidTest() {
		bindEidTest("eid_test_prayer", com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService.KIND_TAKBEER_PRAYER);
		bindEidTest("eid_test_after", com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService.KIND_TAKBEER_AFTER);
	}

	private void bindEidTest(String prefKey, final String kind) {
		Preference test = findPreference(prefKey);
		if (test == null) return;
		test.setOnPreferenceClickListener(preference -> {
			Context context = requireContext().getApplicationContext();
			Intent intent = new Intent(context, com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService.class)
					.putExtra(com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService.EXTRA_KIND, kind)
					.putExtra(com.alaaeltaweel.thikrallah.Notification.PrayerReminderSoundService.EXTRA_PRAYER, "eid");
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				context.startForegroundService(intent);
			} else {
				context.startService(intent);
			}
			return true;
		});
	}

	private static final String[] ANNOUNCE_KEYS = {
			"announce_fajr", "announce_dhuhr", "announce_asr", "announce_maghrib", "announce_isha"};

	/** الزرار العام: بيفتح أو يقفل إعلان كل الصلوات مرة واحدة */
	private void setupAnnounceAll() {
		androidx.preference.CheckBoxPreference all = findPreference("announce_all");
		if (all == null) return;
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(
				requireContext().getApplicationContext());
		boolean allOn = true;
		for (String key : ANNOUNCE_KEYS) allOn &= prefs.getBoolean(key, true);
		all.setChecked(allOn); // متعلّم بس لو الخمس صلوات مفتوحين
		all.setOnPreferenceChangeListener((preference, value) -> {
			SharedPreferences.Editor editor = prefs.edit();
			for (String key : ANNOUNCE_KEYS) editor.putBoolean(key, (Boolean) value);
			editor.apply();
			return true;
		});
	}
	@Override
	public void onAttach(Context context) {
		super.onAttach(context);
		MainActivity.setLocale(context);
	}
	@Override
	public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {

	}

	private void updatePrefSummary(Preference pref) {

		SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this.getActivity().getApplicationContext());
		if (pref instanceof ListPreference) {
			Timber.tag("prefs").d("pref is instance of listpreference");
			ListPreference listPref = (ListPreference) pref;
			pref.setSummary(listPref.getEntry());
		}
		if (pref instanceof TimePreference) {
			Timber.tag("prefs").d("pref is instance of TimePreference");
			String time=sharedPreferences.getString(pref.getKey(), "00:00");
			String AMPM="AM";
			int hour=TimePreference.getHour(time);
			if (hour>12){
				hour=hour-12;
				AMPM="PM";
			}
			if (hour==0){
				hour=12;
			}
			String hourString="";
			if (hour<10){
				hourString="0"+hour;
			}else{
				hourString=""+hour;
			}
			int minutes=TimePreference.getMinute(time);
			String minutesString="";
			if (minutes<10){
				minutesString="0"+minutes;
			}else{
				minutesString=""+minutes;
			}
			pref.setSummary(hourString+":"+minutesString+" "+AMPM);
		}
	}


	private void initSummary(PreferenceScreen p) {
		if (p != null) {
			PreferenceGroup pGrp = (PreferenceGroup) p;
			for (int i = 0; i < pGrp.getPreferenceCount(); i++) {
				initSummary(pGrp.getPreference(i));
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
        logScreen();
    }

    private void logScreen() {
	}

    @Override
    public void onPause() {
        getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences,
                                          String key) {
        MyAlarmsManager manager = new MyAlarmsManager(this.getActivity().getApplicationContext());
		Log.d("MyAlarmsManager","onSharedPreferenceChanged called. Now calling UpdateAllApplicableAlarms");
		manager.UpdateAllApplicableAlarms();
		Preference pref = findPreference(key);
		updatePrefSummary(pref);
		if (key.equalsIgnoreCase("language")){
            Intent intent=new Intent();
            intent.setClass(this.getActivity(), MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            intent.putExtra("FromPreferenceActivity",true);
            this.startActivity(intent);
        }
		if (key.contains("_reminder_type")){//athan type changed
			play_athan(key);
		}
		if (key.equalsIgnoreCase("foreground_athan_timer")){//athan type changed
			boolean isTimer=sharedPreferences.getBoolean("foreground_athan_timer",true);

			if(isTimer){
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
					this.getActivity().startForegroundService(new Intent(this.getActivity(),AthanTimerService.class));
				} else {
					this.getActivity().startService(new Intent(this.getActivity(),AthanTimerService.class));
				}
			}else{
				this.getActivity().startService(new Intent(this.getActivity(),AthanTimerService.class));
			}

			//AthanTimerService.enqueueWork(this.getActivity(), new Intent(this.getActivity(),AthanTimerService.class));
		}
	}
	private void play_athan(String key) {
		Bundle data=new Bundle();
		data.putInt("ACTION", ThikrMediaPlayerService.MEDIA_PLAYER_PLAY);
		data.putBoolean("isUserAction", true);
		switch (key){
			case "fajr_reminder_type":
				data.putString("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_ATHAN1);
				break;
			case "duhr_reminder_type":
				data.putString("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_ATHAN2);
				break;
			case "asr_reminder_type":
				data.putString("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_ATHAN3);
				break;
			case "maghrib_reminder_type":
				data.putString("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_ATHAN4);
				break;
			case "isha_reminder_type":
				data.putString("com.alaaeltaweel.thikrallah.datatype", MainActivity.DATA_TYPE_ATHAN5);
				break;
		}
		data.putInt("ACTION", ThikrMediaPlayerService.MEDIA_PLAYER_PLAY);
		SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this.getActivity().getApplicationContext());
		int file=Integer.parseInt(sharedPreferences.getString(key,"3"));
		data.putInt("FILE", file);
		sendActionToMediaService(data);
	}
	public void sendActionToMediaService(Bundle data){
		if (data!=null){
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				this.getActivity().startForegroundService(new Intent(this.getActivity(), ThikrService.class).putExtras(data));
			} else {
				this.getActivity().startService(new Intent(this.getActivity(), ThikrService.class).putExtras(data));
			}

		}

	}
}
