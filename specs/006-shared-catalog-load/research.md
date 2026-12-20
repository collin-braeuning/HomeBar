# Research: Load the Catalog Once, Report Problems Where It Loads (006)

Every decision below was read against the code on `main` at `d5ad82c` and against PR #17
(`002-us2-us3-pantry-filtering`, unmerged) as it stood on 2026-12-20. File and line references
are to `main` unless a PR is named.

## What the code does today

| | iOS | Android |
|---|---|---|
| Recipe list | `CatalogFeature` `.onAppear` runs `catalog.load()` in a `.run` effect, reports every skip and any failure, then sends `.loadFinished` (`CatalogFeature.swift:62-84`) | `CatalogPresenter` runs `repository.load()` inside `produceRetainedState`, reports, then publishes (`CatalogPresenter.kt:39-67`) |
| Ingredient list | `IngredientsFeature` `.onAppear` runs its own `catalog.load()` and reports nothing (`IngredientsFeature.swift:40-52`) | `IngredientsPresenter` runs its own `repository.load()` and reports nothing (`IngredientsPresenter.kt:23-28`) |
| Recipe detail | Reads `CatalogFeature.State`; no read of its own | `RecipeDetailPresenter` runs a third `repository.load()` (`RecipeDetailPresenter.kt:53-65`) |
| Read count per launch | 1 if only Recipes is visited, 2 if both | 1 per presenter start: one at launch, one per return to a destination, one per detail opened |
| Reports | Once per launch, only if Recipes appears | Once per start of `CatalogPresenter`, so **again on every return to Recipes** |

The last row on Android is a live defect, not only a cost. Commit `3279343` (2026-12-18) made
inactive destinations leave composition and deleted the `TopLevelNavigationTest` case
"switching destinations does not re-read the catalog or re-report its problems", deferring it to
this issue. Since then each return to Recipes restarts `CatalogPresenter` with its retained value
gone, re-reads the asset and reports every skip again, which `specs/contracts/diagnostics.md`
("Re-entering a screen MUST NOT re-report") forbids. Found by reading; not yet observed in a run.

PR #17 adds a `RetainedStateHolder` keyed by destination to `RootUi.kt`, which should keep
retained values alive across a switch and so hide both the re-read and the re-report for the two
root presenters. It does not change who reports, does not cover `RecipeDetailPresenter`, and does
so by keeping UI-layer retention alive, which the owner asked not to rely on for data problems
(2026-12-18). This feature does not depend on it either way.

## R1 — Where the shared load lives on iOS

**Decision**: A new dependency, `SharedCatalog` (`@Dependency(\.sharedCatalog)`), with two
operations: `outcome()` (async) returns this process's catalog outcome, reading and reporting it
on the first call only; `current()` (synchronous) returns the kept outcome if the read has
already finished, else `nil`. `CatalogFeature` and `IngredientsFeature` each keep their own
`.onAppear` handling and their own state. On `.onAppear` each first asks `current()`: a kept
outcome is applied in the reducer at once (no effect, no loading frame; R5); otherwise the
reducer returns a `.run` effect that awaits `outcome()` and sends `.loadFinished`. `CatalogFeature`
stops reporting; neither feature uses `\.diagnostics` for catalog problems.

**Rationale**: The issue asks for "a shared dependency rather than two independent effects on
iOS". A dependency is the one place that is independent of composition: either feature works,
loads and reports correctly when used alone, which is exactly the case with no coverage today
("ingredients screen without recipes screen"). It is also the same shape as Android (R2), so the
two platforms answer to one contract with the asymmetry confined to the mechanism.

Principle II holds: each reducer still owns the effect that asks for the catalog, and the
dependency is called from that effect, exactly as `CatalogClient.load` is today. Principle V
holds: the dependency is overridable with `withDependencies`, has an unimplemented `testValue`
so a test that forgets to override it fails loudly, and the memoising constructor takes its
`CatalogClient` and `DiagnosticsClient` as arguments so a test builds a fresh one per test.

