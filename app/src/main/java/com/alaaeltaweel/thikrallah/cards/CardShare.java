package com.alaaeltaweel.thikrallah.cards;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** فتح محرر البطاقات بنص جاهز (آية أو حديث أو دعاء) لمشاركته كصورة */
public final class CardShare {
    private static final int MAX_CHARS = 450;

    private CardShare() {}

    public static void open(Context context, String headline, String body, String details) {
        String text = body == null ? "" : body.trim();
        if (text.isEmpty()) return;
        if (text.length() > MAX_CHARS) {
            int cut = text.lastIndexOf(' ', MAX_CHARS);
            text = text.substring(0, cut > MAX_CHARS / 2 ? cut : MAX_CHARS).trim() + " …";
            Toast.makeText(context, "النص طويل فاتقصّ ليناسب الكارت، وتقدر تعدله", Toast.LENGTH_LONG).show();
        }
        Intent intent = new Intent(context, CardEditorActivity.class);
        intent.putExtra(CardEditorActivity.EXTRA_CUSTOM_HEADLINE, headline == null ? "" : headline.trim());
        intent.putExtra(CardEditorActivity.EXTRA_CUSTOM_BODY, text);
        intent.putExtra(CardEditorActivity.EXTRA_CUSTOM_DETAILS, details == null ? "" : details.trim());
        if (!(context instanceof android.app.Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
