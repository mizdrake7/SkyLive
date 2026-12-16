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
 * Caches globe shader on size change for zero-allocation rendering.
 */
public final class SaturnMoonsView extends View {

    private float offsetHours = 0f;
    private final SkyTheme theme;
    private final float d;
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint globePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint moonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF ringRect = new RectF();

    private float cachedRxRing;
    private float cachedRyRing;
    private float cachedGlobeR;

    private static final String[] NAMES = {"Enceladus", "Tethys", "Dione", "Rhea", "Titan"};
    private static final float[] RX_FRAC = {0.19f, 0.24f, 0.30f, 0.36f, 0.42f};
    private static final float[] RY_FRAC = {0.10f, 0.13f, 0.16f, 0.20f, 0.24f};
    private static final double[] PERIODS = {32.9, 45.3, 65.7, 108.4, 382.7};
    private static final double[] A0 = {0.4, 2.6, 4.2, 1.4, 5.6};

    public SaturnMoonsView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(7f * d);
        labelPaint.setColor(theme.textMuted);
        labelPaint.setTextSize(9.5f * d);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOffsetHours(float offsetHours) {
        this.offsetHours = offsetHours;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(168f * d);
        setMeasuredDimension(
                resolveSize(Math.round(320f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        cachedRxRing = Math.min(56f * d, w * 0.16f);
        cachedRyRing = cachedRxRing * 0.24f;
        cachedGlobeR = cachedRxRing * 0.38f;
        globePaint.setShader(new RadialGradient(
                -cachedGlobeR * 0.28f, -cachedGlobeR * 0.28f, Math.max(2f, cachedGlobeR * 1.2f),
                new int[]{theme.tintColor(0xFFFEF9C3), theme.tintColor(0xFFD9B36C), theme.tintColor(0xFF713F12)},
                new float[]{0f, 0.6f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;

        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(-10f);

        // Back half of rings
        ringRect.set(-cachedRxRing, -cachedRyRing, cachedRxRing, cachedRyRing);
        ringPaint.setColor(theme.tintColor(0x8CFDE68A));
        canvas.drawArc(ringRect, 180f, 180f, false, ringPaint);

        // Saturn globe
        canvas.drawCircle(0f, 0f, cachedGlobeR, globePaint);

        // Front half of rings
        ringPaint.setColor(theme.tintColor(0xCCFEF08A));
        canvas.drawArc(ringRect, 0f, 180f, false, ringPaint);

        float halfW = w * 0.5f - 24f * d;
        float halfH = h * 0.5f - 14f * d;
        for (int i = 0; i < NAMES.length; i++) {
            double ang = A0[i] + (offsetHours / PERIODS[i]) * Math.PI * 2.0;
            float mx = (float) Math.cos(ang) * (w * RX_FRAC[i]);
            float my = (float) Math.sin(ang) * (h * RY_FRAC[i]);
            boolean titan = "Titan".equals(NAMES[i]);
            moonPaint.setColor(theme.tintColor(titan ? 0xFFFBBF24 : 0xFFCBD5E1));
            canvas.drawCircle(mx, my, (titan ? 3.5f : 2.3f) * d, moonPaint);
            float tx = Math.max(-halfW, Math.min(halfW, mx));
            float ty = Math.max(-halfH + 10f * d, Math.min(halfH, my - 6f * d));
            canvas.drawText(NAMES[i], tx, ty, labelPaint);
        }

        canvas.restore();
    }
}
