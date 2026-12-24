# Implementation Plan: Match Tiers & the "Almost Make" List

**Branch**: `004-match-ui` (PR #31; contains the engine from `003-match-tiers`, PR #15) | **Date**: 2026-12-18 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/004-match-tiers/spec.md`

## Summary

Turn the pantry into a bar. A pure match engine, written natively on each platform, resolves the
catalog and the owned ingredient set into the constitution's three tiers, then arranges the
results into four presentation groups (Ready, One away, Two away, Not yet), orders the near-miss
groups by how many drinks the missing bottles would finish, and suggests up to three next
bottles. Parity is enforced the way the constitution requires for the match engine: one shared
fixture, `specs/contracts/fixtures/match/match-cases.json`, that both platforms must reproduce
exactly, plus a new coverage gate.

Two pieces of work, in dependency order:

1. **The engine** — contract, fixture, gate, and the engine with its fixture tests on both
   platforms. Depends only on catalog format v2. Built first.
2. **The bar in the UI** — derived match state in the recipe list and detail, groups, named
   missing ingredients, copy, accessibility, screenshots. Depends on 002 US2 (pantry marking and
   the owned set) and reads the catalog through 006's `SharedCatalog`; both have merged.

## Technical Context

**Language/Version**: Swift 6 (language mode 6, `SWIFT_STRICT_CONCURRENCY: complete`) · Kotlin
2.4 (`allWarningsAsErrors`)

**Primary Dependencies**: iOS — TCA 1.27 (state integration only; the engine imports
Foundation alone) · Android — Circuit (state integration only; the engine imports nothing but
the JDK)

**Storage**: None new. Reads 002's owned set; writes nothing.

**Testing**: iOS — Swift Testing for the engine, TCA `TestStore` for state · Android — JUnit 4 for the
engine, Circuit `presenterTestOf` + Turbine for state. Both engine suites load the shared fixture
from `specs/` (the existing `FixtureLoader` pattern; no third copy).

**Target Platform**: iOS 27.1+, Android API 31+

**Project Type**: Two native mobile apps, one repository

**Performance Goals**: SC-002 — a full recompute in under 16 ms for the shipped catalog. The
work is O(R·L + R²) for R recipes of L lines (the unlock score compares missing sets pairwise);
at R = 24 that is a few hundred set operations. No caching or indexing (research R4).

**Constraints**: Offline; no network; no stored derived state; no catalog format change.

**Scale/Scope**: 24 recipes, 76 ingredients, one new engine file per platform, one new gate
script, changes to the recipe list and detail state and views.

## Constitution Check

*GATE: evaluated against constitution v3.0.0; re-checked against v4.0.0 on 2026-12-23.*

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS** | The spec describes the behaviour as built (gate 4). FR-006 was answered by the owner after the engine landed; the answer matched the planned default, and the spec was updated in a declared correction commit. |
| II — Unidirectional State Flow | **PASS** | Match results are computed from state, never stored (FR-014). |
| III — Platform-Native With Contract Parity | **PASS** | Two native engines, no shared code. Parity by the shared match fixture, as the principle names. New contract: `contracts/match-engine.md`, carrying its own `matchContractVersion: 1`. |
| IV — Offline-First, Sync-Ready Data | **PASS** | No new data. |
| V — Behavior Tested At The State Layer | **PASS** | Engine fixture suites on both platforms; state-layer tests for the not-read, failed, empty and changed-pantry transitions. New gate `verify-match-coverage`, run in CI, fails the build if either suite skips a fixture case. |
| VI — Reference Slice Convention | **PASS** | "State derived from two sources" was a pattern the reference slice lacked; added to `docs/reference-slice.md` (T040). |
| VII — Ship Narrow And Finished | **PASS** | US3's UI is cuttable without touching US1/US2. |

**Matching semantics — two notes for the owner.**

1. *Two away.* Implemented without changing tiers, as decided on 2026-12-18. The engine returns
   exactly `ready`, `missingOne`, `unavailable`; Two away is a group within `unavailable`.
2. *Garnishes.* The constitution defines ready as "every ingredient present". With
   `garnishesOptional = true`, a recipe can be ready while an unmeasured garnish is absent. This
   plan reads "ingredient" as a required line. The owner accepted optional garnishes on
   2026-12-18; the reading is recorded here so it is not silent. If the constitution's wording
   should say so explicitly, that is a standalone amendment PR, not part of this feature.

**Merge gate 6.** US1 changes the recipe list and detail, so every catalog screenshot is
re-rendered at compact and expanded sizes on both platforms from 005's scenarios (T034).

**Merge gate 7** was removed by constitution v4.0.0. This feature's early commits followed it.

## Project Structure

### Documentation (this feature)

```text
specs/004-match-tiers/
├── spec.md
├── plan.md                 # this file
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── match-engine.md     # the algorithm, normatively
│   └── copy.md             # every new string
├── checklists/requirements.md
└── tasks.md

specs/contracts/fixtures/match/
└── match-cases.json        # shared by both platforms; a subdirectory so verify-expectations,
                            # which treats every top-level fixture as a catalog document, ignores it
```

### Source Code (repository root)

```text
scripts/
└── verify-match-coverage.py         # new gate: every fixture case named in both engine suites

ios/HomeBar/Sources/Match/
├── MatchEngine.swift                # pure: catalog + owned + policy -> MatchOutcome
└── MatchPolicy.swift                # the one garnish constant
ios/HomeBarTests/
└── MatchEngineTests.swift           # runs every fixture case

android/app/src/main/kotlin/com/homebar/match/
├── MatchEngine.kt
└── MatchPolicy.kt
android/app/src/test/kotlin/com/homebar/match/
└── MatchEngineTest.kt

# UI phase (after 002 US2), touching existing files:
ios/HomeBar/Sources/Catalog/{CatalogFeature,CatalogListView,RecipeDetailView}.swift
android/app/src/main/kotlin/com/homebar/catalog/{CatalogPresenter,CatalogUi,CatalogScreen,RecipeDetail*}.kt
```

**Structure Decision**: The engine gets its own `Match` directory/package because it is consumed
by the catalog feature but owned by no screen. Both engine files depend only on the catalog model
types and 002's `normalizeIngredientName`.

**Overlap with other work in flight.** Recipe search/filtering and restyled recipe cards are being
built separately and also edit the recipe list and detail. The engine phase touches none of those
files. The UI phase does, and should be done after (or rebased onto) that work; its tasks are
written to add to the list rather than restructure it.

## Post-implementation record

**SC-002, recompute time** (T031). Measured on the minimum supported OS version, on any
device running it; record which device was used.

| Platform | Minimum OS | Device used | Time |
|---|---|---|---|
| iOS | 27.1 | not measured | — |
| Android | API 31 | not measured | — |

## Complexity Tracking

| Item | Why needed | Simpler alternative rejected because |
|---|---|---|
| A fourth gate script | Constitution V requires both engines pass the shared fixture; `verify-expectations` only covers catalog fixtures | Adding the match fixture to `verify-expectations` would make it demand a *catalog* state-layer test for a non-catalog document, the failure its own EXCLUSIONS note warns about |
| Unlock score is pairwise (R²) | It is the ordering the user asked for ("which missing ingredient unlocks most drinks") | Per-ingredient counts mis-rank two-away drinks: a pair that finishes two drinks together scores zero if counted one bottle at a time |
