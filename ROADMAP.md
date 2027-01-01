# Development roadmap

## v0.1 — Foundation
- [x] Native Android application shell
- [x] Android 10 / API 29 minimum
- [x] GitHub Actions debug APK workflow
- [x] Initial local simulator and tests
- [x] Remote debug build verified

## v0.2 — Local simulator and learning baseline
- [x] Define path, tower slots, tower types, enemy health, and waves
- [x] Add deterministic simulator and unit tests
- [x] Implement tabular Q-learning training loop
- [x] Add repeatable evaluation and JSON policy export
- [ ] Review training metrics and tune simulator assumptions
- [ ] Bridge policy format into Android app

## v0.3 — Screen observation
- [ ] Add user-initiated MediaProjection permission flow
- [ ] Normalize screenshots and detect HUD values
- [ ] Detect map tiles, paths, towers, and enemies
- [ ] Report confidence and abstain on uncertain readings

## v0.4 — Controlled interaction
- [ ] Add explicit user-enabled accessibility controls
- [ ] Verify drag-and-drop and UI state transitions
- [ ] Add pause/stop controls and action log
- [ ] Test only with user-visible game sessions

## v1.0 — Evaluation
- [ ] Evaluate across multiple map layouts
- [ ] Compare learned policy with baseline strategies
- [ ] Document limitations and supported game versions

No stage is considered complete until its tests and device checks pass.
