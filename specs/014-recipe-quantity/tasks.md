# Tasks: Recipe Quantity and a Recipe Screen That Fits a Tablet

**Input**: Design documents from `/specs/014-recipe-quantity/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/units-quantity.md,
contracts/detail-layout.md, contracts/scenarios-quantity.md, contracts/copy.md

**Tests**: REQUIRED. Constitution Principle V: every new transition tested on both platforms; the
unit fixture and the new layout fixture pass on both (FR-008, FR-013).

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 (quantity) / US2 (layout)
- **Machine tags**: **[cloud]** code and document edits, both platforms (any session); **[Mac]**
  needs Xcode or the iOS simulator; **[PC]** needs the Android SDK or emulator (Windows PC: run
  Gradle as `gradlew.bat` inside `android/`).

**Commit discipline**: a spec or contract edit is its own deliberate commit, never a side effect of
a task (Principle I, Agent conduct). T002, T003 and T035's contract edits are explicitly
instructed by this task list, which Collin approves by merging the spec PR. If building shows the
spec is wrong, stop, change the spec where the problem is found, and record it in decisions.md.

**Baseline**: `014-recipe-quantity`, which is stacked on #61 and the IBA catalog. The branches and which
tasks go in each are in plan.md "Parts". Never rebase or force-push.

**Lint**: every commit passes `make lint`. Keep SwiftLint's default limits: split a file that
reaches one (the plan's new files exist for this).

---

## Phase 1: Setup

- [X] T001 [cloud] Create the part's branch; `.specify/feature.json` names `specs/014-recipe-quantity`. Run the cloud
  gates once and note they pass: `make verify-catalog verify-references verify-expectations
  verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy
  verify-screenshot-scenarios`. `unitContractVersion` goes from 2 to 3 and
  `scenarios.json` from 3 to 4.
- [X] T002 [cloud] In `specs/008-recipe-options/spec.md`, Out of Scope: change "and scaling a recipe
  up or down" to "and scaling a recipe beyond the quantity of 1 to 4 that
  `014-recipe-quantity` adds", and add under **Builds on** a line "**Amended by**:
  `014-recipe-quantity` (quantity on recipe detail; `contracts/units.md` quantity section)". Its
  own commit (`spec: 008 points to 014 for scaling (#82)`).

---

## Phase 2: Foundational — the contract and the formatter

**Purpose**: the arithmetic and wording both stories render through. Blocks US1.

- [X] T003 [cloud] Fold `specs/014-recipe-quantity/contracts/units-quantity.md` into
  `specs/008-recipe-options/contracts/units.md`: amend **Inputs** (add `n`), **Per line** (the
  multiplied pseudo-code), **Spoken text** (one sentence), add **Line text: count nouns** and
  `hasAmount` under **Per recipe**, extend **Properties**, the **Fixture format** (optional
  `quantity`, `name`, `preparation`, `line`, `lineSpoken`; required `hasAmount`) and the **Cases**
  table (20 rows). Bump `**unitContractVersion**` to the number decided in T001. Then replace
  `units-quantity.md`'s body with a two-line pointer to 008's `units.md` and the version it went
  in at. Own commit.
- [X] T004 [cloud] `specs/contracts/fixtures/units/unit-cases.json`: set `unitContractVersion` to
  match T003; add `"hasAmount"` to every existing case's `expected` (true when any line has
  an `amount`, so false for the splash, pinch and top cases); add the 20 cases in `units-quantity.md` "New cases", each with `description`, exact
  `text`/`spoken` for every line and `line`/`lineSpoken` for the five plural cases (three that
  pluralize: `2 Sugar cubes`, `2 Egg whites`, `3 Cherries` with `3 Peaches`; and two that don't). Recompute
  every expected value by hand from the formulas; the worked examples table is the check.
- [X] T005 [P] [US1] [cloud] `ios/HomeBar/Sources/Units/MeasureFormatter.swift`: add `quantity: Int
  = 1` to `text(line:unit:base:)` and `spoken(line:unit:base:)`; multiply the quarters
  (counts, dashes, drops, shots, spoons), the half millilitres (ml in ml), `quarterOunces` and `halfParts`
  by it before drawing, never `base`; add
  `static func hasAmount(lines:) -> Bool`; add `static func pluralizes(_ line:, quantity:) -> Bool`
  and `static func plural(_ word: String) -> String` (consonant+y → ies; s/x/z/ch/sh → es; else s;
  ASCII, case kept). `precondition(quantity >= 1)`. Update the doc comment to name 014.
- [X] T006 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt`:
  the same as T005 in Kotlin (`quantity: Int = 1`, `hasAmount`, `pluralizes`, `plural`,
  `require(quantity >= 1)`), no locale, `Int` only.
- [X] T007 [P] [US1] [cloud] `ios/HomeBar/Sources/Catalog/RecipeCardView.swift`, extension
  `RecipeIngredientLine`: add `quantity: Int = 1` to `displayText(in:unit:base:)` and
  `spokenText(in:unit:base:)`; in `joined`, when `MeasureFormatter.pluralizes(self, quantity:)`,
  pluralize the last word of `preparation` if present, else the last word of the name. Cards keep
  calling without `quantity` (FR-007).
- [X] T008 [P] [US1] [cloud] `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`:
  the same for `RecipeIngredientLine.displayText(names, unit, base)` / `spokenText` and
  `joinLine` (`quantity: Int = 1`). Cards unchanged.
- [X] T009 [P] [US1] [cloud] `ios/HomeBarTests/MeasureFormatterTests.swift`: one test per new case
  id (named with the id, as the existing ones are); the case runner reads optional `quantity`,
  asserts `hasAmount` on every case, and when a line has `line`/`lineSpoken` asserts
  `displayText`/`spokenText` with an `IdentifiedArrayOf<Ingredient>` built from the case's `name`.
- [X] T010 [P] [US1] [cloud] `android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`:
  the same in Kotlin (`decodeLine` reads `name`/`preparation`; a names map from the case).
- [X] T011 [cloud] `make verify-unit-coverage` passes (every id named in both suites, versions
  agree). Existing cases and tests pass with their expected text unedited (SC-001).
  Add a whole-catalog check to both suites: for every shipped line in each unit, a line with no amount
  reads the same at 1 and 4, and a `ml`, spoon, dash, drop, shot or count line's number at 4 is four times its number at 1: `MeasureFormatterTests` /
  `MeasureFormatterTest` load the shipped catalog via the existing fixture loaders.
- [X] T042 [US1] [cloud] In `specs/010-iba-catalog/data/recipe-text.json`, make three steps say their
  amount is per drink (FR-019): Canchanchara 1 (`50 ml of water per drink`), Mint Julep 1 (`2 teaspoons of
  water per drink`), Zombie 3 (`about 170 g of cracked ice per drink`). Regenerate both catalogs with
  `scripts/convert-iba-catalog.py`; `--check` passes. Own commit.
- [X] T044 [US1] [cloud] In the same file, take the amount out of five steps whose ingredient line already
  covers it (FR-019, O8): Americano 2, Gin Fizz 3, Horse's Neck 3, Pisco Sour 3 and Spritz 2. Regenerate
  both catalogs as in T042.

**Checkpoint**: the contract, fixture and both formatters agree; only the steps in T042 and T044 have changed on screen.

---

## Phase 3: User Story 1 — quantity (Priority: P1) MVP

**Goal**: a quantity from 1 to 4 on recipe detail that multiplies every shown amount.

**Independent Test**: spec US1 (Daiquiri in oz, ml, parts at 2; reopen resets to 1).

- [X] T012 [US1] [cloud] Copy (`contracts/copy.md`): `ios/HomeBar/Sources/Units/UnitCopy.swift`
  gains `extension Copy { enum Quantity { control, decrease, increase, static func value(_ n: Int)
  } }` ("1 drink" / "\(String(n)) drinks", no formatter); `android/app/src/main/res/values/
  strings.xml` gains `quantity_control_label`, `quantity_decrease`, `quantity_increase`,
  `quantity_value_one` (`1 drink`) and `quantity_value_many` (`%1$s drinks`), two strings rather
  than `<plurals>`, following `match_finishes_one` / `match_finishes_many`, which is the form
  `verify-copy.py` already reads. Add `ROOT / "specs/014-recipe-quantity/contracts/copy.md"` to `COPY_FILES` in
  `scripts/verify-copy.py`; `make verify-copy` passes.
- [X] T013 [P] [US1] [cloud] iOS state, `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`: `State.quantity
  = 1`, `State.pendingQuantity: Int?` (DEBUG seed, doc comment like `pendingSelectionID`); actions
  `quantityDecreased`, `quantityIncreased` (clamp 1...4; no-op at a bound); reset `quantity = 1` in
  `.select(id)` when `id != selectedRecipeID` (before setting it), in `.deselect`, and in
  `apply(_:)`, where `pendingQuantity` (clamped) is applied with `pendingSelectionID` and then
  cleared. `unitChosen`, `favoriteTapped` and emissions leave it alone.
- [X] T014 [P] [US1] [cloud] Android state: `RecipeDetailScreen.kt` gains `val initialQuantity:
  Int = 1` (parcelized), events `QuantityDecreased` / `QuantityIncreased`, and on `State.Loaded`
  `quantity: Int = 1`, `showsQuantityControl` (`MeasureFormatter.hasAmount`), `canDecrease`,
  `canIncrease`. `RecipeDetailPresenter.kt`: take `initialQuantity` (from `HomeBarGraph`'s factory,
  `screen.initialQuantity`), hold `var quantity by rememberRetained { mutableIntStateOf(
  initialQuantity.coerceIn(1, 4)) }`, clamp in the event sink, pass it to `State.Loaded`.
- [X] T015 [P] [US1] [cloud] iOS control, new `ios/HomeBar/Sources/Catalog/RecipeDetailControls.swift`:
  `QuantityControl(quantity:decrease:increase:)`: `Button` `Image(systemName: "minus")`, the number
  `Text(String(quantity))` `.monospacedDigit()` `.accessibilityHidden(true)`, `Button`
  `Image(systemName: "plus")`; each button `.accessibilityLabel(Copy.Quantity.decrease/increase)`,
  `.accessibilityValue(Copy.Quantity.value(quantity))`, `.disabled` at its bound, at least 44×44 pt;
  the group `.accessibilityElement(children: .contain)`, `.accessibilityLabel(Copy.Quantity.control)`.
  Also `RecipeDetailControlsRow` (the unit control and the quantity) as a `ViewThatFits(in:
  .horizontal)` over an `HStack` and a `VStack(alignment: .leading)`, showing each control only
  when its flag is true (`detail-layout.md`, "The controls row").
- [X] T016 [P] [US1] [cloud] Android control, new
  `android/app/src/main/kotlin/com/homebar/catalog/QuantityControl.kt`: `Row` of `IconButton`
  (`ic_remove.xml`, A30, `contentDescription` `quantity_decrease`, `stateDescription` the spoken
  value, `enabled = canDecrease`), the number `Text` with `clearAndSetSemantics {}`, `IconButton`
  (`Icons.Filled.Add`, `quantity_increase`, …); the row `semantics { contentDescription =
  quantity_control_label; isTraversalGroup = true }`. Also `RecipeDetailControlsRow` as a `FlowRow`
  holding the unit control and the quantity, each shown only when its flag is true.
- [X] T017 [US1] [cloud] iOS wiring: `RecipeDetailView.swift` takes `quantity: Int = 1`,
  `decreaseQuantity`/`increaseQuantity` closures; replaces the bare `unitControl` with
  `RecipeDetailControlsRow` (unit when `hasVolume`, quantity when `hasAmount`); `lineView` passes
  `quantity` to `displayText`/`spokenText`. `CatalogListView.swift`'s `CatalogDetailView` passes
  `store.quantity` and sends the two actions. Update the type's VoiceOver doc comment.
- [X] T018 [US1] [cloud] Android wiring: `RecipeDetailUi.kt` passes `quantity`, flags and the two
  events into `RecipeDetailContent`; replaces `if (showsUnitControl) UnitControl(...)` with
  `RecipeDetailControlsRow`; `IngredientLine` text/spoken use `quantity`. Update the KDoc's TalkBack
  description.
- [X] T019 [P] [US1] [cloud] iOS tests, new `ios/HomeBarTests/CatalogQuantityTests.swift`
  (`TestStore`, shipped catalog as `CatalogUnitsTests` loads it): starts at 1; increase to 4 and no
  further; decrease to 1 and no further; `unitChosen` and `favoriteTapped` keep it; `.deselect`
  then `.select` the same id resets; `.select` of another id resets; `.select` of the selected id
  keeps; `apply` resets; `pendingQuantity` is applied with `pendingSelectionID`, clamped, and
  cleared; a recipe with counts but no volume (fixture-built) has `hasAmount` true and `hasVolume`
  false.
- [X] T020 [P] [US1] [cloud] Android tests, `android/app/src/test/kotlin/com/homebar/catalog/
  RecipeDetailPresenterTest.kt`: the same transitions through events (starts at 1; clamps; unit
  choice and favorite keep it; `initialQuantity` seeds and is clamped; `showsQuantityControl`
  true/false; `canDecrease`/`canIncrease`), plus a retained-state check if the existing helpers
  support recreating the presenter (`PresenterTestHelpers.kt`); otherwise note it as covered by
  `rememberRetained`'s own contract.
- [X] T021 [P] [US1] [cloud] iOS accessibility, new `ios/HomeBarTests/QuantityAccessibilityTests.swift`
  as an `extension MatchAccessibilityTests` (shares its serialized automation switch, like
  `FavoritesAccessibilityTests.swift`): at `.large` and `.accessibility5`, the detail exposes
  `Decrease quantity` and `Increase quantity` with value `1 drink`, each at least 44×44; the
  decrease one is not enabled at 1 (`accessibilityTraits` contains `.notEnabled`); after
  `quantityIncreased` the value is `2 drinks`; the number is not its own element; the Daiquiri's
  first line reads `4 ounces White rum` at 2.
- [X] T022 [P] [US1] [cloud] Android accessibility, new `android/app/src/test/kotlin/com/homebar/ui/
  RecipeDetailAccessibilityTest.kt` (Robolectric, `@Config(sdk = [35], qualifiers =
  "w411dp-h891dp-xxhdpi")` as `AccessibilityGateTest`): `assertNothingAnnouncedIsUnlabelled()` on a
  loaded detail; nodes with content descriptions `Decrease quantity` / `Increase quantity` and state
  `1 drink`; decrease `assertIsNotEnabled()` at 1; the number has no semantics; the line content
  description reads `4 ounces White rum` at 2.

**Checkpoint**: US1 works on both platforms at phone width (layout unchanged apart from the
controls row).

---

## Phase 4: User Story 2 — the tablet layout (Priority: P2)

**Goal**: unit control at its natural width; two columns at 600 or across a hinge.

**Independent Test**: spec US2 (Dry Martini on iPad and the Android expanded window;
iPhone Duo open).

- [X] T023 [US2] [cloud] New `specs/contracts/fixtures/detail-layout-cases.json` with the 12 cases in
  `contracts/detail-layout.md` (top-level `breakpoint`, `gap`, `minSide`, `padding`, `note`). Add it
  to `EXCLUSIONS` in `scripts/verify-expectations.py` with a reason naming the two suites;
  `make verify-expectations` passes.
- [X] T024 [P] [US2] [cloud] iOS decision, new `ios/HomeBar/Sources/Catalog/RecipeDetailLayout.swift`:
  `enum RecipeDetailLayout: Equatable { case single; case split(leading: CGFloat, gutter: CGFloat,
  trailing: CGFloat) }` and `static func make(areaWidth: CGFloat, folds: [(frame: CGRect, isActive:
  Bool)], hasSteps: Bool, padding: CGFloat = 16) -> Self`, implementing the contract; the fold filter
  is `IngredientGridPlan.make`'s (active, taller than wide, intersecting), with frames converted to
  content space by subtracting `padding`. Named constants `breakpoint = 600` (comment: the window
  size class compact/medium boundary), `gap = 24`, `minSide = IngredientGridPlan.minimumColumnWidth`.
- [X] T025 [P] [US2] [cloud] Android decision, new
  `android/app/src/main/kotlin/com/homebar/catalog/RecipeDetailLayout.kt`: `sealed interface
  RecipeDetailLayout { data object Single; data class Split(val leading: Float, val gutter: Float,
  val trailing: Float) }` and `internal fun recipeDetailLayout(areaWidthDp: Float, foldMinXDp:
  Float?, foldMaxXDp: Float?, hasSteps: Boolean, paddingDp: Float = 16f)`. `breakpoint` from
  `androidx.window.core.layout.WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND` if androidx.window
  1.5.0 has it, else `600f` with the same comment as iOS.
- [X] T026 [P] [US2] [cloud] iOS fixture test, new `ios/HomeBarTests/RecipeDetailLayoutTests.swift`
  (pattern: `FoldFixtureTests` in `IngredientGridPlanTests.swift`): every case, and the sum
  invariant on every split, reading `FixtureLoader.fixtureURL("detail-layout-cases.json")`.
- [X] T027 [P] [US2] [cloud] Android fixture test, new
  `android/app/src/test/kotlin/com/homebar/catalog/RecipeDetailLayoutTest.kt` (pattern:
  `FoldSplitTest.kt`): every case and the invariant.
- [X] T028 [US2] [cloud] Android hinge helper: move `rememberFoldBounds()` and
  `FoldingFeature.splitsColumns()` (and `findActivity`) from `ingredients/IngredientsUi.kt` to new
  `android/app/src/main/kotlin/com/homebar/ui/FoldBounds.kt` as `internal`; `IngredientsUi.kt`
  imports them. No behaviour change; `FoldSplitTest` and the ingredient tests still pass.
- [X] T029 [P] [US2] [cloud] iOS unit control width, `RecipeDetailView.swift` `UnitControl`:
  `setContentHuggingPriority(.required, for: .horizontal)`; `sizeThatFits` returns `min(intrinsic
  width, proposal.width ?? intrinsic)` with A37's height rule kept. (Moving `UnitControl` into
  `RecipeDetailControls.swift` is fine if it helps the file length.)
- [X] T030 [P] [US2] [cloud] Android unit control width, `RecipeDetailUi.kt` `UnitControl`: drop
  `Modifier.fillMaxWidth()` from `SingleChoiceSegmentedButtonRow`; keep it inside the `FlowRow`'s
  width.
- [X] T031 [US2] [cloud] iOS columns, `RecipeDetailView.swift`: wrap the `ScrollView` in a
  `GeometryReader`; read `proxy.reservedRegions(kind: .division) + .occlusion` as `IngredientsView`
  does; `RecipeDetailLayout.make(...)`; for `.split` lay the ingredients section and (if any) the
  steps section in an `HStack(alignment: .top, spacing: 0)` with frames `leading`, `gutter` (a clear
  spacer) and `trailing`, each column `.accessibilityElement(children: .contain)`; keep name,
  descriptor and status above; keep horizontal padding out of the coordinate space the folds are
  read in (see `IngredientsView`'s comment) by padding the columns, not the proxy. The source
  line (plain or linked) goes after the columns, full width.
- [X] T032 [US2] [cloud] Android columns, `RecipeDetailUi.kt`: `BoxWithConstraints` around the
  scrolling content; `rememberFoldBounds()` converted to dp in content space as `IngredientsUi.kt`
  does; `recipeDetailLayout(...)`; for `Split`, a `Row` of two `Column`s with widths `leading`,
  a `Spacer(gutter)`, `trailing`, each `Column` `Modifier.semantics { isTraversalGroup = true }`;
  header above, the source line below.
- [X] T033 [P] [US2] [cloud] iOS layout accessibility, in `QuantityAccessibilityTests.swift`: the
  Dry Martini detail hosted at `.frame(width: 1032)`: every ingredient element's index is before the
  first `Step 1.` element; the `Units` control's frame width is less than half the view; at
  `.accessibility5` and width 402 the quantity buttons' frames are below the unit control's and
  inside the view. A recipe built in the test with no steps, at 1032: no `Steps` header, and ingredient frames' `maxX` is
  within the leading column.
- [X] T034 [P] [US2] [cloud] Android layout accessibility, in `RecipeDetailAccessibilityTest.kt`:
  with `qualifiers = "w1333dp-h800dp-hdpi"`: ingredient nodes precede `Step 1.` in traversal
  (`onAllNodes` order within traversal groups); the unit control's width is less than half the
  root; at `fontScale = 2f` and 411 dp the quantity row's top is below the unit control's bottom;
  a recipe built in the test with no steps shows no `Steps` heading.

**Checkpoint**: both stories work; screenshots remain.

---

## Phase 5: Screenshots, runs and records

- [X] T035 [US1] [cloud] Scenarios (`contracts/scenarios-quantity.md`): `specs/005-state-driven-
  screenshots/contracts/scenarios.md` (key row, version line, step 4 mention); `specs/contracts/
  screenshots/scenarios.json` (`schemaVersion` to the number from T001; add
  `recipe-detail-quantity`); `scripts/verify-screenshot-scenarios.py` (version, `quantity` in
  `SCENARIO_KEYS`, integer 1–4, only with `openRecipe`); iOS `App/Scenario/Scenario.swift` and
  `ScenarioLoader.swift` (decode, set `state.catalog.pendingQuantity`), `ios/HomeBarTests/
  ScenarioLoaderTests.swift`; Android `debug/.../scenario/Scenario.kt` and `ScenarioLoader.kt`
  (decode, `initialQuantity`), `HomeBarGraph.kt` (`initialQuantity: Int = 1`, passed to
  `CatalogPresenter`), `CatalogPresenter.kt` (push `RecipeDetailScreen(initialRecipeId,
  initialQuantity)`), `HomeBarApplication.rebuildGraph`, and `ScenarioLoaderTest.kt` /
  `ScenarioContractTest.kt`. Version-3 files are refused. `make verify-screenshot-scenarios` passes.
- [X] T036 [Mac] `make ios-project` (new Swift files), then `make ios-test`, `make ios-test-turkish`,
  `make lint-ios`. Fix and push from the cloud if anything fails.
- [X] T037 [PC] `gradlew.bat :app:testDebugUnitTest` and ktlint (`make android-test`, `make
  lint-android` under bash). Fix and push from the cloud if anything fails.
- [X] T038 [Mac] `make ios-screenshots` then `make screenshots-copy PLATFORM=ios` (10 recipe-detail
  images: 4 existing scenarios and the new one, × compact/expanded); `make ios-screenshots-duo` with the `RECIPE_ID` and `LAUNCH_SECONDS` in `docs/screenshots/README.md`, and
  keep only the three `ios_iphone-duo_recipe-detail-*.png` changes (the list captures don't change).
  Look at each: expanded shows two columns, the Duo partially open image has nothing beneath the hinge.
- [X] T039 [PC] `make android-screenshots` then `make screenshots-copy PLATFORM=android` (10
  images). Look at each.
- [X] T043 [US2] [Mac] [PC] At a hinge, keep the lines above and below the columns within the leading column (A29,
  `detail-layout.md` "At a hinge"): `atHinge` on both platforms' split, asserted from the fixture; the view
  limits the name, descriptor, status and source line to `leading` when it is true. A test on each platform
  lays out a long descriptor at a hinge and checks that nothing passes the leading column, and that the
  same descriptor is wider than that when the split isn't at a hinge.
- [ ] T040 [Mac] [PC] By hand with VoiceOver and TalkBack, quickstart.md "By hand, phone" step 8 and
  the wide steps. Record the result here (as 008's T056 was).
- [X] T041 [cloud] Gate 4: read spec, `units.md` and `detail-layout.md` against what was built and
  amend where they differ (own commit). Replace the bodies of `contracts/units-quantity.md` and
  `contracts/scenarios-quantity.md` with pointers to where they were applied. Update spec Status,
  tick tasks, add any build-time calls to decisions.md. Restore `.specify/feature.json` if needed.
  Run every gate in T001 once more.

---

## Dependencies & Execution Order

- Phase 1 → Phase 2 → Phase 3 → Phase 4 → Phase 5. US2 needs nothing from the formatter, only the
  controls row it lays out (T015–T018); T023–T028 can run alongside Phase 3. T017/T018 and
  T029–T032 edit the same two files (`RecipeDetailView.swift`, `RecipeDetailUi.kt`), so do those
  in that order.
- T003 before T004 (the fixture follows the contract). T004 before T009/T010. T005–T008 in
  parallel. T013–T016 in parallel. T023 before T026/T027. T028 before T032.
- T035 before T038/T039. T036/T037 after all code tasks; T038/T039 after T036/T037 pass.
- Mac and PC tasks: T036, T038, T040 (Mac); T037, T039, T040 (PC). Everything else is cloud.

## Parallel example (US1, after Phase 2)

```text
T013 iOS state           | T014 Android state
T015 iOS control         | T016 Android control
T019 iOS state tests     | T020 Android presenter tests
```

## Implementation strategy

MVP is Phase 1–3 (quantity at phone width, both platforms). Phase 4 adds the layout. They ship as
stacked PRs (plan "Parts").
