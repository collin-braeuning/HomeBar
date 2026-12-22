# Implementation Plan: State-Driven Screenshots

**Branch**: `005-state-driven-screenshots` | **Date**: 2026-12-19 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/005-state-driven-screenshots/spec.md`

## Summary

Replace hand-run screenshot capture with pictures rendered from named app states. One shared
contract, `specs/contracts/screenshots/scenarios.json`, names each state by its inputs (catalog,
pantry, filters, open recipe, destination, sizes). Each platform has a debug-only scenario loader
that feeds those inputs to its real reducers or presenters, and a renderer that draws the settled
app root at each window size: Roborazzi on the existing Robolectric setup for Android (no
emulator), a small in-repo hosted-view renderer for iOS (no app launch). Rendering is local: each
platform renders on the machine that has its toolchain, and one command copies that platform's
images into `docs/screenshots/` with a per-platform provenance entry (rescoped by the owner on
2026-12-21; CI keeps only the contract check). The same loader backs a
single debug launch argument, `-scenario <id>`, which replaces `-startDestination` and
`-startRecipe` for the few pictures that still need a running app (the iPhone Duo postures).

Four pieces of work, in dependency order:

1. **Contract and check**: the scenario file, its verifier, Makefile and CI wiring for the
   verifier. Cloud-only. No dependency.
2. **Rendering (US1)**: scenario loader and renderer on each platform, Makefile targets, the
   local copy script, the first refresh of `docs/screenshots/`. Owned and filter scenarios depend
   on 002 US2/US3 (PR #17).
3. **New scenarios without code (US2)**: proven by adding a scenario with no platform change;
   mostly validation of piece 2.
4. **Debug launch (US3)**: the launch argument on both platforms, removal of the old arguments,
   PR #16's script switched over. Depends on PR #16.

## Technical Context

**Language/Version**: Swift 6 (`SWIFT_STRICT_CONCURRENCY: complete`, warnings as errors) · Kotlin
2.4.21 (`allWarningsAsErrors`) · Python 3 for repository scripts (run with `-I`, stdlib only)

**Primary Dependencies**: iOS: TCA 1.27.0 (existing), UIKit hosting for rendering, no new
package · Android: Circuit 0.40.0 and Robolectric 4.15.1 (existing), **Roborazzi** (new,
test-only; version pinned in the first Android task, research R3)

**Storage**: None. In-memory pantry inside renders and debug scenario launches only.

**Testing**: The renders are themselves tests in dedicated targets (iOS `HomeBarScreenshots`,
Android package `com.homebar.screenshots`), excluded from `make ios-test` and `make android-test`.
Scenario loaders get state-layer tests on both platforms (constitution Principle V): each scenario
produces the expected state kind (loaded, empty, failed, loading), owned count, filter result
count and open recipe.

**Target Platform**: Render hosts: the iOS simulator (iPhone 18 Pro) on the Mac; Robolectric SDK
35 on the Windows PC or any machine with the Android SDK. App targets unchanged (iOS 27.1+,
Android API 31+).

**Project Type**: Two native mobile apps in one repository, plus repository tooling

**Performance Goals**: A full render takes no more than five minutes per platform on the
owner's machines for the contract (40 images). Not a gate; recorded so a
regression is noticed.

**Constraints**: Generation only, never a failing visual comparison (spec FR-012, constitution
v2.0.0). Committed images come from local renders, copied one platform at a time (FR-010); CI
does not render. Scenario code and data ship in debug builds only (FR-015).

**Scale/Scope**: 15 scenarios, 20 images per platform, 3 screens. New: 1 contract file, 2
scripts, 1 iOS test target and scheme, 1 Android test package, 1 scenario loader per platform,
Makefile targets and 1 CI step (the contract check).

## Constitution Check

*GATE: evaluated against constitution v3.0.0, before research and again after design.*

| Principle | Status | Note |
|---|---|---|
| I: Spec-Governed Development | **PASS** | This PR is spec content only. Implementation follows in its own commits after it (gate 7). |
| II: Unidirectional State Flow | **PASS** | Scenarios supply inputs to the reducers and presenters; state is never written from outside (FR-004, research R6). No view gains state. |
| III: Platform-Native With Contract Parity | **PASS** | New versioned contract under `specs/contracts/` read by both platforms. Each platform renders with its own tools; no shared code, no cross-platform layout abstraction. Fold geometry is not faked on either platform (spec, posture clarification). Adding or renaming scenarios without a version bump follows the contract's own rule; the constitution's broader wording is an open conflict for the owner (decisions F1). FR-018 adds a key and so bumps the contract to version 2 on both readers together. |
| IV: Offline-First, Sync-Ready Data | **PASS** | No persisted data. The scenario pantry is in-memory and never touches the store. |
| V: Behavior Tested At The State Layer | **PASS** | Scenario loaders are tested at the state layer on both platforms. "Snapshot tests are NOT required" stands: renders write files and never assert pixels. End-to-end UI automation is not added. |
| VI: Reference Slice Convention | **PASS** | No feature slice is added. Two small production seams (Android `IngredientsPresenter` initial criteria; renaming `debugStartRecipeId`) follow the existing constructor-injection pattern; the reference slices are unaffected. |
| VII: Ship Narrow And Finished | **PASS** | Both platforms in every piece. US3 is cuttable. Simplest options taken: no snapshot library on iOS, no second renderer on Android, no failing gate, no CI rendering. |

**Merge gate 6.** This feature changes how gate 6 is met, not its wording. The first refresh
replaces the twelve device captures with rendered images (the owner's choice, 2026-12-19). The nine iPhone Duo captures remain.

**Merge gate 7.** Spec content (`spec.md`, `plan.md`, `research.md`, `data-model.md`,
`quickstart.md`, this folder's `contracts/`, and `specs/contracts/screenshots/scenarios.json`)
lands before any platform commit. `tasks.md` and `checklists/` are exempt. `decisions.md` is not
named by the constitution, but `verify-commit-order` treats every `.md` under `specs/` as spec
content, so a later edit to it after platform code is a declared correction. Merge with a merge commit, not a squash.

**Agent conduct.** No spec, contract or constitution change is made as a side effect. Removing
`-startDestination` and `-startRecipe` changes behaviour documented in
`docs/screenshots/README.md`, which is not specification content; 001 and 002 never specified the
arguments.

*Post-design re-check:* unchanged. The design adds one seam on Android (initial filter criteria)
that iOS already has as state input fields, which is the documented asymmetry between TCA and
Circuit, not a parity gap.

## Project Structure

### Documentation (this feature)

```text
specs/005-state-driven-screenshots/
├── spec.md
├── plan.md                 # this file
├── research.md             # R1–R10
├── data-model.md
├── quickstart.md
├── contracts/
│   └── scenarios.md        # format of the shared scenario file
├── decisions.md            # every decision in this feature, for owner review
├── checklists/
│   └── requirements.md
└── tasks.md

