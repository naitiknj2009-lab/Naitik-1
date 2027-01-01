# NJ Kingdom AI

A native Android research project for learning and assisting with the Kingdom Fight tower-defense game.

## Current milestone: v0.1 foundation

This repository contains the initial Android application shell, a lightweight reinforcement-learning simulator, and a GitHub Actions debug-APK build.

**Important:** v0.1 is a development foundation. It does not yet automate the live game, detect all game elements, or contain a trained policy.

## Planned components

- User-authorized screen capture
- Screenshot-based game-state observations
- Map, tower, enemy, and resource recognition
- Local tower-defense simulation
- Reinforcement-learning experiments
- Explicitly enabled and user-visible game interaction
- Safe pause when the screen or action is uncertain

## Device target

- Android 10 (API 29) and newer
- No root required
- No paid AI API required for the initial local prototype

## Build

Push to `main` or manually run the **Android Debug APK** workflow. Download the APK from the workflow run's Artifacts section.

## Project status

See [ROADMAP.md](ROADMAP.md).