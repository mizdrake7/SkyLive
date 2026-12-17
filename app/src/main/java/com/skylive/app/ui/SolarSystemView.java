package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.skylive.app.model.SkyCatalog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure-SDK interactive 3D-projected Solar System viewer.
 * Zero allocations in onDraw()/doFrame() via pre-allocated arrays and Matrix-transformed unit shaders.
 * Supports drag-orbit, pinch-to-zoom, camera lock, and true AMOLED Black backgrounds.
 */
public final class SolarSystemView extends View implements Choreographer.FrameCallback {

    public interface OnDateUpdateListener {
        void onDateUpdated(String isoDate);
    }

    private static final class Body3D {
        final String name;
        final float orbitR;
        final float size;
        final int color;
        final double periodDays;
        final double angle0;
        final boolean hasRings;

        Body3D(String name, float orbitR, float size, int color, double periodDays, double angle0, boolean hasRings) {
            this.name = name;
            this.orbitR = orbitR;
            this.size = size;
            this.color = color;
            this.periodDays = periodDays;
            this.angle0 = angle0;
            this.hasRings = hasRings;
        }
    }

    private static final Body3D[] BODIES = {
            new Body3D("Mercury", 7.0f, 0.55f, 0xFF94A3B8, 87.97, 4.1, false),
            new Body3D("Venus", 10.5f, 0.85f, 0xFFFEF08A, 224.7, 3.6, false),
            new Body3D("Earth", 14.5f, 0.95f, 0xFF38BDF8, 365.25, 1.25, false),
            new Body3D("Mars", 19.0f, 0.72f, 0xFFF97316, 686.98, 2.3, false),
            new Body3D("Jupiter", 27.0f, 2.10f, 0xFFFDBA74, 4332.6, 2.15, false),
            new Body3D("Saturn", 36.0f, 1.75f, 0xFFFDE68A, 10759.0, 0.14, true),
            new Body3D("Uranus", 44.0f, 1.20f, 0xFF67E8F9, 30687.0, 1.07, false),
            new Body3D("Neptune", 52.0f, 1.15f, 0xFF60A5FA, 60190.0, 0.03, false)
    };

    private static final int TOTAL_BODIES = BODIES.length + 1;

    private final SkyTheme theme;
    private final float d;
    private OnDateUpdateListener dateListener;
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final Date scratchDate = new Date();
    private long lastDateDayBucket = Long.MIN_VALUE;

    private boolean active = false;
    private boolean playing = true;
    private double daysPerSec = 7.0;
    private double simDays = 0.0;
    private String lockedBody = "Sun";

    private double camTheta = 0.7;
    private double camPhi = 0.95;
    private double camDist = 62.0;
    private float lastTouchX;
    private float lastTouchY;
    private long lastFrameNs;

    private final ScaleGestureDetector scaleDetector;

    // Pre-allocated draw state (zero allocations in onDraw)
    private final Paint orbitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path orbitPath = new Path();
    private final RectF saturnRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private final RadialGradient[] bodyUnitShaders = new RadialGradient[TOTAL_BODIES];
    private final String[] namesArr = new String[TOTAL_BODIES];
    private final float[] pxArr = new float[TOTAL_BODIES];
    private final float[] pyArr = new float[TOTAL_BODIES];
    private final float[] prArr = new float[TOTAL_BODIES];
    private final double[] depthArr = new double[TOTAL_BODIES];
    private final boolean[] ringArr = new boolean[TOTAL_BODIES];
    private final int[] orderArr = new int[TOTAL_BODIES];

    public SolarSystemView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;
        isoFmt.setTimeZone(TimeZone.getTimeZone("UTC"));

