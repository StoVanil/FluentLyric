import importlib.util
import pathlib
import sys
import unittest
from datetime import datetime, timezone

MODULE_PATH = pathlib.Path(__file__).with_name("promote_channel.py")
SPEC = importlib.util.spec_from_file_location("promote_channel", MODULE_PATH)
PROMOTE = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
sys.modules[SPEC.name] = PROMOTE
SPEC.loader.exec_module(PROMOTE)


def rel(tag: str, published_at: str, draft: bool = False) -> dict:
    return {"tag_name": tag, "published_at": published_at, "draft": draft}


class PromoteChannelTest(unittest.TestCase):
    def test_dev_promotes_to_beta_1_after_24h(self):
        now = datetime(2027, 1, 2, 10, 0, tzinfo=timezone.utc)
        releases = [rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z")]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], [])
        self.assertTrue(d.should_promote)
        self.assertEqual(d.target_tag, "v2.0.7-beta.1")
        self.assertEqual(d.target_ref, "v2.0.7-dev.1")
        self.assertEqual(d.target_channel, "beta")

    def test_dev_waits_before_24h(self):
        now = datetime(2027, 1, 2, 8, 0, tzinfo=timezone.utc)
        releases = [rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z")]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], [])
        self.assertFalse(d.should_promote)

    def test_beta_with_bugfix_dev_promotes_to_next_beta(self):
        now = datetime(2027, 1, 4, 12, 0, tzinfo=timezone.utc)
        releases = [
            rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z"),
            rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z"),
            rel("v2.0.7-dev.2", "2027-01-03T10:00:00Z"),
        ]
        d = PROMOTE.decide_promotion(
            releases,
            now,
            lambda a, b: ["fix(lyrics): 修复逐字浮起偏移问题"],
            [],
        )
        self.assertTrue(d.should_promote)
        self.assertEqual(d.target_tag, "v2.0.7-beta.2")
        self.assertEqual(d.target_ref, "v2.0.7-dev.2")
        self.assertEqual(d.target_channel, "beta")

    def test_beta_with_non_bugfix_dev_promotes_to_stable(self):
        now = datetime(2027, 1, 4, 12, 0, tzinfo=timezone.utc)
        releases = [
            rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z"),
            rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z"),
            rel("v2.0.7-dev.2", "2027-01-03T10:00:00Z"),
        ]
        d = PROMOTE.decide_promotion(
            releases,
            now,
            lambda a, b: ["feat(ui): 优化专辑卡片圆角", "chore: 更新文档"],
            [],
        )
        self.assertTrue(d.should_promote)
        self.assertEqual(d.target_tag, "v2.0.7")
        self.assertEqual(d.target_ref, "v2.0.7-dev.2")
        self.assertEqual(d.target_channel, "stable")

    def test_beta_soak_24h_without_bugs_promotes_to_stable(self):
        now = datetime(2027, 1, 3, 10, 0, tzinfo=timezone.utc)
        releases = [
            rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z"),
            rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z"),
        ]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], [])
        self.assertTrue(d.should_promote)
        self.assertEqual(d.target_tag, "v2.0.7")
        self.assertEqual(d.target_ref, "v2.0.7-beta.1")
        self.assertEqual(d.target_channel, "stable")

    def test_beta_soak_blocked_by_new_open_bug_issue(self):
        now = datetime(2027, 1, 3, 10, 0, tzinfo=timezone.utc)
        releases = [rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z")]
        issues = [{"number": 42, "created_at": "2027-01-02T15:00:00Z"}]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], issues)
        self.assertFalse(d.should_promote)

    def test_hold_stable_blocks_auto_stable_promotion(self):
        now = datetime(2027, 1, 3, 10, 0, tzinfo=timezone.utc)
        releases = [rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z")]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], [], hold_stable=True)
        self.assertFalse(d.should_promote)

    def test_already_stable_skips(self):
        now = datetime(2027, 1, 5, 10, 0, tzinfo=timezone.utc)
        releases = [
            rel("v2.0.7-dev.1", "2027-01-01T09:00:00Z"),
            rel("v2.0.7-beta.1", "2027-01-02T09:00:00Z"),
            rel("v2.0.7", "2027-01-03T09:00:00Z"),
        ]
        d = PROMOTE.decide_promotion(releases, now, lambda a, b: [], [])
        self.assertFalse(d.should_promote)


if __name__ == "__main__":
    unittest.main()
