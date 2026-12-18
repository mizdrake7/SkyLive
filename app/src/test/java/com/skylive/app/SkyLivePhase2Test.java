package com.skylive.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.skylive.app.data.SkyRepository;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels;
import com.skylive.app.ui.SkyTheme;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Unit tests for Phase 2 additions: theme preference resolution, offline cache envelopes,
 * SkyIndex atmospheric telemetry calculations, and advisory generation.
 */
public class SkyLivePhase2Test {

    @Test
    public void themeModeResolution_handlesSavedAndLegacyValues() {
        assertEquals(SkyTheme.Mode.AMOLED_BLACK, SkyTheme.resolveMode("AMOLED_BLACK", false));
        assertEquals(SkyTheme.Mode.LIGHT, SkyTheme.resolveMode("LIGHT", false));
        assertEquals(SkyTheme.Mode.COSMIC_DARK, SkyTheme.resolveMode("UNKNOWN_MODE", true));
        assertEquals(SkyTheme.Mode.AMOLED_BLACK, SkyTheme.resolveMode(null, true));
        assertEquals(SkyTheme.Mode.COSMIC_DARK, SkyTheme.resolveMode(null, false));
    }

    @Test
    public void themePalette_enforcesTrueAmoledBlackAndCosmicDarkTokens() {
        SkyTheme cosmic = new SkyTheme(false, SkyTheme.Mode.COSMIC_DARK);
        SkyTheme amoled = new SkyTheme(false, SkyTheme.Mode.AMOLED_BLACK);
        SkyTheme nvAmoled = new SkyTheme(true, SkyTheme.Mode.AMOLED_BLACK);

        assertEquals(0xFF000000, amoled.bgRoot);
        assertEquals(0xFF000000, amoled.bgCanvas);
        assertNotEquals(0xFF000000, cosmic.bgRoot);
        assertTrue(amoled.amoledBlack);
        assertFalse(cosmic.amoledBlack);
        assertEquals(0xFF000000, nvAmoled.bgRoot);
    }

    @Test
    public void cacheEnvelope_checksStalenessAndSanitizesKeys() {
        long now = 1_750_000_000_000L;
        SkyRepository.CacheEnvelope fresh = new SkyRepository.CacheEnvelope(now - 60_000L, "{\"ok\":true}");
        assertFalse(fresh.isStale(now, 15 * 60_000L));
        assertTrue(fresh.isStale(now, 30_000L));

        SkyRepository.CacheEnvelope empty = new SkyRepository.CacheEnvelope(now, "");
        assertTrue(empty.isStale(now, 60_000L));

        SkyRepository.CacheEnvelope legacyZeroTs = new SkyRepository.CacheEnvelope(0L, "{\"ok\":true}");
        assertTrue(legacyZeroTs.isStale(now, 60_000L));

        String safe = SkyRepository.sanitizeFilename("cache_weather_28.61/77.21:ecmwf");
        assertFalse(safe.contains("/"));
        assertFalse(safe.contains(":"));
        assertEquals("cache", SkyRepository.sanitizeFilename(""));
    }

    @Test
    public void placeLocationKey_formatsStableCachePrefix() {
        SkyModels.PlaceLocation a = new SkyModels.PlaceLocation("Tokyo", 35.6762, 139.6503, 9.0, "Asia/Tokyo");
        SkyModels.PlaceLocation b = new SkyModels.PlaceLocation("Tokyo JP", 35.67621, 139.65029, 9.0, "Asia/Tokyo");
        assertEquals(a.key(), b.key());
        assertEquals("ecmwf_ifs025", SkyModels.WeatherModel.ECMWF_IFS.apiParam);
    }

    @Test
    public void skyIndexAtmosphericPhysics_withinPhysicalBounds() {
        // At 25C and 60% RH, wet-bulb is strictly below dry-bulb and above 15C
        double wetBulb = AstronomyMath.computeWetBulbC(25.0, 60);
        assertTrue("Wet bulb should sit below 25C: " + wetBulb, wetBulb < 25.0 && wetBulb > 15.0);

        // At 25C and 100% RH, wet-bulb matches dry-bulb closely
        double wetBulbSat = AstronomyMath.computeWetBulbC(25.0, 100);
        assertEquals(25.0, wetBulbSat, 0.8);

        // Standard sea-level 1013.25 hPa, 15C -> ~1.225 kg/m^3
        double rho = AstronomyMath.computeAirDensityKgM3(1013.25, 15.0);
        assertEquals(1.225, rho, 0.01);

        // Absolute humidity positive at typical summer humidity
        double absHum = AstronomyMath.computeAbsoluteHumidityGm3(25.0, 60);
        assertTrue("Expected ~13.8 g/m^3, got " + absHum, absHum > 11.0 && absHum < 17.0);

        // VPD at 50% RH and 25C should be ~1.58 kPa
        double vpd = AstronomyMath.computeVpdKpa(25.0, 50);
        assertEquals(1.58, vpd, 0.25);
    }

