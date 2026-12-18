package com.skylive.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.skylive.app.data.SkyRepository;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.CelestialObject;
import com.skylive.app.model.SkyModels.HorizonPos;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.SearchMatch;
import com.skylive.app.model.SkyModels.SignPosition;
import com.skylive.app.ui.SkyIconView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

/**
 * Google Material 3 modal dialogs (28dp corner radius, 24dp padding, M3 pill action buttons)
 * for celestial inspection, universal search, observer location, and display settings.
 */
public final class SkyDialogs {

    public interface Host {
        PlaceLocation getActiveLocation();
        long getObserverUtcMs();
        SkyTheme getSkyTheme();
        SkyTheme.Mode getThemeMode();
        boolean isNightVision();
        boolean isFahrenheit();
        void onThemeModeChanged(SkyTheme.Mode mode);
        void onNightVisionToggled();
        void onTempUnitToggled();
        void onLocationSelected(PlaceLocation loc);
        void onRequestGpsLocation();
        void onLocateOnStarMap(String objectName);
        void onFocusIn3D(String bodyName);
        void onZodiacSignPicked(String signName);
    }

    private final Activity activity;
    private final SkyRepository repo;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final Host host;

    private TextView gpsStatusView;
    private AlertDialog activeLocationDialog;

    public SkyDialogs(Activity activity, SkyRepository repo, ExecutorService executor,
                      Handler mainHandler, Host host) {
        this.activity = activity;
        this.repo = repo;
        this.executor = executor;
        this.mainHandler = mainHandler;
        this.host = host;
    }

    public void updateGpsStatus(String msg) {
        if (isActivityDead()) return;
        if (gpsStatusView != null && gpsStatusView.isAttachedToWindow()) {
            gpsStatusView.setVisibility(View.VISIBLE);
            gpsStatusView.setText(msg);
        }
    }

    public void dismissLocationPicker() {
        if (activeLocationDialog != null && activeLocationDialog.isShowing() && !isActivityDead()) {
            activeLocationDialog.dismiss();
            activeLocationDialog = null;
        }
    }

    private static void styleDialogWindow(AlertDialog dialog, boolean hasTextInput) {
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            if (hasTextInput) {
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
        }
    }

    private boolean isActivityDead() {
        return activity.isFinishing() || activity.isDestroyed();
    }

    public void showDisplaySettingsDialog() {
        if (isActivityDead()) return;
        SkyTheme t = host.getSkyTheme();
        int p = SkyTheme.dp(activity, SkyTheme.SPACE_2XL);

        ScrollView outerScroll = new ScrollView(activity);
        outerScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(t.dialogDrawable(activity));
        root.setPadding(p, p, p, p);
        outerScroll.addView(root);

        TextView headline = new TextView(activity);
        headline.setText("Display & Observatory");
        headline.setTextColor(t.textPrimary);
        headline.setTextSize(20f);
        headline.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        headline.setIncludeFontPadding(false);
        root.addView(headline);

        TextView supporting = t.subtitleText(activity,
                "Switch between Cosmic Dark, True AMOLED Black, Daylight Light mode, night vision & temperature units.");
        supporting.setPadding(0, SkyTheme.dp(activity, 6), 0, SkyTheme.dp(activity, 12));
        root.addView(supporting);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(outerScroll).create();

        // 1. Surface Theme: Cosmic Dark vs AMOLED Black vs Light
        root.addView(sectionLabel(t, "Surface Theme"));
        final SkyTheme.Mode curMode = host.getThemeMode();
        final int activeModeIdx = (curMode == SkyTheme.Mode.AMOLED_BLACK) ? 1
                : (curMode == SkyTheme.Mode.LIGHT ? 2 : 0);
        root.addView(SkyViewHelpers.segmentedRow(activity, t,
                new String[]{"Cosmic", "AMOLED", "Light"},
                activeModeIdx,
                idx -> {
                    SkyTheme.Mode target = (idx == 1) ? SkyTheme.Mode.AMOLED_BLACK
                            : (idx == 2 ? SkyTheme.Mode.LIGHT : SkyTheme.Mode.COSMIC_DARK);
                    if (target != curMode) {
                        dialog.dismiss();
                        host.onThemeModeChanged(target);
                    }
                }));

        // 2. Red-Light Night Vision
        root.addView(sectionLabel(t, "Dark Adaptation"));
        root.addView(SkyViewHelpers.segmentedRow(activity, t,
                new String[]{"Full Spectrum", "Red Night Vision"},
                host.isNightVision() ? 1 : 0,
                idx -> {
                    boolean wantRed = (idx == 1);
                    if (wantRed != host.isNightVision()) {
                        dialog.dismiss();
                        host.onNightVisionToggled();
                    }
                }));

        // 3. Temperature Units
        root.addView(sectionLabel(t, "Weather Temperature Unit"));
        root.addView(SkyViewHelpers.segmentedRow(activity, t,
                new String[]{"Celsius (°C)", "Fahrenheit (°F)"},
                host.isFahrenheit() ? 1 : 0,
                idx -> {
                    boolean wantF = (idx == 1);
                    if (wantF != host.isFahrenheit()) {
                        dialog.dismiss();
                        host.onTempUnitToggled();
                    }
                }));

        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_LG);
        footer.setLayoutParams(flp);

