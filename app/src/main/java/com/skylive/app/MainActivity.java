package com.skylive.app;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ComponentCallbacks2;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.StrictMode;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.data.SkyRepository;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.WeatherModel;
import com.skylive.app.ui.AnimatedWeatherHeroView;
import com.skylive.app.ui.HourlyChartView;
import com.skylive.app.ui.SkyIconView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SolarSystemView;
import com.skylive.app.ui.StarMapView;
import com.skylive.app.ui.tabs.AstrologyTabController;
import com.skylive.app.ui.tabs.OverviewTabController;
import com.skylive.app.ui.tabs.TabHostBridge;
import com.skylive.app.ui.tabs.ToolsTabController;
import com.skylive.app.ui.tabs.WeatherTabController;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lean lifecycle, navigation, WindowInsets, state preservation, and telemetry coordinator
 * delegating each tab UI to modular controllers in com.skylive.app.ui.tabs.
 */
public class MainActivity extends Activity implements SkyDialogs.Host, LocationHelper.Callback, TabHostBridge {

    private static final String PREFS_NAME = "skylive_prefs_v1";
    private static final String KEY_AMOLED_BLACK = "amoled_black";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_LOC_IS_GPS = "loc_is_gps";

    private static final String STATE_TAB = "state_tab";
    private static final String STATE_SCROLL_Y = "state_scroll_y";
    private static final String STATE_FC_DAYS = "state_fc_days";
    private static final String STATE_HOURLY_MODE = "state_hourly_mode";
    private static final String STATE_STAR_OFFSET = "state_star_offset";
    private static final String STATE_STAR_SEL = "state_star_sel";
    private static final String STATE_JUP_OFFSET = "state_jup_offset";
    private static final String STATE_MINOR_FILTER = "state_minor_filter";
    private static final String STATE_MINOR_SORT = "state_minor_sort";
    private static final String STATE_SIDEREAL = "state_sidereal";
    private static final String STATE_ASPECTS = "state_aspects";
    private static final String STATE_HOROSCOPE = "state_horoscope";
    private static final String STATE_SOLAR_BODY = "state_solar_body";
    private static final String STATE_BIRTH_Y = "state_birth_y";
    private static final String STATE_BIRTH_M = "state_birth_m";
    private static final String STATE_BIRTH_D = "state_birth_d";
    private static final String STATE_SCOPE_AP = "state_scope_ap";
    private static final String STATE_SCOPE_FL = "state_scope_fl";
    private static final String STATE_SCOPE_EP = "state_scope_ep";
    private static final String STATE_SCOPE_AFOV = "state_scope_afov";
    private static final String STATE_SCOPE_BARLOW = "state_scope_barlow";
    private static final String STATE_SCOPE_TARGET = "state_scope_target";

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
    private HourlyChartView.Mode hourlyMode = HourlyChartView.Mode.TEMP;
    private int forecastDays = 7;

    private int starTimeOffsetMin = 0;
    private boolean starAnimating = false;
    private String starSelectedName = null;
    private float jupiterOffsetHours = 0f;

    private int minorFilter = 0;
    private int minorSort = 0;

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

    // Scaffold & M3 Header / Adaptive Container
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
    private int[] tabScrollY = new int[TAB_NAMES.length];

    private TextView topBarSubtitleTv;
    private String lastTopBarSubtitleStr = "";
    private View skyStatusDot;
    private TextView telemetryTopLine;
    private TextView heroLiveBadgeTv;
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
    private int lastDotColor = 0;
    private Boolean lastLiveBadgeCached = null;

