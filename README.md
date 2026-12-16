# AirTouch

AirTouch is an Android gesture-control prototype built with Kotlin and Jetpack Compose.

## Current prototype (0.1.0)
- Front-camera preview after explicit camera permission.
- Live proximity sensor near/far readings.
- No account or paid API required.
- Android 9+ (minSdk 28).

## Build
Open this repository in Android Studio, allow Gradle sync, then run the `app` configuration on a physical Android device. Camera and proximity sensor behavior should be tested on-device; an emulator may not expose a proximity sensor.

## Current limitations
This first prototype only previews the camera while AirTouch is visible. It does not yet classify hand gestures, run camera recognition over other apps, or perform system actions. Later versions will add on-device hand landmark recognition, editable gesture-to-action mappings, and a foreground camera service where Android permits it. Android may restrict camera access while another app owns the camera or while the screen is off. Camera privacy indicators and an ongoing notification must remain visible for any background camera session.

## Planned gestures
One finger, two fingers, three fingers, open palm, fist, thumbs up, thumbs down, OK sign, shaka, and pinch.

## License
MIT
