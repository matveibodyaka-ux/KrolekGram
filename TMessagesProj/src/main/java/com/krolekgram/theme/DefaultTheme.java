package com.krolekgram.theme;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * При самом первом запуске применяет вшитую чёрно-оранжевую тему.
 * Делает это один раз: потом тему можно спокойно сменить в настройках.
 */
public class DefaultTheme {

    private static final String PREFS = "krolek_theme";
    private static final String KEY = "applied_orange_dark_v1";
    private static final String ASSET = "krolek/KrolekGram-Orange-Dark.attheme";

    public static void applyOnce() {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx == null) {
                return;
            }
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (p.getBoolean(KEY, false)) {
                return;
            }
            File out = new File(ctx.getFilesDir(), "krolek_orange_dark.attheme");
            try (InputStream in = ctx.getAssets().open(ASSET); FileOutputStream os = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n);
                }
            }
            Theme.ThemeInfo info = Theme.applyThemeFile(out, "KrolekGram Orange Dark", null, false);
            if (info != null) {
                Theme.applyTheme(info);
                p.edit().putBoolean(KEY, true).apply();
            }
        } catch (Throwable ignored) {
        }
    }
}
