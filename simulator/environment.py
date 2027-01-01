"""Deterministic, local-only Kingdom Fight-inspired tower-defense simulator.

This is an abstract training environment based on the public controls and tower
roles described in the project README. It is not a pixel-perfect game clone and
does not connect to Gamezop or its servers.
"""
from __future__ import annotations

from dataclasses import dataclass
import math

PATH = (
    (0, 3), (1, 3), (2, 3), (3, 3), (3, 4), (3, 5),
    (4, 5), (5, 5), (5, 4), (5, 3), (6, 3), (7, 3), (8, 3),
)
SLOTS = (
    (1, 2), (2, 4), (3, 2), (4, 4),
    (4, 6), (6, 4), (6, 2), (7, 4),
)
TOWER_SPECS = {
    "arrow": {"cost": 100, "damage": 2, "range": 2.5, "reload": 1, "splash": 0, "slow": 0},
    "fire": {"cost": 150, "damage": 3, "range": 2.8, "reload": 2, "splash": 1, "slow": 0},
    "electric": {"cost": 250, "damage": 8, "range": 2.2, "reload": 3, "splash": 0, "slow": 0},
    "time": {"cost": 500, "damage": 1, "range": 2.5, "reload": 2, "splash": 0, "slow": 1},
}
TOWER_TYPES = tuple(TOWER_SPECS)
MAX_WAVES = 10


@dataclass
class Enemy:
    progress: int
    hp: float
    max_hp: float
    slow_ticks: int = 0


@dataclass
class Tower:
    kind: str
    slot: int
    cooldown: int = 0


class TowerDefenseEnv:
    """One episode is a sequence of build decisions followed by enemy waves."""

    def __init__(self, seed: int | None = None) -> None:
        self.seed = seed
        self.reset()

    def reset(self) -> str:
        self.wave = 0
        self.lives = 20
        self.coins = 500
        self.towers: dict[int, Tower] = {}
        self.total_kills = 0
        self.total_leaks = 0
        self.done = False
        return self.state()

    @property
    def actions(self) -> tuple[str, ...]:
        return ("wait",) + tuple(
            f"build:{kind}:{slot}"
            for kind in TOWER_TYPES
            for slot in range(len(SLOTS))
        )

    def state(self) -> str:
        counts = tuple(sum(t.kind == kind for t in self.towers.values()) for kind in TOWER_TYPES)
        mask = sum(1 << slot for slot in self.towers)
        return (
            f"w{self.wave}|l{min(self.lives, 20) // 4}|c{min(self.coins, 600) // 100}"
            f"|m{mask}|n{counts}"
        )

    def _place(self, action: str) -> float:
        if action == "wait":
            return 0.0
        try:
            _, kind, slot_text = action.split(":")
            slot = int(slot_text)
            spec = TOWER_SPECS[kind]
        except (ValueError, KeyError):
            return -5.0
        if slot < 0 or slot >= len(SLOTS) or slot in self.towers or self.coins < spec["cost"]:
            return -4.0
        self.coins -= spec["cost"]
        self.towers[slot] = Tower(kind, slot)
        return 0.0

    def _run_wave(self) -> tuple[int, int]:
        count = 4 + self.wave
        hp = 3.0 + self.wave * 1.25
        enemies: list[Enemy] = []
        spawned = 0
        kills = 0
        leaks = 0
        tick = 0
        max_ticks = count * 3 + len(PATH) * 3

        while (spawned < count or enemies) and tick < max_ticks:
            if spawned < count and tick % 2 == 0:
                enemies.append(Enemy(0, hp, hp))
                spawned += 1

            for tower in self.towers.values():
                if tower.cooldown > 0:
                    tower.cooldown -= 1
                    continue
                tx, ty = SLOTS[tower.slot]
                spec = TOWER_SPECS[tower.kind]
                targets = []
                for enemy in enemies:
                    if enemy.progress >= len(PATH):
                        continue
                    ex, ey = PATH[enemy.progress]
                    distance = math.hypot(tx - ex, ty - ey)
                    if distance <= spec["range"]:
                        targets.append((enemy.progress, enemy, distance))
                if not targets:
                    continue
                _, target, _ = max(targets, key=lambda item: item[0])
                target.hp -= spec["damage"]
                if spec["splash"]:
                    for enemy in enemies:
                        if enemy is not target and abs(enemy.progress - target.progress) <= spec["splash"]:
                            enemy.hp -= spec["damage"] * 0.5
                if spec["slow"]:
                    target.slow_ticks = max(target.slow_ticks, 2)
                tower.cooldown = spec["reload"] - 1

            survivors: list[Enemy] = []
            for enemy in enemies:
                if enemy.hp <= 0:
                    kills += 1
                    self.coins += 10
                else:
                    if enemy.slow_ticks:
                        enemy.slow_ticks -= 1
                        if enemy.slow_ticks == 0 and tick % 2 == 0:
                            enemy.progress += 1
                    else:
                        enemy.progress += 1
                    if enemy.progress >= len(PATH):
                        leaks += 1
                    else:
                        survivors.append(enemy)
            enemies = survivors
            tick += 1

        leaks += len(enemies)
        self.lives = max(0, self.lives - leaks)
        self.total_kills += kills
        self.total_leaks += leaks
        return kills, leaks

    def step(self, action: str) -> tuple[str, float, bool, dict[str, int]]:
        if self.done:
            raise RuntimeError("Episode is complete; call reset() before stepping")
        if action not in self.actions:
            raise ValueError(f"Unknown action: {action}")
        placement_reward = self._place(action)
        kills, leaks = self._run_wave()
        self.wave += 1
        self.done = self.lives <= 0 or self.wave >= MAX_WAVES
        # Reward survival and efficient kills; leaks are deliberately expensive.
        reward = placement_reward + kills * 2.0 - leaks * 8.0 + (3.0 if leaks == 0 else 0.0)
        if self.done:
            reward += self.lives * 2.0 + self.wave * 1.5
        info = {"kills": kills, "leaks": leaks, "lives": self.lives, "coins": self.coins}
        return self.state(), reward, self.done, info
