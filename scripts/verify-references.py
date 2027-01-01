#!/usr/bin/env python3
"""Enforce the referential integrity of catalog.json (CAT-057 in specs/areas/catalog-format.md).

Version 2 of the catalog replaced free-text ingredient names with references to a top-level
`ingredients` array. That buys the match engine id comparison instead of string comparison,
and it introduces exactly one new way to be wrong: a recipe line naming an ingredient that
is not there. At runtime such a recipe is skipped, which is correct and also invisible --
the person simply never sees that drink. This script is why they never reach that state.

Checked, per CAT-057, against the format at version 11 (CAT-001 to CAT-044 and CAT-072 to CAT-076 in
specs/areas/catalog-format.md, which fold in what versions 2 to 4 added):

  1. every recipe line's ingredientId resolves, and so does each alternative's, which is none the line
     already names
  2. no two ingredients share an id
  3. no two ingredients share a name after PAN-022's normalisation (CAT-030)
  4. every category is one of the eight known values; an `alwaysOwned` is `true`; and every ingredient has
     a color light enough for its near-black picture, unless it is always owned, when it has none (CAT-071)
  5. no ingredient name or recipe line is structurally malformed, including a line's `amount`,
     `unit` and `optional`, and the absence of the version 2 `measure` key. `amount` and `unit`
     must be one of the combinations in CAT-038.
     A `brand` is a non-blank string, and a line has at most MAX_ALTERNATIVES alternatives, the same
     number each app's reader keeps (CAT-075)
  6. a recipe's `source`, unless absent or null, is an object with a non-blank `name` and no
     unknown key, and its `url`, if any, is an https web address
  7. one source is spelled one way (case and spacing)
  8. every spirit names a liquor and no other ingredient does; every liquor named is listed and every
     one listed is used; and each entry has a name of its own and a `#RRGGBB` color (CAT-076)

Deliberately NOT checked: whether every ingredient is referenced by some recipe. A curated
superset is permitted (CAT-031), so an unreferenced ingredient is valid data, not a defect.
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
    """The normalisation of PAN-022 (specs/areas/pantry.md), duplicated here on purpose.

    This script must run with no toolchain, so it cannot call either platform's
    implementation. The duplication is a liability and is accepted knowingly: if the contract's
    sequence changes, this function changes with it, and `filter-cases.json` is what proves the
    platforms agree. What this copy exists to catch is a duplicate name in the authored file.
    """
    decomposed = unicodedata.normalize("NFD", name.strip())
    stripped = "".join(c for c in decomposed if not 0x0300 <= ord(c) <= 0x036F)
    return stripped.replace("\u00df", "ss").replace("\u1e9e", "ss").lower()


# The most alternatives a line has (CAT-075). Each app's reader keeps the same number.
MAX_ALTERNATIVES = 2
APP_LIMITS = (
    (ROOT / "android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt", r"const val MAX_ALTERNATIVES = (\d+)"),
    (ROOT / "ios/HomeBar/Sources/Catalog/CatalogLineDecoder.swift", r"static let maxAlternatives = (\d+)"),
)

HEX_COLOR = re.compile(r"#[0-9A-Fa-f]{6}")
PICTURE = "#17171B"
UUID = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


def contrast(one: str, other: str) -> float:
    """WCAG's contrast ratio between two `#RRGGBB` colors."""

    def luminance(color: str) -> float:
        channels = [int(color[at : at + 2], 16) / 255 for at in (1, 3, 5)]
        red, green, blue = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in channels]
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue

    low, high = sorted((luminance(one), luminance(other)))
    return (high + 0.05) / (low + 0.05)


def canon(value: object) -> str | None:
    """A UUID in its canonical lower-case form, or None if it is not a UUID.

    Identifiers compare case-insensitively on both platforms (CAT-026), so this gate must too:
    otherwise a reference differing only in case passes here and is skipped by a decoder that
    does not canonicalise.
    """
    return value.lower() if isinstance(value, str) and UUID.match(value) else None


SOURCE_KEYS = frozenset({"name", "edition", "collection", "url"})
# "A web address" in CAT-044. Use with fullmatch: `$` would let a line break through.
WEB_ADDRESS = re.compile(
    r"https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+"
    r"([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?"
)

