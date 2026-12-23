# Tasks: Load the Catalog Once, Report Problems Where It Loads

**Input**: Design documents from `/specs/006-shared-catalog-load/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/shared-catalog.md,
`specs/002-ingredient-pantry/contracts/catalog-loading.md`

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable on both
platforms, and spec FR-010 lists the tests this feature must add.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: US1 / US2 / US3, mapping to the user stories in spec.md
- **Machine tags**: **[cloud]** code edits (any session; both platforms' code can be written in
  the cloud), **[Mac]** needs Xcode or the iOS simulator, **[PC]** needs the Android SDK or
  emulator.

**Commit discipline**: constitution v4.0.0 removed merge gate 7, so spec and code commits may come
in any order. What stays: a spec edit is a deliberate, separate act, never a side effect of a task
(Constitution, Principle I and Agent conduct), and at merge the spec describes the behaviour as
built (gate 4). If the spec turns out to be wrong, stop and ask.

**Baseline**: `main` at `d589292` or later, with PR #17 (pantry and filters) and feature 005
(scenario loaders) merged. If PR #31 (004 match UI) has also merged, apply research R8's table.

---

## Phase 1: Setup

- [x] T001 [cloud] Bring the branch up to date: `git fetch origin && git merge origin/main` into
  `006-shared-catalog-load` (merge, never rebase or force-push). Confirm `.specify/feature.json`
  still points at 006 and `.specify/memory/constitution.md` is v4.0.0. Check whether PR #31 has
  merged; if so, use the "#31 lands first" column of research R8.
- [x] T002 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy verify-screenshot-scenarios`.

---

## Phase 2: Foundational (the shared load on both platforms)

**Purpose**: The shared load and its own tests. Blocks every user story.

- [x] T003 [P] [cloud] iOS: append `typealias CatalogOutcome = Result<CatalogLoadResult, CatalogError>`,
  `struct SharedCatalog` (`current: @Sendable () -> CatalogOutcome?`,
  `outcome: @Sendable () async -> CatalogOutcome`), `static func loadingOnce(client:diagnostics:)`
  (private actor holding one `Task<CatalogOutcome, Never>?` created with `Task.detached`, plus a
  `LockIsolated<CatalogOutcome?>` kept cell; the task body loads, reports ingredient skips then
  recipe skips or the failure — a non-`CatalogError` throw maps to `.unreadable` — stores the
  outcome, then returns it), the `DependencyKey` conformance (`liveValue` over
  `CatalogClient.liveValue` and `DiagnosticsClient.liveValue`; `testValue` unimplemented with
  placeholder `.failure(.unreadable)` and `current` returning `nil`), and
  `DependencyValues.sharedCatalog`, at the end of `ios/HomeBar/Sources/Catalog/CatalogClient.swift`.
  Doc comments cite `specs/002-ingredient-pantry/contracts/catalog-loading.md`. Do not create a
  new Swift file (research R7).
- [x] T004 [P] [cloud] iOS test helpers in `ios/HomeBarTests/FixtureLoader.swift`:
  `static func sharedCatalog(fixture: String, diagnostics: DiagnosticsClient) -> SharedCatalog`
  (returns `.loadingOnce(client: client(fixture:), diagnostics:)`), and
  `static func countingClient(fixture: String, reads: LockIsolated<Int>) -> CatalogClient`
  (increments `reads` on each `load`).
- [x] T005 [cloud] iOS: add `struct SharedCatalogTests` at the end of
  `ios/HomeBarTests/CatalogClientTests.swift` covering contracts/shared-catalog.md obligations
  S1–S6: "concurrent askers share one read" (three `async let` calls, `reads == 1`);
  "malformed-ingredient reports each skip once" (call `outcome()` twice; ingredient skips and
  cascaded recipe skips recorded once each); "one-malformed-entry reports one recipe skip once";
  "a failure is reported once, before the outcome is returned, and kept" (`not-json.json`; record
  order with a shared log; second call does not read); "valid-minimal reports nothing";
  "current is nil before and the outcome after"; "a cancelled first asker still keeps and reports
  the read" (gate the client's `load` on a `DispatchSemaphore`, cancel the first caller's task,
  signal, call again: `reads == 1`, one report).
