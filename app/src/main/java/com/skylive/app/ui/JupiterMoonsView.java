package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

/**
 * Interactive Galilean moons configuration (Io, Europa, Ganymede, Callisto)
 * with ±48h time-offset scrubbing and edge-clamped labels.
 */
public final class JupiterMoonsView extends View {

    private float offsetHours = 0f;
    private final SkyTheme theme;
    private final float d;
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint discPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint moonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path clipPath = new Path();

    private static final String[] SHORT_NAMES = {"Io", "Eur", "Gan", "Cal"};
    private static final double[] PERIODS = {42.456, 85.224, 171.71, 400.54};
    private static final float[] RADII_FRAC = {0.11f, 0.19f, 0.30f, 0.43f};
    private static final double[] PHASE0 = {0.9, 2.3, 4.1, 5.4};
    private static final int[] COLORS = {0xFFFDE047, 0xFFE0F2FE, 0xFFCBD5E1, 0xFF94A3B8};

    public JupiterMoonsView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;
        axisPaint.setColor(theme.border);
        axisPaint.setStrokeWidth(1f * d);
        labelPaint.setColor(theme.textSecondary);
        labelPaint.setTextSize(10f * d);
        labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOffsetHours(float offsetHours) {
        this.offsetHours = offsetHours;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(118f * d);
        setMeasuredDimension(
                resolveSize(Math.round(320f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float jr = 15f * d;

        canvas.drawLine(14f * d, cy, w - 14f * d, cy, axisPaint);

        // Jupiter banded disc
        canvas.save();
        clipPath.rewind();
        clipPath.addCircle(cx, cy, jr, Path.Direction.CW);
        canvas.clipPath(clipPath);
        discPaint.setColor(theme.tintColor(0xFFE7C697));
        canvas.drawRect(cx - jr, cy - jr, cx + jr, cy + jr, discPaint);
        bandPaint.setColor(theme.tintColor(0xFFB4693E));
        canvas.drawRect(cx - jr, cy - 7f * d, cx + jr, cy - 3f * d, bandPaint);
        bandPaint.setColor(theme.tintColor(0xFFC27A4D));
        canvas.drawRect(cx - jr, cy + 2f * d, cx + jr, cy + 6.5f * d, bandPaint);
        canvas.restore();

        for (int i = 0; i < SHORT_NAMES.length; i++) {
            double angle = PHASE0[i] + (offsetHours / PERIODS[i]) * Math.PI * 2.0;
            float x = cx + (float) Math.sin(angle) * (w * RADII_FRAC[i]);
            float y = cy + (float) Math.cos(angle) * (4f * d);
            if (!(Math.cos(angle) < 0 && Math.abs(x - cx) < jr)) {
                moonPaint.setColor(theme.tintColor(COLORS[i]));
                canvas.drawCircle(x, y, 3.4f * d, moonPaint);
                float labelY = (i % 2 == 0) ? cy - 17f * d : cy + 25f * d;
                float clampedX = Math.max(16f * d, Math.min(w - 16f * d, x));
                canvas.drawText(SHORT_NAMES[i], clampedX, labelY, labelPaint);
            }
        }
    }
}
