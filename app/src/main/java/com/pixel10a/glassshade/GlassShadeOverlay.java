package com.pixel10a.glassshade;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.PendingIntent;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.util.DisplayMetrics;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Full-screen liquid-glass Notification Panel & Control Center overlay.
 * Specifically proportioned for Google Pixel 10a (1080x2424, 6.3" 20:9, 120Hz, punch-hole cutout).
 */
public class GlassShadeOverlay {
    private final Context ctx;
    private final WindowManager wm;
    private final TileController tiles;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final boolean useAccessibilityType;

    private FrameLayout root;
    private LinearLayout panelContent;
    private ScrollView scrollView;
    private boolean isShowing = false;
    private boolean isAnimating = false;
    private int screenH;
    private int topInsetPx;

    // Header
    private TextView clockView, dateView, batteryView, themeBtn;
    // Hero 3x3 exact photo tiles
    private GlassBubbleView tCamera, tAirplane, tMusic, tWifi, tSettings, tBell, tMoon, tSun;
    private SplitPillView tPill;
    // Extra row glass tiles
    private LinearLayout extraRowContainer;
    private GlassBubbleView tBt, tCell, tHotspot, tRotate, tLoc, tShot, tBattery, tLock;
    // Sliders
    private SeekBar brightnessBar, volumeBar;
    private TextView brightnessLabel, volumeLabel;
    // Media Card
    private LinearLayout mediaCard;
    private ImageView mediaArt;
    private TextView mediaTitle, mediaArtist, mediaPlayBtn;
    // Notifications
    private LinearLayout notifList;
    private TextView notifCountBadge, clearAllBtn;

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            if (!isShowing) return;
            refreshHeaderAndStates();
            handler.postDelayed(this, 10000);
        }
    };

    public GlassShadeOverlay(Context context, boolean useAccessibilityType) {
        this.ctx = context;
        this.wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        this.tiles = new TileController(context);
        this.useAccessibilityType = useAccessibilityType;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        this.screenH = dm.heightPixels;
        this.topInsetPx = GlassStyleHelper.dp(context, 42);
    }

    public boolean isShowing() {
        return isShowing;
    }

    public void show() {
        if (isShowing || isAnimating) return;
        tiles.register();
        tiles.setOnStateChanged(() -> handler.post(this::refreshHeaderAndStates));
        GlassNotificationService.setListener(() -> handler.post(this::refreshNotificationsAndMedia));

        buildUi();

        int winType = useAccessibilityType
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;

        int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;

        if (Build.VERSION.SDK_INT >= 31 && Prefs.isBlurEnabled(ctx)) {
            flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
        }

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                winType,
                flags,
                PixelFormat.TRANSLUCENT
        );
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        if (Build.VERSION.SDK_INT >= 31 && Prefs.isBlurEnabled(ctx)) {
            lp.setBlurBehindRadius(74);
            lp.flags |= WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            lp.dimAmount = Prefs.isDark(ctx) ? 0.34f : 0.14f;
        }

        try {
            wm.addView(root, lp);
        } catch (Throwable t) {
            Toast.makeText(ctx, "Overlay permission needed to display shade", Toast.LENGTH_SHORT).show();
            return;
        }

        isShowing = true;
        refreshHeaderAndStates();
        refreshNotificationsAndMedia();

        // Smooth 120Hz glass slide-down entrance
        root.setAlpha(0f);
        panelContent.setTranslationY(-screenH * 0.18f);
        root.animate().alpha(1f).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
        panelContent.animate().translationY(0f).setDuration(300)
                .setInterpolator(new PathInterpolator(0.18f, 0.92f, 0.25f, 1.0f)).start();

        handler.postDelayed(clockTicker, 10000);
    }

    public void dismiss() {
        dismissThen(null);
    }

    public void dismissThen(Runnable after) {
        if (!isShowing || isAnimating) return;
        isAnimating = true;
        handler.removeCallbacks(clockTicker);
        tiles.unregister();
        GlassNotificationService.setListener(null);

        if (panelContent != null && root != null) {
            panelContent.animate().translationY(-screenH * 0.16f).setDuration(190)
                    .setInterpolator(new DecelerateInterpolator()).start();
            root.animate().alpha(0f).setDuration(190).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    removeViewSafe();
                    isShowing = false;
                    isAnimating = false;
                    if (after != null) handler.post(after);
                }
            }).start();
        } else {
            removeViewSafe();
            isShowing = false;
            isAnimating = false;
            if (after != null) handler.post(after);
        }
    }

    public void forceRemove() {
        handler.removeCallbacks(clockTicker);
        tiles.unregister();
        GlassNotificationService.setListener(null);
        removeViewSafe();
        isShowing = false;
        isAnimating = false;
    }

    private void removeViewSafe() {
        if (root != null) {
            try { wm.removeViewImmediate(root); } catch (Throwable ignored) {}
            root = null;
        }
    }

    private void buildUi() {
        boolean dark = Prefs.isDark(ctx);
        int opacity = Prefs.getOpacityPct(ctx);
        boolean showLabels = Prefs.showLabels(ctx);
        boolean showExtra = Prefs.showExtraRow(ctx);
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int widthPx = dm.widthPixels;
        // Responsive bubble size tailored for Pixel 10a 1080px width (422 ppi)
        int bubbleDia = Math.min(GlassStyleHelper.dp(ctx, 84), Math.round(widthPx * 0.215f));
        int pillW = Math.round(bubbleDia * 1.18f);
        int pillH = Math.round(bubbleDia * 0.70f);
        int smallDia = Math.min(GlassStyleHelper.dp(ctx, 64), Math.round(widthPx * 0.162f));

        root = new FrameLayout(ctx) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                    dismiss();
                    return true;
                }
                return super.dispatchKeyEvent(event);
            }
        };
        root.setBackground(GlassStyleHelper.shadeBackdrop(dark, opacity));
        root.setFocusableInTouchMode(true);
        root.requestFocus();

        // Adapt top padding dynamically to Google Pixel 10a's centered punch-hole DisplayCutout
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = GlassStyleHelper.dp(ctx, 36);
            DisplayCutout dc = insets.getDisplayCutout();
            if (dc != null && dc.getSafeInsetTop() > top) {
                top = dc.getSafeInsetTop() + GlassStyleHelper.dp(ctx, 6);
            }
            if (top != topInsetPx && panelContent != null) {
                topInsetPx = top;
                panelContent.setPadding(
                        panelContent.getPaddingLeft(), topInsetPx,
                        panelContent.getPaddingRight(), panelContent.getPaddingBottom());
            }
            return insets;
        });

        scrollView = new ScrollView(ctx);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_ALWAYS);

        panelContent = new LinearLayout(ctx);
        panelContent.setOrientation(LinearLayout.VERTICAL);
        panelContent.setClipChildren(false);
        panelContent.setClipToPadding(false);
        int sidePad = GlassStyleHelper.dp(ctx, 18);
        panelContent.setPadding(sidePad, topInsetPx, sidePad, GlassStyleHelper.dp(ctx, 36));

        // ─── 1. HEADER: Clock, Date, Battery Pill, Theme, Power, Settings ───
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout clockCol = new LinearLayout(ctx);
        clockCol.setOrientation(LinearLayout.VERTICAL);
        clockView = new TextView(ctx);
        clockView.setTextSize(30f);
        clockView.setTypeface(Typeface.create("sans-serif-light", Typeface.BOLD));
        clockView.setTextColor(dark ? 0xFFF4F7FF : 0xFF151C2B);
        dateView = new TextView(ctx);
        dateView.setTextSize(12.5f);
        dateView.setTextColor(dark ? 0xAA9FB0CC : 0xAA4D5A73);
        clockCol.addView(clockView);
        clockCol.addView(dateView);
        header.addView(clockCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        batteryView = makeHeaderPill(dark, "82%");
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.rightMargin = GlassStyleHelper.dp(ctx, 7);
        header.addView(batteryView, bp);

        themeBtn = makeHeaderPill(dark, dark ? "☀" : "☾");
        themeBtn.setOnClickListener(v -> {
            Prefs.setTheme(ctx, dark ? Prefs.THEME_PEARL : Prefs.THEME_OBSIDIAN);
            dismissThen(this::show);
        });
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.rightMargin = GlassStyleHelper.dp(ctx, 7);
        header.addView(themeBtn, tp);

        TextView powerBtn = makeHeaderPill(dark, "Power");
        powerBtn.setOnClickListener(v -> dismissThen(ShadeAccessibilityService::openPowerDialog));
        header.addView(powerBtn);

        panelContent.addView(header);

        // Subtitle badge
        TextView devTag = new TextView(ctx);
        devTag.setText("PIXEL 10a • LIQUID GLASS SHADE");
        devTag.setTextSize(9.5f);
        devTag.setLetterSpacing(0.14f);
        devTag.setTextColor(dark ? 0x77A6B5D4 : 0x7753617C);
        LinearLayout.LayoutParams dtp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dtp.topMargin = GlassStyleHelper.dp(ctx, 4);
        dtp.bottomMargin = GlassStyleHelper.dp(ctx, 12);
        panelContent.addView(devTag, dtp);

        // ─── 2. HERO 3x3 GLASS BUBBLE GRID (Exact match to user's attached photo!) ───
        LinearLayout heroCard = new LinearLayout(ctx);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setClipChildren(false);
        heroCard.setClipToPadding(false);
        heroCard.setBackground(GlassStyleHelper.glassCard(ctx, dark, 30, Math.min(92, opacity - 6)));
        int heroPad = GlassStyleHelper.dp(ctx, 14);
        heroCard.setPadding(heroPad, heroPad, heroPad, heroPad);

        tCamera   = new GlassBubbleView(ctx, R.drawable.ic_glass_camera,   "Camera",   0xFFEF5335, bubbleDia);
        tAirplane = new GlassBubbleView(ctx, R.drawable.ic_glass_airplane, "Airplane", 0xFF3976E8, bubbleDia);
        tMusic    = new GlassBubbleView(ctx, R.drawable.ic_glass_music,    "Music",    0xFFC944E0, bubbleDia);

        tWifi     = new GlassBubbleView(ctx, R.drawable.ic_glass_wifi,     "Wi-Fi",    0xFF19B5E8, bubbleDia);
        tPill     = new SplitPillView(ctx, pillW, pillH);
        tSettings = new GlassBubbleView(ctx, R.drawable.ic_glass_settings, "Settings", 0xFFD9B224, bubbleDia);

        tBell     = new GlassBubbleView(ctx, R.drawable.ic_glass_bell,     "Sound",    0xFFF4B41A, bubbleDia);
        tMoon     = new GlassBubbleView(ctx, R.drawable.ic_glass_moon,     "DND",      0xFF4B47B8, bubbleDia);
        tSun      = new GlassBubbleView(ctx, R.drawable.ic_glass_sun,      "Bright",   0xFFE95C2E, bubbleDia);

        GlassBubbleView[] heroBubbles = {tCamera, tAirplane, tMusic, tWifi, tSettings, tBell, tMoon, tSun};
        for (GlassBubbleView b : heroBubbles) {
            b.applyTheme(dark);
            b.setShowLabels(showLabels);
        }
        tPill.applyTheme(dark);
        tPill.setShowLabels(showLabels);

        String pLeft = Prefs.getPillLeftAction(ctx);
        String pRight = Prefs.getPillRightAction(ctx);
        tPill.setLabels(tiles.getPillActionShortLabel(pLeft), tiles.getPillActionShortLabel(pRight));

        // Wire real actions
        tCamera.setCallbacks(() -> dismissThen(tiles::openCamera), null);
        tAirplane.setCallbacks(() -> {
            if (tiles.hasSecureSettings()) tiles.toggleAirplane();
            else dismissThen(tiles::toggleAirplane);
        }, () -> dismissThen(tiles::toggleAirplane));
        tMusic.setCallbacks(() -> {
            tiles.toggleOrOpenMusic();
            handler.postDelayed(this::refreshNotificationsAndMedia, 250);
        }, () -> dismissThen(tiles::toggleOrOpenMusic));

        tWifi.setCallbacks(() -> dismissThen(tiles::openOrToggleWifi), () -> dismissThen(tiles::openOrToggleWifi));
        tPill.setCallbacks(
                () -> {
                    if (Prefs.PILL_FLASHLIGHT.equals(pLeft)) tiles.toggleTorch();
                    else if (Prefs.PILL_SCREENSHOT.equals(pLeft)) dismissThen(() -> tiles.runPillAction(pLeft));
                    else dismissThen(() -> tiles.runPillAction(pLeft));
                },
                () -> {
                    if (Prefs.PILL_FLASHLIGHT.equals(pRight)) tiles.toggleTorch();
                    else dismissThen(() -> tiles.runPillAction(pRight));
                },
                () -> dismissThen(tiles::openAppSettings)
        );
        tSettings.setCallbacks(() -> dismissThen(tiles::openSettings), () -> dismissThen(tiles::openAppSettings));

        tBell.setCallbacks(tiles::cycleRingerMode, () -> dismissThen(tiles::cycleRingerMode));
        tMoon.setCallbacks(tiles::toggleDnd, () -> dismissThen(() -> {
            try {
                android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS);
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Throwable ignored) {}
        }));
        tSun.setCallbacks(() -> {
            tiles.toggleAutoBrightness();
            if (brightnessBar != null) brightnessBar.setProgress(tiles.getBrightness());
        }, () -> dismissThen(() -> {
            try {
                android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS);
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Throwable ignored) {}
        }));

        heroCard.addView(makeGridRow(tCamera, tAirplane, tMusic, GlassStyleHelper.dp(ctx, 10)));
        heroCard.addView(makeGridRow(tWifi, tPill, tSettings, GlassStyleHelper.dp(ctx, 10)));
        heroCard.addView(makeGridRow(tBell, tMoon, tSun, 0));
        panelContent.addView(heroCard);

        // ─── 3. EXTRA MATCHING GLASS QUICK CONTROLS STRIP ───
        if (showExtra) {
            extraRowContainer = new LinearLayout(ctx);
            extraRowContainer.setOrientation(LinearLayout.VERTICAL);
            extraRowContainer.setClipChildren(false);
            extraRowContainer.setBackground(GlassStyleHelper.glassCard(ctx, dark, 24, Math.min(88, opacity - 10)));
            int ep = GlassStyleHelper.dp(ctx, 10);
            extraRowContainer.setPadding(ep, ep, ep, ep);
            LinearLayout.LayoutParams erp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            erp.topMargin = GlassStyleHelper.dp(ctx, 12);

            tBt      = new GlassBubbleView(ctx, R.drawable.ic_glass_bluetooth,  "Bluetooth", 0xFF3367E5, smallDia);
            tCell    = new GlassBubbleView(ctx, R.drawable.ic_glass_cellular,   "5G Data",   0xFF28A95E, smallDia);
            tHotspot = new GlassBubbleView(ctx, R.drawable.ic_glass_hotspot,    "Hotspot",   0xFF1BB3C2, smallDia);
            tRotate  = new GlassBubbleView(ctx, R.drawable.ic_glass_autorotate, "Rotate",    0xFF9161D9, smallDia);
            tLoc     = new GlassBubbleView(ctx, R.drawable.ic_glass_location,   "Location",  0xFFE65947, smallDia);
            tShot    = new GlassBubbleView(ctx, R.drawable.ic_glass_screenshot, "Shot",      0xFF439DE8, smallDia);
            tBattery = new GlassBubbleView(ctx, R.drawable.ic_glass_battery,    "Saver",     0xFF5FB832, smallDia);
            tLock    = new GlassBubbleView(ctx, R.drawable.ic_glass_lock,       "Lock",      0xFFE86485, smallDia);

            for (GlassBubbleView b : new GlassBubbleView[]{tBt, tCell, tHotspot, tRotate, tLoc, tShot, tBattery, tLock}) {
                b.applyTheme(dark);
                b.setShowLabels(showLabels);
            }

            tBt.setCallbacks(() -> dismissThen(tiles::openBluetooth), null);
            tCell.setCallbacks(() -> dismissThen(tiles::openCellularPanel), null);
            tHotspot.setCallbacks(() -> dismissThen(tiles::openHotspot), null);
            tRotate.setCallbacks(tiles::toggleAutoRotate, null);
            tLoc.setCallbacks(() -> {
                if (tiles.hasSecureSettings()) tiles.toggleLocation();
                else dismissThen(tiles::toggleLocation);
            }, null);
            tShot.setCallbacks(() -> dismissThen(ShadeAccessibilityService::requestScreenshotAfterDismiss), null);
            tBattery.setCallbacks(() -> {
                if (tiles.hasSecureSettings()) tiles.toggleBatterySaver();
                else dismissThen(tiles::toggleBatterySaver);
            }, null);
            tLock.setCallbacks(() -> dismissThen(ShadeAccessibilityService::lockScreen), null);

            extraRowContainer.addView(makeGridRow4(tBt, tCell, tHotspot, tRotate, GlassStyleHelper.dp(ctx, 8)));
            extraRowContainer.addView(makeGridRow4(tLoc, tShot, tBattery, tLock, 0));
            panelContent.addView(extraRowContainer, erp);
        }

        // ─── 4. BRIGHTNESS & VOLUME LIQUID-GLASS SLIDERS ───
        LinearLayout sliderCard = new LinearLayout(ctx);
        sliderCard.setOrientation(LinearLayout.VERTICAL);
        sliderCard.setBackground(GlassStyleHelper.glassCard(ctx, dark, 24, Math.min(92, opacity - 6)));
        int sp = GlassStyleHelper.dp(ctx, 14);
        sliderCard.setPadding(sp, GlassStyleHelper.dp(ctx, 12), sp, GlassStyleHelper.dp(ctx, 12));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = GlassStyleHelper.dp(ctx, 12);

        brightnessLabel = new TextView(ctx);
        brightnessLabel.setText("☀ Brightness");
        brightnessLabel.setTextSize(11.5f);
        brightnessLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        brightnessLabel.setTextColor(dark ? 0xFFE5EAF8 : 0xFF283246);
        sliderCard.addView(brightnessLabel);

        brightnessBar = makeStyledSeek(ctx, dark, 255, tiles.getBrightness(), 0xFFE95C2E);
        brightnessBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser) {
                    if (tiles.isWriteSettingsGranted()) {
                        tiles.setBrightness(prog);
                    }
                    brightnessLabel.setText("☀ Brightness  " + Math.round(prog * 100f / 255f) + "%");
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {
                if (!tiles.isWriteSettingsGranted()) {
                    Toast.makeText(ctx, "Grant Modify System Settings in app for live brightness", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        sliderCard.addView(brightnessBar);

        volumeLabel = new TextView(ctx);
        volumeLabel.setText("♪ Media Volume");
        volumeLabel.setTextSize(11.5f);
        volumeLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        volumeLabel.setTextColor(dark ? 0xFFE5EAF8 : 0xFF283246);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = GlassStyleHelper.dp(ctx, 8);
        sliderCard.addView(volumeLabel, vlp);

        int maxVol = Math.max(1, tiles.getMusicMaxVolume());
        volumeBar = makeStyledSeek(ctx, dark, maxVol, tiles.getMusicVolume(), 0xFFC944E0);
        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                if (fromUser) {
                    tiles.setMusicVolume(prog);
                    volumeLabel.setText("♪ Media Volume  " + Math.round(prog * 100f / maxVol) + "%");
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        sliderCard.addView(volumeBar);
        panelContent.addView(sliderCard, slp);

        // ─── 5. NOW PLAYING MEDIA CARD ───
        mediaCard = new LinearLayout(ctx);
        mediaCard.setOrientation(LinearLayout.HORIZONTAL);
        mediaCard.setGravity(Gravity.CENTER_VERTICAL);
        mediaCard.setBackground(GlassStyleHelper.glassCard(ctx, dark, 22, Math.min(92, opacity - 6)));
        mediaCard.setPadding(GlassStyleHelper.dp(ctx, 12), GlassStyleHelper.dp(ctx, 10),
                GlassStyleHelper.dp(ctx, 12), GlassStyleHelper.dp(ctx, 10));
        mediaCard.setVisibility(View.GONE);
        LinearLayout.LayoutParams mcp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mcp.topMargin = GlassStyleHelper.dp(ctx, 12);

        mediaArt = new ImageView(ctx);
        mediaArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mediaArt.setImageResource(R.drawable.ic_glass_music);
        int artSz = GlassStyleHelper.dp(ctx, 48);
        mediaCard.addView(mediaArt, new LinearLayout.LayoutParams(artSz, artSz));

        LinearLayout mediaMeta = new LinearLayout(ctx);
        mediaMeta.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mmp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mmp.leftMargin = GlassStyleHelper.dp(ctx, 10);
        mmp.rightMargin = GlassStyleHelper.dp(ctx, 6);
        mediaTitle = new TextView(ctx);
        mediaTitle.setTextSize(13.5f);
        mediaTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        mediaTitle.setTextColor(dark ? 0xFFF5F8FF : 0xFF1A2233);
        mediaTitle.setSingleLine(true);
        mediaTitle.setEllipsize(TextUtils.TruncateAt.END);
        mediaArtist = new TextView(ctx);
        mediaArtist.setTextSize(11.5f);
        mediaArtist.setTextColor(dark ? 0xAAAAB7CF : 0xAA56627A);
        mediaArtist.setSingleLine(true);
        mediaArtist.setEllipsize(TextUtils.TruncateAt.END);
        mediaMeta.addView(mediaTitle);
        mediaMeta.addView(mediaArtist);
        mediaCard.addView(mediaMeta, mmp);

        TextView prevBtn = makeHeaderPill(dark, "⏮");
        mediaPlayBtn = makeHeaderPill(dark, "▶");
        TextView nextBtn = makeHeaderPill(dark, "⏭");
        prevBtn.setOnClickListener(v -> controlMedia(-1));
        mediaPlayBtn.setOnClickListener(v -> controlMedia(0));
        nextBtn.setOnClickListener(v -> controlMedia(1));
        LinearLayout.LayoutParams bSp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bSp.leftMargin = GlassStyleHelper.dp(ctx, 4);
        mediaCard.addView(prevBtn);
        mediaCard.addView(mediaPlayBtn, bSp);
        mediaCard.addView(nextBtn, bSp);
        panelContent.addView(mediaCard, mcp);

        // ─── 6. LIVE NOTIFICATIONS STACK ───
        LinearLayout notifHeader = new LinearLayout(ctx);
        notifHeader.setOrientation(LinearLayout.HORIZONTAL);
        notifHeader.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nhp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nhp.topMargin = GlassStyleHelper.dp(ctx, 16);
        nhp.bottomMargin = GlassStyleHelper.dp(ctx, 8);

        TextView nhTitle = new TextView(ctx);
        nhTitle.setText("Notifications");
        nhTitle.setTextSize(14f);
        nhTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        nhTitle.setTextColor(dark ? 0xFFEEF3FF : 0xFF1F2738);
        notifHeader.addView(nhTitle);

        notifCountBadge = makeHeaderPill(dark, "0");
        LinearLayout.LayoutParams cbp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbp.leftMargin = GlassStyleHelper.dp(ctx, 8);
        notifHeader.addView(notifCountBadge, cbp);

        View spacer = new View(ctx);
        notifHeader.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        clearAllBtn = makeHeaderPill(dark, "Clear all");
        clearAllBtn.setOnClickListener(v -> {
            GlassNotificationService ns = GlassNotificationService.getInstance();
            if (ns != null) {
                ns.dismissAll();
                handler.postDelayed(this::refreshNotificationsAndMedia, 200);
            }
        });
        notifHeader.addView(clearAllBtn);
        panelContent.addView(notifHeader, nhp);

        notifList = new LinearLayout(ctx);
        notifList.setOrientation(LinearLayout.VERTICAL);
        panelContent.addView(notifList);

        // ─── 7. FOOTER ACTIONS: Stock Shade | Shade Settings | Close ───
        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fp.topMargin = GlassStyleHelper.dp(ctx, 14);

        TextView stockBtn = makeHeaderPill(dark, "Pixel Stock Shade");
        stockBtn.setOnClickListener(v -> dismissThen(ShadeAccessibilityService::openStockShade));
        TextView cfgBtn = makeHeaderPill(dark, "Customize");
        cfgBtn.setOnClickListener(v -> dismissThen(tiles::openAppSettings));
        TextView closeBtn = makeHeaderPill(dark, "Close ↑");
        closeBtn.setOnClickListener(v -> dismiss());

        LinearLayout.LayoutParams fGap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fGap.leftMargin = GlassStyleHelper.dp(ctx, 8);
        footer.addView(stockBtn);
        footer.addView(cfgBtn, fGap);
        footer.addView(closeBtn, fGap);
        panelContent.addView(footer, fp);

        // Subtle glass home/close handle bar
        View handle = new View(ctx);
        GradientDrawable hd = new GradientDrawable();
        hd.setCornerRadius(GlassStyleHelper.dp(ctx, 99));
        hd.setColor(dark ? 0x66FFFFFF : 0x66293347);
        handle.setBackground(hd);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                GlassStyleHelper.dp(ctx, 48), GlassStyleHelper.dp(ctx, 4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = GlassStyleHelper.dp(ctx, 16);
        handle.setOnClickListener(v -> dismiss());
        panelContent.addView(handle, hlp);

        // Tap dim empty space at bottom or swipe up aggressively to dismiss
        scrollView.addView(panelContent);
        root.addView(scrollView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Attach bottom swipe-up pill zone so closing always feels instant at 120Hz
        View swipeUpZone = new View(ctx);
        swipeUpZone.setOnTouchListener(new View.OnTouchListener() {
            float downY;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    downY = e.getRawY();
                    return true;
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    float dy = e.getRawY() - downY;
                    if (dy < 0) panelContent.setTranslationY(dy * 0.65f);
                    return true;
                } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                        || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    float dy = e.getRawY() - downY;
                    if (dy < -GlassStyleHelper.dp(ctx, 42)) {
                        dismiss();
                    } else {
                        panelContent.animate().translationY(0f).setDuration(180).start();
                        if (Math.abs(dy) < 12) dismiss();
                    }
                    return true;
                }
                return false;
            }
        });
        FrameLayout.LayoutParams szp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, GlassStyleHelper.dp(ctx, 40));
        szp.gravity = Gravity.BOTTOM;
        root.addView(swipeUpZone, szp);
    }

    private LinearLayout makeGridRow(View a, View b, View c, int bottomMarginPx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = bottomMarginPx;
        row.setLayoutParams(lp);
        row.addView(a, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private LinearLayout makeGridRow4(View a, View b, View c, View d, int bottomMarginPx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = bottomMarginPx;
        row.setLayoutParams(lp);
        for (View v : new View[]{a, b, c, d}) {
            row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private TextView makeHeaderPill(boolean dark, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setTextColor(dark ? 0xFFF2F6FF : 0xFF1F2738);
        tv.setBackground(GlassStyleHelper.glassPill(ctx, dark, false));
        tv.setPadding(GlassStyleHelper.dp(ctx, 11), GlassStyleHelper.dp(ctx, 5),
                GlassStyleHelper.dp(ctx, 11), GlassStyleHelper.dp(ctx, 5));
        return tv;
    }

    private SeekBar makeStyledSeek(Context ctx, boolean dark, int max, int cur, int accent) {
        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max);
        sb.setProgress(cur);
        sb.setPadding(GlassStyleHelper.dp(ctx, 8), GlassStyleHelper.dp(ctx, 10),
                GlassStyleHelper.dp(ctx, 8), GlassStyleHelper.dp(ctx, 10));
        sb.setProgressTintList(ColorStateList.valueOf(accent));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(dark ? 0x5556627E : 0x77B8C4DA));
        sb.setThumb(GlassStyleHelper.sliderThumb(ctx, accent));
        return sb;
    }

    private void controlMedia(int cmd) {
        GlassNotificationService ns = GlassNotificationService.getInstance();
        if (ns == null) return;
        GlassNotificationService.MediaInfo mi = ns.getActiveMedia(ctx);
        if (mi == null || mi.controller == null) return;
        try {
            if (cmd < 0) mi.controller.getTransportControls().skipToPrevious();
            else if (cmd > 0) mi.controller.getTransportControls().skipToNext();
            else if (mi.playing) mi.controller.getTransportControls().pause();
            else mi.controller.getTransportControls().play();
            handler.postDelayed(this::refreshNotificationsAndMedia, 260);
        } catch (Throwable ignored) {}
    }

    private void refreshHeaderAndStates() {
        if (!isShowing || clockView == null) return;
        Date now = new Date();
        clockView.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        dateView.setText(new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now));
        TileController.BatteryStatus bs = tiles.getBattery();
        batteryView.setText((bs.charging ? "⚡ " : "") + bs.pct + "%");

        tWifi.setActive(tiles.isWifiOn());
        tAirplane.setActive(tiles.isAirplaneOn());
        tBell.setActive(tiles.getRingerMode() != android.media.AudioManager.RINGER_MODE_NORMAL);
        tBell.setStateText(tiles.getRingerLabel());
        tMoon.setActive(tiles.isDndOn());
        tMoon.setStateText(tiles.isDndOn() ? "On" : "Off");
        tSun.setActive(tiles.isAutoBrightnessOn());
        tSun.setStateText(tiles.isAutoBrightnessOn() ? "Auto" : "Manual");

        String pLeft = Prefs.getPillLeftAction(ctx);
        String pRight = Prefs.getPillRightAction(ctx);
        tPill.setStates(tiles.isPillActionActive(pLeft), tiles.isPillActionActive(pRight));

        if (tBt != null) tBt.setActive(tiles.isBluetoothOn());
        if (tCell != null) tCell.setActive(tiles.isMobileDataActive());
        if (tRotate != null) tRotate.setActive(tiles.isAutoRotateOn());
        if (tLoc != null) tLoc.setActive(tiles.isLocationOn());
        if (tBattery != null) tBattery.setActive(tiles.isBatterySaverOn());

        if (brightnessBar != null) {
            int br = tiles.getBrightness();
            brightnessBar.setProgress(br);
            brightnessLabel.setText("☀ Brightness  " + Math.round(br * 100f / 255f) + "%");
        }
        if (volumeBar != null) {
            int vol = tiles.getMusicVolume();
            int max = Math.max(1, tiles.getMusicMaxVolume());
            volumeBar.setProgress(vol);
            volumeLabel.setText("♪ Media Volume  " + Math.round(vol * 100f / max) + "%");
        }
    }

    private void refreshNotificationsAndMedia() {
        if (!isShowing || notifList == null) return;
        boolean dark = Prefs.isDark(ctx);
        int opacity = Prefs.getOpacityPct(ctx);
        GlassNotificationService ns = GlassNotificationService.getInstance();

        // Media card
        if (ns != null) {
            GlassNotificationService.MediaInfo mi = ns.getActiveMedia(ctx);
            if (mi != null) {
                mediaCard.setVisibility(View.VISIBLE);
                mediaTitle.setText(mi.title);
                mediaArtist.setText(mi.artist);
                mediaPlayBtn.setText(mi.playing ? "⏸" : "▶");
                if (mi.art != null) mediaArt.setImageBitmap(mi.art);
                else mediaArt.setImageResource(R.drawable.ic_glass_music);
                if (tMusic != null) tMusic.setActive(mi.playing);
            } else {
                mediaCard.setVisibility(View.GONE);
                if (tMusic != null) tMusic.setActive(false);
            }
        } else {
            mediaCard.setVisibility(View.GONE);
        }

        // Notifications list
        notifList.removeAllViews();
        if (ns == null) {
            notifCountBadge.setText("!");
            clearAllBtn.setVisibility(View.GONE);
            notifList.addView(makeInfoCard(dark, opacity,
                    "Notification Access Enable Karein",
                    "Live notifications aur music controls yahan dikhne ke liye tap karke permission ON karein.",
                    () -> dismissThen(() -> {
                        try {
                            android.content.Intent i = new android.content.Intent(
                                    android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
                            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                            ctx.startActivity(i);
                        } catch (Throwable ignored) {}
                    })));
            return;
        }

        List<GlassNotificationService.NotifItem> items = ns.getNotificationsList(ctx);
        notifCountBadge.setText(String.valueOf(items.size()));
        clearAllBtn.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);

        if (items.isEmpty()) {
            notifList.addView(makeInfoCard(dark, opacity,
                    "All caught up ✨",
                    "Koi nayi notification nahi hai — Pixel 10a Glass Shade ready hai.",
                    null));
            return;
        }

        for (GlassNotificationService.NotifItem item : items) {
            notifList.addView(makeNotifCard(item, dark, opacity));
        }
    }

    private View makeInfoCard(boolean dark, int opacity, String title, String sub, Runnable tap) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(GlassStyleHelper.glassCard(ctx, dark, 22, Math.min(90, opacity - 8)));
        int p = GlassStyleHelper.dp(ctx, 16);
        card.setPadding(p, p, p, p);
        TextView tv1 = new TextView(ctx);
        tv1.setText(title);
        tv1.setTextSize(13.5f);
        tv1.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv1.setTextColor(dark ? 0xFFF2F6FF : 0xFF1A2233);
        TextView tv2 = new TextView(ctx);
        tv2.setText(sub);
        tv2.setTextSize(12f);
        tv2.setTextColor(dark ? 0xAAA9B7D0 : 0xAA536078);
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbp.topMargin = GlassStyleHelper.dp(ctx, 3);
        card.addView(tv1);
        card.addView(tv2, sbp);
        if (tap != null) card.setOnClickListener(v -> tap.run());
        return card;
    }

    private View makeNotifCard(GlassNotificationService.NotifItem item, boolean dark, int opacity) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(GlassStyleHelper.glassCard(ctx, dark, 22, Math.min(92, opacity - 4)));
        int padH = GlassStyleHelper.dp(ctx, 13);
        int padV = GlassStyleHelper.dp(ctx, 11);
        card.setPadding(padH, padV, padH, padV);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = GlassStyleHelper.dp(ctx, 8);
        card.setLayoutParams(lp);

        ImageView icon = new ImageView(ctx);
        int icSz = GlassStyleHelper.dp(ctx, 36);
        if (item.appIcon != null) icon.setImageDrawable(item.appIcon);
        else icon.setImageResource(R.drawable.ic_glass_bell);
        card.addView(icon, new LinearLayout.LayoutParams(icSz, icSz));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tcp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcp.leftMargin = GlassStyleHelper.dp(ctx, 11);

        String relTime = DateUtils.getRelativeTimeSpanString(
                item.postTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
        TextView appTv = new TextView(ctx);
        appTv.setText(item.appName + " • " + relTime);
        appTv.setTextSize(10.5f);
        appTv.setTextColor(dark ? 0x99A5B4D2 : 0x9955627A);
        appTv.setSingleLine(true);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(TextUtils.isEmpty(item.title) ? item.appName : item.title);
        titleTv.setTextSize(13.5f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titleTv.setTextColor(dark ? 0xFFF4F7FF : 0xFF171E2C);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);

        textCol.addView(appTv);
        textCol.addView(titleTv);

        if (!TextUtils.isEmpty(item.text)) {
            TextView bodyTv = new TextView(ctx);
            bodyTv.setText(item.text);
            bodyTv.setTextSize(12f);
            bodyTv.setMaxLines(2);
            bodyTv.setEllipsize(TextUtils.TruncateAt.END);
            bodyTv.setTextColor(dark ? 0xCCCDD7EA : 0xCC3E4A61);
            textCol.addView(bodyTv);
        }
        card.addView(textCol, tcp);

        // Tap opens notification; swipe left/right dismisses!
        card.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            boolean swiping;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        swiping = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > 22 && Math.abs(dx) > Math.abs(dy) * 1.4f) {
                            swiping = true;
                            v.getParent().requestDisallowInterceptTouchEvent(true);
                            v.setTranslationX(dx);
                            v.setAlpha(Math.max(0.25f, 1f - Math.abs(dx) / (v.getWidth() * 0.9f)));
                        }
                        return swiping;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        float fdx = e.getRawX() - downX;
                        if (swiping && item.clearable && Math.abs(fdx) > GlassStyleHelper.dp(ctx, 110)) {
                            v.animate().translationX(fdx > 0 ? v.getWidth() : -v.getWidth())
                                    .alpha(0f).setDuration(180).withEndAction(() -> {
                                        GlassNotificationService ns = GlassNotificationService.getInstance();
                                        if (ns != null) ns.dismissNotification(item.key);
                                    }).start();
                        } else if (swiping) {
                            v.animate().translationX(0f).alpha(1f).setDuration(180).start();
                        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                            PendingIntent pi = item.raw.getNotification().contentIntent;
                            if (pi != null) {
                                dismissThen(() -> {
                                    try { pi.send(); } catch (Throwable ignored) {}
                                });
                            }
                        }
                        return true;
                }
                return false;
            }
        });

        return card;
    }
}
