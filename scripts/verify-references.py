#!/usr/bin/env python3
"""Enforce the referential integrity of catalog.json (feature 002, FR-021).

Version 2 of the catalog replaced free-text ingredient names with references to a top-level
`ingredients` array. That buys the match engine id comparison instead of string comparison,
and it introduces exactly one new way to be wrong: a recipe line naming an ingredient that
is not there. At runtime such a recipe is skipped, which is correct and also invisible --
the person simply never sees that drink. This script is why they never reach that state.

Checked, per `specs/002-ingredient-pantry/contracts/catalog-format-v2.md`, for what version 3
changed about a recipe line `specs/008-recipe-options/contracts/catalog-format-v3.md`, for the
source version 4 added `specs/009-recipe-source/contracts/catalog-format-v4.md`, and for the
measures version 5 added `specs/010-iba-catalog/contracts/measures-iba.md`:

  1. every recipe line's ingredientId resolves
  2. no two ingredients share an id
  3. no two ingredients share a name after the filtering contract's normalisation
  4. every category is one of the eight known values
  5. no ingredient name or recipe line is structurally malformed, including a line's `amount`,
     `unit` and `optional`, and the absence of the version 2 `measure` key. `amount` and `unit`
     must be one of the combinations in measures-iba.md
  6. a recipe's `source`, unless absent or null, is an object with a non-blank `name` and no
     unknown key, and its `url`, if any, is an https web address
  7. one source is spelled one way (case and spacing) and has one `edition`, absent included

Deliberately NOT checked: whether every ingredient is referenced by some recipe. A curated
superset is permitted (FR-029), so an unreferenced ingredient is valid data, not a defect.
The cost of that decision is that a dead entry can accumulate unnoticed; the reviewing eye
is the only check on catalog breadth.

Both platform copies are verified, not just one. `verify-catalog` already asserts the two are
byte-identical, so checking both is redundant by construction -- which is the point: if that
assumption ever breaks, this script says so rather than inheriting it.

    python3 -I scripts/verify-references.py [PATH ...]    check these instead of the two copies
"""

from __future__ import annotations

import json
import re
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

COPIES = (
    ROOT / "ios/HomeBar/Resources/catalog.json",
    ROOT / "android/app/src/main/assets/catalog.json",
)

CATEGORIES = frozenset(
    {"spirit", "liqueur", "mixer", "juice", "syrup", "bitters", "garnish", "other"}
)


def normalise(name: str) -> str:
    """The normalisation from contracts/filtering.md, duplicated here on purpose.

    This script must run with no toolchain, so it cannot call either platform's
    implementation. The duplication is a liability and is accepted knowingly: if the contract's
    sequence changes, this function changes with it, and `filter-cases.json` is what proves the
    platforms agree. What this copy exists to catch is a duplicate name in the authored file.
    """
    decomposed = unicodedata.normalize("NFD", name.strip())
    stripped = "".join(c for c in decomposed if not 0x0300 <= ord(c) <= 0x036F)
    return stripped.replace("\u00df", "ss").replace("\u1e9e", "ss").lower()


UUID = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


def canon(value: object) -> str | None:
    """A UUID in its canonical lower-case form, or None if it is not a UUID.

    Identifiers compare case-insensitively on both platforms (catalog-format-v2.md, "Identifier
    comparison"), so this gate must too: otherwise a reference differing only in case passes here
    and is skipped by a decoder that does not canonicalise.
    """
    return value.lower() if isinstance(value, str) and UUID.match(value) else None


SOURCE_KEYS = frozenset({"name", "edition", "collection", "url"})
# "A web address" in catalog-format-v4.md. Use with fullmatch: `$` would let a line break through.
WEB_ADDRESS = re.compile(
    r"https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+"
    r"([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?"
)

# The combinations in measures-iba.md. No unit means a count, or no measure at all.
UNITS = (
    "ml", "dash", "drop", "barspoon", "teaspoon", "tablespoon", "shot", "splash", "pinch", "top"
)
AMOUNT_FORBIDDEN = ("splash", "pinch", "top")
QUARTER_UNITS = ("barspoon", "teaspoon", "tablespoon")
MAX_AMOUNT = 10000


