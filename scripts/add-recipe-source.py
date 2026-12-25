#!/usr/bin/env python3
"""One-off conversion of catalog.json from format v3 to v4 (feature 009).

    python3 -I scripts/add-recipe-source.py [PATH]    rewrite a v3 catalog as v4, in place

Every recipe gets the HomeBar source (decision A6), immediately after `descriptor`. The document
is written back with a two-space indent, which is the formatting it already has.

PATH defaults to the iOS copy. Copy the result over the Android copy byte for byte.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
IOS = ROOT / "ios/HomeBar/Resources/catalog.json"


def add_source(recipe: dict) -> dict:
    if "source" in recipe or "descriptor" not in recipe:
        raise SystemExit(
            f"add-recipe-source: {recipe.get('name')!r} has a source already, or no descriptor"
        )
    converted: dict = {}
    for key, value in recipe.items():
        converted[key] = value
        if key == "descriptor":
            converted["source"] = {"name": "HomeBar"}
    return converted


def convert(text: str) -> str:
    doc = json.loads(text)
    if doc.get("schemaVersion") != 3:
        raise SystemExit(
            f"add-recipe-source: schemaVersion is {doc.get('schemaVersion')!r}, expected 3"
        )
    doc["schemaVersion"] = 4
    doc["recipes"] = [add_source(recipe) for recipe in doc["recipes"]]
    return json.dumps(doc, indent=2, ensure_ascii=False) + "\n"


def main() -> int:
    args = sys.argv[1:]
    if len(args) > 1 or (args and args[0].startswith("-")):
        print("usage: add-recipe-source.py [PATH]", file=sys.stderr)
        return 2
    path = Path(args[0]) if args else IOS
    path.write_bytes(convert(path.read_bytes().decode("utf-8")).encode("utf-8"))
    print(f"Converted {path} to schemaVersion 4.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