    private TextView sunLiveAltAzTv;
    private TextView moonLiveAltAzTv;
    private final List<TextView> planetAltTvs = new ArrayList<>();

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
                starMapView.setState(activeLocation, simUtcMs(), starSelectedName);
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
                    starMapView.setState(activeLocation, simUtcMs(), starSelectedName);
                    updateStarSelectedReadout();
                }
            }
            mainHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                    .detectNetwork()
                    .penaltyLog()
                    .build());
            StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build());
        }

        super.onCreate(savedInstanceState);
        executor = Executors.newFixedThreadPool(3);
        mainHandler = new Handler(Looper.getMainLooper());
        appPrefs = getApplicationContext().getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        repo = new SkyRepository(this);
        locationHelper = new LocationHelper(this, mainHandler, this);
        dialogs = new SkyDialogs(this, repo, executor, mainHandler, this);

        restoreState(savedInstanceState);

        activeLocation = repo.loadActiveLocation();
        useFahrenheit = repo.isFahrenheit();
        weatherModel = repo.getWeatherModel();
        bortleClass = repo.getBortleClass();
        String savedMode = appPrefs.getString(KEY_THEME_MODE, null);
        themeMode = SkyTheme.resolveMode(savedMode, appPrefs.getBoolean(KEY_AMOLED_BLACK, false));
        theme = new SkyTheme(repo.isNightVision(), themeMode);

        weatherData = AstronomyMath.buildFallbackWeather(activeLocation, getObserverUtcMs());
        aqiData = AstronomyMath.buildFallbackAqi();
        issData = AstronomyMath.computeIssFallback(System.currentTimeMillis());

        buildScaffold();
        applySystemBars();
        showActiveTab(false);
        updateBackCallback();
        loadCacheThenRefreshFeeds();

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

    private void restoreState(Bundle b) {
        if (b == null) return;
        activeTab = Math.max(0, Math.min(TAB_NAMES.length - 1, b.getInt(STATE_TAB, SkyCatalog.TAB_OVERVIEW)));
        int[] sc = b.getIntArray(STATE_SCROLL_Y);
        if (sc != null && sc.length == TAB_NAMES.length) tabScrollY = sc;
        forecastDays = b.getInt(STATE_FC_DAYS, 7);
        int hm = b.getInt(STATE_HOURLY_MODE, 0);
        HourlyChartView.Mode[] modes = HourlyChartView.Mode.values();
        if (hm >= 0 && hm < modes.length) hourlyMode = modes[hm];
        starTimeOffsetMin = b.getInt(STATE_STAR_OFFSET, 0);
        starSelectedName = b.getString(STATE_STAR_SEL, null);
        jupiterOffsetHours = b.getFloat(STATE_JUP_OFFSET, 0f);
        minorFilter = b.getInt(STATE_MINOR_FILTER, 0);
        minorSort = b.getInt(STATE_MINOR_SORT, 0);
        siderealZodiac = b.getBoolean(STATE_SIDEREAL, false);
        showAspectChords = b.getBoolean(STATE_ASPECTS, true);
        String hs = b.getString(STATE_HOROSCOPE, null);
        if (hs != null) selectedHoroscopeSign = hs;
        String sb = b.getString(STATE_SOLAR_BODY, null);
        if (sb != null) solarLockedBody = sb;
        birthYear = b.getInt(STATE_BIRTH_Y, 1998);
        birthMonth = b.getInt(STATE_BIRTH_M, 7);
        birthDay = b.getInt(STATE_BIRTH_D, 15);
        scopeAperture = b.getInt(STATE_SCOPE_AP, 200);
        scopeFocal = b.getInt(STATE_SCOPE_FL, 1200);
        eyepieceFocal = b.getInt(STATE_SCOPE_EP, 10);
        eyepieceAfov = b.getInt(STATE_SCOPE_AFOV, 68);
        scopeBarlow = b.getInt(STATE_SCOPE_BARLOW, 1);
        String st = b.getString(STATE_SCOPE_TARGET, null);
        if (st != null) scopeTarget = st;
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (mainScroll != null) {
            tabScrollY[activeTab] = mainScroll.getScrollY();
        }
        out.putInt(STATE_TAB, activeTab);
        out.putIntArray(STATE_SCROLL_Y, tabScrollY);
        out.putInt(STATE_FC_DAYS, forecastDays);
        out.putInt(STATE_HOURLY_MODE, hourlyMode.ordinal());
        out.putInt(STATE_STAR_OFFSET, starTimeOffsetMin);
        out.putString(STATE_STAR_SEL, starSelectedName);
        out.putFloat(STATE_JUP_OFFSET, jupiterOffsetHours);
        out.putInt(STATE_MINOR_FILTER, minorFilter);
        out.putInt(STATE_MINOR_SORT, minorSort);
        out.putBoolean(STATE_SIDEREAL, siderealZodiac);
        out.putBoolean(STATE_ASPECTS, showAspectChords);
        out.putString(STATE_HOROSCOPE, selectedHoroscopeSign);
        out.putString(STATE_SOLAR_BODY, solarLockedBody);
        out.putInt(STATE_BIRTH_Y, birthYear);
        out.putInt(STATE_BIRTH_M, birthMonth);
        out.putInt(STATE_BIRTH_D, birthDay);
        out.putInt(STATE_SCOPE_AP, scopeAperture);
        out.putInt(STATE_SCOPE_FL, scopeFocal);
        out.putInt(STATE_SCOPE_EP, eyepieceFocal);
        out.putInt(STATE_SCOPE_AFOV, eyepieceAfov);
        out.putInt(STATE_SCOPE_BARLOW, scopeBarlow);
        out.putString(STATE_SCOPE_TARGET, scopeTarget);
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
    protected void onStop() {
        if (locationHelper != null) locationHelper.cancelPending();
        super.onStop();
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

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            for (int i = 0; i < tabCache.length; i++) {
                if (i != activeTab) tabCache[i] = null;
            }
        }
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                && keyCode == KeyEvent.KEYCODE_BACK
                && !event.isCanceled()
                && activeTab != SkyCatalog.TAB_OVERVIEW) {
            switchTab(SkyCatalog.TAB_OVERVIEW);
            return true;
        }
        return super.onKeyUp(keyCode, event);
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
                try {
                    activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                            (android.window.OnBackInvokedCallback) cb);
                } catch (Throwable ignored) {
                }
            }
        }

        static void unregister(Activity activity, Object cb) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && cb instanceof android.window.OnBackInvokedCallback) {
                try {
                    activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                            (android.window.OnBackInvokedCallback) cb);
                } catch (Throwable ignored) {
                }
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
        if (isResumed) mainHandler.postDelayed(liveClockRunnable, 1000L);
    }

    private void stopLiveClockTicker() {
        mainHandler.removeCallbacks(liveClockRunnable);
    }

    @SuppressWarnings("deprecation")
    private void applySystemBars() {
        if (getWindow() == null) return;
        getWindow().setBackgroundDrawable(new ColorDrawable(theme.bgRoot));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            getWindow().setAttributes(lp);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        boolean lightBars = theme.lightTheme && !theme.nightVision;
        int lightFlagsR = lightBars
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
            if (lightBars && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (lightBars && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);
        }
    }

    private void buildScaffold() {
        for (int i = 0; i < tabCache.length; i++) tabCache[i] = null;
        lastTopBarSubtitleStr = "";
        lastTopLineStr = "";
        lastDotColor = 0;
        lastLiveBadgeCached = null;
        topBarSubtitleTv = null;
        telemetryTopLine = null;
        heroLiveBadgeTv = null;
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

        headerWrap = new LinearLayout(this);
        headerWrap.setOrientation(LinearLayout.VERTICAL);
        headerWrap.setBackgroundColor(theme.bgHeader);

        int hp = SkyTheme.dp(this, SkyTheme.SCREEN_PADDING_DP);

        LinearLayout topAppBar = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        topAppBar.setMinimumHeight(SkyTheme.dp(this, 64));
        topAppBar.setPadding(hp, SkyTheme.dp(this, 6), SkyTheme.dp(this, 4), SkyTheme.dp(this, 4));

        LinearLayout brandGroup = SkyViewHelpers.horizontalRow(this, Gravity.CENTER_VERTICAL);
        brandGroup.setMinimumHeight(SkyTheme.dp(this, 48));
        brandGroup.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        brandGroup.setBackground(theme.interactivePillDrawable(this, Color.TRANSPARENT, 0));
        brandGroup.setOnClickListener(v -> {
            hapticTick(v);
            dialogs.showLocationPicker();
        });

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
        logoBadge.addView(brandLogo, new FrameLayout.LayoutParams(logoInner, logoInner, Gravity.CENTER));
        brandGroup.addView(logoBadge, new LinearLayout.LayoutParams(iconSz, iconSz));

        LinearLayout brandLabels = new LinearLayout(this);
        brandLabels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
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

        FrameLayout searchIcon = topBarVectorButton(Icon.ACTION_SEARCH, "Search Sky & Zodiac");
        searchIcon.setOnClickListener(v -> { hapticTick(v); dialogs.showSearchDialog(); });
        topAppBar.addView(searchIcon);

        FrameLayout locIcon = topBarVectorButton(Icon.LOCATION_PIN, "Observer Location");
        locIcon.setOnClickListener(v -> { hapticTick(v); dialogs.showLocationPicker(); });
        topAppBar.addView(locIcon);

        FrameLayout settingsIcon = topBarVectorButton(Icon.ACTION_SETTINGS, "Theme & Display Settings");
        settingsIcon.setOnClickListener(v -> { hapticTick(v); dialogs.showDisplaySettingsDialog(); });
        topAppBar.addView(settingsIcon);

        headerWrap.addView(topAppBar);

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
            tabItem.setOnClickListener(v -> {
                hapticTick(v);
                switchTab(idx);
            });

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

        // Adaptive max-width wrapper (~700dp centered on wide tablet/desktop/split windows)
        int maxW = SkyTheme.dp(this, 700);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int hostWidth = (screenW > maxW + SkyTheme.dp(this, 32)) ? maxW : FrameLayout.LayoutParams.MATCH_PARENT;
        tabHost = new FrameLayout(this);
        FrameLayout.LayoutParams thLp = new FrameLayout.LayoutParams(
                hostWidth, FrameLayout.LayoutParams.WRAP_CONTENT);
        thLp.gravity = Gravity.CENTER_HORIZONTAL;
        tabHost.setLayoutParams(thLp);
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

    @Override
    public void switchTab(int tabIndex) {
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
            if (smooth) tabScroll.smoothScrollTo(scrollX, 0);
            else tabScroll.scrollTo(scrollX, 0);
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
            View child = tabHost.getChildAt(i);
            child.animate().cancel();
            if (child instanceof ViewGroup) {
                ViewGroup cg = (ViewGroup) child;
                for (int j = 0; j < cg.getChildCount(); j++) {
                    cg.getChildAt(j).animate().cancel();
                }
            }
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
            if (!isFinishing() && !isDestroyed()) mainScroll.scrollTo(0, restoreY);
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
            case SkyCatalog.TAB_WEATHER: WeatherTabController.build(this, container); break;
            case SkyCatalog.TAB_STARMAP: ToolsTabController.buildStarMapTab(this, container); break;
            case SkyCatalog.TAB_SOLAR3D: ToolsTabController.buildSolar3DTab(this, container); break;
            case SkyCatalog.TAB_SPACE_TOOLS: ToolsTabController.buildSpaceToolsTab(this, container); break;
            case SkyCatalog.TAB_CATALOG: ToolsTabController.buildCatalogTab(this, container); break;
            case SkyCatalog.TAB_ASTROLOGY: AstrologyTabController.build(this, container); break;
            case SkyCatalog.TAB_OVERVIEW:
            default: OverviewTabController.build(this, container); break;
        }
        return container;
    }

    /**
     * Stale-while-revalidate startup & location loader:
     * 1) Immediately loads cached disk envelopes on background executor (zero StrictMode main-thread I/O).
     * 2) Silenty fetches live network endpoints and refreshes UI when fresh telemetry arrives.
     */
    private void loadCacheThenRefreshFeeds() {
        final PlaceLocation loc = activeLocation;
        final WeatherModel model = weatherModel;
        executor.execute(() -> {
            final WeatherData cachedW = repo.loadCachedWeather(loc, model);
            final AirQualityData cachedAq = repo.loadCachedAqi(loc);
            final IssTelemetry cachedIss = repo.loadCachedIss();
            final double cachedKp = repo.loadCachedNoaaKp();
            if (cachedW != null || cachedAq != null || cachedIss != null || cachedKp >= 0.0) {
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed() || !loc.key().equals(activeLocation.key())) return;
                    if (cachedW != null) weatherData = cachedW;
                    if (cachedAq != null) aqiData = cachedAq;
                    if (cachedIss != null) issData = cachedIss;
                    if (cachedKp >= 0.0) liveNoaaKp = cachedKp;
                    updateHeaderTelemetry();
                    tabCache[SkyCatalog.TAB_WEATHER] = null;
                    tabCache[SkyCatalog.TAB_SPACE_TOOLS] = null;
                    if (activeTab == SkyCatalog.TAB_WEATHER
                            || activeTab == SkyCatalog.TAB_SPACE_TOOLS) {
                        showActiveTab(false);
                    }
                });
            }
            fetchLiveNetworkIntoUi(loc, model);
        });
    }

    @Override
    public void refreshAllLiveFeeds() {
        final PlaceLocation loc = activeLocation;
        final WeatherModel model = weatherModel;
        executor.execute(() -> fetchLiveNetworkIntoUi(loc, model));
    }

    private void fetchLiveNetworkIntoUi(PlaceLocation loc, WeatherModel model) {
        WeatherData w = repo.fetchWeather(loc, model);
        AirQualityData aq = repo.fetchAirQuality(loc);
        IssTelemetry iss = repo.fetchIssLive();
        double kp = repo.fetchLatestNoaaKp();
        mainHandler.post(() -> {
            if (isFinishing() || isDestroyed() || !loc.key().equals(activeLocation.key())) return;
            weatherData = w;
            aqiData = aq;
            issData = iss;
            if (kp >= 0.0) liveNoaaKp = kp;
            updateHeaderTelemetry();
            tabCache[SkyCatalog.TAB_WEATHER] = null;
            tabCache[SkyCatalog.TAB_SPACE_TOOLS] = null;
            if (activeTab == SkyCatalog.TAB_WEATHER
                    || activeTab == SkyCatalog.TAB_SPACE_TOOLS) {
                showActiveTab(false);
            }
        });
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
        if (heroLiveBadgeTv != null && weatherData != null) {
            boolean isCached = weatherData.fallback && weatherData.cachedFromDisk;
            if (lastLiveBadgeCached == null || lastLiveBadgeCached.booleanValue() != isCached) {
                lastLiveBadgeCached = isCached;
                int fg = isCached ? theme.accentAmber : theme.accentEmerald;
                heroLiveBadgeTv.setText(isCached ? "CACHED" : "LIVE");
                heroLiveBadgeTv.setTextColor(fg);
                heroLiveBadgeTv.setBackground(theme.pillDrawable(this, (0x26 << 24) | (fg & 0x00FFFFFF), 0));
            }
        }
        if (skyStatusDot != null && dotColor != lastDotColor) {
            lastDotColor = dotColor;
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
            String mStr = AstronomyMath.wmoSymbol(weatherData.weatherCode) + " "
                    + AstronomyMath.wmoLabel(weatherData.weatherCode)
                    + " · " + weatherData.cloudCoverPct + "% · "
                    + Math.round(weatherData.windSpeedKmh) + " km/h";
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

    // ==================== LOCATION, DIALOG & TAB BRIDGE CALLBACKS ====================

    @Override public PlaceLocation getActiveLocation() { return activeLocation; }
    @Override public long getObserverUtcMs() { return System.currentTimeMillis(); }
    @Override public SkyTheme getSkyTheme() { return theme; }
    @Override public SkyTheme.Mode getThemeMode() { return themeMode; }
    @Override public boolean isNightVision() { return theme.nightVision; }
    @Override public boolean isFahrenheit() { return useFahrenheit; }

    @Override
    public void onThemeModeChanged(SkyTheme.Mode mode) {
        themeMode = mode;
        appPrefs.edit()
                .putString(KEY_THEME_MODE, mode.name())
                .putBoolean(KEY_AMOLED_BLACK, mode == SkyTheme.Mode.AMOLED_BLACK)
                .apply();
        theme = new SkyTheme(theme.nightVision, themeMode);
        hapticTick(rootShell);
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
        hapticTick(rootShell);
        rebuildAll();
    }

    @Override
    public void onTempUnitToggled() {
        useFahrenheit = !useFahrenheit;
        repo.setFahrenheit(useFahrenheit);
        hapticTick(rootShell);
        rebuildAll();
    }

    @Override
    public void onLocationSelected(PlaceLocation loc) {
        if (loc != null) repo.addRecentSearch(loc);
        applyNewLocation(loc, false);
    }

    private void applyNewLocation(PlaceLocation loc, boolean fromGps) {
        if (isFinishing() || isDestroyed()) return;
        activeLocation = loc;
        repo.saveActiveLocation(loc);
        appPrefs.edit().putBoolean(KEY_LOC_IS_GPS, fromGps).apply();
        weatherData = AstronomyMath.buildFallbackWeather(loc, getObserverUtcMs());
        rebuildAll();
        loadCacheThenRefreshFeeds();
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
        if (reuseExistingName) name = activeLocation.name;

        dialogs.updateGpsStatus("GPS fix acquired: " + name);
        applyNewLocation(new PlaceLocation(name, lat, lon, tz, ""), true);
        if (!reuseExistingName) resolveCityNameAsync(lat, lon, tz);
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
                PlaceLocation norm = SkyRepository.normalizePlace(
                        city.trim(),
                        a.getAdminArea(),
                        cc,
                        lat,
                        lon,
                        TimeZone.getDefault().getID());
                final String resolved = norm.name;
                final double resolvedTz = norm.tzHours;
                final String resolvedTzName = norm.tzName;
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (Math.abs(activeLocation.lat - lat) < 0.002 && Math.abs(activeLocation.lon - lon) < 0.002) {
                        activeLocation = new PlaceLocation(resolved, lat, lon, resolvedTz, resolvedTzName);
                        repo.saveActiveLocation(activeLocation);
                        appPrefs.edit().putBoolean(KEY_LOC_IS_GPS, true).apply();
                        lastTopBarSubtitleStr = "";
                        updateHeaderTelemetry();
                        tabCache[SkyCatalog.TAB_OVERVIEW] = null;
                        tabCache[SkyCatalog.TAB_WEATHER] = null;
                        if (activeTab == SkyCatalog.TAB_OVERVIEW || activeTab == SkyCatalog.TAB_WEATHER) {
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
        if (activeTab == SkyCatalog.TAB_WEATHER) showActiveTab(false);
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

    @Override
    public ArrayAdapter<String> themedSpinnerAdapter(String[] items) {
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
    public void hapticTick(View view) {
        View target = view != null ? view : rootShell;
        if (target != null) {
            target.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
    }

    // ==================== TabHostBridge ACCESSORS ====================
    @Override public Activity activity() { return this; }
    @Override public SkyTheme theme() { return theme; }
    @Override public SkyRepository repo() { return repo; }
    @Override public SkyDialogs dialogs() { return dialogs; }
    @Override public PlaceLocation activeLocation() { return activeLocation; }
    @Override public long observerUtcMs() { return getObserverUtcMs(); }
    @Override public long simUtcMs() { return getObserverUtcMs() + starTimeOffsetMin * 60000L; }
    @Override public WeatherData weather() { return weatherData; }
    @Override public AirQualityData aqi() { return aqiData; }
    @Override public IssTelemetry iss() { return issData; }
    @Override public double liveNoaaKp() { return liveNoaaKp; }
    @Override public boolean isResumed() { return isResumed; }
    @Override public int activeTab() { return activeTab; }
    @Override public WeatherModel weatherModel() { return weatherModel; }
    @Override public void setWeatherModel(WeatherModel m) { this.weatherModel = m; }
    @Override public HourlyChartView.Mode hourlyMode() { return hourlyMode; }
    @Override public void setHourlyMode(HourlyChartView.Mode m) { this.hourlyMode = m; }
    @Override public int forecastDays() { return forecastDays; }
    @Override public void setForecastDays(int days) { this.forecastDays = days; }
    @Override public int starTimeOffsetMin() { return starTimeOffsetMin; }
    @Override public void setStarTimeOffsetMin(int offsetMin) { this.starTimeOffsetMin = offsetMin; }
    @Override public boolean isStarAnimating() { return starAnimating; }
    @Override public void setStarAnimating(boolean animating) { this.starAnimating = animating; }
    @Override public String starSelectedName() { return starSelectedName; }
    @Override public void setStarSelectedName(String name) { this.starSelectedName = name; }
    @Override public float jupiterOffsetHours() { return jupiterOffsetHours; }
    @Override public void setJupiterOffsetHours(float h) { this.jupiterOffsetHours = h; }
    @Override public int minorFilter() { return minorFilter; }
    @Override public void setMinorFilter(int f) { this.minorFilter = f; }
    @Override public int minorSort() { return minorSort; }
    @Override public void setMinorSort(int s) { this.minorSort = s; }
    @Override public boolean isSiderealZodiac() { return siderealZodiac; }
    @Override public void setSiderealZodiac(boolean sid) { this.siderealZodiac = sid; }
    @Override public boolean showAspectChords() { return showAspectChords; }
    @Override public void setShowAspectChords(boolean show) { this.showAspectChords = show; }
    @Override public String selectedHoroscopeSign() { return selectedHoroscopeSign; }
    @Override public void setSelectedHoroscopeSign(String sign) { this.selectedHoroscopeSign = sign; }
    @Override public String solarLockedBody() { return solarLockedBody; }
    @Override public void setSolarLockedBody(String body) { this.solarLockedBody = body; }
    @Override public int birthYear() { return birthYear; }
    @Override public int birthMonth() { return birthMonth; }
    @Override public int birthDay() { return birthDay; }
    @Override public void setBirthDate(int y, int m, int d) { birthYear = y; birthMonth = m; birthDay = d; }
    @Override public int scopeAperture() { return scopeAperture; }
    @Override public int scopeFocal() { return scopeFocal; }
    @Override public int eyepieceFocal() { return eyepieceFocal; }
    @Override public int eyepieceAfov() { return eyepieceAfov; }
    @Override public int scopeBarlow() { return scopeBarlow; }
    @Override public String scopeTarget() { return scopeTarget; }
    @Override public void setScopeParams(int ap, int fl, int ep, int afov, int barlow, String target) {
        scopeAperture = ap; scopeFocal = fl; eyepieceFocal = ep; eyepieceAfov = afov;
        scopeBarlow = barlow; scopeTarget = target;
    }
    @Override public int bortleClass() { return bortleClass; }
    @Override public void setBortleClass(int cls) { this.bortleClass = cls; }
    @Override public boolean gpsFetching() { return gpsFetching; }
    @Override public String gpsStatusMessage() { return gpsStatusMessage; }
    @Override public boolean hasLocationPermission() { return locationHelper.hasLocationPermission(); }

    @Override
    public void bindOverviewLiveViews(
            View dot, TextView topLine, TextView liveBadgeTv,
            TextView wTemp, TextView wMeta, TextView skyIdx,
            TextView sAlt, TextView lstTv,
            TextView srTv, TextView noonTv, TextView ssTv, TextView aqiTv,
            TextView sunAltAz, TextView moonAltAz, List<TextView> planets) {
        this.skyStatusDot = dot;
        this.telemetryTopLine = topLine;
        this.heroLiveBadgeTv = liveBadgeTv;
        this.heroWeatherTempTv = wTemp;
        this.heroWeatherMetaTv = wMeta;
        this.heroSkyIndexBadgeTv = skyIdx;
        this.heroSunAltTv = sAlt;
        this.heroLstTv = lstTv;
        this.heroSunriseTv = srTv;
        this.heroNoonTv = noonTv;
        this.heroSunsetTv = ssTv;
        this.heroAqiTv = aqiTv;
        this.sunLiveAltAzTv = sunAltAz;
        this.moonLiveAltAzTv = moonAltAz;
        this.planetAltTvs.clear();
        if (planets != null) this.planetAltTvs.addAll(planets);
    }

    @Override
    public void onOverviewTelemetryBound() {
        lastTopLineStr = "";
        lastDotColor = 0;
        lastLiveBadgeCached = null;
        updateHeaderTelemetry();
        updateOverviewLivePositions();
    }

    @Override public void bindWeatherHeroView(AnimatedWeatherHeroView view) { this.weatherHeroView = view; }
    @Override public void bindSolarSystemView(SolarSystemView view) { this.solarSystemView = view; }
    @Override public void bindStarMapViews(StarMapView view, TextView selectedTv, TextView offsetTv) {
        this.starMapView = view;
        this.starMapSelectedTv = selectedTv;
        this.starMapOffsetTv = offsetTv;
    }

    @Override
    public void startStarAnimation() {
        mainHandler.removeCallbacks(starAnimRunnable);
        mainHandler.post(starAnimRunnable);
    }

    @Override
    public void stopStarAnimation() {
        starAnimating = false;
        mainHandler.removeCallbacks(starAnimRunnable);
    }

    @Override
    public void updateStarSelectedReadout() {
        if (starMapSelectedTv == null) return;
        if (starSelectedName == null) {
            starMapSelectedTv.setText("Tap any planet, Messier object, comet, or radiant on the sky dome.");
            return;
        }
        CelestialObject obj = SkyCatalog.findObjectByName(starSelectedName);
        if (obj == null) return;
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                obj.raDeg, obj.decDeg, activeLocation.lat, activeLocation.lon, simUtcMs());
        starMapSelectedTv.setText(String.format(Locale.US, "%s · Alt %.1f° · Az %.0f° (%s)\nRA %s · Dec %s",
                obj.name, hz.altDeg, hz.azDeg, hz.compass, obj.raStr, obj.decStr));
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
