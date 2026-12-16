## 0.5.27-test - Car / 0.5.15-test - Companion
- Added a persistent, visible trip-recordings mute next to the battery on the dashboard. Navigation audio is unchanged.
- Parked and preview cards now visibly turn in 3D, beginning within a few seconds; driving essentials remain still.

## 0.5.26-test - Car / 0.5.14-test - Companion
- Articles open with dashboard navigation active: the wide reader leaves the main maneuver area visible, and a narrow reader carries a live guidance strip.
- Added a persistent vehicle settings mute for personal trip recordings only.
- Gave the cockpit cards distinct colors and subtle alternate faces for real clock, weather and prayer information. Auto flips run when parked or in the demo, never on speed, maneuver or ETA.
- Manual update checks request a fresh manifest. Both versions include offline release notes.

## 0.5.25-test - Car / 0.5.13-test - Companion
- Redesigned the news reader with a fixed close control, source header and larger title. Reading does not depend on vehicle speed; navigation guidance and Sakinah retain priority.
- Added coordinated, distinct Automotive and Companion launcher icons.

## 0.5.24-test - Car / 0.5.12-test - Companion
- Tap the moving text of a specific Jordan headline to open that article from the original Alwakeel page in an in-app popup. The car requires a fresh stopped-speed signal and no ongoing navigation, and closes the article if that stops being true.
- The phone's car preview demonstrates the same interaction with clearly marked fictional news, with no network needed.
- The installed versions include exact offline release notes. Each flavor shows them on first eligible opening after updating and remembers acknowledgment for that installed version.
- Both APKs use the existing compatible upgrade signature. Physical car screen and phone were not tested.

## 0.5.23-test - Car / 0.5.11-test - Companion
- Sakinah and the news ticker now share their Almarai type, pale teal color, size and header treatment. Verses stay synchronized to the recitation rather than looping independently.
- Replaced generic encouragement with 24 short original day/night jokes. The car rotates the jokes every 45 seconds and rechecks the curated project feed hourly; no live X feed or credentials.
- APK signatures match the existing upgrade key; no physical car screen or phone test.

## 0.5.22-test - Car
- The Jordan headlines now run as one continuous rightward Arabic crawl, with a separator between stories. When fresh headlines arrive, they follow the ones already on screen.
- Check the official RSS once a minute, reusing the cached copy on HTTP 304 and backing off on errors. Sakinah retains full priority while playing. Reduced-motion mode rotates still headlines.
- Signed automotive build, live RSS/304, and timing and scroll regressions checked. Physical display remains unverified. Companion 0.5.10 is unchanged.

## 0.5.10-test - Companion
- A dedicated Car Screen Preview button opens a landscape cockpit demo without a vehicle, network, location or pairing.
- Reuses the native 0.5.21 car dashboard and settings; inspect the home screen, animated turns with a sample ETA and delay, silent Sakinah text, and settings tabs. Values and headlines are explicitly fictional, and car actions are simulated or disabled.
- Verified signed phone build plus fixture and regression tests. The 0.5.21 automotive download is unchanged.

## 0.5.21-test - Car
- The shared top strip shows the latest Jordan headlines from Alwakeel's public RSS (local news, parliament, and local economy), ordered as published and refreshed every 15 minutes. Cached headlines are used for at most six hours.
- Arabic headlines rotate and move gently if wider than the available space; reduce motion disables panning. Removed the live-sync chip to give the strip more room.
- Sakinah always wins while playing, including seeking, buffering or gaps without a timed verse. Pause or stop returns the strip to news.
- Direct feed, header priority, Sakinah script, and signed automotive build verified; physical display not tested. Companion remains 0.5.9-test.

## 0.5.20-test - Car and 0.5.9-test - Companion
- One car settings workspace with pairing, updates, inline diagnostics, and confirmed disconnect tabs.
- Larger high-position maneuver instructions; removed local-time and phone-navigation headings and the stale arrival caption. The ETA still never indicates confirmed arrival.
- Personalized dashboard jokes rotate every 45 seconds. A gentle transition is allowed only while stopped with no navigation running.
- Two optional private Companion recordings for departure and arrival. Car plays arrival only on explicit, recent Maps navigation confirmation after a previously observed route. No arrival from a zero ETA, stopping or a disconnected phone. If Maps does not send recognizable confirmation, there is no arrival sound.
- Both APKs signed and regression-tested. Physical head unit and Maps arrival/audio are not verified.

## 0.5.19-test - Car
- Full-viewport connection workspace with large instructions, a wide scan stage, and a connected illustration when a pairing is already live.
- Opening pairing on an unpaired car starts the QR session. The QR has crisp integer-sized modules, a standard white quiet zone, and a countdown to its existing two-minute expiry. It disappears on connection or expiry.
- Existing pairings and the encrypted protocol are preserved. Starting over with a paired phone still requires confirmation. Companion build unchanged.
- Signed automotive build; QR decoding checked at four pixel sizes plus regressions. Physical head-unit and camera testing remains.

