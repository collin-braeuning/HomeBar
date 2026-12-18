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

FIXTURE_HEADING = re.compile(r"^###\s+`([^`]+\.json)`", re.MULTILINE)

# A fixture that is not a catalog document, and so cannot have a catalog state-layer test.
# Each needs a reason, and each reason is printed on a passing run.
EXCLUSIONS = {
    "fold-cases.json": (
        "a table of fold-layout cases, not a catalog document; asserted by the grid-plan suites "
        "on both platforms (contracts/layout.md, 'The fold decision')"
    ),
    "filter-cases.json": (
        "a table of filtering cases, not a catalog document; asserted in full by "
        "IngredientFilterTests.swift and IngredientFilterTest.kt (all 26 cases, plus a Turkish-locale pass)"
    ),
}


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

    print(
        f"Expectations covered: {len(fixtures)} fixtures \u00d7 {len(SUITES)} platforms "
        f"(state layer)."
    )
    for name, reason in sorted(EXCLUSIONS.items()):
        print(f"  excluded: {name} — {reason}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
