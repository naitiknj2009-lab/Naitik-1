# NJ Kingdom AI

Native Android research app for the Kingdom Fight tower-defense game.

## Current milestone: v0.9.2 — OCR anchor refinement, refreshed dashboard, and persistent debug signing

The app provides:
- User-authorized MediaProjection screen capture and local frame preview.
- Offline ML Kit OCR, temporal HUD candidate tracking, and reference-screen calibration for NEXT/WAVE, ROUND labels and X1/X2/X3 speed controls.
- Top and bottom numeric OCR regions are retained as unclassified until their meanings are confirmed.
- Offline colour-region and ten-frame motion candidate analysis.
- Local simulator policy import and abstract Q-learning training pipeline.
- Explicitly enabled, disarmed-by-default accessibility gesture bridge with emergency stop.
- **Local object annotation:** draw bounding boxes around enemies, towers, path tiles, placement tiles, tower buttons, HUD fields, and game controls.
- **Private dataset storage and ZIP export:** labelled JPEG frames and normalized bounding-box JSON are stored inside app-private storage and exported only when the user chooses a destination.
- Automated Python simulator and Android JVM unit tests in GitHub Actions.

## Updating the app\n\nGitHub Actions now caches the Android debug keystore so later APK builds keep the same signing certificate and can update in place. The first v0.9.2 installation may still require one uninstall if the previously installed APK was signed with a different temporary CI key.\n\n## Important limitation

v0.9.2 does not autonomously play. The existing visual heuristics do not identify game objects, and the Q-learning policy was trained in an abstract simulator that has not been validated against actual gameplay. The annotation workflow creates labelled examples; it does not train a visual model yet. Live actions remain disconnected from any game strategy and the gesture bridge stays disarmed unless explicitly armed by code.

## Build a labelled dataset

1. Open Kingdom Fight in a supported browser and start screen capture in NJ Kingdom AI.
2. Return to NJ Kingdom AI after a frame has been captured.
3. Choose **LABEL GAME OBJECTS IN LATEST FRAME**.
4. Select the object class, then drag a rectangle around each visible instance. Repeat for other classes.
5. Save the labelled sample. It is stored locally in the app's private directory.
6. Use **EXPORT DATASET ZIP** to choose where to save the dataset archive and share it only when desired.

Classes: enemy, tower, path_tile, placement_tile, tower_button, hud_coins, hud_lives, hud_wave, play_button, next_wave_button, upgrade_button, other.

Boxes are stored as normalized 0–1 coordinates against the original frame. Do not label objects that are obscured or uncertain; use the 'other' class only when appropriate. Screenshots are not uploaded automatically.

## Privacy and controls

Screen capture requires Android's system permission. Accessibility control requires the user to enable the service in Android Settings. Emergency stop disarms gestures. Dataset files remain app-private until explicitly exported. No screenshots are sent to a server by this app.

## Device target

Android 10 / API 29 and newer. No root required.

See [ROADMAP.md](ROADMAP.md) for remaining recognition, policy, and live-control work.
