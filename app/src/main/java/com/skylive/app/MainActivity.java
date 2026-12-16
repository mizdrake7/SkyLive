package com.skylive.app;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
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
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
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
import com.skylive.app.ui.SkyIconView;
import com.skylive.app.ui.SkyIconView.Icon;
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
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SkyLive Material 3 Observatory Activity.
 * Features Cosmic Dark & True AMOLED Black M3 tonal themes, edge-to-edge WindowInsets,
 * automatic device location detection + Geocoder resolution, cached tab views, and 60-120fps Canvas views.
 */
public class MainActivity extends Activity implements SkyDialogs.Host, LocationHelper.Callback {

    private static final String PREFS_NAME = "skylive_prefs_v1";
    private static final String KEY_AMOLED_BLACK = "amoled_black";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_LOC_IS_GPS = "loc_is_gps";

    private static final String[] TAB_NAMES = {
            "Overview", "Weather & AQI", "Star Map", "3D System", "ISS & Tools", "Catalog", "Astrology"
    };
    private static final Icon[] TAB_ICONS = {
            Icon.TAB_OVERVIEW, Icon.TAB_WEATHER, Icon.TAB_STARMAP, Icon.TAB_SOLAR3D,
            Icon.TAB_SPACE_TOOLS, Icon.TAB_CATALOG, Icon.TAB_ASTROLOGY
    };

    private ExecutorService executor;
    private Handler mainHandler;
    private SharedPreferences appPrefs;
    private SkyRepository repo;
    private LocationHelper locationHelper;
    private SkyDialogs dialogs;
    private SkyTheme theme;
    private SkyTheme.Mode themeMode = SkyTheme.Mode.COSMIC_DARK;

    private PlaceLocation activeLocation;
    private WeatherData weatherData;
    private AirQualityData aqiData;
    private IssTelemetry issData;
    private double liveNoaaKp = -1.0;

    private int activeTab = SkyCatalog.TAB_OVERVIEW;
    private boolean useFahrenheit = false;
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

    private boolean isResumed = false;
    private boolean gpsFetching = false;
    private String gpsStatusMessage = null;
    private int insetLeft = 0, insetTop = 0, insetRight = 0, insetBottom = 0;

    // Scaffold & M3 Header / Tab Strip references
    private LinearLayout rootShell;
    private LinearLayout headerWrap;
    private HorizontalScrollView tabScroll;
    private LinearLayout tabBarRow;
    private final List<TextView> tabTitleTvs = new ArrayList<>();
    private final List<SkyIconView> tabIconViews = new ArrayList<>();
    private final List<View> tabIndicatorViews = new ArrayList<>();
    private ScrollView mainScroll;
    private FrameLayout tabHost;
    private final View[] tabCache = new View[TAB_NAMES.length];
    private final int[] tabScrollY = new int[TAB_NAMES.length];

    private TextView topBarSubtitleTv;
    private String lastTopBarSubtitleStr = "";
    private View skyStatusDot;
    private TextView telemetryTopLine;
    private TextView telemetrySunLine;
    private TextView heroWeatherTempTv;
    private TextView heroWeatherMetaTv;
    private TextView heroSkyIndexBadgeTv;
    private TextView heroSunAltTv;
    private TextView heroLstTv;
    private TextView heroSunriseTv;
    private TextView heroNoonTv;
    private TextView heroSunsetTv;
    private TextView heroAqiTv;
    private String lastTopLineStr = "";
    private String lastSunLineStr = "";

    // Cached live overview telemetry views (updated in-place without view rebuilds)
    private TextView sunLiveAltAzTv;
    private TextView moonLiveAltAzTv;
    private final List<TextView> planetAltTvs = new ArrayList<>();

    // Active animated views
    private AnimatedWeatherHeroView weatherHeroView;
    private SolarSystemView solarSystemView;
    private StarMapView starMapView;
    private TextView starMapSelectedTv;
    private TextView starMapOffsetTv;
    private long lastStarClockMinute = -1L;

    private Object backCallbackApi33;
    private boolean backCallbackRegistered = false;
    private AnimatorSet livePulseAnim;
    private final DecelerateInterpolator tabAnimInterp = new DecelerateInterpolator();

