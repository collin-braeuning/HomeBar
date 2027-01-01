# Implementation Plan: Recipe List Filters

**Branch**: `150-recipe-filters-spec` | **Date**: 2026-12-31 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/015-recipe-list-filters/spec.md`

## Summary

The recipe list gets a name search and a Filter button. The button opens a sheet with Favorites, ten liquors and every
ingredient, whose "Show" button applies the choices. The catalog says which liquor each spirit is. Matching doesn't
change.

## Technical Context

**Language/Version**: Swift and SwiftUI with TCA; Kotlin and Compose with Circuit; Python 3 for the build scripts

**Primary Dependencies**: None added

**Storage**: Nothing new is stored. The bundled catalog's format goes from 10 to 11

**Testing**: Swift Testing; JUnit with Robolectric; shared fixtures; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with a shared, generated catalog

**Performance Goals**: No visible delay while typing or choosing, with 105 drinks (SC-006)

**Constraints**: Offline; no shared code

**Scale/Scope**: 105 recipes; 10 liquors; 134 ingredients offered

Nothing is unknown. [research.md](./research.md) has the decisions, and names two things to try first on a device (R7,
R10).

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The rules go in the area specs |
| II. One-way state | Pass. The filters, both searches and the open sheet are state; what is listed is worked out from them |
| III. Native, with parity | Pass. Each app uses its own sheet, search and hinge API. Shared fixtures cover the filter and the layout |
| IV. Offline, sync-ready | Pass. The catalog is read-only, and filters are never saved |
| V. Tested at the state layer | Pass. Every event in [data-model.md](./data-model.md) has a test on both platforms |
| VI. Reference slice | Pass. No new slice: the recipe list grows, as the Ingredients screen's filter is built |
| VII. Narrow and finished | Pass. Each pull request is complete on both apps, and the stack merges together |

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| catalog-format | CAT-076, the liquors | CAT-005, CAT-006, CAT-028, CAT-045, CAT-051, CAT-052, CAT-057 | none |
| recipes | From REC-090: the filter rule, the sheet, its layout, the search, the spoken count, "No matches" | REC-006, REC-010, REC-016, REC-023 to REC-026, REC-079, REC-086; Copy | none |
| matching | none | MAT-004, which names every filter | none |
| app-shell | none | SHL-004, SHL-057 | none |
| screenshots-and-ci | none | SCI-007, SCI-010, SCI-014 to SCI-017, SCI-024, SCI-026 | none |

Each area also loses its "Not built yet" entry for 015. Pantry's says 015 changes nothing there, which stays true. Until each is
built, they point at this folder.

## Project Structure

```text
specs/data/iba/ingredient-map.json     the liquors, and each spirit's
scripts/convert-iba-catalog.py         writes them
scripts/verify-references.py           checks them
scripts/verify-screenshot-scenarios.py version 6
specs/contracts/fixtures/              version 11 everywhere; liquors.json, v10-document.json,
                                       recipe-filter-cases.json, filter-sheet-cases.json (new)
specs/contracts/screenshots/           scenarios.json
ios/HomeBar/Sources/Catalog/           RecipeFilter, CatalogFeature+FilterSheet, FilterSheetView,
                                       FilterSheetLayout, RecipeListHeader (new); CatalogClient,
                                       CatalogFeature, CatalogFeature+Filter, CatalogListView, FavoriteViews
ios/HomeBar/Sources/Ingredients/       Ingredient; the count line, shared
ios/HomeBarScreenshots/                the scenario reader and loader
android/.../catalog/                   RecipeFilter, FilterSheet, FilterSheetLayout, FilterSheetUi (new); CatalogRepository,
                                       CatalogPresenter, CatalogScreen, CatalogUi, CatalogStateUi
android/.../ui/                        SearchField, NarrowingLine, moved from IngredientsUi
android/app/src/debug/.../scenario/    the scenario reader and loader
docs/screenshots/                      recipe-list images, once at the end
```

`CatalogFeature.swift`, `CatalogUi.kt` and `IngredientsUi.kt` are long already, so new code goes in the new files.

## Order of Work

| Pull request | What a person sees |
|---|---|
| 1. Spec (#150) | Nothing. It replaces #95 |
| 2. Liquors in the catalog (#151) | Nothing changes |
| 3. The Filter button and its sheet (#152) | Favorites, liquors and ingredients |
| 4. Search by name (#153), and every screenshot | The search field. Closes #62 |

They are a stack on #305 that merges together, and each covers both platforms. Pull request 3 has the count line, "No
matches" and `search` in the filter rule, so pull request 4 only adds the field and its state.

## Complexity Tracking

No violations.
