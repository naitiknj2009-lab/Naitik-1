# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.7.0 — game intelligence foundation

The Android app includes:
- User-authorized Android MediaProjection capture and local frame analysis.
- Local import and validation of the simulator-trained JSON policy.
- Offline colour segmentation and ten-frame change-pattern tracking.
- Bundled on-device Latin OCR to read visible text from captured frames.
- Heuristic HUD-value candidates only when a supported label and one number occur on the same OCR line.
- A user-enabled Android AccessibilityService gesture bridge with browser foreground gating, screen-bound coordinates, duration/rate limits, and emergency disarm.
- No root access and no app-initiated network requests for frame analysis or OCR.

**Important status:** v0.7.0 is not an autonomous player. OCR text and labelled numbers are evidence candidates, not verified coins/lives/wave values. The current colour and motion detectors do not identify enemies, towers, or path tiles. The Q-learning policy is trained only in an abstract simulator and is not connected to live gameplay. The gesture bridge remains disarmed by default and no game strategy calls it. This build does not automatically play.

## OCR and privacy

The OCR button processes the latest user-authorized screenshot locally with the bundled Latin text-recognition model. It reports recognised lines, screen positions, and tentative numeric candidates. It does not upload screenshots. Verify all candidates against the visible game because stylized HUD text, icons, animations, or OCR errors can produce incorrect readings.

## Accessibility privacy and control

The user must explicitly enable the service in Android Accessibility Settings. Gesture requests are blocked unless the internal bridge is explicitly armed by a future controller. The service restricts dispatch to supported browser packages, checks that the browser is foregrounded, bounds coordinates to the display, and rate-limits gestures. The emergency stop disarms the bridge. Screen capture remains separately user-authorized and can be stopped from the app or its foreground notification.

## Device target

- Android 10 (API 29) and newer
- No root required
- Local frame analysis and bundled OCR
- User must approve screen capture and accessibility access through Android system settings

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs simulator tests, trains/exports the simulator policy, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