        Button doneBtn = SkyViewHelpers.tonalButton(activity, t, "Done");
        doneBtn.setOnClickListener(v -> dialog.dismiss());
        footer.addView(doneBtn);
        root.addView(footer);

        styleDialogWindow(dialog, false);
        dialog.show();
    }

    public void showObjectDetail(CelestialObject obj) {
        if (obj == null || isActivityDead()) return;
        SkyTheme t = host.getSkyTheme();
        PlaceLocation loc = host.getActiveLocation();
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                obj.raDeg, obj.decDeg, loc.lat, loc.lon, host.getObserverUtcMs());

        int p = SkyTheme.dp(activity, SkyTheme.SPACE_2XL);
        ScrollView outerScroll = new ScrollView(activity);
        outerScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(t.dialogDrawable(activity));
        root.setPadding(p, p, p, p);
        outerScroll.addView(root);

        LinearLayout objHead = SkyViewHelpers.horizontalRow(activity, Gravity.CENTER_VERTICAL);
        objHead.setPadding(0, 0, 0, SkyTheme.dp(activity, 14));
        Icon objIcon = "Comet".equalsIgnoreCase(obj.type) ? Icon.COMET
                : "Deep Sky".equalsIgnoreCase(obj.type) ? Icon.DSO_GALAXY
                : "Meteor Shower".equalsIgnoreCase(obj.type) ? Icon.METEOR
                : SkyViewHelpers.planetIconFor(obj.name);
        SkyIconView iconBadge = SkyViewHelpers.iconBadge(activity, t, objIcon, obj.color != 0 ? obj.color : t.accentSky, 46);
        LinearLayout.LayoutParams iblp = (LinearLayout.LayoutParams) iconBadge.getLayoutParams();
        iblp.rightMargin = SkyTheme.dp(activity, 12);
        iconBadge.setLayoutParams(iblp);
        objHead.addView(iconBadge);

        LinearLayout objTitles = new LinearLayout(activity);
        objTitles.setOrientation(LinearLayout.VERTICAL);
        objTitles.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView badge = SkyViewHelpers.badge(activity, t,
                obj.dsoType != null ? obj.dsoType : obj.type,
                t.onPrimaryContainer, t.primaryContainer);
        badge.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        objTitles.addView(badge);

        TextView title = new TextView(activity);
        title.setText(obj.name);
        title.setTextColor(t.textPrimary);
        title.setTextSize(21f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setIncludeFontPadding(false);
        title.setPadding(0, SkyTheme.dp(activity, 6), 0, 0);
        objTitles.addView(title);
        objHead.addView(objTitles);
        root.addView(objHead);

        root.addView(SkyViewHelpers.twoColRow(activity,
                kvCell(t, "Right Ascension", obj.raStr),
                kvCell(t, "Declination", obj.decStr), 8));
        root.addView(SkyViewHelpers.twoColRow(activity,
                kvCell(t, "Local Altitude", String.format(Locale.US, "%.1f° (%s)", hz.altDeg, hz.altDeg >= 0 ? "Above" : "Below")),
                kvCell(t, "Local Azimuth", String.format(Locale.US, "%.1f° (%s)", hz.azDeg, hz.compass)), 8));
        root.addView(SkyViewHelpers.twoColRow(activity,
                kvCell(t, "Magnitude", String.format(Locale.US, "%.2f", obj.mag)),
                kvCell(t, "Constellation", obj.constellation != null ? obj.constellation : "—"), 8));

        for (AstroBody ab : SkyCatalog.ASTRO_BODIES) {
            if (ab.name.equals(obj.name)) {
                SignPosition trop = AstronomyMath.lonToSignData(ab.lonDeg);
                SignPosition sid = AstronomyMath.lonToSignData(
                        AstronomyMath.norm360(ab.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG));
                root.addView(SkyViewHelpers.twoColRow(activity,
                        kvCell(t, "Tropical Zodiac", trop.sign.glyph + " " + trop.degStr + " " + trop.sign.name + (ab.retrograde ? " ℞" : "")),
                        kvCell(t, "Vedic Sidereal", sid.degStr + " " + sid.sign.vedic), 8));
                break;
            }
        }

        TextView note = new TextView(activity);
        note.setText(obj.note != null ? obj.note : obj.name);
        SkyViewHelpers.styleBodyText(note, t);
        note.setBackground(t.innerDrawable(activity));
        int np = SkyTheme.dp(activity, SkyTheme.SPACE_MD);
        note.setPadding(np, np, np, np);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = SkyTheme.dp(activity, 4);
        note.setLayoutParams(nlp);
        root.addView(note);

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_LG);
        actions.setLayoutParams(alp);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(outerScroll)
                .create();

        Button closeBtn = SkyViewHelpers.outlinedButton(activity, t, "Close");
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        actions.addView(closeBtn);

        boolean has3D = "Sun".equals(obj.name) || "Planet".equals(obj.type);
        if (has3D) {
            Button btn3d = SkyViewHelpers.tonalButton(activity, t, "3D View");
            setMargins(btn3d, 8, 0);
            btn3d.setOnClickListener(v -> {
                dialog.dismiss();
                host.onFocusIn3D(obj.name);
            });
            actions.addView(btn3d);
        }

        Button locateBtn = SkyViewHelpers.filledButton(activity, t, "Locate in Sky");
        setMargins(locateBtn, 8, 0);
        locateBtn.setOnClickListener(v -> {
            dialog.dismiss();
            host.onLocateOnStarMap(obj.name);
        });
        actions.addView(locateBtn);

        root.addView(actions);
        styleDialogWindow(dialog, false);
        dialog.show();
    }

    public void showSearchDialog() {
        if (isActivityDead()) return;
        SkyTheme t = host.getSkyTheme();
        int p = SkyTheme.dp(activity, SkyTheme.SPACE_2XL);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(t.dialogDrawable(activity));
        root.setPadding(p, p, p, p);

        LinearLayout headRow = SkyViewHelpers.horizontalRow(activity, Gravity.CENTER_VERTICAL);
        TextView title = new TextView(activity);
        title.setText("Search Sky & Zodiac");
        title.setTextColor(t.textPrimary);
        title.setTextSize(19f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setIncludeFontPadding(false);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        headRow.addView(title);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(root).create();

        Button closeBtn = SkyViewHelpers.outlinedButton(activity, t, "Close");
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        headRow.addView(closeBtn);
        root.addView(headRow);

        EditText input = styledInput(t, "Find Jupiter, M42, Vesta, Sagittarius...");
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_MD);
        input.setLayoutParams(ilp);
        root.addView(input);

        ScrollView scroll = new ScrollView(activity);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(activity, 280));
        slp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_MD);
        scroll.setLayoutParams(slp);

        LinearLayout resultsBox = new LinearLayout(activity);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultsBox);
        root.addView(scroll);

        Runnable populate = () -> {
            resultsBox.removeAllViews();
            String q = input.getText().toString();
            List<SearchMatch> matches = q.trim().isEmpty()
                    ? SkyCatalog.searchCatalog("a")
                    : SkyCatalog.searchCatalog(q);
            if (matches.isEmpty()) {
                TextView empty = t.subtitleText(activity, "No celestial targets or zodiac signs matched.");
                empty.setPadding(0, SkyTheme.dp(activity, 12), 0, 0);
                resultsBox.addView(empty);
                return;
            }
            for (SearchMatch m : matches) {
                LinearLayout row = SkyViewHelpers.horizontalRow(activity, Gravity.CENTER_VERTICAL);
                row.setBackground(t.interactiveInnerDrawable(activity));
                int px = SkyTheme.dp(activity, 14);
                int py = SkyTheme.dp(activity, 10);
                row.setPadding(px, py, px, py);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = SkyTheme.dp(activity, 6);
                row.setLayoutParams(rlp);

                LinearLayout left = new LinearLayout(activity);
                left.setOrientation(LinearLayout.VERTICAL);
                left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView nTv = new TextView(activity);
                nTv.setText(m.name);
                nTv.setTextColor(t.textPrimary);
                nTv.setTextSize(14f);
                nTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                nTv.setMaxLines(1);
                nTv.setEllipsize(TextUtils.TruncateAt.END);
                left.addView(nTv);
                if (!m.subtitle.isEmpty()) {
                    TextView sTv = t.subtitleText(activity, m.subtitle);
                    sTv.setTextSize(11.5f);
                    sTv.setMaxLines(1);
                    sTv.setEllipsize(TextUtils.TruncateAt.END);
                    left.addView(sTv);
                }
                row.addView(left);

                TextView bTv = SkyViewHelpers.badge(activity, t, m.badge, t.onSecondaryContainer, t.secondaryContainer);
                LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                btlp.leftMargin = SkyTheme.dp(activity, 8);
                bTv.setLayoutParams(btlp);
                row.addView(bTv);

                row.setOnClickListener(v -> {
                    dialog.dismiss();
                    if (m.isZodiac) {
                        host.onZodiacSignPicked(m.name);
                    } else {
                        showObjectDetail(SkyCatalog.findObjectByName(m.name));
                    }
                });
                resultsBox.addView(row);
            }
        };

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { populate.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        populate.run();

        styleDialogWindow(dialog, true);
        dialog.show();
    }

    public void showLocationPicker() {
        if (isActivityDead()) return;
        dismissLocationPicker();
        SkyTheme t = host.getSkyTheme();
        int p = SkyTheme.dp(activity, SkyTheme.SPACE_2XL);
        ScrollView outerScroll = new ScrollView(activity);
        outerScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(t.dialogDrawable(activity));
        root.setPadding(p, p, p, p);
        outerScroll.addView(root);

        TextView title = new TextView(activity);
        title.setText("Observer Location");
        title.setTextColor(t.textPrimary);
        title.setTextSize(20f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setIncludeFontPadding(false);
        root.addView(title);

        TextView desc = t.subtitleText(activity,
                "Used automatically for local weather, AQI, sunrise/sunset, sidereal time & star map.");
        desc.setPadding(0, SkyTheme.dp(activity, 6), 0, SkyTheme.dp(activity, 14));
        root.addView(desc);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(outerScroll).create();
        activeLocationDialog = dialog;

        Button gpsBtn = SkyViewHelpers.filledButton(activity, t, "Use My Current Location (GPS)");
        gpsBtn.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        gpsBtn.setOnClickListener(v -> host.onRequestGpsLocation());
        root.addView(gpsBtn);

        gpsStatusView = new TextView(activity);
        gpsStatusView.setVisibility(View.GONE);
        gpsStatusView.setTextColor(t.accentAmber);
        gpsStatusView.setTextSize(12f);
        gpsStatusView.setPadding(0, SkyTheme.dp(activity, 8), 0, 0);
        root.addView(gpsStatusView);

        // City Search via Open-Meteo Geocoding
        root.addView(sectionLabel(t, "Search Any City Worldwide"));

        LinearLayout searchRow = SkyViewHelpers.horizontalRow(activity, Gravity.CENTER_VERTICAL);
        EditText cityInput = styledInput(t, "City (e.g. Mumbai, London, Cairo)...");
        cityInput.setSingleLine(true);
        cityInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        cityInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button searchBtn = SkyViewHelpers.tonalButton(activity, t, "Search");
        setMargins(searchBtn, 8, 0);
        searchRow.addView(cityInput);
        searchRow.addView(searchBtn);
        root.addView(searchRow);

        LinearLayout cityResults = new LinearLayout(activity);
        cityResults.setOrientation(LinearLayout.VERTICAL);
        root.addView(cityResults);

        cityInput.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                searchBtn.performClick();
                return true;
            }
            return false;
        });

        searchBtn.setOnClickListener(v -> {
            String q = cityInput.getText().toString().trim();
            if (q.length() < 2) return;
            cityResults.removeAllViews();
            TextView loading = t.subtitleText(activity, "Searching…");
            loading.setPadding(0, SkyTheme.dp(activity, 6), 0, 0);
            cityResults.addView(loading);
            executor.execute(() -> {
                try {
                    List<PlaceLocation> found = repo.searchCities(q);
                    mainHandler.post(() -> {
                        if (isActivityDead() || !dialog.isShowing()) return;
                        cityResults.removeAllViews();
                        if (found.isEmpty()) {
                            cityResults.addView(t.subtitleText(activity, "No cities found."));
                            return;
                        }
                        for (PlaceLocation c : found) {
                            Button b = makeListButton(t,
                                    String.format(Locale.US, "%s (%.2f°, %.2f°)", c.name, c.lat, c.lon),
                                    t.textPrimary);
                            SkyViewHelpers.applyTabularNumerals(b);
                            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            blp.topMargin = SkyTheme.dp(activity, 6);
                            b.setLayoutParams(blp);
                            b.setOnClickListener(cv -> {
                                dialog.dismiss();
                                host.onLocationSelected(c);
                            });
                            cityResults.addView(b);
                        }
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> {
                        if (isActivityDead() || !dialog.isShowing()) return;
                        cityResults.removeAllViews();
                        cityResults.addView(t.subtitleText(activity, "Offline — pick a preset or enter coordinates."));
                    });
                }
            });
        });

        // Saved Places
        List<PlaceLocation> saved = repo.loadSavedPlaces();
        if (!saved.isEmpty()) {
            root.addView(sectionLabel(t, "Saved Places (Long-press to remove)"));
            for (PlaceLocation sp : saved) {
                Button b = makeListButton(t, sp.name, t.textPrimary);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                blp.topMargin = SkyTheme.dp(activity, 6);
                b.setLayoutParams(blp);
                b.setOnClickListener(v -> {
                    dialog.dismiss();
                    host.onLocationSelected(sp);
                });
                b.setOnLongClickListener(v -> {
                    if (!sp.key().equals(host.getActiveLocation().key())) {
                        repo.removeSavedPlace(sp);
                        b.setVisibility(View.GONE);
                        Toast.makeText(activity, "Removed " + sp.name, Toast.LENGTH_SHORT).show();
                    }
                    return true;
                });
                root.addView(b);
            }
        }

        // Quick Presets (equal-width & equal-height rows)
        root.addView(sectionLabel(t, "Quick Cities"));
        for (int i = 0; i < SkyCatalog.LOCATION_PRESETS.size(); i += 2) {
            PlaceLocation pl1 = SkyCatalog.LOCATION_PRESETS.get(i);
            Button b1 = makeListButton(t, pl1.name, t.textSecondary);
            b1.setGravity(Gravity.CENTER);
            b1.setOnClickListener(v -> {
                dialog.dismiss();
                host.onLocationSelected(pl1);
            });

            Button b2 = null;
            if (i + 1 < SkyCatalog.LOCATION_PRESETS.size()) {
                PlaceLocation pl2 = SkyCatalog.LOCATION_PRESETS.get(i + 1);
                b2 = makeListButton(t, pl2.name, t.textSecondary);
                b2.setGravity(Gravity.CENTER);
                b2.setOnClickListener(v -> {
                    dialog.dismiss();
                    host.onLocationSelected(pl2);
                });
            }
            root.addView(SkyViewHelpers.twoColRow(activity, b1, b2, 6));
        }

        // Custom Coordinates
        root.addView(sectionLabel(t, "Custom Coordinates"));
        PlaceLocation active = host.getActiveLocation();
        EditText nameIn = styledInput(t, "Location Name");
        nameIn.setText(active.name);
        root.addView(nameIn);

        EditText latIn = styledInput(t, "Lat (°)");
        latIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        latIn.setText(String.valueOf(active.lat));
        SkyViewHelpers.applyTabularNumerals(latIn);

        EditText lonIn = styledInput(t, "Lon (°)");
        lonIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        lonIn.setText(String.valueOf(active.lon));
        SkyViewHelpers.applyTabularNumerals(lonIn);

        EditText tzIn = styledInput(t, "UTC+h");
        tzIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        tzIn.setText(String.valueOf(active.tzHours));
        SkyViewHelpers.applyTabularNumerals(tzIn);

        LinearLayout coordRow = SkyViewHelpers.threeColRow(activity, latIn, lonIn, tzIn, 0);
        setMargins(coordRow, 0, 8);
        root.addView(coordRow);

        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_LG);
        footer.setLayoutParams(flp);

        Button cancel = SkyViewHelpers.outlinedButton(activity, t, "Cancel");
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button apply = SkyViewHelpers.filledButton(activity, t, "Apply");
        setMargins(apply, 8, 0);
        apply.setOnClickListener(v -> {
            try {
                String nm = nameIn.getText().toString().trim();
                double lat = Math.max(-90.0, Math.min(90.0, Double.parseDouble(latIn.getText().toString())));
                double lon = Math.max(-180.0, Math.min(180.0, Double.parseDouble(lonIn.getText().toString())));
                double tz = Math.max(-12.0, Math.min(14.0, Double.parseDouble(tzIn.getText().toString())));
                if (nm.isEmpty()) nm = "Custom Location";
                dialog.dismiss();
                host.onLocationSelected(new PlaceLocation(nm, lat, lon, tz, ""));
            } catch (Exception e) {
                Toast.makeText(activity, "Enter valid numeric coordinates", Toast.LENGTH_SHORT).show();
            }
        });
        footer.addView(cancel);
        footer.addView(apply);
        root.addView(footer);

        dialog.setOnDismissListener(d -> {
            gpsStatusView = null;
            if (activeLocationDialog == dialog) activeLocationDialog = null;
        });
        styleDialogWindow(dialog, true);
        dialog.show();
    }

    private void setMargins(View v, int leftDp, int topDp) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (lp == null) {
            lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        if (leftDp > 0) lp.leftMargin = SkyTheme.dp(activity, leftDp);
        if (topDp > 0) lp.topMargin = SkyTheme.dp(activity, topDp);
        v.setLayoutParams(lp);
    }

    private LinearLayout kvCell(SkyTheme t, String k, String v) {
        return SkyViewHelpers.metricTile(activity, t, k, v, null);
    }

    private TextView sectionLabel(SkyTheme t, String text) {
        TextView tv = t.microLabel(activity, text);
        tv.setPadding(0, SkyTheme.dp(activity, 16), 0, SkyTheme.dp(activity, 8));
        return tv;
    }

    private EditText styledInput(SkyTheme t, String hint) {
        EditText et = new EditText(activity);
        et.setHint(hint);
        et.setHintTextColor(t.textDim);
        et.setTextColor(t.textPrimary);
        et.setTextSize(14f);
        et.setSingleLine(true);
        et.setBackground(t.innerDrawable(activity));
        int px = SkyTheme.dp(activity, 14);
        int py = SkyTheme.dp(activity, 12);
        et.setPadding(px, py, px, py);
        et.setMinHeight(SkyTheme.dp(activity, 48));
        return et;
    }

    private Button makeListButton(SkyTheme t, String text, int fgColor) {
        Button b = new Button(activity);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fgColor);
        b.setTextSize(13f);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setIncludeFontPadding(false);
        b.setMaxLines(1);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setStateListAnimator(null);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setBackground(t.interactivePillDrawable(activity, t.bgInner,
                (t.amoledBlack || t.lightTheme) ? t.cardBorder : 0));
        int px = SkyTheme.dp(activity, 18);
        int py = SkyTheme.dp(activity, 10);
        b.setPadding(px, py, px, py);
        int minH = SkyTheme.dp(activity, 48);
        b.setMinHeight(minH);
        b.setMinimumHeight(minH);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return b;
    }
}
