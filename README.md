# SkyLive v1.3 — Web Observatory & Native Material 3 Android App

**SkyLive** combines a mobile-responsive, zero-build web observatory ([`index.html`](index.html)) with a lightweight, zero-dependency, open-source native Android application (`minSdk 24`, `targetSdk 35`, `v1.3`) built purely on the Android SDK — modeled after [SkyIndex](https://github.com/mizdrake7/SkyIndex).

- **Live Web App (GitHub Pages):** https://mizdrake7.github.io/SkyLive/
- **Native Android App (`app/`):** Material 3 dark/AMOLED/light UI, 60–120fps `Choreographer`-synced custom `Canvas` views, automatic GPS & Geocoder city resolution, offline caching, and zero third-party runtime libraries.

---

## Features

### 1. Highlighted Live Sky Overview & Vector Logos
- **Live Real-Time Observatory Hero**: Always-live telemetry showing active observer city, sky state (`Daytime`, `Twilight`, `Night`), local time (`tnum`), **Live Weather + Stargazing Sky Index**, **Solar Altitude + Local Sidereal Time (LST)**, Sunrise/Noon/Sunset, and **US AQI**.
- **Custom Vector Icons & 3D Planet Logos (`SkyIconView`)**: Hardware-accelerated Canvas badges across navigation tabs, highlight tiles, weather/space metrics, and shaded 3D mini-globes for Mercury through Neptune (with Jupiter's belts & Saturn's tilted rings).
- **Sun & Moon Discs (`SunMoonDiscView`)**: Vector-drawn solar disc and lunar phase terminator with live Altitude, Azimuth, R.A., Declination, and Zodiac positions.
- **Apparent Sizes & Planetary Moons (`ApparentSizesView`, `JupiterMoonsView`, `SaturnMoonsView`)**: Proportional angular diameters in arcseconds, interactive ±48h Galilean moons scrubber (Io, Europa, Ganymede, Callisto), and Saturn's rings with 5 major satellites.
- **Smart Back Navigation**: Pressing the Android Back button or Predictive Back gesture from any section returns cleanly to the **Overview** homepage before exiting.

### 2. Material 3 Themes & Display Settings
- **3 Surface Themes + Dark Adaptation (`SkyTheme`)**: Switch seamlessly between **Cosmic Dark**, **True AMOLED Black (`#000000`)**, and **Daylight Light**, plus **Red Night Vision** for telescope dark adaptation — synced across system bars, dialogs, and custom `Canvas` views.
- **`index.html` Mobile Scaling & AMOLED Mode**: Viewport safe-area insets (`env(safe-area-inset-*)`), responsive `clamp()` typography, `ResizeObserver` HiDPI canvases, and toggleable `data-theme="amoled"` persisted in `localStorage`.

### 3. Automatic Location & SkyIndex Weather / CAMS Air Quality
- **Auto GPS & Universal Google-Style Autocomplete (`LocationHelper`, `SkyDialogs`)**: Automatically detects device GPS location, offers live debounced search-as-you-type autocomplete across both the universal search bar and location picker (Open-Meteo + Photon OSM + Nominatim OSM), recent searches, accurate IANA timezone resolution, and full Jammu & Kashmir / Ladakh (`IN`) attribution.
- **Animated Sky Hero (`AnimatedWeatherHeroView`)**: Lifecycle-aware `Choreographer` sky canvas with rain, snow, and twinkling starfield animations plus a 0–100 **Stargazing Sky Index**.
- **Multi-Model Open-Meteo Forecasts & Charts (`HourlyChartView`, `TempRangeBarView`, `SunArcView`)**: Switch between `Best Match (Auto)`, `ECMWF IFS`, `NOAA GFS`, and `DWD ICON`, inspect 24h touch-scrubbable curves (**Temp**, **Clouds**, **Rain**, **Wind**, **UV**), CAMS AQI telemetry, 7-day / 14-day range bars, and parabolic daylight curves.

### 4. Interactive Planetarium Star Map (`StarMapView`)
- Stereographic zenith all-sky projection with Alt/Az horizon grid, ecliptic path, 49 bright stars, 9 constellation stick figures, Sun, Moon, Planets, Messier deep-sky objects, Comets, Asteroids, and Meteor Radiants.
- Supports tap-to-inspect targeting, ±12h time-shift scrubber, real-time sky animation, 8 layer checkboxes, Quick Locate chips, and **Save PNG** export to `Pictures/SkyLive`.

### 5. Interactive 3D-Projected Solar System (`SolarSystemView`)
- Pure-SDK 3D perspective projection on `Canvas` with pinch-to-zoom, touch-drag orbital rotation, variable simulation speeds (`1s = 1 day` to `1s = 1 year`), Saturn rings, and per-planet camera lock.

### 6. ISS Live Tracker, Space Weather & Observing Tools
- **Live ISS Ground Track (`IssGroundTrackView`)**: Real-time orbital telemetry via WhereTheISS.at with orbital propagation fallback, interactive pinch/double-tap zoom & pan, high-detail world coastlines & full India boundary (Jammu & Kashmir & Ladakh), observer marker, and visibility footprint.
- **NOAA SWPC Space Weather & Deep-Space Probes**: Live planetary Kp index fetch + fallback, 10.7cm solar flux, aurora alerts, and JPL/DSN telemetry for Voyager 1 & 2, Europa Clipper, Juno, JWST, and Aditya-L1.
- **Telescope & Eyepiece FOV Simulator (`EyepieceFovView`)**: Magnification, focal ratio, true FOV, exit pupil, Dawes' limit, and limiting magnitude with simulated reticle view, plus an interactive **Bortle Dark-Sky Scale Explorer**.

### 7. Sky Catalog & Astrology (`AstroWheelView`)
- Altitude-filtered and sorted catalogs across Messier DSOs, Brightest Comets, Brightest Asteroids, Meteor Showers, Lunar Phases, and 2027 NASA Eclipses.
- Western Tropical & Vedic Sidereal (Lahiri Ayanamsa `24°13′`) transit wheel, aspect chords, Vedic Panchang, Element & Modality balance, exact planetary aspects, personal Natal/Chinese/Life Path calculator, Chaldean Planetary Hours (`Hora`), and daily Zodiac transit guide.

---

## Architecture & Build

- **Language & SDK**: Java, pure Android SDK (`minSdk 24`, `targetSdk 35`), zero XML layouts (`android.useAndroidX=false`).
- **Dependencies**: Zero runtime external dependencies (`junit:junit:4.13.2` for JVM unit tests only).
- **Persistent In-Place Updates**: Builds with `skylive-release.jks` (`versionCode >= 2`) maintain a single consistent signing certificate so every version update installs directly over previous releases without uninstalling.
- **Build locally**:
  ```bash
  gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon
  ```
- **Build & upload APKs to sendit.sh locally**:
  ```bash
  ./scripts/build-and-upload.sh
  ```
- **CI**: [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) runs unit tests and builds Debug & Release APKs automatically on push or manual dispatch.

## Data Sources
- [Open-Meteo Forecast & Geocoding API](https://open-meteo.com/)
- [Open-Meteo / CAMS Air Quality API](https://open-meteo.com/en/docs/air-quality-api)
- [WhereTheISS.at API](https://wheretheiss.at/)
- [NOAA SWPC Planetary K-Index](https://www.swpc.noaa.gov/)

## License
MIT License — see [`LICENSE`](LICENSE).
