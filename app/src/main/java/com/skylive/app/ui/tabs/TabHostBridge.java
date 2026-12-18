package com.skylive.app.ui.tabs;

import android.app.Activity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.skylive.app.SkyDialogs;
import com.skylive.app.data.SkyRepository;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.WeatherModel;
import com.skylive.app.ui.AnimatedWeatherHeroView;
import com.skylive.app.ui.HourlyChartView;
import com.skylive.app.ui.SkyTheme;
import com.skylive.app.ui.SolarSystemView;
import com.skylive.app.ui.StarMapView;

import java.util.List;

/**
 * Clean non-static bridge connecting modular tab controllers to MainActivity state and lifecycle.
 */
public interface TabHostBridge {
    Activity activity();
    SkyTheme theme();
    SkyRepository repo();
    SkyDialogs dialogs();
    PlaceLocation activeLocation();
    long observerUtcMs();
    long simUtcMs();
    WeatherData weather();
    AirQualityData aqi();
    IssTelemetry iss();
    double liveNoaaKp();
    boolean isResumed();
    int activeTab();
    boolean isFahrenheit();

    WeatherModel weatherModel();
    void setWeatherModel(WeatherModel m);
    HourlyChartView.Mode hourlyMode();
    void setHourlyMode(HourlyChartView.Mode m);
    int forecastDays();
    void setForecastDays(int days);

    int starTimeOffsetMin();
    void setStarTimeOffsetMin(int offsetMin);
    boolean isStarAnimating();
    void setStarAnimating(boolean animating);
    String starSelectedName();
    void setStarSelectedName(String name);
    float jupiterOffsetHours();
    void setJupiterOffsetHours(float h);

    int minorFilter();
    void setMinorFilter(int f);
    int minorSort();
    void setMinorSort(int s);

    boolean isSiderealZodiac();
    void setSiderealZodiac(boolean sid);
    boolean showAspectChords();
    void setShowAspectChords(boolean show);
    String selectedHoroscopeSign();
    void setSelectedHoroscopeSign(String sign);
    String solarLockedBody();
    void setSolarLockedBody(String body);

    int birthYear();
    int birthMonth();
    int birthDay();
    void setBirthDate(int y, int m, int d);

    int scopeAperture();
    int scopeFocal();
    int eyepieceFocal();
    int eyepieceAfov();
    int scopeBarlow();
    String scopeTarget();
    void setScopeParams(int ap, int fl, int ep, int afov, int barlow, String target);

    int bortleClass();
    void setBortleClass(int cls);

    boolean gpsFetching();
    String gpsStatusMessage();
    boolean hasLocationPermission();

    void onRequestGpsLocation();
    void refreshAllLiveFeeds();
    void switchTab(int tabIndex);
    void onLocateOnStarMap(String objectName);
    void onFocusIn3D(String bodyName);
    void hapticTick(View view);
    ArrayAdapter<String> themedSpinnerAdapter(String[] items);

    void bindOverviewLiveViews(
            View skyStatusDot, TextView telemetryTopLine, TextView heroLiveBadgeTv,
            TextView heroWeatherTempTv, TextView heroWeatherMetaTv, TextView heroSkyIndexBadgeTv,
            TextView heroSunAltTv, TextView heroLstTv,
            TextView heroSunriseTv, TextView heroNoonTv, TextView heroSunsetTv, TextView heroAqiTv,
            TextView sunAltAzTv, TextView moonAltAzTv, List<TextView> planetAltTvs);

    void bindWeatherHeroView(AnimatedWeatherHeroView view);
    void bindSolarSystemView(SolarSystemView view);
    void bindStarMapViews(StarMapView view, TextView selectedTv, TextView offsetTv);
    void updateStarSelectedReadout();
    void startStarAnimation();
    void stopStarAnimation();
    void onOverviewTelemetryBound();
}
