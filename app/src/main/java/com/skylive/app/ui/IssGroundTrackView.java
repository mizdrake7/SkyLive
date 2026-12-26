package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;

/**
 * Equirectangular ISS ground track map with accurate world continent outlines,
 * full India northern boundary (Jammu & Kashmir & Ladakh), lat/lon grid, equator,
 * orbital sine curve, observer pin, and live ISS visibility footprint.
 * Pre-allocates all paths and paints for zero-GC 120fps rendering.
 */
public final class IssGroundTrackView extends View {

    private static final float[][] WORLD_POLYGONS = {
            // North & Central America
            {-168f, 65f, -162f, 70f, -140f, 70f, -125f, 71f, -95f, 70f, -82f, 64f, -64f, 60f, -55f, 52f, -66f, 44f, -75f, 35f, -81f, 25f, -83f, 29f, -90f, 29f, -97f, 26f, -96f, 19f, -87f, 21f, -83f, 10f, -78f, 8f, -85f, 10f, -92f, 15f, -105f, 20f, -110f, 24f, -117f, 32f, -124f, 40f, -125f, 49f, -136f, 58f, -152f, 60f, -162f, 55f},
            // Greenland
            {-52f, 60f, -42f, 60f, -22f, 70f, -18f, 77f, -32f, 83f, -55f, 82f, -70f, 77f, -56f, 68f},
            // South America
            {-78f, 9f, -72f, 12f, -62f, 10f, -50f, 1f, -35f, -6f, -39f, -15f, -42f, -23f, -52f, -33f, -62f, -40f, -67f, -54f, -74f, -52f, -72f, -38f, -70f, -18f, -81f, -5f, -79f, 2f},
            // Europe + Scandinavia + UK
            {-9f, 37f, -9f, 43f, -2f, 44f, -4f, 48f, 2f, 51f, 9f, 54f, 10f, 58f, 5f, 61f, 15f, 69f, 28f, 71f, 42f, 68f, 40f, 55f, 36f, 45f, 29f, 41f, 24f, 38f, 16f, 38f, 12f, 44f, 5f, 43f, -5f, 36f},
            {-6f, 50f, 1f, 51f, -2f, 58f, -7f, 57f},
            // Africa
            {-6f, 36f, 10f, 37f, 12f, 33f, 25f, 32f, 33f, 31f, 42f, 12f, 51f, 12f, 41f, -1f, 40f, -11f, 35f, -24f, 28f, -33f, 18f, -35f, 14f, -22f, 12f, -6f, 9f, 4f, 2f, 6f, -8f, 5f, -17f, 15f, -13f, 28f},
            // Madagascar
            {44f, -25f, 47f, -25f, 50f, -15f, 49f, -12f, 44f, -17f},
            // Eurasia + Arabia + South Asia + SE Asia + East Asia
            {28f, 41f, 40f, 42f, 42f, 66f, 68f, 70f, 104f, 77f, 140f, 73f, 178f, 66f, 162f, 59f, 156f, 51f, 141f, 53f, 132f, 43f, 128f, 35f, 122f, 39f, 122f, 31f, 114f, 22f, 108f, 16f, 105f, 9f, 100f, 14f, 104f, 2f, 98f, 12f, 96f, 16f, 92f, 22f, 87f, 21f, 80f, 13f, 77.5f, 8.1f, 73f, 19f, 68.2f, 23.7f, 62f, 25f, 56f, 26f, 50f, 29f, 56f, 23f, 59f, 21f, 45f, 13f, 35f, 28f, 36f, 37f},
            // Sri Lanka
            {79.8f, 9.6f, 81.8f, 7.6f, 80.5f, 6.0f, 79.7f, 7.8f},
            // Japan
            {130f, 32f, 136f, 34f, 141f, 38f, 145f, 44f, 140f, 41f, 135f, 36f},
            // Indonesia / Borneo / Sumatra
            {95f, 5f, 105f, -6f, 114f, -8f, 106f, -3f},
            {109f, 1f, 117f, 6f, 118f, -3f, 111f, -3f},
            // Australia
            {114f, -22f, 122f, -17f, 131f, -12f, 137f, -15f, 142f, -11f, 150f, -22f, 153f, -28f, 150f, -37f, 140f, -38f, 131f, -32f, 115f, -34f},
            // New Zealand
            {167f, -46f, 173f, -41f, 178f, -37f, 174f, -35f, 171f, -42f},
            // Antarctica coastal shelf
            {-180f, -72f, -120f, -74f, -60f, -65f, 0f, -70f, 60f, -68f, 120f, -67f, 180f, -72f, 180f, -88f, -180f, -88f}
    };

