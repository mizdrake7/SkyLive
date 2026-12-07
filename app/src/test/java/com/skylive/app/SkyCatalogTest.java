package com.skylive.app;

import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.BrightStar;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.Constellation;
import com.skylive.app.model.SkyModels.SearchMatch;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

public class SkyCatalogTest {

    @Test
    public void catalogPopulated_withExpectedCounts() {
        assertEquals(8, SkyCatalog.LOCATION_PRESETS.size());
        assertEquals(7, SkyCatalog.PLANETS.size());
        assertEquals(10, SkyCatalog.DEEP_SKY.size());
        assertEquals(10, SkyCatalog.COMETS.size());
        assertEquals(10, SkyCatalog.ASTEROIDS.size());
        assertEquals(5, SkyCatalog.METEOR_SHOWERS.size());
        assertEquals(12, SkyCatalog.ZODIAC_SIGNS.size());
        assertEquals(27, SkyCatalog.NAKSHATRAS.length);
        assertEquals(9, SkyCatalog.BORTLE_DATA.size());
    }

    @Test
    public void constellationLines_referenceKnownBrightStars() {
        Set<String> starIds = new HashSet<>();
        for (BrightStar s : SkyCatalog.BRIGHT_STARS) {
            starIds.add(s.id);
        }
        for (Constellation c : SkyCatalog.CONSTELLATION_LINES) {
            for (String[] pair : c.pairs) {
                assertTrue("Missing star " + pair[0], starIds.contains(pair[0]));
                assertTrue("Missing star " + pair[1], starIds.contains(pair[1]));
            }
        }
    }

    @Test
    public void searchCatalog_findsPlanetsAndZodiacSigns() {
        List<SearchMatch> jup = SkyCatalog.searchCatalog("jupiter");
        assertFalse(jup.isEmpty());
        assertEquals("Jupiter", jup.get(0).name);

        List<SearchMatch> sag = SkyCatalog.searchCatalog("sagittarius");
        assertFalse(sag.isEmpty());
        assertTrue(sag.stream().anyMatch(m -> m.isZodiac && "Sagittarius".equals(m.name)));

        CelestialObject m42 = SkyCatalog.findObjectByName("M42 (Orion Nebula)");
        assertNotNull(m42);
        assertEquals("Orion", m42.constellation);
    }
}
