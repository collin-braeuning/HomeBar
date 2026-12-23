# Contract: The Shared Catalog Load (006)

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) |
**Rule**: [`specs/002-ingredient-pantry/contracts/catalog-loading.md`](../../002-ingredient-pantry/contracts/catalog-loading.md) |
**Research**: [R1–R5](../research.md)

The rule lives in feature 002's contracts, where the catalog format and the pantry live, so that
the next feature to read the catalog finds it beside them. This document is the per-platform
interface that implements it. The obligations are identical on both platforms; the mechanism is
each platform's own (Principle III, and the TCA/Circuit asymmetry the constitution records).

## Obligations (both platforms)

| # | Obligation | Spec |
|---|---|---|
| S1 | The decoder is called at most once per shared-load instance, however many askers and however they interleave. | FR-001, FR-007 |
| S2 | Every ingredient skip, then every recipe skip, or the one catalog failure, is reported exactly once per instance, before the outcome is returned to any asker. | FR-002, FR-004 |
| S3 | Askers that arrive while the read is in progress wait for it; none starts another. | FR-007 |
| S4 | A read once started completes, is reported and is kept even if every asker goes away. | FR-007 |
| S5 | The outcome (success or failure) is kept for the life of the instance; a later asker gets it with no read and no report. | FR-008 |
| S6 | The synchronous view returns the kept outcome or nothing, and never starts a read. | FR-006 |
| S7 | Production holds exactly one instance per process; tests build one per test. | FR-001, Edge Cases |
| S8 | No reader calls the decoder or reports catalog problems. | FR-003 |

## iOS

File: `ios/HomeBar/Sources/Catalog/CatalogClient.swift` (appended; research R7).

```swift
/// A successful read, or the catalog-level failure. Same cases the features already handle.
typealias CatalogOutcome = Result<CatalogLoadResult, CatalogError>

/// The process's one catalog read (specs/002-ingredient-pantry/contracts/catalog-loading.md).
struct SharedCatalog: Sendable {
  /// The kept outcome if the read has finished; `nil` otherwise. Never starts a read. (S6)
  var current: @Sendable () -> CatalogOutcome?
  /// The outcome. The first call reads and reports; every call returns the same value. (S1–S5)
  var outcome: @Sendable () async -> CatalogOutcome
}

extension SharedCatalog {
  /// Memoising implementation over a pure client. Reports through `diagnostics` once.
  static func loadingOnce(client: CatalogClient, diagnostics: DiagnosticsClient) -> SharedCatalog
}

extension SharedCatalog: DependencyKey {
  static let liveValue = SharedCatalog.loadingOnce(client: .liveValue, diagnostics: .liveValue)
  /// Unimplemented: a test that reaches the catalog without overriding this fails. (S7)
  static let testValue: SharedCatalog
}

extension DependencyValues {
  var sharedCatalog: SharedCatalog { get set }
}
```

Reader pattern (both features):

```swift
case .onAppear:
  guard !state.hasStartedLoading else { return .none }
  state.hasStartedLoading = true
  if let kept = sharedCatalog.current() {
    state.apply(kept)              // same code the .loadFinished case runs
    return .none                   // (IngredientsFeature still returns its pantry effect)
  }
  return .run { [sharedCatalog] send in
    await send(.loadFinished(await sharedCatalog.outcome()))
  }
```

`CatalogFeature.Action.loadFinished` already carries `Result<CatalogLoadResult, CatalogError>`.
`IngredientsFeature.Action.loadFinished` carries `Result<[Ingredient], CatalogError>`; it sends
`outcome.map(\.ingredients)`. Neither action changes shape.

## Android

File: `android/app/src/main/kotlin/com/homebar/catalog/SharedCatalog.kt` (new).

```kotlin
/** The process's one catalog read (specs/002-ingredient-pantry/contracts/catalog-loading.md). */
class SharedCatalog(
  private val repository: CatalogRepository,
  private val diagnostics: Diagnostics,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
  /** The kept result if the read has finished; null otherwise. Never starts a read. (S6) */
  val current: CatalogLoadResult?

  /** The result. The first call reads and reports; every call returns the same value. (S1–S5) */
  suspend fun load(): CatalogLoadResult
}
```

`load()` runs the read, the reporting and the caching inside
`withContext(ioDispatcher + NonCancellable)` under a `Mutex` (research R3). `HomeBarGraph` takes
it as a defaulted parameter, `val catalog: SharedCatalog = SharedCatalog(CatalogRepository(catalogSource), diagnostics)`,
and passes it to every reader's constructor. `HomeBarApplication.rebuildGraph` (debug launches)
passes the current graph's `catalog` to the new one, so a rebuilt graph never reads again (S7).

Reader pattern (all three presenters):

```kotlin
val result by produceState(initialValue = catalog.current) {
  if (value == null) value = catalog.load()
}
// null -> Loading; Failed -> Error (detail: Unavailable); Loaded -> as today
```

Constructor changes:

| Presenter | Before (main) | After |
|---|---|---|
| `CatalogPresenter` | `(repository, diagnostics, navigator, startRecipeId)` | `(catalog, navigator, startRecipeId)` |
| `RecipeDetailPresenter` | `(recipeId, repository, navigator)` | `(recipeId, catalog, navigator)` |
| `IngredientsPresenter` | `(repository, pantry, diagnostics, initialCriteria)` | `(catalog, pantry, diagnostics, initialCriteria)` |

## Required coverage

Each platform's suites MUST assert, in addition to every existing per-fixture expectation:

- **Shared-load suite**: S1 with at least three concurrent askers and a counting decoder; S2 for
  `malformed-ingredient.json` (1 ingredient skip plus its cascaded recipe skips, each once),
  `one-malformed-entry.json` (1 recipe skip) and `not-json.json` (1 failure); nothing reported for
  `valid-minimal.json`; S5 for a failure; S6 before and after the read; S4 (cancel the first
  asker mid-read, then a second asker gets the kept value, with one read and one report).
- **Recipes absent**: the ingredient list's state layer alone, over `malformed-ingredient.json`,
  reports the ingredient skip exactly once. Android also through the real root started at
  Ingredients with Recipes never selected.
- **Switching**: one read and one set of reports across 10 destination switches plus opening and
  closing a recipe.
- **Entry after the read**: a reader started after the read finished presents its final state
  first (Android: first emission; iOS: the `.onAppear` step itself).
