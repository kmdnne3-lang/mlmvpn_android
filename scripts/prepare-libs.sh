#!/usr/bin/env bash
# Fetches every prebuilt piece the public source does not carry, from public
# sources only. Blue VPN ships its engine cores directly in the APK, so the
# engines connect out of the box and never depend on the (currently absent)
# store channel:
#   1. libv2ray.aar  (Xray core, gomobile)      2dust/AndroidLibXrayLite release
#   2. psiphontunnel-ns.aar (Psiphon core)      Psiphon-Labs release + repackage go->pg
#   3. shipped .so fallbacks                    official MLM VPN release APK
#   4. libaether.so  (WARP / scan / game boost) CluvexStudio/Aether release
#   5. libgeph.so    (Geph)                     Geph signed-release APK (sha256-checked)
#   6. libtor.so     (Tor)                      Guardian Project Orbot release APK
# Safe to run repeatedly (skips when the file is already present).
set -e
cd "$(dirname "$0")/.."

LIBV2RAY_URL="https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.11.26/libv2ray.aar"
RELEASE_APK_URL="https://github.com/mlmvpn/mlmvpn_android/releases/download/v1.2.49/mlmvpn-1.2.49-universal-release.apk"
PSIPHON_URL="https://github.com/Psiphon-Labs/psiphon-tunnel-core/releases/download/v2.0.44/Psiphon-Android-Library.zip"
AETHER_V="v2.4.0"
GEPH_BASE="https://f001.backblazeb2.com/file/geph4-dl/geph-releases"
GEPH_VER="5.9.3"
GEPH_SHA="ef5741fb98bad5530455d54674ca13c79098d3f4a702a29d4f64c8d25a01b088"
ORBOT_URL_A64="https://github.com/guardianproject/orbot/releases/download/17.9.8-RC-1-tor-0.4.9.17/Orbot-17.9.8-RC-1-tor-0.4.9.17-1-g75a2abad5-fullperm-arm64-v8a-release.apk"
ORBOT_URL_A7="https://github.com/guardianproject/orbot/releases/download/17.9.8-RC-1-tor-0.4.9.17/Orbot-17.9.8-RC-1-tor-0.4.9.17-1-g75a2abad5-fullperm-armeabi-v7a-release.apk"

JNI=app/src/main/jniLibs
mkdir -p app/libs "$JNI/arm64-v8a" "$JNI/armeabi-v7a" dl-tmp

fetch() { # url -> file
    [ -f "$2" ] && { echo "have $2"; return; }
    echo "fetching $2 ..."
    curl -sSL --retry 3 -o "$2" "$1"
}

# 1. Xray core (gomobile aar)
if [ ! -f app/libs/libv2ray.aar ]; then
    fetch "$LIBV2RAY_URL" app/libs/libv2ray.aar
fi

# 2. Psiphon core: official library, repackaged so both gomobile runtimes fit in one APK
if [ ! -f app/libs/psiphontunnel-2.0.44-ns.aar ]; then
    fetch "$PSIPHON_URL" dl-tmp/psiphon.zip
    (cd dl-tmp && unzip -qo psiphon.zip "*/ca.psiphon.aar")
    python3 scripts/repackage-psiphon-aar.py dl-tmp/Psiphon-Android-Library/ca.psiphon.aar
    cp dl-tmp/Psiphon-Android-Library/ca.psiphon-ns.aar app/libs/psiphontunnel-2.0.44-ns.aar
fi

# 3. shipped .so fallbacks from the official release APK
if [ ! -f "$JNI/arm64-v8a/libtun2proxy.so" ]; then
    fetch "$RELEASE_APK_URL" dl-tmp/mlm.apk
    unzip -qo dl-tmp/mlm.apk "lib/*" -d dl-tmp
    cp -r dl-tmp/lib/* "$JNI/"
fi

# 4. Aether (WARP engine, WARP scan, Game Boost)
for pair in "arm64-v8a aether-android-arm64.tar.gz" "armeabi-v7a aether-android-armv7.tar.gz"; do
    set -- $pair; ABI=$1; TGZ=$2
    if [ ! -f "$JNI/$ABI/libaether.so" ]; then
        fetch "https://github.com/CluvexStudio/Aether/releases/download/$AETHER_V/$TGZ" "dl-tmp/$TGZ"
        tar -xzf "dl-tmp/$TGZ" -C dl-tmp aether
        cp dl-tmp/aether "$JNI/$ABI/libaether.so"
        rm dl-tmp/aether
    fi
done

# 5. Geph (digest checked against the project's signed metadata)
if [ ! -f "$JNI/arm64-v8a/libgeph.so" ]; then
    fetch "$GEPH_BASE/android-stable/$GEPH_VER/geph-android.apk" dl-tmp/geph.apk
    echo "$GEPH_SHA  dl-tmp/geph.apk" | sha256sum -c - >/dev/null 2>&1 || { echo "geph digest mismatch"; exit 1; }
    unzip -qo dl-tmp/geph.apk "lib/arm64-v8a/libgeph.so" "lib/armeabi-v7a/libgeph.so" -d dl-tmp
    cp dl-tmp/lib/arm64-v8a/libgeph.so "$JNI/arm64-v8a/"
    cp dl-tmp/lib/armeabi-v7a/libgeph.so "$JNI/armeabi-v7a/"
fi

# 6. Tor (Guardian Project's build; the binary is exec'd through the system linker)
if [ ! -f "$JNI/arm64-v8a/libtor.so" ]; then
    fetch "$ORBOT_URL_A64" dl-tmp/orbot-a64.apk
    fetch "$ORBOT_URL_A7" dl-tmp/orbot-a7.apk
    unzip -qo dl-tmp/orbot-a64.apk "lib/arm64-v8a/libtor.so" -d dl-tmp
    unzip -qo dl-tmp/orbot-a7.apk "lib/armeabi-v7a/libtor.so" -d dl-tmp
    cp dl-tmp/lib/arm64-v8a/libtor.so "$JNI/arm64-v8a/"
    cp dl-tmp/lib/armeabi-v7a/libtor.so "$JNI/armeabi-v7a/"
fi

rm -rf dl-tmp
echo "prebuilt libs ready"