## 0.5.18-test - Car
- Enlarged current and initial arrival estimates. The entire difference tile is hidden until the ETA changes. Removed the secondary estimate caption and day/night heading.
- Larger unframed rotating encouragement; expanded local clock, date and weather typography.
- Five distinct scenes follow the next prayer, with name, time and a compact remaining-time line. No changes to prayer calculation, pairing, Companion or navigation cues.
- Oversized transparent speed counter in both dashboard and navigation; a brief slide on changed live readings, with still zero and clear stale/unknown states.
- Signed automotive build and 14 JVM suites checked. Physical display should be checked while parked.

## 0.5.17-test - Car
- Redesigned car connection settings with distinct hotspot and QR panels, large controls and live connection state.
- Drive OS dashboard controls are inaccessible until a verified Companion packet arrives; disconnect returns the full app to the link popup or the active pairing page. Android Back/exit and Wi-Fi settings remain available.
- Saved pairing and the transport are unchanged. Resetting a saved pairing now asks first. Companion build is unchanged.
- Locally built and signed against SDK 35. Physical head-unit layout and pairing must be checked while parked.

## 0.5.16-test - Car
- Brief subtle arrow accent on maneuver changes only; no animation cycle and no PiP animation.

## 0.5.15-test - Car
- Lumen Path V2: steady navigation glyphs with luminous cores, clearer curve/turn silhouettes, and restrained branches for keep/exit cues.

## 0.5.14-test - Car
- New launcher artwork with adaptive and legacy resources.
- Apps lists only working, registered integrations; no raw phone app inventory.

## 0.5.13-test - Car
- Keep-left/right remains the primary lane maneuver even at a distance.
- Larger navigation card and separate countdown, current ETA, original ETA and difference fields.
- Quiet local day/night prompts change every 15 minutes. Removed duplicate navigation shortcut.

## 0.5.12-test — Larger Sakinah text
- Increase car header ayah text from 17 to 26 sp, keeping the existing header height and recitation timing. Font metrics fit Uthmani diacritics without extending the navigation header. Companion unchanged.

## 0.5.11-test — Animated Sakinah header
- Car only. Long verses move through a clipped right-to-left header viewport using the same Qatami verse timings and audio position as Sakinah, not guessed word timings. Short verses that fit stay centered.
- Pause, buffering, track switches and seeking clear stale text. There are no changes to pairing, navigation or Companion.

## 0.5.10-test — Sakinah in the car dashboard
- Car only. Open Apps → Sakinah inside Basel Drive, start recitation, and return to the dashboard. The header reflects the current verse from the same player only while timing and playback are available. Long text is a preview; open the player for the complete verse. The existing standalone Sakinah shortcut remains. No pairing or Companion changes.

## 0.5.9-test - Arrival countdown and speed freshness

- Keep a recent fix as a clearly labeled last reading for up to 10 seconds from its measurement, with no live speed arc. Show a dash plus stopped only for fresh GPS zero; otherwise show unavailable when the fix expires.

- Show a large, explicitly estimated countdown with seconds and keep maneuver distance next to the arrow, not on the arrival card. Track the first ETA and show how many minutes the current ETA moved since then. Store the latest trip estimates locally on the car, not on a server.

## 0.5.8-test - Early red cue and distance-qualified guidance

- Show red from 50 m, holding briefly on small distance jitter, without moving the actual “turn now” threshold from 25 m.
- Optional personal recordings for the exact 150 m and 100 m distance prefixes; use local Arabic speech with the measured distance when available, and never omit the prefix to give an early naked turn. Existing turn recordings and pairing remain in place.
- Replace the guidance header with a compact speedometer; leave the arrow, distance and upcoming maneuver visible.
- Update both devices for the new recording slots.

## 0.5.7-test - Recognize explicit slip-road exits

- Recognize Google Maps directions such as “Take the slip road on the right,” without guessing a side from a road name or other text.
- Continue straight while the exit is distant and preview the actual exit as before. Only the car APK needs updating for this issue.

## 0.5.6-test - Personal navigation voice, cockpit audio, PiP and FM

- Record optional navigation prompts on the phone and transfer them only to the paired car. Recordings are kept on-device; an installed offline Arabic voice can cover missing clips.
- Request Android media volume changes and show the system volume indicator; retain the side controls when head-unit firmware does not expose its volume through Android.
- Keep live guidance in Android's compact picture-in-picture window from Home during a trip, if the head unit supports it.
- Launch the chosen native FM receiver from the cockpit; presets and tuning remain in the radio app.

## 0.5.5-test - Saved pairing recovery

