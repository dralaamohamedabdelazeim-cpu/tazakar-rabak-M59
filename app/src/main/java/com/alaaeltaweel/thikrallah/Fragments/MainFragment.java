package com.alaaeltaweel.thikrallah.Fragments;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.PreferenceActivity;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.MainInterface;
import com.alaaeltaweel.thikrallah.Utilities.PrayTime;
import com.alaaeltaweel.thikrallah.hisnulmuslim.DuaGroupActivity;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranDataActivity;
import com.alaaeltaweel.thikrallah.PrayerTrackerActivity;
import com.alaaeltaweel.thikrallah.RadioActivity;
import com.alaaeltaweel.thikrallah.library.LibraryActivity;
import com.alaaeltaweel.thikrallah.library.QuranHomeBlock;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.QuranApplication;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.data.QuranInfo;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.database.BookmarksDBAdapter;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.model.translation.ArabicDatabaseUtils;
import com.alaaeltaweel.thikrallah.quran.labs.androidquran.util.QuranFileUtils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import io.reactivex.disposables.Disposable;

public class MainFragment extends Fragment {
    private MainInterface mCallback;
    private Context mContext;
    SharedPreferences mPrefs;
    String TAG = "MainFragment";

    // بلوك القرآن المتغير
    @Inject
    ArabicDatabaseUtils arabicDatabaseUtils;
    @Inject
    QuranFileUtils quranFileUtils;
    @Inject
    BookmarksDBAdapter bookmarksDBAdapter;
    @Inject
    QuranInfo quranInfo;
    private boolean quranInjected = false;
    private Disposable quranHomeDisposable;
    private LinearLayout quranHomeContainer;
    private int quranLaunch = 0;

    // ✅ Views للتاريخ والرمضان
    private TextView textGregorianDate;
    private TextView textHijriDate;
    private TextView textRamadanInfo;
    private TextView textSuhoor;
    private TextView textIftar;
    private TextView textCountdown;
    private TextView textCountdownLabel;
    private TextView textRamadanCaption;
    private LinearLayout layoutSuhoorIftar;
    private TextView textWeather;
    private TextView textWeatherIcon;
    
    // ✅ Handler للعداد التنازلي
    private Handler countdownHandler = new Handler();
    private Runnable countdownRunnable;

