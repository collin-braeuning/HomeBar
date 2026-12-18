# Tasks: Recipe Catalog Browsing

**Input**: Design documents from `/specs/001-recipe-catalog-browsing/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable, and
merge gate 1 blocks any change whose state transitions lack a passing test. Test tasks below
are not optional.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: US1 / US2 / US3, mapping to the user stories in spec.md

**Parallelism note**: iOS and Android tasks touch disjoint trees and separate toolchains, so
same-numbered pairs are almost always parallelizable. The binding constraint is usually one
person, not the dependency graph.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Get the catalog data and its parity check in place before any code reads it.

- [X] T001 Author ~24 classic cocktails as `ios/HomeBar/Resources/recipes.json`, conforming to `specs/contracts/recipes.schema.json`. Include at least one null-measure ingredient (a garnish) and at least one recipe with an empty `steps` array, so the shipped data exercises the shapes `contracts/fixtures/valid-minimal.json` pins. All `deletedAt` and `ownerId` values are `null`.
- [X] T002 Copy `ios/HomeBar/Resources/recipes.json` byte-for-byte to `android/app/src/main/assets/recipes.json`.
- [X] T003 Add a `verify-catalog` target to `/Makefile` that diffs the two copies and exits non-zero on any difference, naming both paths. Add it as a prerequisite of the existing `test` target.
- [X] T004 Prove T003 actually fails: modify one copy, run `make verify-catalog`, confirm non-zero exit, restore. A parity check nobody has seen fail is not known to work.
- [X] T005 [P] Validate `ios/HomeBar/Resources/recipes.json` against `specs/contracts/recipes.schema.json` and record the resulting recipe count (**recorded: 24**) — that count becomes the expected value asserted in T013 (iOS) and T019 (Android).
- [X] T006 Create `docs/screenshots/` with a `.gitkeep`, per merge gate 6 in constitution v2.0.0.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Domain types and the decode path. Every user story reads through this.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete on its platform.

### iOS

- [X] T007 [P] Define `Recipe`, `IngredientEntry`, and `SkipRecord` in `ios/HomeBar/Sources/Catalog/Recipe.swift` per `data-model.md`. `Recipe` is `Equatable` and `Identifiable`; `measure` is optional.
- [X] T008 [P] Define `CatalogLoadResult` (valid recipes plus skip records) in `ios/HomeBar/Sources/Catalog/CatalogLoadResult.swift`. Decoding returns skips as data rather than logging from inside the decoder — this is what makes FR-020 assertable (research R2).
- [X] T009 [P] Create `DiagnosticsClient` as a `@Dependency` in `ios/HomeBar/Sources/Catalog/DiagnosticsClient.swift`, backed by `Logger` (OSLog) in production, substitutable in tests.
- [X] T010 Create `CatalogClient` as a `@Dependency` in `ios/HomeBar/Sources/Catalog/CatalogClient.swift`: reads the bundled JSON, refuses an unknown `schemaVersion` outright (FR-017), skips entries failing validation while loading the rest (FR-019), and returns a `CatalogLoadResult`.
- [X] T011 Add a fixture-loading test helper in `ios/HomeBarTests/FixtureLoader.swift` that resolves `specs/contracts/fixtures/` from `#filePath`. Reading the canonical fixtures directly means no third copy to drift.
- [X] T012 Write decode tests in `ios/HomeBarTests/CatalogClientTests.swift` covering every row of `contracts/expectations.md`: `valid-minimal` (2 loaded, 0 skips), `empty-catalog` (0 loaded, empty state not error), `one-malformed-entry` (2 loaded, 1 skip asserting `index == 1` and `field == "ingredients"`), `unknown-schema-version` (error), `not-json` (error).
- [X] T013 Add a test in `ios/HomeBarTests/CatalogClientTests.swift` that decodes the shipped `recipes.json` and asserts the exact recipe count from T005. This is what converts FR-019's partial loading from silent data loss into a build failure.

### Android

