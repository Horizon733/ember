#!/usr/bin/env bash
# Google Play requires every native library to work on phones with 16 KB memory pages
# (Android 15+). This checks a built APK the same way Play does:
#   1. each .so is stored 16 KB-aligned inside the zip      (zipalign -P 16)
#   2. each .so was linked with 16 KB segment alignment    (LOAD alignment >= 0x4000)
#
#   bash scripts/check-16kb.sh app/build/outputs/apk/production/release/app-production-release-unsigned.apk
#
set -euo pipefail
APK="${1:?usage: check-16kb.sh <app.apk>}"
APK="$(cd "$(dirname "$APK")" && pwd)/$(basename "$APK")"   # absolute, so it works from any folder

# Find the Android SDK: environment first (CI), then local.properties (your machine).
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" && -f local.properties ]]; then
  # local.properties escapes the path (D:\Android\sdk); turn it into D:/Android/sdk.
  SDK="$(grep "^sdk.dir=" local.properties | cut -d= -f2- | tr "\\\\" "/" | sed "s#/:#:#; s#//*#/#g")"
fi
READELF="$(ls "$SDK"/ndk/*/toolchains/llvm/prebuilt/*/bin/llvm-readelf* | tail -n 1)"
BUILD_TOOLS="$(ls -d "$SDK"/build-tools/* | sort -V | tail -n 1)"
ZIPALIGN="$BUILD_TOOLS/zipalign"; [[ -x "$ZIPALIGN" ]] || ZIPALIGN="$ZIPALIGN.exe"

echo "1) zip alignment"
"$ZIPALIGN" -c -P 16 -v 4 "$APK" | grep -E '\.so|Verification'

echo "2) ELF segment alignment"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
(cd "$TMP" && unzip -q "$APK" 'lib/*/*.so')
failed=0
for so in "$TMP"/lib/*/*.so; do
  smallest=$("$READELF" -lW "$so" | awk '$1 == "LOAD" { print $NF }' | sort -u | head -n 1)
  if (( smallest < 0x4000 )); then
    echo "  FAIL ${so#"$TMP"/}: $smallest"
    failed=1
  else
    echo "  ok   ${so#"$TMP"/}: $smallest"
  fi
done
exit $failed
