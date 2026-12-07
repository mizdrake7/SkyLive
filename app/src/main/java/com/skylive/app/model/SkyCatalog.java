package com.skylive.app.model;

import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.BortleClass;
import com.skylive.app.model.SkyModels.BrightStar;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.Constellation;
import com.skylive.app.model.SkyModels.DeepSpaceProbe;
import com.skylive.app.model.SkyModels.EclipseEvent;
import com.skylive.app.model.SkyModels.HighlightItem;
import com.skylive.app.model.SkyModels.JupiterEvent;
import com.skylive.app.model.SkyModels.LunarCalendarEvent;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.SearchMatch;
import com.skylive.app.model.SkyModels.ZodiacSign;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Grounded astronomy, deep-space, eclipse, meteor, and astrology catalogs
 * ported from the SkyLive web observatory (Epoch: 2026-12-03T15:24:24Z).
 */
public final class SkyCatalog {

    private SkyCatalog() {}

    /** Epoch: 2026-12-03T15:24:24Z */
    public static final long BASE_UTC_MS = 1796311464000L;
    public static final double LAHIRI_AYANAMSA_DEG = 24.2236;

    public static final int TAB_OVERVIEW = 0;
    public static final int TAB_WEATHER = 1;
    public static final int TAB_STARMAP = 2;
    public static final int TAB_SOLAR3D = 3;
    public static final int TAB_SPACE_TOOLS = 4;
    public static final int TAB_CATALOG = 5;
    public static final int TAB_ASTROLOGY = 6;

    public static final List<PlaceLocation> LOCATION_PRESETS = Collections.unmodifiableList(Arrays.asList(
            new PlaceLocation("Greenwich, UK", 51.4769, 0.0, 0.0, "UTC"),
            new PlaceLocation("New York, US", 40.7128, -74.0060, -5.0, "EST"),
            new PlaceLocation("Los Angeles, US", 34.0522, -118.2437, -8.0, "PST"),
            new PlaceLocation("Paris, FR", 48.8566, 2.3522, 1.0, "CET"),
            new PlaceLocation("Kolkata, IN", 22.5726, 88.3639, 5.5, "IST"),
            new PlaceLocation("Tokyo, JP", 35.6762, 139.6503, 9.0, "JST"),
            new PlaceLocation("Sydney, AU", -33.8688, 151.2093, 11.0, "AEDT"),
            new PlaceLocation("São Paulo, BR", -23.5505, -46.6333, -3.0, "BRT")
    ));

    public static final List<HighlightItem> HIGHLIGHTS = Collections.unmodifiableList(Arrays.asList(
            new HighlightItem("Europa Clipper Earth Flyby", "Slingshots ~3,200 km above Earth at 20:14 UTC en route to Jupiter.", "Space", TAB_SPACE_TOOLS),
            new HighlightItem("Voyager 1 Past 1 Light-Day!", "Now 25.93B km (173.34 AU) away — 24h 01m one-way radio time.", "Milestone", TAB_SPACE_TOOLS),
            new HighlightItem("Outer Planet Minor Trine", "Uranus (03° Gemini ℞), Pluto (03° Aquarius) & Neptune (01° Aries ℞).", "Astrology", TAB_ASTROLOGY),
            new HighlightItem("SkyIndex Live Weather & AQI", "Open-Meteo multi-model clouds, CAMS AQI & Stargazing Sky Score.", "Weather", TAB_WEATHER)
    ));

    public static final CelestialObject SUN = obj(
            "Sun", "Star", null, "16h 39m 33s", "-22° 09' 04\"", -26.77, -26.77, 1946.5,
            null, "1.00 AU", "Ophiuchus", 0xFFFBBF24, 0.0, 1.0, 0.0,
            "♐ 10°49′ Sagittarius", false,
            "Astronomically in Ophiuchus; astrologically at 10°49′ Sagittarius (Tropical). Solar 10.7 cm radio flux: 125 sfu."
    );

    public static final CelestialObject MOON = obj(
            "Moon", "Satellite", null, "12h 28m 10s", "-07° 57' 32\"", -8.87, -8.87, 1842.8,
            null, "384,400 km", "Virgo", 0xFFE2E8F0, 0.0, 27.32, 0.0,
            "♎ 02°08′ Libra · Hasta", false,
            "Waning Crescent (24%, age 24.37 days) in Virgo. Krishna Dashami Tithi; Hasta Nakshatra."
    );

