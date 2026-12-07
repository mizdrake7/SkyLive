package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

import com.skylive.app.model.SkyCatalog;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure-SDK interactive 3D-projected Solar System viewer.
 * Supports touch-drag orbital camera rotation, zoom controls, variable simulation speed,
 * Saturn's ring plane, and per-planet camera lock without external 3D/WebGL libraries.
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

    private final SkyTheme theme;
    private OnDateUpdateListener dateListener;
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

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

    private final Paint orbitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path orbitPath = new Path();

    public SolarSystemView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        isoFmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        float d = context.getResources().getDisplayMetrics().density;

        orbitPaint.setStyle(Paint.Style.STROKE);
        orbitPaint.setStrokeWidth(1f * d);
        orbitPaint.setColor(theme.tintColor(0x55334155));

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2.4f * d);
        ringPaint.setColor(theme.tintColor(0xAAFDE68A));

        labelPaint.setColor(theme.textSecondary);
        labelPaint.setTextSize(10.5f * d);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        starPaint.setColor(theme.tintColor(0x44FFFFFF));
    }

    public void setDateListener(OnDateUpdateListener listener) {
        this.dateListener = listener;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setDaysPerSec(double daysPerSec) {
        this.daysPerSec = daysPerSec;
    }

    public void zoomBy(double factor) {
        camDist = Math.max(10.0, Math.min(160.0, camDist * factor));
        invalidate();
    }

    public void lockBody(String bodyName) {
        this.lockedBody = bodyName != null ? bodyName : "Sun";
        this.camDist = "Sun".equals(this.lockedBody) ? 62.0 : 16.0;
        invalidate();
    }

    public String getLockedBody() {
        return lockedBody;
    }

    public void setActive(boolean active) {
        if (active && !this.active && isAttachedToWindow()) {
            this.active = true;
            lastFrameNs = System.nanoTime();
            Choreographer.getInstance().postFrameCallback(this);
        } else if (!active && this.active) {
            this.active = false;
            Choreographer.getInstance().removeFrameCallback(this);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setActive(getVisibility() == VISIBLE);
    }

    @Override
    protected void onDetachedFromWindow() {
        setActive(false);
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!active) return;
        double dtSec = Math.min(0.1, (frameTimeNanos - lastFrameNs) / 1_000_000_000.0);
        lastFrameNs = frameTimeNanos;
        if (playing) {
            simDays += dtSec * daysPerSec;
            if (dateListener != null) {
                long ms = SkyCatalog.BASE_UTC_MS + Math.round(simDays * 86400000.0);
                dateListener.onDateUpdated(isoFmt.format(new Date(ms)));
            }
        }
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - lastTouchX;
                float dy = event.getY() - lastTouchY;
                camTheta -= dx * 0.007;
                camPhi = Math.max(0.15, Math.min(Math.PI - 0.15, camPhi - dy * 0.007));
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                invalidate();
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

        float d = getResources().getDisplayMetrics().density;
        canvas.drawColor(theme.tintColor(0xFF02040A));

        // Background starfield
        for (int i = 0; i < 65; i++) {
            float sx = (i * 137) % w;
            float sy = (i * 89) % h;
            canvas.drawCircle(sx, sy, (i % 2 == 0 ? 1.1f : 0.7f) * d, starPaint);
        }

        // Compute target center in 3D world space
        double targetX = 0.0, targetZ = 0.0;
        for (Body3D b : BODIES) {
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

        // Camera basis vectors looking at (targetX, 0, targetZ)
        double fx = targetX - camX, fy = -camY, fz = targetZ - camZ;
        double fLen = Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= fLen; fy /= fLen; fz /= fLen;
        // right = normalize(forward x up(0,1,0))
        double rx = -fz, ry = 0.0, rz = fx;
        double rLen = Math.max(1e-6, Math.sqrt(rx * rx + rz * rz));
        rx /= rLen; rz /= rLen;
        // up = right x forward
        double ux = ry * fz - rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy - ry * fx;

        float focal = Math.min(w, h) * 0.95f;
        float cx = w * 0.5f;
        float cy = h * 0.5f;

        // Draw orbital ellipses
        for (Body3D b : BODIES) {
            orbitPath.reset();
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

        // Depth-sort Sun + 8 planets back-to-front
        int total = BODIES.length + 1;
        String[] names = new String[total];
        float[] pxArr = new float[total];
        float[] pyArr = new float[total];
        float[] prArr = new float[total];
        double[] depthArr = new double[total];
        int[] colArr = new int[total];
        boolean[] ringArr = new boolean[total];

        for (int idx = 0; idx < total; idx++) {
            double wx = 0.0, wz = 0.0;
            float size = 3.2f;
            int col = 0xFFFBBF24;
            String name = "Sun";
            boolean rings = false;
            if (idx > 0) {
                Body3D b = BODIES[idx - 1];
                double ang = b.angle0 + (simDays / b.periodDays) * Math.PI * 2.0;
                wx = Math.cos(ang) * b.orbitR;
                wz = Math.sin(ang) * b.orbitR;
                size = b.size;
                col = b.color;
                name = b.name;
                rings = b.hasRings;
            }
            double vx = wx - camX, vy = -camY, vz = wz - camZ;
            double depth = vx * fx + vy * fy + vz * fz;
            names[idx] = name;
            depthArr[idx] = depth;
            colArr[idx] = col;
            ringArr[idx] = rings;
            if (depth > 0.5) {
                pxArr[idx] = cx + (float) (((vx * rx + vy * ry + vz * rz) / depth) * focal);
                pyArr[idx] = cy - (float) (((vx * ux + vy * uy + vz * uz) / depth) * focal);
                prArr[idx] = Math.max(2.5f * d, (float) ((size / depth) * focal));
            }
        }

        // Simple insertion sort by descending depth
        Integer[] order = new Integer[total];
        for (int i = 0; i < total; i++) order[i] = i;
        java.util.Arrays.sort(order, (a, b) -> Double.compare(depthArr[b], depthArr[a]));

        for (int idx : order) {
            if (depthArr[idx] <= 0.5) continue;
            float px = pxArr[idx];
            float py = pyArr[idx];
            float r = prArr[idx];
            int c = theme.tintColor(colArr[idx]);

            if ("Sun".equals(names[idx])) {
                bodyPaint.setShader(new RadialGradient(px, py, r * 1.4f,
                        new int[]{theme.tintColor(0xFFFFFBEB), c, theme.tintColor(0x00F59E0B)},
                        new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(px, py, r * 1.35f, bodyPaint);
                bodyPaint.setShader(null);
            } else {
                if (ringArr[idx]) {
                    canvas.save();
                    canvas.translate(px, py);
                    canvas.rotate(-15f);
                    canvas.drawOval(-r * 2.1f, -r * 0.55f, r * 2.1f, r * 0.55f, ringPaint);
                    canvas.restore();
                }
                bodyPaint.setShader(new RadialGradient(px - r * 0.3f, py - r * 0.3f, Math.max(2f, r * 1.2f),
                        new int[]{theme.tintColor(0xFFFFFFFF), c, theme.tintColor(0xFF0F172A)},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(px, py, r, bodyPaint);
                bodyPaint.setShader(null);
            }
            canvas.drawText(names[idx], px, py + r + 12f * d, labelPaint);
        }
    }
}
