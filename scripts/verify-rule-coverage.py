#!/usr/bin/env python3
"""Fail when a skip-reporting rule names no fixture, or names one that does not exist.

Feature 002 produced two implementations of one contract that diverged in five places. Every
divergence passed both test suites, and not one was caught by a fixture: each rule was stated in
prose, and the fixtures happened to exercise some instances of it and not others. The rules were
settled, then audited by hand, and the audit found that four of the five settlements were
asserted only in part -- recipe-level duplicates, absent and empty `ingredients`, blank
`descriptor` and blank `category` all had rules and no fixture.

Finding that took an ad-hoc script nobody will run again. This one runs on every commit.

The mechanism is the "Asserted by" column of the skip-reporting tables in catalog-format-v2.md,
catalog-format-v3.md (which adds the line rules version 3 introduced), catalog-format-v4.md
(the source rules of version 4) and measures-iba.md (the measure rules of version 5). Adding a
rule to any of these tables without naming a fixture
fails here, which makes the question "is this rule tested?" impossible to skip rather than
something a reviewer has to think to ask.

What it does NOT check, stated so the gap is not mistaken for coverage: it cannot tell whether
the named fixture genuinely exercises the rule, only that it exists and that something claims it.
A fixture named against the wrong rule passes. That is the same trade verify-expectations makes,
and for the same reason -- the failure that actually happens is a rule nobody wrote a fixture for
at all, not a rule wired to the wrong one.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CONTRACTS = (
    ROOT / "specs/002-ingredient-pantry/contracts/catalog-format-v2.md",
    ROOT / "specs/008-recipe-options/contracts/catalog-format-v3.md",
    ROOT / "specs/009-recipe-source/contracts/catalog-format-v4.md",
    ROOT / "specs/010-iba-catalog/contracts/measures-iba.md",
)
FIXTURE_DIR = ROOT / "specs/contracts/fixtures"

HEADER = re.compile(r"^\|\s*Failure\s*\|\s*contributes to `field`\s*\|\s*Asserted by\s*\|", re.M)
ROW = re.compile(r"^\|(?P<failure>[^|]+)\|(?P<field>[^|]+)\|(?P<fixture>[^|]*)\|\s*$", re.M)
FIXTURE_REF = re.compile(r"`([^`]+\.json)`")


def table_rows(contract: Path) -> list[re.Match[str]] | None:
    """The skip-reporting rows of one contract, or None after saying why there are none."""
    name = contract.relative_to(ROOT)
    if not contract.is_file():
        print(f"verify-rule-coverage: missing {name}", file=sys.stderr)
        return None

    text = contract.read_text()
    header = HEADER.search(text)
    if not header:
        # Silence here would mean the gate stopped checking anything.
        print(
            f"verify-rule-coverage: the skip-reporting table's header was not found in {name}. "
            "Expected a row '| Failure | contributes to `field` | Asserted by |'. If the table "
            "was restructured, this gate must be updated with it.",
            file=sys.stderr,
        )
        return None

    # Rows run from the header's separator line to the first blank line.
    rest = text[header.end():]
    block = rest.split("\n\n", 1)[0]
    rows = [m for m in ROW.finditer(block) if "---" not in m.group("failure")]
    if not rows:
        print(f"verify-rule-coverage: the table in {name} has a header but no rows.", file=sys.stderr)
        return None
    return rows


def main() -> int:
    rows: list[re.Match[str]] = []
    for contract in CONTRACTS:
        found = table_rows(contract)
        if found is None:
            return 2
        rows.extend(found)

    on_disk = {p.name for p in FIXTURE_DIR.glob("*.json")}
    problems: list[str] = []
    claimed: set[str] = set()

    for m in rows:
        failure = " ".join(m.group("failure").split())
        named = FIXTURE_REF.findall(m.group("fixture"))
        if not named:
            problems.append(
                f"  no fixture named for: {failure}\n"
                f"      Every rule needs one. If it is genuinely unassertable, say so in the "
                f"cell and explain why — an empty cell reads as an oversight, which is what it "
                f"usually is."
            )
            continue
        for name in named:
            claimed.add(name)
            if name not in on_disk:
                problems.append(
                    f"  {failure}\n"
                    f"      names `{name}`, which is not in "
                    f"{FIXTURE_DIR.relative_to(ROOT)}/"
                )

    if problems:
        print("verify-rule-coverage: FAILED", file=sys.stderr)
        print("\n".join(problems), file=sys.stderr)
        return 1

    print(
        f"Rule coverage: {len(rows)} skip-reporting rules, each naming an existing fixture "
        f"({len(claimed)} distinct)."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