    public static final List<CelestialObject> PLANETS = Collections.unmodifiableList(Arrays.asList(
            obj("Mercury", "Planet", null, "15h 35m 24s", "-18° 00' 42\"", -0.68, -0.68, 5.3, null, null, "Libra", 0xFF94A3B8, 0.39, 87.97, 4.1, "♏ 24°59′ Scorpio", false, "Favorable morning apparition at 15.6° solar elongation."),
            obj("Venus", "Planet", null, "13h 52m 24s", "-09° 38' 45\"", -4.86, -4.86, 37.6, null, null, "Virgo", 0xFFFEF08A, 0.72, 224.7, 3.6, "♎ 29°10′ Libra", false, "Dazzling morning beacon at mag -4.86 and 37.6″ disk."),
            obj("Mars", "Planet", null, "10h 22m 49s", "+12° 40' 06\"", 0.37, 0.37, 8.1, null, null, "Leo", 0xFFF97316, 1.52, 686.98, 2.3, "♍ 02°40′ Virgo", false, "Shining at mag 0.37 in Leo alongside Jupiter."),
            obj("Jupiter", "Planet", null, "09h 57m 30s", "+13° 19' 00\"", -2.21, -2.21, 38.6, null, null, "Leo", 0xFFFDBA74, 5.20, 4332.6, 2.15, "♌ 26°52′ Leo", false, "Largest apparent disk at 38.6″ in Leo; stations retrograde Dec 12."),
            obj("Saturn", "Planet", null, "00h 33m 21s", "+00° 47' 45\"", 0.62, 0.62, 18.0, null, null, "Cetus", 0xFFFDE68A, 9.58, 10759.0, 0.14, "♈ 07°59′ Aries ℞", true, "Ringed gas giant at mag 0.62 in Cetus; Retrograde in early Aries."),
            obj("Uranus", "Planet", null, "04h 05m 23s", "+20° 40' 38\"", 5.60, 5.60, 3.8, null, null, "Taurus", 0xFF67E8F9, 19.20, 30687.0, 1.07, "♊ 03°23′ Gemini ℞", true, "Close to opposition in Taurus; Retrograde in Gemini."),
            obj("Neptune", "Planet", null, "00h 08m 13s", "-00° 37' 55\"", 7.73, 7.73, 2.3, null, null, "Pisces", 0xFF60A5FA, 30.05, 60190.0, 0.03, "♈ 01°38′ Aries ℞", true, "Distant ice giant in Pisces; Retrograde at 01° Aries.")
    ));

    public static final List<JupiterEvent> JUPITER_EVENTS = Collections.unmodifiableList(Arrays.asList(
            new JupiterEvent(1796335980000L, "Io", "Begin Eclipse"),
            new JupiterEvent(1796348880000L, "Io", "End Occultation"),
            new JupiterEvent(1796403240000L, "Europa", "Begin Shadow Transit"),
            new JupiterEvent(1796412300000L, "Europa", "Begin Transit"),
            new JupiterEvent(1796412600000L, "Io", "Begin Shadow Transit")
    ));

    public static final List<DeepSpaceProbe> DEEP_SPACE_PROBES = Collections.unmodifiableList(Arrays.asList(
            new DeepSpaceProbe("Voyager 1", "NASA", "25.93 Billion km (173.34 AU)", "24h 01m 37s", "Interstellar Space", "First human-made object past 1 light-day from Earth (Nov 18, 2026)."),
            new DeepSpaceProbe("Voyager 2", "NASA", "21.73 Billion km (145.23 AU)", "20h 07m 52s", "Interstellar Space", "Currently in constellation Pavo; only probe to visit all 4 giant planets."),
            new DeepSpaceProbe("Europa Clipper", "NASA", "3,140–3,450 km Flyby!", "0.01s (Live Flyby)", "Earth Gravity Assist", "Closest Earth flyby Dec 3 at 20:14 UTC on its way to Jupiter."),
            new DeepSpaceProbe("Juno", "NASA", "745.4 Million km", "41m 24s", "Jupiter Orbit", "Studying Jupiter's deep interior, magnetic field, and Galilean moons."),
            new DeepSpaceProbe("James Webb (JWST)", "NASA/ESA/CSA", "1.70 Million km", "5.7 sec", "Sun-Earth L2", "Premier infrared observatory peering into the early universe."),
            new DeepSpaceProbe("Aditya-L1", "ISRO", "1.25 Million km", "4.2 sec", "Sun-Earth L1", "India's solar observatory continuously monitoring the Sun's corona & flares.")
    ));

