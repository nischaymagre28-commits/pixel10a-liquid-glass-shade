package com.pixel10a.glassshade;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Persistent preferences for Pixel 10a Glass Shade.
 * Tuned defaults match Google Pixel 10a (1080x2424, 6.3" 20:9 pOLED, 120Hz, Android 16).
 */
public final class Prefs {
    private static final String NAME = "pixel_glass_shade_prefs";

    public static final String THEME_PEARL = "pearl";
    public static final String THEME_OBSIDIAN = "obsidian";
    public static final String THEME_AUTO = "auto";

    public static final String TRIGGER_FULL = "full";
    public static final String TRIGGER_RIGHT = "right";
    public static final String TRIGGER_LEFT = "left";

    public static final String PILL_FLASHLIGHT = "flashlight";
    public static final String PILL_BLUETOOTH = "bluetooth";
    public static final String PILL_HOTSPOT = "hotspot";
    public static final String PILL_SCREENSHOT = "screenshot";
    public static final String PILL_WIFI = "wifi";
    public static final String PILL_CELLULAR = "cellular";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String getTheme(Context c) {
        return sp(c).getString("theme_mode", THEME_PEARL);
    }

    public static void setTheme(Context c, String v) {
        sp(c).edit().putString("theme_mode", v).apply();
    }

    public static boolean isDark(Context c) {
        String t = getTheme(c);
        if (THEME_OBSIDIAN.equals(t)) return true;
        if (THEME_PEARL.equals(t)) return false;
        int mode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean isShadeEnabled(Context c) {
        return sp(c).getBoolean("shade_enabled", true);
    }

    public static void setShadeEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("shade_enabled", v).apply();
    }

    public static boolean showLabels(Context c) {
        return sp(c).getBoolean("show_labels", true);
    }

    public static void setShowLabels(Context c, boolean v) {
        sp(c).edit().putBoolean("show_labels", v).apply();
    }

    public static boolean showExtraRow(Context c) {
        return sp(c).getBoolean("show_extra_row", true);
    }

    public static void setShowExtraRow(Context c, boolean v) {
        sp(c).edit().putBoolean("show_extra_row", v).apply();
    }

    public static boolean isBlurEnabled(Context c) {
        return sp(c).getBoolean("blur_enabled", true);
    }

    public static void setBlurEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("blur_enabled", v).apply();
    }

    public static boolean isHapticsEnabled(Context c) {
        return sp(c).getBoolean("haptics_enabled", true);
    }

    public static void setHapticsEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("haptics_enabled", v).apply();
    }

    public static int getOpacityPct(Context c) {
        return sp(c).getInt("opacity_pct", 80);
    }

    public static void setOpacityPct(Context c, int v) {
        sp(c).edit().putInt("opacity_pct", Math.max(35, Math.min(96, v))).apply();
    }

    public static int getTriggerHeightDp(Context c) {
        return sp(c).getInt("trigger_height_dp", 36);
    }

    public static void setTriggerHeightDp(Context c, int v) {
        sp(c).edit().putInt("trigger_height_dp", Math.max(20, Math.min(58, v))).apply();
    }

    public static String getTriggerSide(Context c) {
        return sp(c).getString("trigger_side", TRIGGER_FULL);
    }

    public static void setTriggerSide(Context c, String v) {
        sp(c).edit().putString("trigger_side", v).apply();
    }

    public static String getPillLeftAction(Context c) {
        return sp(c).getString("pill_left", PILL_FLASHLIGHT);
    }

    public static void setPillLeftAction(Context c, String v) {
        sp(c).edit().putString("pill_left", v).apply();
    }

    public static String getPillRightAction(Context c) {
        return sp(c).getString("pill_right", PILL_BLUETOOTH);
    }

    public static void setPillRightAction(Context c, String v) {
        sp(c).edit().putString("pill_right", v).apply();
    }
}
