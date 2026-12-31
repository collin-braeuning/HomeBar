# Implementation Plan: Say "Twist", Not "Zest", for a Peel Garnish

**Branch**: `274-twist-garnish` | **Date**: 2026-12-31 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/027-twist-garnish/spec.md`

## Summary

Reword 20 garnish lines and 19 steps in the catalog's source files, move `updatedAt`, and generate both
catalogs again. No app code changes. One new test on each platform keeps "zest" out of the shipped catalog.

## Technical Context

**Language/Version**: JSON data; Python 3 for the converter; Swift and Kotlin for the tests

**Primary Dependencies**: None added

**Storage**: N/A

**Testing**: `make verify-*`; JUnit; Swift Testing

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with one shared catalog

**Performance Goals**: None

**Constraints**: Only the lines and steps in the spec's table change. No descriptor or step may copy a run of 8 or
more words from the IBA (CAT-050)

**Scale/Scope**: 19 of 105 drinks, two source files, two generated catalogs, two test suites, three rules

Nothing is unknown.

## Constitution Check

*Checked against 4.2.0 before design and again after it.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The area rules change in the same pull request |
| II. One-way state | Pass. No state changes |
| III. Native, with parity | Pass. Both apps get the same generated catalog, in one pull request |
| IV. Offline, sync-ready | Pass. No id, stored data or format version changes; `updatedAt` moves (CAT-051) |
| V. Tested at the state layer | Pass. No transition changes; the shipped-catalog suites cover the wording |
| VI. Reference slice | Pass. No slice changes |
| VII. Narrow and finished | Pass. Both platforms, one pull request |

Merge gate 6 needs the images under *Screenshots* retaken.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | none | CAT-040, CAT-048, CAT-051 | none |

- **CAT-040**: its example preparations say `twist` where they said `zest`.
- **CAT-048** gains: "A garnish the IBA calls a zest is a `twist` here, in its line and in the recipe's steps,
  because at home zest usually means grated peel. No shipped line or step says 'zest'."
- **CAT-051**: the value becomes `2026-12-31T12:00:00Z`.
- Each ends with *(changed in 027)*, and History gains a row.

## Design

- **Source files**: `garnish-lines.json` (20 preparations, `zest` to `twist`) and `recipe-text.json` (19 steps,
  worded as in the spec's table, and `updatedAt`). `scripts/convert-iba-catalog.py` writes both catalogs.
- **`updatedAt`** becomes `2026-12-31T12:00:00Z`. No test states the old value.
- **New test**, in each platform's shipped-catalog suite: no line's preparation and no step contains "zest",
  ignoring case (FR-002). It fails before the catalogs are generated again.
- **Changed tests**: "Lemon zest" becomes "Lemon twist" for Cardinale and Remember the Maine, in
  `ShippedCatalogTest.kt` and `SiteDrinks.swift`.
- **The table itself** (SC-001) and the 86 other drinks (SC-003) are checked once, by comparing the generated
  catalog with the one before. A lasting test for all 19 would only repeat the source file.
- **Copied words**: `--check-text` needs a checkout of the dataset and all 15 saved pages. Both are in the
  Windows PC's scratch folder, never committed. A trial of the new wording passed on 2026-12-31.
- **No upgrade check**: nothing stored refers to a line's words, and no id or version changes.

There is no research, data model or contracts file: nothing was unknown, and `preparation` is free text already.

## Screenshots

Only images that show one of the 19 drinks change. The Old Fashioned, Dry Martini, Daiquiri and Negroni, which the
recipe shots open or list as favorites, aren't among them, but beside the list a recipe shot shows other drinks' cards.

| Platform | Images | How sure |
|---|---|---|
| Android (12) | `android_411dp_recipe-list-compact`, `-matched`, `-matched-dark`; `android_1333dp_recipe-list-expanded`, `-matched`, `-matched-dark`; `android_1333dp_recipe-detail-expanded`, `-matched`, `-matched-dark`, `-ml`, `-parts`, `-quantity` | Rendered with the new wording |
| iOS (12) | The same names, as `ios_402pt_` and `ios_1032pt_` | Expected; the render decides |
| iPhone Duo (5) | `ios_iphone-duo_recipe-list-open`, `-partially-open`, `-closed`; `ios_iphone-duo_recipe-detail-open`, `-partially-open` | Expected; the capture decides |

An image outside this list that changes is a finding to explain, not to commit.

## Who Does What

| Where | Work |
|---|---|
| Windows Opus | Spec Kit steps, the area spec, review |
| Windows RC Dev | Source files, both catalogs, the Android tests and images, the copied-words check |
| Mac RC Dev | The iOS tests and images, after the Windows commits are pushed |

## Project Structure

```text
specs/027-twist-garnish/                        spec.md, plan.md, quickstart.md, tasks.md, checklists/
specs/areas/catalog-format.md                   CAT-040, CAT-048, CAT-051, History
specs/data/iba/garnish-lines.json, recipe-text.json
ios/HomeBar/Resources/catalog.json              generated
android/app/src/main/assets/catalog.json        generated
ios/HomeBarTests/ShippedCatalogTests.swift, SiteDrinks.swift
android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt
docs/screenshots/                               the images above, manifest.json, README.md
```

**Structure Decision**: No new files in either app.

## Complexity Tracking

No violations.