    public static final List<CelestialObject> COMETS = Collections.unmodifiableList(Arrays.asList(
            comet("C/2024 T5 (ATLAS)", "05h 27m 52s", "-11° 41' 08\"", 12.3, 13.22, "Lepus"),
            comet("C/2026 A2 (Bok)", "21h 55m 00s", "+31° 21' 12\"", 12.3, 13.82, "Pegasus"),
            comet("161P/Hartley-IRAS", "19h 14m 55s", "+20° 25' 23\"", 12.4, 16.49, "Sagitta"),
            comet("2P/Encke", "22h 42m 40s", "+07° 11' 05\"", 12.9, 16.41, "Pegasus"),
            comet("29P/Schwassmann-Wachmann", "12h 44m 23s", "-12° 30' 02\"", 13.0, 17.87, "Corvus"),
            comet("C/2014 UN271 (Bernardinelli-Bernstein)", "07h 38m 20s", "-75° 38' 28\"", 14.4, 16.05, "Chamaeleon"),
            comet("220P/McNaught", "02h 49m 00s", "+01° 59' 37\"", 14.4, 18.73, "Cetus"),
            comet("C/2024 J3 (ATLAS)", "19h 05m 01s", "+41° 38' 15\"", 14.5, 15.18, "Lyra"),
            comet("78P/Gehrels", "08h 11m 22s", "+11° 06' 37\"", 15.0, 15.28, "Cancer"),
            comet("C/2026 W1 (Sun-Gao)", "15h 51m 31s", "+17° 16' 01\"", 15.0, 14.92, "Serpens")
    ));

    public static final List<CelestialObject> ASTEROIDS = Collections.unmodifiableList(Arrays.asList(
            asteroid("4 Vesta", "01h 01m 15s", "-03° 25' 17\"", 7.38, "Cetus"),
            asteroid("1 Ceres", "07h 45m 04s", "+26° 11' 18\"", 7.58, "Gemini"),
            asteroid("2 Pallas", "00h 53m 35s", "-21° 27' 15\"", 8.99, "Cetus"),
            asteroid("3 Juno", "20h 54m 46s", "-13° 47' 39\"", 10.17, "Aquarius"),
            asteroid("6 Hebe", "10h 25m 28s", "+07° 46' 24\"", 10.34, "Leo"),
            asteroid("192 Nausikaa", "00h 12m 54s", "+10° 34' 12\"", 10.39, "Pisces"),
            asteroid("18 Melpomene", "20h 57m 33s", "-18° 30' 17\"", 10.46, "Capricornus"),
            asteroid("9 Metis", "22h 41m 35s", "-14° 10' 45\"", 10.74, "Aquarius"),
            asteroid("8 Flora", "20h 52m 01s", "-21° 10' 54\"", 10.94, "Capricornus"),
            asteroid("349 Dembowska", "21h 57m 06s", "-18° 41' 00\"", 11.13, "Capricornus")
    ));

    public static final List<CelestialObject> METEOR_SHOWERS = Collections.unmodifiableList(Arrays.asList(
            meteor("Puppid-Velids", "multiple", "08h 11m 00s", "-45° 00' 00\"", "10", "medium", "—"),
            meteor("Northern Taurids", "12 Nov", "03h 53m 00s", "+22° 00' 00\"", "5", "bright", "Comet Encke"),
            meteor("Sigma Hydrids", "11 Dec", "08h 30m 00s", "+02° 00' 00\"", "3", "medium", "—"),
            meteor("November Orionids", "28 Nov", "06h 05m 00s", "+16° 00' 00\"", "3", "medium", "—"),
            meteor("Phoenicids", "2 Dec", "01h 11m 00s", "-53° 00' 00\"", "variable", "medium", "289P/Blanpain")
    ));

