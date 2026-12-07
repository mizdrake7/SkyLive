package com.skylive.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

/**
 * Handles runtime location permission checks, freshness validation for last-known fixes,
 * active LocationManager queries (API 24-35), and timeout/lifecycle cancellation.
 */
public final class LocationHelper {

    public static final int REQ_LOCATION = 1001;
    public static final long LOCATION_MAX_AGE_MS = 15L * 60L * 1000L;
    private static final long LOCATION_TIMEOUT_MS = 15_000L;

    public interface Callback {
        void onLocationFound(Location location);
        void onLocationStatus(String message);
    }

    private final Activity activity;
    private final Handler mainHandler;
    private final Callback callback;

    private CancellationSignal locationCancelSignal;
    private LocationListener legacyLocationListener;
    private Runnable locationTimeoutRunnable;

    public LocationHelper(Activity activity, Handler mainHandler, Callback callback) {
        this.activity = activity;
        this.mainHandler = mainHandler;
        this.callback = callback;
    }

    public boolean hasLocationPermission() {
        boolean fine = activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        return fine || coarse;
    }

    public void requestLocationOrPrompt() {
        if (!hasLocationPermission()) {
            activity.requestPermissions(new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, REQ_LOCATION);
            return;
        }
        fetchDeviceLocation();
    }

    public void onRequestPermissionsResult(int requestCode, int[] grantResults) {
        if (requestCode != REQ_LOCATION) return;
        boolean granted = false;
        if (grantResults != null) {
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }
        }
        if (granted) {
            fetchDeviceLocation();
        } else {
            callback.onLocationStatus("Location permission denied. Search a city or pick a preset.");
        }
    }

    @SuppressWarnings("MissingPermission")
    public void fetchDeviceLocation() {
        if (!hasLocationPermission()) {
            callback.onLocationStatus("Turn on location permission or search for a place.");
            return;
        }
        LocationManager lm = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            callback.onLocationStatus("Location service unavailable. Search for a city instead.");
            return;
        }

        Location best = null;
        String[] providers = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new String[]{LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER}
                : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER};

        for (String provider : providers) {
            try {
                if (provider == null) continue;
                Location cand = lm.getLastKnownLocation(provider);
                if (cand != null && (best == null || cand.getTime() > best.getTime())) {
                    best = cand;
                }
            } catch (Exception ignored) {
            }
        }

        long now = System.currentTimeMillis();
        boolean isFresh = best != null && best.getTime() > 0L
                && (now - best.getTime()) >= 0L
                && (now - best.getTime()) <= LOCATION_MAX_AGE_MS;
        if (isFresh) {
            callback.onLocationFound(best);
            return;
        }

        cancelPending();
        String activeProvider = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isEnabled(lm, LocationManager.FUSED_PROVIDER)) {
            activeProvider = LocationManager.FUSED_PROVIDER;
        } else if (isEnabled(lm, LocationManager.NETWORK_PROVIDER)) {
            activeProvider = LocationManager.NETWORK_PROVIDER;
        } else if (isEnabled(lm, LocationManager.GPS_PROVIDER)) {
            activeProvider = LocationManager.GPS_PROVIDER;
        }

        if (activeProvider == null) {
            if (best != null) {
                callback.onLocationFound(best);
            } else {
                callback.onLocationStatus("GPS/Network location disabled. Search a city instead.");
            }
            return;
        }

        callback.onLocationStatus("Acquiring GPS / network fix…");
        final Location fallbackBest = best;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            locationCancelSignal = new CancellationSignal();
            try {
                lm.getCurrentLocation(activeProvider, locationCancelSignal,
                        activity.getMainExecutor(), location -> {
                            cancelTimeout();
                            if (location != null) {
                                callback.onLocationFound(location);
                            } else if (fallbackBest != null) {
                                callback.onLocationFound(fallbackBest);
                            } else {
                                callback.onLocationStatus("Could not get a location fix. Try searching a city.");
                            }
                        });
            } catch (Exception e) {
                callback.onLocationStatus("Location request failed. Try searching a city.");
                return;
            }
        } else {
            legacyLocationListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    cancelPending();
                    if (location != null) {
                        callback.onLocationFound(location);
                    }
                }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String provider) {}
                @Override public void onProviderDisabled(String provider) {}
            };
            try {
                lm.requestSingleUpdate(activeProvider, legacyLocationListener, Looper.getMainLooper());
            } catch (Exception e) {
                callback.onLocationStatus("Location request failed. Try searching a city.");
                return;
            }
        }

        locationTimeoutRunnable = () -> {
            cancelPending();
            if (fallbackBest != null) {
                callback.onLocationFound(fallbackBest);
            } else {
                callback.onLocationStatus("Location timed out. Try searching a city.");
            }
        };
        mainHandler.postDelayed(locationTimeoutRunnable, LOCATION_TIMEOUT_MS);
    }

    private boolean isEnabled(LocationManager lm, String provider) {
        try {
            return provider != null && lm.isProviderEnabled(provider);
        } catch (Exception e) {
            return false;
        }
    }

    private void cancelTimeout() {
        if (locationTimeoutRunnable != null) {
            mainHandler.removeCallbacks(locationTimeoutRunnable);
            locationTimeoutRunnable = null;
        }
    }

    public void cancelPending() {
        cancelTimeout();
        if (locationCancelSignal != null) {
            try {
                locationCancelSignal.cancel();
            } catch (Exception ignored) {
            }
            locationCancelSignal = null;
        }
        if (legacyLocationListener != null) {
            try {
                LocationManager lm = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
                if (lm != null) lm.removeUpdates(legacyLocationListener);
            } catch (Exception ignored) {
            }
            legacyLocationListener = null;
        }
    }
}
