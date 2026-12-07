package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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
 */
public final class AstroWheelView extends View {

    private static final class PlottedBody {
        final AstroBody body;
        final double lon;

        PlottedBody(AstroBody body, double lon) {
            this.body = body;
            this.lon = lon;
        }
    }

    private final SkyTheme theme;
    private boolean sidereal = false;
    private boolean showAspects = true;

    private final Paint segFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint segStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path segPath = new Path();
    private final RectF outerOval = new RectF();
    private final RectF innerOval = new RectF();

    public AstroWheelView(Context context, SkyTheme theme) {
        super(context);
        this.theme = theme;
        float d = context.getResources().getDisplayMetrics().density;

        segStroke.setStyle(Paint.Style.STROKE);
        segStroke.setStrokeWidth(1f * d);
        segStroke.setColor(theme.border);

        nodeBg.setColor(theme.tintColor(0xFF090E1D));
        nodeStroke.setStyle(Paint.Style.STROKE);
        nodeStroke.setStrokeWidth(1.2f * d);

        glyphPaint.setTextAlign(Paint.Align.CENTER);
        centerPaint.setTextAlign(Paint.Align.CENTER);
        centerPaint.setTextSize(10f * d);
    }

    public void setOptions(boolean sidereal, boolean showAspects) {
        this.sidereal = sidereal;
        this.showAspects = showAspects;
        invalidate();
    }

    private double bodyLon(AstroBody b) {
        return sidereal ? AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG) : b.lonDeg;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float outerR = Math.min(w, h) * 0.46f;
        float signInnerR = outerR * 0.79f;
        float planetR = outerR * 0.65f;
        float aspectR = outerR * 0.53f;

        outerOval.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        innerOval.set(cx - signInnerR, cy - signInnerR, cx + signInnerR, cy + signInnerR);

        List<ZodiacSign> signs = SkyCatalog.ZODIAC_SIGNS;
        glyphPaint.setTextSize(13.5f * d);
        for (int idx = 0; idx < signs.size(); idx++) {
            ZodiacSign z = signs.get(idx);
            float startDeg = 180f - idx * 30f;
            segPath.reset();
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
            float gy = cy + (float) Math.sin(midRad) * mr + 5f * d;
            glyphPaint.setColor(zc);
            canvas.drawText(z.glyph, gx, gy, glyphPaint);
        }

        canvas.drawCircle(cx, cy, aspectR, segStroke);

        if (showAspects) {
            List<AspectInfo> aspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
            for (AspectInfo asp : aspects) {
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

        List<PlottedBody> sorted = new ArrayList<>();
        for (AstroBody b : SkyCatalog.ASTRO_BODIES) {
            sorted.add(new PlottedBody(b, bodyLon(b)));
        }
        Collections.sort(sorted, new Comparator<PlottedBody>() {
            @Override
            public int compare(PlottedBody a, PlottedBody b) {
                return Double.compare(a.lon, b.lon);
            }
        });

        double lastLon = -999.0;
        glyphPaint.setTextSize(11f * d);
        float nodeR = 10f * d;
        for (PlottedBody pb : sorted) {
            double plotLon = pb.lon;
            if (Math.abs(plotLon - lastLon) < 7.0) plotLon = lastLon + 7.0;
            lastLon = plotLon;
            double rad = Math.toRadians(180.0 - plotLon);
            float px = cx + (float) Math.cos(rad) * planetR;
            float py = cy + (float) Math.sin(rad) * planetR;

            canvas.drawCircle(px, py, nodeR, nodeBg);
            nodeStroke.setColor(theme.tintColor(pb.body.retrograde ? 0xFFFB7185 : pb.body.color));
            canvas.drawCircle(px, py, nodeR, nodeStroke);
            glyphPaint.setColor(theme.tintColor(pb.body.color));
            canvas.drawText(pb.body.glyph, px, py + 4f * d, glyphPaint);
        }

        centerPaint.setColor(theme.textMuted);
        canvas.drawText(sidereal ? "SIDEREAL" : "TROPICAL", cx, cy - 5f * d, centerPaint);
        centerPaint.setColor(theme.accentSky);
        canvas.drawText("2026-12-03", cx, cy + 9f * d, centerPaint);
    }
}
