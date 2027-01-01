#!/usr/bin/env python3
"""Enforce the coverage clause in contracts/expectations.md.

The document says: "Each platform's state-layer suite MUST cover every row of the table
above." Nothing checked that, and Android quietly shipped without `not-json.json` at the
state layer — it was covered one layer down, in the repository suite, which is not what the
contract asks for. A reviewer caught it; this script is so the next one doesn't have to.

Deliberately crude: it checks that each fixture name appears somewhere in each platform's
state-layer test file. It cannot tell a real assertion from a mention in a comment. That is
the right trade for a merge gate — it is impossible to argue with, needs no test framework
on either platform, and catches the only failure mode that has actually happened, which is
a fixture nobody wrote a test for at all.

The fixture list comes from the FIXTURE DIRECTORY, not from headings in expectations.md. It
used to come from the headings, and that is how it went blind: three fixtures were added and
documented in the version 2 contract's table instead of as headings here, so the gate did not
know they existed and reported "5 fixtures" while fourteen sat on disk. iOS then shipped all
three with decoder-layer tests only, which is the exact failure this script was written for,
and the script passed. A gate whose scope is set by prose drifts out of date as soon as the
prose is reorganised; a gate that reads the directory cannot.

Any fixture excluded needs a written reason in EXCLUSIONS, and the reasons are printed on a
passing run so an exclusion cannot quietly become permanent.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EXPECTATIONS = ROOT / "specs/contracts/expectations.md"

# The state layer, specifically. The decoder/repository suites are a different obligation and
# are not a substitute: the contract is about the state each fixture must produce.
SUITES = {
    "iOS": ROOT / "ios/HomeBarTests/CatalogFeatureTests.swift",
    "Android": ROOT / "android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt",
}

FIXTURE_DIR = ROOT / "specs/contracts/fixtures"

# Store-level expectations. The row ids are read from each store's own contract rather than
# copied into expectations.md: one authority, so the two cannot drift. See the "Pantry coverage"
# section of expectations.md for why that choice was made rather than duplicating the table.
STORES = {
    "Pantry": {
        "contract": ROOT / "specs/areas/pantry.md",
        "row": re.compile(r"^\|\s*(P\d+)\s*\|", re.MULTILINE),
        "suites": {
            "iOS": ROOT / "ios/HomeBarTests/PantryStoreTests.swift",
            "Android": ROOT
            / "android/app/src/test/kotlin/com/homebar/pantry/PantryRepositoryTest.kt",
        },
    },
    "Recipe preferences": {
        "contract": ROOT / "specs/areas/recipes.md",
        "row": re.compile(r"^\|\s*([FUB]\d+)\s*\|", re.MULTILINE),
        "suites": {
            "iOS": ROOT / "ios/HomeBarTests/RecipePreferencesStoreTests.swift",
            "Android": ROOT
            / "android/app/src/test/kotlin/com/homebar/preferences/RecipePreferencesRepositoryTest.kt",
        },
    },
}

FIXTURE_HEADING = re.compile(r"^###\s+`([^`]+\.json)`", re.MULTILINE)

# A fixture that is not a catalog document, and so cannot have a catalog state-layer test.
# Each needs a reason, and each reason is printed on a passing run.
EXCLUSIONS = {
    "garnish-cases.json": (
        "a table of where each garnish of a list goes, not a catalog document; asserted in full by "
        "DrinkDrawingTests.swift and DrinkDrawingTest.kt (drawings area, DRW-012)"
    ),
    "shade-cases.json": (
        "a table of drink colors and their shades, not a catalog document; asserted in full by "
        "ShadesTests.swift and ShadesTest.kt (catalog-format area, CAT-066 to CAT-068)"
    ),
    "detail-layout-cases.json": (
        "a table of recipe detail layout cases, not a catalog document; asserted in full by "
        "RecipeDetailLayoutTests.swift and RecipeDetailLayoutTest.kt (recipes area, REC-051 to REC-055)"
    ),
    "fold-cases.json": (
        "a table of fold-layout cases, not a catalog document; asserted by the grid-plan suites "
        "on both platforms (pantry area, PAN-038 to PAN-043), and its side widths by "
        "MessagePlacementTests.swift and MessagePlacementTest.kt (recipes area, REC-067)"
    ),
    "recipe-filter-cases.json": (
        "a table of what the recipe filters list, not a catalog document; asserted in full by "
        "RecipeFilterTests.swift and RecipeFilterTest.kt, also in Turkish (015 FR-022)"
    ),
    "filter-sheet-cases.json": (
        "a table of the filter sheet's sides and columns, not a catalog document; asserted in full by "
        "FilterSheetLayoutTests.swift and FilterSheetLayoutTest.kt"
    ),
    "filter-cases.json": (
        "a table of filtering cases, not a catalog document; asserted in full by "
        "IngredientFilterTests.swift and IngredientFilterTest.kt (all 26 cases, plus a Turkish-locale pass)"
    ),
}


def check_store(name: str, contract: Path, row: re.Pattern[str], suites: dict[str, Path]) -> int:
    """Every row id in a store's contract must be named by both platforms' store suites.

    This catches a row silently dropped, not a test that names a row and proves nothing -- the
    same guarantee the fixture check gives, with the same limit, stated in expectations.md.
    """
    if not contract.is_file():
        print(f"verify-expectations: missing {contract.relative_to(ROOT)}", file=sys.stderr)
        return 2

    ordered = list(dict.fromkeys(row.findall(contract.read_text())))
    if not ordered:
        # Same reasoning as the fixture headings: a silent pass means the table was
        # restructured and this gate quietly stopped checking anything.
        print(
            f"verify-expectations: no expectation rows found in {contract.relative_to(ROOT)}. "
            "Has the table's shape changed?",
            file=sys.stderr,
        )
        return 2

    missing: list[str] = []
    for platform, suite in suites.items():
        if not suite.is_file():
            missing.append(f"  {platform}: missing {suite.relative_to(ROOT)}")
            continue
        text = suite.read_text()
        for row_id in ordered:
            if not re.search(rf"\b{row_id}\b", text):
                missing.append(f"  {platform}: {row_id} absent from {suite.relative_to(ROOT)}")

    if missing:
        print(f"verify-expectations: {name} coverage is incomplete.", file=sys.stderr)
        print("\n".join(missing), file=sys.stderr)
        print(
            f"\nEvery expectation row of {contract.relative_to(ROOT)} needs a store-level test "
            "naming it on both platforms. Naming the row in the test is what makes a dropped row "
            "visible; covering the behaviour under some other name satisfies the contract but not "
            "the gate, and renaming it back is the cheaper fix.",
            file=sys.stderr,
        )
        return 1

    print(f"{name} covered: {len(ordered)} rows \u00d7 {len(suites)} platforms (store level).")
    return 0


def main() -> int:
    if not EXPECTATIONS.is_file():
        print(f"verify-expectations: missing {EXPECTATIONS.relative_to(ROOT)}", file=sys.stderr)
        return 2

    if not FIXTURE_DIR.is_dir():
        print(f"verify-expectations: missing {FIXTURE_DIR.relative_to(ROOT)}", file=sys.stderr)
        return 2

    on_disk = sorted(p.name for p in FIXTURE_DIR.glob("*.json"))
    fixtures = [f for f in on_disk if f not in EXCLUSIONS]

    stale = [name for name in EXCLUSIONS if name not in on_disk]
    if stale:
        # An exclusion for a file that no longer exists is a rule nobody is reading.
        print(
            "verify-expectations: EXCLUSIONS names fixtures that are not on disk: "
            + ", ".join(sorted(stale)),
            file=sys.stderr,
        )
        return 2

    headings = FIXTURE_HEADING.findall(EXPECTATIONS.read_text())
    if not headings:
        # A silent pass here would be worse than a failure: it means the headings were
        # restructured and this gate stopped checking anything.
        print(
            "verify-expectations: no fixture headings found in expectations.md — has the "
            "document's shape changed? Expected lines like '### `valid-minimal.json`'. The "
            "coverage check now reads the fixture directory, so this is no longer fatal to "
            "scope, but the document should still describe its fixtures.",
            file=sys.stderr,
        )
        return 2

    missing: list[str] = []
    for platform, suite in SUITES.items():
        if not suite.is_file():
            print(f"verify-expectations: missing {suite.relative_to(ROOT)}", file=sys.stderr)
            return 2
        text = suite.read_text()
        for fixture in fixtures:
            if fixture not in text:
                missing.append(f"  {platform}: {fixture} absent from {suite.relative_to(ROOT)}")

    if missing:
        print("verify-expectations: state-layer coverage is incomplete.", file=sys.stderr)
        print("\n".join(missing), file=sys.stderr)
        print(
            "\nEvery fixture in specs/contracts/fixtures/ needs a state-layer test on both "
            "platforms. Covering it only in the decoder or repository suite does not satisfy "
            "the contract: that proves the decoder works, not that the result reaches the UI "
            "state. If a fixture genuinely is not a catalog document, add it to EXCLUSIONS "
            "with a reason rather than leaving it uncovered.",
            file=sys.stderr,
        )
        return 1

    # Check every store before failing, so one run lists every gap.
    store_rc = max(check_store(name, **store) for name, store in STORES.items())
    if store_rc:
        return store_rc

    print(
        f"Expectations covered: {len(fixtures)} fixtures \u00d7 {len(SUITES)} platforms "
        f"(state layer)."
    )
    for name, reason in sorted(EXCLUSIONS.items()):
        print(f"  excluded: {name} — {reason}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