- [x] T006 [P] [cloud] Android: create `android/app/src/main/kotlin/com/homebar/catalog/SharedCatalog.kt`
  per contracts/shared-catalog.md: constructor `(repository: CatalogRepository, diagnostics:
  Diagnostics, ioDispatcher: CoroutineDispatcher = Dispatchers.IO)`; `@Volatile private var cached`;
  `val current: CatalogLoadResult? get() = cached`; `suspend fun load()` returning `cached` if set,
  else `mutex.withLock { withContext(ioDispatcher + NonCancellable) { cached ?: repository.load().also { report(it); cached = it } } }`;
  `report` sends ingredient skips, then recipe skips, or `catalogFailed(reason)`. KDoc cites
  `catalog-loading.md` and explains why caching happens inside the `NonCancellable` block.
- [x] T007 [P] [cloud] Android test helpers: create
  `android/app/src/test/kotlin/com/homebar/catalog/RecordingDiagnostics.kt` (an `internal class`
  with `skips`, `ingredientSkips`, `failures` as `CopyOnWriteArrayList`s and an `events` list in
  call order), moved out of `CatalogPresenterTest.kt`; add
  `fun sharedCatalog(fixtureName: String, diagnostics: Diagnostics) = SharedCatalog(CatalogRepository(fixtures(), fixtureName), diagnostics)`
  to `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`.
- [x] T008 [cloud] Android: create `android/app/src/test/kotlin/com/homebar/catalog/SharedCatalogTest.kt`
  with the same cases as T005, using `runTest`, a counting `CatalogSource` (`CatalogSource { reads.incrementAndGet(); File(...).readText() }`)
  and `StandardTestDispatcher(testScheduler)` as `ioDispatcher` where ordering matters. For the
  cancellation case: launch the first `load()`, cancel it after the source has been entered
  (gate the source on a `CountDownLatch` or `CompletableDeferred`), release, then `load()` again.
- [x] T009 [cloud] Android, one shared load per process even when the graph is rebuilt (contract S7):
  in `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt` add a trailing constructor
  parameter
  `val catalog: SharedCatalog = SharedCatalog(CatalogRepository(catalogSource), diagnostics)`, so
  existing callers compile unchanged; update the class KDoc. `val repository` stays until T018. In
  `android/app/src/main/kotlin/com/homebar/HomeBarApplication.kt`, `rebuildGraph` passes
  `catalog = graph.catalog`, so a debug launch with `startRecipe`, or an Activity recreated during
  one, keeps the outcome already read. Update its KDoc. Presenters are rewired in T015–T018.

**Checkpoint**: both shared-load suites written; nothing else compiles against them yet.

---

## Phase 3: User Story 1 — Catalog problems are reported whichever screen is open (P1) 🎯 MVP

**Goal**: Every reader uses the shared load; no screen reports; skips are reported once with the
recipes screen absent.

**Independent Test**: The ingredient list's state layer alone, over `malformed-ingredient.json`,
records exactly one ingredient-skip report on each platform.

### iOS

