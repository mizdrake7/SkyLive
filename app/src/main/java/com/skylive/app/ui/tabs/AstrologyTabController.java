package com.skylive.app.ui.tabs;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.skylive.app.SkyViewHelpers;
import com.skylive.app.model.AstronomyMath;
import com.skylive.app.model.SkyCatalog;
import com.skylive.app.model.SkyModels.AspectInfo;
import com.skylive.app.model.SkyModels.AstroBody;
import com.skylive.app.model.SkyModels.BirthProfile;
import com.skylive.app.model.SkyModels.PlaceLocation;
import com.skylive.app.model.SkyModels.PlanetaryHour;
import com.skylive.app.model.SkyModels.SignPosition;
import com.skylive.app.model.SkyModels.SunTimes;
import com.skylive.app.model.SkyModels.ZodiacSign;
import com.skylive.app.ui.AstroWheelView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;

import java.util.List;
import java.util.Locale;

/**
 * Builds the Western Tropical & Vedic Sidereal Astrology tab.
 */
public final class AstrologyTabController {

    private AstrologyTabController() {}

    public static void build(TabHostBridge h, LinearLayout container) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        PlaceLocation loc = h.activeLocation();

        LinearLayout wheelCard = theme.createCard(act);
        String wheelSubStr = h.isSiderealZodiac()
                ? "Vedic Sidereal (Lahiri Ayanamsa 24°13′)"
                : "Western Tropical · 0° Aries Reference";
        LinearLayout wheelHead = SkyViewHelpers.cardHeader(act, theme, Icon.TAB_ASTROLOGY, theme.accentPurple,
                "Planetary Transit Wheel", wheelSubStr, null);
        TextView wheelSub = (TextView) ((LinearLayout) ((LinearLayout) wheelHead.getChildAt(0)).getChildAt(1)).getChildAt(1);
        wheelCard.addView(wheelHead);

        AstroWheelView wheelView = new AstroWheelView(act, theme);
        wheelView.setOptions(h.isSiderealZodiac(), h.showAspectChords());

        LinearLayout balCard = theme.createCard(act);
        Runnable populateBalance = () -> populateElementModalityCard(h, balCard);

        LinearLayout toggleRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        trlp.topMargin = SkyTheme.dp(act, 10);
        toggleRow.setLayoutParams(trlp);

        LinearLayout sysSegWrap = new LinearLayout(act);
        sysSegWrap.setOrientation(LinearLayout.HORIZONTAL);
        sysSegWrap.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final Runnable[] rebuildSysSeg = new Runnable[1];
        rebuildSysSeg[0] = () -> {
            sysSegWrap.removeAllViews();
            sysSegWrap.addView(SkyViewHelpers.segmentedRow(act, theme,
                    new String[]{"Tropical", "Sidereal"}, h.isSiderealZodiac() ? 1 : 0, idx -> {
                        h.hapticTick(sysSegWrap);
                        boolean sid = (idx == 1);
                        h.setSiderealZodiac(sid);
                        wheelSub.setText(sid
                                ? "Vedic Sidereal (Lahiri Ayanamsa 24°13′)"
                                : "Western Tropical · 0° Aries Reference");
                        wheelView.setOptions(sid, h.showAspectChords());
                        populateBalance.run();
                        rebuildSysSeg[0].run();
                    }));
        };
        rebuildSysSeg[0].run();
        toggleRow.addView(sysSegWrap);

        CheckBox aspCb = new CheckBox(act);
        aspCb.setText("Aspects");
        aspCb.setChecked(h.showAspectChords());
        aspCb.setTextColor(theme.textSecondary);
        aspCb.setTextSize(13f);
        aspCb.setButtonTintList(ColorStateList.valueOf(theme.accentSky));
        aspCb.setMinHeight(SkyTheme.dp(act, 48));
        aspCb.setOnCheckedChangeListener((b, ch) -> {
            h.hapticTick(b);
            h.setShowAspectChords(ch);
            wheelView.setOptions(h.isSiderealZodiac(), ch);
        });
        LinearLayout.LayoutParams aclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aclp.leftMargin = SkyTheme.dp(act, 10);
        aspCb.setLayoutParams(aclp);
        toggleRow.addView(aspCb);
        wheelCard.addView(toggleRow);

