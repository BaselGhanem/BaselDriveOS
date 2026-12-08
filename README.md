# BASEL DRIVE OS
Your Car. Your Phone. Your World. | Designed by Basel Ghanem

## 0.1.0-test — hardware and secure link trial
Two native Android APKs (API 23–35): [Automotive](downloads/0.1.0-test/BaselDriveOS-Automotive.apk) and [Companion](downloads/0.1.0-test/BaselDriveOS-Companion.apk). Both locally compiled and signing verified using Android SDK 35; not tested on actual hardware. CI configured, workflow execution not yet observed. These are test-only builds, not a production release.

Install the corresponding app on each device, use the same Wi-Fi network or hotspot, select the phone's pairing session and transfer the temporary code to the car. Only test while safely parked. The phone sends one battery snapshot and recent location only if permission granted. Diagnostics report separates hardware declarations from actual test status. Google Maps shortcut launches installed Maps if present. No Firebase, paid services, firmware changes or root.

The temporary session expires after two minutes and does not implement persistent pairing or automatic reconnect yet. Wi-Fi Direct, Bluetooth, live navigation, media, calls, gallery and the luxury dashboard remain roadmap items; never presented as complete.

[Roadmap](ROADMAP.md) · [Progress](PROGRESS.md) · [Feature matrix](FEATURE_MATRIX.md) · [Installation](INSTALLATION.md) · [Security](SECURITY.md) · [Diagnostics](DIAGNOSTICS.md)
