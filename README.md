# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.8.0 — temporal HUD candidate estimation

The Android app includes:
- User-authorized Android MediaProjection capture and local frame analysis.
- Local import and validation of the simulator-trained JSON policy.
- Offline colour segmentation and ten-frame change-pattern tracking.
- Bundled on-device Latin OCR that automatically processes a frame every five seconds while capture is active, plus a manual read-now control.
- Heuristic HUD-value candidates only when a supported label and one number occur on the same OCR line.
- A user-enabled Android AccessibilityService gesture bridge with browser foreground gating, screen-bound coordinates, duration/rate limits, and emergency disarm.
- No root access and no app-initiated network requests for frame analysis or OCR.

**Important status:** v0.8.0 is not an autonomous player. OCR text and labelled numbers are evidence candidates, not verified coins/lives/wave values. The current colour and motion detectors do not identify enemies, towers, or path tiles. The Q-learning policy is trained only in an abstract simulator and is not connected to live gameplay. The gesture bridge remains disarmed by default and no game strategy calls it. This build does not automatically play.

## OCR and temporal state estimation\n\nThe temporal tracker keeps a short in-memory history while the capture service is running. A candidate is labelled stable only after three consecutive OCR samples agree on its label, numeric value, and approximate screen position. A missing or changed reading breaks the streak. The history resets when the capture service restarts. This reduces one-frame OCR noise but does not establish semantic correctness; the HUD still needs validation against labelled game screenshots.\n\n## OCR and privacy

While screen capture is active, the service periodically processes the latest user-authorized screenshot locally with the bundled Latin text-recognition model. A manual read-now control is also available. It stores the latest recognised lines, screen positions, and tentative numeric candidates locally for display when the app is reopened. It does not upload screenshots. Verify all candidates against the visible game because stylized HUD text, icons, animations, or OCR errors can produce incorrect readings.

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
