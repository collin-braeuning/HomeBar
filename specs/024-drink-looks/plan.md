# Implementation Plan: Ice and Several Garnishes in a Drink's Drawing

**Branch**: `236-drink-looks` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/024-drink-looks/spec.md`

## Summary

A look gains an ice choice and a list of garnishes. The catalog format says both, one shared drawings file (#247)
says where each piece goes, and each app puts them together natively by the same short rules. Then the shipped
looks change to match their recipes. Android's heart and header are a separate, small change.

## Technical Context

**Language/Version**: Swift and SwiftUI; Kotlin and Compose; Python 3 for the build scripts

**Primary Dependencies**: None added. Needs #247's drawings file

**Storage**: No stored data changes. The bundled catalog's format moves up twice, once for ice and once for garnishes

**Testing**: Swift Testing; JUnit with Robolectric; shared fixtures; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with a shared, generated catalog and a shared drawings file

**Performance Goals**: The recipe list scrolls as it does now. A look's pieces are worked out once, not on each draw

**Constraints**: Offline; no shared code; no drawing or rule for one particular pair

**Scale/Scope**: 11 glasses, 3 kinds of ice, 10 garnish shapes, 4 fruits, 105 drinks

Nothing is unknown. [research.md](./research.md) has the decisions.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The new rules go in the area specs; 021's files only gain a pointer |
| II. One-way state | Pass. No state, action or event changes |
| III. Native, with parity | Pass. The apps share data and fixtures, not code. Each places and draws the pieces itself |
| IV. Offline, sync-ready | Pass. The catalog is read-only, and nothing of the person's changes |
| V. Tested at the state layer | Pass. No transition changes. The decoder and the placing of garnishes are tested against shared fixtures |
| VI. Reference slice | Pass. No slice changes |
| VII. Narrow and finished | Pass. Each pull request leaves both apps complete. The large cube ships with no drink using it, which Collin chose |

## Depends On

**#247** ([025](../025-shared-drawings/spec.md)), the drawings file both apps read, built first.
[drawings.md](./contracts/drawings.md) says what 024 adds to that file. Pull request 4 doesn't need it.

**The format number.** #95 (015) also takes the next catalog version. This plan says 7 and 8; whichever merges
second takes the next free ones.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | CAT-069 (the kinds of ice, and what a look with none stated shows), CAT-070 (which garnishes can't go together) | CAT-005, CAT-006 (version), CAT-020 and CAT-022 (list faults and their paths), CAT-045 and CAT-057 (version), CAT-052 (`looks.json`), CAT-061 to CAT-065; the skip-reporting table | none |
| drawings | DRW-011 (what is in front of and behind the glass, and where each garnish goes), DRW-012 (the shared cases both apps match) | DRW-002 (version), DRW-004 to DRW-008, DRW-010 | none |
| recipes | REC-088 (a card's heart has nothing behind it) | REC-018 (ice and every garnish), REC-080 (a straight bottom edge with one pane) | none |
| screenshots-and-ci | none | only if a check's description changes | none |

## Project Structure

### Documentation (this feature)

```text
specs/024-drink-looks/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/requirements.md
├── contracts/
│   ├── look.md          # The look's new shape and its faults
│   └── drawings.md      # What 024 needs from #247, and how pieces are placed
├── design/              # The mockups Collin chose from
└── tasks.md             # Made by /speckit-tasks
```

### Source Code (repository root)

```text
specs/data/iba/looks.json              ice, lists of garnishes, the Bloody Mary's glass
scripts/convert-iba-catalog.py         the lists, faults and version
scripts/verify-references.py           the version
specs/contracts/fixtures/              look-fields.json, garnish-cases.json (new), v6- and v7-document.json (new)
specs/contracts/expectations.md        the new faults and fixtures
specs/data/drawings.json               ice, places, pineapple, passion fruit, celery (025's source)
scripts/build-drawings.py              celery's new foot, slices, the check, the version
ios/HomeBar/Sources/Catalog/           Look.swift, RecipeHeaderView.swift
ios/HomeBar/Sources/Drawing/           DrinkDrawing.swift, Garnishes.swift, Glasses.swift, MessageDrawing.swift
ios/HomeBar/Sources/Theme/             DrawingColors.swift
ios/HomeBarTests/                      CatalogClientLookTests, DrinkDrawingTests, ShippedCatalogTests
android/.../catalog/                   Look.kt, CatalogRepository.kt, FavoriteButton.kt, RecipeCard.kt, RecipeHeader.kt
android/.../drawing/                   DrinkDrawing.kt, Garnishes.kt, Glasses.kt, MessageDrawing.kt
android/.../theme/                     DrawingColors.kt, RecipeDetailTokens.kt, RecipeListTokens.kt
android/app/src/test/                  CatalogRepositoryTest, DrinkDrawingTest, ShippedCatalogTest, RecipeDetailAccessibilityTest
docs/screenshots/                      the images that show a changed drink
```

**Structure Decision**: No new code folders. #247 moves the shapes out of `Glasses` and `Garnishes`; what is left of
those files is where the placing rules go.

## Order of Work

Four pull requests. Each is complete on both platforms, has its own sub-issue and closes it.

| Pull request | Issue | What a person sees |
|---|---|---|
| 1. Ice (format 7) | #269 | 14 drinks have the right ice |
| 2. A list of garnishes (format 8) | #270 | Nothing changes |
| 3. Garnishes and where they sit | #271 | The new pineapple and celery, every garnish, and slices at the glass's edge |
| 4. Android's heart and header | #272 | Android's cards and recipe header |

1 to 3 are a stack, in that order, because each reads the format the one before it writes. 4 (#284) is based on
`236-drink-looks`, below 025, so 1 to 3 are built on top of it. The passion fruit half's drawing is in pull
request 2, because adding a garnish to the list is a format change (CAT-062) and would otherwise need a third
version. No drink uses it until pull request 3.

In each, the tests and fixtures come first, then the data, then the apps, the area specs, and the screenshots once
at the end.

## Complexity Tracking

No violations.
