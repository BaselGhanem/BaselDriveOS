# BaselDriveOS

Independent Android phone-to-head-unit companion, outside ZLink. No Firebase or cloud relay required.

## Milestone 1: authenticated local connection
- One Android APK with phone and car roles, detected or selected explicitly.
- Test both devices on the same Wi-Fi/hotspot first; then validate Wi-Fi Direct on the actual head unit. Bluetooth hands-free remains the system's call route where supported.
- Explicit device pairing, authenticated encrypted transport, revocation, connection status and automatic reconnect only for trusted devices.
- First test: exchange a harmless status/ping message; confirm reconnect and disconnection.

## Later milestones
- Contacts and calls through supported Android APIs and user-granted permissions; verify head-unit Bluetooth hands-free routing independently.
- Gallery selected by phone owner; transfer over local encrypted link. Screen sharing requires Android MediaProjection consent per session; arbitrary remote application control is not guaranteed.
- Parked-only gallery, video, app mirroring and distracting interactions. Driving mode offers only safe, large controls. No bypass of platform safety restrictions.
- Premium adaptive Arabic dashboard, Almarai typography, independent modules for maps, Sakinah and media.

## Status
Architecture initialized; hardware compatibility, APK build and physical pairing not yet verified.
