# Tasks: A New Look for Every Screen

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts/](./contracts), [quickstart.md](./quickstart.md)

**Tests**: required. The spec asks for contrast tests, shared fixtures and a build check.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbours (different files, no unfinished dependency)
- **[US1]** drinks by their look, **[US2]** the recipe screen, **[US3]** ingredients, **[US4]** loading and
  messages, **[US5]** dark. Work that serves every story has no label
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Phases follow the [plan's delivery](./plan.md#delivery), and each heading inside one is a pull request with
its own sub-issue. If building shows the spec is wrong, stop and raise it; don't edit it quietly.

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`.

**True of every pull request below**, so not repeated as tasks:

- Changed area rules end with `*(changed in 021)*`, the area gains a History row, and code cites rule ids.
- A new iOS file means running `make ios-project` and committing the project file.
- An area rule says only what a test can check. Colors, sizes and corners stay in the theme.
- No component has a color, type, spacing or corner value of its own; they come from the theme or the drink's
  shades (FR-024). Search the diff for literals before review.
- Bars, controls and their icons are the platform's own (FR-026).
- Each new component has previews of every state in light and dark, on both platforms.
- It opens as a draft. The iOS and Android tests and lint pass in CI before it merges.
- Its changed screens are compared with their design files, and the differences are listed in its description.

---

## Phase 1: The app's own colors (#207)

**Goal**: both apps are black, white and grey in light and dark, with filters that are on filled in ink.

**Independent test**: [quickstart, phase 1](./quickstart.md#phase-1-the-apps-own-colors). No layout changes.

### Pull request 1: colors

- [x] T001 [P] [Mac] New `ios-test/ContrastTests.swift` with a contrast function checked against known pairs (black on white is 21 to 1). Assert, in light and dark, every pair in [design.md](./contracts/design.md#contrast) whose two sides are both `neutral` or `warning` (FR-022)
- [X] T002 [P] [PC] New `android-test/theme/ContrastTest.kt` with the same function, checks and pairs. Also assert that no role of either `ColorScheme` still has Material's default value (FR-021, research R4)
- [x] T003 [Mac] New `ios/Theme/Palette.swift` with the `neutral` and `warning` colors in light and dark, from `design/starting-values/tokens-ios.json`. Only the tokens this pull request uses
- [x] T004 [Mac] Use them on iOS: the root tint in `ios/App/RootView.swift` is `ink`; in `ios/Catalog/` and `ios/Ingredients/` replace `accentColor`, `.green`, `.orange`, `.tint` and secondary styles. Delete `AccentColor.colorset` and its setting in `ios/project.yml`
- [x] T005 [Mac] Fill the favorites, category and owned-only controls with `ink`, with the symbol in `onInk`, when they are on: `ios/Catalog/FavoriteViews.swift`, `ios/Ingredients/IngredientsView.swift`. Labels, traits and values stay the same
- [X] T006 [PC] In `android/theme/`, add the same tokens from `tokens-android.json` and build fixed light and dark `ColorScheme`s with research R4's table in `HomeBarTheme.kt`. Remove the dynamic schemes
- [X] T007 [PC] Fill the favorites, category and owned-only chips with `ink` when they are on, with a check: `android/catalog/CatalogUi.kt`, `android/ingredients/IngredientsUi.kt`. Labels and states stay the same
- [x] T008 [P] [any] `specs/areas/app-shell.md`: add rules for the app's own colors in light and dark (FR-021), the contrast both apps meet (FR-022) and no state told by color alone (FR-023)
- [x] T009 [Mac] Retake every iOS image, the nine iPhone Duo ones included, in a commit of their own (SCI-037)
- [X] T010 [PC] Retake every Android image, the same way

### Pull request 2: dark screenshots

- [x] T011 [P] [US5] [Mac] In `ios-test/ScenarioLoaderTests.swift`: `appearance` reads `light`, `dark` and absent (light), refuses anything else, and version 4 is refused
- [X] T012 [P] [US5] [PC] The same cases in `android-test/scenario/ScenarioContractTest.kt`
- [X] T013 [US5] [any] `specs/contracts/screenshots/scenarios.json`: version 5, and the scenarios `recipe-list-matched-dark`, `recipe-detail-matched-dark` and `ingredient-list-marked-dark` at both sizes. `scripts/verify-screenshot-scenarios.py` accepts `appearance` and version 5 (FR-028). Use the next number if #95 took 5
- [x] T014 [US5] [Mac] `ios/App/Scenario/Scenario.swift` reads `appearance`; `ios/HomeBarScreenshots/ScreenshotRenderer.swift` uses it in both places that force light
- [X] T015 [US5] [PC] `android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt` reads `appearance`; `android-test/screenshots/ScenarioScreenshotTest.kt` sets the `night` or `notnight` qualifier from it
- [X] T016 [P] [US5] [any] `specs/areas/screenshots-and-ci.md`: SCI-007, SCI-010, SCI-014, SCI-024 (version 5 and `appearance`), SCI-027 (the scenario sets the appearance, light by default), and SCI-015 with 25 scenarios and 40 images per platform. Update the count in `docs/screenshots/README.md` if it has one
- [x] T017 [US5] [Mac] Add the six iOS dark images
- [X] T018 [US5] [PC] Add the six Android dark images

**Checkpoint**: phase 1 merges. Later phases are checked in dark as well as light.

---

## Phase 2: Ingredient tiles (#208)

**Goal**: ingredients are tiles in their category's color, two to a row on a phone.

**Independent test**: [quickstart, phase 2](./quickstart.md#phase-2-ingredient-tiles).

**Design**: `states/ingredients-largest-text`, `states/foldable-ingredients` and `-folded`, beside the main screen.

### Pull request 1: the tile

- [x] T019 [P] [US3] [Mac] Extend `ios-test/ContrastTests.swift` with every `ingredient` pair for all eight categories, `neutral.categoryIcon` included, but not `suggestion`
- [X] T020 [P] [US3] [PC] The same in `android-test/theme/ContrastTest.kt`
- [x] T021 [P] [US3] [Mac] Category colors, tile type, corners and spacing in `ios/Theme/`, and the eight category icons as paths in new `ios/Drawing/CategoryIcon.swift`, from `design/screens/ios-ingredients.html`
- [X] T022 [P] [US3] [PC] The same in `android/theme/` and new `android/drawing/CategoryIcon.kt`, each on its scalloped shape, from `design/screens/android-ingredients.html`
- [x] T023 [US3] [Mac] `ios/Ingredients/IngredientsView.swift`: the row becomes the tile in [design.md](./contracts/design.md#ingredient-tile). The whole tile stays the one button, with the same label and action (PAN-007, PAN-008). A wrapped name grows its row
- [X] T024 [US3] [PC] The same for `IngredientRow` in `android/ingredients/IngredientsUi.kt`. Fill the search field with `neutral.field`, in the design's pill shape. `Owned only` becomes the first chip, before the categories, with a test of the order (FR-029)
- [X] T025 [P] [US3] [any] `specs/areas/pantry.md`: add the tile's category color and icon, and how owned and not owned differ (FR-014)
- [x] T026 [US3] [Mac] Retake the iOS ingredient images, the iPhone Duo ones included
- [X] T027 [US3] [PC] Retake the Android ingredient images

### Pull request 2: the columns

- [X] T028 [US3] [any] `specs/contracts/fixtures/fold-cases.json`: spacing 8 and the new expected columns. Add cases with no fold (295, 296, 400, 600, 735, 736, 900, 1200, 1333), each at a normal and an accessibility text size, and sides beside a fold of 239, 240, 295 and 296. The widths of today's cases don't change, so the message placement tests still pass (FR-015, FR-016)
- [x] T029 [P] [US3] [Mac] `ios-test/IngredientGridPlanTests.swift` runs every case. The old 280 assertion goes
- [X] T030 [P] [US3] [PC] `android-test/ingredients/FoldSplitTest.kt` and `IngredientGridColumnsTest.kt` run every case
- [x] T031 [US3] [Mac] `ios/Ingredients/IngredientGridPlan.swift`: one function for the count, with or without a fold, taking the text size. `IngredientsView.swift` uses it in place of the adaptive grid. On a partly open iPhone Duo, check that the title, search and filters stay clear of the hinge, as in `states/ios-foldable-ingredients-folded.html` (SHL-025)
- [X] T032 [US3] [PC] The same in `android/ingredients/IngredientsUi.kt`, where a font scale of 1.5 or more counts as an accessibility size. Beside a fold that splits columns, the search goes on one side and the filters on the other, as in `states/android-foldable-ingredients-folded.html` (SHL-025)
- [X] T033 [P] [US3] [any] `specs/areas/pantry.md`: PAN-037 to PAN-040, PAN-042 and PAN-065. `specs/areas/app-shell.md`: SHL-027 keeps 280 for the recipe screen only
- [X] T034 [US3] [Mac] Retake the iOS ingredient images. Count 10 whole tiles on the phone (SC-002), and check a greyscale copy of the marked list (SC-007)
- [X] T035 [US3] [PC] The same for Android

### Pull request 3: the search clear button (#222)

- [X] T088 [US3] [PC] `android-test/ui/IngredientSearchClearTest.kt`: the control shows only with text, spaces included; it empties the search term and keeps the categories and `Owned only`; the field keeps focus; its label and touch target (FR-030)
- [X] T089 [US3] [PC] The clear button in `android/ingredients/IngredientsUi.kt`, at least 48 by 48, labelled `Clear text`
- [X] T090 [US3] [any] `specs/areas/pantry.md`: PAN-070 and the Android string in its Copy section
- [X] T091 [US3] [PC] Retake the Android images that have text in the search field
- [X] T092 [US3] [Mac] Check that the iOS system search field's button follows PAN-070, with a test where one is possible

**Checkpoint**: phase 2 merges.

---

## Phase 3: Every drink's look (#209)

**Goal**: each drink has its glass, garnish and color on its card, and its recipe opens under a header in
that color.

**Independent test**: [quickstart, phase 3](./quickstart.md#phase-3-every-drinks-look).

**Design**: `sheets/drinks`, `garnishes` and `amounts`, `states/pantry-notice`, and the recipe screens and their
largest-text versions.

### Pull request 1: the look in the catalog

- [X] T036 [US1] [any] New `specs/data/iba/looks.json` from `design/starting-values/looks.json`. `scripts/convert-iba-catalog.py` writes `look` and version 6, and fails, naming the recipe, when a look is missing, breaks FR-003, has an unknown key or belongs to no recipe. Regenerate both catalogs (FR-004). Use the next number if #95 took 6
- [X] T037 [US1] [any] Move every version 5 fixture in `specs/contracts/fixtures/` to 6. Add `v5-document.json`, and `look-fields.json` with a full look, no garnish, no look, an unknown key and each fault in [data-model.md](./data-model.md). Add both to `specs/contracts/expectations.md`
- [x] T038 [P] [US1] [Mac] Tests for both fixtures in `ios-test/CatalogClientTests.swift`, and in `ShippedCatalogTests.swift` that all 90 recipes have a look (SC-001). Move the inline documents in `ios-test/` to version 6
- [X] T039 [P] [US1] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt` and `ShippedCatalogTest.kt`, and the inline documents in `android-test/`
- [x] T040 [US1] [Mac] New `ios/Catalog/Look.swift` with glass and garnish as enums, and the default look. `Recipe.swift` and `CatalogClient.swift` decode it and record its faults
- [X] T041 [US1] [PC] The same in new `android/catalog/Look.kt`, `Recipe.kt` and `CatalogRepository.kt`
- [X] T042 [P] [US1] [any] `specs/areas/catalog-format.md`: CAT-005, CAT-006, CAT-032, CAT-052 (`looks.json`) and CAT-053 (what the script fails on); new rules for the look, its lists, its faults, the default look and the build check, each fault rule naming `look-fields.json`

### Pull request 2: the shades

- [x] T043 [US1] [any] New `specs/contracts/fixtures/shade-cases.json`, worked out from [shades.md](./contracts/shades.md) by a script written for it, with the colors that contract lists. It also names the default look's color, which both apps' tests compare with their own: `#ABABB0`, as in `drawings.json`
- [x] T044 [P] [US1] [Mac] New `ios-test/ShadesTests.swift`: every fixture color to within 1 per channel. Extend `ContrastTests.swift` with every `drink` pair, for all shipped looks and the fixture's colors
- [x] T045 [P] [US1] [PC] The same in new `android-test/catalog/ShadesTest.kt` and `ContrastTest.kt`
- [x] T046 [US1] [Mac] New `ios/Catalog/Shades.swift`, worked out once per look and kept
- [x] T047 [US1] [PC] New `android/catalog/Shades.kt`, the same
- [x] T048 [P] [US1] [any] `specs/areas/catalog-format.md`: the shades rule and its fixture, moved from [shades.md](./contracts/shades.md)

### Pull request 3: the drawings

- [X] T049 [P] [US1] [Mac] New `ios/Drawing/DrinkDrawing.swift`: a shape and placement values for each of the 11 glasses, one shape for each garnish, and one function that puts any two together, as [look.md](./contracts/look.md#how-they-fit-together) says. The shapes come from `design/sheets/garnishes.html` and the values from `drawings.json`. No code names a pair. Hidden from assistive technology. New `ios-test/DrinkDrawingTests.swift`: for every pair, the garnish overlaps the glass or its ice, reaches the rim or above it, and stays inside the grid, except that a leaf tip may pass the top by up to 5 units and is drawn whole (A26). A preview shows all 143 pairs and all 90 drinks, light and dark (FR-006)
- [x] T050 [P] [US1] [PC] The same in new `android/drawing/DrinkDrawing.kt`, with the test in new `android-test/drawing/DrinkDrawingTest.kt`
- [ ] T051 [US1] [any] Compare both previews with `design/sheets/garnishes.html` and `drinks.html`, side by side, and put them in the pull request. Nothing uses the drawings yet, so no committed image changes

### Pull request 4: the recipe list

- [x] T052 [P] [US1] [Mac] In `ios-test/MatchAccessibilityTests.swift` and `FavoritesAccessibilityTests.swift`: a card reads what it reads today, the drawing is no stop, and at an accessibility text size the drawing is gone. Extend `ContrastTests.swift` with the `ingredient.suggestion` pair for all eight categories
- [X] T053 [P] [US1] [PC] The same in `android-test/ui/AccessibilityGateTest.kt` and `ContrastTest.kt`
- [x] T054 [US1] [Mac] `ios/Catalog/RecipeCardView.swift` and `FavoriteViews.swift`: the card, heart and selected outline in [design.md](./contracts/design.md#recipe-card), each ingredient on its own line, and the same size and color strength in every group (FR-007, FR-008)
- [X] T055 [US1] [PC] The same in `android/catalog/CatalogUi.kt` and `FavoriteButton.kt`
- [x] T056 [US1] [Mac] `ios/Catalog/CatalogListView.swift` and `CatalogStateViews.swift`: the buy suggestions, side by side or stacked, and the notices (FR-009, FR-025)
- [X] T057 [US1] [PC] The same in `android/catalog/CatalogUi.kt`. The favorites button takes the design's height and corners, off and on
- [x] T058 [P] [US1] [any] `specs/areas/recipes.md`: REC-011 no longer says rows; REC-018 gains the drawing; new rules for the card's color, that nothing but the group and near-miss text shows whether a drink can be made, the suggestions' category color, and what gives way at accessibility text sizes
- [X] T094 [US1] [PC] `android/catalog/CatalogUi.kt`: the recipe list's title `Recipes`, from `destination_recipes`, at the start of the bar that holds Favorites, as a heading, with a check (REC-079)
- [x] T093 [US1] [Mac] `ios/Catalog/CatalogSplitView.swift` and `CatalogListView.swift`: with two panes, the recipe list's column has the app's own page color and no system sidebar glass (REC-078). The bar buttons, the way back, the hinge handling and the selected trait don't change
- [x] T059 [US1] [Mac] Retake the iOS recipe images, the iPhone Duo ones included
- [X] T060 [US1] [PC] Retake the Android recipe images

### Pull request 5: the recipe screen

- [X] T061 [P] [US2] [Mac] In `ios-test/QuantityAccessibilityTests.swift` and `MatchAccessibilityTests.swift`: the reading order, labels and button sizes are what they are today (REC-031, REC-048), and no row has a mark while the owned set is unread
- [x] T062 [P] [US2] [PC] The same in `android-test/ui/RecipeDetailAccessibilityTest.kt`
- [X] T063 [US2] [Mac] `ios/Catalog/RecipeDetailView.swift`: the header with the match status pill, the ingredient rows and the step numbers in [design.md](./contracts/design.md#recipe-header). The back button and heart stay on screen (FR-010 to FR-012). At an accessibility text size the drawing goes. No part of the header crosses a hinge, and at rest no drawing sits under the back button or heart
- [x] T064 [US2] [PC] The same in `android/catalog/RecipeDetailUi.kt`
- [X] T065 [P] [US2] [Mac] `ios/Catalog/RecipeDetailControls.swift`: the unit and quantity controls in the drink's color, at least 44 by 44 (FR-013)
- [x] T066 [P] [US2] [PC] `android/catalog/RecipeDetailUi.kt` and `QuantityControl.kt`, at least 48 by 48
- [X] T067 [US2] [Mac] On the iPhone Duo and iPad simulators, check that the glass bar's buttons stay readable over a pale and a dark header, in light and dark (research, *Still to check*)
- [x] T068 [P] [US2] [any] `specs/areas/recipes.md`: rules for the header, the rows' fill and marks, and the controls' color. `docs/reference-slice.md`: the look, shades and drawing as part of the slice
- [X] T069 [US2] [Mac] Retake the iOS recipe images, the iPhone Duo ones included
- [x] T095 [US1] [PC] `android/catalog/RecipeListItems.kt`: side by side, one or two buy suggestions keep a third of the width each (REC-076), with a test for one, two and three. iOS already does
- [x] T070 [US2] [PC] Retake the Android recipe images

**Checkpoint**: phase 3's five pull requests merge back to back.

---

## Phase 4: Loading and messages (#210)

**Goal**: placeholders hold the content's place while it loads, and each full-screen message has a drawing.

**Independent test**: [quickstart, phase 4](./quickstart.md#phase-4-loading-and-messages).

**Design**: the loading, message and `-loading` wide screens in `states/`.

### Pull request 1: messages

- [ ] T071 [P] [US4] [Mac] In `ios-test/StateAnnouncementTests.swift` and `IngredientsAccessibilityTests.swift`: each message reads and announces what it does today, its drawing is no stop, and `Clear filters` can be reached at the largest text size. The ingredient messages take the side of a hinge that `MessagePlacement` gives
- [ ] T072 [P] [US4] [PC] The same in `android-test/ui/AccessibilityGateTest.kt`, where `Clear filters` is on screen under the no-matches and empty-bar messages at normal and largest text sizes. It fails before T074 (#202). The ingredient messages take the side of a hinge that `MessagePlacement` gives
- [ ] T073 [US4] [Mac] New `ios/Drawing/MessageDrawing.swift` with the six drawings in [design.md](./contracts/design.md#message), used in `ios/Catalog/CatalogStateViews.swift`, `FavoriteViews.swift` and `ios/Ingredients/IngredientsStateViews.swift` (FR-019). The ingredient messages use `MessagePlacement`, as the recipe list's do (SHL-025)
- [ ] T074 [US4] [PC] The same in new `android/drawing/MessageDrawing.kt`, `android/catalog/CatalogStateUi.kt` and `android/ingredients/IngredientsStateUi.kt`, where the message and its button scroll together (FR-020) and use `MessagePlacement` too
- [ ] T075 [P] [US4] [any] `specs/areas/recipes.md` and `pantry.md`: the warning mark on errors, `Clear filters` always in reach, and ingredient messages clear of a hinge. `specs/areas/app-shell.md`: remove the SHL-025 difference
- [ ] T076 [US4] [Mac] Retake the iOS message images
- [ ] T077 [US4] [PC] Retake the Android message images

### Pull request 2: loading

- [ ] T078 [P] [US4] [Mac] In `ios-test/IngredientsAccessibilityTests.swift` and `StateAnnouncementTests.swift`: loading is one element with today's label, no placeholder is a stop, the search field shows, text typed in it narrows the list when it arrives, and a placeholder's frame is within a pixel of its tile's (FR-017, FR-018, SC-005)
- [ ] T079 [P] [US4] [PC] The same in `android-test/ui/AccessibilityGateTest.kt`, except that the search field and the filter chips show disabled
- [ ] T080 [US4] [Mac] Placeholders built from the real card and tile layouts in `ios/Catalog/CatalogStateViews.swift` and `ios/Ingredients/IngredientsStateViews.swift`. The search field stays as it is today
- [ ] T081 [US4] [PC] The same in `android/catalog/CatalogStateUi.kt`, `android/ingredients/IngredientsStateUi.kt` and `IngredientsUi.kt`, with the search field and chips disabled. `ScenarioScreenshotTest.kt` still tells loading from loaded by the label
- [ ] T082 [P] [US4] [any] `specs/areas/recipes.md` REC-001 and `specs/areas/pantry.md` PAN-013. `specs/contracts/expectations.md`: the loading text no longer describes a spinner
- [ ] T083 [US4] [Mac] Retake the iOS loading images
- [ ] T084 [US4] [PC] Retake the Android loading images
- [ ] T085 [Mac] The [quickstart](./quickstart.md#after-each-phase-on-both-platforms) on every iOS screen, at the largest text size, with VoiceOver and with less motion on (SC-003, SC-006, FR-027)
- [ ] T086 [PC] The same on Android with TalkBack
- [ ] T087 [any] Show Collin both apps with the text hidden, to tell which is which (SC-008). Check that every lasting rule in `contracts/` is in an area spec. This pull request closes #14 as well as its own sub-issue

---

## Dependencies

- Phases merge in order: 1, 2, 3, 4. Phase 3 uses phase 2's category colors and icons, and phase 4 uses phase
  3's drawings.
- Phase 3's pull requests 1 and 2 (T036 to T048) depend only on phase 1's contrast tests, so they can be built
  beside phase 2. They still merge with phase 3.
- Inside a pull request: shared files, then tests, then code, then the area spec, then images.
- [#205](https://github.com/collin-braeuning/HomeBar/pull/205) changes the catalog and its script. It should
  merge before T036, which would otherwise conflict with it.

## In parallel

The iOS and Android tasks of a pull request never share a file, so each pair can run at once on its own
machine: T001 with T002, T003 to T005 with T006 and T007, and so on through T085 with T086.

## Delivery

Phase 1 is worth merging by itself and touches every screen, so it goes first. Phase 3 is the one
that changes what the app feels like. Stop at any checkpoint and the app still looks finished.
