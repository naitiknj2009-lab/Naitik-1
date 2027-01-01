"""Gymnasium adapter for the local Kingdom Fight-inspired simulator.

IMPORTANT: this environment is an abstract simulator, not the live Gamezop game.
A policy trained here is a research baseline and is not safe to connect to live
touch controls until perception and game mechanics have been validated.
"""
from __future__ import annotations

import numpy as np
import gymnasium as gym
from gymnasium import spaces

from environment import MAX_WAVES, SLOTS, TOWER_SPECS, TOWER_TYPES, TowerDefenseEnv


OBSERVATION_SIZE = 41
OBSERVATION_FIELDS = [
    "wave", "lives", "coins", "total_kills", "total_leaks",
    "tower_count_arrow", "tower_count_fire", "tower_count_electric", "tower_count_time",
] + [
    f"slot_{slot}_{kind}" for slot in range(len(SLOTS)) for kind in TOWER_TYPES
]


class KingdomFightPPOEnv(gym.Env):
    """Discrete-action Gymnasium environment with invalid-action masking.

    Waiting is always legal; a build is legal only when its slot is empty
    and the simulator has enough coins for that tower.
    """

    metadata = {"render_modes": []}

    def __init__(self, seed: int | None = 7):
        super().__init__()
        self.sim = TowerDefenseEnv(seed=seed)
        self.actions = self.sim.actions
        self.action_space = spaces.Discrete(len(self.actions))
        self.observation_space = spaces.Box(
            low=0.0, high=1.0, shape=(OBSERVATION_SIZE,), dtype=np.float32
        )

    def _observation(self) -> np.ndarray:
        sim = self.sim
        values = [
            sim.wave / MAX_WAVES,
            sim.lives / 20.0,
            min(sim.coins, 1000) / 1000.0,
            min(sim.total_kills, 100) / 100.0,
            min(sim.total_leaks, 100) / 100.0,
        ]
        for kind in TOWER_TYPES:
            count = sum(tower.kind == kind for tower in sim.towers.values())
            values.append(count / len(SLOTS))
        for slot in range(len(SLOTS)):
            tower = sim.towers.get(slot)
            values.extend(1.0 if tower is not None and tower.kind == kind else 0.0
                          for kind in TOWER_TYPES)
        result = np.asarray(values, dtype=np.float32)
        if result.shape != (OBSERVATION_SIZE,):
            raise RuntimeError(f"Observation shape mismatch: {result.shape}")
        return np.clip(result, 0.0, 1.0)

    def action_masks(self) -> np.ndarray:
        """Return True for wait and affordable builds on empty slots."""
        mask = np.zeros(len(self.actions), dtype=bool)
        mask[0] = True
        index = 1
        for kind in TOWER_TYPES:
            cost = TOWER_SPECS[kind]["cost"]
            for slot in range(len(SLOTS)):
                mask[index] = slot not in self.sim.towers and self.sim.coins >= cost
                index += 1
        return mask

    def reset(self, *, seed: int | None = None, options: dict | None = None):
        super().reset(seed=seed)
        self.sim.reset()
        return self._observation(), {"action_mask": self.action_masks()}

    def step(self, action: int):
        if not self.action_space.contains(action):
            raise ValueError(f"Action index outside the action space: {action}")
        mask = self.action_masks()
        if not mask[int(action)]:
            raise ValueError(f"Action is currently illegal: {self.actions[int(action)]}")
        state, reward, terminated, info = self.sim.step(self.actions[int(action)])
        del state  # the vector observation is the canonical Gymnasium state
        observation = self._observation()
        info = dict(info)
        info["action_name"] = self.actions[int(action)]
        info["action_mask"] = self.action_masks()
        return observation, float(reward), bool(terminated), False, info
