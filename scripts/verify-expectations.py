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
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EXPECTATIONS = ROOT / "specs/001-recipe-catalog-browsing/contracts/expectations.md"

# The state layer, specifically. The decoder/repository suites are a different obligation and
# are not a substitute: the contract is about the state each fixture must produce.
SUITES = {
    "iOS": ROOT / "ios/HomeBarTests/CatalogFeatureTests.swift",
    "Android": ROOT / "android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt",
}

FIXTURE_HEADING = re.compile(r"^###\s+`([^`]+\.json)`", re.MULTILINE)


def main() -> int:
    if not EXPECTATIONS.is_file():
        print(f"verify-expectations: missing {EXPECTATIONS.relative_to(ROOT)}", file=sys.stderr)
        return 2

    fixtures = FIXTURE_HEADING.findall(EXPECTATIONS.read_text())
    if not fixtures:
        # A silent pass here would be worse than a failure: it means the headings were
        # restructured and this gate stopped checking anything.
        print(
            "verify-expectations: no fixture headings found — has the document's shape "
            "changed? Expected lines like '### `valid-minimal.json`'.",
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
            "\nEvery fixture in contracts/expectations.md needs a state-layer test on both "
            "platforms. Covering it only in the decoder or repository suite does not satisfy "
            "the contract.",
            file=sys.stderr,
        )
        return 1

    print(f"Expectations covered: {len(fixtures)} fixtures \u00d7 {len(SUITES)} platforms.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
