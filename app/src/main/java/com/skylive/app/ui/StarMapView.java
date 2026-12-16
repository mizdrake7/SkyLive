package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.BrightStar;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.Constellation;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.PlaceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interactive stereographic zenith planetarium projection rendering Alt/Az horizon grid,
 * ecliptic path, 49 bright stars, 9 constellations, planets, Messier DSOs, comets,
 * asteroids, and meteor radiants with tap-to-select inspection and PNG bitmap export.
 * Pre-allocates arrays and caches sky shaders for zero-jank 60-120fps animation.
 */
public final class StarMapView extends View {

    public interface OnTargetSelectedListener {
        void onTargetSelected(CelestialObject obj, HorizonPos hz);
    }

    private static final class PlottedHit {
        CelestialObject obj;
        double altDeg;
        double azDeg;
        float x;
        float y;
        float hitR;
    }

    private final SkyTheme theme;
    private final float d;
    private PlaceLocation location = SkyCatalog.LOCATION_PRESETS.get(0);
    private long utcMs = System.currentTimeMillis();
    private String selectedName = null;
    private OnTargetSelectedListener listener;

    public boolean showConstellations = true;
    public boolean showLabels = true;
    public boolean showGrid = true;
    public boolean showEcliptic = true;
    public boolean showDeepSky = true;
    public boolean showComets = true;
    public boolean showAsteroids = false;
    public boolean showMeteors = true;

    // Pre-allocated state to eliminate per-frame allocations in onDraw()
    private final List<PlottedHit> hitPool = new ArrayList<>(64);
    private int activeHitCount = 0;

    private final Map<String, Integer> starIndexById = new HashMap<>();
    private final float[] starX;
    private final float[] starY;
    private final float[] starMag;
    private final int[] starColor;
    private final boolean[] starVisible;
    private final String[] constUpperNames;
    private final List<CelestialObject> candidateObjects = new ArrayList<>(64);

    private final Paint skyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eclipticPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint constPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint objPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint cardinalPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path clipCircle = new Path();
    private final Path eclipticPath = new Path();

    private float cachedSkyW = -1f;
    private float cachedSkyH = -1f;
    private boolean cachedDaytime = false;

    public StarMapView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        int starCount = SkyCatalog.BRIGHT_STARS.size();
        starX = new float[starCount];
        starY = new float[starCount];
        starMag = new float[starCount];
        starColor = new int[starCount];
        starVisible = new boolean[starCount];
        for (int i = 0; i < starCount; i++) {
            BrightStar s = SkyCatalog.BRIGHT_STARS.get(i);
            starIndexById.put(s.id, i);
            starMag[i] = (float) s.mag;
            starColor[i] = theme.tintColor(s.color);
        }

