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
		setupEidScreen();
		styleAsCards();
		setupAthanPickers();
	}

	private static final String[] ATHAN_TYPE_KEYS = {
			"fajr_reminder_type", "duhr_reminder_type", "asr_reminder_type",
			"maghrib_reminder_type", "isha_reminder_type"};

	/** اختيار الأذان بيفتح شاشة كروت (دايرة اختيار + ▶ معاينة) بدل القايمة العادية */
	private void setupAthanPickers() {
		Preference adjustTimes = findPreference("prayer_times_adjust");
		if (adjustTimes != null) {
			adjustTimes.setOnPreferenceClickListener(preference -> {
				try {
					startActivity(new Intent(requireContext(),
							com.alaaeltaweel.thikrallah.Notification.PrayerTimesAdjustActivity.class));
				} catch (Exception ignored) {
					// الشاشة مش متاحة
				}
				return true;
			});
		}
		Preference iqamaVol = findPreference("iqama_volume_screen");
		if (iqamaVol != null) {
			iqamaVol.setOnPreferenceClickListener(preference -> {
				try {
					startActivity(new Intent(requireContext(),
							com.alaaeltaweel.thikrallah.Notification.IqamaVolumeActivity.class));
				} catch (Exception ignored) {
					// الشاشة مش متاحة
				}
				return true;
			});
		}
		// فتح شاشة الكروت بيحصل في onDisplayPreferenceDialog (قبل ما القايمة القديمة تظهر)
	}

	/** بعد الرجوع من شاشة الاختيار: نحدّث القيمة المعروضة */
	private void syncAthanPickers() {
		SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(
				requireContext().getApplicationContext());
		for (String k : ATHAN_TYPE_KEYS) {
			Preference p = findPreference(k);
			if (p instanceof ListPreference) {
				String v = sp.getString(k, ((ListPreference) p).getValue());
				if (v != null && !v.equals(((ListPreference) p).getValue())) {
					((ListPreference) p).setValue(v);
				}
				p.setSummary(((ListPreference) p).getEntry());
			}
		}
	}

	/** كل بند في كارت مدوّر وعناوين الأقسام صغيرة، زي تبويب التذكير */
	private void styleAsCards() {
		try {
			styleGroup(getPreferenceScreen());
		} catch (Exception ignored) {
			// لو حصل أي حاجة، الشاشة تفضل بشكلها القديم
		}
	}

	private void styleGroup(PreferenceGroup group) {
		for (int i = 0; i < group.getPreferenceCount(); i++) {
			Preference p = group.getPreference(i);
			p.setIconSpaceReserved(false);
			if (p instanceof PreferenceGroup) {
				if (p instanceof androidx.preference.PreferenceCategory) {
					p.setLayoutResource(R.layout.pref_section_title);
				}
				styleGroup((PreferenceGroup) p);
			} else if (p instanceof com.alaaeltaweel.thikrallah.Utilities.SeekBarPreference) {
				p.setLayoutResource(R.layout.pref_seekbar_card);
			} else {
				p.setLayoutResource(R.layout.pref_row_round);
			}
		}
	}

	/** بند تكبيرات العيد بيفتح شاشته المستقلة */
	private void setupEidScreen() {
		Preference header = findPreference("eid_header");
		if (header == null) return;
		header.setOnPreferenceClickListener(preference -> {
			startActivity(new Intent(requireContext(), com.alaaeltaweel.thikrallah.ramadan.EidActivity.class));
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
	/** شبكة أمان: لو القايمة العادية اتطلبت لأي سبب لبنود الأذان، نفتح شاشة الكروت بدلها */
	@Override
	public void onDisplayPreferenceDialog(Preference preference) {
		String key = preference.getKey();
		for (String k : ATHAN_TYPE_KEYS) {
			if (k.equals(key)) {
				try {
					startActivity(new Intent(requireContext(),
							com.alaaeltaweel.thikrallah.Notification.AthanPickerActivity.class)
							.putExtra(com.alaaeltaweel.thikrallah.Notification.AthanPickerActivity.EXTRA_KEY, k)
							.putExtra(com.alaaeltaweel.thikrallah.Notification.AthanPickerActivity.EXTRA_TITLE,
									String.valueOf(preference.getTitle())));
					return;
				} catch (Exception e) {
					break; // لو فشل، القايمة العادية تفتح
				}
			}
		}
		super.onDisplayPreferenceDialog(preference);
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
        try {
            syncAthanPickers();
        } catch (Exception ignored) {
            // مش مهم لو مفيش شاشة
        }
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
