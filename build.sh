#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
PLATFORM_JAR="$SDK/platforms/android-36/android.jar"
BT="$SDK/build-tools/35.0.0"

BUILD_DIR="$PROJECT_DIR/build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex" "$BUILD_DIR/compiled_res"

echo "1) Compiling resources with aapt2..."
"$BT/aapt2" compile --dir "$PROJECT_DIR/app/src/main/res" -o "$BUILD_DIR/compiled_res/res.zip"

echo "2) Linking resources & generating R.java..."
"$BT/aapt2" link \
  -I "$PLATFORM_JAR" \
  --manifest "$PROJECT_DIR/app/src/main/AndroidManifest.xml" \
  --java "$BUILD_DIR/gen" \
  -o "$BUILD_DIR/app-unsigned-unaligned.apk" \
  --auto-add-overlay \
  "$BUILD_DIR/compiled_res/res.zip"

echo "3) Compiling Java sources (API 36)..."
find "$PROJECT_DIR/app/src/main/java" "$BUILD_DIR/gen" -name "*.java" > "$BUILD_DIR/sources.txt"
javac -source 11 -target 11 -encoding UTF-8 \
  -classpath "$PLATFORM_JAR" \
  -d "$BUILD_DIR/classes" \
  @"$BUILD_DIR/sources.txt"

echo "4) Converting bytecode to DEX with d8..."
find "$BUILD_DIR/classes" -name "*.class" > "$BUILD_DIR/classes.txt"
"$BT/d8" --lib "$PLATFORM_JAR" --min-api 29 --output "$BUILD_DIR/dex" $(cat "$BUILD_DIR/classes.txt")

echo "5) Adding classes.dex to APK..."
python3 - <<PY
import zipfile
with zipfile.ZipFile("$BUILD_DIR/app-unsigned-unaligned.apk", "a", compression=zipfile.ZIP_DEFLATED) as zf:
    zf.write("$BUILD_DIR/dex/classes.dex", "classes.dex")
PY

echo "6) Aligning APK with zipalign..."
"$BT/zipalign" -f -p 4 "$BUILD_DIR/app-unsigned-unaligned.apk" "$BUILD_DIR/app-unsigned-aligned.apk"

KEYSTORE="$PROJECT_DIR/pixel-glass-shade-release.jks"
if [ ! -f "$KEYSTORE" ]; then
  echo "7) Generating signing keystore..."
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -alias pixelglass \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass pixel10a -keypass pixel10a \
    -dname "CN=Pixel 10a Glass Shade, OU=Custom UI, O=PixelGlass, L=India, C=IN"
fi

OUT_APK="$PROJECT_DIR/Pixel10a-LiquidGlass-Shade-v1.0.apk"
echo "8) Signing APK (v1 + v2 + v3 schemes)..."
"$BT/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias pixelglass \
  --ks-pass pass:pixel10a \
  --key-pass pass:pixel10a \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUT_APK" \
  "$BUILD_DIR/app-unsigned-aligned.apk"

echo "DONE! Built APK: $OUT_APK"
ls -lh "$OUT_APK"
