package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import com.skylive.app.model.SkyModels.HourlyPoint;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Interactive 24-hour forecast curve chart supporting Temp, Clouds, Rain %, Wind, and UV modes
 * with touch scrubbing readout.
 */
public final class HourlyChartView extends View {

    public enum Mode { TEMP, CLOUD, RAIN, WIND, UV }

    private final SkyTheme theme;
    private List<HourlyPoint> points = Collections.emptyList();
    private Mode mode = Mode.TEMP;
    private boolean useFahrenheit = false;
    private int selectedIdx = -1;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scrubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    public HourlyChartView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;
        gridPaint.setColor(theme.border);
        gridPaint.setStrokeWidth(1f * d);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f * d);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        labelPaint.setColor(theme.textMuted);
        labelPaint.setTextSize(10f * d);
        scrubPaint.setColor(theme.textPrimary);
        scrubPaint.setStrokeWidth(1f * d);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setData(List<HourlyPoint> points, Mode mode, boolean useFahrenheit) {
        this.points = points != null ? points : Collections.emptyList();
        this.mode = mode;
        this.useFahrenheit = useFahrenheit;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points.isEmpty()) return super.onTouchEvent(event);
        float d = getResources().getDisplayMetrics().density;
        float padL = 34f * d;
        float padR = 14f * d;
        float pw = Math.max(1f, getWidth() - padL - padR);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float frac = Math.max(0f, Math.min(1f, (event.getX() - padL) / pw));
                selectedIdx = Math.round(frac * (points.size() - 1));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                selectedIdx = -1;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private double valueFor(HourlyPoint p) {
        switch (mode) {
            case CLOUD: return p.cloudCover;
            case RAIN: return p.precipProb;
            case WIND: return p.windKmh;
            case UV: return p.uvIndex;
            case TEMP:
            default:
                return useFahrenheit ? (p.tempC * 9.0 / 5.0 + 32.0) : p.tempC;
        }
    }

    private int colorForMode() {
        switch (mode) {
            case CLOUD: return theme.tintColor(0xFF94A3B8);
            case RAIN: return theme.accentSky;
            case WIND: return theme.accentEmerald;
            case UV: return theme.accentPurple;
            case TEMP:
            default: return theme.accentAmber;
        }
    }

    private String unitForMode() {
        switch (mode) {
            case CLOUD:
            case RAIN: return "%";
            case WIND: return " km/h";
            case UV: return "";
            case TEMP:
            default: return useFahrenheit ? "°F" : "°C";
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0 || points.isEmpty()) return;

        float d = getResources().getDisplayMetrics().density;
        float padL = 34f * d;
        float padR = 14f * d;
        float padT = 22f * d;
        float padB = 24f * d;
        float pw = w - padL - padR;
        float ph = h - padT - padB;

        double minV = Double.MAX_VALUE;
        double maxV = -Double.MAX_VALUE;
        for (HourlyPoint p : points) {
            double v = valueFor(p);
            if (v < minV) minV = v;
            if (v > maxV) maxV = v;
        }
        if (maxV < minV + 1.0) maxV = minV + 1.0;

        labelPaint.setTextAlign(Paint.Align.RIGHT);
        for (int g = 0; g <= 3; g++) {
            float y = padT + (ph * g) / 3f;
            canvas.drawLine(padL, y, w - padR, y, gridPaint);
            double lv = maxV - ((maxV - minV) * g) / 3.0;
            canvas.drawText(String.valueOf(Math.round(lv)), padL - 6f * d, y + 3.5f * d, labelPaint);
        }

        linePath.reset();
        fillPath.reset();
        int n = points.size();
        for (int i = 0; i < n; i++) {
            double v = valueFor(points.get(i));
            float x = padL + (i / (float) Math.max(1, n - 1)) * pw;
            float y = padT + ph - (float) ((v - minV) / (maxV - minV)) * ph;
            if (i == 0) linePath.moveTo(x, y);
            else linePath.lineTo(x, y);
        }

        int modeColor = colorForMode();
        linePaint.setColor(modeColor);
        fillPath.set(linePath);
        fillPath.lineTo(padL + pw, padT + ph);
        fillPath.lineTo(padL, padT + ph);
        fillPath.close();
        fillPaint.setColor((0x28 << 24) | (modeColor & 0x00FFFFFF));
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        int[] ticks = {0, 6, 12, 18, Math.min(23, n - 1)};
        for (int idx : ticks) {
            if (idx >= 0 && idx < n) {
                String t = points.get(idx).timeIso;
                String hhmm = t.length() >= 16 ? t.substring(11, 16) : t;
                float x = padL + (idx / (float) Math.max(1, n - 1)) * pw;
                canvas.drawText(hhmm, x, h - 6f * d, labelPaint);
            }
        }

        if (selectedIdx >= 0 && selectedIdx < n) {
            HourlyPoint sp = points.get(selectedIdx);
            double sv = valueFor(sp);
            float sx = padL + (selectedIdx / (float) Math.max(1, n - 1)) * pw;
            float sy = padT + ph - (float) ((sv - minV) / (maxV - minV)) * ph;
            canvas.drawLine(sx, padT, sx, padT + ph, scrubPaint);
            dotPaint.setColor(modeColor);
            canvas.drawCircle(sx, sy, 4.5f * d, dotPaint);
            String t = sp.timeIso.length() >= 16 ? sp.timeIso.substring(11, 16) : sp.timeIso;
            String tip = String.format(Locale.US, "%s · %.1f%s", t, sv, unitForMode());
            labelPaint.setColor(theme.textPrimary);
            labelPaint.setTextAlign(sx > w * 0.7f ? Paint.Align.RIGHT : sx < w * 0.3f ? Paint.Align.LEFT : Paint.Align.CENTER);
            canvas.drawText(tip, sx, padT - 6f * d, labelPaint);
            labelPaint.setColor(theme.textMuted);
        }
    }
}
