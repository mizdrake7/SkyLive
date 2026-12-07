package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.CelestialObject;

import java.util.List;
import java.util.Locale;

/**
 * Proportional angular diameters of Mercury through Neptune in arcseconds (″) as seen from Earth.
 */
public final class ApparentSizesView extends View {

    private final SkyTheme theme;
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sizePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF saturnRect = new RectF();

    public ApparentSizesView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(theme.tintColor(0xB8FDE68A));

        namePaint.setColor(theme.textSecondary);
        namePaint.setTextSize(10f * d);
        namePaint.setTextAlign(Paint.Align.CENTER);

        sizePaint.setColor(theme.accentSky);
        sizePaint.setTextSize(9.5f * d);
        sizePaint.setTextAlign(Paint.Align.CENTER);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        List<CelestialObject> planets = SkyCatalog.PLANETS;
        float step = w / planets.size();
        float maxR = Math.min(SkyTheme.dp(getContext(), 32), w / 16f);
        float cy = h * 0.42f;
        float d = getResources().getDisplayMetrics().density;

        for (int i = 0; i < planets.size(); i++) {
            CelestialObject p = planets.get(i);
            float cx = step * i + step * 0.5f;
            float r = Math.max(2.5f * d, (float) (p.diameterArcsec / 38.6) * maxR);

            if ("Saturn".equals(p.name)) {
                canvas.save();
                canvas.translate(cx, cy);
                canvas.rotate(-14f);
                ringPaint.setStrokeWidth(Math.max(1.4f * d, r * 0.26f));
                saturnRect.set(-r * 2.1f, -r * 0.55f, r * 2.1f, r * 0.55f);
                canvas.drawOval(saturnRect, ringPaint);
                canvas.restore();
            }

            int tinted = theme.tintColor(p.color);
            bodyPaint.setShader(new RadialGradient(
                    cx - r * 0.3f, cy - r * 0.3f, Math.max(2f, r * 1.2f),
                    new int[]{theme.tintColor(0xFFFFFFFF), tinted, theme.tintColor(0xFF0F172A)},
                    new float[]{0f, 0.4f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, bodyPaint);

            canvas.drawText(p.name.substring(0, 3), cx, h - 18f * d, namePaint);
            canvas.drawText(String.format(Locale.US, "%.1f″", p.diameterArcsec), cx, h - 5f * d, sizePaint);
        }
    }
}
