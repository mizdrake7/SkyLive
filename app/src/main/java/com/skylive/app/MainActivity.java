package com.skylive.app;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.data.SkyRepository;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.AspectInfo;
import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.BirthProfile;
import com.skylive.app.model.SkyModels.BortleClass;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.DailyPoint;
import com.skylive.app.model.SkyModels.DeepSpaceProbe;
import com.skylive.app.model.SkyModels.EclipseEvent;
import com.skylive.app.model.SkyModels.HighlightItem;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.HourlyPoint;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.JupiterEvent;
import com.skylive.app.model.SkyModels.LunarCalendarEvent;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.PlanetaryHour;
import com.skylive.app.model.SkyModels.SignPosition;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.TelescopeMetrics;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.WeatherModel;
import com.skylive.app.model.SkyModels.ZodiacSign;
import com.skylive.app.ui.AnimatedWeatherHeroView;
import com.skylive.app.ui.ApparentSizesView;
import com.skylive.app.ui.AstroWheelView;
import com.skylive.app.ui.EyepieceFovView;
import com.skylive.app.ui.HourlyChartView;
import com.skylive.app.ui.HourlyChartView.Mode;
import com.skylive.app.ui.IssGroundTrackView;
import com.skylive.app.ui.JupiterMoonsView;
import com.skylive.app.ui.SaturnMoonsView;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SolarSystemView;
import com.skylive.app.ui.StarMapView;
import com.skylive.app.ui.SunArcView;
import com.skylive.app.ui.SunMoonDiscView;
import com.skylive.app.ui.TempRangeBarView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SkyLive lightweight open-source observatory activity.
 * Zero runtime external dependencies; pure Android SDK UI + hardware-accelerated Canvas views.
 */
public class MainActivity extends Activity implements SkyDialogs.Host, LocationHelper.Callback {

    private static final String[] TAB_NAMES = {
            "Overview", "Weather & AQI", "Star Map", "3D System", "ISS & Tools", "Catalog", "Astrology"
    };

    private ExecutorService executor;
    private Handler mainHandler;
    private SkyRepository repo;
    private LocationHelper locationHelper;
    private SkyDialogs dialogs;
    private SkyTheme theme;

    private PlaceLocation activeLocation;
    private WeatherData weatherData;
    private AirQualityData aqiData;
    private IssTelemetry issData;
    private double liveNoaaKp = -1.0;

    private int activeTab = SkyCatalog.TAB_OVERVIEW;
    private boolean useFahrenheit = false;
    private boolean useLiveClock = true;
    private WeatherModel weatherModel = WeatherModel.BEST_MATCH;
    private Mode hourlyMode = Mode.TEMP;
    private int forecastDays = 7;

    private int starTimeOffsetMin = 0;
    private boolean starAnimating = false;
    private String starSelectedName = null;
    private float jupiterOffsetHours = 0f;

    private int minorFilter = 0; // 0=All, 1=Above Horizon, 2=Alt>=30
    private int minorSort = 0;   // 0=Mag, 1=Alt, 2=Name

    private boolean siderealZodiac = false;
    private boolean showAspectChords = true;
    private String selectedHoroscopeSign = "Sagittarius";
    private String solarLockedBody = "Sun";
    private int birthYear = 1998, birthMonth = 7, birthDay = 15;

    private int scopeAperture = 200, scopeFocal = 1200, eyepieceFocal = 10, eyepieceAfov = 68, scopeBarlow = 1;
    private String scopeTarget = "Jupiter";
    private int bortleClass = 5;

    private LinearLayout rootShell;
    private LinearLayout tabBarRow;
    private ScrollView mainScroll;
    private LinearLayout contentContainer;
    private TextView miniWeatherPill;
    private TextView telemetryLine;

    private AnimatedWeatherHeroView weatherHeroView;
    private SolarSystemView solarSystemView;
    private StarMapView starMapView;

    private final Runnable starAnimRunnable = new Runnable() {
        @Override
        public void run() {
            if (!starAnimating || activeTab != SkyCatalog.TAB_STARMAP) return;
            starTimeOffsetMin += 10;
            if (starTimeOffsetMin > 720) starTimeOffsetMin = -720;
            if (starMapView != null) {
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
            }
            mainHandler.postDelayed(this, 90L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        executor = Executors.newFixedThreadPool(3);
        mainHandler = new Handler(Looper.getMainLooper());
        repo = new SkyRepository(this);
        locationHelper = new LocationHelper(this, mainHandler, this);
        dialogs = new SkyDialogs(this, repo, executor, mainHandler, this);

        activeLocation = repo.loadActiveLocation();
        useFahrenheit = repo.isFahrenheit();
        useLiveClock = repo.isLiveClock();
        weatherModel = repo.getWeatherModel();
        bortleClass = repo.getBortleClass();
        theme = new SkyTheme(repo.isNightVision());

        weatherData = AstronomyMath.buildFallbackWeather(activeLocation, getObserverUtcMs());
        aqiData = AstronomyMath.buildFallbackAqi();
        issData = AstronomyMath.computeIssFallback(System.currentTimeMillis());

        buildScaffold();
        applySystemBars();
        renderTabContent();
        refreshAllLiveFeeds();

        if (!repo.hasChosenLocation()) {
            mainHandler.post(() -> dialogs.showLocationPicker());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (weatherHeroView != null) weatherHeroView.setActive(activeTab == SkyCatalog.TAB_WEATHER);
        if (solarSystemView != null) solarSystemView.setActive(activeTab == SkyCatalog.TAB_SOLAR3D);
    }

    @Override
    protected void onPause() {
        if (weatherHeroView != null) weatherHeroView.setActive(false);
        if (solarSystemView != null) solarSystemView.setActive(false);
        stopStarAnimation();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopStarAnimation();
        if (locationHelper != null) locationHelper.cancelPending();
        if (executor != null) executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        locationHelper.onRequestPermissionsResult(requestCode, grantResults);
    }

    private void applySystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
            }
        }
        getWindow().setStatusBarColor(theme.bgHeader);
        getWindow().setNavigationBarColor(theme.bgRoot);
    }

    private void buildScaffold() {
        rootShell = new LinearLayout(this);
        rootShell.setOrientation(LinearLayout.VERTICAL);
        rootShell.setBackgroundColor(theme.bgRoot);

        rootShell.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bottom = insets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                top = insets.getInsets(WindowInsets.Type.systemBars()).top;
                bottom = insets.getInsets(WindowInsets.Type.systemBars()).bottom;
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        // Header Bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(theme.bgHeader);
        int hp = SkyTheme.dp(this, 12);
        header.setPadding(hp, SkyTheme.dp(this, 10), hp, SkyTheme.dp(this, 8));

        LinearLayout topRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);

        TextView brand = new TextView(this);
        brand.setText("◎ SkyLive");
        brand.setTextColor(theme.textPrimary);
        brand.setTextSize(17f);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        brand.setOnClickListener(v -> switchTab(SkyCatalog.TAB_OVERVIEW));
        topRow.addView(brand);

        Button clockBtn = SkyViewHelpers.chipButton(this, theme, useLiveClock ? "Live" : "Dec3", !useLiveClock);
        clockBtn.setOnClickListener(v -> {
            useLiveClock = !useLiveClock;
            repo.setLiveClock(useLiveClock);
            rebuildAll();
        });
        topRow.addView(clockBtn);

        Button unitBtn = SkyViewHelpers.chipButton(this, theme, useFahrenheit ? "°F" : "°C", false);
        addLeftMargin(unitBtn, 5);
        unitBtn.setOnClickListener(v -> {
            useFahrenheit = !useFahrenheit;
            repo.setFahrenheit(useFahrenheit);
            rebuildAll();
        });
        topRow.addView(unitBtn);

        Button searchBtn = SkyViewHelpers.chipButton(this, theme, "Find", false);
        addLeftMargin(searchBtn, 5);
        searchBtn.setOnClickListener(v -> dialogs.showSearchDialog());
        topRow.addView(searchBtn);

        Button locBtn = SkyViewHelpers.chipButton(this, theme, shortLocName(activeLocation.name), false);
        addLeftMargin(locBtn, 5);
        locBtn.setOnClickListener(v -> dialogs.showLocationPicker());
        topRow.addView(locBtn);

        Button nvBtn = SkyViewHelpers.chipButton(this, theme, "Red", theme.nightVision);
        addLeftMargin(nvBtn, 5);
        nvBtn.setOnClickListener(v -> {
            boolean nv = !theme.nightVision;
            repo.setNightVision(nv);
            theme = new SkyTheme(nv);
            rebuildAll();
        });
        topRow.addView(nvBtn);

        header.addView(topRow);

        // Sub-header Telemetry Line
        telemetryLine = new TextView(this);
        telemetryLine.setTextColor(theme.textSecondary);
        telemetryLine.setTextSize(11f);
        telemetryLine.setTypeface(Typeface.MONOSPACE);
        telemetryLine.setPadding(0, SkyTheme.dp(this, 6), 0, SkyTheme.dp(this, 4));
        header.addView(telemetryLine);

        miniWeatherPill = new TextView(this);
        miniWeatherPill.setTextColor(theme.accentSky);
        miniWeatherPill.setTextSize(11.5f);
        miniWeatherPill.setTypeface(Typeface.MONOSPACE);
        miniWeatherPill.setBackground(theme.pillDrawable(this, theme.chipActiveBg, theme.border));
        miniWeatherPill.setPadding(SkyTheme.dp(this, 10), SkyTheme.dp(this, 4), SkyTheme.dp(this, 10), SkyTheme.dp(this, 4));
        miniWeatherPill.setOnClickListener(v -> switchTab(SkyCatalog.TAB_WEATHER));
        header.addView(miniWeatherPill);

        // Scrollable 7-Tab Bar
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams tslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tslp.topMargin = SkyTheme.dp(this, 8);
        tabScroll.setLayoutParams(tslp);

