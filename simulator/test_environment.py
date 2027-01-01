import unittest

from environment import TowerDefenseEnv, MAX_WAVES


class EnvironmentTests(unittest.TestCase):
    def test_initial_state_and_action_space(self):
        env = TowerDefenseEnv()
        self.assertEqual(env.lives, 20)
        self.assertEqual(env.coins, 500)
        self.assertIn("build:arrow:0", env.actions)
        self.assertEqual(len(env.actions), 1 + 4 * 8)

    def test_valid_placement_spends_coins(self):
        env = TowerDefenseEnv()
        before = env.coins
        env._place("build:arrow:0")
        self.assertEqual(env.coins, before - 100)
        self.assertIn(0, env.towers)

    def test_duplicate_or_unaffordable_placement_is_rejected(self):
        env = TowerDefenseEnv()
        self.assertEqual(env._place("build:arrow:0"), 0.0)
        self.assertLess(env._place("build:arrow:0"), 0.0)
        self.assertLess(env._place("build:time:1"), 0.0)

    def test_episode_terminates(self):
        env = TowerDefenseEnv()
        state = env.reset()
        steps = 0
        while not env.done:
            state, _, done, info = env.step("wait")
            steps += 1
            self.assertGreaterEqual(info["lives"], 0)
        self.assertTrue(env.done)
        self.assertLessEqual(steps, MAX_WAVES)

    def test_no_steps_after_terminal(self):
        env = TowerDefenseEnv()
        env.lives = 0
        env.done = True
        with self.assertRaises(RuntimeError):
            env.step("wait")


if __name__ == "__main__":
    unittest.main()
