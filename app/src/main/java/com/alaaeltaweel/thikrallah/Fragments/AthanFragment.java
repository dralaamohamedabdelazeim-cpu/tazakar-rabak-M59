package com.alaaeltaweel.thikrallah.Fragments;


import com.alaaeltaweel.thikrallah.Notification.SunriseReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.util.IslamicCalendar;
import android.icu.util.ULocale;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.TextView;
import net.time4j.*;
import net.time4j.calendar.HijriCalendar;
import net.time4j.format.expert.ChronoFormatter;
import net.time4j.format.expert.PatternType;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.alaaeltaweel.thikrallah.MainActivity;
import com.alaaeltaweel.thikrallah.Models.Prayer;
import com.alaaeltaweel.thikrallah.Notification.MyAlarmsManager;
import com.alaaeltaweel.thikrallah.R;
import com.alaaeltaweel.thikrallah.Utilities.CustomLocation;
import com.alaaeltaweel.thikrallah.Utilities.MainInterface;
import com.alaaeltaweel.thikrallah.Utilities.PrayTime;

import java.util.Calendar;

import android.widget.RadioGroup;

public class AthanFragment extends Fragment implements SharedPreferences.OnSharedPreferenceChangeListener, View.OnClickListener, DialogInterface.OnDismissListener {

    private Prayer[] prayers;

    private MainInterface mCallback;
    private TextView prayer1_time;
    private TextView HijriDate;
    private TextView prayer2_time;
    private TextView prayer3_time;
    private TextView prayer4_time;
    private TextView prayer5_time;
    private TextView sunrise_time;
    private SwitchCompat fajr_switch;
    private SwitchCompat duhr_switch;
    private SwitchCompat asr_switch;
    private SwitchCompat maghrib_switch;
    private SwitchCompat ishaa_switch;
   // ── التنبيه قبل الأذان ──
    private LinearLayout preAthanRow1, preAthanRow2, preAthanRow3, preAthanRow4, preAthanRow5;
    private EditText preAthanMinutes1, preAthanMinutes2, preAthanMinutes3, preAthanMinutes4, preAthanMinutes5;
    private SwitchCompat preAthanCheck1, preAthanCheck2, preAthanCheck3, preAthanCheck4, preAthanCheck5;
    // ── إعلان الصلاة قبل الأذان (لكل صلاة) ──
    private LinearLayout announceRow1, announceRow2, announceRow3, announceRow4, announceRow5;
    private SwitchCompat announceCheck1, announceCheck2, announceCheck3, announceCheck4, announceCheck5;
    private SharedPreferences mPrefs;
    private SharedPreferences.OnSharedPreferenceChangeListener prefListener;
    private CheckBox is_Manual_Location;
    private TextView currentLocation;
   private LinearLayout iqamaRow1, iqamaRow2, iqamaRow3, iqamaRow4, iqamaRow5;
    private EditText iqamaMinutes1, iqamaMinutes2, iqamaMinutes3, iqamaMinutes4, iqamaMinutes5;
    private SwitchCompat iqamaCheck1, iqamaCheck2, iqamaCheck3, iqamaCheck4, iqamaCheck5;
    private RadioGroup iqamaSound1, iqamaSound2, iqamaSound3, iqamaSound4, iqamaSound5;
    // ── العداد التنازلي ──
    private TextView countdownTimerView;
    private CountDownTimer countdownTimer;

    // ── الخط الديجيتال ──
    private Typeface digitalFont;

    public AthanFragment() {
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equalsIgnoreCase("latitude") || key.equalsIgnoreCase("longitude")
                || key.equalsIgnoreCase("isCustomLocation") || key.equalsIgnoreCase("c_latitude")
                || key.equalsIgnoreCase("c_longitude") || key.equalsIgnoreCase("city")) {
            if (this.getView() != null) {
                updateprayerTimes();
                boolean isLocationManual = PreferenceManager.getDefaultSharedPreferences(this.getContext()).getBoolean("isCustomLocation", false);
                is_Manual_Location.setChecked(isLocationManual);
                currentLocation.setText(MainActivity.getCityCountryLocation(this.getContext()));
            }
        }
        if (key.equals("hijri_offset")) {
            HijriDate.setText(getHijriDate());
        }
  new MyAlarmsManager(getContext()).UpdateAllApplicableAlarms();
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        MainActivity.setLocale(context);
        try {
            prefListener = this;
            mCallback = (MainInterface) context;
            mCallback.requestLocationUpdate();
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString()
                    + " must implement MainInterface");
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        MainActivity.setLocale(this.getContext());

        mPrefs = PreferenceManager.getDefaultSharedPreferences(this.getActivity().getApplicationContext());

