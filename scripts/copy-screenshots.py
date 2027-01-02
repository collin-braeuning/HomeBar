#!/usr/bin/env python3
"""Copy a local screenshot render into docs/screenshots/ (SCI-032 to SCI-036 in
specs/areas/screenshots-and-ci.md).

Usage: copy-screenshots.py [ios] [android]

With no arguments, copies every platform that has a render in .build/screenshots/<platform>/.
Each platform is handled on its own, because iOS renders on a Mac and Android on a machine with
the Android SDK, often in different commits:

  * Refuses, copying nothing for that platform, unless every image the scenario contract lists for
    it is in the render folder. Extra files there (left from an older contract) are ignored.
  * Removes that platform's rendered files in docs/screenshots/ whose scenario is gone, and never
    touches device captures (files whose device field is not `<width>pt` or `<width>dp`).
  * Rewrites only that platform's entry in docs/screenshots/manifest.json: the commit, whether the
    tree had uncommitted changes, the host OS, the renderer's toolchain and the file list.

Stdlib only, and runs without make, so the Windows PC can run it as
`python -I scripts\\copy-screenshots.py android`.
"""

from __future__ import annotations

import json
import platform
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "docs/screenshots"
RENDERS = ROOT / ".build/screenshots"
CONTRACT = ROOT / "specs/contracts/screenshots/scenarios.json"
MANIFEST = DOCS / "manifest.json"
UNITS = {"ios": "pt", "android": "dp"}
SIZE_KEYS = ("compact", "expanded")
RENDERED = re.compile(r"^(ios|android)_[0-9]+(pt|dp)_.+\.png$")


def die(msg: str) -> None:
    sys.exit(f"screenshots-copy: {msg}")


def git(*args: str) -> str:
    try:
        return subprocess.run(
            ["git", *args], cwd=ROOT, check=True, capture_output=True, text=True
        ).stdout
    except (OSError, subprocess.CalledProcessError) as error:
        die(f"git {' '.join(args)} failed ({error}). Run this from a HomeBar clone with git on PATH.")
        raise  # unreachable; keeps type checkers quiet


def expected_files(contract: dict, plat: str) -> list[str]:
    """File names per SCI-029: <platform>_<width><unit>_<screen>-<size>[-<variant>].png"""
    names = []
    for scenario in contract["scenarios"]:
        for size in scenario.get("sizes", list(SIZE_KEYS)):
            if plat not in contract["sizes"][size]:
                continue  # a foldable size, which only Android has (SCI-009)
            width = contract["sizes"][size][plat]["width"]
            variant = f"-{scenario['variant']}" if scenario.get("variant") else ""
            names.append(f"{plat}_{width}{UNITS[plat]}_{scenario['screen']}-{size}{variant}.png")
    return sorted(names)


def host() -> str:
    system = platform.system()
    if system == "Darwin":
        return f"macOS {platform.mac_ver()[0]} {platform.machine()}"
    if system == "Windows":
        return f"Windows {platform.release()} ({platform.version()}) {platform.machine()}"
    return f"{system} {platform.release()} {platform.machine()}"


def uncommitted_changes() -> bool:
    """True if anything outside docs/screenshots/ differs from HEAD, untracked files included."""
    for line in git("status", "--porcelain").splitlines():
        path = line[3:].strip().strip('"')
        if " -> " in path:
            path = path.split(" -> ", 1)[1]
        if not path.startswith("docs/screenshots/"):
            return True
    return False


def check_platform(plat: str, contract: dict) -> tuple[list[str], dict]:
    """The contract's file names for `plat` and the renderer's toolchain, or exit if incomplete."""
    source = RENDERS / plat
    wanted = expected_files(contract, plat)
    missing = [name for name in wanted if not (source / name).is_file()]
    if missing:
        die(
            f"the {plat} render in {source} is missing {len(missing)} of {len(wanted)} images, so "
            f"nothing was copied for {plat}. Missing: {', '.join(missing)}. Render again first."
        )
    renderer_manifest = source / f"manifest-{plat}.json"
    if not renderer_manifest.is_file():
        die(f"{renderer_manifest} is missing, so the toolchain can't be recorded. Render again first.")
    toolchain = {
        key: value
        for key, value in json.loads(renderer_manifest.read_text(encoding="utf-8")).items()
        if key not in ("files", "scenarioSchemaVersion")
    }
    return wanted, toolchain


def copy_platform(plat: str, wanted: list[str], toolchain: dict) -> dict:
    source = RENDERS / plat
    wanted_set = set(wanted)
    for old in sorted(DOCS.glob(f"{plat}_*.png")):
        if RENDERED.match(old.name) and old.name not in wanted_set:
            old.unlink()
            print(f"removed  {old.name}")
    for name in wanted:
        src, dst = source / name, DOCS / name
        state = "added  " if not dst.exists() else ("changed" if dst.read_bytes() != src.read_bytes() else None)
        if state:
            print(f"{state}  {name}")
        shutil.copyfile(src, dst)

    return {
        "commit": git("rev-parse", "HEAD").strip(),
        "uncommittedChanges": uncommitted_changes(),
        "host": host(),
        **toolchain,
        "files": wanted,
    }


def main(argv: list[str]) -> int:
    requested = argv or [p for p in UNITS if (RENDERS / p).is_dir()]
    unknown = [p for p in requested if p not in UNITS]
    if unknown:
        die(f"unknown platform {', '.join(unknown)}; use ios, android or both.")
    if not requested:
        die(f"no render found in {RENDERS}. Run `make ios-screenshots` or `make android-screenshots` first.")

    contract = json.loads(CONTRACT.read_text(encoding="utf-8"))
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8")) if MANIFEST.is_file() else {}
    platforms = manifest.get("platforms", {})

    # Check every requested platform before copying any, so a refusal leaves the folder untouched.
    checked = {plat: check_platform(plat, contract) for plat in requested}
    for plat, (wanted, toolchain) in checked.items():
        entry = copy_platform(plat, wanted, toolchain)
        platforms[plat] = entry
        note = " (with uncommitted changes)" if entry["uncommittedChanges"] else ""
        print(f"Copied {len(entry['files'])} {plat} images rendered at {entry['commit'][:9]}{note} on {entry['host']}.")

    manifest = {
        "scenarioSchemaVersion": contract["schemaVersion"],
        "platforms": {p: platforms[p] for p in UNITS if p in platforms},
    }
    MANIFEST.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print("Commit docs/screenshots/ as its own commit.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
