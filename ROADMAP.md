# Development roadmap

## v0.1 — Foundation
- [x] Native Android application shell
- [x] Android 10 / API 29 minimum
- [x] GitHub Actions debug APK workflow
- [x] Initial local simulator and tests
- [x] Remote debug build verified

## v0.2 — Local simulator and learning baseline
- [x] Define abstract path, tower slots, tower types, enemy health, and waves
- [x] Add deterministic simulator and unit tests
- [x] Implement tabular Q-learning training loop
- [x] Add repeatable evaluation and JSON policy export
- [ ] Review training metrics and tune simulator assumptions

## v0.3 — Android observation foundation
- [x] User-initiated MediaProjection permission flow
- [x] Local simulator-policy JSON import and validation
- [x] Latest captured-frame preview
- [x] User-visible capture stop control
- [x] Remote Android debug build and user device check

## v0.4 — Offline visual candidate analysis
- [x] Add low-resolution colour-region candidate detection
- [x] Report candidate bounding boxes in normalized screen percentages
- [x] Run analysis locally on a captured frame
- [x] Separate compact candidates from broad/background-like regions
- [ ] Validate candidate regions against actual Kingdom Fight screenshots
- [ ] Add game-specific HUD and board geometry recognition
- [ ] Add confidence calibration and abstain rules for ambiguous screens

## v0.5 — Motion & state estimation
- [x] Preserve ten consecutive captured frames locally
- [x] Compare each adjacent frame pair across nine comparisons
- [x] Match nearby changed-region patches and estimate approximate displacement
- [x] Separate board-area patterns from bottom-interface patterns
- [x] Filter broad/noisy patches and abstain when patterns persist for fewer than three comparisons
- [x] Keep motion output observational; no game actions are triggered
- [ ] Validate changed-region tracking against controlled examples
- [ ] Detect board bounds and path geometry across map layouts
- [ ] Recognize tower and enemy classes using validated visual features
- [ ] Read coins, lives, and wave indicators with confidence
- [ ] Compare detected state with manually verified examples

## v0.6 — Safe interaction research
- [ ] Design explicit user-enabled accessibility controls
- [ ] Add preview/confirm interaction mode before any tap or drag
- [ ] Add pause/stop controls and action log
- [ ] Test only with user-visible game sessions

## v1.0 — Evaluation
- [ ] Evaluate across multiple daily map layouts
- [ ] Compare learned policy with baseline strategies
- [ ] Document limitations and supported game versions

No stage is considered complete until automated tests, build checks, and required device checks pass.