    @Test
    public void skyIndexLabelsAndAdvisories_categorizeConditions() {
        assertEquals("Calm", AstronomyMath.beaufortLabel(1.0));
        assertEquals("Gale", AstronomyMath.beaufortLabel(65.0));
        assertEquals("Low", AstronomyMath.uvCategory(2.0));
        assertEquals("Extreme", AstronomyMath.uvCategory(12.0));
        assertEquals("Stable", AstronomyMath.capeCategory(40.0));
        assertEquals("High storm potential", AstronomyMath.capeCategory(2600.0));

        assertEquals("Dry across the next 2 hours",
                AstronomyMath.buildMinutelySummary(Arrays.asList(0.0, 0.0, 0.02, 0.0)));
        assertTrue(AstronomyMath.buildMinutelySummary(Arrays.asList(0.0, 0.0, 0.6, 0.6))
                .contains("starting in ~30 min"));

        SkyModels.PlaceLocation loc = new SkyModels.PlaceLocation("Test", 0.0, 0.0, 0.0, "UTC");
        SkyModels.WeatherData severe = AstronomyMath.buildFallbackWeather(loc, 1_700_000_000_000L);
        severe.weatherCode = 95;
        severe.windGustsKmh = 62.0;
        severe.isDay = true;
        severe.tempC = 38.0;
        severe.apparentTempC = 41.0;

        SkyModels.AirQualityData poorAq = AstronomyMath.buildFallbackAqi();
        poorAq.usAqi = 165;

        List<SkyModels.Advisory> advisories = AstronomyMath.buildAdvisories(severe, poorAq, false);
        assertTrue("Expected thunderstorm, wind, heat, and AQI advisories", advisories.size() >= 4);
    }

    @Test
    public void localHourFraction_respectsTimezoneWrap() {
        // Midnight UTC + +5.5h IST => 05:30 local (5.5h)
        double ist = AstronomyMath.localHourFraction(0L, 5.5);
        assertEquals(5.5, ist, 0.01);
        // Midnight UTC + -5.0h EST => 19:00 local (19.0h)
        double est = AstronomyMath.localHourFraction(0L, -5.0);
        assertEquals(19.0, est, 0.01);
    }

    @Test
    public void emptyCollectionsHandledGracefullyInHelpers() {
        assertEquals("", AstronomyMath.buildMinutelySummary(Collections.emptyList()));
        assertTrue(AstronomyMath.buildAdvisories(null, null, false).isEmpty());
    }

    @Test
    public void overviewLaunchTelemetry_runsCleanlyAcrossAllLocationsAndCatalog() {
        long now = 1_750_000_000_000L;
        for (SkyModels.PlaceLocation loc : SkyCatalog.LOCATION_PRESETS) {
            SkyModels.WeatherData w = AstronomyMath.buildFallbackWeather(loc, now);
            SkyModels.AirQualityData aq = AstronomyMath.buildFallbackAqi();
            SkyModels.SunTimes st = AstronomyMath.computeSunTimes(loc.lat, loc.lon, loc.tzHours);
            String dt = AstronomyMath.fmtLocalDateTime(now, loc.tzHours, loc.tzName);
            String lst = AstronomyMath.fmtLST(AstronomyMath.getLSTDeg(now, loc.lon));
            int score = AstronomyMath.computeStargazingScore(w.cloudCoverPct, w.humidityPct, aq.aod, 0.24);
            assertTrue(st.sunrise != null && !st.sunrise.isEmpty());
            assertTrue(st.transit != null && !st.transit.isEmpty());
            assertTrue(st.sunset != null && !st.sunset.isEmpty());
            assertTrue(dt != null && !dt.isEmpty());
            assertTrue(lst != null && !lst.isEmpty());
            assertTrue(score >= 0 && score <= 100);
            for (SkyModels.CelestialObject p : SkyCatalog.PLANETS) {
                SkyModels.HorizonPos hz = AstronomyMath.equatorialToHorizontal(p.raDeg, p.decDeg, loc.lat, loc.lon, now);
                assertFalse(Double.isNaN(hz.altDeg));
                assertFalse(Double.isNaN(hz.azDeg));
                assertTrue(hz.compass != null && !hz.compass.isEmpty());
            }
        }
        assertFalse(SkyCatalog.HIGHLIGHTS.isEmpty());
        assertFalse(SkyCatalog.JUPITER_EVENTS.isEmpty());
    }
}
