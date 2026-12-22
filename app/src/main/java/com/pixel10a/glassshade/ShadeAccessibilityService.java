package com.pixel10a.glassshade;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * Intercepts swipe-down from the top status bar edge on Google Pixel 10a and displays
 * the custom Liquid Glass Notification Panel instead of the stock shade swipe.
 */
public class ShadeAccessibilityService extends AccessibilityService {
    private static volatile ShadeAccessibilityService instance;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private WindowManager wm;
    private View edgeHandle;
    private GlassShadeOverlay overlay;

    public static boolean isRunning() {
        return instance != null;
    }

    public static void openOverlayNow() {
        ShadeAccessibilityService s = instance;
        if (s != null && s.overlay != null) {
            mainHandler.post(s.overlay::show);
        }
    }

    public static void refreshEdgeHandle() {
        ShadeAccessibilityService s = instance;
        if (s != null) {
            mainHandler.post(s::attachOrUpdateEdgeHandle);
        }
    }

    public static void requestScreenshotAfterDismiss() {
        ShadeAccessibilityService s = instance;
        if (s == null) return;
        mainHandler.postDelayed(() -> s.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT), 220);
    }

    public static void lockScreen() {
        ShadeAccessibilityService s = instance;
        if (s == null) return;
        s.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    public static void openPowerDialog() {
        ShadeAccessibilityService s = instance;
        if (s == null) return;
        s.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);
    }

    public static void openStockShade() {
        ShadeAccessibilityService s = instance;
        if (s == null) return;
        s.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = new GlassShadeOverlay(this, true);
        attachOrUpdateEdgeHandle();
    }

    private void attachOrUpdateEdgeHandle() {
        removeEdgeHandle();
        if (!Prefs.isShadeEnabled(this) || wm == null) return;

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int handleH = GlassStyleHelper.dp(this, Prefs.getTriggerHeightDp(this));
        String side = Prefs.getTriggerSide(this);

        int width = screenW;
        int gravity = Gravity.TOP | Gravity.START;
        if (Prefs.TRIGGER_RIGHT.equals(side)) {
            width = screenW / 2;
            gravity = Gravity.TOP | Gravity.END;
        } else if (Prefs.TRIGGER_LEFT.equals(side)) {
            width = screenW / 2;
            gravity = Gravity.TOP | Gravity.START;
        }

        edgeHandle = new View(this);
        edgeHandle.setBackgroundColor(Color.TRANSPARENT);
        edgeHandle.setOnTouchListener(new View.OnTouchListener() {
            float downY = 0;
            boolean triggered = false;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    downY = e.getRawY();
                    triggered = false;
                    return true;
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && !triggered) {
                    float dy = e.getRawY() - downY;
                    if (dy > GlassStyleHelper.dp(ShadeAccessibilityService.this, 18)) {
                        triggered = true;
                        if (overlay != null && !overlay.isShowing()) {
                            overlay.show();
                        }
                    }
                    return true;
                }
                return false;
            }
        });

        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                width,
                handleH,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT
        );
        lp.gravity = gravity;
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;

        try {
            wm.addView(edgeHandle, lp);
        } catch (Throwable ignored) {}
    }

    private void removeEdgeHandle() {
        if (edgeHandle != null && wm != null) {
            try { wm.removeViewImmediate(edgeHandle); } catch (Throwable ignored) {}
            edgeHandle = null;
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not spying on window content; service exists solely for top-edge trigger & global actions.
    }

    @Override
    public void onInterrupt() {}

    @Override
    public boolean onUnbind(Intent intent) {
        cleanup();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }

    private void cleanup() {
        removeEdgeHandle();
        if (overlay != null) {
            overlay.forceRemove();
            overlay = null;
        }
        if (instance == this) instance = null;
    }
}
