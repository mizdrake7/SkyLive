package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Renders either the Solar disc (radial gradient + sunspot + subtle corona) or the Lunar phase disc.
 * Caches shaders on size change for zero-allocation rendering.
 */
public final class SunMoonDiscView extends View {

    private final boolean isSun;
    private final float illumination;
    private final SkyTheme theme;
    private final float d;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path moonPath = new Path();
    private final RectF oval = new RectF();

    public SunMoonDiscView(Context context, boolean isSun, double illumination, SkyTheme theme) {
        super(context);
        this.isSun = isSun;
        this.illumination = (float) Math.max(0.0, Math.min(1.0, illumination));
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        darkPaint.setColor(theme.tintColor(theme.amoledBlack ? 0xFF0A0D14 : 0xFF111827));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1.2f * d);
        ringPaint.setColor(isSun ? theme.tintColor(0x66FBBF24) : theme.tintColor(0x4494A3B8));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int sz = Math.round(64f * d);
        setMeasuredDimension(resolveSize(sz, widthMeasureSpec), resolveSize(sz, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.42f;
        if (isSun) {
            fillPaint.setShader(new RadialGradient(
                    cx - r * 0.14f, cy - r * 0.16f, Math.max(2f, r * 1.05f),
                    new int[]{
                            theme.tintColor(0xFFFFFBEB),
                            theme.tintColor(0xFFFBBF24),
                            theme.tintColor(0xFFEA580C),
                            theme.tintColor(0xFF7C2D12)
                    },
                    new float[]{0f, 0.55f, 0.88f, 1f},
                    Shader.TileMode.CLAMP));
            glowPaint.setShader(new RadialGradient(
                    cx, cy, Math.max(2f, r * 1.25f),
                    theme.tintColor(0x38FBBF24),
                    0x00000000,
                    Shader.TileMode.CLAMP));
        } else {
            fillPaint.setShader(null);
            fillPaint.setColor(theme.tintColor(0xFFE2E8F0));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.42f;

        if (isSun) {
            canvas.drawCircle(cx, cy, r * 1.22f, glowPaint);
            canvas.drawCircle(cx, cy, r, fillPaint);
            darkPaint.setColor(theme.tintColor(0x8C431407));
            canvas.drawCircle(cx + r * 0.22f, cy - r * 0.10f, Math.max(2f, r * 0.08f), darkPaint);
            canvas.drawCircle(cx, cy, r, ringPaint);
        } else {
            canvas.drawCircle(cx, cy, r, darkPaint);
            moonPath.rewind();
            oval.set(cx - r, cy - r, cx + r, cy + r);
            moonPath.arcTo(oval, -90f, 180f, true);
            float termRx = r * Math.abs(1f - 2f * illumination);
            boolean gibbous = illumination > 0.5f;
            oval.set(cx - termRx, cy - r, cx + termRx, cy + r);
            moonPath.arcTo(oval, 90f, gibbous ? 180f : -180f, false);
            moonPath.close();
            canvas.drawPath(moonPath, fillPaint);
            canvas.drawCircle(cx, cy, r, ringPaint);
        }
    }
}
