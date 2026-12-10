package com.krolekgram.streak;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

/**
 * Огонёк с цифрой дня для шапки личного чата. Рисуется кодом, цвет зависит от длины серии.
 * Если серии нет, ничего не показывает и ничего не занимает.
 */
public class StreakBadgeView extends View {

    private final int account;
    private final long userId;

    private final Paint flamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outer = new Path();
    private final Path inner = new Path();

    private int days = -1;
    private int shaderTop;
    private Shader shader;

    public StreakBadgeView(Context context, int account, long userId) {
        super(context);
        this.account = account;
        this.userId = userId;

        innerPaint.setColor(0x99FFFFFF);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextSize(AndroidUtilities.dp(15));

        outer.moveTo(50, 130);
        outer.cubicTo(20, 130, 3, 110, 3, 84);
        outer.cubicTo(3, 62, 14, 50, 22, 36);
        outer.cubicTo(24, 50, 30, 56, 38, 58);
        outer.cubicTo(32, 38, 38, 14, 54, 0);
        outer.cubicTo(56, 22, 70, 34, 80, 48);
        outer.cubicTo(92, 62, 97, 72, 97, 86);
        outer.cubicTo(97, 112, 78, 130, 50, 130);
        outer.close();

        inner.moveTo(50, 76);
        inner.cubicTo(57, 88, 68, 96, 68, 108);
        inner.cubicTo(68, 119, 60, 126, 50, 126);
        inner.cubicTo(40, 126, 32, 119, 32, 108);
        inner.cubicTo(32, 96, 43, 88, 50, 76);
        inner.close();
    }

    /** Сколько дней серии с этим человеком (0, если серии нет). */
    public static int daysFor(int account, long userId) {
        try {
            String badge = StreakManager.badge(account, userId);
            if (badge == null) {
                return 0;
            }
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < badge.length(); i++) {
                char ch = badge.charAt(i);
                if (ch >= '0' && ch <= '9') {
                    digits.append(ch);
                }
            }
            if (digits.length() == 0 || digits.length() > 5) {
                return 0;
            }
            return Integer.parseInt(digits.toString());
        } catch (Throwable t) {
            return 0;
        }
    }

    private float flameHeight() {
        return AndroidUtilities.dp(20);
    }

    private float flameWidth() {
        return flameHeight() * (100f / 130f);
    }

    private int widthFor(int d) {
        return (int) Math.ceil(flameWidth() + AndroidUtilities.dp(3) + textPaint.measureText(String.valueOf(d)));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int d = daysFor(account, userId);
        days = d;
        setMeasuredDimension(d <= 0 ? 0 : widthFor(d), AndroidUtilities.dp(24));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return false;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int d = daysFor(account, userId);
        if (d != days) {
            days = d;
            requestLayout();
        }
        postInvalidateDelayed(1500);
        if (d <= 0) {
            return;
        }

        int[] colors = StreakFlameSpan.colorsFor(d);
        if (shader == null || shaderTop != colors[0]) {
            shader = new LinearGradient(0, 0, 0, 130, colors[0], colors[1], Shader.TileMode.CLAMP);
            shaderTop = colors[0];
        }
        flamePaint.setShader(shader);
        textPaint.setColor(colors[1]);

        float h = flameHeight();
        float top = (getHeight() - h) / 2f;
        float scale = h / 130f;

        canvas.save();
        canvas.translate(0, top);
        canvas.scale(scale, scale);
        canvas.drawPath(outer, flamePaint);
        canvas.drawPath(inner, innerPaint);
        canvas.restore();

        float baseline = getHeight() / 2f - (textPaint.ascent() + textPaint.descent()) / 2f;
        canvas.drawText(String.valueOf(d), flameWidth() + AndroidUtilities.dp(3), baseline, textPaint);
    }
}
