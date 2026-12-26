# Nightly checks

The Android workflow runs at 01:37 UTC every night on a standard GitHub-hosted Ubuntu runner. GitHub may delay a schedule or suspend it after 60 days without repository activity. Run **Actions → Android → Run workflow** on main for a read-only preview of merge decisions.

First it builds the APK, runs the JVM tests, lint and merge policy tests. Only the scheduled run can merge, only after verification, and at most once per night. Push and pull request builds have read-only permissions. The merge job checks out main and evaluates metadata, never a contributor branch.

A candidate must be open, ready, conflict-free and target the verified main commit. A successful Android pull request run must match the head and base, with no pending or failed checks or outstanding change requests. Only plain prose edits to up to two existing files are eligible, with at most 40 added and removed lines combined. Allowed files are README.md, ROADMAP.md, PROJECT_STATUS.md and docs/HARDWARE.md. Code, configuration, policy, links, media, renames and deletions require manual review.

Owner-authored changes are evaluated automatically. For other authors the owner must approve the exact revision and add **nightly merge**. Some fork runs have incomplete GitHub metadata or require permission to start. They stay manual when verification is incomplete. Set **hold** or **needs review** to stop automation. Per-branch rules and repository permissions still apply.

The job checks the head again before submitting a SHA-bound squash merge. Missing information leaves the PR open. Review the job summary in Actions. The bot does not close unrelated issues, deploy builds or create releases.
