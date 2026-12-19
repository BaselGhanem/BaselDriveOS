#!/usr/bin/env bash
set -euo pipefail
check_version() { adb shell dumpsys package "$1" | tr -d '\r' | grep -F "versionName=$2"; }
launch_companion() {
  adb logcat -b crash -c
  adb shell am start -W -n "$1/com.baselghanem.driveos.MainActivity"
  sleep 6
  adb logcat -b crash -d -v brief
  adb shell pidof "$1"
  adb shell dumpsys activity activities | grep -E "topResumedActivity|mResumedActivity" | grep -F "$1"
  adb shell am force-stop "$1"
}
for spec in 'Automotive automotive 0.5.29-test 0.5.30-test' 'Companion companion 0.5.17-test 0.5.18-test'; do
  read -r role suffix first next <<< "$spec"
  id="com.baselghanem.driveos.$suffix"
  adb install "downloads/$first/BaselDriveOS-$role.apk"
  check_version "$id" "$first"
  if [[ "$suffix" == companion ]]; then launch_companion "$id"; fi
  old="$(adb shell dumpsys package "$id" | tr -d '\r' | grep -m1 -F firstInstallTime=)"
  adb install -r "downloads/$next/BaselDriveOS-$role.apk"
  check_version "$id" "$next"
  if [[ "$suffix" == companion ]]; then launch_companion "$id"; fi
  new="$(adb shell dumpsys package "$id" | tr -d '\r' | grep -m1 -F firstInstallTime=)"
  test "$old" = "$new"
done
