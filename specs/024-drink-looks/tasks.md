# Tasks: Ice and Several Garnishes in a Drink's Drawing

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: Required. The shared fixtures and both platforms' tests are how the spec is checked, so they are written
first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors (different files, no unfinished dependency)
- **[US1]** ice, **[US2]** garnishes, **[US3]** Android's heart and header
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`,
`fixtures/…` is `specs/contracts/fixtures/…`. "The drawings file" is `specs/data/drawings.json`, which 025 adds;
run `make drawings` after each change to it.

**True of every pull request**, so not repeated as tasks: it opens as a draft; changed area rules end with
`*(changed in 024)*` and the area gains a History row; code cites rule ids; a new iOS file means running
`make ios-project`; the affected tests, `make verify-*` and lint pass; and its part of
[quickstart.md](./quickstart.md) is done before it is marked ready. If building shows the spec is wrong, stop and
raise it.

## Phase 1: Setup

- [x] T001 [any] Once 025 is built, check that its file is as [contracts/drawings.md](./contracts/drawings.md) expects. Check whether #95 has taken format 7, and renumber if so

## Phase 2: Foundational

None. Each story's first pull request holds what it needs.

## Phase 3: User Story 1 - The ice in the drawing is the ice in the drink (P1)

**Pull request 1**, closes #269. Catalog format 7.

**Goal**: any glass can have any ice, and 14 drinks change to match their steps.

**Independent test**: compare each drink in [The ice](./spec.md#the-ice) with its steps.

### Tests first

- [x] T002 [US1] [any] Move every catalog fixture in `fixtures/` to version 7 and add `fixtures/v6-document.json`. In `fixtures/look-fields.json` add a good look for each kind of ice and one that doesn't say, and the `look.ice` faults, and change the `Unknown Key` recipe's key from `ice` to another word. Describe them in `specs/contracts/expectations.md`
- [x] T003 [P] [US1] [Mac] Read those cases, and refuse version 6, in `ios-test/CatalogClientLookTests.swift` and `ios-test/CatalogClientTests.swift`. In `ios-test/CatalogFeatureTests.swift`, `v6-document.json` reaches the error state, which `make verify-expectations` needs
- [x] T004 [P] [US1] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt` and `android-test/catalog/CatalogPresenterTest.kt`
- [x] T005 [P] [US1] [Mac] In `ios-test/DrinkDrawingTests.swift`: all 44 pairs of glass and ice stay in the grid, `none` draws no ice, the other three draw some, the flute has its bubbles in all four, and a glass's own ice is what it draws today. In `ios-test/ShippedCatalogTests.swift`: the spec's 14 drinks have their ice and every other drink has its glass's own
- [x] T006 [P] [US1] [PC] The same in `android-test/drawing/DrinkDrawingTest.kt` and `android-test/catalog/ShippedCatalogTest.kt`

### Implementation

- [x] T007 [US1] [any] Take the ice out of the glasses in the drawings file. Add the cube and the mound, each glass's places for `cubes`, `large` and `crushed`, and whether it can be seen through (R3). Rocks, highball, mug and julep keep today's values. Extend `make verify-drawings` to every glass and kind, and in `scripts/build-drawings.py` write the ice and move `drawingsVersion` to 2
- [x] T008 [US1] [any] Version 7 and the list of ices in `scripts/convert-iba-catalog.py` and the version in `scripts/verify-references.py`. Give the 14 drinks their `ice` in `specs/data/iba/looks.json`, and generate `ios/HomeBar/Resources/catalog.json` and `android/app/src/main/assets/catalog.json`
- [x] T009 [P] [US1] [Mac] Add `Ice` and a glass's own ice, and read `ice`, in `ios/Catalog/Look.swift`; accept version 7 in `ios/Catalog/CatalogClient.swift`; read the ice and accept `drawingsVersion` 2 in `ios/Drawing/Drawings.swift`; draw it by the order in [drawings.md](./contracts/drawings.md) in `ios/Drawing/DrinkDrawing.swift`, with a preview of every glass and ice
- [x] T010 [P] [US1] [PC] The same in `android/catalog/Look.kt`, `android/catalog/CatalogRepository.kt`, `android/drawing/Drawings.kt` and `android/drawing/DrinkDrawing.kt`

### Records