def is_amount(value: object) -> bool:
    """A JSON number, a positive multiple of 0.25 up to 10000. `bool` is an `int` to Python."""
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        return False
    return 0 < value <= MAX_AMOUNT and value * 4 == int(value * 4)


def line_problems(line: dict) -> list[str]:
    """The catalog v5 rules for a line's optional keys. Absent and `null` mean the same.

    `amount` and `unit` are each reported once. An unknown `unit` skips the rules that depend on
    it, and a bad `amount` still counts as an amount.
    """
    problems: list[str] = []
    if "measure" in line:
        problems.append("measure is the version 2 key and must not appear")
    amount, unit, optional = line.get("amount"), line.get("unit"), line.get("optional")
    known = unit is None or unit in UNITS
    if not known:
        problems.append(f"unit {unit!r} is not one of {', '.join(UNITS)}")
    if amount is None:
        if known and unit is not None and unit not in AMOUNT_FORBIDDEN:
            problems.append(f"unit {unit!r} is present with no amount")
    elif not is_amount(amount):
        problems.append(f"amount {amount!r} is not a multiple of 0.25 up to {MAX_AMOUNT}")
    elif unit in AMOUNT_FORBIDDEN:
        problems.append(f"amount {amount!r} must be absent with unit {unit!r}")
    elif unit == "ml" and amount * 2 != int(amount * 2):
        problems.append(f"amount {amount!r} on an ml line is not a multiple of 0.5")
    elif known and unit != "ml" and unit not in QUARTER_UNITS and amount != int(amount):
        problems.append(f"amount {amount!r} must be a whole number with unit {unit or 'none (a count)'}")
    if optional is not None and not isinstance(optional, bool):
        problems.append(f"optional {optional!r} is not true or false")
    preparation = line.get("preparation")
    if preparation is not None and not str(preparation).strip():
        problems.append("preparation is present but blank")
    return problems


def source_problems(recipes: list) -> list[str]:
    """The catalog v4 rules for `source`, within one recipe and across all of them."""
    problems: list[str] = []
    # Grouping key to spelling as written to edition to the recipes saying so.
    sources: dict[str, dict[str, dict[str, list[str]]]] = {}

    for index, recipe in enumerate(recipes):
        if not isinstance(recipe, dict):
            continue
        label = recipe.get("name") or f"recipes[{index}]"
        source = recipe.get("source")
        if source is None:
            continue
        if not isinstance(source, dict):
            problems.append(f"{label}: source is not an object")
            continue
        unknown = sorted(source.keys() - SOURCE_KEYS)
        if unknown:
            problems.append(f"{label}: source has unknown keys: {', '.join(unknown)}")
        url = source.get("url")
        if url is not None and not (isinstance(url, str) and WEB_ADDRESS.fullmatch(url)):
            problems.append(f"{label}: source.url is not an https web address: {url!r}")
        name = source.get("name")
        if not isinstance(name, str) or not name.strip():
            problems.append(f"{label}: source.name is missing or blank")
            continue
        key = " ".join(name.split()).lower()
        # As JSON text, so that absent (null) is a value and any type can be compared.
        edition = json.dumps(source.get("edition"), ensure_ascii=False)
        editions = sources.setdefault(key, {}).setdefault(name, {})
        editions.setdefault(edition, []).append(str(label))

    for spellings in sources.values():
        if len(spellings) > 1:
            found = "; ".join(
                f"{name!r} in {', '.join(n for names in editions.values() for n in names)}"
                for name, editions in spellings.items()
            )
            problems.append(f"one source is spelled {len(spellings)} ways: {found}")
        for name, editions in spellings.items():
            if len(editions) > 1:
                found = "; ".join(
                    f"{'none' if edition == 'null' else edition} in {', '.join(names)}"
                    for edition, names in editions.items()
                )
                problems.append(f"source {name!r} has different editions: {found}")

    return problems


