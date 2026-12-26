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
2026.12.00, `material3-adaptive` 1.3.0, `androidx.window` 1.5.1 (Android)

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

*GATE: evaluated against constitution v2.0.0.*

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
│   ├── recipes.schema.json   # JSON Schema 2020-12, schemaVersion 1 (retired by 013, #86;
│   │                         # the format is in the written catalog format contracts)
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
    │   ├── CatalogListView.swift     # Cards
    │   ├── RecipeDetailView.swift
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