# The combinations in CAT-038. No unit means a count, or no measure at all.
UNITS = (
    "ml", "dash", "drop", "barspoon", "teaspoon", "tablespoon", "shot", "splash", "pinch", "top", "g"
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
    """The catalog's rules for a line's optional keys. Absent and `null` mean the same.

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


def brand_problems(entry: dict) -> list[str]:
    brand = entry.get("brand")
    if brand is not None and not (isinstance(brand, str) and brand.strip()):
        return [f"brand {brand!r} is not a non-blank string"]
    return []


def alternative_problems(line: dict, by_id: dict) -> list[str]:
    """A line's `alternatives` (CAT-072, CAT-075), each problem starting with its path."""
    alternatives = line.get("alternatives")
    if alternatives is None:
        return []
    if not isinstance(alternatives, list):
        return ["alternatives is not a list"]
    problems: list[str] = []
    if len(alternatives) > MAX_ALTERNATIVES:
        problems.append(f"alternatives has {len(alternatives)}, more than {MAX_ALTERNATIVES}")
    named = {canon(line.get("ingredientId"))}
    for index, item in enumerate(alternatives):
        where = f"alternatives[{index}]"
        if not isinstance(item, dict):
            problems.append(f"{where}: not an object")
            continue
        ref = canon(item.get("ingredientId"))
        if ref is None:
            problems.append(f"{where}: ingredientId is missing or not a UUID")
        elif ref not in by_id:
            problems.append(f"{where}: ingredientId {item.get('ingredientId')} is not in the catalog")
        elif ref in named:
            problems.append(f"{where}: ingredientId {item.get('ingredientId')} is already on the line")
        named.add(ref)
        problems.extend(f"{where}: {p}" for p in brand_problems(item))
    return problems


def limit_problems() -> list[str]:
    """Where an app's limit is missing or differs from this script's (CAT-075)."""
    problems: list[str] = []
    for path, pattern in APP_LIMITS:
        found = re.findall(pattern, path.read_text(encoding="utf-8"))
        where = path.relative_to(ROOT).as_posix()
        if len(found) != 1:
            problems.append(f"{where}: expected one alternatives limit, found {len(found)}")
        elif int(found[0]) != MAX_ALTERNATIVES:
            problems.append(f"{where}: the alternatives limit is {found[0]}, not {MAX_ALTERNATIVES}")
    return problems


def source_problems(recipes: list) -> list[str]:
    """The catalog v4 rules for `source`, within one recipe and across all of them."""
    problems: list[str] = []
    # Grouping key to spelling as written to the recipes saying so.
    sources: dict[str, dict[str, list[str]]] = {}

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
        sources.setdefault(key, {}).setdefault(name, []).append(str(label))

    for spellings in sources.values():
        if len(spellings) > 1:
            found = "; ".join(
                f"{name!r} in {', '.join(names)}" for name, names in spellings.items()
            )
            problems.append(f"one source is spelled {len(spellings)} ways: {found}")

    return problems


def liquor_problems(doc: dict) -> list[str]:
    """The shipped catalog's liquors and each ingredient's (CAT-076)."""
    liquors = doc.get("liquors")
    if not isinstance(liquors, list):
        return ["needs a 'liquors' array"]
    problems: list[str] = []
    names: list[str] = []
    for index, entry in enumerate(liquors):
        where = f"liquors[{index}]"
        if not isinstance(entry, dict):
            problems.append(f"{where}: not an object")
            continue
        name, color = entry.get("name"), entry.get("color")
        if not isinstance(name, str) or not name.strip():
            problems.append(f"{where}: missing or blank name")
        elif name in names:
            problems.append(f"{where}: name {name!r} is listed twice")
        else:
            names.append(name)
        if not isinstance(color, str) or not HEX_COLOR.fullmatch(color):
            problems.append(f"{where}: {name!r} has color {color!r}, not # and six hex digits")

    used: set[str] = set()
    for index, ing in enumerate(doc.get("ingredients") or []):
        if not isinstance(ing, dict):
            continue
        where = f"ingredients[{index}]: {ing.get('name')!r}"
        liquor = ing.get("liquor")
        if ing.get("category") != "spirit":
            if "liquor" in ing:
                problems.append(f"{where} is not a spirit and has a liquor")
        elif not isinstance(liquor, str):
            problems.append(f"{where} is a spirit with no liquor")
        elif liquor not in names:
            problems.append(f"{where} names the liquor {liquor!r}, which is not listed")
        else:
            used.add(liquor)
    problems.extend(f"liquor {name!r} is used by no ingredient" for name in names if name not in used)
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

    if doc.get("schemaVersion") != 11:
        problems.append(f"{rel}: schemaVersion is {doc.get('schemaVersion')!r}, expected 11")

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

        always_owned = "alwaysOwned" in ing
        if always_owned and ing["alwaysOwned"] is not True:
            problems.append(f"{where}: {name!r} has alwaysOwned {ing['alwaysOwned']!r}, not true")
        color = ing.get("color")
        if always_owned and ing["alwaysOwned"] is True:
            if "color" in ing:
                problems.append(f"{where}: {name!r} is always owned and has a color")
        elif not isinstance(color, str) or not HEX_COLOR.fullmatch(color):
            problems.append(f"{where}: {name!r} has color {color!r}, not # and six hex digits")
        elif contrast(color, PICTURE) < 4.5:
            problems.append(f"{where}: {name!r} has color {color}, too dark for its {PICTURE} picture")

    problems.extend(f"{rel}: {p}" for p in liquor_problems(doc))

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
            found = line_problems(line) + brand_problems(line) + alternative_problems(line, by_id)
            problems.extend(f"{where}: {p}" for p in found)

    return problems


def main() -> int:
    paths = [Path(arg) for arg in sys.argv[1:]] or list(COPIES)
    problems: list[str] = limit_problems()
    for path in paths:
        problems.extend(check(path))

    if problems:
        print("verify-references: FAILED", file=sys.stderr)
        for p in problems:
            print(f"  {p}", file=sys.stderr)
        return 1

    doc = json.loads(paths[0].read_text())
    referenced = {
        choice["ingredientId"].lower()
        for recipe in doc["recipes"]
        for line in recipe["ingredients"]
        for choice in (line, *(line.get("alternatives") or []))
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
