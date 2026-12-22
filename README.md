# Pixel 10a Liquid Glass Shade (`v1.0.0`)

A lightweight, **no-root** custom Notification Panel & Control Center APK built specifically for the **Google Pixel 10a** (`6.3"` `1080×2424`, `20:9`, `120Hz` pOLED, Android 16 / API 36), featuring 3D glossy translucent liquid-glass bubble icons.

![Pixel 10a Liquid Glass Shade Preview](docs/preview.png)

> **Why not a modded stock Pixel `SystemUI.apk`?**  
> On Android 16 (Pixel 10a), `com.android.systemui` is signed with Google's private platform key and protected by Android Verified Boot. Installing a modified `SystemUI.apk` requires unlocking the bootloader and rooting the phone. This standalone overlay app uses `AccessibilityService` + `NotificationListenerService` to replace the swipe-down experience safely **without root**.

---

## Download APK

Download the signed APK directly on your Google Pixel 10a:  
**[⬇️ Pixel10a-LiquidGlass-Shade-v1.0.apk (`1.7 MB`)](https://github.com/nischaymagre28-commits/pixel10a-liquid-glass-shade/raw/main/releases/Pixel10a-LiquidGlass-Shade-v1.0.apk)** *(also linked from [Releases → v1.0.0](https://github.com/nischaymagre28-commits/pixel10a-liquid-glass-shade/releases/tag/v1.0.0))*

- **Package:** `com.pixel10a.glassshade`
- **Target / Compile SDK:** Android 16 (`API 36`)
- **Min SDK:** Android 10 (`API 29`)
- **Signed:** APK Signature Scheme v3, 4-byte `zipalign` verified

---

## Features

- **Hero 3×3 Liquid-Glass Grid:** Camera, Airplane Mode, Music, Wi-Fi, **Dual-Split Pink|Blue Capsule Pill** *(Torch left / Bluetooth right, customizable)*, Settings, Sound (Ring / Vibrate / Silent), Do Not Disturb (Moon), and Brightness (Sun).
- **8 Matching Extra Quick Controls:** Bluetooth, 5G Data, Hotspot, Auto-Rotate, Location, Screenshot, Battery Saver, and Lock Screen.
- **Pearl Light & Obsidian Dark Themes:** Live hardware Gaussian blur (`FLAG_BLUR_BEHIND`) powered natively on Android 12–16.
- **Pixel 10a Tuned:** Centered punch-hole `DisplayCutout` safe padding, 120Hz spring press animations, live Brightness & Volume sliders, Now Playing media controls, and swipe-to-dismiss live notifications.
- **Flexible Swipe Zone:** Choose `Full Top`, `Right Half` (keeps stock Pixel shade on left), or `Left Half`, plus a built-in `Pixel Stock Shade` button and Quick Settings tile.

---

## Installation on Google Pixel 10a (Android 16)

1. Download **`Pixel10a-LiquidGlass-Shade-v1.0.apk`** from the latest Release and install it (*allow Install unknown apps*).
2. **Unlock Restricted Settings (Android 13–16 sideload security):**  
   Go to **Settings → Apps → Pixel Glass Shade → ⋮ (top-right) → Allow restricted settings**.
3. Open **Pixel Glass Shade** and turn ON:
   - **Accessibility Service** *(top swipe-down intercept, Screenshot, Lock, Power menu)*
   - **Display Over Other Apps**
   - **Notification Access** *(live notifications & Now Playing media controls)*
   - **Modify System Settings** *(live Brightness slider & Auto-Rotate)*
   - **Do Not Disturb Access** *(Moon DND & Silent mode)*

### Optional ADB Bonus
Run via ADB or Shizuku for direct Airplane Mode, Location, and Battery Saver toggling without opening Settings:

```bash
adb shell pm grant com.pixel10a.glassshade android.permission.WRITE_SECURE_SETTINGS
```

---

## Building from Source

Requires Android SDK (`platforms/android-36`, `build-tools/35.0.0`), JDK 11+, and Python 3:

```bash
./build.sh
```
