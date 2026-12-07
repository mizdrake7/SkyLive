package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Saturn ring plane inclination & 5 major satellites (Enceladus, Tethys, Dione, Rhea, Titan).
 */
public final class SaturnMoonsView extends View {

    private float offsetHours = 0f;
    private final SkyTheme theme;
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint moonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringRect = new RectF();

    private static final String[] NAMES = {"Enceladus", "Tethys", "Dione", "Rhea", "Titan"};
    private static final float[] RX_FRAC = {0.19f, 0.24f, 0.30f, 0.36f, 0.43f};
    private static final float[] RY_FRAC = {0.10f, 0.13f, 0.16f, 0.20f, 0.25f};
    private static final double[] PERIODS = {32.9, 45.3, 65.7, 108.4, 382.7};
    private static final double[] A0 = {0.4, 2.6, 4.2, 1.4, 5.6};

    public SaturnMoonsView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(7f * d);
        labelPaint.setColor(theme.textMuted);
        labelPaint.setTextSize(9.5f * d);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOffsetHours(float offsetHours) {
        this.offsetHours = offsetHours;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float rxRing = Math.min(56f * d, w * 0.16f);
        float ryRing = rxRing * 0.24f;
        float globeR = rxRing * 0.38f;

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(-10f);

        // Back half of rings
        ringRect.set(-rxRing, -ryRing, rxRing, ryRing);
        ringPaint.setColor(theme.tintColor(0x8CFDE68A));
        canvas.drawArc(ringRect, 180f, 180f, false, ringPaint);

        // Saturn globe
        globePaint.setShader(new RadialGradient(
                -globeR * 0.28f, -globeR * 0.28f, globeR * 1.2f,
                new int[]{theme.tintColor(0xFFFEF9C3), theme.tintColor(0xFFD9B36C), theme.tintColor(0xFF713F12)},
                new float[]{0f, 0.6f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawCircle(0f, 0f, globeR, globePaint);

        // Front half of rings
        ringPaint.setColor(theme.tintColor(0xCCFEF08A));
        canvas.drawArc(ringRect, 0f, 180f, false, ringPaint);

        for (int i = 0; i < NAMES.length; i++) {
            double ang = A0[i] + (offsetHours / PERIODS[i]) * Math.PI * 2.0;
            float rx = w * RX_FRAC[i];
            float ry = h * RY_FRAC[i];
            float mx = (float) Math.cos(ang) * rx;
            float my = (float) Math.sin(ang) * ry;
            boolean titan = "Titan".equals(NAMES[i]);
            moonPaint.setColor(theme.tintColor(titan ? 0xFFFBBF24 : 0xFFCBD5E1));
            canvas.drawCircle(mx, my, (titan ? 3.5f : 2.3f) * d, moonPaint);
            canvas.drawText(NAMES[i], mx, my - 6f * d, labelPaint);
        }

        canvas.restore();
    }
}
