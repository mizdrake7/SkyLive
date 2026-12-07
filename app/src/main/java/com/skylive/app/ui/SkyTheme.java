package com.skylive.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Deep-space observatory color system with Red-Light Night Vision mode
 * to preserve dark adaptation during telescope observing sessions.
 */
public final class SkyTheme {

    public boolean nightVision;

    public int bgRoot;
    public int bgHeader;
    public int bgCard;
    public int bgInner;
    public int border;
    public int textPrimary;
    public int textSecondary;
    public int textMuted;
    public int accentSky;
    public int accentAmber;
    public int accentEmerald;
    public int accentPurple;
    public int accentRose;
    public int accentPink;
    public int chipActiveBg;
    public int chipIdleBg;

    public SkyTheme(boolean nightVision) {
        this.nightVision = nightVision;
        if (nightVision) {
            bgRoot = 0xFF0A0202;
            bgHeader = 0xFF140404;
            bgCard = 0xFF1B0606;
            bgInner = 0xFF120303;
            border = 0x44EF4444;
            textPrimary = 0xFFFCA5A5;
            textSecondary = 0xFFDC2626;
            textMuted = 0xFF991B1B;
            accentSky = 0xFFEF4444;
            accentAmber = 0xFFF87171;
            accentEmerald = 0xFFEF4444;
            accentPurple = 0xFFDC2626;
            accentRose = 0xFFFCA5A5;
            accentPink = 0xFFF87171;
            chipActiveBg = 0x44EF4444;
            chipIdleBg = 0xFF1A0505;
        } else {
            bgRoot = 0xFF060A14;
            bgHeader = 0xFF080D1A;
            bgCard = 0xFF0F172A;
            bgInner = 0xFF090F1E;
            border = 0x2694A3B8;
            textPrimary = 0xFFF1F5F9;
            textSecondary = 0xFFCBD5E1;
            textMuted = 0xFF64748B;
            accentSky = 0xFF38BDF8;
            accentAmber = 0xFFFBBF24;
            accentEmerald = 0xFF34D399;
            accentPurple = 0xFFC084FC;
            accentRose = 0xFFFB7185;
            accentPink = 0xFFF472B6;
            chipActiveBg = 0x2E38BDF8;
            chipIdleBg = 0xFF0B1222;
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

    public GradientDrawable cardDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgCard);
        gd.setCornerRadius(dp(ctx, 16));
        gd.setStroke(dp(ctx, 1), border);
        return gd;
    }

    public GradientDrawable innerDrawable(Context ctx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgInner);
        gd.setCornerRadius(dp(ctx, 11));
        gd.setStroke(dp(ctx, 1), border);
        return gd;
    }

    public GradientDrawable pillDrawable(Context ctx, int fillColor, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, 999));
        gd.setStroke(dp(ctx, 1), strokeColor);
        return gd;
    }

    public GradientDrawable roundedRect(Context ctx, int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(dp(ctx, 1), strokeColor);
        }
        return gd;
    }

    public LinearLayout createCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardDrawable(ctx));
        int p = dp(ctx, 14);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(lp);
        return card;
    }

    public TextView titleText(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textPrimary);
        tv.setTextSize(15f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public TextView subtitleText(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(textMuted);
        tv.setTextSize(12f);
        return tv;
    }

    public View divider(Context ctx) {
        View v = new View(ctx);
        v.setBackgroundColor(border);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        lp.topMargin = dp(ctx, 8);
        lp.bottomMargin = dp(ctx, 8);
        v.setLayoutParams(lp);
        return v;
    }
}
