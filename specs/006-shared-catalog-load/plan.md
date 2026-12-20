# Implementation Plan: Load the Catalog Once, Report Problems Where It Loads

**Branch**: `006-shared-catalog-load` | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/006-shared-catalog-load/spec.md`

## Summary

Replace every screen's own read of the bundled catalog with one shared load per process that
reads once, reports the read's problems once, keeps the outcome, and hands it to every reader.

- **iOS**: a `SharedCatalog` dependency (`\.sharedCatalog`) with `outcome()` (async, reads and
  reports on first call) and `current()` (synchronous view of the kept outcome).
  `CatalogFeature` and `IngredientsFeature` ask it from their `.onAppear`; `CatalogFeature`
  stops reporting. Appended to `CatalogClient.swift` so no Xcode project change is needed.
- **Android**: a `SharedCatalog` class held once by `HomeBarGraph`, with `suspend load()` and a
  `current` property. `CatalogPresenter`, `RecipeDetailPresenter` and `IngredientsPresenter` take
  it instead of `CatalogRepository`; `CatalogPresenter` stops reporting. Presenters derive their
  result with `produceState(initialValue = catalog.current)`, which removes the loading flash on
  return and the retained-state workaround.
- **Documents**: the rule in `specs/002-ingredient-pantry/contracts/catalog-loading.md`, one
  sentence each in `specs/contracts/diagnostics.md` and 002 research R10, the reference slice,
  and the stale comments in `RootUi.kt` and `TopLevelNavigationTest.kt`.

The decoders (`CatalogClient`, `CatalogRepository`), the diagnostics channels, every screen's
rendering, and every action and state shape stay as they are.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency complete, warnings as errors); Kotlin with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture 1.27.0 (`ComposableArchitecture`,
`Dependencies`, `ConcurrencyExtras`' `LockIsolated`). Android — Circuit (presenters,
`presenterTestOf`/`test`), kotlinx.coroutines (`Mutex`, `NonCancellable`), Turbine via Circuit's
test helpers. No new dependency on either platform.

**Storage**: None. The catalog is a bundled read-only asset; nothing persisted.

**Testing**: iOS — Swift Testing + TCA `TestStore` (`make ios-test`, Mac). Android — JUnit4,
Circuit `test {}` with Turbine, Robolectric for `TopLevelNavigationTest` (`make android-test`, PC).

**Target Platform**: iOS 27.1+; Android (existing minSdk; Robolectric tests at SDK 35)

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: One catalog read per process (today up to one per presenter start on
Android, two per launch on iOS). No measurable latency target: the asset is 30 KB.

**Constraints**: No change to what the person sees except the removed loading flash (FR-011);
merge gate 7 ordering (all `specs/` commits before platform code); no `project.pbxproj` edit
(research R7).

**Scale/Scope**: 2 new types (one per platform), 5 readers changed (2 iOS, 3 Android), 1 graph,
about 8 test files touched, 3 spec documents outside this folder.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design: still passes.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, plan, research, data model, contracts and quickstart committed in their own commits before any code; 002 contract and research edits are in those commits too. | Pass |
| **II. Unidirectional state flow** — "Side effects … MUST be expressed as effects owned by the state layer" | Each reducer/presenter still owns the effect that asks for the catalog; the shared load is called from that effect, as `CatalogClient.load`/`CatalogRepository.load` are today. The synchronous `current` read is an in-memory value, not I/O (research R5). No view changes. | Pass |
| **III. Platform-native with contract parity** | Same obligations S1–S8 on both platforms (`contracts/shared-catalog.md`); mechanism native to each (TCA dependency, Circuit graph-held object); asymmetry documented. | Pass |
| **IV. Offline-first** — bundled catalog "MUST NOT be written to, migrated at runtime, or synced" | Read only; kept in memory; no network. | Pass |
| **V. Tested at the state layer** — "Every state transition MUST have a test on both platforms"; "Every dependency … MUST be injectable" | New suites for the shared load; recipes-absent, switching, entry-after-read and concurrency tests on both platforms; state-layer suites drive the real shared load over fixtures. iOS `SharedCatalog` is a `DependencyKey` with an unimplemented `testValue`; Android `SharedCatalog` is a constructor parameter of every reader. | Pass |
| **VI. Reference slice** | The shared load becomes part of the reference slice's "loading a bundled document" pattern; `docs/reference-slice.md` updated (task T031). Deviation: iOS type appended to an existing file rather than its own file (research R7), recorded here. | Pass (deviation justified) |
| **VII. Ship narrow and finished** | Both platforms in one PR; no screen changes, so empty/error/accessibility/adaptive states untouched. | Pass |
| Gate 1 transitions tested | See V. | Pass |
| Gate 2 match fixtures | Not touched. | N/A |
| Gate 3 both platforms | Yes. | Pass |
| Gate 4 spec reflects behaviour | Spec written first; quickstart step 4 checks it. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | No screen's rendering changes; existing screenshots stay current (research R10). | Pass (unverified; see decisions.md) |
| Gate 7 commit order | Spec commits first; `decisions.md` is classified as specification content by `verify-commit-order.py` (any `.md` under `specs/` that is not `tasks.md` or `checklists/`), so it MUST NOT be edited after the first code commit without a `Gate-7: spec-correction` trailer and reason. | Pass |
| Agent conduct — no spec edits as a side effect | The 002 contract, 002 research and diagnostics edits are what issue #6 asks for, made as spec commits of this feature. | Pass |

No violations; Complexity Tracking is empty.

## Project Structure

### Documentation (this feature)

```text
specs/006-shared-catalog-load/
├── spec.md
├── plan.md                    # this file
├── research.md                # R1–R10
├── data-model.md              # shared-load lifecycle; readers
├── quickstart.md
├── contracts/
│   └── shared-catalog.md      # per-platform interface, obligations S1–S8
├── checklists/
│   └── requirements.md
├── decisions.md
└── tasks.md

