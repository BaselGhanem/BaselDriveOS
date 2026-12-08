# Installation and pairing

This document covers the initial spike. Do not install an APK unless its exact build and provenance are verified. Keep ZLink and the vehicle’s launcher unchanged. Do not leave permission to install unknown apps enabled unnecessarily.

## Build from source
Use JDK 17, Gradle 8.13, and Android SDK platform 35 for the initial project. From the repository root, run `gradle :app:assembleDebug` for the initial one-package branch. Check the [Actions page](https://github.com/BaselGhanem/BaselDriveOS/actions) for a completed build before relying on a downloadable artifact. The spike’s debug output is `app/build/outputs/apk/debug/app-debug.apk`. Install the same spike on both units; distinct Automotive and Companion downloads are release targets, not existing assets in this baseline.

## Test while parked
1. Join both devices to a known Wi-Fi network or personal hotspot. Disable network client isolation if appropriate on your own network; do not expose the port to the internet.
2. On the phone select the pairing host action. Transfer the entire temporary code directly to the car app without publishing it.
3. On the car select the connection test. Confirm both sides show success. A valid PONG proves this local test only, not navigation, calls or media.
4. If it fails, check both are on the same reachable network, ensure the host remains open and generate another code. See [diagnostics](DIAGNOSTICS.md).