        int wheelSz = Math.min(act.getResources().getDisplayMetrics().widthPixels - SkyTheme.dp(act, 56), SkyTheme.dp(act, 360));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, wheelSz);
        wlp.topMargin = SkyTheme.dp(act, 10);
        wheelView.setLayoutParams(wlp);
        wheelCard.addView(wheelView);

        LinearLayout legRow = SkyViewHelpers.horizontalRow(act, Gravity.CENTER);
        LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lrlp.topMargin = SkyTheme.dp(act, 8);
        legRow.setLayoutParams(lrlp);
        String[] legNames = {"☌ Conj 0°", "⚹ Sext 60°", "□ Sq 90°", "△ Tri 120°", "☍ Opp 180°"};
        int[] legCols = {theme.accentAmber, theme.accentSky, theme.accentRose, theme.accentEmerald, theme.tintColor(0xFFEF4444)};
        for (int i = 0; i < legNames.length; i++) {
            TextView ltv = new TextView(act);
            ltv.setText(legNames[i]);
            ltv.setTextColor(legCols[i]);
            ltv.setTextSize(10.5f);
            ltv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            if (i > 0) ltv.setPadding(SkyTheme.dp(act, 8), 0, 0, 0);
            legRow.addView(ltv);
        }
        wheelCard.addView(legRow);
        container.addView(wheelCard);

        // Vedic Panchang
        LinearLayout panCard = theme.createCard(act);
        panCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.PANCHANG, theme.accentAmber,
                "Vedic Panchang · " + AstronomyMath.fmtLocalShortDate(h.observerUtcMs(), loc.tzHours),
                "Vikram Samvat 2083 (Siddharthi) · Moon Rashi: Kanya",
                SkyViewHelpers.badge(act, theme, "Live Vedic", theme.accentAmber, (0x24 << 24) | (theme.accentAmber & 0x00FFFFFF))));
        panCard.addView(theme.divider(act));
        panCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "Tithi", "Krishna Dashami", "Until 11:03 PM IST"),
                SkyViewHelpers.metricTile(act, theme, "Nakshatra", "Hasta", "After U. Phalguni"), 8));
        panCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "Yoga / Karana", "Priti → Ayushman", "Vanija → Vishti"),
                SkyViewHelpers.metricTile(act, theme, "Vara / Ayanamsa", "Guruvara (Jupiter)", "Lahiri 24° 13′ 25″"), 0));
        container.addView(panCard);

        populateBalance.run();
        container.addView(balCard);

        List<AspectInfo> aspects = AstronomyMath.computeAspects(SkyCatalog.ASTRO_BODIES);
        LinearLayout aspCard = theme.createCard(act);
        aspCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.ASPECTS, theme.accentPurple,
                "Exact Planetary Aspects",
                "Active orbs across major bodies today.",
                SkyViewHelpers.badge(act, theme, aspects.size() + " Active", theme.accentPurple, (0x24 << 24) | (theme.accentPurple & 0x00FFFFFF))));
        aspCard.addView(theme.divider(act));
        for (int i = 0; i < aspects.size(); i++) {
            AspectInfo a = aspects.get(i);
            aspCard.addView(SkyViewHelpers.kvRow(act, theme,
                    a.a.glyph + " " + a.a.name + "  " + a.glyph + "  " + a.b.glyph + " " + a.b.name,
                    String.format(Locale.US, "%s · %.1f°", a.name, a.exactOrb),
                    theme.tintColor(a.color)));
        }
        container.addView(aspCard);

        LinearLayout birthCard = theme.createCard(act);
        birthCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.NATAL_BIRTH, theme.accentPink,
                "Natal Sign, Chinese Zodiac & Life Path", "Instant sidereal, Western & numerology breakdown.", null));

        Button pickDateBtn = SkyViewHelpers.chipButton(act, theme,
                String.format(Locale.US, "Birth Date: %04d-%02d-%02d (Tap to change)",
                        h.birthYear(), h.birthMonth(), h.birthDay()),
                false, 48);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brlp.topMargin = SkyTheme.dp(act, 10);
        brlp.bottomMargin = SkyTheme.dp(act, 10);
        pickDateBtn.setLayoutParams(brlp);
        birthCard.addView(pickDateBtn);

        LinearLayout birthGridWrap = new LinearLayout(act);
        birthGridWrap.setOrientation(LinearLayout.VERTICAL);
        Runnable populateBirth = () -> {
            birthGridWrap.removeAllViews();
            BirthProfile bp = AstronomyMath.calculateBirthProfile(h.birthYear(), h.birthMonth(), h.birthDay());
            birthGridWrap.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, "Western Sign", bp.westernSign, "Element: " + bp.element),
                    SkyViewHelpers.metricTile(act, theme, "Vedic Sidereal", bp.vedicSign, null), 8));
            birthGridWrap.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, "Chinese Zodiac", bp.chineseZodiac, null),
                    SkyViewHelpers.metricTile(act, theme, "Life Path Number", "Path " + bp.lifePath, null), 8));
            birthGridWrap.addView(theme.subtitleText(act, "Transit Alignment: " + bp.transitAlignment));
        };
        pickDateBtn.setOnClickListener(v -> {
            h.hapticTick(v);
            new DatePickerDialog(act, (view, y, m, d) -> {
                h.setBirthDate(y, m + 1, d);
                pickDateBtn.setText(String.format(Locale.US,
                        "Birth Date: %04d-%02d-%02d (Tap to change)", y, m + 1, d));
                populateBirth.run();
            }, h.birthYear(), h.birthMonth() - 1, h.birthDay()).show();
        });
        populateBirth.run();
        birthCard.addView(birthGridWrap);
        container.addView(birthCard);

        LinearLayout horaCard = theme.createCard(act);
        horaCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.TELEMETRY_CLOCK, theme.accentSky,
                "Chaldean Planetary Hours (Hora)",
                "Computed from Sunrise & Sunset (" + loc.name + ")", null));
        horaCard.addView(theme.divider(act));
        SunTimes st = AstronomyMath.computeSunTimes(loc.lat, loc.lon, loc.tzHours);
        List<PlanetaryHour> hours = AstronomyMath.computePlanetaryHours(st);
        for (int i = 0; i < hours.size(); i += 2) {
            PlanetaryHour h1 = hours.get(i);
            PlanetaryHour h2 = (i + 1 < hours.size()) ? hours.get(i + 1) : null;
            int mb = (i + 2 < hours.size()) ? 6 : 0;
            horaCard.addView(SkyViewHelpers.twoColRow(act,
                    SkyViewHelpers.metricTile(act, theme, h1.label + " · " + h1.time, h1.glyph + " " + h1.planet, h1.quality),
                    h2 != null ? SkyViewHelpers.metricTile(act, theme, h2.label + " · " + h2.time, h2.glyph + " " + h2.planet, h2.quality) : null,
                    mb));
        }
        container.addView(horaCard);

        LinearLayout posCard = theme.createCard(act);
        posCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.HOROSCOPE, theme.accentRose,
                "Planetary & Nodal Positions",
                "Tropical & Vedic Sidereal positions.",
                SkyViewHelpers.badge(act, theme, "4 Retrogrades ℞", theme.accentRose, (0x24 << 24) | (theme.accentRose & 0x00FFFFFF))));
        posCard.addView(theme.divider(act));
        List<AstroBody> bodies = SkyCatalog.ASTRO_BODIES;
        for (int i = 0; i < bodies.size(); i++) {
            AstroBody b = bodies.get(i);
            SignPosition trop = AstronomyMath.lonToSignData(b.lonDeg);
            double sidLon = AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG);
            SignPosition sid = AstronomyMath.lonToSignData(sidLon);
            String nak = AstronomyMath.lonToNakshatra(sidLon);
            LinearLayout tile = SkyViewHelpers.metricTile(act, theme,
                    b.glyph + " " + b.name + (b.retrograde ? " (℞ Retrograde)" : " (Direct)"),
                    trop.sign.glyph + " " + trop.degStr + " " + trop.sign.name + "  |  " + sid.degStr + " " + sid.sign.vedic,
                    "Nakshatra: " + nak + " — " + b.role);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (i < bodies.size() - 1) ? SkyTheme.dp(act, 6) : 0;
            tile.setLayoutParams(lp);
            posCard.addView(tile);
        }
        container.addView(posCard);

        LinearLayout zCard = theme.createCard(act);
        zCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.HOROSCOPE, theme.accentPurple,
                "Daily Zodiac Transit Guide", "Select any Rashi / Zodiac sign.", null));
        HorizontalScrollView zScroll = new HorizontalScrollView(act);
        zScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout zRow = new LinearLayout(act);
        zRow.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout zDetailWrap = new LinearLayout(act);
        zDetailWrap.setOrientation(LinearLayout.VERTICAL);

        List<ZodiacSign> signs = SkyCatalog.ZODIAC_SIGNS;
        final Button[] signBtns = new Button[signs.size()];
        ZodiacSign initialSign = signs.get(8);
        for (int i = 0; i < signs.size(); i++) {
            final int si = i;
            final ZodiacSign z = signs.get(i);
            boolean sel = z.name.equals(h.selectedHoroscopeSign());
            if (sel) initialSign = z;
            Button zb = SkyViewHelpers.chipButton(act, theme, z.glyph + " " + z.name, sel, 48);
            signBtns[i] = zb;
            if (i > 0) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) zb.getLayoutParams();
                if (lp == null) lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.leftMargin = SkyTheme.dp(act, 6);
                zb.setLayoutParams(lp);
            }
            zb.setOnClickListener(v -> {
                h.hapticTick(v);
                h.setSelectedHoroscopeSign(z.name);
                for (int j = 0; j < signBtns.length; j++) {
                    SkyViewHelpers.updateChipButton(signBtns[j], theme, j == si);
                }
                zDetailWrap.removeAllViews();
                zDetailWrap.addView(SkyViewHelpers.metricTile(act, theme,
                        z.element + " · " + z.modality + " · Ruler: " + z.ruler,
                        z.glyph + " " + z.name + " (" + z.vedic + " Rashi)",
                        z.theme));
            });
            zRow.addView(zb);
        }
        zScroll.addView(zRow);
        LinearLayout.LayoutParams zslp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        zslp.topMargin = SkyTheme.dp(act, 10);
        zslp.bottomMargin = SkyTheme.dp(act, 10);
        zScroll.setLayoutParams(zslp);
        zCard.addView(zScroll);

        zDetailWrap.addView(SkyViewHelpers.metricTile(act, theme,
                initialSign.element + " · " + initialSign.modality + " · Ruler: " + initialSign.ruler,
                initialSign.glyph + " " + initialSign.name + " (" + initialSign.vedic + " Rashi)",
                initialSign.theme));
        zCard.addView(zDetailWrap);
        container.addView(zCard);
    }

    private static void populateElementModalityCard(TabHostBridge h, LinearLayout balCard) {
        Activity act = h.activity();
        SkyTheme theme = h.theme();
        balCard.removeAllViews();
        int fire = 0, earth = 0, air = 0, water = 0;
        int card = 0, fixed = 0, mut = 0;
        for (AstroBody b : SkyCatalog.ASTRO_BODIES) {
            if (!b.major) continue;
            double lon = h.isSiderealZodiac() ? AstronomyMath.norm360(b.lonDeg - SkyCatalog.LAHIRI_AYANAMSA_DEG) : b.lonDeg;
            ZodiacSign zs = AstronomyMath.lonToSignData(lon).sign;
            switch (zs.element) {
                case "Fire": fire++; break;
                case "Earth": earth++; break;
                case "Air": air++; break;
                case "Water": water++; break;
            }
            switch (zs.modality) {
                case "Cardinal": card++; break;
                case "Fixed": fixed++; break;
                case "Mutable": mut++; break;
            }
        }
        balCard.addView(SkyViewHelpers.cardHeader(act, theme, Icon.ELEMENTS, theme.accentEmerald,
                "Element & Modality Balance (10 Planets)", null, null));
        balCard.addView(theme.divider(act));
        balCard.addView(SkyViewHelpers.twoColRow(act,
                SkyViewHelpers.metricTile(act, theme, "Fire / Earth", fire + "/10  ·  " + earth + "/10", null),
                SkyViewHelpers.metricTile(act, theme, "Air / Water", air + "/10  ·  " + water + "/10", null), 8));
        balCard.addView(SkyViewHelpers.threeColRow(act,
                SkyViewHelpers.metricTile(act, theme, "Cardinal", String.valueOf(card), null),
                SkyViewHelpers.metricTile(act, theme, "Fixed", String.valueOf(fixed), null),
                SkyViewHelpers.metricTile(act, theme, "Mutable", String.valueOf(mut), null), 0));
    }
}
