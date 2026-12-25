# Implementation Plan: Recipe List Filters — Spirit, Ingredients and Search

**Branch**: `015-recipe-list-filters` (spec and plan, into `main`) | **Date**: 2026-12-25 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/015-recipe-list-filters/spec.md`

## Summary

The recipe list gains a spirit filter, an ingredient filter and a text search beside 008's
favorites filter, on both platforms.

- **Catalog**: spirit ingredients gain a `family` ("Whiskey", "Rum"...) in a catalog format bump,
  so the spirit choices come from the data (`contracts/catalog-family.md`, research R2, R3). A build
  check keeps every shipped spirit classified.
- **One pure filter per platform** (`RecipeFilter.swift`, `RecipeFilter.kt`) implementing
  `contracts/recipe-filtering.md`: 002's normalisation reused, any-of families, all-of ingredients,
  conjunction across kinds, order kept, emptiness. A shared fixture of 25 cases proves the two agree,
  with a coverage gate.
- **State**: criteria and the ingredient picker are screen state in `CatalogFeature` (iOS) and
  `CatalogPresenter` (Android), beside 008's `favoritesOnly`. Match and next-bottle suggestions stay
  computed over the whole catalog; the filter narrows 004's groups exactly where the favorites filter
  does today (research R1, R6).
- **Controls**: iOS gets `.searchable`, a Spirit menu and an Ingredients sheet in the toolbar; Android
  gets 002's header layout (search field, chip rows, count, clear) and a bottom sheet (research R5).
  A narrowing line with Clear filters, and a "No matches" state, on both.
- **Screenshots**: five new scenarios through a new `recipeFilters` scenario key
  (`contracts/scenarios-v4.md`); every recipe-list image re-rendered.

What doesn't change: the match engine, 004's grouping and order, next-bottle rules, the preferences
store, the favorites filter's semantics and copy, recipe detail, the ingredient list.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency, warnings as errors); Kotlin with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture 1.27.0, SwiftUI (`.searchable`, `Menu`,
`.sheet`). Android — Circuit (`rememberRetained`, `presenterTestOf`), Jetpack Compose Material 3 from
the 2026.12.00 BOM (`FilterChip`, `ModalBottomSheet`, `OutlinedTextField`, `Checkbox`),
`androidx.window` (already used for `FoldingFeature`). **No new library.**

**Storage**: None new. The bundled catalog gains an optional ingredient field. Filters are never
saved.

**Testing**: iOS — Swift Testing + TCA `TestStore` (`make ios-test`, `make ios-test-turkish`, Mac).
Android — JUnit4, Circuit `test {}` with Turbine, Robolectric where existing UI tests use it
(`make android-test`, or `gradlew.bat :app:testDebugUnitTest` from `android/` on the PC). Shared
fixtures: `specs/contracts/fixtures/recipe-filter-cases.json` (new), `family-fields.json` (new), the
catalog fixtures. Python gates in `scripts/`. Lint: `make lint` (SwiftLint default limits, ktlint).

**Target Platform**: iOS 27.1+; Android (existing minSdk)

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: SC-005: a filter change re-derives the list in one pass over at most 90
recipes, using a per-recipe index built once per loaded catalog (research R6). 004 SC-002's 16 ms
re-match budget is untouched: on Android the match is `remember`ed on the owned set and isn't
recomputed by a filter change; on iOS `match` is already recomputed per read, and filtering adds set
lookups to that read.

**Constraints**: No hard-coded family names in either app (SC-003). One normaliser per platform. No
new persisted shape. Copy verbatim from `contracts/copy.md`.

**Scale/Scope**: 24 recipes, 76 ingredients (19 spirits, 47 used), 7 offered families today; 90
recipes, 114 ingredients after #50. About 6 new source files and 4 new test files across both
platforms, 2 new fixtures, 1 new script, 5 changed scripts, 5 new screenshot scenarios.

## Constitution Check

*GATE: checked before Phase 0 and re-checked after Phase 1 design. Checked against constitution
4.0.1.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec with five clarify runs, plan, research, data model, four contracts, quickstart, tasks and decisions under `specs/015-recipe-list-filters/`. Notes on 001 (out-of-scope search), 008 (FR-016/FR-018 extended; Android chip location) and 005 (scenarios version) are a deliberate spec task (T042), not a side effect. | Pass |
| **II. Unidirectional state flow** | Criteria, picker open/closed and picker query are state, changed only by typed actions/events; choices, listed recipes, count and emptiness are derived; the sheet's presentation is bound to state. Two pieces of presentation are not app state: the iOS Spirit `Menu`'s open flag (system-owned, as the ingredient list's category menu) and the search fields' focus. Android families are inline chips precisely so no menu flag lives in a view (research R5). | Pass |
| **III. Platform-native with contract parity** | Shared meaning in `contracts/recipe-filtering.md` + fixture, `catalog-family.md` + fixtures, `copy.md` (gated by `verify-copy`). Native chrome on each: `.searchable`/`Menu`/`.sheet`/SF Symbols vs `OutlinedTextField`/`FilterChip`/`ModalBottomSheet`/Material icons. Adaptive: controls in the list column; no branch on device; the picker's rows keep off a separating fold using each platform's own fold API (`reservedRegions`, `FoldingFeature`) (research R7). | Pass |
| **IV. Offline-first, sync-ready** | Catalog stays bundled and read-only; the new field is catalog data. No user data written; filters are never persisted, so no record shape or migration. | Pass |
| **V. Tested at the state layer** | Every new transition has a TestStore / `presenterTestOf` test on both platforms (T023, T024, T028, T029, T035, T036); the pure filter passes the shared fixture on both, in two locales (T017, T018), gated by `verify-recipe-filter-coverage`; new decoder rows covered by `verify-expectations`. No new dependency (the filter is pure; the reducer and presenter already inject catalog, pantry and preferences). | Pass |
| **VI. Reference slice** | No new slice: the filter extends the catalog slice the way 008's favorites did, following the ingredient list's filter pattern (`FilterCriteria` + pure `apply` + criteria in state). `docs/reference-slice.md` unchanged. | Pass |
| **VII. Ship narrow and finished** | Each part PR is complete on both platforms with tests, empty state ("No matches"), accessibility (copy, states, announcements) and screenshots at both sizes. US3 (search) can be cut without touching US1/US2. Error states: the feature adds no failure path (it reads only the loaded catalog; the catalog's own failure states hide the controls). | Pass |
| **Contract changes** — bump `schemaVersion`, both decoders and fixtures in one milestone | Catalog format N → N+1 with both decoders and every catalog fixture in one change (T004–T008). `scenarios.json` 3 → 4 (or next) with both readers and the gate in one change (T038). `recipe-filter-cases.json` is a new fixture, versioned by its contract's `filterContractVersion` 1. No persisted shape changes. | Pass |
| **Matching semantics** | Untouched: filters never feed the engine (FR-011). | Pass |
| Gate 1 transitions tested | See V. | Pass |
| Gate 2 match fixtures | Unchanged, still run. | Pass |
| Gate 3 both platforms | Every part is both platforms. | Pass |
| Gate 4 spec reflects behaviour | T043. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | Five new scenarios; every recipe-list scenario re-rendered on both platforms (T039, T040). | Pass (needs Mac and PC) |

No violations; Complexity Tracking is empty. One departure from the usual convention rather than
from a rule, recorded as ★ A4: inside the ingredient filter the rule is "all of", not the "any of"
usual for one kind of filter.

## Project Structure

### Documentation (this feature)

```text
specs/015-recipe-list-filters/
├── spec.md
├── plan.md                       # this file
├── research.md                   # R1–R10
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── catalog-family.md         # the ingredient `family` field, format N+1
│   ├── recipe-filtering.md       # rules and the shared fixture
│   ├── copy.md
│   └── scenarios-v4.md           # `recipeFilters` scenario key
├── checklists/requirements.md
├── decisions.md
└── tasks.md
```

### Source Code (repository root)

```text
ios/HomeBar/Resources/catalog.json                     # family on 19 spirits, version N+1
android/app/src/main/assets/catalog.json               # byte-identical copy
specs/contracts/fixtures/*.json                        # version N+1; family-fields.json, v<N>-document.json new
specs/contracts/fixtures/recipe-filter-cases.json      # new
specs/contracts/expectations.md                        # rows for the two new catalog fixtures
specs/contracts/screenshots/scenarios.json             # version bump, 5 new scenarios
specs/005-state-driven-screenshots/contracts/scenarios.md

ios/HomeBar/Sources/
├── Ingredients/Ingredient.swift                       # family: String?
├── Catalog/CatalogClient.swift                        # version N+1, family decoding
├── Catalog/RecipeFilter.swift                         # new: criteria, index, choices, predicate, emptiness
├── Catalog/RecipeFilterCopy.swift                     # new: copy.md strings (extends Copy)
├── Catalog/CatalogFeature.swift                       # recipeFilter, ingredientPicker, filterIndex, actions
├── Catalog/CatalogFeature+Filter.swift                # isListed via RecipeFilter; count, emptiness
├── Catalog/CatalogListView.swift                      # searchable, toolbar, narrowing line, empty state, sheet
├── Catalog/RecipeFilterViews.swift                    # new: SpiritMenu, IngredientsButton, NarrowingLine, NoMatchesView
├── Catalog/IngredientPickerView.swift                 # new: the sheet
└── App/Scenario/Scenario.swift, ScenarioLoader.swift  # recipeFilters
ios/HomeBarTests/
├── CatalogClientTests.swift, CatalogFeatureTests.swift  # family decoding, new fixtures
├── RecipeFilterTests.swift                            # new: every fixture case
├── CatalogFilterTests.swift                           # new: state transitions, groups, selection
├── RecipeFilterAccessibilityTests.swift               # new: labels, states, announcements
├── CatalogFavoritesTests.swift                        # emptiness precedence still holds
└── ScenarioLoaderTests.swift                          # new version, recipeFilters
ios/HomeBar.xcodeproj/project.pbxproj                  # regenerated (make ios-project, Mac)

android/app/src/main/kotlin/com/homebar/
├── ingredients/Ingredient.kt                          # family: String? = null
├── ingredients/IngredientsUi.kt                       # rememberFoldBounds made internal
├── catalog/CatalogRepository.kt                       # version N+1, family decoding
├── catalog/RecipeFilter.kt                            # new: as iOS
├── catalog/CatalogScreen.kt                           # Loaded fields, events
├── catalog/CatalogPresenter.kt                        # retained criteria and picker; narrowing
├── catalog/CatalogUi.kt                               # header replaces FavoritesBar; keep-at-top key
├── catalog/RecipeFilterHeader.kt                      # new: search, chips, narrowing line
├── catalog/IngredientPickerSheet.kt                   # new: the bottom sheet
├── catalog/CatalogStateUi.kt                          # No matches state beside the empty favorites note
└── HomeBarGraph.kt                                    # passes the scenario's filter seed
android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt, ScenarioLoader.kt
android/app/src/main/res/values/strings.xml            # copy.md strings
android/app/src/test/kotlin/com/homebar/
├── catalog/CatalogRepositoryTest.kt                   # family decoding, new fixtures
├── catalog/RecipeFilterTest.kt                        # new: every fixture case, Turkish pass
├── catalog/CatalogPresenterTest.kt                    # transitions, groups, selection
├── ui/AccessibilityGateTest.kt                        # labels, states, live regions
├── ui/CatalogListPositionTest.kt                      # list stays at top on criteria change
└── scenario/ScenarioContractTest.kt, ScenarioLoaderTest.kt

scripts/
├── verify-references.py                               # every shipped spirit has a family; version N+1
├── verify-recipe-filter-coverage.py                   # new
├── verify-expectations.py                             # EXCLUSIONS: recipe-filter-cases.json
├── verify-copy.py                                     # + 015 copy.md
└── verify-screenshot-scenarios.py                     # new version, recipeFilters checks
Makefile                                               # verify-recipe-filter-coverage in test
.github/workflows/tests.yml                            # one step in the catalog job
```

**Structure Decision**: the existing two-codebase layout. The filter lives with the catalog slice
(`Catalog/`, `catalog`) because it filters recipes; it reuses the ingredient slice's normaliser and
category type rather than copying them. New Swift files need `make ios-project` on the Mac (XcodeGen
picks up folders from `project.yml`), committed on its own (008 A28's precedent).

## Delivery in parts

The linked-issue check needs a closing keyword to an issue on every PR, and the repo splits big
items into part issues (#49 → #83, #84, #85). Proposed parts for #62, each one PR into `main`, merged
in order:

| Part | Proposed issue title | Tasks | Ships |
|---|---|---|---|
| 1 | `62 part 1 of 4: spec` | this PR | Spec, plan, contracts, decisions |
| 2 | `62 part 2 of 4: spirit families in the catalog` | T001–T011 | Catalog format N+1, `family` on every spirit, decoders, build check. No visible change |
| 3 | `62 part 3 of 4: filter recipes by spirit and ingredients` | T012–T032, T038–T044 (and T045 if #7 is on `main`) | US1 + US2, the pure filter with the full fixture (search cases included), scenarios except `recipe-list-search` |
| 4 | `62 part 4 of 4: search recipes` | T033–T037, then T038–T040 and T043 for `recipe-list-search` | US3 |

Part 3 carries the pure filter's `query` and the `recipeFilters.query` scenario key so part 4 adds
only the field, its action and one scenario, with no second version bump. Parts 3 and 4 can be one PR
if Collin prefers (then the part issues are 1 of 3 to 3 of 3).

## Merge order and expected conflicts

Full table in [research R10](./research.md#r10--merge-order-with-in-flight-work). In short: part 2
goes after #84 (PR #87) and before or with #50; whichever of #82 and this feature bumps
`scenarios.json` second takes the next number; #7 builds FR-016's beside-the-list half if it lands
after part 3; #61's path filters must include the new script and fixture.

## Complexity Tracking

None.
