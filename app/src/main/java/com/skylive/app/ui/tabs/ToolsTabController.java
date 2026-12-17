package com.skylive.app.ui.tabs;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.SkyViewHelpers;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.BortleClass;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.DeepSpaceProbe;
import com.skylive.app.model.SkyModels.EclipseEvent;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.LunarCalendarEvent;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.TelescopeMetrics;
import com.skylive.app.ui.EyepieceFovView;
import com.skylive.app.ui.IssGroundTrackView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SolarSystemView;
import com.skylive.app.ui.StarMapView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Builds Star Map, 3D Solar System, ISS & Space Tools, and Sky Catalog / Eclipses tabs.
 */
public final class ToolsTabController {

    private interface BoolConsumer { void accept(boolean v); }

    private ToolsTabController() {}

    public static void buildStarMapTab(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();

        LinearLayout card = theme.createCard(act);
        card.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_STARMAP, theme.accentSky,
                "Interactive All-Sky Planetarium",
                "Stereographic projection for " + loc.name + ". Tap objects to inspect.", null));

        StarMapView starMapView = new StarMapView(act, theme);
        starMapView.setState(loc, h.simUtcMs(), h.starSelectedName());

        TextView starMapSelectedTv = new TextView(act);
        starMapSelectedTv.setTextColor(theme.textSecondary);
        starMapSelectedTv.setTextSize(12.5f);
        starMapSelectedTv.setTypeface(Typeface.MONOSPACE);
        starMapSelectedTv.setLineSpacing(0f, 1.25f);
        SkyViewHelpers.applyTabularNumerals(starMapSelectedTv);
        starMapSelectedTv.setBackground(theme.innerDrawable(act));
        int sp = SkyTheme.dp(act, 12);
        starMapSelectedTv.setPadding(sp, sp, sp, sp);

        starMapView.setListener((obj, hz) -> {
            h.setStarSelectedName(obj.name);
            h.updateStarSelectedReadout();
        });

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(act, 10);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(act, theme, h.isStarAnimating() ? "Pause" : "Animate", h.isStarAnimating(), 48);
        playBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            boolean next = !h.isStarAnimating();
            h.setStarAnimating(next);
            playBtn.setText(next ? "Pause" : "Animate");
            SkyViewHelpers.updateChipButton(playBtn, theme, next);
            if (next) h.startStarAnimation();
            else h.stopStarAnimation();
        });
        ctrlRow.addView(playBtn);

        Button resetBtn = SkyViewHelpers.chipButton(act, theme, "Reset Now", false, 48);
        addLeftMargin(act, resetBtn, 6);
        ctrlRow.addView(resetBtn);

        Button savePngBtn = SkyViewHelpers.chipButton(act, theme, "Save PNG", false, 48);
        addLeftMargin(act, savePngBtn, 6);
        savePngBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            Bitmap bmp = starMapView.exportToBitmap();
            String saved = SkyViewHelpers.saveStarMapPng(act, bmp, loc.name);
            bmp.recycle();
            Toast.makeText(act, saved != null ? "Saved to " + saved : "Could not save PNG", Toast.LENGTH_SHORT).show();
        });
        ctrlRow.addView(savePngBtn);
        card.addView(ctrlRow);

        int mapH = Math.min(act.getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(act, 56), SkyTheme.dp(act, 400));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, mapH);
        mlp.topMargin = SkyTheme.dp(act, 10);
        starMapView.setLayoutParams(mlp);
        starMapView.setBackground(theme.spaceSurfaceDrawable(act));
        card.addView(starMapView);

        LinearLayout timeRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(act, 8);
        trlp.bottomMargin = SkyTheme.dp(act, 8);
        timeRow.setLayoutParams(trlp);

        TextView starMapOffsetTv = new TextView(act);
        starMapOffsetTv.setText(formatOffsetMin(h.starTimeOffsetMin()));
        starMapOffsetTv.setTextColor(theme.accentSky);
        starMapOffsetTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        starMapOffsetTv.setTextSize(12f);
        SkyViewHelpers.applyTabularNumerals(starMapOffsetTv);

        SeekBar tSeek = new SeekBar(act);
        tSeek.setMax(288);
        tSeek.setProgress((h.starTimeOffsetMin() + 720) / 5);
        tSeek.setMinimumHeight(SkyTheme.dp(act, 48));
        if (tSeek.getProgressDrawable() != null) tSeek.getProgressDrawable().setTint(theme.accentSky);
        if (tSeek.getThumb() != null) tSeek.getThumb().setTint(theme.accentSky);
        tSeek.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                int off = p * 5 - 720;
                h.setStarTimeOffsetMin(off);
                starMapOffsetTv.setText(formatOffsetMin(off));
                starMapView.setState(h.activeLocation(), h.simUtcMs(), h.starSelectedName());
                h.updateStarSelectedReadout();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        resetBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            h.stopStarAnimation();
            playBtn.setText("Animate");
            SkyViewHelpers.updateChipButton(playBtn, theme, false);
            h.setStarTimeOffsetMin(0);
            tSeek.setProgress(144);
            starMapOffsetTv.setText("+0h 00m");
            starMapView.setState(h.activeLocation(), h.simUtcMs(), h.starSelectedName());
            h.updateStarSelectedReadout();
        });
        timeRow.addView(tSeek);
        timeRow.addView(starMapOffsetTv);
        card.addView(timeRow);
        card.addView(starMapSelectedTv);

        h.bindStarMapViews(starMapView, starMapSelectedTv, starMapOffsetTv);
        h.updateStarSelectedReadout();

        HorizontalScrollView qScroll = new HorizontalScrollView(act);
        qScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout qRow = new LinearLayout(act);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickTargets = {"Moon", "Saturn", "Jupiter", "Uranus", "M42 (Orion Nebula)", "M31 (Andromeda Galaxy)", "M45 (Pleiades)", "C/2024 T5 (ATLAS)"};
        final Button[] quickBtns = new Button[quickTargets.length];
        for (int i = 0; i < quickTargets.length; i++) {
            final int qi = i;
            final String qt = quickTargets[i];
            String shortLbl = qt.contains(" (") ? qt.substring(0, qt.indexOf(" (")) : qt;
            Button qb = SkyViewHelpers.chipButton(act, theme, shortLbl, qt.equals(h.starSelectedName()), 48);
            quickBtns[i] = qb;
            if (i > 0) addLeftMargin(act, qb, 6);
            qb.setOnClickListener(v -> {
                h.hapticTick(v);
                h.setStarSelectedName(qt);
                for (int j = 0; j < quickBtns.length; j++) {
                    SkyViewHelpers.updateChipButton(quickBtns[j], theme, j == qi);
                }
                starMapView.setState(h.activeLocation(), h.simUtcMs(), qt);
                h.updateStarSelectedReadout();
            });
            qRow.addView(qb);
        }
        qScroll.addView(qRow);
        LinearLayout.LayoutParams qslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qslp.topMargin = SkyTheme.dp(act, 10);
        qScroll.setLayoutParams(qslp);
        card.addView(qScroll);

        card.addView(theme.divider(act));
        card.addView(theme.microLabel(act, "Map Layers"));
        addLayerRow(act, theme, card, "Constellation Lines", starMapView.showConstellations, c -> { starMapView.showConstellations = c; starMapView.invalidate(); },
                "Object Labels", starMapView.showLabels, c -> { starMapView.showLabels = c; starMapView.invalidate(); });
        addLayerRow(act, theme, card, "Alt/Az Horizon Grid", starMapView.showGrid, c -> { starMapView.showGrid = c; starMapView.invalidate(); },
                "Ecliptic Path", starMapView.showEcliptic, c -> { starMapView.showEcliptic = c; starMapView.invalidate(); });
        addLayerRow(act, theme, card, "Deep Sky (Messier)", starMapView.showDeepSky, c -> { starMapView.showDeepSky = c; starMapView.invalidate(); },
                "Brightest Comets", starMapView.showComets, c -> { starMapView.showComets = c; starMapView.invalidate(); });
        addLayerRow(act, theme, card, "Brightest Asteroids", starMapView.showAsteroids, c -> { starMapView.showAsteroids = c; starMapView.invalidate(); },
                "Meteor Radiants", starMapView.showMeteors, c -> { starMapView.showMeteors = c; starMapView.invalidate(); });

        container.addView(card);
    }

    public static void buildSolar3DTab(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();

        LinearLayout card = theme.createCard(act);
        TextView dateTv = new TextView(act);
        dateTv.setText(AstronomyMath.fmtLocalShortDate(h.observerUtcMs(), h.activeLocation().tzHours));
        dateTv.setTextColor(theme.accentAmber);
        dateTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        dateTv.setTextSize(12.5f);
        SkyViewHelpers.applyTabularNumerals(dateTv);

        card.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_SOLAR3D, theme.accentAmber,
                "3D Solar System Viewer",
                "Drag to orbit · Pinch or use + / − to zoom · Tap a body to lock camera.", dateTv));

        SolarSystemView solarSystemView = new SolarSystemView(act, theme);
        solarSystemView.lockBody(h.solarLockedBody());
        solarSystemView.setActive(h.isResumed() && h.activeTab() == SkyCatalog.TAB_SOLAR3D);
        h.bindSolarSystemView(solarSystemView);
        solarSystemView.setDateListener(iso -> act.runOnUiThread(() -> {
            if (!act.isFinishing() && !act.isDestroyed()) dateTv.setText(iso);
        }));

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(act, 10);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(act, theme, "Pause", true, 48);
        playBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            boolean next = !solarSystemView.isPlaying();
            solarSystemView.setPlaying(next);
            playBtn.setText(next ? "Pause" : "Play");
            SkyViewHelpers.updateChipButton(playBtn, theme, next);
        });
        ctrlRow.addView(playBtn);

        Spinner speedSpin = new Spinner(act);
        String[] speedLabels = {"1s = 1 day", "1s = 1 week", "1s = 1 mo", "1s = 6 mo", "1s = 1 yr"};
        final double[] speedVals = {1.0, 7.0, 30.0, 180.0, 365.0};
        speedSpin.setAdapter(h.themedSpinnerAdapter(speedLabels));
        speedSpin.setSelection(1);
        speedSpin.setBackground(theme.innerDrawable(act));
        speedSpin.setMinimumHeight(SkyTheme.dp(act, 48));
        LinearLayout.LayoutParams sslp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sslp.leftMargin = SkyTheme.dp(act, 6);
        speedSpin.setLayoutParams(sslp);
        speedSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                solarSystemView.setDaysPerSec(speedVals[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ctrlRow.addView(speedSpin);

        Button zIn = SkyViewHelpers.chipButton(act, theme, "+", false, 48);
        addLeftMargin(act, zIn, 6);
        zIn.setOnClickListener(v -> {
            h.hapticTick(v);
            solarSystemView.zoomBy(0.78);
        });
        ctrlRow.addView(zIn);

        Button zOut = SkyViewHelpers.chipButton(act, theme, "−", false, 48);
        addLeftMargin(act, zOut, 4);
        zOut.setOnClickListener(v -> {
            h.hapticTick(v);
            solarSystemView.zoomBy(1.28);
        });
        ctrlRow.addView(zOut);
        card.addView(ctrlRow);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 380));
        slp.topMargin = SkyTheme.dp(act, 10);
        solarSystemView.setLayoutParams(slp);
        solarSystemView.setBackground(theme.spaceSurfaceDrawable(act));
        solarSystemView.setClipToOutline(true);
        card.addView(solarSystemView);

        TextView lockLbl = theme.microLabel(act, "Camera Lock: " + solarSystemView.getLockedBody());
        lockLbl.setPadding(0, SkyTheme.dp(act, 10), 0, SkyTheme.dp(act, 6));
        card.addView(lockLbl);

        HorizontalScrollView pScroll = new HorizontalScrollView(act);
        pScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout pRow = new LinearLayout(act);
        pRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] bodyNames = {"Sun", "Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
        final Button[] bodyBtns = new Button[bodyNames.length];
        for (int i = 0; i < bodyNames.length; i++) {
            final int bi = i;
            final String bn = bodyNames[i];
            Button pb = SkyViewHelpers.chipButton(act, theme, bn, bn.equals(solarSystemView.getLockedBody()), 48);
            bodyBtns[i] = pb;
            if (i > 0) addLeftMargin(act, pb, 6);
            pb.setOnClickListener(v -> {
                h.hapticTick(v);
                h.setSolarLockedBody(bn);
                solarSystemView.lockBody(bn);
                lockLbl.setText("Camera Lock: " + bn);
                for (int j = 0; j < bodyBtns.length; j++) {
                    SkyViewHelpers.updateChipButton(bodyBtns[j], theme, j == bi);
                }
            });
            pRow.addView(pb);
        }
        pScroll.addView(pRow);
        card.addView(pScroll);
        container.addView(card);
    }

    public static void buildSpaceToolsTab(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        IssTelemetry issData = h.iss();
        double liveNoaaKp = h.liveNoaaKp();

        LinearLayout issCard = theme.createCard(act);
        Button syncIss = SkyViewHelpers.chipButton(act, theme, "Sync Now", false, 48);
        syncIss.setOnClickListener(v -> {
            h.hapticTick(v);
            h.refreshAllLiveFeeds();
        });
        String issSub = issData.live ? "Live orbital position (WhereTheISS.at)"
                : (issData.cachedFromDisk && issData.fetchedAtMs > 0L
                ? "Offline · Cached " + AstronomyMath.fmtRelativeCacheTime(issData.fetchedAtMs, loc.tzHours)
                : "Real-time orbital propagation model");
        issCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_SPACE_TOOLS, theme.accentSky,
                "ISS Live Orbital Tracker", issSub, syncIss));

        IssGroundTrackView issView = new IssGroundTrackView(act, theme);
        issView.setTelemetry(issData, loc);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 190));
        ilp.topMargin = SkyTheme.dp(act, 10);
        issView.setLayoutParams(ilp);
        issView.setBackground(theme.spaceSurfaceDrawable(act));
        issView.setClipToOutline(true);
        issCard.addView(issView);

        issCard.addView(theme.divider(act));
        issCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.LOCATION_PIN, theme.accentEmerald, "Lat / Lon",
                        String.format(Locale.US, "%.2f° / %.2f°", issData.lat, issData.lon),
                        "Observer: " + shortLocName(loc.name)),
                SkyViewHelpers.metricTile(act, theme, Icon.TAB_SPACE_TOOLS, theme.accentSky, "Altitude / Speed",
                        String.format(Locale.US, "%.1f km", issData.altKm),
                        String.format(Locale.US, "%,d km/h · %s", Math.round(issData.velKmh),
                                issData.live ? issData.visibility : "Orbital Model")), 0));
        container.addView(issCard);

        LinearLayout swCard = theme.createCard(act);
        swCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.AURORA, theme.accentEmerald,
                "Space Weather & Aurora",
                "Live geomagnetic & solar flare telemetry.",
                SkyViewHelpers.badge(act, theme, "NOAA SWPC", theme.accentEmerald, (0x24 << 24) | (theme.accentEmerald & 0x00FFFFFF))));
        String kpStr = liveNoaaKp >= 0.0 ? String.format(Locale.US, "%.1f", liveNoaaKp) : "2–3";
        String kpSub = liveNoaaKp >= 0.0 ? "Live Kp" : "Quiet";
        swCard.addView(theme.divider(act));
        swCard.addView(SkyViewHelpers.threeColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.AURORA, theme.accentEmerald, "Kp Index", kpStr, kpSub, theme.accentEmerald),
                SkyViewHelpers.metricTile(act, theme, Icon.RADIATION, theme.accentAmber, "10.7cm Flux", "125", "sfu", theme.accentAmber),
                SkyViewHelpers.metricTile(act, theme, Icon.UV_RAY, theme.accentRose, "Storm Watch", "Kp 5", "G1 Minor", theme.accentRose), 10));

        swCard.addView(theme.microLabel(act, "Geomagnetic Scale (Kp 0 → 9)"));
        LinearLayout kpBar = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams kblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 10));
        kblp.topMargin = SkyTheme.dp(act, 6);
        kblp.bottomMargin = SkyTheme.dp(act, 10);
        kpBar.setLayoutParams(kblp);
        int[] kpColors = {
                0xFF10B981, 0xFF34D399, 0xFFA3E635, 0x59FACC15, 0x59F59E0B,
                0x4DF97316, 0x40F43F5E, 0x40DC2626, 0x409333EA
        };
        for (int i = 0; i < kpColors.length; i++) {
            View seg = new View(act);
            seg.setBackground(theme.roundedRect(act, theme.tintColor(kpColors[i]),
                    i == 2 ? theme.textPrimary : 0, 3));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) slp.leftMargin = SkyTheme.dp(act, 3);
            seg.setLayoutParams(slp);
            kpBar.addView(seg);
        }
        swCard.addView(kpBar);

        TextView swNote = theme.subtitleText(act,
                "Solar Activity Alert: M-class flares from southeast limb (AR4583). Fast solar wind pushes auroras down to ~58°–60° geomagnetic latitude.");
        swCard.addView(swNote);
        container.addView(swCard);

        LinearLayout probeCard = theme.createCard(act);
        probeCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PROBE, theme.accentSky,
                "Deep Space Missions Tracker",
                "JPL / Deep Space Network distances & one-way light times.",
                SkyViewHelpers.badge(act, theme, "Voyager 1 > 1 Light-Day", theme.accentSky, theme.chipActiveBg)));
        probeCard.addView(theme.divider(act));
        List<DeepSpaceProbe> probes = SkyCatalog.DEEP_SPACE_PROBES;
        for (int i = 0; i < probes.size(); i++) {
            DeepSpaceProbe p = probes.get(i);
            LinearLayout row = SkyViewHelpers.metricTile(act, theme, Icon.PROBE, theme.accentSky,
                    p.name + " · " + p.agency + " · " + p.status,
                    p.distance,
                    "Signal: " + p.lightTime + " — " + p.note);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = (i < probes.size() - 1) ? SkyTheme.dp(act, 8) : 0;
            row.setLayoutParams(rlp);
            probeCard.addView(row);
        }
        container.addView(probeCard);

        // Telescope & Eyepiece FOV Simulator
        LinearLayout scopeCard = theme.createCard(act);
        scopeCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TELESCOPE, theme.accentPurple,
                "Telescope & Eyepiece FOV Simulator",
                "Magnification, Exit Pupil, Dawes' Limit & True FOV.", null));

        EyepieceFovView fovView = new EyepieceFovView(act, theme);
        LinearLayout metricsWrap = new LinearLayout(act);
        metricsWrap.setOrientation(LinearLayout.VERTICAL);

        EditText apIn = numInput(act, theme, String.valueOf(h.scopeAperture()), "200");
        EditText flIn = numInput(act, theme, String.valueOf(h.scopeFocal()), "1200");
        EditText epIn = numInput(act, theme, String.valueOf(h.eyepieceFocal()), "10");
        EditText afovIn = numInput(act, theme, String.valueOf(h.eyepieceAfov()), "68");

        Spinner barlowSpin = new Spinner(act);
        barlowSpin.setAdapter(h.themedSpinnerAdapter(new String[]{"1× Barlow", "2× Barlow", "3× Barlow"}));
        barlowSpin.setSelection(h.scopeBarlow() - 1);
        barlowSpin.setBackground(theme.innerDrawable(act));
        barlowSpin.setMinimumHeight(SkyTheme.dp(act, 48));

        Spinner targetSpin = new Spinner(act);
        final String[] targetOpts = {"Moon", "Jupiter", "Saturn", "M42", "M31"};
        targetSpin.setAdapter(h.themedSpinnerAdapter(targetOpts));
        int tIdx = 1;
        for (int i = 0; i < targetOpts.length; i++) {
            if (targetOpts[i].equals(h.scopeTarget())) tIdx = i;
        }
        targetSpin.setSelection(tIdx);
        targetSpin.setBackground(theme.innerDrawable(act));
        targetSpin.setMinimumHeight(SkyTheme.dp(act, 48));

        Runnable recalcScope = () -> {
            int ap = parseIntSafe(apIn.getText().toString(), 200);
            int fl = parseIntSafe(flIn.getText().toString(), 1200);
            int ep = parseIntSafe(epIn.getText().toString(), 10);
            int af = parseIntSafe(afovIn.getText().toString(), 68);
            h.setScopeParams(ap, fl, ep, af, h.scopeBarlow(), h.scopeTarget());
            TelescopeMetrics tm = AstronomyMath.computeTelescopeMetrics(ap, fl, ep, af, h.scopeBarlow());
            fovView.setTarget(h.scopeTarget(), tm.tfovArcsec);
            metricsWrap.removeAllViews();
            String tfovStr = tm.tfovDeg >= 1.0 ? String.format(Locale.US, "%.2f°", tm.tfovDeg)
                    : String.format(Locale.US, "%.1f′", tm.tfovDeg * 60.0);
            metricsWrap.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, "Magnification", Math.round(tm.magnification) + "×", null),
                    SkyViewHelpers.metricTile(act, theme, "Focal Ratio", String.format(Locale.US, "f/%.1f", tm.focalRatio), null), 8));
            metricsWrap.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, "True FOV", tfovStr, null),
                    SkyViewHelpers.metricTile(act, theme, "Exit Pupil", String.format(Locale.US, "%.2f mm", tm.exitPupilMm), null), 8));
            metricsWrap.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, "Dawes Limit", String.format(Locale.US, "%.2f″", tm.dawesLimitArcsec), null),
                    SkyViewHelpers.metricTile(act, theme, "Limiting Mag", String.format(Locale.US, "%.1f", tm.limitingMag), null), 0));
        };

        TextWatcher scopeWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { recalcScope.run(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        apIn.addTextChangedListener(scopeWatcher);
        flIn.addTextChangedListener(scopeWatcher);
        epIn.addTextChangedListener(scopeWatcher);
        afovIn.addTextChangedListener(scopeWatcher);

        barlowSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                h.setScopeParams(h.scopeAperture(), h.scopeFocal(), h.eyepieceFocal(), h.eyepieceAfov(), pos + 1, h.scopeTarget());
                recalcScope.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        targetSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                h.setScopeParams(h.scopeAperture(), h.scopeFocal(), h.eyepieceFocal(), h.eyepieceAfov(), h.scopeBarlow(), targetOpts[pos]);
                recalcScope.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        scopeCard.addView(theme.divider(act));
        scopeCard.addView(SkyViewHelpers.twoColRow(act,
                labeledField(act, theme, "Aperture (mm)", apIn), labeledField(act, theme, "Focal Len (mm)", flIn), 8));
        scopeCard.addView(SkyViewHelpers.twoColRow(act,
                labeledField(act, theme, "Eyepiece (mm)", epIn), labeledField(act, theme, "AFOV (°)", afovIn), 8));
        scopeCard.addView(SkyViewHelpers.twoColRow(act,
                labeledField(act, theme, "Barlow", barlowSpin), labeledField(act, theme, "Target", targetSpin), 12));

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                SkyTheme.dp(act, 180), SkyTheme.dp(act, 180));
        flp.gravity = Gravity.CENTER_HORIZONTAL;
        flp.bottomMargin = SkyTheme.dp(act, 12);
        fovView.setLayoutParams(flp);
        scopeCard.addView(fovView);
        scopeCard.addView(metricsWrap);
        recalcScope.run();
        container.addView(scopeCard);

        // Bortle Dark-Sky Scale
        LinearLayout bortleCard = theme.createCard(act);
        bortleCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.BORTLE, theme.accentIndigo,
                "Bortle Dark-Sky Scale & Limiting Mag", "Slide to estimate limiting visual magnitude.", null));
        TextView bTitle = new TextView(act);
        bTitle.setTextColor(theme.accentSky);
        bTitle.setTextSize(14f);
        bTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        TextView bDesc = new TextView(act);
        SkyViewHelpers.styleBodyText(bDesc, theme);

        Runnable updateBortleUi = () -> {
            BortleClass bc = SkyCatalog.BORTLE_DATA.get(h.bortleClass() - 1);
            bTitle.setText("Class " + bc.cls + " · " + bc.title + " (NELM " + bc.nelm + ")");
            bDesc.setText(bc.desc + "\nObservable: " + TextUtils.join(", ", bc.targets));
        };
        updateBortleUi.run();

        SeekBar bSeek = new SeekBar(act);
        bSeek.setMax(8);
        bSeek.setProgress(h.bortleClass() - 1);
        bSeek.setMinimumHeight(SkyTheme.dp(act, 48));
        if (bSeek.getProgressDrawable() != null) bSeek.getProgressDrawable().setTint(theme.accentSky);
        if (bSeek.getThumb() != null) bSeek.getThumb().setTint(theme.accentSky);
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bslp.topMargin = SkyTheme.dp(act, 8);
        bslp.bottomMargin = SkyTheme.dp(act, 8);
        bSeek.setLayoutParams(bslp);
        bSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                h.setBortleClass(progress + 1);
                h.repo().setBortleClass(progress + 1);
                updateBortleUi.run();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        bortleCard.addView(theme.divider(act));
        bortleCard.addView(bTitle);
        bortleCard.addView(bSeek);
        bortleCard.addView(bDesc);
        container.addView(bortleCard);
    }

    public static void buildCatalogTab(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        long utcMs = h.observerUtcMs();

        LinearLayout cometsCard = theme.createCard(act);
        LinearLayout asteroidsCard = theme.createCard(act);
        Runnable refreshFilteredCatalogs = () -> {
            populateCatalogSection(h, cometsCard, Icon.COMET, theme.accentPink,
                    "Brightest Comets (Top 10 · COBS & JPL)",
                    filterAndSort(h, SkyCatalog.COMETS, utcMs), utcMs, true);
            populateCatalogSection(h, asteroidsCard, Icon.TAB_CATALOG, theme.accentAmber,
                    "Brightest Asteroids & Dwarf Planets",
                    filterAndSort(h, SkyCatalog.ASTEROIDS, utcMs), utcMs, true);
        };

        LinearLayout bar = theme.createCard(act);
        bar.addView(theme.microLabel(act, "Filter Visibility"));
        LinearLayout fWrap = new LinearLayout(act);
        fWrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fwl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fwl.topMargin = SkyTheme.dp(act, 6);
        fWrap.setLayoutParams(fwl);
        final String[] fLabels = {"All", "Above", "Alt ≥ 30°"};
        final Runnable[] rebuildF = new Runnable[1];
        rebuildF[0] = () -> {
            fWrap.removeAllViews();
            fWrap.addView(SkyViewHelpers.segmentedRow(act, theme, fLabels, h.minorFilter(), fi -> {
                h.hapticTick(fWrap);
                h.setMinorFilter(fi);
                rebuildF[0].run();
                refreshFilteredCatalogs.run();
            }));
        };
        rebuildF[0].run();
        bar.addView(fWrap);

        TextView sortLbl = theme.microLabel(act, "Sort Order");
        sortLbl.setPadding(0, SkyTheme.dp(act, 12), 0, SkyTheme.dp(act, 6));
        bar.addView(sortLbl);
        LinearLayout sWrap = new LinearLayout(act);
        sWrap.setOrientation(LinearLayout.VERTICAL);
        final String[] sLabels = {"Mag", "Altitude", "Name"};
        final Runnable[] rebuildS = new Runnable[1];
        rebuildS[0] = () -> {
            sWrap.removeAllViews();
            sWrap.addView(SkyViewHelpers.segmentedRow(act, theme, sLabels, h.minorSort(), si -> {
                h.hapticTick(sWrap);
                h.setMinorSort(si);
                rebuildS[0].run();
                refreshFilteredCatalogs.run();
            }));
        };
        rebuildS[0].run();
        bar.addView(sWrap);
        container.addView(bar);

        LinearLayout lunCard = theme.createCard(act);
        lunCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.MOON, theme.accentIndigo,
                "Lunar Phases & Supermoon Calendar",
                "Phases, Apogee & Perigee Full Moon timing (local time).",
                SkyViewHelpers.badge(act, theme, "Supermoon", theme.accentIndigo, (0x24 << 24) | (theme.accentIndigo & 0x00FFFFFF))));
        lunCard.addView(theme.divider(act));
        List<LunarCalendarEvent> lunars = SkyCatalog.MOON_CALENDAR_DEC2026;
        for (int i = 0; i < lunars.size(); i++) {
            LunarCalendarEvent ev = lunars.get(i);
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, loc.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, loc.tzHours);
            LinearLayout tile = SkyViewHelpers.metricTile(act, theme, Icon.MOON, theme.accentIndigo,
                    ev.badge + " · " + dStr + " " + tStr + " " + loc.tzName,
                    ev.label, ev.detail);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < lunars.size() - 1) ? SkyTheme.dp(act, 6) : 0;
            tile.setLayoutParams(lp);
            lunCard.addView(tile);
        }
        container.addView(lunCard);

        LinearLayout ecCard = theme.createCard(act);
        ecCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.ECLIPSE, theme.accentAmber,
                "Upcoming Eclipses (2027 NASA)",
                "All 5 solar & lunar eclipses of 2027.",
                SkyViewHelpers.badge(act, theme, "5 Eclipses", theme.accentAmber, (0x24 << 24) | (theme.accentAmber & 0x00FFFFFF))));
        ecCard.addView(theme.divider(act));
        List<EclipseEvent> eclipses = SkyCatalog.ECLIPSES_2027;
        for (int i = 0; i < eclipses.size(); i++) {
            EclipseEvent ec = eclipses.get(i);
            long daysLeft = Math.max(0L, Math.round((ec.utcMs - utcMs) / 86400000.0));
            LinearLayout tile = SkyViewHelpers.metricTile(act, theme, Icon.ECLIPSE, theme.accentAmber,
                    ec.kind + " · " + ec.dateIso + " (in " + daysLeft + "d)",
                    ec.type, ec.region);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < eclipses.size() - 1) ? SkyTheme.dp(act, 6) : 0;
            tile.setLayoutParams(lp);
            ecCard.addView(tile);
        }
        container.addView(ecCard);

        LinearLayout dsoCard = theme.createCard(act);
        populateCatalogSection(h, dsoCard, Icon.DSO_GALAXY, theme.accentPurple,
                "Messier Deep-Sky Objects", SkyCatalog.DEEP_SKY, utcMs, false);
        container.addView(dsoCard);

        refreshFilteredCatalogs.run();
        container.addView(cometsCard);
        container.addView(asteroidsCard);

        LinearLayout meteorCard = theme.createCard(act);
        populateCatalogSection(h, meteorCard, Icon.METEOR, theme.accentEmerald,
                "Active Meteor Showers", SkyCatalog.METEOR_SHOWERS, utcMs, false);
        container.addView(meteorCard);
    }

    private static List<CelestialObject> filterAndSort(TabHostBridge h, List<CelestialObject> src, long utcMs) {
        PlaceLocation loc = h.activeLocation();
        List<CelestialObject> out = new ArrayList<>();
        for (CelestialObject o : src) {
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(o.raDeg, o.decDeg, loc.lat, loc.lon, utcMs);
            if (h.minorFilter() == 1 && hz.altDeg < 0.0) continue;
            if (h.minorFilter() == 2 && hz.altDeg < 30.0) continue;
            out.add(o);
        }
        Collections.sort(out, new Comparator<CelestialObject>() {
            @Override
            public int compare(CelestialObject a, CelestialObject b) {
                if (h.minorSort() == 1) {
                    double ha = AstronomyMath.equatorialToHorizontal(a.raDeg, a.decDeg, loc.lat, loc.lon, utcMs).altDeg;
                    double hb = AstronomyMath.equatorialToHorizontal(b.raDeg, b.decDeg, loc.lat, loc.lon, utcMs).altDeg;
                    return Double.compare(hb, ha);
                }
                if (h.minorSort() == 2) return a.name.compareToIgnoreCase(b.name);
                return Double.compare(a.mag, b.mag);
            }
        });
        return out;
    }

    private static void populateCatalogSection(TabHostBridge h, LinearLayout card, Icon icon, int iconColor,
                                               String title, List<CelestialObject> list,
                                               long utcMs, boolean showCount) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        card.removeAllViews();
        card.addView(SkyViewHelpers.cardHeader(act, theme, icon, iconColor,
                showCount ? title + " (" + list.size() + ")" : title, null, null));
        card.addView(theme.divider(act));
        if (list.isEmpty()) {
            card.addView(theme.subtitleText(act, "No targets match current altitude filter."));
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            final CelestialObject o = list.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(o.raDeg, o.decDeg, loc.lat, loc.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.interactiveInnerDrawable(act));
            int px = SkyTheme.dp(act, 12);
            int py = SkyTheme.dp(act, 10);
            row.setPadding(px, py, px, py);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < list.size() - 1) ? SkyTheme.dp(act, 6) : 0;
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(act);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nTv = new TextView(act);
            nTv.setText(o.name);
            nTv.setTextColor(theme.textPrimary);
            nTv.setTextSize(13.5f);
            nTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            nTv.setMaxLines(1);
            nTv.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(nTv);

            String subTxt = o.dsoType != null
                    ? String.format(Locale.US, "%s · Mag %.1f · %s · %s", o.dsoType, o.mag, o.sizeStr, o.constellation)
                    : o.peak != null
                    ? String.format(Locale.US, "Peak %s · ZHR %s · Parent: %s", o.peak, o.zhr, o.parent)
                    : String.format(Locale.US, "Mag %.2f · %s · %s", o.mag, o.constellation, o.raStr);
            TextView sTv = theme.subtitleText(act, subTxt);
            sTv.setTextSize(11.5f);
            SkyViewHelpers.applyTabularNumerals(sTv);
            left.addView(sTv);
            row.addView(left);

            TextView altTv = new TextView(act);
            altTv.setText(String.format(Locale.US, "%.1f°", hz.altDeg));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            altTv.setTextSize(12.5f);
            SkyViewHelpers.applyTabularNumerals(altTv);
            altTv.setPadding(SkyTheme.dp(act, 6), 0, SkyTheme.dp(act, 8), 0);
            row.addView(altTv);

            Button locB = SkyViewHelpers.chipButton(act, theme, "Sky", false, 48);
            locB.setOnClickListener(v -> {
                h.hapticTick(v);
                h.onLocateOnStarMap(o.name);
            });
            row.addView(locB);

            row.setOnClickListener(v -> {
                h.hapticTick(v);
                h.dialogs().showObjectDetail(o);
            });
            card.addView(row);
        }
    }

    private static void addLayerRow(Activity act, SkyTheme theme, LinearLayout parent,
                                    String l1, boolean v1, BoolConsumer c1,
                                    String l2, boolean v2, BoolConsumer c2) {
        CheckBox cb1 = new CheckBox(act);
        cb1.setText(l1);
        cb1.setChecked(v1);
        cb1.setTextColor(theme.textSecondary);
        cb1.setTextSize(12.5f);
        cb1.setButtonTintList(ColorStateList.valueOf(theme.accentSky));
        cb1.setMinHeight(SkyTheme.dp(act, 48));
        cb1.setOnCheckedChangeListener((b, checked) -> c1.accept(checked));

        CheckBox cb2 = new CheckBox(act);
        cb2.setText(l2);
        cb2.setChecked(v2);
        cb2.setTextColor(theme.textSecondary);
        cb2.setTextSize(12.5f);
        cb2.setButtonTintList(ColorStateList.valueOf(theme.accentSky));
        cb2.setMinHeight(SkyTheme.dp(act, 48));
        cb2.setOnCheckedChangeListener((b, checked) -> c2.accept(checked));

        parent.addView(SkyViewHelpers.twoColRow(act, cb1, cb2, 2));
    }

    private static LinearLayout labeledField(Activity act, SkyTheme theme, String label, View field) {
        LinearLayout wrap = new LinearLayout(act);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView lbl = theme.microLabel(act, label);
        lbl.setPadding(0, 0, 0, SkyTheme.dp(act, 4));
        wrap.addView(lbl);
        wrap.addView(field);
        return wrap;
    }

    private static EditText numInput(Activity act, SkyTheme theme, String val, String hint) {
        EditText et = new EditText(act);
        et.setText(val);
        et.setHint(hint);
        et.setHintTextColor(theme.textDim);
        et.setTextColor(theme.textPrimary);
        et.setTextSize(13.5f);
        et.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        SkyViewHelpers.applyTabularNumerals(et);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setBackground(theme.innerDrawable(act));
        int px = SkyTheme.dp(act, 12);
        int py = SkyTheme.dp(act, 10);
        et.setPadding(px, py, px, py);
        et.setMinHeight(SkyTheme.dp(act, 48));
        return et;
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static void addLeftMargin(Activity act, View v, int dp) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (lp == null) {
            lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        lp.leftMargin = SkyTheme.dp(act, dp);
        v.setLayoutParams(lp);
    }

    private static String shortLocName(String name) {
        int comma = name.indexOf(',');
        String s = comma > 0 ? name.substring(0, comma) : name;
        return s.length() > 14 ? s.substring(0, 13) + "…" : s;
    }

    private static String formatOffsetMin(int offsetMin) {
        String sign = offsetMin >= 0 ? "+" : "-";
        int abs = Math.abs(offsetMin);
        return String.format(Locale.US, "%s%dh %02dm", sign, abs / 60, abs % 60);
    }
}
