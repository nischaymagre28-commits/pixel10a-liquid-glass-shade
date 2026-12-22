package com.pixel10a.glassshade;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Pixel 10a Liquid Glass Shade Studio — Setup, Live Preview & Customization.
 */
public class MainActivity extends Activity {
    private static final String ADB_CMD =
            "adb shell pm grant com.pixel10a.glassshade android.permission.WRITE_SECURE_SETTINGS";

    private TileController tiles;
    private GlassShadeOverlay appOverlay;
    private LinearLayout rootList;

    private TextView stAccess, stNotif, stOverlay, stWrite, stDnd, stAdb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tiles = new TileController(this);
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tiles != null) tiles.register();
        refreshPermissionBadges();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (tiles != null) tiles.unregister();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (appOverlay != null) appOverlay.forceRemove();
    }

    private void buildScreen() {
        boolean dark = Prefs.isDark(this);
        Window w = getWindow();
        if (w != null) {
            View dec = w.getDecorView();
            int flags = dec.getSystemUiVisibility();
            if (!dark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            dec.setSystemUiVisibility(flags);
        }

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
        if (dark) {
            bg.setColors(new int[]{0xFF0E1320, 0xFF171E30, 0xFF0E121D});
        } else {
            bg.setColors(new int[]{0xFFF4F6FB, 0xFFE8EDF5, 0xFFDFE6F2});
        }
        sv.setBackground(bg);

        rootList = new LinearLayout(this);
        rootList.setOrientation(LinearLayout.VERTICAL);
        rootList.setClipChildren(false);
        rootList.setClipToPadding(false);
        int padH = dp(18);
        rootList.setPadding(padH, dp(52), padH, dp(42));

        // ─── HERO TITLE ───
        TextView badge = new TextView(this);
        badge.setText("OPTIMIZED FOR " + Build.MODEL.toUpperCase() + " • PIXEL 10a • ANDROID " + Build.VERSION.RELEASE);
        badge.setTextSize(9.5f);
        badge.setLetterSpacing(0.11f);
        badge.setTextColor(dark ? 0xFF8FB4FF : 0xFF3B66C4);
        rootList.addView(badge);

        TextView title = new TextView(this);
        title.setText("Liquid Glass Shade");
        title.setTextSize(28f);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setTextColor(dark ? 0xFFF4F7FF : 0xFF151C2B);
        LinearLayout.LayoutParams tlp = wrapLp();
        tlp.topMargin = dp(4);
        rootList.addView(title, tlp);

        TextView subtitle = new TextView(this);
        subtitle.setText("Aapke photo jaisa exact 3D glass bubble notification panel & control center — bina root ke.");
        subtitle.setTextSize(13f);
        subtitle.setTextColor(dark ? 0xB8B5C2DA : 0xB84A5770);
        LinearLayout.LayoutParams slp = wrapLp();
        slp.topMargin = dp(4);
        slp.bottomMargin = dp(16);
        rootList.addView(subtitle, slp);

        // ─── LIVE 3x3 INTERACTIVE PREVIEW CARD ───
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int bubbleDia = Math.min(dp(74), Math.round(dm.widthPixels * 0.19f));
        int pillW = Math.round(bubbleDia * 1.18f);
        int pillH = Math.round(bubbleDia * 0.70f);

        LinearLayout previewCard = makeCard(dark, 28);
        previewCard.setClipChildren(false);
        previewCard.setClipToPadding(false);

        GlassBubbleView pCam  = new GlassBubbleView(this, R.drawable.ic_glass_camera,   "Camera",   0xFFEF5335, bubbleDia);
        GlassBubbleView pAir  = new GlassBubbleView(this, R.drawable.ic_glass_airplane, "Airplane", 0xFF3976E8, bubbleDia);
        GlassBubbleView pMus  = new GlassBubbleView(this, R.drawable.ic_glass_music,    "Music",    0xFFC944E0, bubbleDia);
        GlassBubbleView pWifi = new GlassBubbleView(this, R.drawable.ic_glass_wifi,     "Wi-Fi",    0xFF19B5E8, bubbleDia);
        SplitPillView   pPill = new SplitPillView(this, pillW, pillH);
        GlassBubbleView pSet  = new GlassBubbleView(this, R.drawable.ic_glass_settings, "Settings", 0xFFD9B224, bubbleDia);
        GlassBubbleView pBell = new GlassBubbleView(this, R.drawable.ic_glass_bell,     "Sound",    0xFFF4B41A, bubbleDia);
        GlassBubbleView pMoon = new GlassBubbleView(this, R.drawable.ic_glass_moon,     "DND",      0xFF4B47B8, bubbleDia);
        GlassBubbleView pSun  = new GlassBubbleView(this, R.drawable.ic_glass_sun,      "Bright",   0xFFE95C2E, bubbleDia);

        for (GlassBubbleView b : new GlassBubbleView[]{pCam, pAir, pMus, pWifi, pSet, pBell, pMoon, pSun}) {
            b.applyTheme(dark);
            b.setShowLabels(Prefs.showLabels(this));
        }
        pPill.applyTheme(dark);
        pPill.setShowLabels(Prefs.showLabels(this));
        pPill.setLabels(
                tiles.getPillActionShortLabel(Prefs.getPillLeftAction(this)),
                tiles.getPillActionShortLabel(Prefs.getPillRightAction(this)));
        pWifi.setActive(true);
        pPill.setStates(tiles.isTorchOn(), tiles.isBluetoothOn());

        pCam.setCallbacks(tiles::openCamera, null);
        pAir.setCallbacks(tiles::toggleAirplane, null);
        pMus.setCallbacks(tiles::toggleOrOpenMusic, null);
        pWifi.setCallbacks(tiles::openOrToggleWifi, null);
        pPill.setCallbacks(
                () -> { tiles.runPillAction(Prefs.getPillLeftAction(this)); pPill.setStates(tiles.isPillActionActive(Prefs.getPillLeftAction(this)), tiles.isPillActionActive(Prefs.getPillRightAction(this))); },
                () -> { tiles.runPillAction(Prefs.getPillRightAction(this)); pPill.setStates(tiles.isPillActionActive(Prefs.getPillLeftAction(this)), tiles.isPillActionActive(Prefs.getPillRightAction(this))); },
                null);
        pSet.setCallbacks(tiles::openSettings, null);
        pBell.setCallbacks(tiles::cycleRingerMode, null);
        pMoon.setCallbacks(tiles::toggleDnd, null);
        pSun.setCallbacks(tiles::toggleAutoBrightness, null);

        previewCard.addView(row3(pCam, pAir, pMus, dp(8)));
        previewCard.addView(row3(pWifi, pPill, pSet, dp(8)));
        previewCard.addView(row3(pBell, pMoon, pSun, dp(12)));

        TextView previewBtn = new TextView(this);
        previewBtn.setText("Open Full Notification Panel Now");
        previewBtn.setTextSize(14f);
        previewBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        previewBtn.setTextColor(0xFFFFFFFF);
        previewBtn.setGravity(Gravity.CENTER);
        previewBtn.setBackground(GlassStyleHelper.glassPill(this, dark, true));
        previewBtn.setPadding(dp(18), dp(13), dp(18), dp(13));
        previewBtn.setOnClickListener(v -> openPreviewNow());
        previewCard.addView(previewBtn, matchWrapLp());

        rootList.addView(previewCard, cardLp());

        // ─── STEP 1: PERMISSIONS CHECKLIST ───
        rootList.addView(sectionHeader(dark, "1. Permissions Setup (Zaroori)"));
        LinearLayout permCard = makeCard(dark, 24);

        stAccess  = addPermRow(permCard, dark, "Accessibility Service",
                "Top swipe-down se system panel ki jagah Glass Shade kholne ke liye",
                () -> startSafe(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        stOverlay = addPermRow(permCard, dark, "Display Over Other Apps",
                "In-app full panel preview aur smooth overlay reliability ke liye",
                () -> startSafe(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()))));
        stNotif   = addPermRow(permCard, dark, "Notification Access",
                "Real notifications aur live music player controls dikhane ke liye",
                () -> startSafe(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        stWrite   = addPermRow(permCard, dark, "Modify System Settings",
                "Live brightness slider aur auto-rotate instant toggle ke liye",
                () -> startSafe(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));
        stDnd     = addPermRow(permCard, dark, "Do Not Disturb Access",
                "Moon DND bubble aur Silent ringer mode toggle ke liye",
                () -> startSafe(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        stAdb     = addPermRow(permCard, dark, "ADB Bonus (Optional)",
                "Direct Airplane, Location & Battery Saver toggle (tap to copy command)",
                this::copyAdbCommand);

        rootList.addView(permCard, cardLp());

        // ─── STEP 2: CUSTOMIZATION ───
        rootList.addView(sectionHeader(dark, "2. Customize Look & Swipe"));
        LinearLayout cfgCard = makeCard(dark, 24);

        addSwitchRow(cfgCard, dark, "Enable Top-Edge Swipe", Prefs.isShadeEnabled(this), v -> {
            Prefs.setShadeEnabled(this, v);
            ShadeAccessibilityService.refreshEdgeHandle();
        });
        addSwitchRow(cfgCard, dark, "Show Icon Labels", Prefs.showLabels(this), v -> {
            Prefs.setShowLabels(this, v);
            rebuild();
        });
        addSwitchRow(cfgCard, dark, "Show Extra Row (5G, BT, Lock...)", Prefs.showExtraRow(this), v -> {
            Prefs.setShowExtraRow(this, v);
        });
        addSwitchRow(cfgCard, dark, "Live Background Blur (Tensor G4)", Prefs.isBlurEnabled(this), v -> {
            Prefs.setBlurEnabled(this, v);
        });
        addSwitchRow(cfgCard, dark, "Tactile Haptics", Prefs.isHapticsEnabled(this), v -> {
            Prefs.setHapticsEnabled(this, v);
        });

        // Theme chips
        addLabel(cfgCard, dark, "Theme Style");
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.addView(makeChoiceChip(dark, "Pearl (Photo)", Prefs.THEME_PEARL.equals(Prefs.getTheme(this)),
                () -> { Prefs.setTheme(this, Prefs.THEME_PEARL); rebuild(); }), chipLp(0));
        themeRow.addView(makeChoiceChip(dark, "Obsidian", Prefs.THEME_OBSIDIAN.equals(Prefs.getTheme(this)),
                () -> { Prefs.setTheme(this, Prefs.THEME_OBSIDIAN); rebuild(); }), chipLp(dp(6)));
        themeRow.addView(makeChoiceChip(dark, "Auto", Prefs.THEME_AUTO.equals(Prefs.getTheme(this)),
                () -> { Prefs.setTheme(this, Prefs.THEME_AUTO); rebuild(); }), chipLp(dp(6)));
        cfgCard.addView(themeRow, matchWrapMarginTop(dp(6)));

        // Trigger zone chips
        addLabel(cfgCard, dark, "Swipe-Down Trigger Zone (Top Status Bar)");
        LinearLayout trigRow = new LinearLayout(this);
        trigRow.setOrientation(LinearLayout.HORIZONTAL);
        trigRow.addView(makeChoiceChip(dark, "Full Top", Prefs.TRIGGER_FULL.equals(Prefs.getTriggerSide(this)),
                () -> { Prefs.setTriggerSide(this, Prefs.TRIGGER_FULL); ShadeAccessibilityService.refreshEdgeHandle(); rebuild(); }), chipLp(0));
        trigRow.addView(makeChoiceChip(dark, "Right Half", Prefs.TRIGGER_RIGHT.equals(Prefs.getTriggerSide(this)),
                () -> { Prefs.setTriggerSide(this, Prefs.TRIGGER_RIGHT); ShadeAccessibilityService.refreshEdgeHandle(); rebuild(); }), chipLp(dp(6)));
        trigRow.addView(makeChoiceChip(dark, "Left Half", Prefs.TRIGGER_LEFT.equals(Prefs.getTriggerSide(this)),
                () -> { Prefs.setTriggerSide(this, Prefs.TRIGGER_LEFT); ShadeAccessibilityService.refreshEdgeHandle(); rebuild(); }), chipLp(dp(6)));
        cfgCard.addView(trigRow, matchWrapMarginTop(dp(6)));

        // Pill customizer
        addLabel(cfgCard, dark, "Center Pink | Blue Pill Actions (Tap to cycle)");
        LinearLayout pillCfgRow = new LinearLayout(this);
        pillCfgRow.setOrientation(LinearLayout.HORIZONTAL);
        pillCfgRow.addView(makeChoiceChip(dark, "Pink: " + tiles.getPillActionShortLabel(Prefs.getPillLeftAction(this)),
                false, () -> { Prefs.setPillLeftAction(this, nextPillAction(Prefs.getPillLeftAction(this))); rebuild(); }), chipLp(0));
        pillCfgRow.addView(makeChoiceChip(dark, "Blue: " + tiles.getPillActionShortLabel(Prefs.getPillRightAction(this)),
                false, () -> { Prefs.setPillRightAction(this, nextPillAction(Prefs.getPillRightAction(this))); rebuild(); }), chipLp(dp(6)));
        cfgCard.addView(pillCfgRow, matchWrapMarginTop(dp(6)));

        // Glass opacity slider
        final TextView opLbl = addLabel(cfgCard, dark, "Glass Frost Opacity: " + Prefs.getOpacityPct(this) + "%");
        SeekBar opBar = new SeekBar(this);
        opBar.setMax(61);
        opBar.setProgress(Prefs.getOpacityPct(this) - 35);
        opBar.setProgressTintList(ColorStateList.valueOf(0xFF3A8DFF));
        opBar.setThumb(GlassStyleHelper.sliderThumb(this, 0xFF3A8DFF));
        opBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                if (u) { Prefs.setOpacityPct(MainActivity.this, p + 35); opLbl.setText("Glass Frost Opacity: " + (p + 35) + "%"); }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        cfgCard.addView(opBar, matchWrapLp());

        // Trigger height slider
        final TextView thLbl = addLabel(cfgCard, dark, "Swipe Edge Height: " + Prefs.getTriggerHeightDp(this) + " dp");
        SeekBar thBar = new SeekBar(this);
        thBar.setMax(38);
        thBar.setProgress(Prefs.getTriggerHeightDp(this) - 20);
        thBar.setProgressTintList(ColorStateList.valueOf(0xFFC944E0));
        thBar.setThumb(GlassStyleHelper.sliderThumb(this, 0xFFC944E0));
        thBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                if (u) {
                    Prefs.setTriggerHeightDp(MainActivity.this, p + 20);
                    thLbl.setText("Swipe Edge Height: " + (p + 20) + " dp");
                    ShadeAccessibilityService.refreshEdgeHandle();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        cfgCard.addView(thBar, matchWrapLp());

        rootList.addView(cfgCard, cardLp());

        // ─── HONEST SYSTEM NOTE CARD ───
        LinearLayout noteCard = makeCard(dark, 22);
        TextView nh = new TextView(this);
        nh.setText("Important Note (Pixel 10a Stock SystemUI)");
        nh.setTextSize(13f);
        nh.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        nh.setTextColor(dark ? 0xFFF3F7FF : 0xFF1A2233);
        TextView nb = new TextView(this);
        nb.setText("Google Pixel ka original SystemUI.apk Google ki private key se signed hota hai, isliye bina root / bootloader unlock kiye usko mod karke install karna Android security allow nahi karti.\n\nYeh app bina root ke Accessibility + Overlay se top status bar swipe-down par aapka Liquid Glass Panel kholta hai. Tip: 'Right Half' mode choose karke left side par stock Pixel shade bhi rakh sakte ho, ya footer me 'Pixel Stock Shade' tap karo!");
        nb.setTextSize(12f);
        nb.setLineSpacing(dp(2), 1.0f);
        nb.setTextColor(dark ? 0xB8A9B7D0 : 0xB84A5770);
        LinearLayout.LayoutParams nbp = wrapLp();
        nbp.topMargin = dp(6);
        noteCard.addView(nh);
        noteCard.addView(nb, nbp);
        rootList.addView(noteCard, cardLp());

        sv.addView(rootList);
        setContentView(sv);
        refreshPermissionBadges();
    }

    private void rebuild() {
        buildScreen();
    }

    private void openPreviewNow() {
        if (ShadeAccessibilityService.isRunning()) {
            ShadeAccessibilityService.openOverlayNow();
            return;
        }
        if (Settings.canDrawOverlays(this)) {
            if (appOverlay == null) appOverlay = new GlassShadeOverlay(this, false);
            appOverlay.show();
        } else {
            Toast.makeText(this, "Pehle 'Display Over Other Apps' ya 'Accessibility Service' enable karein", Toast.LENGTH_LONG).show();
            startSafe(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    private void copyAdbCommand() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("ADB Command", ADB_CMD));
            Toast.makeText(this, "ADB command copied! Run from PC or Shizuku.", Toast.LENGTH_LONG).show();
        }
    }

    private String nextPillAction(String cur) {
        String[] opts = {
                Prefs.PILL_FLASHLIGHT, Prefs.PILL_BLUETOOTH, Prefs.PILL_WIFI,
                Prefs.PILL_CELLULAR, Prefs.PILL_HOTSPOT, Prefs.PILL_SCREENSHOT
        };
        for (int i = 0; i < opts.length; i++) {
            if (opts[i].equals(cur)) return opts[(i + 1) % opts.length];
        }
        return opts[0];
    }

    private void refreshPermissionBadges() {
        setBadge(stAccess, isAccessibilityEnabled());
        setBadge(stOverlay, Settings.canDrawOverlays(this));
        setBadge(stNotif, isNotificationListenerEnabled());
        setBadge(stWrite, tiles.isWriteSettingsGranted());
        setBadge(stDnd, tiles.isDndGranted());
        if (stAdb != null) {
            boolean ok = tiles.hasSecureSettings();
            stAdb.setText(ok ? "ON ✓" : "Copy");
            stAdb.setTextColor(ok ? 0xFF159B56 : 0xFF3976E8);
        }
    }

    private void setBadge(TextView tv, boolean ok) {
        if (tv == null) return;
        tv.setText(ok ? "ON ✓" : "Enable");
        tv.setTextColor(ok ? 0xFF159B56 : 0xFFE95C2E);
    }

    private boolean isAccessibilityEnabled() {
        if (ShadeAccessibilityService.isRunning()) return true;
        try {
            String flat = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (TextUtils.isEmpty(flat)) return false;
            ComponentName cn = new ComponentName(this, ShadeAccessibilityService.class);
            return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isNotificationListenerEnabled() {
        if (GlassNotificationService.isConnected()) return true;
        try {
            String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            if (TextUtils.isEmpty(flat)) return false;
            return flat.contains(getPackageName());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void startSafe(Intent i) {
        try { startActivity(i); } catch (Throwable t) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Throwable ignored) {}
        }
    }

    private LinearLayout makeCard(boolean dark, float radiusDp) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(GlassStyleHelper.glassCard(this, dark, radiusDp, 86));
        int p = dp(15);
        ll.setPadding(p, p, p, p);
        return ll;
    }

    private TextView sectionHeader(boolean dark, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setTextColor(dark ? 0xFFEEF3FF : 0xFF1F2738);
        LinearLayout.LayoutParams lp = wrapLp();
        lp.topMargin = dp(16);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView addPermRow(LinearLayout parent, boolean dark, String title, String sub, Runnable tap) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13.5f);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setTextColor(dark ? 0xFFF2F6FF : 0xFF1B2334);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(11f);
        s.setTextColor(dark ? 0xAAA6B4CE : 0xAA56637B);
        col.addView(t);
        col.addView(s);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        badge.setTextSize(11.5f);
        badge.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        badge.setBackground(GlassStyleHelper.glassPill(this, dark, false));
        badge.setPadding(dp(11), dp(5), dp(11), dp(5));
        LinearLayout.LayoutParams blp = wrapLp();
        blp.leftMargin = dp(8);
        row.addView(badge, blp);

        row.setOnClickListener(v -> tap.run());
        parent.addView(row);
        return badge;
    }

    private void addSwitchRow(LinearLayout parent, boolean dark, String label, boolean initial,
                              java.util.function.Consumer<Boolean> onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setTextColor(dark ? 0xFFEEF3FF : 0xFF1D2536);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((b, c) -> onChange.accept(c));
        row.addView(sw);
        parent.addView(row);
    }

    private TextView addLabel(LinearLayout parent, boolean dark, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(11.5f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setTextColor(dark ? 0xCCB5C2DC : 0xCC485670);
        LinearLayout.LayoutParams lp = wrapLp();
        lp.topMargin = dp(12);
        parent.addView(tv, lp);
        return tv;
    }

    private TextView makeChoiceChip(boolean dark, String text, boolean selected, Runnable tap) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(11.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.create("sans-serif-medium", selected ? Typeface.BOLD : Typeface.NORMAL));
        tv.setTextColor(selected ? 0xFFFFFFFF : (dark ? 0xFFE5ECFA : 0xFF283246));
        tv.setBackground(GlassStyleHelper.glassPill(this, dark, selected));
        tv.setPadding(dp(8), dp(8), dp(8), dp(8));
        tv.setOnClickListener(v -> tap.run());
        return tv;
    }

    private LinearLayout row3(View a, View b, View c, int bm) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER);
        r.setClipChildren(false);
        r.setClipToPadding(false);
        LinearLayout.LayoutParams lp = matchWrapLp();
        lp.bottomMargin = bm;
        r.setLayoutParams(lp);
        r.addView(a, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return r;
    }

    private LinearLayout.LayoutParams chipLp(int leftMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = leftMargin;
        return lp;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = matchWrapLp();
        lp.bottomMargin = dp(4);
        return lp;
    }

    private LinearLayout.LayoutParams matchWrapLp() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams matchWrapMarginTop(int top) {
        LinearLayout.LayoutParams lp = matchWrapLp();
        lp.topMargin = top;
        return lp;
    }

    private LinearLayout.LayoutParams wrapLp() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(float v) {
        return GlassStyleHelper.dp(this, v);
    }
}
