#!/usr/bin/env bash
set -euo pipefail

# Ensure persistent signing keystores exist so every update installs cleanly over previous builds
if [ ! -f "skylive-release.jks" ]; then
  keytool -genkeypair -v -keystore skylive-release.jks -storetype PKCS12 \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -alias "${SKYLIVE_KEY_ALIAS:-skylive}" \
    -storepass "${SKYLIVE_KEYSTORE_PASSWORD:-skylive123}" \
    -keypass "${SKYLIVE_KEY_PASSWORD:-skylive123}" \
    -dname "CN=SkyLive,O=SkyLive,C=US"
fi

if [ ! -f "skylive-debug.keystore" ]; then
  keytool -genkeypair -v -keystore skylive-debug.keystore -storetype PKCS12 \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -alias "${SKYLIVE_DEBUG_KEY_ALIAS:-androiddebugkey}" \
    -storepass "${SKYLIVE_DEBUG_STORE_PASS:-android}" \
    -keypass "${SKYLIVE_DEBUG_KEY_PASS:-android}" \
    -dname "CN=Android Debug,O=Android,C=US"
fi

GRADLE_BIN="${GRADLE_BIN:-gradle}"
"$GRADLE_BIN" testDebugUnitTest assembleDebug assembleRelease --no-daemon

VERSION_NAME=$(grep -oP 'versionName "\K[^"]+' app/build.gradle)
TAG_VER="${VERSION_NAME#v}"
rm -rf dist
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk "dist/SkyLive-v${TAG_VER}-debug.apk"

SIGNED_IN_GRADLE="app/build/outputs/apk/release/app-release.apk"
UNSIGNED="app/build/outputs/apk/release/app-release-unsigned.apk"
OUT_RELEASE="dist/SkyLive-v${TAG_VER}-release-signed.apk"

if [ -f "$SIGNED_IN_GRADLE" ]; then
  cp "$SIGNED_IN_GRADLE" "$OUT_RELEASE"
elif [ -f "$UNSIGNED" ]; then
  ZIPALIGN="${ANDROID_HOME:-}/build-tools/35.0.0/zipalign"
  APKSIGNER="${ANDROID_HOME:-}/build-tools/35.0.0/apksigner"
  "$ZIPALIGN" -f -p 4 "$UNSIGNED" "dist/aligned.apk"
  "$APKSIGNER" sign \
    --ks skylive-release.jks \
    --ks-pass "pass:${SKYLIVE_KEYSTORE_PASSWORD:-skylive123}" \
    --ks-key-alias "${SKYLIVE_KEY_ALIAS:-skylive}" \
    --key-pass "pass:${SKYLIVE_KEY_PASSWORD:-skylive123}" \
    --out "$OUT_RELEASE" "dist/aligned.apk"
  rm -f "dist/aligned.apk"
fi

for apk in dist/*.apk; do
  NAME=$(basename "$apk")
  echo "Uploading ${NAME} to sendit.sh..."
  curl -sSf -F "file=@$apk" https://sendit.sh
done
