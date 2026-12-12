# Basel Camera Lab
Independent Android test package; the existing BaselDriveOS app, downloads and launcher are unchanged.

- Test only parked, outside reverse. The manual parked acknowledgement is not vehicle-state detection.
- Tests public Camera2/Camera1 separately, lists USB Video Class devices as diagnostics only, and offers standard stock camera actions. Does not call vendor/private activities; look at a vendor's own AV IN preview separately if needed.
- Open a visible source, verify it really shows the rear of the car, and capture the live preview as JPEG or record up to 30 seconds of silent MP4. Saves to local MediaStore when possible, with an app-private fallback and Storage Access Framework export. No network, audio recording, root, special permissions, or changes to head unit/car settings.
- The APK is test-signed. Its build and signature were verified; runtime preview, rear camera availability and recording are unverified on the actual head unit.
- Source build: Android 35 android.jar, 35 SDK build-tools, Java compiler (JDK or ECJ), zip and a local signing keystore. Example variable names are documented in build.sh. Do not publish the keystore.
