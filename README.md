# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.5.0 — offline frame-difference tracking

The Android app includes:
- User-authorized Android MediaProjection capture.
- Local import and validation of the simulator-trained JSON policy.
- A latest-frame preview.
- Offline colour segmentation with connected-component analysis.
- Separate reporting for compact colour candidates and broad regions, with screen-percentage bounding boxes.
- Local comparison of the two most recent captured frames, reporting connected changed-image patches.
- No network calls, paid AI API, root access, or automatic game input.

**Important limitations:** Compact means only that a region is relatively small; it does not mean the region is an enemy, tower, or placement tile. Frame differences may reflect animation, effects, UI changes, or map transitions; they do not prove an object is moving. The detector has not yet been validated across real Kingdom Fight maps. The Q-learning policy remains trained only in the abstract simulator and is not connected to the visual detector or live gameplay.

## Device target

- Android 10 (API 29) and newer
- No root required
- Offline frame analysis
- User must approve screen capture through Android's system dialog

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs simulator tests, trains/exports the simulator policy, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
