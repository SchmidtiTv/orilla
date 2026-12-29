#!/usr/bin/env bash
# Builds and signs build/orilla.apk and, with the original name and icon, build/original/orilla.apk.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$(sed -n 's/^sdk\.dir=//p' local.properties 2>/dev/null || true)}"; SDK="${SDK:-$HOME/Android/Sdk}"
export ANDROID_HOME="$SDK"
BT="${BUILD_TOOLS:-$(ls -d "$SDK/build-tools"/* 2>/dev/null | sort -V | tail -n 1 || true)}"
if [ ! -x "$BT/apksigner" ]; then echo "The Android build tools are missing in $SDK" >&2; exit 1; fi
./gradlew assets
./gradlew assembleRelease assembleOriginal
# The key is created once and does not go in the repo. Without it the installed app cannot be updated.
[ -f clave.pass ] || (umask 077; openssl rand -hex 16 > clave.pass)
[ -f clave.jks ] || keytool -genkeypair -keystore clave.jks -storepass:file clave.pass -alias orilla -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Orilla" 2>/dev/null
sign() {
  "$BT/zipalign" -f 4 build/outputs/apk/$1/*-$1-unsigned.apk build/aligned.apk
  "$BT/apksigner" sign --ks clave.jks --ks-pass file:clave.pass --out "$2" build/aligned.apk
}
mkdir -p build/original
sign release build/orilla.apk
sign original build/original/orilla.apk
ls -l build/orilla.apk build/original/orilla.apk
