# Architecture

## Baseline implementation
The first Android spike uses a single package and explicit host/client roles. The phone binds a local IPv4 interface, creates an Android Keystore RSA identity and a short-lived random enrollment token, and displays address, certificate SHA-256 fingerprint and token. The car connects on TCP 28473, pins that certificate, and sends a fixed-length token-bearing PING over TLS 1.2. The authenticated PONG completes the single diagnostic session. No personal data or remote commands are transmitted. This describes source behavior, not an observed hardware result.

## Current source increment
Two Gradle product flavors provide separate package IDs and roles. Diagnostics list Android-declared capabilities, not tested capabilities. The one-shot authenticated response can transfer real battery and charging values and, with permission, last-known location. Continuous sync, background reconnection and verified hardware behavior remain separate milestones.

## Target boundaries
- **Automotive**: dashboard, approved modes, car diagnostics, safe shortcuts; no vehicle control commands.
- **Companion**: permission broker, device signals, consent and pairing; sensitive data defaults off.
- **Shared core**: protocol versions, validated message schemas, state transition and freshness logic, typography/theme primitives. Add functional modules as their first use lands.
- **Transport**: Wi-Fi/hotspot first; BLE discovery and Wi-Fi Direct only after capability checks. Reconnecting a trusted peer is not the same as silently enrolling a new device.
- **Integration**: Android intents for navigation/app switching, standard permissions, explicit user consent. Never infer Google Maps ETA from a link or fill an absent signal with invented data.
- **Safety**: enforce restrictions at feature entry and in underlying playback/share services; unknown motion state remains restricted. No root, firmware changes or changes to ZLink.
- **Offline**: core local pairing and device functions require no backend. Internet-dependent data is visibly unavailable when disconnected.
