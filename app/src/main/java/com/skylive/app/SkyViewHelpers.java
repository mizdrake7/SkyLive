package com.skylive.app;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.skylive.app.ui.SkyIconView;
import com.skylive.app.ui.SkyIconView.Icon;
import com.skylive.app.ui.SkyTheme;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * Material 3 UI factory helpers, sans-serif-medium + tabular-numeral typography,
 * M3 pill/tonal/outlined buttons, segmented buttons, flat equal-height grids, and PNG export.
 */
public final class SkyViewHelpers {

    public interface OnSegmentSelected {
        void onSelect(int index);
    }

    private SkyViewHelpers() {}

    private static Typeface mediumTypeface() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    public static void applyTabularNumerals(TextView tv) {
        tv.setFontFeatureSettings("tnum");
    }

    public static void styleHeroValue(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textPrimary);
        tv.setTextSize(44f);
        tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        tv.setIncludeFontPadding(false);
        tv.setLetterSpacing(-0.02f);
        applyTabularNumerals(tv);
    }

    public static void styleSectionTitle(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textPrimary);
        tv.setTextSize(16f);
        tv.setTypeface(mediumTypeface());
        tv.setLetterSpacing(0.01f);
        tv.setIncludeFontPadding(false);
    }

    public static void styleCardTitle(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textPrimary);
        tv.setTextSize(16f);
        tv.setTypeface(mediumTypeface());
        tv.setLetterSpacing(0.01f);
        tv.setIncludeFontPadding(false);
    }

    public static void styleMetricValue(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textPrimary);
        tv.setTextSize(16f);
        tv.setTypeface(mediumTypeface());
        tv.setIncludeFontPadding(false);
        applyTabularNumerals(tv);
    }

    public static void styleMetricUnit(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textMuted);
        tv.setTextSize(12f);
        tv.setIncludeFontPadding(false);
    }

    public static void styleBodyText(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textSecondary);
        tv.setTextSize(14f);
        tv.setLineSpacing(0f, 1.4f);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            tv.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        }
    }

    public static void styleMicroLabel(TextView tv, SkyTheme t) {
        tv.setTextColor(t.textMuted);
        tv.setTextSize(12f);
        tv.setTypeface(mediumTypeface());
        tv.setLetterSpacing(0.03f);
        tv.setIncludeFontPadding(false);
    }

    /** M3 Assist / Status Pill Badge. */
    public static TextView badge(Context ctx, SkyTheme t, String text, int fg, int bg) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(11f);
        tv.setTypeface(mediumTypeface());
        tv.setIncludeFontPadding(false);
        tv.setMaxLines(1);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setBackground(t.pillDrawable(ctx, bg, 0));
        int px = SkyTheme.dp(ctx, 10);
        int py = SkyTheme.dp(ctx, 4);
        tv.setPadding(px, py, px, py);
        return tv;
    }

    /** M3 Filter Chip (8dp corner radius, primaryContainer active fill, hairline outline when idle). */
    public static Button chipButton(Context ctx, SkyTheme t, String label, boolean active) {
        return chipButton(ctx, t, label, active, 48);
    }

    public static Button chipButton(Context ctx, SkyTheme t, String label, boolean active, int minHeightDp) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12.5f);
        b.setIncludeFontPadding(false);
        b.setMaxLines(1);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setStateListAnimator(null);
        int px = SkyTheme.dp(ctx, 16);
        int py = SkyTheme.dp(ctx, 9);
        b.setPadding(px, py, px, py);
        int minH = SkyTheme.dp(ctx, Math.max(48, minHeightDp));
        b.setMinHeight(minH);
        b.setMinimumHeight(minH);
        b.setMinWidth(SkyTheme.dp(ctx, 52));
        b.setMinimumWidth(SkyTheme.dp(ctx, 52));
        updateChipButton(b, t, active);
        return b;
    }

    public static void updateChipButton(Button b, SkyTheme t, boolean active) {
        b.setTypeface(mediumTypeface());
        b.setTextColor(active ? t.onPrimaryContainer : t.onSecondaryContainer);
        b.setBackground(t.interactivePillDrawable(b.getContext(),
                active ? t.primaryContainer : t.secondaryContainer,
                (t.amoledBlack || t.lightTheme) && !active ? t.border : 0));
    }

    /** M3 Filled Pill Button (high emphasis primary action). */
    public static Button filledButton(Context ctx, SkyTheme t, String label) {
        Button b = basePillButton(ctx, label, 48);
        b.setTextColor(t.onPrimary);
        b.setBackground(t.interactivePillDrawable(ctx, t.accentSky, 0));
        return b;
    }

    /** M3 Filled Tonal Pill Button (medium emphasis action). */
    public static Button tonalButton(Context ctx, SkyTheme t, String label) {
        Button b = basePillButton(ctx, label, 48);
        b.setTextColor(t.onSecondaryContainer);
        b.setBackground(t.interactivePillDrawable(ctx, t.secondaryContainer, 0));
        return b;
    }

    /** M3 Outlined Pill Button (low/secondary emphasis action). */
    public static Button outlinedButton(Context ctx, SkyTheme t, String label) {
        Button b = basePillButton(ctx, label, 48);
        b.setTextColor(t.accentSky);
        b.setBackground(t.interactivePillDrawable(ctx, Color.TRANSPARENT, t.border));
        return b;
    }

    private static Button basePillButton(Context ctx, String label, int minHeightDp) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13f);
        b.setTypeface(mediumTypeface());
        b.setIncludeFontPadding(false);
        b.setMaxLines(1);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setStateListAnimator(null);
        int px = SkyTheme.dp(ctx, 18);
        int py = SkyTheme.dp(ctx, 10);
        b.setPadding(px, py, px, py);
        int minH = SkyTheme.dp(ctx, Math.max(48, minHeightDp));
        b.setMinHeight(minH);
        b.setMinimumHeight(minH);
        b.setMinWidth(SkyTheme.dp(ctx, 64));
        b.setMinimumWidth(SkyTheme.dp(ctx, 64));
        return b;
    }

    /** M3 Standard Icon Button (48dp touch target, circular ripple). */
    public static TextView iconActionButton(Context ctx, SkyTheme t, String symbol, String contentDesc) {
        TextView tv = new TextView(ctx);
        tv.setText(symbol);
        tv.setContentDescription(contentDesc);
        tv.setTextColor(t.textSecondary);
        tv.setTextSize(18f);
        tv.setGravity(Gravity.CENTER);
        tv.setIncludeFontPadding(false);
        int size = SkyTheme.dp(ctx, 48);
        tv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        tv.setBackground(t.circleRipple(ctx, Color.TRANSPARENT));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    /** M3 Connected Segmented Button group with equal-width segments inside a pill outline. */
    public static LinearLayout segmentedRow(Context ctx, SkyTheme t, String[] labels,
                                            int activeIdx, OnSegmentSelected listener) {
        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setBaselineAligned(false);
        container.setWeightSum(labels.length);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(t.bgHeader);
        bg.setCornerRadius(SkyTheme.dp(ctx, SkyTheme.PILL_RADIUS_DP));
        bg.setStroke(Math.max(1, SkyTheme.dp(ctx, 1)), t.border);
        container.setBackground(bg);
        int pad = SkyTheme.dp(ctx, 3);
        container.setPadding(pad, pad, pad, pad);

        int segMinH = SkyTheme.dp(ctx, 42);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = (i == activeIdx);
            TextView seg = new TextView(ctx);
            seg.setText(labels[i]);
            seg.setGravity(Gravity.CENTER);
            seg.setTextSize(12f);
            seg.setTypeface(mediumTypeface());
            seg.setIncludeFontPadding(false);
            seg.setMaxLines(1);
            seg.setEllipsize(TextUtils.TruncateAt.END);
            seg.setTextColor(active ? t.onSecondaryContainer : t.textMuted);
            seg.setMinHeight(segMinH);
            int px = SkyTheme.dp(ctx, 10);
            seg.setPadding(px, SkyTheme.dp(ctx, 8), px, SkyTheme.dp(ctx, 8));
            seg.setBackground(active
                    ? t.interactivePillDrawable(ctx, t.secondaryContainer, 0)
                    : t.interactivePillDrawable(ctx, Color.TRANSPARENT, 0));
            seg.setClickable(true);
            seg.setFocusable(true);
            seg.setOnClickListener(v -> {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                updateSegmentedRow(container, t, idx);
                listener.onSelect(idx);
            });

            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            seg.setLayoutParams(slp);
            container.addView(seg);
        }
        return container;
    }

    /** Updates active segment pill colors in place without rebuilding child views. */
    public static void updateSegmentedRow(LinearLayout container, SkyTheme t, int activeIdx) {
        if (container == null || t == null) return;
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (!(child instanceof TextView)) continue;
            TextView seg = (TextView) child;
            boolean active = (i == activeIdx);
            seg.setTextColor(active ? t.onSecondaryContainer : t.textMuted);
            seg.setBackground(active
                    ? t.interactivePillDrawable(seg.getContext(), t.secondaryContainer, 0)
                    : t.interactivePillDrawable(seg.getContext(), Color.TRANSPARENT, 0));
        }
    }

    /** M3 Metric Tile with crisp optional header icon. */
    public static LinearLayout metricTile(Context ctx, SkyTheme t, String key, String value, String sub) {
        return metricTile(ctx, t, null, 0, key, value, sub, t.textPrimary);
    }

    public static LinearLayout metricTile(Context ctx, SkyTheme t, String key, String value, String sub, int valueColor) {
        return metricTile(ctx, t, null, 0, key, value, sub, valueColor);
    }

    public static LinearLayout metricTile(Context ctx, SkyTheme t, Icon icon, int iconColor,
                                          String key, String value, String sub) {
        return metricTile(ctx, t, icon, iconColor, key, value, sub, t.textPrimary);
    }

    public static LinearLayout metricTile(Context ctx, SkyTheme t, Icon icon, int iconColor,
                                          String key, String value, String sub, int valueColor) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(t.innerDrawable(ctx));
        int px = SkyTheme.dp(ctx, 14);
        int py = SkyTheme.dp(ctx, 12);
        box.setPadding(px, py, px, py);

        LinearLayout keyRow = horizontalRow(ctx, Gravity.CENTER_VERTICAL);
        if (icon != null) {
            SkyIconView iv = new SkyIconView(ctx, t, icon, iconColor != 0 ? iconColor : t.accentSky, false);
            int sz = SkyTheme.dp(ctx, 16);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
            ilp.rightMargin = SkyTheme.dp(ctx, 6);
            keyRow.addView(iv, ilp);
        }
        TextView kTv = new TextView(ctx);
        kTv.setText(key);
        styleMicroLabel(kTv, t);
        kTv.setMaxLines(1);
        kTv.setEllipsize(TextUtils.TruncateAt.END);
        kTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        keyRow.addView(kTv);
        box.addView(keyRow);

        TextView vTv = new TextView(ctx);
        vTv.setText(value);
        styleMetricValue(vTv, t);
        vTv.setTextColor(valueColor);
        vTv.setPadding(0, SkyTheme.dp(ctx, 6), 0, 0);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            vTv.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        }
        box.addView(vTv);

        if (sub != null && !sub.isEmpty()) {
            TextView sTv = new TextView(ctx);
            sTv.setText(sub);
            sTv.setTextColor(t.textMuted);
            sTv.setTextSize(12f);
            sTv.setLineSpacing(0f, 1.33f);
            sTv.setPadding(0, SkyTheme.dp(ctx, 4), 0, 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                sTv.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
            }
            box.addView(sTv);
        }
        return box;
    }

    public static SkyIconView iconBadge(Context ctx, SkyTheme t, Icon icon, int tintColor, int sizeDp) {
        SkyIconView iv = new SkyIconView(ctx, t, icon, tintColor, true);
        int sz = SkyTheme.dp(ctx, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        return iv;
    }

    public static Icon planetIconFor(String name) {
        if ("Mercury".equals(name)) return Icon.PLANET_MERCURY;
        if ("Venus".equals(name)) return Icon.PLANET_VENUS;
        if ("Mars".equals(name)) return Icon.PLANET_MARS;
        if ("Jupiter".equals(name)) return Icon.PLANET_JUPITER;
        if ("Saturn".equals(name)) return Icon.PLANET_SATURN;
        if ("Uranus".equals(name)) return Icon.PLANET_URANUS;
        if ("Neptune".equals(name)) return Icon.PLANET_NEPTUNE;
        if ("Sun".equals(name)) return Icon.SUN;
        if ("Moon".equals(name)) return Icon.MOON;
        return Icon.TAB_SOLAR3D;
    }

    public static LinearLayout cardHeader(Context ctx, SkyTheme t, String title, String subtitle, View rightView) {
        return cardHeader(ctx, t, null, 0, title, subtitle, rightView);
    }

    public static LinearLayout cardHeader(Context ctx, SkyTheme t, Icon icon, int iconColor,
                                          String title, String subtitle, View rightView) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = horizontalRow(ctx, Gravity.CENTER_VERTICAL);
        if (icon != null) {
            SkyIconView badge = iconBadge(ctx, t, icon, iconColor != 0 ? iconColor : t.accentSky, 36);
            LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) badge.getLayoutParams();
            blp.rightMargin = SkyTheme.dp(ctx, 12);
            badge.setLayoutParams(blp);
            top.addView(badge);
        }

        LinearLayout titlesCol = new LinearLayout(ctx);
        titlesCol.setOrientation(LinearLayout.VERTICAL);
        titlesCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView titleTv = t.titleText(ctx, title);
        titlesCol.addView(titleTv);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subTv = t.subtitleText(ctx, subtitle);
            subTv.setTag("card_subtitle");
            subTv.setPadding(0, SkyTheme.dp(ctx, 3), 0, 0);
            titlesCol.addView(subTv);
        }
        top.addView(titlesCol);

        if (rightView != null) {
            LinearLayout.LayoutParams rlp = (LinearLayout.LayoutParams) rightView.getLayoutParams();
            if (rlp == null) {
                rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            }
            rlp.leftMargin = SkyTheme.dp(ctx, SkyTheme.SPACE_SM);
            rightView.setLayoutParams(rlp);
            top.addView(rightView);
        }
        wrap.addView(top);
        return wrap;
    }

    public static void updateCardHeaderSubtitle(LinearLayout header, String subtitle) {
        if (header == null) return;
        View v = header.findViewWithTag("card_subtitle");
        if (v instanceof TextView) {
            ((TextView) v).setText(subtitle != null ? subtitle : "");
        }
    }

    public static LinearLayout kvRow(Context ctx, SkyTheme t, String label, String value, int valueColor) {
        LinearLayout row = horizontalRow(ctx, Gravity.CENTER_VERTICAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        row.setPadding(0, SkyTheme.dp(ctx, 6), 0, SkyTheme.dp(ctx, 6));

        TextView kTv = new TextView(ctx);
        kTv.setText(label);
        kTv.setTextColor(t.textMuted);
        kTv.setTextSize(13f);
        kTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(kTv);

        TextView vTv = new TextView(ctx);
        vTv.setText(value);
        vTv.setTextColor(valueColor);
        vTv.setTextSize(13f);
        vTv.setTypeface(mediumTypeface());
        applyTabularNumerals(vTv);
        row.addView(vTv);
        return row;
    }

    /**
     * Flat leaf-level equal-width AND equal-height multi-column row.
     */
    public static LinearLayout createCardRow(Context ctx, int gapDp, int bottomMarginDp, View... children) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setWeightSum(children.length);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = SkyTheme.dp(ctx, bottomMarginDp);
        row.setLayoutParams(rlp);

        int gapPx = SkyTheme.dp(ctx, gapDp);
        for (int i = 0; i < children.length; i++) {
            View child = children[i];
            if (child == null) {
                View spacer = new View(ctx);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (i > 0) slp.leftMargin = gapPx;
                spacer.setLayoutParams(slp);
                row.addView(spacer);
            } else {
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (i > 0) clp.leftMargin = gapPx;
                child.setLayoutParams(clp);
                row.addView(child);
            }
        }
        return row;
    }

    public static LinearLayout twoColRow(Context ctx, View left, View right, int bottomMarginDp) {
        return createCardRow(ctx, SkyTheme.SPACE_SM, bottomMarginDp, left, right);
    }

    public static LinearLayout threeColRow(Context ctx, View c1, View c2, View c3, int bottomMarginDp) {
        return createCardRow(ctx, SkyTheme.SPACE_SM, bottomMarginDp, c1, c2, c3);
    }

    public static LinearLayout horizontalRow(Context ctx, int gravity) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setGravity(gravity);
        return row;
    }

    public static String saveStarMapPng(Context ctx, Bitmap bmp, String locName) {
        String safeName = locName.replaceAll("[^a-zA-Z0-9]+", "_").toLowerCase(Locale.US);
        String fileName = "skylive_starmap_" + safeName + ".png";
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SkyLive");
                Uri uri = ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    try (OutputStream os = ctx.getContentResolver().openOutputStream(uri)) {
                        if (os != null) bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    }
                    return "Pictures/SkyLive/" + fileName;
                }
            }
            File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (dir != null && (dir.exists() || dir.mkdirs())) {
                File out = new File(dir, fileName);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                }
                return out.getAbsolutePath();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static int gravityCenterVertical() {
        return Gravity.CENTER_VERTICAL;
    }
}
