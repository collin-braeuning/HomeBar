#!/usr/bin/env python3
"""Build catalog.json (format 11) from the committed IBA data files (feature 010; CAT-052 to
CAT-056 in specs/areas/catalog-format.md).

    python3 -I scripts/convert-iba-catalog.py                        write both catalog copies
    python3 -I scripts/convert-iba-catalog.py --check                fail if either copy differs
    python3 -I scripts/convert-iba-catalog.py --extract --dataset PATH
    python3 -I scripts/convert-iba-catalog.py --check-text [--dataset PATH] [--pages DIR]

PATH is a checkout of https://github.com/rasmusab/iba-cocktails at commit 9148d33. `--extract`
rewrites data/iba-lines.json from it, keeping none of its prose. `--check-text` fails if a
descriptor or step copies 8 or more words in a row from it (CAT-050). With `--pages` it does the
same for the drinks in data/iba-site-lines.json, against saved copies of their pages on the IBA's
site, `<last part of the page address>.html` each; the pages are never committed. The other two
modes read committed files only. `--root` points any mode at another copy of the repository.
"""

from __future__ import annotations

import argparse
import datetime
import json
import re
import sys
import unicodedata
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urlsplit

DATA = "specs/data/iba"
COPIES = (
    "ios/HomeBar/Resources/catalog.json",
    "android/app/src/main/assets/catalog.json",
)
DATASET_URL = "https://github.com/rasmusab/iba-cocktails"
DATASET_COMMIT = "9148d33"
DATASET_FILE = "iba-web/iba-cocktails-web.json"
SOURCE = {
    "name": "IBA Official Cocktails",
    "edition": "2023",
    "url": "https://iba-world.com/cocktails/all-cocktails/",
}
# The site shows no edition, so its drinks carry the year they were read.
SITE_SOURCE = {**SOURCE, "edition": "2026"}
SITE_HOST = "iba-world.com"
# All that may be kept of a page, so none of its prose gets in.
SITE_KEYS = ("list", "read", "drinks")
SITE_DRINK_KEYS = ("iba", "page", "lines")
SITE_LINE_KEYS = ("quantity", "unit", "ingredient", "optional")
METHOD_LINE_KEYS = ("ingredient", "amount", "unit", "preparation", "optional")
# Dataset unit to catalog unit. None is a count, which the catalog writes as no unit.
UNITS = {
    "ml": "ml",
    "dash": "dash",
    "drops": "drop",
    "bar spoon": "barspoon",
    "teaspoon": "teaspoon",
    "tablespoon": "tablespoon",
    "shot": "shot",
    "splash": "splash",
    "pinch": "pinch",
    "top up": "top",
    "fill up": "top",
    "piece": None,
}
NO_AMOUNT = {"splash", "pinch", "top"}
# What an amount must be a multiple of. Units not listed, and counts, take whole numbers.
STEP = {"ml": 0.5, "barspoon": 0.25, "teaspoon": 0.25, "tablespoon": 0.25}
FEW = {"dash": 2, "drop": 3}
COPIED_WORDS = 8
# A look's lists (CAT-062, CAT-069).
GLASSES = (
    "cocktail", "martini", "rocks", "highball", "flute", "wine", "goblet", "mug", "julep",
    "hurricane", "tiki",
)
ICES = ("none", "cubes", "large", "crushed")
# A garnish's shapes, the fruits, and the shapes that name one (CAT-062).
GARNISHES = (
    "peel", "slice", "cherry", "pineapple", "berry", "mint", "celery", "salt-rim", "sugar-rim",
    "passion-fruit",
)
FRUITS = ("lemon", "lime", "orange", "grapefruit")
FRUIT_SHAPES = ("peel", "slice")
MOST_GARNISHES = 3
LOOK_KEYS = ("id", "name", "glass", "ice", "garnish", "color")
HEX_COLOR = re.compile(r"#[0-9A-Fa-f]{6}")


def fail(message: str):
    raise SystemExit(f"convert-iba-catalog: {message}")


def unique_keys(pairs: list) -> dict:
    keys = [key for key, _ in pairs]
    repeated = sorted({key for key in keys if keys.count(key) > 1})
    if repeated:
        fail(f"a JSON object repeats the key {repeated[0]!r}")
    return dict(pairs)


def load(path: Path):
    try:
        return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_keys)
    except FileNotFoundError:
        fail(f"{path} is missing")
    except json.JSONDecodeError as exc:
        fail(f"{path} is not valid JSON: {exc}")


