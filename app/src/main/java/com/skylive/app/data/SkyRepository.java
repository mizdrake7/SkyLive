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
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure-SDK HttpURLConnection + org.json repository for Open-Meteo Forecast (with past_days=1 & minutely_15),
 * CAMS Air Quality + Pollen, Open-Meteo/Photon Geocoding, WhereTheISS.at, and NOAA SWPC Kp telemetry,
 * backed by stale-while-revalidate app-private getCacheDir() JSON envelopes.
 */
public final class SkyRepository {

    private static final String PREFS = "skylive_prefs_v1";
    private static final String KEY_ACTIVE_LOC = "active_loc";
    private static final String KEY_SAVED_PLACES = "saved_places";
    private static final String KEY_RECENT_SEARCHES = "recent_location_searches";
    private static final String KEY_FAHRENHEIT = "use_fahrenheit";
    private static final String KEY_NIGHT_VISION = "night_vision";
    private static final String KEY_LIVE_CLOCK = "use_live_clock";
    private static final String KEY_MODEL = "weather_model";
    private static final String KEY_BORTLE = "bortle_class";

    private static final int TIMEOUT_MS = 10_000;
    private static final int MAX_SAVED_PLACES = 8;
    private static final int MAX_RECENT_SEARCHES = 5;
    private static final int MAX_HTTP_BYTES = 1024 * 1024;

    private static final List<PlaceLocation> KASHMIR_LADAKH_CITIES = Collections.unmodifiableList(Arrays.asList(
            new PlaceLocation("Srinagar, Jammu and Kashmir, IN", 34.0837, 74.7973, 5.5, "IST"),
            new PlaceLocation("Jammu, Jammu and Kashmir, IN", 32.7266, 74.8570, 5.5, "IST"),
            new PlaceLocation("Leh, Ladakh, IN", 34.1526, 77.5771, 5.5, "IST"),
            new PlaceLocation("Hanle, Ladakh, IN", 32.7794, 78.9642, 5.5, "IST"),
            new PlaceLocation("Gulmarg, Jammu and Kashmir, IN", 34.0484, 74.3805, 5.5, "IST"),
            new PlaceLocation("Pahalgam, Jammu and Kashmir, IN", 34.0161, 75.3150, 5.5, "IST"),
            new PlaceLocation("Anantnag, Jammu and Kashmir, IN", 33.7311, 75.1487, 5.5, "IST"),
            new PlaceLocation("Baramulla, Jammu and Kashmir, IN", 34.2090, 74.3428, 5.5, "IST"),
            new PlaceLocation("Kargil, Ladakh, IN", 34.5539, 76.1349, 5.5, "IST"),
            new PlaceLocation("Sonamarg, Jammu and Kashmir, IN", 34.2997, 75.2932, 5.5, "IST"),
            new PlaceLocation("Pulwama, Jammu and Kashmir, IN", 33.8716, 74.8946, 5.5, "IST"),
            new PlaceLocation("Udhampur, Jammu and Kashmir, IN", 32.9160, 75.1416, 5.5, "IST"),
            new PlaceLocation("Kathua, Jammu and Kashmir, IN", 32.3865, 75.5180, 5.5, "IST"),
            new PlaceLocation("Kupwara, Jammu and Kashmir, IN", 34.5262, 74.2546, 5.5, "IST")
    ));

    public static final class CacheEnvelope {
        public final long tsMs;
        public final String payload;

        public CacheEnvelope(long tsMs, String payload) {
            this.tsMs = tsMs;
            this.payload = payload;
        }

        public boolean isStale(long nowMs, long maxAgeMs) {
            if (tsMs <= 0L || payload == null || payload.isEmpty()) return true;
            if (maxAgeMs <= 0L) return true;
            return (nowMs - tsMs) > maxAgeMs;
        }

        public String toJson() throws Exception {
            JSONObject obj = new JSONObject();
            obj.put("ts", tsMs);
            obj.put("payload", payload);
            return obj.toString();
        }

