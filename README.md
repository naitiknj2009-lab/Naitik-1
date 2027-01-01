# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.6.0 — automation foundation

The Android app includes:
- User-authorized Android MediaProjection capture and local frame analysis.
- Local import and validation of the simulator-trained JSON policy.
- Offline colour segmentation and ten-frame change-pattern tracking.
- A user-enabled Android AccessibilityService gesture bridge.
- Browser foreground gating, screen-bound coordinate checks, gesture-duration limits, rate limiting, and an emergency disarm control.
- No network calls, paid AI API, or root access.

**Important status:** v0.6.0 is not an autonomous player. The accessibility bridge is disarmed by default and no game strategy or visual state recognizer is connected to it. The current detector reports image-change patches, not confirmed enemies, towers, path tiles, coins, or lives. The Q-learning policy is trained only in an abstract simulator and is not connected to live gameplay. Do not expect this build to place towers or start waves automatically.

## Accessibility privacy and control

The user must explicitly enable the service in Android Accessibility Settings. The service only accepts gesture requests from the app's internal bridge, and gesture requests are blocked unless the bridge is explicitly armed by a future controller. It restricts gesture dispatch to supported browser packages, checks that the browser is foregrounded, bounds coordinates to the display, and rate-limits gestures. The emergency stop disarms the bridge. Screen capture remains separately user-authorized and can be stopped from the app or its foreground notification.

## Device target

- Android 10 (API 29) and newer
- No root required
- Offline frame analysis
- User must approve screen capture and accessibility access through Android system settings

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs simulator tests, trains/exports the simulator policy, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
