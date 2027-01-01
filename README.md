# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.5.2 — ten-frame change-pattern tracking

The Android app includes:
- User-authorized Android MediaProjection capture.
- Local import and validation of the simulator-trained JSON policy.
- A latest-frame preview.
- Offline colour segmentation with connected-component analysis.
- Separate reporting for compact colour candidates and broad regions, with screen-percentage bounding boxes.
- Local retention of ten consecutive captured frames.
- Ten-frame comparison that matches nearby changed-image patches across nine comparisons.
- Separate reporting for board-area and bottom-interface patterns, with broad/noisy-region filtering and an abstain rule when patterns persist for fewer than three comparisons.
- No network calls, paid AI API, root access, or automatic game input.

**Important limitations:** Compact means only that a region is relatively small; it does not mean the region is an enemy, tower, or placement tile. Frame differences may reflect animation, effects, UI changes, or map transitions; they do not prove an object is moving. Consistency labels describe repeatability of changed patches, not confidence in an enemy classification. Region-size and screen-area filters are heuristics that require validation against real gameplay. The detector has not yet been validated across real Kingdom Fight maps. The Q-learning policy remains trained only in the abstract simulator and is not connected to the visual detector or live gameplay.

## Device target

- Android 10 (API 29) and newer
- No root required
- Offline frame analysis
- User must approve screen capture through Android's system dialog

## Development

The simulator is in `simulator/`. The Android app is in `app/`. GitHub Actions runs simulator tests, trains/exports the simulator policy, and builds a debug APK.

See [ROADMAP.md](ROADMAP.md) for milestone status.
