package com.alaaeltaweel.thikrallah.Utilities;

import android.app.Application;
import android.content.Intent;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;

/**
 * بيسجّل أي كراش في ملف ويفتح شاشة (في عملية منفصلة) فيها التقرير وزرار مشاركة،
 * عشان تعرف سبب القفل على أي موبايل من غير ما تحتاج المتجر أو كمبيوتر.
 */
public final class CrashReporter {
    public static final String EXTRA_REPORT = "report";
    private static final String FILE_NAME = "last_crash.txt";

    private CrashReporter() {
    }

    /** هل إحنا في عملية شاشة التقرير؟ (بنقرأ اسم العملية من النظام، يشتغل على كل الإصدارات) */
    public static boolean isCrashProcess() {
        try {
            FileInputStream in = new FileInputStream("/proc/self/cmdline");
            byte[] buf = new byte[256];
            int n = in.read(buf);
            in.close();
            if (n <= 0) return false;
            int end = 0;
            while (end < n && buf[end] != 0) end++;
            return new String(buf, 0, end, "UTF-8").endsWith(":crash");
        } catch (Throwable t) {
            return false;
        }
    }

    public static void install(final Application app) {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    StringWriter sw = new StringWriter();
                    error.printStackTrace(new PrintWriter(sw));
                    String report = "Time: " + new Date()
                            + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL
                            + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                            + "\nThread: " + thread.getName()
                            + "\n\n" + sw;
                    try {
                        FileOutputStream out = new FileOutputStream(new File(app.getFilesDir(), FILE_NAME));
                        out.write(report.getBytes("UTF-8"));
                        out.close();
                    } catch (Throwable ignored) {
                    }
                    Intent i = new Intent(app, CrashReportActivity.class);
                    i.putExtra(EXTRA_REPORT, report);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    app.startActivity(i);
                } catch (Throwable ignored) {
                }
                if (previous != null) previous.uncaughtException(thread, error);
            }
        });
    }
}
