package com.skylive.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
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
import com.skylive.app.ui.SkyTheme;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;

/**
 * Pure-SDK modal dialogs for celestial object inspection, universal search,
 * and observer location configuration (GPS, Open-Meteo city search, presets, custom coords).
 */
public final class SkyDialogs {

    public interface Host {
        PlaceLocation getActiveLocation();
        long getObserverUtcMs();
        SkyTheme getSkyTheme();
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

    public SkyDialogs(Activity activity, SkyRepository repo, ExecutorService executor,
                      Handler mainHandler, Host host) {
        this.activity = activity;
        this.repo = repo;
        this.executor = executor;
        this.mainHandler = mainHandler;
        this.host = host;
    }

    public void updateGpsStatus(String msg) {
        if (gpsStatusView != null) {
            gpsStatusView.setVisibility(View.VISIBLE);
            gpsStatusView.setText(msg);
        }
    }

    public void showObjectDetail(CelestialObject obj) {
        if (obj == null) return;
        SkyTheme t = host.getSkyTheme();
        PlaceLocation loc = host.getActiveLocation();
        HorizonPos hz = AstronomyMath.equatorialToHorizontal(
                obj.raDeg, obj.decDeg, loc.lat, loc.lon, host.getObserverUtcMs());

        int p = SkyTheme.dp(activity, 16);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bgCard);
        root.setPadding(p, p, p, p);

        TextView badge = new TextView(activity);
        badge.setText((obj.dsoType != null ? obj.dsoType : obj.type).toUpperCase(Locale.US));
        badge.setTextColor(t.accentSky);
        badge.setTextSize(10.5f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(badge);

        TextView title = new TextView(activity);
        title.setText(obj.name);
        title.setTextColor(t.textPrimary);
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, SkyTheme.dp(activity, 2), 0, SkyTheme.dp(activity, 10));
        root.addView(title);

        addKvRow(root, t, "Right Ascension", obj.raStr, "Declination", obj.decStr);
        addKvRow(root, t,
                "Local Altitude", String.format(Locale.US, "%.1f° (%s)", hz.altDeg, hz.altDeg >= 0 ? "Above" : "Below"),
                "Local Azimuth", String.format(Locale.US, "%.1f° (%s)", hz.azDeg, hz.compass));
        addKvRow(root, t,
                "Magnitude", String.format(Locale.US, "%.2f", obj.mag),
                "Constellation", obj.constellation != null ? obj.constellation : "—");

        for (AstroBody ab : SkyCatalog.ASTRO_BODIES) {
            if (ab.name.equals(obj.name)) {
                SignPosition trop = AstronomyMath.lonToSignData(ab.lonDeg);
                SignPosition sid = AstronomyMath.lonToSignData(
                        AstronomyMath.norm360(ab.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG));
                addKvRow(root, t,
                        "Tropical Zodiac", trop.sign.glyph + " " + trop.degStr + " " + trop.sign.name + (ab.retrograde ? " ℞" : ""),
                        "Vedic Sidereal", sid.degStr + " " + sid.sign.vedic);
                break;
            }
        }

        TextView note = new TextView(activity);
        note.setText(obj.note != null ? obj.note : obj.name);
        note.setTextColor(t.textSecondary);
        note.setTextSize(12.5f);
        note.setBackground(t.innerDrawable(activity));
        int np = SkyTheme.dp(activity, 10);
        note.setPadding(np, np, np, np);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = SkyTheme.dp(activity, 8);
        note.setLayoutParams(nlp);
        root.addView(note);

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = SkyTheme.dp(activity, 12);
        actions.setLayoutParams(alp);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(root)
                .create();

        Button locateBtn = makeDialogButton(t, "Locate on Star Map", t.accentSky, t.bgRoot);
        locateBtn.setOnClickListener(v -> {
            dialog.dismiss();
            host.onLocateOnStarMap(obj.name);
        });
        actions.addView(locateBtn);

        boolean has3D = "Sun".equals(obj.name) || "Planet".equals(obj.type);
        if (has3D) {
            Button btn3d = makeDialogButton(t, "3D View", t.accentPurple, t.bgRoot);
            LinearLayout.LayoutParams b3lp = (LinearLayout.LayoutParams) btn3d.getLayoutParams();
            b3lp.leftMargin = SkyTheme.dp(activity, 8);
            btn3d.setOnClickListener(v -> {
                dialog.dismiss();
                host.onFocusIn3D(obj.name);
            });
            actions.addView(btn3d);
        }

        Button closeBtn = makeDialogButton(t, "Close", t.bgInner, t.textSecondary);
        LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) closeBtn.getLayoutParams();
        clp.leftMargin = SkyTheme.dp(activity, 8);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        actions.addView(closeBtn);

