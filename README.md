# BASEL DRIVE OS
Your Car. Your Phone. Your World. | Designed by Basel Ghanem

## 0.1.0-test — hardware and secure link trial
Two native Android APKs (API 23–35): [Automotive](downloads/0.1.0-test/BaselDriveOS-Automotive.apk) and [Companion](downloads/0.1.0-test/BaselDriveOS-Companion.apk). Both locally compiled and signing verified using Android SDK 35; not tested on actual hardware. CI configured, workflow execution not yet observed. These are test-only builds, not a production release.

Install the corresponding app on each device, use the same Wi-Fi network or hotspot, select the phone's pairing session and transfer the temporary code to the car. Only test while safely parked. The phone sends one battery snapshot and recent location only if permission granted. Diagnostics report separates hardware declarations from actual test status. Google Maps shortcut launches installed Maps if present. No Firebase, paid services, firmware changes or root.

The temporary session expires after two minutes and does not implement persistent pairing or automatic reconnect yet. Wi-Fi Direct, Bluetooth, live navigation, media, calls, gallery and the luxury dashboard remain roadmap items; never presented as complete.

[Roadmap](ROADMAP.md) · [Progress](PROGRESS.md) · [Feature matrix](FEATURE_MATRIX.md) · [Installation](INSTALLATION.md) · [Security](SECURITY.md) · [Diagnostics](DIAGNOSTICS.md)

## 0.2.0-test — guided QR setup
Install both updated APKs from https://baselghanem.github.io/BaselDriveOS/ while parked. Enable the phone hotspot; connect the car screen to it. Open the automotive app and tap عرض رمز QR. Open Companion, tap مسح رمز السيارة, allow camera access and point the phone camera at the screen. Confirm the data sharing dialog. The QR contains a short-lived 128-bit token and pinned TLS certificate fingerprint; the car receives one authenticated battery/location snapshot. Location is optional. No physical camera or hotspot test yet; automatic reconnect and continuous sync remain pending.

## 0.2.1-test
Compatibility fix for the Rockchip CC6 head unit. Both APKs include a native updater; check from the app or accept the prompt for a newer release. Updates are downloaded and validated in the app before invoking the Android installer. The old QR protocol remains compatible with 0.2.0; update both apps to enable updates on both devices.

## 0.3.0-test
The automotive app opens a native dashboard. Tap pairing, generate a QR and scan it with Companion. Keep Companion open for continuous battery and GPS snapshots; reconnect is automatic within the running session and same IP. Navigation launches Maps on the connected phone only. No head-unit GPS dependency. Persistent/background connection and map display remain planned.

## Car and Companion ticker styling
Sakinah and headlines share the Arabic font, text size, color, and header position. Sakinah displays only the current recited verse and keeps its audio timing; news is hidden while Sakinah plays. The car uses a short rotating original joke bank for day and night. Editorial changes to the project's `jokes.json` refresh in the car without an APK update; phone preview and offline installs use the included bank. This is not a live X integration and does not request X credentials.
