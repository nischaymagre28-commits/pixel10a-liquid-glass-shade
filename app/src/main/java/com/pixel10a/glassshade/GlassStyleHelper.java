package com.pixel10a.glassshade;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/**
 * Shared frosted liquid-glass surface drawables for Pearl Light and Obsidian Dark modes.
 */
public final class GlassStyleHelper {
    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable glassCard(Context c, boolean dark, float radiusDp, int opacityPct) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(c, radiusDp));
        int alpha = Math.max(40, Math.min(235, Math.round(opacityPct * 2.15f)));
        if (dark) {
            gd.setColors(new int[]{
                    Color.argb(Math.min(230, alpha + 8), 38, 44, 62),
                    Color.argb(Math.max(40, alpha - 14), 22, 26, 38)
            });
            gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            gd.setStroke(dp(c, 1f), 0x42FFFFFF);
        } else {
            gd.setColors(new int[]{
                    Color.argb(Math.min(242, alpha + 22), 255, 255, 255),
                    Color.argb(Math.max(60, alpha - 8), 232, 237, 246)
            });
            gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            gd.setStroke(dp(c, 1.1f), 0xCCFFFFFF);
        }
        return gd;
    }

    public static GradientDrawable glassPill(Context c, boolean dark, boolean accent) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(dp(c, 999));
        if (accent) {
            gd.setColors(new int[]{0xFF3A8DFF, 0xFF8B5CF6});
            gd.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            gd.setStroke(dp(c, 1f), 0x99FFFFFF);
        } else if (dark) {
            gd.setColor(0x552E354A);
            gd.setStroke(dp(c, 1f), 0x3AFFFFFF);
        } else {
            gd.setColor(0xB8FFFFFF);
            gd.setStroke(dp(c, 1f), 0xDDFFFFFF);
        }
        return gd;
    }

    public static GradientDrawable shadeBackdrop(boolean dark, int opacityPct) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        int baseA = Math.max(95, Math.min(242, Math.round(opacityPct * 2.42f)));
        if (dark) {
            gd.setColors(new int[]{
                    Color.argb(baseA, 15, 19, 30),
                    Color.argb(Math.max(85, baseA - 22), 22, 26, 40),
                    Color.argb(Math.max(65, baseA - 42), 14, 17, 26)
            });
        } else {
            // Soft pearlescent studio silver-white backdrop matching the user's photo!
            gd.setColors(new int[]{
                    Color.argb(baseA, 236, 240, 247),
                    Color.argb(Math.max(90, baseA - 14), 226, 231, 241),
                    Color.argb(Math.max(70, baseA - 36), 218, 224, 236)
            });
        }
        return gd;
    }

    public static GradientDrawable sliderTrackDrawable(Context c, boolean dark) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(c, 18));
        bg.setColor(dark ? 0x55424B64 : 0x66C7D1E2);
        bg.setStroke(dp(c, 1), dark ? 0x33FFFFFF : 0xAAFFFFFF);
        return bg;
    }

    public static LayerDrawable sliderThumb(Context c, int accentColor) {
        GradientDrawable outer = new GradientDrawable();
        outer.setShape(GradientDrawable.OVAL);
        outer.setSize(dp(c, 26), dp(c, 26));
        outer.setColor(0xFFFFFFFF);
        outer.setStroke(dp(c, 2), accentColor);
        return new LayerDrawable(new GradientDrawable[]{outer});
    }
}
