package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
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
import java.util.Map;

/**
 * Interactive stereographic zenith planetarium projection rendering Alt/Az horizon grid,
 * ecliptic path, 49 bright stars, 9 constellations, planets, Messier DSOs, comets,
 * asteroids, and meteor radiants with tap-to-select inspection and PNG bitmap export.
 */
public final class StarMapView extends View {

    public interface OnTargetSelectedListener {
        void onTargetSelected(CelestialObject obj, HorizonPos hz);
    }

    private static final class PlottedHit {
        final CelestialObject obj;
        final HorizonPos hz;
        final float x;
        final float y;
        final float hitR;

        PlottedHit(CelestialObject obj, HorizonPos hz, float x, float y, float hitR) {
            this.obj = obj;
            this.hz = hz;
            this.x = x;
            this.y = y;
            this.hitR = hitR;
        }
    }

    private final SkyTheme theme;
    private PlaceLocation location = SkyCatalog.LOCATION_PRESETS.get(0);
    private long utcMs = SkyCatalog.BASE_UTC_MS;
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

    private final List<PlottedHit> hits = new ArrayList<>();
    private final Map<String, float[]> starXY = new HashMap<>();

    private final Paint skyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eclipticPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint constPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint objPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardinalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipCircle = new Path();
    private final Path eclipticPath = new Path();

    public StarMapView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;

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
        cardinalPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setListener(OnTargetSelectedListener listener) {
        this.listener = listener;
    }

    public void setState(PlaceLocation location, long utcMs, String selectedName) {
        if (location != null) this.location = location;
        this.utcMs = utcMs;
        this.selectedName = selectedName;
        invalidate();
    }

    public String getSelectedName() {
        return selectedName;
    }

    public Bitmap exportToBitmap() {
        int size = Math.max(720, Math.min(getWidth(), getHeight()));
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(theme.bgRoot);
        drawDome(c, size, size);
        return bmp;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            float tx = event.getX();
            float ty = event.getY();
            PlottedHit best = null;
            float bestDist = Float.MAX_VALUE;
            for (PlottedHit h : hits) {
                float dist = (float) Math.hypot(h.x - tx, h.y - ty);
                if (dist <= h.hitR && dist < bestDist) {
                    best = h;
                    bestDist = dist;
                }
            }
            if (best != null) {
                selectedName = best.obj.name;
                invalidate();
                if (listener != null) listener.onTargetSelected(best.obj, best.hz);
                return true;
            }
        }
        return event.getActionMasked() == MotionEvent.ACTION_DOWN || super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawDome(canvas, getWidth(), getHeight());
    }

    private void drawDome(Canvas canvas, float w, float h) {
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float radius = Math.min(w, h) * 0.43f;

        HorizonPos sunPos = AstronomyMath.equatorialToHorizontal(
                SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg, location.lat, location.lon, utcMs);
        int innerCol = theme.tintColor(sunPos.altDeg > 0 ? 0xFF0C274D : 0xFF030712);
        int outerCol = theme.tintColor(sunPos.altDeg > 0 ? 0xFF1E3A5F : 0xFF0B152A);
        skyPaint.setShader(new RadialGradient(cx, cy, radius, innerCol, outerCol, Shader.TileMode.CLAMP));

        canvas.save();
        clipCircle.reset();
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
            eclipticPath.reset();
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

        starXY.clear();
        for (BrightStar s : SkyCatalog.BRIGHT_STARS) {
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    s.raDeg, s.decDeg, location.lat, location.lon, utcMs);
            if (hz.altDeg >= 0) {
                starXY.put(s.id, new float[]{
                        projectX(cx, radius, hz.altDeg, hz.azDeg),
                        projectY(cy, radius, hz.altDeg, hz.azDeg),
                        (float) s.mag,
                        s.color
                });
            }
        }

        if (showConstellations) {
            for (Constellation c : SkyCatalog.CONSTELLATION_LINES) {
                float sx = 0f, sy = 0f;
                int cnt = 0;
                for (String[] pair : c.pairs) {
                    float[] pa = starXY.get(pair[0]);
                    float[] pb = starXY.get(pair[1]);
                    if (pa != null && pb != null) {
                        canvas.drawLine(pa[0], pa[1], pb[0], pb[1], constPaint);
                        sx += pa[0] + pb[0];
                        sy += pa[1] + pb[1];
                        cnt += 2;
                    }
                }
                if (cnt > 0 && showLabels) {
                    textPaint.setColor(theme.tintColor(0x997DD3FC));
                    textPaint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText(c.name.toUpperCase(), sx / cnt, sy / cnt - 6f * d, textPaint);
                }
            }
        }

        for (float[] pt : starXY.values()) {
            float sr = Math.max(1.2f * d, (3.2f - pt[2] * 0.55f) * d);
            objPaint.setColor(theme.tintColor((int) pt[3]));
            canvas.drawCircle(pt[0], pt[1], sr, objPaint);
        }

        List<CelestialObject> toPlot = new ArrayList<>();
        toPlot.add(SkyCatalog.SUN);
        toPlot.add(SkyCatalog.MOON);
        toPlot.addAll(SkyCatalog.PLANETS);
        if (showDeepSky) toPlot.addAll(SkyCatalog.DEEP_SKY);
        if (showComets) toPlot.addAll(SkyCatalog.COMETS);
        if (showAsteroids) toPlot.addAll(SkyCatalog.ASTEROIDS);
        if (showMeteors) toPlot.addAll(SkyCatalog.METEOR_SHOWERS);

        hits.clear();
        textPaint.setTextAlign(Paint.Align.LEFT);
        for (CelestialObject obj : toPlot) {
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
                textPaint.setColor(major ? theme.textPrimary : theme.tintColor(obj.color));
                int paren = obj.name.indexOf(" (");
                String shortName = paren > 0 ? obj.name.substring(0, paren) : obj.name;
                canvas.drawText(shortName, px + r + 5f * d, py + 3.5f * d, textPaint);
            }
            hits.add(new PlottedHit(obj, hz, px, py, Math.max(20f * d, r + 10f * d)));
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