    private final Runnable starAnimRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isResumed || !starAnimating || activeTab != SkyCatalog.TAB_STARMAP) return;
            starTimeOffsetMin += 10;
            if (starTimeOffsetMin > 720) starTimeOffsetMin = -720;
            if (starMapOffsetTv != null) {
                starMapOffsetTv.setText(formatOffsetMin(starTimeOffsetMin));
            }
            if (starMapView != null) {
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
            }
            updateStarSelectedReadout();
            mainHandler.postDelayed(this, 90L);
        }
    };

    private final Runnable liveClockRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isResumed) return;
            updateHeaderTelemetry();
            if (activeTab == SkyCatalog.TAB_OVERVIEW) {
                updateOverviewLivePositions();
            } else if (activeTab == SkyCatalog.TAB_STARMAP && !starAnimating && starMapView != null) {
                long minute = System.currentTimeMillis() / 60000L;
                if (minute != lastStarClockMinute) {
                    lastStarClockMinute = minute;
                    starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
                    updateStarSelectedReadout();
                }
            }
            mainHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        executor = Executors.newFixedThreadPool(3);
        mainHandler = new Handler(Looper.getMainLooper());
        appPrefs = getApplicationContext().getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        repo = new SkyRepository(this);
        locationHelper = new LocationHelper(this, mainHandler, this);
        dialogs = new SkyDialogs(this, repo, executor, mainHandler, this);

        activeLocation = repo.loadActiveLocation();
        useFahrenheit = repo.isFahrenheit();
        weatherModel = repo.getWeatherModel();
        bortleClass = repo.getBortleClass();
        String savedMode = appPrefs.getString(KEY_THEME_MODE, null);
        if (savedMode != null) {
            try {
                themeMode = SkyTheme.Mode.valueOf(savedMode);
            } catch (Exception ignored) {
                themeMode = SkyTheme.Mode.COSMIC_DARK;
            }
        } else {
            themeMode = appPrefs.getBoolean(KEY_AMOLED_BLACK, false)
                    ? SkyTheme.Mode.AMOLED_BLACK : SkyTheme.Mode.COSMIC_DARK;
        }
        theme = new SkyTheme(repo.isNightVision(), themeMode);

        weatherData = AstronomyMath.buildFallbackWeather(activeLocation, getObserverUtcMs());
        aqiData = AstronomyMath.buildFallbackAqi();
        issData = AstronomyMath.computeIssFallback(System.currentTimeMillis());

        buildScaffold();
        applySystemBars();
        showActiveTab(false);
        updateBackCallback();
        refreshAllLiveFeeds();

        // Automatically resolve device GPS location when available or prompt once on first run
        final boolean savedAsGps = appPrefs.getBoolean(KEY_LOC_IS_GPS, false);
        if (!repo.hasChosenLocation()) {
            rootShell.post(() -> {
                if (!isFinishing() && !isDestroyed()) triggerAutoLocation(true);
            });
        } else if (savedAsGps && locationHelper.hasLocationPermission()) {
            rootShell.post(() -> {
                if (!isFinishing() && !isDestroyed()) triggerAutoLocation(false);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        isResumed = true;
        if (weatherHeroView != null) weatherHeroView.setActive(activeTab == SkyCatalog.TAB_WEATHER);
        if (solarSystemView != null) solarSystemView.setActive(activeTab == SkyCatalog.TAB_SOLAR3D);
        startLiveClockTicker();
        startLivePulse();
    }

    @Override
    protected void onPause() {
        isResumed = false;
        stopLiveClockTicker();
        stopLivePulse();
        if (weatherHeroView != null) weatherHeroView.setActive(false);
        if (solarSystemView != null) solarSystemView.setActive(false);
        stopStarAnimation();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        unregisterBackCallback();
        stopLiveClockTicker();
        stopLivePulse();
        stopStarAnimation();
        if (locationHelper != null) locationHelper.cancelPending();
        if (executor != null) executor.shutdownNow();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (activeTab != SkyCatalog.TAB_OVERVIEW) {
            switchTab(SkyCatalog.TAB_OVERVIEW);
            return;
        }
        super.onBackPressed();
    }

    private void updateBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (activeTab != SkyCatalog.TAB_OVERVIEW) {
            if (!backCallbackRegistered) {
                if (backCallbackApi33 == null) {
                    backCallbackApi33 = Api33BackHelper.create(() -> switchTab(SkyCatalog.TAB_OVERVIEW));
                }
                Api33BackHelper.register(this, backCallbackApi33);
                backCallbackRegistered = true;
            }
        } else {
            unregisterBackCallback();
        }
    }

    private void unregisterBackCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && backCallbackRegistered && backCallbackApi33 != null) {
            Api33BackHelper.unregister(this, backCallbackApi33);
            backCallbackRegistered = false;
        }
    }

    private static final class Api33BackHelper {
        static Object create(final Runnable onBack) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return (android.window.OnBackInvokedCallback) onBack::run;
            }
            return null;
        }

        static void register(Activity activity, Object cb) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && cb instanceof android.window.OnBackInvokedCallback) {
                activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        (android.window.OnBackInvokedCallback) cb);
            }
        }

        static void unregister(Activity activity, Object cb) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && cb instanceof android.window.OnBackInvokedCallback) {
                activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                        (android.window.OnBackInvokedCallback) cb);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        locationHelper.onRequestPermissionsResult(requestCode, grantResults);
    }

    private void startLiveClockTicker() {
        mainHandler.removeCallbacks(liveClockRunnable);
        if (isResumed) {
            mainHandler.postDelayed(liveClockRunnable, 1000L);
        }
    }

    private void stopLiveClockTicker() {
        mainHandler.removeCallbacks(liveClockRunnable);
    }

    private void applySystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        int lightFlagsR = theme.lightTheme
                ? (WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS)
                : 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.setSystemBarsAppearance(lightFlagsR,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (theme.lightTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (theme.lightTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
    }

    private void buildScaffold() {
        for (int i = 0; i < tabCache.length; i++) tabCache[i] = null;
        lastTopBarSubtitleStr = "";
        lastTopLineStr = "";
        lastSunLineStr = "";
        topBarSubtitleTv = null;
        telemetryTopLine = null;
        telemetrySunLine = null;
        heroWeatherTempTv = null;
        heroWeatherMetaTv = null;
        heroSkyIndexBadgeTv = null;
        heroSunAltTv = null;
        heroLstTv = null;
        heroSunriseTv = null;
        heroNoonTv = null;
        heroSunsetTv = null;
        heroAqiTv = null;
        skyStatusDot = null;
        weatherHeroView = null;
        solarSystemView = null;
        starMapView = null;
        starMapSelectedTv = null;
        starMapOffsetTv = null;
        sunLiveAltAzTv = null;
        moonLiveAltAzTv = null;
        planetAltTvs.clear();
        tabTitleTvs.clear();
        tabIconViews.clear();
        tabIndicatorViews.clear();

        rootShell = new LinearLayout(this);
        rootShell.setOrientation(LinearLayout.VERTICAL);
        rootShell.setBackground(theme.rootBackgroundDrawable(this));

        // Material 3 Top App Bar + Primary Scrollable Tab Strip
        headerWrap = new LinearLayout(this);
        headerWrap.setOrientation(LinearLayout.VERTICAL);
        headerWrap.setBackgroundColor(theme.bgHeader);

        int hp = SkyTheme.dp(this, SkyTheme.SCREEN_PADDING_DP);

        LinearLayout topAppBar = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        topAppBar.setMinimumHeight(SkyTheme.dp(this, 64));
        topAppBar.setPadding(hp, SkyTheme.dp(this, 6), SkyTheme.dp(this, 4), SkyTheme.dp(this, 4));

        // M3 Leading Custom Vector Brand Logo + Tappable Location Subtitle
        LinearLayout brandGroup = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        brandGroup.setMinimumHeight(SkyTheme.dp(this, 48));
        brandGroup.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        brandGroup.setBackground(theme.interactivePillDrawable(this, Color.TRANSPARENT, 0));
        brandGroup.setOnClickListener(v -> dialogs.showLocationPicker());

        FrameLayout logoBadge = new FrameLayout(this);
        int iconSz = SkyTheme.dp(this, 40);
        GradientDrawable logoBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        theme.lightTheme ? 0xFFE0F2FE : theme.bgInner,
                        theme.lightTheme ? 0xFFDBEAFE : theme.bgElevated
                });
        logoBg.setCornerRadius(SkyTheme.dp(this, 14));
        logoBg.setStroke(Math.max(1, SkyTheme.dp(this, 1)), (0x44 << 24) | (theme.accentSky & 0x00FFFFFF));
        logoBadge.setBackground(logoBg);
        SkyIconView brandLogo = new SkyIconView(this, theme, Icon.BRAND_LOGO, theme.accentAmber, false);
        int logoInner = SkyTheme.dp(this, 26);
        FrameLayout.LayoutParams lbp = new FrameLayout.LayoutParams(logoInner, logoInner, Gravity.CENTER);
        logoBadge.addView(brandLogo, lbp);
        brandGroup.addView(logoBadge, new LinearLayout.LayoutParams(iconSz, iconSz));

        LinearLayout brandLabels = new LinearLayout(this);
        brandLabels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        blp.leftMargin = SkyTheme.dp(this, 12);
        brandLabels.setLayoutParams(blp);

        TextView brand = new TextView(this);
        brand.setText("SkyLive");
        brand.setTextColor(theme.textPrimary);
        brand.setTextSize(21f);
        brand.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        brand.setIncludeFontPadding(false);
        brand.setMaxLines(1);
        brand.setEllipsize(TextUtils.TruncateAt.END);
        brandLabels.addView(brand);

        topBarSubtitleTv = new TextView(this);
        topBarSubtitleTv.setTextColor(theme.textMuted);
        topBarSubtitleTv.setTextSize(12f);
        topBarSubtitleTv.setIncludeFontPadding(false);
        topBarSubtitleTv.setMaxLines(1);
        topBarSubtitleTv.setEllipsize(TextUtils.TruncateAt.END);
        topBarSubtitleTv.setPadding(0, SkyTheme.dp(this, 2), 0, 0);
        SkyViewHelpers.applyTabularNumerals(topBarSubtitleTv);
        brandLabels.addView(topBarSubtitleTv);
        brandGroup.addView(brandLabels);
        topAppBar.addView(brandGroup);

        // M3 Trailing Vector Action Icons (Search, Location, Display Settings)
        FrameLayout searchIcon = topBarVectorButton(Icon.ACTION_SEARCH, "Search Sky & Zodiac");
        searchIcon.setOnClickListener(v -> dialogs.showSearchDialog());
        topAppBar.addView(searchIcon);

        FrameLayout locIcon = topBarVectorButton(Icon.LOCATION_PIN, "Observer Location");
        locIcon.setOnClickListener(v -> dialogs.showLocationPicker());
        topAppBar.addView(locIcon);

        FrameLayout settingsIcon = topBarVectorButton(Icon.ACTION_SETTINGS, "Theme & Display Settings");
        settingsIcon.setOnClickListener(v -> dialogs.showDisplaySettingsDialog());
        topAppBar.addView(settingsIcon);

        headerWrap.addView(topAppBar);

        // Material 3 Primary Scrollable Tabs with crisp Vector Icons + 3dp rounded active indicator
        tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        tabScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tabBarRow = new LinearLayout(this);
        tabBarRow.setOrientation(LinearLayout.HORIZONTAL);
        tabBarRow.setPadding(SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 8), 0);
        Typeface medTf = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            boolean isActive = (i == activeTab);

            LinearLayout tabItem = new LinearLayout(this);
            tabItem.setOrientation(LinearLayout.VERTICAL);
            tabItem.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
            tabItem.setMinimumHeight(SkyTheme.dp(this, 48));
            tabItem.setMinimumWidth(SkyTheme.dp(this, 72));
            tabItem.setBackground(theme.interactivePillDrawable(this, Color.TRANSPARENT, 0));
            tabItem.setClickable(true);
            tabItem.setFocusable(true);
            tabItem.setOnClickListener(v -> switchTab(idx));

            LinearLayout tabLabelRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER);
            tabLabelRow.setPadding(SkyTheme.dp(this, 12), SkyTheme.dp(this, 10),
                    SkyTheme.dp(this, 12), SkyTheme.dp(this, 9));

            SkyIconView tIcon = new SkyIconView(this, theme, TAB_ICONS[i],
                    isActive ? theme.accentSky : theme.textMuted, false);
            int tiSz = SkyTheme.dp(this, 16);
            LinearLayout.LayoutParams tilp = new LinearLayout.LayoutParams(tiSz, tiSz);
            tilp.rightMargin = SkyTheme.dp(this, 6);
            tabIconViews.add(tIcon);
            tabLabelRow.addView(tIcon, tilp);

            TextView titleTv = new TextView(this);
            titleTv.setText(TAB_NAMES[i]);
            titleTv.setTextSize(13.5f);
            titleTv.setTypeface(medTf);
            titleTv.setIncludeFontPadding(false);
            titleTv.setMaxLines(1);
            titleTv.setGravity(Gravity.CENTER);
            titleTv.setTextColor(isActive ? theme.accentSky : theme.textMuted);
            tabTitleTvs.add(titleTv);
            tabLabelRow.addView(titleTv);
            tabItem.addView(tabLabelRow, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0, 1f));

            View indicator = new View(this);
            GradientDrawable indGd = new GradientDrawable();
            indGd.setColor(isActive ? theme.accentSky : Color.TRANSPARENT);
            float r = SkyTheme.dp(this, 3);
            indGd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
            indicator.setBackground(indGd);
            LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 3));
            indLp.leftMargin = SkyTheme.dp(this, 14);
            indLp.rightMargin = SkyTheme.dp(this, 14);
            indicator.setLayoutParams(indLp);
            tabIndicatorViews.add(indicator);
            tabItem.addView(indicator);

            tabBarRow.addView(tabItem);
        }
        tabScroll.addView(tabBarRow);
        headerWrap.addView(tabScroll);

        // Subtle M3 outlineVariant bottom divider
        View headerBorder = new View(this);
        headerBorder.setBackgroundColor(theme.border);
        headerBorder.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, SkyTheme.dp(this, 1))));

        rootShell.addView(headerWrap);
        rootShell.addView(headerBorder);

        mainScroll = new ScrollView(this);
        mainScroll.setClipToPadding(false);
        mainScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        mainScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        tabHost = new FrameLayout(this);
        tabHost.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        mainScroll.addView(tabHost);
        rootShell.addView(mainScroll);

        rootShell.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                insetLeft = sys.left;
                insetTop = sys.top;
                insetRight = sys.right;
                insetBottom = Math.max(sys.bottom, ime.bottom);
            } else {
                insetLeft = insets.getSystemWindowInsetLeft();
                insetTop = insets.getSystemWindowInsetTop();
                insetRight = insets.getSystemWindowInsetRight();
                insetBottom = insets.getSystemWindowInsetBottom();
            }
            applyInsetsToContainers();
            return insets;
        });

        applyInsetsToContainers();
        setContentView(rootShell);
        updateHeaderTelemetry();
        scrollTabBarToActive(false);
    }

    private void applyInsetsToContainers() {
        int hp = SkyTheme.dp(this, SkyTheme.SCREEN_PADDING_DP);
        if (headerWrap != null) {
            headerWrap.setPadding(insetLeft, insetTop, insetRight, 0);
        }
        if (mainScroll != null) {
            mainScroll.setPadding(
                    hp + insetLeft,
                    SkyTheme.dp(this, 14),
                    hp + insetRight,
                    insetBottom + SkyTheme.dp(this, 24));
        }
    }

    private void rebuildAll() {
        if (mainScroll != null) {
            tabScrollY[activeTab] = mainScroll.getScrollY();
        }
        buildScaffold();
        applySystemBars();
        showActiveTab(false);
    }

    private void switchTab(int tabIndex) {
        if (activeTab == tabIndex) return;
        if (mainScroll != null) {
            tabScrollY[activeTab] = mainScroll.getScrollY();
        }
        stopStarAnimation();
        stopLivePulse();
        if (weatherHeroView != null) weatherHeroView.setActive(false);
        if (solarSystemView != null) solarSystemView.setActive(false);

        activeTab = tabIndex;
        for (int i = 0; i < tabTitleTvs.size(); i++) {
            boolean isActive = (i == activeTab);
            tabTitleTvs.get(i).setTextColor(isActive ? theme.accentSky : theme.textMuted);
            if (i < tabIconViews.size()) {
                tabIconViews.get(i).setTintColor(isActive ? theme.accentSky : theme.textMuted);
            }
            if (i < tabIndicatorViews.size()) {
                GradientDrawable indGd = new GradientDrawable();
                indGd.setColor(isActive ? theme.accentSky : Color.TRANSPARENT);
                float r = SkyTheme.dp(this, 3);
                indGd.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
                tabIndicatorViews.get(i).setBackground(indGd);
            }
        }
        if (activeTab == SkyCatalog.TAB_WEATHER && !repo.hasChosenLocation()
                && !gpsFetching && locationHelper.hasLocationPermission()) {
            triggerAutoLocation(false);
        }
        scrollTabBarToActive(true);
        showActiveTab(true);
        updateBackCallback();
    }

    private void scrollTabBarToActive(boolean smooth) {
        if (tabScroll == null || tabBarRow == null || activeTab >= tabBarRow.getChildCount()) return;
        final View target = tabBarRow.getChildAt(activeTab);
        tabScroll.post(() -> {
            if (isFinishing() || isDestroyed()) return;
            int scrollX = Math.max(0, target.getLeft() - (tabScroll.getWidth() - target.getWidth()) / 2);
            if (smooth) {
                tabScroll.smoothScrollTo(scrollX, 0);
            } else {
                tabScroll.scrollTo(scrollX, 0);
            }
        });
    }

    private void showActiveTab(boolean animate) {
        View view = tabCache[activeTab];
        boolean freshBuild = (view == null);
        if (freshBuild) {
            view = buildTabView(activeTab);
            tabCache[activeTab] = view;
        }
        for (int i = 0; i < tabHost.getChildCount(); i++) {
            tabHost.getChildAt(i).animate().cancel();
        }
        tabHost.removeAllViews();
        tabHost.addView(view);

        if (weatherHeroView != null) {
            weatherHeroView.setActive(isResumed && activeTab == SkyCatalog.TAB_WEATHER);
        }
        if (solarSystemView != null) {
            solarSystemView.setActive(isResumed && activeTab == SkyCatalog.TAB_SOLAR3D);
        }
        if (activeTab == SkyCatalog.TAB_OVERVIEW) {
            updateOverviewLivePositions();
            startLivePulse();
        } else {
            stopLivePulse();
        }

        final int restoreY = tabScrollY[activeTab];
        mainScroll.post(() -> {
            if (!isFinishing() && !isDestroyed()) {
                mainScroll.scrollTo(0, restoreY);
            }
        });

        view.setAlpha(1f);
        view.setTranslationY(0f);
        if (animate || freshBuild) {
            animateCardsEntrance(view);
        } else if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View card = vg.getChildAt(i);
                card.animate().cancel();
                card.setAlpha(1f);
                card.setTranslationY(0f);
                card.setScaleX(1f);
                card.setScaleY(1f);
            }
        }
    }

    private void animateCardsEntrance(View tabRoot) {
        if (!(tabRoot instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) tabRoot;
        int count = vg.getChildCount();
        int maxStagger = Math.min(count, 5);
        float shiftPx = SkyTheme.dp(this, 14);
        for (int i = 0; i < count; i++) {
            View card = vg.getChildAt(i);
            card.animate().cancel();
            if (i < maxStagger) {
                card.setAlpha(0f);
                card.setTranslationY(shiftPx);
                float startScale = (i == 0) ? 0.985f : 0.992f;
                card.setScaleX(startScale);
                card.setScaleY(startScale);
                card.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setStartDelay(i * 42L)
                        .setDuration(230L)
                        .setInterpolator(tabAnimInterp)
                        .start();
            } else {
                card.setAlpha(1f);
                card.setTranslationY(0f);
                card.setScaleX(1f);
                card.setScaleY(1f);
            }
        }
    }

    private void startLivePulse() {
        stopLivePulse();
        if (!isResumed || activeTab != SkyCatalog.TAB_OVERVIEW || skyStatusDot == null) return;
        ObjectAnimator sx = ObjectAnimator.ofFloat(skyStatusDot, View.SCALE_X, 1f, 1.38f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(skyStatusDot, View.SCALE_Y, 1f, 1.38f);
        ObjectAnimator al = ObjectAnimator.ofFloat(skyStatusDot, View.ALPHA, 1f, 0.45f);
        sx.setRepeatCount(ValueAnimator.INFINITE);
        sx.setRepeatMode(ValueAnimator.REVERSE);
        sy.setRepeatCount(ValueAnimator.INFINITE);
        sy.setRepeatMode(ValueAnimator.REVERSE);
        al.setRepeatCount(ValueAnimator.INFINITE);
        al.setRepeatMode(ValueAnimator.REVERSE);
        livePulseAnim = new AnimatorSet();
        livePulseAnim.playTogether(sx, sy, al);
        livePulseAnim.setDuration(1100L);
        livePulseAnim.setInterpolator(tabAnimInterp);
        livePulseAnim.start();
    }

    private void stopLivePulse() {
        if (livePulseAnim != null) {
            livePulseAnim.cancel();
            livePulseAnim = null;
        }
        if (skyStatusDot != null) {
            skyStatusDot.setScaleX(1f);
            skyStatusDot.setScaleY(1f);
            skyStatusDot.setAlpha(1f);
        }
    }

    private View buildTabView(int tabIndex) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        switch (tabIndex) {
            case SkyCatalog.TAB_WEATHER: buildWeatherTab(container); break;
            case SkyCatalog.TAB_STARMAP: buildStarMapTab(container); break;
            case SkyCatalog.TAB_SOLAR3D: buildSolar3DTab(container); break;
            case SkyCatalog.TAB_SPACE_TOOLS: buildSpaceToolsTab(container); break;
            case SkyCatalog.TAB_CATALOG: buildCatalogTab(container); break;
            case SkyCatalog.TAB_ASTROLOGY: buildAstrologyTab(container); break;
            case SkyCatalog.TAB_OVERVIEW:
            default: buildOverviewTab(container); break;
        }
        return container;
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
                if (isFinishing() || isDestroyed()) return;
                weatherData = w;
                aqiData = aq;
                issData = iss;
                if (kp >= 0.0) liveNoaaKp = kp;
                updateHeaderTelemetry();
                tabCache[SkyCatalog.TAB_WEATHER] = null;
                tabCache[SkyCatalog.TAB_SPACE_TOOLS] = null;
                if (activeTab == SkyCatalog.TAB_WEATHER || activeTab == SkyCatalog.TAB_SPACE_TOOLS) {
                    showActiveTab(false);
                }
            });
        });
    }

    private FrameLayout topBarVectorButton(Icon icon, String contentDesc) {
        FrameLayout btn = new FrameLayout(this);
        int size = SkyTheme.dp(this, 48);
        btn.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        btn.setBackground(theme.circleRipple(this, Color.TRANSPARENT));
        btn.setContentDescription(contentDesc);
        btn.setClickable(true);
        btn.setFocusable(true);
        SkyIconView iv = new SkyIconView(this, theme, icon, theme.textSecondary, false);
        int ivSize = SkyTheme.dp(this, 22);
        btn.addView(iv, new FrameLayout.LayoutParams(ivSize, ivSize, Gravity.CENTER));
        return btn;
    }

    private void updateHeaderTelemetry() {
        long utcMs = getObserverUtcMs();
        String localStr = AstronomyMath.fmtLocalDateTime(utcMs, activeLocation.tzHours, activeLocation.tzName);
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        HorizonPos sunPos = AstronomyMath.equatorialToHorizontal(
                SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
        String skyState = sunPos.altDeg > 0 ? "Daytime" : sunPos.altDeg > -18 ? "Twilight" : "Night";
        int dotColor = sunPos.altDeg > 0 ? theme.accentAmber : sunPos.altDeg > -18 ? theme.accentSky : theme.accentIndigo;

        String appBarSub = shortLocName(activeLocation.name) + " · " + skyState
                + " · " + AstronomyMath.fmtTemp(weatherData.tempC, useFahrenheit)
                + (gpsFetching ? " · GPS…" : "");
        if (topBarSubtitleTv != null && !appBarSub.equals(lastTopBarSubtitleStr)) {
            lastTopBarSubtitleStr = appBarSub;
            topBarSubtitleTv.setText(appBarSub);
        }

        if (telemetryTopLine == null) return;
        if (skyStatusDot != null) {
            skyStatusDot.setBackground(theme.pillDrawable(this, dotColor, 0));
        }

        String lst = AstronomyMath.fmtLST(AstronomyMath.getLSTDeg(utcMs, activeLocation.lon));
        String topStr = skyState + " · " + localStr;
        if (!topStr.equals(lastTopLineStr)) {
            lastTopLineStr = topStr;
            telemetryTopLine.setText(topStr);
        }
        if (heroWeatherTempTv != null) {
            String tStr = AstronomyMath.fmtTemp(weatherData.tempC, useFahrenheit);
            if (!tStr.contentEquals(heroWeatherTempTv.getText())) heroWeatherTempTv.setText(tStr);
        }
        if (heroWeatherMetaTv != null) {
            String mStr = AstronomyMath.wmoLabel(weatherData.weatherCode)
                    + " · Clouds " + weatherData.cloudCoverPct + "%";
            if (!mStr.contentEquals(heroWeatherMetaTv.getText())) heroWeatherMetaTv.setText(mStr);
        }
        if (heroSkyIndexBadgeTv != null) {
            int score = AstronomyMath.computeStargazingScore(
                    weatherData.cloudCoverPct, weatherData.humidityPct, aqiData.aod, 0.24);
            String sStr = "Sky Index " + score + "/100";
            if (!sStr.contentEquals(heroSkyIndexBadgeTv.getText())) heroSkyIndexBadgeTv.setText(sStr);
        }
        if (heroSunAltTv != null) {
            String saStr = String.format(Locale.US, "Sun %.1f° · %s", sunPos.altDeg, sunPos.compass);
            if (!saStr.contentEquals(heroSunAltTv.getText())) heroSunAltTv.setText(saStr);
        }
        if (heroLstTv != null) {
            String lstStr = "LST " + lst;
            if (!lstStr.contentEquals(heroLstTv.getText())) heroLstTv.setText(lstStr);
        }
        if (heroSunriseTv != null && !st.sunrise.contentEquals(heroSunriseTv.getText())) {
            heroSunriseTv.setText(st.sunrise);
        }
        if (heroNoonTv != null && !st.transit.contentEquals(heroNoonTv.getText())) {
            heroNoonTv.setText(st.transit);
        }
        if (heroSunsetTv != null && !st.sunset.contentEquals(heroSunsetTv.getText())) {
            heroSunsetTv.setText(st.sunset);
        }
        if (heroAqiTv != null) {
            String aqStr = String.valueOf(aqiData.usAqi);
            if (!aqStr.contentEquals(heroAqiTv.getText())) heroAqiTv.setText(aqStr);
        }
    }

    private void updateOverviewLivePositions() {
        long utcMs = getObserverUtcMs();
        if (sunLiveAltAzTv != null) {
            HorizonPos sunHz = AstronomyMath.equatorialToHorizontal(
                    SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            sunLiveAltAzTv.setText(String.format(Locale.US, "Alt %.1f° · Az %.0f° (%s)", sunHz.altDeg, sunHz.azDeg, sunHz.compass));
        }
        if (moonLiveAltAzTv != null) {
            HorizonPos moonHz = AstronomyMath.equatorialToHorizontal(
                    SkyCatalog.MOON.raDeg, SkyCatalog.MOON.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            moonLiveAltAzTv.setText(String.format(Locale.US, "Alt %.1f° · Az %.0f° (%s)", moonHz.altDeg, moonHz.azDeg, moonHz.compass));
        }
        for (int i = 0; i < Math.min(planetAltTvs.size(), SkyCatalog.PLANETS.size()); i++) {
            CelestialObject p = SkyCatalog.PLANETS.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    p.raDeg, p.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            TextView tv = planetAltTvs.get(i);
            tv.setText(String.format(Locale.US, "%.1f° %s", hz.altDeg, hz.compass));
            tv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
        }
    }

    // ==================== TAB 1: OVERVIEW ====================
    private void buildOverviewTab(LinearLayout container) {
        long utcMs = getObserverUtcMs();
        Typeface medTf = Typeface.create("sans-serif-medium", Typeface.NORMAL);

        // M3 Expressive Highlighted Observatory Hero Card
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setBackground(theme.heroHighlightDrawable(this));
        int hp = SkyTheme.dp(this, SkyTheme.SPACE_XL);
        heroCard.setPadding(hp, hp, hp, hp);
        LinearLayout.LayoutParams hclpHero = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hclpHero.bottomMargin = SkyTheme.dp(this, SkyTheme.CARD_MARGIN_BOTTOM_DP);
        heroCard.setLayoutParams(hclpHero);

        // Hero Header Row: Location Pin + Active Location + Live Sky Pill
        LinearLayout heroTop = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        heroTop.setPadding(0, 0, 0, SkyTheme.dp(this, 12));
        heroTop.setOnClickListener(v -> dialogs.showLocationPicker());

        SkyIconView pinBadge = SkyViewHelpers.iconBadge(this, theme, Icon.LOCATION_PIN, theme.accentSky, 34);
        LinearLayout.LayoutParams pblp = (LinearLayout.LayoutParams) pinBadge.getLayoutParams();
        pblp.rightMargin = SkyTheme.dp(this, 10);
        pinBadge.setLayoutParams(pblp);
        heroTop.addView(pinBadge);

        LinearLayout heroLocCol = new LinearLayout(this);
        heroLocCol.setOrientation(LinearLayout.VERTICAL);
        heroLocCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView heroLocTitle = new TextView(this);
        heroLocTitle.setText(activeLocation.name);
        heroLocTitle.setTextColor(theme.textPrimary);
        heroLocTitle.setTextSize(15.5f);
        heroLocTitle.setTypeface(medTf);
        heroLocTitle.setMaxLines(1);
        heroLocTitle.setEllipsize(TextUtils.TruncateAt.END);
        heroLocCol.addView(heroLocTitle);

        LinearLayout liveRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        liveRow.setPadding(0, SkyTheme.dp(this, 2), 0, 0);
        skyStatusDot = new View(this);
        int dotSz = SkyTheme.dp(this, 7);
        skyStatusDot.setBackground(theme.pillDrawable(this, theme.accentIndigo, 0));
        LinearLayout.LayoutParams skyDotLp = new LinearLayout.LayoutParams(dotSz, dotSz);
        skyDotLp.rightMargin = SkyTheme.dp(this, 6);
        skyStatusDot.setLayoutParams(skyDotLp);
        liveRow.addView(skyStatusDot);

        telemetryTopLine = new TextView(this);
        telemetryTopLine.setTextColor(theme.textMuted);
        telemetryTopLine.setTextSize(12f);
        telemetryTopLine.setMaxLines(1);
        telemetryTopLine.setEllipsize(TextUtils.TruncateAt.END);
        SkyViewHelpers.applyTabularNumerals(telemetryTopLine);
        liveRow.addView(telemetryTopLine);
        heroLocCol.addView(liveRow);
        heroTop.addView(heroLocCol);

        TextView liveChip = SkyViewHelpers.badge(this, theme, "LIVE", theme.accentEmerald,
                (0x26 << 24) | (theme.accentEmerald & 0x00FFFFFF));
        heroTop.addView(liveChip);
        heroCard.addView(heroTop);

        // Hero Highlighted Dual Telemetry Modules (Weather + Live Sky Clock)
        LinearLayout weatherHeroTile = new LinearLayout(this);
        weatherHeroTile.setOrientation(LinearLayout.VERTICAL);
        weatherHeroTile.setBackground(theme.interactiveInnerDrawable(this));
        int tp = SkyTheme.dp(this, 13);
        weatherHeroTile.setPadding(tp, tp, tp, tp);
        weatherHeroTile.setOnClickListener(v -> switchTab(SkyCatalog.TAB_WEATHER));

        LinearLayout wTileHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        wTileHead.addView(SkyViewHelpers.iconBadge(this, theme, Icon.TAB_WEATHER, theme.accentSky, 30));
        TextView wTileLbl = new TextView(this);
        wTileLbl.setText("Live Weather");
        SkyViewHelpers.styleMicroLabel(wTileLbl, theme);
        wTileLbl.setPadding(SkyTheme.dp(this, 8), 0, 0, 0);
        wTileHead.addView(wTileLbl);
        weatherHeroTile.addView(wTileHead);

        heroWeatherTempTv = new TextView(this);
        heroWeatherTempTv.setText(AstronomyMath.fmtTemp(weatherData.tempC, useFahrenheit));
        heroWeatherTempTv.setTextColor(theme.textPrimary);
        heroWeatherTempTv.setTextSize(28f);
        heroWeatherTempTv.setTypeface(medTf);
        heroWeatherTempTv.setIncludeFontPadding(false);
        SkyViewHelpers.applyTabularNumerals(heroWeatherTempTv);
        heroWeatherTempTv.setPadding(0, SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 4));
        weatherHeroTile.addView(heroWeatherTempTv);

        heroWeatherMetaTv = new TextView(this);
        heroWeatherMetaTv.setTextColor(theme.textMuted);
        heroWeatherMetaTv.setTextSize(11.5f);
        heroWeatherMetaTv.setMaxLines(1);
        heroWeatherMetaTv.setEllipsize(TextUtils.TruncateAt.END);
        weatherHeroTile.addView(heroWeatherMetaTv);

        heroSkyIndexBadgeTv = SkyViewHelpers.badge(this, theme, "Sky Index --",
                theme.onPrimaryContainer, theme.primaryContainer);
        LinearLayout.LayoutParams sibLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sibLp.topMargin = SkyTheme.dp(this, 8);
        heroSkyIndexBadgeTv.setLayoutParams(sibLp);
        weatherHeroTile.addView(heroSkyIndexBadgeTv);

        LinearLayout skyHeroTile = new LinearLayout(this);
        skyHeroTile.setOrientation(LinearLayout.VERTICAL);
        skyHeroTile.setBackground(theme.interactiveInnerDrawable(this));
        skyHeroTile.setPadding(tp, tp, tp, tp);
        skyHeroTile.setOnClickListener(v -> switchTab(SkyCatalog.TAB_STARMAP));

        LinearLayout sTileHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        sTileHead.addView(SkyViewHelpers.iconBadge(this, theme, Icon.TELEMETRY_CLOCK, theme.accentAmber, 30));
        TextView sTileLbl = new TextView(this);
        sTileLbl.setText("Observatory Sky");
        SkyViewHelpers.styleMicroLabel(sTileLbl, theme);
        sTileLbl.setPadding(SkyTheme.dp(this, 8), 0, 0, 0);
        sTileHead.addView(sTileLbl);
        skyHeroTile.addView(sTileHead);

        heroSunAltTv = new TextView(this);
        heroSunAltTv.setTextColor(theme.textPrimary);
        heroSunAltTv.setTextSize(17f);
        heroSunAltTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(heroSunAltTv);
        heroSunAltTv.setPadding(0, SkyTheme.dp(this, 10), 0, SkyTheme.dp(this, 4));
        skyHeroTile.addView(heroSunAltTv);

        heroLstTv = new TextView(this);
        heroLstTv.setTextColor(theme.accentSky);
        heroLstTv.setTextSize(13f);
        heroLstTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(heroLstTv);
        skyHeroTile.addView(heroLstTv);

        TextView moonQuickTv = SkyViewHelpers.badge(this, theme, "Moon 24% · Crescent",
                theme.accentPurple, (0x24 << 24) | (theme.accentPurple & 0x00FFFFFF));
        LinearLayout.LayoutParams mqlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mqlp.topMargin = SkyTheme.dp(this, 8);
        moonQuickTv.setLayoutParams(mqlp);
        skyHeroTile.addView(moonQuickTv);

        heroCard.addView(SkyViewHelpers.twoColRow(this, weatherHeroTile, skyHeroTile, 10));

        // Hero Bottom 4-Icon Daylight & AQI Mini Strip
        heroSunriseTv = new TextView(this);
        heroNoonTv = new TextView(this);
        heroSunsetTv = new TextView(this);
        heroAqiTv = new TextView(this);
        heroCard.addView(SkyViewHelpers.createCardRow(this, 6, 0,
                miniHeroPill(Icon.SUN, theme.accentAmber, "Sunrise", heroSunriseTv),
                miniHeroPill(Icon.RADIATION, theme.accentSky, "Noon", heroNoonTv),
                miniHeroPill(Icon.MOON, theme.accentIndigo, "Sunset", heroSunsetTv),
                miniHeroPill(Icon.AIR_QUALITY, theme.accentEmerald, "US AQI", heroAqiTv)));

        container.addView(heroCard);

        lastTopLineStr = "";
        updateHeaderTelemetry();

        // Highlights with vibrant icon badges on EVERY item
        LinearLayout hiCard = theme.createCard(this);
        hiCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TAB_OVERVIEW, theme.accentAmber,
                "Live Sky, Space & Astrology Highlights",
                "Tap any highlight card to open its module.", null));
        hiCard.addView(theme.divider(this));
        for (int i = 0; i < SkyCatalog.HIGHLIGHTS.size(); i += 2) {
            HighlightItem a = SkyCatalog.HIGHLIGHTS.get(i);
            HighlightItem b = (i + 1 < SkyCatalog.HIGHLIGHTS.size()) ? SkyCatalog.HIGHLIGHTS.get(i + 1) : null;
            int mb = (i + 2 < SkyCatalog.HIGHLIGHTS.size()) ? SkyTheme.SPACE_SM : 0;
            hiCard.addView(SkyViewHelpers.twoColRow(this,
                    highlightTile(a, i), b != null ? highlightTile(b, i + 1) : null, mb));
        }
        container.addView(hiCard);

        // Sun & Moon Cards
        container.addView(sunMoonCard(SkyCatalog.SUN, true, utcMs));
        container.addView(sunMoonCard(SkyCatalog.MOON, false, utcMs));

        // Planets Table with custom 3D vector Planet Logos
        LinearLayout pCard = theme.createCard(this);
        pCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.PLANET_SATURN, theme.accentAmber,
                "The Planets (Astronomy & Zodiac)",
                "Live Alt/Az from " + activeLocation.name + " · Tap any planet for details.", null));
        pCard.addView(theme.divider(this));

        planetAltTvs.clear();
        List<CelestialObject> planets = SkyCatalog.PLANETS;
        for (int i = 0; i < planets.size(); i++) {
            CelestialObject p = planets.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    p.raDeg, p.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.interactiveInnerDrawable(this));
            int px = SkyTheme.dp(this, 12);
            int py = SkyTheme.dp(this, 10);
            row.setPadding(px, py, px, py);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = (i < planets.size() - 1) ? SkyTheme.dp(this, 8) : 0;
            row.setLayoutParams(rlp);

            SkyIconView pLogo = SkyViewHelpers.iconBadge(this, theme,
                    SkyViewHelpers.planetIconFor(p.name), p.color, 40);
            LinearLayout.LayoutParams dlp = (LinearLayout.LayoutParams) pLogo.getLayoutParams();
            dlp.rightMargin = SkyTheme.dp(this, 12);
            pLogo.setLayoutParams(dlp);
            row.addView(pLogo);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nameTv = new TextView(this);
            nameTv.setText(p.name + " · " + p.constellation);
            nameTv.setTextColor(theme.textPrimary);
            nameTv.setTextSize(14f);
            nameTv.setTypeface(medTf);
            nameTv.setMaxLines(1);
            nameTv.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(nameTv);

            TextView metaTv = new TextView(this);
            metaTv.setText(String.format(Locale.US, "Mag %.2f · %.1f″ · %s", p.mag, p.diameterArcsec, p.tropSign));
            metaTv.setTextColor(p.retrograde ? theme.accentRose : theme.accentPurple);
            metaTv.setTextSize(11.5f);
            metaTv.setMaxLines(1);
            metaTv.setEllipsize(TextUtils.TruncateAt.END);
            SkyViewHelpers.applyTabularNumerals(metaTv);
            left.addView(metaTv);
            row.addView(left);

            TextView altTv = new TextView(this);
            altTv.setText(String.format(Locale.US, "%.1f° %s", hz.altDeg, hz.compass));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTextSize(12.5f);
            altTv.setTypeface(medTf);
            SkyViewHelpers.applyTabularNumerals(altTv);
            altTv.setPadding(SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 8), 0);
            planetAltTvs.add(altTv);
            row.addView(altTv);

            Button skyBtn = SkyViewHelpers.chipButton(this, theme, "Sky", false, 48);
            skyBtn.setOnClickListener(v -> onLocateOnStarMap(p.name));
            row.addView(skyBtn);

            row.setOnClickListener(v -> dialogs.showObjectDetail(p));
            pCard.addView(row);
        }
        container.addView(pCard);

        // Apparent Sizes
        LinearLayout sizeCard = theme.createCard(this);
        sizeCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TAB_SOLAR3D, theme.accentSky,
                "Apparent Sizes of the Planets",
                "Proportional angular diameters in arcseconds (″).", null));
        ApparentSizesView sizesView = new ApparentSizesView(this, theme);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 156));
        slp.topMargin = SkyTheme.dp(this, 10);
        sizesView.setLayoutParams(slp);
        sizesView.setBackground(theme.innerDrawable(this));
        sizeCard.addView(sizesView);
        sizeCard.addView(theme.divider(this));
        sizeCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.PLANET_JUPITER, theme.accentAmber, "Largest", "Jupiter 38.6″", null),
                SkyViewHelpers.metricTile(this, theme, Icon.PLANET_NEPTUNE, theme.accentSky, "Smallest", "Neptune 2.3″", null), 0));
        container.addView(sizeCard);

        // Jupiter Moons + Slider + Galilean Phenomena
        LinearLayout jupCard = theme.createCard(this);
        TextView jOffsetTv = new TextView(this);
        jOffsetTv.setText(String.format(Locale.US, "%+.1fh", jupiterOffsetHours));
        jOffsetTv.setTextColor(theme.accentSky);
        jOffsetTv.setTextSize(13f);
        jOffsetTv.setTypeface(medTf);
        SkyViewHelpers.applyTabularNumerals(jOffsetTv);
        jupCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.PLANET_JUPITER, theme.accentAmber,
                "The Moons of Jupiter",
                "Io, Europa, Ganymede & Callisto (±48h scrubber)", jOffsetTv));

        JupiterMoonsView jupView = new JupiterMoonsView(this, theme);
        jupView.setOffsetHours(jupiterOffsetHours);
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 118));
        jlp.topMargin = SkyTheme.dp(this, 10);
        jupView.setLayoutParams(jlp);
        jupView.setBackground(theme.innerDrawable(this));
        jupCard.addView(jupView);

        SaturnMoonsView satView = new SaturnMoonsView(this, theme);
        satView.setOffsetHours(jupiterOffsetHours);

        LinearLayout sliderRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = SkyTheme.dp(this, 8);
        sliderRow.setLayoutParams(srlp);

        Button nowBtn = SkyViewHelpers.chipButton(this, theme, "Now", false, 48);
        SeekBar jSeek = new SeekBar(this);
        jSeek.setMax(192);
        jSeek.setProgress(Math.round((jupiterOffsetHours + 48f) * 2f));
        jSeek.setMinimumHeight(SkyTheme.dp(this, 48));
        jSeek.getProgressDrawable().setTint(theme.accentSky);
        jSeek.getThumb().setTint(theme.accentSky);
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
        jupCard.addView(theme.microLabel(this, "Upcoming Galilean Phenomena (Local Time)"));
        for (int i = 0; i < SkyCatalog.JUPITER_EVENTS.size(); i++) {
            JupiterEvent ev = SkyCatalog.JUPITER_EVENTS.get(i);
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, activeLocation.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, activeLocation.tzHours);
            LinearLayout kv = SkyViewHelpers.kvRow(this, theme,
                    dStr + " " + tStr + " · " + ev.satellite, ev.event, theme.textPrimary);
            if (i == 0) addTopMargin(kv, 6);
            jupCard.addView(kv);
        }
        container.addView(jupCard);

        // Saturn Rings & Moons
        LinearLayout satCard = theme.createCard(this);
        Button flySaturn = SkyViewHelpers.tonalButton(this, theme, "3D View");
        flySaturn.setOnClickListener(v -> onFocusIn3D("Saturn"));
        satCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.PLANET_SATURN, theme.accentAmber,
                "The Moons & Rings of Saturn",
                "Titan, Rhea, Dione, Tethys & Enceladus", flySaturn));
        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 168));
        salp.topMargin = SkyTheme.dp(this, 10);
        satView.setLayoutParams(salp);
        satView.setBackground(theme.innerDrawable(this));
        satCard.addView(satView);
        satCard.addView(theme.divider(this));
        satCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.PLANET_SATURN, theme.accentAmber, "Apparent Ø", "18.0″ (Globe)", "Mag 0.62 · ♈ 07°59′ ℞"),
                SkyViewHelpers.metricTile(this, theme, Icon.TARGET_SKY, theme.accentSky, "Coordinates", "00h 33m 21s", "+00° 47′ 45″ · Cetus"), 0));
        container.addView(satCard);
    }

    private LinearLayout miniHeroPill(Icon icon, int color, String label, TextView valTv) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(theme.innerDrawable(this));
        int p = SkyTheme.dp(this, 8);
        box.setPadding(p, SkyTheme.dp(this, 9), p, SkyTheme.dp(this, 9));

        SkyIconView iv = new SkyIconView(this, theme, icon, color, false);
        int sz = SkyTheme.dp(this, 18);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
        ilp.bottomMargin = SkyTheme.dp(this, 4);
        box.addView(iv, ilp);

        TextView kTv = new TextView(this);
        kTv.setText(label);
        kTv.setTextColor(theme.textMuted);
        kTv.setTextSize(10.5f);
        kTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        kTv.setMaxLines(1);
        box.addView(kTv);

        valTv.setTextColor(theme.textPrimary);
        valTv.setTextSize(12.5f);
        valTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valTv.setMaxLines(1);
        SkyViewHelpers.applyTabularNumerals(valTv);
        valTv.setPadding(0, SkyTheme.dp(this, 2), 0, 0);
        box.addView(valTv);
        return box;
    }

    private LinearLayout highlightTile(HighlightItem h, int idx) {
        Icon[] hiIcons = {Icon.PLANET_JUPITER, Icon.MOON, Icon.METEOR, Icon.AURORA, Icon.PROBE, Icon.HOROSCOPE};
        int[] hiCols = {theme.accentAmber, theme.accentIndigo, theme.accentPink, theme.accentEmerald, theme.accentSky, theme.accentPurple};
        Icon icon = hiIcons[idx % hiIcons.length];
        int col = hiCols[idx % hiCols.length];

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(theme.interactiveInnerDrawable(this));
        int p = SkyTheme.dp(this, 12);
        box.setPadding(p, p, p, p);

        LinearLayout head = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        head.addView(SkyViewHelpers.iconBadge(this, theme, icon, col, 34));
        TextView tag = SkyViewHelpers.badge(this, theme, h.tag, col, (0x24 << 24) | (col & 0x00FFFFFF));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = SkyTheme.dp(this, 8);
        tag.setLayoutParams(tlp);
        head.addView(tag);
        box.addView(head);

        TextView tTv = new TextView(this);
        tTv.setText(h.title);
        tTv.setTextColor(theme.textPrimary);
        tTv.setTextSize(13.5f);
        tTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tTv.setPadding(0, SkyTheme.dp(this, 8), 0, SkyTheme.dp(this, 3));
        box.addView(tTv);

        TextView dTv = new TextView(this);
        dTv.setText(h.detail);
        dTv.setTextColor(theme.textMuted);
        dTv.setTextSize(11.5f);
        dTv.setLineSpacing(0f, 1.25f);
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
        title.setIncludeFontPadding(false);
        info.addView(title);

        TextView sub = new TextView(this);
        sub.setText(String.format(Locale.US, "Mag %.2f · Ø %.1f″ · %s",
                body.mag, body.diameterArcsec, body.constellation));
        sub.setTextColor(theme.textMuted);
        sub.setTextSize(11.5f);
        SkyViewHelpers.applyTabularNumerals(sub);
        sub.setPadding(0, SkyTheme.dp(this, 3), 0, SkyTheme.dp(this, 3));
        info.addView(sub);

        TextView altAz = new TextView(this);
        altAz.setText(String.format(Locale.US, "Alt %.1f° · Az %.0f° (%s)", hz.altDeg, hz.azDeg, hz.compass));
        altAz.setTextColor(theme.accentSky);
        altAz.setTextSize(12f);
        altAz.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        SkyViewHelpers.applyTabularNumerals(altAz);
        if (isSun) sunLiveAltAzTv = altAz;
        else moonLiveAltAzTv = altAz;
        info.addView(altAz);
        top.addView(info);

        Button det = SkyViewHelpers.chipButton(this, theme, "Details", false, 36);
        addLeftMargin(det, 8);
        det.setOnClickListener(v -> dialogs.showObjectDetail(body));
        top.addView(det);
        card.addView(top);

        card.addView(theme.divider(this));
        card.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.TARGET_SKY, theme.accentSky, "R.A. / Decl.", body.raStr, body.decStr),
                SkyViewHelpers.metricTile(this, theme, isSun ? Icon.SUN : Icon.MOON,
                        isSun ? theme.accentAmber : theme.accentIndigo,
                        isSun ? "Zodiac" : "Age & Tithi",
                        body.tropSign, isSun ? "IAU: Ophiuchus · 125 sfu" : "24.37d · Krishna Dashami"),
                0));
        return card;
    }

    // ==================== TAB 2: WEATHER & AQI ====================
    private void buildWeatherTab(LinearLayout container) {
        WeatherData w = weatherData;
        AirQualityData aq = aqiData;

        // Automatic Location Prompt / Status Card when device GPS is not active or denied
        if (!repo.hasChosenLocation() || gpsFetching || (gpsStatusMessage != null && !gpsStatusMessage.isEmpty())) {
            LinearLayout locBanner = theme.createCard(this);
            boolean hasPerm = locationHelper.hasLocationPermission();
            TextView locHead = theme.titleText(this, gpsFetching ? "Detecting Your Location…"
                    : hasPerm ? "Location Telemetry" : "Auto-Location Disabled");
            locBanner.addView(locHead);

            String bannerMsg = gpsFetching
                    ? "Acquiring device GPS coordinates to load local forecast, cloud cover & AQI…"
                    : (gpsStatusMessage != null && !gpsStatusMessage.isEmpty())
                    ? gpsStatusMessage + " · Currently showing " + activeLocation.name + "."
                    : "Grant location access or choose a city to load hyper-local weather & AQI automatically.";
            TextView locSub = theme.subtitleText(this, bannerMsg);
            locSub.setPadding(0, SkyTheme.dp(this, 6), 0, SkyTheme.dp(this, 12));
            locBanner.addView(locSub);

            if (!gpsFetching) {
                Button allowBtn = SkyViewHelpers.filledButton(this, theme, hasPerm ? "Detect GPS" : "Enable GPS");
                allowBtn.setOnClickListener(v -> onRequestGpsLocation());
                Button pickBtn = SkyViewHelpers.tonalButton(this, theme, "Pick City");
                pickBtn.setOnClickListener(v -> dialogs.showLocationPicker());
                locBanner.addView(SkyViewHelpers.twoColRow(this, allowBtn, pickBtn, 0));
            }
            container.addView(locBanner);
        }

        // Animated M3 Expressive SkyIndex Hero Card (24dp corner radius)
        FrameLayout heroFrame = new FrameLayout(this);
        heroFrame.setBackground(theme.heroCardDrawable(this));
        heroFrame.setClipToOutline(true);
        LinearLayout.LayoutParams hflp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hflp.bottomMargin = SkyTheme.dp(this, SkyTheme.CARD_MARGIN_BOTTOM_DP);
        heroFrame.setLayoutParams(hflp);

        weatherHeroView = new AnimatedWeatherHeroView(this, theme);
        weatherHeroView.setCondition(w.isDay, w.weatherCode);
        weatherHeroView.setActive(isResumed && activeTab == SkyCatalog.TAB_WEATHER);
        heroFrame.addView(weatherHeroView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout heroOverlay = new LinearLayout(this);
        heroOverlay.setOrientation(LinearLayout.VERTICAL);
        int hp = SkyTheme.dp(this, SkyTheme.SPACE_XL);
        heroOverlay.setPadding(hp, hp, hp, hp);

        LinearLayout badgeRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        badgeRow.addView(SkyViewHelpers.badge(this, theme, "SKYINDEX LIVE", theme.onPrimaryContainer, theme.primaryContainer));
        TextView srcTv = new TextView(this);
        srcTv.setText("  " + (w.fallback ? "Offline / Cached" : "Open-Meteo") + " · " + w.modelLabel);
        srcTv.setTextColor(theme.textSecondary);
        srcTv.setTextSize(12f);
        srcTv.setMaxLines(1);
        srcTv.setEllipsize(TextUtils.TruncateAt.END);
        srcTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        badgeRow.addView(srcTv);

        Button gpsPill = SkyViewHelpers.tonalButton(this, theme, gpsFetching ? "GPS…" : "⌖ GPS");
        gpsPill.setTextSize(12f);
        gpsPill.setPadding(SkyTheme.dp(this, 12), SkyTheme.dp(this, 6), SkyTheme.dp(this, 12), SkyTheme.dp(this, 6));
        gpsPill.setOnClickListener(v -> onRequestGpsLocation());
        badgeRow.addView(gpsPill);
        heroOverlay.addView(badgeRow);

        LinearLayout tempRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(this, 14);
        tempRow.setLayoutParams(trlp);

        TextView heroTempTv = new TextView(this);
        heroTempTv.setText(AstronomyMath.fmtTemp(w.tempC, useFahrenheit));
        SkyViewHelpers.styleHeroValue(heroTempTv, theme);
        tempRow.addView(heroTempTv);

        LinearLayout condCol = new LinearLayout(this);
        condCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cclp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cclp.leftMargin = SkyTheme.dp(this, 16);
        condCol.setLayoutParams(cclp);

        TextView condTv = new TextView(this);
        condTv.setText(AstronomyMath.wmoSymbol(w.weatherCode) + "  " + AstronomyMath.wmoLabel(w.weatherCode));
        condTv.setTextColor(theme.accentSky);
        condTv.setTextSize(16f);
        condTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        condCol.addView(condTv);

        double hi = w.daily.isEmpty() ? w.tempC + 3 : w.daily.get(0).tempMaxC;
        double lo = w.daily.isEmpty() ? w.tempC - 3 : w.daily.get(0).tempMinC;
        TextView subTv = new TextView(this);
        subTv.setText(String.format(Locale.US, "Feels %s · H %s / L %s\n%s",
                AstronomyMath.fmtTemp(w.apparentTempC, useFahrenheit),
                AstronomyMath.fmtTemp(hi, useFahrenheit),
                AstronomyMath.fmtTemp(lo, useFahrenheit),
                activeLocation.name));
        subTv.setTextColor(theme.textSecondary);
        subTv.setTextSize(12.5f);
        subTv.setLineSpacing(0f, 1.3f);
        SkyViewHelpers.applyTabularNumerals(subTv);
        subTv.setPadding(0, SkyTheme.dp(this, 4), 0, 0);
        subTv.setOnClickListener(v -> dialogs.showLocationPicker());
        condCol.addView(subTv);
        tempRow.addView(condCol);
        heroOverlay.addView(tempRow);

        // Stargazing Sky Index Tile
        int skyScore = AstronomyMath.computeStargazingScore(w.cloudCoverPct, w.humidityPct, aq.aod, 0.24);
        String sgNote = skyScore >= 75 ? "Prime clarity for deep-sky & planetary observing."
                : skyScore >= 45 ? "Fair seeing; best suited for Moon & bright planets."
                : "High clouds or haze reducing telescope transparency.";
        int sgColor = skyScore >= 75 ? theme.accentEmerald : skyScore >= 45 ? theme.accentAmber : theme.accentRose;
        LinearLayout sgBox = SkyViewHelpers.metricTile(this, theme,
                "Stargazing Sky Index", skyScore + " / 100", sgNote, sgColor);
        LinearLayout.LayoutParams sglp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sglp.topMargin = SkyTheme.dp(this, 14);
        sglp.bottomMargin = SkyTheme.dp(this, 12);
        sgBox.setLayoutParams(sglp);
        heroOverlay.addView(sgBox);

        // Model Selector + Refresh M3 Tonal Pill
        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        Spinner modelSpin = new Spinner(this);
        String[] modelNames = new String[WeatherModel.values().length];
        for (int i = 0; i < WeatherModel.values().length; i++) modelNames[i] = WeatherModel.values()[i].label;
        modelSpin.setAdapter(themedSpinnerAdapter(modelNames));
        modelSpin.setSelection(weatherModel.ordinal(), false);
        modelSpin.setBackground(theme.innerDrawable(this));
        modelSpin.setMinimumHeight(SkyTheme.dp(this, 48));
        modelSpin.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        modelSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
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

        Button refreshBtn = SkyViewHelpers.tonalButton(this, theme, "↻ Refresh");
        addLeftMargin(refreshBtn, 10);
        refreshBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Refreshing live weather & AQI…", Toast.LENGTH_SHORT).show();
            refreshAllLiveFeeds();
        });
        ctrlRow.addView(refreshBtn);
        heroOverlay.addView(ctrlRow);

        heroFrame.addView(heroOverlay);
        container.addView(heroFrame);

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
            advTv.setTypeface(Typeface.DEFAULT_BOLD);
            advCard.addView(advTv);
            container.addView(advCard);
        }

        // 8 SkyIndex Detail Metric Tiles
        double visKm = w.hourly.isEmpty() ? 14.0 : w.hourly.get(0).visibilityM / 1000.0;
        double uvNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).uvIndex;
        double uvMax = w.daily.isEmpty() ? 5.0 : w.daily.get(0).uvMax;
        double radNow = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).radiationWm2;
        double rainProb = w.hourly.isEmpty() ? 0.0 : w.hourly.get(0).precipProb;

        LinearLayout detCard = theme.createCard(this);
        detCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TAB_WEATHER, theme.accentSky,
                "Atmospheric Telemetry", "Live local meteorological readings.", null));
        detCard.addView(theme.divider(this));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.HUMIDITY, theme.accentSky, "Humidity", w.humidityPct + "%",
                        "Dew point " + AstronomyMath.fmtTemp(w.dewPointC, useFahrenheit)),
                SkyViewHelpers.metricTile(this, theme, Icon.WIND, theme.accentEmerald, "Wind", Math.round(w.windSpeedKmh) + " km/h",
                        AstronomyMath.compassDir(w.windDirDeg) + " · Gusts " + Math.round(w.windGustsKmh)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.CLOUD, theme.accentIndigo, "Cloud Cover", w.cloudCoverPct + "%",
                        w.cloudCoverPct < 25 ? "Clear Astronomical Sky" : "Partly Obscured"),
                SkyViewHelpers.metricTile(this, theme, Icon.UV_RAY, theme.accentAmber, "UV Index", String.format(Locale.US, "%.1f", uvNow),
                        String.format(Locale.US, "Daily max %.1f", uvMax)), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.VISIBILITY, theme.accentPurple, "Visibility", String.format(Locale.US, "%.1f km", visKm),
                        visKm >= 10.0 ? "Crisp Clarity" : "Moderate Haze"),
                SkyViewHelpers.metricTile(this, theme, Icon.PRESSURE, theme.accentSky, "Pressure", Math.round(w.mslPressureHpa) + " hPa",
                        "Surface " + Math.round(w.surfacePressureHpa) + " hPa"), 8));
        detCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.RAIN, theme.accentSky, "Precipitation", String.format(Locale.US, "%.1f mm", w.precipMm),
                        "Rain prob " + Math.round(rainProb) + "%"),
                SkyViewHelpers.metricTile(this, theme, Icon.RADIATION, theme.accentAmber, "Solar Radiation", Math.round(radNow) + " W/m²",
                        w.isDay ? "Daytime irradiance" : "Nighttime"), 0));
        container.addView(detCard);

        // Next 24h Interactive Curve Chart (updates in place!)
        LinearLayout chartCard = theme.createCard(this);
        chartCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.FORECAST_CAL, theme.accentSky,
                "Next 24 Hours Forecast",
                "Touch & drag curve to inspect values.", null));

        HourlyChartView hourlyChart = new HourlyChartView(this, theme);
        hourlyChart.setData(w.hourly, hourlyMode, useFahrenheit);

        final Mode[] modes = Mode.values();
        final String[] modeLabels = {"Temp", "Clouds", "Rain", "Wind", "UV"};
        LinearLayout modeSegWrap = new LinearLayout(this);
        modeSegWrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = SkyTheme.dp(this, 12);
        modeSegWrap.setLayoutParams(mrlp);
        final Runnable[] rebuildModeSeg = new Runnable[1];
        rebuildModeSeg[0] = () -> {
            modeSegWrap.removeAllViews();
            modeSegWrap.addView(SkyViewHelpers.segmentedRow(this, theme, modeLabels, hourlyMode.ordinal(), idx -> {
                hourlyMode = modes[idx];
                hourlyChart.setData(w.hourly, hourlyMode, useFahrenheit);
                rebuildModeSeg[0].run();
            }));
        };
        rebuildModeSeg[0].run();
        chartCard.addView(modeSegWrap);

        LinearLayout.LayoutParams hclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 186));
        hclp.topMargin = SkyTheme.dp(this, 10);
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
                    SkyTheme.dp(this, 78), LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = SkyTheme.dp(this, 10);
            if (i > 0) clp.leftMargin = SkyTheme.dp(this, 6);
            cell.setLayoutParams(clp);
            stripRow.addView(cell);
        }
        stripScroll.addView(stripRow);
        chartCard.addView(stripScroll);
        container.addView(chartCard);

        // CAMS Air Quality
        LinearLayout aqiCard = theme.createCard(this);
        String aqiCat = aq.usAqi <= 50 ? "Good" : aq.usAqi <= 100 ? "Moderate"
                : aq.usAqi <= 150 ? "Sensitive" : "Unhealthy";
        int aqiColor = aq.usAqi <= 50 ? theme.accentEmerald : aq.usAqi <= 100 ? theme.accentAmber : theme.accentRose;
        aqiCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.AIR_QUALITY, aqiColor,
                "Air Quality (CAMS)",
                String.format(Locale.US, "US AQI %d · EU AQI %d · %.2f AOD", aq.usAqi, aq.euAqi, aq.aod),
                SkyViewHelpers.badge(this, theme, aqiCat, aqiColor, (0x24 << 24) | (aqiColor & 0x00FFFFFF))));

        // AQI 6-stop spectrum bar
        View spectrum = new View(this);
        GradientDrawable specGd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        theme.tintColor(0xFF34D399),
                        theme.tintColor(0xFFFACC15),
                        theme.tintColor(0xFFFB923C),
                        theme.tintColor(0xFFFB7185),
                        theme.tintColor(0xFFA855F7)
                });
        specGd.setCornerRadius(SkyTheme.dp(this, 999));
        spectrum.setBackground(specGd);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 7));
        splp.topMargin = SkyTheme.dp(this, 10);
        spectrum.setLayoutParams(splp);
        aqiCard.addView(spectrum);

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
        container.addView(aqiCard);

        // 7-Day / 14-Day Extended Forecast (M3 Segmented Control)
        LinearLayout fcCard = theme.createCard(this);
        LinearLayout fcHead = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        TextView fcTitle = theme.titleText(this, "Extended Forecast");
        fcTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        fcHead.addView(fcTitle);

        LinearLayout fcSegWrap = new LinearLayout(this);
        fcSegWrap.setOrientation(LinearLayout.HORIZONTAL);
        fcSegWrap.setLayoutParams(new LinearLayout.LayoutParams(
                SkyTheme.dp(this, 152), LinearLayout.LayoutParams.WRAP_CONTENT));
        fcHead.addView(fcSegWrap);
        fcCard.addView(fcHead);
        fcCard.addView(theme.divider(this));

        LinearLayout dailyRowsWrap = new LinearLayout(this);
        dailyRowsWrap.setOrientation(LinearLayout.VERTICAL);
        Runnable populateDaily = () -> {
            dailyRowsWrap.removeAllViews();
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
                row.setPadding(0, SkyTheme.dp(this, 7), 0, SkyTheme.dp(this, 7));

                TextView dayTv = new TextView(this);
                dayTv.setText(i == 0 ? "Today" : AstronomyMath.formatIsoDayShort(dpPt.dateIso));
                dayTv.setTextColor(theme.textPrimary);
                dayTv.setTextSize(13f);
                dayTv.setMaxLines(1);
                dayTv.setEllipsize(TextUtils.TruncateAt.END);
                dayTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(this, 96), LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(dayTv);

                TextView popTv = new TextView(this);
                popTv.setText(AstronomyMath.wmoSymbol(dpPt.weatherCode) + " " + Math.round(dpPt.precipProbMax) + "%");
                popTv.setTextColor(theme.accentSky);
                popTv.setTextSize(12f);
                SkyViewHelpers.applyTabularNumerals(popTv);
                popTv.setLayoutParams(new LinearLayout.LayoutParams(SkyTheme.dp(this, 56), LinearLayout.LayoutParams.WRAP_CONTENT));
                row.addView(popTv);

                TextView minTv = new TextView(this);
                minTv.setText(AstronomyMath.fmtTemp(dpPt.tempMinC, useFahrenheit));
                minTv.setTextColor(theme.textMuted);
                minTv.setTextSize(12f);
                minTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                SkyViewHelpers.applyTabularNumerals(minTv);
                row.addView(minTv);

                float lf = (float) ((dpPt.tempMinC - absMin) / span);
                float rf = (float) ((dpPt.tempMaxC - absMin) / span);
                TempRangeBarView bar = new TempRangeBarView(this, theme, lf, rf);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, SkyTheme.dp(this, 8), 1f);
                blp.leftMargin = SkyTheme.dp(this, 8);
                blp.rightMargin = SkyTheme.dp(this, 8);
                bar.setLayoutParams(blp);
                row.addView(bar);

                TextView maxTv = new TextView(this);
                maxTv.setText(AstronomyMath.fmtTemp(dpPt.tempMaxC, useFahrenheit));
                maxTv.setTextColor(theme.textPrimary);
                maxTv.setTextSize(13f);
                maxTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                SkyViewHelpers.applyTabularNumerals(maxTv);
                row.addView(maxTv);

                dailyRowsWrap.addView(row);
            }
        };
        final Runnable[] rebuildFcSeg = new Runnable[1];
        rebuildFcSeg[0] = () -> {
            fcSegWrap.removeAllViews();
            fcSegWrap.addView(SkyViewHelpers.segmentedRow(this, theme,
                    new String[]{"7-Day", "14-Day"}, forecastDays == 14 ? 1 : 0, idx -> {
                        forecastDays = (idx == 1) ? 14 : 7;
                        rebuildFcSeg[0].run();
                        populateDaily.run();
                    }));
        };
        rebuildFcSeg[0].run();
        populateDaily.run();
        fcCard.addView(dailyRowsWrap);
        container.addView(fcCard);

        // Daylight Sun Arc
        LinearLayout arcCard = theme.createCard(this);
        arcCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.SUN, theme.accentAmber,
                "Daylight Path",
                "Solar elevation curve from sunrise to sunset.", null));
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        SunArcView arcView = new SunArcView(this, theme);
        arcView.setSunTimes(st, 12.0);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 124));
        alp.topMargin = SkyTheme.dp(this, 10);
        arcView.setLayoutParams(alp);
        arcView.setBackground(theme.innerDrawable(this));
        arcCard.addView(arcView);
        container.addView(arcCard);
    }

    // ==================== TAB 3: STAR MAP ====================
    private void buildStarMapTab(LinearLayout container) {
        LinearLayout card = theme.createCard(this);
        card.addView(SkyViewHelpers.cardHeader(this, theme,
                "Interactive All-Sky Planetarium",
                "Stereographic projection for " + activeLocation.name + ". Tap objects to inspect.", null));

        starMapView = new StarMapView(this, theme);
        starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);

        starMapSelectedTv = new TextView(this);
        starMapSelectedTv.setTextColor(theme.textSecondary);
        starMapSelectedTv.setTextSize(12f);
        starMapSelectedTv.setTypeface(Typeface.MONOSPACE);
        starMapSelectedTv.setLineSpacing(0f, 1.25f);
        SkyViewHelpers.applyTabularNumerals(starMapSelectedTv);
        starMapSelectedTv.setBackground(theme.innerDrawable(this));
        int sp = SkyTheme.dp(this, 12);
        starMapSelectedTv.setPadding(sp, sp, sp, sp);
        updateStarSelectedReadout();

        starMapView.setListener((obj, hz) -> {
            starSelectedName = obj.name;
            updateStarSelectedReadout();
        });

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(this, 10);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(this, theme, starAnimating ? "Pause" : "Animate", starAnimating, 38);
        playBtn.setOnClickListener(v -> {
            starAnimating = !starAnimating;
            playBtn.setText(starAnimating ? "Pause" : "Animate");
            SkyViewHelpers.updateChipButton(playBtn, theme, starAnimating);
            if (starAnimating) mainHandler.post(starAnimRunnable);
            else stopStarAnimation();
        });
        ctrlRow.addView(playBtn);

        Button resetBtn = SkyViewHelpers.chipButton(this, theme, "Reset Now", false, 38);
        addLeftMargin(resetBtn, 6);
        ctrlRow.addView(resetBtn);

        Button savePngBtn = SkyViewHelpers.chipButton(this, theme, "Save PNG", false, 38);
        addLeftMargin(savePngBtn, 6);
        savePngBtn.setOnClickListener(v -> {
            Bitmap bmp = starMapView.exportToBitmap();
            String saved = SkyViewHelpers.saveStarMapPng(this, bmp, activeLocation.name);
            bmp.recycle();
            Toast.makeText(this, saved != null ? "Saved to " + saved : "Could not save PNG", Toast.LENGTH_SHORT).show();
        });
        ctrlRow.addView(savePngBtn);
        card.addView(ctrlRow);

        int mapH = Math.min(getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(this, 56), SkyTheme.dp(this, 400));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, mapH);
        mlp.topMargin = SkyTheme.dp(this, 10);
        starMapView.setLayoutParams(mlp);
        starMapView.setBackground(theme.innerDrawable(this));
        card.addView(starMapView);

        // Time Shift Slider (±12h)
        LinearLayout timeRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(this, 8);
        trlp.bottomMargin = SkyTheme.dp(this, 8);
        timeRow.setLayoutParams(trlp);

        starMapOffsetTv = new TextView(this);
        starMapOffsetTv.setText(formatOffsetMin(starTimeOffsetMin));
        starMapOffsetTv.setTextColor(theme.accentSky);
        starMapOffsetTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        starMapOffsetTv.setTextSize(11.5f);
        SkyViewHelpers.applyTabularNumerals(starMapOffsetTv);

        SeekBar tSeek = new SeekBar(this);
        tSeek.setMax(288);
        tSeek.setProgress((starTimeOffsetMin + 720) / 5);
        tSeek.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                starTimeOffsetMin = p * 5 - 720;
                starMapOffsetTv.setText(formatOffsetMin(starTimeOffsetMin));
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
                updateStarSelectedReadout();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        resetBtn.setOnClickListener(v -> {
            stopStarAnimation();
            playBtn.setText("Animate");
            SkyViewHelpers.updateChipButton(playBtn, theme, false);
            starTimeOffsetMin = 0;
            tSeek.setProgress(144);
            starMapOffsetTv.setText("+0h 00m");
            starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
            updateStarSelectedReadout();
        });
        timeRow.addView(tSeek);
        timeRow.addView(starMapOffsetTv);
        card.addView(timeRow);
        card.addView(starMapSelectedTv);

        // Quick Locate Chips (updates highlight state in place)
        HorizontalScrollView qScroll = new HorizontalScrollView(this);
        qScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout qRow = new LinearLayout(this);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickTargets = {"Moon", "Saturn", "Jupiter", "Uranus", "M42 (Orion Nebula)", "M31 (Andromeda Galaxy)", "M45 (Pleiades)", "C/2024 T5 (ATLAS)"};
        final Button[] quickBtns = new Button[quickTargets.length];
        for (int i = 0; i < quickTargets.length; i++) {
            final int qi = i;
            final String qt = quickTargets[i];
            String shortLbl = qt.contains(" (") ? qt.substring(0, qt.indexOf(" (")) : qt;
            Button qb = SkyViewHelpers.chipButton(this, theme, shortLbl, qt.equals(starSelectedName), 36);
            quickBtns[i] = qb;
            if (i > 0) addLeftMargin(qb, 6);
            qb.setOnClickListener(v -> {
                starSelectedName = qt;
                for (int j = 0; j < quickBtns.length; j++) {
                    SkyViewHelpers.updateChipButton(quickBtns[j], theme, j == qi);
                }
                starMapView.setState(activeLocation, getSimUtcMs(), starSelectedName);
                updateStarSelectedReadout();
            });
            qRow.addView(qb);
        }
        qScroll.addView(qRow);
        LinearLayout.LayoutParams qslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qslp.topMargin = SkyTheme.dp(this, 10);
        qScroll.setLayoutParams(qslp);
        card.addView(qScroll);

        // Layer Toggles
        card.addView(theme.divider(this));
        card.addView(theme.microLabel(this, "Map Layers"));
        addLayerRow(card, "Constellation Lines", starMapView.showConstellations, c -> { starMapView.showConstellations = c; starMapView.invalidate(); },
                "Object Labels", starMapView.showLabels, c -> { starMapView.showLabels = c; starMapView.invalidate(); });
        addLayerRow(card, "Alt/Az Horizon Grid", starMapView.showGrid, c -> { starMapView.showGrid = c; starMapView.invalidate(); },
                "Ecliptic Path", starMapView.showEcliptic, c -> { starMapView.showEcliptic = c; starMapView.invalidate(); });
        addLayerRow(card, "Deep Sky (Messier)", starMapView.showDeepSky, c -> { starMapView.showDeepSky = c; starMapView.invalidate(); },
                "Brightest Comets", starMapView.showComets, c -> { starMapView.showComets = c; starMapView.invalidate(); });
        addLayerRow(card, "Brightest Asteroids", starMapView.showAsteroids, c -> { starMapView.showAsteroids = c; starMapView.invalidate(); },
                "Meteor Radiants", starMapView.showMeteors, c -> { starMapView.showMeteors = c; starMapView.invalidate(); });

        container.addView(card);
    }

    private void updateStarSelectedReadout() {
        if (starMapSelectedTv == null) return;
        if (starSelectedName == null) {
            starMapSelectedTv.setText("Tap any planet, Messier object, comet, or radiant on the sky dome.");
            return;
        }
        CelestialObject obj = SkyCatalog.findObjectByName(starSelectedName);
        if (obj == null) return;
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                obj.raDeg, obj.decDeg, activeLocation.lat, activeLocation.lon, getSimUtcMs());
        starMapSelectedTv.setText(String.format(Locale.US, "%s · Alt %.1f° · Az %.0f° (%s)\nRA %s · Dec %s",
                obj.name, hz.altDeg, hz.azDeg, hz.compass, obj.raStr, obj.decStr));
    }

    private interface BoolConsumer { void accept(boolean v); }

    private void addLayerRow(LinearLayout parent, String l1, boolean v1, BoolConsumer c1,
                             String l2, boolean v2, BoolConsumer c2) {
        CheckBox cb1 = new CheckBox(this);
        cb1.setText(l1);
        cb1.setChecked(v1);
        cb1.setTextColor(theme.textSecondary);
        cb1.setTextSize(12f);
        cb1.setMinHeight(SkyTheme.dp(this, 48));
        cb1.setOnCheckedChangeListener((b, checked) -> c1.accept(checked));

        CheckBox cb2 = new CheckBox(this);
        cb2.setText(l2);
        cb2.setChecked(v2);
        cb2.setTextColor(theme.textSecondary);
        cb2.setTextSize(12f);
        cb2.setMinHeight(SkyTheme.dp(this, 48));
        cb2.setOnCheckedChangeListener((b, checked) -> c2.accept(checked));

        parent.addView(SkyViewHelpers.twoColRow(this, cb1, cb2, 2));
    }

    // ==================== TAB 4: 3D SOLAR SYSTEM ====================
    private void buildSolar3DTab(LinearLayout container) {
        LinearLayout card = theme.createCard(this);
        TextView dateTv = new TextView(this);
        dateTv.setText("2026-12-03");
        dateTv.setTextColor(theme.accentAmber);
        dateTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        dateTv.setTextSize(12.5f);
        SkyViewHelpers.applyTabularNumerals(dateTv);

        card.addView(SkyViewHelpers.cardHeader(this, theme,
                "3D Solar System Viewer",
                "Drag to orbit · Pinch or use + / − to zoom · Tap a body to lock camera.", dateTv));

        solarSystemView = new SolarSystemView(this, theme);
        solarSystemView.lockBody(solarLockedBody);
        solarSystemView.setActive(isResumed && activeTab == SkyCatalog.TAB_SOLAR3D);
        solarSystemView.setDateListener(iso -> mainHandler.post(() -> {
            if (!isFinishing() && !isDestroyed()) {
                dateTv.setText(iso);
            }
        }));

        LinearLayout ctrlRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(this, 10);
        ctrlRow.setLayoutParams(crlp);

        Button playBtn = SkyViewHelpers.chipButton(this, theme, "Pause", true, 38);
        playBtn.setOnClickListener(v -> {
            boolean next = !solarSystemView.isPlaying();
            solarSystemView.setPlaying(next);
            playBtn.setText(next ? "Pause" : "Play");
            SkyViewHelpers.updateChipButton(playBtn, theme, next);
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
        speedSpin.setMinimumHeight(SkyTheme.dp(this, 48));
        LinearLayout.LayoutParams sslp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sslp.leftMargin = SkyTheme.dp(this, 6);
        speedSpin.setLayoutParams(sslp);
        speedSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(theme.textPrimary);
                solarSystemView.setDaysPerSec(speedVals[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        ctrlRow.addView(speedSpin);

        Button zIn = SkyViewHelpers.chipButton(this, theme, "+", false, 38);
        addLeftMargin(zIn, 6);
        zIn.setOnClickListener(v -> solarSystemView.zoomBy(0.78));
        ctrlRow.addView(zIn);

        Button zOut = SkyViewHelpers.chipButton(this, theme, "−", false, 38);
        addLeftMargin(zOut, 4);
        zOut.setOnClickListener(v -> solarSystemView.zoomBy(1.28));
        ctrlRow.addView(zOut);
        card.addView(ctrlRow);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 380));
        slp.topMargin = SkyTheme.dp(this, 10);
        solarSystemView.setLayoutParams(slp);
        solarSystemView.setBackground(theme.spaceSurfaceDrawable(this));
        solarSystemView.setClipToOutline(true);
        card.addView(solarSystemView);

        TextView lockLbl = theme.microLabel(this, "Camera Lock: " + solarSystemView.getLockedBody());
        lockLbl.setPadding(0, SkyTheme.dp(this, 10), 0, SkyTheme.dp(this, 6));
        card.addView(lockLbl);

        HorizontalScrollView pScroll = new HorizontalScrollView(this);
        pScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout pRow = new LinearLayout(this);
        pRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] bodyNames = {"Sun", "Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
        final Button[] bodyBtns = new Button[bodyNames.length];
        for (int i = 0; i < bodyNames.length; i++) {
            final int bi = i;
            final String bn = bodyNames[i];
            Button pb = SkyViewHelpers.chipButton(this, theme, bn, bn.equals(solarSystemView.getLockedBody()), 36);
            bodyBtns[i] = pb;
            if (i > 0) addLeftMargin(pb, 6);
            pb.setOnClickListener(v -> {
                solarLockedBody = bn;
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

    // ==================== TAB 5: ISS & TOOLS ====================
    private void buildSpaceToolsTab(LinearLayout container) {
        // ISS Tracker
        LinearLayout issCard = theme.createCard(this);
        Button syncIss = SkyViewHelpers.chipButton(this, theme, "Sync Now", false, 36);
        syncIss.setOnClickListener(v -> refreshAllLiveFeeds());
        issCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TAB_SPACE_TOOLS, theme.accentSky,
                "ISS Live Orbital Tracker",
                "Real-time telemetry (WhereTheISS.at + orbital fallback).", syncIss));

        IssGroundTrackView issView = new IssGroundTrackView(this, theme);
        issView.setTelemetry(issData, activeLocation);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 190));
        ilp.topMargin = SkyTheme.dp(this, 10);
        issView.setLayoutParams(ilp);
        issView.setBackground(theme.spaceSurfaceDrawable(this));
        issView.setClipToOutline(true);
        issCard.addView(issView);

        issCard.addView(theme.divider(this));
        issCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.LOCATION_PIN, theme.accentEmerald, "Lat / Lon",
                        String.format(Locale.US, "%.2f° / %.2f°", issData.lat, issData.lon),
                        "Observer: " + shortLocName(activeLocation.name)),
                SkyViewHelpers.metricTile(this, theme, Icon.TAB_SPACE_TOOLS, theme.accentSky, "Altitude / Speed",
                        String.format(Locale.US, "%.1f km", issData.altKm),
                        String.format(Locale.US, "%,d km/h · %s", Math.round(issData.velKmh),
                                issData.live ? issData.visibility : "Orbital Model")), 0));
        container.addView(issCard);

        // NOAA Space Weather + Kp 0..9 Spectrum Bar
        LinearLayout swCard = theme.createCard(this);
        swCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.AURORA, theme.accentEmerald,
                "Space Weather & Aurora",
                "Live geomagnetic & solar flare telemetry.",
                SkyViewHelpers.badge(this, theme, "NOAA SWPC", theme.accentEmerald, (0x24 << 24) | (theme.accentEmerald & 0x00FFFFFF))));
        String kpStr = liveNoaaKp >= 0.0 ? String.format(Locale.US, "%.1f", liveNoaaKp) : "2–3";
        String kpSub = liveNoaaKp >= 0.0 ? "Live Kp" : "Quiet";
        swCard.addView(theme.divider(this));
        swCard.addView(SkyViewHelpers.threeColRow(this,
                SkyViewHelpers.metricTile(this, theme, Icon.AURORA, theme.accentEmerald, "Kp Index", kpStr, kpSub, theme.accentEmerald),
                SkyViewHelpers.metricTile(this, theme, Icon.RADIATION, theme.accentAmber, "10.7cm Flux", "125", "sfu", theme.accentAmber),
                SkyViewHelpers.metricTile(this, theme, Icon.UV_RAY, theme.accentRose, "Storm Watch", "Kp 5", "G1 Minor", theme.accentRose), 10));

        swCard.addView(theme.microLabel(this, "Geomagnetic Scale (Kp 0 → 9)"));
        LinearLayout kpBar = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams kblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(this, 10));
        kblp.topMargin = SkyTheme.dp(this, 6);
        kblp.bottomMargin = SkyTheme.dp(this, 10);
        kpBar.setLayoutParams(kblp);
        int[] kpColors = {
                0xFF10B981, 0xFF34D399, 0xFFA3E635, 0x59FACC15, 0x59F59E0B,
                0x4DF97316, 0x40F43F5E, 0x40DC2626, 0x409333EA
        };
        for (int i = 0; i < kpColors.length; i++) {
            View seg = new View(this);
            seg.setBackground(theme.roundedRect(this, theme.tintColor(kpColors[i]),
                    i == 2 ? theme.textPrimary : 0, 3));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) slp.leftMargin = SkyTheme.dp(this, 3);
            seg.setLayoutParams(slp);
            kpBar.addView(seg);
        }
        swCard.addView(kpBar);

        TextView swNote = theme.subtitleText(this,
                "Solar Activity Alert: M-class flares from southeast limb (AR4583). Fast solar wind pushes auroras down to ~58°–60° geomagnetic latitude.");
        swCard.addView(swNote);
        container.addView(swCard);

        // Deep Space Probes
        LinearLayout probeCard = theme.createCard(this);
        probeCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.PROBE, theme.accentSky,
                "Deep Space Missions Tracker",
                "JPL / Deep Space Network distances & one-way light times.",
                SkyViewHelpers.badge(this, theme, "Voyager 1 > 1 Light-Day", theme.accentSky, theme.chipActiveBg)));
        probeCard.addView(theme.divider(this));
        List<DeepSpaceProbe> probes = SkyCatalog.DEEP_SPACE_PROBES;
        for (int i = 0; i < probes.size(); i++) {
            DeepSpaceProbe p = probes.get(i);
            LinearLayout row = SkyViewHelpers.metricTile(this, theme,
                    p.name + " · " + p.agency + " · " + p.status,
                    p.distance,
                    "Signal: " + p.lightTime + " — " + p.note);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = (i < probes.size() - 1) ? SkyTheme.dp(this, 8) : 0;
            row.setLayoutParams(rlp);
            probeCard.addView(row);
        }
        container.addView(probeCard);

        // Telescope & Eyepiece FOV Simulator
        LinearLayout scopeCard = theme.createCard(this);
        scopeCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TELESCOPE, theme.accentPurple,
                "Telescope & Eyepiece FOV Simulator",
                "Magnification, Exit Pupil, Dawes' Limit & True FOV.", null));

        EyepieceFovView fovView = new EyepieceFovView(this, theme);
        LinearLayout metricsWrap = new LinearLayout(this);
        metricsWrap.setOrientation(LinearLayout.VERTICAL);

        EditText apIn = numInput(String.valueOf(scopeAperture), "200");
        EditText flIn = numInput(String.valueOf(scopeFocal), "1200");
        EditText epIn = numInput(String.valueOf(eyepieceFocal), "10");
        EditText afovIn = numInput(String.valueOf(eyepieceAfov), "68");

        Spinner barlowSpin = new Spinner(this);
        barlowSpin.setAdapter(themedSpinnerAdapter(new String[]{"1× Barlow", "2× Barlow", "3× Barlow"}));
        barlowSpin.setSelection(scopeBarlow - 1);
        barlowSpin.setBackground(theme.innerDrawable(this));
        barlowSpin.setMinimumHeight(SkyTheme.dp(this, 48));

        Spinner targetSpin = new Spinner(this);
        final String[] targetOpts = {"Moon", "Jupiter", "Saturn", "M42", "M31"};
        targetSpin.setAdapter(themedSpinnerAdapter(targetOpts));
        targetSpin.setSelection(1);
        targetSpin.setBackground(theme.innerDrawable(this));
        targetSpin.setMinimumHeight(SkyTheme.dp(this, 48));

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
                    SkyViewHelpers.metricTile(this, theme, "Focal Ratio", String.format(Locale.US, "f/%.1f", tm.focalRatio), null), 8));
            metricsWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "True FOV", tfovStr, null),
                    SkyViewHelpers.metricTile(this, theme, "Exit Pupil", String.format(Locale.US, "%.2f mm", tm.exitPupilMm), null), 8));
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
        scopeCard.addView(SkyViewHelpers.twoColRow(this,
                labeledField("Aperture (mm)", apIn), labeledField("Focal Len (mm)", flIn), 8));
        scopeCard.addView(SkyViewHelpers.twoColRow(this,
                labeledField("Eyepiece (mm)", epIn), labeledField("AFOV (°)", afovIn), 8));
        scopeCard.addView(SkyViewHelpers.twoColRow(this,
                labeledField("Barlow", barlowSpin), labeledField("Target", targetSpin), 12));

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                SkyTheme.dp(this, 180), SkyTheme.dp(this, 180));
        flp.gravity = Gravity.CENTER_HORIZONTAL;
        flp.bottomMargin = SkyTheme.dp(this, 12);
        fovView.setLayoutParams(flp);
        scopeCard.addView(fovView);
        scopeCard.addView(metricsWrap);
        recalcScope.run();
        container.addView(scopeCard);

        // Bortle Dark-Sky Scale
        LinearLayout bortleCard = theme.createCard(this);
        bortleCard.addView(theme.titleText(this, "Bortle Dark-Sky Scale & Limiting Mag"));
        TextView bTitle = new TextView(this);
        bTitle.setTextColor(theme.accentSky);
        bTitle.setTextSize(14f);
        bTitle.setTypeface(Typeface.DEFAULT_BOLD);
        TextView bDesc = new TextView(this);
        SkyViewHelpers.styleBodyText(bDesc, theme);

        Runnable updateBortleUi = () -> {
            BortleClass bc = SkyCatalog.BORTLE_DATA.get(bortleClass - 1);
            bTitle.setText("Class " + bc.cls + " · " + bc.title + " (NELM " + bc.nelm + ")");
            bDesc.setText(bc.desc + "\nObservable: " + TextUtils.join(", ", bc.targets));
        };
        updateBortleUi.run();

        SeekBar bSeek = new SeekBar(this);
        bSeek.setMax(8);
        bSeek.setProgress(bortleClass - 1);
        bSeek.setMinimumHeight(SkyTheme.dp(this, 48));
        bSeek.getProgressDrawable().setTint(theme.accentSky);
        bSeek.getThumb().setTint(theme.accentSky);
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bslp.topMargin = SkyTheme.dp(this, 8);
        bslp.bottomMargin = SkyTheme.dp(this, 8);
        bSeek.setLayoutParams(bslp);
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
        container.addView(bortleCard);
    }

    private LinearLayout labeledField(String label, View field) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView lbl = theme.microLabel(this, label);
        lbl.setPadding(0, 0, 0, SkyTheme.dp(this, 4));
        wrap.addView(lbl);
        wrap.addView(field);
        return wrap;
    }

    // ==================== TAB 6: CATALOG & ECLIPSES ====================
    private void buildCatalogTab(LinearLayout container) {
        long utcMs = getObserverUtcMs();

        LinearLayout cometsCard = theme.createCard(this);
        LinearLayout asteroidsCard = theme.createCard(this);
        Runnable refreshFilteredCatalogs = () -> {
            populateCatalogSection(cometsCard, "Brightest Comets (Top 10 · COBS & JPL)",
                    filterAndSort(SkyCatalog.COMETS, utcMs), utcMs, true);
            populateCatalogSection(asteroidsCard, "Brightest Asteroids & Dwarf Planets",
                    filterAndSort(SkyCatalog.ASTEROIDS, utcMs), utcMs, true);
        };

        // Filter & Sort M3 Segmented Controls
        LinearLayout bar = theme.createCard(this);
        bar.addView(theme.microLabel(this, "Filter Visibility"));
        LinearLayout fWrap = new LinearLayout(this);
        fWrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams fwl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fwl.topMargin = SkyTheme.dp(this, 6);
        fWrap.setLayoutParams(fwl);
        final String[] fLabels = {"All", "Above Horizon", "Alt ≥ 30°"};
        final Runnable[] rebuildF = new Runnable[1];
        rebuildF[0] = () -> {
            fWrap.removeAllViews();
            fWrap.addView(SkyViewHelpers.segmentedRow(this, theme, fLabels, minorFilter, fi -> {
                minorFilter = fi;
                rebuildF[0].run();
                refreshFilteredCatalogs.run();
            }));
        };
        rebuildF[0].run();
        bar.addView(fWrap);

        TextView sortLbl = theme.microLabel(this, "Sort Order");
        sortLbl.setPadding(0, SkyTheme.dp(this, 12), 0, SkyTheme.dp(this, 6));
        bar.addView(sortLbl);
        LinearLayout sWrap = new LinearLayout(this);
        sWrap.setOrientation(LinearLayout.VERTICAL);
        final String[] sLabels = {"Mag", "Altitude", "Name"};
        final Runnable[] rebuildS = new Runnable[1];
        rebuildS[0] = () -> {
            sWrap.removeAllViews();
            sWrap.addView(SkyViewHelpers.segmentedRow(this, theme, sLabels, minorSort, si -> {
                minorSort = si;
                rebuildS[0].run();
                refreshFilteredCatalogs.run();
            }));
        };
        rebuildS[0].run();
        bar.addView(sWrap);
        container.addView(bar);

        // Lunar Calendar
        LinearLayout lunCard = theme.createCard(this);
        lunCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.MOON, theme.accentIndigo,
                "Lunar Phases & Supermoon Calendar",
                "Phases, Apogee & Perigee Full Moon timing (local time).",
                SkyViewHelpers.badge(this, theme, "Supermoon", theme.accentIndigo, (0x24 << 24) | (theme.accentIndigo & 0x00FFFFFF))));
        lunCard.addView(theme.divider(this));
        List<LunarCalendarEvent> lunars = SkyCatalog.MOON_CALENDAR_DEC2026;
        for (int i = 0; i < lunars.size(); i++) {
            LunarCalendarEvent ev = lunars.get(i);
            String dStr = AstronomyMath.fmtLocalShortDate(ev.utcMs, activeLocation.tzHours);
            String tStr = AstronomyMath.fmtLocalShortTime(ev.utcMs, activeLocation.tzHours);
            LinearLayout tile = SkyViewHelpers.metricTile(this, theme,
                    ev.badge + " · " + dStr + " " + tStr + " " + activeLocation.tzName,
                    ev.label, ev.detail);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < lunars.size() - 1) ? SkyTheme.dp(this, 6) : 0;
            tile.setLayoutParams(lp);
            lunCard.addView(tile);
        }
        container.addView(lunCard);

        // 2027 Eclipses
        LinearLayout ecCard = theme.createCard(this);
        ecCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.ECLIPSE, theme.accentAmber,
                "Upcoming Eclipses (2027 NASA)",
                "All 5 solar & lunar eclipses of 2027.",
                SkyViewHelpers.badge(this, theme, "5 Eclipses", theme.accentAmber, (0x24 << 24) | (theme.accentAmber & 0x00FFFFFF))));
        ecCard.addView(theme.divider(this));
        List<EclipseEvent> eclipses = SkyCatalog.ECLIPSES_2027;
        for (int i = 0; i < eclipses.size(); i++) {
            EclipseEvent ec = eclipses.get(i);
            long daysLeft = Math.max(0L, Math.round((ec.utcMs - utcMs) / 86400000.0));
            LinearLayout tile = SkyViewHelpers.metricTile(this, theme,
                    ec.kind + " · " + ec.dateIso + " (in " + daysLeft + "d)",
                    ec.type, ec.region);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < eclipses.size() - 1) ? SkyTheme.dp(this, 6) : 0;
            tile.setLayoutParams(lp);
            ecCard.addView(tile);
        }
        container.addView(ecCard);

        // Deep Sky, Comets, Asteroids, Meteors
        LinearLayout dsoCard = theme.createCard(this);
        populateCatalogSection(dsoCard, "Messier Deep-Sky Objects", SkyCatalog.DEEP_SKY, utcMs, false);
        container.addView(dsoCard);

        refreshFilteredCatalogs.run();
        container.addView(cometsCard);
        container.addView(asteroidsCard);

        LinearLayout meteorCard = theme.createCard(this);
        populateCatalogSection(meteorCard, "Active Meteor Showers", SkyCatalog.METEOR_SHOWERS, utcMs, false);
        container.addView(meteorCard);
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

    private void populateCatalogSection(LinearLayout card, String title, List<CelestialObject> list,
                                        long utcMs, boolean showCount) {
        card.removeAllViews();
        card.addView(theme.titleText(this, showCount ? title + " (" + list.size() + ")" : title));
        card.addView(theme.divider(this));
        if (list.isEmpty()) {
            card.addView(theme.subtitleText(this, "No targets match current altitude filter."));
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            CelestialObject o = list.get(i);
            HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                    o.raDeg, o.decDeg, activeLocation.lat, activeLocation.lon, utcMs);
            LinearLayout row = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
            row.setBackground(theme.interactiveInnerDrawable(this));
            int px = SkyTheme.dp(this, 11);
            int py = SkyTheme.dp(this, 9);
            row.setPadding(px, py, px, py);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < list.size() - 1) ? SkyTheme.dp(this, 6) : 0;
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView nTv = new TextView(this);
            nTv.setText(o.name);
            nTv.setTextColor(theme.textPrimary);
            nTv.setTextSize(13f);
            nTv.setTypeface(Typeface.DEFAULT_BOLD);
            nTv.setMaxLines(1);
            nTv.setEllipsize(TextUtils.TruncateAt.END);
            left.addView(nTv);

            String subTxt = o.dsoType != null
                    ? String.format(Locale.US, "%s · Mag %.1f · %s · %s", o.dsoType, o.mag, o.sizeStr, o.constellation)
                    : o.peak != null
                    ? String.format(Locale.US, "Peak %s · ZHR %s · Parent: %s", o.peak, o.zhr, o.parent)
                    : String.format(Locale.US, "Mag %.2f · %s · %s", o.mag, o.constellation, o.raStr);
            TextView sTv = theme.subtitleText(this, subTxt);
            sTv.setTextSize(11f);
            SkyViewHelpers.applyTabularNumerals(sTv);
            left.addView(sTv);
            row.addView(left);

            TextView altTv = new TextView(this);
            altTv.setText(String.format(Locale.US, "%.1f°", hz.altDeg));
            altTv.setTextColor(hz.altDeg >= 30 ? theme.accentEmerald : hz.altDeg >= 0 ? theme.accentAmber : theme.textMuted);
            altTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            altTv.setTextSize(12f);
            SkyViewHelpers.applyTabularNumerals(altTv);
            altTv.setPadding(SkyTheme.dp(this, 6), 0, SkyTheme.dp(this, 8), 0);
            row.addView(altTv);

            Button locB = SkyViewHelpers.chipButton(this, theme, "Sky", false, 34);
            locB.setOnClickListener(v -> onLocateOnStarMap(o.name));
            row.addView(locB);

            row.setOnClickListener(v -> dialogs.showObjectDetail(o));
            card.addView(row);
        }
    }

    // ==================== TAB 7: ASTROLOGY ====================
    private void buildAstrologyTab(LinearLayout container) {
        // System Toggle + Transit Wheel (updates in place!)
        LinearLayout wheelCard = theme.createCard(this);
        TextView wheelTitle = theme.titleText(this, "Planetary Transit Wheel");
        TextView wheelSub = theme.subtitleText(this, siderealZodiac
                ? "Vedic Sidereal (Lahiri Ayanamsa 24°13′)"
                : "Western Tropical · 0° Aries Reference");
        wheelSub.setPadding(0, SkyTheme.dp(this, 3), 0, 0);
        wheelCard.addView(wheelTitle);
        wheelCard.addView(wheelSub);

        AstroWheelView wheelView = new AstroWheelView(this, theme);
        wheelView.setOptions(siderealZodiac, showAspectChords);

        LinearLayout balCard = theme.createCard(this);
        Runnable populateBalance = () -> populateElementModalityCard(balCard);

        LinearLayout toggleRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(this, 10);
        toggleRow.setLayoutParams(trlp);

        LinearLayout sysSegWrap = new LinearLayout(this);
        sysSegWrap.setOrientation(LinearLayout.HORIZONTAL);
        sysSegWrap.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final Runnable[] rebuildSysSeg = new Runnable[1];
        rebuildSysSeg[0] = () -> {
            sysSegWrap.removeAllViews();
            sysSegWrap.addView(SkyViewHelpers.segmentedRow(this, theme,
                    new String[]{"Tropical", "Sidereal"}, siderealZodiac ? 1 : 0, idx -> {
                        siderealZodiac = (idx == 1);
                        wheelSub.setText(siderealZodiac
                                ? "Vedic Sidereal (Lahiri Ayanamsa 24°13′)"
                                : "Western Tropical · 0° Aries Reference");
                        wheelView.setOptions(siderealZodiac, showAspectChords);
                        populateBalance.run();
                        rebuildSysSeg[0].run();
                    }));
        };
        rebuildSysSeg[0].run();
        toggleRow.addView(sysSegWrap);

        CheckBox aspCb = new CheckBox(this);
        aspCb.setText("Aspects");
        aspCb.setChecked(showAspectChords);
        aspCb.setTextColor(theme.textSecondary);
        aspCb.setTextSize(13f);
        aspCb.setButtonTintList(ColorStateList.valueOf(theme.accentSky));
        aspCb.setMinHeight(SkyTheme.dp(this, 48));
        aspCb.setOnCheckedChangeListener((b, ch) -> {
            showAspectChords = ch;
            wheelView.setOptions(siderealZodiac, showAspectChords);
        });
        addLeftMargin(aspCb, 10);
        toggleRow.addView(aspCb);
        wheelCard.addView(toggleRow);

        int wheelSz = Math.min(getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(this, 56), SkyTheme.dp(this, 360));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, wheelSz);
        wlp.topMargin = SkyTheme.dp(this, 10);
        wheelView.setLayoutParams(wlp);
        wheelCard.addView(wheelView);

        // Aspect Legend Strip
        LinearLayout legRow = SkyViewHelpers.horizontalRow(this, Gravity.CENTER);
        LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrlp.topMargin = SkyTheme.dp(this, 8);
        legRow.setLayoutParams(lrlp);
        String[] legNames = {"☌ Conj 0°", "⚹ Sext 60°", "□ Sq 90°", "△ Tri 120°", "☍ Opp 180°"};
        int[] legCols = {theme.accentAmber, theme.accentSky, theme.accentRose, theme.accentEmerald, theme.tintColor(0xFFEF4444)};
        for (int i = 0; i < legNames.length; i++) {
            TextView ltv = new TextView(this);
            ltv.setText(legNames[i]);
            ltv.setTextColor(legCols[i]);
            ltv.setTextSize(10f);
            ltv.setTypeface(Typeface.DEFAULT_BOLD);
            if (i > 0) ltv.setPadding(SkyTheme.dp(this, 8), 0, 0, 0);
            legRow.addView(ltv);
        }
        wheelCard.addView(legRow);
        container.addView(wheelCard);

        // Vedic Panchang
        LinearLayout panCard = theme.createCard(this);
        panCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.PANCHANG, theme.accentAmber,
                "Vedic Panchang · " + AstronomyMath.fmtLocalShortDate(getObserverUtcMs(), activeLocation.tzHours),
                "Vikram Samvat 2083 (Siddharthi) · Moon Rashi: Kanya",
                SkyViewHelpers.badge(this, theme, "Live Vedic", theme.accentAmber, (0x24 << 24) | (theme.accentAmber & 0x00FFFFFF))));
        panCard.addView(theme.divider(this));
        panCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Tithi", "Krishna Dashami", "Until 11:03 PM IST"),
                SkyViewHelpers.metricTile(this, theme, "Nakshatra", "Hasta", "After U. Phalguni"), 8));
        panCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Yoga / Karana", "Priti → Ayushman", "Vanija → Vishti"),
                SkyViewHelpers.metricTile(this, theme, "Vara / Ayanamsa", "Guruvara (Jupiter)", "Lahiri 24° 13′ 25″"), 0));
        container.addView(panCard);

        // Element & Modality Balance
        populateBalance.run();
        container.addView(balCard);

        // Exact Aspects
        List<AspectInfo> aspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
        LinearLayout aspCard = theme.createCard(this);
        aspCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.ASPECTS, theme.accentPurple,
                "Exact Planetary Aspects",
                "Active orbs across major bodies today.",
                SkyViewHelpers.badge(this, theme, aspects.size() + " Active", theme.accentPurple, (0x24 << 24) | (theme.accentPurple & 0x00FFFFFF))));
        aspCard.addView(theme.divider(this));
        for (int i = 0; i < aspects.size(); i++) {
            AspectInfo a = aspects.get(i);
            LinearLayout kv = SkyViewHelpers.kvRow(this, theme,
                    a.a.glyph + " " + a.a.name + "  " + a.glyph + "  " + a.b.glyph + " " + a.b.name,
                    String.format(Locale.US, "%s · %.1f°", a.name, a.exactOrb),
                    theme.tintColor(a.color));
            aspCard.addView(kv);
        }
        container.addView(aspCard);

        // Personal Natal Birth Profile Calculator (updates in place!)
        LinearLayout birthCard = theme.createCard(this);
        birthCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.NATAL_BIRTH, theme.accentPink,
                "Natal Sign, Chinese Zodiac & Life Path", "Instant sidereal, Western & numerology breakdown.", null));

        Button pickDateBtn = SkyViewHelpers.chipButton(this, theme,
                String.format(Locale.US, "Birth Date: %04d-%02d-%02d (Tap to change)", birthYear, birthMonth, birthDay),
                false, 40);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = SkyTheme.dp(this, 10);
        brlp.bottomMargin = SkyTheme.dp(this, 10);
        pickDateBtn.setLayoutParams(brlp);
        birthCard.addView(pickDateBtn);

        LinearLayout birthGridWrap = new LinearLayout(this);
        birthGridWrap.setOrientation(LinearLayout.VERTICAL);
        Runnable populateBirth = () -> {
            birthGridWrap.removeAllViews();
            BirthProfile bp = AstronomyMath.calculateBirthProfile(birthYear, birthMonth, birthDay);
            birthGridWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "Western Sign", bp.westernSign, "Element: " + bp.element),
                    SkyViewHelpers.metricTile(this, theme, "Vedic Sidereal", bp.vedicSign, null), 8));
            birthGridWrap.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, "Chinese Zodiac", bp.chineseZodiac, null),
                    SkyViewHelpers.metricTile(this, theme, "Life Path Number", "Path " + bp.lifePath, null), 8));
            TextView transitTv = theme.subtitleText(this, "Transit Alignment: " + bp.transitAlignment);
            birthGridWrap.addView(transitTv);
        };
        pickDateBtn.setOnClickListener(v -> {
            new DatePickerDialog(this, (view, y, m, d) -> {
                birthYear = y;
                birthMonth = m + 1;
                birthDay = d;
                pickDateBtn.setText(String.format(Locale.US,
                        "Birth Date: %04d-%02d-%02d (Tap to change)", birthYear, birthMonth, birthDay));
                populateBirth.run();
            }, birthYear, birthMonth - 1, birthDay).show();
        });
        populateBirth.run();
        birthCard.addView(birthGridWrap);
        container.addView(birthCard);

        // Chaldean Planetary Hours (Hora)
        LinearLayout horaCard = theme.createCard(this);
        horaCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.TELEMETRY_CLOCK, theme.accentSky,
                "Chaldean Planetary Hours (Hora)",
                "Computed from Sunrise & Sunset (" + activeLocation.name + ")", null));
        horaCard.addView(theme.divider(this));
        SunTimes st = AstronomyMath.computeSunTimes(activeLocation.lat, activeLocation.lon, activeLocation.tzHours);
        List<PlanetaryHour> hours = AstronomyMath.computePlanetaryHours(st);
        for (int i = 0; i < hours.size(); i += 2) {
            PlanetaryHour h1 = hours.get(i);
            PlanetaryHour h2 = (i + 1 < hours.size()) ? hours.get(i + 1) : null;
            int mb = (i + 2 < hours.size()) ? 6 : 0;
            horaCard.addView(SkyViewHelpers.twoColRow(this,
                    SkyViewHelpers.metricTile(this, theme, h1.label + " · " + h1.time, h1.glyph + " " + h1.planet, h1.quality),
                    h2 != null ? SkyViewHelpers.metricTile(this, theme, h2.label + " · " + h2.time, h2.glyph + " " + h2.planet, h2.quality) : null,
                    mb));
        }
        container.addView(horaCard);

        // Full Positions Table
        LinearLayout posCard = theme.createCard(this);
        posCard.addView(SkyViewHelpers.cardHeader(this, theme, Icon.HOROSCOPE, theme.accentRose,
                "Planetary & Nodal Positions",
                "Tropical & Vedic Sidereal positions.",
                SkyViewHelpers.badge(this, theme, "4 Retrogrades ℞", theme.accentRose, (0x24 << 24) | (theme.accentRose & 0x00FFFFFF))));
        posCard.addView(theme.divider(this));
        List<AstroBody> bodies = SkyCatalog.ASTRO_BODIES;
        for (int i = 0; i < bodies.size(); i++) {
            AstroBody b = bodies.get(i);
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
            lp.bottomMargin = (i < bodies.size() - 1) ? SkyTheme.dp(this, 6) : 0;
            tile.setLayoutParams(lp);
            posCard.addView(tile);
        }
        container.addView(posCard);

        // Daily Zodiac Transit Guide (updates in place!)
        LinearLayout zCard = theme.createCard(this);
        zCard.addView(theme.titleText(this, "Daily Zodiac Transit Guide"));
        HorizontalScrollView zScroll = new HorizontalScrollView(this);
        zScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout zRow = new LinearLayout(this);
        zRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout zDetailWrap = new LinearLayout(this);
        zDetailWrap.setOrientation(LinearLayout.VERTICAL);

        List<ZodiacSign> signs = SkyCatalog.ZODIAC_SIGNS;
        final Button[] signBtns = new Button[signs.size()];
        ZodiacSign initialSign = signs.get(8);
        for (int i = 0; i < signs.size(); i++) {
            final int si = i;
            final ZodiacSign z = signs.get(i);
            boolean sel = z.name.equals(selectedHoroscopeSign);
            if (sel) initialSign = z;
            Button zb = SkyViewHelpers.chipButton(this, theme, z.glyph + " " + z.name, sel, 36);
            signBtns[i] = zb;
            if (i > 0) addLeftMargin(zb, 5);
            zb.setOnClickListener(v -> {
                selectedHoroscopeSign = z.name;
                for (int j = 0; j < signBtns.length; j++) {
                    SkyViewHelpers.updateChipButton(signBtns[j], theme, j == si);
                }
                zDetailWrap.removeAllViews();
                zDetailWrap.addView(SkyViewHelpers.metricTile(this, theme,
                        z.element + " · " + z.modality + " · Ruler: " + z.ruler,
                        z.glyph + " " + z.name + " (" + z.vedic + " Rashi)",
                        z.theme));
            });
            zRow.addView(zb);
        }
        zScroll.addView(zRow);
        LinearLayout.LayoutParams zslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zslp.topMargin = SkyTheme.dp(this, 10);
        zslp.bottomMargin = SkyTheme.dp(this, 10);
        zScroll.setLayoutParams(zslp);
        zCard.addView(zScroll);

        zDetailWrap.addView(SkyViewHelpers.metricTile(this, theme,
                initialSign.element + " · " + initialSign.modality + " · Ruler: " + initialSign.ruler,
                initialSign.glyph + " " + initialSign.name + " (" + initialSign.vedic + " Rashi)",
                initialSign.theme));
        zCard.addView(zDetailWrap);
        container.addView(zCard);
    }

    private void populateElementModalityCard(LinearLayout balCard) {
        balCard.removeAllViews();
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
        balCard.addView(theme.titleText(this, "Element & Modality Balance (10 Planets)"));
        balCard.addView(theme.divider(this));
        balCard.addView(SkyViewHelpers.twoColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Fire / Earth", fire + "/10  ·  " + earth + "/10", null),
                SkyViewHelpers.metricTile(this, theme, "Air / Water", air + "/10  ·  " + water + "/10", null), 8));
        balCard.addView(SkyViewHelpers.threeColRow(this,
                SkyViewHelpers.metricTile(this, theme, "Cardinal", String.valueOf(card), null),
                SkyViewHelpers.metricTile(this, theme, "Fixed", String.valueOf(fixed), null),
                SkyViewHelpers.metricTile(this, theme, "Mutable", String.valueOf(mut), null), 0));
    }

    // ==================== HOST & LOCATION CALLBACKS ====================
    @Override
    public PlaceLocation getActiveLocation() {
        return activeLocation;
    }

    @Override
    public long getObserverUtcMs() {
        return System.currentTimeMillis();
    }

    private long getSimUtcMs() {
        return getObserverUtcMs() + starTimeOffsetMin * 60000L;
    }

    @Override
    public SkyTheme getSkyTheme() {
        return theme;
    }

    @Override
    public SkyTheme.Mode getThemeMode() {
        return themeMode;
    }

    @Override
    public boolean isNightVision() {
        return theme.nightVision;
    }

    @Override
    public boolean isFahrenheit() {
        return useFahrenheit;
    }

    @Override
    public void onThemeModeChanged(SkyTheme.Mode mode) {
        themeMode = mode;
        appPrefs.edit()
                .putString(KEY_THEME_MODE, mode.name())
                .putBoolean(KEY_AMOLED_BLACK, mode == SkyTheme.Mode.AMOLED_BLACK)
                .apply();
        theme = new SkyTheme(theme.nightVision, themeMode);
        String msg = (mode == SkyTheme.Mode.AMOLED_BLACK) ? "True AMOLED Black enabled"
                : (mode == SkyTheme.Mode.LIGHT) ? "Daylight Light theme enabled"
                : "Cosmic Dark theme enabled";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        rebuildAll();
    }

    @Override
    public void onNightVisionToggled() {
        boolean nv = !theme.nightVision;
        repo.setNightVision(nv);
        theme = new SkyTheme(nv, themeMode);
        rebuildAll();
    }

    @Override
    public void onTempUnitToggled() {
        useFahrenheit = !useFahrenheit;
        repo.setFahrenheit(useFahrenheit);
        rebuildAll();
    }

    @Override
    public void onLocationSelected(PlaceLocation loc) {
        applyNewLocation(loc, false);
    }

    private void applyNewLocation(PlaceLocation loc, boolean fromGps) {
        if (isFinishing() || isDestroyed()) return;
        activeLocation = loc;
        repo.saveActiveLocation(loc);
        appPrefs.edit().putBoolean(KEY_LOC_IS_GPS, fromGps).apply();
        weatherData = AstronomyMath.buildFallbackWeather(loc, getObserverUtcMs());
        rebuildAll();
        refreshAllLiveFeeds();
    }

    private void triggerAutoLocation(boolean allowPrompt) {
        if (gpsFetching) return;
        if (locationHelper.hasLocationPermission()) {
            gpsFetching = true;
            gpsStatusMessage = "Detecting device location…";
            updateHeaderTelemetry();
            locationHelper.fetchDeviceLocation();
        } else if (allowPrompt) {
            gpsFetching = true;
            gpsStatusMessage = "Requesting location permission…";
            updateHeaderTelemetry();
            locationHelper.requestLocationOrPrompt();
        }
    }

    @Override
    public void onRequestGpsLocation() {
        gpsFetching = true;
        gpsStatusMessage = "Detecting device location…";
        updateHeaderTelemetry();
        locationHelper.requestLocationOrPrompt();
    }

    @Override
    public void onLocationFound(Location location) {
        if (isFinishing() || isDestroyed()) return;
        gpsFetching = false;
        gpsStatusMessage = null;
        dialogs.dismissLocationPicker();

        double lat = Math.round(location.getLatitude() * 10000.0) / 10000.0;
        double lon = Math.round(location.getLongitude() * 10000.0) / 10000.0;
        double tz = Math.round((TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0) * 4.0) / 4.0;

        String name = String.format(Locale.US, "%.2f°, %.2f°", lat, lon);
        boolean reuseExistingName = appPrefs.getBoolean(KEY_LOC_IS_GPS, false)
                && !activeLocation.name.contains("°")
                && Math.abs(activeLocation.lat - lat) < 0.03
                && Math.abs(activeLocation.lon - lon) < 0.03;
        if (reuseExistingName) {
            name = activeLocation.name;
        }
        dialogs.updateGpsStatus("GPS fix acquired: " + name);
        applyNewLocation(new PlaceLocation(name, lat, lon, tz, ""), true);

        if (!reuseExistingName) {
            resolveCityNameAsync(lat, lon, tz);
        }
    }

    @SuppressWarnings("deprecation")
    private void resolveCityNameAsync(final double lat, final double lon, final double tz) {
        if (!Geocoder.isPresent()) return;
        executor.execute(() -> {
            try {
                Geocoder geo = new Geocoder(MainActivity.this, Locale.getDefault());
                List<Address> list = geo.getFromLocation(lat, lon, 1);
                if (list == null || list.isEmpty()) return;
                Address a = list.get(0);
                String city = a.getLocality();
                if (city == null || city.trim().isEmpty()) city = a.getSubAdminArea();
                if (city == null || city.trim().isEmpty()) city = a.getAdminArea();
                String cc = a.getCountryCode();
                if (city == null || city.trim().isEmpty()) return;
                final String resolved = (cc != null && !cc.trim().isEmpty())
                        ? city.trim() + ", " + cc.trim() : city.trim();
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (Math.abs(activeLocation.lat - lat) < 0.002 && Math.abs(activeLocation.lon - lon) < 0.002) {
                        activeLocation = new PlaceLocation(resolved, lat, lon, tz, "");
                        repo.saveActiveLocation(activeLocation);
                        appPrefs.edit().putBoolean(KEY_LOC_IS_GPS, true).apply();
                        lastTopBarSubtitleStr = "";
                        updateHeaderTelemetry();
                        tabCache[SkyCatalog.TAB_WEATHER] = null;
                        if (activeTab == SkyCatalog.TAB_WEATHER) {
                            showActiveTab(false);
                        }
                    }
                });
            } catch (Exception ignored) {
            }
        });
    }

    @Override
    public void onLocationStatus(String message) {
        if (isFinishing() || isDestroyed()) return;
        gpsFetching = false;
        gpsStatusMessage = message;
        updateHeaderTelemetry();
        dialogs.updateGpsStatus(message);
        tabCache[SkyCatalog.TAB_WEATHER] = null;
        if (activeTab == SkyCatalog.TAB_WEATHER) {
            showActiveTab(false);
        }
    }

    private ArrayAdapter<String> themedSpinnerAdapter(String[] items) {
        return new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(theme.textPrimary);
                    tv.setTextSize(13.5f);
                    tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    tv.setPadding(SkyTheme.dp(MainActivity.this, 12), 0, SkyTheme.dp(MainActivity.this, 12), 0);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(theme.textPrimary);
                    tv.setBackgroundColor(theme.bgElevated);
                    tv.setTextSize(14f);
                    int p = SkyTheme.dp(MainActivity.this, 14);
                    tv.setPadding(p, p, p, p);
                }
                return v;
            }
        };
    }

    @Override
    public void onLocateOnStarMap(String objectName) {
        starSelectedName = objectName;
        tabCache[SkyCatalog.TAB_STARMAP] = null;
        switchTab(SkyCatalog.TAB_STARMAP);
    }

    @Override
    public void onFocusIn3D(String bodyName) {
        solarLockedBody = bodyName != null ? bodyName : "Sun";
        tabCache[SkyCatalog.TAB_SOLAR3D] = null;
        switchTab(SkyCatalog.TAB_SOLAR3D);
    }

    @Override
    public void onZodiacSignPicked(String signName) {
        selectedHoroscopeSign = signName;
        tabCache[SkyCatalog.TAB_ASTROLOGY] = null;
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
        et.setHintTextColor(theme.textDim);
        et.setTextColor(theme.textPrimary);
        et.setTextSize(13f);
        et.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        SkyViewHelpers.applyTabularNumerals(et);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setBackground(theme.innerDrawable(this));
        int px = SkyTheme.dp(this, 10);
        int py = SkyTheme.dp(this, 9);
        et.setPadding(px, py, px, py);
        et.setMinHeight(SkyTheme.dp(this, 48));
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

    private void addTopMargin(View v, int dp) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (lp == null) {
            lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        lp.topMargin = SkyTheme.dp(this, dp);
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
