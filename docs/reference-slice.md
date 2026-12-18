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

## Patterns it demonstrates

- Loading a bundled document behind a dependency boundary (`CatalogClient` / `CatalogRepository`)
- A state layer holding load status and the decoded result, with failures reported rather than
  silently dropped (`CatalogLoadResult`, `DiagnosticsClient` / `Diagnostics`)
- A list and a detail screen driven from that state
- Copy that is contract, asserted verbatim on both platforms by `verify-copy`
- Fixture-driven state-layer tests, one per fixture per platform, enforced by
  `verify-expectations`

### Added by feature 002

- **Multi-branch composition** — two destinations composed at the root with neither resetting
  the other's state: `ios/HomeBar/Sources/App/RootFeature.swift` and
  `android/app/src/main/kotlin/com/homebar/RootPresenter.kt`, with `RootUi.kt` showing how an
  inactive destination leaves composition and has its saved state, scroll position included,
  restored on return. Scroll position stays view state on both platforms (research R10).
- **A debug-only launch affordance** for screenshot capture, compiled out of release on iOS and
  gated on `BuildConfig.DEBUG` on Android: `LaunchArguments.swift`, `RootPresenter.kt`.

### Not yet demonstrated

Feature 002's plan promised three new patterns. Only one arrived, because User Stories 2 and 3
were deferred:

- **Persistence behind a dependency boundary** — belongs to US2 (the pantry). Nothing in the
  repo persists anything yet.
- **Derived filter state** — belongs to US3 (filtering).

Whichever pass builds those must extend this file rather than leave it describing a slice that
no longer represents the codebase.
