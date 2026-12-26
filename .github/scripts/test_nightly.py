import unittest
from nightly import simple, candidate, verified


class Policy(unittest.TestCase):
    def test_diff(self):
        f = dict(filename="README.md", status="modified", patch="-Typoo\n+Typo", changes=2)
        self.assertTrue(simple([f], 1))
        for change in (dict(filename="app/build.gradle.kts"), dict(status="renamed"),
                       dict(patch="-x\n+https://example.com"), dict(patch=""), dict(changes=3)):
            self.assertFalse(simple([f | change], 1))

    def test_candidate(self):
        p = dict(labels=[], user={"login": "saftman"}, draft=False, state="open",
                 base={"ref": "main"}, mergeable=True, mergeable_state="clean",
                 changed_files=1, additions=30, deletions=10)
        self.assertIsNone(candidate(p))
        for change in (dict(labels=[{"name":"hold"}]), dict(draft=True),
                       dict(user={"login":"contributor"}), dict(additions=31),
                       dict(mergeable_state="dirty"), dict(mergeable=None)):
            self.assertTrue(candidate(p | change))

    def test_checks_bound_to_revision(self):
        run = dict(id=1, head_sha="a", event="pull_request", conclusion="success",
                   pull_requests=[dict(number=5, base={"sha":"b"})])
        self.assertTrue(verified([run], "a", "b", 5))
        self.assertFalse(verified([run], "a", "b", 7))
        self.assertFalse(verified([run], "a", "c", 5))
        self.assertFalse(verified([run], "z", "b", 5))
        self.assertFalse(verified([run, run | dict(id=2, conclusion=None)], "a", "b", 5))