def dump(document: dict) -> bytes:
    return (json.dumps(document, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def clean(name: str) -> str:
    return unicodedata.normalize("NFC", name).strip()


def sort_key(name: str) -> str:
    """CAT-047's A to Z: NFD, combining marks removed, case folded, compared by code point."""
    decomposed = unicodedata.normalize("NFD", name)
    return "".join(c for c in decomposed if not unicodedata.combining(c)).casefold()


def require_unique(values: list, what: str) -> None:
    seen = set()
    for value in values:
        if value in seen:
            fail(f"duplicate {what}: {value!r}")
        seen.add(value)


def extract(dataset: Path) -> bytes:
    drinks = []
    for drink in load(dataset / DATASET_FILE):
        lines = [
            {
                "quantity": line["quantity"],
                "unit": line["unit"],
                "ingredient": line["ingredient"],
                "optional": "(optional)" in line["direction"].lower(),
            }
            for line in drink["ingredients"]
        ]
        drinks.append({"iba": drink["name"], "lines": lines})
    require_unique([d["iba"] for d in drinks], "drink in the dataset")
    drinks.sort(key=lambda d: sort_key(d["iba"]))
    return dump({"dataset": DATASET_URL, "commit": DATASET_COMMIT, "drinks": drinks})


def amount_for(quantity: str, unit: str | None, where: str) -> int | float | None:
    """The catalog amount for a dataset quantity, held to the contract's amount and unit table."""
    bad = f"{where}: can't encode quantity {quantity!r} with unit {unit or 'count'!r}"
    if unit in NO_AMOUNT:
        # The dataset writes 1 on these; anything else would be information we drop.
        if quantity != "1":
            fail(bad)
        return None
    fraction = re.fullmatch(r"([0-9]+)/([1-9][0-9]*)", quantity)
    span = re.fullmatch(r"([0-9]+)-([0-9]+)", quantity)
    if quantity == "few" and unit in FEW:
        value = FEW[unit]
    elif fraction:
        value = int(fraction[1]) / int(fraction[2])
    elif span and int(span[1]) < int(span[2]):
        value = int(span[1])
    elif re.fullmatch(r"[0-9]+(\.[0-9]+)?", quantity):
        value = float(quantity)
    else:
        fail(bad)
    if not 0 < value <= 10000 or value % STEP.get(unit, 1) != 0:
        fail(bad)
    return int(value) if value == int(value) else value


def recipe_line(ingredient_id: str, amount, unit, preparation, optional, alternatives=(), brand=None) -> dict:
    line: dict = {"ingredientId": ingredient_id}
    if brand is not None:
        line["brand"] = brand
    if alternatives:
        line["alternatives"] = [{"ingredientId": other} for other in alternatives]
    if amount is not None:
        line["amount"] = amount
    if unit is not None:
        line["unit"] = unit
    if preparation is not None:
        line["preparation"] = preparation
    if optional:
        line["optional"] = True
    return line


def swaps_by_name(swaps: list, ids: dict) -> dict:
    """What to accept in place of each ingredient a recipe asks for (CAT-052)."""
    require_unique([swap["ingredient"] for swap in swaps], "ingredient in swaps")
    accepted = {}
    for swap in swaps:
        name, others = swap["ingredient"], swap["accepts"]
        for other in [name, *others]:
            if other not in ids:
                fail(f"swaps: {other!r} is not in the ingredient list")
        if name in others:
            fail(f"swaps: {name!r} accepts itself")
        require_unique(others, f"ingredient accepted for {name}")
        accepted[name] = others
    return accepted


def check_garnishes(garnishes: object, name: str) -> None:
    """A look's list of garnishes, held to CAT-063 and CAT-070, with no other key in an item (CAT-065)."""
    if not isinstance(garnishes, list):
        fail(f"{name}: look.garnish {garnishes!r} is not a list")
    if len(garnishes) > MOST_GARNISHES:
        fail(f"{name}: look.garnish has more than {MOST_GARNISHES}")
    seen: list = []
    for index, item in enumerate(garnishes):
        where = f"{name}: look.garnish[{index}]"
        if not isinstance(item, dict):
            fail(f"{where} {item!r} is not an object")
        unknown = sorted(set(item) - {"shape", "fruit"})
        if unknown:
            fail(f"{where} has the unknown key {unknown[0]!r}")
        shape = item.get("shape")
        if shape not in GARNISHES:
            fail(f"{where}.shape {shape!r} is not one of the garnishes")
        if shape in FRUIT_SHAPES:
            if item.get("fruit") not in FRUITS:
                fail(f"{where}.fruit {item.get('fruit')!r} is not one of the fruits")
        elif "fruit" in item:
            fail(f"{where}.fruit is given, and a {shape} has none")
        this = (shape, item.get("fruit"))
        if this in seen:
            fail(f"{where} is the same as an earlier one")
        if shape in ("salt-rim", "sugar-rim") and any(other in ("salt-rim", "sugar-rim") for other, _ in seen):
            fail(f"{where}: a salt rim and a sugar rim can't go together")
        seen.append(this)


def looks_by_id(data: Path, recipes: list) -> dict:
    """Each recipe's look from looks.json, held to CAT-063's rules: every recipe has one (CAT-065)."""
    names = {r["id"]: r["name"] for r in recipes}
    looks: dict = {}
    for entry in load(data / "looks.json")["looks"]:
        if not isinstance(entry, dict):
            fail(f"looks.json: {entry!r} is not an object")
        recipe_id = entry.get("id")
        if recipe_id not in names:
            fail(f"{entry.get('name')}: looks.json has a look for id {recipe_id!r}, which no recipe has")
        name = names[recipe_id]
        if recipe_id in looks:
            fail(f"{name}: looks.json has two looks for it")
        unknown = sorted(set(entry) - set(LOOK_KEYS))
        if unknown:
            fail(f"{name}: looks.json has the unknown key {unknown[0]!r}")
        glass, color = entry.get("glass"), entry.get("color")
        if glass not in GLASSES:
            fail(f"{name}: look.glass {glass!r} is not one of the glasses")
        if "ice" in entry and entry["ice"] not in ICES:
            fail(f"{name}: look.ice {entry['ice']!r} is not one of the kinds of ice")
        if "garnish" in entry:
            check_garnishes(entry["garnish"], name)
        if not isinstance(color, str) or not HEX_COLOR.fullmatch(color):
            fail(f"{name}: look.color {color!r} is not # and six hex digits")
        looks[recipe_id] = {k: entry[k] for k in ("glass", "ice", "garnish", "color") if k in entry}
    for recipe_id, name in names.items():
        if recipe_id not in looks:
            fail(f"{name}: no look in looks.json")
    return looks


def require_keys(value: object, keys: tuple, where: str, file: str = "iba-site-lines.json") -> None:
    if not isinstance(value, dict):
        fail(f"{where}: {value!r} is not an object")
    unknown = sorted(set(value) - set(keys))
    if unknown:
        fail(f"{where}: {file} has the unknown key {unknown[0]!r}")
    missing = [key for key in keys if key not in value]
    if missing:
        fail(f"{where}: {file} lacks the key {missing[0]!r}")


def is_date(value: object) -> bool:
    if not isinstance(value, str) or not re.fullmatch(r"\d{4}-\d\d-\d\d", value):
        return False
    try:
        datetime.date.fromisoformat(value)
    except ValueError:
        return False
    return True


def site_drinks(data: Path) -> list:
    """The drinks read from the IBA's site, held to the data files contract of feature 022."""
    document = load(data / "iba-site-lines.json")
    require_keys(document, SITE_KEYS, "the file")
    if not is_date(document["read"]):
        fail(f"iba-site-lines.json: read {document['read']!r} is not a date like 2026-12-28")
    for drink in document["drinks"]:
        name = drink.get("iba") if isinstance(drink, dict) else None
        require_keys(drink, SITE_DRINK_KEYS, name or "a drink")
        page = drink["page"]
        parts = urlsplit(page) if isinstance(page, str) else None
        if parts is None or parts.scheme != "https" or parts.netloc != SITE_HOST:
            fail(f"{name}: page {page!r} is not an https address on {SITE_HOST}")
        for line in drink["lines"]:
            require_keys(line, SITE_LINE_KEYS, name)
    return document["drinks"]


def method_lines(data: Path) -> dict:
    """The lines a source measures only in its method, by drink (CAT-052), each with its amount."""
    document = load(data / "method-lines.json")
    if not isinstance(document, dict):
        fail(f"method-lines.json: {document!r} is not an object")
    units = {unit for unit in UNITS.values() if unit is not None and unit not in NO_AMOUNT} | {"g"}
    for iba, lines in document.items():
        if not isinstance(lines, list) or not lines:
            fail(f"{iba}: method-lines.json needs a list of lines")
        for line in lines:
            require_keys(line, METHOD_LINE_KEYS, iba, "method-lines.json")
            name, amount, unit = line["ingredient"], line["amount"], line["unit"]
            preparation = line["preparation"]
            if not isinstance(name, str):
                fail(f"{iba}: method-lines.json: ingredient {name!r} is not a name")
            if unit is not None and (not isinstance(unit, str) or unit not in units):
                fail(f"{iba}: {name}: method-lines.json: unknown unit {unit!r}")
            if type(amount) not in (int, float):
                fail(f"{iba}: {name}: method-lines.json: amount {amount!r} is not a number")
            amount_for(str(amount), unit, f"{iba}: {name}")
            if preparation is not None and (not isinstance(preparation, str) or not preparation.strip()):
                fail(f"{iba}: {name}: method-lines.json: preparation {preparation!r} is not text")
            if not isinstance(line["optional"], bool):
                fail(f"{iba}: {name}: method-lines.json: optional {line['optional']!r} is not true or false")
    return document


def convert(data: Path) -> bytes:
    drinks = load(data / "iba-lines.json")["drinks"]
    from_site = site_drinks(data)
    ingredient_map = load(data / "ingredient-map.json")
    measured = method_lines(data)
    garnishes = load(data / "garnish-lines.json")
    recipes = load(data / "recipes.json")
    text = load(data / "recipe-text.json")

    # Every shipped ingredient has a color (CAT-071), which the decoders do not require, unless it
    # is always owned, when it is never listed and has none.
    ingredients = []
    for entry in ingredient_map["ingredients"]:
        name, color = entry["name"], entry.get("color")
        kept = {"id": entry["id"], "name": name, "category": entry["category"]}
        if "alwaysOwned" in entry:
            if entry["alwaysOwned"] is not True:
                fail(f"{name}: alwaysOwned {entry['alwaysOwned']!r} is not true")
            if "color" in entry:
                fail(f"{name}: is always owned and has a color")
            kept["alwaysOwned"] = True
        elif not isinstance(color, str) or not HEX_COLOR.fullmatch(color):
            fail(f"{name}: color {color!r} is not # and six hex digits")
        else:
            kept["color"] = color
        # Which liquor a spirit is (CAT-076); `verify-references` judges it.
        if "liquor" in entry:
            kept["liquor"] = entry["liquor"]
        ingredients.append(kept)
    require_unique([i["name"] for i in ingredients], "ingredient name")
    ids = {i["name"]: i["id"] for i in ingredients}
    require_unique([clean(e["iba"]) for e in ingredient_map["lines"]], "name in the ingredient map")
    mapping = {clean(e["iba"]): e for e in ingredient_map["lines"]}

    require_unique([d["iba"] for d in drinks], "drink in iba-lines.json")
    require_unique([d["iba"] for d in from_site], "drink in iba-site-lines.json")
    for iba in sorted({d["iba"] for d in drinks} & {d["iba"] for d in from_site}):
        fail(f"{iba}: in both iba-lines.json and iba-site-lines.json")
    require_unique([r["iba"] for r in recipes], "drink in recipes.json")
    require_unique([r["name"] for r in recipes], "recipe name")
    require_unique([i["id"].lower() for i in ingredients + recipes], "id")

    lines_of = {d["iba"]: d["lines"] for d in drinks + from_site}
    source_of = {d["iba"]: SOURCE for d in drinks} | {d["iba"]: SITE_SOURCE for d in from_site}
    listed = {r["iba"] for r in recipes}
    for iba in lines_of:
        if iba not in listed:
            fail(f"{iba}: missing from recipes.json")
        if iba not in text["recipes"]:
            fail(f"{iba}: missing from recipe-text.json")
    for file, names in (
        ("recipes.json", listed),
        ("recipe-text.json", text["recipes"]),
        ("method-lines.json", measured),
        ("garnish-lines.json", garnishes),
    ):
        for iba in names:
            if iba not in lines_of:
                fail(f"{iba}: in {file} but not in either line file")

    for before, after in zip(recipes, recipes[1:]):
        if sort_key(before["name"]) > sort_key(after["name"]):
            fail(f"recipes.json is not A to Z: {after['name']!r} follows {before['name']!r}")

    updated_at = text.get("updatedAt")
    if not re.fullmatch(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ", str(updated_at)):
        fail(f"recipe-text.json: updatedAt {updated_at!r} is not like 2026-12-25T00:00:00Z")

    def ingredient_id(name: str, where: str) -> str:
        if name not in ids:
            fail(f"{where}: {name!r} is not in the ingredient list")
        return ids[name]

    swaps = swaps_by_name(ingredient_map["swaps"], ids)

    looks = looks_by_id(data, recipes)

    converted = []
    for recipe in recipes:
        iba = recipe["iba"]
        lines = []
        for source_line in lines_of[iba]:
            name = clean(source_line["ingredient"])
            where = f"{iba}: {name}"
            if name not in mapping:
                fail(f"{where}: no entry in ingredient-map.json")
            entry = mapping[name]
            if entry["ingredient"] is None:
                continue
            if source_line["unit"] not in UNITS:
                fail(f"{where}: unknown unit {source_line['unit']!r}")
            unit = UNITS[source_line["unit"]]
            # The preparation says how much, so there is no amount to work out.
            in_preparation = entry.get("countInPreparation", False)
            if in_preparation and (unit is not None or not entry["preparation"]):
                fail(f"{where}: countInPreparation needs a count and a preparation")
            # The brand the source's wording names belongs to its own ingredient, not to a swap.
            brand = entry.get("brand")
            if "brand" in entry and (not isinstance(brand, str) or not brand.strip()):
                fail(f"{where}: brand {brand!r} is not text")
            lines.append(
                recipe_line(
                    ingredient_id(entry["ingredient"], where),
                    None if in_preparation else amount_for(source_line["quantity"], unit, where),
                    unit,
                    entry["preparation"],
                    source_line["optional"],
                    # An optional line keeps to what the source asks for.
                    () if source_line["optional"] else [ids[n] for n in swaps.get(entry["ingredient"], [])],
                    brand,
                )
            )
        for line in measured.get(iba, []):
            name = line["ingredient"]
            lines.append(
                recipe_line(
                    ingredient_id(name, f"{iba}: method"),
                    line["amount"],
                    line["unit"],
                    line["preparation"],
                    line["optional"],
                    () if line["optional"] else [ids[n] for n in swaps.get(name, [])],
                )
            )
        for garnish in garnishes.get(iba, []):
            where = f"{iba}: garnish"
            lines.append(
                recipe_line(
                    ingredient_id(garnish["ingredient"], where),
                    amount_for(str(garnish["amount"]), None, where) if "amount" in garnish else None,
                    None,
                    garnish["preparation"],
                    garnish["optional"],
                    () if garnish["optional"] else [ids[n] for n in swaps.get(garnish["ingredient"], [])],
                )
            )

        words = text["recipes"][iba]
        descriptor, steps = words.get("descriptor"), words.get("steps")
        if not isinstance(descriptor, str) or not descriptor.strip():
            fail(f"{iba}: recipe-text.json needs a descriptor")
        if not isinstance(steps, list) or not steps or not all(
            isinstance(step, str) and step.strip() for step in steps
        ):
            fail(f"{iba}: recipe-text.json needs a list of steps")

        converted.append(
            {
                "id": recipe["id"],
                "name": recipe["name"],
                "descriptor": descriptor,
                "look": looks[recipe["id"]],
                "source": source_of[iba],
                "ingredients": lines,
                "steps": steps,
                "updatedAt": updated_at,
                "deletedAt": None,
                "ownerId": None,
            }
        )

    return dump(
        {
            "schemaVersion": 11,
            "liquors": ingredient_map["liquors"],
            "ingredients": ingredients,
            "recipes": converted,
        }
    )


def words_of(text: str) -> list[str]:
    """Lower-case words with punctuation ignored; an apostrophe doesn't split a word."""
    folded = unicodedata.normalize("NFC", text).casefold()
    return re.findall(r"\w+", re.sub("['\u2018\u2019]", "", folded))


def runs(words: list[str]) -> list[tuple]:
    return [tuple(words[i : i + COPIED_WORDS]) for i in range(len(words) - COPIED_WORDS + 1)]


def check_text(data: Path, dataset: Path) -> list[str]:
    """Works on a partly written recipe-text.json, so each part of it can be checked."""
    theirs: dict[tuple, str] = {}
    for drink in load(dataset / DATASET_FILE):
        for field in ("method", "garnish"):
            for run in runs(words_of(drink.get(field) or "")):
                theirs.setdefault(run, f"the {field} of {drink['name']}")

    return copied(load(data / "recipe-text.json")["recipes"], theirs)


def copied(recipes: dict, theirs: dict) -> list[str]:
    """Each descriptor or step of [recipes] that shares a run of words with [theirs]."""
    problems = []
    for iba, words in recipes.items():
        ours = [("descriptor", words.get("descriptor", ""))]
        ours += [(f"step {n}", step) for n, step in enumerate(words.get("steps", []), 1)]
        for label, text in ours:
            for run in runs(words_of(text)):
                if run in theirs:
                    problems.append(f"{iba}: {label} shares \"{' '.join(run)}\" with {theirs[run]}")
                    break
    return problems


class VisibleText(HTMLParser):
    """The text of a page, without what a browser never shows."""

    HIDDEN = ("script", "style", "noscript", "template")

    def __init__(self):
        super().__init__()
        self.depth = 0
        self.parts: list[str] = []

    def handle_starttag(self, tag, attrs):
        self.depth += tag in self.HIDDEN

    def handle_endtag(self, tag):
        self.depth -= tag in self.HIDDEN and self.depth > 0

    def handle_data(self, data):
        if not self.depth:
            self.parts.append(data)


def check_pages(data: Path, pages: Path) -> list[str]:
    """As check_text, for the drinks from the IBA's site and the saved copies of their pages."""
    theirs: dict[tuple, str] = {}
    drinks = site_drinks(data)
    for drink in drinks:
        path = pages / f"{drink['page'].rstrip('/').rsplit('/', 1)[-1]}.html"
        if not path.is_file():
            fail(f"{drink['iba']}: {path} is missing")
        page = VisibleText()
        page.feed(path.read_text(encoding="utf-8"))
        page.close()
        for run in runs(words_of(" ".join(page.parts))):
            theirs.setdefault(run, f"the page of {drink['iba']}")

    ours_by_drink = load(data / "recipe-text.json")["recipes"]
    return copied(
        {d["iba"]: ours_by_drink[d["iba"]] for d in drinks if d["iba"] in ours_by_drink}, theirs
    )


def main() -> int:
    parser = argparse.ArgumentParser(description="Build catalog.json from the IBA data files.")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--extract", action="store_true", help="write data/iba-lines.json")
    mode.add_argument("--check", action="store_true", help="fail if a shipped copy differs")
    mode.add_argument("--check-text", action="store_true", help="fail on copied wording")
    parser.add_argument("--dataset", type=Path, help="checkout of the dataset repository")
    parser.add_argument("--pages", type=Path, help="folder of saved pages from the IBA's site")
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parent.parent)
    args = parser.parse_args()
    if args.extract and args.dataset is None:
        parser.error("--extract needs --dataset")
    if args.check_text and args.dataset is None and args.pages is None:
        parser.error("--check-text needs --dataset, --pages or both")
    if args.dataset is not None and not (args.extract or args.check_text):
        parser.error("--dataset goes with --extract or --check-text")
    if args.pages is not None and not args.check_text:
        parser.error("--pages goes with --check-text")
    data = args.root / DATA

    if args.extract:
        (data / "iba-lines.json").write_bytes(extract(args.dataset))
        print(f"Wrote {data / 'iba-lines.json'}.")
        return 0

    if args.check_text:
        problems, checked = [], []
        if args.dataset is not None:
            problems += check_text(data, args.dataset)
            checked.append("the dataset's prose")
        if args.pages is not None:
            problems += check_pages(data, args.pages)
            checked.append("the saved pages")
        for problem in problems:
            print(f"convert-iba-catalog: {problem}", file=sys.stderr)
        if not problems:
            print(f"No run of {COPIED_WORDS} words is shared with {' or '.join(checked)}.")
        return 1 if problems else 0

    catalog = convert(data)
    paths = [args.root / copy for copy in COPIES]
    if args.check:
        stale = [p for p in paths if not p.is_file() or p.read_bytes() != catalog]
        for path in stale:
            print(f"convert-iba-catalog: {path} differs from the data files", file=sys.stderr)
        if not stale:
            print("Both catalog copies match the data files.")
        return 1 if stale else 0

    for path in paths:
        path.write_bytes(catalog)
        print(f"Wrote {path}.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
