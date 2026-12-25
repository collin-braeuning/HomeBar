# Implementation Plan: Recipe Quantity and a Recipe Screen That Fits a Tablet

**Branch**: `014-recipe-quantity` (this spec PR #94, into `main`); implementation on
`82-recipe-quantity` from `main` (see "Parts") | **Date**: 2026-12-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/014-recipe-quantity/spec.md`

## Summary

Two user stories on one screen, recipe detail, on both platforms.

- **Quantity** (US1): a `− n +` control from 1 to 4 at the top of the ingredients. The pure measure
  formatter (008) gains a quantity input that multiplies the amount already drawn (rounded quarter
  ounces, rounded half parts, ml, dashes, counts), plus one wording rule for a count written as 1.
  The shared unit fixture gains 14 cases and a `hasAmount` key; 008's `units.md` takes the change at
  the next `unitContractVersion`. Quantity is screen state: in `CatalogFeature` on iOS, in
  `RecipeDetailPresenter`'s retained state on Android. Cards don't change.
- **Layout** (US2): the unit control stops filling the width; the quantity sits after it and wraps
  below it when needed; at a recipe area of 600 or more, or with a vertical hinge crossing it,
  ingredients and steps sit in two columns, split at the hinge's reported edges. The split is a
  pure per-platform function asserted by a new shared fixture, following 002's ingredient grid.
- **Evidence**: one new screenshot scenario (`quantity` key, scenarios `schemaVersion` bump), every
  recipe-detail image re-rendered, the three iPhone Duo recipe-detail captures retaken.

What doesn't change: the catalog and its format, the preferences store and its records, the match
engine, the recipe list and its cards, the favorites filter, next-bottle suggestions.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency, warnings as errors); Kotlin 2.4.21 with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture, SwiftUI, UIKit (`UISegmentedControl`
already wrapped by `UnitControl`). Android — Circuit 0.40.0 (`rememberRetained`), Jetpack Compose
with Material 3 from BOM 2026.12.00 (`FlowRow`, `IconButton`, `SingleChoiceSegmentedButtonRow`),
`material-icons-core` (`Add`, `Remove`), `androidx.window` 1.5.0 (`FoldingFeature`,
`WindowInfoTracker`). **No new library** on either platform.

**Storage**: none new. Quantity is screen state (data-model.md).

**Testing**: iOS — Swift Testing + TCA `TestStore`; the accessibility-tree harness in
`ios/HomeBarTests/MatchAccessibilityTests.swift` (`make ios-test`, Mac). Android — JUnit4, Circuit
`presenterTestOf`/`test {}` with Turbine, Robolectric Compose tests as `AccessibilityGateTest`
(`make android-test`, PC). Shared fixtures: `fixtures/units/unit-cases.json` (amended),
`fixtures/detail-layout-cases.json` (new). Lint: `make lint` (SwiftLint strict, ktlint).

**Target Platform**: iOS 27.1+; Android (existing minSdk)

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: none new; one multiplication per line and one layout decision per width
change.

**Constraints**: at quantity 1 nothing a person sees changes (SC-001). Integer arithmetic only for
measures. No locale-aware number formatting. Layout decisions from width and reported hinge only.

**Scale/Scope**: about 4 new source files and 4 new test files across the two platforms (iOS
regenerates `project.pbxproj` once on the Mac); 1 fixture amended (14 cases added), 1 fixture new
(12 cases); 3 contract documents amended (008 `units.md`, 005 `scenarios.md`, 008 spec Out of
Scope); 3 Python scripts touched (`verify-copy.py`, `verify-expectations.py`,
`verify-screenshot-scenarios.py`); 1 new scenario; 23 screenshots replaced or added (10 rendered
per platform and 3 iPhone Duo captures; research R8).

## Constitution Check

*GATE: checked before research and again after design; passes. Checked against constitution v4.0.1.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, five clarify runs, plan, research, data model, three contracts, quickstart, tasks and decisions under `specs/014-recipe-quantity/`. 008's spec and `units.md`, and 005's `scenarios.md`, are amended by implementation tasks (T002, T003, T035), deliberately and in the same PR as the code, never as a side effect (A10). Every behavioural claim maps to a fixture case or a state/accessibility test. | Pass |
| **II. Unidirectional state flow** | Quantity is state owned by the reducer (iOS) or presenter (Android), changed only by typed actions/events; views render it and emit events. The layout decision is a pure function of geometry, not state; no view holds state the state layer doesn't own. | Pass |
| **III. Platform-native with contract parity** | The arithmetic is one contract (008 `units.md`, amended) with one shared fixture both platforms pass; the column split is one contract with one shared fixture. Controls are each platform's own (SF Symbols buttons and `UISegmentedControl`; Material `IconButton`s and `SingleChoiceSegmentedButtonRow`); wrapping uses `ViewThatFits` / `FlowRow`. The layout adapts to the width the recipe area is given (the size class breakpoint, 600, applied to that width) and never branches on device identity or a hardcoded screen size. The hinge is read with `reservedRegions(kind: .division)` + `.occlusion` on iOS and `FoldingFeature` on Android, through per-platform functions, not a shared abstraction. `ArrangementView`/`ListDetailPaneScaffold` are for list-detail and stay with #7. | Pass |
| **IV. Offline-first, sync-ready** | No data, record or schema changes. Quantity is deliberately not stored (Collin, O4). | Pass (not engaged) |
| **V. Tested at the state layer** | Every new transition (increase, decrease, bounds, reset on open, kept on unit/favorite) tested with `TestStore` and Circuit `test {}`. Formatter and layout pass shared fixtures on both. No new dependency; nothing reaches a singleton. | Pass |
| **VI. Reference slice** | New code lives in the catalog slice that is the reference (`Catalog/`, `com.homebar.catalog`), following its file and test layout. The Android hinge helper moves from `ingredients/IngredientsUi.kt` to a shared internal file so both screens read the hinge one way (T028); `docs/reference-slice.md` needs no change. | Pass |
| **VII. Ship narrow and finished** | Both platforms in one implementation PR; accessibility names, empty-ish states (no amounts, no steps) and adaptive layout with committed screenshots at both sizes. Quantities above 4 and the two-pane list stay out (#7). | Pass |
| **Contract changes** — bump versions, both platforms, same milestone | `unitContractVersion` → next (2, or 3 after #50), fixture and both formatters in one change (T003–T011). Scenarios `schemaVersion` → next (4 unless #62 bumps first), both readers and the gate in one change (T035). The new layout fixture is new, at no version, like `fold-cases.json`. No persisted shape changes. | Pass |
| **Matching semantics** | Untouched. | Pass |
| Gate 1 transitions tested | See V. | Pass |
| Gate 2 match fixtures | Unchanged; still run. | Pass |
| Gate 3 both platforms | Yes. | Pass |
| Gate 4 spec reflects behaviour | Quickstart; spec amended in the implementation PR if building finds a gap. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | Every recipe-detail rendered image at both sizes on both platforms, one new scenario, three Duo captures (T038, T039). | Pass (needs Mac and PC) |

No violations; Complexity Tracking is empty. **No constitution amendment is needed.**

## Project Structure

### Documentation (this feature)

```text
specs/014-recipe-quantity/
├── spec.md
├── plan.md                         # this file
├── research.md                     # R1–R9
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── units-quantity.md           # proposal; folded into 008 units.md by T003
│   ├── detail-layout.md            # the column decision + fixture
│   ├── scenarios-quantity.md       # proposal; applied to 005 scenarios.md by T035
│   └── copy.md                     # quantity strings (verify-copy)
├── checklists/requirements.md
├── decisions.md
└── tasks.md

specs/008-recipe-options/spec.md                         # Out of Scope line (T002)
specs/008-recipe-options/contracts/units.md              # quantity section, version (T003)
specs/contracts/fixtures/units/unit-cases.json           # 14 cases, hasAmount (T004)
specs/contracts/fixtures/detail-layout-cases.json        # new (T023)
specs/005-state-driven-screenshots/contracts/scenarios.md # quantity key (T035)
specs/contracts/screenshots/scenarios.json               # version bump, 1 scenario (T035)
```

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── Units/MeasureFormatter.swift          # quantity input; hasAmount; pluralizes/plural (T005)
├── Units/UnitCopy.swift                  # Copy.Quantity strings (T012)
├── Catalog/RecipeCardView.swift          # RecipeIngredientLine.displayText/spokenText(quantity:) (T007)
├── Catalog/CatalogFeature.swift          # quantity, pendingQuantity, actions, resets (T013)
├── Catalog/CatalogListView.swift         # CatalogDetailView passes quantity + sends actions (T017)
├── Catalog/RecipeDetailView.swift        # controls row, unit control width, columns (T017, T029, T031)
├── Catalog/RecipeDetailControls.swift    # new: QuantityControl, controls row (T015)
├── Catalog/RecipeDetailLayout.swift      # new: pure column decision (T024)
└── App/Scenario/{Scenario,ScenarioLoader}.swift   # quantity key (T035)
ios/HomeBarTests/
├── MeasureFormatterTests.swift           # 14 new case tests, whole-catalog check (T009, T011)
├── CatalogQuantityTests.swift            # new: TestStore transitions (T019)
├── RecipeDetailLayoutTests.swift         # new: layout fixture (T026)
├── QuantityAccessibilityTests.swift      # new: names, values, order, stacking, unit width (T021, T033)
└── ScenarioLoaderTests.swift             # scenarios version, quantity (T035)
ios/HomeBar.xcodeproj/project.pbxproj     # regenerated, `make ios-project` (T036, Mac)

android/app/src/main/kotlin/com/homebar/
├── units/MeasureFormatter.kt             # quantity; hasAmount; pluralizes/plural (T006)
├── catalog/CatalogUi.kt                  # displayText/spokenText(quantity) (T008)
├── catalog/RecipeDetailScreen.kt         # initialQuantity, events, State.Loaded.quantity (T014)
├── catalog/RecipeDetailPresenter.kt      # retained quantity, clamping (T014)
├── catalog/RecipeDetailUi.kt             # controls row, unit control width, columns (T018, T030, T032)
├── catalog/QuantityControl.kt            # new: control + controls row (T016)
├── catalog/RecipeDetailLayout.kt         # new: pure column decision (T025)
├── catalog/CatalogPresenter.kt           # pushes initialQuantity for the seeded recipe (T035)
├── ui/FoldBounds.kt                      # new: rememberFoldBounds + splitsColumns moved from IngredientsUi (T028)
├── ingredients/IngredientsUi.kt          # uses ui/FoldBounds.kt (T028)
└── HomeBarGraph.kt, HomeBarApplication.kt # initialQuantity seed (T035)
android/app/src/debug/kotlin/com/homebar/scenario/{Scenario,ScenarioLoader}.kt   # quantity key (T035)
android/app/src/main/res/values/strings.xml        # copy.md strings (T012)
android/app/src/test/kotlin/com/homebar/
├── units/MeasureFormatterTest.kt         # 14 new case tests, whole-catalog check (T010, T011)
├── catalog/RecipeDetailPresenterTest.kt  # quantity transitions (T020)
├── catalog/RecipeDetailLayoutTest.kt     # new: layout fixture (T027)
├── ui/RecipeDetailAccessibilityTest.kt   # new: names, values, order, stacking, unit width (T022, T034)
└── scenario/{ScenarioLoaderTest,ScenarioContractTest}.kt  # scenarios version, quantity (T035)

scripts/verify-copy.py                    # + 014 copy.md (T012)
scripts/verify-expectations.py            # + EXCLUSIONS detail-layout-cases.json (T023)
scripts/verify-screenshot-scenarios.py    # version, quantity key rules (T035)
docs/screenshots/                         # re-rendered + new (T038, T039)
```

**Structure Decision**: the existing catalog slice on both platforms. Four new source files
(`RecipeDetailControls.swift`, `RecipeDetailLayout.swift`, `QuantityControl.kt`,
`RecipeDetailLayout.kt`) keep `RecipeDetailView.swift` and `RecipeDetailUi.kt` under the lint
limits (SwiftLint's default file length; 008 already split files for #54's limits). One Android
helper moves to `ui/FoldBounds.kt` so the ingredient grid and the detail read the hinge through the
same code (002 `layout.md`). New Swift files mean one [Mac] `make ios-project` (008 A28 precedent).

## Parts (one PR each, each closing its own part issue)

The repo's linked-issue check (`.github/workflows/linked-issue.yml`) needs every PR to close an
issue. Proposed part issues for Collin to open, by the repo's convention:

1. **014 part 1 of 2: spec** — this PR (`014-recipe-quantity` → `main`). Docs only.
2. **014 part 2 of 2: quantity and tablet layout** — branch `82-recipe-quantity` from `main` after
   part 1 merges (or from `014-recipe-quantity` if Collin wants to build before merging the spec;
   merge, never rebase). All of tasks.md T001–T041. Closes part 2's issue; #82 closes when both are
   done.

A three-part split (quantity, then layout) was considered: both touch the same screen, so gate 6
would require re-rendering every recipe-detail image twice. Split only if review size demands it,
cutting after T022 (US1 complete, with its own screenshots) and moving T023–T034 to a part 3.

## Merge order and expected conflicts

Full table in [research R9](./research.md#r9--merge-order-with-in-flight-work). In short: no
blocking dependency. #85 (source line) goes below the columns whichever lands first; #7 needs no
change here; #50 and this feature each take the next `unitContractVersion` in landing order; the
next `scenarios.json` version goes to whichever of this and #62 lands second.

## Complexity Tracking

None.
