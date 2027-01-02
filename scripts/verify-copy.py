#!/usr/bin/env python3
"""Fail when a string in an area spec's Copy section is missing from either platform.

expectations.md required announcement copy to be identical on both platforms and recorded that
it "drifted once already, when the two platforms shipped different empty-state wording and
neither was wrong on its own terms." It never said what the words were, so there was nothing to
check and nothing to copy from. The Copy sections of the area specs that have screens
(specs/areas/app-shell.md, recipes.md, pantry.md) now fix the strings; this reads them out of those
sections only and asserts each one appears verbatim in each platform's sources. Until #117 the
strings lived in each feature's contracts/copy.md; those files are now pointers.

Why a gate and not a review note: copy is the most easily divergent thing in the app and the
least likely to be noticed. Both platforms of this feature independently picked "Recipes" and
"Ingredients" for the destinations and agreed by luck; the five earlier divergences in this
feature were details two readers agreed on until one of them changed.

Escaping. Android strings.xml escapes an apostrophe as \\' and encodes & as &amp;. The comparison
normalises both sides rather than demanding the file hold a byte-identical copy, because
requiring unescaped apostrophes in strings.xml would mean requiring a broken build.

What it does NOT check: that a string is used, or used on the right screen. A string present in
the file and wired to nothing passes. That is the same trade verify-expectations and
verify-rule-coverage make -- the failure that actually happens is two platforms wording the same
idea differently, not one wiring a correct string to the wrong view.
"""

from __future__ import annotations

import html
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
COPY_FILES = [
    ROOT / "specs/areas/app-shell.md",
    ROOT / "specs/areas/recipes.md",
    ROOT / "specs/areas/pantry.md",
]

# Only the area's Copy section is read: an area spec has other tables, and a two-column row with a
# backticked value elsewhere (a scenario key, a path rule) is not screen copy.
COPY_HEADING = "\n## Copy\n"


def copy_section(path: Path) -> str | None:
    """The text from an area's `## Copy` heading to its next level-2 heading, or None."""
    text = "\n" + path.read_text()
    if text.count(COPY_HEADING) != 1:
        return None
    after = text.split(COPY_HEADING, 1)[1]
    return "## Copy\n" + after.split("\n## ", 1)[0] + "\n"

SOURCES = {
    "iOS": [ROOT / "ios/HomeBar/Sources"],
    "Android": [ROOT / "android/app/src/main/res/values/strings.xml"],
}

# Rows of a two-column table whose second cell is a single backticked string.
ROW = re.compile(r"^\|[^|]+\|\s*`([^`]+)`\s*\|\s*$", re.MULTILINE)

# Strings that are templates or enumerations rather than literal screen copy. Their *shape* is
# the contract, because each platform interpolates differently, so the whole string cannot be
# matched verbatim.
SKIP_SUBSTRINGS = ("<name>", "<name2>", "<category>", "<n>", "<total>", "<version>", "%1$s", "%2$s")

# ...but a template is not therefore unchecked. Its LITERAL fragments -- the words between the
# placeholders -- are copy like any other, and skipping them wholesale is how the unowned row
# label went unnoticed: `<name>, <category>` said nothing about ownership on either platform while
# this gate reported full parity. So each fragment carrying letters is required on both platforms.
#
# Punctuation-and-space fragments (", ") are dropped as too generic to mean anything, and a
# fragment must have MIN_FRAGMENT letters before it is worth asserting.
PLACEHOLDER = re.compile(r"<[a-z][a-z0-9]*>|%\d+\$[sd]")
MIN_FRAGMENT = 3

# A section may record copy that is CONTRACT but not yet met on both platforms, by preceding its
# heading with this marker. Those strings are reported on every run rather than checked, so a
# deferral stays visible instead of becoming an absence nobody notices. Added because the first
# such section -- 001's missing recipe-unavailable state on iOS -- would otherwise have failed
# the build on inherited debt rather than on anything the current change did.
DEFER_MARKER = "<!-- verify-copy: not-yet-met -->"


def fragments_of(template: str) -> list[str]:
    """The literal, letter-bearing pieces of a template, which are copy and must match."""
    out = []
    for piece in PLACEHOLDER.split(template):
        stripped = piece.strip()
        if sum(c.isalpha() for c in stripped) >= MIN_FRAGMENT:
            out.append(stripped)
    return out