- [x] T010 [US1] [cloud] `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`: replace
  `@Dependency(\.catalog)` and `@Dependency(\.diagnostics)` with `@Dependency(\.sharedCatalog)`.
  Move the body of `case .loadFinished(.success)` and `.failure` into a
  `mutating func apply(_ outcome: CatalogOutcome)` on `State` (keeps the pending-selection logic).
  `.onAppear`: after the `hasStartedLoading` guard, `if let kept = sharedCatalog.current() { state.apply(kept); return .none }`,
  else `return .run { [sharedCatalog] send in await send(.loadFinished(await sharedCatalog.outcome())) }`.
  `.loadFinished(let outcome)` calls `state.apply(outcome)`. Delete the reporting loops and update
  the comments (reporting is the shared load's job; cite `catalog-loading.md`).
- [x] T011 [US1] [cloud] `ios/HomeBar/Sources/Ingredients/IngredientsFeature.swift`: replace
  `@Dependency(\.catalog)` with `@Dependency(\.sharedCatalog)`; keep `\.pantry` and
  `\.diagnostics`. `.onAppear`: if `sharedCatalog.current()` is non-nil apply
  `kept.map(\.ingredients)` through the same code as `.loadFinished` (then return
  the pantry `.run` merged with `reportOrphans`); else the catalog `.run` sends
  `.loadFinished(await sharedCatalog.outcome().map(\.ingredients))` (inside the existing
  `.merge`). Replace the comment "Skips are reported by `CatalogFeature`…" with one citing
  `catalog-loading.md`.
- [x] T012 [US1] [cloud] `ios/HomeBarTests/CatalogFeatureTests.swift`: change the `store(...)`
  helper's `withDependencies` to `$0.sharedCatalog = FixtureLoader.sharedCatalog(fixture:, diagnostics: DiagnosticsClient(recordSkip:…, recordIngredientSkip:…, recordFailure:…))`
  built from the existing `LockIsolated` recorders. Every existing test keeps its expected state
  and report counts. Keep every fixture name in this file (`verify-expectations`). Rename the test
  "a second onAppear does not reload or re-report skips" only if its body changes.
- [x] T013 [US1] [cloud] `ios/HomeBarTests/IngredientsFeatureTests.swift`: change the `store(fixture:)`
  helper to the shared load with recording diagnostics (every store construction in the
  file, including `IngredientsPantryFeatureTests` and `criteriaSurviveDestinationSwitch`); add `@Test("ingredient skips are reported once without the recipe list")` — an
  `IngredientsFeature` `TestStore` alone over `malformed-ingredient.json` records exactly 1
  ingredient skip (index 1, field `["category"]`) and the cascaded recipe skips exactly once each,
  with no `CatalogFeature` in the test; add the same for `not-json.json` (1 failure). Update
  `RootFeatureTests.switchingPreservesState` to set `$0.sharedCatalog` instead of `\.catalog` and
  `\.diagnostics`, and delete its `await store.receive(\.ingredients.loadFinished)`: the
  ingredients child now applies the kept outcome inside `.ingredients(.onAppear)` and sends no
  `.loadFinished`. Make the same dependency change in
  `ios/HomeBarTests/LaunchArgumentsTests.swift` (the `TestStore` at about line 38).
- [x] T037 [US1] [cloud] iOS scenario loader (005):
  `ios/HomeBar/Sources/App/Scenario/ScenarioLoader.swift`: change `apply(to:)` to
  `apply(to dependencies: inout DependencyValues, diagnostics: DiagnosticsClient)`, which sets
  `dependencies.diagnostics = diagnostics`,
  `dependencies.sharedCatalog = .loadingOnce(client: catalog, diagnostics: diagnostics)` and
  `dependencies.pantry = pantry`. The shared load captures its diagnostics when it is built, so
  they are passed in rather than overridden afterwards. Update both callers,
  `ios/HomeBarTests/ScenarioLoaderTests.swift` (`settledStore`) and
  `ios/HomeBarScreenshots/ScreenshotRenderer.swift` (`render`), to pass a silent
  `DiagnosticsClient` in place of their `$0.diagnostics.record… = …` lines. `pending` scenarios
  keep `hasStartedLoading = true`; no expected state changes. Do this before T014.
- [x] T014 [US1] [Mac] Run `make ios-test` and `make ios-test-turkish`; fix compile errors and failures. Swift 6 strict
  concurrency and warnings-as-errors are on.

### Android

- [x] T015 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt`:
  constructor becomes `(catalog: SharedCatalog, navigator: Navigator, startRecipeId: String? = null)`.
  Replace the `produceRetainedState` block with
  `val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }`.
  Remove the reporting and the retention comments; one KDoc line cites `catalog-loading.md`.
  Everything from `var selectedId` down is unchanged.
- [x] T016 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailPresenter.kt`:
  constructor `(recipeId: String, catalog: SharedCatalog, navigator: Navigator)`; derive
  `result` as in T015 and `val resolution = remember(result, recipeId) { … }` mapping `null` to
  `Pending`, `Failed` to `Missing`, `Loaded` to `Found`/`Missing` as today.
