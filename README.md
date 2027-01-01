# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.4 — offline visual candidate analysis

The Android app now includes:
- User-authorized Android MediaProjection capture.
- Local import and validation of the simulator-trained JSON policy.
- A latest-frame preview.
- An offline, lightweight colour-region detector that reports candidate bounding boxes as screen percentages.
- No network calls, paid AI API, root access, or automatic game input.

**Important limitations:** The detector uses broad colour heuristics. Green, warm-coloured, and blue/purple regions are only candidates; they are not confirmed placement tiles, enemies, or towers. The detector has not yet been validated across real Kingdom Fight maps. The Q-learning policy remains trained only in the abstract simulator and is not connected to the visual detector or live gameplay.

## Device target

- Android 10 (API 29) and newer
- No root required
- Offline frame analysis
- User must approve screen capture through Android's system dialog

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs simulator tests, trains/exports the simulator policy, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
