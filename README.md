# TheSkyLive — Astronomy, SkyIndex Weather & Astrology Observatory

A self-contained, single-file interactive web observatory combining real-time local astronomy telemetry, multi-model weather and air quality forecasting, a 3D Solar System viewer, live ISS tracking, and Western/Vedic astrology tools.

**Live App:** https://mizdrake7.github.io/SkyLive/

## Features

- **Sky Overview & Planetary Telemetry**
  - Real-time local altitude, azimuth, sunrise/transit/sunset times, and Local Sidereal Time (LST) for any location worldwide (GPS auto-detect, Open-Meteo city search, presets, or custom coordinates).
  - Live planet ephemerides with proportional apparent angular diameters, interactive Galilean moon positions for Jupiter (±48h time scrubber + upcoming phenomena), and Saturn's ring tilt and major satellites.
  - Red-light night vision mode (`eye` toggle) to preserve dark adaptation during telescope sessions.

- **SkyIndex Live Weather & Air Quality**
  - Multi-model forecast support via Open-Meteo (`Best Match`, `ECMWF IFS`, `NOAA GFS`, `DWD ICON`) with `°C` / `°F` toggle and 7-day / 14-day outlook.
  - Interactive 24-hour curves for temperature, cloud cover, precipitation probability, wind speed, and UV index.
  - CAMS Air Quality monitoring (US & EU AQI, PM2.5, PM10, O₃, NO₂, dust, and aerosol optical depth) paired with a 0–100 **Stargazing Sky Index**.

- **Interactive Star Map & 3D Solar System**
  - Stereographic zenith planetarium projection with constellation lines, ecliptic path, bright stars, Messier objects, comets, asteroids, meteor radiants, time-shift playback, and PNG export.
  - Three.js interactive 3D Solar System viewer with orbital speed controls and per-planet camera lock.

- **ISS Tracker, Space Weather & Observing Tools**
  - Live International Space Station ground track via WhereTheISS.at (with orbital propagation fallback), NOAA SWPC solar/geomagnetic activity, and JPL deep-space probe distances.
  - Telescope & eyepiece FOV simulator (magnification, exit pupil, Dawes' limit, limiting magnitude, simulated reticle view) and Bortle dark-sky scale explorer.

- **Catalog, Eclipses & Astrology**
  - December 2026 lunar calendar, 2027 solar/lunar eclipse schedule, Messier deep-sky catalog, top comets/asteroids, and active meteor showers.
  - Interactive Western Tropical & Vedic Sidereal (Lahiri Ayanamsa) transit wheel with aspect chords, daily Vedic Panchang, Chaldean planetary hours (Hora), and a personal birth-date profile calculator.

## Data Sources & APIs

- [Open-Meteo Forecast & Geocoding API](https://open-meteo.com/) — Weather models and worldwide city search
- [Open-Meteo / CAMS Air Quality API](https://open-meteo.com/en/docs/air-quality-api) — Particulate and optical depth telemetry
- [WhereTheISS.at API](https://wheretheiss.at/) — Real-time ISS orbital telemetry
- Ephemeris, deep-space, eclipse, and Panchang data grounded in TheSkyLive, NOAA SWPC, NASA JPL, and DivyaPanchang (Epoch: `2026-12-03`)

## Architecture & Hosting

Built as a zero-build, single-file `index.html` using Tailwind CSS, Three.js (`r128`), and Lucide Icons, hosted via GitHub Pages from the `main` branch.