    public MainFragment() {
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        Log.d("MainFragment", "onattach called");
        MainActivity.setLocale(context);
        mContext = context;
        try {
            ((QuranApplication) context.getApplicationContext()).getApplicationComponent().inject(this);
            quranInjected = true;
        } catch (Throwable t) {
            quranInjected = false;
            Log.e("MainFragment", "quran home injection failed: " + t.getMessage());
        }
        try {
            mCallback = (MainInterface) mContext;
        } catch (ClassCastException e) {
            throw new ClassCastException(mContext.toString()
                    + " must implement MainInterface");
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        MainActivity.setLocale(this.getContext());
        ((AppCompatActivity) this.getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(false);
        ((AppCompatActivity) this.getActivity()).getSupportActionBar().setDisplayShowHomeEnabled(true);

        View view = inflater.inflate(R.layout.fragment_main, container, false);

        Button button_remind_me_settings = (Button) view.findViewById(R.id.button_settings);
        Button button_morning_thikr = (Button) view.findViewById(R.id.button_morning_thikr);
        Button button_night_thikr = (Button) view.findViewById(R.id.button_night_thikr);
        Button button_my_athkar = (Button) view.findViewById(R.id.button_my_athkar);
        Button button_sadaqa = (Button) view.findViewById(R.id.button_sadaqa);
        Button button_quran = (Button) view.findViewById(R.id.button_quran);
        Button button_hisn_almuslim = (Button) view.findViewById(R.id.hisn_almuslim);
        Button button_athan = (Button) view.findViewById(R.id.button_athan);
        Button button_qibla = (Button) view.findViewById(R.id.button_qibla);
        Button button_prayer_tracker = (Button) view.findViewById(R.id.button_prayer_tracker);
        Button button_cards = (Button) view.findViewById(R.id.button_cards);
        Button button_radio = (Button) view.findViewById(R.id.button_radio);
        Button button_library = (Button) view.findViewById(R.id.button_library);
        Button button_tools = (Button) view.findViewById(R.id.button_tools);
        
        // ✅ Views التاريخ والرمضان
        textGregorianDate  = view.findViewById(R.id.text_gregorian_date);
        textHijriDate      = view.findViewById(R.id.text_hijri_date);
        textRamadanInfo    = view.findViewById(R.id.text_ramadan_info);
        textSuhoor         = view.findViewById(R.id.text_suhoor);
        textIftar          = view.findViewById(R.id.text_iftar);
        textCountdown      = view.findViewById(R.id.text_countdown);
        textCountdownLabel = view.findViewById(R.id.text_countdown_label);
        textRamadanCaption = view.findViewById(R.id.text_ramadan_caption);
        layoutSuhoorIftar  = view.findViewById(R.id.layout_suhoor_iftar);
        textWeather     = view.findViewById(R.id.text_weather);
        textWeatherIcon = view.findViewById(R.id.text_weather_icon);
        mPrefs = PreferenceManager.getDefaultSharedPreferences(this.getActivity());
      if (mPrefs != null) {
    String cachedWeather = mPrefs.getString("cached_weather_text", "");
    String cachedIcon = mPrefs.getString("cached_weather_icon", "🌤️");
    if (!cachedWeather.isEmpty()) {
        textWeather.setText(cachedWeather);
        textWeatherIcon.setText(cachedIcon);
    }
    long lastFetch = mPrefs.getLong("last_weather_fetch", 0);
    if (System.currentTimeMillis() - lastFetch > 60 * 60 * 1000) {
        fetchWeather();
    }
    }
            
    
        // ✅ ابدأ عرض التاريخ والرمضان
        updateDateAndRamadan();
        startCountdown();

        button_athan.setOnClickListener(v -> mCallback.launchFragment(new AthanFragment(), new Bundle(), "AthanFragment"));
        button_qibla.setOnClickListener(v -> mCallback.launchFragment(new QiblaFragment(), new Bundle(), "QiblaFragment"));
        
        button_quran.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(v.getContext(), QuranDataActivity.class);
            startActivityForResult(intent, 0);
        });
        button_sadaqa.setOnClickListener(v -> mCallback.share());
        button_remind_me_settings.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(v.getContext(), PreferenceActivity.class);
            startActivityForResult(intent, 0);
        });
        button_hisn_almuslim.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(v.getContext(), DuaGroupActivity.class);
            startActivityForResult(intent, 0);
        });
        button_morning_thikr.setOnClickListener(v -> {
            Bundle data = new Bundle();
            data.putString("DataType", MainActivity.DATA_TYPE_DAY_THIKR);
            mCallback.launchFragment(new ThikrFragment(), data, "ThikrFragment");
        });
        button_night_thikr.setOnClickListener(v -> {
            Bundle data = new Bundle();
            data.putString("DataType", MainActivity.DATA_TYPE_NIGHT_THIKR);
            mCallback.launchFragment(new ThikrFragment(), data, "ThikrFragment");
        });
        button_my_athkar.setOnClickListener(v -> {
            Bundle data = new Bundle();
            mCallback.launchFragment(new MyAthkarFragment(), data, "MyAthkarFragment");
       });
       button_prayer_tracker.setOnClickListener(v -> {
       Intent intent = new Intent();
       intent.setClass(v.getContext(), PrayerTrackerActivity.class);
       startActivityForResult(intent, 0);
       });
       button_cards.setOnClickListener(v -> {
       try {
           Intent intent = new Intent();
           intent.setClass(v.getContext(), com.alaaeltaweel.thikrallah.cards.GreetingCardsActivity.class);
           startActivity(intent);
       } catch (Throwable e) {
           android.widget.Toast.makeText(v.getContext(),
                   "تعذّر فتح بطاقات التهنئة: " + e.getClass().getSimpleName() + " - " + e.getMessage(),
                   android.widget.Toast.LENGTH_LONG).show();
       }
       });
    button_radio.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(v.getContext(), RadioActivity.class);
            startActivityForResult(intent, 0);
        });
        button_tools.setOnClickListener(v -> startActivity(
                new Intent(v.getContext(), com.alaaeltaweel.thikrallah.library.MuslimToolsActivity.class)));
        button_library.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(v.getContext(), LibraryActivity.class);
            startActivity(intent);
        });
        // ✅ شريط رمضان داخل كارت التاريخ: المدخل الوحيد لشاشة رمضان (الإمساكية + المدفع + المسحراتي + الأصوات)
        // بلوك القرآن: رقم الفتحة بيزيد كل مرة بيتفتح فيها التطبيق، وبيتبدل بيه موضوع القراءة المختارة
        quranHomeContainer = view.findViewById(R.id.quran_home_container);
        try {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(mContext);
            quranLaunch = sp.getInt("quran_home_launch", 0) + 1;
            sp.edit().putInt("quran_home_launch", quranLaunch).apply();
        } catch (Throwable ignored) {
            quranLaunch = 0;
        }
        View ramadanStrip = view.findViewById(R.id.ramadan_strip);
        if (ramadanStrip != null) {
            ramadanStrip.setOnClickListener(v -> {
                Intent intent = new Intent();
                intent.setClass(v.getContext(), com.alaaeltaweel.thikrallah.ramadan.RamadanActivity.class);
                startActivity(intent);
            });
        }
        Log.d(TAG, "requestBatteryExclusion");
        requestBatteryExclusion(mContext);
        return view;
    }
 


    // ===================== التاريخ والرمضان =====================
    private void updateDateAndRamadan() {
        try {
            // التاريخ الميلادي
            SimpleDateFormat gregorianFormat = new SimpleDateFormat("EEEE، d MMMM yyyy", new Locale("ar"));
            String gregorianDate = gregorianFormat.format(new Date());
            textGregorianDate.setText(gregorianDate);

            // التاريخ الهجري (مع تطبيق تعديل المستخدم hijri_offset)
            int hijriOffset = Integer.parseInt(mPrefs.getString("hijri_offset", "0"));
            net.time4j.calendar.HijriCalendar hijriToday =
    net.time4j.SystemClock.inLocalView().today().transform(
        net.time4j.calendar.HijriCalendar.class,
        net.time4j.calendar.HijriCalendar.VARIANT_UMALQURA);
            if (hijriOffset != 0) {
                hijriToday = hijriToday.plus(hijriOffset, net.time4j.calendar.HijriCalendar.Unit.DAYS);
            }
            int hijriDay   = hijriToday.getDayOfMonth();
            int hijriMonth = hijriToday.getMonth().getValue() - 1; // نفس فهرسة hijriMonths[] القديمة (0-11)
            int hijriYear  = hijriToday.getYear();

            String[] hijriMonths = {
                    "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
                    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            };

            textHijriDate.setText(toArabicDigits(hijriDay + " " + hijriMonths[hijriMonth] + " " + hijriYear));
            // أوقات الصلاة من PrayTime
            PrayTime prayersObject = PrayTime.instancePrayTime(mContext);
            String[] times = prayersObject.getPrayerTimes(mContext);
            // times[0]=فجر, times[1]=شروق, times[2]=ظهر, times[3]=عصر, times[4]=مغرب, times[5]=عشاء

            boolean isRamadan = (hijriMonth == 8);

            if (isRamadan) {
                textRamadanInfo.setText(toArabicDigits("🌙 رمضان كريم - اليوم " + hijriDay));
                textRamadanInfo.setVisibility(View.VISIBLE);
                textCountdown.setVisibility(View.VISIBLE);
                textCountdownLabel.setVisibility(View.VISIBLE);
                if (textRamadanCaption != null) textRamadanCaption.setVisibility(View.GONE);
                layoutSuhoorIftar.setVisibility(View.VISIBLE);
                if (times != null && times.length >= 5) {
                    textSuhoor.setText("الإمساك: " + toArabicDigits(times[0]));
                    textIftar.setText("الإفطار: " + toArabicDigits(times[4]));
                }
            } else {
                // كم يوم فاضل على رمضان
                int targetRamadanYear = (hijriMonth >= 8) ? hijriYear + 1 : hijriYear;
net.time4j.calendar.HijriCalendar nextRamadan = net.time4j.calendar.HijriCalendar.of(
        net.time4j.calendar.HijriCalendar.VARIANT_UMALQURA, targetRamadanYear, 9, 1);
long daysToRamadan = net.time4j.calendar.HijriCalendar.Unit.DAYS.between(
        hijriToday, nextRamadan, net.time4j.calendar.HijriCalendar.VARIANT_UMALQURA);
                // خارج رمضان: الفجر والمغرب + سطر صغير تحت شريط رمضان
                textRamadanInfo.setVisibility(View.GONE);
                textCountdown.setVisibility(View.GONE);
                textCountdownLabel.setVisibility(View.GONE);
                layoutSuhoorIftar.setVisibility(View.VISIBLE);
                if (times != null && times.length >= 5) {
                    textSuhoor.setText("الفجر: " + toArabicDigits(times[0]));
                    textIftar.setText("المغرب: " + toArabicDigits(times[4]));
                }
                if (textRamadanCaption != null) {
                    textRamadanCaption.setText(toArabicDigits("باقي " + daysToRamadan + " يوم على أول رمضان"));
                    textRamadanCaption.setVisibility(View.VISIBLE);
                }
            }

        } catch (Exception e) {
            Log.d(TAG, "Error updating date: " + e.getMessage());
        }
    }

    // ===================== العداد التنازلي =====================
    private void startCountdown() {
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                if (getActivity() == null || !isAdded()) return;
                try {
                    net.time4j.calendar.HijriCalendar islamicCalendar = 
    net.time4j.SystemClock.inLocalView().today().transform(
        net.time4j.calendar.HijriCalendar.class,
        net.time4j.calendar.HijriCalendar.VARIANT_UMALQURA);
                    int hijriMonth = islamicCalendar.getMonth().getValue() - 1;
                    boolean isRamadan = (hijriMonth == 8);

                    if (isRamadan) {
                        PrayTime prayersObject = PrayTime.instancePrayTime(mContext);
                        String[] times = prayersObject.getPrayerTimes(mContext);
                        if (times != null && times.length >= 5) {
                            long now = System.currentTimeMillis();
                            long iftarMs  = parseTimeToMs(times[4]);
                            long suhoorMs = parseTimeToMs(times[0]);

                            long diff;
                            String label;
                            if (now < suhoorMs) {
                                diff  = suhoorMs - now;
                                label = "باقي على الإمساك";
                            } else if (now < iftarMs) {
                                diff  = iftarMs - now;
                                label = "باقي على الإفطار";
                            } else {
                                diff  = 0;
                                label = "أفطر على بركة الله 🌙";
                            }

                            if (diff > 0) {
                                long hours   = diff / (1000 * 60 * 60);
                                long minutes = (diff % (1000 * 60 * 60)) / (1000 * 60);
                                long seconds = (diff % (1000 * 60)) / 1000;
                                textCountdown.setText(toArabicDigits(String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)));
                            } else {
                                textCountdown.setText("🌙");
                            }
                            textCountdownLabel.setText(label);
                        }
                    }
                } catch (Exception e) {
                    Log.d(TAG, "Countdown error: " + e.getMessage());
                }
                countdownHandler.postDelayed(this, 1000);
            }
        };
        countdownHandler.post(countdownRunnable);
    }

    /** يحوّل الأرقام الإنجليزية (0-9) لأرقام عربية (٠-٩) للعرض بس */
    private static String toArabicDigits(String input) {
        if (input == null) return null;
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            sb.append(c >= '0' && c <= '9' ? (char) ('\u0660' + (c - '0')) : c);
        }
        return sb.toString();
    }

    private long parseTimeToMs(String timeStr) {
        try {
            String format = timeStr.length() == 8 ? "hh:mm a" : "HH:mm";
            SimpleDateFormat sdf = new SimpleDateFormat(format, Locale.US);
            Date parsed = sdf.parse(timeStr);
            Calendar cal = Calendar.getInstance();
            Calendar parsedCal = Calendar.getInstance();
            parsedCal.setTime(parsed);
            cal.set(Calendar.HOUR_OF_DAY, parsedCal.get(Calendar.HOUR_OF_DAY));
            cal.set(Calendar.MINUTE, parsedCal.get(Calendar.MINUTE));
            cal.set(Calendar.SECOND, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        bindQuranHome();
        updateDateAndRamadan();
        logScreen();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        countdownHandler.removeCallbacksAndMessages(null);
        if (quranHomeDisposable != null) {
            quranHomeDisposable.dispose();
            quranHomeDisposable = null;
        }
    }

    /** بيبني بلوك القرآن (موصى به + آية اليوم + متابعة + قراءة مختارة). لو حصل خطأ بنخفيه ونكمّل. */
    private void bindQuranHome() {
        if (quranHomeContainer == null) {
            return;
        }
        try {
            if (!quranInjected) {
                quranHomeContainer.setVisibility(View.GONE);
                return;
            }
            if (quranHomeDisposable != null) {
                quranHomeDisposable.dispose();
            }
            quranHomeContainer.setVisibility(View.VISIBLE);
            quranHomeDisposable = QuranHomeBlock.bind(mContext, quranHomeContainer,
                    arabicDatabaseUtils, quranFileUtils, bookmarksDBAdapter, quranInfo, quranLaunch);
        } catch (Throwable t) {
            Log.e("MainFragment", "quran home bind failed: " + t.getMessage());
            quranHomeContainer.setVisibility(View.GONE);
        }
    }

    private void logScreen() {
    }

    private void requestBatteryExclusion(Context mContext) {
        if (!mPrefs.getBoolean("isFirstLaunch", true)
                && !mPrefs.getBoolean("permissionsRequested", false)) {
            mPrefs.edit().putBoolean("permissionsRequested", true).apply();
            mCallback.requestOverLayPermission();
            mCallback.requestNotificationPermission();
            mCallback.requestBatteryExclusion();
            mCallback.requestExactAlarmPermission();
            mCallback.requestLocationPermission();
            if (mPrefs.getBoolean("isMediaPermissionNeeded", false)) {
                mCallback.requestMediaOrStoragePermission();
            }
        }
    }
private void fetchWeather() {
        String lat = MainFragment.this.mPrefs.getString("latitude", "0");
        String lon = MainFragment.this.mPrefs.getString("longitude", "0");
        // ✅ لو الموقع لسه ما اتحددش (لسه على القيمة الافتراضية صفر)، منجيبش طقس غلط لنقطة في المحيط
        if ("0".equals(lat) && "0".equals(lon)) {
            Log.d(TAG, "Location not set yet - skipping weather fetch");
            return;
        }
        String url = "https://api.openweathermap.org/data/2.5/weather?lat=" + lat + "&lon=" + lon + "&appid=" + com.alaaeltaweel.thikrallah.BuildConfig.WEATHER_API_KEY + "&units=metric&lang=ar";
        new Thread(() -> {
            try {
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                org.json.JSONObject json = new org.json.JSONObject(sb.toString());
                double temp = json.getJSONObject("main").getDouble("temp");
                String desc = json.getJSONArray("weather").getJSONObject(0).getString("description");
                String icon = getWeatherIcon(json.getJSONArray("weather").getJSONObject(0).getString("main"));
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        textWeather.setText(Math.round(temp) + "°C  " + desc);
                        textWeatherIcon.setText(icon);
                        PreferenceManager.getDefaultSharedPreferences(mContext).edit()
                       .putString("cached_weather_text", Math.round(temp) + "°C  " + desc)
                .putString("cached_weather_icon", icon)
                .putLong("last_weather_fetch", System.currentTimeMillis())
                .apply(); 
                    });
                }
            } catch (Exception e) {
                Log.d(TAG, "Weather error: " + e.getMessage());
            }
        }).start();
    }

    private String getWeatherIcon(String main) {
        switch (main) {
            case "Clear": return "☀️";
            case "Clouds": return "☁️";
            case "Rain": return "🌧️";
            case "Thunderstorm": return "⛈️";
            case "Snow": return "❄️";
            case "Drizzle": return "🌦️";
            case "Mist": case "Fog": case "Haze": return "🌫️";
            default: return "🌤️";
        }
    }
}

