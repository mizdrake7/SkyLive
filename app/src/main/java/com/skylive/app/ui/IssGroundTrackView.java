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
 * Equirectangular ISS ground track map with lat/lon grid, equator, orbital sine curve,
 * observer pin, and live ISS visibility footprint. Syncs with SkyTheme AMOLED Black.
 */
public final class IssGroundTrackView extends View {

    private final SkyTheme theme;
    private final float d;
    private IssTelemetry iss = new IssTelemetry(28.4, 54.2, 419.8, 27585.0, "daylight", false);
    private PlaceLocation observer = SkyCatalog.LOCATION_PRESETS.get(0);

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint eqPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint footFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint footStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path trackPath = new Path();

    public IssGroundTrackView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(theme.tintColor(0x2038BDF8));
        gridPaint.setStrokeWidth(1f * d);
        eqPaint.setColor(theme.tintColor(0x40FBBF24));
        eqPaint.setStrokeWidth(1f * d);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setColor(theme.tintColor(0x9938BDF8));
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
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(190f * d);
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
