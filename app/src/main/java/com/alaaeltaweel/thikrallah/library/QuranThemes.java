package com.alaaeltaweel.thikrallah.library;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * مواضيع "قراءة مختارة" المتغيرة (رقية، رزق، أدعية، أذكار...) + كارت "موصى به الآن" حسب الوقت.
 * كل موضوع عبارة عن مجموعة آيات، وبيتعرض في الشاشة الرئيسية للقرآن.
 */
final class QuranThemes {

    private QuranThemes() {
    }

    /** موضوع قراءة مختارة. */
    static final class Theme {
        final String title;
        final String subtitle;
        final QuranTopicsData.Ref[] refs;

        Theme(String title, String subtitle, QuranTopicsData.Ref... refs) {
            this.title = title;
            this.subtitle = subtitle;
            this.refs = refs;
        }

        QuranTopicsData.Topic asTopic() {
            return new QuranTopicsData.Topic(title, refs);
        }
    }

    /** عنصر في "موصى به الآن". */
    static final class Item {
        final String title;
        final String subtitle;
        final QuranTopicsData.Topic topic;

        Item(String title, String subtitle, QuranTopicsData.Topic topic) {
            this.title = title;
            this.subtitle = subtitle;
            this.topic = topic;
        }
    }

    private static QuranTopicsData.Ref r(String label, int sura, int from, int to) {
        return new QuranTopicsData.Ref(label, sura, from, to);
    }

    /** مواضيع قراءة مختارة. كل يوم موضوع، وزرار "موضوع آخر" بيبدّل. */
    static List<Theme> themes() {
        List<Theme> l = new ArrayList<>();
        l.add(new Theme("آيات الرقية الشرعية",
                "آيات يقرؤها المسلمون في الرقية الشرعية للتحصين وطلب الشفاء بإذن الله.",
                r("سورة الفاتحة", 1, 1, 7),
                r("آية الكرسي", 2, 255, 255),
                r("خواتيم سورة البقرة", 2, 285, 286),
                r("آيات من سورة الأعراف", 7, 117, 122),
                r("آيات من سورة يونس", 10, 81, 82),
                r("آية من سورة طه", 20, 69, 69),
                r("سورة الإخلاص", 112, 1, 4),
                r("سورة الفلق", 113, 1, 5),
                r("سورة الناس", 114, 1, 6)));
        l.add(new Theme("آيات الرزق والتوكل",
                "آيات في الرزق، والتوكل على الله، والسعي في طلبه.",
                r("من يتق الله يجعل له مخرجا", 65, 2, 3),
                r("رزق كل دابة على الله", 11, 6, 6),
                r("وفي السماء رزقكم", 51, 22, 23),
                r("الاستغفار وفتح أبواب الرزق", 71, 10, 12),
                r("فامشوا في مناكبها وكلوا من رزقه", 67, 15, 15),
                r("وكأين من دابة لا تحمل رزقها", 29, 60, 60),
                r("وابتغوا من فضل الله", 62, 10, 10)));
        l.add(new Theme("أذكار الصباح والمساء من القرآن",
                "آيات تُقرأ في أذكار الصباح والمساء.",
                r("آية الكرسي", 2, 255, 255),
                r("سورة الإخلاص", 112, 1, 4),
                r("سورة الفلق", 113, 1, 5),
                r("سورة الناس", 114, 1, 6),
                r("خواتيم سورة البقرة", 2, 285, 286),
                r("آخر سورة الحشر", 59, 22, 24)));
        l.add(new Theme("آيات الطمأنينة والفرج",
                "آيات تُسكّن القلب وتفتح باب الأمل.",
                r("ألا بذكر الله تطمئن القلوب", 13, 28, 28),
                r("إن مع العسر يسرا", 94, 5, 6),
                r("واستعينوا بالصبر والصلاة", 2, 153, 157),
                r("قل لن يصيبنا إلا ما كتب الله لنا", 9, 51, 51),
                r("لا تقنطوا من رحمة الله", 39, 53, 53),
                r("ولا تيأسوا من روح الله", 12, 87, 87)));
        l.add(new Theme("سور مختارة",
                "سور يحرص كثير من المسلمين على قراءتها.",
                r("سورة الملك", 67, 1, 30),
                r("سورة الكهف", 18, 1, 110),
                r("سورة يس", 36, 1, 83),
                r("سورة الجمعة", 62, 1, 11),
                r("سورة الرحمن", 55, 1, 78),
                r("سورة الحشر", 59, 1, 24),
                r("سورة السجدة", 32, 1, 30),
                r("سورة الواقعة", 56, 1, 96)));
        List<QuranTopicsData.Ref> duas = fromSection("duas", 8);
        if (!duas.isEmpty()) {
            l.add(new Theme("أدعية قرآنية", "أدعية جاءت في القرآن الكريم.",
                    duas.toArray(new QuranTopicsData.Ref[0])));
        }
        List<QuranTopicsData.Ref> sel = fromSection("selected", 10);
        if (!sel.isEmpty()) {
            l.add(new Theme("قراءات يكثر الرجوع إليها",
                    "سور وآيات يكثر الرجوع إليها.", sel.toArray(new QuranTopicsData.Ref[0])));
        }
        return l;
    }

