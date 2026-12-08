# Security and data handling

## Initial pairing spike
A user transfers the full enrollment string from the phone to the head unit by a trusted path. It includes a local address, certificate fingerprint and random one-time token. Treat it as a temporary secret: do not paste into chat, commit, include in screenshots or upload logs containing it. The receiver checks the pinned TLS server certificate; the phone checks the token before replying. The host accepts one connection in a limited enrollment window and configures per-read timeouts. The spike had no personal payloads; the subsequent source increment returns battery/charging and optional last-known location over the same authenticated link. Review location consent and transport handling again before any production release. No persistent trust or audited reconnect claims are made.

## Release requirements
- Separate per-device identity from temporary enrollment credentials; generate/store private keys with Android Keystore. Provide peer revocation before relying on persistent trust.
- Bind authenticated messages to a version and session. Restrict packet size, actions and request rate; reject unknown types and replay; bound retries and make cancellation effective.
- Feature-specific opt-in for contacts, location, media, calendar and notification content. Least privilege, local data, expiration, deletion and redacted exports.
- Guest/family mode must not disclose hidden data in text, widgets, alerts, logs or speech.
- Never publish keys, signing material or personal data. Keep CI token read-only except for deliberately scoped release publishing.
- Restrict preview/video on unknown or unsafe driving state; never bypass OS restrictions. Use test builds on a private network with no forwarding.

Report a suspected vulnerability privately to the repository owner without posting sensitive material in a public issue.