        ((AppCompatActivity) this.getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        ((AppCompatActivity) this.getActivity()).getSupportActionBar().setDisplayShowHomeEnabled(true);
        this.setHasOptionsMenu(true);

        View view = inflater.inflate(R.layout.athan_fragment, container, false);

        // ── تحميل الخط الديجيتال ──
        try {
            digitalFont = Typeface.createFromAsset(
                    getActivity().getAssets(),
                    "fonts_2/Orbitron-Bold.ttf"
            );
        } catch (Exception e) {
            Log.e("AthanFragment", "Failed to load digital font: " + e.getMessage());
            digitalFont = null;
        }

        HijriDate = view.findViewById(R.id.Hijri_date);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            IslamicCalendar islamic_cal = (IslamicCalendar) IslamicCalendar
                    .getInstance(new ULocale("ar_SA@calendar=islamic"));
            islamic_cal.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC);
            HijriDate.setText(getHijriDate());
        }

        countdownTimerView = view.findViewById(R.id.countdown_timer);

        prayer1_time = view.findViewById(R.id.athan_timing1);
        prayer2_time = view.findViewById(R.id.athan_timing2);
        prayer3_time = view.findViewById(R.id.athan_timing3);
        prayer4_time = view.findViewById(R.id.athan_timing4);
        prayer5_time = view.findViewById(R.id.athan_timing5);
        sunrise_time = view.findViewById(R.id.sunrise_timing1);

        // ── تطبيق الخط + اللون الأحمر المضيء ──
        applyDigitalStyle(prayer1_time);
        applyDigitalStyle(prayer2_time);
        applyDigitalStyle(prayer3_time);
        applyDigitalStyle(prayer4_time);
        applyDigitalStyle(prayer5_time);
        applyDigitalStyle(sunrise_time);
        applyDigitalStyle(countdownTimerView);

        is_Manual_Location = view.findViewById(R.id.is_manual_location);
        currentLocation    = view.findViewById(R.id.current_location);

        boolean isLocationManual = PreferenceManager.getDefaultSharedPreferences(this.getContext()).getBoolean("isCustomLocation", false);
        is_Manual_Location.setChecked(isLocationManual);
        currentLocation.setText(MainActivity.getCityCountryLocation(this.getContext()));

        currentLocation.setOnClickListener(this);
        is_Manual_Location.setOnClickListener(this);


        fajr_switch    = view.findViewById(R.id.switch1);
        duhr_switch    = view.findViewById(R.id.switch2);
        asr_switch     = view.findViewById(R.id.switch3);
        maghrib_switch = view.findViewById(R.id.switch4);
        ishaa_switch   = view.findViewById(R.id.switch5);
        fajr_switch.setChecked(mPrefs.getBoolean("isFajrReminder", true));
        duhr_switch.setChecked(mPrefs.getBoolean("isDuhrReminder", true));
        asr_switch.setChecked(mPrefs.getBoolean("isAsrReminder", true));
        maghrib_switch.setChecked(mPrefs.getBoolean("isMaghribReminder", true));
        ishaa_switch.setChecked(mPrefs.getBoolean("isIshaaReminder", true));
        
