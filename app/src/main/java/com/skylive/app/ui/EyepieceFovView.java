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
 * Simulated telescope eyepiece field-of-view reticle scaled to the computed True FOV.
 * Caches DSO radial gradient shaders and respects SkyTheme AMOLED Black backgrounds.
 */
public final class EyepieceFovView extends View {

    private final SkyTheme theme;
    private final float d;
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
    private final RectF ovalRect = new RectF();

    private Shader cachedDsoShader;
    private String cachedShaderTarget;
    private float cachedShaderRadius = -1f;

    public EyepieceFovView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        bgPaint.setColor(theme.bgCanvas);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * d);
        ringPaint.setColor(theme.border);
        starPaint.setColor(theme.tintColor(0x73FFFFFF));
        satRingPaint.setStyle(Paint.Style.STROKE);
        satRingPaint.setColor(theme.tintColor(0xFFFDE68A));
        reticlePaint.setColor(theme.tintColor(0x30EF4444));
        reticlePaint.setStrokeWidth(1f * d);
    }

    public void setTarget(String target, double tfovArcsec) {
        this.target = target != null ? target : "Jupiter";
        this.tfovArcsec = Math.max(100.0, tfovArcsec);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int sz = Math.round(180f * d);
        setMeasuredDimension(resolveSize(sz, widthMeasureSpec), resolveSize(sz, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cachedShaderRadius = -1f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = Math.min(w, h) * 0.46f;

        canvas.save();
        clipCircle.rewind();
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
            ovalRect.set(-tr * 2.1f, -tr * 0.5f, tr * 2.1f, tr * 0.5f);
            canvas.drawOval(ovalRect, satRingPaint);
            targetPaint.setShader(null);
            targetPaint.setColor(theme.tintColor(0xFFD9B36C));
            canvas.drawCircle(0f, 0f, tr, targetPaint);
            canvas.restore();
        } else if ("Moon".equals(target)) {
            targetPaint.setShader(null);
            targetPaint.setColor(theme.tintColor(0xFFCBD5E1));
            canvas.drawCircle(cx, cy, tr, targetPaint);
        } else {
            float rad = Math.max(4f, tr);
            if (cachedDsoShader == null || !target.equals(cachedShaderTarget) || Math.abs(rad - cachedShaderRadius) > 0.5f) {
                cachedShaderTarget = target;
                cachedShaderRadius = rad;
                int core = "M42".equals(target) ? theme.tintColor(0xCCF472B6) : theme.tintColor(0xD8E2E8F0);
                cachedDsoShader = new RadialGradient(cx, cy, rad, core, 0x00000000, Shader.TileMode.CLAMP);
            }
            targetPaint.setShader(cachedDsoShader);
            canvas.save();
            canvas.rotate(-22f, cx, cy);
            ovalRect.set(cx - tr, cy - tr * 0.55f, cx + tr, cy + tr * 0.55f);
            canvas.drawOval(ovalRect, targetPaint);
            canvas.restore();
            targetPaint.setShader(null);
        }

        canvas.restore();
        canvas.drawCircle(cx, cy, r, ringPaint);
    }
}
