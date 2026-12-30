# Tasks: A Count Above 1 Is Plural

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [quickstart.md](./quickstart.md)

**Tests**: The spec asks for shared fixture cases (FR-005), so they come first and must fail before the code
changes.

`[Mac]` runs on the MacBook Air. Android's tests run in CI, or on the PC if CI fails.

## Phase 1: Setup

None. No project or dependency changes.

## Phase 2: The contract (blocks both platforms)

- [X] T001 Change UNT-023 to the plan's wording, ending `*(changed in 023)*`, add UNT-031 the same way, set `unitContractVersion` to 4 (the version line and UNT-028's example), and update the fixture table, both case counts and History in `specs/areas/units.md`
- [X] T002 Set version 4, add the plan's six cases and reword the description of `quantity-no-plural-when-written-plural` in `specs/contracts/fixtures/units/unit-cases.json`, and create `specs/contracts/fixtures/units/shipped-plurals.json`

## Phase 3: User Story 1 - Read a count that sounds right (P1)

**Goal**: A recipe's count above 1 is plural, shown and spoken, on both platforms.

**Independent test**: Each platform's unit suite passes all 69 cases, and its shipped-catalog suite makes exactly the approved plurals.

- [X] T003 [P] [US1] Name the six new cases and expect version 4 in `ios/HomeBarTests/MeasureFormatterTests.swift`, and test UNT-031 in `ios/HomeBarTests/ShippedCatalogTests.swift`
- [X] T004 [P] [US1] Name the six new cases in `android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`, and test UNT-031 in `android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt`
- [X] T005 [US1] [Mac] Run the iOS unit suite and see the four `count-above-1-plural-*` cases fail and the two `ends-in-s` cases pass
- [X] T006 [P] [US1] Replace `pluralizes` with a function that returns the line's text with UNT-023's plural in `ios/HomeBar/Sources/Units/MeasureFormatter.swift`, and call it from `joined` in `ios/HomeBar/Sources/Catalog/RecipeCardView.swift`
- [X] T007 [P] [US1] The same in `android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt` and `joinLine` in `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`; the class comment names version 4

## Phase 4: Checks

- [X] T008 [Mac] Run `MeasureFormatterTests` and `ShippedCatalogTests`, `make verify-unit-coverage verify-rule-coverage`, and `make lint`
- [X] T009 Check that no shipped count above 1 has a last word without a final "s" (SC-001, quickstart step 4)
- [X] T010 Push, mark #264 ready, and see both platforms' full suites pass in CI

## Dependencies

- T001 and T002 come first. T003 and T005 come before T006, and T004 before T007.
- iOS (T003, T005, T006) and Android (T004, T007) don't depend on each other.

## Strategy

One story, one pull request. Nothing on screen changes, so there are no screenshots.
