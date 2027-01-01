# Development roadmap

## v0.1 — Foundation
- [x] Native Android application shell
- [x] Android 10 / API 29 minimum
- [x] GitHub Actions debug APK workflow
- [x] Initial local simulator and tests
- [x] Remote debug build verified

## v0.2 — Local simulator and learning baseline
- [x] Define abstract path, tower slots, tower types, enemy health, and waves
- [x] Add deterministic simulator and tests
- [x] Implement tabular Q-learning training loop
- [x] Add repeatable evaluation and JSON policy export
- [ ] Review training metrics and tune simulator assumptions against the real game

## v0.3 — Android observation foundation
- [x] User-initiated MediaProjection permission flow
- [x] Local simulator-policy JSON import and validation
- [x] Latest captured-frame preview
- [x] User-visible capture stop control
- [x] Remote Android debug build and user device check

## v0.4–v0.5 — Visual candidates and motion
- [x] Offline colour-region candidate detection and normalized bounding boxes
- [x] Ten-frame change-pattern tracking with broad/noisy filtering and abstention
- [ ] Validate candidate regions against labelled Kingdom Fight screenshots
- [ ] Detect board bounds, path geometry, towers, enemies, and placement slots on multiple maps

## v0.6 — Guarded automation foundation
- [x] User-enabled AccessibilityService gesture bridge
- [x] Supported-browser foreground gating and screen-bound coordinate checks
- [x] Gesture duration/rate limits and emergency disarm
- [ ] Add action preview, confirmation, pause controls, and persistent action log
- [ ] Keep bridge disarmed until live-game recognition and actions are validated

## v0.7–v0.8.1 — OCR and HUD tracking
- [x] Bundled on-device OCR and five-second automatic observation
- [x] Extract tentative numeric candidates from labelled OCR lines
- [x] Track recurring HUD fields despite changing numeric values
- [x] Add JVM tests for HUD tracking
- [x] Run Python and Android unit tests in CI
- [ ] Validate OCR against labelled screenshots from the actual game
- [ ] Calibrate game-specific HUD regions and confidence thresholds
- [ ] Build a verified live-game state model

## v0.9 — Board and object recognition
- [ ] Detect board bounds and path tiles across daily maps
- [ ] Detect tower-bar buttons and map them to tower types
- [ ] Recognize placed towers and enemies using validated examples
- [ ] Track object identities across frames and quantify confidence
- [ ] Abstain when the board or object layout is ambiguous

## v1.0 — Live decision engine
- [ ] Convert verified observations into a game-state representation
- [ ] Rework and evaluate the policy against validated game mechanics
- [ ] Produce legal placement, upgrade, and wave-control actions
- [ ] Simulate expected outcomes and reject unaffordable/invalid actions

## v1.1 — Guarded live controller
- [ ] Map board/tower controls to calibrated screen coordinates
- [ ] Add action preview, explicit start/stop, action log, and recovery
- [ ] Execute one action at a time and verify the screen changed as expected
- [ ] Never retry blindly when an action result is uncertain

## v1.2 — End-to-end reliability
- [ ] Test complete games across multiple map layouts
- [ ] Measure win rate, lives remaining, invalid actions, and recovery rate
- [ ] Tune policy from observed outcomes without assuming simulator equivalence
- [ ] Document supported game version and known failure cases

No stage is considered complete until automated tests, build checks, and required device checks pass. Real-game recognition and end-to-end autonomy cannot be certified without labelled game captures and user-visible gameplay tests.
