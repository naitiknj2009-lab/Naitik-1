# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.2 — local simulator and learning baseline

The repository now includes:
- A deterministic, local-only tower-defense simulator with waves, path geometry, tower costs, targeting, enemy health, coins, and lives.
- A tabular Q-learning agent with an explicit action/state representation.
- A reproducible training and evaluation script.
- Unit tests for the agent and simulator.
- GitHub Actions validation and Android debug-APK packaging.

**Important:** The simulator is an abstract model based on the public gameplay description. It is not a pixel-perfect copy of Gamezop. A policy trained here is not yet proven to play the live game and is not connected to Gamezop or its servers.

## Train locally

From the repository root:

```bash
cd simulator
python3 -m unittest -v
python3 train.py --episodes 3000 --output policy.json
```

The training command writes a JSON policy and reports results from 100 evaluation episodes. Training uses only Python's standard library.

## Device target

- Android 10 (API 29) and newer
- No root required
- No paid AI API required for the local prototype

## Planned components

- User-authorized screen capture
- Screenshot-based game-state observations
- Map, tower, enemy, and resource recognition
- Policy export/import in the Android app
- Explicitly enabled and user-visible game interaction
- Safe pause when the screen or action is uncertain

## Build

Push to `main` or manually run the **Android Debug APK** workflow. Download the APK from the workflow run's Artifacts section.

See [ROADMAP.md](ROADMAP.md) for implementation status.