**Alternatives rejected**:
- *`RootFeature` runs one load and fans the result out to both children as actions.* The most
  TCA-native shape, and it would keep reporting in a reducer. Rejected because it moves the
  dependency on composition up one level rather than removing it: a child used without
  `RootFeature` (a test, a preview, feature 005's single-screen scenarios) never loads; it is
  asymmetric with Android, where no parent presenter owns both destinations; and the issue asks
  for a shared dependency.
- *A `@Shared`/`@SharedReader` key from the Sharing library.* Built for observable shared state
  with persistence strategies; a read-once, report-once value needs none of that, and the
  subscription semantics would make "exactly once" harder to argue, not easier.
- *Keep two reads, have both features report, de-duplicate in `DiagnosticsClient`.* Fixes the
  symptom by giving the log channel memory of what it has seen, which `diagnostics.md` rules
  out by asking each channel to fire once per occurrence; and it keeps two reads.

## R2 — Where the shared load lives on Android

**Decision**: A new class, `SharedCatalog`, constructed once in `HomeBarGraph` from the graph's
`CatalogRepository` and `Diagnostics`, and passed to every presenter that shows catalog content:
`CatalogPresenter`, `RecipeDetailPresenter` and `IngredientsPresenter`. Presenters no longer take
`CatalogRepository`; `CatalogPresenter` no longer takes `Diagnostics`.

**Rationale**: The issue names it ("a cached value in `HomeBarGraph` on Android"). The graph is
built once per process in `HomeBarApplication.onCreate`, so a value it holds lives exactly as long
as FR-001 requires, survives Activity recreation, and dies with the process. It is the existing
manual-DI seam (002 research R5), so tests that build the graph over a fixture
(`TopLevelNavigationTest`) get the shared load for free. R5's four reopen triggers are not hit:
one more construction (well under fifteen), no new scope, nothing built twice, no duplicated
test wiring.

**Alternatives rejected**:
- *Memoise inside `CatalogRepository.load()`.* Turns the pure decoder into a stateful cache and
  would have to report from inside it, which research R2 of feature 002 forbids ("the decoder
  returns skips as data"). Its suite (`CatalogRepositoryTest`) would stop being a decoder suite.
- *Keep retained state alive for longer* (PR #17's `RetainedStateHolder`, or reverting
  `3279343`'s unplaced-layout trick). Fixes a data problem by keeping UI alive, which the owner
  ruled out on 2026-12-18; leaves reporting in `CatalogPresenter`; leaves the detail read.
- *A `StateFlow<CatalogLoadResult?>` started by an application-scoped coroutine at launch.*
  Equivalent in effect, but starts the read before any screen asks (contradicting the spec's
  clarification on when the read starts) and needs an application `CoroutineScope` in the graph,
  which nothing else needs yet.

## R3 — Load-once mechanics and concurrency

**iOS decision**: `SharedCatalog.loadingOnce(client:diagnostics:)` holds a private `actor` with
one optional `Task<CatalogOutcome, Never>`, and a `LockIsolated<CatalogOutcome?>` for the kept
outcome. The first caller of `outcome()` creates the task with `Task.detached` (so the read is
not isolated to the actor and is not cancelled with the calling effect); every caller, first or
later, awaits that task's value. The task body calls `client.load()`, reports every ingredient
skip, then every recipe skip (today's order), or the failure, stores the outcome in the kept
cell, and only then returns it. `current()` reads the kept cell. `CatalogOutcome` is
`Result<CatalogLoadResult, CatalogError>`; a non-`CatalogError` throw maps to `.unreadable`, as
today.

**Android decision**: `SharedCatalog` holds a `Mutex` and a `@Volatile` cached
`CatalogLoadResult?`. `suspend fun load()` returns the cached value if present; otherwise it takes
the mutex, re-checks, and runs
`withContext(ioDispatcher + NonCancellable) { cached ?: repository.load().also { report(it); cached = it } }`.
Caching and reporting happen inside the non-cancellable block, so a caller cancelled mid-read
(its presenter left composition) cannot discard a finished read: `withContext` may still throw
`CancellationException` to that caller on return, but the value is already kept and reported, and
the next caller returns it without reading. `val current: CatalogLoadResult?` exposes the cached
value synchronously for R5. `ioDispatcher` is a constructor parameter defaulting to
`Dispatchers.IO`.

**Rationale**: FR-007's three obligations (concurrent askers share one read; a started read
completes and is kept; nothing is read twice) each have a failure mode that a naive memo misses:
a check-then-set race, or a cancelled first caller whose read is thrown away and repeated. Both
mechanisms are standard-library only; no new dependency on either platform.

**Alternatives rejected**: iOS `OSAllocatedUnfairLock` around a synchronous load (blocks a
cooperative thread for the whole read); Android `lazy(SYNCHRONIZED)` (blocks the main thread if
first touched there, and `CatalogRepository.load()` is blocking I/O); Android
`CompletableDeferred` owned by an application scope (needs that scope; see R2).

## R4 — Reporting moves to the load site, and stays in the state layer

**Decision**: The shared load reports. `specs/contracts/diagnostics.md` keeps "reported by the
state layer, never by the decoder" and gains the clarification that the state layer's one catalog
report is made at the shared load, never by an individual screen. Report order inside the load is
unchanged from `CatalogFeature`/`CatalogPresenter` today: ingredient skips, then recipe skips; a
failure is reported before the outcome is returned, so before any reader can publish an error
state (diagnostics.md, Ordering).

**Rationale**: The shared load is the state layer's catalog effect, shared by every reader rather
than owned by one; it sits above the pure decoder, so research R2 of feature 002 (decoder returns
skips as data; tests assert from returned values) is untouched. Reporting there makes "exactly
once" a property of one object with one test, instead of a property of screen composition.

No `schemaVersion` bump: `diagnostics.md` is unversioned prose, and nothing it fixes about what a
channel carries, its privacy annotation or its ordering changes.

## R5 — Removing Android's loading flash on return

**Decision**: Each Android reader derives its catalog result with
`produceState(initialValue = catalog.current) { if (value == null) value = catalog.load() }`
instead of `produceRetainedState` with a re-entry guard. `RecipeDetailPresenter` derives its
`Resolution` from that result with `remember(result, recipeId)`.

On iOS a *return* already never reloads, because both features' state lives under `RootFeature`
for the whole launch. A *first* entry does: today the Ingredients tab's first appearance after
Recipes has loaded starts its own read and shows its loading state until it finishes. After this
feature, `.onAppear` applies `sharedCatalog.current()` in the reducer when it is non-`nil`, so the
first render of that tab is already loaded. Reading a kept in-memory value is not a side effect in
Principle II's sense (no persistence, network or timer), in the same way TCA reducers read
`\.uuid` or `\.date` synchronously; the read itself stays in an effect.

**Rationale**: A presenter that restarts after the read has finished reads `current` on its first
composition and returns its loaded, empty or error state on the first frame (FR-006, SC-003).
Retention becomes unnecessary for the catalog, so the "retained and unkeyed" workaround and its
long comments go away: the cache now lives at the data boundary, not in UI retention (owner,
2026-12-18). Before the read finishes, `current` is `null` and the presenter shows Loading
exactly as today (FR-007), so every existing `assertEquals(Loading, awaitItem())` still holds.

`IngredientsPresenter` on PR #17 also keeps filter criteria with `rememberRetained`; that is view
state the spec requires to outlive a switch (002 FR-016), and stays as it is.

## R6 — Tests, and keeping `verify-expectations` meaningful

**Decision**:
1. **State-layer suites drive the real shared load.** `CatalogFeatureTests`, `IngredientsFeatureTests`
   and `RootFeatureTests` set `$0.sharedCatalog = FixtureLoader.sharedCatalog(fixture:, diagnostics:)`,
   which builds `SharedCatalog.loadingOnce` over the fixture with recording diagnostics.
   `CatalogPresenterTest`, `IngredientsPresenterTest` and `RecipeDetailPresenterTest` construct
   `SharedCatalog(CatalogRepository(FixtureLoader.fixtures(), fixture), diagnostics)`. Every
   existing assertion about state and about reports keeps its expected values, and both suites
   named by `verify-expectations.py` still mention every fixture.
2. **A shared-load suite per platform**: `SharedCatalogTests` (iOS, in `CatalogClientTests.swift`)
   and `SharedCatalogTest.kt` (Android): one read for many concurrent askers (a counting client or
   source); reports exactly once for `malformed-ingredient.json`, `one-malformed-entry.json` and a
   failing fixture; nothing reported for `valid-minimal.json`; a failure is kept and returned to a
   later asker without a read; failure reported before the outcome is returned; a cancelled first
   asker leaves the value kept and reported once.
3. **Recipes-absent tests** (the issue's missing case, FR-010a): iOS, an `IngredientsFeature`
   `TestStore` alone over `malformed-ingredient.json` records the ingredient skip (and the cascaded
   recipe skips) exactly once, with no `CatalogFeature` anywhere; Android, the same through
   `IngredientsPresenter` alone, and a `TopLevelNavigationTest` case that starts the real root at
   `Destination.INGREDIENTS` and never selects Recipes.
4. **Switch tests** (FR-010b): restore `TopLevelNavigationTest`'s deleted case, now counting reads
   through the `CatalogSource` lambda as well as reports: 1 read and 1 report after several round
   trips. iOS: `RootFeatureTests` asserts 1 read after both children appear and the destination
   switches.
5. **No-loading-on-entry tests** (FR-010c): Android presenter tests that call `catalog.load()`
   first and assert the presenter's first emission is Loaded (recipe list, ingredient list,
   detail). In `TopLevelNavigationTest`, drop the `awaitRow` waits that were added for the reload
   and assert the returning rows immediately after the switch. iOS: `CatalogFeatureTests` and
   `IngredientsFeatureTests` cases that await `outcome()` first, then send `.onAppear` and assert
   the loaded status in that same step with no effect to receive.

**Rationale**: Keeping the per-fixture state-layer suites on the real shared load proves FR-010e
with no new test data, and means `CatalogFeatureTests`' and `CatalogPresenterTest`'s existing
report assertions now prove that the shared load reports, rather than that the screen does.

## R7 — iOS file placement

**Decision**: `SharedCatalog` and its `DependencyKey`/`DependencyValues` extension go at the end of
`ios/HomeBar/Sources/Catalog/CatalogClient.swift`; `SharedCatalogTests` goes at the end of
`ios/HomeBarTests/CatalogClientTests.swift`; the fixture helper goes in
`ios/HomeBarTests/FixtureLoader.swift`. No new iOS files.

**Rationale**: `HomeBar.xcodeproj` is committed and lists every file explicitly; a new Swift file
needs `xcodegen generate` (Mac only) or a hand edit of `project.pbxproj`, and PRs #15 and #17 both
add `project.pbxproj` entries, so a new file is a guaranteed merge conflict in a generated file.
`CatalogClient.swift` is already the catalog's data boundary (client plus decoder). If a reviewer
prefers its own file, moving it is a pure relocation with an `xcodegen generate` on the Mac.

Android has no project file; `android/app/src/main/kotlin/com/homebar/catalog/SharedCatalog.kt`
and `android/app/src/test/kotlin/com/homebar/catalog/SharedCatalogTest.kt` are new files.

## R8 — Merge order with in-flight work

**Decision**: The feature is planned to land in **either order** relative to PR #17. The
recommended order is **#17 first, then 006**, because #17 is larger, already reviewed in part, and
006's changes to the shared files are small and mechanical to re-apply. 006's spec commits (this
PR) touch no file #17 touches except `.specify/feature.json` (each feature branch rewrites it) and
one paragraph of `specs/002-ingredient-pantry/research.md` (R10; #17 edits R6 only).

Expected conflicts when **#17 lands first** (006 implementation merges `main` before coding):

| File | #17's change | What 006 does on top |
|---|---|---|
| `ios/.../IngredientsFeature.swift` | `.onAppear` becomes `.merge(catalog load, pantry observe)`; adds `@Dependency(\.pantry)`, `\.diagnostics` | Replace only the catalog `.run` inside the `.merge` with `sharedCatalog.outcome()`; swap `\.catalog` for `\.sharedCatalog`; keep `\.diagnostics` (pantry channels) |
| `android/.../IngredientsPresenter.kt` | Constructor `(repository, pantry, diagnostics)`; catalog `produceRetainedState` kept | Constructor `(catalog: SharedCatalog, pantry, diagnostics)`; catalog result via R5; pantry and criteria code untouched |
| `android/.../HomeBarGraph.kt` | Adds `pantry` parameter; `IngredientsPresenter(repository, pantry, diagnostics)` | Add `val catalog = SharedCatalog(repository, diagnostics)`; pass `catalog` |
| `android/.../TopLevelNavigationTest.kt` | `HomeBarGraph(..., FakePantryRepository())`; new filters round-trip test | Keep #17's test; add 006's tests; remove `awaitRow` waits only where 006 makes them unnecessary |
| `IngredientsFeatureTests.swift`, `IngredientsPresenterTest.kt` (and `CatalogFeatureTests.swift`, `LaunchArgumentsTests.swift`, whose overrides #17 leaves as on `main`) | Many new tests building stores/presenters with `\.catalog`/`CatalogRepository` | Change each construction to the shared-load helper (mechanical) |
| `android/.../RootUi.kt` | `RetainedStateHolder`; comment edit | Replace the "Presenters restart on return, so the catalog is read again…" sentence only |
| `docs/reference-slice.md` | Adds pantry/filter patterns | Add the shared-load pattern bullet |

Expected conflicts when **006 lands first**: the same files from #17's side; #17 then resolves by
building its `IngredientsFeature`/`IngredientsPresenter` on `sharedCatalog` instead of
`catalog`/`repository`. The plan comment on issue #6 tells the implementer to post this table on
PR #17 if 006 merges first.

Other open PRs: **#18** (`003-ui-components`, stacked on #17) touches the same Ingredients files
and inherits #17's resolution. **#15** (004 match engine) adds pure engine code and a
`project.pbxproj` entry; no conflict with 006 (R7 avoids `project.pbxproj`); its later UI work
should read the catalog through the shared load. **#21** (005 screenshots) builds stores and
graphs from scenario inputs; after 006 it injects a `SharedCatalog` over the scenario's catalog
source, and a `pending` source still produces the loading state. **#16** (Duo screenshot script)
no conflict.

## R9 — What changes in feature 002's documents

**Decision**: Three spec-content edits outside this feature's folder, all made in this PR's spec
commits so they precede any code (merge gate 7):
1. New `specs/002-ingredient-pantry/contracts/catalog-loading.md`: the rule (FR-009).
2. `specs/002-ingredient-pantry/research.md` R10: the accepted-cost paragraph now says feature 006
   removes it and how.
3. `specs/contracts/diagnostics.md`: one sentence in "Substitutability" and one in "Required
   coverage" point to the rule.

**Rationale**: The issue asks for (1). (2) is the record the task brief and R10 itself call for
("until both destinations share one catalog load"). (3) prevents the shared contract from reading
as if a screen reports. Each is an explicit instruction under issue #6, not a side effect
(Constitution, Agent conduct).

## R10 — Merge gate 6 screenshots

**Decision**: No screenshots retaken. No screen's rendering, copy or layout changes; the only
visible difference is a loading frame that no longer appears on Android, which no committed
screenshot shows.

**Rationale**: Gate 6 asks for screenshots that match the screens they document; they still do.
Recorded as unverified until a reviewer agrees (decisions.md, Not verified yet).
