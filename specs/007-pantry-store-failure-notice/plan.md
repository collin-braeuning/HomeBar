# Implementation Plan: Pantry Store Failure Notice

**Branch**: `007-pantry-store-failure-notice` (stacked on `002-us2-us3-pantry-filtering`, PR #17) |
**Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/007-pantry-store-failure-notice/spec.md`

## Summary

Tell the person, on the ingredient list, when the pantry store fails in a way that undoes what
they did: a permanent **store notice** when the session is running on a temporary store (marks
made now are lost when the app closes), and a ten-second **write notice** naming the ingredient
whose save failed. Read and observe failures stay log-only.

Technically: the pantry boundary gains one read-only value, *durability* (`persistent` /
`sessionOnly`), answered by the existing fallback code that already catches the open failure
(`PantryClient.liveContainer` on iOS, `FallbackPantryRepository` on Android). The reducer and the
presenter each hold two values — "store is session-only" and "the last write failure" — and the
views render notices from those values only. The write failures are already caught in the state
layer on both platforms; the only change there is to record them in state. Copy is fixed in 002's
`copy.md`; the strings are gated by `verify-copy` once the implementation's first commit removes
the `not-yet-met` marker. No persisted shape changes.

## Technical Context

**Language/Version**: Swift 6 (strict concurrency complete) · Kotlin 2.4.21 (`allWarningsAsErrors`)

**Primary Dependencies**: The Composable Architecture 1.27.0 (adds use of `\.continuousClock`) ·
Circuit 0.40.0, Compose BOM 2026.12.00, Material 3. No new packages on either platform.

**Storage**: Unchanged. SwiftData / Room pantry stores as 002 left them; no schema change, no
migration.

**Testing**: Swift Testing + TCA `TestStore` with `TestClock` (iOS) · JUnit4 + Circuit `test {}` /
Turbine under `runTest` virtual time, plus Robolectric `AccessibilityGateTest` for semantics
(Android). Store-level durability tests beside the existing fallback tests on each platform.

**Target Platform**: iOS 27.1+ (iPhone, iPad, iPhone Duo) · Android (phone, tablet, foldable),
as 002.

**Project Type**: Two native mobile apps, contract parity, no shared code.

**Performance Goals**: None new. The durability query resolves the store once, which both
platforms already do at first use.

**Constraints**: Offline (no network involved). Views may not read the store (Principle II; owner
note). Ten-second timing must be testable without waiting ten real seconds.

**Scale/Scope**: One screen, two notices, five strings (two of them templates), one boundary
value, ~13 contract rows.

## Constitution Check

*GATE: passed before Phase 0; re-checked after Phase 1 design — still passes.*

| Principle | How this plan complies |
|---|---|
| I. Spec-Governed (NON-NEGOTIABLE) | Spec, contracts and the 002 amendment are committed before any code, in their own commits. The 002 change (FR-018, SC-003, `pantry.md`, `copy.md`) is a deliberate spec change under the owner's instruction to spec issue #22, recorded in 002's Clarifications, not a side effect. Every N-/D-row is falsifiable by a named test |
| II. Unidirectional State Flow | Both notices are derived from state-layer state (`storeIsSessionOnly`, `writeFailure`). The store reports durability through the boundary; views never query it. The ten-second timer is a state-layer effect (iOS) / presenter effect (Android), never a view timer or a platform snackbar host |
| III. Contract Parity | One copy source (002 `copy.md`), gated by `verify-copy`. One behaviour contract (`contracts/store-failure-notice.md`) asserted on both platforms. Chrome differs (iOS safe-area insets and SF Symbol; Android header `Surface` and Material `Snackbar`); behaviour does not. Fold confinement reuses each platform's existing native fold reading |
| IV. Offline-First, Sync-Ready | No persisted shape changes; no network |
| V. State-Layer Tests (NON-NEGOTIABLE) | Every new transition (`.storeIsSessionOnly`, `.writeFailed`, `.writeNoticeExpired`, clear-on-toggle; Android equivalents) has a test on both platforms (N1–N13). The durability value is injectable on both (`PantryClient.durability`, `PantryRepository.durability()` default + fakes). The clock is injected on both |
| VI. Reference Slice | Follows the ingredients slice exactly: new state on the existing reducer/presenter, new copy in `Copy.swift` / `strings.xml`, tests in the existing suites. No new slice, no deviation |
| VII. Ship Narrow And Finished | Two notices, no dismiss control, no retry, no recovery, no read/observe notice. Done means: tests both platforms, error state (this is one), accessibility (announcements, large text), adaptive layout (fold confinement) evidenced by screenshots at compact and expanded on both platforms |
| Merge gate 6 | Four new screenshots (store notice, compact and expanded, both platforms). Existing ingredient-list shots stay current: nothing changes with a healthy store |
| Merge gate 7 | This branch's spec commits precede all code. The first implementation commit is spec-only (removes the copy marker), still before code. Merge with a merge commit |

No violations; Complexity Tracking is empty.

## Project Structure

### Documentation (this feature)

```text
specs/007-pantry-store-failure-notice/
├── spec.md
├── decisions.md                       # every call, product calls marked ★
├── plan.md                            # this file
├── research.md                        # R1–R8
├── data-model.md
├── quickstart.md                      # Mac / PC walks, screenshots
├── contracts/
│   └── store-failure-notice.md        # D1–D3 (store), N1–N13 (state layer)
├── checklists/
│   └── requirements.md
└── tasks.md

specs/002-ingredient-pantry/           # amended by this feature
├── spec.md                            # FR-018, SC-003, Clarifications 2026-12-20
└── contracts/
    ├── pantry.md                      # boundary row "Report durability"; "When the store fails"
    └── copy.md                        # "Pantry store notices (007)", under the not-yet-met marker
```

### Source Code (files this feature touches)

```text
ios/HomeBar/Sources/
├── Pantry/PantryClient.swift                  # PantryDurability; durability member; liveContainer returns it; debug switch
├── Ingredients/IngredientsFeature.swift       # state, actions, durability effect, timer, clear-on-toggle
├── Ingredients/IngredientsView.swift          # store notice (top inset), write notice (bottom inset), announcements, fold cap
├── Ingredients/Copy.swift                     # StoreNotice, writeNotice(name:), writeNoticeAnnouncement(name:)
└── App/LaunchArguments.swift                  # -simulatePantryFailure (DEBUG)
ios/HomeBarTests/
├── PantryStoreTests.swift                     # D1–D3 (PantryFallbackTests)
└── IngredientsFeatureTests.swift              # N1–N13 (IngredientsPantryFeatureTests)

android/app/src/main/kotlin/com/homebar/
├── pantry/PantryRepository.kt                 # PantryDurability; durability() default
├── pantry/FallbackPantryRepository.kt         # durability() override
├── ingredients/IngredientsScreen.kt           # Loaded.storeNotice, Loaded.writeNotice
├── ingredients/IngredientsPresenter.kt        # durability, WriteFailure, timer, clear-on-toggle, now param
├── ingredients/IngredientsUi.kt               # store notice in header, write notice Snackbar, fold cap
├── HomeBarApplication.kt                      # debug switch wiring
└── MainActivity.kt                            # simulatePantryFailure extra (DEBUG)
android/app/src/main/res/values/strings.xml    # five strings
android/app/src/test/kotlin/com/homebar/
├── pantry/FakePantryRepository.kt             # var durability
├── pantry/FallbackPantryRepositoryTest.kt     # D1–D3
├── ingredients/IngredientsPresenterTest.kt    # N1–N13
└── ui/AccessibilityGateTest.kt                # notice semantics

scripts/verify-expectations.py                 # read D-/N-rows from the 007 contract
docs/screenshots/                              # four new PNGs + README rows
```

**Structure Decision**: No new source files on either platform; everything lands in
the existing ingredients and pantry slices (Principle VI). The Android write-notice decorator for
the debug switch is a small private class inside `HomeBarApplication.kt`.

## Phase 0: Research

See [research.md](./research.md). Every unknown is resolved:

- R1 how the state layer learns of the open failure → durability on the boundary
- R2 when it asks → `.onAppear` effect (iOS, action only on `sessionOnly`) / retained producer (Android)
- R3 testable timing → `continuousClock` + `TestClock` (iOS); stamped instant + injected `now` + virtual time (Android)
- R4 announcements → `onChange` on the `NavigationStack` (iOS); assertive live region (Android)
- R5 chrome and fold confinement per platform
- R6 copy gating before the code exists → `not-yet-met` marker, removed by the first implementation commit
- R7 reaching the failures for walks and screenshots → debug-only switch per platform
- R8 gating the new contract rows → extend `verify-expectations.py`, with the tests

## Phase 1: Design

- [data-model.md](./data-model.md): `PantryDurability`; iOS state/actions; Android `Loaded`
  fields and presenter holders; copy accessors.
- [contracts/store-failure-notice.md](./contracts/store-failure-notice.md): boundary addition,
  D1–D3, N1–N13, announcement and placement rules.
- [quickstart.md](./quickstart.md): gates, tests, walks on Mac and PC, screenshots.

## Sequencing notes for the implementer

1. **First commit, spec only:** delete the `<!-- verify-copy: not-yet-met -->` line directly above
   `## Pantry store notices (007)` in `specs/002-ingredient-pantry/contracts/copy.md`, and the
   paragraph in that section that explains the marker. Commit it alone (`spec:` prefix). From here
   `verify-copy` fails until both platforms carry the strings; only the branch head must pass.
2. Boundary first (durability, both platforms, with D-row tests), then User Story 1, then User
   Story 2, then the debug switch, screenshots and the `verify-expectations` extension.
3. Code for both platforms can be written in the cloud; building and running needs the Mac (iOS)
   and the PC (Android).
