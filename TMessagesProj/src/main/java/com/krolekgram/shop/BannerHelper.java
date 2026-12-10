package com.krolekgram.shop;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.net.Uri;

import org.telegram.messenger.ApplicationLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Random;

/**
 * Фон шапки своего профиля. Приоритет: своя картинка из галереи, затем баннер из магазина,
 * затем цвет профиля из магазина. Всё хранится только на телефоне.
 */
public class BannerHelper {

    public static final int REQUEST_CODE = 7741;
    private static final String FILE_NAME = "krolek_banner.jpg";
    private static final String PREFS = "krolek_shop";
    private static final int MAX_SIDE = 1440;

    private static Bitmap cached;
    private static boolean loaded;
    private static Bitmap generated;
    private static String generatedKey;
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint shade = new Paint();
    private static final Matrix matrix = new Matrix();

    private static File file() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), FILE_NAME);
    }

    private static String selected(String category) {
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String v = p.getString("sel_" + category, null);
            return v == null || v.isEmpty() ? null : v;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String presetId() {
        String banner = selected("Баннеры");
        if (banner != null) {
            return banner;
        }
        return selected("Цвет профиля");
    }

    /** Есть ли что рисовать в шапке: своя картинка, баннер или цвет из магазина. */
    public static boolean has() {
        return get() != null || presetId() != null;
    }

    public static Bitmap get() {
        if (!loaded) {
            loaded = true;
            try {
                File f = file();
                if (f.exists()) {
                    cached = BitmapFactory.decodeFile(f.getAbsolutePath());
                }
            } catch (Throwable t) {
                cached = null;
            }
        }
        return cached;
    }

    /** Сохраняет выбранную картинку как баннер. Возвращает true при успехе. */
    public static boolean save(Context context, Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            int side = Math.max(bounds.outWidth, bounds.outHeight);
            while (side / sample > MAX_SIDE * 2) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) {
                return false;
            }
            int maxSide = Math.max(bmp.getWidth(), bmp.getHeight());
            if (maxSide > MAX_SIDE) {
                float k = MAX_SIDE / (float) maxSide;
                bmp = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * k), Math.round(bmp.getHeight() * k), true);
            }
            try (FileOutputStream out = new FileOutputStream(file())) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out);
            }
            cached = bmp;
            loaded = true;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Убирает свою картинку (баннер и цвет из магазина остаются). */
    public static void clear() {
        try {
            file().delete();
        } catch (Throwable ignored) {
        }
        cached = null;
        loaded = true;
    }

    private static Bitmap active(int w) {
        Bitmap custom = get();
        if (custom != null) {
            return custom;
        }
        String id = presetId();
        if (id == null) {
            return null;
        }
        int size = Math.max(256, Math.min(w, MAX_SIDE));
        String key = id + ":" + size;
        if (!key.equals(generatedKey) || generated == null) {
            try {
                generated = render(id, size);
                generatedKey = key;
            } catch (Throwable t) {
                generated = null;
                generatedKey = null;
            }
        }
        return generated;
    }

    /** Рисует фон на всю область (w x h) с обрезкой по центру. */
    public static void draw(Canvas canvas, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Bitmap bmp = active(w);
        if (bmp == null) {
            return;
        }
        float scale = Math.max(w / (float) bmp.getWidth(), h / (float) bmp.getHeight());
        float dx = (w - bmp.getWidth() * scale) / 2f;
        float dy = (h - bmp.getHeight() * scale) / 2f;
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate(dx, dy);
        canvas.save();
        canvas.clipRect(0, 0, w, h);
        canvas.drawBitmap(bmp, matrix, paint);
        if (get() != null) {
            shade.setColor(0x44000000);
            canvas.drawRect(0, 0, w, h, shade);
        }
        canvas.restore();
    }

    private static final java.util.HashMap<String, Bitmap> previews = new java.util.HashMap<>();

    /** Картинка встроенного баннера или цвета для предпросмотра в магазине. */
    public static Bitmap preview(String id, int size) {
        String key = id + ":" + size;
        Bitmap bmp = previews.get(key);
        if (bmp == null) {
            try {
                bmp = render(id, size);
                previews.put(key, bmp);
            } catch (Throwable t) {
                return null;
            }
        }
        return bmp;
    }

    // ---------- встроенные баннеры и цвета ----------

    private static void gradient(Canvas c, Paint p, int s, int[] colors) {
        p.setShader(new LinearGradient(0, 0, 0, s, colors, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s, s, p);
        p.setShader(null);
    }

    private static int darker(int color, float k) {
        int r = (int) (((color >> 16) & 0xFF) * k);
        int g = (int) (((color >> 8) & 0xFF) * k);
        int b = (int) ((color & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static Bitmap render(String id, int s) {
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        switch (id) {
            case "banner_flames":
                gradient(c, p, s, new int[]{0xFF140400, 0xFF7A1F00, 0xFFE65100});
                flames(c, p, s);
                break;
            case "banner_night":
                gradient(c, p, s, new int[]{0xFF030818, 0xFF0D1B4F, 0xFF1A237E});
                stars(c, p, s);
                break;
            case "banner_sunset":
                gradient(c, p, s, new int[]{0xFF1A0033, 0xFFC2185B, 0xFFFF8F00});
                break;
            case "banner_ocean":
                gradient(c, p, s, new int[]{0xFF001428, 0xFF01579B, 0xFF4DD0E1});
                waves(c, p, s);
                break;
            case "banner_aurora":
                gradient(c, p, s, new int[]{0xFF050A1E, 0xFF00796B, 0xFF7E57C2});
                break;
            default: {
                int base;
                switch (id) {
                    case "color_violet":
                        base = 0xFF5E35B1;
                        break;
                    case "color_green":
                        base = 0xFF2E7D32;
                        break;
                    case "color_blue":
                        base = 0xFF1565C0;
                        break;
                    case "color_red":
                        base = 0xFFC62828;
                        break;
                    case "color_pink":
                        base = 0xFFAD1457;
                        break;
                    default:
                        base = 0xFFE65100;
                        break;
                }
                gradient(c, p, s, new int[]{base, darker(base, 0.6f)});
                break;
            }
        }
        return bmp;
    }

    private static void flames(Canvas c, Paint p, int s) {
        Path path = new Path();
        int n = 7;
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < n; i++) {
                float cx = s * (i + 0.5f) / n + (layer == 1 ? s / (n * 2f) : 0);
                float fh = s * (0.16f + 0.12f * ((i * 37 + layer * 11) % 5) / 4f) * (layer == 1 ? 0.7f : 1f);
                float wd = s / (n * 1.6f);
                path.reset();
                path.moveTo(cx - wd, s);
                path.quadTo(cx - wd * 0.3f, s - fh * 0.55f, cx, s - fh);
                path.quadTo(cx + wd * 0.3f, s - fh * 0.55f, cx + wd, s);
                path.close();
                p.setColor(layer == 0 ? 0x66FFB300 : 0x88FF6D00);
                c.drawPath(path, p);
            }
        }
    }

    private static void stars(Canvas c, Paint p, int s) {
        Random r = new Random(7);
        p.setColor(0xCCFFFFFF);
        for (int i = 0; i < 70; i++) {
            float x = r.nextFloat() * s;
            float y = r.nextFloat() * s * 0.75f;
            float rad = s / 360f * (0.6f + r.nextFloat() * 1.2f);
            c.drawCircle(x, y, rad, p);
        }
        p.setColor(0xFFFFF59D);
        c.drawCircle(s * 0.78f, s * 0.2f, s * 0.07f, p);
    }

    private static void waves(Canvas c, Paint p, int s) {
        Path path = new Path();
        int n = 4;
        for (int k = 0; k < 2; k++) {
            float base = s * (0.78f + 0.08f * k);
            path.reset();
            path.moveTo(0, base);
            for (int i = 0; i < n; i++) {
                float x0 = s * i / (float) n;
                float x1 = s * (i + 1) / (float) n;
                path.quadTo((x0 + x1) / 2f, base + (i % 2 == 0 ? -1 : 1) * s * 0.04f, x1, base);
            }
            path.lineTo(s, s);
            path.lineTo(0, s);
            path.close();
            p.setColor(k == 0 ? 0x33FFFFFF : 0x22FFFFFF);
            c.drawPath(path, p);
        }
    }
}
