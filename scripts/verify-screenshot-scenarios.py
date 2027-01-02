#!/usr/bin/env python3
"""Enforce the screenshot scenario contract (SCI-024 in specs/areas/screenshots-and-ci.md).

Rules are those of SCI-006 to SCI-016 in that area spec. Failures name the scenario id and the
offending value.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SCENARIOS = ROOT / "specs/contracts/screenshots/scenarios.json"
FIXTURES = ROOT / "specs/contracts/fixtures"
CATALOG = ROOT / "ios/HomeBar/Resources/catalog.json"

CATEGORIES = {"spirit", "liqueur", "bitters", "syrup", "juice", "mixer", "garnish", "other"}
SCREENS = {"recipe-list", "recipe-detail", "ingredient-list", "settings"}
DESTINATIONS = {"recipes", "ingredients", "settings"}
SIZE_KEYS = ["compact", "expanded"]
# Sizes only Android renders, with the aspect ratio Google Play asks for (SCI-009).
ANDROID_ONLY_RATIOS = {
    "tablet-wide": (16, 9),
    "foldable-square": (1, 1),
    "foldable-wide": (4, 3),
    "foldable-closed": (10, 16),
}
ALL_SIZE_KEYS = [*SIZE_KEYS, *ANDROID_ONLY_RATIOS]
KEBAB = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
UUID = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

TOP_KEYS = {"schemaVersion", "note", "sizes", "pantries", "scenarios"}
SCENARIO_KEYS = {"id", "screen", "variant", "destination", "catalog", "pantry", "filters",
                 "filtersApplied", "openRecipe", "favorites", "unit", "recipeFilter", "filterSheet",
                 "quantity", "appearance", "sizes"}
PREFERENCE_KEYS = ("favorites", "unit", "recipeFilter", "filterSheet")
RECIPE_FILTER_KEYS = {"favoritesOnly", "liquors", "ingredients", "search"}
UNITS = ("ml", "oz", "parts")
APPEARANCES = ("light", "dark")
FILTER_KEYS = {"query", "categories", "ownedOnly"}
FILTERS_APPLIED = ("initially", "afterLoad")
PLATFORM_KEYS = {
    "ios": {"width", "height", "scale", "horizontalSizeClass", "device"},
    "android": {"width", "height", "density", "device"},
}

errors: list[str] = []


def fail(msg: str) -> None:
    errors.append(msg)


def unknown(where: str, obj: dict, allowed: set[str]) -> None:
    for key in sorted(set(obj) - allowed):
        fail(f"{where}: unknown key {key!r}")


def platforms_of(size: str) -> set[str]:
    return {"android"} if size in ANDROID_ONLY_RATIOS else set(PLATFORM_KEYS)


def check_sizes(sizes: object) -> None:
    if not isinstance(sizes, dict) or sorted(sizes) != sorted(ALL_SIZE_KEYS):
        fail(f"sizes: must have exactly the keys {ALL_SIZE_KEYS}, got {sorted(sizes) if isinstance(sizes, dict) else sizes!r}")
        return
    for cls, per_platform in sizes.items():
        if not isinstance(per_platform, dict) or set(per_platform) != platforms_of(cls):
            fail(f"sizes.{cls}: must have exactly the keys {sorted(platforms_of(cls))}")
            continue
        for plat, entry in per_platform.items():
            where = f"sizes.{cls}.{plat}"
            if not isinstance(entry, dict):
                fail(f"{where}: must be an object")
                continue
            unknown(where, entry, PLATFORM_KEYS[plat])
            for key in ("width", "height"):
                if not isinstance(entry.get(key), int) or entry[key] <= 0:
                    fail(f"{where}: {key} must be a positive integer, got {entry.get(key)!r}")
            if plat == "ios":
                if not isinstance(entry.get("scale"), int) or entry["scale"] <= 0:
                    fail(f"{where}: scale must be a positive integer, got {entry.get('scale')!r}")
                if entry.get("horizontalSizeClass") not in ("compact", "regular"):
                    fail(f"{where}: horizontalSizeClass must be compact or regular")
            elif not isinstance(entry.get("density"), str):
                fail(f"{where}: density must be a string")
            if cls in ANDROID_ONLY_RATIOS and isinstance(entry.get("width"), int) and isinstance(entry.get("height"), int):
                across, down = ANDROID_ONLY_RATIOS[cls]
                if entry["width"] * down != entry["height"] * across:
                    fail(f"{where}: {entry['width']} x {entry['height']} is not {across}:{down}")


def main() -> int:
    doc = json.loads(SCENARIOS.read_text(encoding="utf-8"))
    catalog = json.loads(CATALOG.read_text(encoding="utf-8"))
    ingredient_ids = {i["id"].lower() for i in catalog["ingredients"]}
    recipe_ids = {r["id"].lower() for r in catalog["recipes"]}
    liquor_names = {liquor["name"] for liquor in catalog["liquors"]}

    unknown("top level", doc, TOP_KEYS)
    if doc.get("schemaVersion") != 8:
        fail(f"schemaVersion: must be 8, got {doc.get('schemaVersion')!r}")
    check_sizes(doc.get("sizes"))

    pantries = doc.get("pantries", {})
    for name, ids in pantries.items():
        if not KEBAB.match(name):
            fail(f"pantries: key {name!r} is not lowercase kebab-case")
        if not isinstance(ids, list):
            fail(f"pantries.{name}: must be an array")

    scenarios = doc.get("scenarios", [])
    if not scenarios:
        fail("scenarios: must contain at least one scenario")

    seen_ids: dict[str, int] = {}
    seen_files: dict[str, str] = {}
    images = dict.fromkeys(PLATFORM_KEYS, 0)
    for idx, sc in enumerate(scenarios):
        sid = sc.get("id", f"<index {idx}>")
        unknown(f"scenario {sid}", sc, SCENARIO_KEYS)

        screen, variant = sc.get("screen"), sc.get("variant")
        dest = sc.get("destination")
        if screen not in SCREENS:
            fail(f"scenario {sid}: screen {screen!r} is not one of {sorted(SCREENS)}")
        if dest not in DESTINATIONS:
            fail(f"scenario {sid}: destination {dest!r} is not one of {sorted(DESTINATIONS)}")
        if variant is not None and not (isinstance(variant, str) and KEBAB.match(variant)):
            fail(f"scenario {sid}: variant {variant!r} is not lowercase kebab-case")

        expected_id = screen if variant is None else f"{screen}-{variant}"
        if sc.get("id") != expected_id:
            fail(f"scenario {sid}: id must equal {expected_id!r}")
        seen_ids[sid] = seen_ids.get(sid, 0) + 1
        if seen_ids[sid] == 2:
            fail(f"scenario {sid}: duplicate id")

        sizes = sc.get("sizes", SIZE_KEYS)
        if (not isinstance(sizes, list) or not sizes or len(set(sizes)) != len(sizes)
                or not set(sizes) <= set(ALL_SIZE_KEYS)):
            fail(f"scenario {sid}: sizes {sizes!r} must be a non-empty subset of {ALL_SIZE_KEYS}")
            sizes = []
        for size in sizes:
            for plat in platforms_of(size):
                images[plat] += 1
            name = f"{screen}-{size}" + (f"-{variant}" if variant else "")
            if name in seen_files and seen_files[name] != sid:
                fail(f"scenario {sid}: file name {name!r} duplicates scenario {seen_files[name]}")
            elif name in seen_files:
                fail(f"scenario {sid}: duplicate file name {name!r}")
            seen_files[name] = sid

        cat = sc.get("catalog", "bundled")
        bundled = cat == "bundled"
        if isinstance(cat, dict):
            unknown(f"scenario {sid}: catalog", cat, {"fixture"})
            fx = cat.get("fixture")
            if not isinstance(fx, str) or "/" in fx or "\\" in fx or not (FIXTURES / fx).is_file():
                fail(f"scenario {sid}: fixture {fx!r} is not a top-level file in specs/contracts/fixtures/")
        elif cat not in ("bundled", "pending"):
            fail(f"scenario {sid}: catalog {cat!r} must be \"bundled\", \"pending\" or {{fixture}}")

        pantry = sc.get("pantry")
        if pantry is not None:
            if pantry not in pantries:
                fail(f"scenario {sid}: pantry {pantry!r} is not a key of pantries")
            elif bundled:
                for oid in pantries[pantry]:
                    if str(oid).lower() not in ingredient_ids:
                        fail(f"scenario {sid}: owned id {oid} is not in the bundled catalog")

        filters = sc.get("filters")
        if filters is not None:
            if dest != "ingredients":
                fail(f"scenario {sid}: filters are only valid with destination 'ingredients'")
            if not isinstance(filters, dict):
                fail(f"scenario {sid}: filters must be an object")
            else:
                unknown(f"scenario {sid}: filters", filters, FILTER_KEYS)
                if "query" in filters and not isinstance(filters["query"], str):
                    fail(f"scenario {sid}: filters.query must be a string")
                if "ownedOnly" in filters and not isinstance(filters["ownedOnly"], bool):
                    fail(f"scenario {sid}: filters.ownedOnly must be a boolean")
                for c in filters.get("categories", []):
                    if c not in CATEGORIES:
                        fail(f"scenario {sid}: category {c!r} is not one of {sorted(CATEGORIES)}")

        if "filtersApplied" in sc:
            applied = sc["filtersApplied"]
            if applied not in FILTERS_APPLIED:
                fail(f"scenario {sid}: filtersApplied {applied!r} is not one of {list(FILTERS_APPLIED)}")
            if filters is None:
                fail(f"scenario {sid}: filtersApplied requires filters")
            elif isinstance(filters, dict) and not (
                    filters.get("query") or filters.get("categories") or filters.get("ownedOnly")):
                fail(f"scenario {sid}: filtersApplied needs filters that set something, got {filters!r}")
            if cat == "pending":
                fail(f"scenario {sid}: filtersApplied is not valid with a 'pending' catalog")

        recipe = sc.get("openRecipe")
        if recipe is not None:
            if dest != "recipes":
                fail(f"scenario {sid}: openRecipe is only valid with destination 'recipes'")
            if not (isinstance(recipe, str) and UUID.match(recipe)):
                fail(f"scenario {sid}: openRecipe {recipe!r} is not a uuid")
            elif bundled and recipe.lower() not in recipe_ids:
                fail(f"scenario {sid}: openRecipe {recipe} is not in the bundled catalog")
        elif screen == "recipe-detail":
            fail(f"scenario {sid}: recipe-detail requires openRecipe")

        if "quantity" in sc:
            quantity = sc["quantity"]
            # A JSON true is an int to Python, so the type is compared exactly.
            if type(quantity) is not int or not 1 <= quantity <= 4:
                fail(f"scenario {sid}: quantity {quantity!r} must be an integer from 1 to 4")
            if recipe is None:
                fail(f"scenario {sid}: quantity requires openRecipe")

        for key in PREFERENCE_KEYS:
            if key in sc and dest != "recipes":
                fail(f"scenario {sid}: {key} is only valid with destination 'recipes'")
        favorites = sc.get("favorites", [])
        if not isinstance(favorites, list):
            fail(f"scenario {sid}: favorites must be an array")
            favorites = []
        seen_favorites: set[str] = set()
        for fav in favorites:
            if not (isinstance(fav, str) and UUID.match(fav)):
                fail(f"scenario {sid}: favorite {fav!r} is not a uuid")
                continue
            if fav.lower() in seen_favorites:
                fail(f"scenario {sid}: favorite {fav} is listed twice")
            seen_favorites.add(fav.lower())
            if bundled and fav.lower() not in recipe_ids:
                fail(f"scenario {sid}: favorite {fav} is not in the bundled catalog")
        if "unit" in sc and sc["unit"] not in UNITS:
            fail(f"scenario {sid}: unit {sc['unit']!r} is not one of {list(UNITS)}")
        if "appearance" in sc and sc["appearance"] not in APPEARANCES:
            fail(f"scenario {sid}: appearance {sc['appearance']!r} is not one of {list(APPEARANCES)}")
        if "recipeFilter" in sc:
            chosen = sc["recipeFilter"]
            if not isinstance(chosen, dict):
                fail(f"scenario {sid}: recipeFilter must be an object")
            else:
                unknown(f"scenario {sid}: recipeFilter", chosen, RECIPE_FILTER_KEYS)
                if "favoritesOnly" in chosen and not isinstance(chosen["favoritesOnly"], bool):
                    fail(f"scenario {sid}: recipeFilter.favoritesOnly must be a boolean")
                if "search" in chosen and not isinstance(chosen["search"], str):
                    fail(f"scenario {sid}: recipeFilter.search must be a string")
                for key, known in (("liquors", liquor_names), ("ingredients", ingredient_ids)):
                    values = chosen.get(key, [])
                    if not isinstance(values, list) or not all(isinstance(v, str) for v in values):
                        fail(f"scenario {sid}: recipeFilter.{key} must be an array of strings")
                        continue
                    for value in values:
                        if (value if key == "liquors" else value.lower()) not in known:
                            fail(f"scenario {sid}: recipeFilter.{key}: {value!r} is not in the bundled catalog")

        if "filterSheet" in sc:
            sheet = sc["filterSheet"]
            if not isinstance(sheet, dict):
                fail(f"scenario {sid}: filterSheet must be an object")
            else:
                unknown(f"scenario {sid}: filterSheet", sheet, {"query"})
                if "query" in sheet and not isinstance(sheet["query"], str):
                    fail(f"scenario {sid}: filterSheet.query must be a string")
            if recipe is not None:
                fail(f"scenario {sid}: filterSheet is not valid with openRecipe")

    if errors:
        print("Screenshot scenario contract violations:")
        for e in errors:
            print(f"  {e}")
        return 1
    print(f"Scenarios: {len(scenarios)} scenarios, {images['ios']} iOS and {images['android']} Android images, "
          f"{sum(images.values())} in total.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
