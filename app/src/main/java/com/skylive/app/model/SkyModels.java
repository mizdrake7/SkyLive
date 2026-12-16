package com.skylive.app.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable and structured domain models for astronomy, SkyIndex weather,
 * CAMS air quality, ISS telemetry, and astrology features.
 */
public final class SkyModels {

    private SkyModels() {}

    public static final class PlaceLocation {
        public final String name;
        public final double lat;
        public final double lon;
        public final double tzHours;
        public final String tzName;

        public PlaceLocation(String name, double lat, double lon, double tzHours, String tzName) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
            this.tzHours = tzHours;
            this.tzName = tzName != null && !tzName.isEmpty()
                    ? tzName
                    : formatUtcLabel(tzHours);
        }

        public String key() {
            return Math.round(lat * 100.0) + "_" + Math.round(lon * 100.0);
        }

        private static String formatUtcLabel(double tz) {
            String sign = tz >= 0 ? "+" : "";
            if (Math.abs(tz - Math.round(tz)) < 0.01) {
                return "UTC" + sign + Math.round(tz);
            }
            return "UTC" + sign + tz;
        }
    }

    public static final class CelestialObject {
        public final String name;
        public final String type;
        public final String dsoType;
        public final String raStr;
        public final String decStr;
        public final double raDeg;
        public final double decDeg;
        public final double mag;
        public final double magPred;
        public final double diameterArcsec;
        public final String sizeStr;
        public final String distStr;
        public final String constellation;
        public final int color;
        public final double orbitAU;
        public final double periodDays;
        public final double baseAngle;
        public final String tropSign;
        public final boolean retrograde;
        public final String note;
        public final String peak;
        public final String zhr;
        public final String rating;
        public final String parent;

        public CelestialObject(
                String name, String type, String dsoType,
                String raStr, String decStr, double mag, double magPred,
                double diameterArcsec, String sizeStr, String distStr,
                String constellation, int color, double orbitAU, double periodDays,
                double baseAngle, String tropSign, boolean retrograde,
                String note, String peak, String zhr, String rating, String parent) {
            this.name = name;
            this.type = type;
            this.dsoType = dsoType;
            this.raStr = raStr;
            this.decStr = decStr;
            this.raDeg = AstronomyMath.parseRA(raStr);
            this.decDeg = AstronomyMath.parseDec(decStr);
            this.mag = mag;
            this.magPred = magPred;
            this.diameterArcsec = diameterArcsec;
            this.sizeStr = sizeStr;
            this.distStr = distStr;
            this.constellation = constellation;
            this.color = color;
            this.orbitAU = orbitAU;
            this.periodDays = periodDays;
            this.baseAngle = baseAngle;
            this.tropSign = tropSign;
            this.retrograde = retrograde;
            this.note = note;
            this.peak = peak;
            this.zhr = zhr;
            this.rating = rating;
            this.parent = parent;
        }
    }

    public static final class HorizonPos {
        public final double altDeg;
        public final double azDeg;
        public final String compass;

        public HorizonPos(double altDeg, double azDeg) {
            this.altDeg = altDeg;
            this.azDeg = azDeg;
            this.compass = AstronomyMath.compassDir(azDeg);
        }
    }

    public static final class SunTimes {
        public final String sunrise;
        public final String transit;
        public final String sunset;
        public final double riseHour;
        public final double setHour;

        public SunTimes(String sunrise, String transit, String sunset, double riseHour, double setHour) {
            this.sunrise = sunrise;
            this.transit = transit;
            this.sunset = sunset;
            this.riseHour = riseHour;
            this.setHour = setHour;
        }
    }

    public static final class BrightStar {
        public final String id;
        public final double raDeg;
        public final double decDeg;
        public final double mag;
        public final int color;

        public BrightStar(String id, double raDeg, double decDeg, double mag, int color) {
            this.id = id;
            this.raDeg = raDeg;
            this.decDeg = decDeg;
            this.mag = mag;
            this.color = color;
        }
    }

    public static final class Constellation {
        public final String name;
        public final String[][] pairs;

        public Constellation(String name, String[][] pairs) {
            this.name = name;
            this.pairs = pairs;
        }
    }

    public static final class HighlightItem {
        public final String title;
        public final String detail;
        public final String tag;
        public final int targetTab;

        public HighlightItem(String title, String detail, String tag, int targetTab) {
            this.title = title;
            this.detail = detail;
            this.tag = tag;
            this.targetTab = targetTab;
        }
    }

    public static final class JupiterEvent {
        public final long utcMs;
        public final String satellite;
        public final String event;

        public JupiterEvent(long utcMs, String satellite, String event) {
            this.utcMs = utcMs;
            this.satellite = satellite;
            this.event = event;
        }
    }

    public static final class DeepSpaceProbe {
        public final String name;
        public final String agency;
        public final String distance;
        public final String lightTime;
        public final String status;
        public final String note;

        public DeepSpaceProbe(String name, String agency, String distance,
                              String lightTime, String status, String note) {
            this.name = name;
            this.agency = agency;
            this.distance = distance;
            this.lightTime = lightTime;
            this.status = status;
            this.note = note;
        }
    }

    public static final class LunarCalendarEvent {
        public final String label;
        public final long utcMs;
        public final String badge;
        public final String detail;

        public LunarCalendarEvent(String label, long utcMs, String badge, String detail) {
            this.label = label;
            this.utcMs = utcMs;
            this.badge = badge;
            this.detail = detail;
        }
    }

    public static final class EclipseEvent {
        public final long utcMs;
        public final String dateIso;
        public final String kind;
        public final String type;
        public final String region;

        public EclipseEvent(long utcMs, String dateIso, String kind, String type, String region) {
            this.utcMs = utcMs;
            this.dateIso = dateIso;
            this.kind = kind;
            this.type = type;
            this.region = region;
        }
    }

    public static final class BortleClass {
        public final int cls;
        public final String title;
        public final String nelm;
        public final String desc;
        public final String[] targets;

        public BortleClass(int cls, String title, String nelm, String desc, String[] targets) {
            this.cls = cls;
            this.title = title;
            this.nelm = nelm;
            this.desc = desc;
            this.targets = targets;
        }
    }

    public static final class TelescopeMetrics {
        public final double magnification;
        public final double focalRatio;
        public final double exitPupilMm;
        public final double tfovDeg;
        public final double tfovArcsec;
        public final double dawesLimitArcsec;
        public final double limitingMag;

        public TelescopeMetrics(double magnification, double focalRatio, double exitPupilMm,
                                double tfovDeg, double tfovArcsec, double dawesLimitArcsec,
                                double limitingMag) {
            this.magnification = magnification;
            this.focalRatio = focalRatio;
            this.exitPupilMm = exitPupilMm;
            this.tfovDeg = tfovDeg;
            this.tfovArcsec = tfovArcsec;
            this.dawesLimitArcsec = dawesLimitArcsec;
            this.limitingMag = limitingMag;
        }
    }

    public static final class ZodiacSign {
        public final String name;
        public final String vedic;
        public final String glyph;
        public final String element;
        public final String modality;
        public final String ruler;
        public final int color;
        public final String theme;

        public ZodiacSign(String name, String vedic, String glyph, String element,
                          String modality, String ruler, int color, String theme) {
            this.name = name;
            this.vedic = vedic;
            this.glyph = glyph;
            this.element = element;
            this.modality = modality;
            this.ruler = ruler;
            this.color = color;
            this.theme = theme;
        }
    }

    public static final class SignPosition {
        public final ZodiacSign sign;
        public final int signIndex;
        public final String degStr;

        public SignPosition(ZodiacSign sign, int signIndex, String degStr) {
            this.sign = sign;
            this.signIndex = signIndex;
            this.degStr = degStr;
        }
    }

    public static final class AstroBody {
        public final String name;
        public final String glyph;
        public final double lonDeg;
        public final boolean retrograde;
        public final int color;
        public final boolean major;
        public final String role;

        public AstroBody(String name, String glyph, double lonDeg, boolean retrograde,
                         int color, boolean major, String role) {
            this.name = name;
            this.glyph = glyph;
            this.lonDeg = lonDeg;
            this.retrograde = retrograde;
            this.color = color;
            this.major = major;
            this.role = role;
        }
    }

    public static final class AspectInfo {
        public final AstroBody a;
        public final AstroBody b;
        public final String name;
        public final String glyph;
        public final int angle;
        public final double exactOrb;
        public final int color;

        public AspectInfo(AstroBody a, AstroBody b, String name, String glyph,
                          int angle, double exactOrb, int color) {
            this.a = a;
            this.b = b;
            this.name = name;
            this.glyph = glyph;
            this.angle = angle;
            this.exactOrb = exactOrb;
            this.color = color;
        }
    }

    public static final class BirthProfile {
        public final String westernSign;
        public final String vedicSign;
        public final String chineseZodiac;
        public final int lifePath;
        public final String element;
        public final String transitAlignment;

        public BirthProfile(String westernSign, String vedicSign, String chineseZodiac,
                            int lifePath, String element, String transitAlignment) {
            this.westernSign = westernSign;
            this.vedicSign = vedicSign;
            this.chineseZodiac = chineseZodiac;
            this.lifePath = lifePath;
            this.element = element;
            this.transitAlignment = transitAlignment;
        }
    }

    public static final class PlanetaryHour {
        public final String label;
        public final String time;
        public final String planet;
        public final String glyph;
        public final String quality;

        public PlanetaryHour(String label, String time, String planet, String glyph, String quality) {
            this.label = label;
            this.time = time;
            this.planet = planet;
            this.glyph = glyph;
            this.quality = quality;
        }
    }

    public enum WeatherModel {
        BEST_MATCH("best_match", "Best Match (Auto)"),
        ECMWF_IFS("ecmwf_ifs025", "ECMWF IFS"),
        NOAA_GFS("gfs_seamless", "NOAA GFS"),
        DWD_ICON("icon_seamless", "DWD ICON");

        public final String apiParam;
        public final String label;

        WeatherModel(String apiParam, String label) {
            this.apiParam = apiParam;
            this.label = label;
        }
    }

    public static final class Advisory {
        public final String title;
        public final String detail;
        public final int color;

        public Advisory(String title, String detail, int color) {
            this.title = title;
            this.detail = detail;
            this.color = color;
        }
    }

    public static final class HourlyPoint {
        public final String timeIso;
        public final double tempC;
        public final double cloudCover;
        public final double precipProb;
        public final double windKmh;
        public final double uvIndex;
        public final double visibilityM;
        public final double radiationWm2;
        public double apparentTempC = Double.NaN;
        public int humidityPct = -1;
        public int weatherCode = 1;
        public double precipMm = 0.0;
        public double windGustsKmh = Double.NaN;
        public double pressureHpa = Double.NaN;
        public double freezingLevelM = Double.NaN;
        public double capeJkg = Double.NaN;
        public double vpdKpa = Double.NaN;
        public boolean isDay = true;

        public HourlyPoint(String timeIso, double tempC, double cloudCover, double precipProb,
                           double windKmh, double uvIndex, double visibilityM, double radiationWm2) {
            this.timeIso = timeIso;
            this.tempC = tempC;
            this.cloudCover = cloudCover;
            this.precipProb = precipProb;
            this.windKmh = windKmh;
            this.uvIndex = uvIndex;
            this.visibilityM = visibilityM;
            this.radiationWm2 = radiationWm2;
        }
    }

    public static final class DailyPoint {
        public final String dateIso;
        public final int weatherCode;
        public final double tempMaxC;
        public final double tempMinC;
        public final double precipProbMax;
        public final double uvMax;
        public double precipSumMm = 0.0;
        public double snowfallCm = 0.0;
        public double precipHours = 0.0;
        public double sunshineHours = Double.NaN;
        public double windMaxKmh = Double.NaN;
        public String sunriseIso = "";
        public String sunsetIso = "";

        public DailyPoint(String dateIso, int weatherCode, double tempMaxC, double tempMinC,
                          double precipProbMax, double uvMax) {
            this.dateIso = dateIso;
            this.weatherCode = weatherCode;
            this.tempMaxC = tempMaxC;
            this.tempMinC = tempMinC;
            this.precipProbMax = precipProbMax;
            this.uvMax = uvMax;
        }
    }

    public static final class WeatherData {
        public boolean fallback;
        public boolean cachedFromDisk;
        public long cachedTimestampMs;
        public String modelLabel = "Best Match";
        public String localTimeIso = "";
        public String timezoneName = "";
        public double elevationM = Double.NaN;
        public double tempC;
        public double apparentTempC;
        public int humidityPct;
        public double dewPointC;
        public boolean isDay;
        public double precipMm;
        public int weatherCode;
        public int cloudCoverPct;
        public double surfacePressureHpa;
        public double mslPressureHpa;
        public String pressureTrend = "Steady →";
        public double windSpeedKmh;
        public double windDirDeg;
        public double windGustsKmh;
        public double freezingLevelM = Double.NaN;
        public double capeJkg = Double.NaN;
        public double vpdKpa = Double.NaN;
        public double yesterdayMaxC = Double.NaN;
        public double yesterdayMinC = Double.NaN;
        public int daylightDeltaMin = 0;
        public boolean hasDaylightDelta = false;
        public double todayPrecipSumMm = 0.0;
        public double todaySnowfallCm = 0.0;
        public double todayPrecipHours = 0.0;
        public double todaySunshineHours = Double.NaN;
        public String minutelySummary = "";
        public long fetchedAtMs;
        public final List<Double> minutelyPrecipMm = new ArrayList<>();
        public final List<HourlyPoint> hourly = new ArrayList<>();
        public final List<DailyPoint> daily = new ArrayList<>();
    }

    public static final class AirQualityData {
        public boolean fallback;
        public boolean cachedFromDisk;
        public long cachedTimestampMs;
        public int usAqi;
        public int euAqi;
        public int aqiMin24h = -1;
        public int aqiMax24h = -1;
        public String primaryPollutant = "PM2.5";
        public double pm25;
        public double pm10;
        public double co;
        public double no2;
        public double so2;
        public double o3;
        public double dust;
        public double aod;
        public double alderPollen;
        public double birchPollen;
        public double grassPollen;
        public double mugwortPollen;
        public double olivePollen;
        public double ragweedPollen;
    }

    public static final class IssTelemetry {
        public final double lat;
        public final double lon;
        public final double altKm;
        public final double velKmh;
        public final String visibility;
        public final boolean live;
        public boolean cachedFromDisk;
        public long fetchedAtMs;

        public IssTelemetry(double lat, double lon, double altKm, double velKmh,
                            String visibility, boolean live) {
            this.lat = lat;
            this.lon = lon;
            this.altKm = altKm;
            this.velKmh = velKmh;
            this.visibility = visibility;
            this.live = live;
        }
    }

    public static final class SearchMatch {
        public final boolean isZodiac;
        public final String name;
        public final String subtitle;
        public final String badge;

        public SearchMatch(boolean isZodiac, String name, String subtitle, String badge) {
            this.isZodiac = isZodiac;
            this.name = name;
            this.subtitle = subtitle;
            this.badge = badge;
        }
    }
}
