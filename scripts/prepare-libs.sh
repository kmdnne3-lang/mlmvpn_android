#!/usr/bin/env bash
# Fetches the prebuilt pieces the public source does not carry:
#  1. libv2ray.aar (Xray core gomobile binding) from 2dust/AndroidLibXrayLite releases
#  2. the shipped .so fallbacks from the official MLM VPN release APK
# Both are fetched, never committed. Safe to run repeatedly (skips when present).
set -e
cd "$(dirname "$0")/.."

LIBV2RAY_URL="https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.11.26/libv2ray.aar"
RELEASE_APK_URL="https://github.com/mlmvpn/mlmvpn_android/releases/download/v1.2.49/mlmvpn-1.2.49-universal-release.apk"

mkdir -p app/libs
if [ ! -f app/libs/libv2ray.aar ]; then
    echo "fetching libv2ray.aar ..."
    curl -sSL -o app/libs/libv2ray.aar "$LIBV2RAY_URL"
fi

if [ ! -f app/src/main/jniLibs/arm64-v8a/libtun2proxy.so ]; then
    echo "fetching shipped .so fallbacks from the official release APK ..."
    TMP="$(mktemp -d)"
    curl -sSL -o "$TMP/mlm.apk" "$RELEASE_APK_URL"
    unzip -qo "$TMP/mlm.apk" "lib/*" -d "$TMP"
    mkdir -p app/src/main/jniLibs
    cp -r "$TMP"/lib/* app/src/main/jniLibs/
    rm -rf "$TMP"
fi

echo "prebuilt libs ready"
