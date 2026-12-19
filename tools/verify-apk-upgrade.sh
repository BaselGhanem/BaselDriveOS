#!/usr/bin/env bash
set -euo pipefail
check_version() { adb shell dumpsys package "$1" | tr -d '\r' | grep -F "versionName=$2"; }
for spec in 'Automotive automotive 0.5.29-test 0.5.30-test' 'Companion companion 0.5.17-test 0.5.18-test'; do
  read -r role suffix first next <<< "$spec"
  id="com.baselghanem.driveos.$suffix"
  adb install "downloads/$first/BaselDriveOS-$role.apk"
  check_version "$id" "$first"
  old="$(adb shell dumpsys package "$id" | tr -d '\r' | grep -m1 -F firstInstallTime=)"
  adb install -r "downloads/$next/BaselDriveOS-$role.apk"
  check_version "$id" "$next"
  new="$(adb shell dumpsys package "$id" | tr -d '\r' | grep -m1 -F firstInstallTime=)"
  test "$old" = "$new"
done
