# Implementation Plan: Recipe Catalog Browsing

**Branch**: `001-recipe-catalog-browsing` | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-recipe-catalog-browsing/spec.md`

## Summary

Ship the bundled cocktail catalog as a browsable list with recipe detail, adapting between one
and two panes as display width and device posture change. Each platform decodes the same JSON
contract into its own native state layer — a TCA reducer on iOS, a Circuit presenter on Android
— with no shared code and no network. Parity is enforced mechanically: a byte-for-byte diff of
the two shipped copies, and a shared fixture suite both platforms must satisfy identically.

This is the project's **reference slice** (Principle VI). Its structure will be copied by every
later feature, so it is scoped for correctness rather than speed.

## Technical Context

**Language/Version**: Swift 6 (language mode 6, toolchain 6.4) · Kotlin 2.4.21

**Primary Dependencies**: The Composable Architecture 1.27.0 (iOS) · Circuit 0.40.0, Compose BOM
2026.12.00, `material3-adaptive` 1.3.0, `androidx.window` 1.5.0 (Android; research R3 corrected
2026-12-20)

**Storage**: Read-only JSON in the app bundle. No database, no cache, no network. SwiftData and
Room are explicitly deferred — nothing in this slice mutates.

**Testing**: Swift Testing + TCA `TestStore` (iOS) · JUnit4 + Circuit `presenterTestOf` + Turbine
(Android). No automated snapshot testing — see research R4.

**Target Platform**: iOS 27.1+ · Android API 31+, compiled against 37.2

**Project Type**: Two independent native mobile apps sharing a specification, not a codebase

**Performance Goals**: Catalog visible within 1 second of launch, from bundle, offline (SC-001)

**Constraints**: Fully offline. Layout responds to window size and posture only — never device
identity or hardcoded dimensions. No content beneath a hinge division or hardware occlusion.

**Scale/Scope**: ~24 bundled recipes · 2 screens (list, detail) · 2 window size classes

## Constitution Check

*GATE: evaluated against constitution v2.0.0 for US1 and US2; re-evaluated against v3.0.0 for
User Story 3 on 2026-12-20 — see "User Story 3" below.*

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS** | Spec merged before implementation. The earlier skeleton gap stays sealed in its own commit. |
| II — Unidirectional State Flow | **PASS** | TCA reducer and Circuit presenter own all state; views are functions of it. |
| III — Platform-Native With Contract Parity | **PASS** | No shared binary. Each platform uses its own adaptive API (research R3). Parity enforced by `make verify-catalog` and `contracts/expectations.md`. |
| IV — Offline-First, Sync-Ready Data | **PASS** | No network. Schema carries `id`, `updatedAt`, `deletedAt`, `ownerId` from day one (FR-016). |
| V — Behavior Tested At The State Layer | **PASS** | Every fixture row covered on both platforms. No E2E gating. |
| VI — Reference Slice Convention | **PASS** | This slice *is* the reference. |
| VII — Ship Narrow And Finished | **PASS, with a note** | Scope grew when list-detail was pulled forward. See Complexity Tracking. |

**Gate 6 conflict, resolved by amendment.** Constitution v1.1.0 required snapshot coverage run
on an iPhone Duo simulator and an Android foldable emulator. Research found both mainstream
Android tools render on the JVM; nothing in the ecosystem snapshots on an emulator, so the gate
mandated a practice its own tooling does not support. Rather than repair the mechanism, the
obligation was removed: **constitution v2.0.0** replaces it with committed screenshots at both
window sizes. Amended by explicit instruction, as the Agent conduct rule requires — not as a
side effect of planning.

**Post-design re-check**: unchanged. The design introduces no shared abstraction across
platforms, no global state, and no network dependency.

## User Story 3 — two panes at both postures (2026-12-20)

US1 and US2 shipped in PR #2 with the recipe detail pushed onto a navigation stack on both
platforms. US3 was never built (issue #7). This section is the plan for it; the decisions behind
it are in spec Clarifications (session 2026-12-20), research R3 (corrected) and R6–R9, and
[`decisions.md`](decisions.md).

### Shape

- **One arrangement, two panes.** The recipes destination becomes a list-detail arrangement on
  both platforms: `ArrangementView` on iOS, `ListDetailPaneScaffold` on Android. The recipe is a
  pane, never a pushed screen. Pane count is each native container's decision (002
  `contracts/layout.md`, *Two panes*).
- **Selection is the only state.** `CatalogFeature.State.selectedRecipeID` (iOS) and
  `CatalogPresenter`'s saved `selectedId` (Android) drive the layout. Window width, posture and
  pane visibility are rendering inputs, not state. No new state, action or event is added beyond
  making Android's select stop navigating.
- **Loading, empty and failed fill the width.** The arrangement exists only in the loaded state.
- **The boundary is the fold.** A pure split function per platform, asserted against
  `fold-cases.json` (research R8). Rendering is checked by gate 6 screenshots.
- **The prompt** is a new state view on each platform, with copy from 002 `contracts/copy.md`.

### Files

| Platform | File | Change |
|---|---|---|
| iOS | `ios/HomeBar/Sources/Catalog/CatalogArrangementView.swift` | **New.** `ArrangementView` hosting list and recipe/prompt; state views alone when not loaded; reads `.division` and `.occlusion` regions |
| iOS | `ios/HomeBar/Sources/Catalog/CatalogPaneSplit.swift` | **New.** Pure split decision |
| iOS | `ios/HomeBar/Sources/Catalog/CatalogListView.swift` | Loses `NavigationStack` and `navigationDestination`; keeps the list, cards and `onAppear` |
| iOS | `ios/HomeBar/Sources/Catalog/CatalogStateViews.swift` | Adds `CatalogChooseDrinkView` (the prompt) |
| iOS | `ios/HomeBar/Sources/App/RootView.swift` | Recipes tab hosts `CatalogArrangementView` |
| iOS | `ios/HomeBarTests/CatalogFeatureTests.swift`, `ios/HomeBarTests/CatalogPaneSplitTests.swift` (new) | Selection across re-appearance; repeat select; split vs fixture |
| Android | `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt` | Select no longer calls `goTo`; selection `rememberSaveable`; start recipe selects; `navigator` parameter removed |
| Android | `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt` | `ListDetailPaneScaffold` driven from state; `BackHandler` only for one pane showing a recipe; detail via `CircuitContent(RecipeDetailScreen(id))` |
| Android | `android/app/src/main/kotlin/com/homebar/catalog/CatalogPaneSplit.kt` | **New.** Pure split decision and the hinge read from `HingeInfo` |
| Android | `android/app/src/main/kotlin/com/homebar/catalog/CatalogStateUi.kt`, `android/app/src/main/res/values/strings.xml` | Adds `CatalogChooseDrink` and its three strings |
| Android | `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailUi.kt` | Back arrow only while one pane shows the recipe |
| Android | `android/app/src/main/kotlin/com/homebar/HomeBarGraph.kt` | `CatalogPresenter` constructed without a navigator |
| Android | `android/gradle/libs.versions.toml`, `android/app/build.gradle.kts` | material3-adaptive `adaptive` and `adaptive-layout` |
| Android | `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt`, `CatalogPaneSplitTest.kt` (new), `../ui/AccessibilityGateTest.kt` | Selection without navigation; restore; split vs fixture; prompt labels |

`RootUi.kt` and `RootFeature.swift` do not change: the recipes destination keeps its root screen,
and only what that screen renders changes. Keeping `RootUi.kt` untouched also avoids colliding
with PR #17, which edits it.

### Constitution Check (v3.0.0) for User Story 3

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS** | Spec, contracts and this plan are committed on `001-us3-two-pane` before any platform code; gate 7 is checked by `verify-commit-order`. |
| II — Unidirectional State Flow | **PASS** | Selection lives only in the reducer / presenter. Android drops the scaffold's own navigator so the panes have one source of truth (R6). Navigation is a function of state. |
| III — Platform-Native With Contract Parity | **PASS, asymmetry recorded** | `ArrangementView` + `ReservedRegion` on iOS; `ListDetailPaneScaffold` + `WindowSizeClass` + `FoldingFeature` (through `HingeInfo`) on Android. No shared layout code. Pane count differs on some landscape phones, recorded in `layout.md`. Copy shared and gated. |
| IV — Offline-First, Sync-Ready Data | **PASS** | No data change. |
| V — Behavior Tested At The State Layer | **PASS** | Every changed transition (select without navigation, repeat select, back with one pane, restore) gets a `TestStore` / `presenterTestOf` test; split asserted against the shared fixture on both. Hinge pixels by screenshots only, as `layout.md` records. |
| VI — Reference Slice Convention | **PASS, with a required update** | The catalog slice is the reference; the list-detail pattern it gains is written into `docs/reference-slice.md` (T060). T058's constitution edit is not needed for this and waits on the owner (decisions.md). |
| VII — Ship Narrow And Finished | **PASS** | Both platforms in one pull request; screenshots at both sizes and the Duo postures; Partially Open held to the owner's "not broken" bar. |

### Out of scope

The iOS recipe-unavailable state (issue #8), duplicate catalog loading (issue #6), the recipe card
redesign (issue #14, PR #18), and state-driven screenshots (spec 005, PR #21). Layout work does not
touch the data layer.

## Project Structure

### Documentation (this feature)

```text
specs/001-recipe-catalog-browsing/
├── plan.md               # This file
├── spec.md               # Feature specification
├── research.md           # Phase 0 — five resolved decisions
├── data-model.md         # Phase 1 — entities and rules
├── quickstart.md         # Phase 1 — end-to-end validation guide
├── contracts/
│   ├── recipes.schema.json   # JSON Schema 2020-12, schemaVersion 1
│   ├── expectations.md       # Outcomes both platforms must match
│   └── fixtures/             # Five decode fixtures
└── checklists/
    └── requirements.md