- Keep the existing pairing credentials across IP changes and retry automatically. Recover the car address via authenticated local discovery, then enforce the existing TLS fingerprint before sending any data.
- Both APKs are required for IP recovery; no new pairing permissions.

## 0.4.0-test
- Native cockpit and Companion dashboards, bundled Almarai, original vehicle artwork, real connection and battery indicators, GPS gauge, audio control, Sakina shortcut where installed, and existing signed updater.

# Changelog

## Unreleased
- Add Automotive and Companion build flavors with independent package IDs.
- Add capability declarations to diagnostics and a permission-gated phone snapshot to the encrypted local exchange.
- Configure CI to assemble both APKs and run tests and lint. Compilation result and physical-device tests remain unverified.

## Initial source baseline (not a release)
- `286246b`: architecture and local pairing milestone.
- `26579e1`: native Android local encrypted pairing spike.
- `fdf5fcc`: initial Android debug build workflow definition.

A source commit is not a signed or tested APK release. Add version, APK names, signer status, test results and limitations when publishing an actual release.


## 0.1.0-test build evidence (2026-12-08)
Both APKs locally compiled against API 35, packaged and signature-verified (min API 23), published under downloads/0.1.0-test. The public downloads matched local binaries byte-for-byte. CI runs not observed; no physical-device connectivity or actual data synchronization has been verified yet.

## 0.2.0-test
- Guided, branded native Arabic onboarding; adaptive two-column automotive layout.
- Reverse pairing: car displays QR; phone scans, explicitly approves sharing, and transmits snapshot over pinned TLS. No long code typing.
- Prefer car Wi-Fi IPv4 address for the hotspot topology. No automatic reconnection yet.
- Both APKs compiled locally with SDK 35, stable test key; camera/hotspot require physical validation.

## 0.2.1-test
- Address embedded AndroidKeyStore ProviderException by using a per-session software RSA identity with the same pinned TLS and 128-bit pairing token.
- Built-in update check, download, SHA-256 verification, package/version/signature validation and Android installation confirmation. No installation security bypass; allow installation from the app once where required.

## 0.3.0-test
- Native automotive dashboard: live clock/date, real phone battery/charging, phone GPS availability, age and speed if provided by a recent location fix.
- Pinned TLS session now exchanges snapshots every four seconds; reconnects to the same car IP and certificate while the foreground apps and session remain alive. A fresh QR is required after restarting the car app or changing its IP; persistent trusted pairing across restarts is not yet implemented.
- Navigation shortcut explicitly asks the connected phone to open Google Maps, not the screen's local Maps. Screen mirroring/routing is not implemented. Foreground location updates pause when Companion goes into the background.
- Both APKs compiled and signed. Real device dashboard/continuous sync validation pending.

## 0.4.1-test
- Companion location foreground service keeps sharing over the paired TLS connection while Maps is open or phone is locked; reconnects to known endpoint.
- Persist paired car identity and token in the app sandbox; the first upgrade needs one new pairing. A changed hotspot IP may still need a new QR.
- Opt-in Maps navigation notification text and installed phone launcher app names. No remote app launch, full map rendering or turn-by-turn guarantee.
- Weather from Open-Meteo using coarse grid and explicit Amman fallback; offline approximate prayer times and countdown. Cached/expired weather is labeled.
- Both APKs compiled and verified with prior test signing certificate; Galaxy and head-unit validation pending.

## 0.4.2-test
- Display a large maneuver arrow in place of the speed display during an explicitly recognized Google Maps notification. Distance is shown only if explicitly available. Restore speed when no current maneuver is recognized or the phone disconnects, preserving the original notification text.
- Add a direct Google Maps guidance control to the Companion dashboard. The existing opt-in and Android notification-access permission stay in effect.
- No Google API, screen GPS, root access, firmware change or paid service. Parsing is limited to clear Arabic and English notification wording.

## 0.4.3-test — startup repair
- Withdrawn 0.4.2 had a relative launch activity name that Android expanded under the flavor application ID, not the actual class package. Both 0.4.3 APKs declare the full class name. Same app IDs and signing as before, so install directly over 0.4.2 without removing local settings or pairing.
- Maneuver arrows and Companion settings are unchanged from the intended 0.4.2 scope; app launching from the car list remains separate.

## 0.4.4-test — Automotive permissions separated
- The car display only receives navigation guidance over the authenticated connection. Notification access, location and camera permissions, and Companion runtime services are now declared in the phone flavor only. The car release keeps its application ID, signing certificate, QR pairing and navigation cues.
- Existing Companion 0.4.3 is unchanged. Automotive 0.4.4 was compiled and checked for launcher class, signer, and its three declared permissions. No Play Protect verdict or physical installation is assumed.

