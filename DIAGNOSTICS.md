# Diagnostics

Distinguish **Declared**, **Permission required**, **Restricted/privileged**, **Not tested**, **Failed in test**, and **Verified on hardware**. API presence, a manifest flag or a Bluetooth icon alone does not prove functionality.

| Check | Useful evidence |
|---|---|
| Device and display | Model/API, ABI, resolution/density/orientation and available RAM/storage, with personal identifiers omitted |
| Local connectivity | Both endpoints on compatible local IPv4; authenticated ping/pong with exact APK revision |
| Wi-Fi Direct and Bluetooth | Feature declaration, permission, discovery, pair and exchange test; HFP audio call routed on the actual unit |
| Sensors and audio | Feature declaration followed by time-stamped location, mic capture and speaker playback checks with permission |
| App and launcher | Resolve permitted package/deep link, launch manually, validate coexistence with ZLink |
| Media and notifications | Supported playback state/action; explicitly authorized notification listener, redaction and disconnect behavior |
| Background policies | Test screen off, app standby and actual head-unit sleep/wake; characterize OEM kills rather than disabling protections globally |

Before exporting reports, redact identity, addresses, pairing codes, locations, recent calls and notification text. A diagnostic should describe the observation, not silently fix system settings.
