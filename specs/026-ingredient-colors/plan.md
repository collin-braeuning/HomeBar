# Implementation Plan: Color Each Ingredient Like the Real Thing

**Branch**: `273-ingredient-colors` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/026-ingredient-colors/spec.md`

## Summary

Each ingredient gains a color in the catalog. The tiles and buy suggestions take their fills from it by the shade rule
drinks already use, and the category colors go.

## Technical Context

**Language/Version**: Swift and SwiftUI; Kotlin and Compose; Python 3 for the build scripts

**Primary Dependencies**: None added

**Storage**: No stored data changes. The bundled catalog's format moves up once

**Testing**: Swift Testing; JUnit with Robolectric; shared fixtures; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with a shared, generated catalog

**Performance Goals**: The ingredient list scrolls as it does now. A color's shades are worked out once and kept, as
drinks' are

**Constraints**: Offline; no shared code; SHL-056's contrast

**Scale/Scope**: 132 ingredients

Nothing is unknown. [research.md](./research.md) has the decisions. The only change to the data is one key, `color`, on
an ingredient (spec, FR-001 and FR-002), so there is no separate data model.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The rules go in the area specs |
| II. One-way state | Pass. No state, action or event changes, beyond an ingredient's color being in it |
| III. Native, with parity | Pass. The apps share data and fixtures, not code |
| IV. Offline, sync-ready | Pass. The catalog is read-only. No id changes, so marks are kept |
| V. Tested at the state layer | Pass. The decoder is tested against shared fixtures |
| VI. Reference slice | Pass. No slice changes |
| VII. Narrow and finished | Pass. Both apps are complete after each pull request |

## Depends On

- **025, pull request 2**: the rind colors R5 compares with.
- **024, pull request 2**: format 8. #95 (015) also takes a version. Whichever merges later takes the next free one.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | CAT-071 (an ingredient's color) | CAT-005, CAT-006, CAT-045 (version), CAT-022, CAT-028, CAT-052, CAT-057; the skip-reporting table | none |
| pantry | PAN-076 (the picture's color, the shape's edge, and the pairs in the spec's *Design* table) | PAN-066, PAN-067 | none |
| recipes | none | REC-076 | none |
| app-shell | none | SHL-056 (its tests assert 021's pairs; the ingredient pairs are now PAN-076's) | none |
| drawings | none | DRW-010 (the check compares three colors) | none |

021's design contract gains a pointer where it describes category colors.

## Project Structure

```text
specs/data/iba/ingredient-map.json     a color for each ingredient
scripts/convert-iba-catalog.py         the key, its faults and the version
scripts/verify-references.py           the version, and that each ingredient has a color
scripts/build-drawings.py              the check of lemon, lime and orange
specs/contracts/fixtures/              ingredient-colors.json, v8-document.json (new); every version
ios/HomeBar/Sources/Catalog/           CatalogClient.swift, CatalogStateViews.swift
ios/HomeBar/Sources/Ingredients/       Ingredient.swift, IngredientsView.swift
ios/HomeBar/Sources/Drawing/           CategoryIcon.swift
ios/HomeBar/Sources/Theme/             IngredientColors.swift goes
android/.../catalog/                   CatalogRepository.kt, RecipeListItems.kt
android/.../ingredients/               Ingredient.kt, IngredientsUi.kt
android/.../drawing/CategoryIcon.kt
android/.../theme/                     IngredientColors.kt goes; Colors.kt, HomeBarTheme.kt
tests                                  CatalogClientTests, ShippedCatalogTests, ContrastTests and Android's equivalents
docs/screenshots/                      every image with ingredient tiles or suggestions
```

## Order of Work

| Pull request | What a person sees |
|---|---|
| 1. A color for each ingredient in the catalog (#281) | Nothing changes |
| 2. The ingredient tiles and suggestions (#282) | The new colors |

They are a stack, and each covers both platforms.

## Complexity Tracking

No violations.
