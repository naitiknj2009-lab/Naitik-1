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
- [x] v0.9.2 reference-screen OCR anchors and refreshed dashboard
- [x] v0.9.4 upper coin/lives positions, exact bottom tower-price tokens, and X1/X2/X3 speed-control calibration

## v0.9.4 — Game-specific HUD and tower-bar calibration
- [x] Treat upper-screen numeric anchor as current coin balance (starting value 500)
- [x] Treat upper-right numeric anchor as lives (starting value 20)
- [x] Treat bottom tower-bar values 100, 150, 250, and 500 as exact-price candidates
- [x] Distinguish the upper coin balance 500 from the bottom Time Warper price 500 by position
- [x] Recognise X1, X2, and X3 speed controls at the calibrated bottom control position
- [x] Keep merged strings and misread numbers unclassified
- [x] Add JVM tests for positional disambiguation and OCR ambiguity

## v1.0 — Game-specific perception
- [ ] Collect representative labelled examples from real Kingdom Fight maps
- [ ] Validate coin/lives/tower-price anchor coordinates across map and screen variations
- [ ] Train and evaluate an on-device detector using a real labelled dataset
- [ ] Detect board bounds, enemies, towers, path tiles, legal placement tiles and controls
- [ ] Track objects across frames and abstain on ambiguous screens

## v1.1 — Verified game-state model
- [ ] Calibrate wave, score, board geometry, enemy positions and tower state
- [ ] Reconstruct legal actions and resource constraints from observed gameplay
- [ ] Reconcile simulator mechanics with measured game rules and timing

## v1.2 — Decision policy
- [ ] Replace approximate simulator assumptions with measured game mechanics
- [x] Add a MaskablePPO policy and Gymnasium adapter for the abstract simulator
- [x] Export actor weights in a JSON format accepted by the Android policy importer
- [ ] Validate PPO strategies against measured live-game mechanics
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

A milestone is not fully complete until automated tests, build checks, and required device/gameplay validation pass. OCR position matching produces candidates, not proof of game state.


## v0.10.0 — PPO simulator training foundation
- [x] Gymnasium observation and discrete action adapter
- [x] Legal-action mask for unaffordable or occupied tower slots
- [x] MaskablePPO training and deterministic evaluation
- [x] Export policy actor weights and evaluation metadata as JSON
- [x] Android policy format validation and CPU inference foundation
- [x] Colab notebook and optional GitHub Actions training workflow

This milestone is simulator-only. It does not complete live-game perception, online RL collection, or autonomous gameplay. The live-game roadmap remains gated on a real labelled dataset and verified game mechanics.
