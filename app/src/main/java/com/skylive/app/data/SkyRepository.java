package com.skylive.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.DailyPoint;
import com.skylive.app.model.SkyModels.HourlyPoint;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.WeatherModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-SDK HttpURLConnection + org.json repository for Open-Meteo Forecast,
 * CAMS Air Quality, Open-Meteo Geocoding, WhereTheISS.at, and NOAA SWPC Kp telemetry,
 * with SharedPreferences offline caching and multi-city persistence.
 */
public final class SkyRepository {

    private static final String PREFS = "skylive_prefs_v1";
    private static final String KEY_ACTIVE_LOC = "active_loc";
    private static final String KEY_SAVED_PLACES = "saved_places";
    private static final String KEY_FAHRENHEIT = "use_fahrenheit";
    private static final String KEY_NIGHT_VISION = "night_vision";
    private static final String KEY_LIVE_CLOCK = "use_live_clock";
    private static final String KEY_MODEL = "weather_model";
    private static final String KEY_BORTLE = "bortle_class";

    private static final int TIMEOUT_MS = 10_000;
    private static final int MAX_SAVED_PLACES = 8;

    private final SharedPreferences prefs;

    public SkyRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public PlaceLocation loadActiveLocation() {
        String raw = prefs.getString(KEY_ACTIVE_LOC, null);
        if (raw != null) {
            try {
                JSONObject o = new JSONObject(raw);
                return new PlaceLocation(
                        o.optString("name", "Greenwich, UK"),
                        o.optDouble("lat", 51.4769),
                        o.optDouble("lon", 0.0),
                        o.optDouble("tz", 0.0),
                        o.optString("tzName", "UTC")
                );
            } catch (Exception ignored) {
            }
        }
        return SkyCatalog.LOCATION_PRESETS.get(0);
    }

    public boolean hasChosenLocation() {
        return prefs.contains(KEY_ACTIVE_LOC);
    }

    public void saveActiveLocation(PlaceLocation loc) {
        try {
            JSONObject o = new JSONObject();
            o.put("name", loc.name);
            o.put("lat", loc.lat);
            o.put("lon", loc.lon);
            o.put("tz", loc.tzHours);
            o.put("tzName", loc.tzName);
            prefs.edit().putString(KEY_ACTIVE_LOC, o.toString()).apply();
            addSavedPlace(loc);
        } catch (Exception ignored) {
        }
    }

