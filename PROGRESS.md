## 0.4.0-test
Both redesigned APKs compiled, signed and verified with same test certificate as 0.3.0. Device rendering and update/pairing regression testing pending. Voice, weather, live routing/ETA, notification, calls and gallery not implemented.

# Progress

Track the implementation and verification separately. A repository commit proves only source availability.

- Initial Android protocol spike in commit `26579e1`: one app with host and test roles, short-lived pairing code, TLS 1.2, and ping/pong over local IPv4. Source inspection is not a compile or hardware test.
- Initial GitHub Actions build definition in `fdf5fcc`: workflow configured. A configured workflow is not proof of a green run or downloadable artifact.
- The source now defines Automotive and Companion Gradle flavors (separate package IDs), exposes hardware declarations in diagnostics, and returns actual battery/charging and an optional last-known location in the encrypted response. These changes have not been compiled or run on the hardware in this baseline.
- Immediate next threshold: independently installed Automotive and Companion apps; reliable local pairing, real capability diagnostics and observable connection state.
- No physical head-unit or Samsung Galaxy A56 result is recorded in this baseline. No production-readiness or overall completion percentage is claimed.

See [feature matrix](FEATURE_MATRIX.md) and [test plan](TESTING.md). Update this file with exact build/run links, installed version and device results as evidence arrives.


## 0.1.0-test build evidence (2026-12-08)
Both APKs locally compiled against API 35, packaged and signature-verified (min API 23), published under downloads/0.1.0-test. The public downloads matched local binaries byte-for-byte. CI runs not observed; no physical-device connectivity or actual data synchronization has been verified yet.

### 0.2.0-test
Guided onboarding and QR pairing implemented and locally compiled for both flavors. Physical QR scan, hotspot routing and snapshot receipt pending. Main download link is the official BaselDriveOS GitHub Pages root. The dashboard and other planned features are not completed.

0.2.1-test: first real device reported ProviderException on QR generation; compatibility path implemented with ephemeral certificate, and built-in updater implemented. Both APKs compiled and signed, physical retest pending.

### Physical confirmation — 2026-12-08
Rockchip CC6 (API 28), connected to the Galaxy A56 hotspot: user confirmed secure QR pairing by screenshot showing successful encrypted connection, phone battery and recent permitted location. Continuous sync, persistent trust and reconnect remain pending. No coordinates retained in public documentation.

0.3.0-test: Native dashboard and continuous foreground session implemented and compiled; physical retest required. In-session automatic reconnect to same IP only; persistent pairing and background synchronization remain pending. Local Maps removed in favor of a phone-side launch request.
