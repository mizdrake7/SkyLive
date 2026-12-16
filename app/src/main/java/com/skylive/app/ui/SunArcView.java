package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import com.skylive.app.model.SkyModels.SunTimes;

/**
 * Parabolic daylight solar arc from sunrise to sunset with transit noon label,
 * cached gradient fill, and tabular numeral timestamps.
 */
public final class SunArcView extends View {

    private final SkyTheme theme;
    private final float d;
    private SunTimes sunTimes = new SunTimes("06:00", "12:00", "18:00", 6.0, 18.0);
    private double currentLocalHour = 12.0;

    private final Paint horizonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sunGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sunPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path arcPath = new Path();
    private final Path fillPath = new Path();

    public SunArcView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        horizonPaint.setColor(theme.border);
        horizonPaint.setStrokeWidth(1.2f * d);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(2.4f * d);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(theme.accentAmber);
        arcFillPaint.setStyle(Paint.Style.FILL);
        sunGlowPaint.setColor((0x38 << 24) | (theme.accentAmber & 0x00FFFFFF));
        sunPaint.setColor(theme.accentAmber);
        textPaint.setTextSize(10f * d);
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setFontFeatureSettings("tnum");
    }

    public void setSunTimes(SunTimes sunTimes, double currentLocalHour) {
        if (sunTimes != null) this.sunTimes = sunTimes;
        this.currentLocalHour = currentLocalHour;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(124f * d);
        setMeasuredDimension(
                resolveSize(Math.round(320f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        float hy = h * 0.72f;
        arcFillPaint.setShader(new LinearGradient(
                0f, 16f * d, 0f, hy,
                (0x30 << 24) | (theme.accentAmber & 0x00FFFFFF),
                0x00000000,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float hy = h * 0.72f;
        float leftX = 24f * d;
        float rightX = w - 24f * d;
        float apexY = 22f * d;

        canvas.drawLine(14f * d, hy, w - 14f * d, hy, horizonPaint);

        arcPath.rewind();
        arcPath.moveTo(leftX, hy);
        arcPath.quadTo(w * 0.5f, apexY, rightX, hy);

        fillPath.set(arcPath);
        fillPath.lineTo(rightX, hy);
        fillPath.lineTo(leftX, hy);
        fillPath.close();
        canvas.drawPath(fillPath, arcFillPaint);
        canvas.drawPath(arcPath, arcPaint);

        double span = Math.max(1.0, sunTimes.setHour - sunTimes.riseHour);
        float t = (float) ((currentLocalHour - sunTimes.riseHour) / span);
        if (t >= 0f && t <= 1f) {
            float omt = 1f - t;
            float sx = omt * omt * leftX + 2f * omt * t * (w * 0.5f) + t * t * rightX;
            float sy = omt * omt * hy + 2f * omt * t * apexY + t * t * hy;
            canvas.drawCircle(sx, sy, 10f * d, sunGlowPaint);
            canvas.drawCircle(sx, sy, 5.2f * d, sunPaint);
        }

        textPaint.setColor(theme.textMuted);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("↑ " + sunTimes.sunrise, 14f * d, hy + 16f * d, textPaint);

        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("↓ " + sunTimes.sunset, w - 14f * d, hy + 16f * d, textPaint);

        textPaint.setColor(theme.accentAmber);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Noon " + sunTimes.transit, w * 0.5f, 14f * d, textPaint);
    }
}
