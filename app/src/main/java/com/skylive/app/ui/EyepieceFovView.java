package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/**
 * Simulated telescope eyepiece field-of-view reticle scaled to the computed True FOV.
 */
public final class EyepieceFovView extends View {

    private final SkyTheme theme;
    private String target = "Jupiter";
    private double tfovArcsec = 2040.0;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint targetPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint satRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reticlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipCircle = new Path();

    public EyepieceFovView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;

        bgPaint.setColor(theme.tintColor(0xFF030712));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * d);
        ringPaint.setColor(theme.border);
        starPaint.setColor(theme.tintColor(0x73FFFFFF));
        satRingPaint.setStyle(Paint.Style.STROKE);
        satRingPaint.setColor(theme.tintColor(0xFFFDE68A));
        reticlePaint.setColor(theme.tintColor(0x28EF4444));
        reticlePaint.setStrokeWidth(1f * d);
    }

    public void setTarget(String target, double tfovArcsec) {
        this.target = target;
        this.tfovArcsec = Math.max(100.0, tfovArcsec);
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
        float r = Math.min(w, h) * 0.46f;

        canvas.save();
        clipCircle.reset();
        clipCircle.addCircle(cx, cy, r, Path.Direction.CW);
        canvas.drawCircle(cx, cy, r, bgPaint);
        canvas.clipPath(clipCircle);

        for (int i = 0; i < 24; i++) {
            float sx = (i * 47) % w;
            float sy = (i * 71) % h;
            canvas.drawCircle(sx, sy, ((i % 2) * 0.6f + 0.6f) * d, starPaint);
        }

        // Crosshair reticle
        canvas.drawLine(cx - r, cy, cx + r, cy, reticlePaint);
        canvas.drawLine(cx, cy - r, cx, cy + r, reticlePaint);

        double sizeArcsec;
        switch (target) {
            case "Moon": sizeArcsec = 1842.8; break;
            case "Saturn": sizeArcsec = 18.0; break;
            case "M42": sizeArcsec = 5100.0; break;
            case "M31": sizeArcsec = 10680.0; break;
            case "Jupiter":
            default: sizeArcsec = 38.6; break;
        }
        float pxDiam = Math.max(4f * d, (float) ((sizeArcsec / tfovArcsec) * (r * 2f)));
        float tr = pxDiam * 0.5f;

        if ("Jupiter".equals(target)) {
            targetPaint.setShader(null);
            targetPaint.setColor(theme.tintColor(0xFFE7C697));
            canvas.drawCircle(cx, cy, tr, targetPaint);
            bandPaint.setColor(theme.tintColor(0xFFB4693E));
            canvas.drawRect(cx - tr, cy - tr * 0.3f, cx + tr, cy - tr * 0.05f, bandPaint);
        } else if ("Saturn".equals(target)) {
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(-14f);
            satRingPaint.setStrokeWidth(Math.max(1.2f * d, tr * 0.28f));
            canvas.drawOval(-tr * 2.1f, -tr * 0.5f, tr * 2.1f, tr * 0.5f, satRingPaint);
            targetPaint.setShader(null);
            targetPaint.setColor(theme.tintColor(0xFFD9B36C));
            canvas.drawCircle(0f, 0f, tr, targetPaint);
            canvas.restore();
        } else if ("Moon".equals(target)) {
            targetPaint.setShader(null);
            targetPaint.setColor(theme.tintColor(0xFFCBD5E1));
            canvas.drawCircle(cx, cy, tr, targetPaint);
        } else {
            int core = "M42".equals(target) ? theme.tintColor(0xCCF472B6) : theme.tintColor(0xD8E2E8F0);
            targetPaint.setShader(new RadialGradient(cx, cy, Math.max(4f, tr),
                    core, 0x00000000, Shader.TileMode.CLAMP));
            canvas.save();
            canvas.rotate(-22f, cx, cy);
            canvas.drawOval(cx - tr, cy - tr * 0.55f, cx + tr, cy + tr * 0.55f, targetPaint);
            canvas.restore();
            targetPaint.setShader(null);
        }

        canvas.restore();
        canvas.drawCircle(cx, cy, r, ringPaint);
    }
}