- [X] T014 [P] Define `Recipe`, `IngredientEntry`, and `SkipRecord` in `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` per `data-model.md`.
- [X] T015 [P] Define `CatalogLoadResult` in `android/app/src/main/kotlin/com/homebar/catalog/CatalogLoadResult.kt`, mirroring T008's shape without mirroring iOS idiom.
- [X] T016 [P] Create `Diagnostics` in `android/app/src/main/kotlin/com/homebar/catalog/Diagnostics.kt`, backed by `android.util.Log` in production, constructor-injected so tests substitute it.
- [X] T017 Create `CatalogRepository` in `android/app/src/main/kotlin/com/homebar/catalog/CatalogRepository.kt`, reading from assets with the same version-refusal and skip semantics as T010. Constructor injection only — `TODO(ANDROID_DI_MECHANISM)` stays open deliberately (research R1).
- [X] T018 Add a fixture-loading test helper in `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt` resolving `../specs/contracts/fixtures/` relative to the module directory.
- [X] T019 Write decode tests in `android/app/src/test/kotlin/com/homebar/catalog/CatalogRepositoryTest.kt` covering every row of `contracts/expectations.md`, with assertions identical in meaning to T012. Include the shipped-catalog count assertion from T005.

**Checkpoint**: T012, T013 and T019 pass. Both platforms decode the same fixtures to the same outcomes — parity is now demonstrated, not claimed.

---

## Phase 3: User Story 1 — Browse the catalog (Priority: P1) 🎯 MVP

**Goal**: Open the app offline and scroll the full catalog as cards.

**Independent test**: Install with no network, open, scroll first to last. Every card shows a
name, descriptor, and principal ingredients.

### iOS

- [X] T020 [US1] Create `CatalogFeature` reducer in `ios/HomeBar/Sources/Catalog/CatalogFeature.swift` with state covering loading, loaded, empty, and error, and an `onAppear` action that calls `CatalogClient` and reports skips through `DiagnosticsClient`.
- [X] T021 [P] [US1] Write reducer tests in `ios/HomeBarTests/CatalogFeatureTests.swift` using `TestStore`: successful load populates recipes; empty catalog reaches the empty state; unreadable catalog reaches the error state; a malformed entry reaches neither and reports exactly one skip.
- [X] T022 [US1] Build `CatalogListView` in `ios/HomeBar/Sources/Catalog/CatalogListView.swift` rendering cards with name, descriptor, and principal ingredients. A null measure renders as a bare ingredient name — never an empty row, dash, or the string "null".
- [X] T023 [P] [US1] Add distinct empty and error views in `ios/HomeBar/Sources/Catalog/CatalogStateViews.swift`. They must differ in wording and in what assistive technology announces (FR-006, FR-007).
- [X] T024 [US1] Replace the root scene in `ios/HomeBar/Sources/App/HomeBarApp.swift` with `CatalogFeature`.
- [X] T025 [P] [US1] Verify dynamic type in `ios/HomeBar/Sources/Catalog/CatalogListView.swift`: all card content wraps rather than truncates at the largest accessibility text size (FR-014).

### Android

- [X] T026 [US1] Create `CatalogScreen` (screen + state) in `android/app/src/main/kotlin/com/homebar/catalog/CatalogScreen.kt` as a `ParcelableScreen`, with loading, loaded, empty, and error states.
- [X] T027 [US1] Create `CatalogPresenter` in `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt`, taking `CatalogRepository` and `Diagnostics` as constructor parameters. Compute state declaratively — do not reproduce TCA's action round-trip (Principle III).
- [X] T028 [P] [US1] Write presenter tests in `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt` using `presenterTestOf` + Turbine, asserting the same four outcomes as T021.
- [X] T029 [US1] Build the card list in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt` with the same null-measure rule as T022.
- [X] T030 [P] [US1] Add distinct empty and error composables in `android/app/src/main/kotlin/com/homebar/catalog/CatalogStateUi.kt`.
- [X] T031 [US1] Register `CatalogScreen` in the Circuit builder in `android/app/src/main/kotlin/com/homebar/MainActivity.kt` and make it the initial screen.
- [X] T032 [P] [US1] Verify font scaling in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`: all card content wraps rather than truncates at maximum display and font size.

