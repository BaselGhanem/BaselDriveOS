# Feature matrix

This is the baseline at the initial spike. “Source present” does not mean built or tested. Android capabilities advertised by a device are not verified functionality.

| Capability | Baseline | Evidence / dependency |
|---|---|---|
| Local Wi-Fi / hotspot | Spike source present | One IPv4 link and one TLS ping/pong attempt; needs build and two-device run |
| Pairing | Spike source present | Manual, short-lived, one-shot code; no persistent trust, revocation UI or reconnect claim |
| Build pipeline | Definition present | Verify exact run conclusion and artifact |
| Separate Automotive / Companion APKs | Flavor source present | Two package IDs declared; APK build unverified |
| Cockpit, Arabic/RTL, startup, customization | Not verified | Confirm actual builds and layout on head unit |
| Hardware diagnostics, permissions | Source present | Hardware declarations and optional location grant; not tested |
| BLE, Wi-Fi Direct, USB | Not started in spike | Receiver hardware/firmware and permissions vary |
| Battery, charging and location | Source present | Snapshot only; battery and charging from Android; last-known location permission-gated |
| Navigation/ETA | Not verified | Deep links do not return ETA |
| Contacts, call history, hands-free | Not started in spike | Explicit permission; system roles and receiver profile may restrict |
| Calendar, notifications, voice actions | Not started in spike | Consent and visibility restrictions; sensitive actions need confirmation |
| Apps, launchers and media controls | Not started in spike | Package visibility, HOME selection and app integration vary |
| Gallery, video, screen mirroring | Not started in spike | User-selected media, consent per screen-share session, reliable parked gate |
| Sakina and Basel Flix | Not started in spike | Prefer real deep links or installed app launch; video parked-only |
| Parking, routines, trip analytics, OBD2 | Not started in spike | Confirm parking reliably; OBD2 optional read-only hardware |
| Updates and signed releases | Not started in spike | APK and signer separately verified |