        int constCount = SkyCatalog.CONSTELLATION_LINES.size();
        constUpperNames = new String[constCount];
        for (int i = 0; i < constCount; i++) {
            constUpperNames[i] = SkyCatalog.CONSTELLATION_LINES.get(i).name.toUpperCase(Locale.US);
        }

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1.5f * d);
        ringPaint.setColor(theme.accentSky);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * d);
        gridPaint.setColor(theme.border);

        eclipticPaint.setStyle(Paint.Style.STROKE);
        eclipticPaint.setStrokeWidth(1.4f * d);
        eclipticPaint.setColor(theme.tintColor(0x55FBBF24));
        eclipticPaint.setPathEffect(new DashPathEffect(new float[]{4f * d, 4f * d}, 0f));

        constPaint.setStyle(Paint.Style.STROKE);
        constPaint.setStrokeWidth(1f * d);
        constPaint.setColor(theme.tintColor(0x5538BDF8));

        selRingPaint.setStyle(Paint.Style.STROKE);
        selRingPaint.setStrokeWidth(1.8f * d);
        selRingPaint.setColor(theme.accentSky);
        selRingPaint.setPathEffect(new DashPathEffect(new float[]{3f * d, 3f * d}, 0f));

        textPaint.setTextSize(10f * d);
        cardinalPaint.setColor(theme.accentSky);
        cardinalPaint.setTextSize(12f * d);
        cardinalPaint.setTypeface(Typeface.DEFAULT_BOLD);
        cardinalPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setListener(OnTargetSelectedListener listener) {
        this.listener = listener;
    }

    public void setState(PlaceLocation location, long utcMs, String selectedName) {
        if (location != null) this.location = location;
        this.utcMs = utcMs;
        this.selectedName = selectedName;
        setContentDescription("Interactive zenith star map for " + this.location.name
                + (selectedName != null ? ". Selected target: " + selectedName : ". Tap any object to inspect."));
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        skyPaint.setShader(null);
        cachedSkyW = -1f;
        super.onDetachedFromWindow();
    }

    public String getSelectedName() {
        return selectedName;
    }

    public Bitmap exportToBitmap() {
        int size = Math.max(720, Math.min(getWidth(), getHeight()));
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(theme.bgRoot);
        float prevW = cachedSkyW;
        float prevH = cachedSkyH;
        cachedSkyW = -1f;
        drawDome(c, size, size);
        cachedSkyW = prevW;
        cachedSkyH = prevH;
        return bmp;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int wMode = MeasureSpec.getMode(widthMeasureSpec);
        int wSize = MeasureSpec.getSize(widthMeasureSpec);
        int fallback = Math.round(340f * d);
        int w = (wMode == MeasureSpec.UNSPECIFIED) ? fallback : wSize;
        int sz = Math.min(w, Math.round(420f * d));
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(sz, heightMeasureSpec));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            SkyTheme.requestFrameRateHigh(this, true);
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            SkyTheme.requestFrameRateHigh(this, false);
            return false;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            SkyTheme.requestFrameRateHigh(this, false);
            float tx = event.getX();
            float ty = event.getY();
            PlottedHit best = null;
            float bestDist = Float.MAX_VALUE;
            for (int i = 0; i < activeHitCount; i++) {
                PlottedHit h = hitPool.get(i);
                float dist = (float) Math.hypot(h.x - tx, h.y - ty);
                if (dist <= h.hitR && dist < bestDist) {
                    best = h;
                    bestDist = dist;
                }
            }
            if (best != null) {
                selectedName = best.obj.name;
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                postInvalidateOnAnimation();
                if (listener != null) {
                    listener.onTargetSelected(best.obj, new HorizonPos(best.altDeg, best.azDeg));
                }
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawDome(canvas, getWidth(), getHeight());
    }

    private void drawDome(Canvas canvas, float w, float h) {
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float radius = Math.min(w, h) * 0.43f;

        HorizonPos sunPos = AstronomyMath.equatorialToHorizontal(
                SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg, location.lat, location.lon, utcMs);
        boolean daytime = sunPos.altDeg > 0;
        if (cachedSkyW != w || cachedSkyH != h || cachedDaytime != daytime) {
            cachedSkyW = w;
            cachedSkyH = h;
            cachedDaytime = daytime;
            int innerCol = theme.tintColor(daytime ? 0xFF0C274D : theme.bgCanvas);
            int outerCol = theme.tintColor(daytime ? 0xFF1E3A5F : (theme.amoledBlack ? 0xFF060911 : 0xFF0B152A));
            skyPaint.setShader(new RadialGradient(cx, cy, Math.max(2f, radius), innerCol, outerCol, Shader.TileMode.CLAMP));
        }

        canvas.save();
        clipCircle.rewind();
        clipCircle.addCircle(cx, cy, radius, Path.Direction.CW);
        canvas.drawCircle(cx, cy, radius, skyPaint);
        canvas.clipPath(clipCircle);

        if (showGrid) {
            canvas.drawCircle(cx, cy, radius * (60f / 90f), gridPaint);
            canvas.drawCircle(cx, cy, radius * (30f / 90f), gridPaint);
            for (int a = 0; a < 360; a += 45) {
                double rad = Math.toRadians(a);
                canvas.drawLine(cx, cy,
                        cx - radius * (float) Math.sin(rad),
                        cy - radius * (float) Math.cos(rad), gridPaint);
            }
        }

        if (showEcliptic) {
            eclipticPath.rewind();
            boolean started = false;
            double obliq = Math.toRadians(23.439);
            for (int lon = 0; lon <= 360; lon += 4) {
                double lR = Math.toRadians(lon);
                double ra = Math.toDegrees(Math.atan2(Math.sin(lR) * Math.cos(obliq), Math.cos(lR)));
                double dec = Math.toDegrees(Math.asin(Math.sin(obliq) * Math.sin(lR)));
                HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                        AstronomyMath.norm360(ra), dec, location.lat, location.lon, utcMs);
                if (hz.altDeg >= 0) {
                    float px = projectX(cx, radius, hz.altDeg, hz.azDeg);
                    float py = projectY(cy, radius, hz.altDeg, hz.azDeg);
                    if (!started) {
                        eclipticPath.moveTo(px, py);
                        started = true;
                    } else {
                        eclipticPath.lineTo(px, py);
                    }
                } else {
                    started = false;
                }
            }
            canvas.drawPath(eclipticPath, eclipticPaint);
        }

        int starCount = SkyCatalog.BRIGHT_STARS.size();
        for (int i = 0; i < starCount; i++) {
            BrightStar s = SkyCatalog.BRIGHT_STARS.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    s.raDeg, s.decDeg, location.lat, location.lon, utcMs);
            if (hz.altDeg >= 0) {
                starVisible[i] = true;
                starX[i] = projectX(cx, radius, hz.altDeg, hz.azDeg);
                starY[i] = projectY(cy, radius, hz.altDeg, hz.azDeg);
            } else {
                starVisible[i] = false;
            }
        }

        if (showConstellations) {
            int constCount = SkyCatalog.CONSTELLATION_LINES.size();
            for (int ci = 0; ci < constCount; ci++) {
                Constellation c = SkyCatalog.CONSTELLATION_LINES.get(ci);
                float sx = 0f, sy = 0f;
                int cnt = 0;
                for (int pi = 0; pi < c.pairs.length; pi++) {
                    String[] pair = c.pairs[pi];
                    Integer ia = starIndexById.get(pair[0]);
                    Integer ib = starIndexById.get(pair[1]);
                    if (ia != null && ib != null && starVisible[ia] && starVisible[ib]) {
                        canvas.drawLine(starX[ia], starY[ia], starX[ib], starY[ib], constPaint);
                        sx += starX[ia] + starX[ib];
                        sy += starY[ia] + starY[ib];
                        cnt += 2;
                    }
                }
                if (cnt > 0 && showLabels) {
                    textPaint.setColor(theme.tintColor(0x997DD3FC));
                    textPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText(constUpperNames[ci], sx / cnt, sy / cnt - 6f * d, textPaint);
                }
            }
        }

        for (int i = 0; i < starCount; i++) {
            if (!starVisible[i]) continue;
            float sr = Math.max(1.2f * d, (3.2f - starMag[i] * 0.55f) * d);
            objPaint.setColor(starColor[i]);
            canvas.drawCircle(starX[i], starY[i], sr, objPaint);
        }

        candidateObjects.clear();
        candidateObjects.add(SkyCatalog.SUN);
        candidateObjects.add(SkyCatalog.MOON);
        candidateObjects.addAll(SkyCatalog.PLANETS);
        if (showDeepSky) candidateObjects.addAll(SkyCatalog.DEEP_SKY);
        if (showComets) candidateObjects.addAll(SkyCatalog.COMETS);
        if (showAsteroids) candidateObjects.addAll(SkyCatalog.ASTEROIDS);
        if (showMeteors) candidateObjects.addAll(SkyCatalog.METEOR_SHOWERS);

        activeHitCount = 0;
        textPaint.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i < candidateObjects.size(); i++) {
            CelestialObject obj = candidateObjects.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    obj.raDeg, obj.decDeg, location.lat, location.lon, utcMs);
            if (hz.altDeg < 0) continue;
            float px = projectX(cx, radius, hz.altDeg, hz.azDeg);
            float py = projectY(cy, radius, hz.altDeg, hz.azDeg);
            float r = ("Sun".equals(obj.name) ? 8f : "Moon".equals(obj.name) ? 7f
                    : "Planet".equals(obj.type) ? 5f : 4f) * d;

            objPaint.setColor(theme.tintColor(obj.color));
            canvas.drawCircle(px, py, r, objPaint);

            boolean isSelected = obj.name.equals(selectedName);
            if (isSelected) {
                canvas.drawCircle(px, py, r + 7f * d, selRingPaint);
            }
            if (showLabels || isSelected) {
                boolean major = "Planet".equals(obj.type) || "Sun".equals(obj.name) || "Moon".equals(obj.name);
                textPaint.setColor(major ? theme.spaceTextPrimary : theme.tintColor(obj.color));
                int paren = obj.name.indexOf(" (");
                String shortName = paren > 0 ? obj.name.substring(0, paren) : obj.name;
                canvas.drawText(shortName, px + r + 5f * d, py + 3.5f * d, textPaint);
            }

            PlottedHit hit;
            if (activeHitCount < hitPool.size()) {
                hit = hitPool.get(activeHitCount);
            } else {
                hit = new PlottedHit();
                hitPool.add(hit);
            }
            hit.obj = obj;
            hit.altDeg = hz.altDeg;
            hit.azDeg = hz.azDeg;
            hit.x = px;
            hit.y = py;
            hit.hitR = Math.max(22f * d, r + 10f * d);
            activeHitCount++;
        }

        canvas.restore();
        canvas.drawCircle(cx, cy, radius, ringPaint);

        canvas.drawText("N", cx, cy - radius - 8f * d, cardinalPaint);
        canvas.drawText("S", cx, cy + radius + 16f * d, cardinalPaint);
        canvas.drawText("E", cx - radius - 12f * d, cy + 4f * d, cardinalPaint);
        canvas.drawText("W", cx + radius + 12f * d, cy + 4f * d, cardinalPaint);
    }

    private static float projectX(float cx, float radius, double alt, double az) {
        return cx - radius * (float) ((90.0 - Math.max(0.0, alt)) / 90.0 * Math.sin(Math.toRadians(az)));
    }

    private static float projectY(float cy, float radius, double alt, double az) {
        return cy - radius * (float) ((90.0 - Math.max(0.0, alt)) / 90.0 * Math.cos(Math.toRadians(az)));
    }
}
