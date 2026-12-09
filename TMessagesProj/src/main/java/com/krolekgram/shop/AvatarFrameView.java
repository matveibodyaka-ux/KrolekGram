package com.krolekgram.shop;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;

/**
 * Рамка вокруг аватарки в профиле. Берёт выбранную рамку из магазина (категория «Рамки»)
 * и рисует кольцо поверх фото. Не перехватывает нажатия.
 */
public class AvatarFrameView extends View {

    private static final String PREFS = "krolek_shop";
    private static final String KEY = "sel_Рамки";

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final long start = System.currentTimeMillis();

    private String shaderFor;
    private int shaderSize;

    public AvatarFrameView(Context context) {
        super(context);
        paint.setStyle(Paint.Style.STROKE);
        setClickable(false);
        setFocusable(false);
    }

    private String selected() {
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            return p.getString(KEY, "");
        } catch (Throwable t) {
            return "";
        }
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        return false;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        String id = selected();
        if (id == null || id.isEmpty()) {
            postInvalidateDelayed(1500);
            return;
        }

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float size = Math.min(w, h);
        float sw = Math.max(AndroidUtilities.dp(3), size * 0.045f);
        paint.setStrokeWidth(sw);

        if (!id.equals(shaderFor) || shaderSize != (int) size) {
            int[] colors;
            switch (id) {
                case "frame_gold":
                    colors = new int[]{0xFFFFE082, 0xFFFFC107, 0xFFFF8F00, 0xFFFFE082, 0xFFFFC107, 0xFFFFE082};
                    break;
                case "frame_neon":
                    colors = new int[]{0xFF00E5FF, 0xFF651FFF, 0xFFFF1744, 0xFF00E5FF};
                    break;
                default:
                    colors = new int[]{0xFFFFC107, 0xFFFF6D00, 0xFFE53935, 0xFFFF6D00, 0xFFFFC107};
                    break;
            }
            paint.setShader(new SweepGradient(w / 2f, h / 2f, colors, null));
            shaderFor = id;
            shaderSize = (int) size;
        }

        float angle = ((System.currentTimeMillis() - start) % 6000L) / 6000f * 360f;
        float inset = sw / 2f;
        rect.set((w - size) / 2f + inset, (h - size) / 2f + inset, (w + size) / 2f - inset, (h + size) / 2f - inset);

        canvas.save();
        canvas.rotate(angle, w / 2f, h / 2f);
        canvas.drawOval(rect, paint);
        canvas.restore();
        postInvalidateOnAnimation();
    }
}