def normalise(text: str) -> str:
    """Undo the escaping each platform's string format requires."""
    text = html.unescape(text)
    return text.replace("\\'", "'").replace('\\"', '"').replace("\\n", "\n")


def gather(paths: list[Path]) -> str:
    out = []
    for path in paths:
        if path.is_dir():
            for f in list(path.rglob("*.swift")) + list(path.rglob("*.strings")):
                out.append(f.read_text(errors="replace"))
        elif path.is_file():
            out.append(path.read_text(errors="replace"))
    return normalise("\n".join(out))


def main() -> int:
    for copy in COPY_FILES:
        if not copy.is_file():
            print(f"verify-copy: missing {copy.relative_to(ROOT)}", file=sys.stderr)
            return 2

    sections = []
    for copy in COPY_FILES:
        section = copy_section(copy)
        if section is None:
            print(
                f"verify-copy: {copy.relative_to(ROOT)} has no single '## Copy' section. "
                "A silent pass here means the gate stopped checking anything.",
                file=sys.stderr,
            )
            return 2
        sections.append(section)
    text = "\n".join(sections)

    # Split off any section whose heading the marker precedes, up to the next heading of the
    # same level. The marker sits immediately before the heading, so the section's own heading
    # must be kept with it rather than treated as the boundary.
    deferred_blocks: list[str] = []
    while DEFER_MARKER in text:
        before, rest = text.split(DEFER_MARKER, 1)
        rest = rest.lstrip("\n")
        pieces = rest.split("\n## ", 1)
        deferred_blocks.append(pieces[0])
        text = before + ("\n## " + pieces[1] if len(pieces) > 1 else "")

    deferred = [s for block in deferred_blocks for s in ROW.findall(block)
                if not any(tok in s for tok in SKIP_SUBSTRINGS)]
    strings = [s for s in ROW.findall(text)
               if not any(tok in s for tok in SKIP_SUBSTRINGS)]
    # Templates are not checked whole, but their literal fragments are (T102).
    templates = [s for s in ROW.findall(text)
                 if any(tok in s for tok in SKIP_SUBSTRINGS)]
    if not strings:
        print(
            "verify-copy: no strings found in the areas' Copy sections — has the table shape changed? "
            "A silent pass here means the gate stopped checking anything.",
            file=sys.stderr,
        )
        return 2

    corpora = {}
    for platform, paths in SOURCES.items():
        missing_path = next((p for p in paths if not p.exists()), None)
        if missing_path is not None:
            print(f"verify-copy: missing {missing_path.relative_to(ROOT)}", file=sys.stderr)
            return 2
        corpora[platform] = gather(paths)

    problems: list[str] = []
    for s in templates:
        for fragment in fragments_of(s):
            absent = [p for p, text in corpora.items() if fragment not in text]
            if absent:
                where = " and ".join(absent)
                problems.append(f"  {where}: {fragment!r} (from template {s!r})")

    for s in strings:
        absent = [p for p, text in corpora.items() if normalise(s) not in text]
        if absent:
            where = " and ".join(absent)
            problems.append(f"  {where}: {s!r}")

    if problems:
        print(
            f"verify-copy: {len(problems)} of {len(strings)} contract strings and "
            f"{sum(len(fragments_of(t)) for t in templates)} template fragments are missing.",
            file=sys.stderr,
        )
        print("\n".join(problems), file=sys.stderr)
        print(
            "\nEvery string in an area spec's Copy section must appear verbatim on both platforms. "
            "If the wording should change, change it in the area spec first — that is the single "
            "source, and "
            "a platform that edits its own copy is how the two drifted before.",
            file=sys.stderr,
        )
        return 1

    fragment_count = sum(len(fragments_of(t)) for t in templates)
    print(
        f"Copy parity: {len(strings)} contract strings present on both platforms, "
        f"plus {fragment_count} literal fragments from {len(templates)} templates."
    )
    for s in deferred:
        print(f"  not yet met on both platforms: {s!r}")
    if deferred:
        print(f"  ({len(deferred)} string(s) recorded as contract but not enforced — see the "
              f"marked section in the area spec's Copy section for why)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
