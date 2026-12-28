#!/usr/bin/env python3
"""Decide which jobs of .github/workflows/tests.yml a change runs.

Reads changed paths from stdin, one per line, and prints ios=, android= and lint= lines in the
form $GITHUB_OUTPUT takes.

The contract is the path-rule table in specs/areas/screenshots-and-ci.md (SCI rules on path
filtering). If its table and this script disagree, the table is right.

--self-test runs the recorded cases in specs/data/ci/path-cases.json and checks that the area spec,
the cases and this script state the same pathRulesVersion.
"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
AREA_SPEC = ROOT / "specs/areas/screenshots-and-ci.md"
PATH_CASES = ROOT / "specs/data/ci/path-cases.json"
PATH_RULES_VERSION = 3

AREAS = ("ios", "android", "lint")
EVERYTHING = frozenset(AREAS)
NOTHING = frozenset()

# In the contract's order; the first match wins. A pattern ending in "/" is a folder prefix, any
# other is one exact path. The Markdown parts of rules 1 and 6 are handled in areas_for.
RULES = (
    (("specs/contracts/",), frozenset({"ios", "android"})),  # 1
    (("ios/",), frozenset({"ios", "lint"})),  # 2
    (("android/",), frozenset({"android", "lint"})),  # 3
    ((".swiftlint.yml",), frozenset({"lint"})),  # 4
    (("scripts/ci-changed-areas.py",), EVERYTHING),  # 5
    (  # 6
        (
            "docs/",
            "specs/",
            ".specify/",
            ".claude/",
            "scripts/",
            ".githooks/",
            "Brewfile",
            ".gitignore",
            ".gitattributes",
            ".github/workflows/linked-issue.yml",
            ".github/actionlint.yaml",
        ),
        NOTHING,
    ),
)


def areas_for(path):
    if path.startswith("specs/contracts/") and path.endswith(".md"):
        return NOTHING  # not rule 1, so 6: no app test reads the contract documents
    for patterns, areas in RULES:
        for pattern in patterns:
            if path.startswith(pattern) if pattern.endswith("/") else path == pattern:
                return areas
    if "/" not in path and path.endswith(".md"):
        return NOTHING
    return EVERYTHING  # 7


def classify(lines):
    touched = set()
    for line in lines:
        path = line.rstrip()
        if path:
            touched |= areas_for(path)
    return {area: area in touched for area in AREAS}


def self_test():
    recorded = json.loads(PATH_CASES.read_text(encoding="utf-8"))
    table = AREA_SPEC.read_text(encoding="utf-8")
    stated = re.search(r"^\*\*pathRulesVersion\*\*: (\d+)$", table, re.MULTILINE)
    versions = {
        "script": PATH_RULES_VERSION,
        "path-cases.json": recorded.get("pathRulesVersion"),
        "screenshots-and-ci.md": int(stated.group(1)) if stated else None,
    }
    failed = False
    if len(set(versions.values())) != 1:
        print(f"FAIL pathRulesVersion: {versions}")
        failed = True
    cases = recorded["cases"]
    if not cases:
        print("FAIL: path-cases.json has no cases")
        failed = True
    for case in cases:
        got = classify(case["files"])
        if got != case["expect"]:
            print(f"FAIL {case['id']}: got {got} expected {case['expect']}")
            failed = True
    if failed:
        return 1
    print(f"{len(cases)} path cases pass.")
    return 0


def main(arguments):
    if arguments == ["--self-test"]:
        return self_test()
    if arguments:
        print("usage: ci-changed-areas.py [--self-test] < changed-paths", file=sys.stderr)
        return 2
    for area, touched in classify(sys.stdin).items():
        print(f"{area}={'true' if touched else 'false'}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