- [x] T017 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsPresenter.kt`:
  replace the first constructor parameter, giving
  `(catalog: SharedCatalog, pantry: PantryRepository, diagnostics: Diagnostics = …, initialCriteria: FilterCriteria = FilterCriteria())`;
  catalog result as in T015. The pantry `produceRetainedState`, the `rememberRetained` criteria and
  everything else are unchanged. Update the class KDoc: it reports no catalog problems because the
  shared load does; it still reports pantry problems.
- [x] T018 [US1] [cloud] `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt`: pass `catalog`
  to the three presenter factories: `CatalogPresenter(catalog, navigator, initialRecipeId)`,
  `RecipeDetailPresenter(screen.recipeId, catalog, navigator)`,
  `IngredientsPresenter(catalog, pantry, diagnostics, initialCriteria)`. Keep both 005 seeds:
  `initialCriteria` has a default, so leaving it out compiles and silently drops scenario filters.
  Remove `val repository`, which nothing uses now.
- [x] T019 [US1] [cloud] Android presenter tests: in `CatalogPresenterTest.kt`,
  `RecipeDetailPresenterTest.kt` and `IngredientsPresenterTest.kt` build presenters over
  `FixtureLoader.sharedCatalog(fixture, diagnostics)` (or `SharedCatalog(CatalogRepository(CatalogSource { … }, "inline.json"), RecordingDiagnostics())`
  for inline documents); use the shared `RecordingDiagnostics` from T007. Every existing assertion
  keeps its expected values; keep every fixture name in `CatalogPresenterTest.kt`. Add to
  `IngredientsPresenterTest.kt`: "ingredient skips are reported once without the recipe list"
  (`malformed-ingredient.json`; 1 ingredient skip, cascaded recipe skips once each) and the
  `not-json.json` failure equivalent.
- [x] T038 [US1] [cloud] `android/app/src/test/kotlin/com/homebar/scenario/ScenarioLoaderTest.kt`:
  build `CatalogPresenter` and `IngredientsPresenter` over
  `SharedCatalog(CatalogRepository(inputs.catalogSource), diagnostics)`. Build a new `SharedCatalog`
  for each presenter: `assertMatchesInitially` starts a second one and expects `Loading` first.
  Expected values unchanged. `ScenarioScreenshotTest.kt` needs no edit (T009 keeps the graph's
  existing parameters).
- [x] T020 [US1] [cloud] `android/app/src/test/kotlin/com/homebar/TopLevelNavigationTest.kt`: make
  `launch()` take `start: Destination = Destination.RECIPES` and pass it to `rememberRootState(start)`;
  add "starting at ingredients reports every problem once without recipes": launch at
  `INGREDIENTS`, await an ingredient row, never select Recipes, assert `diagnostics.reports ==
  listOf("recipe skip 40")` (the large catalog's one malformed recipe is at index 40). Keep the
  wait for the first load in `launch()` conditional on the start destination.
- [x] T021 [US1] [PC] Run `make android-test` (Windows: `cd android && gradlew.bat testDebugUnitTest`);
  fix failures. `allWarningsAsErrors` is on.

**Checkpoint**: US1 complete on both platforms: SC-001 met.

---

## Phase 4: User Story 2 — Returning to a destination is instant (P2)

**Goal**: No loading state after the first read; one read across switches.

**Independent Test**: Ten switches plus a recipe open and close: one read, one set of reports, no
loading frame after the first.

- [x] T022 [P] [US2] [cloud] iOS: in `ios/HomeBarTests/CatalogFeatureTests.swift` add "a kept
  outcome is applied on appear": build the shared load, `await shared.outcome()`, then
  `store.send(.onAppear) { $0.hasStartedLoading = true; $0.ingredients = …; $0.status = .loaded(…) }`
  with no `receive`. Same in `IngredientsFeatureTests.swift` for `IngredientsFeature`.
- [x] T023 [P] [US2] [cloud] iOS: in `RootFeatureTests` (in `IngredientsFeatureTests.swift`) add
  "both destinations share one read": counting client over `malformed-ingredient.json` with
  recording diagnostics; send `.catalog(.onAppear)`, receive, `.destinationSelected(.ingredients)`,
  `.ingredients(.onAppear)` (state loaded in that step), then switch until 10 switches are done,
  sending both `.onAppear`s again along the way, and `.catalog(.select(id))` / `.catalog(.deselect)`
  for the loaded recipe; assert `reads.value == 1`, 1 ingredient skip and 1 recipe skip (SC-002).
- [x] T024 [P] [US2] [cloud] Android: add "starts loaded when the shared load has finished" to
  `CatalogPresenterTest.kt`, `IngredientsPresenterTest.kt` and `RecipeDetailPresenterTest.kt`:
  call `catalog.load()` first, then assert the first `awaitItem()` is `Loaded`.
- [x] T025 [US2] [cloud] `android/app/src/test/kotlin/com/homebar/TopLevelNavigationTest.kt`:
  count reads in `launch()` (`CatalogSource { reads.incrementAndGet(); json }`); restore
  "switching destinations does not re-read the catalog or re-report its problems" (10
  switches, plus opening a recipe's detail and going back; `assertEquals(1, reads.get())`,
  `assertEquals(1, diagnostics.reports.size)`; SC-002); remove the
  `awaitRow(...)` calls that follow a switch back (keep the first-load waits) so rows are asserted
  immediately, and rewrite the `awaitRow` KDoc, which says the returning presenter re-reads.
- [x] T026 [US2] [cloud] `android/app/src/main/kotlin/com/homebar/RootUi.kt`: replace the KDoc
  paragraph "Presenters restart on return, so the catalog is read again…" with one saying
  presenters restart on return and start in their final state from the shared load
  (`catalog-loading.md`). Comment only.
- [x] T027 [US2] [Mac] `make ios-test` and `make ios-test-turkish`.  [PC] `make android-test`.

**Checkpoint**: SC-002 and SC-003 met.

---

## Phase 5: User Story 3 — Every screen agrees on one read (P3)

**Goal**: Same outcome everywhere; failure everywhere; no extra reports.

**Independent Test**: A failing catalog puts every reader in its error/unavailable state with one
failure report.

- [x] T028 [P] [US3] [cloud] iOS: in `RootFeatureTests` add "a failed read fails both destinations
  and is reported once": shared load over `not-json.json` with recording diagnostics; both
  children `.onAppear`; both `.failed(.notJSON)`; `failures.value.count == 1`.
- [x] T029 [P] [US3] [cloud] Android: add to `RecipeDetailPresenterTest.kt` "a skipped recipe is
  unavailable and adds no report" (one `SharedCatalog` over `one-malformed-entry.json` used by a
  `CatalogPresenter` test run then a detail presenter for the skipped id: `Unavailable`, still 1
  skip recorded); add to `SharedCatalogTest.kt` or a new case in `IngredientsPresenterTest.kt`
  "one failed read fails every reader and is reported once" (one `SharedCatalog` over
  `not-json.json` shared by `CatalogPresenter` and `IngredientsPresenter`; both `Error`;
  1 failure).
- [x] T030 [US3] [Mac] `make ios-test` and `make ios-test-turkish`.  [PC] `make android-test`.

---

## Phase 6: Polish & cross-cutting

- [x] T031 [cloud] `docs/reference-slice.md`: under "Added by feature 002" (or a new "Added by
  feature 006" section), add "Sharing one load across screens: `SharedCatalog` (iOS in
  `CatalogClient.swift`, Android `catalog/SharedCatalog.kt`) reads and reports once per process;
  readers take it as an injected dependency and never report catalog problems
  (`specs/002-ingredient-pantry/contracts/catalog-loading.md`)." Update the first pattern bullet
  ("Loading a bundled document behind a dependency boundary") to mention it.
- [x] T032 [cloud] Search for stale references and fix code comments only:
  `grep -rn "reads the same document\|reads the same file\|already reports\|re-read\|read again" ios android`.
  (Spec documents were updated in the spec commits; do not edit `specs/` here.)
- [x] T033 [cloud] Cloud gates:
  `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy verify-screenshot-scenarios`;
  all pass.
- [x] T034 [cloud] If PR #31 is still open when this is ready, post research R8's "006 lands first"
  steps as a comment on PR #31 (ending with the repo's generated-by footer). Update the PR body's
  "Not verified yet" with what ran where, and remove its merge gate 7 note.
- [x] T035 [Mac] **Required**: SC-003 on iOS. In the simulator, record the screen
  (`xcrun simctl io booted recordVideo`) while opening Ingredients for the first time after Recipes
  has loaded, and step through the frames: no loading indicator. The reducer tests cannot see a
  rendered frame. Record the result in the PR; if a loading frame shows, stop and ask.
  [Mac] [PC] Optional: the rest of quickstart step 3 on each platform.
- [x] T039 [Mac] `make ios-screenshots`.  [PC] `make android-screenshots`. Every scenario renders
  through the shared load (the `HomeBarScreenshots` scheme is not part of `make ios-test`). Compare
  the renders with `docs/screenshots/`: no screen should differ (research R10).
- [x] T036 [cloud] Tick every task above in this file in a work-tracking commit (no other file in
  that commit).

---

## Dependencies & Execution Order

- **Phase 1 → Phase 2 → Phase 3 (US1)** strictly. US1 changes constructors, so the Android graph
  and tests only compile once T015–T019 and T038 are all done; do them as one commit per platform.
- **US2 (Phase 4)** depends on US1 (the readers' final shape is written in US1; US2 adds the
  proofs and removes the stale waits).
- **US3 (Phase 5)** depends on US1 only; can run alongside US2.
- **Polish** after all stories.
- T037–T039 were added after numbering; they sit where they run. T037 comes before T014, T038
  before T021, T039 before T036.
- iOS (T003–T005, T010–T014, T037, T022–T023, T028) and Android (T006–T009, T015–T021, T038, T024–T026, T029)
  are disjoint trees: write both in one cloud session, then run [Mac] and [PC] steps.

### Parallel opportunities

- T003 ∥ T004 ∥ T006 ∥ T007 (four different files).
- T015 ∥ T016 ∥ T017 (three presenters), then T018.
- T022 ∥ T023 ∥ T024; T028 ∥ T029.

## Implementation Strategy

1. **MVP = US1**: shared load + readers on both platforms with the recipes-absent tests. This
   alone closes the issue's reason for existing (SC-001).
2. **US2** adds the proof that switching is free and removes Android's stale waits.
3. **US3** pins cross-reader consistency.
4. Suggested commits (each platform-only or work-tracking-only):
   `feat(ios): one shared catalog load, reported where it loads` (T003–T005, T010–T013, T037, T022–T023, T028),
   `feat(android): one shared catalog load, reported where it loads` (T006–T009, T015–T020, T038, T024–T026, T029),
   `docs: name the shared load in the reference slice` (T031–T032),
   `docs: tick 006 tasks` (T036).
