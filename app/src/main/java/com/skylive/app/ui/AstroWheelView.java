package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AspectInfo;
import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.ZodiacSign;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Interactive Western Tropical and Vedic Sidereal (Lahiri Ayanamsa) transit wheel
 * with 12 zodiac segments, planetary glyphs, retrograde rings, and aspect chords.
 * Pre-computes geometry & aspects outside onDraw() for zero-allocation rendering.
 */
public final class AstroWheelView extends View {

    private static final class PlottedBody {
        final AstroBody body;
        final double plotLon;

        PlottedBody(AstroBody body, double plotLon) {
            this.body = body;
            this.plotLon = plotLon;
        }
    }

    private final SkyTheme theme;
    private final float d;
    private boolean sidereal = false;
    private boolean showAspects = true;

    private final List<AspectInfo> cachedAspects;
    private final List<PlottedBody> plottedBodies = new ArrayList<>();

    private final Paint segFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint segStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signGlyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bodyGlyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint nodeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint centerDatePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint.FontMetrics glyphFm = new Paint.FontMetrics();
    private final Path segPath = new Path();
    private final RectF outerOval = new RectF();
    private final RectF innerOval = new RectF();

    public AstroWheelView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        this.d = context.getResources().getDisplayMetrics().density;

        segStroke.setStyle(Paint.Style.STROKE);
        segStroke.setStrokeWidth(1f * d);
        segStroke.setColor(theme.border);

        nodeBg.setColor(theme.bgCanvas);
        nodeStroke.setStyle(Paint.Style.STROKE);
        nodeStroke.setStrokeWidth(1.3f * d);

        signGlyphPaint.setTextAlign(Paint.Align.CENTER);
        bodyGlyphPaint.setTextAlign(Paint.Align.CENTER);

        centerLabelPaint.setTextAlign(Paint.Align.CENTER);
        centerLabelPaint.setTextSize(10f * d);
        centerLabelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        centerLabelPaint.setLetterSpacing(0.08f);
        centerLabelPaint.setColor(theme.textMuted);

        centerDatePaint.setTextAlign(Paint.Align.CENTER);
        centerDatePaint.setTextSize(10.5f * d);
        centerDatePaint.setTypeface(Typeface.MONOSPACE);
        centerDatePaint.setFontFeatureSettings("tnum");
        centerDatePaint.setColor(theme.accentSky);

        cachedAspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
        rebuildPlottedBodies();
    }

    public void setOptions(boolean sidereal, boolean showAspects) {
        boolean sysChanged = (this.sidereal != sidereal);
        this.sidereal = sidereal;
        this.showAspects = showAspects;
        if (sysChanged) {
            rebuildPlottedBodies();
        }
        invalidate();
    }

    private double bodyLon(AstroBody b) {
        return sidereal ? AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG) : b.lonDeg;
    }

    private void rebuildPlottedBodies() {
        plottedBodies.clear();
        List<AstroBody> sorted = new ArrayList<>(SkyCatalog.ASTRO_BODIES);
        Collections.sort(sorted, new Comparator<AstroBody>() {
            @Override
            public int compare(AstroBody a, AstroBody b) {
                return Double.compare(bodyLon(a), bodyLon(b));
            }
        });
        double lastLon = -999.0;
        for (AstroBody b : sorted) {
            double plotLon = bodyLon(b);
            if (Math.abs(plotLon - lastLon) < 7.5) {
                plotLon = lastLon + 7.5;
            }
            lastLon = plotLon;
            plottedBodies.add(new PlottedBody(b, plotLon));
        }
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
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float outerR = Math.min(w, h) * 0.46f;
        float signInnerR = outerR * 0.79f;
        float planetR = outerR * 0.65f;
        float aspectR = outerR * 0.53f;

        // Subtle inner backdrop disc
        nodeBg.setColor(theme.bgCanvas);
        canvas.drawCircle(cx, cy, outerR, nodeBg);

        outerOval.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        innerOval.set(cx - signInnerR, cy - signInnerR, cx + signInnerR, cy + signInnerR);

        List<ZodiacSign> signs = SkyCatalog.ZODIAC_SIGNS;
        signGlyphPaint.setTextSize(Math.max(11f * d, outerR * 0.095f));
        signGlyphPaint.getFontMetrics(glyphFm);
        float signBaselineOffset = -(glyphFm.ascent + glyphFm.descent) * 0.5f;

        for (int idx = 0; idx < signs.size(); idx++) {
            ZodiacSign z = signs.get(idx);
            float startDeg = 180f - idx * 30f;
            segPath.rewind();
            segPath.arcTo(outerOval, startDeg, -30f, true);
            segPath.arcTo(innerOval, startDeg - 30f, 30f, false);
            segPath.close();

            int zc = theme.tintColor(z.color);
            segFill.setColor((0x18 << 24) | (zc & 0x00FFFFFF));
            canvas.drawPath(segPath, segFill);
            canvas.drawPath(segPath, segStroke);

            double midRad = Math.toRadians(180.0 - (idx * 30.0 + 15.0));
            float mr = (outerR + signInnerR) * 0.5f;
            float gx = cx + (float) Math.cos(midRad) * mr;
            float gy = cy + (float) Math.sin(midRad) * mr + signBaselineOffset;
            signGlyphPaint.setColor(zc);
            canvas.drawText(z.glyph, gx, gy, signGlyphPaint);
        }

        canvas.drawCircle(cx, cy, aspectR, segStroke);

        if (showAspects) {
            for (int i = 0; i < cachedAspects.size(); i++) {
                AspectInfo asp = cachedAspects.get(i);
                double a1 = Math.toRadians(180.0 - bodyLon(asp.a));
                double a2 = Math.toRadians(180.0 - bodyLon(asp.b));
                float x1 = cx + (float) Math.cos(a1) * aspectR;
                float y1 = cy + (float) Math.sin(a1) * aspectR;
                float x2 = cx + (float) Math.cos(a2) * aspectR;
                float y2 = cy + (float) Math.sin(a2) * aspectR;
                int ac = theme.tintColor(asp.color);
                chordPaint.setColor((0x88 << 24) | (ac & 0x00FFFFFF));
                chordPaint.setStrokeWidth((asp.exactOrb < 2.0 ? 1.8f : 1.0f) * d);
                canvas.drawLine(x1, y1, x2, y2, chordPaint);
            }
        }

        bodyGlyphPaint.setTextSize(11f * d);
        bodyGlyphPaint.getFontMetrics(glyphFm);
        float bodyBaselineOffset = -(glyphFm.ascent + glyphFm.descent) * 0.5f;
        float nodeR = 10f * d;

        for (int i = 0; i < plottedBodies.size(); i++) {
            PlottedBody pb = plottedBodies.get(i);
            double rad = Math.toRadians(180.0 - pb.plotLon);
            float px = cx + (float) Math.cos(rad) * planetR;
            float py = cy + (float) Math.sin(rad) * planetR;

            canvas.drawCircle(px, py, nodeR, nodeBg);
            nodeStroke.setColor(theme.tintColor(pb.body.retrograde ? 0xFFFB7185 : pb.body.color));
            canvas.drawCircle(px, py, nodeR, nodeStroke);
            bodyGlyphPaint.setColor(theme.tintColor(pb.body.color));
            canvas.drawText(pb.body.glyph, px, py + bodyBaselineOffset, bodyGlyphPaint);
        }

        canvas.drawText(sidereal ? "SIDEREAL" : "TROPICAL", cx, cy - 4f * d, centerLabelPaint);
        canvas.drawText("2026-12-03", cx, cy + 10f * d, centerDatePaint);
    }
}
