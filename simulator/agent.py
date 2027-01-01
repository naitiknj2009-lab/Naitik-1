"""Small tabular Q-learning baseline for the local prototype.

The simulator state is deliberately discrete. This is not connected to the
live Gamezop game and must not be treated as a trained playing policy.
"""
from __future__ import annotations

import json
import random
from pathlib import Path
from typing import Hashable


class QLearningAgent:
    def __init__(
        self,
        actions: tuple[str, ...],
        alpha: float = 0.15,
        gamma: float = 0.95,
        epsilon: float = 0.2,
        seed: int | None = 7,
    ) -> None:
        if not actions:
            raise ValueError("At least one action is required")
        self.actions = actions
        self.alpha = alpha
        self.gamma = gamma
        self.epsilon = epsilon
        self.q: dict[str, dict[str, float]] = {}
        self.random = random.Random(seed)

    def choose(self, state: Hashable, explore: bool = True) -> str:
        key = str(state)
        values = self.q.setdefault(key, {a: 0.0 for a in self.actions})
        if explore and self.random.random() < self.epsilon:
            return self.random.choice(self.actions)
        return max(self.actions, key=lambda action: values[action])

    def update(
        self,
        state: Hashable,
        action: str,
        reward: float,
        next_state: Hashable,
        terminal: bool = False,
    ) -> None:
        if action not in self.actions:
            raise ValueError(f"Unknown action: {action}")
        current = self.q.setdefault(str(state), {a: 0.0 for a in self.actions})
        following = self.q.setdefault(str(next_state), {a: 0.0 for a in self.actions})
        future = 0.0 if terminal else max(following.values())
        target = reward + self.gamma * future
        current[action] += self.alpha * (target - current[action])

    def save(self, path: str | Path) -> None:
        Path(path).write_text(json.dumps(self.q, indent=2), encoding="utf-8")

    def load(self, path: str | Path) -> None:
        self.q = json.loads(Path(path).read_text(encoding="utf-8"))