    // Official India outline (Survey of India northern border including full Jammu & Kashmir and Ladakh)
    private static final float[] INDIA_BOUNDARY = {
            68.2f, 23.7f, 71.1f, 24.6f, 70.2f, 27.0f, 73.9f, 30.0f, 74.6f, 31.6f,
            74.0f, 32.7f, 73.4f, 33.9f, 72.5f, 35.4f, 74.2f, 37.1f, 76.2f, 36.9f,
            78.4f, 35.6f, 79.9f, 34.2f, 79.0f, 32.5f, 78.8f, 31.3f, 80.9f, 30.1f,
            81.6f, 28.9f, 84.9f, 27.5f, 88.1f, 27.1f, 88.9f, 27.9f, 91.6f, 27.7f,
            94.8f, 29.1f, 97.4f, 28.2f, 95.4f, 26.6f, 94.6f, 24.2f, 93.0f, 22.0f,
            92.2f, 23.9f, 90.0f, 25.2f, 88.2f, 25.0f, 88.9f, 22.0f, 86.8f, 20.8f,
            83.3f, 17.7f, 80.3f, 13.1f, 79.8f, 10.3f, 77.5f, 8.1f, 76.2f, 9.9f,
            74.8f, 12.9f, 72.8f, 19.1f, 72.6f, 21.6f, 70.0f, 20.9f, 69.0f, 22.5f
    };

    private final SkyTheme theme;
    private final float d;
    private IssTelemetry iss = new IssTelemetry(28.4, 54.2, 419.8, 27585.0, "daylight", false);
    private PlaceLocation observer = SkyCatalog.LOCATION_PRESETS.get(0);

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint landFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint landStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indiaFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indiaStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eqPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint footFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint footStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path trackPath = new Path();
    private final Path worldPath = new Path();
    private final Path indiaPath = new Path();

    public IssGroundTrackView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(theme.tintColor(0x1C38BDF8));
        gridPaint.setStrokeWidth(1f * d);
        landFillPaint.setStyle(Paint.Style.FILL);
        landFillPaint.setColor(theme.tintColor(theme.amoledBlack ? 0xFF0E1726 : 0xFF102038));
        landStrokePaint.setStyle(Paint.Style.STROKE);
        landStrokePaint.setColor(theme.tintColor(0x4038BDF8));
        landStrokePaint.setStrokeWidth(0.8f * d);
        indiaFillPaint.setStyle(Paint.Style.FILL);
        indiaFillPaint.setColor(theme.tintColor(0x2834D399));
        indiaStrokePaint.setStyle(Paint.Style.STROKE);
        indiaStrokePaint.setColor(theme.tintColor(0x8834D399));
        indiaStrokePaint.setStrokeWidth(1.1f * d);
        indiaStrokePaint.setStrokeJoin(Paint.Join.ROUND);

        eqPaint.setColor(theme.tintColor(0x40FBBF24));
        eqPaint.setStrokeWidth(1f * d);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(theme.tintColor(0xB038BDF8));
        trackPaint.setStrokeWidth(1.8f * d);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        footFillPaint.setColor(theme.tintColor(0x2438BDF8));
        footStrokePaint.setStyle(Paint.Style.STROKE);
        footStrokePaint.setColor(theme.tintColor(0x8C38BDF8));
        footStrokePaint.setStrokeWidth(1.2f * d);
        textPaint.setTextSize(9.5f * d);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setTelemetry(IssTelemetry iss, PlaceLocation observer) {
        if (iss != null) this.iss = iss;
        if (observer != null) this.observer = observer;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildMapPaths(w, h);
    }

