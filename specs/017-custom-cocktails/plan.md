# Implementation Plan: Custom Cocktails

**Branch**: `017-custom-cocktails` (spec and plan, PR into `main`) | **Date**: 2026-12-25 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/017-custom-cocktails/spec.md`

## Summary

People write down their own cocktails, from HomeBar's ingredient list, and see them in the recipe
list beside the catalog's, matched against their bar. Three parts, one per user story, each its
own PR (Collin's "sub issues revolving around user stories"):

- **Part 1 — US1, make a cocktail** (the large one): a new custom-cocktail store per platform
  (SwiftData / Room, schema version 1, one row per cocktail with a canonical JSON body); the editor
  (name, description, lines with a type-to-search ingredient picker, measure kind and amount,
  preparation, optional, a free-text steps box); custom cocktails merged into the list and the
  match engine's input, labelled `Yours`, with a `Yours` filter and a `Source: Your recipe` line;
  store-failure notice; three shared fixtures (body, amount entry, draft validation) and their
  coverage gates; scenarios and screenshots.
- **Part 2 — US2, edit and delete**: Edit on a custom cocktail's recipe screen, the editor opened
  with saved values (as typed), Move up / Move down, discard question, delete with confirmation
  (soft delete).
- **Part 3 — US3, photo**: one photo per cocktail from the system photo picker, downscaled and
  stored beside the store, shown at the top of the recipe screen.

What doesn't change: the bundled catalog and its format, the match engine and its fixture, 008's
units contract and formatter, the pantry and preferences stores, the ingredient list screen.

Part 1 is big enough that it may be built as two PRs if review needs it: **1a** store, body
codec, merge into the list and detail (seeded only by scenarios and tests; with no New cocktail
button nothing user-visible changes, which is the "flag disabled on both" of merge gate 3), and
**1b** the editor and picker. Both must be on `main` before v2 counts authoring as done.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency complete, warnings as errors); Kotlin with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture 1.27.0, SwiftData, SwiftUI, PhotosUI
and ImageIO (system frameworks, Part 3). Android — Circuit, Room 2.8.5 with KSP,
kotlinx.serialization (already a dependency; used for nothing but parsing — encoding is the
canonical writer in `user-recipe-body.md`), Compose Material 3 from the 2026.12.00 BOM
(`ExposedDropdownMenuBox`, `MenuAnchorType.PrimaryEditable`, `SingleChoiceSegmentedButtonRow`),
`activity-compose` 1.13.0 (`PickVisualMedia`, Part 3), `android.graphics.ImageDecoder` (minSdk 31).
**No new library** on either platform.

**Storage**: New store per platform: SwiftData `UserRecipes.store` (`UserRecipesSchemaV1`), Room
`user-recipes.db` (version 1). Photos as files beside it (`UserRecipePhotos/`,
`user-recipe-photos/`). Catalog, pantry and preferences stores untouched.

**Testing**: iOS — Swift Testing + TCA `TestStore` (`make ios-test`, `make ios-test-turkish`, Mac).
Android — JUnit4, Circuit `test {}` with Turbine, Room in-memory, Robolectric as the pantry and
preferences tests use it (`make android-test`, PC). Lint: SwiftLint (default limits) and ktlint
(`make lint`). Shared fixtures: `fixtures/user-recipes/body-cases.json`,
`fixtures/authoring/amount-cases.json`, `fixtures/authoring/draft-cases.json` (new). Python gates
in `scripts/`.

**Target Platform**: iOS 27.1+; Android minSdk 31, target 37

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: 004 SC-002 (re-match under 16 ms) with 100 custom cocktails added (SC-006).
Photo processing off the main thread; the editor stays responsive (no frame over 100 ms while a
48 MP photo is downscaled).

**Constraints**: Offline only; no network anywhere (SC-007). Catalog read-only. Amount parsing in
integers and characters, never a platform number parser. Canonical body encoding so both
platforms write identical bytes.

**Scale/Scope**: Part 1: about 14 new source files and 8 new test files across the two platforms,
3 shared fixtures, 2 new Python gates and 3 extended, 7 new screenshot scenarios, `scenarios.json`
version bump. Part 2: about 4 files changed per platform, 1 scenario. Part 3: about 3 new files
per platform, 1 scenario.

## Constitution Check

*GATE: checked before Phase 0 and re-checked after Phase 1 design. Checked against constitution
v4.0.1.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, seven clarify runs, research, data model, five contracts, quickstart, tasks and a decisions record under `specs/017-custom-cocktails/`. Contract changes to shared files (`diagnostics.md`, `scenarios.md`, fixtures, `verify-*` lists) are tasks, not spec-commit side effects. | Pass |
| **II. Unidirectional state flow** | The draft, validation, picker query, discard and delete questions, store status and `Yours` filter are state; store reads, writes, observation and photo processing are effects owned by the reducer / presenter; navigation after save and delete is state-driven (`@Presents` on iOS, presenter-owned `navigator` calls on Android). | Pass |
| **III. Platform-native, contract parity** | One contract per concern (store, body, amount entry, editor, copy) with fixtures or a coverage gate on both platforms. Native chrome: iOS sheet, `.searchable` picker, toolbar `+`, `PhotosPicker`; Android FAB, full-screen editor, `ExposedDropdownMenuBox`, `PickVisualMedia`. Layout by window size and posture; editor avoids the hinge using `ReservedRegion` / `FoldingFeature`. | Pass |
| **IV. Offline-first, sync-ready** — "user-authored recipes are written locally first" | Exactly that: a local store, used as a cache, with optimistic state. Every record carries UUID, `updatedAt`, `deletedAt`, `ownerId` from its first write; delete is soft; no-op saves don't advance `updatedAt`. "Every schema change MUST ship with a versioned, tested migration": a new store at version 1 with an S12 round-trip; no existing schema changes. The bundled catalog is never written. No network. | Pass |
| **V. Tested at the state layer** | Every new transition tested on both platforms (editor, list merge, filter, delete, photo); store rows S1–S22 at store level; three shared fixtures on both with coverage gates; every new dependency injectable (`UserRecipesClient` with an unimplemented `testValue` and an `inMemory` implementation; repository as a constructor parameter). | Pass |
| **VI. Reference slice** | The store copies the pantry / preferences slice (boundary, value types, owner identity, failure reporting); the editor follows the catalog slice's file layout and test structure. One justified deviation: the store has no in-memory fallback on open failure (research R10). `docs/reference-slice.md` gains a line naming the user-recipes store as the third store instance and noting the deviation (task). | Pass, deviation documented |
| **VII. Ship narrow and finished** — v2 "recipe authoring and recipe sharing by link or file" | This is the authoring half; sharing is a separate spec within v2. Each part is finished on both platforms with tests, empty states (`Yours` empty, picker empty), error states (save, store, photo, validation), accessibility and screenshots at both sizes. Account tie is v3 and stays out. | Pass |
| **Milestone absorption** — "Milestones … MUST NOT absorb scope from each other" | Account tie and sync (v3) are excluded; owner reference is the local owner (D1). | Pass |
| **Matching semantics** | Unchanged: custom cocktails are recipes to the engine; tiers count required lines exactly as 004 / 008. | Pass |
| **Contract changes** — bump `schemaVersion`, both platforms, migration for persisted shapes | Catalog untouched. `scenarios.json` `schemaVersion` bump (new keys and screen), both readers and its gate in one task. New fixtures start at version 1. `diagnostics.md` gains a channel without a bump (008 A31 precedent). Persisted shape: the new store at version 1. | Pass |
| **Prohibited** — network in v2 paths, device-identity layout, shared abstraction | None used. | Pass |
| Gate 1 transitions tested | See V. | Pass |
| Gate 2 match fixtures | Unchanged fixture still passes; no engine change. | Pass |
| Gate 3 both platforms | Each part lands on both; Part 1a (if split) has no entry point, so it is effectively disabled on both. | Pass |
| Gate 4 spec reflects behaviour | Quickstart; spec amended in the same PR if building finds a gap. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | New scenarios for list, detail and editor on both platforms at both sizes (research R13). | Pass (needs Mac and PC) |

No unjustified violations. Complexity Tracking records the one deviation.

## Project Structure

### Documentation (this feature)

```text
specs/017-custom-cocktails/
├── spec.md
├── plan.md                         # this file
├── research.md                     # R1–R15
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── user-recipes-store.md       # store behaviour, rows S1–S22
│   ├── user-recipe-body.md         # bodyVersion 1, canonical encoding
│   ├── amount-entry.md             # parsing and oz storage
│   ├── editor.md                   # fields, validation, picker, leaving, a11y, layout
│   └── copy.md
├── checklists/requirements.md
├── decisions.md
└── tasks.md

