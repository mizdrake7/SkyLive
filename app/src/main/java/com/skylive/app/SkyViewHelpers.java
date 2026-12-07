package com.skylive.app;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.skylive.app.ui.SkyTheme;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * Shared UI factory helpers and PNG bitmap export utility for SkyLive.
 */
public final class SkyViewHelpers {

    private SkyViewHelpers() {}

    public static TextView badge(Context ctx, SkyTheme t, String text, int fg, int bg) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(10f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setBackground(t.pillDrawable(ctx, bg, (0x44 << 24) | (fg & 0x00FFFFFF)));
        int px = SkyTheme.dp(ctx, 8);
        int py = SkyTheme.dp(ctx, 2);
        tv.setPadding(px, py, px, py);
        return tv;
    }

    public static Button chipButton(Context ctx, SkyTheme t, String label, boolean active) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(11.5f);
        b.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        b.setTextColor(active ? t.accentSky : t.textSecondary);
        b.setBackground(t.roundedRect(ctx,
                active ? t.chipActiveBg : t.chipIdleBg,
                active ? t.accentSky : t.border, 10));
        int px = SkyTheme.dp(ctx, 11);
        int py = SkyTheme.dp(ctx, 6);
        b.setPadding(px, py, px, py);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        return b;
    }

    public static LinearLayout metricTile(Context ctx, SkyTheme t, String key, String value, String sub) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(t.innerDrawable(ctx));
        int p = SkyTheme.dp(ctx, 10);
        box.setPadding(p, p, p, p);

        TextView kTv = new TextView(ctx);
        kTv.setText(key.toUpperCase(Locale.US));
        kTv.setTextColor(t.textMuted);
        kTv.setTextSize(9.5f);
        box.addView(kTv);

        TextView vTv = new TextView(ctx);
        vTv.setText(value);
        vTv.setTextColor(t.textPrimary);
        vTv.setTextSize(15f);
        vTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        vTv.setPadding(0, SkyTheme.dp(ctx, 2), 0, 0);
        box.addView(vTv);

        if (sub != null && !sub.isEmpty()) {
            TextView sTv = new TextView(ctx);
            sTv.setText(sub);
            sTv.setTextColor(t.textMuted);
            sTv.setTextSize(10.5f);
            sTv.setPadding(0, SkyTheme.dp(ctx, 2), 0, 0);
            box.addView(sTv);
        }
        return box;
    }

    public static LinearLayout twoColRow(Context ctx, View left, View right, int bottomMarginDp) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = SkyTheme.dp(ctx, bottomMarginDp);
        row.setLayoutParams(rlp);

        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        left.setLayoutParams(llp);
        row.addView(left);

        if (right != null) {
            LinearLayout.LayoutParams rglp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            rglp.leftMargin = SkyTheme.dp(ctx, 8);
            right.setLayoutParams(rglp);
            row.addView(right);
        } else {
            View spacer = new View(ctx);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
            slp.leftMargin = SkyTheme.dp(ctx, 8);
            spacer.setLayoutParams(slp);
            row.addView(spacer);
        }
        return row;
    }

    public static LinearLayout horizontalRow(Context ctx, int gravity) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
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
