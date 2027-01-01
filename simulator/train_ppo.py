"""Train a MaskablePPO policy in the local abstract simulator."""
from __future__ import annotations

import argparse
import json
from pathlib import Path

from sb3_contrib import MaskablePPO

from ppo_env import KingdomFightPPOEnv, OBSERVATION_FIELDS, OBSERVATION_SIZE
from environment import MAX_WAVES


def evaluate(model: MaskablePPO, episodes: int, seed: int) -> dict[str, float | int]:
    env = KingdomFightPPOEnv(seed=seed)
    rewards, waves, lives = [], [], []
    wins = 0
    for episode in range(episodes):
        obs, _ = env.reset(seed=seed + episode)
        done = False
        total_reward = 0.0
        info = {}
        while not done:
            action, _ = model.predict(
                obs, deterministic=True, action_masks=env.action_masks()
            )
            obs, reward, terminated, truncated, info = env.step(int(action))
            total_reward += reward
            done = terminated or truncated
        rewards.append(total_reward)
        waves.append(env.sim.wave)
        lives.append(env.sim.lives)
        wins += int(env.sim.wave >= MAX_WAVES and env.sim.lives > 0)
    env.close()
    return {
        "episodes": episodes,
        "win_rate": round(wins / episodes, 4),
        "mean_reward": round(sum(rewards) / episodes, 3),
        "mean_wave": round(sum(waves) / episodes, 3),
        "mean_lives": round(sum(lives) / episodes, 3),
    }


def export_policy(model: MaskablePPO, output: Path, episodes: int,
                  seed: int, evaluation: dict[str, float | int]) -> None:
    import torch
    from torch import nn

    policy_layers = [
        layer for layer in model.policy.mlp_extractor.policy_net
        if isinstance(layer, nn.Linear)
    ]
    policy_layers.append(model.policy.action_net)
    serialized_layers = []
    for layer in policy_layers:
        serialized_layers.append({
            "weights": layer.weight.detach().cpu().tolist(),
            "bias": layer.bias.detach().cpu().tolist(),
        })

    env = KingdomFightPPOEnv(seed=seed)
    payload = {
        "format": "nj-kingdom-ppo-v1",
        "algorithm": "MaskablePPO",
        "training_environment": "abstract_local_simulator",
        "episodes_trained": episodes,
        "seed": seed,
        "observation_size": OBSERVATION_SIZE,
        "observation_fields": OBSERVATION_FIELDS,
        "actions": list(env.actions),
        "actor_layers": serialized_layers,
        "evaluation": evaluation,
        "notice": (
            "Trained only in the abstract local simulator. Not validated on "
            "the live Gamezop game; do not enable live automation from this model alone."
        ),
    }
    env.close()
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(payload, separators=(",", ":")), encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--timesteps", type=int, default=100_000)
    parser.add_argument("--eval-episodes", type=int, default=50)
    parser.add_argument("--seed", type=int, default=7)
    parser.add_argument("--output", type=Path, default=Path("artifacts/nj_kingdom_ppo"))
    args = parser.parse_args()
    if args.timesteps < 1 or args.eval_episodes < 1:
        parser.error("timesteps and eval-episodes must be positive")

    env = KingdomFightPPOEnv(seed=args.seed)
    model = MaskablePPO(
        "MlpPolicy",
        env,
        learning_rate=3e-4,
        n_steps=1024,
        batch_size=64,
        gamma=0.99,
        policy_kwargs={"net_arch": {"pi": [64, 64], "vf": [64, 64]}},
        seed=args.seed,
        verbose=1,
        device="cpu",
    )
    model.learn(total_timesteps=args.timesteps)
    evaluation = evaluate(model, args.eval_episodes, args.seed + 10_000)

    args.output.parent.mkdir(parents=True, exist_ok=True)
    model.save(str(args.output))
    export_policy(
        model, args.output.with_suffix(".json"),
        args.timesteps, args.seed, evaluation
    )
    print(json.dumps({
        "model": str(args.output) + ".zip",
        "android_policy": str(args.output.with_suffix(".json")),
        "evaluation": evaluation,
        "training_environment": "abstract_local_simulator",
    }, indent=2))
    env.close()


if __name__ == "__main__":
    main()
