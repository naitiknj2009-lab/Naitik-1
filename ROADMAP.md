# Development roadmap

## v0.1 — Foundation
- [x] Native Android application shell
- [x] Android 10 / API 29 minimum
- [x] GitHub Actions debug APK workflow
- [x] Initial local simulator and tests
- [ ] Verify first remote build

## v0.2 — Simulator and learning
- [ ] Define grid, path, tower, enemy, and wave models
- [ ] Add deterministic simulation tests
- [ ] Implement tabular Q-learning baseline
- [ ] Persist and evaluate learned policy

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