- [x] T011 [P] [US1] [any] `specs/areas/catalog-format.md`: add CAT-069; change CAT-005, CAT-006, CAT-052, CAT-061, CAT-063 to CAT-065 and the skip-reporting table. `specs/areas/drawings.md`: change DRW-002, DRW-005 and DRW-010. `specs/areas/recipes.md`: ice in REC-018. Point from `specs/021-visual-design/contracts/look.md` to the area spec
- [x] T012 [P] [US1] [Mac] Retake the iOS images, the iPhone Duo ones that show a changed drink included, and keep the ones that changed, in `docs/screenshots/`
- [x] T013 [P] [US1] [PC] The same for Android's images in `docs/screenshots/`

**Checkpoint**: Irish Coffee has no ice. This can ship by itself.

## Phase 4: User Story 2 - A drink shows all its garnishes (P2)

**Goal**: a drink shows every garnish that can be drawn, each where it belongs.

**Independent test**: compare each drink in [The garnishes](./spec.md#the-garnishes) with its row.

### Pull request 2: a list of garnishes, closes #270. Catalog format 8

Nothing a person sees changes.

- [X] T014 [US2] [any] Move every catalog fixture to version 8 and add `fixtures/v7-document.json`. In `fixtures/look-fields.json` add an empty list, three garnishes, every shape and every fault in [look.md](./contracts/look.md#faults). Describe them in `specs/contracts/expectations.md`
- [X] T015 [US2] [any] Add `fixtures/garnish-cases.json` with each piece's place, as [drawings.md](./contracts/drawings.md#the-shared-cases) says, add it to `specs/contracts/expectations.md`, and add it to `EXCLUSIONS` in `scripts/verify-expectations.py` with its reason, as `shade-cases.json` is: it isn't a catalog document, and `DrinkDrawingTests.swift` and `DrinkDrawingTest.kt` assert it in full
- [X] T016 [P] [US2] [Mac] Read the new looks in `ios-test/CatalogClientLookTests.swift`, and refuse version 7 in `ios-test/CatalogClientTests.swift`. In `ios-test/CatalogFeatureTests.swift`, `v7-document.json` reaches the error state. In `ios-test/DrinkDrawingTests.swift` match every case in `garnish-cases.json`, and move the test of every glass and garnish to the new shapes and fruits. Move the inline versions in `ios-test/CatalogClientTests.swift`, `ios-test/CatalogLineDecoderTests.swift` and `ios-test/DrawingsTests.swift`
- [X] T017 [P] [US2] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt`, `android-test/catalog/CatalogPresenterTest.kt` and `android-test/drawing/DrinkDrawingTest.kt`. The inline versions are in `CatalogRepositoryTest.kt`, `android-test/catalog/OpenRecipePresenterTest.kt`, `android-test/ingredients/IngredientsPresenterTest.kt`, `android-test/TopLevelNavigationTest.kt` and `android-test/drawing/DrawingsTest.kt`
- [X] T018 [US2] [any] In the drawings file: one `peel` and one `slice` colored by fruit, the four fruits with a peel, rind and flesh color (R8), the passion fruit half, the right, middle and left places, and the three slice points. The first point and all of today's places stay as they are, and `orange-cherry` goes. In `scripts/build-drawings.py` make the slice, peel and passion fruit half by these, and move `drawingsVersion` to 3
- [X] T019 [US2] [any] Version 8 and the look's new shape and faults in `scripts/convert-iba-catalog.py`, and the version in `scripts/verify-references.py`. Rewrite `specs/data/iba/looks.json` by [the table](./data-model.md#from-the-old-values), and generate both `catalog.json` copies
- [X] T020 [P] [US2] [Mac] `Garnish` becomes a shape with a fruit where it has one, and a look holds a list, in `ios/Catalog/Look.swift`; accept version 8 in `ios/Catalog/CatalogClient.swift`; read the fruits and places and accept `drawingsVersion` 3 in `ios/Drawing/Drawings.swift`; give each garnish its place by the rule in `ios/Drawing/Garnishes.swift` and `ios/Drawing/DrinkDrawing.swift`, with no code for a pair; move the looks in `ios/Drawing/MessageDrawing.swift` and the previews
- [X] T021 [P] [US2] [PC] The same in `android/catalog/Look.kt`, `android/catalog/CatalogRepository.kt`, `android/drawing/Drawings.kt`, `android/drawing/Garnishes.kt`, `android/drawing/DrinkDrawing.kt`, `android/drawing/MessageDrawing.kt` and the preview in `android/catalog/RecipeCard.kt`
- [X] T022 [P] [US2] [any] `specs/areas/catalog-format.md`: add CAT-070; change CAT-005, CAT-006, CAT-020, CAT-022, CAT-045, CAT-052, CAT-057, CAT-061 to CAT-063, CAT-065 and the skip-reporting table. `specs/areas/drawings.md`: add DRW-012 and change DRW-002, DRW-004 to DRW-008 and DRW-010. `specs/areas/recipes.md`: every garnish in REC-018
- [X] T023 [P] [US2] [Mac] Render the iOS images and see that none changed from `docs/screenshots/`. Render all 105 drinks in light and dark before and after, and see that none changed (SC-004): the screenshots show only a few of them
- [X] T024 [P] [US2] [PC] The same for Android's images

**Checkpoint**: both apps read a list, and every image is the same.

### Pull request 3: garnishes and where they sit, closes #271

- [X] T025 [US2] [any] Add each piece's layer to `fixtures/garnish-cases.json`, and a case for every list a shipped drink will have
- [X] T026 [P] [US2] [Mac] In `ios-test/DrinkDrawingTests.swift`: the layers, and the four limits in [drawings.md](./contracts/drawings.md#limits-a-test-checks), with every accepted list on every glass and each of the four kinds of ice. Fruits don't change a position, so test shapes only, and keep the test under a minute. In `ios-test/ShippedCatalogTests.swift`: the 26 drinks' garnishes, and the Bloody Mary in a highball with no ice
- [X] T027 [P] [US2] [PC] The same in `android-test/drawing/DrinkDrawingTest.kt` and `android-test/catalog/ShippedCatalogTest.kt`
- [X] T028 [US2] [any] In the drawings file, from [the design](./design/drink-drawings.json): the quarter slice of pineapple in place of today's drawing, celery on each glass (R9), the three slice points (R6), the lower mint and cherry on the julep cup, the left cherry on every glass, the berries' color in dark (FR-026), and no list of what is behind a glass. In `scripts/build-drawings.py` make the celery and pineapple by these, drop `behind`, and move `drawingsVersion` to 4. Check that every glass's shapes, places and colors then match the design to within 0.01, since the design is rounded to 2 decimals
- [X] T029 [US2] [any] Give the 26 drinks their garnishes and the Bloody Mary its `highball` in `specs/data/iba/looks.json`, and generate both `catalog.json` copies
- [X] T030 [US2] [Mac] Draw in the order of [drawings.md](./contracts/drawings.md#order-from-back-to-front) in `ios/Drawing/DrinkDrawing.swift` and `ios/Drawing/Garnishes.swift`. Accept `drawingsVersion` 4, with no `behind`, in `ios/Drawing/Drawings.swift` and its tests in `ios-test/DrawingsTests.swift`. Let the canvas pass the right side by 12 units, and keep 8 pt more at the trailing side of the wide header in `ios/Catalog/RecipeHeaderView.swift` (R7)
- [X] T031 [P] [US2] [PC] The same order in `android/drawing/DrinkDrawing.kt` and `android/drawing/Garnishes.kt`, and the same version in `android/drawing/Drawings.kt` and `android-test/drawing/DrawingsTest.kt`. Check that nothing cuts the 12 units off in `android/catalog/RecipeCard.kt` and `android/catalog/RecipeHeader.kt`
- [X] T032 [P] [US2] [any] `specs/areas/drawings.md`: add DRW-011, which also says how far a drawing may pass the grid's top and right side (R7), and the layers to DRW-012; change DRW-002, DRW-005, DRW-007 and DRW-008. Point from `specs/021-visual-design/contracts/look.md` to the area spec
- [X] T033 [US2] [Mac] Render the sheet of every glass and garnish, the 105 drinks and the drinks with several garnishes, in light and dark, and show Collin before any screenshot is taken. Compare it with the design's sheets in `specs/024-drink-looks/design/`, and the 105 drinks with the same sheet from before: only the drinks the spec names have changed (SC-004). If Collin changes anything, change the drawings file and run T026 and T027 again
- [X] T034 [P] [US2] [Mac] Retake the iOS images, the iPhone Duo ones included, in `docs/screenshots/`, and record the Duo ones in `docs/screenshots/README.md` (SCI-041)
- [X] T035 [P] [US2] [PC] The same for Android's images in `docs/screenshots/`

**Checkpoint**: every drink shows its garnishes.

## Phase 5: User Story 3 - Android's heart and header match the rest of the app (P3)

**Pull request 4**, closes #272. Android only. It is #284, based on `236-drink-looks` and below 025 in the stack.

**Goal**: no box behind a favorite's heart, and a straight header on a phone.

**Independent test**: mark a favorite and open it on an Android phone, in light and dark.

- [x] T036 [P] [US3] [PC] Test that a card's heart keeps its 48 dp target, label and state for a favorite and not, and that the header's fill reaches the pane's edges with one pane, in `android-test/ui/RecipeDetailAccessibilityTest.kt`
- [x] T037 [US3] [PC] Use `FavoriteButton` with the drink's `text` and `strong` shades in `android/catalog/RecipeCard.kt`. Remove `CardHeart` from `android/catalog/FavoriteButton.kt`, and `Fill` and `Corner` from `HeartSize` in `android/theme/RecipeListTokens.kt`
- [x] T038 [US3] [PC] Make the one-pane header a rectangle in `android/catalog/RecipeHeader.kt`, and remove its corner from `HeaderOnePane` in `android/theme/RecipeDetailTokens.kt`. The panel beside the list keeps its corners
- [x] T039 [P] [US3] [any] `specs/areas/recipes.md`: add REC-088 and change REC-080. Point from `specs/021-visual-design/contracts/design.md` to them
- [x] T040 [US3] [PC] Retake the Android images that show a favorite on a card or a phone's recipe screen, in `docs/screenshots/`

## Phase 6: Polish

- [X] T041 [any] Run `/speckit-converge` after pull request 3. If it adds tasks, build them there. Check that `specs/024-drink-looks/spec.md` describes what was built

- [X] T042 [Mac] [PC] In pull requests 1, 2 and 3, install the build over the app from `main` with ingredients marked, a favorite and a unit chosen, and see all of them kept (FR-018). Record it in the pull request's description

## Dependencies

- T001 comes before pull request 1. Pull requests 1, 2 and 3 are a stack, in that order, on top of 025. Pull request 4 needs none of them and is below 025.
- In pull request 1: T002, then T003 to T006, then T007 and T008, then T009 and T010.
- In pull request 2: T014 and T015, then T016 and T017, then T018 and T019, then T020 and T021.
- In pull request 3: T025, then T026 and T027, then T028 and T029, then T030 and T031, then T033, then T034 and T035.
- In pull request 4: T036, then T037 and T038, then T040.
- T042 is done in each of pull requests 1, 2 and 3, before it is marked ready. T041 comes after T035, in pull request 3.

## In parallel

The iOS and Android halves of each step, since each runs on its own machine: T003 with T004, T005 with T006, T009 with
T010, T012 with T013, T016 with T017, T020 with T021, T023 with T024, T026 with T027, T030 with T031, T034 with T035.
The area specs (T011, T022, T032, T039) can be written beside the apps.

## Strategy

Pull request 1 is useful by itself: it fixes Irish Coffee. Pull request 2 is kept invisible on purpose, so that any
image that changes is a bug. Everything a person sees about garnishes is in pull request 3, which Collin looks at once.

## Phase 7: Convergence

- [X] T043 [any] In `specs/areas/screenshots-and-ci.md`, the `verify-expectations` row says three non-catalog fixtures are excluded, and `garnish-cases.json` makes four. Correct it, per plan: Area Specs This Changes (partial)
- [X] T044 [Mac] Work out a look's pieces once in `ios/Drawing/DrinkDrawing.swift`, not in the canvas's draw closure, as `android/drawing/DrinkDrawing.kt` does with `remember`, per plan: Performance Goals (partial)

## Phase 8: The cherry and mint sit in the drink

Decided by Collin on 2026-12-31, after T033 (FR-025).

- [X] T045 [US2] [any] Lower the cherry and mint on the rocks, highball, wine, goblet, mug and hurricane glasses in the drawings file, run `make drawings`, and record it in `spec.md`, DRW-011 and the design. Only the 10 shipped drinks with a cherry and the 7 with mint on those glasses change
- [X] T046 [US2] [PC] In `android-test/drawing/DrinkDrawingTest.kt`: on every glass that can be seen through, a cherry and mint in each place a shipped drink uses overlap the drink, except a cherry at the flute's left
- [ ] T047 [US2] [Mac] The same test in `ios-test/DrinkDrawingTests.swift`
- [X] T048 [US2] [PC] Retake the Android images that show a changed cherry or mint, in `docs/screenshots/`
- [ ] T049 [US2] [Mac] Retake the iOS ones, the iPhone Duo ones included, for cherry and mint, and record those in `docs/screenshots/README.md` (SCI-041)