    public static final List<CelestialObject> DEEP_SKY = Collections.unmodifiableList(Arrays.asList(
            dso("M45 (Pleiades)", "Open Cluster", "03h 47m 00s", "+24° 07' 00\"", 1.6, "110′", "0.38 kly", "Taurus", "The Seven Sisters open cluster, easily visible to the naked eye."),
            dso("M31 (Andromeda Galaxy)", "Spiral Galaxy", "00h 42m 44s", "+41° 16' 08\"", 3.4, "178′×63′", "2,530 kly", "Andromeda", "Nearest major spiral galaxy to the Milky Way."),
            dso("M44 (Beehive Cluster)", "Open Cluster", "08h 40m 06s", "+19° 59' 00\"", 3.7, "95′", "0.58 kly", "Cancer", "Praesepe open cluster, dazzling in binoculars."),
            dso("M42 (Orion Nebula)", "Diffuse Nebula", "05h 35m 24s", "-05° 27' 00\"", 4.0, "85′×60′", "1.3–1.6 kly", "Orion", "Closest massive star-forming region to Earth."),
            dso("M35", "Open Cluster", "06h 08m 54s", "+24° 20' 00\"", 5.3, "28′", "2.8 kly", "Gemini", "Rich binocular open cluster at the foot of Gemini."),
            dso("M33 (Triangulum Galaxy)", "Spiral Galaxy", "01h 33m 54s", "+30° 39' 00\"", 5.7, "73′×45′", "2,730 kly", "Triangulum", "Face-on Local Group spiral galaxy."),
            dso("M37", "Open Cluster", "05h 52m 24s", "+32° 33' 00\"", 6.2, "24′", "4.4 kly", "Auriga", "Richest of the three famous Auriga open clusters."),
            dso("M36 (Pinwheel Cluster)", "Open Cluster", "05h 36m 06s", "+34° 08' 00\"", 6.3, "12′", "4.1 kly", "Auriga", "Young open cluster of hot blue-white stars."),
            dso("M38 (Starfish Cluster)", "Open Cluster", "05h 28m 24s", "+35° 50' 00\"", 7.4, "21′", "4.2 kly", "Auriga", "Cross-shaped open star cluster in Auriga."),
            dso("M1 (Crab Nebula)", "Supernova Remnant", "05h 34m 32s", "+22° 00' 52\"", 8.4, "6′×4′", "6.3 kly", "Taurus", "Remnant of the historic SN 1054 supernova.")
    ));

    public static final List<LunarCalendarEvent> MOON_CALENDAR_DEC2026 = Collections.unmodifiableList(Arrays.asList(
            new LunarCalendarEvent("Last Quarter", 1796105340000L, "LQ", "50% illuminated (waning)"),
            new LunarCalendarEvent("New Moon", 1796777520000L, "NM", "Darkest skies for deep-sky observing"),
            new LunarCalendarEvent("Lunar Apogee", 1796972340000L, "AP", "Farthest from Earth · 406,436 km"),
            new LunarCalendarEvent("First Quarter", 1797486180000L, "FQ", "50% illuminated (waxing)"),
            new LunarCalendarEvent("Full Moon (Christmas Supermoon)", 1798075680000L, "FM", "Second consecutive Supermoon of late 2026"),
            new LunarCalendarEvent("Lunar Perigee", 1798101480000L, "PR", "Closest to Earth · 356,648 km"),
            new LunarCalendarEvent("Last Quarter", 1798657140000L, "LQ", "Closing lunar phase of 2026")
    ));

    public static final List<EclipseEvent> ECLIPSES_2027 = Collections.unmodifiableList(Arrays.asList(
            new EclipseEvent(1801929600000L, "2027-02-06", "Solar", "Annular Solar Eclipse", "Southern South America, Atlantic & West Africa"),
            new EclipseEvent(1803165180000L, "2027-02-20", "Lunar", "Penumbral Lunar Eclipse", "Americas, Europe, Africa & Asia (Feb 21 IST)"),
            new EclipseEvent(1815926580000L, "2027-07-18", "Lunar", "Penumbral Lunar Eclipse", "East Africa, Asia & Australia"),
            new EclipseEvent(1817201220000L, "2027-08-02", "Solar", "Total Solar Eclipse", "Totality: S. Spain, North Africa & Middle East"),
            new EclipseEvent(1818486840000L, "2027-08-17", "Lunar", "Penumbral Lunar Eclipse", "Pacific & the Americas")
    ));