// ── ربط views التنبيه قبل الأذان ──
        preAthanRow1 = view.findViewById(R.id.pre_athan_row1);
        preAthanRow2 = view.findViewById(R.id.pre_athan_row2);
        preAthanRow3 = view.findViewById(R.id.pre_athan_row3);
        preAthanRow4 = view.findViewById(R.id.pre_athan_row4);
        preAthanRow5 = view.findViewById(R.id.pre_athan_row5);

        preAthanMinutes1 = view.findViewById(R.id.pre_athan_minutes1);
        preAthanMinutes2 = view.findViewById(R.id.pre_athan_minutes2);
        preAthanMinutes3 = view.findViewById(R.id.pre_athan_minutes3);
        preAthanMinutes4 = view.findViewById(R.id.pre_athan_minutes4);
        preAthanMinutes5 = view.findViewById(R.id.pre_athan_minutes5);

        preAthanCheck1 = view.findViewById(R.id.pre_athan_check1);
        preAthanCheck2 = view.findViewById(R.id.pre_athan_check2);
        preAthanCheck3 = view.findViewById(R.id.pre_athan_check3);
        preAthanCheck4 = view.findViewById(R.id.pre_athan_check4);
        preAthanCheck5 = view.findViewById(R.id.pre_athan_check5);

        // ── تحميل القيم المحفوظة ──
        setupPreAthan(fajr_switch,    preAthanRow1, preAthanCheck1, preAthanMinutes1, "fajr");
        setupPreAthan(duhr_switch,    preAthanRow2, preAthanCheck2, preAthanMinutes2, "dhuhr");
        setupPreAthan(asr_switch,     preAthanRow3, preAthanCheck3, preAthanMinutes3, "asr");
        setupPreAthan(maghrib_switch, preAthanRow4, preAthanCheck4, preAthanMinutes4, "maghrib");
        setupPreAthan(ishaa_switch,   preAthanRow5, preAthanCheck5, preAthanMinutes5, "isha");

        // ── إعلان الصلاة قبل الأذان ──
        announceRow1 = view.findViewById(R.id.announce_row1);
        announceRow2 = view.findViewById(R.id.announce_row2);
        announceRow3 = view.findViewById(R.id.announce_row3);
        announceRow4 = view.findViewById(R.id.announce_row4);
        announceRow5 = view.findViewById(R.id.announce_row5);
        announceCheck1 = view.findViewById(R.id.announce_check1);
        announceCheck2 = view.findViewById(R.id.announce_check2);
        announceCheck3 = view.findViewById(R.id.announce_check3);
        announceCheck4 = view.findViewById(R.id.announce_check4);
        announceCheck5 = view.findViewById(R.id.announce_check5);
        setupAnnounce(fajr_switch,    announceRow1, announceCheck1, "fajr");
        setupAnnounce(duhr_switch,    announceRow2, announceCheck2, "dhuhr");
        setupAnnounce(asr_switch,     announceRow3, announceCheck3, "asr");
        setupAnnounce(maghrib_switch, announceRow4, announceCheck4, "maghrib");
        setupAnnounce(ishaa_switch,   announceRow5, announceCheck5, "isha");
     
        iqamaRow1 = view.findViewById(R.id.iqama_row1);
        iqamaRow2 = view.findViewById(R.id.iqama_row2);
        iqamaRow3 = view.findViewById(R.id.iqama_row3);
        iqamaRow4 = view.findViewById(R.id.iqama_row4);
        iqamaRow5 = view.findViewById(R.id.iqama_row5);
        iqamaMinutes1 = view.findViewById(R.id.iqama_minutes1);
        iqamaMinutes2 = view.findViewById(R.id.iqama_minutes2);
        iqamaMinutes3 = view.findViewById(R.id.iqama_minutes3);
        iqamaMinutes4 = view.findViewById(R.id.iqama_minutes4);
        iqamaMinutes5 = view.findViewById(R.id.iqama_minutes5);
        iqamaCheck1 = view.findViewById(R.id.iqama_check1);
        iqamaCheck2 = view.findViewById(R.id.iqama_check2);
        iqamaCheck3 = view.findViewById(R.id.iqama_check3);
        iqamaCheck4 = view.findViewById(R.id.iqama_check4);
        iqamaCheck5 = view.findViewById(R.id.iqama_check5);
        iqamaSound1 = view.findViewById(R.id.iqama_sound1);
        iqamaSound2 = view.findViewById(R.id.iqama_sound2);
        iqamaSound3 = view.findViewById(R.id.iqama_sound3);
        iqamaSound4 = view.findViewById(R.id.iqama_sound4);
        iqamaSound5 = view.findViewById(R.id.iqama_sound5);
        setupIqama(fajr_switch,    iqamaRow1, iqamaCheck1, iqamaMinutes1, iqamaSound1, "fajr");
        setupIqama(duhr_switch,    iqamaRow2, iqamaCheck2, iqamaMinutes2, iqamaSound2, "dhuhr");
        setupIqama(asr_switch,     iqamaRow3, iqamaCheck3, iqamaMinutes3, iqamaSound3, "asr");
        setupIqama(maghrib_switch, iqamaRow4, iqamaCheck4, iqamaMinutes4, iqamaSound4, "maghrib");
        setupIqama(ishaa_switch,   iqamaRow5, iqamaCheck5, iqamaMinutes5, iqamaSound5, "isha");
       

        fajr_switch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isFajrReminder", isChecked).apply();
            updateAthanAlarms();
        });
        duhr_switch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isDuhrReminder", isChecked).apply();
            updateAthanAlarms();
        });
        asr_switch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isAsrReminder", isChecked).apply();
            updateAthanAlarms();
        });
        maghrib_switch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isMaghribReminder", isChecked).apply();
            updateAthanAlarms();
        });
        ishaa_switch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isIshaaReminder", isChecked).apply();
            updateAthanAlarms();
        });

        PreferenceManager.getDefaultSharedPreferences(this.getContext()).registerOnSharedPreferenceChangeListener(prefListener);
        this.updateprayerTimes();

        setupSunriseSound(view);
        setupPhoneWarning(view);

        // ✅ منطق التابات - إظهار كارد الصلاة المختارة وإخفاء الباقي
        View tabFajr = view.findViewById(R.id.tab_content_fajr);
        View tabSunrise = view.findViewById(R.id.tab_content_sunrise);
        View tabDhuhr = view.findViewById(R.id.tab_content_dhuhr);
        View tabAsr = view.findViewById(R.id.tab_content_asr);
        View tabMaghrib = view.findViewById(R.id.tab_content_maghrib);
        View tabIshaa = view.findViewById(R.id.tab_content_ishaa);

        TextView tabBtnFajr = view.findViewById(R.id.tab_btn_fajr);
        TextView tabBtnSunrise = view.findViewById(R.id.tab_btn_sunrise);
        TextView tabBtnDhuhr = view.findViewById(R.id.tab_btn_dhuhr);
        TextView tabBtnAsr = view.findViewById(R.id.tab_btn_asr);
        TextView tabBtnMaghrib = view.findViewById(R.id.tab_btn_maghrib);
        TextView tabBtnIshaa = view.findViewById(R.id.tab_btn_ishaa);

        View[] allTabContents = {tabFajr, tabSunrise, tabDhuhr, tabAsr, tabMaghrib, tabIshaa};
        TextView[] allTabButtons = {tabBtnFajr, tabBtnSunrise, tabBtnDhuhr, tabBtnAsr, tabBtnMaghrib, tabBtnIshaa};

        pageRootView = view;
        keepPageStill(view);
        hijriDateView = view.findViewById(R.id.Hijri_date);
        tabContentsAll = allTabContents;
        tabButtonsAll = allTabButtons;

        View.OnClickListener tabClickListener = clickedView -> {
            for (int i = 0; i < allTabButtons.length; i++) {
                if (clickedView == allTabButtons[i]) {
                    userPickedTab = true;
                    applyTabs(i);
                    break;
                }
            }
        };

        for (TextView btn : allTabButtons) {
            btn.setOnClickListener(tabClickListener);
        }

        // أول ما الصفحة تفتح: الصلاة اللي عليها الدور تتلوّن وتظهر بإعداداتها
        applyTabs(computeNextTab());

        return view;
    }

    // ── شريط التحذير: يظهر بس لو فيه إذن ناقص ──
    private View phoneWarning;

    private void setupPhoneWarning(View view) {
        phoneWarning = view.findViewById(R.id.phone_warning);
        phoneWarning.setOnTouchListener((v, e) -> {
            if (e.getAction() != android.view.MotionEvent.ACTION_UP) return true;
            // ✕ في الناحية الشمال: يقفل الشريط لحد ما الأذونات تتغير
            if (e.getX() < v.getWidth() * 0.18f) {
                mPrefs.edit().putInt("phoneWarningClosed",
                        com.alaaeltaweel.thikrallah.Utilities.PhoneCheck.missing(v.getContext())).apply();
                v.setVisibility(View.GONE);
            } else {
                startActivity(new android.content.Intent(v.getContext(),
                        com.alaaeltaweel.thikrallah.Utilities.PhoneCheckActivity.class));
            }
            return true;
        });
        updatePhoneWarning();
    }

    private void updatePhoneWarning() {
        if (phoneWarning == null || getContext() == null) return;
        int missing = com.alaaeltaweel.thikrallah.Utilities.PhoneCheck.missing(getContext());
        boolean show = missing != 0 && missing != mPrefs.getInt("phoneWarningClosed", 0);
        phoneWarning.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    // ── صوت الشروق: عصافير 1 / عصافير 2 / صامت ──
    private android.media.MediaPlayer sunrisePreview;

    private void setupSunriseSound(View view) {
        android.widget.RadioGroup group = view.findViewById(R.id.sunrise_sound);
        final int[] ids = {R.id.sunrise_sound_1, R.id.sunrise_sound_2, R.id.sunrise_sound_silent, R.id.sunrise_sound_none};
        int saved = mPrefs.getInt(SunriseReceiver.PREF_SOUND, SunriseReceiver.SOUND_BIRDS_1);
        group.check(ids[Math.max(0, Math.min(saved, 3))]);
        group.setOnCheckedChangeListener((g, checkedId) -> {
            int choice = checkedId == ids[0] ? 0 : (checkedId == ids[1] ? 1 : (checkedId == ids[2] ? 2 : 3));
            mPrefs.edit().putInt(SunriseReceiver.PREF_SOUND, choice).apply();
            // نسمّع المستخدم الصوت اللي اختاره
            stopSunrisePreview();
            if (choice == 0 || choice == 1) {
                sunrisePreview = android.media.MediaPlayer.create(getContext(),
                        choice == 0 ? R.raw.sunrise_birds1 : R.raw.sunrise_birds2);
                if (sunrisePreview != null) sunrisePreview.start();
            }
        });
    }

    private void stopSunrisePreview() {
        if (sunrisePreview != null) {
            sunrisePreview.release();
            sunrisePreview = null;
        }
    }

    // ── خلفية الصفحة حسب الصلاة المختارة: تدرّج + شمس/قمر/نجوم بالكود (من غير صور) ──
    private View pageRootView;
    private TextView hijriDateView;
    private android.graphics.drawable.Drawable currentPageBg;

    // {لون أعلى الصفحة، لون الوسط} لكل صلاة: فجر، ظهر، عصر، مغرب، عشاء
    private static final int[][] PRAYER_BG = {
            {0xFF14214F, 0xFF5B4B8A}, // الفجر: نيلي قبل الشروق يميل للبنفسجي
            {0xFFB4561E, 0xFFF2B560}, // الشروق
            {0xFF1565C0, 0xFF4FA3E0}, // الظهر: سما صافية
            {0xFF9A5B08, 0xFFD9A441}, // العصر: ذهبي
            {0xFF8E2A0C, 0xFF5A2350}, // المغرب: برتقالي محروق يميل للأرجواني
            {0xFF050A1F, 0xFF1B2A55}, // العشاء: ليل غامق
    };

    private static final int[] PHOTO_RES = {R.drawable.prayer_bg_0, R.drawable.prayer_bg_sunrise, R.drawable.prayer_bg_1,
            R.drawable.prayer_bg_2, R.drawable.prayer_bg_3, R.drawable.prayer_bg_4};
    // أي جزء رأسي من كل صورة يبان في الشريط (0 فوق .. 1 تحت)
    private static final float[] PHOTO_FOCUS = {0.60f, 0.40f, 0.88f, 0.38f, 0.10f, 0.65f};
    private static final android.graphics.Bitmap[] PHOTOS = new android.graphics.Bitmap[6];

    private android.graphics.Bitmap loadPhoto(int tab) {
        if (PHOTOS[tab] == null) {
            try {
                PHOTOS[tab] = android.graphics.BitmapFactory.decodeResource(getResources(), PHOTO_RES[tab]);
            } catch (Throwable ignored) {
                // لو فشل التحميل نرجع للرسم بالكود
            }
        }
        return PHOTOS[tab];
    }

    private void applyPageBackground(int tab) {
        if (pageRootView == null || getContext() == null) return;
        int pageBg = androidx.core.content.ContextCompat.getColor(getContext(), R.color.page_background);
        int[] c = PRAYER_BG[Math.max(0, Math.min(tab, PRAYER_BG.length - 1))];
        int t = Math.max(0, Math.min(tab, PRAYER_BG.length - 1));
        android.graphics.drawable.Drawable g = new PrayerSkyDrawable(
                getContext(), t, c[0], c[1], pageBg, loadPhoto(t), PHOTO_FOCUS[t]);
        if (currentPageBg == null) {
            pageRootView.setBackground(g);
        } else {
            android.graphics.drawable.TransitionDrawable td =
                    new android.graphics.drawable.TransitionDrawable(
                            new android.graphics.drawable.Drawable[]{currentPageBg, g});
            pageRootView.setBackground(td);
            td.startTransition(400);
        }
        currentPageBg = g;
        // التاريخ فوق التدرّج الغامق، فلونه أبيض
        if (hijriDateView != null) hijriDateView.setTextColor(0xFFFFFFFF);
        showPhotoThrough(pageRootView);
    }

    // الصفحة تفضل ثابتة: المساحة اللي فوق (للصورة) بتتظبط على قد الشاشة فمفيش حاجة تتزحلق
    private int tallestViewport = 0;
    private int photoSpace = Integer.MAX_VALUE;

    private void keepPageStill(View root) {
        if (!(root instanceof android.widget.ScrollView)) return;
        final android.widget.ScrollView scroll = (android.widget.ScrollView) root;
        if (!(scroll.getChildAt(0) instanceof android.view.ViewGroup)) return;
        final android.view.ViewGroup content = (android.view.ViewGroup) scroll.getChildAt(0);
        View found = null;
        for (int i = 0; i < content.getChildCount(); i++) {
            if (content.getChildAt(i) instanceof android.widget.Space) found = content.getChildAt(i);
        }
        if (found == null) return;
        final View space = found;
        final int largest = space.getLayoutParams().height;
        tallestViewport = 0;
        photoSpace = Integer.MAX_VALUE;
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> v.post(() -> {
            // أكبر ارتفاع للشاشة، علشان ظهور لوحة المفاتيح ما يغيرش المساحة
            tallestViewport = Math.max(tallestViewport, scroll.getHeight());
            if (tallestViewport == 0) return;
            int others = content.getHeight() - space.getHeight();
            int wanted = Math.max(0, Math.min(largest, tallestViewport - others));
            // بتصغر بس ومش بتكبر، علشان التبويبات ما تتنططش لما تنقل بين الصلوات
            photoSpace = Math.min(photoSpace, wanted);
            android.view.ViewGroup.LayoutParams params = space.getLayoutParams();
            if (params.height != photoSpace) {
                params.height = photoSpace;
                space.setLayoutParams(params);
            }
        }));
    }

    // اللوحات نص شفافة، والكلام اللي فوق الصورة مباشرة أبيض بظل خفيف
    private void showPhotoThrough(View v) {
        if (v instanceof androidx.cardview.widget.CardView) {
            androidx.cardview.widget.CardView card = (androidx.cardview.widget.CardView) v;
            int color = androidx.core.content.ContextCompat.getColor(getContext(), R.color.card_white);
            card.setCardElevation(0);
            card.setCardBackgroundColor((color & 0x00FFFFFF) | 0xB3000000);
            return;
        }
        int id = v.getId();
        if (id == R.id.current_location || id == R.id.adjustment_text || id == R.id.is_manual_location) {
            TextView text = (TextView) v;
            text.setTextColor(0xFFFFFFFF);
            text.setShadowLayer(4f, 0f, 1f, 0xCC000000);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) v;
            for (int i = 0; i < group.getChildCount(); i++) showPhotoThrough(group.getChildAt(i));
        }
    }

    // ── التابات: الصلاة المختارة بلون مميز، والصلاة اللي عليها الدور بإطار لو مش مختارة ──
    private View[] tabContentsAll;
    private TextView[] tabButtonsAll;
    private boolean userPickedTab = false;

    private int computeNextTab() {
        if (prayers == null) return 0;
        int[] indices = {0, 2, 3, 5, 6};
        long now = System.currentTimeMillis();
        for (int k = 0; k < indices.length; k++) {
            long t = parseTimeToMillis(prayers[indices[k]].getTime());
            if (t > now) return k == 0 ? 0 : k + 1; // تبويب الشروق رقم 1
        }
        return 0; // بعد العشاء: الفجر بكرة
    }

    private void applyTabs(int selected) {
        if (tabButtonsAll == null || tabContentsAll == null) return;
        applyPageBackground(selected);
        int next = computeNextTab();
        for (int i = 0; i < tabButtonsAll.length; i++) {
            boolean isSelected = (i == selected);
            tabContentsAll[i].setVisibility(isSelected ? View.VISIBLE : View.GONE);
            tabButtonsAll[i].setBackgroundResource(isSelected ? R.drawable.tab_bg_selected
                    : (i == next ? R.drawable.tab_bg_next : R.drawable.tab_bg_unselected));
            tabButtonsAll[i].setTextColor(androidx.core.content.ContextCompat.getColor(
                    tabButtonsAll[i].getContext(),
                    isSelected ? R.color.on_accent : R.color.text_primary));
        }
    }

    // ── تطبيق الخط + اللون الأحمر + الـ Glow ──
    private void applyDigitalStyle(TextView tv) {
        if (tv == null) return;
        if (digitalFont != null) tv.setTypeface(digitalFont);
        tv.setTextColor(Color.RED);
        tv.setShadowLayer(18f, 0f, 0f, Color.RED);
        tv.setBackgroundColor(Color.BLACK);
        tv.setPadding(8, 4, 8, 4);
    }

    private void updateprayerTimes() {
        double latitude  = Double.parseDouble(MainActivity.getLatitude(this.getContext()));
        double longitude = Double.parseDouble(MainActivity.getLongitude(this.getContext()));
        if (latitude == 0.0 && longitude == 0.0) {
            prayer1_time.setText("--:--");
            sunrise_time.setText("--:--");
            prayer2_time.setText("--:--");
            prayer3_time.setText("--:--");
            prayer4_time.setText("--:--");
            prayer5_time.setText("--:--");
            return;
        }
        prayers = getPrayersArray();
        try {
            prayer1_time.setText(prayers[0].getTime());
            sunrise_time.setText(prayers[1].getTime());
            showSunrise(prayers[1].getTime());
            prayer2_time.setText(prayers[2].getTime());
            prayer3_time.setText(prayers[3].getTime());
            prayer4_time.setText(prayers[5].getTime());
            prayer5_time.setText(prayers[6].getTime());
        } catch (NullPointerException e) {
            // ignore
        }

        updateAthanAlarms();
        startCountdown();
        HijriDate.setText(getHijriDate());
    }

    // سطر الشروق الظاهر دايمًا فوق، مهما كان التبويب المختار
    private void showSunrise(String time) {
        if (getView() == null) return;
        TextView line = getView().findViewById(R.id.today_sunrise);
        if (line != null) line.setText(getString(R.string.sunrise) + "  " + time);
    }

    private void updateAthanAlarms() {
        new MyAlarmsManager(this.getActivity().getApplicationContext()).UpdateAllApplicableAlarms();
    }

    // ══════════════════════════════════════════
    // العداد التنازلي
    // ══════════════════════════════════════════

    private void startCountdown() {
        if (prayers == null) return;
        if (countdownTimer != null) countdownTimer.cancel();

        int[] indices = {0, 2, 3, 5, 6};
        long now = System.currentTimeMillis();
        long millisLeft = -1;
        String nextName = "";

        for (int i : indices) {
            long t = parseTimeToMillis(prayers[i].getTime());
            if (t > now) {
                millisLeft = t - now;
                nextName   = prayers[i].getName();
                break;
            }
        }

        if (millisLeft < 0) {
            millisLeft = parseTimeToMillis(prayers[0].getTime()) + 86400000L - now;
            nextName   = prayers[0].getName();
        }

        final String finalName = nextName;
        if (!userPickedTab) applyTabs(computeNextTab());

        countdownTimer = new CountDownTimer(millisLeft, 1000) {
            @Override
            public void onTick(long ms) {
                long h = ms / 3600000;
                long m = (ms % 3600000) / 60000;
                long s = (ms % 60000) / 1000;
                if (countdownTimerView != null) {
                    countdownTimerView.setText(
                            finalName + "  |  " + String.format("%02d:%02d:%02d", h, m, s));
                }
            }
            @Override
            public void onFinish() {
                if (getContext() != null) startCountdown();
            }
        }.start();
    }

    private long parseTimeToMillis(String t) {
        try {
            t = t.trim().toLowerCase();
            boolean pm = t.contains("pm");
            t = t.replace("am", "").replace("pm", "").trim();
            String[] parts = t.split(":");
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim());
            if (pm && h != 12) h += 12;
            if (!pm && h == 12) h = 0;
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, h);
            cal.set(Calendar.MINUTE, m);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            return cal.getTimeInMillis();
        } catch (Exception e) {
            return -1;
        }
    }

    // ══════════════════════════════════════════

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            this.getActivity().onBackPressed();
            return true;
        }
        return false;
    }

    private Prayer[] getPrayersArray() {
        PrayTime prayersObject = PrayTime.instancePrayTime(this.getActivity().getApplicationContext());
        String[] times  = prayersObject.getPrayerTimes(this.getActivity().getApplicationContext());
        String[] names  = prayersObject.getTimeNames();
        Prayer[] prayers = new Prayer[7];
        for (int i = 0; i < 7; i++) {
            prayers[i] = new Prayer(names[i], times[i]);
        }
        return prayers;
    }

    @Override
    public void onPause() {
        stopSunrisePreview();
        if (countdownTimer != null) countdownTimer.cancel();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this.getActivity().getApplicationContext());
        prefs.unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onResume() {
        updatePhoneWarning();
        super.onResume();
        PreferenceManager.getDefaultSharedPreferences(this.getContext()).registerOnSharedPreferenceChangeListener(prefListener);
        this.updateprayerTimes();
        HijriDate.setText(getHijriDate());
        // لو الزرار العام اتغير من الإعدادات، نحدّث مفاتيح الصلوات
        refreshAnnounce(announceCheck1, "fajr");
        refreshAnnounce(announceCheck2, "dhuhr");
        refreshAnnounce(announceCheck3, "asr");
        refreshAnnounce(announceCheck4, "maghrib");
        refreshAnnounce(announceCheck5, "isha");
    }

    private void refreshAnnounce(SwitchCompat check, String key) {
        if (check != null) check.setChecked(mPrefs.getBoolean("announce_" + key, true));
    }

    @Override
    public void onDestroy() {
        if (countdownTimer != null) countdownTimer.cancel();
        super.onDestroy();
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.is_manual_location:
                if (is_Manual_Location.isChecked()) {
                    CustomLocation Customlocation = new CustomLocation(this.getActivity());
                    Customlocation.setCanceledOnTouchOutside(true);
                    Customlocation.setOnDismissListener(this);
                    Customlocation.show();
                } else {
                    PreferenceManager.getDefaultSharedPreferences(this.getContext()).edit().putBoolean("isCustomLocation", false).apply();
                    mCallback.requestLocationUpdate();
                }
                updateprayerTimes();
                updateAthanAlarms();
                break;
            case R.id.current_location:
                boolean isLocationManual = PreferenceManager.getDefaultSharedPreferences(this.getContext()).getBoolean("isCustomLocation", false);
                if (isLocationManual) {
                    CustomLocation Customlocation = new CustomLocation(this.getActivity());
                    Customlocation.setCanceledOnTouchOutside(true);
                    Customlocation.setOnDismissListener(this);
                    Customlocation.show();
                }
                break;
        }
    }

    private String getHijriDate() {
        ChronoFormatter<HijriCalendar> hijriFormat =
                ChronoFormatter.setUp(HijriCalendar.family(), this.getResources().getConfiguration().locale)
                        .addPattern(" dd MMMM yyyy", PatternType.CLDR)
                        .build()
                        .withCalendarVariant(HijriCalendar.VARIANT_UMALQURA);

       int hijriOffset = Integer.parseInt(mPrefs.getString("hijri_offset", "0"));
HijriCalendar today =
        SystemClock.inLocalView().today().transform(
                HijriCalendar.class,
                HijriCalendar.VARIANT_UMALQURA
        );
if (hijriOffset != 0) {
    today = today.plus(hijriOffset, HijriCalendar.Unit.DAYS);
}
        return hijriFormat.format(today);
    }

    @Override
    public void onDismiss(DialogInterface dialogInterface) {
        Log.d("AthanFragment", "onDismiss called.");
        if (this.getContext() != null) {
            boolean isLocationManual = PreferenceManager.getDefaultSharedPreferences(this.getContext()).getBoolean("isCustomLocation", false);
            is_Manual_Location.setChecked(isLocationManual);
        }
    }
    private void setupPreAthan(SwitchCompat prayerSwitch, LinearLayout row,
                                SwitchCompat check, EditText minutes, String key) {
        // تحميل القيم المحفوظة
        boolean reminderOn = mPrefs.getBoolean("isPreAthanReminder_" + key, true);
        String mins = mPrefs.getString("preAthanMinutes_" + key, "15");
        check.setChecked(reminderOn);
        minutes.setText(mins);

        // إظهار/إخفاء الصف حسب حالة السويتش
        row.setVisibility(prayerSwitch.isChecked() ? View.VISIBLE : View.GONE);

        // لما السويتش يتغير
        prayerSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
            row.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        // لما الـ checkbox يتغير
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isPreAthanReminder_" + key, isChecked).apply();
            updateAthanAlarms();
        });

        // لما المستخدم يغير الدقايق
        minutes.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                String val = s.toString().trim();
                // ✅ لو المستخدم كتب حاجة مش رقم صحيح (زي "-" لوحدها وهو بيعدل)، نتجاهلها بهدوء بدل ما نعمل Crash
                try {
                    if (!val.isEmpty() && Integer.parseInt(val) >= 1) {
                        mPrefs.edit().putString("preAthanMinutes_" + key, val).apply();
                        new android.os.Handler().postDelayed(() -> updateAthanAlarms(), 300);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        });
    }
    // ✅ إعلان "حان الآن موعد صلاة ..." قبل الأذان: مفتاح لكل صلاة (الافتراضي مفعّل)
    private void setupAnnounce(SwitchCompat prayerSwitch, LinearLayout row, SwitchCompat check, String key) {
        if (row == null || check == null) return;
        check.setChecked(mPrefs.getBoolean("announce_" + key, true));
        row.setVisibility(prayerSwitch.isChecked() ? View.VISIBLE : View.GONE);
        check.setOnCheckedChangeListener((buttonView, isChecked) ->
                mPrefs.edit().putBoolean("announce_" + key, isChecked).apply());
    }
    private android.media.MediaPlayer iqamaPreviewPlayer;
    private void setupIqama(SwitchCompat prayerSwitch, LinearLayout row,
                             SwitchCompat check, EditText minutes, RadioGroup sound, String key) {
        boolean iqamaOn = mPrefs.getBoolean("isIqamaReminder_" + key, false);
        String mins = mPrefs.getString("iqamaMinutes_" + key, "10");
        int soundChoice = mPrefs.getInt("iqamaSoundChoice_" + key, 1);
        check.setChecked(iqamaOn);
        minutes.setText(mins);
        row.setVisibility(prayerSwitch.isChecked() ? View.VISIBLE : View.GONE);

        // تحديد الـ RadioButton المحفوظ
        int checkedId = sound.getChildAt(soundChoice - 1) != null ?
            sound.getChildAt(soundChoice - 1).getId() : sound.getChildAt(0).getId();
        sound.check(checkedId);

        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            mPrefs.edit().putBoolean("isIqamaReminder_" + key, isChecked).apply();
            updateAthanAlarms();
        });
        minutes.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                String val = s.toString().trim();
                // ✅ نفس الحماية هنا كمان - نتجاهل أي قيمة مش رقم صحيح بدل ما نعمل Crash
                try {
                    if (!val.isEmpty() && Integer.parseInt(val) >= 1) {
                        mPrefs.edit().putString("iqamaMinutes_" + key, val).apply();
                        new android.os.Handler().postDelayed(() -> updateAthanAlarms(), 300);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        });
        sound.setOnCheckedChangeListener((group, checkedIdNew) -> {
            int position = 1;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == checkedIdNew) {
                    position = i + 1;
                    break;
                }
            }
            mPrefs.edit().putInt("iqamaSoundChoice_" + key, position).apply();
            updateAthanAlarms();
            if (iqamaPreviewPlayer != null) {
                iqamaPreviewPlayer.stop();
                iqamaPreviewPlayer.release();
                iqamaPreviewPlayer = null;
            }
            int soundRes;
            switch (position) {
                case 2: soundRes = R.raw.iqama_2; break;
                case 3: soundRes = R.raw.iqama_3; break;
                default: soundRes = R.raw.iqama_1; break;
            }
            // المعاينة بنفس قناة وصوت الإقامة الحقيقية
            android.media.AudioManager am = (android.media.AudioManager)
                    getActivity().getSystemService(android.content.Context.AUDIO_SERVICE);
            iqamaPreviewPlayer = android.media.MediaPlayer.create(getActivity(), soundRes,
                    new android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    am.generateAudioSessionId());
            if (iqamaPreviewPlayer == null) return;
            float previewVolume = Math.max(0f, Math.min(1f, mPrefs.getInt("athan_volume", 100) / 100f));
            iqamaPreviewPlayer.setVolume(previewVolume, previewVolume);
            iqamaPreviewPlayer.setOnCompletionListener(mp -> {
                mp.release();
                iqamaPreviewPlayer = null;
            });
            iqamaPreviewPlayer.start();
        });
    }
}


