package com.pixel10a.glassshade;

import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.Toast;

/**
 * Hardware & system control actions for Google Pixel 10a (Android 16).
 * Uses direct APIs where Android allows, WRITE_SECURE_SETTINGS when user grants it via ADB,
 * and clean Settings panels / fallbacks otherwise.
 */
public class TileController {
    private final Context ctx;
    private final CameraManager cameraManager;
    private String torchCameraId;
    private boolean torchOn = false;
    private Runnable onStateChanged;

    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (torchCameraId == null || torchCameraId.equals(cameraId)) {
                torchOn = enabled;
                if (onStateChanged != null) onStateChanged.run();
            }
        }
    };

    public TileController(Context context) {
        this.ctx = context.getApplicationContext();
        this.cameraManager = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        findTorchCamera();
    }

    public void setOnStateChanged(Runnable r) {
        this.onStateChanged = r;
    }

    public void register() {
        try {
            if (cameraManager != null) {
                cameraManager.registerTorchCallback(torchCallback, null);
            }
        } catch (Throwable ignored) {}
    }

    public void unregister() {
        try {
            if (cameraManager != null) {
                cameraManager.unregisterTorchCallback(torchCallback);
            }
        } catch (Throwable ignored) {}
    }

    private void findTorchCamera() {
        try {
            if (cameraManager == null) return;
            for (String id : cameraManager.getCameraIdList()) {
                CameraCharacteristics cc = cameraManager.getCameraCharacteristics(id);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer lens = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && lens != null && lens == CameraCharacteristics.LENS_FACING_BACK) {
                    torchCameraId = id;
                    return;
                }
            }
        } catch (Throwable ignored) {}
    }

    public boolean hasSecureSettings() {
        return ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isWriteSettingsGranted() {
        return Settings.System.canWrite(ctx);
    }

    public boolean isDndGranted() {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    public boolean isTorchOn() {
        return torchOn;
    }

    public void toggleTorch() {
        try {
            if (cameraManager == null || torchCameraId == null) {
                findTorchCamera();
            }
            if (cameraManager != null && torchCameraId != null) {
                cameraManager.setTorchMode(torchCameraId, !torchOn);
                torchOn = !torchOn;
                if (onStateChanged != null) onStateChanged.run();
                return;
            }
        } catch (Throwable t) {
            toast("Flashlight unavailable");
        }
    }

    public boolean isWifiOn() {
        try {
            WifiManager wm = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void openOrToggleWifi() {
        // Android 10+ (Pixel 10a Android 16) blocks background setWifiEnabled; show sleek Connectivity Panel
        Intent i = new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY);
        launch(i, new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    public boolean isMobileDataActive() {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void openCellularPanel() {
        Intent i = new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY);
        launch(i, new Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS));
    }

    public boolean isAirplaneOn() {
        try {
            return Settings.Global.getInt(ctx.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void toggleAirplane() {
        if (hasSecureSettings()) {
            try {
                boolean next = !isAirplaneOn();
                Settings.Global.putInt(ctx.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, next ? 1 : 0);
                Intent b = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
                b.putExtra("state", next);
                ctx.sendBroadcast(b);
                toast(next ? "Airplane Mode ON" : "Airplane Mode OFF");
                if (onStateChanged != null) onStateChanged.run();
                return;
            } catch (Throwable ignored) {}
        }
        launch(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), new Intent(Settings.ACTION_WIRELESS_SETTINGS));
    }

    public boolean isBluetoothOn() {
        try {
            BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
            return ba != null && ba.isEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void openBluetooth() {
        launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
    }

    public void openHotspot() {
        Intent tether = new Intent();
        tether.setComponent(new ComponentName("com.android.settings", "com.android.settings.TetherSettings"));
        launch(tether, new Intent(Settings.ACTION_WIRELESS_SETTINGS));
    }

    public boolean isAutoRotateOn() {
        try {
            return Settings.System.getInt(ctx.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void toggleAutoRotate() {
        if (isWriteSettingsGranted()) {
            boolean next = !isAutoRotateOn();
            Settings.System.putInt(ctx.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, next ? 1 : 0);
            toast(next ? "Auto-rotate ON" : "Rotation Locked");
            if (onStateChanged != null) onStateChanged.run();
        } else {
            launch(new Intent(Settings.ACTION_DISPLAY_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
            toast("Allow Modify System Settings for instant toggle");
        }
    }

    public boolean isLocationOn() {
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            return lm != null && lm.isLocationEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void toggleLocation() {
        if (hasSecureSettings()) {
            try {
                boolean next = !isLocationOn();
                Settings.Secure.putInt(ctx.getContentResolver(), Settings.Secure.LOCATION_MODE,
                        next ? Settings.Secure.LOCATION_MODE_HIGH_ACCURACY : Settings.Secure.LOCATION_MODE_OFF);
                toast(next ? "Location ON" : "Location OFF");
                if (onStateChanged != null) onStateChanged.run();
                return;
            } catch (Throwable ignored) {}
        }
        launch(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
    }

    public boolean isBatterySaverOn() {
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isPowerSaveMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void toggleBatterySaver() {
        if (hasSecureSettings()) {
            try {
                boolean next = !isBatterySaverOn();
                Settings.Global.putInt(ctx.getContentResolver(), "low_power", next ? 1 : 0);
                toast(next ? "Battery Saver ON" : "Battery Saver OFF");
                if (onStateChanged != null) onStateChanged.run();
                return;
            } catch (Throwable ignored) {}
        }
        launch(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
    }

    public int getRingerMode() {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? AudioManager.RINGER_MODE_NORMAL : am.getRingerMode();
    }

    public String getRingerLabel() {
        switch (getRingerMode()) {
            case AudioManager.RINGER_MODE_VIBRATE: return "Vibrate";
            case AudioManager.RINGER_MODE_SILENT: return "Silent";
            default: return "Ring";
        }
    }

    public void cycleRingerMode() {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        int cur = am.getRingerMode();
        try {
            if (cur == AudioManager.RINGER_MODE_NORMAL) {
                am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);
                toast("Vibrate");
            } else if (cur == AudioManager.RINGER_MODE_VIBRATE) {
                if (isDndGranted()) {
                    am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
                    toast("Silent");
                } else {
                    am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                    launch(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
                    toast("Enable DND Access for Silent mode");
                }
            } else {
                am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                toast("Ring ON");
            }
        } catch (Throwable t) {
            launch(new Intent(Settings.ACTION_SOUND_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
        }
        if (onStateChanged != null) onStateChanged.run();
    }

    public boolean isDndOn() {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return false;
        int f = nm.getCurrentInterruptionFilter();
        return f != NotificationManager.INTERRUPTION_FILTER_ALL
                && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
    }

    public void toggleDnd() {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.isNotificationPolicyAccessGranted()) {
            boolean next = !isDndOn();
            nm.setInterruptionFilter(next
                    ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    : NotificationManager.INTERRUPTION_FILTER_ALL);
            toast(next ? "Do Not Disturb ON" : "Do Not Disturb OFF");
            if (onStateChanged != null) onStateChanged.run();
        } else {
            launch(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
            toast("Grant Do Not Disturb access first");
        }
    }

    public boolean isAutoBrightnessOn() {
        try {
            return Settings.System.getInt(ctx.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void toggleAutoBrightness() {
        if (isWriteSettingsGranted()) {
            boolean next = !isAutoBrightnessOn();
            Settings.System.putInt(ctx.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    next ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                         : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            toast(next ? "Auto Brightness ON" : "Manual Brightness");
            if (onStateChanged != null) onStateChanged.run();
        } else {
            launch(new Intent(Settings.ACTION_DISPLAY_SETTINGS), new Intent(Settings.ACTION_SETTINGS));
            toast("Allow Modify System Settings for brightness");
        }
    }

    public int getBrightness() {
        try {
            return Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 140);
        } catch (Throwable ignored) {
            return 140;
        }
    }

    public void setBrightness(int value) {
        if (!isWriteSettingsGranted()) return;
        try {
            int clamped = Math.max(8, Math.min(255, value));
            Settings.System.putInt(ctx.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(ctx.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, clamped);
        } catch (Throwable ignored) {}
    }

    public int getMusicVolume() {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? 8 : am.getStreamVolume(AudioManager.STREAM_MUSIC);
    }

    public int getMusicMaxVolume() {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        return am == null ? 15 : am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
    }

    public void setMusicVolume(int v) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        try {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
        } catch (Throwable ignored) {}
    }

    public void openCamera() {
        launch(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
               new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE));
    }

    public void toggleOrOpenMusic() {
        GlassNotificationService ns = GlassNotificationService.getInstance();
        if (ns != null) {
            GlassNotificationService.MediaInfo mi = ns.getActiveMedia(ctx);
            if (mi != null && mi.controller != null) {
                if (mi.playing) mi.controller.getTransportControls().pause();
                else mi.controller.getTransportControls().play();
                if (onStateChanged != null) onStateChanged.run();
                return;
            }
        }
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am != null && am.isMusicActive()) {
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE));
                return;
            }
        } catch (Throwable ignored) {}
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_APP_MUSIC);
        launch(i, new Intent(Settings.ACTION_SOUND_SETTINGS));
    }

    public void openSettings() {
        launch(new Intent(Settings.ACTION_SETTINGS), null);
    }

    public void openAppSettings() {
        Intent i = new Intent(ctx, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try { ctx.startActivity(i); } catch (Throwable ignored) {}
    }

    public void runPillAction(String action) {
        switch (action) {
            case Prefs.PILL_FLASHLIGHT: toggleTorch(); break;
            case Prefs.PILL_BLUETOOTH: openBluetooth(); break;
            case Prefs.PILL_HOTSPOT: openHotspot(); break;
            case Prefs.PILL_WIFI: openOrToggleWifi(); break;
            case Prefs.PILL_CELLULAR: openCellularPanel(); break;
            case Prefs.PILL_SCREENSHOT:
                ShadeAccessibilityService.requestScreenshotAfterDismiss();
                break;
            default: toggleTorch(); break;
        }
    }

    public boolean isPillActionActive(String action) {
        switch (action) {
            case Prefs.PILL_FLASHLIGHT: return isTorchOn();
            case Prefs.PILL_BLUETOOTH: return isBluetoothOn();
            case Prefs.PILL_WIFI: return isWifiOn();
            case Prefs.PILL_CELLULAR: return isMobileDataActive();
            default: return false;
        }
    }

    public String getPillActionShortLabel(String action) {
        switch (action) {
            case Prefs.PILL_FLASHLIGHT: return "Torch";
            case Prefs.PILL_BLUETOOTH: return "BT";
            case Prefs.PILL_HOTSPOT: return "Hotspot";
            case Prefs.PILL_WIFI: return "Wi-Fi";
            case Prefs.PILL_CELLULAR: return "5G";
            case Prefs.PILL_SCREENSHOT: return "Shot";
            default: return "Torch";
        }
    }

    public BatteryStatus getBattery() {
        Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return new BatteryStatus(82, false);
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int pct = scale > 0 ? Math.round((level * 100f) / scale) : 0;
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        return new BatteryStatus(pct, charging);
    }

    public static class BatteryStatus {
        public final int pct;
        public final boolean charging;
        BatteryStatus(int pct, boolean charging) {
            this.pct = pct;
            this.charging = charging;
        }
    }

    private void launch(Intent primary, Intent fallback) {
        try {
            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(primary);
        } catch (Throwable t) {
            if (fallback != null) {
                try {
                    fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(fallback);
                } catch (Throwable ignored) {}
            }
        }
    }

    private void toast(String msg) {
        try {
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }
}
