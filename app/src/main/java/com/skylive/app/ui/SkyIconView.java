package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/**
 * Crisp hardware-accelerated vector Canvas icon view for SkyLive.
 * Pre-allocates all Paint, Path, and RectF instances for zero-GC 120fps rendering
 * across brand badges, planets, tabs, weather metrics, space missions, and astrology cards.
 */
public final class SkyIconView extends View {

    public enum Icon {
        BRAND_LOGO,
        TAB_OVERVIEW,
        TAB_WEATHER,
        TAB_STARMAP,
        TAB_SOLAR3D,
        TAB_SPACE_TOOLS,
        TAB_CATALOG,
        TAB_ASTROLOGY,
        SUN,
        MOON,
        PLANET_MERCURY,
        PLANET_VENUS,
        PLANET_MARS,
        PLANET_JUPITER,
        PLANET_SATURN,
        PLANET_URANUS,
        PLANET_NEPTUNE,
        TELEMETRY_CLOCK,
        HUMIDITY,
        WIND,
        CLOUD,
        UV_RAY,
        VISIBILITY,
        PRESSURE,
        RAIN,
        RADIATION,
        AIR_QUALITY,
        FORECAST_CAL,
        AURORA,
        PROBE,
        TELESCOPE,
        BORTLE,
        ECLIPSE,
        COMET,
        METEOR,
        DSO_GALAXY,
        PANCHANG,
        ELEMENTS,
        ASPECTS,
        NATAL_BIRTH,
        HOROSCOPE,
        TARGET_SKY,
        LOCATION_PIN,
        ACTION_SEARCH,
        ACTION_SETTINGS
    }

    private final SkyTheme theme;
    private Icon icon;
    private int tintColor;
    private boolean withTonalContainer;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();
    private final RectF oval2 = new RectF();

    private RadialGradient cachedSphereGrad;
    private float cachedW = -1f, cachedH = -1f;
    private Icon cachedGradIcon;
    private int cachedGradTint;

    public SkyIconView(Context ctx, SkyTheme theme, Icon icon, int tintColor, boolean withTonalContainer) {
        super(ctx);
        this.theme = theme;
        this.icon = icon;
        this.tintColor = theme.tintColor(tintColor);
        this.withTonalContainer = withTonalContainer;

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeCap(Paint.Cap.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);
        accentPaint.setStyle(Paint.Style.FILL);

        if (withTonalContainer) {
            int bg = (0x26 << 24) | (this.tintColor & 0x00FFFFFF);
            int stroke = theme.amoledBlack ? ((0x44 << 24) | (this.tintColor & 0x00FFFFFF)) : 0;
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(bg);
            if (stroke != 0) gd.setStroke(Math.max(1, SkyTheme.dp(ctx, 1)), stroke);
            setBackground(gd);
        }
    }

    public void setIcon(Icon icon, int tintColor) {
        this.icon = icon;
        this.tintColor = theme.tintColor(tintColor);
        cachedW = -1f;
        invalidate();
    }

    public void setTintColor(int tintColor) {
        this.tintColor = theme.tintColor(tintColor);
        cachedW = -1f;
        invalidate();
    }

    private RadialGradient getSphereGrad(float cx, float cy, float r, int lightCol, int darkCol) {
        if (cachedSphereGrad == null || cachedW != getWidth() || cachedH != getHeight()
                || cachedGradIcon != icon || cachedGradTint != tintColor) {
            cachedW = getWidth();
            cachedH = getHeight();
            cachedGradIcon = icon;
            cachedGradTint = tintColor;
            cachedSphereGrad = new RadialGradient(
                    cx - r * 0.34f, cy - r * 0.34f, Math.max(2f, r * 1.38f),
                    lightCol, darkCol, Shader.TileMode.CLAMP);
        }
        return cachedSphereGrad;
    }

    @Override
    protected void onDetachedFromWindow() {
        cachedSphereGrad = null;
        fillPaint.setShader(null);
        cachedW = -1f;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 2f || h <= 2f) return;

