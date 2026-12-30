# Implementation Plan: The 15 IBA Drinks HomeBar Doesn't Have

**Branch**: `211-iba-2026-drinks` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/022-iba-2026-drinks/spec.md`

## Summary

Add 15 drinks and 13 ingredients to the bundled catalog. Almost all of it is data: the IBA's lines go in a new
file, the converter reads both files and gives each drink its edition, and the two catalog copies are generated
again. Neither app's code changes, only its tests.

## Technical Context

**Language/Version**: Python 3 for the scripts; Swift and Kotlin for the tests

**Primary Dependencies**: None added

**Storage**: No stored data changes. The bundled catalog stays at format 6

**Testing**: Swift Testing; JUnit with Robolectric; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with one shared, generated catalog

**Performance Goals**: The median match under 16 ms with 105 recipes (MAT-026)

**Constraints**: Offline; none of the IBA's prose in the repository; the 90 don't change

**Scale/Scope**: 105 drinks, 132 ingredients

Nothing is unknown. [research.md](./research.md) has the decisions.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The two points the plan raised are answered in the spec's Clarifications |
| II. One-way state | Pass. No state changes |
| III. Native, with parity | Pass. Both apps ship the same generated file |
| IV. Offline, sync-ready | Pass. The catalog is read-only, and existing ids are kept |
| V. Tested at the state layer | Pass. No transition changes. Both platforms' tests check the shipped catalog |
| VI. Reference slice | Pass. No slice changes |
| VII. Narrow and finished | Pass. Both platforms get the drinks in one pull request |

## Depends On

#263, which makes a count above 1 plural. Without it the Three Dots and a Dash reads `3 Cocktail cherry`. It is
its own spec and pull request, and merges before the one for #258. It also lists every plural the shipped catalog makes, so
this adds `Cocktail cherries` and `Fresh ginger slices` to `shipped-plurals.json` (UNT-031).

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | none | CAT-045 and CAT-046 (counts, editions), CAT-048 (site lines, `countInPreparation`), CAT-049 (id prefix), CAT-050 (compared with the site's pages too), CAT-051 (`updatedAt`), CAT-052 and CAT-053 (the new file, `--pages`), CAT-054 (what the notice covers), CAT-057 (editions); the note under "Not built yet" that the IBA's current list isn't checked goes | none |
| matching | none | MAT-026 (the 16 ms is for the median), and the measurement beside it | none |
| units | none | UNT-023 (its list of the shipped counts of 1 gains IBA Tiki's ginger slice); the UNT-024 row under "Differences from the code" (its list of plural lines) | none |

The recipes, pantry and screenshots areas gain a History row only if a rule's text there turns out to change.

## Project Structure

### Documentation (this feature)

```text
specs/022-iba-2026-drinks/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/requirements.md
├── contracts/
│   ├── data-files.md    # File shapes and what the scripts check
│   └── drinks.md        # Descriptor, steps and look of each drink
└── tasks.md             # Made by /speckit-tasks
```

### Source Code (repository root)

```text
specs/data/iba/                     iba-site-lines.json (new) and the five files beside it
scripts/convert-iba-catalog.py      reads both line files; --check-text --pages
scripts/verify-references.py        several editions of one source
specs/contracts/fixtures/units/     shipped-plurals.json gains two plurals
ios/HomeBar/Resources/              catalog.json, ThirdPartyNotices.txt
ios/HomeBarTests/                   ShippedCatalogTests, CatalogClientTests, DrinkContrastTests
android/app/src/main/assets/        catalog.json, third-party-notices.txt
android/app/src/test/               ShippedCatalogTest, CatalogRepositoryTest, ContrastTest
THIRD_PARTY_NOTICES.md, README.md   90 drinks from the dataset, 15 from the IBA's site
docs/screenshots/                   both platforms, and six iPhone Duo captures
```

**Structure Decision**: No new code folders. A comment in `DrinkDrawing.swift` that says "The 90 shipped drinks"
loses its number.

## Order of Work

One pull request, for #258, because the catalog copies and both platforms' tests must change together. Its
commits follow this order, so it can be read a part at a time. The tests are written before the data, to see them
fail, and committed after it:

1. The scripts, with the catalog unchanged.
2. The data files, the generated catalog, and the credits.
3. iOS and Android tests.
4. The area specs.
5. Measurements and screenshots, last and once: iOS on the Mac, Android on the PC.

## Complexity Tracking

No violations.
