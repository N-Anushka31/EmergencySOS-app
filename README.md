# Emergency SOS (Android)

Course: Basics of Operating Systems (AIC301A), Assignment 1, Part 2.

One tap on the big red SOS button sends an SMS with a Google Maps location link to the
saved emergency contacts. An optional call to 112 can be turned on in Settings.

## Features
### Innovative features (beyond a basic SOS button)
- **Live location tracking:** after the first alert, a foreground service sends a fresh location SMS every 2 minutes (5 times). Stop it any time from the notification.
- **Safe Walk timer (dead-man's switch):** set a timer for a risky journey. If you do not tap "I'm safe" before it ends (plus 30 s grace), the SOS is sent automatically.
- **Siren and flash strobe:** one tap plays the alarm at maximum volume and strobes the camera flash to attract attention.
- **Medical ID and battery level:** blood group, medical note and phone battery % are added to the SOS message so helpers have key information.
- **Nearby help and helplines:** shortcuts to the nearest police station, hospital and pharmacy on maps, and to Police (100), Ambulance (108) and Women Helpline (1091).

### Core features
- Home screen with large SOS button (tap, or shake the phone 3 times while the app is open)
- 5-second countdown with Cancel and Send now
- Emergency contacts: add, edit, delete (max 5), validation and duplicate check
- Alert history (Sent / Partially sent / Failed / Cancelled) with tap-to-open map
- Settings: custom SOS message, call 112 option, shake option
- Works offline for storage; sending needs mobile network for SMS

## Marking scheme mapping
| Marks | Component | Where in the code |
| --- | --- | --- |
| 2 | Problem statement | Report (emergency help in one tap) |
| 2 | Frontend | `res/layout/*.xml`, `ui/*Activity.kt`, adapters |
| 3 | Backend | `service/SosService.kt`, `service/SafeWalkService.kt`, `service/SosSender.kt`, `util/LocationHelper.kt`, `util/PermissionHelper.kt`, `util/ShakeDetector.kt`, `util/SirenController.kt`, `CountdownActivity.kt` |
| 3 | Database | `data/DatabaseHelper.kt` (SQLite: `contacts`, `sos_history`), `util/Prefs.kt` (SharedPreferences) |
| 5 | Deployment & output | Build APK (below), install, test, screenshots |

## OS concepts used (useful for the report / viva)
- Activity lifecycle and back stack (Intents between screens)
- Foreground services = background processes managed by the OS (`SosService`, `SafeWalkService`)
- Handler / message queue for timers and periodic live updates
- Hardware access through system services: AudioManager and MediaPlayer (siren), CameraManager (flash), BatteryManager
- Runtime permissions (SEND_SMS, location, CALL_PHONE, notifications) = OS access control
- System services via `getSystemService`: LocationManager, SmsManager, SensorManager, NotificationManager
- Local file/database storage in the app's private sandbox (SQLite + SharedPreferences)
- Android runs on the Linux kernel (links to Part 1 Linux course)

## How to build and run
Requirements: Android Studio (Koala 2024.1 or newer), internet for the first Gradle sync, JDK 17 (bundled with Android Studio).

1. Unzip the project.
2. Android Studio > File > Open > select the `EmergencySOS` folder. Click "Trust project".
3. Wait for Gradle sync to finish (first time downloads Gradle 8.7 and libraries, a few minutes).
4. If Android Studio asks to install SDK Platform 34, accept.
5. Run on an emulator (Device Manager > Create device > Pixel, API 34) or a real phone with USB debugging, then press the green Run button.

## Build the APK file
- Debug APK: Build > Build Bundle(s) / APK(s) > Build APK(s). File is at
  `app/build/outputs/apk/debug/app-debug.apk`. Copy it to a phone and install it.
- Release APK: Build > Generate Signed Bundle / APK > APK > create a keystore > release.

## Testing
Real phone (best): add your friend's number, press SOS, check the SMS arrives (normal SMS charges apply).
Emulator: start two emulators (e.g. ports 5554 and 5556). In emulator 1 add contact `5556` and press SOS.
The SMS shows up in the Messages app of emulator 2. Set the location with Extended controls (... button) > Location.
Calls to 112 are not meaningful on an emulator, so test that option on a real phone only if you must.

## Test cases
1. SOS with contacts saved: countdown, then SMS sent, history shows Sent
2. Cancel during countdown: no SMS, history shows Cancelled
3. SOS with no contacts: message asks to add a contact
4. Deny permissions: dialog explains and links to settings, no crash
5. Location off: dialog offers Turn on / Send without location
6. Restart phone: contacts and history remain
7. Invalid or duplicate phone number: error shown in the dialog
8. Safe Walk: set 1 minute and do nothing, then after about 90 s the SOS SMS is sent
9. Safe Walk: set 1 minute, tap "I'm safe", no SMS is sent
10. Live tracking: after SOS, live update SMS arrive every 2 minutes; "Stop tracking" in the notification stops them
11. Siren: tap Siren, alarm sounds and flash blinks (flash only on a real phone); tap Stop siren
12. Medical ID: save blood group in Settings, the SOS SMS contains it
13. Nearby help: each entry opens maps or the dialer

## Added features in this enhanced build

- **Smart Fake Call Escape:** create a local simulated incoming-call screen with a custom caller label and immediate / 30-second / 1-minute / 5-minute ring delay. It does not place a real call or contact anyone. It stops automatically after 45 seconds and cleans up ringtone/vibration when closed.
- **Emergency QR Identity Card:** generate an offline QR code containing the name entered on the screen, blood group, medical notes and saved emergency contact names/numbers. The QR is generated locally; nothing is uploaded. Anyone who scans or photographs the QR can read its contents, so display/share it only if comfortable.

### Important testing notes
- Test Fake Call on a physical device for ringtone and vibration behavior. Do Not Disturb, silent mode, battery restrictions and device settings may suppress sound/vibration.
- Test the Emergency QR using a second phone's camera/QR scanner. Confirm that the encoded medical details and contact numbers are correct before sharing it.
- This remains a safety-assistance app, not a replacement for emergency services. Verify local helpline numbers and permissions on the target device.

## Project structure for further app development

- `ui/` — Android screens (activities) and screen interactions.
- `service/` — foreground services for SOS and Safe Walk workflows.
- `data/` — SQLite database and data models.
- `util/` — permissions, preferences, location, shake detection and siren helpers.
- `res/layout/` — XML layouts; view binding is enabled in `app/build.gradle.kts`.

The new QR generator uses ZXing Core (`com.google.zxing:core:3.5.3`). Gradle must have internet access on the first sync to download this dependency. Open the `EmergencySOS` project folder in Android Studio with JDK 17 and Android SDK 34 installed.
