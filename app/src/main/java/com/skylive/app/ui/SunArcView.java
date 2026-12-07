package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import com.skylive.app.model.SkyModels.SunTimes;

/**
 * Parabolic daylight solar arc from sunrise to sunset with transit noon label.
 */
public final class SunArcView extends View {

    private final SkyTheme theme;
    private SunTimes sunTimes = new SunTimes("06:00", "12:00", "18:00", 6.0, 18.0);
    private double currentLocalHour = 12.0;

    private final Paint horizonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sunPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arcPath = new Path();

    public SunArcView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;
        horizonPaint.setColor(theme.border);
        horizonPaint.setStrokeWidth(1.2f * d);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(2.2f * d);
        arcPaint.setColor(theme.accentAmber);
        sunPaint.setColor(theme.accentAmber);
        textPaint.setTextSize(10f * d);
    }

    public void setSunTimes(SunTimes sunTimes, double currentLocalHour) {
        if (sunTimes != null) this.sunTimes = sunTimes;
        this.currentLocalHour = currentLocalHour;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float hy = h * 0.72f;
        float leftX = 24f * d;
        float rightX = w - 24f * d;

        canvas.drawLine(14f * d, hy, w - 14f * d, hy, horizonPaint);

        arcPath.reset();
        arcPath.moveTo(leftX, hy);
        arcPath.quadTo(w * 0.5f, 10f * d, rightX, hy);
        canvas.drawPath(arcPath, arcPaint);

        // Plot sun progress along quadratic curve if between sunrise & sunset
        double span = Math.max(1.0, sunTimes.setHour - sunTimes.riseHour);
        float t = (float) ((currentLocalHour - sunTimes.riseHour) / span);
        if (t >= 0f && t <= 1f) {
            float omt = 1f - t;
            float sx = omt * omt * leftX + 2f * omt * t * (w * 0.5f) + t * t * rightX;
            float sy = omt * omt * hy + 2f * omt * t * (10f * d) + t * t * hy;
            canvas.drawCircle(sx, sy, 5.5f * d, sunPaint);
        }

        textPaint.setColor(theme.textMuted);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("↑ " + sunTimes.sunrise, 16f * d, hy + 16f * d, textPaint);

        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("↓ " + sunTimes.sunset, w - 16f * d, hy + 16f * d, textPaint);

        textPaint.setColor(theme.accentAmber);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Noon " + sunTimes.transit, w * 0.5f, 14f * d, textPaint);
    }
}
