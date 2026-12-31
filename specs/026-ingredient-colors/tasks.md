# Tasks: Color Each Ingredient Like the Real Thing

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md), [quickstart.md](./quickstart.md)

**Tests**: Required. The shared fixtures and both platforms' tests are written first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** ingredient tiles, **[US2]** "Worth buying next"
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`,
`fixtures/…` is `specs/contracts/fixtures/…`.

**True of both pull requests**: it opens as a draft; changed area rules end with `*(changed in 026)*` and the area gains
a History row; code cites rule ids; the affected tests, `make verify-*` and lint pass; and its part of
[quickstart.md](./quickstart.md) is done before it is marked ready.

## Phase 1: Setup

- [X] T001 [any] Check that 025 is built, and which catalog format is next. The tasks say 9; renumber if it isn't

## Phase 2: Pull request 1, a color for each ingredient in the catalog

Closes #281.

**Goal**: both apps know each ingredient's color. Nothing a person sees changes.

**Independent test**: both apps' tests read every shipped ingredient's color.

- [X] T002 [US1] [any] Move every catalog fixture in `fixtures/` to version 9 and add `fixtures/v8-document.json`. Add `fixtures/ingredient-colors.json`: upper and lower case, no color, and each fault in FR-002, one of them with another fault in the same entry. Describe them in `specs/contracts/expectations.md`
- [X] T003 [P] [US1] [Mac] Read those cases, and refuse version 8, in `ios-test/CatalogClientTests.swift`. In `ios-test/ShippedCatalogTests.swift`: no shipped ingredient has the default, the eight juices differ
- [X] T004 [P] [US1] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt` and `android-test/catalog/ShippedCatalogTest.kt`
- [X] T005 [US1] [any] Add each color in `specs/026-ingredient-colors/design/colors.json` to its ingredient in `specs/data/iba/ingredient-map.json`. Version 9, the key and its faults in `scripts/convert-iba-catalog.py` and `scripts/verify-references.py`; the three fruits in `scripts/build-drawings.py --check`. Generate both `catalog.json` copies
- [X] T006 [P] [US1] [Mac] Give `ios/Ingredients/Ingredient.swift` its color, read it in `ios/Catalog/CatalogClient.swift`, and accept version 9
- [X] T007 [P] [US1] [PC] The same in `android/ingredients/Ingredient.kt` and `android/catalog/CatalogRepository.kt`
- [X] T008 [P] [US1] [any] `specs/areas/catalog-format.md`: add CAT-071; change CAT-005, CAT-006, CAT-022, CAT-028, CAT-045, CAT-052, CAT-057 and the skip-reporting table. `specs/areas/drawings.md`: change DRW-010

**Checkpoint**: every image is the same.

Added on 2026-12-31, after Collin saw the first version:

- [X] T021 [US1] [any] Replace the 132 colors with the approved ones in `specs/026-ingredient-colors/design/colors.json` and `specs/data/iba/ingredient-map.json`, and generate both `catalog.json` copies. Make `scripts/verify-references.py` refuse a color too dark for the near-black picture (FR-005). Change CAT-057 and CAT-071
- [X] T022 [P] [US1] [any] Remove the check that clear ingredients share a color from `ios-test/ShippedCatalogTests.swift` and `android-test/catalog/ShippedCatalogTest.kt`

## Phase 3: Pull request 2, the ingredient tiles and suggestions

Closes #282.

**Goal**: ingredients are shown in their own colors, and no category has one.

**Independent test**: compare both screens with the mockups.

- [X] T009 [P] [US1] [Mac] In `ios-test/ContrastTests.swift`, check every pair in the spec's *Design* table for every shipped ingredient and the default, in light and dark, in place of the category pairs, and the edge's color for a pale, a dark and a default ingredient (FR-012)
- [X] T010 [P] [US1] [PC] The same in `android-test/theme/ContrastTest.kt`
- [X] T011 [US1] [Mac] Give `ios/Drawing/CategoryIcon.swift` the ingredient's color, choose the picture's ink by contrast, and draw the edge inside the shape (FR-012). Fill the tile in `ios/Ingredients/IngredientsView.swift` with `header` or `card`
- [X] T012 [US2] [Mac] Fill the suggestions in `ios/Catalog/CatalogStateViews.swift` with `card`, with the bare picture as FR-008 says. Remove `ios/Theme/IngredientColors.swift`
- [X] T013 [US1] [PC] The same as T011 in `android/drawing/CategoryIcon.kt` and `android/ingredients/IngredientsUi.kt`
- [X] T014 [US2] [PC] The same as T012 in `android/catalog/RecipeListItems.kt`, where a suggestion now carries its ingredient's color. Remove `android/theme/IngredientColors.kt`, its use in `android/theme/HomeBarTheme.kt`, and `bareIconInCategoryColor` from `android/theme/Colors.kt`
- [X] T015 [P] [US1] [any] `specs/areas/pantry.md`: add PAN-076 and change PAN-066 and PAN-067. `specs/areas/recipes.md`: change REC-076. `specs/areas/app-shell.md`: change SHL-056. Point from `specs/021-visual-design/contracts/design.md` to them
- [X] T023 [US1] [Mac] [PC] Remove the edge from the icon and its test on both platforms (FR-012), and the unused `Palette.categoryIcon` in `ios/Theme/Palette.swift`. Change PAN-076
- [X] T016 [US1] [Mac] Show Collin both platforms' lists in light and dark, and tune colors in `specs/data/iba/ingredient-map.json`. Generate the catalogs and run T009 and T010 again
- [X] T017 [P] [US1] [Mac] Retake the iOS images with tiles or suggestions, the iPhone Duo ones included, in `docs/screenshots/`
- [X] T018 [P] [US1] [PC] The same for Android's images in `docs/screenshots/`

## Phase 4: Polish

- [X] T019 [any] Run `/speckit-converge` after pull request 2, and check that `specs/026-ingredient-colors/spec.md` describes what was built
- [X] T020 [Mac] [PC] In both pull requests, install the build over the app from `main` and see marks, a favorite and the unit kept (FR-011). Record it in the pull request's description

## Dependencies

- T001 comes first. The two pull requests are a stack.
- In pull request 1: T002, then T003 and T004, then T005, then T006 and T007.
- In pull request 2: T009 and T010, then T011 to T014, then T016, then T017 and T018.

## In parallel

The iOS and Android tasks of each step, and the area specs (T008, T015) beside them.

## Strategy

Pull request 1 is invisible, so any image that changes is a bug. Everything a person sees is in pull request 2, which
Collin looks at once.
