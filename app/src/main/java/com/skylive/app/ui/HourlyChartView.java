package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.skylive.app.model.SkyModels.HourlyPoint;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Interactive 24-hour forecast curve chart supporting Temp, Clouds, Rain %, Wind, and UV modes
 * with touch scrubbing pill readout, cached gradient fill, and parent scroll-conflict release.
 */
public final class HourlyChartView extends View {

    public enum Mode { TEMP, CLOUD, RAIN, WIND, UV }

    private final SkyTheme theme;
    private final float d;
    private List<HourlyPoint> points = Collections.emptyList();
    private Mode mode = Mode.TEMP;
    private boolean useFahrenheit = false;
    private int selectedIdx = -1;

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint scrubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private final RectF tipRect = new RectF();
    private final int[] tickIndices = new int[5];

    private Mode cachedShaderMode;
    private int cachedShaderH = -1;

    public HourlyChartView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(theme.border);
        gridPaint.setStrokeWidth(1f * d);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.2f * d);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        labelPaint.setColor(theme.textMuted);
        labelPaint.setTextSize(10f * d);
        labelPaint.setTypeface(Typeface.MONOSPACE);
        labelPaint.setFontFeatureSettings("tnum");

        scrubPaint.setColor(theme.textSecondary);
        scrubPaint.setStrokeWidth(1f * d);

        dotPaint.setStyle(Paint.Style.FILL);

        tipBgPaint.setColor(theme.bgElevated);
        tipStrokePaint.setStyle(Paint.Style.STROKE);
        tipStrokePaint.setStrokeWidth(1f * d);
        tipStrokePaint.setColor(theme.border);

        tipTextPaint.setColor(theme.textPrimary);
        tipTextPaint.setTextSize(10.5f * d);
        tipTextPaint.setTypeface(Typeface.MONOSPACE);
        tipTextPaint.setFontFeatureSettings("tnum");
        tipTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<HourlyPoint> points, Mode mode, boolean useFahrenheit) {
        this.points = points != null ? points : Collections.emptyList();
        this.mode = mode != null ? mode : Mode.TEMP;
        this.useFahrenheit = useFahrenheit;
        this.selectedIdx = -1;
        this.cachedShaderH = -1;
        setContentDescription("24 hour hourly " + this.mode.name().toLowerCase(Locale.US)
                + " forecast chart. Touch and drag horizontally to inspect hourly values.");
        postInvalidateOnAnimation();
    }

    public int getSelectedIndex() {
        return selectedIdx;
    }

    public void setSelectedIndex(int idx) {
        if (points.isEmpty()) {
            selectedIdx = -1;
        } else if (idx < 0 || idx >= points.size()) {
            selectedIdx = -1;
        } else {
            selectedIdx = idx;
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getHeight() > 0) {
            ensureFillShader(getHeight());
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        fillPaint.setShader(null);
        cachedShaderH = -1;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredH = Math.round(186f * d);
        setMeasuredDimension(
                resolveSize(Math.round(320f * d), widthMeasureSpec),
                resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        cachedShaderH = -1;
    }

    private void ensureFillShader(int h) {
        if (cachedShaderH == h && cachedShaderMode == mode) return;
        cachedShaderH = h;
        cachedShaderMode = mode;
        int modeColor = colorForMode();
        float padT = 26f * d;
        float padB = 24f * d;
        fillPaint.setShader(new LinearGradient(
                0f, padT, 0f, Math.max(padT + 1f, h - padB),
                (0x44 << 24) | (modeColor & 0x00FFFFFF),
                (0x04 << 24) | (modeColor & 0x00FFFFFF),
                Shader.TileMode.CLAMP));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (points.isEmpty()) return super.onTouchEvent(event);
        float padL = 36f * d;
        float padR = 14f * d;
        float pw = Math.max(1f, getWidth() - padL - padR);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                SkyTheme.requestFrameRateHigh(this, true);
                // fall through
            case MotionEvent.ACTION_MOVE:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float frac = Math.max(0f, Math.min(1f, (event.getX() - padL) / pw));
                int nextIdx = Math.round(frac * (points.size() - 1));
                if (nextIdx != selectedIdx) {
                    selectedIdx = nextIdx;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    postInvalidateOnAnimation();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                SkyTheme.requestFrameRateHigh(this, false);
                selectedIdx = -1;
                postInvalidateOnAnimation();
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
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || points.isEmpty()) return;

        ensureFillShader(h);

        float padL = 36f * d;
        float padR = 14f * d;
        float padT = 26f * d;
        float padB = 24f * d;
        float pw = w - padL - padR;
        float ph = h - padT - padB;

        double minV = Double.MAX_VALUE;
        double maxV = -Double.MAX_VALUE;
        int n = points.size();
        for (int i = 0; i < n; i++) {
            double v = valueFor(points.get(i));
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

        linePath.rewind();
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
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        tickIndices[0] = 0;
        tickIndices[1] = 6;
        tickIndices[2] = 12;
        tickIndices[3] = 18;
        tickIndices[4] = Math.min(23, n - 1);
        for (int i = 0; i < tickIndices.length; i++) {
            int idx = tickIndices[i];
            if (idx >= 0 && idx < n) {
                String t = points.get(idx).timeIso;
                String hhmm = t.length() >= 16 ? t.substring(11, 16) : t;
                float x = padL + (idx / (float) Math.max(1, n - 1)) * pw;
                float clampedX = Math.max(padL + 16f * d, Math.min(w - padR - 16f * d, x));
                canvas.drawText(hhmm, clampedX, h - 6f * d, labelPaint);
            }
        }

        if (selectedIdx >= 0 && selectedIdx < n) {
            HourlyPoint sp = points.get(selectedIdx);
            double sv = valueFor(sp);
            float sx = padL + (selectedIdx / (float) Math.max(1, n - 1)) * pw;
            float sy = padT + ph - (float) ((sv - minV) / (maxV - minV)) * ph;

            canvas.drawLine(sx, padT, sx, padT + ph, scrubPaint);
            dotPaint.setColor(theme.bgCanvas);
            canvas.drawCircle(sx, sy, 6f * d, dotPaint);
            dotPaint.setColor(modeColor);
            canvas.drawCircle(sx, sy, 4f * d, dotPaint);

            String t = sp.timeIso.length() >= 16 ? sp.timeIso.substring(11, 16) : sp.timeIso;
            String tip = String.format(Locale.US, "%s · %.1f%s", t, sv, unitForMode());
            float tw = tipTextPaint.measureText(tip) + 14f * d;
            float th = 18f * d;
            float cxTip = Math.max(padL + tw * 0.5f, Math.min(w - padR - tw * 0.5f, sx));
            tipRect.set(cxTip - tw * 0.5f, 4f * d, cxTip + tw * 0.5f, 4f * d + th);
            canvas.drawRoundRect(tipRect, 6f * d, 6f * d, tipBgPaint);
            canvas.drawRoundRect(tipRect, 6f * d, 6f * d, tipStrokePaint);
            canvas.drawText(tip, cxTip, 4f * d + 12.5f * d, tipTextPaint);
        }
    }
}
