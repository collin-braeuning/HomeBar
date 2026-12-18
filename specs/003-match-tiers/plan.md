# Implementation Plan: Match Tiers & the "Almost Make" List

**Branch**: `003-match-tiers` | **Date**: 2026-12-18 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-match-tiers/spec.md`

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
   platforms. Depends only on catalog format v2, which is on this branch. Built first.
2. **The bar in the UI** — derived match state in the recipe list and detail, groups, named
   missing ingredients, copy, accessibility, screenshots. Depends on 002 US2 (pantry marking and
   the owned set), which is not yet implemented on either platform.

## Technical Context

**Language/Version**: Swift 6 (language mode 6, `SWIFT_STRICT_CONCURRENCY: complete`) · Kotlin
2.4 (`allWarningsAsErrors`)

**Primary Dependencies**: iOS — TCA 1.27 (state integration only; the engine imports
Foundation alone) · Android — Circuit (state integration only; the engine imports nothing but
the JDK)

**Storage**: None new. Reads 002's owned set; writes nothing.

**Testing**: iOS — XCTest for the engine, TCA `TestStore` for state · Android — JUnit 4 for the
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

*GATE: evaluated against constitution v3.0.0.*

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS, one marker open** | Spec, plan and contracts commit before any platform code (gate 7). FR-006's marker is a product decision isolated to one constant per platform; the fixture covers both values, so the decision changes no test. The engine phase may proceed; the UI phase should wait for the answer so screenshots show the chosen behaviour. |
| II — Unidirectional State Flow | **PASS** | Match results are computed from state, never stored (FR-014). |
| III — Platform-Native With Contract Parity | **PASS** | Two native engines, no shared code. Parity by the shared match fixture, as the principle names. New contract: `contracts/match-engine.md`, carrying its own `matchContractVersion: 1`. |
| IV — Offline-First, Sync-Ready Data | **PASS** | No new data. |
| V — Behavior Tested At The State Layer | **PASS** | Engine fixture suites on both platforms; state-layer tests for the not-read, failed, empty and changed-pantry transitions. New gate `verify-match-coverage` fails the build if either suite skips a fixture case. |
| VI — Reference Slice Convention | **PASS, with a required update** | "Derived state from two sources" is a pattern the reference slice lacks. Scheduled as T040. |
| VII — Ship Narrow And Finished | **PASS** | US3's UI is cuttable without touching US1/US2. |

**Matching semantics — two notes for the owner.**

1. *Two away.* Implemented without changing tiers, as decided on 2026-12-18. The engine returns
   exactly `ready`, `missingOne`, `unavailable`; Two away is a group within `unavailable`.
2. *Garnishes.* The constitution defines ready as "every ingredient present". With
   `garnishesOptional = true`, a recipe can be ready while an unmeasured garnish is absent. This
   plan reads "ingredient" as a required line, and records that reading here rather than letting
   it happen silently. If the owner does not accept the reading, the fix is to ship
   `garnishesOptional = false` (strictly compliant, a one-line change) or to clarify the
   constitution's wording in a standalone amendment PR. Either way no engine code changes.

**Merge gate 6.** US1 changes the recipe list and detail, so every catalog screenshot is
recaptured at compact and expanded sizes on both platforms. Owned by the UI phase, which runs on
a Mac.

**Merge gate 7.** Spec content (this folder's `spec.md`, `plan.md`, `research.md`,
`data-model.md`, `quickstart.md`, `contracts/`) and the shared fixture land in commits that touch
no platform tree, before any platform commit. `tasks.md` and `checklists/` are exempt.

## Project Structure

### Documentation (this feature)

```text
specs/003-match-tiers/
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

## Complexity Tracking

| Item | Why needed | Simpler alternative rejected because |
|---|---|---|
| A fourth gate script | Constitution V requires both engines pass the shared fixture; `verify-expectations` only covers catalog fixtures | Adding the match fixture to `verify-expectations` would make it demand a *catalog* state-layer test for a non-catalog document, the failure its own EXCLUSIONS note warns about |
| Unlock score is pairwise (R²) | It is the ordering the user asked for ("which missing ingredient unlocks most drinks") | Per-ingredient counts mis-rank two-away drinks: a pair that finishes two drinks together scores zero if counted one bottle at a time |