def check(path: Path) -> list[str]:
    resolved = path.resolve()
    rel = resolved.relative_to(ROOT) if resolved.is_relative_to(ROOT) else path
    try:
        doc = json.loads(path.read_text())
    except FileNotFoundError:
        return [f"{rel}: missing"]
    except json.JSONDecodeError as exc:
        return [f"{rel}: not valid JSON -- {exc}"]

    problems: list[str] = []

    if doc.get("schemaVersion") != 5:
        problems.append(f"{rel}: schemaVersion is {doc.get('schemaVersion')!r}, expected 5")

    ingredients = doc.get("ingredients")
    recipes = doc.get("recipes")
    if not isinstance(ingredients, list) or not isinstance(recipes, list):
        problems.append(f"{rel}: needs both an 'ingredients' and a 'recipes' array")
        return problems

    by_id: dict[str, dict] = {}
    by_name: dict[str, str] = {}

    for index, ing in enumerate(ingredients):
        where = f"{rel}: ingredients[{index}]"
        if not isinstance(ing, dict):
            problems.append(f"{where}: not an object")
            continue
        ing_id, name, category = canon(ing.get("id")), ing.get("name"), ing.get("category")

        if ing_id is None:
            problems.append(f"{where}: id is missing or not a UUID: {ing.get('id')!r}")
        elif ing_id in by_id:
            problems.append(f"{where}: id {ing_id} duplicates {by_id[ing_id]['name']!r}")
        else:
            by_id[ing_id] = ing

        if not isinstance(name, str) or not name.strip():
            problems.append(f"{where}: missing or blank name")
        else:
            key = normalise(name)
            if key in by_name:
                problems.append(
                    f"{where}: name {name!r} collides with {by_name[key]!r} "
                    f"after normalisation (both become {key!r})"
                )
            else:
                by_name[key] = name

        if category not in CATEGORIES:
            problems.append(
                f"{where}: category {category!r} is not one of "
                f"{', '.join(sorted(CATEGORIES))}"
            )

    # Separate from the loop below, which skips a recipe whose lines are unreadable.
    problems.extend(f"{rel}: {p}" for p in source_problems(recipes))

    for r_index, recipe in enumerate(recipes):
        if not isinstance(recipe, dict):
            problems.append(f"{rel}: recipes[{r_index}]: not an object")
            continue
        label = recipe.get("name") or f"recipes[{r_index}]"
        lines = recipe.get("ingredients")
        if not isinstance(lines, list) or not lines:
            problems.append(f"{rel}: {label}: needs at least one ingredient line")
            continue
        for l_index, line in enumerate(lines):
            where = f"{rel}: {label}: ingredients[{l_index}]"
            if not isinstance(line, dict):
                problems.append(f"{where}: not an object")
                continue
            ref = canon(line.get("ingredientId"))
            if ref is None:
                problems.append(f"{where}: ingredientId is missing or not a UUID")
            elif ref not in by_id:
                problems.append(f"{where}: ingredientId {line.get('ingredientId')} is not in the catalog")
            problems.extend(f"{where}: {p}" for p in line_problems(line))

    return problems


def main() -> int:
    paths = [Path(arg) for arg in sys.argv[1:]] or list(COPIES)
    problems: list[str] = []
    for path in paths:
        problems.extend(check(path))

    if problems:
        print("verify-references: FAILED", file=sys.stderr)
        for p in problems:
            print(f"  {p}", file=sys.stderr)
        return 1

    doc = json.loads(paths[0].read_text())
    referenced = {
        line["ingredientId"].lower()
        for recipe in doc["recipes"]
        for line in recipe["ingredients"]
    }
    total = len(doc["ingredients"])
    print(
        f"References resolve: {total} ingredients, "
        f"{len(referenced)} referenced, {total - len(referenced)} unreferenced "
        f"(permitted by FR-029), across {len(doc['recipes'])} recipes."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
