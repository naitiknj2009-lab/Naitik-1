# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.8.1 — HUD tracking and automated tests

The Android app includes:
- User-authorized Android MediaProjection capture and local frame analysis.
- Local import and validation of the simulator-trained JSON policy.
- Offline colour segmentation and ten-frame change-pattern tracking.
- Bundled on-device Latin OCR every five seconds while capture is active.
- Heuristic numeric candidates when a supported label and one number occur on the same OCR line.
- Temporal HUD-field tracking that tolerates changing values but requires repeated detections near the same screen position.
- A user-enabled Android AccessibilityService gesture bridge with browser foreground gating, screen-bound coordinates, duration/rate limits, and emergency disarm.
- JVM unit tests for HUD tracking and Python tests for the simulator.

**Important status:** v0.8.1 is not an autonomous player. OCR text and labelled numbers are evidence candidates, not verified coins/lives/wave values. The current colour and motion detectors do not identify enemies, towers, or path tiles. The Q-learning policy is trained only in an abstract simulator and is not connected to live gameplay. The gesture bridge remains disarmed by default and no game strategy calls it. This build does not automatically play.

## HUD tracking

The tracker keeps a short in-memory history while screen capture runs. It tracks a field when it is detected in three consecutive OCR samples near the same screen position. The numeric value may change between samples, which is expected for coins and score. A missing detection or large position shift breaks the tracking streak. This establishes recurring text location only; it does not prove the OCR value or semantic label is correct. History resets when the capture service restarts.

## OCR and privacy

While screen capture is active, the service periodically processes the latest user-authorized screenshot locally with the bundled Latin text-recognition model. It stores the latest recognised lines, screen positions, and tentative numeric candidates locally for display when the app is reopened. It does not upload screenshots. Verify candidates against the visible game because stylized HUD text, icons, animations, or OCR errors can produce incorrect readings.

## Accessibility privacy and control

The user must explicitly enable the service in Android Accessibility Settings. Gesture requests are blocked unless a future controller explicitly arms the bridge. The service restricts dispatch to supported browser packages, checks that the browser is foregrounded, bounds coordinates to the display, and rate-limits gestures. The emergency stop disarms the bridge. Screen capture remains separately user-authorized and can be stopped from the app or its foreground notification.

## Device target

- Android 10 (API 29) and newer
- No root required
- Local frame analysis and bundled OCR
- User must approve screen capture and accessibility access through Android system settings

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs Python simulator tests, Android JVM unit tests, policy training/evaluation, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
