#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${BUILD_TOOLS:?}" "${ANDROID_JAR:?}" "${ZXING_JAR:?}" "${KEYSTORE:?}" "${KEYSTORE_PASSWORD:?}"
w="$(mktemp -d)";trap 'rm -rf "$w"' EXIT
for flavor in "${@:-automotive}"; do
 iscar=false;name="BASEL DRIVE Companion";label=Companion;version=0.5.15-test;code=20
 if [[ "$flavor" == automotive ]]; then iscar=true;name='BASEL DRIVE OS';label=Automotive;version=0.5.27-test;code=43; fi
 notes="app/src/main/assets/release-notes/$flavor/$version.txt"
 [[ -s "$notes" ]] || { echo "Missing release notes: $notes" >&2; exit 1; }
 out="downloads/$version";mkdir -p "$out"
 q="$w/$flavor";mkdir -p "$q/classes" "$q/dex" "$q/res/values"
 printf 'package com.baselghanem.driveos; public final class BuildConfig {public static final boolean IS_CAR=%s; public static final String VERSION_NAME="%s";}\n' "$iscar" "$version" > "$q/BuildConfig.java"
 python3 tools/make-manifest.py "$flavor" "$version" "$code" "$q/AndroidManifest.xml"
 printf '<resources><string name="app_name">%s</string></resources>\n' "$name" > "$q/res/values/strings.xml"
 if [[ -d "app/src/$flavor/res" ]]; then cp -a "app/src/$flavor/res/." "$q/res/"; fi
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
 classes=(MainActivity UpdateProvider)
 if [[ "$iscar" == true ]]; then
  if grep -Eq 'NotificationListenerService|BIND_NOTIFICATION_LISTENER_SERVICE|ACCESS_(FINE|COARSE)_LOCATION|permission.CAMERA|permission.RECORD_AUDIO|permission.FOREGROUND_SERVICE|POST_NOTIFICATIONS|CompanionSync|MapsNavigation|DestinationLaunchActivity' "$q/manifest.txt"; then
   echo "Unexpected phone permission or service in automotive package" >&2; exit 1
  fi
 else
  classes+=(CompanionSync MapsNavigation DestinationLaunchActivity VehiclePreviewActivity)
 fi
 for clazz in "${classes[@]}"; do
  grep -Fq '="com.baselghanem.driveos.'"$clazz"'"' "$q/manifest.txt"
  grep -Eq "Class descriptor[[:space:]]*: .Lcom/baselghanem/driveos/$clazz;" "$q/dex.txt"
 done
  "$BUILD_TOOLS/aapt2" dump badging "$out/$apk" | sed -n '1,3p'
done
