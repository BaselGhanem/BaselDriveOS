# Known limitations

- Initial spike uses one package and a manually copied pairing string. It does not persist trust, choose among networks, maintain a background link or reconnect automatically.
- Some head units do not expose the same capabilities their firmware reports; a hotspot may also isolate clients. Verify on the actual receiver before making claims.
- Google Maps intents can launch navigation, not guarantee synchronized active route, traffic or ETA values. No billable route API is enabled by this project baseline.
- Standard Android apps may not control the vendor Bluetooth phone service or other apps. Caller/notification access depends on consent, Android policy and sometimes roles/privileges.
- MediaProjection requires consent; secure surfaces and some audio may be blocked. Remote input and external-app split screen cannot be assumed.
- Old car units may have low RAM, limited GPU resources or aggressive background kills. Remain non-default launcher until compatibility is exercised.
- Vehicle motion and “safely parked” are not equivalent to GPS speed zero, losing Bluetooth, or a manually selected mode.