    private void rebuildMapPaths(float w, float h) {
        worldPath.rewind();
        indiaPath.rewind();
        if (w <= 0f || h <= 0f) return;

        for (float[] poly : WORLD_POLYGONS) {
            if (poly.length < 4) continue;
            worldPath.moveTo(((poly[0] + 180f) / 360f) * w, ((90f - poly[1]) / 180f) * h);
            for (int i = 2; i < poly.length; i += 2) {
                worldPath.lineTo(((poly[i] + 180f) / 360f) * w, ((90f - poly[i + 1]) / 180f) * h);
            }
            worldPath.close();
        }

        indiaPath.moveTo(((INDIA_BOUNDARY[0] + 180f) / 360f) * w, ((90f - INDIA_BOUNDARY[1]) / 180f) * h);
        for (int i = 2; i < INDIA_BOUNDARY.length; i += 2) {
            indiaPath.lineTo(((INDIA_BOUNDARY[i] + 180f) / 360f) * w, ((90f - INDIA_BOUNDARY[i + 1]) / 180f) * h);
        }
        indiaPath.close();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(196f * d);
        setMeasuredDimension(
                resolveSize(Math.round(320f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawColor(theme.bgCanvas);
        if (worldPath.isEmpty()) rebuildMapPaths(w, h);

        canvas.drawPath(worldPath, landFillPaint);
        canvas.drawPath(worldPath, landStrokePaint);
        canvas.drawPath(indiaPath, indiaFillPaint);
        canvas.drawPath(indiaPath, indiaStrokePaint);

        for (int lon = -150; lon <= 150; lon += 30) {
            float x = ((lon + 180f) / 360f) * w;
            canvas.drawLine(x, 0f, x, h, gridPaint);
        }
        for (int lat = -60; lat <= 60; lat += 30) {
            float y = ((90f - lat) / 180f) * h;
            canvas.drawLine(0f, y, w, y, gridPaint);
        }
        canvas.drawLine(0f, h * 0.5f, w, h * 0.5f, eqPaint);

        double phi0 = Math.asin(Math.max(-1.0, Math.min(1.0, iss.lat / 51.6)));
        trackPath.rewind();
        float prevX = -1f;
        for (int step = -60; step <= 120; step += 3) {
            double lon = ((iss.lon + step * 3.8 + 540.0) % 360.0) - 180.0;
            double lat = 51.6 * Math.sin(phi0 + Math.toRadians(step * 4.0));
            float x = (float) ((lon + 180.0) / 360.0) * w;
            float y = (float) ((90.0 - lat) / 180.0) * h;
            if (prevX >= 0f && Math.abs(x - prevX) < w * 0.5f) {
                trackPath.lineTo(x, y);
            } else {
                trackPath.moveTo(x, y);
            }
            prevX = x;
        }
        canvas.drawPath(trackPath, trackPaint);

        // Observer pin + clamped label
        float ox = (float) ((observer.lon + 180.0) / 360.0) * w;
        float oy = (float) ((90.0 - observer.lat) / 180.0) * h;
        dotPaint.setColor(theme.accentEmerald);
        canvas.drawCircle(ox, oy, 4f * d, dotPaint);
        textPaint.setColor(theme.accentEmerald);
        int comma = observer.name.indexOf(',');
        String city = comma > 0 ? observer.name.substring(0, comma) : observer.name;
        drawClampedLabel(canvas, city, ox + 7f * d, oy + 3f * d, w, h);

        // ISS footprint + marker + clamped label
        float ix = (float) ((iss.lon + 180.0) / 360.0) * w;
        float iy = (float) ((90.0 - iss.lat) / 180.0) * h;
        canvas.drawCircle(ix, iy, 22f * d, footFillPaint);
        canvas.drawCircle(ix, iy, 22f * d, footStrokePaint);
        dotPaint.setColor(theme.accentAmber);
        canvas.drawCircle(ix, iy, 4.5f * d, dotPaint);
        textPaint.setColor(theme.spaceTextPrimary);
        drawClampedLabel(canvas, "ISS", ix + 8f * d, iy - 6f * d, w, h);
    }

    private void drawClampedLabel(Canvas canvas, String text, float x, float y, float w, float h) {
        float tw = textPaint.measureText(text);
        float cx = Math.max(6f * d, Math.min(w - tw - 6f * d, x));
        float cy = Math.max(12f * d, Math.min(h - 6f * d, y));
        canvas.drawText(text, cx, cy, textPaint);
    }
}
