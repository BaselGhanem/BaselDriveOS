#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android build-tools}"
: "${KEYSTORE:?Set KEYSTORE to a local signing keystore}"
: "${KS_ALIAS:?Set KS_ALIAS}"
: "${KS_PASSWORD:?Set KS_PASSWORD}"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
mkdir -p "$out/classes" "$out/dex"
if [[ -n ${ECJ_JAR:-} ]]; then
 java -jar "$ECJ_JAR" -nowarn -encoding UTF-8 -source 1.8 -target 1.8 -cp "$ANDROID_JAR" -d "$out/classes" src/dev/basel/rearcheck/Main.java
else
 javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$out/classes" src/dev/basel/rearcheck/Main.java
fi
(cd "$out/classes" && zip -q -r "$out/classes.jar" .)
"$BUILD_TOOLS/d8" --min-api 21 --lib "$ANDROID_JAR" --output "$out/dex" "$out/classes.jar"
"$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -o "$out/raw.apk"
(cd "$out/dex" && zip -q -0 "$out/raw.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$out/raw.apk" "$out/aligned.apk"
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KS_ALIAS" --ks-pass env:KS_PASSWORD --out Basel-Camera-Lab.apk "$out/aligned.apk"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs Basel-Camera-Lab.apk