    public List<PlaceLocation> loadSavedPlaces() {
        List<PlaceLocation> out = new ArrayList<>();
        String raw = prefs.getString(KEY_SAVED_PLACES, null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    out.add(new PlaceLocation(
                            o.getString("name"),
                            o.getDouble("lat"),
                            o.getDouble("lon"),
                            o.getDouble("tz"),
                            o.optString("tzName", "")
                    ));
                }
            } catch (Exception ignored) {
            }
        }
        if (out.isEmpty()) {
            out.add(SkyCatalog.LOCATION_PRESETS.get(0));
            out.add(SkyCatalog.LOCATION_PRESETS.get(1));
            out.add(SkyCatalog.LOCATION_PRESETS.get(4));
        }
        return out;
    }

    public void addSavedPlace(PlaceLocation loc) {
        List<PlaceLocation> current = loadSavedPlaces();
        List<PlaceLocation> updated = new ArrayList<>();
        updated.add(loc);
        for (PlaceLocation p : current) {
            if (!p.key().equals(loc.key()) && updated.size() < MAX_SAVED_PLACES) {
                updated.add(p);
            }
        }
        savePlacesList(updated);
    }

    public void removeSavedPlace(PlaceLocation loc) {
        List<PlaceLocation> current = loadSavedPlaces();
        List<PlaceLocation> updated = new ArrayList<>();
        for (PlaceLocation p : current) {
            if (!p.key().equals(loc.key())) {
                updated.add(p);
            }
        }
        savePlacesList(updated);
    }

    private void savePlacesList(List<PlaceLocation> places) {
        try {
            JSONArray arr = new JSONArray();
            for (PlaceLocation p : places) {
                JSONObject o = new JSONObject();
                o.put("name", p.name);
                o.put("lat", p.lat);
                o.put("lon", p.lon);
                o.put("tz", p.tzHours);
                o.put("tzName", p.tzName);
                arr.put(o);
            }
            prefs.edit().putString(KEY_SAVED_PLACES, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public boolean isFahrenheit() {
        return prefs.getBoolean(KEY_FAHRENHEIT, false);
    }

    public void setFahrenheit(boolean f) {
        prefs.edit().putBoolean(KEY_FAHRENHEIT, f).apply();
    }

    public boolean isNightVision() {
        return prefs.getBoolean(KEY_NIGHT_VISION, false);
    }

    public void setNightVision(boolean nv) {
        prefs.edit().putBoolean(KEY_NIGHT_VISION, nv).apply();
    }

    public boolean isLiveClock() {
        return prefs.getBoolean(KEY_LIVE_CLOCK, true);
    }

    public void setLiveClock(boolean live) {
        prefs.edit().putBoolean(KEY_LIVE_CLOCK, live).apply();
    }

    public int getBortleClass() {
        return prefs.getInt(KEY_BORTLE, 5);
    }

    public void setBortleClass(int cls) {
        prefs.edit().putInt(KEY_BORTLE, Math.max(1, Math.min(9, cls))).apply();
    }

    public WeatherModel getWeatherModel() {
        String name = prefs.getString(KEY_MODEL, WeatherModel.BEST_MATCH.name());
        try {
            return WeatherModel.valueOf(name);
        } catch (Exception e) {
            return WeatherModel.BEST_MATCH;
        }
    }

    public void setWeatherModel(WeatherModel model) {
        prefs.edit().putString(KEY_MODEL, model.name()).apply();
    }

    public WeatherData fetchWeather(PlaceLocation loc, WeatherModel model) {
        String cacheKey = "cache_weather_" + loc.key() + "_" + model.apiParam;
        try {
            String modelParam = model == WeatherModel.BEST_MATCH ? "" : "&models=" + model.apiParam;
            String url = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&timezone=auto&forecast_days=14"
                            + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,dew_point_2m,is_day,"
                            + "precipitation,weather_code,cloud_cover,surface_pressure,pressure_msl,wind_speed_10m,"
                            + "wind_direction_10m,wind_gusts_10m"
                            + "&hourly=temperature_2m,cloud_cover,precipitation_probability,wind_speed_10m,"
                            + "uv_index,visibility,shortwave_radiation"
                            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,"
                            + "precipitation_probability_max,uv_index_max%s",
                    loc.lat, loc.lon, modelParam);
            String jsonStr = httpGet(url);
            prefs.edit().putString(cacheKey, jsonStr).apply();
            return parseWeatherJson(jsonStr, model.label, false);
        } catch (Exception e) {
            String cached = prefs.getString(cacheKey, null);
            if (cached != null) {
                try {
                    return parseWeatherJson(cached, model.label + " (Cached)", true);
                } catch (Exception ignored) {
                }
            }
            return AstronomyMath.buildFallbackWeather(loc, System.currentTimeMillis());
        }
    }

    public AirQualityData fetchAirQuality(PlaceLocation loc) {
        String cacheKey = "cache_aqi_" + loc.key();
        try {
            String url = String.format(Locale.US,
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f"
                            + "&current=us_aqi,european_aqi,pm2_5,pm10,carbon_monoxide,nitrogen_dioxide,"
                            + "sulphur_dioxide,ozone,dust,aerosol_optical_depth",
                    loc.lat, loc.lon);
            String jsonStr = httpGet(url);
            prefs.edit().putString(cacheKey, jsonStr).apply();
            return parseAqiJson(jsonStr, false);
        } catch (Exception e) {
            String cached = prefs.getString(cacheKey, null);
            if (cached != null) {
                try {
                    return parseAqiJson(cached, true);
                } catch (Exception ignored) {
                }
            }
            return AstronomyMath.buildFallbackAqi();
        }
    }

    public IssTelemetry fetchIssLive() {
        try {
            String jsonStr = httpGet("https://api.wheretheiss.at/v1/satellites/25544");
            JSONObject d = new JSONObject(jsonStr);
            return new IssTelemetry(
                    d.getDouble("latitude"),
                    d.getDouble("longitude"),
                    d.getDouble("altitude"),
                    d.getDouble("velocity"),
                    d.optString("visibility", "daylight"),
                    true
            );
        } catch (Exception e) {
            return AstronomyMath.computeIssFallback(System.currentTimeMillis());
        }
    }

    /**
     * Fetches the latest NOAA SWPC Kp index when online; returns -1 if unavailable.
     */
    public double fetchLatestNoaaKp() {
        try {
            String jsonStr = httpGet("https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json");
            JSONArray arr = new JSONArray(jsonStr);
            if (arr.length() > 1) {
                JSONArray last = arr.getJSONArray(arr.length() - 1);
                return Double.parseDouble(last.getString(1));
            }
        } catch (Exception ignored) {
        }
        return -1.0;
    }

    public List<PlaceLocation> searchCities(String query) throws IOException {
        List<PlaceLocation> results = new ArrayList<>();
        if (query == null || query.trim().length() < 2) return results;
        String url = "https://geocoding-api.open-meteo.com/v1/search?name="
                + URLEncoder.encode(query.trim(), "UTF-8")
                + "&count=8&language=en&format=json";
        String body = httpGet(url);
        try {
            JSONObject root = new JSONObject(body);
            JSONArray arr = root.optJSONArray("results");
            if (arr == null) return results;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.getJSONObject(i);
                String name = c.optString("name", "");
                String admin = c.optString("admin1", "");
                String cc = c.optString("country_code", "");
                StringBuilder label = new StringBuilder(name);
                if (!admin.isEmpty() && !admin.equalsIgnoreCase(name)) label.append(", ").append(admin);
                if (!cc.isEmpty()) label.append(", ").append(cc);
                double lat = c.getDouble("latitude");
                double lon = c.getDouble("longitude");
                double approxTz = Math.round((lon / 15.0) * 2.0) / 2.0;
                results.add(new PlaceLocation(label.toString(), lat, lon, approxTz, ""));
            }
        } catch (Exception ignored) {
        }
        return results;
    }

    private WeatherData parseWeatherJson(String jsonStr, String modelLabel, boolean cached) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONObject cur = root.getJSONObject("current");
        WeatherData w = new WeatherData();
        w.fallback = cached;
        w.modelLabel = modelLabel;
        w.tempC = cur.optDouble("temperature_2m", 15.0);
        w.apparentTempC = cur.optDouble("apparent_temperature", w.tempC);
        w.humidityPct = (int) Math.round(cur.optDouble("relative_humidity_2m", 55.0));
        w.dewPointC = cur.optDouble("dew_point_2m", w.tempC - 6.0);
        w.isDay = cur.optInt("is_day", 1) == 1;
        w.precipMm = cur.optDouble("precipitation", 0.0);
        w.weatherCode = cur.optInt("weather_code", 1);
        w.cloudCoverPct = (int) Math.round(cur.optDouble("cloud_cover", 20.0));
        w.surfacePressureHpa = cur.optDouble("surface_pressure", 1014.0);
        w.mslPressureHpa = cur.optDouble("pressure_msl", 1015.0);
        w.windSpeedKmh = cur.optDouble("wind_speed_10m", 10.0);
        w.windDirDeg = cur.optDouble("wind_direction_10m", 0.0);
        w.windGustsKmh = cur.optDouble("wind_gusts_10m", w.windSpeedKmh);
        w.fetchedAtMs = System.currentTimeMillis();

        JSONObject h = root.optJSONObject("hourly");
        if (h != null) {
            JSONArray times = h.optJSONArray("time");
            JSONArray temps = h.optJSONArray("temperature_2m");
            JSONArray clouds = h.optJSONArray("cloud_cover");
            JSONArray precip = h.optJSONArray("precipitation_probability");
            JSONArray wind = h.optJSONArray("wind_speed_10m");
            JSONArray uv = h.optJSONArray("uv_index");
            JSONArray vis = h.optJSONArray("visibility");
            JSONArray rad = h.optJSONArray("shortwave_radiation");
            int len = times != null ? Math.min(24, times.length()) : 0;
            for (int i = 0; i < len; i++) {
                w.hourly.add(new HourlyPoint(
                        times.optString(i, ""),
                        temps != null ? temps.optDouble(i, w.tempC) : w.tempC,
                        clouds != null ? clouds.optDouble(i, 20.0) : 20.0,
                        precip != null ? precip.optDouble(i, 0.0) : 0.0,
                        wind != null ? wind.optDouble(i, 10.0) : 10.0,
                        uv != null ? uv.optDouble(i, 0.0) : 0.0,
                        vis != null ? vis.optDouble(i, 14000.0) : 14000.0,
                        rad != null ? rad.optDouble(i, 0.0) : 0.0
                ));
            }
        }

        JSONObject d = root.optJSONObject("daily");
        if (d != null) {
            JSONArray times = d.optJSONArray("time");
            JSONArray codes = d.optJSONArray("weather_code");
            JSONArray maxs = d.optJSONArray("temperature_2m_max");
            JSONArray mins = d.optJSONArray("temperature_2m_min");
            JSONArray pmax = d.optJSONArray("precipitation_probability_max");
            JSONArray uvMax = d.optJSONArray("uv_index_max");
            int len = times != null ? times.length() : 0;
            for (int i = 0; i < len; i++) {
                w.daily.add(new DailyPoint(
                        times.optString(i, ""),
                        codes != null ? codes.optInt(i, 1) : 1,
                        maxs != null ? maxs.optDouble(i, w.tempC + 3) : w.tempC + 3,
                        mins != null ? mins.optDouble(i, w.tempC - 3) : w.tempC - 3,
                        pmax != null ? pmax.optDouble(i, 0.0) : 0.0,
                        uvMax != null ? uvMax.optDouble(i, 4.0) : 4.0
                ));
            }
        }
        return w;
    }

    private AirQualityData parseAqiJson(String jsonStr, boolean cached) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONObject cur = root.getJSONObject("current");
        AirQualityData aq = new AirQualityData();
        aq.fallback = cached;
        aq.usAqi = (int) Math.round(cur.optDouble("us_aqi", 40.0));
        aq.euAqi = (int) Math.round(cur.optDouble("european_aqi", 30.0));
        aq.pm25 = cur.optDouble("pm2_5", 10.0);
        aq.pm10 = cur.optDouble("pm10", 20.0);
        aq.co = cur.optDouble("carbon_monoxide", 200.0);
        aq.no2 = cur.optDouble("nitrogen_dioxide", 12.0);
        aq.so2 = cur.optDouble("sulphur_dioxide", 4.0);
        aq.o3 = cur.optDouble("ozone", 50.0);
        aq.dust = cur.optDouble("dust", 10.0);
        aq.aod = cur.optDouble("aerosol_optical_depth", 0.15);
        return aq;
    }

    private String httpGet(String urlStr) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", "SkyLive-Android/1.0");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            conn.disconnect();
            throw new IOException("HTTP " + code);
        }
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }
}
