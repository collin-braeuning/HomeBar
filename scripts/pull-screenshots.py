#!/usr/bin/env python3
"""Pull the screenshots CI rendered for HEAD into docs/screenshots/ (feature 005, FR-010, FR-013).

Refuses unless the `Tests` run for HEAD succeeded its render step on both platforms. Replaces
rendered files (device field `<width>pt` / `<width>dp`) and never touches device captures.
Needs `gh` authenticated for this repository, and nothing else.
"""

from __future__ import annotations

import json
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs/screenshots"
RENDERED = re.compile(r"^(ios|android)_[0-9]+(pt|dp)_.+\.png$")
RENDER_STEP = "Render screenshots"
JOBS = {"ios": "iOS state-layer tests", "android": "Android state-layer tests"}


def run(*cmd: str) -> str:
    return subprocess.run(cmd, cwd=ROOT, check=True, capture_output=True, text=True).stdout.strip()


def gh_json(path: str) -> dict:
    return json.loads(run("gh", "api", path))


def die(msg: str) -> None:
    sys.exit(f"screenshots-pull: {msg}")


def main() -> None:
    head = run("git", "rev-parse", "HEAD")
    repo = run("gh", "repo", "view", "--json", "nameWithOwner", "-q", ".nameWithOwner")
    runs = gh_json(f"repos/{repo}/actions/runs?head_sha={head}&per_page=100")["workflow_runs"]
    tests = [r for r in runs if r["name"] == "Tests" and r["status"] == "completed"]
    if not tests:
        die(f"no completed `Tests` run for HEAD {head[:9]}. Push it and wait for CI first.")
    tests.sort(key=lambda r: r["run_number"], reverse=True)
    run_info = tests[0]

    jobs = gh_json(f"repos/{repo}/actions/runs/{run_info['id']}/jobs?per_page=100")["jobs"]
    for plat, job_name in JOBS.items():
        job = next((j for j in jobs if j["name"] == job_name), None)
        step = next((s for s in (job or {}).get("steps", []) if s["name"] == RENDER_STEP), None)
        if step is None or step["conclusion"] != "success":
            die(f"the {plat} render step did not succeed on {head[:9]} ({run_info['html_url']}).")

    with tempfile.TemporaryDirectory() as tmp:
        new: dict[str, Path] = {}
        meta: dict[str, dict] = {}
        for plat in JOBS:
            dest = Path(tmp) / plat
            run("gh", "run", "download", str(run_info["id"]), "-R", repo, "-n", f"screenshots-{plat}", "-D", str(dest))
            for png in sorted(dest.glob("*.png")):
                if not RENDERED.match(png.name) or not png.name.startswith(plat + "_"):
                    die(f"{png.name} in screenshots-{plat} does not match the rendered-file schema.")
                new[png.name] = png
            mf = dest / f"manifest-{plat}.json"
            meta[plat] = json.loads(mf.read_text()) if mf.is_file() else {}

        if run("git", "rev-parse", "HEAD") != head:
            die("HEAD moved during the pull.")

        for old in DOCS.glob("*.png"):
            if RENDERED.match(old.name) and old.name not in new:
                old.unlink()
                print(f"removed  {old.name}")
        for name, src in new.items():
            dst = DOCS / name
            state = "added  " if not dst.exists() else ("changed" if dst.read_bytes() != src.read_bytes() else None)
            if state:
                print(f"{state}  {name}")
            shutil.copyfile(src, dst)

    platforms = {}
    for plat in JOBS:
        files = sorted(n for n in new if n.startswith(plat + "_"))
        entry = {k: v for k, v in meta[plat].items() if k != "files"}
        platforms[plat] = {**entry, "files": files}
    manifest = {
        "commit": head,
        "run": run_info["html_url"],
        "scenarioSchemaVersion": 1,
        "platforms": platforms,
    }
    (DOCS / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n")
    print(f"Pulled {len(new)} images from {run_info['html_url']}")


if __name__ == "__main__":
    main()
