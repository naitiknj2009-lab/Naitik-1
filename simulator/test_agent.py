import tempfile
import unittest
from pathlib import Path

from agent import QLearningAgent


class QLearningAgentTests(unittest.TestCase):
    def test_update_moves_value_toward_reward(self):
        agent = QLearningAgent(("build", "wait"), alpha=0.5, gamma=0.9, epsilon=0)
        agent.update("start", "build", 10, "next", terminal=True)
        self.assertAlmostEqual(agent.q["start"]["build"], 5.0)

    def test_save_and_load(self):
        agent = QLearningAgent(("build", "wait"), epsilon=0)
        agent.update("start", "build", 4, "end", terminal=True)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "policy.json"
            agent.save(path)
            restored = QLearningAgent(("build", "wait"))
            restored.load(path)
            self.assertEqual(restored.q, agent.q)


if __name__ == "__main__":
    unittest.main()
