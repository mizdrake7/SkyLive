package com.skylive.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Layout;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Google Material 3 (M3) Color & Shape System:
 * Cosmic Dark, True AMOLED Black (#000000), M3 Daylight Light, and Red-Light Night Vision.
 */
public final class SkyTheme {

    public enum Mode {
        COSMIC_DARK,
        AMOLED_BLACK,
        LIGHT
    }

    public static Mode resolveMode(String savedMode, boolean legacyAmoled) {
        if (savedMode != null && !savedMode.isEmpty()) {
            try {
                return Mode.valueOf(savedMode);
            } catch (Exception ignored) {
                return Mode.COSMIC_DARK;
            }
        }
        return legacyAmoled ? Mode.AMOLED_BLACK : Mode.COSMIC_DARK;
    }

    // Material 3 4dp spatial grid & shape tokens
    public static final int SPACE_XS = 4;
    public static final int SPACE_SM = 8;
    public static final int SPACE_MD = 12;
    public static final int SPACE_LG = 16;
    public static final int SPACE_XL = 20;
    public static final int SPACE_2XL = 24;

    public static final float HERO_RADIUS_DP = 24f;
    public static final float CARD_RADIUS_DP = 20f;
    public static final float SUBCARD_RADIUS_DP = 14f;
    public static final float DIALOG_RADIUS_DP = 28f;
    public static final float CHIP_RADIUS_DP = 999f;
    public static final float PILL_RADIUS_DP = 999f;

    public static final int CARD_PADDING_DP = 16;
    public static final int CARD_MARGIN_BOTTOM_DP = 12;
    public static final int GRID_GAP_DP = 10;
    public static final int SCREEN_PADDING_DP = 16;

    public final boolean nightVision;
    public final boolean amoledBlack;
    public final boolean lightTheme;
    public final Mode mode;

    // M3 Surface & Content Roles
    public final int bgRoot;          // surface
    public final int bgHeader;        // surfaceContainerLow
    public final int bgSubHeader;     // surfaceContainer
    public final int bgCard;          // surfaceContainer
    public final int bgInner;         // surfaceContainerHigh
    public final int bgElevated;      // surfaceContainerHighest
    public final int bgCanvas;        // deep space canvas backdrop (dark even in Light mode)
    public final int border;          // outlineVariant
    public final int cardBorder;      // subtle card edge

    public final int textPrimary;     // onSurface
    public final int textSecondary;   // onSurface (medium)
    public final int textMuted;       // onSurfaceVariant
    public final int textDim;         // onSurfaceVariant (subtle)
    public final int spaceTextPrimary;// on dark deep-space canvases
    public final int spaceTextMuted;

    public final int onPrimary;
    public final int primaryContainer;
    public final int onPrimaryContainer;
    public final int secondaryContainer;
    public final int onSecondaryContainer;

    public final int accentSky;       // primary
    public final int accentAmber;     // warning / solar
    public final int accentEmerald;   // positive / clear
    public final int accentPurple;    // tertiary
    public final int accentRose;      // error / retrograde
    public final int accentPink;      // deep-sky
    public final int accentIndigo;    // lunar / night
    public final int chipActiveBg;
    public final int chipActiveStroke;
    public final int chipIdleBg;
    public final int rippleColor;

    public SkyTheme(boolean nightVision) {
        this(nightVision, Mode.COSMIC_DARK);
    }

    public SkyTheme(boolean nightVision, boolean amoledBlack) {
        this(nightVision, amoledBlack ? Mode.AMOLED_BLACK : Mode.COSMIC_DARK);
    }

    public SkyTheme(boolean nightVision, Mode requestedMode) {
        this.nightVision = nightVision;
        Mode resolved = (requestedMode == null) ? Mode.COSMIC_DARK : requestedMode;
        this.mode = resolved;
        this.amoledBlack = (resolved == Mode.AMOLED_BLACK);
        this.lightTheme = (!nightVision && resolved == Mode.LIGHT);

        if (nightVision) {
            boolean pureBlack = (resolved == Mode.AMOLED_BLACK);
            bgRoot = pureBlack ? 0xFF000000 : 0xFF0A0202;
            bgHeader = pureBlack ? 0xFF000000 : 0xFF120404;
            bgSubHeader = pureBlack ? 0xFF0C0202 : 0xFF190606;
            bgCard = pureBlack ? 0xFF0E0303 : 0xFF1A0606;
            bgInner = pureBlack ? 0xFF170505 : 0xFF240909;
            bgElevated = pureBlack ? 0xFF220808 : 0xFF2E0D0D;
            bgCanvas = pureBlack ? 0xFF000000 : 0xFF080101;
            border = 0x55EF4444;
            cardBorder = 0x44EF4444;
            textPrimary = 0xFFFCA5A5;
            textSecondary = 0xFFF87171;
            textMuted = 0xFFDC2626;
            textDim = 0xFFB91C1C;
            spaceTextPrimary = textPrimary;
            spaceTextMuted = textMuted;
            onPrimary = 0xFF1F0404;
            primaryContainer = 0xFF450A0A;
            onPrimaryContainer = 0xFFFECACA;
            secondaryContainer = 0xFF330808;
            onSecondaryContainer = 0xFFFCA5A5;
            accentSky = 0xFFEF4444;
            accentAmber = 0xFFF87171;
            accentEmerald = 0xFFEF4444;
            accentPurple = 0xFFDC2626;
            accentRose = 0xFFFCA5A5;
            accentPink = 0xFFF87171;
            accentIndigo = 0xFFDC2626;
            chipActiveBg = primaryContainer;
            chipActiveStroke = 0x77EF4444;
            chipIdleBg = Color.TRANSPARENT;
            rippleColor = 0x33EF4444;
        } else if (resolved == Mode.AMOLED_BLACK) {
            bgRoot = 0xFF000000;
            bgHeader = 0xFF000000;
            bgSubHeader = 0xFF090B10;
            bgCard = 0xFF0C0E14;
            bgInner = 0xFF141824;
            bgElevated = 0xFF1D2333;
            bgCanvas = 0xFF000000;
            border = 0xFF262D3F;
            cardBorder = 0xFF1E2433;
            textPrimary = 0xFFE6ECF5;
            textSecondary = 0xFFCBD5E1;
            textMuted = 0xFF9BA8BF;
            textDim = 0xFF71809B;
            spaceTextPrimary = textPrimary;
            spaceTextMuted = textMuted;
            onPrimary = 0xFF00344C;
            primaryContainer = 0xFF004C6E;
            onPrimaryContainer = 0xFFC7E7FF;
            secondaryContainer = 0xFF1C2536;
            onSecondaryContainer = 0xFFD5E3F7;
            accentSky = 0xFF7DD3FC;
            accentAmber = 0xFFFCD34D;
            accentEmerald = 0xFF34D399;
            accentPurple = 0xFFD8B4FE;
            accentRose = 0xFFFDA4AF;
            accentPink = 0xFFF472B6;
            accentIndigo = 0xFFA5B4FC;
            chipActiveBg = primaryContainer;
            chipActiveStroke = 0x00000000;
            chipIdleBg = Color.TRANSPARENT;
            rippleColor = 0x337DD3FC;
        } else if (resolved == Mode.LIGHT) {
            // Material 3 Daylight Light Theme (crisp outdoor observatory legibility)
            bgRoot = 0xFFF1F5FB;
            bgHeader = 0xFFFFFFFF;
            bgSubHeader = 0xFFE8EFF9;
            bgCard = 0xFFFFFFFF;
            bgInner = 0xFFEEF3FA;
            bgElevated = 0xFFE2E8F2;
            bgCanvas = 0xFF0B1221;
            border = 0xFFCBD5E1;
            cardBorder = 0xFFE2E8F0;
            textPrimary = 0xFF0F172A;
            textSecondary = 0xFF334155;
            textMuted = 0xFF475569;
            textDim = 0xFF64748B;
            spaceTextPrimary = 0xFFE6ECF5;
            spaceTextMuted = 0xFF9BA8BF;
            onPrimary = 0xFFFFFFFF;
            primaryContainer = 0xFFDCEFFF;
            onPrimaryContainer = 0xFF034569;
            secondaryContainer = 0xFFE0E9F5;
            onSecondaryContainer = 0xFF1E293B;
            accentSky = 0xFF0284C7;
            accentAmber = 0xFFD97706;
            accentEmerald = 0xFF059669;
            accentPurple = 0xFF7C3AED;
            accentRose = 0xFFE11D48;
            accentPink = 0xFFDB2777;
            accentIndigo = 0xFF4F46E5;
            chipActiveBg = primaryContainer;
            chipActiveStroke = 0x550284C7;
            chipIdleBg = Color.TRANSPARENT;
            rippleColor = 0x260284C7;
        } else {
            // Material 3 Cosmic Dark (default deep-space tonal hierarchy)
            bgRoot = 0xFF0B0F17;
            bgHeader = 0xFF101622;
            bgSubHeader = 0xFF151C2C;
            bgCard = 0xFF161E2E;
            bgInner = 0xFF1E273B;
            bgElevated = 0xFF26324A;
            bgCanvas = 0xFF090D16;
            border = 0x3394A3B8;
            cardBorder = 0x1A94A3B8;
            textPrimary = 0xFFE6ECF5;
            textSecondary = 0xFFCBD5E1;
            textMuted = 0xFF9BA8BF;
            textDim = 0xFF74839E;
            spaceTextPrimary = textPrimary;
            spaceTextMuted = textMuted;
            onPrimary = 0xFF00344C;
            primaryContainer = 0xFF0A4A6E;
            onPrimaryContainer = 0xFFCBE9FF;
            secondaryContainer = 0xFF222E44;
            onSecondaryContainer = 0xFFD6E3F7;
            accentSky = 0xFF7DD3FC;
            accentAmber = 0xFFFBBF24;
            accentEmerald = 0xFF34D399;
            accentPurple = 0xFFD8B4FE;
            accentRose = 0xFFFB7185;
            accentPink = 0xFFF472B6;
            accentIndigo = 0xFFA5B4FC;
            chipActiveBg = primaryContainer;
            chipActiveStroke = 0x00000000;
            chipIdleBg = Color.TRANSPARENT;
            rippleColor = 0x337DD3FC;
        }
    }

    public int tintColor(int normalColor) {
        if (!nightVision) return normalColor;
        int r = Color.red(normalColor);
        int g = Color.green(normalColor);
        int b = Color.blue(normalColor);
        int lum = Math.max(85, Math.min(255, (int) (0.299 * r + 0.587 * g + 0.114 * b)));
        return Color.argb(Color.alpha(normalColor), lum, lum / 8, lum / 8);
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    /** Android 15+ (API 35+) Adaptive Refresh Rate frame-rate voting (120Hz when active, normal at rest). */
    public static void requestFrameRateHigh(View view, boolean high) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && view != null) {
            Api35FrameRateHelper.set(view, high);
        }
    }

    private static final class Api35FrameRateHelper {
        static void set(View view, boolean high) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                view.setRequestedFrameRate(high
                        ? View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                        : View.REQUESTED_FRAME_RATE_CATEGORY_NORMAL);
            }
        }
    }

    public Drawable rootBackgroundDrawable(Context ctx) {
        return new ColorDrawable(bgRoot);
    }

    /** M3 Filled Card with tonal elevation (hairline outline in Light / AMOLED / Night modes). */
    public GradientDrawable cardDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgCard);
        gd.setCornerRadius(dp(ctx, CARD_RADIUS_DP));
        if (amoledBlack || nightVision || lightTheme) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), cardBorder);
        }
        return gd;
    }

    public GradientDrawable heroCardDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgCard);
        gd.setCornerRadius(dp(ctx, HERO_RADIUS_DP));
        if (amoledBlack || nightVision || lightTheme) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), cardBorder);
        }
        return gd;
    }

    /** Prominent M3 Highlighted Hero Card with rich gradient surface + subtle accent edge. */
    public GradientDrawable heroHighlightDrawable(Context ctx) {
        int cStart = nightVision ? (amoledBlack ? 0xFF140404 : 0xFF220707)
                : amoledBlack ? 0xFF0A1220
                : lightTheme ? 0xFFEAF3FF
                : 0xFF142138;
        int cEnd = bgCard;
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{cStart, cEnd});
        gd.setCornerRadius(dp(ctx, HERO_RADIUS_DP));
        int strokeCol = (0x4D << 24) | (accentSky & 0x00FFFFFF);
        gd.setStroke(Math.max(1, dp(ctx, 1)), strokeCol);
        return gd;
    }

    public Drawable interactiveCardDrawable(Context ctx) {
        return wrapRipple(cardDrawable(ctx), dp(ctx, CARD_RADIUS_DP));
    }

    public GradientDrawable innerDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgInner);
        gd.setCornerRadius(dp(ctx, SUBCARD_RADIUS_DP));
        if (amoledBlack || lightTheme) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), cardBorder);
        }
        return gd;
    }

    public Drawable interactiveInnerDrawable(Context ctx) {
        return wrapRipple(innerDrawable(ctx), dp(ctx, SUBCARD_RADIUS_DP));
    }

    /** Dark deep-space container drawable (always dark, even in Light theme). */
    public GradientDrawable spaceSurfaceDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgCanvas);
        gd.setCornerRadius(dp(ctx, SUBCARD_RADIUS_DP));
        gd.setStroke(Math.max(1, dp(ctx, 1)), cardBorder);
        return gd;
    }

    /** M3 Dialog surface with official 28dp corner radius. */
    public GradientDrawable dialogDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(amoledBlack ? 0xFF0E1118
                : (nightVision ? 0xFF1B0606
                : (lightTheme ? 0xFFFFFFFF : 0xFF1A2234)));
        gd.setCornerRadius(dp(ctx, DIALOG_RADIUS_DP));
        if (amoledBlack || nightVision || lightTheme) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), border);
        }
        return gd;
    }

    public GradientDrawable pillDrawable(Context ctx, int fillColor, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, PILL_RADIUS_DP));
        if (strokeColor != 0) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), strokeColor);
        }
        return gd;
    }

    public Drawable interactivePillDrawable(Context ctx, int fillColor, int strokeColor) {
        return wrapRipple(pillDrawable(ctx, fillColor, strokeColor), dp(ctx, PILL_RADIUS_DP));
    }

    public GradientDrawable roundedRect(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(Math.max(1, dp(ctx, 1)), strokeColor);
        }
        return gd;
    }

    public Drawable rippleRoundedRect(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        return wrapRipple(roundedRect(ctx, fillColor, strokeColor, radiusDp), dp(ctx, radiusDp));
    }

    public Drawable circleRipple(Context ctx, int fillColor) {
        return wrapRipple(pillDrawable(ctx, fillColor, 0), dp(ctx, PILL_RADIUS_DP));
    }

    private Drawable wrapRipple(Drawable content, int cornerPx) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(cornerPx);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    public LinearLayout createCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardDrawable(ctx));
        int p = dp(ctx, CARD_PADDING_DP);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, CARD_MARGIN_BOTTOM_DP);
        card.setLayoutParams(lp);
        return card;
    }

    public TextView titleText(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textPrimary);
        tv.setTextSize(16f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setLetterSpacing(0.01f);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public TextView subtitleText(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textMuted);
        tv.setTextSize(13f);
        tv.setLineSpacing(0f, 1.35f);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            tv.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        }
        return tv;
    }

    public TextView microLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textMuted);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setLetterSpacing(0.025f);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public View divider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(border);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        lp.topMargin = dp(ctx, SPACE_MD);
        lp.bottomMargin = dp(ctx, SPACE_MD);
        v.setLayoutParams(lp);
        return v;
    }
}