specs/002-ingredient-pantry/contracts/catalog-loading.md   # the rule (new)
specs/002-ingredient-pantry/research.md                     # R10 paragraph amended
specs/contracts/diagnostics.md                              # two sentences amended
```

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── Catalog/CatalogClient.swift          # + CatalogOutcome, SharedCatalog, DependencyKey
├── Catalog/CatalogFeature.swift         # reads \.sharedCatalog; no reporting
└── Ingredients/IngredientsFeature.swift # reads \.sharedCatalog
ios/HomeBarTests/
├── FixtureLoader.swift                  # + sharedCatalog(fixture:diagnostics:)
├── CatalogClientTests.swift             # + SharedCatalogTests
├── CatalogFeatureTests.swift            # store helper uses the shared load
├── IngredientsFeatureTests.swift        # store helper uses the shared load; RootFeatureTests
└── LaunchArgumentsTests.swift           # dependency override only

android/app/src/main/kotlin/com/homebar/
├── HomeBarGraph.kt                      # + val catalog = SharedCatalog(...)
├── RootUi.kt                            # comment only
├── catalog/SharedCatalog.kt             # new
├── catalog/CatalogPresenter.kt          # takes SharedCatalog; no reporting
├── catalog/RecipeDetailPresenter.kt     # takes SharedCatalog
└── ingredients/IngredientsPresenter.kt  # takes SharedCatalog
android/app/src/test/kotlin/com/homebar/
├── TopLevelNavigationTest.kt            # restored re-read test, recipes-absent test
├── catalog/FixtureLoader.kt             # + sharedCatalog(fixture, diagnostics)
├── catalog/RecordingDiagnostics.kt      # new, shared by catalog tests
├── catalog/SharedCatalogTest.kt         # new
├── catalog/CatalogPresenterTest.kt
├── catalog/RecipeDetailPresenterTest.kt
└── ingredients/IngredientsPresenterTest.kt

docs/reference-slice.md                  # + shared-load pattern
```

**Structure Decision**: Existing two-codebase layout; the shared load lives in each platform's
catalog package, which is the reference slice for loading a bundled document.

## Merge order and expected conflicts

Full table in [research R8](research.md#r8--merge-order-with-in-flight-work). Summary:

- **Recommended: PR #17 merges first**, then `main` is merged into this branch (merge, not
  rebase; no force-push) before the first code commit, and the readers are written against #17's
  `IngredientsFeature`/`IngredientsPresenter`.
- **If this feature merges first**, post research R8's table on PR #17 so its author re-points
  `IngredientsFeature`/`IngredientsPresenter` and their tests at the shared load.
- Conflicting files either way: `IngredientsFeature.swift`, `IngredientsPresenter.kt`,
  `HomeBarGraph.kt`, `TopLevelNavigationTest.kt`, `IngredientsFeatureTests.swift`,
  `IngredientsPresenterTest.kt`, `RootUi.kt` (comment), `docs/reference-slice.md`,
  `.specify/feature.json`.
- PR #18 inherits #17's resolution; PR #15 and PR #16 do not conflict; PR #21 (005) must inject
  the shared load in its scenario loaders.

## Complexity Tracking

None.