    public static final List<ZodiacSign> ZODIAC_SIGNS = Collections.unmodifiableList(Arrays.asList(
            new ZodiacSign("Aries", "Mesha", "♈", "Fire", "Cardinal", "Mars", 0xFFF87171, "Personal momentum strengthens; Saturn & Neptune retrograde in your sign reward disciplined long-term vision."),
            new ZodiacSign("Taurus", "Vrishabha", "♉", "Earth", "Fixed", "Venus", 0xFF4ADE80, "Stay alert on impulse spending; romance and creative adventure re-emerge with Venus at 29° Libra."),
            new ZodiacSign("Gemini", "Mithuna", "♊", "Air", "Mutable", "Mercury", 0xFF38BDF8, "Uranus retrograde at 03° Gemini trines Pluto, sparking bold breakthroughs and mental agility."),
            new ZodiacSign("Cancer", "Karka", "♋", "Water", "Cardinal", "Moon", 0xFF818CF8, "Community, wellness routines, and warm gatherings take priority under the waning Libra Moon."),
            new ZodiacSign("Leo", "Simha", "♌", "Fire", "Fixed", "Sun", 0xFFFB923C, "Jupiter at 26° Leo amplifies confidence, vitality, and financial momentum ahead of its Dec 12 station."),
            new ZodiacSign("Virgo", "Kanya", "♍", "Earth", "Mutable", "Mercury", 0xFF34D399, "Mars at 02° Virgo drives sharp focus and income stability; practice calm listening in close dialogues."),
            new ZodiacSign("Libra", "Tula", "♎", "Air", "Cardinal", "Venus", 0xFF60A5FA, "Moon (02° Libra) and Venus (29° Libra) spotlight partnerships, diplomacy, and thoughtful financial choices."),
            new ZodiacSign("Scorpio", "Vrishchika", "♏", "Water", "Fixed", "Pluto / Mars", 0xFFA78BFA, "Mercury at 24° Scorpio deepens intuition and creative collaboration; keep conversations authentic."),
            new ZodiacSign("Sagittarius", "Dhanu", "♐", "Fire", "Mutable", "Jupiter", 0xFFFBBF24, "Sun at 10° Sagittarius energizes networking, learning, and fresh wellness routines; vet flashy offers carefully."),
            new ZodiacSign("Capricorn", "Makara", "♑", "Earth", "Cardinal", "Saturn", 0xFF2DD4BF, "Thoughtful gestures deepen relationships while steady strategic effort builds lasting status."),
            new ZodiacSign("Aquarius", "Kumbha", "♒", "Air", "Fixed", "Uranus / Saturn", 0xFF22D3EE, "Pluto at 03° Aquarius and North Node (23° Aquarius) boost professional skill growth and teamwork."),
            new ZodiacSign("Pisces", "Meena", "♓", "Water", "Mutable", "Neptune / Jupiter", 0xFFC084FC, "High inner resilience and financial steadiness; balance hard work with restorative rest.")
    ));

