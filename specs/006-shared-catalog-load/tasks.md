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

**Commit discipline** (merge gate 7): the spec commits are already on this branch. From T001
onward, no commit may touch `specs/` except `tasks.md` and `checklists/` (work tracking). Note
that `scripts/verify-commit-order.py` classifies `decisions.md` as specification content, so it
MUST NOT be edited after the first code commit unless the commit carries a
`Gate-7: spec-correction` trailer and a `Reason:` line of 40+ characters. If the spec turns out
to be wrong, stop and ask (Constitution, Agent conduct).

**Shapes on PR #17**: where a task says "(on #17: …)", that is what to do if PR #17 has merged
into `main` before you start, which is the recommended order (plan, Merge order).

---

## Phase 1: Setup

- [ ] T001 [cloud] Bring the branch up to date: `git fetch origin && git merge origin/main` into
  `006-shared-catalog-load` (merge, never rebase or force-push). If PR #17 has merged, resolve
  nothing yet (this branch has no code), just confirm `IngredientsFeature.swift` has the
  `.merge(...)` pantry effect and `HomeBarGraph` takes `pantry`. If #17 has not merged, proceed
  against `main` and plan to post research R8's table on PR #17 at the end (T034).
- [ ] T002 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy`
  and `python3 scripts/verify-commit-order.py origin/main`.

---

## Phase 2: Foundational (the shared load on both platforms)

**Purpose**: The shared load and its own tests. Blocks every user story.

- [ ] T003 [P] [cloud] iOS: append `typealias CatalogOutcome = Result<CatalogLoadResult, CatalogError>`,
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
- [ ] T004 [P] [cloud] iOS test helpers in `ios/HomeBarTests/FixtureLoader.swift`:
  `static func sharedCatalog(fixture: String, diagnostics: DiagnosticsClient) -> SharedCatalog`
  (returns `.loadingOnce(client: client(fixture:), diagnostics:)`), and
  `static func countingClient(fixture: String, reads: LockIsolated<Int>) -> CatalogClient`
  (increments `reads` on each `load`).
- [ ] T005 [cloud] iOS: add `struct SharedCatalogTests` at the end of
  `ios/HomeBarTests/CatalogClientTests.swift` covering contracts/shared-catalog.md obligations
  S1–S6: "concurrent askers share one read" (three `async let` calls, `reads == 1`);
  "malformed-ingredient reports each skip once" (call `outcome()` twice; ingredient skips and
  cascaded recipe skips recorded once each); "one-malformed-entry reports one recipe skip once";
  "a failure is reported once, before the outcome is returned, and kept" (`not-json.json`; record
  order with a shared log; second call does not read); "valid-minimal reports nothing";
  "current is nil before and the outcome after"; "a cancelled first asker still keeps and reports
  the read" (gate the client's `load` on a `DispatchSemaphore`, cancel the first caller's task,
  signal, call again: `reads == 1`, one report).
- [ ] T006 [P] [cloud] Android: create `android/app/src/main/kotlin/com/homebar/catalog/SharedCatalog.kt`
  per contracts/shared-catalog.md: constructor `(repository: CatalogRepository, diagnostics:
  Diagnostics, ioDispatcher: CoroutineDispatcher = Dispatchers.IO)`; `@Volatile private var cached`;
  `val current: CatalogLoadResult? get() = cached`; `suspend fun load()` returning `cached` if set,
  else `mutex.withLock { withContext(ioDispatcher + NonCancellable) { cached ?: repository.load().also { report(it); cached = it } } }`;
  `report` sends ingredient skips, then recipe skips, or `catalogFailed(reason)`. KDoc cites
  `catalog-loading.md` and explains why caching happens inside the `NonCancellable` block.
- [ ] T007 [P] [cloud] Android test helpers: create
  `android/app/src/test/kotlin/com/homebar/catalog/RecordingDiagnostics.kt` (an `internal class`
  with `skips`, `ingredientSkips`, `failures` as `CopyOnWriteArrayList`s and an `events` list in
  call order), moved out of `CatalogPresenterTest.kt`; add
  `fun sharedCatalog(fixtureName: String, diagnostics: Diagnostics) = SharedCatalog(CatalogRepository(fixtures(), fixtureName), diagnostics)`
  to `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`.
- [ ] T008 [cloud] Android: create `android/app/src/test/kotlin/com/homebar/catalog/SharedCatalogTest.kt`
  with the same cases as T005, using `runTest`, a counting `CatalogSource` (`CatalogSource { reads.incrementAndGet(); File(...).readText() }`)
  and `StandardTestDispatcher(testScheduler)` as `ioDispatcher` where ordering matters. For the
  cancellation case: launch the first `load()`, cancel it after the source has been entered
  (gate the source on a `CountDownLatch` or `CompletableDeferred`), release, then `load()` again.
- [ ] T009 [cloud] Android: in `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt` add
  `val catalog = SharedCatalog(repository, diagnostics)` after `repository`; update the class KDoc
  ("one catalog repository, one shared load over it, …"). Presenters are rewired in T014–T016.

**Checkpoint**: both shared-load suites written; nothing else compiles against them yet.

---

## Phase 3: User Story 1 — Catalog problems are reported whichever screen is open (P1) 🎯 MVP

**Goal**: Every reader uses the shared load; no screen reports; skips are reported once with the
recipes screen absent.

**Independent Test**: The ingredient list's state layer alone, over `malformed-ingredient.json`,
records exactly one ingredient-skip report on each platform.

### iOS

- [ ] T010 [US1] [cloud] `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`: replace
  `@Dependency(\.catalog)` and `@Dependency(\.diagnostics)` with `@Dependency(\.sharedCatalog)`.
  Move the body of `case .loadFinished(.success)` and `.failure` into a
  `mutating func apply(_ outcome: CatalogOutcome)` on `State` (keeps the pending-selection logic).
  `.onAppear`: after the `hasStartedLoading` guard, `if let kept = sharedCatalog.current() { state.apply(kept); return .none }`,
  else `return .run { [sharedCatalog] send in await send(.loadFinished(await sharedCatalog.outcome())) }`.
  `.loadFinished(let outcome)` calls `state.apply(outcome)`. Delete the reporting loops and update
  the comments (reporting is the shared load's job; cite `catalog-loading.md`).
- [ ] T011 [US1] [cloud] `ios/HomeBar/Sources/Ingredients/IngredientsFeature.swift`: replace
  `@Dependency(\.catalog)` with `@Dependency(\.sharedCatalog)` (on #17: keep `\.pantry` and
  `\.diagnostics`). `.onAppear`: if `sharedCatalog.current()` is non-nil apply
  `kept.map(\.ingredients)` through the same code as `.loadFinished` (on #17: then return only
  the pantry `.run`, and also run `reportOrphans`); else the catalog `.run` sends
  `.loadFinished(await sharedCatalog.outcome().map(\.ingredients))` (on #17: inside the existing
  `.merge`). Replace the comment "Skips are reported by `CatalogFeature`…" with one citing
  `catalog-loading.md`.
- [ ] T012 [US1] [cloud] `ios/HomeBarTests/CatalogFeatureTests.swift`: change the `store(...)`
  helper's `withDependencies` to `$0.sharedCatalog = FixtureLoader.sharedCatalog(fixture:, diagnostics: DiagnosticsClient(recordSkip:…, recordIngredientSkip:…, recordFailure:…))`
  built from the existing `LockIsolated` recorders. Every existing test keeps its expected state
  and report counts. Keep every fixture name in this file (`verify-expectations`). Rename the test
  "a second onAppear does not reload or re-report skips" only if its body changes.
- [ ] T013 [US1] [cloud] `ios/HomeBarTests/IngredientsFeatureTests.swift`: change the `store(fixture:)`
  helper to the shared load with recording diagnostics (on #17: every store construction in the
  file); add `@Test("ingredient skips are reported once without the recipe list")` — an
  `IngredientsFeature` `TestStore` alone over `malformed-ingredient.json` records exactly 1
  ingredient skip (index 1, field `["category"]`) and the cascaded recipe skips exactly once each,
  with no `CatalogFeature` in the test; add the same for `not-json.json` (1 failure). Update
  `RootFeatureTests.switchingPreservesState` to set `$0.sharedCatalog` instead of `\.catalog` and
  `\.diagnostics`, and delete its `await store.receive(\.ingredients.loadFinished)`: the
  ingredients child now applies the kept outcome inside `.ingredients(.onAppear)` and sends no
  `.loadFinished`. Make the same dependency change in
  `ios/HomeBarTests/LaunchArgumentsTests.swift` (the `TestStore` at about line 38).
- [ ] T014 [US1] [Mac] Run `make ios-test`; fix compile errors and failures. Swift 6 strict
  concurrency and warnings-as-errors are on.

### Android

- [ ] T015 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt`:
  constructor becomes `(catalog: SharedCatalog, navigator: Navigator, startRecipeId: String? = null)`.
  Replace the `produceRetainedState` block with
  `val result by produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }`.
  Remove the reporting and the retention comments; one KDoc line cites `catalog-loading.md`.
  Everything from `var selectedId` down is unchanged.
