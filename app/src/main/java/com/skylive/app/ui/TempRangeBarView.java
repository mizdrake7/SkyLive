package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Gradient temperature range bar for daily forecast rows with cached LinearGradient.
 */
public final class TempRangeBarView extends View {

    private final SkyTheme theme;
    private final float d;
    private float leftFrac;
    private float rightFrac;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public TempRangeBarView(Context context, SkyTheme theme, float leftFrac, float rightFrac) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;
        setRange(leftFrac, rightFrac);
        trackPaint.setColor(theme.bgInner);
    }

    public void setRange(float leftFrac, float rightFrac) {
        this.leftFrac = Math.max(0f, Math.min(0.92f, leftFrac));
        this.rightFrac = Math.max(this.leftFrac + 0.08f, Math.min(1f, rightFrac));
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(7f * d);
        setMeasuredDimension(
                resolveSize(Math.round(80f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0) return;
        fillPaint.setShader(new LinearGradient(
                0f, 0f, w, 0f,
                new int[]{theme.accentSky, theme.accentAmber, theme.accentRose},
                null,
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float r = h * 0.5f;
        rect.set(0f, 0f, w, h);
        canvas.drawRoundRect(rect, r, r, trackPaint);

        rect.set(leftFrac * w, 0f, rightFrac * w, h);
        canvas.drawRoundRect(rect, r, r, fillPaint);
    }
}