specs/contracts/diagnostics.md                              # new channel (T009)
specs/contracts/fixtures/user-recipes/body-cases.json       # new (T004)
specs/contracts/fixtures/authoring/amount-cases.json        # new (T005)
specs/contracts/fixtures/authoring/draft-cases.json         # new (T006)
specs/contracts/screenshots/scenarios.json                  # version bump, new scenarios (T038)
specs/005-state-driven-screenshots/contracts/scenarios.md   # new keys and screen (T038)
docs/reference-slice.md                                     # third store, deviation (T068)
```

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── Catalog/Recipe.swift                          # isUserAuthored
├── Catalog/CatalogFeature.swift                  # userRecipes, userStore, yoursOnly, @Presents editor, merged list
├── Catalog/CatalogFeature+UserRecipes.swift      # new: observe store, filter, editor routing, delete
├── Catalog/CatalogListView.swift                 # New cocktail toolbar button, Yours filter, store notice, sheet
├── Catalog/RecipeCardView.swift                  # Yours label
├── Catalog/RecipeDetailView.swift                # Yours label, source line, Edit (Part 2), photo (Part 3)
├── Catalog/CatalogStateViews.swift               # Yours empty note
├── Catalog/DiagnosticsClient.swift               # recordUserRecipesFailure
├── UserRecipes/                                  # new
│   ├── UserRecipe.swift                          # value: record fields + decoded body; asRecipe
│   ├── UserRecipeBody.swift                      # body codec (decode + canonical encode)
│   ├── UserRecipeRecord.swift                    # @Model, SchemaV1, migration plan
│   ├── UserRecipesStore.swift                    # @ModelActor store
│   ├── UserRecipesClient.swift                   # boundary, liveValue, testValue, inMemory
│   ├── UserRecipePhotos.swift                    # Part 3: downscale, file paths, sweep
│   └── ListedRecipes.swift                       # merge, display ingredients, next-bottle filter
├── Editor/                                       # new
│   ├── RecipeDraft.swift                         # draft, from(record), normalised equality
│   ├── AmountEntry.swift                         # parse / formatEntry (amount-entry.md)
│   ├── RecipeDraftValidator.swift                # validate (editor.md)
│   ├── RecipeEditorFeature.swift                 # reducer
│   ├── RecipeEditorView.swift                    # sheet
│   ├── IngredientPickerView.swift                # searchable sheet
│   ├── EditorLineView.swift                      # one line
│   └── EditorCopy.swift                          # copy.md strings
├── App/Scenario/Scenario.swift, ScenarioLoader.swift   # userRecipes, yoursOnly, editor seeds
ios/HomeBarTests/
├── UserRecipeBodyTests.swift                     # new: body fixture
├── AmountEntryTests.swift                        # new: amount fixture + full oz round trip
├── RecipeDraftValidatorTests.swift               # new: draft fixture
├── UserRecipesStoreTests.swift                   # new: S1–S22
├── RecipeEditorFeatureTests.swift                # new: editor transitions
├── CatalogUserRecipesTests.swift                 # new: merge, match, filter, delete, selection
└── ScenarioLoaderTests.swift                     # new keys
ios/HomeBarScreenshots/                           # new scenarios render; test photo resource (Part 3)
ios/HomeBar.xcodeproj/project.pbxproj             # regenerated (make ios-project, Mac)

android/app/src/main/kotlin/com/homebar/
├── catalog/Recipe.kt                             # isUserAuthored
├── catalog/CatalogScreen.kt                      # Loaded: userStore, yoursOnly; events NewCocktail, YoursFilterToggled
├── catalog/CatalogPresenter.kt                   # ListedRecipes, filter, navigation to editor
├── catalog/CatalogUi.kt                          # FAB, Yours filter, store notice, Yours label
├── catalog/CatalogStateUi.kt                     # Yours empty note
├── catalog/RecipeDetailScreen.kt, RecipeDetailPresenter.kt, RecipeDetailUi.kt   # lookup via ListedRecipes; Yours, source, Edit, photo
├── catalog/Diagnostics.kt                        # userRecipesFailed
├── userrecipes/                                  # new
│   ├── UserRecipe.kt                             # value + toRecipe
│   ├── UserRecipeBody.kt                         # codec
│   ├── UserRecipesDatabase.kt                    # Room DB v1, entity, DAO
│   ├── UserRecipesRepository.kt                  # interface + Room-backed implementation
│   ├── InMemoryUserRecipesRepository.kt          # tests and scenarios
│   ├── UserRecipePhotos.kt                       # Part 3
│   └── ListedRecipes.kt                          # merge, display ingredients, next-bottle filter
├── editor/                                       # new
│   ├── RecipeDraft.kt, AmountEntry.kt, RecipeDraftValidator.kt
│   ├── RecipeEditorScreen.kt                     # screen, state, events
│   ├── RecipeEditorPresenter.kt
│   ├── RecipeEditorUi.kt
│   └── IngredientPicker.kt                       # ExposedDropdownMenuBox
├── HomeBarGraph.kt                               # user recipes to presenters; editor screen
└── HomeBarApplication.kt                         # builds the repository once
android/app/src/main/res/values/strings.xml       # copy.md strings
android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt, ScenarioLoader.kt   # new keys
android/app/src/test/kotlin/com/homebar/
├── userrecipes/UserRecipeBodyTest.kt, UserRecipesRepositoryTest.kt, FakeUserRecipesRepository.kt
├── editor/AmountEntryTest.kt, RecipeDraftValidatorTest.kt, RecipeEditorPresenterTest.kt
├── catalog/CatalogUserRecipesTest.kt             # merge, match, filter, delete, selection
└── scenario/ScenarioLoaderTest.kt, ScenarioContractTest.kt

scripts/
├── verify-body-coverage.py                       # new: body fixture cases named in both suites
├── verify-draft-coverage.py                      # new: draft fixture cases named in both suites
├── verify-unit-coverage.py                       # + amount-cases.json
├── verify-expectations.py                        # + user-recipes-store.md rows
├── verify-copy.py                                # + 017 copy.md
├── verify-screenshot-scenarios.py                # new keys, screen, version
└── check-picker-prefixes.py                      # new: SC-001 prefix check over the ingredient list
Makefile                                          # verify-body-coverage, verify-draft-coverage in `test`
docs/screenshots/                                 # new captures, both platforms, both sizes
```

**Structure Decision**: Two new folders per platform (`UserRecipes/` + `Editor/`, `userrecipes/`
+ `editor/`), mirroring 008's `Preferences/` and `Units/`. The list and detail stay in the
catalog slice and take only small changes, keeping files under lint limits (research R15).

## Phase 0 and Phase 1 outputs

- Phase 0: [research.md](./research.md) (R1–R15), no open NEEDS CLARIFICATION.
- Phase 1: [data-model.md](./data-model.md), [contracts/](./contracts/),
  [quickstart.md](./quickstart.md).
- Re-check after design: still passes; the one deviation is below.

## Complexity Tracking

| Deviation | Why needed | Simpler alternative rejected because |
|---|---|---|
| No in-memory fallback when the user-recipes store can't be opened (the pantry and preferences slices have one) | A cocktail typed for minutes that silently disappears at session end is a real, unannounced loss | A fallback would look like it worked and lose the person's work; not offering New cocktail for that session is honest and simpler (research R10) |
| A JSON body column instead of child tables | One merge unit per cocktail for v3; identical bytes on both platforms, so one fixture proves both codecs; reusable by sharing | Child tables need a converter or relations on Room and a different SwiftData shape, and invite per-line merges (research R2) |
