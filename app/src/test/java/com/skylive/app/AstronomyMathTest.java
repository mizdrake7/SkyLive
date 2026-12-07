package com.skylive.app;

import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AirQualityData;
import com.skylive.app.model.SkyModels.AspectInfo;
import com.skylive.app.model.SkyModels.BirthProfile;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.IssTelemetry;
import com.skylive.app.model.SkyModels.PlanetaryHour;
import com.skylive.app.model.SkyModels.SignPosition;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.TelescopeMetrics;
import com.skylive.app.model.SkyModels.WeatherData;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class AstronomyMathTest {

    @Test
    public void parseRaAndDec_validStrings_returnsExpectedDegrees() {
        double ra = AstronomyMath.parseRA("12h 00m 00s");
        assertEquals(180.0, ra, 1e-4);

        double decNeg = AstronomyMath.parseDec("-22° 30' 00\"");
        assertEquals(-22.5, decNeg, 1e-4);

        double decPos = AstronomyMath.parseDec("+45° 15′ 00″");
        assertEquals(45.25, decPos, 1e-4);
    }

    @Test
    public void equatorialToHorizontal_returnsValidAltitudeAndAzimuth() {
        HorizonPos pos = AstronomyMath.equatorialToHorizontal(
                SkyCatalog.SUN.raDeg, SkyCatalog.SUN.decDeg,
                51.4769, 0.0, SkyCatalog.BASE_UTC_MS);
        assertTrue(pos.altDeg >= -90.0 && pos.altDeg <= 90.0);
        assertTrue(pos.azDeg >= 0.0 && pos.azDeg <= 360.0);
        assertNotNull(pos.compass);
        assertFalse(pos.compass.isEmpty());
    }

    @Test
    public void computeSunTimes_midLatitude_computesDaylightWindow() {
        SunTimes st = AstronomyMath.computeSunTimes(51.4769, 0.0, 0.0);
        assertNotNull(st.sunrise);
        assertNotNull(st.transit);
        assertNotNull(st.sunset);
        assertTrue(st.setHour > st.riseHour);
        assertFalse("Polar Night".equals(st.sunrise));
    }

    @Test
    public void computeStargazingScore_clampsBetween5And99() {
        int clear = AstronomyMath.computeStargazingScore(0.0, 40.0, 0.05, 0.0);
        int overcast = AstronomyMath.computeStargazingScore(100.0, 95.0, 0.8, 1.0);
        assertTrue(clear >= 90 && clear <= 99);
        assertTrue(overcast >= 5 && overcast <= 35);
    }

    @Test
    public void computeTelescopeMetrics_computesExpectedOptics() {
        TelescopeMetrics m = AstronomyMath.computeTelescopeMetrics(200.0, 1200.0, 10.0, 68.0, 1.0);
        assertEquals(120.0, m.magnification, 1e-4);
        assertEquals(6.0, m.focalRatio, 1e-4);
        assertEquals(200.0 / 120.0, m.exitPupilMm, 1e-4);
        assertEquals(68.0 / 120.0, m.tfovDeg, 1e-4);
        assertEquals(116.0 / 200.0, m.dawesLimitArcsec, 1e-4);
        assertTrue(m.limitingMag > 13.0);
    }

    @Test
    public void astrologyHelpers_returnValidSignNakshatraAspectsAndHours() {
        SignPosition sp = AstronomyMath.lonToSignData(250.819);
        assertEquals("Sagittarius", sp.sign.name);

        String nakUttara = AstronomyMath.lonToNakshatra(157.9);
        assertTrue(nakUttara.contains("Uttara Phalguni"));

        String nakHasta = AstronomyMath.lonToNakshatra(165.0);
        assertTrue(nakHasta.contains("Hasta"));

        List<AspectInfo> aspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
        assertFalse(aspects.isEmpty());

        BirthProfile bp = AstronomyMath.calculateBirthProfile(1998, 7, 15);
        assertNotNull(bp.westernSign);
        assertNotNull(bp.vedicSign);
        assertTrue(bp.chineseZodiac.contains("Tiger"));
        assertTrue(bp.lifePath >= 1 && bp.lifePath <= 33);

        SunTimes st = AstronomyMath.computeSunTimes(22.5726, 88.3639, 5.5);
        List<PlanetaryHour> hours = AstronomyMath.computePlanetaryHours(st);
        assertEquals(18, hours.size());
    }

    @Test
    public void fallbacks_producePopulatedWeatherAqiAndIss() {
        WeatherData w = AstronomyMath.buildFallbackWeather(SkyCatalog.LOCATION_PRESETS.get(0), SkyCatalog.BASE_UTC_MS);
        assertTrue(w.fallback);
        assertEquals(24, w.hourly.size());
        assertEquals(14, w.daily.size());

        AirQualityData aq = AstronomyMath.buildFallbackAqi();
        assertTrue(aq.fallback);
        assertTrue(aq.usAqi > 0);

        IssTelemetry iss = AstronomyMath.computeIssFallback(SkyCatalog.BASE_UTC_MS);
        assertFalse(iss.live);
        assertTrue(iss.lat >= -52.0 && iss.lat <= 52.0);
        assertTrue(iss.lon >= -180.0 && iss.lon <= 180.0);
    }
}