**Checkpoint**: US1 is independently shippable. Catalog browsing works offline on both platforms with empty and error states reachable.

---

## Phase 4: User Story 2 — Read a full recipe (Priority: P2)

**Goal**: Select a drink and read every ingredient with its measure, and the ordered steps.

**Independent test**: From the list, select any entry, confirm full ingredients and ordered
steps, return to the list at the prior scroll position.

### iOS

- [X] T033 [US2] Add `selectedRecipeID` to `CatalogFeature.State` and select/deselect actions in `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`. Enforce the invariant from `data-model.md`: selection is `nil` or refers to a recipe that actually loaded.
- [X] T034 [P] [US2] Extend `ios/HomeBarTests/CatalogFeatureTests.swift`: selecting sets the id, selecting another replaces it, clearing resets to `nil`, and a skipped recipe can never become the selection.
- [X] T035 [US2] Build `RecipeDetailView` in `ios/HomeBar/Sources/Catalog/RecipeDetailView.swift`. An empty `steps` array renders without an empty section header.
- [X] T036 [US2] Wire compact-width navigation in `ios/HomeBar/Sources/Catalog/CatalogListView.swift` so selection pushes detail and returning restores the list's scroll position (FR-009).
- [X] T037 [P] [US2] Verify VoiceOver on `ios/HomeBar/Sources/Catalog/RecipeDetailView.swift` announces the drink name, each ingredient with its measure, and each step in order, with nothing unlabelled.

### Android

- [X] T038 [US2] Add `selectedRecipeId` to `CatalogScreen.State` and selection events in `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt`, enforcing the same invariant as T033.
- [X] T039 [P] [US2] Extend `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt` with the same four selection assertions as T034.
- [X] T040 [US2] Build the recipe detail composable in `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailUi.kt`, with the same empty-steps rule as T035.
- [X] T041 [US2] Wire compact-width navigation through Circuit's `Navigator` in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`, restoring list scroll position on back.
- [X] T042 [P] [US2] Verify TalkBack on `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailUi.kt` announces name, ingredients with measures, and ordered steps.

**Checkpoint**: US2 shippable. Full browse-and-read works on phones on both platforms.

---

## Phase 5: User Story 3 — Two panes without losing the list (Priority: P3)

**Goal**: On wide displays, list and detail side by side, with posture handled correctly.

**Independent test**: On a wide display, select an entry and confirm the list stays visible;
select a second and confirm the pane swaps while the list keeps its position.

### iOS

- [ ] T043 [US3] Build `CatalogArrangementView` in `ios/HomeBar/Sources/Catalog/CatalogArrangementView.swift` using `ArrangementView` for list-detail. No `#available` branching — the deployment target is already iOS 27.1 (Principle III).
- [ ] T044 [US3] Handle posture via `onHingeChange(isEnabled:_:)` and its `DeviceHingeContext` in `ios/HomeBar/Sources/Catalog/CatalogArrangementView.swift`.
- [ ] T045 [US3] Keep content clear of hinge divisions and hardware occlusions in `ios/HomeBar/Sources/Catalog/CatalogArrangementView.swift` using `GeometryProxy.reservedRegions(kind:options:layoutDirectionBehavior:)` (FR-010).
- [ ] T046 [US3] Add the "choose a drink" placeholder to `ios/HomeBar/Sources/Catalog/CatalogStateViews.swift`, shown when two panes are visible and nothing is selected — never blank, never an arbitrary recipe (FR-012).
- [ ] T047 [P] [US3] Test in `ios/HomeBarTests/CatalogFeatureTests.swift` that selection survives a width change (FR-011). Layout is not asserted here — only that the state layer preserves selection.

### Android

**⚠️ T053 runs first.** It adds the dependencies T048-T052 import. Left in listed order,
those tasks reference `material3-adaptive` and `androidx.window` before either exists.

