package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.Choreographer;
import android.view.View;

/**
 * Hardware-accelerated, lifecycle-aware animated sky hero canvas for the Weather & AQI tab.
 * Automatically pauses animations when detached or invisible to preserve battery.
 */
public final class AnimatedWeatherHeroView extends View implements Choreographer.FrameCallback {

    private final SkyTheme theme;
    private final Paint bgPaint = new Paint();
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean isDay = false;
    private boolean isRaining = false;
    private boolean isSnowing = false;
    private boolean running = false;
    private float phase = 0f;
    private long lastFrameNs = 0L;
    private int lastW = -1;
    private int lastH = -1;

    public AnimatedWeatherHeroView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
    }

    public void setCondition(boolean isDay, int wmoCode) {
        this.isDay = isDay;
        this.isRaining = (wmoCode >= 51 && wmoCode <= 67) || (wmoCode >= 80 && wmoCode <= 99);
        this.isSnowing = (wmoCode >= 71 && wmoCode <= 77);
        this.lastW = -1;
        invalidate();
    }

    public void setActive(boolean active) {
        if (active && !running && isAttachedToWindow()) {
            running = true;
            lastFrameNs = System.nanoTime();
            Choreographer.getInstance().postFrameCallback(this);
        } else if (!active && running) {
            running = false;
            Choreographer.getInstance().removeFrameCallback(this);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setActive(getVisibility() == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        setActive(false);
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

        if (w != lastW || h != lastH) {
            lastW = w;
            lastH = h;
            int c0 = theme.tintColor(isDay ? 0xFF0C4A6E : 0xFF090D1F);
            int c1 = theme.tintColor(isDay ? 0xFF1E3A8A : 0xFF1E1B4B);
            bgPaint.setShader(new LinearGradient(0f, 0f, w, h, c0, c1, Shader.TileMode.CLAMP));
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint);

        float d = getResources().getDisplayMetrics().density;
        if (isRaining) {
            particlePaint.setColor(theme.tintColor(0x6638BDF8));
            particlePaint.setStrokeWidth(1.4f * d);
            for (int i = 0; i < 36; i++) {
                float x = ((i * 73) % w);
                float y = (((i * 41) + phase * 260f) % (h + 20f)) - 10f;
                canvas.drawLine(x, y, x - 4f * d, y + 12f * d, particlePaint);
            }
        } else if (isSnowing) {
            particlePaint.setColor(theme.tintColor(0x99FFFFFF));
            for (int i = 0; i < 36; i++) {
                float x = ((i * 89 + (float) Math.sin(phase + i) * 12f) % w);
                float y = (((i * 47) + phase * 65f) % h);
                canvas.drawCircle(x, y, (1.2f + (i % 2)) * d, particlePaint);
            }
        } else {
            int starCount = isDay ? 18 : 48;
            for (int i = 0; i < starCount; i++) {
                float twinkle = 0.55f + 0.45f * (float) Math.sin(phase * 1.8f + i * 1.3f);
                int alpha = Math.round((isDay ? 28 : 110) * twinkle);
                particlePaint.setColor((alpha << 24) | (theme.tintColor(0xFFFFFFFF) & 0x00FFFFFF));
                float x = (i * 97) % w;
                float y = (i * 53) % h;
                canvas.drawCircle(x, y, ((i % 2) + 0.8f) * d, particlePaint);
            }
        }
    }
}
