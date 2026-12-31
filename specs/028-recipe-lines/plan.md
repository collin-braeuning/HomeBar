# Implementation Plan: Choices, Water and Ice, and Brands on a Recipe Line

**Branch**: `299-recipe-lines-spec` | **Date**: 2026-12-31 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/028-recipe-lines/spec.md`

## Summary

A recipe line can accept several ingredients and name brands, an ingredient can be always owned, and a line can be in
grams. The catalog format changes once. The match engine counts what's missing as "one of these" instead of single
ingredients.

## Technical Context

**Language/Version**: Swift and SwiftUI; Kotlin and Compose; Python 3 for the build scripts

**Primary Dependencies**: None added

**Storage**: No stored data changes. The bundled catalog's format goes from 9 to 10

**Testing**: Swift Testing; JUnit with Robolectric; shared fixtures; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with a shared, generated catalog

**Performance Goals**: A median match under 16 ms (MAT-026), measured again because the engine changes

**Constraints**: Offline; no shared code

**Scale/Scope**: 105 recipes; 136 ingredients, 134 of them listed

Nothing is unknown. [research.md](./research.md) has the decisions, and
[contracts/recipe-lines.md](./contracts/recipe-lines.md) has the data's shape, the matching and the text, so there is no
separate data model.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The rules go in the area specs |
| II. One-way state | Pass. Match results stay derived. No new action or event |
| III. Native, with parity | Pass. The apps share data and fixtures, not code |
| IV. Offline, sync-ready | Pass. The catalog is read-only, no id changes, and no stored shape changes |
| V. Tested at the state layer | Pass. Match and unit fixtures get new cases and versions on both platforms |
| VI. Reference slice | Pass. No new slice |
| VII. Narrow and finished | Pass. Each pull request is complete on both apps |

The three tiers and their boundaries stay (MAT-016): a choice counts as one ingredient.

## Depends On

- **026, pull request 2 (#297)**: format 9 and the ingredient colors. The stack goes on top of it.
- #95 (015) also takes a catalog version. Whichever merges later takes the next free one.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | A line's alternatives; a brand; an always-owned ingredient; swaps and the limit | CAT-005, CAT-006, CAT-028, CAT-034, CAT-035, CAT-037, CAT-038, CAT-045, CAT-048, CAT-050, CAT-051, CAT-052, CAT-053, CAT-057, CAT-060, CAT-071; the skip-reporting table | none |
| matching | Always-owned ingredients; skipping a twin | MAT-005, MAT-006, MAT-009, MAT-013 to MAT-015, MAT-019, MAT-020, MAT-022, MAT-023, MAT-028; versions 3 and 4 | none |
| units | none | UNT-002, UNT-011, UNT-012, UNT-014, UNT-020 to UNT-023; version 5, for grams | none |
| recipes | A brand on a line | REC-011, REC-018, REC-019, REC-034, REC-035; Copy | none |
| pantry | none | PAN-001, PAN-031, PAN-035, PAN-049, PAN-059 | none |

Each area also loses its "Not built yet" entries for #96 and #164.

## Project Structure

```text
specs/data/iba/ingredient-map.json     swaps, brands, 4 new ingredients, water no longer dropped
specs/data/iba/method-lines.json       the Zombie's ice (new)
specs/data/iba/recipe-text.json        6 drinks' steps, updatedAt
scripts/convert-iba-catalog.py         writes the new keys
scripts/verify-references.py           checks them, and MAX_ALTERNATIVES
specs/contracts/fixtures/              line-choices.json, v9-document.json (new); every version;
                                       match/match-cases.json, units/unit-cases.json,
                                       units/choice-names.json (new): names joined, plurals, near-miss text
ios/HomeBar/Sources/Catalog/           CatalogClient, CatalogLineDecoder, Recipe, CatalogFeature,
                                       CatalogListView, RecipeCardView, RecipeDetailView
ios/HomeBar/Sources/Match/             MatchEngine, and the one "is it settled" function
ios/HomeBar/Sources/Units/             MeasureFormatter
ios/HomeBar/Sources/Ingredients/       Ingredient, IngredientsFeature
android/.../catalog/                   CatalogRepository, Recipe, CatalogPresenter, CatalogUi, RecipeCard, RecipeDetailUi
android/.../match/                     MatchEngine, MatchPolicy
android/.../units/                     MeasureFormatter
android/.../ingredients/               Ingredient, IngredientsPresenter
docs/screenshots/                      recipe and ingredient images, once at the end
```

## Order of Work

| Pull request | What a person sees |
|---|---|
| 1. Spec (#299) | Nothing |
| 2. Catalog format 10 (#300) | Nothing changes |
| 3. Choices (#96) | 45 drinks accept a common bottle too |
| 4. Water and ice (#164) | Measured water and ice follow the quantity |
| 5. Brands (#256), and every screenshot | The brand a recipe names |

They are a stack on #297 that merges together, and each covers both platforms.

## Complexity Tracking

No violations.