```

### Source Code (repository root)

```text
ios/HomeBar/
├── Resources/
│   └── recipes.json                  # Platform copy; parity-checked
└── Sources/
    ├── Catalog/
    │   ├── Recipe.swift              # Domain types
    │   ├── CatalogClient.swift       # @Dependency; returns recipes + skips
    │   ├── DiagnosticsClient.swift   # @Dependency; OSLog in production
    │   ├── CatalogFeature.swift      # Reducer: load, select, error, empty
    │   ├── CatalogListView.swift     # Cards (list only after US3)
    │   ├── RecipeDetailView.swift
    │   ├── CatalogStateViews.swift   # Empty, error, and the US3 "choose a drink" prompt
    │   ├── CatalogPaneSplit.swift    # US3: pure pane-split decision
    │   └── CatalogArrangementView.swift  # ArrangementView + ReservedRegion
    └── Welcome/                      # Existing; replaced as root scene

ios/HomeBarTests/
└── CatalogFeatureTests.swift         # Fixture rows + selection + count

android/app/src/main/
├── assets/
│   └── recipes.json                  # Platform copy; parity-checked
└── kotlin/com/homebar/catalog/
    ├── Recipe.kt
    ├── CatalogRepository.kt          # Constructor-injected
    ├── Diagnostics.kt                # android.util.Log in production
    ├── CatalogScreen.kt              # Screen + State
    ├── CatalogPresenter.kt
    ├── CatalogPaneSplit.kt           # US3: pure pane-split decision + hinge read
    ├── RecipeDetailScreen.kt         # Hosted in the detail pane after US3
    └── CatalogUi.kt                  # ListDetailPaneScaffold