## 0.4.5-test — dashboard and next-turn details
- Separate normal, slight, sharp, keep, and side-specific merge or exit cues, as well as straight, U-turn, and roundabout. Directional drawing is explicitly LTR regardless of the display language. Generic or unsupported wording does not invent a side or exit number.
- Keep real phone speed visible during a maneuver. The remaining card replaces the phone-location status card and shows ETA/remaining only when the navigation text explicitly labels it. No traffic database, speed-limit lookup or camera alert source has been added.
- Add persistent volume controls, second-by-second clock, Arabic month names such as ديسمبر, compact battery glyph and weather glyphs based on the existing weather feed's code and daylight flag.
- 0.4.5 is car-only. Reuses the 0.4.4 car permission profile, the established signing certificate and the existing Companion 0.4.3. Parser fixtures and launcher/manifest checks passed; visual behavior remains unverified on physical hardware.

## 0.4.6-test
- Larger, responsive pairing QR with a higher-resolution QR bitmap; payload, quiet zone and pairing behavior unchanged.
- Short, non-looping arrival animation only when a recognized maneuver changes. Honors Android's disabled-animation setting; repeated snapshots and distance changes do not replay it.
- ETA remains limited to what Companion receives from the Google Maps navigation notification. No paid road data or location scraping added.

## 0.4.7-test
- Gentle, localized arrow sheen while the navigation cue is visible, honoring the system animation preference and stopping with the UI. The maneuver, speed and distance remain still and readable.
- A steady amber cue and text indicate a non-straight maneuver at 120 meters or closer, only using an explicit distance to the maneuver. Continuous motion is limited to the interior accent; no flashing. Unknown/ambiguous units do not generate an alert.
- Retains the larger QR from 0.4.6. Direction, unit normalization, near/far thresholds, APK identity, signature and role permissions checked; on-device motion and timing pending.

## 0.4.8-test
- Reapply immersive mode when the car activity resumes or regains focus. Supported system bars reveal transiently with the Android edge gesture; no persistent overlay or OS settings change. Includes modern and legacy Android paths.
- Display arrival times such as `Arrive 5:48 pm` in the dedicated trip card. Remove a standalone duplicate from the maneuver card. Show explicit remaining values if present, otherwise a clearly estimated number of minutes from the arrival time and local clock. A separate next-maneuver distance is never labeled total route distance.
- Parser tests include the exact reported arrival format, next-exit format, time conversion and rejecting an expired ETA. Build, launch component, permission profile and signer verified; physical overlay behavior remains untested.

## 0.4.9-test
- Automotive Motion Cockpit: animated schematic exit card, legible maneuver distance, staggered dashboard panels, button and dialog transitions, setup entrance and smooth speed arc. An unqualified exit never highlights either branch. Fullscreen, ETA and the phone build are unchanged.
- Signed Automotive APK built and verified; parser fixtures passed. Physical head-unit rendering has not been tested.

## 0.5.0-test
- Continuous path-tracing motion on each maneuver, with a legible static direction under the moving trace. No flashing. Green at distance, amber from 120 m and red at 25 m or on an explicit “now” cue. Straight stays green.
- The car shows a compact second maneuver only when the notification provides an explicit “then” instruction. Companion, immersive mode and ETA remain unchanged. Signed build and parser tests passed; actual car screen not yet tested.

## 0.5.1-test
- Draws the maneuver contour itself from the start, then builds both arrowhead wings. Holds the built shape before a gentle reset. No moving highlight painted over a static arrow. Near and immediate maneuvers keep an underlying steady reference.
- Timings, parser and signed APK verified. Physical head-unit testing not performed.

## 0.5.2-test
- Home and Work are configured from an exact address or pin on the phone. Only availability flags travel over the paired TLS link. On-device shortcuts are hidden during an active trip; foreground Companion opens Google Maps, background Companion uses an optional time-limited confirmation notification. No Google account data extraction.
- A nonmodal, ornate Thuluth-titled riding prayer card appears once on an idle-to-active trip transition without covering the turn, speed, or ETA.
- Signed APKs and trip/destination test cases pass; physical car/phone testing is pending.

## 0.5.3-test
- Above 300 m show continue as the current instruction and the actual turn as an upcoming preview. Keep amber and red labels consistent with the arrow, and tolerate a short distance dropout for the same turn. Show a newly drawn roundabout ring with exit number only when available. Companion unchanged.
- Navigation regression fixtures and signed Android package checks passed. No head-unit hardware test.

## 0.5.4-test
- Keep the navigation card visible when the active trip briefly loses its maneuver or phone connection. Show the reason instead of an obsolete arrow; display the speed-only card after stable idle observations. Restore guidance automatically as soon as a fresh cue arrives. Companion unchanged.
- Navigation continuity tests and APK signing passed. Physical head-unit connection is not verified.