    /** أول مرجع من كل موضوع في قسم معيّن، باسم الموضوع كعنوان. */
    private static List<QuranTopicsData.Ref> fromSection(String id, int max) {
        List<QuranTopicsData.Ref> out = new ArrayList<>();
        QuranTopicsData.Section s = QuranTopicsData.byId(id);
        if (s == null) {
            return out;
        }
        for (QuranTopicsData.Topic t : s.topics) {
            if (out.size() >= max) {
                break;
            }
            if (t.refs != null && t.refs.length > 0) {
                QuranTopicsData.Ref f = t.refs[0];
                out.add(new QuranTopicsData.Ref(t.title, f.sura, f.from, f.to));
            }
        }
        return out;
    }

    /**
     * ترتيب الدوران بين المواضيع: كل مرة بنفتح التطبيق بنمشي خطوة. لو فيه توصية أذكار دلوقتي
     * بنستبعد موضوع الأذكار عشان ما يتكررش.
     */
    static List<Integer> rotationIndexes(boolean hasRecommendation) {
        List<Theme> l = themes();
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            if (hasRecommendation && l.get(i).title.startsWith("أذكار")) {
                continue;
            }
            // دول نفس قسمي "الأدعية القرآنية" و"سور وآيات مختارة" فمش هنكررهم في الكاروسيل
            if (l.get(i).title.equals("أدعية قرآنية") || l.get(i).title.startsWith("قراءات يكثر")) {
                continue;
            }
            idx.add(i);
        }
        return idx;
    }

    /** موضوع النهارده (بيتغير كل يوم) مع إزاحة بسيطة لزرار "موضوع آخر". */
    static Theme themeOfToday(int offset) {
        List<Theme> l = themes();
        Calendar c = Calendar.getInstance();
        int day = c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR);
        int idx = ((day + offset) % l.size() + l.size()) % l.size();
        return l.get(idx);
    }

    /** عنوان قسم "موصى به الآن" حسب الوقت، أو null لو مفيش توصية. */
    static String recommendationHeading() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h >= 19 || h < 4) {
            return "موصى به الليلة";
        } else if (h >= 15) {
            return "موصى به هذا المساء";
        } else if (h >= 4 && h < 11) {
            return "موصى به هذا الصباح";
        }
        return null;
    }

    /** العناصر الموصى بها حسب الساعة: ليل (٧م-٤ص)، مساء (٣-٧م)، صباح (٤-١١ص). */
    static List<Item> recommendedNow() {
        List<Item> items = new ArrayList<>();
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h >= 19 || h < 4) {
            items.add(new Item("حماية وسلام الليل",
                    "اختم يومك بآيات الحماية والسكينة (المعوذات).",
                    new QuranTopicsData.Topic("حماية وسلام الليل",
                            r("آية الكرسي", 2, 255, 255),
                            r("خواتيم سورة البقرة", 2, 285, 286),
                            r("سورة الإخلاص", 112, 1, 4),
                            r("سورة الفلق", 113, 1, 5),
                            r("سورة الناس", 114, 1, 6))));
            items.add(new Item("سورة الملك",
                    "تلاوة قبل النوم: اقرأ سورة الملك قبل الخلود إلى النوم الليلة.",
                    new QuranTopicsData.Topic("سورة الملك", r("سورة الملك", 67, 1, 30))));
        } else if (h >= 15) {
            items.add(new Item("أذكار المساء من القرآن",
                    "ابدأ مساءك بآيات التحصين.",
                    new QuranTopicsData.Topic("أذكار المساء من القرآن",
                            r("آية الكرسي", 2, 255, 255),
                            r("سورة الإخلاص", 112, 1, 4),
                            r("سورة الفلق", 113, 1, 5),
                            r("سورة الناس", 114, 1, 6),
                            r("خواتيم سورة البقرة", 2, 285, 286))));
        } else if (h >= 4 && h < 11) {
            items.add(new Item("أذكار الصباح من القرآن",
                    "ابدأ يومك بآيات التحصين.",
                    new QuranTopicsData.Topic("أذكار الصباح من القرآن",
                            r("آية الكرسي", 2, 255, 255),
                            r("سورة الإخلاص", 112, 1, 4),
                            r("سورة الفلق", 113, 1, 5),
                            r("سورة الناس", 114, 1, 6),
                            r("آخر سورة الحشر", 59, 22, 24))));
        }
        return items;
    }
}