        tabBarRow = new LinearLayout(this);
        tabBarRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            Button tb = SkyViewHelpers.chipButton(this, theme, TAB_NAMES[i], i == activeTab);
            if (i > 0) addLeftMargin(tb, 6);
            tb.setOnClickListener(v -> switchTab(idx));
            tabBarRow.addView(tb);
        }
        tabScroll.addView(tabBarRow);
        header.addView(tabScroll);
        rootShell.addView(header);

        mainScroll = new ScrollView(this);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        int cp = SkyTheme.dp(this, 12);
        contentContainer.setPadding(cp, cp, cp, SkyTheme.dp(this, 24));
        mainScroll.addView(contentContainer);
        rootShell.addView(mainScroll);

        setContentView(rootShell);
        updateHeaderTelemetry();
    }

    private void rebuildAll() {
        buildScaffold();
        applySystemBars();
        renderTabContent();
    }

    private void switchTab(int tabIndex) {
        if (activeTab == tabIndex) return;
        stopStarAnimation();
        if (weatherHeroView != null) weatherHeroView.setActive(false);
        if (solarSystemView != null) solarSystemView.setActive(false);
        activeTab = tabIndex;
        for (int i = 0; i < tabBarRow.getChildCount(); i++) {
            Button b = (Button) tabBarRow.getChildAt(i);
            boolean active = (i == activeTab);
            b.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            b.setTextColor(active ? theme.accentSky : theme.textSecondary);
            b.setBackground(theme.roundedRect(this,
                    active ? theme.chipActiveBg : theme.chipIdleBg,
                    active ? theme.accentSky : theme.border, 10));
        }
        mainScroll.scrollTo(0, 0);
        renderTabContent();
    }

    private void refreshAllLiveFeeds() {
        final PlaceLocation loc = activeLocation;
        final WeatherModel model = weatherModel;
        executor.execute(() -> {
            WeatherData w = repo.fetchWeather(loc, model);
            AirQualityData aq = repo.fetchAirQuality(loc);
            IssTelemetry iss = repo.fetchIssLive();
            double kp = repo.fetchLatestNoaaKp();
            mainHandler.post(() -> {
                weatherData = w;
                aqiData = aq;
                issData = iss;
                if (kp >= 0.0) liveNoaaKp = kp;
                updateHeaderTelemetry();
                if (activeTab == SkyCatalog.TAB_WEATHER || activeTab == SkyCatalog.TAB_SPACE_TOOLS) {
                    renderTabContent();
                }
            });
        });
    }

    private void updateHeaderTelemetry() {
        long utcMs = getObserverUtcMs();
        String tzLbl = activeLocation.tzName;
        String localStr = AstronomyMath.fmtLocalDateTime(utcMs, activeLocation.tzHours, tzLbl);
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        HorizonPos sunPos = AstronomyMath.equatorialToHorizontal(
                SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
        String skyState = sunPos.altDeg > 0 ? "Daytime" : sunPos.altDeg > -18 ? "Twilight" : "Night";
        String lst = AstronomyMath.fmtLST(AstronomyMath.getLSTDeg(utcMs, activeLocation.lon));

        telemetryLine.setText(String.format(Locale.US,
                "%s · %s\n↑%s  Noon %s  ↓%s  LST %s",
                skyState, localStr, st.sunrise, st.transit, st.sunset, lst));

        String condSym = AstronomyMath.wmoSymbol(weatherData.weatherCode);
        miniWeatherPill.setText(String.format(Locale.US,
                "%s %s · Clouds %d%% · US AQI %d  (Tap for Weather →)",
                condSym,
                AstronomyMath.fmtTemp(weatherData.tempC, useFahrenheit),
                weatherData.cloudCoverPct,
                aqiData.usAqi));
    }

    private void renderTabContent() {
        contentContainer.removeAllViews();
        weatherHeroView = null;
        solarSystemView = null;
        starMapView = null;

        switch (activeTab) {
            case SkyCatalog.TAB_WEATHER: renderWeatherTab(); break;
            case SkyCatalog.TAB_STARMAP: renderStarMapTab(); break;
            case SkyCatalog.TAB_SOLAR3D: renderSolar3DTab(); break;
            case SkyCatalog.TAB_SPACE_TOOLS: renderSpaceToolsTab(); break;
            case SkyCatalog.TAB_CATALOG: renderCatalogTab(); break;
            case SkyCatalog.TAB_ASTROLOGY: renderAstrologyTab(); break;
            case SkyCatalog.TAB_OVERVIEW:
            default: renderOverviewTab(); break;
        }
    }

    // ==================== TAB 1: OVERVIEW ====================
    private void renderOverviewTab() {
        long utcMs = getObserverUtcMs();

        // Highlights
        LinearLayout hiCard = theme.createCard(this);
        hiCard.addView(theme.titleText(this, "Live Sky, Space & Astrology Highlights"));
        hiCard.addView(theme.subtitleText(this, "Tap any highlight to jump directly to the corresponding module."));
        hiCard.addView(theme.divider(this));
        for (int i = 0; i < SkyCatalog.HIGHLIGHTS.size(); i += 2) {
            HighlightItem a = SkyCatalog.HIGHLIGHTS.get(i);
            HighlightItem b = (i + 1 < SkyCatalog.HIGHLIGHTS.size()) ? SkyCatalog.HIGHLIGHTS.get(i + 1) : null;
            hiCard.addView(SkyViewHelpers.twoColRow(this,
                    highlightTile(a), b != null ? highlightTile(b) : null, 8));
        }
        contentContainer.addView(hiCard);

        // Sun & Moon Cards
        contentContainer.addView(sunMoonCard(SkyCatalog.SUN, true, utcMs));
        contentContainer.addView(sunMoonCard(SkyCatalog.MOON, false, utcMs));

        // Planets Table
        LinearLayout pCard = theme.createCard(this);
        pCard.addView(theme.titleText(this, "The Planets (Astronomy & Zodiac)"));
        pCard.addView(theme.subtitleText(this,
                "Live Alt/Az from " + activeLocation.name + " · Tap a planet for details."));
        pCard.addView(theme.divider(this));

        for (CelestialObject p : SkyCatalog.PLANETS) {
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    p.raDeg, p.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.innerDrawable(this));
            int rp = SkyTheme.dp(this, 10);
            row.setPadding(rp, rp, rp, rp);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SkyTheme.dp(this, 6);
            row.setLayoutParams(rlp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nameTv = new TextView(this);
            nameTv.setText("● " + p.name + "  (" + p.constellation + ")");
            nameTv.setTextColor(theme.textPrimary);
            nameTv.setTextSize(13.5f);
            nameTv.setTypeface(Typeface.DEFAULT_BOLD);
            left.addView(nameTv);

            TextView metaTv = new TextView(this);
            metaTv.setText(String.format(Locale.US, "Mag %.2f · %.1f″ · %s", p.mag, p.diameterArcsec, p.tropSign));
            metaTv.setTextColor(p.retrograde ? theme.accentRose : theme.accentPurple);
            metaTv.setTextSize(11f);
            left.addView(metaTv);
            row.addView(left);

            TextView altTv = new TextView(this);
            altTv.setText(String.format(Locale.US, "%.1f° %s", hz.altDeg, hz.compass));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTextSize(12f);
            altTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            altTv.setPadding(SkyTheme.dp(this, 6), 0, SkyTheme.dp(this, 8), 0);
            row.addView(altTv);

            Button skyBtn = SkyViewHelpers.chipButton(this, theme, "Sky", false);
            skyBtn.setOnClickListener(v -> onLocateOnStarMap(p.name));
            row.addView(skyBtn);

            row.setOnClickListener(v -> dialogs.showObjectDetail(p));
            pCard.addView(row);
        }
        contentContainer.addView(pCard);

        // Apparent Sizes
        LinearLayout sizeCard = theme.createCard(this);
        sizeCard.addView(theme.titleText(this, "Apparent Sizes of the Planets"));
        sizeCard.addView(theme.subtitleText(this, "Proportional angular diameters in arcseconds (″)."));
        ApparentSizesView sizesView = new ApparentSizesView(this, theme);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 160));
        slp.topMargin = SkyTheme.dp(this, 8);
        sizesView.setLayoutParams(slp);
        sizeCard.addView(sizesView);
        contentContainer.addView(sizeCard);

        // Jupiter Moons + Slider + Galilean Phenomena
        LinearLayout jupCard = theme.createCard(this);
        LinearLayout jupHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        TextView jTitle = theme.titleText(this, "The Moons of Jupiter");
        jTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        jupHead.addView(jTitle);
        TextView jOffsetTv = new TextView(this);
        jOffsetTv.setText(String.format(Locale.US, "%+.1fh", jupiterOffsetHours));
        jOffsetTv.setTextColor(theme.accentSky);
        jOffsetTv.setTypeface(Typeface.MONOSPACE);
        jupHead.addView(jOffsetTv);
        jupCard.addView(jupHead);
        jupCard.addView(theme.subtitleText(this, "Io, Europa, Ganymede & Callisto (±48h scrubber)"));

        JupiterMoonsView jupView = new JupiterMoonsView(this, theme);
        jupView.setOffsetHours(jupiterOffsetHours);
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 115));
        jlp.topMargin = SkyTheme.dp(this, 8);
        jupView.setLayoutParams(jlp);
        jupView.setBackground(theme.innerDrawable(this));
        jupCard.addView(jupView);

        SaturnMoonsView satView = new SaturnMoonsView(this, theme);
        satView.setOffsetHours(jupiterOffsetHours);

        LinearLayout sliderRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        Button nowBtn = SkyViewHelpers.chipButton(this, theme, "Now", false);
        SeekBar jSeek = new SeekBar(this);
        jSeek.setMax(192); // -48..+48 in 0.5h steps
        jSeek.setProgress(Math.round((jupiterOffsetHours + 48f) * 2f));
        jSeek.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nowBtn.setOnClickListener(v -> {
            jupiterOffsetHours = 0f;
            jSeek.setProgress(96);
            jOffsetTv.setText("+0.0h");
            jupView.setOffsetHours(0f);
            satView.setOffsetHours(0f);
        });
        jSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                jupiterOffsetHours = (progress - 96) * 0.5f;
                jOffsetTv.setText(String.format(Locale.US, "%+.1fh", jupiterOffsetHours));
                jupView.setOffsetHours(jupiterOffsetHours);
                satView.setOffsetHours(jupiterOffsetHours);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        sliderRow.addView(nowBtn);
        sliderRow.addView(jSeek);
        jupCard.addView(sliderRow);

        jupCard.addView(theme.divider(this));
        jupCard.addView(theme.subtitleText(this, "Upcoming Galilean Phenomena (Local Time)"));
        for (JupiterEvent ev : SkyCatalog.JUPITER_EVENTS) {
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, activeLocation.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, activeLocation.tzHours);
            TextView evTv = new TextView(this);
            evTv.setText(String.format(Locale.US, "%s %s · %s — %s", dStr, tStr, ev.satellite, ev.event));
            evTv.setTextColor(theme.textSecondary);
            evTv.setTextSize(11.5f);
            evTv.setPadding(0, SkyTheme.dp(this, 3), 0, 0);
            jupCard.addView(evTv);
        }
        contentContainer.addView(jupCard);

        // Saturn Rings & Moons
        LinearLayout satCard = theme.createCard(this);
        satCard.addView(theme.titleText(this, "The Moons & Rings of Saturn"));
        satCard.addView(theme.subtitleText(this, "Titan, Rhea, Dione, Tethys & Enceladus · Ring inclination"));
        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 165));
        salp.topMargin = SkyTheme.dp(this, 8);
        satView.setLayoutParams(salp);
        satView.setBackground(theme.innerDrawable(this));
        satCard.addView(satView);
        contentContainer.addView(satCard);
    }

    private LinearLayout highlightTile(HighlightItem h) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.innerDrawable(this));
        int p = SkyTheme.dp(this, 10);
        box.setPadding(p, p, p, p);

        TextView tag = SkyViewHelpers.badge(this, theme, h.tag, theme.accentSky, theme.chipActiveBg);
        box.addView(tag);

        TextView tTv = new TextView(this);
        tTv.setText(h.title);
        tTv.setTextColor(theme.textPrimary);
        tTv.setTextSize(12.5f);
        tTv.setTypeface(Typeface.DEFAULT_BOLD);
        tTv.setPadding(0, SkyTheme.dp(this, 5), 0, SkyTheme.dp(this, 2));
        box.addView(tTv);

        TextView dTv = new TextView(this);
        dTv.setText(h.detail);
        dTv.setTextColor(theme.textMuted);
        dTv.setTextSize(11f);
        box.addView(dTv);

        box.setOnClickListener(v -> switchTab(h.targetTab));
        return box;
    }

    private LinearLayout sunMoonCard(CelestialObject body, boolean isSun, long utcMs) {
        LinearLayout card = theme.createCard(this);
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                body.raDeg, body.decDeg, activeLocation.lat, activeLocation.lon, utcMs);

        LinearLayout top = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        SunMoonDiscView disc = new SunMoonDiscView(this, isSun, 0.24, theme);
        int sz = SkyTheme.dp(this, 64);
        top.addView(disc, new LinearLayout.LayoutParams(sz, sz));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        ilp.leftMargin = SkyTheme.dp(this, 12);
        info.setLayoutParams(ilp);

        TextView title = new TextView(this);
        title.setText(isSun ? "The Sun · ♐ 10°49′ Sagittarius" : "The Moon · Waning Crescent 24%");
        title.setTextColor(theme.textPrimary);
        title.setTextSize(14.5f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(title);

        TextView sub = new TextView(this);
        sub.setText(String.format(Locale.US, "Mag %.2f · Ø %.1f″ · %s",
                body.mag, body.diameterArcsec, body.constellation));
        sub.setTextColor(theme.textMuted);
        sub.setTextSize(11.5f);
        info.addView(sub);

        TextView altAz = new TextView(this);
        altAz.setText(String.format(Locale.US, "Alt %.1f° · Az %.0f° (%s)", hz.altDeg, hz.azDeg, hz.compass));
        altAz.setTextColor(theme.accentSky);
        altAz.setTextSize(12f);
        altAz.setTypeface(Typeface.MONOSPACE);
        info.addView(altAz);
        top.addView(info);

        Button det = SkyViewHelpers.chipButton(this, theme, "Details", false);
        det.setOnClickListener(v -> dialogs.showObjectDetail(body));
        top.addView(det);
        card.addView(top);

        card.addView(theme.divider(this));
        card.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "R.A. / Decl.", body.raStr + " / " + body.decStr, null),
                SkyViewHelpers.metricTile(this, theme, isSun ? "Zodiac" : "Age & Tithi",
                        body.tropSign, isSun ? "IAU: Ophiuchus" : "24.37d · Krishna Dashami"),
                0));
        return card;
    }

    // ==================== TAB 2: WEATHER & AQI ====================
    private void renderWeatherTab() {
        WeatherData w = weatherData;
        AirQualityData aq = aqiData;

        // Animated SkyIndex Hero Card
        FrameLayout heroFrame = new FrameLayout(this);
        LinearLayout.LayoutParams hflp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hflp.bottomMargin = SkyTheme.dp(this, 12);
        heroFrame.setLayoutParams(hflp);

        weatherHeroView = new AnimatedWeatherHeroView(this, theme);
        weatherHeroView.setCondition(w.isDay, w.weatherCode);
        weatherHeroView.setActive(true);
        heroFrame.addView(weatherHeroView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout heroOverlay = new LinearLayout(this);
        heroOverlay.setOrientation(LinearLayout.VERTICAL);
        int hp = SkyTheme.dp(this, 16);
        heroOverlay.setPadding(hp, hp, hp, hp);

        LinearLayout badgeRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        badgeRow.addView(SkyViewHelpers.badge(this, theme, "SKYINDEX LIVE ENGINE", theme.accentSky, theme.chipActiveBg));
        TextView srcTv = new TextView(this);
        srcTv.setText("  " + (w.fallback ? "Offline / Cached" : "Open-Meteo") + " · " + w.modelLabel);
        srcTv.setTextColor(theme.textSecondary);
        srcTv.setTextSize(11f);
        badgeRow.addView(srcTv);
        heroOverlay.addView(badgeRow);

        TextView tempTv = new TextView(this);
        tempTv.setText(AstronomyMath.fmtTemp(w.tempC, useFahrenheit)
                + "  " + AstronomyMath.wmoSymbol(w.weatherCode) + " " + AstronomyMath.wmoLabel(w.weatherCode));
        tempTv.setTextColor(theme.textPrimary);
        tempTv.setTextSize(26f);
        tempTv.setTypeface(Typeface.DEFAULT_BOLD);
        tempTv.setPadding(0, SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 2));
        heroOverlay.addView(tempTv);

        double hi = w.daily.isEmpty() ? w.tempC + 3 : w.daily.get(0).tempMaxC;
        double lo = w.daily.isEmpty() ? w.tempC - 3 : w.daily.get(0).tempMinC;
        TextView subTv = new TextView(this);
        subTv.setText(String.format(Locale.US, "Feels like %s · H %s / L %s · %s",
                AstronomyMath.fmtTemp(w.apparentTempC, useFahrenheit),
                AstronomyMath.fmtTemp(hi, useFahrenheit),
                AstronomyMath.fmtTemp(lo, useFahrenheit),
                activeLocation.name));
        subTv.setTextColor(theme.textSecondary);
        subTv.setTextSize(12f);
        heroOverlay.addView(subTv);

        // Stargazing Sky Index
        int skyScore = AstronomyMath.computeStargazingScore(w.cloudCoverPct, w.humidityPct, aq.aod, 0.24);
        TextView sgTv = new TextView(this);
        String sgNote = skyScore >= 75 ? "Prime clarity for deep-sky & planetary observing."
                : skyScore >= 45 ? "Fair seeing; best suited for Moon & bright planets."
                : "High clouds or haze reducing telescope transparency.";
        sgTv.setText(String.format(Locale.US, "Stargazing Sky Index: %d / 100 — %s", skyScore, sgNote));
        sgTv.setTextColor(skyScore >= 75 ? theme.accentEmerald : skyScore >= 45 ? theme.accentAmber : theme.accentRose);
        sgTv.setTextSize(12f);
        sgTv.setTypeface(Typeface.DEFAULT_BOLD);
        sgTv.setPadding(0, SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 8));
        heroOverlay.addView(sgTv);

        // Model Selector + Refresh
        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        Spinner modelSpin = new Spinner(this);
        String[] modelNames = new String[WeatherModel.values().length];
        for (int i = 0; i < WeatherModel.values().length; i++) modelNames[i] = WeatherModel.values()[i].label;
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, modelNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        modelSpin.setAdapter(adapter);
        modelSpin.setSelection(weatherModel.ordinal(), false);
        modelSpin.setBackground(theme.innerDrawable(this));
        modelSpin.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        modelSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(theme.textPrimary);
                WeatherModel picked = WeatherModel.values()[pos];
                if (picked != weatherModel) {
                    weatherModel = picked;
                    repo.setWeatherModel(weatherModel);
                    refreshAllLiveFeeds();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ctrlRow.addView(modelSpin);

        Button refreshBtn = SkyViewHelpers.chipButton(this, theme, "↻ Refresh", false);
        addLeftMargin(refreshBtn, 8);
        refreshBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Refreshing live weather & AQI…", Toast.LENGTH_SHORT).show();
            refreshAllLiveFeeds();
        });
        ctrlRow.addView(refreshBtn);
        heroOverlay.addView(ctrlRow);

        heroFrame.addView(heroOverlay);
        contentContainer.addView(heroFrame);

        // Advisories
        List<String> adv = new ArrayList<>();
        if (aq.usAqi >= 151) adv.add("Unhealthy AQI (" + aq.usAqi + ")");
        if (w.windGustsKmh >= 45.0) adv.add("High Wind Gusts (" + Math.round(w.windGustsKmh) + " km/h)");
        if (w.weatherCode >= 95) adv.add("Thunderstorm Activity");
        if (!adv.isEmpty()) {
            LinearLayout advCard = theme.createCard(this);
            TextView advTv = new TextView(this);
            advTv.setText("⚠ Active Advisories: " + TextUtils.join(" · ", adv));
            advTv.setTextColor(theme.accentAmber);
            advTv.setTextSize(12.5f);
            advCard.addView(advTv);
            contentContainer.addView(advCard);
        }

        // 8 SkyIndex Detail Metric Tiles
        double visKm = w.hourly.isEmpty() ? 14.0 : w.hourly.get(0).visibilityM / 1000.0;
        double uvNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).uvIndex;
        double uvMax = w.daily.isEmpty() ? 5.0 : w.daily.get(0).uvMax;
        double radNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).radiationWm2;
        double rainProb = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).precipProb;

        LinearLayout detCard = theme.createCard(this);
        detCard.addView(theme.titleText(this, "Atmospheric Telemetry"));
        detCard.addView(theme.divider(this));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Humidity", w.humidityPct + "%",
                        "Dew point " + AstronomyMath.fmtTemp(w.dewPointC, useFahrenheit)),
                SkyViewHelpers.metricTile(this, theme, "Wind", Math.round(w.windSpeedKmh) + " km/h",
                        AstronomyMath.compassDir(w.windDirDeg) + " · Gusts " + Math.round(w.windGustsKmh)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Cloud Cover", w.cloudCoverPct + "%",
                        w.cloudCoverPct < 25 ? "Clear Astronomical Sky" : "Partly Obscured"),
                SkyViewHelpers.metricTile(this, theme, "UV Index", String.format(Locale.US, "%.1f", uvNow),
                        String.format(Locale.US, "Daily max %.1f", uvMax)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Visibility", String.format(Locale.US, "%.1f km", visKm),
                        visKm >= 10.0 ? "Crisp Clarity" : "Moderate Haze"),
                SkyViewHelpers.metricTile(this, theme, "Pressure", Math.round(w.mslPressureHpa) + " hPa",
                        "Surface " + Math.round(w.surfacePressureHpa) + " hPa"), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Precipitation", String.format(Locale.US, "%.1f mm", w.precipMm),
                        "Rain prob " + Math.round(rainProb) + "%"),
                SkyViewHelpers.metricTile(this, theme, "Solar Radiation", Math.round(radNow) + " W/m²",
                        w.isDay ? "Daytime irradiance" : "Nighttime"), 0));
        contentContainer.addView(detCard);

        // Next 24h Interactive Curve Chart
        LinearLayout chartCard = theme.createCard(this);
        chartCard.addView(theme.titleText(this, "Next 24 Hours Forecast"));
        chartCard.addView(theme.subtitleText(this, "Touch & drag curve to inspect values."));

        HourlyChartView hourlyChart = new HourlyChartView(this, theme);
        hourlyChart.setData(w.hourly, hourlyMode, useFahrenheit);

        LinearLayout modeRow = SkyViewHelpers.horizontalRow(this, Gravity.START);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = SkyTheme.dp(this, 8);
        modeRow.setLayoutParams(mrlp);

        Mode[] modes = Mode.values();
        String[] modeLabels = {"Temp", "Clouds", "Rain %", "Wind", "UV"};
        for (int i = 0; i < modes.length; i++) {
            final Mode m = modes[i];
            Button mb = SkyViewHelpers.chipButton(this, theme, modeLabels[i], m == hourlyMode);
            if (i > 0) addLeftMargin(mb, 5);
            mb.setOnClickListener(v -> {
                hourlyMode = m;
                renderTabContent();
            });
            modeRow.addView(mb);
        }
        chartCard.addView(modeRow);

        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 180));
        hclp.topMargin = SkyTheme.dp(this, 8);
        hourlyChart.setLayoutParams(hclp);
        hourlyChart.setBackground(theme.innerDrawable(this));
        chartCard.addView(hourlyChart);

        HorizontalScrollView stripScroll = new HorizontalScrollView(this);
        stripScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout stripRow = new LinearLayout(this);
        stripRow.setOrientation(LinearLayout.HORIZONTAL);
        int limit = Math.min(12, w.hourly.size());
        for (int i = 0; i < limit; i++) {
            HourlyPoint hpPt = w.hourly.get(i);
            String hh = hpPt.timeIso.length() >= 16 ? hpPt.timeIso.substring(11, 16) : hpPt.timeIso;
            LinearLayout cell = SkyViewHelpers.metricTile(this, theme, hh,
                    AstronomyMath.fmtTemp(hpPt.tempC, useFahrenheit),
                    "☁ " + Math.round(hpPt.cloudCover) + "%");
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    SkyTheme.dp(this, 74), LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = SkyTheme.dp(this, 8);
            if (i > 0) clp.leftMargin = SkyTheme.dp(this, 6);
            cell.setLayoutParams(clp);
            stripRow.addView(cell);
        }
        stripScroll.addView(stripRow);
        chartCard.addView(stripScroll);
        contentContainer.addView(chartCard);

        // CAMS Air Quality
        LinearLayout aqiCard = theme.createCard(this);
        String aqiCat = aq.usAqi <= 50 ? "Good" : aq.usAqi <= 100 ? "Moderate"
                : aq.usAqi <= 150 ? "Sensitive" : "Unhealthy";
        aqiCard.addView(theme.titleText(this, "Air Quality (CAMS) · " + aqiCat));
        aqiCard.addView(theme.subtitleText(this, String.format(Locale.US,
                "US AQI: %d · EU AQI: %d · Optical Depth: %.2f AOD", aq.usAqi, aq.euAqi, aq.aod)));
        aqiCard.addView(theme.divider(this));
        aqiCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "PM2.5", String.format(Locale.US, "%.1f µg/m³", aq.pm25), null),
                SkyViewHelpers.metricTile(this, theme, "PM10", String.format(Locale.US, "%.1f µg/m³", aq.pm10), null), 8));
        aqiCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Ozone (O3)", Math.round(aq.o3) + " µg/m³", null),
                SkyViewHelpers.metricTile(this, theme, "NO2", String.format(Locale.US, "%.1f µg/m³", aq.no2), null), 8));
        aqiCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Dust", Math.round(aq.dust) + " µg/m³", null),
                SkyViewHelpers.metricTile(this, theme, "CO / SO2", Math.round(aq.co) + " / " + String.format(Locale.US, "%.1f", aq.so2), null), 0));
        contentContainer.addView(aqiCard);

        // 7-Day / 14-Day Extended Forecast + Sun Arc
        LinearLayout fcCard = theme.createCard(this);
        LinearLayout fcHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        TextView fcTitle = theme.titleText(this, "Extended Forecast");
        fcTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        fcHead.addView(fcTitle);

        Button b7 = SkyViewHelpers.chipButton(this, theme, "7-Day", forecastDays == 7);
        b7.setOnClickListener(v -> { forecastDays = 7; renderTabContent(); });
        fcHead.addView(b7);

        Button b14 = SkyViewHelpers.chipButton(this, theme, "14-Day", forecastDays == 14);
        addLeftMargin(b14, 6);
        b14.setOnClickListener(v -> { forecastDays = 14; renderTabContent(); });
        fcHead.addView(b14);
        fcCard.addView(fcHead);
        fcCard.addView(theme.divider(this));

        int count = Math.min(forecastDays, w.daily.size());
        double absMin = 100, absMax = -100;
        for (int i = 0; i < count; i++) {
            absMin = Math.min(absMin, w.daily.get(i).tempMinC);
            absMax = Math.max(absMax, w.daily.get(i).tempMaxC);
        }
        double span = Math.max(1.0, absMax - absMin);

        for (int i = 0; i < count; i++) {
            DailyPoint dpPt = w.daily.get(i);
            LinearLayout row = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
            row.setPadding(0, SkyTheme.dp(this, 5), 0, SkyTheme.dp(this, 5));

            TextView dayTv = new TextView(this);
            dayTv.setText(i == 0 ? "Today" : AstronomyMath.formatIsoDayShort(dpPt.dateIso));
            dayTv.setTextColor(theme.textPrimary);
            dayTv.setTextSize(12f);
            dayTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(this, 96), LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(dayTv);

            TextView popTv = new TextView(this);
            popTv.setText(AstronomyMath.wmoSymbol(dpPt.weatherCode) + " " + Math.round(dpPt.precipProbMax) + "%");
            popTv.setTextColor(theme.accentSky);
            popTv.setTextSize(11.5f);
            popTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(this, 56), LinearLayout.LayoutParams.WRAP_CONTENT));
            row.addView(popTv);

            TextView minTv = new TextView(this);
            minTv.setText(AstronomyMath.fmtTemp(dpPt.tempMinC, useFahrenheit));
            minTv.setTextColor(theme.textMuted);
            minTv.setTextSize(11.5f);
            minTv.setTypeface(Typeface.MONOSPACE);
            row.addView(minTv);

            float lf = (float) ((dpPt.tempMinC - absMin) / span);
            float rf = (float) ((dpPt.tempMaxC - absMin) / span);
            TempRangeBarView bar = new TempRangeBarView(this, theme, lf, rf);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, SkyTheme.dp(this, 7), 1f);
            blp.leftMargin = SkyTheme.dp(this, 8);
            blp.rightMargin = SkyTheme.dp(this, 8);
            bar.setLayoutParams(blp);
            row.addView(bar);

            TextView maxTv = new TextView(this);
            maxTv.setText(AstronomyMath.fmtTemp(dpPt.tempMaxC, useFahrenheit));
            maxTv.setTextColor(theme.textPrimary);
            maxTv.setTextSize(12f);
            maxTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            row.addView(maxTv);

            fcCard.addView(row);
        }
        contentContainer.addView(fcCard);

        // Daylight Sun Arc
        LinearLayout arcCard = theme.createCard(this);
        arcCard.addView(theme.titleText(this, "Daylight Path"));
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        SunArcView arcView = new SunArcView(this, theme);
        arcView.setSunTimes(st, 12.0);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 120));
        alp.topMargin = SkyTheme.dp(this, 8);
        arcView.setLayoutParams(alp);
        arcView.setBackground(theme.innerDrawable(this));
        arcCard.addView(arcView);
        contentContainer.addView(arcCard);
    }

    // ==================== TAB 3: STAR MAP ====================
    private void renderStarMapTab() {
        LinearLayout card = theme.createCard(this);
        card.addView(theme.titleText(this, "Interactive All-Sky Planetarium"));
        card.addView(theme.subtitleText(this, "Stereographic projection for " + activeLocation.name + ". Tap objects to inspect."));

        starMapView = new StarMapView(this, theme);
        starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);

        TextView selectedTv = new TextView(this);
        selectedTv.setTextColor(theme.textSecondary);
        selectedTv.setTextSize(12f);
        selectedTv.setTypeface(Typeface.MONOSPACE);
        selectedTv.setBackground(theme.innerDrawable(this));
        int sp = SkyTheme.dp(this, 10);
        selectedTv.setPadding(sp, sp, sp, sp);

        Runnable updateSelectedText = () -> {
            if (starSelectedName == null) {
                selectedTv.setText("Tap any planet, Messier object, comet, or radiant on the sky dome.");
                return;
            }
            CelestialObject obj = SkyCatalog.findObjectByName(starSelectedName);
            if (obj == null) return;
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    obj.raDeg, obj.decDeg, activeLocation.lat, activeLocation.lon, getSimUtcMs());
            selectedTv.setText(String.format(Locale.US, "%s · Alt %.1f° · Az %.0f° (%s)\nRA %s · Dec %s",
                    obj.name, hz.altDeg, hz.azDeg, hz.compass, obj.raStr, obj.decStr));
        };
        updateSelectedText.run();

        starMapView.setListener((obj, hz) -> {
            starSelectedName = obj.name;
            updateSelectedText.run();
        });

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(this, 8);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(this, theme, starAnimating ? "Pause" : "Animate", starAnimating);
        playBtn.setOnClickListener(v -> {
            starAnimating = !starAnimating;
            playBtn.setText(starAnimating ? "Pause" : "Animate");
            if (starAnimating) mainHandler.post(starAnimRunnable);
            else stopStarAnimation();
        });
        ctrlRow.addView(playBtn);

        Button resetBtn = SkyViewHelpers.chipButton(this, theme, "Reset Now", false);
        addLeftMargin(resetBtn, 6);
        ctrlRow.addView(resetBtn);

        Button savePngBtn = SkyViewHelpers.chipButton(this, theme, "Save PNG", false);
        addLeftMargin(savePngBtn, 6);
        savePngBtn.setOnClickListener(v -> {
            Bitmap bmp = starMapView.exportToBitmap();
            String saved = SkyViewHelpers.saveStarMapPng(this, bmp, activeLocation.name);
            bmp.recycle();
            Toast.makeText(this, saved != null ? "Saved to " + saved : "Could not save PNG", Toast.LENGTH_SHORT).show();
        });
        ctrlRow.addView(savePngBtn);
        card.addView(ctrlRow);

        int mapH = Math.min(getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(this, 48), SkyTheme.dp(this, 400));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, mapH);
        mlp.topMargin = SkyTheme.dp(this, 10);
        starMapView.setLayoutParams(mlp);
        starMapView.setBackground(theme.innerDrawable(this));
        card.addView(starMapView);

        // Time Shift Slider (±12h)
        LinearLayout timeRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        TextView offTv = new TextView(this);
        offTv.setText(formatOffsetMin(starTimeOffsetMin));
        offTv.setTextColor(theme.accentSky);
        offTv.setTypeface(Typeface.MONOSPACE);
        offTv.setTextSize(11.5f);

        SeekBar tSeek = new SeekBar(this);
        tSeek.setMax(288); // -720..+720 in 5m steps
        tSeek.setProgress((starTimeOffsetMin + 720) / 5);
        tSeek.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                starTimeOffsetMin = p * 5 - 720;
                offTv.setText(formatOffsetMin(starTimeOffsetMin));
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
                updateSelectedText.run();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        resetBtn.setOnClickListener(v -> {
            stopStarAnimation();
            playBtn.setText("Animate");
            starTimeOffsetMin = 0;
            tSeek.setProgress(144);
            offTv.setText("+0h 00m");
            starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
            updateSelectedText.run();
        });
        timeRow.addView(tSeek);
        timeRow.addView(offTv);
        card.addView(timeRow);
        card.addView(selectedTv);

        // Quick Locate Chips
        HorizontalScrollView qScroll = new HorizontalScrollView(this);
        qScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout qRow = new LinearLayout(this);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickTargets = {"Moon", "Saturn", "Jupiter", "Uranus", "M42 (Orion Nebula)", "M31 (Andromeda Galaxy)", "M45 (Pleiades)", "C/2024 T5 (ATLAS)"};
        for (int i = 0; i < quickTargets.length; i++) {
            final String qt = quickTargets[i];
            String shortLbl = qt.contains(" (") ? qt.substring(0, qt.indexOf(" (")) : qt;
            Button qb = SkyViewHelpers.chipButton(this, theme, shortLbl, qt.equals(starSelectedName));
            if (i > 0) addLeftMargin(qb, 6);
            qb.setOnClickListener(v -> {
                starSelectedName = qt;
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
                updateSelectedText.run();
            });
            qRow.addView(qb);
        }
        qScroll.addView(qRow);
        LinearLayout.LayoutParams qslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qslp.topMargin = SkyTheme.dp(this, 8);
        qScroll.setLayoutParams(qslp);
        card.addView(qScroll);

        // Layer Toggles
        card.addView(theme.divider(this));
        card.addView(theme.subtitleText(this, "Map Layers"));
        addLayerRow(card, "Constellation Lines", starMapView.showConstellations, c -> { starMapView.showConstellations = c; starMapView.invalidate(); },
                "Object Labels", starMapView.showLabels, c -> { starMapView.showLabels = c; starMapView.invalidate(); });
        addLayerRow(card, "Alt/Az Horizon Grid", starMapView.showGrid, c -> { starMapView.showGrid = c; starMapView.invalidate(); },
                "Ecliptic Path", starMapView.showEcliptic, c -> { starMapView.showEcliptic = c; starMapView.invalidate(); });
        addLayerRow(card, "Deep Sky (Messier)", starMapView.showDeepSky, c -> { starMapView.showDeepSky = c; starMapView.invalidate(); },
                "Brightest Comets", starMapView.showComets, c -> { starMapView.showComets = c; starMapView.invalidate(); });
        addLayerRow(card, "Brightest Asteroids", starMapView.showAsteroids, c -> { starMapView.showAsteroids = c; starMapView.invalidate(); },
                "Meteor Radiants", starMapView.showMeteors, c -> { starMapView.showMeteors = c; starMapView.invalidate(); });

        contentContainer.addView(card);
    }

    private interface BoolConsumer { void accept(boolean v); }

    private void addLayerRow(LinearLayout parent, String l1, boolean v1, BoolConsumer c1,
                             String l2, boolean v2, BoolConsumer c2) {
        CheckBox cb1 = new CheckBox(this);
        cb1.setText(l1);
        cb1.setChecked(v1);
        cb1.setTextColor(theme.textSecondary);
        cb1.setTextSize(12f);
        cb1.setOnCheckedChangeListener((b, checked) -> c1.accept(checked));

        CheckBox cb2 = new CheckBox(this);
        cb2.setText(l2);
        cb2.setChecked(v2);
        cb2.setTextColor(theme.textSecondary);
        cb2.setTextSize(12f);
        cb2.setOnCheckedChangeListener((b, checked) -> c2.accept(checked));

        parent.addView(SkyViewHelpers.twoColRow(this, cb1, cb2, 2));
    }

    // ==================== TAB 4: 3D SOLAR SYSTEM ====================
    private void renderSolar3DTab() {
        LinearLayout card = theme.createCard(this);
        card.addView(theme.titleText(this, "3D Solar System Viewer"));
        card.addView(theme.subtitleText(this, "Drag to orbit · Use + / − to zoom · Tap a planet to lock camera."));

        solarSystemView = new SolarSystemView(this, theme);
        solarSystemView.lockBody(solarLockedBody);
        solarSystemView.setActive(true);

        TextView dateTv = new TextView(this);
        dateTv.setText("2026-12-03");
        dateTv.setTextColor(theme.accentAmber);
        dateTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        dateTv.setTextSize(12f);
        solarSystemView.setDateListener(iso -> mainHandler.post(() -> dateTv.setText(iso)));

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(this, 8);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(this, theme, "Pause", true);
        playBtn.setOnClickListener(v -> {
            boolean next = !solarSystemView.isPlaying();
            solarSystemView.setPlaying(next);
            playBtn.setText(next ? "Pause" : "Play");
        });
        ctrlRow.addView(playBtn);

        Spinner speedSpin = new Spinner(this);
        String[] speedLabels = {"1s = 1 day", "1s = 1 week", "1s = 1 mo", "1s = 6 mo", "1s = 1 yr"};
        final double[] speedVals = {1.0, 7.0, 30.0, 180.0, 365.0};
        ArrayAdapter<String> sad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, speedLabels);
        sad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        speedSpin.setAdapter(sad);
        speedSpin.setSelection(1);
        speedSpin.setBackground(theme.innerDrawable(this));
        addLeftMargin(speedSpin, 6);
        speedSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(theme.textPrimary);
                solarSystemView.setDaysPerSec(speedVals[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ctrlRow.addView(speedSpin);

        Button zIn = SkyViewHelpers.chipButton(this, theme, "+", false);
        addLeftMargin(zIn, 6);
        zIn.setOnClickListener(v -> solarSystemView.zoomBy(0.78));
        ctrlRow.addView(zIn);

        Button zOut = SkyViewHelpers.chipButton(this, theme, "−", false);
        addLeftMargin(zOut, 4);
        zOut.setOnClickListener(v -> solarSystemView.zoomBy(1.28));
        ctrlRow.addView(zOut);

        addLeftMargin(dateTv, 8);
        ctrlRow.addView(dateTv);
        card.addView(ctrlRow);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 380));
        slp.topMargin = SkyTheme.dp(this, 10);
        solarSystemView.setLayoutParams(slp);
        card.addView(solarSystemView);

        TextView lockLbl = theme.subtitleText(this, "Camera Lock: " + solarSystemView.getLockedBody());
        lockLbl.setPadding(0, SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 4));
        card.addView(lockLbl);

        HorizontalScrollView pScroll = new HorizontalScrollView(this);
        pScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout pRow = new LinearLayout(this);
        pRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] bodyNames = {"Sun", "Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
        for (int i = 0; i < bodyNames.length; i++) {
            final String bn = bodyNames[i];
            Button pb = SkyViewHelpers.chipButton(this, theme, bn, bn.equals(solarSystemView.getLockedBody()));
            if (i > 0) addLeftMargin(pb, 6);
            pb.setOnClickListener(v -> {
                solarLockedBody = bn;
                solarSystemView.lockBody(bn);
                renderTabContent();
            });
            pRow.addView(pb);
        }
        pScroll.addView(pRow);
        card.addView(pScroll);

        contentContainer.addView(card);
    }

    // ==================== TAB 5: ISS & TOOLS ====================
    private void renderSpaceToolsTab() {
        // ISS Tracker
        LinearLayout issCard = theme.createCard(this);
        LinearLayout issHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        TextView issTitle = theme.titleText(this, "ISS Live Orbital Tracker");
        issTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        issHead.addView(issTitle);
        Button syncIss = SkyViewHelpers.chipButton(this, theme, "Sync Now", false);
        syncIss.setOnClickListener(v -> refreshAllLiveFeeds());
        issHead.addView(syncIss);
        issCard.addView(issHead);

        IssGroundTrackView issView = new IssGroundTrackView(this, theme);
        issView.setTelemetry(issData, activeLocation);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 190));
        ilp.topMargin = SkyTheme.dp(this, 8);
        issView.setLayoutParams(ilp);
        issCard.addView(issView);

        issCard.addView(theme.divider(this));
        issCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Lat / Lon",
                        String.format(Locale.US, "%.2f° / %.2f°", issData.lat, issData.lon), null),
                SkyViewHelpers.metricTile(this, theme, "Altitude / Speed",
                        String.format(Locale.US, "%.1f km", issData.altKm),
                        String.format(Locale.US, "%,d km/h · %s", Math.round(issData.velKmh),
                                issData.live ? issData.visibility : "Orbital Model")), 0));
        contentContainer.addView(issCard);

        // NOAA Space Weather
        LinearLayout swCard = theme.createCard(this);
        swCard.addView(theme.titleText(this, "Space Weather & Aurora (NOAA SWPC)"));
        String kpStr = liveNoaaKp >= 0.0 ? String.format(Locale.US, "%.1f (Live)", liveNoaaKp) : "2–3 (Quiet)";
        swCard.addView(theme.divider(this));
        swCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Kp Index", kpStr, "Geomagnetic activity"),
                SkyViewHelpers.metricTile(this, theme, "10.7cm Flux / Watch", "125 sfu", "Dec 4 Watch: Kp 5 (G1 Minor)"), 8));
        TextView swNote = theme.subtitleText(this,
                "Solar Activity Alert: M-class flares from southeast limb (AR4583). Fast solar wind pushes auroras down to ~58°–60° geomagnetic latitude.");
        swCard.addView(swNote);
        contentContainer.addView(swCard);

        // Deep Space Probes
        LinearLayout probeCard = theme.createCard(this);
        probeCard.addView(theme.titleText(this, "Deep Space Missions Distance Tracker"));
        probeCard.addView(theme.subtitleText(this, "JPL / Deep Space Network distances & one-way light times."));
        probeCard.addView(theme.divider(this));
        for (DeepSpaceProbe p : SkyCatalog.DEEP_SPACE_PROBES) {
            LinearLayout row = SkyViewHelpers.metricTile(this, theme,
                    p.name + " · " + p.agency + " · " + p.status,
                    p.distance,
                    "Signal: " + p.lightTime + " — " + p.note);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SkyTheme.dp(this, 8);
            row.setLayoutParams(rlp);
            probeCard.addView(row);
        }
        contentContainer.addView(probeCard);

        // Telescope & Eyepiece FOV Simulator
        LinearLayout scopeCard = theme.createCard(this);
        scopeCard.addView(theme.titleText(this, "Telescope & Eyepiece FOV Simulator"));
        scopeCard.addView(theme.subtitleText(this, "Magnification, Exit Pupil, Dawes' Limit & True FOV."));

        EyepieceFovView fovView = new EyepieceFovView(this, theme);
        LinearLayout metricsWrap = new LinearLayout(this);
        metricsWrap.setOrientation(LinearLayout.VERTICAL);

        EditText apIn = numInput(String.valueOf(scopeAperture), "Aperture (mm)");
        EditText flIn = numInput(String.valueOf(scopeFocal), "Focal (mm)");
        EditText epIn = numInput(String.valueOf(eyepieceFocal), "Eyepiece (mm)");
        EditText afovIn = numInput(String.valueOf(eyepieceAfov), "AFOV (°)");

        Spinner barlowSpin = new Spinner(this);
        ArrayAdapter<String> bad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"1× Barlow", "2× Barlow", "3× Barlow"});
        bad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        barlowSpin.setAdapter(bad);
        barlowSpin.setSelection(scopeBarlow - 1);
        barlowSpin.setBackground(theme.innerDrawable(this));

        Spinner targetSpin = new Spinner(this);
        final String[] targetOpts = {"Moon", "Jupiter", "Saturn", "M42", "M31"};
        ArrayAdapter<String> tad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, targetOpts);
        tad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        targetSpin.setAdapter(tad);
        targetSpin.setSelection(1);
        targetSpin.setBackground(theme.innerDrawable(this));

        Runnable recalcScope = () -> {
            scopeAperture = parseIntSafe(apIn.getText().toString(), 200);
            scopeFocal = parseIntSafe(flIn.getText().toString(), 1200);
            eyepieceFocal = parseIntSafe(epIn.getText().toString(), 10);
            eyepieceAfov = parseIntSafe(afovIn.getText().toString(), 68);
            TelescopeMetrics tm = AstronomyMath.computeTelescopeMetrics(
                    scopeAperture, scopeFocal, eyepieceFocal, eyepieceAfov, scopeBarlow);
            fovView.setTarget(scopeTarget, tm.tfovArcsec);
            metricsWrap.removeAllViews();
            String tfovStr = tm.tfovDeg >= 1.0 ? String.format(Locale.US, "%.2f°", tm.tfovDeg)
                    : String.format(Locale.US, "%.1f′", tm.tfovDeg * 60.0);
            metricsWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "Magnification", Math.round(tm.magnification) + "×", null),
                    SkyViewHelpers.metricTile(this, theme, "Focal Ratio", String.format(Locale.US, "f/%.1f", tm.focalRatio), null), 6));
            metricsWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "True FOV", tfovStr, null),
                    SkyViewHelpers.metricTile(this, theme, "Exit Pupil", String.format(Locale.US, "%.2f mm", tm.exitPupilMm), null), 6));
            metricsWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "Dawes Limit", String.format(Locale.US, "%.2f″", tm.dawesLimitArcsec), null),
                    SkyViewHelpers.metricTile(this, theme, "Limiting Mag", String.format(Locale.US, "%.1f", tm.limitingMag), null), 0));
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
                if (view instanceof TextView) ((TextView) view).setTextColor(theme.textPrimary);
                scopeBarlow = pos + 1;
                recalcScope.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        targetSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(theme.textPrimary);
                scopeTarget = targetOpts[pos];
                recalcScope.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        scopeCard.addView(theme.divider(this));
        scopeCard.addView(SkyViewHelpers.twoColRow(this, apIn, flIn, 6));
        scopeCard.addView(SkyViewHelpers.twoColRow(this, epIn, afovIn, 6));
        scopeCard.addView(SkyViewHelpers.twoColRow(this, barlowSpin, targetSpin, 10));

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                SkyTheme.dp(this, 180), SkyTheme.dp(this, 180));
        flp.gravity = Gravity.CENTER_HORIZONTAL;
        flp.bottomMargin = SkyTheme.dp(this, 10);
        fovView.setLayoutParams(flp);
        scopeCard.addView(fovView);
        scopeCard.addView(metricsWrap);
        recalcScope.run();
        contentContainer.addView(scopeCard);

        // Bortle Dark-Sky Scale
        LinearLayout bortleCard = theme.createCard(this);
        bortleCard.addView(theme.titleText(this, "Bortle Dark-Sky Scale & Limiting Mag"));
        TextView bTitle = new TextView(this);
        bTitle.setTextColor(theme.accentSky);
        bTitle.setTextSize(14f);
        bTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView bDesc = new TextView(this);
        bDesc.setTextColor(theme.textSecondary);
        bDesc.setTextSize(12f);

        Runnable updateBortleUi = () -> {
            BortleClass bc = SkyCatalog.BORTLE_DATA.get(bortleClass - 1);
            bTitle.setText("Class " + bc.cls + " · " + bc.title + " (NELM " + bc.nelm + ")");
            bDesc.setText(bc.desc + "\nObservable: " + TextUtils.join(", ", bc.targets));
        };
        updateBortleUi.run();

        SeekBar bSeek = new SeekBar(this);
        bSeek.setMax(8);
        bSeek.setProgress(bortleClass - 1);
        bSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                bortleClass = progress + 1;
                repo.setBortleClass(bortleClass);
                updateBortleUi.run();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        bortleCard.addView(theme.divider(this));
        bortleCard.addView(bTitle);
        bortleCard.addView(bSeek);
        bortleCard.addView(bDesc);
        contentContainer.addView(bortleCard);
    }

    // ==================== TAB 6: CATALOG & ECLIPSES ====================
    private void renderCatalogTab() {
        long utcMs = getObserverUtcMs();

        // Filter & Sort Bar
        LinearLayout bar = theme.createCard(this);
        LinearLayout fRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        String[] fLabels = {"All", "Above Horizon", "Alt ≥ 30°"};
        for (int i = 0; i < fLabels.length; i++) {
            final int fi = i;
            Button fb = SkyViewHelpers.chipButton(this, theme, fLabels[i], minorFilter == i);
            if (i > 0) addLeftMargin(fb, 6);
            fb.setOnClickListener(v -> { minorFilter = fi; renderTabContent(); });
            fRow.addView(fb);
        }
        bar.addView(fRow);

        LinearLayout sRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = SkyTheme.dp(this, 8);
        sRow.setLayoutParams(srlp);
        TextView sortLbl = theme.subtitleText(this, "Sort: ");
        sRow.addView(sortLbl);
        String[] sLabels = {"Mag", "Altitude", "Name"};
        for (int i = 0; i < sLabels.length; i++) {
            final int si = i;
            Button sb = SkyViewHelpers.chipButton(this, theme, sLabels[i], minorSort == i);
            addLeftMargin(sb, 6);
            sb.setOnClickListener(v -> { minorSort = si; renderTabContent(); });
            sRow.addView(sb);
        }
        bar.addView(sRow);
        contentContainer.addView(bar);

        // Dec 2026 Lunar Calendar
        LinearLayout lunCard = theme.createCard(this);
        lunCard.addView(theme.titleText(this, "December 2026 Lunar Calendar"));
        lunCard.addView(theme.divider(this));
        for (LunarCalendarEvent ev : SkyCatalog.MOON_CALENDAR_DEC2026) {
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, activeLocation.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, activeLocation.tzHours);
            LinearLayout tile = SkyViewHelpers.metricTile(this, theme,
                    ev.badge + " · " + dStr + " " + tStr + " " + activeLocation.tzName,
                    ev.label, ev.detail);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SkyTheme.dp(this, 6);
            tile.setLayoutParams(lp);
            lunCard.addView(tile);
        }
        contentContainer.addView(lunCard);

        // 2027 Eclipses
        LinearLayout ecCard = theme.createCard(this);
        ecCard.addView(theme.titleText(this, "Upcoming Eclipses (2027 NASA Schedule)"));
        ecCard.addView(theme.divider(this));
        for (EclipseEvent ec : SkyCatalog.ECLIPSES_2027) {
            long daysLeft = Math.max(0L, Math.round((ec.utcMs - utcMs) / 86400000.0));
            LinearLayout tile = SkyViewHelpers.metricTile(this, theme,
                    ec.kind + " · " + ec.dateIso + " (in " + daysLeft + "d)",
                    ec.type, ec.region);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SkyTheme.dp(this, 6);
            tile.setLayoutParams(lp);
            ecCard.addView(tile);
        }
        contentContainer.addView(ecCard);

        // Deep Sky, Comets, Asteroids, Meteors
        addCatalogSection("Messier Deep-Sky Objects", SkyCatalog.DEEP_SKY, utcMs, false);
        addCatalogSection("Brightest Comets (Top 10 · COBS & JPL)", filterAndSort(SkyCatalog.COMETS, utcMs), utcMs, true);
        addCatalogSection("Brightest Asteroids & Dwarf Planets", filterAndSort(SkyCatalog.ASTEROIDS, utcMs), utcMs, true);
        addCatalogSection("Active Meteor Showers", SkyCatalog.METEOR_SHOWERS, utcMs, false);
    }

    private List<CelestialObject> filterAndSort(List<CelestialObject> src, long utcMs) {
        List<CelestialObject> out = new ArrayList<>();
        for (CelestialObject o : src) {
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    o.raDeg, o.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            if (minorFilter == 1 && hz.altDeg < 0.0) continue;
            if (minorFilter == 2 && hz.altDeg < 30.0) continue;
            out.add(o);
        }
        Collections.sort(out, new Comparator<CelestialObject>() {
            @Override
            public int compare(CelestialObject a, CelestialObject b) {
                if (minorSort == 1) {
                    double ha = AstronomyMath.equatorialToHorizontal(a.raDeg, a.decDeg, activeLocation.lat, activeLocation.lon, utcMs).altDeg;
                    double hb = AstronomyMath.equatorialToHorizontal(b.raDeg, b.decDeg, activeLocation.lat, activeLocation.lon, utcMs).altDeg;
                    return Double.compare(hb, ha);
                }
                if (minorSort == 2) return a.name.compareToIgnoreCase(b.name);
                return Double.compare(a.mag, b.mag);
            }
        });
        return out;
    }

    private void addCatalogSection(String title, List<CelestialObject> list, long utcMs, boolean showCount) {
        LinearLayout card = theme.createCard(this);
        card.addView(theme.titleText(this, showCount ? title + " (" + list.size() + ")" : title));
        card.addView(theme.divider(this));
        if (list.isEmpty()) {
            card.addView(theme.subtitleText(this, "No targets match current altitude filter."));
        }
        for (CelestialObject o : list) {
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    o.raDeg, o.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.innerDrawable(this));
            int p = SkyTheme.dp(this, 9);
            row.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SkyTheme.dp(this, 6);
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nTv = new TextView(this);
            nTv.setText(o.name);
            nTv.setTextColor(theme.textPrimary);
            nTv.setTextSize(13f);
            nTv.setTypeface(Typeface.DEFAULT_BOLD);
            left.addView(nTv);

            String subTxt = o.dsoType != null
                    ? String.format(Locale.US, "%s · Mag %.1f · %s · %s", o.dsoType, o.mag, o.sizeStr, o.constellation)
                    : o.peak != null
                    ? String.format(Locale.US, "Peak %s · ZHR %s · Parent: %s", o.peak, o.zhr, o.parent)
                    : String.format(Locale.US, "Mag %.2f · %s · %s", o.mag, o.constellation, o.raStr);
            TextView sTv = theme.subtitleText(this, subTxt);
            left.addView(sTv);
            row.addView(left);

            TextView altTv = new TextView(this);
            altTv.setText(String.format(Locale.US, "%.1f°", hz.altDeg));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            altTv.setTextSize(12f);
            altTv.setPadding(SkyTheme.dp(this, 6), 0, SkyTheme.dp(this, 8), 0);
            row.addView(altTv);

            Button locB = SkyViewHelpers.chipButton(this, theme, "Sky", false);
            locB.setOnClickListener(v -> onLocateOnStarMap(o.name));
            row.addView(locB);

            row.setOnClickListener(v -> dialogs.showObjectDetail(o));
            card.addView(row);
        }
        contentContainer.addView(card);
    }

    // ==================== TAB 7: ASTROLOGY ====================
    private void renderAstrologyTab() {
        // System Toggle + Transit Wheel
        LinearLayout wheelCard = theme.createCard(this);
        wheelCard.addView(theme.titleText(this, "Planetary Transit Wheel"));
        wheelCard.addView(theme.subtitleText(this, siderealZodiac
                ? "Vedic Sidereal (Lahiri Ayanamsa 24°13′)"
                : "Western Tropical · 0° Aries Reference"));

        AstroWheelView wheelView = new AstroWheelView(this, theme);
        wheelView.setOptions(siderealZodiac, showAspectChords);

        LinearLayout toggleRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(this, 8);
        toggleRow.setLayoutParams(trlp);

        Button tropBtn = SkyViewHelpers.chipButton(this, theme, "Western Tropical", !siderealZodiac);
        tropBtn.setOnClickListener(v -> { siderealZodiac = false; renderTabContent(); });
        toggleRow.addView(tropBtn);

        Button sidBtn = SkyViewHelpers.chipButton(this, theme, "Vedic Sidereal", siderealZodiac);
        addLeftMargin(sidBtn, 6);
        sidBtn.setOnClickListener(v -> { siderealZodiac = true; renderTabContent(); });
        toggleRow.addView(sidBtn);

        CheckBox aspCb = new CheckBox(this);
        aspCb.setText("Aspects");
        aspCb.setChecked(showAspectChords);
        aspCb.setTextColor(theme.textSecondary);
        aspCb.setTextSize(12f);
        aspCb.setOnCheckedChangeListener((b, ch) -> {
            showAspectChords = ch;
            wheelView.setOptions(siderealZodiac, showAspectChords);
        });
        addLeftMargin(aspCb, 8);
        toggleRow.addView(aspCb);
        wheelCard.addView(toggleRow);

        int wheelSz = Math.min(getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(this, 48), SkyTheme.dp(this, 360));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, wheelSz);
        wlp.topMargin = SkyTheme.dp(this, 10);
        wheelView.setLayoutParams(wlp);
        wheelCard.addView(wheelView);
        contentContainer.addView(wheelCard);

        // Vedic Panchang
        LinearLayout panCard = theme.createCard(this);
        panCard.addView(theme.titleText(this, "Vedic Panchang · Dec 3, 2026"));
        panCard.addView(theme.subtitleText(this, "Vikram Samvat 2083 (Siddharthi) · Moon Rashi: Kanya"));
        panCard.addView(theme.divider(this));
        panCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Tithi", "Krishna Dashami", "Until 11:03 PM IST"),
                SkyViewHelpers.metricTile(this, theme, "Nakshatra", "Hasta", "After U. Phalguni"), 8));
        panCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Yoga / Karana", "Priti → Ayushman", "Vanija → Vishti"),
                SkyViewHelpers.metricTile(this, theme, "Vara / Ayanamsa", "Guruvara (Jupiter)", "Lahiri 24° 13′ 25″"), 0));
        contentContainer.addView(panCard);

        // Element & Modality Balance + Aspects
        int fire = 0, earth = 0, air = 0, water = 0;
        int card = 0, fixed = 0, mut = 0;
        for (AstroBody b : SkyCatalog.ASTRO_BODIES) {
            if (!b.major) continue;
            double lon = siderealZodiac ? AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG) : b.lonDeg;
            ZodiacSign zs = AstronomyMath.lonToSignData(lon).sign;
            switch (zs.element) {
                case "Fire": fire++; break;
                case "Earth": earth++; break;
                case "Air": air++; break;
                case "Water": water++; break;
            }
            switch (zs.modality) {
                case "Cardinal": card++; break;
                case "Fixed": fixed++; break;
                case "Mutable": mut++; break;
            }
        }
        LinearLayout balCard = theme.createCard(this);
        balCard.addView(theme.titleText(this, "Element & Modality Balance (10 Planets)"));
        balCard.addView(theme.divider(this));
        balCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Fire / Earth", fire + "/10  ·  " + earth + "/10", null),
                SkyViewHelpers.metricTile(this, theme, "Air / Water", air + "/10  ·  " + water + "/10", null), 6));
        balCard.addView(SkyViewHelpers.metricTile(this, theme, "Modalities",
                String.format(Locale.US, "Cardinal %d · Fixed %d · Mutable %d", card, fixed, mut), null));
        contentContainer.addView(balCard);

        // Exact Aspects
        List<AspectInfo> aspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
        LinearLayout aspCard = theme.createCard(this);
        aspCard.addView(theme.titleText(this, "Exact Planetary Aspects (" + aspects.size() + " Active)"));
        aspCard.addView(theme.divider(this));
        for (AspectInfo a : aspects) {
            TextView tv = new TextView(this);
            tv.setText(String.format(Locale.US, "%s %s  %s  %s %s  (%s · %.1f° orb)",
                    a.a.glyph, a.a.name, a.glyph, a.b.glyph, a.b.name, a.name, a.exactOrb));
            tv.setTextColor(theme.textSecondary);
            tv.setTextSize(12f);
            tv.setPadding(0, SkyTheme.dp(this, 3), 0, SkyTheme.dp(this, 3));
            aspCard.addView(tv);
        }
        contentContainer.addView(aspCard);

        // Personal Natal Birth Profile Calculator
        LinearLayout birthCard = theme.createCard(this);
        birthCard.addView(theme.titleText(this, "Natal Sign, Chinese Zodiac & Life Path"));
        LinearLayout bRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = SkyTheme.dp(this, 8);
        brlp.bottomMargin = SkyTheme.dp(this, 8);
        bRow.setLayoutParams(brlp);

        Button pickDateBtn = SkyViewHelpers.chipButton(this, theme,
                String.format(Locale.US, "Birth Date: %04d-%02d-%02d (Tap to change)", birthYear, birthMonth, birthDay), false);
        pickDateBtn.setOnClickListener(v -> {
            new DatePickerDialog(this, (view, y, m, d) -> {
                birthYear = y;
                birthMonth = m + 1;
                birthDay = d;
                renderTabContent();
            }, birthYear, birthMonth - 1, birthDay).show();
        });
        bRow.addView(pickDateBtn);
        birthCard.addView(bRow);

        BirthProfile bp = AstronomyMath.calculateBirthProfile(birthYear, birthMonth, birthDay);
        birthCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Western Sign", bp.westernSign, "Element: " + bp.element),
                SkyViewHelpers.metricTile(this, theme, "Vedic Sidereal", bp.vedicSign, null), 8));
        birthCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Chinese Zodiac", bp.chineseZodiac, null),
                SkyViewHelpers.metricTile(this, theme, "Life Path Number", "Path " + bp.lifePath, null), 8));
        TextView transitTv = theme.subtitleText(this, "Transit Alignment: " + bp.transitAlignment);
        birthCard.addView(transitTv);
        contentContainer.addView(birthCard);

        // Chaldean Planetary Hours (Hora)
        LinearLayout horaCard = theme.createCard(this);
        horaCard.addView(theme.titleText(this, "Chaldean Planetary Hours (Hora)"));
        horaCard.addView(theme.subtitleText(this, "Computed from local Sunrise & Sunset (" + activeLocation.name + ")"));
        horaCard.addView(theme.divider(this));
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        List<PlanetaryHour> hours = AstronomyMath.computePlanetaryHours(st);
        for (int i = 0; i < hours.size(); i += 2) {
            PlanetaryHour h1 = hours.get(i);
            PlanetaryHour h2 = (i + 1 < hours.size()) ? hours.get(i + 1) : null;
            horaCard.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, h1.label + " · " + h1.time, h1.glyph + " " + h1.planet, h1.quality),
                    h2 != null ? SkyViewHelpers.metricTile(this, theme, h2.label + " · " + h2.time, h2.glyph + " " + h2.planet, h2.quality) : null,
                    6));
        }
        contentContainer.addView(horaCard);

        // Full Positions Table
        LinearLayout posCard = theme.createCard(this);
        posCard.addView(theme.titleText(this, "Planetary & Nodal Positions"));
        posCard.addView(theme.divider(this));
        for (AstroBody b : SkyCatalog.ASTRO_BODIES) {
            SignPosition trop = AstronomyMath.lonToSignData(b.lonDeg);
            double sidLon = AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG);
            SignPosition sid = AstronomyMath.lonToSignData(sidLon);
            String nak = AstronomyMath.lonToNakshatra(sidLon);
            LinearLayout tile = SkyViewHelpers.metricTile(this, theme,
                    b.glyph + " " + b.name + (b.retrograde ? " (℞ Retrograde)" : " (Direct)"),
                    trop.sign.glyph + " " + trop.degStr + " " + trop.sign.name + "  |  " + sid.degStr + " " + sid.sign.vedic,
                    "Nakshatra: " + nak + " — " + b.role);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SkyTheme.dp(this, 6);
            tile.setLayoutParams(lp);
            posCard.addView(tile);
        }
        contentContainer.addView(posCard);

        // Daily Zodiac Transit Guide
        LinearLayout zCard = theme.createCard(this);
        zCard.addView(theme.titleText(this, "Daily Zodiac Transit Guide"));
        HorizontalScrollView zScroll = new HorizontalScrollView(this);
        zScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout zRow = new LinearLayout(this);
        zRow.setOrientation(LinearLayout.HORIZONTAL);
        ZodiacSign activeSign = SkyCatalog.ZODIAC_SIGNS.get(8);
        for (int i = 0; i < SkyCatalog.ZODIAC_SIGNS.size(); i++) {
            ZodiacSign z = SkyCatalog.ZODIAC_SIGNS.get(i);
            boolean sel = z.name.equals(selectedHoroscopeSign);
            if (sel) activeSign = z;
            Button zb = SkyViewHelpers.chipButton(this, theme, z.glyph + " " + z.name, sel);
            if (i > 0) addLeftMargin(zb, 5);
            zb.setOnClickListener(v -> {
                selectedHoroscopeSign = z.name;
                renderTabContent();
            });
            zRow.addView(zb);
        }
        zScroll.addView(zRow);
        LinearLayout.LayoutParams zslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zslp.topMargin = SkyTheme.dp(this, 8);
        zslp.bottomMargin = SkyTheme.dp(this, 8);
        zScroll.setLayoutParams(zslp);
        zCard.addView(zScroll);

        zCard.addView(SkyViewHelpers.metricTile(this, theme,
                activeSign.element + " · " + activeSign.modality + " · Ruler: " + activeSign.ruler,
                activeSign.glyph + " " + activeSign.name + " (" + activeSign.vedic + " Rashi)",
                activeSign.theme));
        contentContainer.addView(zCard);
    }

    // ==================== HOST & LOCATION CALLBACKS ====================
    @Override
    public PlaceLocation getActiveLocation() {
        return activeLocation;
    }

    @Override
    public long getObserverUtcMs() {
        return useLiveClock ? System.currentTimeMillis() : SkyCatalog.BASE_UTC_MS;
    }

    private long getSimUtcMs() {
        return getObserverUtcMs() + starTimeOffsetMin * 60000L;
    }

    @Override
    public SkyTheme getSkyTheme() {
        return theme;
    }

    @Override
    public void onLocationSelected(PlaceLocation loc) {
        activeLocation = loc;
        repo.saveActiveLocation(loc);
        weatherData = AstronomyMath.buildFallbackWeather(loc, getObserverUtcMs());
        rebuildAll();
        refreshAllLiveFeeds();
    }

    @Override
    public void onRequestGpsLocation() {
        locationHelper.requestLocationOrPrompt();
    }

    @Override
    public void onLocationFound(Location location) {
        double lat = Math.round(location.getLatitude() * 10000.0) / 10000.0;
        double lon = Math.round(location.getLongitude() * 10000.0) / 10000.0;
        double tz = Math.round((lon / 15.0) * 2.0) / 2.0;
        String name = String.format(Locale.US, "%.2f°, %.2f°", lat, lon);
        dialogs.updateGpsStatus("GPS fix acquired: " + name);
        onLocationSelected(new PlaceLocation(name, lat, lon, tz, ""));
    }

    @Override
    public void onLocationStatus(String message) {
        dialogs.updateGpsStatus(message);
    }

    @Override
    public void onLocateOnStarMap(String objectName) {
        starSelectedName = objectName;
        switchTab(SkyCatalog.TAB_STARMAP);
    }

    @Override
    public void onFocusIn3D(String bodyName) {
        solarLockedBody = bodyName != null ? bodyName : "Sun";
        switchTab(SkyCatalog.TAB_SOLAR3D);
    }

    @Override
    public void onZodiacSignPicked(String signName) {
        selectedHoroscopeSign = signName;
        switchTab(SkyCatalog.TAB_ASTROLOGY);
    }

    // ==================== SMALL HELPERS ====================
    private void stopStarAnimation() {
        starAnimating = false;
        mainHandler.removeCallbacks(starAnimRunnable);
    }

    private EditText numInput(String val, String hint) {
        EditText et = new EditText(this);
        et.setText(val);
        et.setHint(hint);
        et.setHintTextColor(theme.textMuted);
        et.setTextColor(theme.textPrimary);
        et.setTextSize(12.5f);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setBackground(theme.innerDrawable(this));
        int p = SkyTheme.dp(this, 8);
        et.setPadding(p, p, p, p);
        return et;
    }

    private static int parseIntSafe(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private void addLeftMargin(View v, int dp) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (lp == null) {
            lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        lp.leftMargin = SkyTheme.dp(this, dp);
        v.setLayoutParams(lp);
    }

    private static String shortLocName(String name) {
        int comma = name.indexOf(',');
        String s = comma > 0 ? name.substring(0, comma) : name;
        return s.length() > 11 ? s.substring(0, 10) + "…" : s;
    }

    private static String formatOffsetMin(int offsetMin) {
        String sign = offsetMin >= 0 ? "+" : "-";
        int abs = Math.abs(offsetMin);
        return String.format(Locale.US, "%s%dh %02dm", sign, abs / 60, abs % 60);
    }
}