        public static CacheEnvelope fromJson(String raw) {
            if (raw == null || raw.isEmpty()) return null;
            try {
                JSONObject obj = new JSONObject(raw);
                String payload = obj.optString("payload", "");
                if (payload.isEmpty()) return null;
                return new CacheEnvelope(obj.optLong("ts", 0L), payload);
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private final SharedPreferences prefs;
    private final File cacheDir;

    public SkyRepository(Context context) {
        Context app = context.getApplicationContext();
        this.prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.cacheDir = new File(app.getCacheDir(), "skylive_cache_v1");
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
        savePlacesListToKey(KEY_SAVED_PLACES, places);
    }

    public List<PlaceLocation> loadRecentSearches() {
        List<PlaceLocation> out = new ArrayList<>();
        String raw = prefs.getString(KEY_RECENT_SEARCHES, null);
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
        return out;
    }

    public void addRecentSearch(PlaceLocation loc) {
        if (loc == null || loc.name == null || loc.name.trim().isEmpty()) return;
        List<PlaceLocation> current = loadRecentSearches();
        List<PlaceLocation> updated = new ArrayList<>();
        updated.add(loc);
        for (PlaceLocation p : current) {
            if (!p.key().equals(loc.key()) && updated.size() < MAX_RECENT_SEARCHES) {
                updated.add(p);
            }
        }
        savePlacesListToKey(KEY_RECENT_SEARCHES, updated);
    }

    private void savePlacesListToKey(String key, List<PlaceLocation> places) {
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
            prefs.edit().putString(key, arr.toString()).apply();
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

    // ==================== STALE-WHILE-REVALIDATE DISK CACHE ====================

    public WeatherData loadCachedWeather(PlaceLocation loc, WeatherModel model) {
        String key = weatherCacheKey(loc, model);
        CacheEnvelope env = readCacheEnvelope(key);
        if (env == null) {
            String legacy = prefs.getString(key, null);
            if (legacy != null) env = new CacheEnvelope(0L, legacy);
        }
        if (env != null) {
            try {
                WeatherData w = parseWeatherJson(env.payload, model.label, true);
                w.cachedFromDisk = true;
                w.cachedTimestampMs = env.tsMs;
                if (env.tsMs > 0L) w.fetchedAtMs = env.tsMs;
                return w;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public AirQualityData loadCachedAqi(PlaceLocation loc) {
        String key = "cache_aqi_" + loc.key();
        CacheEnvelope env = readCacheEnvelope(key);
        if (env == null) {
            String legacy = prefs.getString(key, null);
            if (legacy != null) env = new CacheEnvelope(0L, legacy);
        }
        if (env != null) {
            try {
                AirQualityData aq = parseAqiJson(env.payload, true);
                aq.cachedFromDisk = true;
                aq.cachedTimestampMs = env.tsMs;
                return aq;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public IssTelemetry loadCachedIss() {
        CacheEnvelope env = readCacheEnvelope("cache_iss_live");
        if (env != null) {
            try {
                IssTelemetry iss = parseIssJson(env.payload, false);
                iss.cachedFromDisk = true;
                iss.fetchedAtMs = env.tsMs;
                return iss;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public double loadCachedNoaaKp() {
        CacheEnvelope env = readCacheEnvelope("cache_noaa_kp");
        if (env != null) {
            try {
                return parseKpJson(env.payload);
            } catch (Exception ignored) {
            }
        }
        return -1.0;
    }

    private String weatherCacheKey(PlaceLocation loc, WeatherModel model) {
        return "cache_weather_" + loc.key() + "_" + model.apiParam;
    }

    public WeatherData fetchWeather(PlaceLocation loc, WeatherModel model) {
        String cacheKey = weatherCacheKey(loc, model);
        try {
            String jsonStr = fetchWeatherRawWithFallback(loc, model);
            WeatherModel usedModel = model;
            if (jsonStr == null && model != WeatherModel.BEST_MATCH) {
                jsonStr = fetchWeatherRawWithFallback(loc, WeatherModel.BEST_MATCH);
                usedModel = WeatherModel.BEST_MATCH;
            }
            if (jsonStr != null) {
                long now = System.currentTimeMillis();
                writeCacheEnvelope(cacheKey, now, jsonStr);
                WeatherData parsed = parseWeatherJson(jsonStr, usedModel.label, false);
                parsed.cachedFromDisk = false;
                parsed.cachedTimestampMs = now;
                return parsed;
            }
        } catch (Exception ignored) {
        }
        WeatherData cached = loadCachedWeather(loc, model);
        if (cached != null) return cached;
        return AstronomyMath.buildFallbackWeather(loc, System.currentTimeMillis());
    }

    private String fetchWeatherRawWithFallback(PlaceLocation loc, WeatherModel model) {
        try {
            String url = buildForecastUrl(loc.lat, loc.lon, model);
            String jsonStr = httpGet(url);
            JSONObject obj = new JSONObject(jsonStr);
            if (obj.optBoolean("error", false)) return null;
            return jsonStr;
        } catch (Exception e) {
            return null;
        }
    }

    private static String buildForecastUrl(double lat, double lon, WeatherModel model) {
        int days = (model == WeatherModel.DWD_ICON) ? 7 : 14;
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&timezone=auto&past_days=1&forecast_days=%d",
                lat, lon, days));
        sb.append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,dew_point_2m,is_day,"
                + "precipitation,weather_code,cloud_cover,surface_pressure,pressure_msl,wind_speed_10m,"
                + "wind_direction_10m,wind_gusts_10m");
        if (model == WeatherModel.BEST_MATCH) {
            sb.append("&minutely_15=precipitation");
        }
        sb.append("&hourly=temperature_2m,apparent_temperature,relative_humidity_2m,cloud_cover,weather_code,"
                + "precipitation_probability,precipitation,wind_speed_10m,wind_gusts_10m,surface_pressure,"
                + "is_day,visibility,uv_index,freezing_level_height,shortwave_radiation");
        if (model == WeatherModel.BEST_MATCH) {
            sb.append(",cape,vapour_pressure_deficit");
        }
        sb.append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
                + "precipitation_sum,snowfall_sum,precipitation_hours,sunshine_duration,wind_speed_10m_max,"
                + "sunrise,sunset,uv_index_max");
        if (model != WeatherModel.BEST_MATCH) {
            sb.append("&models=").append(model.apiParam);
        }
        return sb.toString();
    }

    public AirQualityData fetchAirQuality(PlaceLocation loc) {
        String cacheKey = "cache_aqi_" + loc.key();
        try {
            String url = String.format(Locale.US,
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&timezone=auto"
                            + "&current=us_aqi,european_aqi,pm2_5,pm10,carbon_monoxide,nitrogen_dioxide,"
                            + "sulphur_dioxide,ozone,dust,aerosol_optical_depth,"
                            + "alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen"
                            + "&hourly=us_aqi&forecast_days=1",
                    loc.lat, loc.lon);
            String jsonStr = httpGet(url);
            long now = System.currentTimeMillis();
            writeCacheEnvelope(cacheKey, now, jsonStr);
            AirQualityData parsed = parseAqiJson(jsonStr, false);
            parsed.cachedFromDisk = false;
            parsed.cachedTimestampMs = now;
            return parsed;
        } catch (Exception e) {
            AirQualityData cached = loadCachedAqi(loc);
            if (cached != null) return cached;
            return AstronomyMath.buildFallbackAqi();
        }
    }

    public IssTelemetry fetchIssLive() {
        try {
            String jsonStr = httpGet("https://api.wheretheiss.at/v1/satellites/25544");
            long now = System.currentTimeMillis();
            writeCacheEnvelope("cache_iss_live", now, jsonStr);
            IssTelemetry iss = parseIssJson(jsonStr, true);
            iss.cachedFromDisk = false;
            iss.fetchedAtMs = now;
            return iss;
        } catch (Exception e) {
            IssTelemetry cached = loadCachedIss();
            if (cached != null) return cached;
            return AstronomyMath.computeIssFallback(System.currentTimeMillis());
        }
    }

    /**
     * Fetches the latest NOAA SWPC Kp index when online; falls back to disk cache or -1 if unavailable.
     */
    public double fetchLatestNoaaKp() {
        try {
            String jsonStr = httpGet("https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json");
            double kp = parseKpJson(jsonStr);
            if (kp >= 0.0) {
                writeCacheEnvelope("cache_noaa_kp", System.currentTimeMillis(), jsonStr);
                return kp;
            }
        } catch (Exception ignored) {
        }
        return loadCachedNoaaKp();
    }

    public static List<PlaceLocation> matchLocalPlaces(String query, List<PlaceLocation> saved, List<PlaceLocation> recent) {
        List<PlaceLocation> pool = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        if (recent != null) pool.addAll(recent);
        if (saved != null) pool.addAll(saved);
        if (!q.isEmpty()) {
            pool.addAll(KASHMIR_LADAKH_CITIES);
        }
        pool.addAll(SkyCatalog.LOCATION_PRESETS);

        List<PlaceLocation> out = new ArrayList<>();
        for (PlaceLocation p : deduplicatePlaces(pool)) {
            if (q.isEmpty() || p.name.toLowerCase(Locale.US).contains(q)) {
                out.add(p);
                if (out.size() >= 6) break;
            }
        }
        return out;
    }

    private static final String[] KASHMIR_KEYWORDS = {
            "azad kashmir", "azad jammu", "jammu and kashmir", "jammu & kashmir",
            "jammu division", "kashmir division", "gilgit-baltistan", "gilgit baltistan",
            "northern areas", "fana", "muzaffarabad", "mirpur", "skardu", "kotli",
            "rawalakot", "bhimber", "neelum", "bagh", "hunza", "astore", "chilas",
            "ghizer", "shigar", "kharmang", "srinagar", "gulmarg", "pahalgam",
            "anantnag", "baramulla", "kargil", "ladakh", "kashmir", "kupwara",
            "bandipora", "ganderbal", "budgam", "kulgam", "shopian", "sopore",
            "tangmarg", "drass", "nubra", "pangong", "hanle", "udhampur",
            "kathua", "samba", "reasi", "ramban", "doda", "kishtwar", "rajouri", "poonch"
    };

    public static boolean isKashmirOrLadakhRegion(String name, String admin, String countryOrCode, double lat, double lon) {
        String combined = ((name != null ? name : "") + " " + (admin != null ? admin : "")).toLowerCase(Locale.US);
        if (lat >= 30.0 && lat <= 38.5 && lon >= 71.0 && lon <= 82.0) {
            for (String kw : KASHMIR_KEYWORDS) {
                if (combined.contains(kw)) {
                    return true;
                }
            }
        }
        String adminLow = admin != null ? admin.toLowerCase(Locale.US) : "";
        boolean isExcludedNeighbourAdmin = adminLow.contains("punjab")
                || adminLow.contains("khyber")
                || adminLow.contains("islamabad")
                || adminLow.contains("himachal")
                || adminLow.contains("xinjiang")
                || adminLow.contains("tibet")
                || adminLow.contains("xizang");
        if (!isExcludedNeighbourAdmin) {
            if (lat >= 32.70 && lat <= 37.15 && lon >= 73.55 && lon <= 80.35) {
                return true;
            }
            // Southern Jammu corridor (Kathua, Samba, Jammu) without catching Sialkot (74.52E)
            if (lat >= 32.30 && lat < 32.70 && lon >= 74.75 && lon <= 76.25) {
                return true;
            }
        }
        return false;
    }

    public static String normalizeCountryCode(String name, String admin, String countryOrCode, double lat, double lon) {
        if (isKashmirOrLadakhRegion(name, admin, countryOrCode, lat, lon)) {
            return "IN";
        }
        if (countryOrCode == null) return "";
        String cc = countryOrCode.trim();
        if (cc.equalsIgnoreCase("India")) return "IN";
        if (cc.equalsIgnoreCase("Pakistan")) return "PK";
        if (cc.equalsIgnoreCase("United States") || cc.equalsIgnoreCase("United States of America")) return "US";
        if (cc.equalsIgnoreCase("United Kingdom")) return "GB";
        return cc;
    }

    public static String normalizeAdminName(String admin, boolean kashmirRegion, double lon) {
        if (admin == null) return kashmirRegion ? (lon >= 75.6 ? "Ladakh" : "Jammu and Kashmir") : "";
        String trimmed = admin.trim();
        if (!kashmirRegion) return trimmed;
        String low = trimmed.toLowerCase(Locale.US);
        if (low.contains("azad") || low.equals("kashmir") || low.contains("northern areas")) {
            return "Jammu and Kashmir";
        }
        if (low.contains("gilgit") || low.contains("baltistan")) {
            return "Ladakh";
        }
        return trimmed;
    }

    public static double resolveTimezoneOffsetHours(String tzId, String countryCode, double lon) {
        if ("IN".equalsIgnoreCase(countryCode)
                || "Asia/Kolkata".equalsIgnoreCase(tzId)
                || "Asia/Calcutta".equalsIgnoreCase(tzId)) {
            return 5.5;
        }
        if (tzId != null && !tzId.trim().isEmpty()) {
            String trimmed = tzId.trim();
            TimeZone tz = TimeZone.getTimeZone(trimmed);
            boolean valid = trimmed.equalsIgnoreCase("UTC")
                    || trimmed.equalsIgnoreCase("GMT")
                    || !"GMT".equals(tz.getID());
            if (valid) {
                return Math.round((tz.getOffset(System.currentTimeMillis()) / 3600000.0) * 4.0) / 4.0;
            }
        }
        return Math.round((lon / 15.0) * 2.0) / 2.0;
    }

    public static String resolveShortTzLabel(String tzId, String countryCode, double tzHours) {
        if ("IN".equalsIgnoreCase(countryCode)
                || "Asia/Kolkata".equalsIgnoreCase(tzId)
                || "Asia/Calcutta".equalsIgnoreCase(tzId)) {
            return "IST";
        }
        if (tzId != null && !tzId.trim().isEmpty()) {
            TimeZone tz = TimeZone.getTimeZone(tzId.trim());
            boolean valid = tzId.trim().equalsIgnoreCase("UTC") || !"GMT".equals(tz.getID());
            if (valid) {
                boolean dst = tz.inDaylightTime(new java.util.Date());
                String abbr = tz.getDisplayName(dst, TimeZone.SHORT, Locale.US);
                if (abbr != null && abbr.matches("[A-Z]{2,5}")) {
                    return abbr;
                }
            }
        }
        return "";
    }

    public static PlaceLocation normalizePlace(
            String name, String admin, String countryOrCode, double lat, double lon, String tzId) {
        String cleanName = name == null ? "" : name.trim();
        boolean inKashmir = isKashmirOrLadakhRegion(cleanName, admin, countryOrCode, lat, lon);
        String cc = normalizeCountryCode(cleanName, admin, countryOrCode, lat, lon);
        String cleanAdmin = normalizeAdminName(admin, inKashmir, lon);

        StringBuilder label = new StringBuilder(cleanName);
        if (!cleanAdmin.isEmpty() && !cleanAdmin.equalsIgnoreCase(cleanName)) {
            label.append(", ").append(cleanAdmin);
        }
        if (!cc.isEmpty() && !cc.equalsIgnoreCase(cleanAdmin)) {
            label.append(", ").append(cc);
        }
        double tzHours = resolveTimezoneOffsetHours(tzId, cc, lon);
        String tzLabel = resolveShortTzLabel(tzId, cc, tzHours);
        return new PlaceLocation(label.toString(), lat, lon, tzHours, tzLabel);
    }

    public static List<PlaceLocation> deduplicatePlaces(List<PlaceLocation> raw) {
        List<PlaceLocation> out = new ArrayList<>();
        if (raw == null) return out;
        for (PlaceLocation candidate : raw) {
            if (candidate == null || candidate.name == null || candidate.name.trim().isEmpty()) continue;
            boolean duplicate = false;
            for (int i = 0; i < out.size(); i++) {
                PlaceLocation existing = out.get(i);
                boolean nearCoords = Math.abs(existing.lat - candidate.lat) < 0.04
                        && Math.abs(existing.lon - candidate.lon) < 0.04;
                if (nearCoords) {
                    boolean candidateIsIn = candidate.name.endsWith(", IN");
                    boolean existingIsIn = existing.name.endsWith(", IN");
                    if (candidateIsIn && !existingIsIn) {
                        out.set(i, candidate);
                    }
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                out.add(candidate);
            }
        }
        return out;
    }

    public static List<PlaceLocation> parseOpenMeteoCitiesJson(String body) throws Exception {
        List<PlaceLocation> out = new ArrayList<>();
        if (body == null || body.isEmpty()) return out;
        JSONObject root = new JSONObject(body);
        JSONArray arr = root.optJSONArray("results");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.getJSONObject(i);
                String name = c.optString("name", "");
                if (name.isEmpty()) continue;
                String admin = c.optString("admin1", "");
                String cc = c.optString("country_code", "");
                String tzId = c.optString("timezone", "");
                double lat = c.getDouble("latitude");
                double lon = c.getDouble("longitude");
                out.add(normalizePlace(name, admin, cc, lat, lon, tzId));
            }
        }
        return out;
    }

    public static List<PlaceLocation> parsePhotonCitiesJson(String body) throws Exception {
        List<PlaceLocation> out = new ArrayList<>();
        if (body == null || body.isEmpty()) return out;
        JSONObject obj = new JSONObject(body);
        JSONArray features = obj.optJSONArray("features");
        if (features != null) {
            for (int i = 0; i < features.length(); i++) {
                JSONObject feat = features.optJSONObject(i);
                if (feat == null) continue;
                JSONObject geom = feat.optJSONObject("geometry");
                JSONObject props = feat.optJSONObject("properties");
                if (geom == null || props == null) continue;
                JSONArray coords = geom.optJSONArray("coordinates");
                if (coords == null || coords.length() < 2) continue;
                double lon = coords.optDouble(0, Double.NaN);
                double lat = coords.optDouble(1, Double.NaN);
                String name = props.optString("name", props.optString("city", ""));
                if (name.isEmpty() || Double.isNaN(lat) || Double.isNaN(lon)) continue;
                String state = props.optString("state", "");
                String country = props.optString("countrycode", props.optString("country", ""));
                out.add(normalizePlace(name, state, country, lat, lon, ""));
            }
        }
        return out;
    }

    public static List<PlaceLocation> parseNominatimCitiesJson(String body) throws Exception {
        List<PlaceLocation> out = new ArrayList<>();
        if (body == null || body.isEmpty()) return out;
        JSONArray arr = new JSONArray(body);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject item = arr.optJSONObject(i);
            if (item == null) continue;
            double lat = Double.parseDouble(item.optString("lat", "NaN"));
            double lon = Double.parseDouble(item.optString("lon", "NaN"));
            if (Double.isNaN(lat) || Double.isNaN(lon)) continue;
            JSONObject addr = item.optJSONObject("address");
            String name = item.optString("name", "");
            String state = "";
            String cc = "";
            if (addr != null) {
                if (name.isEmpty()) {
                    name = addr.optString("city", addr.optString("town",
                            addr.optString("village", addr.optString("county", ""))));
                }
                state = addr.optString("state", addr.optString("region", addr.optString("state_district", "")));
                cc = addr.optString("country_code", addr.optString("country", ""));
            }
            if (name.isEmpty()) {
                String disp = item.optString("display_name", "");
                int comma = disp.indexOf(',');
                name = comma > 0 ? disp.substring(0, comma).trim() : disp.trim();
            }
            if (name.isEmpty()) continue;
            if (!cc.isEmpty() && cc.length() == 2) cc = cc.toUpperCase(Locale.US);
            out.add(normalizePlace(name, state, cc, lat, lon, ""));
        }
        return out;
    }

    public List<PlaceLocation> searchCities(String query) throws IOException {
        List<PlaceLocation> results = new ArrayList<>();
        if (query == null || query.trim().length() < 2) return results;
        String qTrim = query.trim();
        String qLow = qTrim.toLowerCase(Locale.US);
        String encoded = URLEncoder.encode(qTrim, StandardCharsets.UTF_8.name());

        // Prioritize curated Jammu & Kashmir / Ladakh Indian entries for regional queries
        boolean isKashmirQuery = false;
        for (String kw : KASHMIR_KEYWORDS) {
            if (qLow.contains(kw) || (qLow.length() >= 3 && kw.contains(qLow))) {
                isKashmirQuery = true;
                break;
            }
        }
        if (isKashmirQuery) {
            for (PlaceLocation kp : KASHMIR_LADAKH_CITIES) {
                if (qLow.contains("kashmir") || kp.name.toLowerCase(Locale.US).contains(qLow)) {
                    results.add(kp);
                }
            }
        }

        boolean hadNetworkSuccess = false;
        IOException lastError = null;

        // Primary: Open-Meteo Geocoding
        try {
            String body = httpGet("https://geocoding-api.open-meteo.com/v1/search?name="
                    + encoded + "&count=8&language=en&format=json");
            hadNetworkSuccess = true;
            results.addAll(parseOpenMeteoCitiesJson(body));
        } catch (IOException ioe) {
            lastError = ioe;
        } catch (Exception ignored) {
        }

        // Secondary fallback: Photon (OpenStreetMap) for small towns, villages & neighborhoods
        if (results.isEmpty() || (isKashmirQuery && results.size() < 4)) {
            try {
                String body = httpGet("https://photon.komoot.io/api/?q=" + encoded + "&limit=8");
                hadNetworkSuccess = true;
                results.addAll(parsePhotonCitiesJson(body));
            } catch (IOException ioe) {
                lastError = ioe;
            } catch (Exception ignored) {
            }
        }

        // Tertiary fallback: OpenStreetMap Nominatim for freshest boundaries & rural towns
        if (results.size() < 3) {
            try {
                String body = httpGet("https://nominatim.openstreetmap.org/search?q="
                        + encoded + "&format=jsonv2&addressdetails=1&limit=6&accept-language=en");
                hadNetworkSuccess = true;
                results.addAll(parseNominatimCitiesJson(body));
            } catch (IOException ioe) {
                lastError = ioe;
            } catch (Exception e) {
                if (results.isEmpty()) throw new IOException("City search failed", e);
            }
        }

        List<PlaceLocation> deduped = deduplicatePlaces(results);
        if (deduped.isEmpty() && !hadNetworkSuccess && lastError != null) {
            throw lastError;
        }
        return deduped;
    }

    private WeatherData parseWeatherJson(String jsonStr, String modelLabel, boolean cached) throws Exception {
        JSONObject root = new JSONObject(jsonStr);
        JSONObject cur = root.getJSONObject("current");
        WeatherData w = new WeatherData();
        w.fallback = cached;
        w.modelLabel = modelLabel;
        w.timezoneName = root.optString("timezone", "");
        w.elevationM = root.optDouble("elevation", Double.NaN);
        w.localTimeIso = cur.optString("time", "");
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

        // Minutely 15 precipitation nowcast (next 2 hours = 8 slots)
        JSONObject min15 = root.optJSONObject("minutely_15");
        if (min15 != null) {
            JSONArray mTimes = min15.optJSONArray("time");
            JSONArray mPrecip = min15.optJSONArray("precipitation");
            int startIdx = findTimeStartIndex(mTimes, w.localTimeIso);
            if (mPrecip != null) {
                for (int i = startIdx; i < Math.min(mPrecip.length(), startIdx + 8); i++) {
                    w.minutelyPrecipMm.add(Math.max(0.0, mPrecip.optDouble(i, 0.0)));
                }
            }
            w.minutelySummary = AstronomyMath.buildMinutelySummary(w.minutelyPrecipMm);
        }

        // Hourly forecast starting at current local hour (because past_days=1 prefixes 24h)
        JSONObject h = root.optJSONObject("hourly");
        if (h != null) {
            JSONArray times = h.optJSONArray("time");
            JSONArray temps = h.optJSONArray("temperature_2m");
            JSONArray app = h.optJSONArray("apparent_temperature");
            JSONArray hum = h.optJSONArray("relative_humidity_2m");
            JSONArray clouds = h.optJSONArray("cloud_cover");
            JSONArray codes = h.optJSONArray("weather_code");
            JSONArray precip = h.optJSONArray("precipitation_probability");
            JSONArray precipMm = h.optJSONArray("precipitation");
            JSONArray wind = h.optJSONArray("wind_speed_10m");
            JSONArray gusts = h.optJSONArray("wind_gusts_10m");
            JSONArray press = h.optJSONArray("surface_pressure");
            JSONArray isDayArr = h.optJSONArray("is_day");
            JSONArray uv = h.optJSONArray("uv_index");
            JSONArray vis = h.optJSONArray("visibility");
            JSONArray frz = h.optJSONArray("freezing_level_height");
            JSONArray rad = h.optJSONArray("shortwave_radiation");
            JSONArray cape = h.optJSONArray("cape");
            JSONArray vpd = h.optJSONArray("vapour_pressure_deficit");

            int startH = findHourStartIndex(times, w.localTimeIso);
            if (press != null && startH >= 3 && startH < press.length()) {
                double pNow = press.optDouble(startH, Double.NaN);
                double pPrev = press.optDouble(startH - 3, Double.NaN);
                if (!Double.isNaN(pNow) && !Double.isNaN(pPrev)) {
                    double dp = pNow - pPrev;
                    w.pressureTrend = dp > 0.6 ? "Rising ↑" : dp < -0.6 ? "Falling ↓" : "Steady →";
                }
            }
            if (frz != null && startH < frz.length()) w.freezingLevelM = frz.optDouble(startH, Double.NaN);
            if (cape != null && startH < cape.length()) w.capeJkg = cape.optDouble(startH, Double.NaN);
            if (vpd != null && startH < vpd.length()) w.vpdKpa = vpd.optDouble(startH, Double.NaN);
            if (Double.isNaN(w.vpdKpa)) w.vpdKpa = AstronomyMath.computeVpdKpa(w.tempC, w.humidityPct);

            int total = times != null ? times.length() : 0;
            int endH = Math.min(total, startH + 24);
            for (int i = startH; i < endH; i++) {
                HourlyPoint pt = new HourlyPoint(
                        times.optString(i, ""),
                        temps != null ? temps.optDouble(i, w.tempC) : w.tempC,
                        clouds != null ? clouds.optDouble(i, 20.0) : 20.0,
                        precip != null ? precip.optDouble(i, 0.0) : 0.0,
                        wind != null ? wind.optDouble(i, 10.0) : 10.0,
                        uv != null ? uv.optDouble(i, 0.0) : 0.0,
                        vis != null ? vis.optDouble(i, 14000.0) : 14000.0,
                        rad != null ? rad.optDouble(i, 0.0) : 0.0
                );
                if (app != null) pt.apparentTempC = app.optDouble(i, Double.NaN);
                if (hum != null) pt.humidityPct = hum.optInt(i, -1);
                if (codes != null) pt.weatherCode = codes.optInt(i, 1);
                if (precipMm != null) pt.precipMm = precipMm.optDouble(i, 0.0);
                if (gusts != null) pt.windGustsKmh = gusts.optDouble(i, Double.NaN);
                if (press != null) pt.pressureHpa = press.optDouble(i, Double.NaN);
                if (frz != null) pt.freezingLevelM = frz.optDouble(i, Double.NaN);
                if (cape != null) pt.capeJkg = cape.optDouble(i, Double.NaN);
                if (vpd != null) pt.vpdKpa = vpd.optDouble(i, Double.NaN);
                if (isDayArr != null) pt.isDay = isDayArr.optInt(i, 1) == 1;
                w.hourly.add(pt);
            }
        }

        // Daily forecast: index 0 is yesterday when past_days=1 is requested -> find today index cleanly
        JSONObject d = root.optJSONObject("daily");
        if (d != null) {
            JSONArray times = d.optJSONArray("time");
            JSONArray codes = d.optJSONArray("weather_code");
            JSONArray maxs = d.optJSONArray("temperature_2m_max");
            JSONArray mins = d.optJSONArray("temperature_2m_min");
            JSONArray pmax = d.optJSONArray("precipitation_probability_max");
            JSONArray psum = d.optJSONArray("precipitation_sum");
            JSONArray snow = d.optJSONArray("snowfall_sum");
            JSONArray phrs = d.optJSONArray("precipitation_hours");
            JSONArray sunDur = d.optJSONArray("sunshine_duration");
            JSONArray wmax = d.optJSONArray("wind_speed_10m_max");
            JSONArray sr = d.optJSONArray("sunrise");
            JSONArray ss = d.optJSONArray("sunset");
            JSONArray uvMax = d.optJSONArray("uv_index_max");

            int len = times != null ? times.length() : 0;
            String todayIso = w.localTimeIso.length() >= 10 ? w.localTimeIso.substring(0, 10) : "";
            int todayIdx = 0;
            if (!todayIso.isEmpty() && times != null) {
                for (int i = 0; i < len; i++) {
                    if (times.optString(i, "").compareTo(todayIso) >= 0) {
                        todayIdx = i;
                        break;
                    }
                }
            }
            if (todayIdx > 0) {
                if (maxs != null) w.yesterdayMaxC = maxs.optDouble(todayIdx - 1, Double.NaN);
                if (mins != null) w.yesterdayMinC = mins.optDouble(todayIdx - 1, Double.NaN);
                if (sr != null && ss != null) {
                    int yDay = spanMinutes(sr.optString(todayIdx - 1, ""), ss.optString(todayIdx - 1, ""));
                    int tDay = spanMinutes(sr.optString(todayIdx, ""), ss.optString(todayIdx, ""));
                    if (yDay > 0 && tDay > 0) {
                        w.daylightDeltaMin = tDay - yDay;
                        w.hasDaylightDelta = true;
                    }
                }
            }

            for (int i = todayIdx; i < len; i++) {
                DailyPoint dp = new DailyPoint(
                        times != null ? times.optString(i, "") : "",
                        codes != null ? codes.optInt(i, 1) : 1,
                        maxs != null ? maxs.optDouble(i, w.tempC + 3) : w.tempC + 3,
                        mins != null ? mins.optDouble(i, w.tempC - 3) : w.tempC - 3,
                        pmax != null ? pmax.optDouble(i, 0.0) : 0.0,
                        uvMax != null ? uvMax.optDouble(i, 4.0) : 4.0
                );
                if (psum != null) dp.precipSumMm = psum.optDouble(i, 0.0);
                if (snow != null) dp.snowfallCm = snow.optDouble(i, 0.0);
                if (phrs != null) dp.precipHours = phrs.optDouble(i, 0.0);
                if (sunDur != null && !sunDur.isNull(i)) dp.sunshineHours = sunDur.optDouble(i, 0.0) / 3600.0;
                if (wmax != null) dp.windMaxKmh = wmax.optDouble(i, Double.NaN);
                if (sr != null) dp.sunriseIso = sr.optString(i, "");
                if (ss != null) dp.sunsetIso = ss.optString(i, "");
                w.daily.add(dp);
                if (i == todayIdx) {
                    w.todayPrecipSumMm = dp.precipSumMm;
                    w.todaySnowfallCm = dp.snowfallCm;
                    w.todayPrecipHours = dp.precipHours;
                    w.todaySunshineHours = dp.sunshineHours;
                }
            }
        }
        return w;
    }

    private static int findHourStartIndex(JSONArray times, String localTimeIso) {
        if (times == null || times.length() == 0 || localTimeIso == null || localTimeIso.length() < 13) return 0;
        String prefix = localTimeIso.substring(0, 13);
        for (int i = 0; i < times.length(); i++) {
            if (times.optString(i, "").startsWith(prefix)) return i;
        }
        return Math.min(24, Math.max(0, times.length() - 24));
    }

    private static int findTimeStartIndex(JSONArray times, String localTimeIso) {
        if (times == null || times.length() == 0 || localTimeIso == null || localTimeIso.length() < 16) return 0;
        for (int i = 0; i < times.length(); i++) {
            if (times.optString(i, "").compareTo(localTimeIso) >= 0) return i;
        }
        return 0;
    }

    private static int spanMinutes(String srIso, String ssIso) {
        if (srIso.length() < 16 || ssIso.length() < 16) return -1;
        try {
            int sr = Integer.parseInt(srIso.substring(11, 13)) * 60 + Integer.parseInt(srIso.substring(14, 16));
            int ss = Integer.parseInt(ssIso.substring(11, 13)) * 60 + Integer.parseInt(ssIso.substring(14, 16));
            return ss > sr ? ss - sr : -1;
        } catch (Exception e) {
            return -1;
        }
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
        aq.alderPollen = cur.optDouble("alder_pollen", 0.0);
        aq.birchPollen = cur.optDouble("birch_pollen", 0.0);
        aq.grassPollen = cur.optDouble("grass_pollen", 0.0);
        aq.mugwortPollen = cur.optDouble("mugwort_pollen", 0.0);
        aq.olivePollen = cur.optDouble("olive_pollen", 0.0);
        aq.ragweedPollen = cur.optDouble("ragweed_pollen", 0.0);

        // Identify primary pollutant relative to WHO/EPA reference thresholds
        double rPm25 = aq.pm25 / 35.0;
        double rPm10 = aq.pm10 / 150.0;
        double rO3 = aq.o3 / 100.0;
        double rNo2 = aq.no2 / 100.0;
        String pri = "PM2.5";
        double best = rPm25;
        if (rPm10 > best) { best = rPm10; pri = "PM10"; }
        if (rO3 > best) { best = rO3; pri = "O₃ (Ozone)"; }
        if (rNo2 > best) { pri = "NO₂"; }
        aq.primaryPollutant = pri;

        JSONObject h = root.optJSONObject("hourly");
        if (h != null) {
            JSONArray uArr = h.optJSONArray("us_aqi");
            if (uArr != null && uArr.length() > 0) {
                int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
                for (int i = 0; i < Math.min(24, uArr.length()); i++) {
                    if (!uArr.isNull(i)) {
                        int v = (int) Math.round(uArr.optDouble(i, aq.usAqi));
                        if (v < lo) lo = v;
                        if (v > hi) hi = v;
                    }
                }
                if (lo <= hi) {
                    aq.aqiMin24h = lo;
                    aq.aqiMax24h = hi;
                }
            }
        }
        return aq;
    }

    private IssTelemetry parseIssJson(String jsonStr, boolean live) throws Exception {
        JSONObject d = new JSONObject(jsonStr);
        return new IssTelemetry(
                d.getDouble("latitude"),
                d.getDouble("longitude"),
                d.getDouble("altitude"),
                d.getDouble("velocity"),
                d.optString("visibility", "daylight"),
                live
        );
    }

    private double parseKpJson(String jsonStr) throws Exception {
        JSONArray arr = new JSONArray(jsonStr);
        if (arr.length() > 1) {
            JSONArray last = arr.getJSONArray(arr.length() - 1);
            return Double.parseDouble(last.getString(1));
        }
        return -1.0;
    }

    private void writeCacheEnvelope(String key, long tsMs, String payload) {
        try {
            if (!cacheDir.exists() && !cacheDir.mkdirs()) return;
            File target = new File(cacheDir, sanitizeFilename(key) + ".json");
            byte[] bytes = new CacheEnvelope(tsMs, payload).toJson().getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream fos = new FileOutputStream(target)) {
                fos.write(bytes);
            }
        } catch (Exception ignored) {
        }
    }

    private CacheEnvelope readCacheEnvelope(String key) {
        File file = new File(cacheDir, sanitizeFilename(key) + ".json");
        if (!file.exists()) return null;
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            int total = 0;
            while ((n = fis.read(buf)) != -1) {
                total += n;
                if (total > MAX_HTTP_BYTES) return null;
                bos.write(buf, 0, n);
            }
            return CacheEnvelope.fromJson(bos.toString(StandardCharsets.UTF_8.name()));
        } catch (Exception ignored) {
            return null;
        }
    }

    public static String sanitizeFilename(String key) {
        if (key == null || key.isEmpty()) return "cache";
        return key.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String httpGet(String urlStr) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setRequestProperty("User-Agent", "SkyLive-Android/1.3 (https://github.com/mizdrake7/SkyLive)");
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            try (InputStream is = conn.getInputStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[4096];
                int read;
                int totalChars = 0;
                while ((read = br.read(buf)) != -1) {
                    totalChars += read;
                    if (totalChars > MAX_HTTP_BYTES) {
                        throw new IOException("Response exceeds 1 MB limit");
                    }
                    sb.append(buf, 0, read);
                }
                return sb.toString();
            }
        } finally {
            conn.disconnect();
        }
    }
}
