#!/usr/bin/env python3
"""Make each app's drawings.json from the one source (DRW-001 to DRW-005 and DRW-010 in
specs/areas/drawings.md).

    python3 -I scripts/build-drawings.py            write both apps' copies
    python3 -I scripts/build-drawings.py --check    fail if either copy differs from the source

Both modes first check the source and name every fault in it. `--root` points either mode at another
copy of the repository.
"""

from __future__ import annotations

import argparse
import importlib.util
import json
import math
import re
import sys
from pathlib import Path

SOURCE = "specs/data/drawings.json"
COPIES = ("ios/HomeBar/Resources/drawings.json", "android/app/src/main/assets/drawings.json")
VERSION = 1

# What a shape can be, and how many numbers it takes. `path` is a string instead.
NUMBERS = {"rect": 4, "circle": 3}
KINDS = ("path", *NUMBERS)
SHAPE_KEYS = (*KINDS, "paint", "corner", "turn", "about", "stroke", "round")
RECT_ONLY = ("corner", "turn", "about")
ROLES = ("glass", "liquid", "ice", "stem")

# Numbers each path command takes. Both apps' readers know these and no others.
PATH_COMMANDS = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "A": 7, "Z": 0}
PATH_TOKEN = re.compile(r"[A-Za-z]|-?(?:[0-9]*\.[0-9]+|[0-9]+)")


def catalog_glasses() -> tuple:
    """The glasses a look can name (CAT-062), as the catalog's own script lists them."""
    sys.dont_write_bytecode = True
    path = Path(__file__).resolve().parent / "convert-iba-catalog.py"
    spec = importlib.util.spec_from_file_location("convert_iba_catalog", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.GLASSES


def unique_keys(pairs: list) -> dict:
    keys = [key for key, _ in pairs]
    repeated = sorted({key for key in keys if keys.count(key) > 1})
    if repeated:
        raise ValueError(f"repeated key {', '.join(repeated)}")
    return dict(pairs)


def is_number(value) -> bool:
    return isinstance(value, (int, float)) and not isinstance(value, bool) and math.isfinite(value)


def are_numbers(value, count: int) -> bool:
    return isinstance(value, list) and len(value) == count and all(map(is_number, value))


def is_path(data) -> bool:
    """Whether [data] is path data both apps can read: a move first, and each command's numbers whole."""
    if not isinstance(data, str) or PATH_TOKEN.sub("", data).strip(" ,"):
        return False
    tokens = PATH_TOKEN.findall(data)
    if not tokens or tokens[0] not in ("M", "m"):
        return False
    at = 0
    while at < len(tokens):
        takes = PATH_COMMANDS.get(tokens[at].upper())
        end = at + 1
        while end < len(tokens) and not tokens[end].isalpha():
            end += 1
        given = end - at - 1
        if takes is None or (given != 0 if takes == 0 else given == 0 or given % takes):
            return False
        # An arc is part of a circle: its two radii are the same.
        if takes == 7 and any(float(tokens[i]) != float(tokens[i + 1]) for i in range(at + 1, end, 7)):
            return False
        at = end
    return True


def shape_faults(shape) -> list[str]:
    if not isinstance(shape, dict):
        return ["is not an object"]
    faults = [f"has an unknown key {key}" for key in shape if key not in SHAPE_KEYS]
    kinds = [kind for kind in KINDS if kind in shape]
    if len(kinds) != 1:
        faults.append(f"needs exactly one of path, rect and circle, and has {len(kinds)}")
    for kind in kinds:
        if kind == "path":
            if not is_path(shape["path"]):
                faults.append("has a path the apps can't read")
        elif not are_numbers(shape[kind], NUMBERS[kind]):
            faults.append(f"has a {kind} that isn't {NUMBERS[kind]} numbers")
    for key in RECT_ONLY:
        if key in shape and "rect" not in shape:
            faults.append(f"has a {key} and isn't a rect")
    for key in ("corner", "turn", "stroke"):
        if key in shape and not is_number(shape[key]):
            faults.append(f"has a {key} that isn't a number")
    if "about" in shape and not are_numbers(shape["about"], 2):
        faults.append("has an about that isn't 2 numbers")
    if "round" in shape and not isinstance(shape["round"], bool):
        faults.append("has a round that isn't true or false")
    if shape.get("paint") not in ROLES:
        faults.append(f"has the paint {shape.get('paint')!r}, which isn't a role")
    return faults


def source_faults(source, glasses: tuple) -> list[str]:
    if not isinstance(source, dict):
        return ["the file is not an object"]
    faults = [f"unknown key {key}" for key in source if key not in ("drawingsVersion", "glasses")]
    if type(source.get("drawingsVersion")) is not int or source["drawingsVersion"] != VERSION:
        faults.append(f"drawingsVersion is {source.get('drawingsVersion')!r}, expected {VERSION}")
    drawn = source.get("glasses")
    if not isinstance(drawn, dict):
        return [*faults, "glasses is missing or not an object"]
    faults += [f"{name}: the glass has no drawing" for name in glasses if name not in drawn]
    faults += [f"{name}: not a glass in CAT-062" for name in drawn if name not in glasses]
    for name, glass in drawn.items():
        if not isinstance(glass, dict):
            faults.append(f"{name}: is not an object")
            continue
        faults += [f"{name}: unknown key {key}" for key in glass if key != "shapes"]
        shapes = glass.get("shapes")
        if not isinstance(shapes, list) or not shapes:
            faults.append(f"{name}: has no list of shapes")
            continue
        for number, shape in enumerate(shapes, 1):
            faults += [f"{name}: shape {number} {fault}" for fault in shape_faults(shape)]
    return faults


def written(source: dict) -> bytes:
    """The file the apps ship: one shape to a line, so a change to a drawing reads as one line."""
    glasses = []
    for name, glass in source["glasses"].items():
        shapes = ",\n".join(f"        {json.dumps(shape)}" for shape in glass["shapes"])
        glasses.append(f'    {json.dumps(name)}: {{\n      "shapes": [\n{shapes}\n      ]\n    }}')
    body = ",\n".join(glasses)
    text = f'{{\n  "drawingsVersion": {VERSION},\n  "glasses": {{\n{body}\n  }}\n}}\n'
    return text.encode("utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Make both apps' drawings.json from the source.")
    parser.add_argument("--check", action="store_true", help="fail if a shipped copy differs")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent)
    args = parser.parse_args()

    try:
        source = json.loads((args.root / SOURCE).read_text(encoding="utf-8"), object_pairs_hook=unique_keys)
    except (OSError, ValueError) as error:
        print(f"build-drawings: {SOURCE}: {error}", file=sys.stderr)
        return 1
    faults = source_faults(source, catalog_glasses())
    for fault in faults:
        print(f"build-drawings: {SOURCE}: {fault}", file=sys.stderr)
    if faults:
        return 1

    drawings = written(source)
    if args.check:
        stale = [c for c in COPIES if not (args.root / c).is_file() or (args.root / c).read_bytes() != drawings]
        for copy in stale:
            print(f"build-drawings: {copy} differs from {SOURCE}; run `make drawings`", file=sys.stderr)
        if not stale:
            print("Both drawings copies match their source.")
        return 1 if stale else 0
    for copy in COPIES:
        (args.root / copy).write_bytes(drawings)
        print(f"Wrote {copy}.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
