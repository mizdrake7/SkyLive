package com.skylive.app.ui.tabs;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.SkyViewHelpers;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.Advisory;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.DailyPoint;
import com.skylive.app.model.SkyModels.HourlyPoint;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.WeatherModel;
import com.skylive.app.ui.AnimatedWeatherHeroView;
import com.skylive.app.ui.HourlyChartView;
import com.skylive.app.ui.HourlyChartView.Mode;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SunArcView;
import com.skylive.app.ui.TempRangeBarView;

import java.util.List;
import java.util.Locale;

/**
 * Builds the Weather & AQI tab with complete SkyIndex feature parity:
 * animated sky hero, offline cached pill, advisories, 2h minutely precipitation nowcast,
 * 8 atmospheric telemetry tiles (wet-bulb, Beaufort, barometric trend, freezing level),
 * atmosphere & physics (CAPE, VPD, abs humidity, elevation, air density),
 * interactive 24h chart, CAMS AQI + pollen counts, and 7D/14D tappable extended forecast.
 */
public final class WeatherTabController {

    private WeatherTabController() {}

    public static void build(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();
        WeatherData w = h.weather();
        AirQualityData aq = h.aqi();
        boolean useF = h.isFahrenheit();
        Typeface medTf = Typeface.create("sans-serif-medium", Typeface.NORMAL);

        // Auto-Location Prompt / Status Card when device GPS is not yet granted or currently resolving
        String gpsMsg = h.gpsStatusMessage();
        if (!h.repo().hasChosenLocation() || h.gpsFetching() || (gpsMsg != null && !gpsMsg.isEmpty())) {
            LinearLayout locBanner = theme.createCard(act);
            boolean hasPerm = h.hasLocationPermission();
            locBanner.addView(theme.titleText(act, h.gpsFetching() ? "Detecting Your Location…"
                    : hasPerm ? "Location Telemetry" : "Auto-Location Disabled"));

            String bannerMsg = h.gpsFetching()
                    ? "Acquiring device GPS coordinates to load local forecast, cloud cover & AQI…"
                    : (gpsMsg != null && !gpsMsg.isEmpty())
                    ? gpsMsg + " · Currently showing " + loc.name + "."
                    : "Grant location access or choose a city to load hyper-local weather & AQI automatically.";
            TextView locSub = theme.subtitleText(act, bannerMsg);
            locSub.setPadding(0, SkyTheme.dp(act, 6), 0, SkyTheme.dp(act, 12));
            locBanner.addView(locSub);

            if (!h.gpsFetching()) {
                Button allowBtn = SkyViewHelpers.filledButton(act, theme, hasPerm ? "Detect GPS" : "Enable GPS");
                allowBtn.setOnClickListener(v -> {
                    h.hapticTick(v);
                    h.onRequestGpsLocation();
                });
                Button pickBtn = SkyViewHelpers.tonalButton(act, theme, "Pick City");
                pickBtn.setOnClickListener(v -> {
                    h.hapticTick(v);
                    h.dialogs().showLocationPicker();
                });
                locBanner.addView(SkyViewHelpers.twoColRow(act, allowBtn, pickBtn, 0));
            }
            container.addView(locBanner);
        }

        // Animated M3 Expressive SkyIndex Hero Card (24dp corner radius)
        FrameLayout heroFrame = new FrameLayout(act);
        heroFrame.setBackground(theme.heroCardDrawable(act));
        heroFrame.setClipToOutline(true);
        LinearLayout.LayoutParams hflp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hflp.bottomMargin = SkyTheme.dp(act, SkyTheme.CARD_MARGIN_BOTTOM_DP);
        heroFrame.setLayoutParams(hflp);

        AnimatedWeatherHeroView weatherHeroView = new AnimatedWeatherHeroView(act, theme);
        weatherHeroView.setCondition(w.isDay, w.weatherCode);
        weatherHeroView.setActive(h.isResumed() && h.activeTab() == SkyCatalog.TAB_WEATHER);
        h.bindWeatherHeroView(weatherHeroView);
        heroFrame.addView(weatherHeroView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout heroOverlay = new LinearLayout(act);
        heroOverlay.setOrientation(LinearLayout.VERTICAL);
        int hp = SkyTheme.dp(act, SkyTheme.SPACE_XL);
        heroOverlay.setPadding(hp, hp, hp, hp);

        LinearLayout badgeRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        boolean isOfflineCached = w.fallback;
        String sourceBadge = isOfflineCached
                ? (w.cachedFromDisk && w.cachedTimestampMs > 0L
                ? "Offline · Cached " + AstronomyMath.fmtRelativeCacheTime(w.cachedTimestampMs, loc.tzHours)
                : "Offline · Est.")
                : "SKYINDEX LIVE";
        int badgeFg = isOfflineCached ? theme.accentAmber : theme.onPrimaryContainer;
        int badgeBg = isOfflineCached ? ((0x26 << 24) | (theme.accentAmber & 0x00FFFFFF)) : theme.primaryContainer;
        badgeRow.addView(SkyViewHelpers.badge(act, theme, sourceBadge, badgeFg, badgeBg));

        TextView srcTv = new TextView(act);
        srcTv.setText("  " + w.modelLabel);
        srcTv.setTextColor(theme.textSecondary);
        srcTv.setTextSize(12f);
        srcTv.setMaxLines(1);
        srcTv.setEllipsize(TextUtils.TruncateAt.END);
        srcTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        badgeRow.addView(srcTv);

        Button gpsPill = SkyViewHelpers.tonalButton(act, theme, h.gpsFetching() ? "GPS…" : "⌖ GPS");
        gpsPill.setTextSize(12f);
        gpsPill.setPadding(SkyTheme.dp(act, 14), SkyTheme.dp(act, 8), SkyTheme.dp(act, 14), SkyTheme.dp(act, 8));
        gpsPill.setOnClickListener(v -> {
            h.hapticTick(v);
            h.onRequestGpsLocation();
        });
        badgeRow.addView(gpsPill);
        heroOverlay.addView(badgeRow);

        LinearLayout tempRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(act, 14);
        tempRow.setLayoutParams(trlp);

        TextView heroTempTv = new TextView(act);
        heroTempTv.setText(AstronomyMath.fmtTemp(w.tempC, useF));
        SkyViewHelpers.styleHeroValue(heroTempTv, theme);
        tempRow.addView(heroTempTv);

        LinearLayout condCol = new LinearLayout(act);
        condCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cclp.leftMargin = SkyTheme.dp(act, 16);
        condCol.setLayoutParams(cclp);

        TextView condTv = new TextView(act);
        condTv.setText(AstronomyMath.wmoSymbol(w.weatherCode) + "  " + AstronomyMath.wmoLabel(w.weatherCode));
        condTv.setTextColor(theme.accentSky);
        condTv.setTextSize(16f);
        condTv.setTypeface(medTf);
        condCol.addView(condTv);

        double hi = w.daily.isEmpty() ? w.tempC + 3 : w.daily.get(0).tempMaxC;
        double lo = w.daily.isEmpty() ? w.tempC - 3 : w.daily.get(0).tempMinC;
        String yestNote = "";
        if (!Double.isNaN(w.yesterdayMaxC)) {
            double diff = useF ? (hi - w.yesterdayMaxC) * 9.0 / 5.0 : (hi - w.yesterdayMaxC);
            long dRound = Math.round(diff);
            if (dRound > 0) yestNote = " · " + dRound + "° warmer than yesterday";
            else if (dRound < 0) yestNote = " · " + Math.abs(dRound) + "° cooler than yesterday";
            else yestNote = " · Same high as yesterday";
        }
        TextView subTv = new TextView(act);
        subTv.setText(String.format(Locale.US, "Feels %s · H %s / L %s%s\n%s",
                AstronomyMath.fmtTemp(w.apparentTempC, useF),
                AstronomyMath.fmtTemp(hi, useF),
                AstronomyMath.fmtTemp(lo, useF),
                yestNote,
                loc.name));
        subTv.setTextColor(theme.textSecondary);
        subTv.setTextSize(12.5f);
        subTv.setLineSpacing(0f, 1.32f);
        SkyViewHelpers.applyTabularNumerals(subTv);
        subTv.setPadding(0, SkyTheme.dp(act, 4), 0, 0);
        subTv.setOnClickListener(v -> {
            h.hapticTick(v);
            h.dialogs().showLocationPicker();
        });
        condCol.addView(subTv);
        tempRow.addView(condCol);
        heroOverlay.addView(tempRow);

        // Stargazing Sky Index Tile
        int skyScore = AstronomyMath.computeStargazingScore(w.cloudCoverPct, w.humidityPct, aq.aod, 0.24);
        String sgNote = skyScore >= 75 ? "Prime clarity for deep-sky & planetary observing."
                : skyScore >= 45 ? "Fair seeing; best suited for Moon & bright planets."
                : "High clouds or haze reducing telescope transparency.";
        int sgColor = skyScore >= 75 ? theme.accentEmerald : skyScore >= 45 ? theme.accentAmber : theme.accentRose;
        LinearLayout sgBox = SkyViewHelpers.metricTile(act, theme, Icon.TAB_OVERVIEW, sgColor,
                "Stargazing Sky Index", skyScore + " / 100", sgNote, sgColor);
        LinearLayout.LayoutParams sglp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sglp.topMargin = SkyTheme.dp(act, 14);
        sglp.bottomMargin = SkyTheme.dp(act, 12);
        sgBox.setLayoutParams(sglp);
        heroOverlay.addView(sgBox);

        // Model Selector + Refresh M3 Tonal Pill
        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        Spinner modelSpin = new Spinner(act);
        String[] modelNames = new String[WeatherModel.values().length];
        for (int i = 0; i < WeatherModel.values().length; i++) modelNames[i] = WeatherModel.values()[i].label;
        modelSpin.setAdapter(h.themedSpinnerAdapter(modelNames));
        modelSpin.setSelection(h.weatherModel().ordinal(), false);
        modelSpin.setBackground(theme.innerDrawable(act));
        modelSpin.setMinimumHeight(SkyTheme.dp(act, 48));
        modelSpin.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        modelSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                WeatherModel picked = WeatherModel.values()[pos];
                if (picked != h.weatherModel()) {
                    h.setWeatherModel(picked);
                    h.repo().setWeatherModel(picked);
                    h.refreshAllLiveFeeds();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ctrlRow.addView(modelSpin);

        Button refreshBtn = SkyViewHelpers.tonalButton(act, theme, "↻ Refresh");
        LinearLayout.LayoutParams rblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rblp.leftMargin = SkyTheme.dp(act, 10);
        refreshBtn.setLayoutParams(rblp);
        refreshBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            Toast.makeText(act, "Refreshing live weather & AQI…", Toast.LENGTH_SHORT).show();
            h.refreshAllLiveFeeds();
        });
        ctrlRow.addView(refreshBtn);
        heroOverlay.addView(ctrlRow);

        heroFrame.addView(heroOverlay);
        container.addView(heroFrame);

        // Weather Advisories (from SkyIndex)
        List<Advisory> advList = AstronomyMath.buildAdvisories(w, aq, useF);
        if (!advList.isEmpty()) {
            LinearLayout advCard = theme.createCard(act);
            advCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.AURORA, theme.accentAmber,
                    "Active Weather Advisories", advList.size() + " active alerts for " + loc.name, null));
            advCard.addView(theme.divider(act));
            for (int i = 0; i < advList.size(); i++) {
                Advisory adv = advList.get(i);
                LinearLayout tile = SkyViewHelpers.metricTile(act, theme, Icon.UV_RAY, theme.tintColor(adv.color),
                        adv.title, adv.detail, null, theme.textPrimary);
                if (i < advList.size() - 1) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = SkyTheme.dp(act, 8);
                    tile.setLayoutParams(lp);
                }
                advCard.addView(tile);
            }
            container.addView(advCard);
        }

        // 2-Hour Precipitation Nowcast (minutely_15 from SkyIndex)
        if (!w.minutelyPrecipMm.isEmpty()) {
            LinearLayout minCard = theme.createCard(act);
            String sum = w.minutelySummary.isEmpty() ? "15-min precipitation tracking active." : w.minutelySummary;
            minCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.RAIN, theme.accentSky,
                    "2-Hour Precipitation Nowcast", sum,
                    SkyViewHelpers.badge(act, theme, "15m Slots", theme.accentSky, theme.chipActiveBg)));
            minCard.addView(theme.divider(act));
            LinearLayout bars = SkyViewHelpers.horizontalRow(act, Gravity.BOTTOM);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 46));
            bars.setLayoutParams(blp);
            double peakMm = 0.5;
            for (double v : w.minutelyPrecipMm) peakMm = Math.max(peakMm, v);
            int slots = Math.min(8, w.minutelyPrecipMm.size());
            for (int i = 0; i < slots; i++) {
                double mm = w.minutelyPrecipMm.get(i);
                LinearLayout col = new LinearLayout(act);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (i > 0) clp.leftMargin = SkyTheme.dp(act, 4);
                col.setLayoutParams(clp);

                int barH = Math.max(SkyTheme.dp(act, 4), (int) Math.round((mm / peakMm) * SkyTheme.dp(act, 28)));
                View bar = new View(act);
                bar.setBackground(theme.pillDrawable(act, mm > 0.05 ? theme.accentSky : theme.border, 0));
                col.addView(bar, new LinearLayout.LayoutParams(SkyTheme.dp(act, 14), barH));

                TextView tLbl = new TextView(act);
                tLbl.setText((i * 15) + "m");
                tLbl.setTextColor(theme.textDim);
                tLbl.setTextSize(10f);
                SkyViewHelpers.applyTabularNumerals(tLbl);
                tLbl.setPadding(0, SkyTheme.dp(act, 3), 0, 0);
                col.addView(tLbl);
                bars.addView(col);
            }
            minCard.addView(bars);
            container.addView(minCard);
        }

        // 8 SkyIndex Atmospheric Telemetry Metric Tiles
        double visKm = w.hourly.isEmpty() ? 14.0 : w.hourly.get(0).visibilityM / 1000.0;
        double visM = w.hourly.isEmpty() ? 14000.0 : w.hourly.get(0).visibilityM;
        double uvNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).uvIndex;
        double uvMax = w.daily.isEmpty() ? 5.0 : w.daily.get(0).uvMax;
        double radNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).radiationWm2;
        double rainProb = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).precipProb;
        double wetBulb = AstronomyMath.computeWetBulbC(w.tempC, w.humidityPct);
        String wbStr = Double.isNaN(wetBulb) ? "—" : AstronomyMath.fmtTemp(wetBulb, useF);
        String frzNote = (!Double.isNaN(w.freezingLevelM) && w.freezingLevelM > 0)
                ? " · Freeze " + Math.round(w.freezingLevelM) + "m" : "";
        String sunNote = !Double.isNaN(w.todaySunshineHours)
                ? String.format(Locale.US, "Sun %.1fh", w.todaySunshineHours)
                : (w.cloudCoverPct < 25 ? "Clear Astronomical Sky" : "Partly Obscured");

        LinearLayout detCard = theme.createCard(act);
        detCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TAB_WEATHER, theme.accentSky,
                "Atmospheric Telemetry", "Humidity, wet-bulb, Beaufort wind, freezing level & pressure trend.", null));
        detCard.addView(theme.divider(act));
        detCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.HUMIDITY, theme.accentSky, "Humidity", w.humidityPct + "%",
                        "Dew " + AstronomyMath.fmtTemp(w.dewPointC, useF) + " · WB " + wbStr),
                SkyViewHelpers.metricTile(act, theme, Icon.WIND, theme.accentEmerald, "Wind", Math.round(w.windSpeedKmh) + " km/h",
                        AstronomyMath.compassDir(w.windDirDeg) + " · " + AstronomyMath.beaufortLabel(w.windSpeedKmh)
                                + " · G " + Math.round(w.windGustsKmh)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.CLOUD, theme.accentIndigo, "Cloud Cover", w.cloudCoverPct + "%",
                        sunNote + frzNote),
                SkyViewHelpers.metricTile(act, theme, Icon.UV_RAY, theme.accentAmber, "UV Index", String.format(Locale.US, "%.1f", uvNow),
                        AstronomyMath.uvCategory(uvNow) + " · Max " + String.format(Locale.US, "%.1f", uvMax)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.VISIBILITY, theme.accentPurple, "Visibility", String.format(Locale.US, "%.1f km", visKm),
                        AstronomyMath.visibilityLabel(visM)),
                SkyViewHelpers.metricTile(act, theme, Icon.PRESSURE, theme.accentSky, "Pressure", Math.round(w.mslPressureHpa) + " hPa",
                        w.pressureTrend + " · Sfc " + Math.round(w.surfacePressureHpa)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.RAIN, theme.accentSky, "Precipitation", String.format(Locale.US, "%.1f mm", w.precipMm),
                        String.format(Locale.US, "Today %.1f mm (%.0fh) · %d%%",
                                w.todayPrecipSumMm, w.todayPrecipHours, Math.round(rainProb))),
                SkyViewHelpers.metricTile(act, theme, Icon.RADIATION, theme.accentAmber, "Solar Irradiance", Math.round(radNow) + " W/m²",
                        AstronomyMath.solarCategory(radNow)), 0));
        container.addView(detCard);

        // Atmosphere & Physics Card (SkyIndex CAPEs / VPD / Abs Humidity / Elevation & Air Density)
        double absHum = AstronomyMath.computeAbsoluteHumidityGm3(w.tempC, w.humidityPct);
        double vpdVal = !Double.isNaN(w.vpdKpa) ? w.vpdKpa : AstronomyMath.computeVpdKpa(w.tempC, w.humidityPct);
        double airDens = AstronomyMath.computeAirDensityKgM3(w.surfacePressureHpa, w.tempC);
        LinearLayout physCard = theme.createCard(act);
        physCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PRESSURE, theme.accentPurple,
                "Atmosphere & Physics", "Convective energy, vapour deficit, moisture density & elevation.", null));
        physCard.addView(theme.divider(act));
        String capeVal = !Double.isNaN(w.capeJkg) ? Math.round(w.capeJkg) + " J/kg" : "Calm";
        String capeSub = !Double.isNaN(w.capeJkg) ? AstronomyMath.capeCategory(w.capeJkg) : "Stable layer";
        String vpdSub = AstronomyMath.vpdCategory(vpdVal)
                + (!Double.isNaN(absHum) ? String.format(Locale.US, " · %.1f g/m³", absHum) : "");
        String elevStr = !Double.isNaN(w.elevationM) ? Math.round(w.elevationM) + " m" : "Sea level";
        String densStr = !Double.isNaN(airDens) ? String.format(Locale.US, "%.2f kg/m³ density", airDens) : "Standard atm.";
        physCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.AURORA, theme.accentRose, "Storm Energy (CAPE)", capeVal, capeSub),
                SkyViewHelpers.metricTile(act, theme, Icon.HUMIDITY, theme.accentAmber, "Dryness (VPD)",
                        String.format(Locale.US, "%.2f kPa", vpdVal), vpdSub), 8));
        physCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, Icon.LOCATION_PIN, theme.accentEmerald, "Elevation & Density", elevStr, densStr),
                SkyViewHelpers.metricTile(act, theme, Icon.WIND, theme.accentSky, "Comfort (Dew Pt)",
                        AstronomyMath.fmtTemp(w.dewPointC, useF), AstronomyMath.dewPointComfortLabel(w.dewPointC)), 0));
        container.addView(physCard);

        // Next 24h Interactive Curve Chart
        LinearLayout chartCard = theme.createCard(act);
        chartCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.FORECAST_CAL, theme.accentSky,
                "Next 24 Hours Forecast", "Touch & drag curve to inspect values.", null));

        HourlyChartView hourlyChart = new HourlyChartView(act, theme);
        hourlyChart.setData(w.hourly, h.hourlyMode(), useF);

        final Mode[] modes = Mode.values();
        final String[] modeLabels = {"Temp", "Clouds", "Rain", "Wind", "UV"};
        LinearLayout modeSegRow = SkyViewHelpers.segmentedRow(act, theme, modeLabels, h.hourlyMode().ordinal(), idx -> {
            h.setHourlyMode(modes[idx]);
            hourlyChart.setData(w.hourly, modes[idx], useF);
        });
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = SkyTheme.dp(act, 12);
        modeSegRow.setLayoutParams(mrlp);
        chartCard.addView(modeSegRow);

        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 186));
        hclp.topMargin = SkyTheme.dp(act, 10);
        hourlyChart.setLayoutParams(hclp);
        hourlyChart.setBackground(theme.innerDrawable(act));
        chartCard.addView(hourlyChart);

        HorizontalScrollView stripScroll = new HorizontalScrollView(act);
        stripScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout stripRow = new LinearLayout(act);
        stripRow.setOrientation(LinearLayout.HORIZONTAL);
        int limit = Math.min(24, w.hourly.size());
        for (int i = 0; i < limit; i++) {
            final int hIdx = i;
            HourlyPoint hpPt = w.hourly.get(i);
            String hh = hpPt.timeIso.length() >= 16 ? hpPt.timeIso.substring(11, 16) : hpPt.timeIso;
            LinearLayout cell = SkyViewHelpers.metricTile(act, theme,
                    hh + " " + AstronomyMath.wmoSymbol(hpPt.weatherCode),
                    AstronomyMath.fmtTemp(hpPt.tempC, useF),
                    "☁ " + Math.round(hpPt.cloudCover) + "% · " + Math.round(hpPt.precipProb) + "%");
            cell.setBackground(theme.interactiveInnerDrawable(act));
            cell.setOnClickListener(v -> {
                h.hapticTick(v);
                hourlyChart.setSelectedIndex(hourlyChart.getSelectedIndex() == hIdx ? -1 : hIdx);
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    SkyTheme.dp(act, 92), LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = SkyTheme.dp(act, 10);
            if (i > 0) clp.leftMargin = SkyTheme.dp(act, 6);
            cell.setLayoutParams(clp);
            stripRow.addView(cell);
        }
        stripScroll.addView(stripRow);
        chartCard.addView(stripScroll);
        container.addView(chartCard);

        // CAMS Air Quality + Pollen (SkyIndex)
        LinearLayout aqiCard = theme.createCard(act);
        String aqiCat = aq.usAqi <= 50 ? "Good" : aq.usAqi <= 100 ? "Moderate"
                : aq.usAqi <= 150 ? "Sensitive" : "Unhealthy";
        int aqiColor = aq.usAqi <= 50 ? theme.accentEmerald : aq.usAqi <= 100 ? theme.accentAmber : theme.accentRose;
        String rangeStr = (aq.aqiMin24h >= 0) ? " · 24h Range " + aq.aqiMin24h + "–" + aq.aqiMax24h : "";
        aqiCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.AIR_QUALITY, aqiColor,
                "Air Quality & Pollen (CAMS)",
                String.format(Locale.US, "US AQI %d · Primary: %s%s", aq.usAqi, aq.primaryPollutant, rangeStr),
                SkyViewHelpers.badge(act, theme, aqiCat, aqiColor, (0x24 << 24) | (aqiColor & 0x00FFFFFF))));

        View spectrum = new View(act);
        GradientDrawable specGd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        theme.tintColor(0xFF34D399),
                        theme.tintColor(0xFFFACC15),
                        theme.tintColor(0xFFFB923C),
                        theme.tintColor(0xFFFB7185),
                        theme.tintColor(0xFFA855F7)
                });
        specGd.setCornerRadius(SkyTheme.dp(act, 999));
        spectrum.setBackground(specGd);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 7));
        splp.topMargin = SkyTheme.dp(act, 10);
        spectrum.setLayoutParams(splp);
        aqiCard.addView(spectrum);

        TextView adviceTv = theme.subtitleText(act, AstronomyMath.aqiAdvice(aq.usAqi));
        adviceTv.setPadding(0, SkyTheme.dp(act, 8), 0, 0);
        aqiCard.addView(adviceTv);

        aqiCard.addView(theme.divider(act));
        aqiCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "PM2.5", String.format(Locale.US, "%.1f µg/m³", aq.pm25), "Fine particles"),
                SkyViewHelpers.metricTile(act, theme, "PM10", String.format(Locale.US, "%.1f µg/m³", aq.pm10), "Coarse dust"), 8));
        aqiCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "Ozone (O₃)", Math.round(aq.o3) + " µg/m³", "EU AQI " + aq.euAqi),
                SkyViewHelpers.metricTile(act, theme, "NO₂ / SO₂", String.format(Locale.US, "%.1f / %.1f", aq.no2, aq.so2), "µg/m³"), 8));
        aqiCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "AOD / Dust", String.format(Locale.US, "%.2f AOD", aq.aod), Math.round(aq.dust) + " µg/m³ dust"),
                SkyViewHelpers.metricTile(act, theme, "Pollen (Gr/Bi/Ra)",
                        String.format(Locale.US, "%.0f / %.0f / %.0f", aq.grassPollen, aq.birchPollen, aq.ragweedPollen),
                        String.format(Locale.US, "Al %.0f · Mg %.0f · Ol %.0f grains/m³",
                                aq.alderPollen, aq.mugwortPollen, aq.olivePollen)), 0));
        container.addView(aqiCard);

        // 7D / 14D Extended Forecast (FIXED short crisp pill + tappable row detail)
        LinearLayout fcCard = theme.createCard(act);
        LinearLayout fcHead = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        TextView fcTitle = theme.titleText(act, "Extended Forecast");
        fcTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        fcHead.addView(fcTitle);
        fcCard.addView(fcHead);
        fcCard.addView(theme.divider(act));

        LinearLayout dailyRowsWrap = new LinearLayout(act);
        dailyRowsWrap.setOrientation(LinearLayout.VERTICAL);
        Runnable populateDaily = () -> {
            dailyRowsWrap.removeAllViews();
            int count = Math.min(h.forecastDays(), w.daily.size());
            double absMin = 100, absMax = -100;
            for (int i = 0; i < count; i++) {
                absMin = Math.min(absMin, w.daily.get(i).tempMinC);
                absMax = Math.max(absMax, w.daily.get(i).tempMaxC);
            }
            double span = Math.max(1.0, absMax - absMin);
            for (int i = 0; i < count; i++) {
                final int dayIdx = i;
                final DailyPoint dpPt = w.daily.get(i);
                LinearLayout row = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
                row.setBackground(theme.interactivePillDrawable(act, Color.TRANSPARENT, 0));
                row.setMinimumHeight(SkyTheme.dp(act, 44));
                row.setPadding(SkyTheme.dp(act, 4), SkyTheme.dp(act, 6), SkyTheme.dp(act, 4), SkyTheme.dp(act, 6));
                row.setClickable(true);
                row.setOnClickListener(v -> {
                    h.hapticTick(v);
                    showDailyDetailDialog(act, theme, dpPt, dayIdx == 0, useF);
                });

                TextView dayTv = new TextView(act);
                dayTv.setText(i == 0 ? "Today" : AstronomyMath.formatIsoDayShort(dpPt.dateIso));
                dayTv.setTextColor(theme.textPrimary);
                dayTv.setTextSize(13f);
                dayTv.setMaxLines(1);
                dayTv.setEllipsize(TextUtils.TruncateAt.END);
                dayTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(act, 92), LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(dayTv);

                TextView popTv = new TextView(act);
                popTv.setText(AstronomyMath.wmoSymbol(dpPt.weatherCode) + " " + Math.round(dpPt.precipProbMax) + "%");
                popTv.setTextColor(theme.accentSky);
                popTv.setTextSize(12f);
                SkyViewHelpers.applyTabularNumerals(popTv);
                popTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(act, 56), LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(popTv);

                TextView minTv = new TextView(act);
                minTv.setText(AstronomyMath.fmtTemp(dpPt.tempMinC, useF));
                minTv.setTextColor(theme.textMuted);
                minTv.setTextSize(12f);
                minTv.setTypeface(medTf);
                SkyViewHelpers.applyTabularNumerals(minTv);
                row.addView(minTv);

                float lf = (float) ((dpPt.tempMinC - absMin) / span);
                float rf = (float) ((dpPt.tempMaxC - absMin) / span);
                TempRangeBarView bar = new TempRangeBarView(act, theme, lf, rf);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, SkyTheme.dp(act, 8), 1f);
                blp.leftMargin = SkyTheme.dp(act, 8);
                blp.rightMargin = SkyTheme.dp(act, 8);
                bar.setLayoutParams(blp);
                row.addView(bar);

                TextView maxTv = new TextView(act);
                maxTv.setText(AstronomyMath.fmtTemp(dpPt.tempMaxC, useF));
                maxTv.setTextColor(theme.textPrimary);
                maxTv.setTextSize(13f);
                maxTv.setTypeface(medTf);
                SkyViewHelpers.applyTabularNumerals(maxTv);
                row.addView(maxTv);

                dailyRowsWrap.addView(row);
            }
        };
        LinearLayout fcSegRow = SkyViewHelpers.segmentedRow(act, theme,
                new String[]{"7D", "14D"}, h.forecastDays() == 14 ? 1 : 0, idx -> {
                    h.setForecastDays((idx == 1) ? 14 : 7);
                    populateDaily.run();
                });
        LinearLayout.LayoutParams fswLp = new LinearLayout.LayoutParams(
                SkyTheme.dp(act, 128), LinearLayout.LayoutParams.WRAP_CONTENT);
        fswLp.leftMargin = SkyTheme.dp(act, 8);
        fcSegRow.setLayoutParams(fswLp);
        fcHead.addView(fcSegRow);
        populateDaily.run();
        fcCard.addView(dailyRowsWrap);
        container.addView(fcCard);

        // Daylight Sun Arc + Solar Details
        LinearLayout arcCard = theme.createCard(act);
        SunTimes st = AstronomyMath.computeSunTimes(loc.lat, loc.lon, loc.tzHours);
        String deltaStr = "";
        if (w.hasDaylightDelta) {
            deltaStr = w.daylightDeltaMin >= 0
                    ? " · +" + w.daylightDeltaMin + "m longer vs yesterday"
                    : " · " + w.daylightDeltaMin + "m shorter vs yesterday";
        }
        int dlMin = (int) Math.max(0, Math.round((st.setHour - st.riseHour) * 60.0));
        arcCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.SUN, theme.accentAmber,
                "Daylight Path",
                String.format(Locale.US, "Duration %dh %02dm%s", dlMin / 60, dlMin % 60, deltaStr), null));
        SunArcView arcView = new SunArcView(act, theme);
        arcView.setSunTimes(st, AstronomyMath.localHourFraction(h.observerUtcMs(), loc.tzHours));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(act, 124));
        alp.topMargin = SkyTheme.dp(act, 10);
        arcView.setLayoutParams(alp);
        arcView.setBackground(theme.innerDrawable(act));
        arcCard.addView(arcView);
        container.addView(arcCard);
    }

    private static void showDailyDetailDialog(Activity act, SkyTheme theme, DailyPoint dp,
                                              boolean isToday, boolean useF) {
        if (act.isFinishing() || act.isDestroyed()) return;
        int p = SkyTheme.dp(act, SkyTheme.SPACE_2XL);
        ScrollView scroll = new ScrollView(act);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(theme.dialogDrawable(act));
        root.setPadding(p, p, p, p);
        scroll.addView(root);

        TextView title = new TextView(act);
        title.setText((isToday ? "Today · " : "") + AstronomyMath.formatIsoDayShort(dp.dateIso)
                + " (" + dp.dateIso + ")");
        title.setTextColor(theme.textPrimary);
        title.setTextSize(19f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        root.addView(title);

        TextView cond = theme.subtitleText(act,
                AstronomyMath.wmoSymbol(dp.weatherCode) + "  " + AstronomyMath.wmoLabel(dp.weatherCode));
        cond.setPadding(0, SkyTheme.dp(act, 4), 0, SkyTheme.dp(act, 12));
        root.addView(cond);

        root.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "High / Low",
                        AstronomyMath.fmtTemp(dp.tempMaxC, useF) + " / " + AstronomyMath.fmtTemp(dp.tempMinC, useF), null),
                SkyViewHelpers.metricTile(act, theme, "Precipitation",
                        String.format(Locale.US, "%.1f mm (%d%%)", dp.precipSumMm, Math.round(dp.precipProbMax)),
                        String.format(Locale.US, "Duration %.0fh · Snow %.1f cm", dp.precipHours, dp.snowfallCm)), 8));
        String sunHours = !Double.isNaN(dp.sunshineHours)
                ? String.format(Locale.US, "%.1f hrs sunshine", dp.sunshineHours) : "Sunshine N/A";
        String windStr = !Double.isNaN(dp.windMaxKmh)
                ? Math.round(dp.windMaxKmh) + " km/h max" : "Wind N/A";
        boolean hasSunWindow = dp.sunriseIso != null && dp.sunriseIso.length() >= 16
                && dp.sunsetIso != null && dp.sunsetIso.length() >= 16;
        root.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "UV & Sunshine", String.format(Locale.US, "Max UV %.1f", dp.uvMax), sunHours),
                SkyViewHelpers.metricTile(act, theme, "Max Wind", windStr, AstronomyMath.uvCategory(dp.uvMax) + " UV"),
                hasSunWindow ? 8 : 12));
        if (hasSunWindow) {
            root.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, Icon.SUN, theme.accentAmber, "Sunrise",
                            dp.sunriseIso.substring(11, 16), null),
                    SkyViewHelpers.metricTile(act, theme, Icon.MOON, theme.accentIndigo, "Sunset",
                            dp.sunsetIso.substring(11, 16), null), 12));
        }

        AlertDialog dialog = new AlertDialog.Builder(act).setView(scroll).create();
        Button close = SkyViewHelpers.tonalButton(act, theme, "Close");
        close.setOnClickListener(v -> dialog.dismiss());
        LinearLayout actions = new LinearLayout(act);
        actions.setGravity(Gravity.END);
        actions.addView(close);
        root.addView(actions);

        Window win = dialog.getWindow();
        if (win != null) win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();
    }
}
