"""Check metadata only. Never fetch, import or execute a contributor's code."""
import json
import os
import subprocess
from pathlib import Path

REPO = "saftman/realfit"
ALLOWED = {"README.md", "docs/HARDWARE.md", "ROADMAP.md", "PROJECT_STATUS.md"}


def api(path, payload=None):
    cmd = ["gh", "api", f"repos/{REPO}/{path}"]
    if payload is not None:
        cmd.extend(["--method", "PUT", "--input", "-"])
    result = subprocess.run(cmd, check=True, capture_output=True, text=True,
                            input=json.dumps(payload) if payload else None, timeout=30)
    return json.loads(result.stdout)


def candidate(pr):
    labels = {item["name"] for item in pr["labels"]}
    if pr["draft"] or pr["state"] != "open" or pr["base"]["ref"] != "main":
        return "draft, closed or wrong base"
    if labels & {"hold", "needs review"}:
        return "blocked by label"
    if pr["user"]["login"] != "saftman" and "nightly merge" not in labels:
        return "requires maintainer opt-in"
    if not pr["mergeable"] or pr["mergeable_state"] != "clean":
        return "merge state is not clean"
    if pr["changed_files"] not in (1, 2) or pr["additions"] + pr["deletions"] > 40:
        return "outside size limit"
    return None


def simple(files, count):
    if len(files) != count:
        return False
    for f in files:
        if f["filename"] not in ALLOWED or f["status"] != "modified" or not f.get("patch"):
            return False
        edited = [s for s in f["patch"].splitlines() if s.startswith(("+", "-"))]
        if len(edited) != f["changes"] or not edited:
            return False
        if any(any(c in line for c in "<>[]():/\\`@") or not line.isprintable()
               for line in edited):
            return False
    return True


def verified(runs, head, base, number):
    for run in sorted(runs, key=lambda x: x["id"], reverse=True):
        if run["head_sha"] != head or run["event"] != "pull_request":
            continue
        if not any(p["number"] == number and p["base"]["sha"] == base
                   for p in run["pull_requests"]):
            continue
        return run["conclusion"] == "success"
    return False


def assess(pr):
    reason = candidate(pr)
    if reason:
        return reason
    number = pr["number"]
    head = pr["head"]["sha"]
    base = pr["base"]["sha"]
    if base != os.environ["GITHUB_SHA"]:
        return "base changed since verification"
    if not simple(api(f"pulls/{number}/files"), pr["changed_files"]):
        return "requires manual review"
    reviews = api(f"pulls/{number}/reviews?per_page=100")
    if len(reviews) >= 100 or any(r["state"] == "CHANGES_REQUESTED" for r in reviews):
        return "review requires attention"
    if pr["user"]["login"] != "saftman" and not any(
        r["state"] == "APPROVED" and r["user"]["login"] == "saftman"
        and r["commit_id"] == head for r in reviews
    ):
        return "requires owner approval on this revision"
    runs = api(f"actions/workflows/android.yml/runs?event=pull_request&head_sha={head}&per_page=100")
    if not verified(runs["workflow_runs"], head, base, number):
        return "missing successful Android run on current revision and base"
    checks = api(f"commits/{head}/check-runs?per_page=100")
    if checks["total_count"] > 100 or any(
        c["conclusion"] not in {"success", "neutral", "skipped"} for c in checks["check_runs"]
    ):
        return "other checks pending or failed"
    status = api(f"commits/{head}/status")
    if status["total_count"] and status["state"] != "success":
        return "commit status pending or failed"
    return None


def main():
    live = os.environ.get("GITHUB_EVENT_NAME") == "schedule"
    report = ["## Nightly documentation review", "Scheduled" if live else "Preview only"]
    pulls = api("pulls?state=open&base=main&per_page=100&sort=created&direction=asc")
    merged = False
    for item in pulls:
        number = item["number"]
        pr = api(f"pulls/{number}")
        reason = assess(pr)
        if not reason and live and not merged:
            fresh = api(f"pulls/{number}")
            if fresh["head"]["sha"] != pr["head"]["sha"] or assess(fresh):
                reason = "changed during checks"
            else:
                result = api(f"pulls/{number}/merge", {
                    "sha": pr["head"]["sha"], "merge_method": "squash",
                    "commit_title": f"Update REALFIT documentation (#{number})",
                    "commit_message": "Verified by the nightly documentation checks."
                })
                if not result["merged"]:
                    raise RuntimeError("Merge rejected by GitHub")
                merged = True
                reason = "merged"
        report.append(f"- #{number} — {reason or 'eligible, no changes made'}")
    if not pulls:
        report.append("No open pull requests targeting main.")
    Path(os.environ["GITHUB_STEP_SUMMARY"]).write_text("\n".join(report) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
