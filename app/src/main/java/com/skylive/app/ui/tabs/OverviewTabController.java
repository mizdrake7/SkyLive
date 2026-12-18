package com.skylive.app.ui.tabs;

import android.app.Activity;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.SkyViewHelpers;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.HighlightItem;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.JupiterEvent;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.ui.ApparentSizesView;
import com.skylive.app.ui.JupiterMoonsView;
import com.skylive.app.ui.SaturnMoonsView;
import com.skylive.app.ui.SkyIconView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SunMoonDiscView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the Overview homepage tab: highlighted live telemetry hero, 6 icon-badged highlights,
 * Sun & Moon discs, custom 3D planet logo table, apparent sizes, and Jupiter/Saturn moon views.
 */
public final class OverviewTabController {

    private OverviewTabController() {}

    public static void build(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        WeatherData w = h.weather();
        long utcMs = h.observerUtcMs();
        Typeface medTf = Typeface.create("sans-serif-medium", Typeface.NORMAL);

        // 1. M3 Expressive Highlighted Observatory Hero Card
        LinearLayout heroCard = new LinearLayout(act);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setBackground(theme.heroHighlightDrawable(act));
        int hp = SkyTheme.dp(act, SkyTheme.SPACE_XL);
        heroCard.setPadding(hp, hp, hp, hp);
        LinearLayout.LayoutParams hclpHero = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hclpHero.bottomMargin = SkyTheme.dp(act, SkyTheme.CARD_MARGIN_BOTTOM_DP);
        heroCard.setLayoutParams(hclpHero);

        LinearLayout heroTop = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        heroTop.setPadding(0, 0, 0, SkyTheme.dp(act, 12));
        heroTop.setOnClickListener(v -> {
            h.hapticTick(v);
            h.dialogs().showLocationPicker();
        });

        SkyIconView pinBadge = SkyViewHelpers.iconBadge(act, theme, Icon.LOCATION_PIN, theme.accentSky, 36);
        LinearLayout.LayoutParams pblp = (LinearLayout.LayoutParams) pinBadge.getLayoutParams();
        pblp.rightMargin = SkyTheme.dp(act, 10);
        pinBadge.setLayoutParams(pblp);
        heroTop.addView(pinBadge);

        LinearLayout heroLocCol = new LinearLayout(act);
        heroLocCol.setOrientation(LinearLayout.VERTICAL);
        heroLocCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView heroLocTitle = new TextView(act);
        heroLocTitle.setText(loc.name);
        heroLocTitle.setTextColor(theme.textPrimary);
        heroLocTitle.setTextSize(16f);
        heroLocTitle.setTypeface(medTf);
        heroLocTitle.setMaxLines(1);
        heroLocTitle.setEllipsize(TextUtils.TruncateAt.END);
        heroLocCol.addView(heroLocTitle);

        LinearLayout liveRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        liveRow.setPadding(0, SkyTheme.dp(act, 3), 0, 0);
        View skyStatusDot = new View(act);
        int dotSz = SkyTheme.dp(act, 8);
        skyStatusDot.setBackground(theme.pillDrawable(act, theme.accentIndigo, 0));
        LinearLayout.LayoutParams skyDotLp = new LinearLayout.LayoutParams(dotSz, dotSz);
        skyDotLp.rightMargin = SkyTheme.dp(act, 6);
        skyStatusDot.setLayoutParams(skyDotLp);
        liveRow.addView(skyStatusDot);

        TextView telemetryTopLine = new TextView(act);
        telemetryTopLine.setTextColor(theme.textMuted);
        telemetryTopLine.setTextSize(12f);
        telemetryTopLine.setMaxLines(1);
        telemetryTopLine.setEllipsize(TextUtils.TruncateAt.END);
        SkyViewHelpers.applyTabularNumerals(telemetryTopLine);
        liveRow.addView(telemetryTopLine);
        heroLocCol.addView(liveRow);
        heroTop.addView(heroLocCol);

        String statusBadgeTxt = (w.fallback && w.cachedFromDisk) ? "CACHED" : "LIVE";
        int statusBadgeFg = (w.fallback && w.cachedFromDisk) ? theme.accentAmber : theme.accentEmerald;
        TextView heroLiveBadgeTv = SkyViewHelpers.badge(act, theme, statusBadgeTxt, statusBadgeFg,
                (0x26 << 24) | (statusBadgeFg & 0x00FFFFFF));
        heroLiveBadgeTv.setOnClickListener(v -> {
            h.hapticTick(v);
            Toast.makeText(act, "Refreshing live telemetry…", Toast.LENGTH_SHORT).show();
            h.refreshAllLiveFeeds();
        });
        heroTop.addView(heroLiveBadgeTv);
        heroCard.addView(heroTop);

        // Hero Highlighted Dual Telemetry Modules
        LinearLayout weatherHeroTile = new LinearLayout(act);
        weatherHeroTile.setOrientation(LinearLayout.VERTICAL);
        weatherHeroTile.setBackground(theme.interactiveInnerDrawable(act));
        int tp = SkyTheme.dp(act, 14);
        weatherHeroTile.setPadding(tp, tp, tp, tp);
        weatherHeroTile.setOnClickListener(v -> h.switchTab(SkyCatalog.TAB_WEATHER));

        LinearLayout wTileHead = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        wTileHead.addView(SkyViewHelpers.iconBadge(act, theme, Icon.TAB_WEATHER, theme.accentSky, 30));
        TextView wTileLbl = new TextView(act);
        wTileLbl.setText("Live Weather");
        SkyViewHelpers.styleMicroLabel(wTileLbl, theme);
        wTileLbl.setPadding(SkyTheme.dp(act, 8), 0, 0, 0);
        wTileHead.addView(wTileLbl);
        weatherHeroTile.addView(wTileHead);

        TextView heroWeatherTempTv = new TextView(act);
        heroWeatherTempTv.setText(AstronomyMath.fmtTemp(w.tempC, h.isFahrenheit()));
        heroWeatherTempTv.setTextColor(theme.textPrimary);
        heroWeatherTempTv.setTextSize(28f);
        heroWeatherTempTv.setTypeface(medTf);
        heroWeatherTempTv.setIncludeFontPadding(false);
        SkyViewHelpers.applyTabularNumerals(heroWeatherTempTv);
        heroWeatherTempTv.setPadding(0, SkyTheme.dp(act, 8), 0, SkyTheme.dp(act, 4));
        weatherHeroTile.addView(heroWeatherTempTv);

        TextView heroWeatherMetaTv = new TextView(act);
        heroWeatherMetaTv.setTextColor(theme.textMuted);
        heroWeatherMetaTv.setTextSize(11.5f);
        heroWeatherMetaTv.setMaxLines(1);
        heroWeatherMetaTv.setEllipsize(TextUtils.TruncateAt.END);
        weatherHeroTile.addView(heroWeatherMetaTv);

        TextView heroSkyIndexBadgeTv = SkyViewHelpers.badge(act, theme, "Sky Index --",
                theme.onPrimaryContainer, theme.primaryContainer);
        LinearLayout.LayoutParams sibLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sibLp.topMargin = SkyTheme.dp(act, 8);
        heroSkyIndexBadgeTv.setLayoutParams(sibLp);
        weatherHeroTile.addView(heroSkyIndexBadgeTv);

        LinearLayout skyHeroTile = new LinearLayout(act);
        skyHeroTile.setOrientation(LinearLayout.VERTICAL);
        skyHeroTile.setBackground(theme.interactiveInnerDrawable(act));
        skyHeroTile.setPadding(tp, tp, tp, tp);
        skyHeroTile.setOnClickListener(v -> h.switchTab(SkyCatalog.TAB_STARMAP));

        LinearLayout sTileHead = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        sTileHead.addView(SkyViewHelpers.iconBadge(act, theme, Icon.TELEMETRY_CLOCK, theme.accentAmber, 30));
        TextView sTileLbl = new TextView(act);
        sTileLbl.setText("Observatory Sky");
        SkyViewHelpers.styleMicroLabel(sTileLbl, theme);
        sTileLbl.setPadding(SkyTheme.dp(act, 8), 0, 0, 0);
        sTileHead.addView(sTileLbl);
        skyHeroTile.addView(sTileHead);

        TextView heroSunAltTv = new TextView(act);
        heroSunAltTv.setTextColor(theme.textPrimary);
        heroSunAltTv.setTextSize(17f);
        heroSunAltTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(heroSunAltTv);
        heroSunAltTv.setPadding(0, SkyTheme.dp(act, 10), 0, SkyTheme.dp(act, 4));
        skyHeroTile.addView(heroSunAltTv);

        TextView heroLstTv = new TextView(act);
        heroLstTv.setTextColor(theme.accentSky);
        heroLstTv.setTextSize(13f);
        heroLstTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(heroLstTv);
        skyHeroTile.addView(heroLstTv);

        TextView moonQuickTv = SkyViewHelpers.badge(act, theme, "Moon 24% · Crescent",
                theme.accentPurple, (0x24 << 24) | (theme.accentPurple & 0x00FFFFFF));
        LinearLayout.LayoutParams mqlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mqlp.topMargin = SkyTheme.dp(act, 8);
        moonQuickTv.setLayoutParams(mqlp);
        skyHeroTile.addView(moonQuickTv);

        heroCard.addView(SkyViewHelpers.twoColRow(act, weatherHeroTile, skyHeroTile, 10));

        // Perfectly centered 4-column Daylight & AQI Mini Strip (fixed center alignment & padding)
        TextView heroSunriseTv = new TextView(act);
        TextView heroNoonTv = new TextView(act);
        TextView heroSunsetTv = new TextView(act);
        TextView heroAqiTv = new TextView(act);
        heroCard.addView(SkyViewHelpers.createCardRow(act, 6, 0,
                miniHeroPill(act, theme, Icon.SUN, theme.accentAmber, "Sunrise", heroSunriseTv),
                miniHeroPill(act, theme, Icon.RADIATION, theme.accentSky, "Noon", heroNoonTv),
                miniHeroPill(act, theme, Icon.MOON, theme.accentIndigo, "Sunset", heroSunsetTv),
                miniHeroPill(act, theme, Icon.AIR_QUALITY, theme.accentEmerald, "US AQI", heroAqiTv)));

        container.addView(heroCard);

        // 2. Highlights with custom Vector Icon Badges
        LinearLayout hiCard = theme.createCard(act);
        hiCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_OVERVIEW, theme.accentAmber,
                "Live Sky, Space & Astrology Highlights",
                "Tap any highlight card to open its module.", null));
        hiCard.addView(theme.divider(act));
        for (int i = 0; i < SkyCatalog.HIGHLIGHTS.size(); i += 2) {
            HighlightItem a = SkyCatalog.HIGHLIGHTS.get(i);
            HighlightItem b = (i + 1 < SkyCatalog.HIGHLIGHTS.size()) ? SkyCatalog.HIGHLIGHTS.get(i + 1) : null;
            int mb = (i + 2 < SkyCatalog.HIGHLIGHTS.size()) ? SkyTheme.SPACE_SM : 0;
            hiCard.addView(SkyViewHelpers.twoColRow(act,
                    highlightTile(h, a, i), b != null ? highlightTile(h, b, i + 1) : null, mb));
        }
        container.addView(hiCard);

        // 3. Sun & Moon Cards
        TextView[] liveAltHolder = new TextView[2]; // [0]=sun, [1]=moon
        container.addView(sunMoonCard(h, SkyCatalog.SUN, true, utcMs, liveAltHolder));
        container.addView(sunMoonCard(h, SkyCatalog.MOON, false, utcMs, liveAltHolder));

        // 4. Planets Table with custom 3D Planet Logos
        LinearLayout pCard = theme.createCard(act);
        pCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PLANET_SATURN, theme.accentAmber,
                "The Planets (Astronomy & Zodiac)",
                "Live Alt/Az from " + loc.name + " · Tap any planet for details.", null));
        pCard.addView(theme.divider(act));

        List<TextView> planetAltTvs = new ArrayList<>();
        List<CelestialObject> planets = SkyCatalog.PLANETS;
        for (int i = 0; i < planets.size(); i++) {
            CelestialObject p = planets.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    p.raDeg, p.decDeg, loc.lat, loc.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.interactiveInnerDrawable(act));
            int px = SkyTheme.dp(act, 12);
            int py = SkyTheme.dp(act, 10);
            row.setPadding(px, py, px, py);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = (i < planets.size() - 1) ? SkyTheme.dp(act, 8) : 0;
            row.setLayoutParams(rlp);

            SkyIconView pLogo = SkyViewHelpers.iconBadge(act, theme,
                    SkyViewHelpers.planetIconFor(p.name), p.color, 40);
            LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) pLogo.getLayoutParams();
            dlp.rightMargin = SkyTheme.dp(act, 12);
            pLogo.setLayoutParams(dlp);
            row.addView(pLogo);

            LinearLayout left = new LinearLayout(act);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nameTv = new TextView(act);
            nameTv.setText(p.name + " · " + p.constellation);
            nameTv.setTextColor(theme.textPrimary);
            nameTv.setTextSize(14f);
            nameTv.setTypeface(medTf);
            nameTv.setMaxLines(1);
            nameTv.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(nameTv);

            TextView metaTv = new TextView(act);
            metaTv.setText(String.format(Locale.US, "Mag %.2f · %.1f″ · %s", p.mag, p.diameterArcsec, p.tropSign));
            metaTv.setTextColor(p.retrograde ? theme.accentRose : theme.accentPurple);
            metaTv.setTextSize(11.5f);
            metaTv.setMaxLines(1);
            metaTv.setEllipsize(TextUtils.TruncateAt.END);
            SkyViewHelpers.applyTabularNumerals(metaTv);
            left.addView(metaTv);
            row.addView(left);

            TextView altTv = new TextView(act);
            altTv.setText(String.format(Locale.US, "%.1f° %s", hz.altDeg, hz.compass));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTextSize(12.5f);
            altTv.setTypeface(medTf);
            SkyViewHelpers.applyTabularNumerals(altTv);
            altTv.setPadding(SkyTheme.dp(act, 8), 0, SkyTheme.dp(act, 8), 0);
            planetAltTvs.add(altTv);
            row.addView(altTv);

            Button skyBtn = SkyViewHelpers.chipButton(act, theme, "Sky", false, 48);
            skyBtn.setOnClickListener(v -> {
                h.hapticTick(v);
                h.onLocateOnStarMap(p.name);
            });
            row.addView(skyBtn);

            row.setOnClickListener(v -> {
                h.hapticTick(v);
                h.dialogs().showObjectDetail(p);
            });
            pCard.addView(row);
        }
        container.addView(pCard);

        // 5. Apparent Sizes
        LinearLayout sizeCard = theme.createCard(act);
        sizeCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_SOLAR3D, theme.accentSky,
                "Apparent Sizes of the Planets",
                "Proportional angular diameters in arcseconds (″).", null));
        ApparentSizesView sizesView = new ApparentSizesView(act, theme);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 156));
        slp.topMargin = SkyTheme.dp(act, 10);
        sizesView.setLayoutParams(slp);
        sizesView.setBackground(theme.innerDrawable(act));
        sizeCard.addView(sizesView);
        sizeCard.addView(theme.divider(act));
        sizeCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.PLANET_JUPITER, theme.accentAmber, "Largest", "Jupiter 38.6″", null),
                SkyViewHelpers.metricTile(act, theme, Icon.PLANET_NEPTUNE, theme.accentSky, "Smallest", "Neptune 2.3″", null), 0));
        container.addView(sizeCard);

        // 6. Jupiter Moons + Slider + Galilean Phenomena
        LinearLayout jupCard = theme.createCard(act);
        TextView jOffsetTv = new TextView(act);
        jOffsetTv.setText(String.format(Locale.US, "%+.1fh", h.jupiterOffsetHours()));
        jOffsetTv.setTextColor(theme.accentSky);
        jOffsetTv.setTextSize(13f);
        jOffsetTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(jOffsetTv);
        jupCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PLANET_JUPITER, theme.accentAmber,
                "The Moons of Jupiter",
                "Io, Europa, Ganymede & Callisto (±48h scrubber)", jOffsetTv));

        JupiterMoonsView jupView = new JupiterMoonsView(act, theme);
        jupView.setOffsetHours(h.jupiterOffsetHours());
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 118));
        jlp.topMargin = SkyTheme.dp(act, 10);
        jupView.setLayoutParams(jlp);
        jupView.setBackground(theme.innerDrawable(act));
        jupCard.addView(jupView);

        SaturnMoonsView satView = new SaturnMoonsView(act, theme);
        satView.setOffsetHours(h.jupiterOffsetHours());

        LinearLayout sliderRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = SkyTheme.dp(act, 8);
        sliderRow.setLayoutParams(srlp);

        Button nowBtn = SkyViewHelpers.chipButton(act, theme, "Now", false, 48);
        SeekBar jSeek = new SeekBar(act);
        jSeek.setMax(192);
        jSeek.setProgress(Math.round((h.jupiterOffsetHours() + 48f) * 2f));
        jSeek.setMinimumHeight(SkyTheme.dp(act, 48));
        if (jSeek.getProgressDrawable() != null) jSeek.getProgressDrawable().setTint(theme.accentSky);
        if (jSeek.getThumb() != null) jSeek.getThumb().setTint(theme.accentSky);
        jSeek.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nowBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            h.setJupiterOffsetHours(0f);
            jSeek.setProgress(96);
            jOffsetTv.setText("+0.0h");
            jupView.setOffsetHours(0f);
            satView.setOffsetHours(0f);
        });
        jSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                float hrs = (progress - 96) * 0.5f;
                h.setJupiterOffsetHours(hrs);
                jOffsetTv.setText(String.format(Locale.US, "%+.1fh", hrs));
                jupView.setOffsetHours(hrs);
                satView.setOffsetHours(hrs);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        sliderRow.addView(nowBtn);
        sliderRow.addView(jSeek);
        jupCard.addView(sliderRow);

        jupCard.addView(theme.divider(act));
        jupCard.addView(theme.microLabel(act, "Upcoming Galilean Phenomena (Local Time)"));
        for (int i = 0; i < SkyCatalog.JUPITER_EVENTS.size(); i++) {
            JupiterEvent ev = SkyCatalog.JUPITER_EVENTS.get(i);
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, loc.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, loc.tzHours);
            LinearLayout kv = SkyViewHelpers.kvRow(act, theme,
                    dStr + " " + tStr + " · " + ev.satellite, ev.event, theme.textPrimary);
            if (i == 0) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) kv.getLayoutParams();
                lp.topMargin = SkyTheme.dp(act, 6);
                kv.setLayoutParams(lp);
            }
            jupCard.addView(kv);
        }
        container.addView(jupCard);

        // 7. Saturn Rings & Moons
        LinearLayout satCard = theme.createCard(act);
        Button flySaturn = SkyViewHelpers.tonalButton(act, theme, "3D View");
        flySaturn.setOnClickListener(v -> {
            h.hapticTick(v);
            h.onFocusIn3D("Saturn");
        });
        satCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PLANET_SATURN, theme.accentAmber,
                "The Moons & Rings of Saturn",
                "Titan, Rhea, Dione, Tethys & Enceladus", flySaturn));
        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 168));
        salp.topMargin = SkyTheme.dp(act, 10);
        satView.setLayoutParams(salp);
        satView.setBackground(theme.innerDrawable(act));
        satCard.addView(satView);
        satCard.addView(theme.divider(act));
        satCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.PLANET_SATURN, theme.accentAmber, "Apparent Ø", "18.0″ (Globe)", "Mag 0.62 · ♈ 07°59′ ℞"),
                SkyViewHelpers.metricTile(act, theme, Icon.TARGET_SKY, theme.accentSky, "Coordinates", "00h 33m 21s", "+00° 47′ 45″ · Cetus"), 0));
        container.addView(satCard);

        h.bindOverviewLiveViews(
                skyStatusDot, telemetryTopLine, heroLiveBadgeTv,
                heroWeatherTempTv, heroWeatherMetaTv, heroSkyIndexBadgeTv,
                heroSunAltTv, heroLstTv,
                heroSunriseTv, heroNoonTv, heroSunsetTv, heroAqiTv,
                liveAltHolder[0], liveAltHolder[1], planetAltTvs);
        h.onOverviewTelemetryBound();
    }

    /**
     * Optically centered compact telemetry pill (Sunrise / Noon / Sunset / US AQI) with symmetric padding.
     */
    private static LinearLayout miniHeroPill(Activity act, SkyTheme theme, Icon icon, int color,
                                             String label, TextView valTv) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setMinimumHeight(SkyTheme.dp(act, 76));
        box.setBackground(theme.innerDrawable(act));
        box.setPadding(SkyTheme.dp(act, 6), SkyTheme.dp(act, 10),
                SkyTheme.dp(act, 6), SkyTheme.dp(act, 10));

        SkyIconView iv = new SkyIconView(act, theme, icon, color, false);
        int sz = SkyTheme.dp(act, 18);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
        ilp.gravity = Gravity.CENTER_HORIZONTAL;
        ilp.bottomMargin = SkyTheme.dp(act, 5);
        box.addView(iv, ilp);

        TextView kTv = new TextView(act);
        kTv.setText(label);
        kTv.setTextColor(theme.textMuted);
        kTv.setTextSize(10.5f);
        kTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        kTv.setIncludeFontPadding(false);
        kTv.setGravity(Gravity.CENTER);
        kTv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        kTv.setMaxLines(1);
        kTv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        klp.gravity = Gravity.CENTER_HORIZONTAL;
        kTv.setLayoutParams(klp);
        box.addView(kTv);

        valTv.setTextColor(theme.textPrimary);
        valTv.setTextSize(12f);
        valTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valTv.setIncludeFontPadding(false);
        valTv.setGravity(Gravity.CENTER);
        valTv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        valTv.setMaxLines(1);
        valTv.setEllipsize(TextUtils.TruncateAt.END);
        SkyViewHelpers.applyTabularNumerals(valTv);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.gravity = Gravity.CENTER_HORIZONTAL;
        vlp.topMargin = SkyTheme.dp(act, 4);
        valTv.setLayoutParams(vlp);
        box.addView(valTv);
        return box;
    }

    private static LinearLayout highlightTile(TabHostBridge h, HighlightItem item, int idx) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        Icon[] hiIcons = {Icon.PLANET_JUPITER, Icon.MOON, Icon.METEOR, Icon.AURORA, Icon.PROBE, Icon.HOROSCOPE};
        int[] hiCols = {theme.accentAmber, theme.accentIndigo, theme.accentPink, theme.accentEmerald, theme.accentSky, theme.accentPurple};
        Icon icon = hiIcons[idx % hiIcons.length];
        int col = hiCols[idx % hiCols.length];

        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.interactiveInnerDrawable(act));
        int p = SkyTheme.dp(act, 12);
        box.setPadding(p, p, p, p);

        LinearLayout head = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        head.addView(SkyViewHelpers.iconBadge(act, theme, icon, col, 34));
        TextView tag = SkyViewHelpers.badge(act, theme, item.tag, col, (0x24 << 24) | (col & 0x00FFFFFF));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = SkyTheme.dp(act, 8);
        tag.setLayoutParams(tlp);
        head.addView(tag);
        box.addView(head);

        TextView tTv = new TextView(act);
        tTv.setText(item.title);
        tTv.setTextColor(theme.textPrimary);
        tTv.setTextSize(13.5f);
        tTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tTv.setPadding(0, SkyTheme.dp(act, 8), 0, SkyTheme.dp(act, 3));
        box.addView(tTv);

        TextView dTv = new TextView(act);
        dTv.setText(item.detail);
        dTv.setTextColor(theme.textMuted);
        dTv.setTextSize(11.5f);
        dTv.setLineSpacing(0f, 1.25f);
        box.addView(dTv);

        box.setOnClickListener(v -> h.switchTab(item.targetTab));
        return box;
    }

    private static LinearLayout sunMoonCard(TabHostBridge h, CelestialObject body, boolean isSun,
                                            long utcMs, TextView[] liveAltHolder) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        LinearLayout card = theme.createCard(act);
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                body.raDeg, body.decDeg, loc.lat, loc.lon, utcMs);

        LinearLayout top = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        SunMoonDiscView disc = new SunMoonDiscView(act, isSun, 0.24, theme);
        int sz = SkyTheme.dp(act, 64);
        top.addView(disc, new LinearLayout.LayoutParams(sz, sz));

        LinearLayout info = new LinearLayout(act);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = SkyTheme.dp(act, 12);
        info.setLayoutParams(ilp);

        TextView title = new TextView(act);
        title.setText(isSun ? "The Sun · ♐ 10°49′ Sagittarius" : "The Moon · Waning Crescent 24%");
        title.setTextColor(theme.textPrimary);
        title.setTextSize(15f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setIncludeFontPadding(false);
        info.addView(title);

        TextView sub = new TextView(act);
        sub.setText(String.format(Locale.US, "Mag %.2f · Ø %.1f″ · %s",
                body.mag, body.diameterArcsec, body.constellation));
        sub.setTextColor(theme.textMuted);
        sub.setTextSize(12f);
        SkyViewHelpers.applyTabularNumerals(sub);
        sub.setPadding(0, SkyTheme.dp(act, 4), 0, SkyTheme.dp(act, 4));
        info.addView(sub);

        TextView altAz = new TextView(act);
        altAz.setText(String.format(Locale.US, "Alt %.1f° · Az %.0f° (%s)", hz.altDeg, hz.azDeg, hz.compass));
        altAz.setTextColor(theme.accentSky);
        altAz.setTextSize(12.5f);
        altAz.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        SkyViewHelpers.applyTabularNumerals(altAz);
        liveAltHolder[isSun ? 0 : 1] = altAz;
        info.addView(altAz);
        top.addView(info);

        Button det = SkyViewHelpers.chipButton(act, theme, "Details", false, 48);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = SkyTheme.dp(act, 8);
        det.setLayoutParams(blp);
        det.setOnClickListener(v -> {
            h.hapticTick(v);
            h.dialogs().showObjectDetail(body);
        });
        top.addView(det);
        card.addView(top);

        card.addView(theme.divider(act));
        card.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.TARGET_SKY, theme.accentSky, "R.A. / Decl.", body.raStr, body.decStr),
                SkyViewHelpers.metricTile(act, theme, isSun ? Icon.SUN : Icon.MOON,
                        isSun ? theme.accentAmber : theme.accentIndigo,
                        isSun ? "Zodiac" : "Age & Tithi",
                        body.tropSign, isSun ? "IAU: Ophiuchus · 125 sfu" : "24.37d · Krishna Dashami"),
                0));
        return card;
    }
}
