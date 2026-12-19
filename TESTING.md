## 0.4.0-test validation
Both native flavors compiled against API 35 using ECJ, D8 and Android build tools; apksigner verified package version 6 and matching certificate. Physical car and phone: repeat pairing, dashboard use, offline state, media volume, app shortcut, update, and check screen insets. No runtime verification claimed.

# Testing and acceptance

## Build gates
1. Record revision, workflow run, build variants and APK artifact names. Build from clean checkout and run applicable unit tests and lint.
2. Verify APK package IDs differ for the two final roles, versions are correct, and signatures validate. Confirm update install with the same signer.
3. Install in an emulator on supported API levels; check launch, font scaling, Arabic/RTL, rotation and permission denial. Physical device claims require the checks below.

## Physical checklist (both devices, safely parked)
- Record model/build and tested APK version. Install without replacing original launcher, calling or ZLink.
- Connect both devices to one Wi-Fi network or hotspot, open both apps, and attempt the local pairing test. Correct code should succeed; wrong, expired and reused codes should fail without revealing secrets.
- Try connection loss, cancellation, app backgrounding and Wi-Fi changes; compare verified reconnect behavior against the matrix.
- Confirm Android-declared features against actual Bluetooth, Wi-Fi Direct, speaker, microphone and location behavior. Do not treat “present” as “verified.”
- When live synchronization exists, compare the shown battery to the phone, unplug/replug, deny location, and disconnect. Check missing and stale states.
- When media/gallery/mirroring exists, ensure unknown driving state blocks entry, exit and background resume. Verify app cannot interfere with reverse camera, audio or stock controls.
- Run unsupported-permission and small-screen scenarios. Redact personal data, device IDs, IP and pairing codes in shared reports.

## Current evidence
Only spike source and workflow definition are documented in this baseline. Automated build, emulator and physical results must be logged separately.


## 0.1.0-test build evidence (2026-12-08)
Both APKs locally compiled against API 35, packaged and signature-verified (min API 23), published under downloads/0.1.0-test. The public downloads matched local binaries byte-for-byte. CI runs not observed; no physical-device connectivity or actual data synchronization has been verified yet.

### QR test release
Build: both flavors compiled with Android SDK 35, ECJ, D8 and stable test signing. On parked hardware enable Galaxy A56 hotspot, connect the car, start QR pairing on car, scan with phone, confirm sharing, check battery/location and retry after expiry. Test permission denial and cancellation. These are physical tests still pending.

0.2.1-test: desktop per-session identity generation and TLS initialization passed; both APKs rebuilt/signed. Native camera, hotspot, update permission and installation on actual Android devices require a physical retest.

0.3.0-test: compiled both flavors with SDK 35 and verified APK signing. Real hardware: update both, open car dashboard, tap pairing and generate QR, scan and confirm; observe battery/location update and disconnect/reconnect while apps remain open. Test phone Maps command and permission denial. Do not assume background sync or cross-restart pairing.

### 0.4.1-test physical checklist
While parked, update both APKs over existing installations. Pair once, enable precise location and the two optional sharing switches in Companion, start navigation in Google Maps on the phone, lock phone, then verify car battery/location/notification text continue changing. Toggle hotspot off/on and reopen both apps; verify reconnect with the same endpoint. Observe weather and prayer cards, app inventory, stale GPS labels and disconnect. No full map or remote app launching claimed.

0.4.2-test: standalone TurnCue fixtures passed (Arabic and English turns, distance, straight, U-turn, unknown commands, destination text, contradictory commands). Both API 35 APKs compiled and their signatures matched both respective 0.4.1 packages. The prior notification text path was confirmed by Basel on his physical phone and head unit. The new arrow layout and regular notification wording still need a parked hardware test.

### 0.5.17-test parked acceptance
- Open the car APK without Companion: only the app link popup and its setup/exit controls should be available.
- Open connection settings, connect to the hotspot and scan a new QR while parked. After a valid packet the dashboard should unlock and the QR should disappear.
- Toggle the hotspot off and back on. Drive OS should lock after it detects a real link loss, then unlock on the saved session without requiring a reset. Android Back/home must still work.
- Pairing/settings are not presented inside the navigation PiP window; no PiP can be started from a disconnected dashboard.

### Installed release notes

For each release, add an UTF-8 user-facing changelog at
`app/src/main/assets/release-notes/<automotive or companion>/<versionName>.txt`.
Use the flavor's precise installed version name; never reuse an older file for a
new version. Include a short Arabic line per change. Both Gradle and the signed
command-line build package the common assets. Missing notes suppress the popup
instead of showing stale text.

Install the previous signed build, then upgrade in place without clearing data.
The Companion must show the new notes on its first foreground open, even with no
internet. On the car build, establish a local connection and a current stopped
GPS sample with navigation off, then confirm the notes appear. Moving, stale
speed, lost connection, active guidance, or PiP defer the dialog without marking
it read. Backgrounding before acknowledging should also defer it. Tap "تمام",
restart, and verify the same version does not show again. Install another update
and verify that version's notes show. No network clock is needed.

### Remembered phone and reconnect
- Pair once while the vehicle is parked. On the same hotspot, reopen both apps; the saved phone should reconnect without a QR.
- Tap the Companion notification's pause action and then resume from the app. The existing pairing must remain.
- Turn the hotspot off and back on, then try a changed local IP. Discovery must keep the existing authenticated pairing and cannot enroll a different screen.
- Use the explicit forget action to erase the phone's saved pairing; scan a new code only to enroll again or change the screen.
- `RetainedPairingTest`, `PairDiscoveryTest` and `CarLinkGateTest` cover lifecycle and protocol policy on the JVM. The physical restart / hotspot test is still required for the release.
