# Known limitations

- Initial spike uses one package and a manually copied pairing string. It does not persist trust, choose among networks, maintain a background link or reconnect automatically.
- Some head units do not expose the same capabilities their firmware reports; a hotspot may also isolate clients. Verify on the actual receiver before making claims.
- Google Maps intents can launch navigation, not guarantee synchronized active route, traffic or ETA values. No billable route API is enabled by this project baseline.
- Standard Android apps may not control the vendor Bluetooth phone service or other apps. Caller/notification access depends on consent, Android policy and sometimes roles/privileges.
- MediaProjection requires consent; secure surfaces and some audio may be blocked. Remote input and external-app split screen cannot be assumed.
- Old car units may have low RAM, limited GPU resources or aggressive background kills. Remain non-default launcher until compatibility is exercised.
- Vehicle motion and “safely parked” are not equivalent to GPS speed zero, losing Bluetooth, or a manually selected mode.


## Actual vehicle network topology
Basel confirmed the head unit connects to the internet exclusively through the Galaxy A56's mobile hotspot, not a separate Wi-Fi router. Make this the primary pairing/discovery topology; route to the hotspot gateway or discover the phone's tethering interface rather than assuming the first private IPv4 address is correct. Verify phone-to-head-unit reachability on the real hardware. Keep local communication independent from cellular internet availability. Short APK landing page: https://baselghanem.github.io/BaselDriveOS/ (update links with each verified release).

### Physical head unit 2026-12-08
Rockchip CC6, API 28 (reported release string 16 is inconsistent), 32-bit ARM, four cores, 1280×720 landscape at 160 dpi. The car displayed ProviderException before QR generation in 0.2.0. Replace AndroidKeyStore-generated pairing key with fresh, in-memory RSA-2048 X.509 identity per session, pinned in the QR; no private key is serialized. Desktop identity generation and TLS initialization passed. Physical compatibility retest pending.

### 0.4.1-test
- Android can terminate the phone service; reopen Companion to restart after force-stop/reboot. Actual hotspot IP changes require a new QR; persistent reconnection has not been verified on the head unit.
- Maps navigation depends on the ongoing notification text provided by Google Maps and explicit notification access. Does not mirror map tiles, route geometry or traffic.
- Phone app inventory is opt-in and read-only. Weather requires internet; prayer times are approximate calculations, not an official timetable.