android/app/src/test/kotlin/com/homebar/catalog/
└── CatalogPresenterTest.kt

docs/screenshots/                     # Merge gate 6 evidence
```

**Structure Decision**: Feature-per-directory on both platforms, mirroring the existing
`Welcome` slice. The two `recipes.json` copies are deliberate duplication under a mechanical
parity check (research R5) — the alternative, a canonical root file copied at build time, was
rejected during specification for adding a build step to both toolchains.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|---|---|---|
| Slice carries list, detail, navigation, and adaptive layout together | A detail pane needs something to display, so two-pane layout cannot be demonstrated without detail. Foldable support is the portfolio's headline differentiator and the strongest reason a reviewer reads further. | List-only with deferred detail would satisfy Principle VII's narrowness better, but would leave the expanded layout untestable and the differentiator unproven. Accepted deliberately; v1's remaining budget is now roughly one screen, not two. |
| Catalog data duplicated across platforms | Chosen delivery model. Keeps both toolchains free of a resource-copy build step. | A canonical root file prevents drift rather than detecting it. Rejected for build complexity; mitigated by `make verify-catalog` plus per-platform count assertions. |

## Deliberately deferred

- **Android DI library** — `TODO(ANDROID_DI_MECHANISM)` stays open. Constructor injection
  already satisfies Principle II at a three-node graph. Reopen at ~5 nodes or when a dependency
  needs a lifetime narrower than the application (research R1).
- **Automated visual regression testing** — removed from governance in v2.0.0. One MINOR
  amendment away if layout regressions start slipping through (research R4).
- **Continuous integration** — no CI exists. `make test` and `make verify-catalog` are written
  to be the commands CI will call, so wiring it later changes no definitions.