        float s = Math.min(w, h);
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float r = s * (withTonalContainer ? 0.29f : 0.38f);
        float sw = Math.max(1.4f, r * 0.17f);
        strokePaint.setStrokeWidth(sw);
        strokePaint.setColor(tintColor);
        fillPaint.setColor(tintColor);
        fillPaint.setShader(null);

        switch (icon) {
            case BRAND_LOGO:
                drawBrandLogo(canvas, cx, cy, r, sw);
                break;
            case TAB_OVERVIEW:
                drawFourPointStar(canvas, cx - r * 0.15f, cy - r * 0.08f, r * 0.85f, theme.accentSky);
                drawFourPointStar(canvas, cx + r * 0.62f, cy + r * 0.52f, r * 0.36f, theme.accentAmber);
                break;
            case TAB_WEATHER:
            case CLOUD:
                drawCloudSun(canvas, cx, cy, r, sw, icon == Icon.TAB_WEATHER);
                break;
            case TAB_STARMAP:
                drawConstellation(canvas, cx, cy, r, sw);
                break;
            case TAB_SOLAR3D:
                drawOrbitSystem(canvas, cx, cy, r, sw);
                break;
            case TAB_SPACE_TOOLS:
            case PROBE:
                drawSatelliteProbe(canvas, cx, cy, r, sw);
                break;
            case TAB_CATALOG:
            case COMET:
                drawComet(canvas, cx, cy, r, sw);
                break;
            case TAB_ASTROLOGY:
            case HOROSCOPE:
                drawZodiacWheel(canvas, cx, cy, r, sw);
                break;
            case SUN:
            case UV_RAY:
                drawSunRays(canvas, cx, cy, r, sw);
                break;
            case MOON:
                drawCrescentMoon(canvas, cx, cy, r);
                break;
            case PLANET_MERCURY:
                drawPlanetDisc(canvas, cx, cy, r, 0xFFE2E8F0, 0xFF64748B, false, false);
                break;
            case PLANET_VENUS:
                drawPlanetDisc(canvas, cx, cy, r, 0xFFFEF08A, 0xFFD97706, false, false);
                break;
            case PLANET_MARS:
                drawPlanetDisc(canvas, cx, cy, r, 0xFFFCA5A5, 0xFFB91C1C, false, false);
                break;
            case PLANET_JUPITER:
                drawPlanetDisc(canvas, cx, cy, r, 0xFFFED7AA, 0xFFC2410C, true, false);
                break;
            case PLANET_SATURN:
                drawRingedPlanet(canvas, cx, cy, r, 0xFFFEF3C7, 0xFFD97706, 0xFFFDE68A, -22f);
                break;
            case PLANET_URANUS:
                drawRingedPlanet(canvas, cx, cy, r, 0xFFCFFAFE, 0xFF0891B2, 0xFFA5F3FC, 68f);
                break;
            case PLANET_NEPTUNE:
                drawPlanetDisc(canvas, cx, cy, r, 0xFF93C5FD, 0xFF1D4ED8, false, false);
                break;
            case TELEMETRY_CLOCK:
                drawClock(canvas, cx, cy, r, sw);
                break;
            case HUMIDITY:
                drawDroplet(canvas, cx, cy, r);
                break;
            case WIND:
                drawWindWaves(canvas, cx, cy, r, sw);
                break;
            case VISIBILITY:
                drawEye(canvas, cx, cy, r, sw);
                break;
            case PRESSURE:
                drawGauge(canvas, cx, cy, r, sw);
                break;
            case RAIN:
                drawRain(canvas, cx, cy, r, sw);
                break;
            case RADIATION:
                drawRadiation(canvas, cx, cy, r, sw);
                break;
            case AIR_QUALITY:
                drawAirLeaf(canvas, cx, cy, r, sw);
                break;
            case FORECAST_CAL:
                drawCalendar(canvas, cx, cy, r, sw);
                break;
            case AURORA:
                drawAurora(canvas, cx, cy, r, sw);
                break;
            case TELESCOPE:
                drawTelescope(canvas, cx, cy, r, sw);
                break;
            case BORTLE:
                drawBortleNight(canvas, cx, cy, r);
                break;
            case ECLIPSE:
                drawEclipse(canvas, cx, cy, r, sw);
                break;
            case METEOR:
                drawMeteor(canvas, cx, cy, r, sw);
                break;
            case DSO_GALAXY:
                drawSpiralGalaxy(canvas, cx, cy, r, sw);
                break;
            case PANCHANG:
                drawSolarLotus(canvas, cx, cy, r, sw);
                break;
            case ELEMENTS:
                drawElementsTriad(canvas, cx, cy, r, sw);
                break;
            case ASPECTS:
                drawAspectsTriangle(canvas, cx, cy, r, sw);
                break;
            case NATAL_BIRTH:
                drawFourPointStar(canvas, cx, cy, r * 0.95f, tintColor);
                break;
            case TARGET_SKY:
                drawCrosshair(canvas, cx, cy, r, sw);
                break;
            case LOCATION_PIN:
                drawPin(canvas, cx, cy, r, sw);
                break;
            case ACTION_SEARCH:
                drawSearch(canvas, cx, cy, r, sw);
                break;
            case ACTION_SETTINGS:
                drawGear(canvas, cx, cy, r, sw);
                break;
        }
        // Vector Canvas icons rendered cleanly above
    }

    private void drawBrandLogo(Canvas canvas, float cx, float cy, float r, float sw) {
        // Orbit ring
        canvas.save();
        canvas.rotate(-26f, cx, cy);
        ringPaint.setStrokeWidth(sw * 0.9f);
        ringPaint.setColor(theme.accentSky);
        oval.set(cx - r * 1.15f, cy - r * 0.42f, cx + r * 1.15f, cy + r * 0.42f);
        canvas.drawOval(oval, ringPaint);
        canvas.restore();

        // Crescent Moon
        drawCrescentMoon(canvas, cx - r * 0.1f, cy + r * 0.05f, r * 0.72f);

        // Bright North Star
        drawFourPointStar(canvas, cx + r * 0.56f, cy - r * 0.52f, r * 0.42f, theme.accentAmber);
    }

    private void drawFourPointStar(Canvas canvas, float cx, float cy, float r, int col) {
        fillPaint.setShader(null);
        fillPaint.setColor(theme.tintColor(col));
        float inner = r * 0.28f;
        path.rewind();
        path.moveTo(cx, cy - r);
        path.quadTo(cx + inner * 0.35f, cy - inner * 0.35f, cx + r, cy);
        path.quadTo(cx + inner * 0.35f, cy + inner * 0.35f, cx, cy + r);
        path.quadTo(cx - inner * 0.35f, cy + inner * 0.35f, cx - r, cy);
        path.quadTo(cx - inner * 0.35f, cy - inner * 0.35f, cx, cy - r);
        path.close();
        canvas.drawPath(path, fillPaint);
    }

    private void drawCrescentMoon(Canvas canvas, float cx, float cy, float r) {
        accentPaint.setColor(tintColor);
        canvas.drawCircle(cx, cy, r * 0.88f, accentPaint);
        accentPaint.setColor(withTonalContainer ? theme.bgCard : theme.bgHeader);
        canvas.drawCircle(cx + r * 0.42f, cy - r * 0.24f, r * 0.74f, accentPaint);
    }

    private void drawSunRays(Canvas canvas, float cx, float cy, float r, float sw) {
        fillPaint.setShader(getSphereGrad(cx, cy, r * 0.54f,
                theme.tintColor(0xFFFEF08A), tintColor));
        canvas.drawCircle(cx, cy, r * 0.54f, fillPaint);
        fillPaint.setShader(null);
        strokePaint.setStrokeWidth(sw * 0.9f);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI * 0.25;
            float x1 = cx + (float) Math.cos(ang) * (r * 0.72f);
            float y1 = cy + (float) Math.sin(ang) * (r * 0.72f);
            float x2 = cx + (float) Math.cos(ang) * (r * 1.02f);
            float y2 = cy + (float) Math.sin(ang) * (r * 1.02f);
            canvas.drawLine(x1, y1, x2, y2, strokePaint);
        }
    }

    private void drawCloudSun(Canvas canvas, float cx, float cy, float r, float sw, boolean showSun) {
        if (showSun) {
            fillPaint.setShader(null);
            fillPaint.setColor(theme.accentAmber);
            canvas.drawCircle(cx + r * 0.42f, cy - r * 0.35f, r * 0.38f, fillPaint);
        }
        fillPaint.setShader(null);
        fillPaint.setColor(tintColor);
        path.rewind();
        float baseY = cy + r * 0.52f;
        path.addRoundRect(cx - r * 0.85f, cy - r * 0.05f, cx + r * 0.78f, baseY, r * 0.28f, r * 0.28f, Path.Direction.CW);
        canvas.drawPath(path, fillPaint);
        canvas.drawCircle(cx - r * 0.24f, cy - r * 0.06f, r * 0.44f, fillPaint);
        canvas.drawCircle(cx + r * 0.30f, cy + r * 0.06f, r * 0.34f, fillPaint);
    }

    private void drawConstellation(Canvas canvas, float cx, float cy, float r, float sw) {
        float x1 = cx - r * 0.72f, y1 = cy + r * 0.36f;
        float x2 = cx - r * 0.12f, y2 = cy - r * 0.62f;
        float x3 = cx + r * 0.75f, y3 = cy - r * 0.20f;
        float x4 = cx + r * 0.34f, y4 = cy + r * 0.65f;
        strokePaint.setStrokeWidth(sw * 0.75f);
        canvas.drawLine(x1, y1, x2, y2, strokePaint);
        canvas.drawLine(x2, y2, x3, y3, strokePaint);
        canvas.drawLine(x3, y3, x4, y4, strokePaint);
        canvas.drawLine(x4, y4, x2, y2, strokePaint);

        float dotR = Math.max(2f, r * 0.16f);
        fillPaint.setColor(theme.textPrimary);
        canvas.drawCircle(x1, y1, dotR, fillPaint);
        canvas.drawCircle(x2, y2, dotR * 1.25f, fillPaint);
        canvas.drawCircle(x3, y3, dotR, fillPaint);
        canvas.drawCircle(x4, y4, dotR * 0.9f, fillPaint);
    }

    private void drawOrbitSystem(Canvas canvas, float cx, float cy, float r, float sw) {
        canvas.save();
        canvas.rotate(-22f, cx, cy);
        ringPaint.setStrokeWidth(sw * 0.8f);
        ringPaint.setColor(tintColor);
        oval.set(cx - r, cy - r * 0.44f, cx + r, cy + r * 0.44f);
        canvas.drawOval(oval, ringPaint);
        canvas.restore();

        fillPaint.setShader(getSphereGrad(cx, cy, r * 0.42f, theme.tintColor(0xFFFEF08A), theme.accentAmber));
        canvas.drawCircle(cx, cy, r * 0.38f, fillPaint);
        fillPaint.setShader(null);
        fillPaint.setColor(tintColor);
        canvas.drawCircle(cx + r * 0.72f, cy - r * 0.26f, r * 0.17f, fillPaint);
    }

    private void drawPlanetDisc(Canvas canvas, float cx, float cy, float r,
                                int lightCol, int darkCol, boolean jupiterBands, boolean unused) {
        int l = theme.tintColor(lightCol);
        int d = theme.tintColor(darkCol);
        fillPaint.setShader(getSphereGrad(cx, cy, r * 0.92f, l, d));
        canvas.drawCircle(cx, cy, r * 0.92f, fillPaint);
        fillPaint.setShader(null);
        if (jupiterBands) {
            canvas.save();
            path.rewind();
            path.addCircle(cx, cy, r * 0.92f, Path.Direction.CW);
            canvas.clipPath(path);
            accentPaint.setColor(theme.tintColor(0xAA9A3412));
            canvas.drawRect(cx - r, cy - r * 0.42f, cx + r, cy - r * 0.20f, accentPaint);
            canvas.drawRect(cx - r, cy + r * 0.14f, cx + r, cy + r * 0.36f, accentPaint);
            accentPaint.setColor(theme.tintColor(0xFFDC2626));
            oval.set(cx + r * 0.08f, cy + r * 0.12f, cx + r * 0.56f, cy + r * 0.42f);
            canvas.drawOval(oval, accentPaint);
            canvas.restore();
        }
    }

    private void drawRingedPlanet(Canvas canvas, float cx, float cy, float r,
                                  int lightCol, int darkCol, int ringCol, float tiltDeg) {
        float pr = r * 0.66f;
        canvas.save();
        canvas.rotate(tiltDeg, cx, cy);
        ringPaint.setColor(theme.tintColor(ringCol));
        ringPaint.setStrokeWidth(Math.max(1.8f, r * 0.15f));
        oval.set(cx - r * 1.18f, cy - r * 0.36f, cx + r * 1.18f, cy + r * 0.36f);
        // Back half of ring
        canvas.drawArc(oval, 180f, 180f, false, ringPaint);
        canvas.restore();

        fillPaint.setShader(getSphereGrad(cx, cy, pr, theme.tintColor(lightCol), theme.tintColor(darkCol)));
        canvas.drawCircle(cx, cy, pr, fillPaint);
        fillPaint.setShader(null);

        canvas.save();
        canvas.rotate(tiltDeg, cx, cy);
        // Front half of ring overlaps sphere
        canvas.drawArc(oval, 0f, 180f, false, ringPaint);
        canvas.restore();
    }

    private void drawSatelliteProbe(Canvas canvas, float cx, float cy, float r, float sw) {
        canvas.save();
        canvas.rotate(-35f, cx, cy);
        fillPaint.setColor(theme.accentSky);
        // Solar wings
        oval.set(cx - r * 1.05f, cy - r * 0.22f, cx - r * 0.28f, cy + r * 0.22f);
        canvas.drawRoundRect(oval, 2f, 2f, fillPaint);
        oval.set(cx + r * 0.28f, cy - r * 0.22f, cx + r * 1.05f, cy + r * 0.22f);
        canvas.drawRoundRect(oval, 2f, 2f, fillPaint);
        // Central body
        fillPaint.setColor(theme.textPrimary);
        oval.set(cx - r * 0.22f, cy - r * 0.30f, cx + r * 0.22f, cy + r * 0.30f);
        canvas.drawRoundRect(oval, 3f, 3f, fillPaint);
        canvas.restore();
    }

    private void drawComet(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.9f);
        strokePaint.setColor(tintColor);
        canvas.drawLine(cx - r * 0.12f, cy + r * 0.12f, cx + r * 0.92f, cy - r * 0.85f, strokePaint);
        strokePaint.setColor((0x88 << 24) | (tintColor & 0x00FFFFFF));
        canvas.drawLine(cx - r * 0.18f, cy + r * 0.32f, cx + r * 0.82f, cy - r * 0.28f, strokePaint);
        fillPaint.setShader(getSphereGrad(cx - r * 0.32f, cy + r * 0.32f, r * 0.36f,
                Color.WHITE, tintColor));
        canvas.drawCircle(cx - r * 0.32f, cy + r * 0.32f, r * 0.36f, fillPaint);
        fillPaint.setShader(null);
    }

    private void drawZodiacWheel(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.85f);
        canvas.drawCircle(cx, cy, r * 0.88f, strokePaint);
        canvas.drawCircle(cx, cy, r * 0.42f, strokePaint);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0;
            float dx = (float) Math.cos(ang);
            float dy = (float) Math.sin(ang);
            canvas.drawLine(cx + dx * r * 0.42f, cy + dy * r * 0.42f,
                    cx + dx * r * 0.88f, cy + dy * r * 0.88f, strokePaint);
        }
    }

    private void drawClock(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.9f);
        canvas.drawCircle(cx, cy, r * 0.88f, strokePaint);
        canvas.drawLine(cx, cy, cx, cy - r * 0.48f, strokePaint);
        canvas.drawLine(cx, cy, cx + r * 0.42f, cy + r * 0.18f, strokePaint);
    }

    private void drawDroplet(Canvas canvas, float cx, float cy, float r) {
        path.rewind();
        path.moveTo(cx, cy - r * 0.92f);
        path.cubicTo(cx + r * 0.85f, cy - r * 0.05f, cx + r * 0.78f, cy + r * 0.92f, cx, cy + r * 0.92f);
        path.cubicTo(cx - r * 0.78f, cy + r * 0.92f, cx - r * 0.85f, cy - r * 0.05f, cx, cy - r * 0.92f);
        path.close();
        canvas.drawPath(path, fillPaint);
    }

    private void drawWindWaves(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.9f);
        canvas.drawLine(cx - r * 0.85f, cy - r * 0.36f, cx + r * 0.45f, cy - r * 0.36f, strokePaint);
        oval.set(cx + r * 0.18f, cy - r * 0.74f, cx + r * 0.72f, cy - r * 0.36f);
        canvas.drawArc(oval, -90f, 180f, false, strokePaint);

        canvas.drawLine(cx - r * 0.85f, cy + r * 0.04f, cx + r * 0.85f, cy + r * 0.04f, strokePaint);

        canvas.drawLine(cx - r * 0.55f, cy + r * 0.44f, cx + r * 0.35f, cy + r * 0.44f, strokePaint);
        oval2.set(cx + r * 0.10f, cy + r * 0.44f, cx + r * 0.62f, cy + r * 0.78f);
        canvas.drawArc(oval2, -90f, 180f, false, strokePaint);
    }

    private void drawEye(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.9f);
        path.rewind();
        path.moveTo(cx - r * 0.95f, cy);
        path.quadTo(cx, cy - r * 0.95f, cx + r * 0.95f, cy);
        path.quadTo(cx, cy + r * 0.95f, cx - r * 0.95f, cy);
        path.close();
        canvas.drawPath(path, strokePaint);
        canvas.drawCircle(cx, cy, r * 0.32f, fillPaint);
    }

    private void drawGauge(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.95f);
        oval.set(cx - r * 0.85f, cy - r * 0.70f, cx + r * 0.85f, cy + r * 0.95f);
        canvas.drawArc(oval, 195f, 150f, false, strokePaint);
        canvas.drawLine(cx, cy + r * 0.25f, cx + r * 0.48f, cy - r * 0.35f, strokePaint);
        canvas.drawCircle(cx, cy + r * 0.25f, r * 0.16f, fillPaint);
    }

    private void drawRain(Canvas canvas, float cx, float cy, float r, float sw) {
        drawCloudSun(canvas, cx, cy - r * 0.18f, r * 0.82f, sw, false);
        strokePaint.setStrokeWidth(sw * 0.85f);
        canvas.drawLine(cx - r * 0.38f, cy + r * 0.48f, cx - r * 0.54f, cy + r * 0.88f, strokePaint);
        canvas.drawLine(cx + r * 0.04f, cy + r * 0.48f, cx - r * 0.12f, cy + r * 0.88f, strokePaint);
        canvas.drawLine(cx + r * 0.46f, cy + r * 0.48f, cx + r * 0.30f, cy + r * 0.88f, strokePaint);
    }

    private void drawRadiation(Canvas canvas, float cx, float cy, float r, float sw) {
        canvas.drawCircle(cx, cy, r * 0.24f, fillPaint);
        strokePaint.setStrokeWidth(sw);
        oval.set(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f);
        canvas.drawArc(oval, -20f, 60f, false, strokePaint);
        canvas.drawArc(oval, 100f, 60f, false, strokePaint);
        canvas.drawArc(oval, 220f, 60f, false, strokePaint);
    }

    private void drawAirLeaf(Canvas canvas, float cx, float cy, float r, float sw) {
        path.rewind();
        path.moveTo(cx - r * 0.68f, cy + r * 0.68f);
        path.cubicTo(cx - r * 0.72f, cy - r * 0.68f, cx + r * 0.72f, cy - r * 0.72f, cx + r * 0.78f, cy - r * 0.78f);
        path.cubicTo(cx + r * 0.72f, cy + r * 0.72f, cx - r * 0.20f, cy + r * 0.78f, cx - r * 0.68f, cy + r * 0.68f);
        path.close();
        canvas.drawPath(path, fillPaint);
        strokePaint.setColor(withTonalContainer ? theme.bgCard : theme.bgHeader);
        strokePaint.setStrokeWidth(sw * 0.8f);
        canvas.drawLine(cx - r * 0.68f, cy + r * 0.68f, cx + r * 0.42f, cy - r * 0.42f, strokePaint);
    }

    private void drawCalendar(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.88f);
        oval.set(cx - r * 0.82f, cy - r * 0.68f, cx + r * 0.82f, cy + r * 0.82f);
        canvas.drawRoundRect(oval, r * 0.22f, r * 0.22f, strokePaint);
        canvas.drawLine(cx - r * 0.82f, cy - r * 0.24f, cx + r * 0.82f, cy - r * 0.24f, strokePaint);
        canvas.drawLine(cx - r * 0.40f, cy - r * 0.90f, cx - r * 0.40f, cy - r * 0.54f, strokePaint);
        canvas.drawLine(cx + r * 0.40f, cy - r * 0.90f, cx + r * 0.40f, cy - r * 0.54f, strokePaint);
    }

    private void drawAurora(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw);
        for (int row = -1; row <= 1; row++) {
            float y = cy + row * r * 0.42f;
            path.rewind();
            path.moveTo(cx - r * 0.88f, y);
            path.cubicTo(cx - r * 0.3f, y - r * 0.35f, cx + r * 0.3f, y + r * 0.35f, cx + r * 0.88f, y);
            canvas.drawPath(path, strokePaint);
        }
    }

    private void drawTelescope(Canvas canvas, float cx, float cy, float r, float sw) {
        canvas.save();
        canvas.rotate(-28f, cx, cy);
        oval.set(cx - r * 0.95f, cy - r * 0.24f, cx + r * 0.72f, cy + r * 0.24f);
        canvas.drawRoundRect(oval, r * 0.12f, r * 0.12f, fillPaint);
        canvas.restore();
        strokePaint.setStrokeWidth(sw * 0.9f);
        canvas.drawLine(cx, cy + r * 0.08f, cx - r * 0.48f, cy + r * 0.90f, strokePaint);
        canvas.drawLine(cx, cy + r * 0.08f, cx + r * 0.48f, cy + r * 0.90f, strokePaint);
    }

    private void drawBortleNight(Canvas canvas, float cx, float cy, float r) {
        fillPaint.setShader(getSphereGrad(cx, cy, r * 0.92f, tintColor, theme.tintColor(0xFF1E1B4B)));
        canvas.drawCircle(cx, cy, r * 0.92f, fillPaint);
        fillPaint.setShader(null);
        drawFourPointStar(canvas, cx - r * 0.24f, cy - r * 0.18f, r * 0.36f, theme.textPrimary);
        fillPaint.setColor(theme.accentAmber);
        canvas.drawCircle(cx + r * 0.38f, cy + r * 0.24f, r * 0.14f, fillPaint);
    }

    private void drawEclipse(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 1.1f);
        canvas.drawCircle(cx, cy, r * 0.82f, strokePaint);
        fillPaint.setColor(theme.bgCanvas);
        canvas.drawCircle(cx - r * 0.10f, cy, r * 0.68f, fillPaint);
    }

    private void drawMeteor(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.9f);
        canvas.drawLine(cx - r * 0.65f, cy + r * 0.65f, cx + r * 0.78f, cy - r * 0.78f, strokePaint);
        fillPaint.setColor(theme.textPrimary);
        canvas.drawCircle(cx - r * 0.65f, cy + r * 0.65f, r * 0.24f, fillPaint);
        fillPaint.setColor(theme.accentAmber);
        canvas.drawCircle(cx + r * 0.15f, cy - r * 0.60f, r * 0.12f, fillPaint);
    }

    private void drawSpiralGalaxy(Canvas canvas, float cx, float cy, float r, float sw) {
        canvas.save();
        canvas.rotate(-28f, cx, cy);
        strokePaint.setStrokeWidth(sw * 0.8f);
        oval.set(cx - r * 0.92f, cy - r * 0.42f, cx + r * 0.92f, cy + r * 0.42f);
        canvas.drawOval(oval, strokePaint);
        canvas.restore();
        fillPaint.setColor(theme.textPrimary);
        canvas.drawCircle(cx, cy, r * 0.28f, fillPaint);
    }

    private void drawSolarLotus(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.82f);
        canvas.drawCircle(cx, cy, r * 0.78f, strokePaint);
        drawFourPointStar(canvas, cx, cy, r * 0.56f, tintColor);
    }

    private void drawElementsTriad(Canvas canvas, float cx, float cy, float r, float sw) {
        fillPaint.setColor(theme.accentAmber);
        canvas.drawCircle(cx, cy - r * 0.48f, r * 0.30f, fillPaint);
        fillPaint.setColor(theme.accentEmerald);
        canvas.drawCircle(cx - r * 0.48f, cy + r * 0.38f, r * 0.30f, fillPaint);
        fillPaint.setColor(theme.accentSky);
        canvas.drawCircle(cx + r * 0.48f, cy + r * 0.38f, r * 0.30f, fillPaint);
    }

    private void drawAspectsTriangle(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.88f);
        path.rewind();
        path.moveTo(cx, cy - r * 0.85f);
        path.lineTo(cx + r * 0.76f, cy + r * 0.65f);
        path.lineTo(cx - r * 0.76f, cy + r * 0.65f);
        path.close();
        canvas.drawPath(path, strokePaint);
        canvas.drawCircle(cx, cy + r * 0.14f, r * 0.22f, strokePaint);
    }

    private void drawCrosshair(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.85f);
        canvas.drawCircle(cx, cy, r * 0.68f, strokePaint);
        canvas.drawLine(cx - r * 0.96f, cy, cx - r * 0.34f, cy, strokePaint);
        canvas.drawLine(cx + r * 0.34f, cy, cx + r * 0.96f, cy, strokePaint);
        canvas.drawLine(cx, cy - r * 0.96f, cx, cy - r * 0.34f, strokePaint);
        canvas.drawLine(cx, cy + r * 0.34f, cx, cy + r * 0.96f, strokePaint);
    }

    private void drawPin(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.88f);
        canvas.drawCircle(cx, cy - r * 0.20f, r * 0.54f, strokePaint);
        canvas.drawCircle(cx, cy - r * 0.20f, r * 0.20f, fillPaint);
    }

    private void drawSearch(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 1.05f);
        float gx = cx - r * 0.14f;
        float gy = cy - r * 0.14f;
        float gr = r * 0.58f;
        canvas.drawCircle(gx, gy, gr, strokePaint);
        float diag = (float) (gr * 0.72f);
        canvas.drawLine(gx + diag, gy + diag, cx + r * 0.86f, cy + r * 0.86f, strokePaint);
    }

    private void drawGear(Canvas canvas, float cx, float cy, float r, float sw) {
        strokePaint.setStrokeWidth(sw * 0.95f);
        canvas.drawCircle(cx, cy, r * 0.62f, strokePaint);
        canvas.drawCircle(cx, cy, r * 0.25f, strokePaint);
        for (int i = 0; i < 8; i++) {
            double ang = i * Math.PI * 0.25;
            float dx = (float) Math.cos(ang);
            float dy = (float) Math.sin(ang);
            canvas.drawLine(cx + dx * r * 0.66f, cy + dy * r * 0.66f,
                    cx + dx * r * 0.94f, cy + dy * r * 0.94f, strokePaint);
        }
    }
}
