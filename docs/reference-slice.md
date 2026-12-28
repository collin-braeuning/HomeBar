# The reference slice

Constitution Principle VI: *"Each platform MUST maintain exactly one exemplar feature slice,
marked as such in the repository, that every subsequent slice copies in structure."*

This file is that mark. It did not exist before feature 002 — the principle was written in the
constitution, cited in 001's and 002's plans, and never implemented, so for two features the
exemplar every slice was told to copy was unmarked and had to be inferred. Recording that here
because "a stale exemplar is a defect" and an absent one is worse.

## Where it is

**iOS** — `ios/HomeBar/Sources/Catalog/`, with its tests in `ios/HomeBarTests/`.
**Android** — `android/app/src/main/kotlin/com/homebar/catalog/`, tests under
`android/app/src/test/kotlin/com/homebar/catalog/`.

Copy these for structure: file layout, naming, how state is modelled, where the dependency
boundary sits, and how tests are organised.

## Coding style

- **Model a closed set of states as an enum, never as a `String`.** This covers statuses, kinds,
  modes and categories, in state, function parameters and view inputs. Turn the value into words
  only where it is drawn or announced.
  - Fixed values with a wire or storage form: back the enum with a string (Swift
    `enum X: String`, Kotlin `enum class X(val wire: String)`). Example: `IngredientCategory`.
  - Values that carry data: use associated values in Swift and a `sealed interface` in Kotlin.
    Example: `NearMiss` (`MatchCopy.swift`, `NearMiss.kt`).
  - Keep display copy out of raw values. It lives in `Copy` or `strings.xml`, where
    `verify-copy` checks it.
  - `String` is right for open text: names, search queries, measures, diagnostic reasons.

## Patterns it demonstrates

- Loading a bundled document behind a dependency boundary (`CatalogClient` / `CatalogRepository`),
  read once per process by a shared load that every screen takes (`SharedCatalog`)
- A state layer holding load status and the decoded result, with failures reported rather than
  silently dropped (`CatalogLoadResult`, `DiagnosticsClient` / `Diagnostics`)
- A list beside a detail, or one at a time, driven from one selection in that state. The platform's own
  container picks the layout and the view reports how many panes show, so the state layer can apply
  the rules that depend on it: `CatalogSplitView.swift` (`NavigationSplitView`) and `CatalogUi.kt`
  (`ListDetailPaneScaffold`); why: 019 research R1 to R5
- Copy that is contract, asserted verbatim on both platforms by `verify-copy`
- Fixture-driven state-layer tests, one per fixture per platform, enforced by
  `verify-expectations`

### Added by feature 002

- **Multi-branch composition** — two destinations composed at the root with neither resetting
  the other's state: `ios/HomeBar/Sources/App/RootFeature.swift` and
  `android/app/src/main/kotlin/com/homebar/RootPresenter.kt`. Scroll position stays view state on
  both platforms (SHL-005; why: 002 research R10). `RootUi.kt` is the one to copy, and it holds departed-destination
  state in **two** nested holders deliberately: a `SaveableStateHolder` for what should come back
  after process death (scroll position), and a `RetainedStateHolder` nested inside it for what
  should come back only within a session and be lost with the process (filter criteria, PAN-034).
  Picking the wrong one of those two is the bug Phase 7 existed to fix, so copy the nesting, not
  just the outer holder.
- **A debug-only launch affordance** for screenshot capture, compiled out of release on iOS and
  gated on `BuildConfig.DEBUG` on Android: `LaunchArguments.swift`, `RootPresenter.kt`.

### Added by User Stories 2 and 3

Both patterns the plan promised and the earlier draft of this file recorded as missing are now
built. That draft said "nothing in the repo persists anything yet", which stopped being true when
US2 merged; it is corrected here rather than left standing, because Principle VI calls a stale
exemplar a defect.

- **Persistence behind a dependency boundary** — `ios/HomeBar/Sources/Pantry/` (`PantryClient`,
  `PantryStore`, `PantryRecord` over SwiftData) and
  `android/app/src/main/kotlin/com/homebar/pantry/` (`PantryRepository` over a Room
  `PantryDao`/`PantryDatabase`/`PantryEntity`). The shape to copy is that the store is reached
  only through the client or repository, never directly from a feature, so the state layer can be
  tested without a database. Coverage of it is gated per row: PAN-058 in `specs/areas/pantry.md`
  holds P1–P14 and `verify-expectations.py` fails if either platform's store suite stops naming one.
  The recipe-preferences store (`Preferences/` on iOS, `preferences` on Android) is the second
  instance of the pattern, with its rows in REC-062 (`specs/areas/recipes.md`).
- **Derived filter state** — `ios/HomeBar/Sources/Ingredients/IngredientFilter.swift` and
  `android/.../ingredients/IngredientFilter.kt`, applied in `IngredientsFeature.swift` and
  `IngredientsPresenter.kt`. The criteria are the stored state and the visible list is derived
  from them on each change; the filtered list is never itself stored, so the two cannot disagree.

### Added by feature 006

- **Sharing one load across screens** — `SharedCatalog` (iOS in `CatalogClient.swift`, Android in
  `catalog/SharedCatalog.kt`) reads and reports once per process and keeps the outcome. Readers
  take it as an injected dependency, start from the kept outcome when there is one, and never
  report catalog problems. The rules are SHL-012 to SHL-020 in `specs/areas/app-shell.md`.

### Added by feature 004

- **State derived from two sources** — the match groups come from the catalog and the owned set:
  `CatalogFeature.State.match` on iOS (a computed property) and `CatalogPresenter.kt` on Android
  (`remember(catalog, owned)`). Each source is observed on its own and is optional until it
  arrives, the result is `nil`/`null` until both have, and it is never stored. A failed read of
  one source sets a notice and leaves the other source's content usable.

### Added by feature 021

- **A drink's look, from data to drawing** — the catalog holds a glass, a garnish and one color per
  recipe (CAT-061 to CAT-064). `Shades` (`Catalog/Shades.swift`, `catalog/Shades.kt`) works every other
  color out from that one, checked against `shade-cases.json` on both platforms, and `DrinkDrawing`
  (`Drawing/`, `drawing/`) puts any glass and garnish together. Cards and the recipe screen take both from
  the recipe's look. No view names a drink, a pair or a color value.

### A caveat worth copying

The pantry slice is the exemplar for persistence, but note what it does **not** yet settle: both
platforms open the store on the path to first paint (`PantryClient.liveValue` is a `static let`
resolved inside `reduce`; Room is reached the same way). At schema version 1 there is no
migration, so 002's SC-001a holds — but a version 2 would put one there (SHL-051; app-shell lists
it under "Not built yet"). That question is open as **T111** in
`specs/002-ingredient-pantry/tasks.md`. Copy the boundary; do not copy the assumption that opening
the store is free.
