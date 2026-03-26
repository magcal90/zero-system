import json
import unittest

from scripts.lib.mvp_random_scenario import generate


class MvpRandomScenarioTest(unittest.TestCase):
    def test_generation_is_deterministic(self) -> None:
        first = generate(seed=12345, bets_per_pool=3, runner_count=12)
        second = generate(seed=12345, bets_per_pool=3, runner_count=12)
        self.assertEqual(
            json.dumps(first, sort_keys=True),
            json.dumps(second, sort_keys=True),
        )

    def test_bet_counts_match_pool_configuration(self) -> None:
        scenario = generate(seed=7, bets_per_pool=5, runner_count=12)
        self.assertEqual(7, len(scenario["pools"]))
        self.assertEqual(35, len(scenario["bets"]))

    def test_outcome_and_masks_are_valid(self) -> None:
        scenario = generate(seed=9, bets_per_pool=2, runner_count=12)
        parts = [int(item) for item in scenario["officialOutcome"].split("-")]
        self.assertEqual(4, len(parts))
        self.assertEqual(4, len(set(parts)))
        self.assertTrue(all(1 <= p <= 12 for p in parts))

        for bet in scenario["bets"]:
            selection = bet["selection"]
            self.assertEqual(1, selection["lineCount"])
            self.assertTrue(selection["placeMasks"])

    def test_first_bet_per_pool_is_guaranteed_winner_shape(self) -> None:
        scenario = generate(seed=42, bets_per_pool=3, runner_count=12)
        official = [int(item) for item in scenario["officialOutcome"].split("-")]
        first_by_label = {}
        for bet in scenario["bets"]:
            first_by_label.setdefault(bet["label"], bet)

        self.assertEqual(7, len(first_by_label))
        self.assertEqual(str(official[0]), first_by_label["WIN"]["selection"]["metadata"]["runner"])
        self.assertEqual(str(official[0]), first_by_label["PLA"]["selection"]["metadata"]["runner"])
        self.assertEqual(
            f"{official[0]}-{official[1]}",
            first_by_label["TCE"]["selection"]["metadata"]["selectionKey"].split("-")[0]
            + "-"
            + first_by_label["TCE"]["selection"]["metadata"]["selectionKey"].split("-")[1],
        )


if __name__ == "__main__":
    unittest.main()
