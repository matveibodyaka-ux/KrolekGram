package com.krolekgram.streak;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/**
 * Рисует огонёк своим кодом (без картинок и эмодзи) и число дней рядом.
 * Цвет зависит от длины серии: 1-9 жёлто-оранжевый, 10-29 оранжево-красный,
 * 30-99 красный, 100-199 розовый, 200+ фиолетовый.
 */
public class StreakFlameSpan extends ReplacementSpan {

    private static final float W = 100f;
    private static final float H = 130f;

    private final String number;
    private final int topColor;
    private final int bottomColor;
    private final Paint flamePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outer = new Path();
    private final Path inner = new Path();

    public StreakFlameSpan(int days) {
        this.number = String.valueOf(days);
        int[] c = colorsFor(days);
        this.topColor = c[0];
        this.bottomColor = c[1];

        flamePaint.setShader(new LinearGradient(0, 0, 0, H, topColor, bottomColor, Shader.TileMode.CLAMP));
        innerPaint.setColor(0x99FFFFFF);

        outer.moveTo(55, 0);
        outer.cubicTo(60, 30, 100, 50, 100, 85);
        outer.cubicTo(100, 112, 78, 130, 50, 130);
        outer.cubicTo(22, 130, 0, 112, 0, 85);
        outer.cubicTo(0, 60, 18, 45, 30, 28);
        outer.cubicTo(34, 40, 40, 48, 46, 50);
        outer.cubicTo(42, 30, 46, 12, 55, 0);
        outer.close();

        inner.moveTo(50, 70);
        inner.cubicTo(58, 82, 70, 92, 70, 104);
        inner.cubicTo(70, 115, 61, 122, 50, 122);
        inner.cubicTo(39, 122, 30, 115, 30, 104);
        inner.cubicTo(30, 92, 42, 82, 50, 70);
        inner.close();
    }

    static int[] colorsFor(int days) {
        if (days >= 200) return new int[]{0xFFB388FF, 0xFF7C4DFF};
        if (days >= 100) return new int[]{0xFFFF4DFF, 0xFFD500F9};
        if (days >= 30) return new int[]{0xFFFF6B6B, 0xFFE53935};
        if (days >= 10) return new int[]{0xFFFF9800, 0xFFFF3D00};
        return new int[]{0xFFFFC107, 0xFFFF8F00};
    }

    private float flameHeight(Paint paint) {
        return paint.getTextSize() * 0.95f;
    }

    private float flameWidth(Paint paint) {
        return flameHeight(paint) * (W / H);
    }

    private float gap(Paint paint) {
        return paint.getTextSize() * 0.15f;
    }

    @Override
    public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        return (int) Math.ceil(flameWidth(paint) + gap(paint) + paint.measureText(number));
    }

    @Override
    public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        float h = flameHeight(paint);
        float bottomY = y + paint.descent() * 0.4f;
        float topY = bottomY - h;
        float scale = h / H;

        canvas.save();
        canvas.translate(x, topY);
        canvas.scale(scale, scale);
        canvas.drawPath(outer, flamePaint);
        canvas.drawPath(inner, innerPaint);
        canvas.restore();

        canvas.drawText(number, x + flameWidth(paint) + gap(paint), y, paint);
    }

    /** Добавляет к имени огонёк. badge — строка из StreakManager.badge, например "🔥12". */
    public static CharSequence decorate(CharSequence name, String badge) {
        int days = -1;
        if (badge != null) {
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < badge.length(); i++) {
                char ch = badge.charAt(i);
                if (ch >= '0' && ch <= '9') digits.append(ch);
            }
            if (digits.length() > 0 && digits.length() < 6) {
                try {
                    days = Integer.parseInt(digits.toString());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (days < 0) {
            return String.valueOf(name) + " " + (badge == null ? "" : badge);
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(name == null ? "" : name);
        sb.append(' ');
        int s = sb.length();
        sb.append('\u00A0');
        sb.setSpan(new StreakFlameSpan(days), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }
}
