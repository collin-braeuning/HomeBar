#!/usr/bin/env python3
"""One-off conversion of catalog.json from format v2 to v3 (feature 008).

    python3 -I scripts/convert-catalog-v3.py [PATH]    rewrite a v2 catalog as v3, in place
    python3 -I scripts/convert-catalog-v3.py --check   prove no line reads differently (008 SC-001)

The mapping is research R1 and the optional lines are research R2, both under
specs/008-recipe-options/. The rewrite edits the text of each line object instead of
re-serialising the document, so key order and formatting survive and the diff stays small.

PATH defaults to the iOS copy. Copy the result over the Android copy byte for byte.

--check renders every line of the v2 catalog and of both v3 copies in ml, as
`[measure] [name] [preparation]`, and fails on any difference. The conversion overwrites the v2
file, so v2 is read from the last commit that held it.
"""

from __future__ import annotations

import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
IOS = ROOT / "ios/HomeBar/Resources/catalog.json"
ANDROID = ROOT / "android/app/src/main/assets/catalog.json"
V2_SOURCE = "e884a67:ios/HomeBar/Resources/catalog.json"

# Research R2: (recipe name, ingredient name).
OPTIONAL = frozenset(
    {
        ("Old Fashioned", "Orange"),
        ("Negroni", "Orange"),
        ("Cosmopolitan", "Orange"),
        ("Boulevardier", "Orange"),
        ("Martini", "Lemon"),
        ("Sazerac", "Lemon"),
        ("French 75", "Lemon"),
        ("Daiquiri", "Lime"),
        ("Gimlet", "Lime"),
        ("Moscow Mule", "Lime"),
        ("Gin and Tonic", "Lime"),
        ("Dark and Stormy", "Lime"),
        ("Aperol Spritz", "Orange"),
        ("Manhattan", "Cocktail cherry"),
        ("Espresso Martini", "Coffee beans"),
        ("Penicillin", "Candied ginger"),
        ("Mai Tai", "Mint"),
        ("Margarita", "Salt"),
        ("Sidecar", "Sugar"),
    }
)

# A line object is the only flat object that carries an ingredientId.
LINE = re.compile(r'\{[^{}]*"ingredientId"[^{}]*\}')
MEASURE = re.compile(r"(\d+)(?: (ml|dash|dashes))?")


def structured(measure: str) -> dict:
    """A v2 measure string as v3 keys. Refuses anything research R1 does not list."""
    match = MEASURE.fullmatch(measure)
    if not match:
        raise SystemExit(f"convert-catalog-v3: unrecognised measure {measure!r}")
    amount, unit = int(match.group(1)), match.group(2)
    if unit is None:
        return {"amount": amount}
    return {"amount": amount, "unit": "ml" if unit == "ml" else "dash"}


def convert(text: str) -> str:
    doc = json.loads(text)
    if doc.get("schemaVersion") != 2:
        raise SystemExit(
            f"convert-catalog-v3: schemaVersion is {doc.get('schemaVersion')!r}, expected 2"
        )
    names = {i["id"].lower(): i["name"] for i in doc["ingredients"]}

    lines: list[dict] = []
    found: dict[tuple[str, str], int] = {}
    for recipe in doc["recipes"]:
        for line in recipe["ingredients"]:
            key = (recipe["name"], names[line["ingredientId"].lower()])
            converted: dict = {}
            for name, value in line.items():
                if name == "measure":
                    if value is not None:
                        converted.update(structured(value))
                else:
                    converted[name] = value
            if key in OPTIONAL:
                converted["optional"] = True
                found[key] = found.get(key, 0) + 1
            lines.append(converted)

    missing = sorted(OPTIONAL - found.keys())
    repeated = sorted(key for key, count in found.items() if count > 1)
    if missing or repeated:
        raise SystemExit(
            f"convert-catalog-v3: optional lines not found: {missing}; "
            f"matching more than one line: {repeated}"
        )

    blocks = list(LINE.finditer(text))
    if len(blocks) != len(lines):
        raise SystemExit(
            f"convert-catalog-v3: found {len(blocks)} line objects in the text, "
            f"{len(lines)} in the document"
        )

    pieces: list[str] = []
    end = 0
    for block, line in zip(blocks, lines):
        inner = block.group(0).split("\n")
        indent = inner[1][: len(inner[1]) - len(inner[1].lstrip())]
        body = ",\n".join(
            f"{indent}{json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}" for k, v in line.items()
        )
        pieces += [text[end : block.start()], "{\n", body, "\n", inner[-1]]
        end = block.end()
    pieces.append(text[end:])

    result, count = re.subn(r'("schemaVersion":\s*)2\b', r"\g<1>3", "".join(pieces))
    if count != 1:
        raise SystemExit(f"convert-catalog-v3: replaced {count} schemaVersion values, expected 1")

    # The text rewrite must say exactly what the parsed rewrite says.
    expected = json.loads(text)
    expected["schemaVersion"] = 3
    remaining = iter(lines)
    for recipe in expected["recipes"]:
        recipe["ingredients"] = [next(remaining) for _ in recipe["ingredients"]]
    if json.loads(result) != expected:
        raise SystemExit("convert-catalog-v3: the rewritten text does not match the conversion")
    return result


def measure_v3(line: dict) -> str | None:
    """The ml-mode measure text (UNT-016 in specs/areas/units.md)."""
    amount, unit = line.get("amount"), line.get("unit")
    if amount is None:
        return None
    if unit is None:
        return str(amount)
    if unit == "dash":
        return "1 dash" if amount == 1 else f"{amount} dashes"
    return f"{amount} ml"


def render(doc: dict, version: int) -> list[str]:
    names = {i["id"].lower(): i["name"] for i in doc["ingredients"]}
    rendered = []
    for recipe in doc["recipes"]:
        for index, line in enumerate(recipe["ingredients"]):
            measure = line.get("measure") if version == 2 else measure_v3(line)
            parts = (measure, names[line["ingredientId"].lower()], line.get("preparation"))
            text = " ".join(part for part in parts if part)
            rendered.append(f"{recipe['name']}[{index}]: {text}")
    return rendered


def check() -> int:
    old = subprocess.run(
        ["git", "show", V2_SOURCE], cwd=ROOT, check=True, capture_output=True, encoding="utf-8"
    ).stdout
    before = render(json.loads(old), 2)
    failed = False
    for path in (IOS, ANDROID):
        rel = path.relative_to(ROOT)
        doc = json.loads(path.read_text(encoding="utf-8"))
        after = render(doc, 3)
        differences = [f"  {a!r} became {b!r}" for a, b in zip(before, after) if a != b]
        if len(before) != len(after):
            differences.append(f"  {len(before)} lines became {len(after)}")
        if differences:
            failed = True
            print(f"convert-catalog-v3: {rel} reads differently in ml:", file=sys.stderr)
            print("\n".join(differences), file=sys.stderr)
        else:
            print(f"{rel}: all {len(after)} lines render in ml as they did in v2.")
    return 1 if failed else 0


def main() -> int:
    args = sys.argv[1:]
    if args == ["--check"]:
        return check()
    if len(args) > 1 or (args and args[0].startswith("-")):
        print("usage: convert-catalog-v3.py [PATH | --check]", file=sys.stderr)
        return 2
    path = Path(args[0]) if args else IOS
    path.write_bytes(convert(path.read_bytes().decode("utf-8")).encode("utf-8"))
    print(f"Converted {path} to schemaVersion 3, {len(OPTIONAL)} lines optional.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