        orbitPaint.setStyle(Paint.Style.STROKE);
        orbitPaint.setStrokeWidth(1f * d);
        orbitPaint.setColor(theme.tintColor(theme.amoledBlack ? 0x44334155 : 0x55334155));

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2.4f * d);
        ringPaint.setColor(theme.tintColor(0xAAFDE68A));

        labelPaint.setColor(theme.spaceTextPrimary);
        labelPaint.setTextSize(10.5f * d);
        labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        starPaint.setColor(theme.tintColor(0x44FFFFFF));

        // Pre-build unit-radius RadialGradients (scaled/translated via Matrix in onDraw)
        int sunCore = theme.tintColor(0xFFFFFBEB);
        int sunMid = theme.tintColor(0xFFFBBF24);
        int sunEdge = theme.tintColor(0x00F59E0B);
        namesArr[0] = "Sun";
        ringArr[0] = false;
        bodyUnitShaders[0] = new RadialGradient(
                0f, 0f, 1.4f,
                new int[]{sunCore, sunMid, sunEdge},
                new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP);

        int white = theme.tintColor(0xFFFFFFFF);
        int shadow = theme.tintColor(0xFF0F172A);
        for (int i = 0; i < BODIES.length; i++) {
            Body3D b = BODIES[i];
            int idx = i + 1;
            namesArr[idx] = b.name;
            ringArr[idx] = b.hasRings;
            bodyUnitShaders[idx] = new RadialGradient(
                    -0.3f, -0.3f, 1.25f,
                    new int[]{white, theme.tintColor(b.color), shadow},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        }

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                double factor = 1.0 / Math.max(0.5, Math.min(2.0, detector.getScaleFactor()));
                camDist = Math.max(10.0, Math.min(160.0, camDist * factor));
                postInvalidateOnAnimation();
                return true;
            }
        });
    }

    public void setDateListener(OnDateUpdateListener listener) {
        this.dateListener = listener;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
        if (this.active) {
            SkyTheme.requestFrameRateHigh(this, playing);
        }
        postInvalidateOnAnimation();
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setDaysPerSec(double daysPerSec) {
        this.daysPerSec = daysPerSec;
    }

    public void zoomBy(double factor) {
        camDist = Math.max(10.0, Math.min(160.0, camDist * factor));
        postInvalidateOnAnimation();
    }

    public void lockBody(String bodyName) {
        this.lockedBody = bodyName != null ? bodyName : "Sun";
        this.camDist = "Sun".equals(this.lockedBody) ? 62.0 : 16.0;
        postInvalidateOnAnimation();
    }

    public String getLockedBody() {
        return lockedBody;
    }

    public void setActive(boolean active) {
        if (active && !this.active && isAttachedToWindow()) {
            this.active = true;
            lastFrameNs = System.nanoTime();
            SkyTheme.requestFrameRateHigh(this, playing);
            Choreographer.getInstance().postFrameCallback(this);
        } else if (!active && this.active) {
            this.active = false;
            SkyTheme.requestFrameRateHigh(this, false);
            Choreographer.getInstance().removeFrameCallback(this);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(380f * d);
        setMeasuredDimension(
                resolveSize(Math.round(340f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ensureUnitShaders();
        setActive(getVisibility() == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        setActive(false);
        bodyPaint.setShader(null);
        java.util.Arrays.fill(bodyUnitShaders, null);
        super.onDetachedFromWindow();
    }

    private void ensureUnitShaders() {
        if (bodyUnitShaders[0] != null) return;
        int sunCore = theme.tintColor(0xFFFFFBEB);
        int sunMid = theme.tintColor(0xFFFBBF24);
        int sunEdge = theme.tintColor(0x00F59E0B);
        namesArr[0] = "Sun";
        ringArr[0] = false;
        bodyUnitShaders[0] = new RadialGradient(
                0f, 0f, 1.4f,
                new int[]{sunCore, sunMid, sunEdge},
                new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP);

        int white = theme.tintColor(0xFFFFFFFF);
        int shadow = theme.tintColor(0xFF0F172A);
        for (int i = 0; i < BODIES.length; i++) {
            Body3D b = BODIES[i];
            int idx = i + 1;
            namesArr[idx] = b.name;
            ringArr[idx] = b.hasRings;
            bodyUnitShaders[idx] = new RadialGradient(
                    -0.3f, -0.3f, 1.25f,
                    new int[]{white, theme.tintColor(b.color), shadow},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        }
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!active) return;
        double dtSec = Math.min(0.1, (frameTimeNanos - lastFrameNs) / 1_000_000_000.0);
        lastFrameNs = frameTimeNanos;
        if (playing) {
            simDays += dtSec * daysPerSec;
            if (dateListener != null) {
                long ms = System.currentTimeMillis() + Math.round(simDays * 86400000.0);
                long bucket = ms / 86400000L;
                if (bucket != lastDateDayBucket) {
                    lastDateDayBucket = bucket;
                    scratchDate.setTime(ms);
                    dateListener.onDateUpdated(isoFmt.format(scratchDate));
                }
            }
        }
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress() && event.getPointerCount() == 1) {
                    float dx = event.getX() - lastTouchX;
                    float dy = event.getY() - lastTouchY;
                    camTheta -= dx * 0.007;
                    camPhi = Math.max(0.15, Math.min(Math.PI - 0.15, camPhi - dy * 0.007));
                }
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                postInvalidateOnAnimation();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.drawColor(theme.bgCanvas);

        for (int i = 0; i < 65; i++) {
            float sx = (i * 137) % w;
            float sy = (i * 89) % h;
            canvas.drawCircle(sx, sy, (i % 2 == 0 ? 1.1f : 0.7f) * d, starPaint);
        }

        double targetX = 0.0, targetZ = 0.0;
        for (int i = 0; i < BODIES.length; i++) {
            Body3D b = BODIES[i];
            if (b.name.equals(lockedBody)) {
                double ang = b.angle0 + (simDays / b.periodDays) * Math.PI * 2.0;
                targetX = Math.cos(ang) * b.orbitR;
                targetZ = Math.sin(ang) * b.orbitR;
                break;
            }
        }

        double camX = targetX + camDist * Math.sin(camPhi) * Math.cos(camTheta);
        double camY = camDist * Math.cos(camPhi);
        double camZ = targetZ + camDist * Math.sin(camPhi) * Math.sin(camTheta);

        double fx = targetX - camX, fy = -camY, fz = targetZ - camZ;
        double fLen = Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= fLen; fy /= fLen; fz /= fLen;
        double rx = -fz, ry = 0.0, rz = fx;
        double rLen = Math.max(1e-6, Math.sqrt(rx * rx + rz * rz));
        rx /= rLen; rz /= rLen;
        double ux = ry * fz - rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy - ry * fx;

        float focal = Math.min(w, h) * 0.95f;
        float cx = w * 0.5f;
        float cy = h * 0.5f;

        for (int bi = 0; bi < BODIES.length; bi++) {
            Body3D b = BODIES[bi];
            orbitPath.rewind();
            boolean started = false;
            for (int i = 0; i <= 72; i++) {
                double a = (i / 72.0) * Math.PI * 2.0;
                double wx = Math.cos(a) * b.orbitR;
                double wz = Math.sin(a) * b.orbitR;
                double vx = wx - camX, vy = -camY, vz = wz - camZ;
                double depth = vx * fx + vy * fy + vz * fz;
                if (depth > 0.5) {
                    float px = cx + (float) (((vx * rx + vy * ry + vz * rz) / depth) * focal);
                    float py = cy - (float) (((vx * ux + vy * uy + vz * uz) / depth) * focal);
                    if (!started) {
                        orbitPath.moveTo(px, py);
                        started = true;
                    } else {
                        orbitPath.lineTo(px, py);
                    }
                } else {
                    started = false;
                }
            }
            canvas.drawPath(orbitPath, orbitPaint);
        }

        for (int idx = 0; idx < TOTAL_BODIES; idx++) {
            double wx = 0.0, wz = 0.0;
            float size = 3.2f;
            if (idx > 0) {
                Body3D b = BODIES[idx - 1];
                double ang = b.angle0 + (simDays / b.periodDays) * Math.PI * 2.0;
                wx = Math.cos(ang) * b.orbitR;
                wz = Math.sin(ang) * b.orbitR;
                size = b.size;
            }
            double vx = wx - camX, vy = -camY, vz = wz - camZ;
            double depth = vx * fx + vy * fy + vz * fz;
            depthArr[idx] = depth;
            orderArr[idx] = idx;
            if (depth > 0.5) {
                pxArr[idx] = cx + (float) (((vx * rx + vy * ry + vz * rz) / depth) * focal);
                pyArr[idx] = cy - (float) (((vx * ux + vy * uy + vz * uz) / depth) * focal);
                prArr[idx] = Math.max(2.6f * d, (float) ((size / depth) * focal));
            }
        }

        // Insertion sort descending by depth (zero allocations)
        for (int i = 1; i < TOTAL_BODIES; i++) {
            int key = orderArr[i];
            double keyDepth = depthArr[key];
            int j = i - 1;
            while (j >= 0 && depthArr[orderArr[j]] < keyDepth) {
                orderArr[j + 1] = orderArr[j];
                j--;
            }
            orderArr[j + 1] = key;
        }

        ensureUnitShaders();
        for (int i = 0; i < TOTAL_BODIES; i++) {
            int idx = orderArr[i];
            if (depthArr[idx] <= 0.5) continue;
            float px = pxArr[idx];
            float py = pyArr[idx];
            float r = prArr[idx];

            if (ringArr[idx]) {
                canvas.save();
                canvas.translate(px, py);
                canvas.rotate(-15f);
                saturnRect.set(-r * 2.1f, -r * 0.55f, r * 2.1f, r * 0.55f);
                canvas.drawOval(saturnRect, ringPaint);
                canvas.restore();
            }

            RadialGradient shader = bodyUnitShaders[idx];
            shaderMatrix.reset();
            shaderMatrix.setScale(r, r);
            shaderMatrix.postTranslate(px, py);
            shader.setLocalMatrix(shaderMatrix);
            bodyPaint.setShader(shader);

            float drawR = (idx == 0) ? r * 1.35f : r;
            canvas.drawCircle(px, py, drawR, bodyPaint);
            bodyPaint.setShader(null);

            float labelX = Math.max(20f * d, Math.min(w - 20f * d, px));
            float labelY = Math.min(h - 6f * d, py + r + 12f * d);
            canvas.drawText(namesArr[idx], labelX, labelY, labelPaint);
        }
    }
}
