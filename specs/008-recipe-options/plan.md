# Implementation Plan: Recipe Options — Optional Items, Units and Favorites

**Branch**: `48-recipe-options` (stacked on `52-lint-setup`, PR #54) | **Date**: 2026-12-23 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/008-recipe-options/spec.md`

## Summary

Three user stories that share one catalog format change and one new store.

- **Catalog v3** (US1 + US2): recipe lines gain `optional` and replace free-text `measure` with
  a whole-number `amount` and a `unit` of `ml` or `dash`. Both catalog copies, both decoders and
  the 12 v2 fixtures move together; a conversion script proves every line still reads the same
  in ml.
- **Optional items** (US1): `MatchPolicy.garnishesOptional` goes; `isOptional` reads the line's
  flag. The match contract goes to version 2 and its fixture to 15 cases. The rims become
  optional, so only the Margarita and Sidecar can change group.
- **Units** (US2): a pure formatter per platform implementing `contracts/units.md` in integer
  arithmetic, a shared unit fixture, and a three-segment control on recipe detail. The chosen
  unit is one saved setting that applies to every recipe.
- **Favorites** (US3): a heart on recipe detail and on each list row, and a favorites filter on
  the list that narrows 004's groups in state.
- **Saved data** (US2 + US3): a new recipe-preferences store per platform (SwiftData /
  Room), separate from the pantry, at its own schema version 1, holding favorite records and
  one unit preference record per owner, with Principle IV's four fields, behind one injectable boundary.

What doesn't change: the match engine's algorithm apart from where optionality comes from, 004's
groups, order and next-bottle rules, the pantry store and its schema, the shared catalog load
(006), and every screen not named here.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency complete, warnings as errors); Kotlin with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture 1.27.0, SwiftData, SwiftUI. Android
— Circuit (presenters, `presenterTestOf`/`test`), Room (with KSP, as the pantry), Jetpack
Compose with Material 3 from the 2026.12.00 BOM (`SingleChoiceSegmentedButtonRow`) and
`material-icons-core` (`Favorite`, `FavoriteBorder`; add the `implementation` line if the app
module doesn't already use the catalog entry). **No new library** on either platform.

**Storage**: Bundled catalog (read-only JSON, format v3). New local store per platform for
recipe preferences: SwiftData container `RecipePreferences.store` (schema V1); Room database
`recipe-preferences.db` (version 1). The pantry store is untouched.

**Testing**: iOS — Swift Testing + TCA `TestStore` (`make ios-test`, Mac). Android — JUnit4,
Circuit `test {}` with Turbine, Room in-memory, Robolectric where the pantry tests use it
(`make android-test`, PC). Lint: SwiftLint with its default limits and ktlint (#54), both in CI.
Shared fixtures: catalog (`specs/contracts/fixtures/`), match
(`fixtures/match/`), units (`fixtures/units/`, new). Python gates in `scripts/`.

**Target Platform**: iOS 27.1+; Android (existing minSdk)

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: 004 SC-002 still holds (re-match under 16 ms on the 24-recipe catalog).
Filtering adds one set lookup per recipe; formatting is a few integer operations per line.

**Constraints**: In ml nothing a person sees changes (FR-004, SC-001). Integer arithmetic only
for conversion (FR-009). No locale-aware number formatting in measures. The catalog stays
read-only and bundled.

**Scale/Scope**: 24 recipes, 99 lines, 19 optional. About 8 new source files and 5 new test
files across the two platforms; 2 catalog files; 14 catalog fixtures (12 rewritten, 2 new); 1
match fixture rewritten; 1 unit fixture new; 5 Python scripts changed and 2 new; 4 new
screenshot scenarios, with `scenarios.json` moving to version 3.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design: still passes, with the
one dependency below. Checked against constitution v4.0.0.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, five clarify runs, plan, research, data model, four contracts, quickstart and tasks under `specs/008-recipe-options/`; the spec commits precede any code on the branch. 004's spec and contract get "superseded by 008" notes now and their full rewrite in the first US1 commit (T017). | Pass |
| **II. Unidirectional state flow** | Unit choice, favorites and the filter are state; store reads, writes and observation are effects owned by the reducer/presenter; the filter narrows groups in state, not in a view. | Pass |
| **III. Platform-native with contract parity** | One contract per concern (`catalog-format-v3.md`, `units.md`, `recipe-preferences.md`, `copy.md`), each with fixtures or a coverage gate on both platforms. Native controls on each (segmented `Picker` / `SingleChoiceSegmentedButtonRow`, toolbar / `TopAppBar` heart). | Pass |
| **IV. Offline-first, sync-ready** | Catalog stays bundled and read-only. Both new record types carry UUID, `updatedAt`, `deletedAt` and owner from the first write; soft delete for unfavorite; no-op writes don't advance `updatedAt`. "Every schema change MUST ship with a versioned, tested migration": the new store is a new schema at version 1 with a B2 round-trip test; no existing schema changes, so nothing is migrated (research R4). | Pass |
| **V. Tested at the state layer** | Every new transition tested on both platforms (TestStore / Circuit); store rows F1–F7, U1–U6, B1–B8 at store level; unit fixture and match fixture v2 on both. Every new dependency injectable (`RecipePreferencesClient` with an unimplemented `testValue`; repository as a constructor parameter). | Pass |
| **VI. Reference slice** | The preferences store copies the pantry store's slice (boundary, value types, owner identity, fallback); `docs/reference-slice.md` gains a line naming it as the second instance (T053). | Pass |
| **VII. Ship narrow and finished** | Both platforms in one PR; empty (no favorites), failure (store) and accessibility states specified; adaptive layout (two-pane selection) covered. US3 can be cut without touching US1 or US2. | Pass |
| **Matching semantics** — "ready (every ingredient present)" | 004 already reads optional lines as not required (its clarifications). The wording amendment to "every required ingredient" is a separate PR that MUST merge before this feature's code (spec Dependencies, A2). | Pass, with dependency |
| **Contract changes** — bump `schemaVersion`, both decoders and fixtures in one milestone, migration for persisted shapes | Catalog `schemaVersion` 2 → 3, both decoders and all 12 fixtures in the same commits; `matchContractVersion` 1 → 2; new `unitContractVersion` 1. No persisted shape changes (the catalog isn't persisted; the new store is new). `diagnostics.md` gains a channel without a bump, per 006 A8. `scenarios.json` `schemaVersion` 2 → 3, because seeding favorites and the unit adds keys (005's versioning rule), both readers and its gate in the same task (T050). | Pass |
| Gate 1 transitions tested | See V. | Pass |
| Gate 2 match fixtures | Version 2 fixture, both platforms. | Pass |
| Gate 3 both platforms | Yes. | Pass |
| Gate 4 spec reflects behaviour | Quickstart; spec updated if implementation finds a gap (Principle I). | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | Four new scenarios; list and detail re-rendered (research R10). | Pass (needs Mac and PC) |

No violations; Complexity Tracking is empty.

## Project Structure

### Documentation (this feature)

```text
specs/008-recipe-options/
├── spec.md
├── plan.md                         # this file
├── research.md                     # R1–R10
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── catalog-format-v3.md        # supersedes 002's v2
│   ├── units.md                    # conversion, rounding, spoken forms
│   ├── recipe-preferences.md       # store behaviour, rows F/U/B
│   └── copy.md
├── checklists/requirements.md
├── decisions.md
└── tasks.md

specs/004-match-tiers/spec.md, contracts/match-engine.md    # superseded notes now; rewrite in T017
specs/002-ingredient-pantry/contracts/catalog-format-v2.md  # superseded note now
specs/contracts/diagnostics.md                              # new channel (T023)
specs/contracts/fixtures/*.json                             # 12 rewritten, 2 new (T004)
specs/contracts/fixtures/match/match-cases.json             # v2 (T018)
specs/contracts/fixtures/units/unit-cases.json              # new (T011)
specs/contracts/screenshots/scenarios.json                  # v3, 4 new scenarios (T050)
specs/005-state-driven-screenshots/contracts/scenarios.md   # v3 keys (T050)
```

### Source Code (repository root)

```text
ios/HomeBar/Resources/catalog.json                    # v3
ios/HomeBar/Sources/
├── Catalog/Recipe.swift                              # line: amount, unit, optional; LineUnit
├── Catalog/CatalogClient.swift                       # v3 decode and faults
├── Catalog/CatalogLineDecoder.swift                  # new: line decoding moved out of CatalogClient (lint limit)
├── Catalog/CatalogFeature.swift                      # favorites, unit, filter, detail actions
├── Catalog/CatalogListView.swift                     # row heart, filter, empty favorites; line text via formatter
├── Catalog/RecipeDetailView.swift                    # unit picker, heart, formatted lines
├── Match/MatchPolicy.swift                           # isOptional(line) = line.optional
├── Match/MatchEngine.swift                           # no policy parameter
├── Units/MeasureFormatter.swift                      # new: DisplayUnit, MeasureFormatter (units.md)
├── Units/UnitCopy.swift                              # new: copy.md strings
└── Preferences/                                      # new
    ├── RecipePreferencesClient.swift                 # boundary, liveValue, testValue, inMemory
    ├── RecipePreferencesRecord.swift                 # @Model FavoriteRecord, UnitPreferenceRecord, SchemaV1, plan
    └── RecipePreferencesStore.swift                  # @ModelActor store
ios/HomeBarTests/
├── CatalogClientTests.swift                          # v3 fixtures
├── MatchEngineTests.swift                            # v2 fixture
├── MeasureFormatterTests.swift                       # new: unit fixture
├── RecipePreferencesStoreTests.swift                 # new: F/U/B rows
├── CatalogFeatureTests.swift                         # every v3 fixture at the state layer
├── CatalogUnitsTests.swift                           # new: units
├── CatalogFavoritesTests.swift                       # new: favorites, filter, selection
└── MatchAccessibilityTests.swift                     # spoken measures
ios/HomeBar.xcodeproj/project.pbxproj                 # regenerated (make ios-project, Mac)

android/app/src/main/assets/catalog.json              # v3
android/app/src/main/kotlin/com/homebar/
├── catalog/Recipe.kt                                 # line: amount, unit, optional; LineUnit
├── catalog/CatalogRepository.kt                      # v3 decode and faults
├── catalog/CatalogPresenter.kt                       # favorites, filter, unit for the cards
├── catalog/CatalogUi.kt                              # row heart, filter, empty favorites; line text via formatter
├── catalog/RecipeDetailPresenter.kt                  # unit, favorite
├── catalog/RecipeDetailUi.kt                         # segmented control, heart
├── match/MatchPolicy.kt, match/MatchEngine.kt        # as iOS
├── units/MeasureFormatter.kt                         # new: DisplayUnit, MeasureFormatter
├── preferences/                                      # new
│   ├── RecipePreferencesRepository.kt                # interface + Room-backed implementation
│   ├── RecipePreferencesDatabase.kt                  # Room DB v1, entities, DAO
│   ├── InMemoryRecipePreferencesRepository.kt
│   └── FallbackRecipePreferencesRepository.kt
├── HomeBarGraph.kt                                   # passes preferences to presenters
└── HomeBarApplication.kt                             # builds the repository once
android/app/src/main/res/values/strings.xml           # copy.md strings
android/app/src/test/kotlin/com/homebar/
├── catalog/CatalogRepositoryTest.kt                  # v3 fixtures
├── match/MatchEngineTest.kt                          # v2 fixture
├── units/MeasureFormatterTest.kt                     # new
├── preferences/RecipePreferencesRepositoryTest.kt    # new: F/U/B rows
├── preferences/FakeRecipePreferencesRepository.kt    # new
├── catalog/CatalogPresenterTest.kt                   # favorites, filter, selection
└── catalog/RecipeDetailPresenterTest.kt              # unit, favorite

scripts/
├── convert-catalog-v3.py                             # new: one-off conversion + SC-001 check
├── verify-unit-coverage.py                           # new
├── verify-references.py                              # reads v3 lines
├── verify-expectations.py                            # + recipe-preferences.md rows
├── verify-rule-coverage.py                           # + catalog-format-v3.md table
├── verify-copy.py                                    # + 008 copy.md
└── verify-screenshot-scenarios.py                    # scenarios.json v3
Makefile                                              # + verify-unit-coverage in test
```

**Structure Decision**: existing two-codebase layout. New concerns get their own folders
(`Units/`, `Preferences/` on iOS; `units`, `preferences` packages on Android), mirroring
`Pantry/` and `pantry`. New Swift files mean the committed `project.pbxproj` must be regenerated
with `make ios-project` on the Mac (XcodeGen picks folders up from `project.yml`). 006 avoided
new files for this reason; here the store alone is three types that don't belong in the catalog
files, so the cost is accepted as one [Mac] task (A28).

## Merge order and expected conflicts

Full table in [research R9](./research.md#r9--merge-order-with-in-flight-work). In short: the
constitution amendment merges first; this branch merges `main` in (never rebases) once #54 merges; the row
heart lands on whichever row or card (#18) is on `main` when US3 is built.

## Complexity Tracking

None.