specs/contracts/screenshots/
└── scenarios.json          # the shared contract, schemaVersion 1
```

### Source Code (repository root)

```text
scripts/
├── verify-screenshot-scenarios.py   # FR-008 contract check (new)
└── copy-screenshots.py              # FR-010/011/013 local refresh, one platform at a time (new)

ios/
├── project.yml                      # + HomeBarScreenshots target and scheme; Debug-only copy phase
├── HomeBar/Sources/App/
│   ├── HomeBarApp.swift             # initial state from -scenario (DEBUG)
│   ├── LaunchArguments.swift        # -scenario replaces -startDestination / -startRecipe
│   └── Scenario/                    # DEBUG only
│       ├── Scenario.swift           # Codable contract types
│       └── ScenarioLoader.swift     # scenario → RootFeature.State + dependency overrides
├── HomeBarTests/
│   └── ScenarioLoaderTests.swift    # state-layer tests per scenario
└── HomeBarScreenshots/
    ├── ScreenshotRenderer.swift     # hosted-view render to PNG (research R4)
    └── ScenarioScreenshots.swift    # one test per scenario × size

android/app/
├── build.gradle.kts                 # Roborazzi; debug assets; exclude screenshots package by default
└── src/
    ├── debug/kotlin/com/homebar/scenario/
    │   ├── Scenario.kt              # kotlinx.serialization contract types
    │   ├── ScenarioLoader.kt        # scenario → HomeBarGraph inputs
    │   └── InMemoryPantryRepository.kt
    ├── main/kotlin/com/homebar/
    │   ├── MainActivity.kt          # scenario extra replaces startDestination / startRecipe
    │   ├── HomeBarGraph.kt          # pantry + initial inputs as constructor parameters
    │   └── ingredients/IngredientsPresenter.kt  # initial criteria input
    └── test/kotlin/com/homebar/
        ├── scenario/ScenarioLoaderTest.kt
        └── screenshots/ScenarioScreenshotTest.kt  # Robolectric + Roborazzi, parameterized

