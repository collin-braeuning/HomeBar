# Quickstart: Checking the 15 Drinks

1. **The data.** `make verify-catalog verify-conversion verify-references verify-copy` passes.
2. **The words.** With the 15 pages saved in a folder outside the repository,
   `python3 -I scripts/convert-iba-catalog.py --check-text --pages <folder>` finds nothing.
3. **The 90 didn't move** (FR-002, FR-008). Compare the catalog with the one on `main`: every earlier recipe is
   equal once `updatedAt` is ignored, and every earlier ingredient is equal.
4. **Broken data fails** (FR-010). In a copy of the repository (`--root`), each of these makes the converter
   fail and name the drink: one of the 15 with no look, with no text, with an unmapped ingredient, in both line
   files, with `1/2` on a count that has no `countInPreparation`, and with an unknown key such as `method`.
5. **Both apps load it.** The shipped-catalog tests on each platform pass: 105 recipes, 132 ingredients, no
   skips, 15 with the edition `2026`, each of the 15 with the spec's lines, ready with its required ingredients
   and not with one of them missing.
6. **By eye.** Open the Jungle Bird, Sherry Cobbler, Passion Fruit Martini and Three Dots and a Dash on each
   platform. Search the ingredients for `passion`: four are found. Mark Campari and Orange juice only: the
   Garibaldi is ready.
7. **An update keeps marks** (SC-003). Install the app from `main`, mark ingredients, add a favorite and choose
   a unit, then install this build over it. All of them are kept.
8. **Speed** (MAT-026). Measure as 010's R7 did, in release builds, with an empty bar, the home shelf and
   everything owned. The median must be under 16 ms; the worst is recorded.
