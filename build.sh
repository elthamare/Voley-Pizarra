#!/usr/bin/env bash
# Compila Voley Pizarra sin Gradle: aapt2 + javac + d8 + zipalign + apksigner.
# Requisitos: JDK 17 y Android SDK en ~/workspace/android-sdk
#   (platforms;android-34 y build-tools;34.0.0).
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_SDK_ROOT:-$HOME/workspace/android-sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
BUILD=build
rm -rf "$BUILD"
mkdir -p "$BUILD/res" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"

echo "== Recursos =="
"$BT/aapt2" compile --dir res -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/app-unsigned.apk" \
    -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --java "$BUILD/gen" \
    "$BUILD/res.zip"

echo "== Java =="
find src "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 \
    -bootclasspath "$ANDROID_JAR" \
    -d "$BUILD/classes" @"$BUILD/sources.txt" 2>/dev/null || \
javac -encoding UTF-8 -source 8 -target 8 \
    -cp "$ANDROID_JAR" \
    -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "== DEX =="
"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" \
    --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')

echo "== Empaquetar =="
cp "$BUILD/app-unsigned.apk" "$BUILD/app-with-dex.apk"
(cd "$BUILD/dex" && zip -q ../app-with-dex.apk classes.dex)
"$BT/zipalign" -f 4 "$BUILD/app-with-dex.apk" "$BUILD/app-aligned.apk"

echo "== Firmar (debug) =="
KEYSTORE="debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android \
    --out voley-pizarra.apk "$BUILD/app-aligned.apk"

echo "== Verificar =="
"$BT/apksigner" verify --verbose voley-pizarra.apk | sed -n '1,5p'
"$BT/aapt2" dump badging voley-pizarra.apk | sed -n '1,8p'
ls -lh voley-pizarra.apk
echo "OK: $(pwd)/voley-pizarra.apk"