- [ ] T048 [US3] Build the list-detail layout in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt` using `ListDetailPaneScaffold` from `material3-adaptive` 1.3.0.
- [ ] T049 [US3] Drive pane visibility in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt` from `WindowSizeClass`, never from device identity or hardcoded dimensions (Principle III).
- [ ] T050 [US3] Consult `FoldingFeature` from `androidx.window` 1.5.1 in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt` for posture and hinge bounds, keeping content clear of the hinge (FR-010).
- [ ] T051 [US3] Add the same "choose a drink" placeholder as T046 to `android/app/src/main/kotlin/com/homebar/catalog/CatalogStateUi.kt`.
- [ ] T052 [P] [US3] Test in `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt` that selection survives a configuration change.
- [ ] T053 Add the `material3-adaptive` and `androidx.window` entries to `android/gradle/libs.versions.toml` and `android/app/build.gradle.kts`.

**Checkpoint**: All three stories complete. Adaptive layout works at both postures on both platforms.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T054 Remove the `Welcome` slice from both platforms (`ios/HomeBar/Sources/Welcome/`, `ios/HomeBarTests/WelcomeFeatureTests.swift`, `android/app/src/main/kotlin/com/homebar/welcome/`, `android/app/src/test/kotlin/com/homebar/welcome/`). It was scaffolding; the catalog slice replaces it as the reference slice under Principle VI.

  *Completed 2026-12-17, during feature 002.* iOS was done when 001 shipped; Android was
  not, so the constitution's single reference slice had a dead second candidate on one
  platform for the whole of 001. Removing it also took `GreetingProvider`, two strings,
  and the `greetings` parameter that `HomeBarGraph` had been threading through.
- [ ] T055 [P] Capture four screenshots into `docs/screenshots/`: iOS compact, iOS expanded (iPhone Duo unfolded), Android compact, Android expanded. Required by merge gate 6.
- [ ] T056 [P] Add the screenshots to `/README.md` with a short note on what each demonstrates, and update the Status table to reflect the catalog slice.
- [ ] T057 Walk `specs/001-recipe-catalog-browsing/quickstart.md` end to end on both platforms. Every one of its seven sections must pass.
- [ ] T058 Update `.specify/memory/constitution.md` Principle VI to name the catalog slice as the reference slice, replacing the walking skeleton. This is a governance edit requiring explicit instruction under the Agent conduct rule — confirm before making it.
- [ ] T059 Run `make test` and `make verify-catalog` from a clean checkout to confirm nothing depends on local state.

---

## Dependencies

```text
Phase 1 (Setup) ──> Phase 2 (Foundational) ──> Phase 3 (US1) ──> Phase 4 (US2) ──> Phase 5 (US3) ──> Phase 6
                                                     │
                                                     └── MVP boundary
```

- **Phase 2 blocks everything.** No story can start before its platform's decode path exists.
- **US2 depends on US1** — selection has no meaning without a list.
- **US3 depends on US2** — a detail pane needs detail content to display.
- These stories are *not* independent of each other. That is a direct consequence of pulling
  list-detail forward into this slice (see Complexity Tracking in plan.md).

## Parallel Execution Opportunities

- **Across platforms**: T007–T013 (iOS) run entirely parallel to T014–T019 (Android). The same
  holds for every story phase. Roughly half of all tasks are cross-platform pairs.
- **Within Phase 2**: T007, T008, T009 are parallel; T014, T015, T016 are parallel.
- **Within US1**: T021 and T023 are parallel to each other; T028 and T030 likewise.
- **Phase 6**: T055 and T056 are parallel.

## Implementation Strategy

**MVP = Phase 1 + Phase 2 + Phase 3 (US1).** That delivers an offline catalog that browses on
both platforms, with empty and error states, and is genuinely shippable. Stop there and the
slice still demonstrates contract parity, unidirectional state flow, and tested state layers.

**Then US2**, which makes the catalog useful rather than merely visible.

**Then US3**, which is where the foldable work lands — the portfolio's headline differentiator,
and the reason list-detail was pulled into this slice at all.

If the milestone runs short, cut US3 rather than lowering the standard on US1 and US2
(Principle VII). Cutting US3 costs the differentiator, so cut scope elsewhere first.
