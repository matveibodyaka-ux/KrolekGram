package com.krolekgram.shop;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;

import org.telegram.messenger.ApplicationLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Баннер профиля: картинка из галереи сохраняется в приложении и рисуется фоном шапки.
 * Хранится только на телефоне (видна только владельцу).
 */
public class BannerHelper {

    public static final int REQUEST_CODE = 7741;
    private static final String FILE_NAME = "krolek_banner.jpg";
    private static final int MAX_SIDE = 1440;

    private static Bitmap cached;
    private static boolean loaded;
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Paint shade = new Paint();
    private static final Matrix matrix = new Matrix();

    private static File file() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), FILE_NAME);
    }

    public static boolean has() {
        return get() != null;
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

    public static void clear() {
        try {
            file().delete();
        } catch (Throwable ignored) {
        }
        cached = null;
        loaded = true;
    }

    /** Рисует баннер на всю область (w x h) с обрезкой по центру и лёгким затемнением. */
    public static void draw(Canvas canvas, int w, int h) {
        Bitmap bmp = get();
        if (bmp == null || w <= 0 || h <= 0) {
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
        shade.setColor(0x44000000);
        canvas.drawRect(0, 0, w, h, shade);
        canvas.restore();
    }
}
