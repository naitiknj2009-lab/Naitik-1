"""Train and evaluate a tabular Q-learning policy in the local simulator."""
from __future__ import annotations

import argparse
import json
from pathlib import Path

from agent import QLearningAgent
from environment import TowerDefenseEnv


def run_episode(env: TowerDefenseEnv, agent: QLearningAgent, explore: bool) -> tuple[float, int, int]:
    state = env.reset()
    total_reward = 0.0
    while not env.done:
        action = agent.choose(state, explore=explore)
        next_state, reward, done, _ = env.step(action)
        agent.update(state, action, reward, next_state, terminal=done)
        state = next_state
        total_reward += reward
    return total_reward, env.wave, env.lives


def train(episodes: int = 3000, seed: int = 7) -> dict[str, object]:
    env = TowerDefenseEnv(seed=seed)
    agent = QLearningAgent(env.actions, alpha=0.18, gamma=0.92, epsilon=0.35, seed=seed)
    for episode in range(episodes):
        # Linear exploration decay keeps training reproducible and bounded.
        agent.epsilon = max(0.04, 0.35 * (1.0 - episode / max(episodes, 1)))
        run_episode(env, agent, explore=True)

    agent.epsilon = 0.0
    scores = [run_episode(env, agent, explore=False)[0] for _ in range(100)]
    payload = {
        "format": "nj-kingdom-policy-v1",
        "episodes": episodes,
        "seed": seed,
        "actions": list(env.actions),
        "q_table": agent.q,
        "evaluation": {
            "episodes": len(scores),
            "mean_reward": round(sum(scores) / len(scores), 3),
            "min_reward": round(min(scores), 3),
            "max_reward": round(max(scores), 3),
        },
        "notice": "Policy trained only in the abstract local simulator; not validated on Gamezop.",
    }
    return payload


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--episodes", type=int, default=3000)
    parser.add_argument("--seed", type=int, default=7)
    parser.add_argument("--output", type=Path, default=Path("policy.json"))
    args = parser.parse_args()
    if args.episodes < 1:
        parser.error("--episodes must be positive")
    payload = train(args.episodes, args.seed)
    args.output.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(json.dumps({"output": str(args.output), **payload["evaluation"]}, indent=2))


if __name__ == "__main__":
    main()
