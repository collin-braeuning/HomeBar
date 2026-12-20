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

**Goal**: On wide displays, list and recipe side by side, with the boundary on the hinge; on
narrow displays one at a time; selection kept across every change of window, posture and
destination.

**Independent test**: On a wide display, select an entry and confirm the list stays visible;
select a second and confirm the pane swaps while the list keeps its position; fold and confirm the
selected recipe fills the single pane.

**Refreshed 2026-12-20** for branch `001-us3-two-pane` (issue #7). Paths are from `main` at
`d5ad82c`. Design: plan.md "User Story 3", research R3 and R6–R9, spec Clarifications session
2026-12-20, 002 `contracts/layout.md` *Two panes*. Machine tags: **[cloud]** is a code edit that
needs no toolchain, **[Mac]** needs Xcode or the iOS simulator, **[PC]** needs the Android SDK or an
emulator. Writing code for either platform is [cloud]; building, testing and screenshots are not.

**Commit order (merge gate 7).** The spec, contracts, plan and decisions for US3 are already
committed on this branch. T061 is the one remaining specification commit and goes first, alone.
After it, commit only platform code, scripts, docs and `tasks.md`. `decisions.md`, `spec.md`,
`plan.md`, `research.md`, `data-model.md`, `quickstart.md` and anything under a `contracts/`
directory count as specification content to `scripts/verify-commit-order.py`: editing one after the
first code commit fails the gate unless that commit carries `Gate-7: spec-correction` and a
`Reason:` line. If the code shows the spec is wrong, stop and ask (Agent conduct).

### First

- [ ] T061 [cloud] In `specs/002-ingredient-pantry/contracts/copy.md`, delete the single line `<!-- verify-copy: not-yet-met -->` directly above `## The recipe pane before a choice (001, User Story 3)`, and replace that section's "Why this section is marked not-yet-met" paragraph with one sentence saying the strings are gated. Leave the marker above "Known parity defect" alone (issue #8). Commit alone, before any platform code. `make verify-copy` fails from here until T046 and T051 land; do not push in between.

### Android

**⚠️ T053 runs first.** It adds the dependencies T048–T050 import.

- [ ] T053 [cloud] Add material3-adaptive to `android/gradle/libs.versions.toml`: under `[libraries]`, after the `compose-material3-adaptive-navigation-suite` line, add `compose-material3-adaptive = { module = "androidx.compose.material3.adaptive:adaptive" }` and `compose-material3-adaptive-layout = { module = "androidx.compose.material3.adaptive:adaptive-layout" }`. In `android/app/build.gradle.kts`, after `implementation(libs.compose.material3.adaptive.navigation.suite)`, add `implementation(libs.compose.material3.adaptive)` and `implementation(libs.compose.material3.adaptive.layout)`. Leave `window = "1.5.0"` as it is (research R3). **[PC] check**: if Gradle reports no version for these modules, the Compose BOM does not manage them; then add `material3Adaptive = "1.3.0"` under `[versions]` directly after `composeBom` and `version.ref = "material3Adaptive"` on both entries. Keep the new lines where stated: PR #17 edits the lines around `window` and the top of `[libraries]`.
- [ ] T062 [cloud] Create `android/app/src/main/kotlin/com/homebar/catalog/CatalogPaneSplit.kt`: `internal data class PaneSplit(val listWidth: Int, val gutter: Int, val detailWidth: Int)` and `internal fun catalogPaneSplit(contentWidth: Int, foldMinX: Int, foldMaxX: Int): PaneSplit?` returning `null` when `foldMaxX <= foldMinX || foldMaxX <= 0 || foldMinX >= contentWidth`, else clamping to `[0, contentWidth]` and returning `listWidth = minX`, `gutter = maxX - minX`, `detailWidth = contentWidth - maxX` (002 `contracts/layout.md`, *Two panes*). Add `@Composable internal fun rememberCatalogHinge(): Rect?` returning the bounds of the first `currentWindowAdaptiveInfo().windowPosture.hingeList` entry with `isOccluding && isVertical`, or null. Do not edit `IngredientsUi.kt` (PRs #17 and #18 edit it).
- [ ] T063 [P] [cloud] Create `android/app/src/test/kotlin/com/homebar/catalog/CatalogPaneSplitTest.kt`: load `fold-cases.json` with the existing `FixtureLoader`, and for every case assert `catalogPaneSplit(contentWidth, fold.minX, fold.maxX)` equals `(leftWidth, gutter, rightWidth)` from `expected`, ignoring `leftColumns`/`rightColumns`, and equals `null` where `expected` is null; assert `listWidth + gutter + detailWidth == contentWidth` for every non-null case.
- [ ] T064 [cloud] In `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt` (research R6): remove the `navigator: Navigator` constructor parameter and both `navigator.goTo(RecipeDetailScreen(...))` calls; make `selectedId` `rememberSaveable { mutableStateOf<String?>(null) }`; `Select` sets `selectedId` when the id is loaded and differs from the current one, otherwise does nothing; `Deselect` sets null; the `startRecipeId` `LaunchedEffect` sets `selectedId = startRecipeId` when loaded and pushes nothing. Keep `selectedRecipeId = selectedId?.takeIf { it in loadedIds }`. Update the comments that describe navigation and "back deselects by leaving composition". In `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt`, construct `CatalogPresenter(repository, diagnostics, debugStartRecipeId)`; keep the `RecipeDetailScreen` presenter and UI registrations (the detail pane uses them).
- [ ] T052 [P] [cloud] In `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt`: update the test helper for the removed `navigator` parameter; rename and rewrite `selecting sets the id and opens detail` to assert the id is set and nothing is pushed; rewrite the three start-recipe tests to assert `selectedRecipeId` instead of a pushed screen; rewrite `a repeated select does not push a second detail screen` as "a repeated select changes nothing"; add **"selection survives the presenter being restored"** — compose `CatalogPresenter(...).present()` under Compose's `StateRestorationTester` (Robolectric, as `AccessibilityGateTest` already runs), select a recipe, call `emulateSavedInstanceStateRestore()`, and assert `selectedRecipeId` is unchanged (FR-011, 002 FR-025); add **"a restored selection that did not load reads as null"**. This is a test of saved state, which covers the destination switch and configuration changes the Activity does not handle itself.
- [ ] T048 [cloud] In `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`, render `CatalogScreen.State.Loaded` as `ListDetailPaneScaffold` (`androidx.compose.material3.adaptive.layout`). Compute `value = calculateThreePaneScaffoldValue(maxHorizontalPartitions = directive.maxHorizontalPartitions, adaptStrategies = ListDetailPaneScaffoldDefaults.adaptStrategies(), currentDestination = ThreePaneScaffoldDestinationItem(if (state.selectedRecipeId != null) ListDetailPaneScaffoldRole.Detail else ListDetailPaneScaffoldRole.List))`; do not use `rememberListDetailPaneScaffoldNavigator` (research R6). List pane: the existing `CatalogList` with the hoisted `listState` (keep it hoisted above the state switch, so it survives one-pane/two-pane changes). Detail pane: when a recipe is selected, `CircuitContent(screen = RecipeDetailScreen(id), onNavEvent = { if (it is NavEvent.Pop) state.eventSink(CatalogScreen.Event.Deselect) })`, keyed on the id; otherwise `CatalogChooseDrink()` (T051). Loading, Empty and Error stay full-width outside the scaffold (FR-008). Add `BackHandler(enabled = <list pane hidden and a recipe selected>) { state.eventSink(CatalogScreen.Event.Deselect) }`; it is disabled with two panes. **[PC] check**: these are the material3-adaptive 1.3.0 names as planned; if a signature differs, keep the rule (value computed from presenter state, no scaffold navigator) and adapt the call.
- [ ] T049 [cloud] In `CatalogUi.kt`, build the directive with `calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(currentWindowAdaptiveInfo())` (002 `contracts/layout.md`, *How many panes*). No device names, no `Configuration.screenWidthDp` comparisons, no dp literals deciding pane count (Principle III).
- [ ] T050 [cloud][PC] In `CatalogUi.kt`, read the hinge with `rememberCatalogHinge()` (T062), convert to the scaffold content's coordinates, and compute `catalogPaneSplit`. The directive from `currentWindowAdaptiveInfo()` already carries the hinge as an excluded bound, so the scaffold should place its partition on it; on the PC, check in the expanded-with-fold screenshot that the list pane's trailing edge equals `listWidth` and nothing renders in the gutter. If the scaffold's boundary is elsewhere, set the list pane's width to `listWidth` through the scaffold's pane-expansion API rather than by padding. Record in a code comment which of the two it needed.
- [ ] T051 [cloud] Add `CatalogChooseDrink(modifier)` to `android/app/src/main/kotlin/com/homebar/catalog/CatalogStateUi.kt`, using the private `StateMessage` with no `isError`, merged semantics with `contentDescription` = the announcement, and **no** `liveRegion`. Add to `android/app/src/main/res/values/strings.xml`: `catalog_choose_title` = `Choose a drink`, `catalog_choose_body` = `Pick a recipe from the list to see how to make it.`, `catalog_choose_announcement` = `Choose a drink. Pick a recipe from the list to see how to make it.` — verbatim from 002 `contracts/copy.md`.
- [ ] T065 [cloud] In `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailUi.kt`, show the top bar's back arrow only when the recipe is the single visible pane. Provide that fact from `CatalogUi.kt` with a `staticCompositionLocalOf { true }` (for example `LocalRecipeIsSinglePane`, declared in `CatalogUi.kt`) around the `CircuitContent`; `RecipeDetail` reads it. Default `true` keeps every existing caller and test unchanged.
- [ ] T066 [P] [cloud] In `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt`, add "choose-a-drink prompt labels everything a reader stops on" and "the choose-a-drink prompt can scroll", mirroring the empty-state tests. Optional but recommended: `android/app/src/test/kotlin/com/homebar/catalog/CatalogPanesTest.kt`, Robolectric with `@Config(qualifiers = "w1333dp-h800dp")`, asserting the prompt text is displayed beside the list before a selection and the recipe name after one, and with `w411dp-h891dp` that the prompt never appears.
- [ ] T067 [PC] `make android-test` green.

### iOS

- [ ] T068 [cloud] Create `ios/HomeBar/Sources/Catalog/CatalogPaneSplit.swift`: `struct CatalogPaneSplit: Equatable { let listWidth, gutter, detailWidth: CGFloat }` with `static func split(contentWidth: CGFloat, foldMinX: CGFloat, foldMaxX: CGFloat) -> CatalogPaneSplit?`, the same rule as T062. Do not edit `IngredientGridPlan.swift`.
- [ ] T069 [P] [cloud] Create `ios/HomeBarTests/CatalogPaneSplitTests.swift` (Swift Testing): load `fold-cases.json` with the existing `FixtureLoader` and assert the same three widths, the `null` case and the sum invariant as T063.
- [ ] T070 [cloud] In `ios/HomeBar/Sources/Catalog/CatalogListView.swift`, remove `NavigationStack`, `.navigationDestination(item:)` and the `selectedRecipe` binding; keep the `status` switch, the cards (`store.send(.select(recipe.id))`), `.navigationTitle("Recipes")` and `.onAppear { store.send(.onAppear) }`. Leave `RecipeCardView` and the extensions unchanged (PR #18 redesigns the card).
- [ ] T043 [cloud][Mac] Create `ios/HomeBar/Sources/Catalog/CatalogArrangementView.swift` taking `StoreOf<CatalogFeature>`. When `store.status` is `.loaded`, an `ArrangementView` with `CatalogListView` as the list and, as the detail, `RecipeDetailView(recipe:ingredients:)` for `store.selectedRecipe` or `CatalogChooseDrinkView()` when it is nil. The arrangement's selection is a `Binding<Recipe.ID?>` with `get: { store.selectedRecipe?.id }` and `set: { $0.map { store.send(.select($0)) } ?? store.send(.deselect) }`. Otherwise show `CatalogListView` alone (it renders loading, empty and failed full width). No `#available`. **[Mac] first**: read `ArrangementView`'s interface in the iOS 27.1 SDK (research R7, not verified) and adapt the call, keeping the rules: selection from the store, nothing held in `@State`. Keep the "Recipes" navigation title visible and `RecipeDetailView`'s inline title mode working: both relied on the `NavigationStack` T070 removes, so if `ArrangementView` does not supply a navigation bar per column, add the container its documentation prescribes.
- [ ] T044 [Mac] Posture: do **not** add `onHingeChange(isEnabled:_:)` / `DeviceHingeContext` unless `ArrangementView` needs it to place its boundary on the hinge (research R7; 002 audit finding A). Record in a comment in `CatalogArrangementView.swift` which was the case.
- [ ] T045 [cloud][Mac] In `CatalogArrangementView.swift`, read `proxy.reservedRegions(kind: .division)` and `proxy.reservedRegions(kind: .occlusion)` in a `GeometryReader` (the pattern in `ios/HomeBar/Sources/Ingredients/IngredientsView.swift`), keep active regions taller than wide that cross the content, convert to content space, and compute `CatalogPaneSplit.split`. When non-nil, the list column is `listWidth` wide and the detail starts after `gutter`; use `ArrangementView`'s own column-width control if it has one (FR-010). Check on the Duo simulator, Open pose, that nothing renders in the gutter.
- [ ] T046 [cloud] Add `CatalogChooseDrinkView` to `ios/HomeBar/Sources/Catalog/CatalogStateViews.swift` using `CenteredMessage`: an `Image(systemName: "wineglass")` hidden from accessibility, `Text("Choose a drink")`, `Text("Pick a recipe from the list to see how to make it.")`, then `.accessibilityElement(children: .combine)` and `.accessibilityLabel("Choose a drink. Pick a recipe from the list to see how to make it.")`. No `.isStaticText` error trait, no announcement on appearance. Strings verbatim from 002 `contracts/copy.md`.
- [ ] T071 [cloud] In `ios/HomeBar/Sources/App/RootView.swift`, the recipes tab hosts `CatalogArrangementView(store: store.scope(state: \.catalog, action: \.catalog))` instead of `CatalogListView`. Tab item and tag unchanged.
- [ ] T047 [P] [cloud] In `ios/HomeBarTests/CatalogFeatureTests.swift` add: **"selection survives the view reappearing"** — load, `.select(id)`, then `.onAppear` again, asserting no state change and no effect (a size-class change can rebuild the view and re-send `onAppear`; FR-011); **"selecting the selected recipe changes nothing"**; and **"a start recipe is selected once the catalog loads"** if not already covered by the `pendingSelectionID` tests. Layout itself is not asserted (002 `contracts/layout.md`, *What is NOT asserted*).
- [ ] T072 [Mac] `make ios-project` (new source and test files), then `make ios-test` green.

**Checkpoint**: All three stories complete. Adaptive layout works at both postures on both platforms.

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T054 Remove the `Welcome` slice from both platforms (`ios/HomeBar/Sources/Welcome/`, `ios/HomeBarTests/WelcomeFeatureTests.swift`, `android/app/src/main/kotlin/com/homebar/welcome/`, `android/app/src/test/kotlin/com/homebar/welcome/`). It was scaffolding; the catalog slice replaces it as the reference slice under Principle VI.

  *Completed 2026-12-17, during feature 002.* iOS was done when 001 shipped; Android was
  not, so the constitution's single reference slice had a dead second candidate on one
  platform for the whole of 001. Removing it also took `GreetingProvider`, two strings,
  and the `greetings` parameter that `HomeBarGraph` had been threading through.
- [ ] T055 [P] [Mac][PC] Retake every recipe screenshot listed in `quickstart.md` section 7 under the names in `docs/screenshots/README.md`: the eight `*_recipe-list-*` / `*_recipe-detail-*` compact and expanded shots on both platforms, and the six `ios_iphone-duo_recipe-*` shots at Open, Partially Open and Closed (`make ios-screenshots-duo` once PR #16 has merged). Expanded Android: `adb shell wm size 2000x1200 && adb shell wm density 240`. Partially Open is checked only for "not broken" (owner). Delete `docs/screenshots/known-gaps/` if present. If spec 005 (PR #21) has landed, render the compact/expanded shots from its scenarios instead.
- [ ] T056 [P] [cloud] Rewrite "What the expanded shots show, and why two of them look wrong" in `docs/screenshots/README.md` to describe the two panes, and update the capture record. Update `/README.md`'s Status section, which still describes the walking skeleton, to the shipped catalog, ingredient list and two-pane layout, with the screenshots and a line on what each shows.
- [ ] T057 [Mac][PC] Walk `specs/001-recipe-catalog-browsing/quickstart.md` end to end on both platforms. Every one of its seven sections must pass; section 4 is the US3 walk.
- [ ] T058 **Waiting on Collin — recommended: drop.** Update `.specify/memory/constitution.md` Principle VI to name the catalog slice. The task's premise is stale: Principle VI names no slice (there is no walking skeleton in it to replace), and the "marked as such in the repository" mark is `docs/reference-slice.md`, created in 002. See `decisions.md`, *Proposed constitution changes*. An agent MUST NOT make this edit without the owner's explicit instruction, and never inside this feature's pull request (Governance).
- [ ] T060 [cloud] Add a "Added by 001 User Story 3" section to `docs/reference-slice.md`: the list-detail pattern (selection owned by the reducer / presenter, the native container's layout computed from it, no scaffold navigator on Android), the pure-split-plus-screenshot split for hinge handling, and the prompt as a state view (Principle VI: the exemplar must stay current).
- [ ] T073 [cloud] In `scripts/verify-expectations.py`, extend the `fold-cases.json` exclusion reason to name the catalog pane-split suites (`CatalogPaneSplitTests`, `CatalogPaneSplitTest`) alongside the grid-plan suites.
- [ ] T059 [Mac] Run `make test` (both platforms) and `make verify-catalog` from a clean checkout to confirm nothing depends on local state; then `python3 scripts/verify-commit-order.py origin/main` [cloud] on the branch.
- [ ] T074 [cloud] Tick T043–T074 in this file as they complete (work-tracking; allowed after code commits).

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
- **Within US3** (refreshed 2026-12-20): T061 first and alone. Then Android
  T053 → T062, T063 → T064, T052 → T048, T049, T050, T051, T065, T066 → T067, in parallel with
  iOS T068, T069 → T070 → T043, T044, T045, T046 → T071, T047 → T072. Then T055–T060, T073,
  T059, T074. Push only once T046 and T051 have both landed (T061 makes `verify-copy` enforce
  their strings).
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
