package com.krolekgram.streak;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;

/**
 * Улыбающийся огонёк-персонаж серии. Рисуется кодом (свои формы, без чужих картинок).
 * Цвет зависит от длины серии, украшения берутся из магазина (категория «Стили огонька»).
 */
public class FlameMascotView extends View {

    private static final String PREFS = "krolek_shop";
    private static final String DECOR_KEY = "sel_Стили огонька";

    private final int account;
    private final long userId;
    private final int fixedDays;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path();
    private final Path tmp = new Path();
    private final RectF rect = new RectF();
    private final long startTime = System.currentTimeMillis();

    private Shader bodyShader;
    private int shaderTopColor;
    private int lastDays;

    /** Персонаж, который сам узнаёт серию с собеседником. */
    public FlameMascotView(Context context, int account, long userId) {
        super(context);
        this.account = account;
        this.userId = userId;
        this.fixedDays = -1;
        init();
    }

    /** Персонаж с заданным числом дней (для экрана подробностей). */
    public FlameMascotView(Context context, int days) {
        super(context);
        this.account = 0;
        this.userId = 0;
        this.fixedDays = days;
        init();
    }

    private void init() {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);

        body.moveTo(55, 0);
        body.cubicTo(60, 30, 100, 50, 100, 85);
        body.cubicTo(100, 112, 78, 130, 50, 130);
        body.cubicTo(22, 130, 0, 112, 0, 85);
        body.cubicTo(0, 60, 18, 45, 30, 28);
        body.cubicTo(34, 40, 40, 48, 46, 50);
        body.cubicTo(42, 30, 46, 12, 55, 0);
        body.close();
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

    private String decor() {
        try {
            SharedPreferences p = ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            return p.getString(DECOR_KEY, "");
        } catch (Throwable t) {
            return "";
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (lastDays <= 0) {
            return false;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int days = fixedDays >= 0 ? fixedDays : daysFor(account, userId);
        lastDays = days;
        if (days <= 0) {
            postInvalidateDelayed(1500);
            return;
        }

        int[] colors = StreakFlameSpan.colorsFor(days);
        if (bodyShader == null || shaderTopColor != colors[0]) {
            bodyShader = new LinearGradient(0, 0, 0, 130, colors[0], colors[1], Shader.TileMode.CLAMP);
            shaderTopColor = colors[0];
        }

        float t = (System.currentTimeMillis() - startTime) / 1000f;
        float bob = (float) Math.sin(t * 2.2f) * 3f;
        float tilt = (float) Math.sin(t * 1.7f) * 3f;
        float breathe = 1f + 0.03f * (float) Math.sin(t * 3.1f);

        float s = Math.min(getWidth() / 140f, getHeight() / 185f);
        float offX = (getWidth() - 140f * s) / 2f;
        float offY = (getHeight() - 185f * s) / 2f;

        canvas.save();
        canvas.translate(offX, offY + bob * s);
        canvas.scale(s, s);
        canvas.translate(20, 35);
        canvas.rotate(tilt, 50, 130);
        canvas.scale(breathe, breathe, 50, 130);

        // ручки и ножки
        fill.setShader(null);
        fill.setColor(colors[1]);
        rect.set(-10, 82, 10, 112);
        canvas.drawOval(rect, fill);
        rect.set(90, 82, 110, 112);
        canvas.drawOval(rect, fill);
        rect.set(22, 124, 46, 140);
        canvas.drawOval(rect, fill);
        rect.set(54, 124, 78, 140);
        canvas.drawOval(rect, fill);

        // тело
        fill.setShader(bodyShader);
        canvas.drawPath(body, fill);
        fill.setShader(null);

        // глаза
        fill.setColor(0xFFFFFFFF);
        rect.set(25, 66, 47, 94);
        canvas.drawOval(rect, fill);
        rect.set(53, 66, 75, 94);
        canvas.drawOval(rect, fill);
        fill.setColor(0xFF3E2723);
        canvas.drawCircle(38, 82, 6.5f, fill);
        canvas.drawCircle(66, 82, 6.5f, fill);
        fill.setColor(0xFFFFFFFF);
        canvas.drawCircle(40, 79, 2.2f, fill);
        canvas.drawCircle(68, 79, 2.2f, fill);

        // улыбка
        tmp.reset();
        tmp.moveTo(40, 98);
        tmp.quadTo(50, 118, 60, 98);
        tmp.close();
        fill.setColor(0xFF7A2E10);
        canvas.drawPath(tmp, fill);

        drawDecor(canvas, decor());

        canvas.restore();
        postInvalidateOnAnimation();
    }

    private void drawDecor(Canvas canvas, String id) {
        if (id == null) {
            return;
        }
        switch (id) {
            case "flame_hat": {
                tmp.reset();
                tmp.moveTo(36, 22);
                tmp.lineTo(74, 22);
                tmp.lineTo(55, -28);
                tmp.close();
                fill.setColor(0xFF3F51B5);
                canvas.drawPath(tmp, fill);
                fill.setColor(0xFFFFEB3B);
                canvas.drawCircle(55, -28, 6, fill);
                stroke.setColor(0xFFFFFFFF);
                stroke.setStrokeWidth(4);
                canvas.drawLine(43, 6, 67, 6, stroke);
                break;
            }
            case "flame_glasses": {
                stroke.setColor(0xFF111111);
                stroke.setStrokeWidth(4);
                canvas.drawCircle(36, 80, 14, stroke);
                canvas.drawCircle(64, 80, 14, stroke);
                canvas.drawLine(48, 78, 52, 78, stroke);
                canvas.drawLine(10, 74, 22, 78, stroke);
                canvas.drawLine(90, 74, 78, 78, stroke);
                break;
            }
            case "flame_crown": {
                tmp.reset();
                tmp.moveTo(30, 22);
                tmp.lineTo(30, -6);
                tmp.lineTo(42, 8);
                tmp.lineTo(55, -14);
                tmp.lineTo(68, 8);
                tmp.lineTo(80, -6);
                tmp.lineTo(80, 22);
                tmp.close();
                fill.setColor(0xFFFFC107);
                canvas.drawPath(tmp, fill);
                fill.setColor(0xFFE53935);
                canvas.drawCircle(55, 12, 4, fill);
                break;
            }
            default:
                break;
        }
    }
}
