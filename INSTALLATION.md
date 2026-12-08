# Installation and pairing

This document covers the initial test builds. Do not install an APK unless its exact build and provenance are verified. Keep ZLink and the vehicle’s launcher unchanged. Do not leave permission to install unknown apps enabled unnecessarily.

## Build from source
Use JDK 17, Gradle 8.13, and Android SDK platform 35. From the repository root, run `gradle :app:assembleAutomotiveDebug :app:assembleCompanionDebug :app:test :app:lint`. The [Actions page](https://github.com/BaselGhanem/BaselDriveOS/actions) can provide `BaselDriveOS-Automotive.apk` and `BaselDriveOS-Companion.apk` only after a completed build. Build/artifact availability is unverified in this baseline. Install Automotive on the car screen and Companion on the phone; no data migration from the old one-package spike is promised.

## Test while parked
1. Join both devices to a known Wi-Fi network or personal hotspot. Disable network client isolation if appropriate on your own network; do not expose the port to the internet.
2. On the phone select the pairing host action. Transfer the entire temporary code directly to the car app without publishing it.
3. On the car select the connection test. Confirm both sides show success. A valid PONG proves this local test only, not navigation, calls or media.
4. If it fails, check both are on the same reachable network, ensure the host remains open and generate another code. See [diagnostics](DIAGNOSTICS.md).
