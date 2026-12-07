#!/usr/bin/env bash
set -euo pipefail

# Build SkyLive Debug & Release APKs and upload them to sendit.sh
gradle test assembleDebug assembleRelease --no-daemon

VERSION_NAME=$(grep -oP 'versionName "\K[^"]+' app/build.gradle)
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk "dist/SkyLive-v${VERSION_NAME}-debug.apk"

UNSIGNED="app/build/outputs/apk/release/app-release-unsigned.apk"
if [ -f "$UNSIGNED" ]; then
  cp "$UNSIGNED" "dist/SkyLive-v${VERSION_NAME}-release-unsigned.apk"
fi

for apk in dist/*.apk; do
  NAME=$(basename "$apk")
  echo "Uploading ${NAME} to sendit.sh..."
  curl -sSf "https://sendit.sh/${NAME}" --data-binary @"$apk"
done
