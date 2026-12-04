package com.alaaeltaweel.thikrallah.hisnulmuslim;

import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** يحوّل مرجع الحديث الإنجليزي في قاعدة حصن المسلم إلى اسم المصدر بالعربي (مثلاً: رواه البخاري ومسلم) */
public final class HisnSource {
    private static final String[][] NAMES = {
            {"Bukh", "البخاري"}, {"Muslim", "مسلم"}, {"Dâwud", "أبو داود"}, {"Dawud", "أبو داود"},
            {"Tirmidh", "الترمذي"}, {"Mâjah", "ابن ماجه"}, {"Majah", "ابن ماجه"},
            {"Nis", "النسائي"}, {"Nas", "النسائي"}, {"As-Sunn", "ابن السني"},
            {"Aĥmad", "أحمد"}, {"Ahmad", "أحمد"}, {"Hibb", "ابن حبان"}, {"Ĥibb", "ابن حبان"},
            {"Hâkim", "الحاكم"}, {"Ĥâkim", "الحاكم"}, {"Hakim", "الحاكم"}
    };

    private HisnSource() {}

    /** نص عربي مثل "رواه البخاري ومسلم"، أو فاضي لو المصدر غير معروف */
    public static String arabic(String englishRef) {
        if (englishRef == null) return "";
        String ref = englishRef.replace("<br>", " ").trim();
        // نكتفي بأول إسناد قبل "Also see" أو حكم الألباني
        int cut = ref.length();
        for (String marker : new String[]{"Also see", "Al-Albân", "(2)", "Ŝaĥîĥ", "authenticated"}) {
            int i = ref.indexOf(marker);
            if (i > 0 && i < cut) cut = i;
        }
        ref = ref.substring(0, cut);
        List<String> found = new ArrayList<>();
        for (String[] n : NAMES) {
            if (ref.contains(n[0]) && !found.contains(n[1]) && found.size() < 3) found.add(n[1]);
        }
        if (found.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("رواه ");
        for (int i = 0; i < found.size(); i++) {
            if (i > 0) sb.append(i == found.size() - 1 ? " و" : "، ");
            sb.append(found.get(i));
        }
        return sb.toString();
    }

    /** يعرض المصدر بالعربي ويخفي الخانة لو مفيش مصدر معروف */
    public static void bind(TextView view, String englishRef) {
        String ar = arabic(englishRef);
        view.setText(ar);
        view.setVisibility(ar.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