- [ ] T016 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailPresenter.kt`:
  constructor `(recipeId: String, catalog: SharedCatalog, navigator: Navigator)`; derive
  `result` as in T015 and `val resolution = remember(result, recipeId) { … }` mapping `null` to
  `Pending`, `Failed` to `Missing`, `Loaded` to `Found`/`Missing` as today.
- [ ] T017 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsPresenter.kt`:
  constructor `(catalog: SharedCatalog)` (on #17: `(catalog: SharedCatalog, pantry: PantryRepository, diagnostics: Diagnostics = …)`);
  catalog result as in T015 (on #17: the pantry `produceRetainedState`, `rememberRetained`
  criteria and everything else unchanged). Update the class KDoc: it reports no catalog problems
  because the shared load does (on #17: it still reports pantry problems).
- [ ] T018 [US1] [cloud] `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt`: pass `catalog`
  to the three presenter factories: `CatalogPresenter(catalog, navigator, debugStartRecipeId)`,
  `RecipeDetailPresenter(screen.recipeId, catalog, navigator)`, `IngredientsPresenter(catalog)`
  (on #17: `IngredientsPresenter(catalog, pantry, diagnostics)`).
- [ ] T019 [US1] [cloud] Android presenter tests: in `CatalogPresenterTest.kt`,
  `RecipeDetailPresenterTest.kt` and `IngredientsPresenterTest.kt` build presenters over
  `FixtureLoader.sharedCatalog(fixture, diagnostics)` (or `SharedCatalog(CatalogRepository(CatalogSource { … }, "inline.json"), RecordingDiagnostics())`
  for inline documents); use the shared `RecordingDiagnostics` from T007. Every existing assertion
  keeps its expected values; keep every fixture name in `CatalogPresenterTest.kt`. Add to
  `IngredientsPresenterTest.kt`: "ingredient skips are reported once without the recipe list"
  (`malformed-ingredient.json`; 1 ingredient skip, cascaded recipe skips once each) and the
  `not-json.json` failure equivalent.
- [ ] T020 [US1] [cloud] `android/app/src/test/kotlin/com/homebar/TopLevelNavigationTest.kt`: make
  `launch()` take `start: Destination = Destination.RECIPES` and pass it to `rememberRootState(start)`;
  add "starting at ingredients reports every problem once without recipes": launch at
  `INGREDIENTS`, await an ingredient row, never select Recipes, assert `diagnostics.reports ==
  listOf("recipe skip 40")` (the large catalog's one malformed recipe is at index 40). Keep the
  wait for the first load in `launch()` conditional on the start destination.
- [ ] T021 [US1] [PC] Run `make android-test` (Windows: `cd android && gradlew.bat testDebugUnitTest`);
  fix failures. `allWarningsAsErrors` is on.

**Checkpoint**: US1 complete on both platforms: SC-001 met.

---

## Phase 4: User Story 2 — Returning to a destination is instant (P2)

**Goal**: No loading state after the first read; one read across switches.

**Independent Test**: Ten switches plus a recipe open and close: one read, one set of reports, no
loading frame after the first.

- [ ] T022 [P] [US2] [cloud] iOS: in `ios/HomeBarTests/CatalogFeatureTests.swift` add "a kept
  outcome is applied on appear": build the shared load, `await shared.outcome()`, then
  `store.send(.onAppear) { $0.hasStartedLoading = true; $0.ingredients = …; $0.status = .loaded(…) }`
  with no `receive`. Same in `IngredientsFeatureTests.swift` for `IngredientsFeature`.
- [ ] T023 [P] [US2] [cloud] iOS: in `RootFeatureTests` (in `IngredientsFeatureTests.swift`) add
  "both destinations share one read": counting client over `valid-minimal.json`; send
  `.catalog(.onAppear)`, receive, `.destinationSelected(.ingredients)`, `.ingredients(.onAppear)`
  (state loaded in that step), switch back and forth; assert `reads.value == 1`.
- [ ] T024 [P] [US2] [cloud] Android: add "starts loaded when the shared load has finished" to
  `CatalogPresenterTest.kt`, `IngredientsPresenterTest.kt` and `RecipeDetailPresenterTest.kt`:
  call `catalog.load()` first, then assert the first `awaitItem()` is `Loaded`.
- [ ] T025 [US2] [cloud] `android/app/src/test/kotlin/com/homebar/TopLevelNavigationTest.kt`:
  count reads in `launch()` (`CatalogSource { reads.incrementAndGet(); json }`); restore
  "switching destinations does not re-read the catalog or re-report its problems" (several round
  trips; `assertEquals(1, reads.get())`, `assertEquals(1, diagnostics.reports.size)`); remove the
  `awaitRow(...)` calls that follow a switch back (keep the first-load waits) so rows are asserted
  immediately, and rewrite the `awaitRow` KDoc, which says the returning presenter re-reads.
- [ ] T026 [US2] [cloud] `android/app/src/main/kotlin/com/homebar/RootUi.kt`: replace the KDoc
  paragraph "Presenters restart on return, so the catalog is read again…" with one saying
  presenters restart on return and start in their final state from the shared load
  (`catalog-loading.md`). Comment only.
- [ ] T027 [US2] [Mac] `make ios-test`.  [PC] `make android-test`.

**Checkpoint**: SC-002 and SC-003 met.

---

## Phase 5: User Story 3 — Every screen agrees on one read (P3)

**Goal**: Same outcome everywhere; failure everywhere; no extra reports.

**Independent Test**: A failing catalog puts every reader in its error/unavailable state with one
failure report.

- [ ] T028 [P] [US3] [cloud] iOS: in `RootFeatureTests` add "a failed read fails both destinations
  and is reported once": shared load over `not-json.json` with recording diagnostics; both
  children `.onAppear`; both `.failed(.notJSON)`; `failures.value.count == 1`.
- [ ] T029 [P] [US3] [cloud] Android: add to `RecipeDetailPresenterTest.kt` "a skipped recipe is
  unavailable and adds no report" (one `SharedCatalog` over `one-malformed-entry.json` used by a
  `CatalogPresenter` test run then a detail presenter for the skipped id: `Unavailable`, still 1
  skip recorded); add to `SharedCatalogTest.kt` or a new case in `IngredientsPresenterTest.kt`
  "one failed read fails every reader and is reported once" (one `SharedCatalog` over
  `not-json.json` shared by `CatalogPresenter` and `IngredientsPresenter`; both `Error`;
  1 failure).
- [ ] T030 [US3] [Mac] `make ios-test`.  [PC] `make android-test`.

---

## Phase 6: Polish & cross-cutting

- [ ] T031 [cloud] `docs/reference-slice.md`: under "Added by feature 002" (or a new "Added by
  feature 006" section), add "Sharing one load across screens: `SharedCatalog` (iOS in
  `CatalogClient.swift`, Android `catalog/SharedCatalog.kt`) reads and reports once per process;
  readers take it as an injected dependency and never report catalog problems
  (`specs/002-ingredient-pantry/contracts/catalog-loading.md`)." Update the first pattern bullet
  ("Loading a bundled document behind a dependency boundary") to mention it.
- [ ] T032 [cloud] Search for stale references and fix code comments only:
  `grep -rn "reads the same document\|reads the same file\|already reports\|re-read\|read again" ios android`.
  (Spec documents were updated in the spec commits; do not edit `specs/` here.)
- [ ] T033 [cloud] Cloud gates: `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy`
  and `python3 scripts/verify-commit-order.py origin/main`; both pass.
- [ ] T034 [cloud] If PR #17 is still open when this merges, post research R8's conflict table as a
  comment on PR #17 (ending with the repo's generated-by footer). Update the PR body's "Not
  verified yet" with what ran where.
- [ ] T035 [Mac] [PC] Optional device walk of quickstart step 3 on each platform; record the result
  in the PR. Confirm no screenshot under `docs/screenshots/` needs retaking (research R10).
- [ ] T036 [cloud] Tick every task above in this file in a work-tracking commit (no other file in
  that commit).

---

## Dependencies & Execution Order

- **Phase 1 → Phase 2 → Phase 3 (US1)** strictly. US1 changes constructors, so the Android graph
  and tests only compile once T015–T019 are all done; do them as one commit per platform.
- **US2 (Phase 4)** depends on US1 (the readers' final shape is written in US1; US2 adds the
  proofs and removes the stale waits).
- **US3 (Phase 5)** depends on US1 only; can run alongside US2.
- **Polish** after all stories.
- iOS (T003–T005, T010–T014, T022–T023, T028) and Android (T006–T009, T015–T021, T024–T026, T029)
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
   `feat(ios): one shared catalog load, reported where it loads` (T003–T005, T010–T013, T022–T023, T028),
   `feat(android): one shared catalog load, reported where it loads` (T006–T009, T015–T020, T024–T026, T029),
   `docs: name the shared load in the reference slice` (T031–T032),
   `docs: tick 006 tasks` (T036).