.github/workflows/tests.yml          # contract check step in catalog-parity
Makefile                             # verify-screenshot-scenarios, ios-screenshots,
                                     # android-screenshots, screenshots-copy
docs/screenshots/
├── README.md                        # rewritten for rendered + device captures
├── manifest.json                    # per-platform provenance (new)
└── <platform>_<width><unit>_<state>.png
```

**Structure Decision**: Scenario types and loaders are debug-only production code, because both
the renderer (a test) and the debug launch (the app) need them; the renderers are test code in
dedicated targets. Paths follow the existing feature-per-directory (iOS) and feature-per-package
(Android) layout. File paths assume PR #17 has merged (it adds `PantryClient` and
`PantryRepository`); tasks that touch the pantry wait for it.

## Phases

**Phase 0 (research)**: done, [research.md](research.md). Two facts could not be checked without
Xcode and the Android SDK and are the first tasks of their platforms: the current Roborazzi
version's compatibility (R3), and `drawHierarchy` plus host-path writes from a simulator test (R4).

**Phase 1 (design)**: done, [data-model.md](data-model.md), [contracts/scenarios.md](contracts/scenarios.md),
[quickstart.md](quickstart.md), and the contract file itself.

**Where each step runs** (`dev-machines` skill): contract, verifier, copy script, CI wiring and
all code edits in the cloud; iOS renders and their refresh on the Mac (`make ios-screenshots`,
then `make screenshots-copy`); Android renders and their refresh on the Windows PC (`gradlew.bat`
with `-Pscreenshots`, then `python -I scripts\copy-screenshots.py android`). Each refresh is its
own commit, pushed from that machine or handed back to the cloud.

## Filters after load (FR-018, planned 2026-12-22)

FR-018 lets a scenario turn its filters on after the screen has loaded, so a render can show a
fault like issue #36 that needs a late filter. It is planned in research R11–R16 and built by
tasks T048–T057.

**Approach.** The contract moves to version 2 with one key, `filtersApplied`. Each platform's
loader keeps the filters out of the starting state for an `afterLoad` scenario and hands back the
controls' own actions (iOS) or events (Android). The renderers deliver them after the first
layout, one at a time, settling after each (R11, R12). No production code changes on either
platform: iOS sends through the store the renderer already holds; Android observes the screen's
state through Circuit's `EventListener` and sends through its `eventSink`.

**Files.** `specs/contracts/screenshots/scenarios.json`,
`scripts/verify-screenshot-scenarios.py`, iOS `Scenario.swift`, `ScenarioLoader.swift`,
`ScreenshotRenderer.swift`, `ScenarioScreenshots.swift`, `ScenarioLoaderTests.swift`; Android
`Scenario.kt`, `ScenarioLoader.kt`, `ScenarioScreenshotTest.kt`, `ScenarioLoaderTest.kt`;
`docs/screenshots/README.md`; `docs/evidence/005-sc-007/` (R15, R16).

**Constitution check.**

- **I (Spec-Governed).** This plan is written into 005 on PR #23 after code there, which
  constitution 4.0.0 (PR #43, owner's instruction 2026-12-22) allows. Until PR #43 merges and
  PR #23 merges `main`, the old gate 7 check still runs on PR #23 and flags these commits.
- **II (Unidirectional State Flow).** Filters arrive only as the typed actions or events the
  controls send; nothing writes derived state.
- **III (Contract Parity).** One contract key, both readers and the verifier at version 2 in the
  same change; both platforms deliver in the same order.
- **V (State-Layer Tests).** Both loader suites assert SC-008, and the refusal of other versions.
- **VII (Ship Narrow And Finished).** Both platforms, re-rendered and copied, before PR #23 merges.
- **Contract changes.** A key is added, so the version is bumped (F1 does not arise).
- **Gate 6.** T057 re-renders and copies both platforms on version 2.

**Risk.** SC-007 may not reproduce issue #36 with animations off (R13). T055 is a stop point: if
the without-fix render looks fine, nothing after it proceeds until the owner decides.

## Complexity Tracking

No constitution violations to justify.
