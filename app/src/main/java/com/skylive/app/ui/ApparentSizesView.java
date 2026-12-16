package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.CelestialObject;

import java.util.List;
import java.util.Locale;

/**
 * Proportional angular diameters of Mercury through Neptune in arcseconds (″) as seen from Earth.
 * Caches RadialGradient shaders on size changes for zero-allocation 120fps drawing.
 */
public final class ApparentSizesView extends View {

    private final SkyTheme theme;
    private final float d;
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint sizePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint baselinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF saturnRect = new RectF();

    private final Shader[] planetShaders;
    private final float[] planetCx;
    private final float[] planetR;
    private final String[] shortNames;
    private final String[] sizeLabels;
    private float cachedCy;

    public ApparentSizesView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(theme.tintColor(0xB8FDE68A));

        namePaint.setColor(theme.textSecondary);
        namePaint.setTextSize(10.5f * d);
        namePaint.setTypeface(Typeface.DEFAULT_BOLD);
        namePaint.setTextAlign(Paint.Align.CENTER);

        sizePaint.setColor(theme.accentSky);
        sizePaint.setTextSize(9.5f * d);
        sizePaint.setTypeface(Typeface.MONOSPACE);
        sizePaint.setFontFeatureSettings("tnum");
        sizePaint.setTextAlign(Paint.Align.CENTER);

        baselinePaint.setColor(theme.border);
        baselinePaint.setStrokeWidth(1f * d);

        List<CelestialObject> planets = SkyCatalog.PLANETS;
        int n = planets.size();
        planetShaders = new Shader[n];
        planetCx = new float[n];
        planetR = new float[n];
        shortNames = new String[n];
        sizeLabels = new String[n];
        for (int i = 0; i < n; i++) {
            CelestialObject p = planets.get(i);
            shortNames[i] = p.name.substring(0, 3);
            sizeLabels[i] = String.format(Locale.US, "%.1f″", p.diameterArcsec);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredW = Math.round(320f * d);
        int desiredH = Math.round(156f * d);
        setMeasuredDimension(
                resolveSize(desiredW, widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;

        List<CelestialObject> planets = SkyCatalog.PLANETS;
        int n = planets.size();
        float padX = 8f * d;
        float usableW = Math.max(1f, w - padX * 2f);
        float step = usableW / n;
        float maxR = Math.min(30f * d, step * 0.42f);
        cachedCy = h * 0.41f;

        int white = theme.tintColor(0xFFFFFFFF);
        int shadow = theme.tintColor(0xFF0F172A);
        for (int i = 0; i < n; i++) {
            CelestialObject p = planets.get(i);
            float cx = padX + step * i + step * 0.5f;
            float r = Math.max(2.6f * d, (float) (p.diameterArcsec / 38.6) * maxR);
            planetCx[i] = cx;
            planetR[i] = r;
            int tinted = theme.tintColor(p.color);
            planetShaders[i] = new RadialGradient(
                    cx - r * 0.3f, cachedCy - r * 0.3f, Math.max(2f, r * 1.25f),
                    new int[]{white, tinted, shadow},
                    new float[]{0f, 0.42f, 1f},
                    Shader.TileMode.CLAMP);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawLine(8f * d, cachedCy, w - 8f * d, cachedCy, baselinePaint);

        List<CelestialObject> planets = SkyCatalog.PLANETS;
        float nameY = h - 19f * d;
        float sizeY = h - 6f * d;

        for (int i = 0; i < planets.size(); i++) {
            float cx = planetCx[i];
            float r = planetR[i];
            CelestialObject p = planets.get(i);

            if ("Saturn".equals(p.name)) {
                canvas.save();
                canvas.translate(cx, cachedCy);
                canvas.rotate(-14f);
                ringPaint.setStrokeWidth(Math.max(1.4f * d, r * 0.26f));
                saturnRect.set(-r * 2.1f, -r * 0.52f, r * 2.1f, r * 0.52f);
                canvas.drawOval(saturnRect, ringPaint);
                canvas.restore();
            }

            bodyPaint.setShader(planetShaders[i]);
            canvas.drawCircle(cx, cachedCy, r, bodyPaint);
            bodyPaint.setShader(null);

            canvas.drawText(shortNames[i], cx, nameY, namePaint);
            canvas.drawText(sizeLabels[i], cx, sizeY, sizePaint);
        }
    }
}
