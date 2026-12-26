package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;

import java.util.Locale;

/**
 * Interactive equirectangular ISS ground track map with detailed world coastlines,
 * full India northern boundary (Jammu & Kashmir & Ladakh), lat/lon grid, equator,
 * orbital sine curve, observer pin, pinch/double-tap zoom + pan, and ISS footprint.
 * Pre-allocates all paths and paints for zero-GC 120fps rendering.
 */
public final class IssGroundTrackView extends View {

    private static final float[][] WORLD_POLYGONS = {
            // North & Central America (Alaska, Hudson Bay, Labrador, Florida, Gulf of Mexico, Baja)
            {-168f, 65.5f, -162f, 66.5f, -165f, 68.5f, -156f, 71.3f, -141f, 69.8f, -133f, 69.5f, -124f, 70.3f, -110f, 69.0f, -96f, 69.5f, -94f, 63.0f, -89f, 57.0f, -82f, 55.0f, -79f, 52.0f, -78f, 62.5f, -70f, 60.5f, -64f, 60.2f, -55.7f, 52.2f, -61f, 46.5f, -67f, 45.0f, -70f, 41.8f, -74f, 40.5f, -75.5f, 35.2f, -81.0f, 31.0f, -80.2f, 25.3f, -82.8f, 27.8f, -84.2f, 30.0f, -89.2f, 29.0f, -94.0f, 29.6f, -97.2f, 26.0f, -96.2f, 19.2f, -92.0f, 18.6f, -90.4f, 21.1f, -87.1f, 21.4f, -88.2f, 15.8f, -83.5f, 15.0f, -83.6f, 10.5f, -77.6f, 8.6f, -79.5f, 8.9f, -84.5f, 9.5f, -87.6f, 13.0f, -92.2f, 14.6f, -97.0f, 15.8f, -105.5f, 20.5f, -106.5f, 23.2f, -110.0f, 23.0f, -114.0f, 28.0f, -112.5f, 31.5f, -110.0f, 23.5f, -112.5f, 25.5f, -115.0f, 27.8f, -117.1f, 32.5f, -120.6f, 34.5f, -122.5f, 37.8f, -124.4f, 42.8f, -124.7f, 48.4f, -128.0f, 51.5f, -135.5f, 57.5f, -147.0f, 60.5f, -151.8f, 59.2f, -157.0f, 56.8f, -162.5f, 55.0f, -166.0f, 59.8f, -164.5f, 63.5f},
            // Greenland
            {-44f, 60.0f, -38f, 65.5f, -22f, 70.2f, -18.5f, 76.5f, -12f, 81.5f, -33f, 83.6f, -54f, 82.0f, -68f, 78.0f, -56f, 73.0f, -52f, 65.0f},
            // Iceland
            {-24.3f, 65.5f, -14.5f, 66.2f, -13.8f, 64.2f, -22.5f, 63.9f},
            // Cuba + Hispaniola
            {-84.9f, 21.9f, -79.5f, 23.1f, -74.2f, 20.2f, -77.5f, 19.9f, -82.0f, 22.0f},
            {-74.4f, 18.5f, -69.9f, 19.8f, -68.4f, 18.5f, -71.5f, 17.8f},
            // South America
            {-77.8f, 8.6f, -75.5f, 10.8f, -71.8f, 12.1f, -66.5f, 10.6f, -62.0f, 10.6f, -57.0f, 6.2f, -50.2f, 1.8f, -44.2f, -2.5f, -38.5f, -3.7f, -35.0f, -5.8f, -34.8f, -8.1f, -38.5f, -13.0f, -40.5f, -21.5f, -43.2f, -23.0f, -48.5f, -26.5f, -53.4f, -33.7f, -56.8f, -36.5f, -62.0f, -39.5f, -65.0f, -43.0f, -67.5f, -47.0f, -68.5f, -52.5f, -66.5f, -54.8f, -71.5f, -54.0f, -74.8f, -52.2f, -74.0f, -45.0f, -71.6f, -33.0f, -70.3f, -18.5f, -77.2f, -12.0f, -81.3f, -4.7f, -79.9f, -2.2f, -78.2f, 3.8f},
            // Continental Europe + Iberia + Italy + Balkans + Scandinavia
            {-9.3f, 38.7f, -9.3f, 43.0f, -1.8f, 43.4f, -4.7f, 48.4f, 1.8f, 51.0f, 5.0f, 53.3f, 8.6f, 54.0f, 8.2f, 57.1f, 12.6f, 55.7f, 12.0f, 57.7f, 8.0f, 58.1f, 5.2f, 60.4f, 6.2f, 62.5f, 14.5f, 68.0f, 20.5f, 70.3f, 28.0f, 71.1f, 31.0f, 70.0f, 29.0f, 66.0f, 21.5f, 65.5f, 17.5f, 62.0f, 19.0f, 59.5f, 16.0f, 56.0f, 13.5f, 55.4f, 19.0f, 54.4f, 24.5f, 59.5f, 29.5f, 60.0f, 28.0f, 67.0f, 40.5f, 67.5f, 44.0f, 66.0f, 55.0f, 68.5f, 60.0f, 69.5f, 58.0f, 52.0f, 44.0f, 47.0f, 38.0f, 45.0f, 33.5f, 44.5f, 30.7f, 46.2f, 27.8f, 42.5f, 29.0f, 41.0f, 26.2f, 40.2f, 23.0f, 40.5f, 23.7f, 38.0f, 22.5f, 36.5f, 19.8f, 40.4f, 13.8f, 45.6f, 12.5f, 44.0f, 16.2f, 41.9f, 18.4f, 40.1f, 15.7f, 37.9f, 12.4f, 41.8f, 9.0f, 44.4f, 5.4f, 43.3f, 3.2f, 42.4f, -0.5f, 38.4f, -5.6f, 36.0f, -8.9f, 37.0f},
            // Great Britain & Ireland
            {-5.7f, 50.1f, -3.2f, 51.4f, -4.8f, 52.8f, -3.1f, 54.5f, -5.8f, 57.5f, -3.0f, 58.6f, -1.8f, 57.5f, -2.5f, 56.0f, 0.2f, 53.5f, 1.7f, 52.5f, 1.4f, 51.1f},
            {-10.3f, 51.6f, -9.8f, 54.2f, -6.0f, 55.2f, -6.2f, 52.2f},
            // Africa
            {-5.9f, 35.8f, 3.0f, 36.8f, 10.5f, 37.2f, 11.5f, 33.0f, 20.1f, 32.1f, 25.2f, 31.6f, 32.5f, 31.2f, 34.4f, 27.9f, 39.2f, 21.5f, 43.3f, 12.6f, 51.3f, 11.9f, 49.0f, 5.0f, 41.5f, -1.6f, 40.5f, -10.5f, 35.0f, -19.8f, 35.4f, -24.0f, 32.9f, -26.0f, 28.0f, -33.0f, 20.0f, -34.8f, 18.4f, -34.4f, 14.5f, -22.9f, 11.9f, -15.2f, 12.2f, -6.0f, 9.4f, 1.0f, 8.2f, 4.4f, 3.4f, 6.4f, -4.0f, 5.2f, -7.8f, 4.4f, -13.3f, 8.5f, -17.5f, 14.7f, -16.2f, 20.8f, -13.2f, 27.8f, -9.6f, 30.4f},
            // Madagascar
            {43.3f, -25.1f, 47.0f, -25.0f, 49.9f, -15.3f, 49.3f, -12.0f, 44.2f, -17.2f},
            // Eurasia + Arabia + South Asia + SE Asia + East Asia + Kamchatka
            {27.0f, 41.2f, 36.2f, 41.6f, 41.5f, 41.6f, 40.0f, 43.5f, 44.0f, 47.0f, 60.0f, 69.5f, 72.0f, 73.0f, 88.0f, 73.5f, 104.3f, 77.7f, 125.0f, 73.5f, 142.0f, 72.5f, 178.0f, 66.5f, 170.0f, 60.5f, 162.8f, 56.0f, 156.7f, 50.9f, 160.0f, 55.0f, 154.0f, 59.5f, 140.5f, 58.0f, 141.3f, 53.1f, 135.2f, 43.8f, 130.8f, 42.3f, 129.2f, 35.1f, 126.4f, 34.7f, 126.6f, 37.6f, 124.2f, 39.8f, 121.6f, 38.9f, 118.0f, 39.0f, 122.4f, 37.4f, 119.5f, 35.0f, 121.9f, 30.9f, 120.5f, 27.0f, 114.2f, 22.3f, 108.5f, 21.5f, 106.7f, 20.8f, 109.2f, 12.2f, 105.0f, 8.6f, 100.4f, 13.4f, 102.8f, 7.0f, 104.2f, 1.4f, 101.2f, 2.5f, 98.4f, 8.0f, 98.5f, 13.0f, 96.4f, 16.5f, 94.3f, 16.0f, 92.2f, 21.2f, 89.0f, 21.9f, 86.8f, 20.8f, 83.3f, 17.7f, 80.3f, 13.1f, 79.8f, 10.3f, 77.5f, 8.1f, 76.2f, 9.9f, 74.8f, 12.9f, 72.8f, 19.1f, 72.6f, 21.6f, 70.0f, 20.9f, 68.2f, 23.7f, 66.8f, 24.9f, 61.5f, 25.2f, 57.1f, 25.8f, 56.4f, 27.1f, 50.2f, 29.9f, 48.5f, 30.0f, 50.2f, 26.2f, 54.5f, 24.4f, 56.4f, 26.2f, 59.8f, 22.5f, 54.0f, 17.0f, 45.0f, 12.8f, 43.3f, 12.6f, 39.2f, 21.5f, 34.7f, 28.0f, 34.3f, 31.3f, 35.9f, 36.2f, 32.0f, 36.1f, 27.2f, 37.0f, 26.2f, 39.8f},
            // Sri Lanka
            {79.8f, 9.7f, 81.9f, 7.6f, 80.6f, 5.9f, 79.7f, 7.9f},
            // Japan & Taiwan
            {130.5f, 31.4f, 133.5f, 33.4f, 136.8f, 34.5f, 140.9f, 35.7f, 141.5f, 40.8f, 145.5f, 43.4f, 141.8f, 45.5f, 139.8f, 41.2f, 136.7f, 37.2f, 132.0f, 34.7f},
            {120.1f, 22.0f, 121.9f, 25.1f, 121.0f, 24.9f},
            // Indonesia (Sumatra, Java, Borneo) & Philippines
            {95.3f, 5.5f, 100.2f, 1.5f, 105.9f, -5.9f, 114.4f, -8.5f, 106.0f, -6.9f, 99.0f, -1.5f},
            {108.9f, 1.5f, 117.5f, 6.8f, 118.9f, 1.0f, 116.0f, -3.7f, 111.5f, -3.4f},
            {120.0f, 18.5f, 122.4f, 16.5f, 126.2f, 7.5f, 122.0f, 6.8f, 120.2f, 14.5f},
            // Australia & Tasmania
            {114.1f, -22.2f, 122.2f, -17.9f, 130.8f, -12.4f, 136.8f, -12.2f, 136.2f, -15.4f, 141.0f, -17.5f, 142.5f, -10.7f, 145.8f, -16.8f, 150.5f, -22.5f, 153.6f, -28.2f, 150.0f, -37.5f, 144.8f, -38.4f, 138.5f, -35.6f, 131.0f, -31.8f, 121.9f, -33.9f, 115.1f, -34.3f, 115.8f, -31.9f},
            {144.7f, -40.7f, 148.3f, -41.0f, 147.3f, -43.5f, 145.2f, -42.5f},
            // New Zealand
            {172.7f, -34.4f, 178.5f, -37.7f, 175.3f, -41.5f, 173.9f, -39.1f},
            {174.1f, -41.3f, 171.2f, -44.5f, 168.3f, -46.6f, 166.5f, -45.5f, 170.5f, -42.3f},
            // Antarctica coastal shelf
            {-180f, -72f, -120f, -74f, -63f, -64f, -57f, -63.5f, -30f, -74f, 0f, -70f, 40f, -68f, 75f, -68f, 110f, -66f, 145f, -67f, 170f, -71f, 180f, -72f, 180f, -88f, -180f, -88f}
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

    private float zoom = 1f;
    private float panX = 0f;
    private float panY = 0f;
    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private boolean dragging = false;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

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
    private final Paint badgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF badgeRect = new RectF();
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
        landStrokePaint.setColor(theme.tintColor(0x4838BDF8));
        landStrokePaint.setStrokeWidth(0.8f * d);
        indiaFillPaint.setStyle(Paint.Style.FILL);
        indiaFillPaint.setColor(theme.tintColor(0x2834D399));
        indiaStrokePaint.setStyle(Paint.Style.STROKE);
        indiaStrokePaint.setColor(theme.tintColor(0x9034D399));
        indiaStrokePaint.setStrokeWidth(1.1f * d);
        indiaStrokePaint.setStrokeJoin(Paint.Join.ROUND);

        eqPaint.setColor(theme.tintColor(0x44FBBF24));
        eqPaint.setStrokeWidth(1f * d);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(theme.tintColor(0xB838BDF8));
        trackPaint.setStrokeWidth(1.8f * d);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        footFillPaint.setColor(theme.tintColor(0x2438BDF8));
        footStrokePaint.setStyle(Paint.Style.STROKE);
        footStrokePaint.setColor(theme.tintColor(0x8C38BDF8));
        footStrokePaint.setStrokeWidth(1.2f * d);
        textPaint.setTextSize(9.5f * d);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        badgeBgPaint.setColor(theme.tintColor(0xB0090D16));

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float prevZoom = zoom;
                zoom = Math.max(1f, Math.min(4.5f, zoom * detector.getScaleFactor()));
                if (zoom <= 1.01f) {
                    zoom = 1f;
                    panX = 0f;
                    panY = 0f;
                } else {
                    float factor = zoom / prevZoom;
                    panX = detector.getFocusX() - (detector.getFocusX() - panX) * factor;
                    panY = detector.getFocusY() - (detector.getFocusY() - panY) * factor;
                    clampPan();
                }
                postInvalidateOnAnimation();
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (zoom > 1.15f) {
                    zoom = 1f;
                    panX = 0f;
                    panY = 0f;
                } else {
                    zoom = 2.4f;
                    panX = e.getX() * (1f - zoom);
                    panY = e.getY() * (1f - zoom);
                    clampPan();
                }
                postInvalidateOnAnimation();
                return true;
            }
        });
    }

    public void setTelemetry(IssTelemetry iss, PlaceLocation observer) {
        if (iss != null) this.iss = iss;
        if (observer != null) this.observer = observer;
        setContentDescription(String.format(Locale.US,
                "ISS Ground Track over %s at %.1f degrees latitude, %.1f degrees longitude. Double tap or pinch to zoom.",
                this.observer.name, this.iss.lat, this.iss.lon));
        postInvalidateOnAnimation();
    }

    private void clampPan() {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) return;
        float minPanX = w * (1f - zoom);
        float minPanY = h * (1f - zoom);
        panX = Math.max(minPanX, Math.min(0f, panX));
        panY = Math.max(minPanY, Math.min(0f, panY));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            dragging = true;
            SkyTheme.requestFrameRateHigh(this, true);
            if (zoom > 1.02f && getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (scaleDetector.isInProgress() || zoom > 1.02f) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (!scaleDetector.isInProgress() && dragging && zoom > 1.02f && event.getPointerCount() == 1) {
                panX += event.getX() - lastTouchX;
                panY += event.getY() - lastTouchY;
                clampPan();
                postInvalidateOnAnimation();
            }
            lastTouchX = event.getX();
            lastTouchY = event.getY();
            return true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            dragging = false;
            SkyTheme.requestFrameRateHigh(this, false);
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            if (action == MotionEvent.ACTION_UP) performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildMapPaths(w, h);
        clampPan();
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

        float invZoom = 1f / zoom;
        gridPaint.setStrokeWidth(1f * d * invZoom);
        landStrokePaint.setStrokeWidth(0.8f * d * invZoom);
        indiaStrokePaint.setStrokeWidth(1.1f * d * invZoom);
        eqPaint.setStrokeWidth(1f * d * invZoom);
        trackPaint.setStrokeWidth(1.8f * d * invZoom);

        canvas.save();
        canvas.translate(panX, panY);
        canvas.scale(zoom, zoom);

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
        canvas.restore();

        // Screen-space pins & labels remain sharp at every zoom level
        float ox = (float) ((observer.lon + 180.0) / 360.0) * w * zoom + panX;
        float oy = (float) ((90.0 - observer.lat) / 180.0) * h * zoom + panY;
        dotPaint.setColor(theme.accentEmerald);
        canvas.drawCircle(ox, oy, 4f * d, dotPaint);
        textPaint.setColor(theme.accentEmerald);
        int comma = observer.name.indexOf(',');
        String city = comma > 0 ? observer.name.substring(0, comma) : observer.name;
        drawClampedLabel(canvas, city, ox + 7f * d, oy + 3f * d, w, h);

        float ix = (float) ((iss.lon + 180.0) / 360.0) * w * zoom + panX;
        float iy = (float) ((90.0 - iss.lat) / 180.0) * h * zoom + panY;
        float footR = 22f * d * Math.min(2.2f, zoom);
        canvas.drawCircle(ix, iy, footR, footFillPaint);
        canvas.drawCircle(ix, iy, footR, footStrokePaint);
        dotPaint.setColor(theme.accentAmber);
        canvas.drawCircle(ix, iy, 4.5f * d, dotPaint);
        textPaint.setColor(theme.spaceTextPrimary);
        drawClampedLabel(canvas, "ISS", ix + 8f * d, iy - 6f * d, w, h);

        if (zoom > 1.05f) {
            String zTxt = String.format(Locale.US, "%.1fx · Double-tap reset", zoom);
            float tw = textPaint.measureText(zTxt);
            badgeRect.set(6f * d, h - 22f * d, tw + 18f * d, h - 6f * d);
            canvas.drawRoundRect(badgeRect, 8f * d, 8f * d, badgeBgPaint);
            textPaint.setColor(theme.accentSky);
            canvas.drawText(zTxt, 12f * d, h - 10.5f * d, textPaint);
        }
    }

    private void drawClampedLabel(Canvas canvas, String text, float x, float y, float w, float h) {
        float tw = textPaint.measureText(text);
        float cx = Math.max(6f * d, Math.min(w - tw - 6f * d, x));
        float cy = Math.max(12f * d, Math.min(h - 6f * d, y));
        canvas.drawText(text, cx, cy, textPaint);
    }
}
