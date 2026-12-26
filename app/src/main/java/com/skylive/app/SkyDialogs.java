package com.skylive.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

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
        title.setText("Search Sky & Places");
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

        LinearLayout searchBar = new LinearLayout(activity);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackground(t.pillDrawable(activity, t.bgInner,
                (t.amoledBlack || t.lightTheme) ? t.border : t.cardBorder));
        searchBar.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 2),
                SkyTheme.dp(activity, 6), SkyTheme.dp(activity, 2));
        searchBar.setMinimumHeight(SkyTheme.dp(activity, 50));
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sblp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_MD);
        searchBar.setLayoutParams(sblp);

        SkyIconView leadIcon = new SkyIconView(activity, t, Icon.ACTION_SEARCH, t.accentSky, false);
        LinearLayout.LayoutParams lilp = new LinearLayout.LayoutParams(
                SkyTheme.dp(activity, 18), SkyTheme.dp(activity, 18));
        lilp.rightMargin = SkyTheme.dp(activity, 10);
        leadIcon.setLayoutParams(lilp);
        searchBar.addView(leadIcon);

        EditText input = new EditText(activity);
        input.setHint("Find Jupiter, M42, Srinagar, Kashmir…");
        input.setHintTextColor(t.textDim);
        input.setTextColor(t.textPrimary);
        input.setTextSize(14f);
        input.setSingleLine(true);
        input.setBackground(null);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setPadding(0, SkyTheme.dp(activity, 10), 0, SkyTheme.dp(activity, 10));
        input.setMinHeight(SkyTheme.dp(activity, 46));
        input.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        searchBar.addView(input);

        TextView statusBadge = SkyViewHelpers.badge(activity, t, "Searching", t.accentSky, t.bgCard);
        statusBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.rightMargin = SkyTheme.dp(activity, 4);
        statusBadge.setLayoutParams(stlp);
        searchBar.addView(statusBadge);

        TextView clearBtn = new TextView(activity);
        clearBtn.setText("✕");
        clearBtn.setTextColor(t.textMuted);
        clearBtn.setTextSize(15f);
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setVisibility(View.GONE);
        clearBtn.setBackground(t.interactivePillDrawable(activity, Color.TRANSPARENT, 0));
        clearBtn.setLayoutParams(new LinearLayout.LayoutParams(
                SkyTheme.dp(activity, 44), SkyTheme.dp(activity, 44)));
        searchBar.addView(clearBtn);
        root.addView(searchBar);

        ScrollView scroll = new ScrollView(activity);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, SkyTheme.dp(activity, 300));
        slp.topMargin = SkyTheme.dp(activity, SkyTheme.SPACE_MD);
        scroll.setLayoutParams(slp);

        LinearLayout resultsBox = new LinearLayout(activity);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultsBox);
        root.addView(scroll);

        final List<PlaceLocation> savedPlaces = repo.loadSavedPlaces();
        final List<PlaceLocation> recentSearches = repo.loadRecentSearches();
        final AtomicInteger searchSeq = new AtomicInteger(0);
        final Runnable[] pendingRemote = new Runnable[1];
        final List<PlaceLocation> lastRemotePlaces = new ArrayList<>();
        final String[] lastRemoteQuery = {""};

        final java.util.function.Consumer<List<PlaceLocation>> renderAll = remotePlaces -> {
            resultsBox.removeAllViews();
            String q = input.getText().toString().trim();
            List<SearchMatch> skyMatches = q.isEmpty()
                    ? SkyCatalog.searchCatalog("a")
                    : SkyCatalog.searchCatalog(q);
            List<PlaceLocation> localPlaces = SkyRepository.matchLocalPlaces(q, savedPlaces, recentSearches);
            List<PlaceLocation> combinedPlaces = new ArrayList<>();
            combinedPlaces.addAll(localPlaces);
            if (remotePlaces != null) combinedPlaces.addAll(remotePlaces);
            List<PlaceLocation> places = SkyRepository.deduplicatePlaces(combinedPlaces);

            if (skyMatches.isEmpty() && places.isEmpty()) {
                TextView empty = t.subtitleText(activity,
                        statusBadge.getVisibility() == View.VISIBLE
                                ? "Searching worldwide locations…"
                                : "No celestial targets, zodiac signs, or locations matched.");
                empty.setPadding(0, SkyTheme.dp(activity, 12), 0, 0);
                resultsBox.addView(empty);
                return;
            }

            for (SearchMatch m : skyMatches) {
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
                nTv.setText(highlightQuerySpan(m.name, q, t.accentSky));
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

            if (!places.isEmpty()) {
                TextView locHdr = t.microLabel(activity,
                        q.isEmpty() ? "Observer Locations" : "Locations (Tap to Switch)");
                locHdr.setPadding(0, SkyTheme.dp(activity, 6), 0, SkyTheme.dp(activity, 6));
                resultsBox.addView(locHdr);

                int pLimit = Math.min(places.size(), 6);
                for (int i = 0; i < pLimit; i++) {
                    PlaceLocation pl = places.get(i);
                    LinearLayout wrap = new LinearLayout(activity);
                    wrap.setOrientation(LinearLayout.VERTICAL);
                    wrap.setBackground(t.innerDrawable(activity));
                    LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    wlp.bottomMargin = SkyTheme.dp(activity, 6);
                    wrap.setLayoutParams(wlp);
                    wrap.addView(buildAutocompleteRow(t, pl, q, "Location", () -> {
                        dialog.dismiss();
                        host.onLocationSelected(pl);
                    }));
                    resultsBox.addView(wrap);
                }
            }
        };

        final java.util.function.Consumer<String> fetchRemoteLocations = q -> {
            final int seq = searchSeq.incrementAndGet();
            statusBadge.setVisibility(View.VISIBLE);
            executor.execute(() -> {
                List<PlaceLocation> remote = null;
                try {
                    remote = repo.searchCities(q);
                } catch (Exception ignored) {
                }
                final List<PlaceLocation> finalRemote = remote;
                mainHandler.post(() -> {
                    if (isActivityDead() || !dialog.isShowing() || seq != searchSeq.get()) return;
                    statusBadge.setVisibility(View.GONE);
                    lastRemotePlaces.clear();
                    if (finalRemote != null) lastRemotePlaces.addAll(finalRemote);
                    lastRemoteQuery[0] = q;
                    renderAll.accept(lastRemotePlaces);
                });
            });
        };

        clearBtn.setOnClickListener(v -> {
            if (pendingRemote[0] != null) mainHandler.removeCallbacks(pendingRemote[0]);
            searchSeq.incrementAndGet();
            statusBadge.setVisibility(View.GONE);
            lastRemotePlaces.clear();
            lastRemoteQuery[0] = "";
            input.setText("");
        });

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (pendingRemote[0] != null) mainHandler.removeCallbacks(pendingRemote[0]);
                String q = s.toString().trim();
                clearBtn.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                if (!q.equalsIgnoreCase(lastRemoteQuery[0])) {
                    lastRemotePlaces.clear();
                }
                renderAll.accept(lastRemotePlaces);
                if (q.length() < 2) {
                    searchSeq.incrementAndGet();
                    statusBadge.setVisibility(View.GONE);
                    return;
                }
                pendingRemote[0] = () -> {
                    if (!isActivityDead() && dialog.isShowing()) {
                        fetchRemoteLocations.accept(q);
                    }
                };
                mainHandler.postDelayed(pendingRemote[0], 280L);
            }
        });

        input.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                if (pendingRemote[0] != null) mainHandler.removeCallbacks(pendingRemote[0]);
                String q = input.getText().toString().trim();
                if (q.length() >= 2) {
                    fetchRemoteLocations.accept(q);
                }
                return true;
            }
            return false;
        });

        dialog.setOnDismissListener(d -> {
            if (pendingRemote[0] != null) mainHandler.removeCallbacks(pendingRemote[0]);
            searchSeq.incrementAndGet();
        });
        renderAll.accept(null);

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

        // Google-Style Live Autocomplete Search Bar (with India/Kashmir normalization & timezone resolution)
        root.addView(sectionLabel(t, "Search Any City or Region"));

        LinearLayout searchBar = new LinearLayout(activity);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackground(t.pillDrawable(activity, t.bgInner,
                (t.amoledBlack || t.lightTheme) ? t.border : t.cardBorder));
        searchBar.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 2),
                SkyTheme.dp(activity, 6), SkyTheme.dp(activity, 2));
        searchBar.setMinimumHeight(SkyTheme.dp(activity, 50));

        SkyIconView searchLeadIcon = new SkyIconView(activity, t, Icon.ACTION_SEARCH, t.accentSky, false);
        LinearLayout.LayoutParams silp = new LinearLayout.LayoutParams(
                SkyTheme.dp(activity, 18), SkyTheme.dp(activity, 18));
        silp.rightMargin = SkyTheme.dp(activity, 10);
        searchLeadIcon.setLayoutParams(silp);
        searchBar.addView(searchLeadIcon);

        EditText cityInput = new EditText(activity);
        cityInput.setHint("Search Srinagar, Kashmir, Mumbai, London…");
        cityInput.setHintTextColor(t.textDim);
        cityInput.setTextColor(t.textPrimary);
        cityInput.setTextSize(14f);
        cityInput.setSingleLine(true);
        cityInput.setBackground(null);
        cityInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        cityInput.setPadding(0, SkyTheme.dp(activity, 10), 0, SkyTheme.dp(activity, 10));
        cityInput.setMinHeight(SkyTheme.dp(activity, 46));
        cityInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        searchBar.addView(cityInput);

        TextView cityFetchingBadge = SkyViewHelpers.badge(activity, t, "Fetching", t.accentSky, t.bgCard);
        cityFetchingBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams fblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fblp.rightMargin = SkyTheme.dp(activity, 4);
        cityFetchingBadge.setLayoutParams(fblp);
        searchBar.addView(cityFetchingBadge);

        TextView clearBtn = new TextView(activity);
        clearBtn.setText("✕");
        clearBtn.setTextColor(t.textMuted);
        clearBtn.setTextSize(15f);
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setVisibility(View.GONE);
        clearBtn.setBackground(t.interactivePillDrawable(activity, Color.TRANSPARENT, 0));
        clearBtn.setLayoutParams(new LinearLayout.LayoutParams(
                SkyTheme.dp(activity, 44), SkyTheme.dp(activity, 44)));
        searchBar.addView(clearBtn);
        root.addView(searchBar);

        LinearLayout cityResultsCard = new LinearLayout(activity);
        cityResultsCard.setOrientation(LinearLayout.VERTICAL);
        cityResultsCard.setBackground(t.innerDrawable(activity));
        LinearLayout.LayoutParams crcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        crcLp.topMargin = SkyTheme.dp(activity, 8);
        cityResultsCard.setLayoutParams(crcLp);
        cityResultsCard.setVisibility(View.GONE);
        root.addView(cityResultsCard);

        final List<PlaceLocation> savedPlaces = repo.loadSavedPlaces();
        final List<PlaceLocation> recentSearches = repo.loadRecentSearches();
        final Set<String> savedKeys = new HashSet<>();
        for (PlaceLocation sp : savedPlaces) savedKeys.add(sp.key());
        final Set<String> recentKeys = new HashSet<>();
        for (PlaceLocation rp : recentSearches) recentKeys.add(rp.key());

        final AtomicInteger searchSeq = new AtomicInteger(0);
        final Runnable[] pendingSearch = new Runnable[1];

        final java.util.function.BiConsumer<String, List<PlaceLocation>> renderSuggestions = (query, list) -> {
            cityResultsCard.removeAllViews();
            if (list == null || list.isEmpty()) {
                cityResultsCard.setVisibility(View.GONE);
                return;
            }
            cityResultsCard.setVisibility(View.VISIBLE);
            String qTrim = query == null ? "" : query.trim();
            if (qTrim.isEmpty()) {
                TextView hdr = t.microLabel(activity, "Recent & Suggested");
                hdr.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 10),
                        SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 4));
                cityResultsCard.addView(hdr);
            }
            int limit = Math.min(list.size(), 7);
            for (int i = 0; i < limit; i++) {
                PlaceLocation c = list.get(i);
                if (i > 0) {
                    View div = new View(activity);
                    div.setBackgroundColor(t.cardBorder);
                    div.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, SkyTheme.dp(activity, 1))));
                    cityResultsCard.addView(div);
                }
                boolean isRecent = recentKeys.contains(c.key());
                boolean isSaved = savedKeys.contains(c.key());
                String badge = isRecent ? "Recent" : (isSaved ? "Saved" : c.tzName);
                cityResultsCard.addView(buildAutocompleteRow(t, c, qTrim, badge, () -> {
                    dialog.dismiss();
                    host.onLocationSelected(c);
                }));
            }
        };

        final java.util.function.Consumer<String> executeRemoteSearch = q -> {
            final int seq = searchSeq.incrementAndGet();
            cityFetchingBadge.setVisibility(View.VISIBLE);
            List<PlaceLocation> localNow = SkyRepository.matchLocalPlaces(q, savedPlaces, recentSearches);
            renderSuggestions.accept(q, localNow);
            if (localNow.isEmpty()) {
                cityResultsCard.setVisibility(View.VISIBLE);
                TextView loading = t.subtitleText(activity, "Searching worldwide locations…");
                loading.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12),
                        SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12));
                cityResultsCard.addView(loading);
            }
            executor.execute(() -> {
                try {
                    List<PlaceLocation> remote = repo.searchCities(q);
                    List<PlaceLocation> merged = new ArrayList<>();
                    merged.addAll(localNow);
                    merged.addAll(remote);
                    List<PlaceLocation> deduped = SkyRepository.deduplicatePlaces(merged);
                    mainHandler.post(() -> {
                        if (isActivityDead() || !dialog.isShowing() || seq != searchSeq.get()) return;
                        cityFetchingBadge.setVisibility(View.GONE);
                        if (deduped.isEmpty()) {
                            cityResultsCard.removeAllViews();
                            cityResultsCard.setVisibility(View.VISIBLE);
                            TextView emptyTv = t.subtitleText(activity, "No matching cities found.");
                            emptyTv.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12),
                                    SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12));
                            cityResultsCard.addView(emptyTv);
                            return;
                        }
                        renderSuggestions.accept(q, deduped);
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> {
                        if (isActivityDead() || !dialog.isShowing() || seq != searchSeq.get()) return;
                        cityFetchingBadge.setVisibility(View.GONE);
                        if (localNow.isEmpty()) {
                            cityResultsCard.removeAllViews();
                            cityResultsCard.setVisibility(View.VISIBLE);
                            TextView offTv = t.subtitleText(activity, "Offline — pick a preset or enter coordinates.");
                            offTv.setPadding(SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12),
                                    SkyTheme.dp(activity, 14), SkyTheme.dp(activity, 12));
                            cityResultsCard.addView(offTv);
                        }
                    });
                }
            });
        };

        clearBtn.setOnClickListener(v -> {
            if (pendingSearch[0] != null) mainHandler.removeCallbacks(pendingSearch[0]);
            searchSeq.incrementAndGet();
            cityFetchingBadge.setVisibility(View.GONE);
            cityInput.setText("");
            clearBtn.setVisibility(View.GONE);
            renderSuggestions.accept("", recentSearches);
        });

        cityInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && cityInput.getText().toString().trim().isEmpty() && !recentSearches.isEmpty()) {
                renderSuggestions.accept("", recentSearches);
            }
        });

        cityInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (pendingSearch[0] != null) mainHandler.removeCallbacks(pendingSearch[0]);
                String q = s.toString().trim();
                clearBtn.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                if (q.isEmpty()) {
                    searchSeq.incrementAndGet();
                    cityFetchingBadge.setVisibility(View.GONE);
                    renderSuggestions.accept("", recentSearches);
                    return;
                }
                List<PlaceLocation> local = SkyRepository.matchLocalPlaces(q, savedPlaces, recentSearches);
                renderSuggestions.accept(q, local);
                if (q.length() < 2) {
                    searchSeq.incrementAndGet();
                    cityFetchingBadge.setVisibility(View.GONE);
                    return;
                }
                pendingSearch[0] = () -> {
                    if (!isActivityDead() && dialog.isShowing()) {
                        executeRemoteSearch.accept(q);
                    }
                };
                mainHandler.postDelayed(pendingSearch[0], 280L);
            }
        });

        cityInput.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                if (pendingSearch[0] != null) mainHandler.removeCallbacks(pendingSearch[0]);
                String q = cityInput.getText().toString().trim();
                if (q.length() >= 2) {
                    executeRemoteSearch.accept(q);
                }
                return true;
            }
            return false;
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

        Button openMapBtn = SkyViewHelpers.tonalButton(activity, t, "View Map");
        openMapBtn.setOnClickListener(v -> {
            try {
                double lat = Double.parseDouble(latIn.getText().toString().trim());
                double lon = Double.parseDouble(lonIn.getText().toString().trim());
                String nm = nameIn.getText().toString().trim();
                String uriStr = String.format(Locale.US, "geo:%.4f,%.4f?q=%.4f,%.4f(%s)",
                        lat, lon, lat, lon, Uri.encode(nm.isEmpty() ? "Observer" : nm));
                activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)));
            } catch (Exception e) {
                Toast.makeText(activity, "No map app or invalid coordinates", Toast.LENGTH_SHORT).show();
            }
        });
        footer.addView(openMapBtn);

        Button cancel = SkyViewHelpers.outlinedButton(activity, t, "Cancel");
        setMargins(cancel, 8, 0);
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
            if (pendingSearch[0] != null) mainHandler.removeCallbacks(pendingSearch[0]);
            searchSeq.incrementAndGet();
            gpsStatusView = null;
            if (activeLocationDialog == dialog) activeLocationDialog = null;
        });
        styleDialogWindow(dialog, true);
        dialog.show();
    }

    private View buildAutocompleteRow(
            SkyTheme t, PlaceLocation place, String query, String badgeText, Runnable onClick) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(t.rippleRoundedRect(activity, Color.TRANSPARENT, 0, 10f));
        int px = SkyTheme.dp(activity, 12);
        int py = SkyTheme.dp(activity, 10);
        row.setPadding(px, py, px, py);
        row.setMinimumHeight(SkyTheme.dp(activity, 52));
        row.setOnClickListener(v -> onClick.run());

        boolean isRecent = "Recent".equals(badgeText);
        SkyIconView pin = new SkyIconView(activity, t,
                isRecent ? Icon.TELEMETRY_CLOCK : Icon.LOCATION_PIN,
                isRecent ? t.textMuted : t.accentSky, false);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                SkyTheme.dp(activity, 18), SkyTheme.dp(activity, 18));
        plp.rightMargin = SkyTheme.dp(activity, 10);
        pin.setLayoutParams(plp);
        row.addView(pin);

        int comma = place.name.indexOf(',');
        String primary = comma > 0 ? place.name.substring(0, comma).trim() : place.name;
        String region = comma > 0 ? place.name.substring(comma + 1).trim() : "";

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(activity);
        titleTv.setText(highlightQuerySpan(primary, query, t.accentSky));
        titleTv.setTextColor(t.textPrimary);
        titleTv.setTextSize(13.5f);
        titleTv.setMaxLines(1);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setIncludeFontPadding(false);
        textCol.addView(titleTv);

        TextView subTv = new TextView(activity);
        String coordStr = String.format(Locale.US, "%.2f°, %.2f°", place.lat, place.lon);
        subTv.setText(region.isEmpty() ? coordStr : region + " · " + coordStr);
        subTv.setTextColor(t.textMuted);
        subTv.setTextSize(11f);
        subTv.setMaxLines(1);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        subTv.setPadding(0, SkyTheme.dp(activity, 2), 0, 0);
        SkyViewHelpers.applyTabularNumerals(subTv);
        textCol.addView(subTv);

        row.addView(textCol);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView badge = SkyViewHelpers.badge(activity, t, badgeText,
                    isRecent ? t.textMuted : t.accentSky, t.bgCard);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = SkyTheme.dp(activity, 8);
            badge.setLayoutParams(blp);
            row.addView(badge);
        }
        return row;
    }

    private CharSequence highlightQuerySpan(String text, String query, int accentColor) {
        if (text == null) return "";
        if (query == null || query.isEmpty()) return text;
        int idx = text.toLowerCase(Locale.US).indexOf(query.toLowerCase(Locale.US));
        if (idx < 0) return text;
        SpannableStringBuilder ssb = new SpannableStringBuilder(text);
        int end = Math.min(text.length(), idx + query.length());
        ssb.setSpan(new ForegroundColorSpan(accentColor), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.setSpan(new StyleSpan(Typeface.BOLD), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ssb;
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
