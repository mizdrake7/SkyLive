package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Gradient temperature range bar for daily forecast rows.
 */
public final class TempRangeBarView extends View {

    private final SkyTheme theme;
    private final float leftFrac;
    private final float rightFrac;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int lastW = -1;

    public TempRangeBarView(Context context, SkyTheme theme, float leftFrac, float rightFrac) {
        super(context);
        this.theme = theme;
        this.leftFrac = Math.max(0f, Math.min(0.92f, leftFrac));
        this.rightFrac = Math.max(this.leftFrac + 0.08f, Math.min(1f, rightFrac));
        trackPaint.setColor(theme.bgInner);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float r = h * 0.5f;
        rect.set(0f, 0f, w, h);
        canvas.drawRoundRect(rect, r, r, trackPaint);

        float x0 = leftFrac * w;
        float x1 = rightFrac * w;
        if (w != lastW) {
            lastW = w;
            fillPaint.setShader(new LinearGradient(
                    0f, 0f, w, 0f,
                    new int[]{theme.accentSky, theme.accentAmber, theme.accentRose},
                    null,
                    Shader.TileMode.CLAMP));
        }
        rect.set(x0, 0f, x1, h);
        canvas.drawRoundRect(rect, r, r, fillPaint);
    }
}