        root.addView(actions);
        dialog.show();
    }

    public void showSearchDialog() {
        SkyTheme t = host.getSkyTheme();
        int p = SkyTheme.dp(activity, 16);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bgCard);
        root.setPadding(p, p, p, p);

        TextView title = t.titleText(activity, "Search Sky & Zodiac");
        root.addView(title);

        EditText input = styledInput(t, "Find Jupiter, M42, Vesta, Sagittarius...");
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = SkyTheme.dp(activity, 10);
        input.setLayoutParams(ilp);
        root.addView(input);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(activity, 260));
        slp.topMargin = SkyTheme.dp(activity, 8);
        scroll.setLayoutParams(slp);

        LinearLayout resultsBox = new LinearLayout(activity);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultsBox);
        root.addView(scroll);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(root).create();

        Runnable populate = () -> {
            resultsBox.removeAllViews();
            String q = input.getText().toString();
            List<SearchMatch> matches = q.trim().isEmpty()
                    ? SkyCatalog.searchCatalog("a")
                    : SkyCatalog.searchCatalog(q);
            if (matches.isEmpty()) {
                TextView empty = t.subtitleText(activity, "No matches found.");
                empty.setPadding(0, SkyTheme.dp(activity, 12), 0, 0);
                resultsBox.addView(empty);
                return;
            }
            for (SearchMatch m : matches) {
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setBackground(t.innerDrawable(activity));
                int rp = SkyTheme.dp(activity, 10);
                row.setPadding(rp, rp, rp, rp);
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
                nTv.setTextSize(13f);
                nTv.setTypeface(Typeface.DEFAULT_BOLD);
                left.addView(nTv);
                if (!m.subtitle.isEmpty()) {
                    TextView sTv = t.subtitleText(activity, m.subtitle);
                    left.addView(sTv);
                }
                row.addView(left);

                TextView bTv = new TextView(activity);
                bTv.setText(m.badge);
                bTv.setTextColor(t.accentSky);
                bTv.setTextSize(11f);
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

        dialog.show();
    }

    public void showLocationPicker() {
        SkyTheme t = host.getSkyTheme();
        int p = SkyTheme.dp(activity, 16);
        ScrollView outerScroll = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bgCard);
        root.setPadding(p, p, p, p);
        outerScroll.addView(root);

        root.addView(t.titleText(activity, "Observer Location"));
        TextView desc = t.subtitleText(activity,
                "Used for local weather, AQI, sunrise/sunset, sidereal time, star map & altitudes.");
        desc.setPadding(0, SkyTheme.dp(activity, 4), 0, SkyTheme.dp(activity, 10));
        root.addView(desc);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(outerScroll).create();

        Button gpsBtn = makeDialogButton(t, "Detect My Current Location (GPS)", t.accentSky, t.bgRoot);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gpsBtn.setLayoutParams(glp);
        gpsBtn.setOnClickListener(v -> host.onRequestGpsLocation());
        root.addView(gpsBtn);

        gpsStatusView = new TextView(activity);
        gpsStatusView.setVisibility(View.GONE);
        gpsStatusView.setTextColor(t.accentAmber);
        gpsStatusView.setTextSize(11.5f);
        gpsStatusView.setPadding(0, SkyTheme.dp(activity, 6), 0, 0);
        root.addView(gpsStatusView);

        // City Search via Open-Meteo Geocoding
        TextView searchLbl = sectionLabel(t, "Search Any City Worldwide");
        root.addView(searchLbl);

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText cityInput = styledInput(t, "City (e.g. Mumbai, London, Cairo)...");
        cityInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button searchBtn = makeDialogButton(t, "Search", t.bgInner, t.accentSky);
        ((LinearLayout.LayoutParams) searchBtn.getLayoutParams()).leftMargin = SkyTheme.dp(activity, 6);
        searchRow.addView(cityInput);
        searchRow.addView(searchBtn);
        root.addView(searchRow);

        LinearLayout cityResults = new LinearLayout(activity);
        cityResults.setOrientation(LinearLayout.VERTICAL);
        root.addView(cityResults);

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
                        cityResults.removeAllViews();
                        if (found.isEmpty()) {
                            cityResults.addView(t.subtitleText(activity, "No cities found."));
                            return;
                        }
                        for (PlaceLocation c : found) {
                            Button b = makeDialogButton(t,
                                    String.format(Locale.US, "%s (%.2f°, %.2f°)", c.name, c.lat, c.lon),
                                    t.bgInner, t.textPrimary);
                            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            blp.topMargin = SkyTheme.dp(activity, 4);
                            b.setLayoutParams(blp);
                            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                            b.setOnClickListener(cv -> {
                                dialog.dismiss();
                                host.onLocationSelected(c);
                            });
                            cityResults.addView(b);
                        }
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> {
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
                Button b = makeDialogButton(t, sp.name, t.bgInner, t.textPrimary);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                blp.topMargin = SkyTheme.dp(activity, 4);
                b.setLayoutParams(blp);
                b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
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

        // Quick Presets
        root.addView(sectionLabel(t, "Quick Cities"));
        for (int i = 0; i < SkyCatalog.LOCATION_PRESETS.size(); i += 2) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = 0; j < 2 && i + j < SkyCatalog.LOCATION_PRESETS.size(); j++) {
                PlaceLocation pl = SkyCatalog.LOCATION_PRESETS.get(i + j);
                Button b = makeDialogButton(t, pl.name, t.bgInner, t.textSecondary);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                blp.topMargin = SkyTheme.dp(activity, 4);
                if (j == 1) blp.leftMargin = SkyTheme.dp(activity, 6);
                b.setLayoutParams(blp);
                b.setOnClickListener(v -> {
                    dialog.dismiss();
                    host.onLocationSelected(pl);
                });
                row.addView(b);
            }
            root.addView(row);
        }

        // Custom Coordinates
        root.addView(sectionLabel(t, "Custom Coordinates"));
        PlaceLocation active = host.getActiveLocation();
        EditText nameIn = styledInput(t, "Location Name");
        nameIn.setText(active.name);
        root.addView(nameIn);

        LinearLayout coordRow = new LinearLayout(activity);
        coordRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = SkyTheme.dp(activity, 6);
        coordRow.setLayoutParams(crlp);

        EditText latIn = styledInput(t, "Lat");
        latIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        latIn.setText(String.valueOf(active.lat));
        latIn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        EditText lonIn = styledInput(t, "Lon");
        lonIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        lonIn.setText(String.valueOf(active.lon));
        LinearLayout.LayoutParams lonLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lonLp.leftMargin = SkyTheme.dp(activity, 6);
        lonIn.setLayoutParams(lonLp);

        EditText tzIn = styledInput(t, "UTC+h");
        tzIn.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        tzIn.setText(String.valueOf(active.tzHours));
        LinearLayout.LayoutParams tzLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tzLp.leftMargin = SkyTheme.dp(activity, 6);
        tzIn.setLayoutParams(tzLp);

        coordRow.addView(latIn);
        coordRow.addView(lonIn);
        coordRow.addView(tzIn);
        root.addView(coordRow);

        LinearLayout footer = new LinearLayout(activity);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.END);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.topMargin = SkyTheme.dp(activity, 12);
        footer.setLayoutParams(flp);

        Button cancel = makeDialogButton(t, "Cancel", t.bgInner, t.textSecondary);
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button apply = makeDialogButton(t, "Apply Location", t.accentSky, t.bgRoot);
        ((LinearLayout.LayoutParams) apply.getLayoutParams()).leftMargin = SkyTheme.dp(activity, 8);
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

        dialog.setOnDismissListener(d -> gpsStatusView = null);
        dialog.show();
    }

    private void addKvRow(LinearLayout parent, SkyTheme t, String k1, String v1, String k2, String v2) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SkyTheme.dp(activity, 6);
        row.setLayoutParams(lp);
        row.addView(kvCell(t, k1, v1, false));
        row.addView(kvCell(t, k2, v2, true));
        parent.addView(row);
    }

    private LinearLayout kvCell(SkyTheme t, String k, String v, boolean marginLeft) {
        LinearLayout cell = new LinearLayout(activity);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setBackground(t.innerDrawable(activity));
        int p = SkyTheme.dp(activity, 8);
        cell.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (marginLeft) lp.leftMargin = SkyTheme.dp(activity, 6);
        cell.setLayoutParams(lp);

        TextView kTv = new TextView(activity);
        kTv.setText(k.toUpperCase(Locale.US));
        kTv.setTextColor(t.textMuted);
        kTv.setTextSize(9.5f);
        cell.addView(kTv);

        TextView vTv = new TextView(activity);
        vTv.setText(v);
        vTv.setTextColor(t.textPrimary);
        vTv.setTextSize(12f);
        vTv.setTypeface(Typeface.MONOSPACE);
        cell.addView(vTv);
        return cell;
    }

    private TextView sectionLabel(SkyTheme t, String text) {
        TextView tv = new TextView(activity);
        tv.setText(text.toUpperCase(Locale.US));
        tv.setTextColor(t.textMuted);
        tv.setTextSize(10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, SkyTheme.dp(activity, 12), 0, SkyTheme.dp(activity, 6));
        return tv;
    }

    private EditText styledInput(SkyTheme t, String hint) {
        EditText et = new EditText(activity);
        et.setHint(hint);
        et.setHintTextColor(t.textMuted);
        et.setTextColor(t.textPrimary);
        et.setTextSize(13f);
        et.setSingleLine(true);
        et.setBackground(t.innerDrawable(activity));
        int p = SkyTheme.dp(activity, 10);
        et.setPadding(p, p, p, p);
        return et;
    }

    private Button makeDialogButton(SkyTheme t, String text, int bgColor, int fgColor) {
        Button b = new Button(activity);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(fgColor);
        b.setTextSize(12f);
        b.setBackground(t.roundedRect(activity, bgColor, t.border, 10));
        int px = SkyTheme.dp(activity, 12);
        int py = SkyTheme.dp(activity, 7);
        b.setPadding(px, py, px, py);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return b;
    }
}
