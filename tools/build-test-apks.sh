#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${BUILD_TOOLS:?}" "${ANDROID_JAR:?}" "${ZXING_JAR:?}" "${KEYSTORE:?}" "${KEYSTORE_PASSWORD:?}"
version=0.4.3-test; code=9
out="downloads/$version";mkdir -p "$out"
w="$(mktemp -d)";trap 'rm -rf "$w"' EXIT
for flavor in automotive companion; do
 iscar=false;name="BASEL DRIVE Companion";label=Companion
 if [[ "$flavor" == automotive ]]; then iscar=true;name='BASEL DRIVE OS';label=Automotive; fi
 q="$w/$flavor";mkdir -p "$q/classes" "$q/dex" "$q/res/values"
 printf 'package com.baselghanem.driveos; public final class BuildConfig {public static final boolean IS_CAR=%s; public static final String VERSION_NAME="%s";}\n' "$iscar" "$version" > "$q/BuildConfig.java"
 sed -e "s@<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">@<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"com.baselghanem.driveos.$flavor\" android:versionCode=\"$code\" android:versionName=\"$version\">@" -e "s@\${applicationId}@com.baselghanem.driveos.$flavor@g" app/src/main/AndroidManifest.xml > "$q/AndroidManifest.xml"
 printf '<resources><string name="app_name">%s</string></resources>\n' "$name" > "$q/res/values/strings.xml"
 mapfile -t src < <(find app/src/main/java -name '*.java' |sort)
 if [[ -n "${ECJ_JAR:-}" ]]; then
  java -jar "$ECJ_JAR" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 -cp "$ANDROID_JAR:$ZXING_JAR" -d "$q/classes" "$q/BuildConfig.java" "${src[@]}"
 else javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR:$ZXING_JAR" -d "$q/classes" "$q/BuildConfig.java" "${src[@]}";fi
 (cd "$q/classes" && zip -qr "$q/classes.jar" .)
 "$BUILD_TOOLS/d8" --min-api 23 --lib "$ANDROID_JAR" --output "$q/dex" "$q/classes.jar" "$ZXING_JAR"
 "$BUILD_TOOLS/aapt2" compile --dir "$q/res" -o "$q/res.zip"
 "$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --min-sdk-version 23 --target-sdk-version 35 --manifest "$q/AndroidManifest.xml" -A app/src/main/assets -o "$q/raw.apk" "$q/res.zip"
 (cd "$q/dex" && zip -q "$q/raw.apk" classes.dex)
 "$BUILD_TOOLS/zipalign" -f 4 "$q/raw.apk" "$q/aligned.apk"
 apk="BaselDriveOS-$label.apk"
 "$BUILD_TOOLS/apksigner" sign --v4-signing-enabled false --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD --out "$out/$apk" "$q/aligned.apk"
 fingerprint(){ "$BUILD_TOOLS/apksigner" verify --print-certs "$1" | awk '/Signer #1 certificate SHA-256 digest:/ {print $NF; exit}'; }
 a="$(fingerprint "$out/$apk")";b="$(fingerprint "downloads/0.4.1-test/$apk")"
 [[ -n "$a" && "$a" == "$b" ]]
 "$BUILD_TOOLS/zipalign" -c 4 "$out/$apk"
 "$BUILD_TOOLS/aapt2" dump xmltree --file AndroidManifest.xml "$out/$apk" > "$q/manifest.txt"
 "$BUILD_TOOLS/dexdump" "$q/dex/classes.dex" > "$q/dex.txt"
 for clazz in MainActivity CompanionSync MapsNavigation UpdateProvider; do
  grep -Fq '="com.baselghanem.driveos.'"$clazz"'"' "$q/manifest.txt"
  grep -Fq "Lcom/baselghanem/driveos/$clazz;" "$q/dex.txt"
 done
  "$BUILD_TOOLS/aapt2" dump badging "$out/$apk" | sed -n '1,3p'
done
