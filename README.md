# TheSkyLive — Web Observatory & Lightweight Open-Source Android App

**SkyLive** combines the original zero-build web observatory ([`index.html`](index.html)) with a lightweight, zero-dependency, open-source Android application (`minSdk 24`, `targetSdk 35`) built purely on the Android SDK — modeled after [SkyIndex](https://github.com/mizdrake7/SkyIndex).

- **Live Web App (GitHub Pages):** https://mizdrake7.github.io/SkyLive/
- **Native Android App (`app/`):** Hardware-accelerated custom `Canvas` views, offline caching, GPS & worldwide city search, and zero third-party runtime libraries.

---

## Features

### 1. Sky Overview & Planetary Telemetry
- **Live / Showcase Clock Mode**: Switch between live real-time ephemerides and the grounded `2026-12-03` showcase epoch, with local Sunrise, Transit, Sunset, and Local Sidereal Time (LST).
- **Sun & Moon Discs (`SunMoonDiscView`)**: Vector-drawn solar disc and lunar phase terminator with live Altitude, Azimuth, R.A., Declination, and Zodiac positions.
- **Planets Table & Apparent Sizes (`ApparentSizesView`)**: Mercury through Neptune with live horizon visibility color-coding (`≥30°`, `<30°`, `Below`), proportional apparent angular diameters in arcseconds, and quick jump to **Star Map** or **3D System**.
- **Jupiter & Saturn Moons (`JupiterMoonsView`, `SaturnMoonsView`)**: Interactive ±48h time scrubber for Io, Europa, Ganymede & Callisto, upcoming Galilean phenomena in local time, and Saturn's inclined rings with 5 major moons.
- **Red-Light Night Vision Mode**: One-tap `Red` toggle shifts the entire UI and custom `Canvas` charts into a dark-adapted red palette for telescope sessions.

### 2. SkyIndex Weather & CAMS Air Quality
- **Animated Sky Hero (`AnimatedWeatherHeroView`)**: Lifecycle-aware `Choreographer` sky canvas with rain, snow, and twinkling starfield animations plus a 0–100 **Stargazing Sky Index**.
- **Multi-Model Open-Meteo Forecasts**: Switch between `Best Match (Auto)`, `ECMWF IFS`, `NOAA GFS`, and `DWD ICON`, with `°C / °F` toggle and offline `SharedPreferences` caching.
- **Atmospheric Telemetry & 24-Hour Curves (`HourlyChartView`)**: 8 detail metric tiles, touch-scrubbable 24-hour curves (**Temp**, **Clouds**, **Rain %**, **Wind**, **UV**), and a 12-hour quick strip.
- **CAMS Air Quality & Extended Forecast (`TempRangeBarView`, `SunArcView`)**: US & EU AQI, PM₂.₅, PM₁₀, O₃, NO₂, Dust, CO/SO₂, Aerosol Optical Depth (AOD), 7-day / 14-day temperature range bars, and parabolic daylight path.

### 3. Interactive Planetarium Star Map (`StarMapView`)
- Stereographic zenith all-sky projection with Alt/Az horizon grid, ecliptic path, 49 bright stars, 9 constellation stick figures, Sun, Moon, Planets, Messier deep-sky objects, Comets, Asteroids, and Meteor Radiants.
- Supports tap-to-inspect targeting, ±12h time-shift scrubber, real-time sky animation, 8 layer checkboxes, Quick Locate chips, and **Save PNG** export to `Pictures/SkyLive`.

### 4. Interactive 3D-Projected Solar System (`SolarSystemView`)
- Pure-SDK 3D perspective projection on `Canvas` (zero WebGL/Three.js overhead) with touch-drag orbital rotation, `+ / −` zoom, variable simulation speeds (`1s = 1 day` to `1s = 1 year`), Saturn rings, and per-planet camera lock.

### 5. ISS Live Tracker, Space Weather & Observing Tools
- **Live ISS Ground Track (`IssGroundTrackView`)**: Real-time orbital telemetry via WhereTheISS.at with automatic orbital propagation fallback, observer marker, and visibility footprint.
- **NOAA SWPC Space Weather & Deep-Space Probes**: Live planetary Kp index fetch + fallback, solar flux, aurora alerts, and JPL/DSN distances for Voyager 1 & 2, Europa Clipper, Juno, JWST, and Aditya-L1.
- **Telescope & Eyepiece FOV Simulator (`EyepieceFovView`)**: Calculates magnification, focal ratio, true FOV, exit pupil, Dawes' limit, and limiting magnitude with a simulated reticle view.
- **Bortle Dark-Sky Scale Explorer**: Interactive Class 1–9 slider with Naked-Eye Limiting Magnitude (NELM) and recommended targets.

### 6. Sky Catalog, Lunar Calendar & Eclipses
- Altitude filter (`All`, `Above Horizon`, `Alt ≥ 30°`) and sorting (`Mag`, `Altitude`, `Name`) across Messier DSOs, Top 10 Comets, Top 10 Asteroids, and Active Meteor Showers, plus the December 2026 Lunar Calendar and 2027 NASA Eclipse schedule.

### 7. Western Tropical & Vedic Sidereal Astrology (`AstroWheelView`)
- Interactive transit wheel with Western Tropical and Vedic Sidereal (Lahiri Ayanamsa `24°13′`) toggle, aspect chords, Vedic Panchang, Element & Modality balance, exact aspects, personal Natal/Chinese/Life Path calculator, Chaldean Planetary Hours (`Hora`), and daily Zodiac transit guide.

---

## Architecture & Build

- **Language & SDK**: Java 11, pure Android SDK (`minSdk 24`, `targetSdk 35`), `android.useAndroidX=false`.
- **Dependencies**: Zero runtime external dependencies (`junit:junit:4.13.2` for JVM unit tests only).
- **Build locally**:
  ```bash
  gradle test --no-daemon
  gradle assembleDebug assembleRelease --no-daemon
  ```
- **Build & upload APKs to sendit.sh locally**:
  ```bash
  ./scripts/build-and-upload.sh
  ```
- **CI**: [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) runs unit tests and builds/signs Debug & Release APKs automatically on push or manual dispatch.

## Data Sources
- [Open-Meteo Forecast & Geocoding API](https://open-meteo.com/)
- [Open-Meteo / CAMS Air Quality API](https://open-meteo.com/en/docs/air-quality-api)
- [WhereTheISS.at API](https://wheretheiss.at/)
- [NOAA SWPC Planetary K-Index](https://www.swpc.noaa.gov/)
- Grounded ephemeris, deep-space, eclipse, and Panchang datasets (Epoch: `2026-12-03`)

## License
MIT License — see [`LICENSE`](LICENSE).
