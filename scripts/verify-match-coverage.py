#!/usr/bin/env python3
"""Enforce constitution Principle V for the match engine: both platforms pass the shared fixture.

Every case in specs/contracts/fixtures/match/match-cases.json must be named in each platform's
match engine suite. Like verify-expectations.py, this is deliberately crude: it checks that the
case id appears in the test source, not that the assertion is right. The suites run one test per
case id, so a case missing from a suite is a case nobody runs.

It also checks the fixture and the contract agree on matchContractVersion, so a contract bump
cannot land with a stale fixture or the other way round.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FIXTURE = ROOT / "specs/contracts/fixtures/match/match-cases.json"
CONTRACT = ROOT / "specs/004-match-tiers/contracts/match-engine.md"
SUITES = {
    "iOS": ROOT / "ios/HomeBarTests/MatchEngineTests.swift",
    "Android": ROOT / "android/app/src/test/kotlin/com/homebar/match/MatchEngineTest.kt",
}
VERSION = re.compile(r"\*\*matchContractVersion\*\*:\s*(\d+)")


def main() -> int:
    fixture = json.loads(FIXTURE.read_text(encoding="utf-8"))
    ids = [case["id"] for case in fixture["cases"]]
    problems: list[str] = []

    duplicates = sorted({i for i in ids if ids.count(i) > 1})
    if duplicates:
        problems.append(f"duplicate case ids in the fixture: {', '.join(duplicates)}")

    found = VERSION.search(CONTRACT.read_text(encoding="utf-8"))
    if not found:
        problems.append(f"{CONTRACT.relative_to(ROOT)} states no matchContractVersion")
    elif int(found.group(1)) != fixture.get("matchContractVersion"):
        problems.append(
            f"matchContractVersion differs: contract {found.group(1)}, "
            f"fixture {fixture.get('matchContractVersion')}"
        )

    for platform, suite in SUITES.items():
        if not suite.is_file():
            problems.append(f"{platform}: missing {suite.relative_to(ROOT)}")
            continue
        source = suite.read_text(encoding="utf-8")
        missing = [i for i in ids if i not in source]
        for case_id in missing:
            problems.append(f"{platform}: no test names fixture case '{case_id}'")

    if problems:
        print("verify-match-coverage: FAILED", file=sys.stderr)
        for problem in problems:
            print(f"  - {problem}", file=sys.stderr)
        return 1

    print(f"Match fixture coverage: {len(ids)} cases named in both engine suites.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
