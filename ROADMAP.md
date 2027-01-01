# Development roadmap

## Completed foundations
- [x] Native Android shell targeting Android 10+
- [x] GitHub Actions debug APK build
- [x] Abstract tower-defense simulator and Q-learning baseline
- [x] User-authorized local screen capture and frame history
- [x] Offline colour and temporal motion candidate analysis
- [x] Bundled on-device OCR and temporal HUD candidate tracking
- [x] Guarded accessibility gesture bridge with emergency disarm
- [x] Android JVM tests and Python simulator tests
- [x] v0.9.0 local object bounding-box annotation and dataset ZIP export
- [x] v0.9.1 reference-screen OCR anchors for NEXT, WAVE, ROUND, and X3; unknown numbers remain unclassified\n- [x] v0.9.2 tolerant ROUND label and X1/X2/X3 speed anchors, persistent debug-signing cache, redesigned dashboard

## v0.9.1 — Reference HUD calibration
- [x] Calibrate normalized OCR anchor zones against the user-confirmed 720×1604 reference screen
- [x] Match NEXT/WAVE, ROUND n, and X3 text with positional tolerances
- [x] Keep upper/lower numeric zones unlabelled rather than guessing their meanings
- [x] Add JVM tests for anchor matching and unknown numeric regions

## v0.9.0 — Labelled visual dataset
- [x] Add local frame annotation canvas
- [x] Support enemy, tower, path, placement tile, tower-bar, HUD and control labels
- [x] Store normalized bounding boxes and source frames privately
- [x] Export dataset only through Android document picker
- [ ] Collect representative labelled examples from real Kingdom Fight maps
- [ ] Add dataset validation for empty, malformed, and overlapping boxes
- [ ] Split labelled examples into training/validation sets

## v1.0 — Game-specific perception
- [ ] Train and evaluate an on-device detector using a real labelled dataset
- [ ] Detect board bounds and path geometry across multiple daily maps
- [ ] Detect enemies, towers, legal placement tiles, tower-bar buttons and HUD
- [ ] Track objects across frames and estimate confidence
- [ ] Validate detection precision/recall on held-out labelled frames
- [ ] Abstain on ambiguous or out-of-distribution screens

## v1.1 — Verified game-state model
- [ ] Calibrate coins, lives, wave, score, and board geometry
- [ ] Infer enemy positions and tower placement from validated detections
- [ ] Reconstruct legal actions and resource constraints
- [ ] Reconcile simulator mechanics with observed game rules and timing

## v1.2 — Decision policy
- [ ] Replace approximate simulator assumptions with measured game mechanics
- [ ] Train and compare baseline and learned strategies
- [ ] Evaluate on held-out map layouts and randomized scenarios
- [ ] Add safe action planning and explicit uncertainty thresholds

## v1.3 — Guarded autonomous controller
- [ ] Calibrate browser viewport coordinates to detected game board
- [ ] Add action preview, persistent log, pause, and emergency stop
- [ ] Execute one action at a time and verify its visual result
- [ ] Reject unaffordable, invalid, stale, or uncertain actions
- [ ] Keep automation disarmed by default until explicit user start

## v1.4 — End-to-end reliability
- [ ] Complete full games across multiple map layouts
- [ ] Measure win rate, lives remaining, invalid actions, and recovery rate
- [ ] Test browser resizing, orientation changes, lag, and transitions
- [ ] Document supported game version and known failure cases

A milestone is not considered fully complete until automated tests, build checks, and required device/gameplay validation pass. The annotation tool is infrastructure for real visual learning, not proof of a trained detector.
