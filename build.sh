#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

JDK=/home/kotiktortiktech/opt/jdk-17
export JAVA_HOME="$JDK"
export PATH="$JDK/bin:$PATH"

SDK=/home/kotiktortiktech/Android/Sdk
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
API="$PWD/api-102.jar"
LIBS="$PWD/libs/androidsvg.jar"

rm -rf build
mkdir -p build/classes build/dex

echo "==> aapt2 compile"
"$BUILD_TOOLS/aapt2" compile --dir res -o build/res.zip

echo "==> aapt2 link"
"$BUILD_TOOLS/aapt2" link \
    -o build/unsigned.apk \
    -I "$PLATFORM" \
    --manifest AndroidManifest.xml \
    -R build/res.zip \
    --auto-add-overlay \
    --min-sdk-version 29 \
    --target-sdk-version 36

echo "==> javac"
find src -name '*.java' > build/sources.list
javac --release 8 -Xlint:-options \
    -classpath "$PLATFORM:$API:$LIBS" \
    -d build/classes \
    @build/sources.list

echo "==> d8"
find build/classes -name '*.class' > build/classes.list
"$BUILD_TOOLS/d8" \
    --lib "$PLATFORM" \
    --min-api 29 \
    --output build/dex \
    $(cat build/classes.list) \
    "$LIBS"

echo "==> package classes.dex + META-INF/xposed"
python3 - <<'PY'
import os, zipfile
apk = 'build/unsigned.apk'
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
    base = 'resources'
    for root, dirs, files in os.walk(os.path.join(base, 'META-INF')):
        for f in files:
            p = os.path.join(root, f)
            z.write(p, os.path.relpath(p, base))
PY

KEYSTORE="$PWD/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
    echo "==> generate debug keystore"
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -storepass android \
        -alias androiddebugkey \
        -keypass android \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" \
        >/dev/null 2>&1
fi

echo "==> zipalign + sign"
"$BUILD_TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:android \
    --key-pass pass:android \
    --min-sdk-version 29 \
    --v1-signing-enabled false \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out FpIcon.apk \
    build/aligned.apk

echo "==> verify"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs FpIcon.apk | head -12
echo
"$BUILD_TOOLS/aapt2" dump badging FpIcon.apk | head -5
unzip -l FpIcon.apk | grep -E 'classes.dex|META-INF/xposed'
