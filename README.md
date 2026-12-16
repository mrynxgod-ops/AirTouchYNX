# AirTouch

AirTouch is an Android camera-cutout shortcut app inspired by notch-touch utilities.

## Current build (0.2.0)
- Invisible touch target positioned at the top-center camera cutout area.
- Single tap, double tap, long press, swipe left and swipe right detection.
- Editable action mapping for each gesture.
- Actions: flashlight, screenshot, Home, Back, Recents, media play/pause.
- Accessibility overlay; no camera preview or continuous camera use.

## Setup
1. Install the debug APK on a physical Android phone.
2. Open AirTouch and grant Camera permission if you want to use the flashlight action.
3. Open Android Accessibility settings from AirTouch.
4. Enable **AirTouch Notch Actions**.
5. Return to AirTouch and configure each gesture.
6. Touch the camera cutout area to trigger the selected action.

## Device calibration
The first implementation uses a centered 76dp × 42dp touch zone at the top edge. Camera cutout positions vary by phone and display settings. If the touch zone misses the camera hole on a particular device, position/size calibration is the next device-specific improvement.

## Android notes
- Accessibility service activation is user-controlled and required for the overlay to work over other apps.
- Screenshot, navigation and other global actions are performed through Android AccessibilityService APIs.
- Flashlight availability depends on the phone hardware and camera permission.
- Android may restrict or alter behavior for some actions depending on OS version and OEM customizations.

## Build
GitHub Actions builds the debug APK on pushes to main. Open the repository's Actions tab, open the latest successful Android CI run, and download the **AirTouch-debug** artifact.

## License
MIT
