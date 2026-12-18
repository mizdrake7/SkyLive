package com.skylive.app.model;

import com.skylive.app.model.SkyModels.Advisory;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.AspectInfo;
import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.BirthProfile;
import com.skylive.app.model.SkyModels.DailyPoint;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.HourlyPoint;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.PlanetaryHour;
import com.skylive.app.model.SkyModels.SignPosition;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.TelescopeMetrics;
import com.skylive.app.model.SkyModels.WeatherData;
import com.skylive.app.model.SkyModels.ZodiacSign;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-math astronomy, weather fallback, telescope optics, and astrology calculations.
 * Zero Android dependencies for fast JVM unit testing.
 */
public final class AstronomyMath {

    private AstronomyMath() {}

    private static final Pattern RA_PATTERN =
            Pattern.compile("(\\d+)h\\s*(\\d+)m(?:\\s*(\\d+(?:\\.\\d+)?)s)?");
    private static final Pattern DEC_PATTERN =
            Pattern.compile("([+-]?)(\\d+)°\\s*(\\d+)['′](?:\\s*(\\d+(?:\\.\\d+)?)[\"″])?");

    private static final String[] COMPASS_DIRS = {
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
    };

    private static final String[] MONTHS = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private static final String[] WEEKDAYS = {
            "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    };

    public static double parseRA(String raStr) {
        if (raStr == null) return 0.0;
        Matcher m = RA_PATTERN.matcher(raStr);
        if (!m.find()) return 0.0;
        double h = Double.parseDouble(m.group(1));
        double min = Double.parseDouble(m.group(2));
        double s = m.group(3) != null ? Double.parseDouble(m.group(3)) : 0.0;
        return (h + min / 60.0 + s / 3600.0) * 15.0;
    }

    public static double parseDec(String decStr) {
        if (decStr == null) return 0.0;
        Matcher m = DEC_PATTERN.matcher(decStr);
        if (!m.find()) return 0.0;
        double sign = "-".equals(m.group(1)) ? -1.0 : 1.0;
        double d = Double.parseDouble(m.group(2));
        double min = Double.parseDouble(m.group(3));
        double s = m.group(4) != null ? Double.parseDouble(m.group(4)) : 0.0;
        return sign * (d + min / 60.0 + s / 3600.0);
    }

    public static double norm360(double deg) {
        double r = deg % 360.0;
        return r < 0.0 ? r + 360.0 : r;
    }

    public static double julianDate(long utcMs) {
        return utcMs / 86400000.0 + 2440587.5;
    }

    public static double getLSTDeg(long utcMs, double lonDeg) {
        double d = julianDate(utcMs) - 2451545.0;
        double gmst = norm360(280.46061837 + 360.98564736629 * d);
        return norm360(gmst + lonDeg);
    }

    public static HorizonPos equatorialToHorizontal(double raDeg, double decDeg,
                                                    double latDeg, double lonDeg, long utcMs) {
        double lst = getLSTDeg(utcMs, lonDeg);
        double ha = norm360(lst - raDeg);
        if (ha > 180.0) ha -= 360.0;

        double latR = Math.toRadians(latDeg);
        double decR = Math.toRadians(decDeg);
        double haR = Math.toRadians(ha);

        double sinAlt = Math.sin(decR) * Math.sin(latR)
                + Math.cos(decR) * Math.cos(latR) * Math.cos(haR);
        double alt = Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, sinAlt))));
        double cosAlt = Math.cos(Math.toRadians(alt));

        double az = 0.0;
        if (Math.abs(cosAlt) > 1e-6 && Math.abs(Math.cos(latR)) > 1e-6) {
            double cosAz = (Math.sin(decR) - Math.sin(Math.toRadians(alt)) * Math.sin(latR))
                    / (cosAlt * Math.cos(latR));
            az = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cosAz))));
            if (Math.sin(haR) > 0.0) az = 360.0 - az;
        }
        return new HorizonPos(alt, az);
    }

    public static SunTimes computeSunTimes(double latDeg, double lonDeg, double tzHours) {
        double sunDec = SkyCatalog.SUN.decDeg;
        double transitLocal = 12.0 - (lonDeg / 15.0 - tzHours) - 10.1 / 60.0;
        double latR = Math.toRadians(latDeg);
        double decR = Math.toRadians(sunDec);
        double cosH0 = (Math.sin(Math.toRadians(-0.833)) - Math.sin(latR) * Math.sin(decR))
                / (Math.cos(latR) * Math.cos(decR));

        if (cosH0 > 1.0) {
            return new SunTimes("Polar Night", fmtHour(transitLocal), "Polar Night", 6.0, 18.0);
        }
        if (cosH0 < -1.0) {
            return new SunTimes("Midnight Sun", fmtHour(transitLocal), "Midnight Sun", 0.0, 24.0);
        }
        double halfDay = Math.toDegrees(Math.acos(cosH0)) / 15.0;
        double riseH = transitLocal - halfDay;
        double setH = transitLocal + halfDay;
        return new SunTimes(fmtHour(riseH), fmtHour(transitLocal), fmtHour(setH), riseH, setH);
    }

    public static String fmtHour(double h) {
        double hr = ((h % 24.0) + 24.0) % 24.0;
        int wholeH = (int) Math.floor(hr);
        int mins = (int) Math.floor((hr - wholeH) * 60.0);
        return String.format(Locale.US, "%02d:%02d", wholeH, mins);
    }

    public static String fmtLST(double deg) {
        double hrs = norm360(deg) / 15.0;
        int h = (int) Math.floor(hrs);
        int m = (int) Math.floor((hrs - h) * 60.0);
        return String.format(Locale.US, "%02dh %02dm", h, m);
    }

    public static String fmtLocalDateTime(long utcMs, double tzHours, String tzLabel) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(utcMs + Math.round(tzHours * 3600000.0));
        return String.format(Locale.US, "%04d-%02d-%02d %02d:%02d %s",
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), tzLabel);
    }

    public static String fmtLocalShortDate(long utcMs, double tzHours) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(utcMs + Math.round(tzHours * 3600000.0));
        return MONTHS[cal.get(Calendar.MONTH)] + " " + cal.get(Calendar.DAY_OF_MONTH);
    }

    public static String fmtLocalShortTime(long utcMs, double tzHours) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(utcMs + Math.round(tzHours * 3600000.0));
        return String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE));
    }

    public static double localHourFraction(long utcMs, double tzHours) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(utcMs + Math.round(tzHours * 3600000.0));
        return cal.get(Calendar.HOUR_OF_DAY)
                + cal.get(Calendar.MINUTE) / 60.0
                + cal.get(Calendar.SECOND) / 3600.0;
    }

    public static String formatIsoDayShort(String isoDate) {
        if (isoDate == null || isoDate.length() < 10) return "--";
        try {
            int y = Integer.parseInt(isoDate.substring(0, 4));
            int m = Integer.parseInt(isoDate.substring(5, 7));
            int d = Integer.parseInt(isoDate.substring(8, 10));
            Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            cal.set(y, m - 1, d, 12, 0, 0);
            String wd = WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1];
            return wd + ", " + MONTHS[m - 1] + " " + d;
        } catch (Exception e) {
            return isoDate;
        }
    }

    public static String compassDir(double az) {
        int idx = (int) Math.round(norm360(az) / 22.5) % 16;
        return COMPASS_DIRS[idx];
    }

    public static int computeStargazingScore(double cloudCoverPct, double humidityPct,
                                             double aod, double moonIllumFraction) {
        double cloudPenalty = cloudCoverPct * 0.65;
        double humPenalty = Math.max(0.0, humidityPct - 55.0) * 0.35;
        double aodPenalty = Math.min(18.0, aod * 35.0);
        double moonPenalty = moonIllumFraction * 12.0;
        int raw = (int) Math.round(100.0 - cloudPenalty - humPenalty - aodPenalty - moonPenalty);
        return Math.max(5, Math.min(99, raw));
    }

    public static TelescopeMetrics computeTelescopeMetrics(double apertureMm, double focalMm,
                                                           double eyepieceMm, double afovDeg, double barlow) {
        double ap = Math.max(30.0, apertureMm);
        double fl = Math.max(150.0, focalMm);
        double ep = Math.max(2.0, eyepieceMm);
        double afov = Math.max(30.0, afovDeg);
        double b = Math.max(1.0, barlow);

        double mag = (fl * b) / ep;
        double fRatio = fl / ap;
        double exitPupil = ap / mag;
        double tfovDeg = afov / mag;
        double tfovArcsec = tfovDeg * 3600.0;
        double dawes = 116.0 / ap;
        double limMag = 2.0 + 5.0 * Math.log10(ap);
        return new TelescopeMetrics(mag, fRatio, exitPupil, tfovDeg, tfovArcsec, dawes, limMag);
    }

    public static String wmoLabel(int code) {
        switch (code) {
            case 0: return "Clear Sky";
            case 1: return "Mainly Clear";
            case 2: return "Partly Cloudy";
            case 3: return "Overcast";
            case 45: return "Fog";
            case 48: return "Rime Fog";
            case 51: return "Light Drizzle";
            case 53: return "Drizzle";
            case 55: return "Dense Drizzle";
            case 61: return "Light Rain";
            case 63: return "Moderate Rain";
            case 65: return "Heavy Rain";
            case 71: return "Light Snow";
            case 73: return "Snow";
            case 75: return "Heavy Snow";
            case 80: return "Rain Showers";
            case 81: return "Moderate Showers";
            case 82: return "Violent Showers";
            case 95: return "Thunderstorm";
            case 96: return "Thunderstorm + Hail";
            case 99: return "Severe Thunderstorm";
            default: return "Partly Cloudy";
        }
    }

    public static String wmoSymbol(int code) {
        if (code == 0) return "☀";
        if (code == 1 || code == 2) return "⛅";
        if (code == 3) return "☁";
        if (code == 45 || code == 48) return "🌫";
        if (code >= 71 && code <= 77) return "❄";
        if (code >= 95) return "⛈";
        return "🌧";
    }

    public static String fmtTemp(double tempC, boolean fahrenheit) {
        if (Double.isNaN(tempC)) return "--°";
        double val = fahrenheit ? (tempC * 9.0 / 5.0 + 32.0) : tempC;
        return Math.round(val) + "°" + (fahrenheit ? "F" : "C");
    }

    public static SignPosition lonToSignData(double lonDeg) {
        double n = norm360(lonDeg);
        int idx = (int) Math.floor(n / 30.0) % 12;
        double degInSign = n - idx * 30.0;
        int d = (int) Math.floor(degInSign);
        int m = (int) Math.floor((degInSign - d) * 60.0);
        String degStr = String.format(Locale.US, "%02d°%02d′", d, m);
        return new SignPosition(SkyCatalog.ZODIAC_SIGNS.get(idx), idx, degStr);
    }

    public static String lonToNakshatra(double siderealLonDeg) {
        double n = norm360(siderealLonDeg);
        int nakIdx = (int) Math.floor(n / (360.0 / 27.0)) % 27;
        int pada = (int) Math.floor((n % (360.0 / 27.0)) / (360.0 / 108.0)) + 1;
        return SkyCatalog.NAKSHATRAS[nakIdx] + " (P" + pada + ")";
    }

    public static List<AspectInfo> computeAspects(List<AstroBody> bodies) {
        String[] names = {"Conjunction", "Sextile", "Square", "Trine", "Opposition"};
        String[] glyphs = {"☌", "⚹", "□", "△", "☍"};
        int[] angles = {0, 60, 90, 120, 180};
        int[] orbs = {7, 5, 6, 6, 7};
        int[] colors = {0xFFFBBF24, 0xFF38BDF8, 0xFFFB7185, 0xFF34D399, 0xFFEF4444};

        List<AstroBody> majors = new ArrayList<>();
        for (AstroBody b : bodies) {
            if (b.major) majors.add(b);
        }

        List<AspectInfo> out = new ArrayList<>();
        for (int i = 0; i < majors.size(); i++) {
            for (int j = i + 1; j < majors.size(); j++) {
                double diff = Math.abs(majors.get(i).lonDeg - majors.get(j).lonDeg);
                if (diff > 180.0) diff = 360.0 - diff;
                for (int k = 0; k < angles.length; k++) {
                    double exactOrb = Math.abs(diff - angles[k]);
                    if (exactOrb <= orbs[k]) {
                        out.add(new AspectInfo(majors.get(i), majors.get(j),
                                names[k], glyphs[k], angles[k], exactOrb, colors[k]));
                        break;
                    }
                }
            }
        }
        Collections.sort(out, new Comparator<AspectInfo>() {
            @Override
            public int compare(AspectInfo x, AspectInfo y) {
                return Double.compare(x.exactOrb, y.exactOrb);
            }
        });
        return out;
    }

    public static BirthProfile calculateBirthProfile(int year, int month, int day) {
        Calendar jan0 = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        jan0.set(year, Calendar.JANUARY, 1, 0, 0, 0);
        jan0.set(Calendar.MILLISECOND, 0);
        Calendar target = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        target.set(year, month - 1, day, 0, 0, 0);
        target.set(Calendar.MILLISECOND, 0);

        int doy = (int) Math.floor((target.getTimeInMillis() - jan0.getTimeInMillis()) / 86400000.0) + 1;
        double sunLon = norm360((doy - 80) * (360.0 / 365.25));
        SignPosition trop = lonToSignData(sunLon);
        SignPosition sid = lonToSignData(norm360(sunLon - SkyCatalog.LAHIRI_AYANAMSA_DEG));

        String[] animals = {"Monkey", "Rooster", "Dog", "Pig", "Rat", "Ox", "Tiger", "Rabbit", "Dragon", "Snake", "Horse", "Goat"};
        String[] elements = {"Metal", "Metal", "Water", "Water", "Wood", "Wood", "Fire", "Fire", "Earth", "Earth"};
        int yAnimal = ((year % 12) + 12) % 12;
        int yElem = ((year % 10) + 10) % 10;
        String chinese = elements[yElem] + " " + animals[yAnimal];

        String digits = "" + year + month + day;
        int lp = 0;
        for (int i = 0; i < digits.length(); i++) {
            char c = digits.charAt(i);
            if (Character.isDigit(c)) lp += (c - '0');
        }
        while (lp > 9 && lp != 11 && lp != 22 && lp != 33) {
            int next = 0;
            String s = String.valueOf(lp);
            for (int i = 0; i < s.length(); i++) next += (s.charAt(i) - '0');
            lp = next;
        }

        double sep = Math.abs(sunLon - 250.819);
        if (sep > 180.0) sep = 360.0 - sep;
        String rel;
        if (sep < 15.0) rel = "Solar Return / Conjunction — peak vitality and fresh yearly reset!";
        else if (Math.abs(sep - 120.0) < 15.0) rel = "Harmonic Trine to the Sagittarius Sun — effortless creative & social flow.";
        else if (Math.abs(sep - 60.0) < 15.0) rel = "Supportive Sextile to the Sun — great day for networking & new ideas.";
        else if (Math.abs(sep - 90.0) < 15.0) rel = "Dynamic Square to the Sun — channel tension into decisive action.";
        else if (Math.abs(sep - 180.0) < 15.0) rel = "Polar Opposition to the Sun — clarity through relationships & balance.";
        else rel = "Steady background transit under the Waning Crescent Libra Moon.";

        return new BirthProfile(
                trop.sign.glyph + " " + trop.sign.name,
                sid.sign.vedic + " (" + sid.sign.name + ")",
                chinese,
                lp,
                trop.sign.element,
                rel
        );
    }

    public static List<PlanetaryHour> computePlanetaryHours(SunTimes sunTimes) {
        String[] planets = {"Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon", "Saturn"};
        String[] glyphs = {"♃", "♂", "☉", "♀", "☿", "☽", "♄"};
        String[] qualities = {
                "Expansion & Luck", "Action & Drive", "Leadership & Clarity",
                "Harmony & Art", "Study & Trade", "Intuition & Rest", "Discipline & Focus"
        };

        double rise = sunTimes.riseHour;
        double set = sunTimes.setHour;
        double dayLen = Math.max(4.0, set - rise);
        double dayH = dayLen / 12.0;
        double nightH = (24.0 - dayLen) / 12.0;

        List<PlanetaryHour> list = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int idx = i % 7;
            list.add(new PlanetaryHour("Day " + (i + 1), fmtHour(rise + i * dayH),
                    planets[idx], glyphs[idx], qualities[idx]));
        }
        for (int i = 0; i < 6; i++) {
            int idx = (12 + i) % 7;
            list.add(new PlanetaryHour("Night " + (i + 1), fmtHour(set + i * nightH),
                    planets[idx], glyphs[idx], qualities[idx]));
        }
        return list;
    }

    public static IssTelemetry computeIssFallback(long utcMs) {
        double t = (utcMs / 1000.0) % 5574.0;
        if (t < 0) t += 5574.0;
        double phase = (t / 5574.0) * Math.PI * 2.0;
        double lat = 51.6 * Math.sin(phase);
        double lon = (((t / 5574.0) * 360.0 - 180.0) + 180.0) % 360.0 - 180.0;
        return new IssTelemetry(lat, lon, 419.6, 27584.0, "Orbital Model", false);
    }

    public static WeatherData buildFallbackWeather(PlaceLocation loc, long baseUtcMs) {
        double baseT = Math.max(-2.0, Math.min(28.0, 27.0 - Math.abs(loc.lat) * 0.42));
        WeatherData w = new WeatherData();
        w.fallback = true;
        w.modelLabel = "Estimated Offline";
        w.tempC = baseT;
        w.apparentTempC = baseT - 0.5;
        w.humidityPct = 58;
        w.dewPointC = baseT - 7.5;
        w.isDay = false;
        w.precipMm = 0.0;
        w.weatherCode = 1;
        w.cloudCoverPct = 22;
        w.surfacePressureHpa = 1015.0;
        w.mslPressureHpa = 1016.0;
        w.windSpeedKmh = 11.4;
        w.windDirDeg = 315.0;
        w.windGustsKmh = 18.2;
        w.fetchedAtMs = baseUtcMs;

        for (int i = 0; i < 24; i++) {
            int hh = (15 + i) % 24;
            String iso = String.format(Locale.US, "2026-12-03T%02d:00", hh);
            double t = baseT + Math.sin((hh - 9) * Math.PI / 12.0) * 4.5;
            double clouds = 18 + (i % 5) * 7;
            double precip = (i % 7 == 0) ? 15.0 : 5.0;
            double wind = 8.0 + (i % 4) * 2.2;
            double uv = (hh >= 8 && hh <= 16) ? Math.sin((hh - 7) * Math.PI / 10.0) * 6.0 : 0.0;
            double rad = (hh >= 8 && hh <= 16) ? 420.0 : 0.0;
            w.hourly.add(new HourlyPoint(iso, t, clouds, precip, wind, uv, 14000.0, rad));
        }

        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        for (int d = 0; d < 14; d++) {
            cal.setTimeInMillis(baseUtcMs + d * 86400000L);
            String dateIso = String.format(Locale.US, "%04d-%02d-%02d",
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
            w.daily.add(new DailyPoint(
                    dateIso,
                    d % 4 == 0 ? 2 : 1,
                    baseT + 4.2 + Math.sin(d) * 1.5,
                    baseT - 4.1 + Math.cos(d) * 1.2,
                    d % 3 == 0 ? 20.0 : 5.0,
                    5.5
            ));
        }
        return w;
    }

    public static AirQualityData buildFallbackAqi() {
        AirQualityData aq = new AirQualityData();
        aq.fallback = true;
        aq.usAqi = 48;
        aq.euAqi = 34;
        aq.pm25 = 11.8;
        aq.pm10 = 21.4;
        aq.o3 = 54.0;
        aq.no2 = 14.2;
        aq.so2 = 4.1;
        aq.co = 260.0;
        aq.dust = 12.0;
        aq.aod = 0.19;
        return aq;
    }

    // ==================== SKYINDEX ATMOSPHERE & METEOROLOGY HELPERS ====================

    public static double computeWetBulbC(double tempC, int humidityPct) {
        if (Double.isNaN(tempC) || humidityPct < 5 || humidityPct > 100) return Double.NaN;
        double rh = humidityPct;
        return tempC * Math.atan(0.151977 * Math.sqrt(rh + 8.313659))
                + Math.atan(tempC + rh)
                - Math.atan(rh - 1.676331)
                + 0.00391838 * Math.pow(rh, 1.5) * Math.atan(0.023101 * rh)
                - 4.686035;
    }

    public static double computeAirDensityKgM3(double pressureHpa, double tempC) {
        if (Double.isNaN(pressureHpa) || Double.isNaN(tempC) || pressureHpa <= 0) return Double.NaN;
        double tK = tempC + 273.15;
        return tK > 0 ? (pressureHpa * 100.0) / (287.05 * tK) : Double.NaN;
    }

    public static double computeAbsoluteHumidityGm3(double tempC, int humidityPct) {
        if (Double.isNaN(tempC) || humidityPct < 0 || humidityPct > 100) return Double.NaN;
        double tK = tempC + 273.15;
        if (tK <= 0) return Double.NaN;
        double es = 6.112 * Math.exp((17.67 * tempC) / (tempC + 243.5));
        double e = es * (humidityPct / 100.0);
        return (e * 216.68) / tK;
    }

    public static double computeVpdKpa(double tempC, int humidityPct) {
        if (Double.isNaN(tempC) || humidityPct < 0 || humidityPct > 100) return Double.NaN;
        double es = 0.6108 * Math.exp((17.27 * tempC) / (tempC + 237.3));
        double ea = es * (humidityPct / 100.0);
        return Math.max(0.0, es - ea);
    }

    public static String beaufortLabel(double kmh) {
        if (Double.isNaN(kmh) || kmh < 0) return "";
        if (kmh < 2.0) return "Calm";
        if (kmh < 6.0) return "Light air";
        if (kmh < 12.0) return "Light breeze";
        if (kmh < 20.0) return "Gentle breeze";
        if (kmh < 29.0) return "Moderate breeze";
        if (kmh < 39.0) return "Fresh breeze";
        if (kmh < 50.0) return "Strong breeze";
        if (kmh < 62.0) return "Near gale";
        if (kmh < 75.0) return "Gale";
        return "Storm force";
    }

    public static String uvCategory(double uv) {
        if (Double.isNaN(uv) || uv < 0) return "";
        if (uv < 3.0) return "Low";
        if (uv < 6.0) return "Moderate";
        if (uv < 8.0) return "High";
        if (uv < 11.0) return "Very high";
        return "Extreme";
    }

    public static String capeCategory(double cape) {
        if (Double.isNaN(cape) || cape < 0) return "";
        if (cape < 300.0) return "Stable";
        if (cape < 1000.0) return "Marginal";
        if (cape < 2500.0) return "Moderate storm energy";
        return "High storm potential";
    }

    public static String vpdCategory(double vpd) {
        if (Double.isNaN(vpd) || vpd < 0) return "";
        if (vpd < 0.4) return "Humid air";
        if (vpd <= 1.2) return "Balanced";
        if (vpd <= 1.6) return "Dry air";
        return "Very dry";
    }

    public static String solarCategory(double wm2) {
        if (Double.isNaN(wm2) || wm2 < 0) return "";
        if (wm2 <= 10.0) return "Night / dark";
        if (wm2 < 200.0) return "Low";
        if (wm2 < 600.0) return "Moderate";
        if (wm2 < 850.0) return "Strong";
        return "Intense";
    }

    public static String dewPointComfortLabel(double dewC) {
        if (Double.isNaN(dewC)) return "";
        if (dewC < 10.0) return "Crisp & dry";
        if (dewC < 16.0) return "Comfortable";
        if (dewC < 20.0) return "Slightly humid";
        if (dewC < 24.0) return "Muggy";
        return "Oppressive";
    }

    public static String visibilityLabel(double meters) {
        if (Double.isNaN(meters) || meters < 0) return "";
        if (meters < 2000.0) return "Poor visibility";
        if (meters < 6000.0) return "Moderate haze";
        if (meters < 12000.0) return "Good visibility";
        return "Crisp clarity";
    }

    public static String aqiAdvice(int usAqi) {
        if (usAqi <= 50) return "Air quality is satisfactory with minimal health risk.";
        if (usAqi <= 100) return "Acceptable air quality; sensitive groups should limit prolonged exertion.";
        if (usAqi <= 150) return "Unhealthy for sensitive groups outdoors.";
        if (usAqi <= 200) return "Unhealthy — reduce prolonged or heavy outdoor exertion.";
        return "Very unhealthy — avoid strenuous outdoor activities.";
    }

    public static String buildMinutelySummary(List<Double> minutelyMm) {
        if (minutelyMm == null || minutelyMm.isEmpty()) return "";
        int firstWet = -1, lastWet = -1;
        double peak = 0.0;
        for (int i = 0; i < minutelyMm.size(); i++) {
            double p = minutelyMm.get(i);
            if (p > 0.05) {
                if (firstWet < 0) firstWet = i;
                lastWet = i;
                if (p > peak) peak = p;
            }
        }
        if (firstWet < 0) return "Dry across the next 2 hours";
        String intensity = peak >= 2.0 ? "Heavy precipitation"
                : (peak >= 0.5 ? "Moderate rain" : "Light rain");
        if (firstWet == 0) {
            if (lastWet == minutelyMm.size() - 1) return intensity + " continuing for 2 hours";
            return intensity + " stopping in ~" + ((lastWet + 1) * 15) + " min";
        }
        return intensity + " starting in ~" + (firstWet * 15) + " min";
    }

    public static List<Advisory> buildAdvisories(WeatherData w, AirQualityData aq, boolean fahrenheit) {
        List<Advisory> out = new ArrayList<>();
        if (w == null) return out;
        if (w.weatherCode >= 95) {
            out.add(new Advisory("Thunderstorm Alert", "Active thunderstorm nearby. Avoid exposed high ground.", 0xFFF59E0B));
        } else if (w.weatherCode == 65 || w.weatherCode == 67 || w.weatherCode == 82) {
            out.add(new Advisory("Heavy Precipitation", "Heavy or freezing rain expected. Watch for slick roads & low visibility.", 0xFF38BDF8));
        }
        if (w.windGustsKmh >= 50.0 || w.windSpeedKmh >= 42.0) {
            double peak = Math.max(w.windGustsKmh, w.windSpeedKmh);
            out.add(new Advisory("High Wind Advisory", "Gusts up to " + Math.round(peak) + " km/h (" + beaufortLabel(peak) + ").", 0xFFFB923C));
        }
        if (w.isDay && (w.tempC >= 36.0 || w.apparentTempC >= 38.0)) {
            out.add(new Advisory("Heat Advisory", "Extreme heat (" + fmtTemp(w.apparentTempC, fahrenheit) + " feels-like). Hydrate & limit midday sun.", 0xFFEF4444));
        }
        if (!w.daily.isEmpty() && w.daily.get(0).tempMinC <= 0.0) {
            out.add(new Advisory("Freeze / Frost Watch", "Temperatures dropping to " + fmtTemp(w.daily.get(0).tempMinC, fahrenheit) + ".", 0xFF60A5FA));
        }
        if (aq != null && aq.usAqi >= 151) {
            out.add(new Advisory("Air Quality Alert", "US AQI " + aq.usAqi + " — " + aqiAdvice(aq.usAqi), 0xFFFB7185));
        }
        if (!w.daily.isEmpty() && w.daily.get(0).uvMax >= 8.0) {
            out.add(new Advisory("High UV Advisory", String.format(Locale.US, "Peak UV %.1f (%s). Sunglasses & SPF recommended.", w.daily.get(0).uvMax, uvCategory(w.daily.get(0).uvMax)), 0xFFFBBF24));
        }
        return out;
    }

    public static String fmtRelativeCacheTime(long cachedMs, double tzHours) {
        if (cachedMs <= 0L) return "Cached";
        return fmtLocalShortTime(cachedMs, tzHours);
    }
}
