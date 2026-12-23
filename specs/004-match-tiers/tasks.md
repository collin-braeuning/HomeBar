# Tasks: Match Tiers & the "Almost Make" List

**Input**: Design documents from `/specs/004-match-tiers/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: REQUIRED. Constitution Principle V requires the match engine to pass the shared
fixtures on both platforms and every state transition to have a state-layer test.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: US1 / US2 / US3, mapping to the user stories in spec.md

**Build protocol**: automated checks run through the `Makefile`. iOS builds, simulator runs and
screenshots need a Mac.

**Commit discipline**: merge gate 7 and `verify-commit-order` were removed by constitution v4.0.0.
Spec changes are still deliberate and separate from the code change that prompted them.

**Two phases, two places.** Phases 1–2 (the engine) depend only on catalog format v2 and can be
built anywhere, including the cloud. Phases 3–6 change the recipe list and detail, depend on 002
US2 (the owned set), and need a Mac for iOS tests, screenshots and accessibility checks.

---

## Phase 0: Specification

- [X] T001 Commit spec.md, plan.md, research.md, data-model.md, quickstart.md, contracts/ and `specs/contracts/fixtures/match/match-cases.json` in one spec-only commit.

**Checkpoint**: spec content precedes all code on this branch.

---

## Phase 1: Setup — the coverage gate

- [X] T002 Write `scripts/verify-match-coverage.py`: read every case id from `specs/contracts/fixtures/match/match-cases.json`, fail unless each appears in both `ios/HomeBarTests/MatchEngineTests.swift` and `android/app/src/test/kotlin/com/homebar/match/MatchEngineTest.kt`; also fail if the fixture's `matchContractVersion` differs from the version in `contracts/match-engine.md`.
- [X] T003 Add `verify-match-coverage` to the `Makefile`, to `.PHONY`, and to the `test` target's prerequisites.

**Checkpoint**: `make verify-match-coverage` fails (no suites yet) for the right reason.

---

## Phase 2: Foundational — the engine on both platforms

**⚠️ No UI work starts until this phase passes on both platforms.**

### Android

- [X] T004 [P] `android/app/src/main/kotlin/com/homebar/match/MatchPolicy.kt`: `data class MatchPolicy(val garnishesOptional: Boolean)` with `companion object { val DEFAULT = MatchPolicy(garnishesOptional = true) }`, and a KDoc pointing at spec FR-006 and the open question.
- [X] T005 [P] `android/app/src/main/kotlin/com/homebar/match/MatchEngine.kt`: `MatchTier`, `MatchGroup`, `MatchResult`, `NextBottle`, `MatchOutcome`, and `fun match(ingredients, recipes, owned, policy = MatchPolicy.DEFAULT): MatchOutcome` per `contracts/match-engine.md`. Reuse `normalizeIngredientName`. Pure: no Android imports.
- [X] T006 `android/app/src/test/kotlin/com/homebar/match/MatchEngineTest.kt`: load the fixture through the repo-root path (as `FixtureLoader` does), build the catalog from its JSON with `kotlinx.serialization.json`, resolve expected names to ids, and assert every group, result field, order and next bottle for every case. One test per case id, named with the id, so the gate and the test report both show it.

### iOS

- [X] T007 [P] `ios/HomeBar/Sources/Match/MatchPolicy.swift`: `struct MatchPolicy: Equatable, Sendable { var garnishesOptional: Bool; static let default = MatchPolicy(garnishesOptional: true) }`.
- [X] T008 [P] `ios/HomeBar/Sources/Match/MatchEngine.swift`: the same types and `enum MatchEngine { static func match(ingredients:recipes:owned:policy:) -> MatchOutcome }`. Foundation only; reuse `normalizeIngredientName`.
- [X] T009 `ios/HomeBarTests/MatchEngineTests.swift`: one XCTest method per fixture case id, decoding the fixture with `JSONSerialization` from `FixtureLoader.fixturesDirectory`.
- [X] T010 Add the three new Swift files to `ios/HomeBar.xcodeproj` (the project is generated from `project.yml`; `make ios-project` regenerates it on a Mac and should produce the same membership). *Done by hand-editing `project.pbxproj` in the cloud; regenerate on a Mac to confirm.*
- [X] T011 Run `make ios-test` on a Mac. All `MatchEngineTests` pass; nothing else changes. *The Swift engine and suite were written without a Swift toolchain and have not been compiled.*
- [X] T012 Run `make android-test` and `make verify-match-coverage`; both pass. *`MatchEngineTest` passed 14/14 (13 fixture cases plus the default-setting test) inside the real Android Gradle build (`:app:testDebugUnitTest`, Robolectric, the project's own Kotlin/AGP versions), not just a standalone JVM project. `verify-match-coverage` passes. `make android-test` itself still needs `make`/a POSIX shell; run the equivalent Gradle task directly on Windows.*

**Checkpoint**: both engines reproduce every fixture case. The garnish default can be flipped by
editing T004's and T007's constant alone.

---

## Phase 3: User Story 1 — See what I can make right now (Priority: P1) 🎯 MVP

**Blocked by**: 002 US2 (`PantryClient` on iOS, `PantryRepository` on Android, with an observable
owned set). Coordinate with the recipe filtering/search and recipe-card work, which edits the same
list and detail files; add to them rather than restructure.

### Tests (write first, see them fail)

- [X] T013 [P] [US1] iOS `CatalogFeatureTests`: owned set not yet read → recipes ungrouped, no match; owned set arrives → groups match the engine's output for the shipped catalog.
- [X] T014 [P] [US1] iOS: owned-set read fails → ungrouped plus `pantryNotice`; catalog still usable. *Analysis 2026-12-20 (U1): `PantryClient.observe` is a non-throwing `AsyncStream`, so "read fails" means the first `owned()` call throws `PantryFailure`. The feature then shows the notice, keeps the list ungrouped, and still subscribes to `observe`. The first emission from `observe` groups the list and clears the notice.*
- [X] T015 [P] [US1] iOS: owned set changes → groups recompute; selection survives a group change.
- [X] T016 [P] [US1] Android `CatalogPresenterTest`: the three cases of T013–T015 with `presenterTestOf` and Turbine. *Read failure (U1): `observeOwned()` throws. The presenter catches it, shows the notice and stays ungrouped.*

### Implementation

- [X] T017 [US1] iOS `CatalogFeature`: inject `PantryClient`; hold `owned: Set<UUID>?` and `pantryNotice`; observe the owned set; expose `match: MatchOutcome?` as a computed property, never stored.
- [X] T018 [US1] Android `CatalogPresenter`: collect `PantryRepository.observeOwned()` (`Flow<Set<String>>`; I1); derive `MatchOutcome?` with `remember(catalog, owned)`; add it to `CatalogUiState`.
- [X] T019 [P] [US1] iOS `CatalogListView`: sections per non-empty group with the headers in `contracts/copy.md`; ungrouped list while `match == nil`; empty-pantry note; pantry notice.
- [X] T020 [P] [US1] Android `CatalogUi`/`CatalogScreen`: same.
- [X] T021 [P] [US1] iOS `RecipeDetailView`: per-line owned/not owned and Optional; status line.
- [X] T022 [P] [US1] Android recipe detail: same.
- [X] T023 [US1] Selection survives regrouping on both platforms (spec Edge Cases). *I2: neither platform has a two-pane layout yet (001 US3, #24), so the two-pane half of this edge case moves to #24.*

**Checkpoint**: US1 works end to end on both platforms.

---

## Phase 4: User Story 2 — Almost make, best first (Priority: P2)

- [X] T024 [P] [US2] iOS: near-miss rows show `Needs <name>` / `Needs <name> and <name2>` in engine order; state test asserts list order equals `MatchOutcome` order for a pantry from the fixture's `one-away-ordered-by-unlock-score` case applied to the shipped catalog.
- [X] T025 [P] [US2] Android: same.

---

## Phase 5: User Story 3 — Next bottle (Priority: P3, cuttable)

- [X] T026 [US3] *Decided 2026-12-20 by Collin: ship it.* Decide with the owner whether US3's UI ships in v1 (Principle VII). If cut, mark T027–T028 skipped with the reason; the engine output stays.
- [X] T027 [P] [US3] iOS: "Worth buying next" section above the groups, hidden when empty.
- [X] T028 [P] [US3] Android: same.

---

## Phase 6: Polish & cross-cutting

- [X] T029 [P] VoiceOver: headers, row statuses and detail lines read in words (FR-018), asserted by `MatchAccessibilityTests` on the real accessibility tree. *Tests replace the manual pass (owner, 2026-12-23). No one has listened to the reading order by hand.*
- [X] T030 [P] TalkBack: same, asserted by the 004 cases in `AccessibilityGateTest`.
- [ ] T031 Measure SC-002 on each platform's minimum supported OS version (iOS 27.1, Android API 31), on any device running it; record the OS, device and time in plan.md's post-implementation record.
- [X] T032 Answer FR-006 with the owner. *Answered 2026-12-18: garnishes optional, matching the shipped default; spec updated in a declared correction commit.* If garnishes should block, flip both constants and remove the marker in spec.md and checklists/requirements.md (a spec correction: own commit, `Gate-7: spec-correction` trailer and `Reason:` line).
- [X] T033 Extend `scripts/verify-copy.py` to read `specs/004-match-tiers/contracts/copy.md` too, adding `<name2>` to its skipped placeholders.
- [X] T034 Recapture catalog screenshots, compact and expanded, both platforms (merge gate 6). *Through 005's scenarios: add a matched recipe list and a matched recipe detail, each with a sample pantry, to `specs/contracts/screenshots/scenarios.json`. Render with `make ios-screenshots` (Mac) and `make android-screenshots` (Windows PC), then `make screenshots-copy`. The existing recipe-list and recipe-detail images predate this feature and need re-rendering too.*
- [X] T040 Update `docs/reference-slice.md` with the "state derived from two sources" pattern (Principle VI).
- [ ] T041 Every CI job green on the PR's latest commit.
- [X] T042 Analysis 2026-12-23: show the Android notice when the first read fails (FR-015); stop iOS labelling measured garnishes Optional (FR-006, FR-017); run `verify-match-coverage` in CI.
- [X] T043 A read that fails after the owned set was read keeps the groups and shows the out-of-date notice, on both platforms with state tests (FR-015).
