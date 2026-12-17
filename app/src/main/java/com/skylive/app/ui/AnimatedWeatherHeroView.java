package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Choreographer;
import android.view.View;

/**
 * Hardware-accelerated, lifecycle-aware animated sky hero canvas for the Weather & AQI tab.
 * Syncs with SkyTheme (including true AMOLED Black) and pauses automatically when off-screen.
 */
public final class AnimatedWeatherHeroView extends View implements Choreographer.FrameCallback {

    private final SkyTheme theme;
    private final float d;
    private final Paint bgPaint = new Paint();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean isDay = false;
    private boolean isRaining = false;
    private boolean isSnowing = false;
    private boolean running = false;
    private boolean shadersDirty = true;
    private float phase = 0f;
    private long lastFrameNs = 0L;

    public AnimatedWeatherHeroView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;
        particlePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setCondition(boolean isDay, int wmoCode) {
        this.isDay = isDay;
        this.isRaining = (wmoCode >= 51 && wmoCode <= 67) || (wmoCode >= 80 && wmoCode <= 99);
        this.isSnowing = (wmoCode >= 71 && wmoCode <= 77);
        shadersDirty = true;
        rebuildShaders(getWidth(), getHeight());
        postInvalidateOnAnimation();
    }

    public void setActive(boolean active) {
        if (active && !running && isAttachedToWindow()) {
            running = true;
            lastFrameNs = System.nanoTime();
            SkyTheme.requestFrameRateHigh(this, true);
            Choreographer.getInstance().postFrameCallback(this);
        } else if (!active && running) {
            running = false;
            SkyTheme.requestFrameRateHigh(this, false);
            Choreographer.getInstance().removeFrameCallback(this);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        shadersDirty = true;
        rebuildShaders(w, h);
    }

    private void rebuildShaders(int w, int h) {
        if (w <= 0 || h <= 0) return;
        int c0;
        int c1;
        if (theme.amoledBlack) {
            c0 = theme.tintColor(isDay ? 0xFF041424 : 0xFF000000);
            c1 = theme.tintColor(isDay ? 0xFF091B3A : 0xFF0A0B14);
        } else if (theme.lightTheme) {
            c0 = isDay ? 0xFFE0F2FE : 0xFFE2E8F0;
            c1 = isDay ? 0xFFDBEAFE : 0xFFF1F5F9;
        } else {
            c0 = theme.tintColor(isDay ? 0xFF0C4A6E : 0xFF090D1F);
            c1 = theme.tintColor(isDay ? 0xFF1E3A8A : 0xFF1E1B4B);
        }
        bgPaint.setShader(new LinearGradient(0f, 0f, w, h, c0, c1, Shader.TileMode.CLAMP));

        int glowCore = theme.lightTheme
                ? (isDay ? 0x33F59E0B : 0x220284C7)
                : theme.tintColor(isDay ? 0x2638BDF8 : (theme.amoledBlack ? 0x1A38BDF8 : 0x246366F1));
        glowPaint.setShader(new RadialGradient(
                w * 0.85f, h * 0.15f, Math.max(w, h) * 0.65f,
                glowCore, 0x00000000, Shader.TileMode.CLAMP));
        shadersDirty = false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getWidth() > 0 && getHeight() > 0) {
            shadersDirty = true;
            rebuildShaders(getWidth(), getHeight());
        }
        setActive(getVisibility() == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        setActive(false);
        shadersDirty = true;
        bgPaint.setShader(null);
        glowPaint.setShader(null);
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) return;
        float dt = Math.min(0.05f, (frameTimeNanos - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = frameTimeNanos;
        phase = (phase + dt) % 1000f;
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (shadersDirty) {
            rebuildShaders(w, h);
        }

        canvas.drawRect(0f, 0f, w, h, bgPaint);
        canvas.drawRect(0f, 0f, w, h, glowPaint);

        if (isRaining) {
            particlePaint.setColor(theme.tintColor(0x6638BDF8));
            particlePaint.setStrokeWidth(1.4f * d);
            for (int i = 0; i < 36; i++) {
                float x = (i * 73) % w;
                float y = (((i * 41) + phase * 260f) % (h + 20f)) - 10f;
                canvas.drawLine(x, y, x - 4f * d, y + 12f * d, particlePaint);
            }
        } else if (isSnowing) {
            particlePaint.setColor(theme.tintColor(0x99FFFFFF));
            for (int i = 0; i < 36; i++) {
                float x = ((i * 89 + (float) Math.sin(phase + i) * 12f) % w + w) % w;
                float y = ((i * 47) + phase * 65f) % h;
                canvas.drawCircle(x, y, (1.2f + (i % 2)) * d, particlePaint);
            }
        } else {
            int starCount = isDay ? 16 : 44;
            int baseStar = theme.tintColor(0xFFFFFFFF) & 0x00FFFFFF;
            for (int i = 0; i < starCount; i++) {
                float twinkle = 0.50f + 0.50f * (float) Math.sin(phase * 1.6f + i * 1.3f);
                int alpha = Math.round((isDay ? 26 : 115) * twinkle);
                particlePaint.setColor((alpha << 24) | baseStar);
                float x = (i * 97) % w;
                float y = (i * 53) % h;
                canvas.drawCircle(x, y, ((i % 2) * 0.5f + 0.8f) * d, particlePaint);
            }
        }
    }
}
