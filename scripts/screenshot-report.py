#!/usr/bin/env python3
"""Summarise how this run's rendered screenshots differ from docs/screenshots/ (feature 005, SC-006).

Usage: screenshot-report.py <ios-dir> <android-dir>
Writes Markdown to stdout. Exits 0 on any difference; fails only if an artifact directory is
missing or holds no images, because then nothing was compared.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

DOCS = Path(__file__).resolve().parent.parent / "docs/screenshots"
RENDERED = re.compile(r"^(ios|android)_[0-9]+(pt|dp)_.+\.png$")


def main() -> int:
    new: dict[str, bytes] = {}
    for arg in sys.argv[1:3]:
        d = Path(arg)
        pngs = sorted(d.glob("*.png")) if d.is_dir() else []
        if not pngs:
            print(f"Missing screenshot artifact: {arg}", file=sys.stderr)
            return 1
        new.update({p.name: p.read_bytes() for p in pngs})

    old = {p.name: p for p in DOCS.glob("*.png") if RENDERED.match(p.name)}
    changed = sorted(n for n in new if n in old and old[n].read_bytes() != new[n])
    added = sorted(n for n in new if n not in old)
    removed = sorted(n for n in old if n not in new)
    same = len(new) - len(changed) - len(added)

    print("## Screenshot report\n")
    print(f"{len(new)} rendered, {same} identical to `docs/screenshots/`.\n")
    for title, names in (("Would change", changed), ("Would be added", added), ("Would be removed", removed)):
        if names:
            print(f"### {title} ({len(names)})\n")
            print("\n".join(f"- `{n}`" for n in names) + "\n")
    if not (changed or added or removed):
        print("No differences: committed images match this render.")
    else:
        print("Run `make screenshots-pull` to refresh them from this run.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
