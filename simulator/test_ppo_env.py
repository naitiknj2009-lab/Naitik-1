import unittest

try:
    from ppo_env import KingdomFightPPOEnv, OBSERVATION_SIZE
    DEPENDENCIES_AVAILABLE = True
except ImportError:
    DEPENDENCIES_AVAILABLE = False


@unittest.skipUnless(DEPENDENCIES_AVAILABLE, "Install requirements-ppo.txt to run PPO environment tests")
class PPOEnvironmentTests(unittest.TestCase):
    def test_observation_shape_and_bounds(self):
        env = KingdomFightPPOEnv()
        observation, info = env.reset(seed=11)
        self.assertEqual(observation.shape, (OBSERVATION_SIZE,))
        self.assertTrue((observation >= 0).all())
        self.assertTrue((observation <= 1).all())
        self.assertTrue(info["action_mask"][0])
        env.close()

    def test_mask_blocks_unaffordable_and_duplicate_builds(self):
        env = KingdomFightPPOEnv()
        env.reset()
        actions = env.actions
        arrow_slot_zero = actions.index("build:arrow:0")
        time_slot_one = actions.index("build:time:1")
        self.assertTrue(env.action_masks()[arrow_slot_zero])
        self.assertTrue(env.action_masks()[time_slot_one])  # 500 starting coins can afford it
        env.step(arrow_slot_zero)
        self.assertFalse(env.action_masks()[arrow_slot_zero])  # occupied slot
        # The simulator resolves a wave during step(), so kill rewards can change
        # the balance. Pin the balance to test affordability independently.
        env.sim.coins = 499
        self.assertFalse(env.action_masks()[time_slot_one])
        env.close()

    def test_one_episode_obeys_gymnasium_step_contract(self):
        env = KingdomFightPPOEnv()
        observation, _ = env.reset()
        self.assertEqual(observation.shape, env.observation_space.shape)
        done = False
        steps = 0
        while not done:
            mask = env.action_masks()
            action = int(next(i for i, allowed in enumerate(mask) if allowed))
            observation, reward, terminated, truncated, info = env.step(action)
            self.assertEqual(observation.shape, env.observation_space.shape)
            self.assertIsInstance(reward, float)
            self.assertFalse(truncated)
            done = terminated or truncated
            steps += 1
            self.assertLessEqual(steps, 10)
        env.close()


if __name__ == "__main__":
    unittest.main()
