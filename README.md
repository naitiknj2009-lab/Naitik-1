# NJ Kingdom AI

Native Android research app for the Kingdom Fight tower-defense game.

## Current milestone: v0.10.0 — PPO simulator training and Android actor-policy import

The app provides:
- User-authorized MediaProjection screen capture and local frame preview.
- Offline ML Kit OCR and temporal HUD candidate tracking.
- Reference-layout calibration for NEXT/WAVE, ROUND, and X1/X2/X3 speed controls.
- Upper-screen numeric positions are calibrated as coin-balance and lives candidates (the reported starting balance is 500; starting lives are 20).
- Bottom tower-bar numeric positions recognise only exact isolated prices: 100, 150, 250, and 500.
- The same number 500 is distinguished by screen position: upper HUD = coin balance; bottom tower bar = Time Warper price.
- Merged or ambiguous OCR strings such as 1500250 and 1000 remain unclassified; the app does not split them by guessing.
- Offline colour-region and ten-frame motion candidate analysis.
- Local Q-learning baseline plus Gymnasium/MaskablePPO training pipeline in the abstract simulator
- Exported PPO actor weights with a Kotlin CPU inference foundation and strict action-mask support
- Colab notebook and optional GitHub Actions PPO training workflow.
- Explicitly enabled, disarmed-by-default accessibility gesture bridge with emergency stop.
- Local object annotation with private dataset storage and user-controlled ZIP export.
- Automated Python simulator and Android JVM unit tests in GitHub Actions.

## Updating the app

GitHub Actions caches the Android debug keystore so later APK builds can keep the same signing certificate and update in place. If an older installation was signed with a different temporary CI key, one uninstall may still be required before installing a newly signed build.

## Important limitation

v0.10.0 still does not autonomously play. The PPO policy is trained only in the abstract local simulator, not in the live Gamezop game. OCR and position rules produce candidates, not verified game state. The visual heuristics do not identify game objects, and the annotation workflow creates labelled examples but does not yet train a visual detector. Kotlin can validate and evaluate an exported PPO actor on a 41-value structured observation, but the live observation pipeline is not yet complete and no autonomous strategy calls the gesture bridge. Live actions remain disconnected and the bridge stays disarmed by default.

## Build a labelled dataset

1. Open Kingdom Fight in a supported browser and start screen capture in NJ Kingdom AI.
2. Return to NJ Kingdom AI after a frame has been captured.
3. Choose **LABEL GAME OBJECTS IN LATEST FRAME**.
4. Select the object class, then drag a rectangle around each visible instance.
5. Save the labelled sample locally.
6. Use **EXPORT DATASET ZIP** to choose where to save the archive.

Classes: enemy, tower, path_tile, placement_tile, tower_button, hud_coins, hud_lives, hud_wave, play_button, next_wave_button, upgrade_button, other.

Screenshots are not uploaded automatically.

## Privacy and controls

Screen capture requires Android's system permission. Accessibility control requires the user to enable the service in Android Settings. Emergency stop disarms gestures. Dataset files remain app-private until explicitly exported. No screenshots are sent to a server by this app.

## Device target

Android 10 / API 29 and newer. No root required.

See [ROADMAP.md](ROADMAP.md) for remaining recognition, policy, and live-control work.


## PPO training (simulator research baseline)

Open [the Colab notebook](notebooks/NJ_Kingdom_PPO_Training.ipynb) to train a MaskablePPO policy using free cloud notebook compute. The notebook exports a JSON actor policy that the Android app can import. A manual GitHub Actions workflow is also available for smoke training.

The current 41-value observation and 33-action space are defined by the abstract simulator. The exported model is not a live-game policy: actual enemy/tower detection, game-state reconstruction, legal placement geometry, and end-to-end device validation are still required before autonomous play.