    public static final String[] NAKSHATRAS = {
            "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha",
            "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
            "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    };

    public static final List<AstroBody> ASTRO_BODIES = Collections.unmodifiableList(Arrays.asList(
            new AstroBody("Sun", "☉", 250.819, false, 0xFFFBBF24, true, "Core vitality, purpose & illumination"),
            new AstroBody("Moon", "☽", 182.134, false, 0xFFE2E8F0, true, "Emotional tides, instinct & reflection"),
            new AstroBody("Mercury", "☿", 234.977, false, 0xFF94A3B8, true, "Intellect, research & communication"),
            new AstroBody("Venus", "♀", 209.166, false, 0xFFFEF08A, true, "Harmony, aesthetics, love & value"),
            new AstroBody("Mars", "♂", 152.665, false, 0xFFF97316, true, "Drive, precision action & courage"),
            new AstroBody("Jupiter", "♃", 146.860, false, 0xFFFDBA74, true, "Expansion, wisdom & creative luck"),
            new AstroBody("Saturn", "♄", 7.989, true, 0xFFFDE68A, true, "Structure, mastery & karmic tests"),
            new AstroBody("Uranus", "♅", 63.380, true, 0xFF67E8F9, true, "Innovation, disruption & awakening"),
            new AstroBody("Neptune", "♆", 1.641, true, 0xFF60A5FA, true, "Imagination, spirituality & intuition"),
            new AstroBody("Pluto", "♇", 303.601, false, 0xFFC084FC, true, "Transformation, power & renewal"),
            new AstroBody("Chiron", "⚷", 26.810, true, 0xFFFB7185, false, "Healing, mentorship & resilience"),
            new AstroBody("North Node (Rahu)", "☊", 323.821, true, 0xFF34D399, false, "Collective destiny & growth edge"),
            new AstroBody("South Node (Ketu)", "☋", 143.821, true, 0xFF94A3B8, false, "Past mastery & spiritual release")
    ));

    public static final List<BortleClass> BORTLE_DATA = Collections.unmodifiableList(Arrays.asList(
            new BortleClass(1, "Excellent Dark-Sky Site", "7.6–8.0", "Zodiacal light, gegenschein, and M33 are obvious to the naked eye. Milky Way casts faint shadows.", new String[]{"M33 Naked Eye", "Faint Comets (14+ mag)", "Zodiacal Band", "Milky Way Core"}),
            new BortleClass(2, "Typical Truly Dark Site", "7.1–7.5", "Airglow weakly visible along horizon. Clouds appear as dark holes against the starry sky.", new String[]{"M31 & M33 Naked Eye", "C/2024 T5 (8\" scope)", "Gegenschein", "Rich Nebulae"}),
            new BortleClass(3, "Rural Sky", "6.6–7.0", "Low light domes on the horizon. Milky Way still appears complex with rich dust lanes.", new String[]{"M42 & M31 Detailed", "M1 Crab Nebula", "4 Vesta (Binos)", "Active Meteors"}),
            new BortleClass(4, "Rural / Suburban Transition", "6.1–6.5", "Light domes visible in several directions; Milky Way well above horizon shows structure.", new String[]{"M45, M42, M31", "Uranus (Binos)", "M35–M38 Clusters", "Bright Meteors"}),
            new BortleClass(5, "Suburban Sky", "5.6–6.0", "Milky Way washed out near horizon, faint overhead. Clouds noticeably brighter than dark sky.", new String[]{"M42 & M45 Clear", "M31 Core (Binos)", "All Bright Planets", "Jupiter Moons"}),
            new BortleClass(6, "Bright Suburban Sky", "5.1–5.5", "Milky Way only visible near zenith. M31 barely visible to naked eye; M33 requires binoculars.", new String[]{"Planets & Moon", "M45 Pleiades", "M42 Core", "Double Stars"}),
            new BortleClass(7, "Suburban / Urban Transition", "4.6–5.0", "Entire sky has a grayish-white hue. Milky Way invisible; M31 and M44 faint even in binoculars.", new String[]{"Jupiter & Saturn", "Venus & Mars", "M45 & M42 (Scope)", "Lunar Craters"}),
            new BortleClass(8, "City Sky", "4.1–4.5", "Sky glows whitish-gray or orange; you can read newspaper headlines outdoors. Only bright constellations remain.", new String[]{"Moon & Planets", "Bright Open Clusters", "ISS Passes", "Double Stars"}),
            new BortleClass(9, "Inner-City Sky", "≤ 4.0", "Entire sky brightly lit. Only the Moon, bright planets, and a few brightest stars are visible.", new String[]{"Moon Craters", "Jupiter & Saturn", "Venus & Mars", "Brightest Stars"})
    ));

    public static final List<BrightStar> BRIGHT_STARS = Collections.unmodifiableList(Arrays.asList(
            new BrightStar("Sirius", 101.287, -16.716, -1.46, 0xFFDBEAFE),
            new BrightStar("Canopus", 95.988, -52.696, -0.74, 0xFFFEF9C3),
            new BrightStar("Arcturus", 213.915, 19.182, -0.05, 0xFFFDBA74),
            new BrightStar("Vega", 279.234, 38.784, 0.03, 0xFFE0F2FE),
            new BrightStar("Capella", 79.172, 45.998, 0.08, 0xFFFEF08A),
            new BrightStar("Rigel", 78.634, -8.202, 0.13, 0xFFBAE6FD),
            new BrightStar("Procyon", 114.825, 5.225, 0.34, 0xFFFEF3C7),
            new BrightStar("Betelgeuse", 88.793, 7.407, 0.50, 0xFFFCA5A5),
            new BrightStar("Achernar", 24.428, -57.237, 0.46, 0xFFBAE6FD),
            new BrightStar("Altair", 297.696, 8.868, 0.76, 0xFFF8FAFC),
            new BrightStar("Aldebaran", 68.980, 16.509, 0.86, 0xFFFDBA74),
            new BrightStar("Spica", 201.298, -11.161, 0.97, 0xFFBFDBFE),
            new BrightStar("Antares", 247.352, -26.432, 0.96, 0xFFF87171),
            new BrightStar("Pollux", 116.329, 28.026, 1.14, 0xFFFED7AA),
            new BrightStar("Fomalhaut", 344.413, -29.622, 1.16, 0xFFF1F5F9),
            new BrightStar("Deneb", 310.358, 45.280, 1.25, 0xFFE0F2FE),
            new BrightStar("Regulus", 152.093, 11.967, 1.35, 0xFFBFDBFE),
            new BrightStar("Castor", 113.649, 31.888, 1.58, 0xFFF8FAFC),
            new BrightStar("Bellatrix", 81.283, 6.350, 1.64, 0xFFBAE6FD),
            new BrightStar("Elnath", 81.573, 28.607, 1.65, 0xFFE0F2FE),
            new BrightStar("Alnilam", 84.053, -1.202, 1.69, 0xFFBAE6FD),
            new BrightStar("Alnitak", 85.190, -1.943, 1.77, 0xFFBAE6FD),
            new BrightStar("Mintaka", 83.002, -0.299, 2.23, 0xFFBAE6FD),
            new BrightStar("Saiph", 86.939, -9.670, 2.09, 0xFFBAE6FD),
            new BrightStar("Polaris", 37.954, 89.264, 1.98, 0xFFFEF9C3),
            new BrightStar("Dubhe", 165.932, 61.751, 1.79, 0xFFFDE68A),
            new BrightStar("Merak", 165.460, 56.382, 2.37, 0xFFF8FAFC),
            new BrightStar("Phecda", 178.458, 53.695, 2.44, 0xFFF8FAFC),
            new BrightStar("Megrez", 183.857, 57.033, 3.31, 0xFFF8FAFC),
            new BrightStar("Alioth", 193.507, 55.960, 1.77, 0xFFF8FAFC),
            new BrightStar("Mizar", 200.981, 54.925, 2.27, 0xFFF8FAFC),
            new BrightStar("Alkaid", 206.885, 49.313, 1.86, 0xFFBAE6FD),
            new BrightStar("Caph", 2.295, 59.150, 2.27, 0xFFFEF3C7),
            new BrightStar("Schedar", 10.127, 56.537, 2.23, 0xFFFDBA74),
            new BrightStar("Gamma Cas", 14.177, 60.717, 2.47, 0xFFBAE6FD),
            new BrightStar("Ruchbah", 21.454, 60.235, 2.68, 0xFFF1F5F9),
            new BrightStar("Segin", 28.599, 63.670, 3.37, 0xFFBFDBFE),
            new BrightStar("Alpheratz", 2.097, 29.091, 2.06, 0xFFE0F2FE),
            new BrightStar("Scheat", 345.944, 28.083, 2.42, 0xFFFCA5A5),
            new BrightStar("Markab", 346.190, 15.205, 2.49, 0xFFE0F2FE),
            new BrightStar("Algenib", 3.309, 15.184, 2.83, 0xFFBAE6FD),
            new BrightStar("Sadr", 305.557, 40.257, 2.20, 0xFFFEF9C3),
            new BrightStar("Gienah Cyg", 311.553, 33.970, 2.46, 0xFFFED7AA),
            new BrightStar("Albireo", 292.680, 27.960, 3.08, 0xFFFDE68A),
            new BrightStar("Delta Cyg", 296.244, 45.131, 2.87, 0xFFE0F2FE),
            new BrightStar("Mirfak", 51.081, 49.861, 1.80, 0xFFFEF3C7),
            new BrightStar("Algol", 47.042, 40.956, 2.12, 0xFFE0F2FE),
            new BrightStar("Denebola", 177.265, 14.572, 2.14, 0xFFF8FAFC),
            new BrightStar("Algieba", 154.993, 19.841, 2.08, 0xFFFDE68A)
    ));

    public static final List<Constellation> CONSTELLATION_LINES = Collections.unmodifiableList(Arrays.asList(
            new Constellation("Orion", new String[][]{{"Betelgeuse", "Bellatrix"}, {"Bellatrix", "Mintaka"}, {"Mintaka", "Alnilam"}, {"Alnilam", "Alnitak"}, {"Alnitak", "Betelgeuse"}, {"Mintaka", "Rigel"}, {"Alnitak", "Saiph"}, {"Rigel", "Saiph"}}),
            new Constellation("Ursa Major", new String[][]{{"Dubhe", "Merak"}, {"Merak", "Phecda"}, {"Phecda", "Megrez"}, {"Megrez", "Dubhe"}, {"Megrez", "Alioth"}, {"Alioth", "Mizar"}, {"Mizar", "Alkaid"}}),
            new Constellation("Cassiopeia", new String[][]{{"Caph", "Schedar"}, {"Schedar", "Gamma Cas"}, {"Gamma Cas", "Ruchbah"}, {"Ruchbah", "Segin"}}),
            new Constellation("Pegasus", new String[][]{{"Alpheratz", "Scheat"}, {"Scheat", "Markab"}, {"Markab", "Algenib"}, {"Algenib", "Alpheratz"}}),
            new Constellation("Cygnus", new String[][]{{"Deneb", "Sadr"}, {"Sadr", "Albireo"}, {"Gienah Cyg", "Sadr"}, {"Sadr", "Delta Cyg"}}),
            new Constellation("Gemini", new String[][]{{"Castor", "Pollux"}}),
            new Constellation("Leo", new String[][]{{"Regulus", "Algieba"}, {"Algieba", "Denebola"}}),
            new Constellation("Taurus", new String[][]{{"Aldebaran", "Elnath"}}),
            new Constellation("Perseus", new String[][]{{"Mirfak", "Algol"}})
    ));

    public static List<CelestialObject> allObjects() {
        List<CelestialObject> all = new ArrayList<>();
        all.add(SUN);
        all.add(MOON);
        all.addAll(PLANETS);
        all.addAll(DEEP_SKY);
        all.addAll(COMETS);
        all.addAll(ASTEROIDS);
        all.addAll(METEOR_SHOWERS);
        return all;
    }

    public static CelestialObject findObjectByName(String name) {
        if (name == null) return null;
        for (CelestialObject o : allObjects()) {
            if (o.name.equalsIgnoreCase(name)) return o;
        }
        return null;
    }

    public static List<SearchMatch> searchCatalog(String query) {
        if (query == null) return Collections.emptyList();
        String q = query.trim().toLowerCase(Locale.US);
        if (q.isEmpty()) return Collections.emptyList();

        List<SearchMatch> matches = new ArrayList<>();
        for (CelestialObject o : allObjects()) {
            boolean nameMatch = o.name.toLowerCase(Locale.US).contains(q);
            boolean constMatch = o.constellation != null && o.constellation.toLowerCase(Locale.US).contains(q);
            if (nameMatch || constMatch) {
                String badge = o.dsoType != null ? o.dsoType : o.type;
                matches.add(new SearchMatch(false, o.name, o.constellation != null ? o.constellation : "", badge));
                if (matches.size() >= 8) break;
            }
        }
        for (ZodiacSign z : ZODIAC_SIGNS) {
            if (z.name.toLowerCase(Locale.US).contains(q) || z.vedic.toLowerCase(Locale.US).contains(q)) {
                matches.add(new SearchMatch(true, z.name, z.vedic, "Zodiac"));
                if (matches.size() >= 12) break;
            }
        }
        return matches;
    }

    private static CelestialObject obj(
            String name, String type, String dsoType, String raStr, String decStr,
            double mag, double magPred, double diameterArcsec, String sizeStr, String distStr,
            String constellation, int color, double orbitAU, double periodDays, double baseAngle,
            String tropSign, boolean retrograde, String note) {
        return new CelestialObject(name, type, dsoType, raStr, decStr, mag, magPred,
                diameterArcsec, sizeStr, distStr, constellation, color, orbitAU, periodDays,
                baseAngle, tropSign, retrograde, note, null, null, null, null);
    }

    private static CelestialObject comet(String name, String ra, String dec, double mag, double magPred, String constellation) {
        return new CelestialObject(name, "Comet", null, ra, dec, mag, magPred,
                0, null, null, constellation, 0xFF34D399, 0, 0, 0, null, false,
                "Periodic / long-period comet tracked by COBS & JPL.", null, null, null, null);
    }

    private static CelestialObject asteroid(String name, String ra, String dec, double mag, String constellation) {
        return new CelestialObject(name, "Asteroid", null, ra, dec, mag, mag,
                0, null, null, constellation, 0xFFF59E0B, 0, 0, 0, null, false,
                "Main-belt asteroid / dwarf planet.", null, null, null, null);
    }

    private static CelestialObject meteor(String name, String peak, String ra, String dec, String zhr, String rating, String parent) {
        return new CelestialObject(name, "Meteor Shower", null, ra, dec, 2.0, 2.0,
                0, null, null, null, 0xFFC084FC, 0, 0, 0, null, false,
                "Active meteor shower radiant (Peak: " + peak + ", ZHR: " + zhr + ").",
                peak, zhr, rating, parent);
    }

    private static CelestialObject dso(String name, String dsoType, String ra, String dec,
                                       double mag, String size, String dist, String constellation, String note) {
        return new CelestialObject(name, "Deep Sky", dsoType, ra, dec, mag, mag,
                0, size, dist, constellation, 0xFFF472B6, 0, 0, 0, null, false, note, null, null, null, null);
    }
}
