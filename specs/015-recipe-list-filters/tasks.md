# Tasks: Recipe List Filters

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md), [data-model.md](./data-model.md),
[contracts/](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: Required. The shared fixtures and both platforms' tests are written first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** liquors, **[US2]** ingredients, **[US3]** search by name
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`,
`fixtures/…` is `specs/contracts/fixtures/…`, `data/…` is `specs/data/iba/…`.

**True of every pull request**: it opens as a draft; changed area rules end with `*(changed in 015)*`, the area gains a
History row and loses what is now built from "Not built yet"; code cites rule ids; new Swift files need
`make ios-project`; the affected tests, every `verify-*` check and lint pass; its part of
[quickstart.md](./quickstart.md) is done before it is marked ready.

## Phase 1: Setup

- [x] T001 [any] Check that the next versions are still catalog format 11 in `specs/areas/catalog-format.md` and scenario file 6 in `specs/contracts/screenshots/scenarios.json`. Renumber the tasks if they aren't
- [x] T002 [P] [Mac] Try research R7 and R10 with a throwaway sheet in `ios/Catalog/CatalogListView.swift`: the sheet is in the rendered image, and a partly open iPhone Duo's hinge can be placed in the sheet's coordinates. Write the result in `specs/015-recipe-list-filters/research.md`
- [x] T003 [P] [PC] The same with a throwaway sheet in `android/catalog/CatalogUi.kt`: `captureScreenRoboImage` shows it, it can be 960 wide, and the fold can be placed in its coordinates

## Phase 2: Pull request 2, liquors in the catalog

Closes #151.

**Goal**: both apps know each spirit's liquor. Nothing a person sees changes.

- [x] T004 [any] Move every catalog fixture in `fixtures/` to version 11 and add `fixtures/v10-document.json`. Add `fixtures/liquors.json` with every row of the *Reading it* table in `contracts/catalog-liquors.md`. Describe both in `specs/contracts/expectations.md`
- [x] T005 [P] [Mac] Read those cases, and refuse version 10, in `ios-test/CatalogClientTests.swift`. In `ios-test/ShippedCatalogTests.swift`: ten liquors, and each spirit's as the spec's table. In `ios-test/ContrastTests.swift`: the liquor colors, with the pairs PAN-076 names
- [x] T006 [P] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt`, `android-test/catalog/ShippedCatalogTest.kt` and `android-test/theme/ContrastTest.kt`
- [x] T007 [any] Add the liquors and each spirit's to `data/ingredient-map.json`, and write them in `scripts/convert-iba-catalog.py`. Add the contract's checks to `scripts/verify-references.py`. Generate both `catalog.json` copies, with `updatedAt` moved on in `data/recipe-text.json` and CAT-051
- [x] T008 [P] [Mac] Read `liquors` and `liquor` in `ios/Catalog/CatalogClient.swift`, `ios/Catalog/CatalogLoadResult.swift` and `ios/Ingredients/Ingredient.swift`, and accept version 11
- [x] T009 [P] [PC] The same in `android/catalog/CatalogRepository.kt` and `android/ingredients/Ingredient.kt`
- [x] T010 [P] [any] `specs/areas/catalog-format.md`: add CAT-076; change CAT-005, CAT-006, CAT-028, CAT-045, CAT-051, CAT-052 and CAT-057; name both fixtures under Shared fixtures

**Checkpoint**: every image is the same.

## Phase 3: Pull request 3, liquors (P1)

Closes #152 with Phase 4.

**Goal**: one Filter button, and a sheet with Favorites and Liquors that applies with "Show".

**Independent test**: Whiskey gives 14 drinks, Whiskey and Gin 41, Clear all 105, and the button's number agrees each time.

- [x] T011 [US1] [any] Add `fixtures/recipe-filter-cases.json` and `fixtures/filter-sheet-cases.json` with the cases in `contracts/recipe-filter.md`. Add both to `EXCLUSIONS` in `scripts/verify-expectations.py`
- [x] T012 [P] [US1] [Mac] Read them in new `ios-test/RecipeFilterTests.swift` and `ios-test/FilterSheetLayoutTests.swift`, with the "Show" number equal to the count in each case. In `ios-test/ShippedCatalogTests.swift`: each liquor lists as many drinks as the spec's table
- [x] T013 [P] [US1] [PC] The same in new `android-test/catalog/RecipeFilterTest.kt` and `android-test/catalog/FilterSheetLayoutTest.kt`, and in `android-test/catalog/ShippedCatalogTest.kt`. Pin Turkish for the first
- [x] T014 [P] [US1] [Mac] Test every row of *What changes it* in `data-model.md`, but the list's search, in new `ios-test/CatalogFilterTests.swift`: also each event with the sheet closed, and REC-026 for Show, Clear filters and removing the open recipe's heart, with one and two panes. Move `ios-test/CatalogFavoritesTests.swift` from the button to the sheet
- [x] T015 [P] [US1] [PC] The same in new `android-test/catalog/CatalogFilterPresenterTest.kt`, with the filters and an open sheet kept through a recreated activity. Move `android-test/catalog/CatalogPanePresenterTest.kt` and `android-test/catalog/CatalogPresenterTest.kt` to the sheet
- [x] T016 [US1] [Mac] Write the filter rule in new `ios/Catalog/RecipeFilter.swift`, with the search text in it, and the sheet's sides and columns in new `ios/Catalog/FilterSheetLayout.swift`
- [x] T017 [US1] [PC] The same in new `android/catalog/RecipeFilter.kt` and `android/catalog/FilterSheetLayout.kt`
- [x] T018 [US1] [Mac] Replace `favoritesOnly` with `filter` and `sheet` in `ios/Catalog/CatalogFeature.swift` and `ios/Catalog/CatalogFeature+Filter.swift`, with the sheet's actions in new `ios/Catalog/CatalogFeature+FilterSheet.swift`. Closing a hidden recipe in `ios/Catalog/CatalogFeature+Preferences.swift` uses the filter rule
- [x] T019 [US1] [PC] The same in `android/catalog/CatalogScreen.kt` and `android/catalog/CatalogPresenter.kt`, with the sheet's state in new `android/catalog/FilterSheet.kt`
- [x] T020 [US1] [Mac] Build the sheet in new `ios/Catalog/FilterSheetView.swift`: Cancel, Clear all, the Favorites toggle, liquor tiles in PAN-067's colors, and the "Show" button, always in view and announced. Sizes are in the design's README, where research R12 allows
- [x] T021 [US1] [PC] The same in new `android/catalog/FilterSheetUi.kt`, with strings in `android/app/src/main/res/values/strings.xml`
- [x] T022 [US1] [Mac] In `ios/Catalog/CatalogListView.swift`, `ios/Catalog/FavoriteViews.swift` and new `ios/Catalog/RecipeListHeader.swift`: the Filter button with its count instead of the Favorites button, the count line with `Clear filters`, pinned and announced, and "No matches", with the magnifying glass `MessageDrawing` already has, beside "No favorites yet" (FR-017). Start at the top as FR-028 says. Share the count line with `ios/Ingredients/IngredientsView.swift`
- [x] T023 [US1] [PC] The same in `android/catalog/CatalogUi.kt` and `android/catalog/CatalogStateUi.kt`, with the count line moved from `android/ingredients/IngredientsUi.kt` to new `android/ui/NarrowingLine.kt`
- [x] T024 [P] [US1] [Mac] Test names, states and the largest text size in `ios-test/FavoritesAccessibilityTests.swift` and new `ios-test/FilterSheetAccessibilityTests.swift`
- [x] T025 [P] [US1] [PC] The same in `android-test/ui/AccessibilityGateTest.kt`, `android-test/ui/RecipeListBarTest.kt` and `android-test/ui/CatalogListPositionTest.kt`
- [x] T026 [US1] [any] Move `specs/contracts/screenshots/scenarios.json` to version 6 with every key in `contracts/scenarios.md`, `search` included, and the two favorites scenarios to them, in `scripts/verify-screenshot-scenarios.py` too. New scenarios wait for T045
- [x] T027 [P] [US1] [Mac] Read version 6 in `ios/App/Scenario/Scenario.swift` and its loader, with `ios-test/ScenarioLoaderTests.swift`, and render an open sheet in `ios/HomeBarScreenshots/ScreenshotRenderer.swift`
- [x] T028 [P] [US1] [PC] The same in `android/app/src/debug/kotlin/com/homebar/scenario/`, `android-test/scenario/` and `android-test/screenshots/ScenarioScreenshotTest.kt`

**Checkpoint**: liquors and Favorites work on both apps.

## Phase 4: Pull request 3, ingredients (P2)

**Goal**: the sheet also lists every ingredient, with a search of its own.

**Independent test**: Lime juice and Mint give eight drinks, the Mojito among them.

- [x] T029 [P] [US2] [Mac] In `ios-test/ShippedCatalogTests.swift`: 134 ingredients offered, and each ingredient of the 73 lines with a choice finds its drink. In `ios-test/CatalogFilterTests.swift`: the sheet's search narrows ingredients only, keeps what is chosen, doesn't change the number, and is empty when the sheet opens again
- [x] T030 [P] [US2] [PC] The same in `android-test/catalog/ShippedCatalogTest.kt` and `android-test/catalog/CatalogFilterPresenterTest.kt`
- [x] T031 [US2] [Mac] Add the Ingredients section to `ios/Catalog/FilterSheetView.swift`: its search, pinned under the top row; tiles with a name and a check; the sheet's own "No matches"; and two sides on a wide sheet or at a hinge (FR-027)
- [x] T032 [US2] [PC] The same in `android/catalog/FilterSheetUi.kt`, with the search field moved from `android/ingredients/IngredientsUi.kt` to new `android/ui/SearchField.kt`
- [x] T033 [P] [US2] [Mac] Add the tiles, the search and both layouts to `ios-test/FilterSheetAccessibilityTests.swift`
- [x] T034 [P] [US2] [PC] The same in `android-test/ui/AccessibilityGateTest.kt`, and in new `android-test/ui/FilterSheetLayoutUiTest.kt` nothing under a fold
- [x] T035 [P] [US2] [any] `specs/areas/recipes.md`: add the rules from REC-090; change REC-006, REC-010, REC-016, REC-023 to REC-026, REC-079, REC-086, its Copy and its Shared fixtures. `specs/areas/matching.md`: MAT-004. `specs/areas/app-shell.md`: SHL-004, SHL-057. `specs/areas/pantry.md`: only its "Not built yet" entry goes. `specs/areas/screenshots-and-ci.md`: SCI-007, SCI-010, SCI-014, SCI-017, SCI-024, SCI-026

## Phase 5: Pull request 4, search by name (P3)

Closes #153 and #62.

**Goal**: typing part of a drink's name finds it.

**Independent test**: `sour` lists four drinks, and the sheet's search stays empty.

- [x] T036 [P] [US3] [Mac] In `ios-test/CatalogFilterTests.swift`: the list's search narrows, closes a hidden recipe as REC-026 says, lasts through a visit to Ingredients, counts in "Show", and Clear all leaves it. In `ios-test/CatalogSplitViewTests.swift`: the field belongs to the list's column
- [x] T037 [P] [US3] [PC] The same in `android-test/catalog/CatalogFilterPresenterTest.kt` and `android-test/ui/RecipeListBarTest.kt`
- [x] T038 [US3] [Mac] Add `search` to `ios/Catalog/CatalogFeature.swift` and the field to `ios/Catalog/CatalogListView.swift`
- [x] T039 [US3] [PC] Add `search` to `android/catalog/CatalogScreen.kt` and `android/catalog/CatalogPresenter.kt`, and the field to `android/catalog/CatalogUi.kt`
- [x] T040 [P] [US3] [Mac] Apply `recipeFilter.search`, which T027 reads, in `ios/App/Scenario/Scenario.swift` and its loader, with `ios-test/ScenarioLoaderTests.swift`
- [x] T041 [P] [US3] [PC] The same in `android/app/src/debug/kotlin/com/homebar/scenario/` and `android-test/scenario/`
- [x] T042 [P] [US3] [any] `specs/areas/recipes.md`: the search rule, and its strings in Copy

## Phase 6: Polish, in pull request 4

- [ ] T043 [P] [Mac] Go through `specs/015-recipe-list-filters/quickstart.md` with VoiceOver, on an iPad and on a partly open iPhone Duo, check that the list keeps up with fast typing (SC-006), and record it in the pull request
- [x] T044 [P] [PC] The same with TalkBack, a wide window and the foldable emulator
- [x] T045 [any] Add the six scenarios of `contracts/scenarios.md` to `specs/contracts/screenshots/scenarios.json`. List them, and correct the image counts, in `docs/screenshots/README.md` and in SCI-015 and SCI-016 of `specs/areas/screenshots-and-ci.md`
- [x] T046 [P] [Mac] Retake every changed iOS image in `docs/screenshots/`, the iPhone Duo ones included
- [x] T047 [P] [PC] The same for Android's images in `docs/screenshots/`
- [x] T048 [any] Run `/speckit-converge`, and check that `specs/015-recipe-list-filters/spec.md` describes what was built

## Dependencies

- T001 comes first, and T002 and T003 before T016. The pull requests are a stack, in order.
- In each: fixtures, then both platforms' tests, then data and code, then area specs beside the code.
- T007 changes the shipped catalog, so the shipped-catalog tests of pull request 2 pass only after it.
- Phase 4 builds on Phase 3's sheet. Phase 5 needs only Phase 3.
- T046 and T047 come after T045 and all other code.

## In parallel

The iOS and Android tasks of each step, and the area specs beside them.

## Strategy

User Story 1 is the smallest useful part: Favorites and liquors through one sheet. The stack still merges together.

## Phase 7: Convergence

- [x] T049 [Mac] Make the Favorites toggle in `ios/Catalog/FilterSheetParts.swift` the system's switch in its own green per FR-026 (contradicts)
- [x] T050 [Mac] On two sides, line up the "Ingredients" heading in `ios/Catalog/FilterSheetView.swift` with the top row beside it, as Android does, per FR-027 (partial)
- [x] T051 [Mac] Retake the iOS images T049 and T050 change per FR-023 (partial)

## Phase 8: From trying it on a phone, in pull request 4

- [x] T052 [any] Record both decisions of 2027-01-01 in this spec, its copy contract and `specs/areas/recipes.md` (REC-090, REC-094, Copy)
- [x] T053 [Mac] Remove the count line from the recipe list on iOS, and keep the count's announcement, `Clear filters` under "No matches", and the Ingredients screen's own line (REC-094, PAN-031). Update its tests
- [ ] T054 [PC] The same on Android. There the visible line is also what announces the count (the live region in `android/ui/NarrowingLine.kt`), so the recipe list needs another way to announce it, one that TalkBack doesn't stop on as an empty element
- [x] T055 [Mac] Say how each section's choices combine in the sheet's two headings on iOS, each one heading to VoiceOver, also at the largest text size (REC-090). Test what is spoken
- [ ] T056 [PC] The same on Android, with TalkBack
- [x] T057 [Mac] Retake the iOS images T053 and T055 change, once, after both
- [ ] T058 [PC] Retake the Android images T054 and T056 change, once, after both
- [x] T059 [any] Record what analyze found missing: the crease, the scroll while typing, the level tops, the turned phone and the old count line, in this spec, its plan and research, and REC-016, REC-091 and REC-093
- [x] T060 [Mac] Test in `ios-test/` that the recipe list posts `Showing <n> of <total> recipes` when the count changes, and nothing when no filter or search is on (REC-094)
- [ ] T061 [PC] The same in `android-test/ui/AccessibilityGateTest.kt`, in place of the test on the visible line
- [ ] T062 [any] When the rest of this phase is done, run `/speckit-converge` and set this spec's status to Built
