# Tasks: The Recipe List Beside a Recipe

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[data-model.md](./data-model.md), [quickstart.md](./quickstart.md)

**Tests**: required. Constitution Principle V: every new or changed transition is tested on both platforms.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run in parallel with its neighbours (different files, no unfinished dependency)
- **[US1]** compare drinks, **[US2]** fold or resize, **[US3]** hinge, **[US4]** favorites filter
- **[any]** edits only; **[Mac]** needs Xcode or a simulator; **[PC]** needs the Android SDK or emulator

Phases follow the stacked pull requests, because the stories share the same few files and neither platform
may reach `main` alone. If building shows the spec is wrong, stop and raise it; don't edit it quietly.

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is
`android/app/src/test/kotlin/com/homebar/…`.

---

## Phase 1: Setup (#142 and #174)

- [x] T001 [any] Open the spec pull request from `142-two-pane-spec` with `specs/019-two-pane-recipes/` and `.specify/feature.json`; point the "Not built yet" entries for two panes in `specs/areas/recipes.md`, `specs/areas/app-shell.md`, `specs/areas/matching.md` and `specs/areas/screenshots-and-ci.md` at 019 instead of PR #24, with iOS using `NavigationSplitView`
- [x] T002 [any] Update the scope of issues #7, #143, #144 and #145 to match plan.md "Delivery" (PR #24 is already closed)
- [x] T003 [any] Wait for the constitution amendment (PR #175) to merge. Blocks every iOS task in Phase 4 only

---

## Phase 2: Foundation (#143, both platforms, stacked on #142)

**Goal**: the state rules and the message placement, before any panes exist. Nothing changes on screen
except that recipe messages avoid an active hinge.

### Tests first

- [x] T004 [P] [US4] [any] New `ios/HomeBarTests/CatalogPaneTests.swift`: pane count changes keep the selection and quantity, even when the filter hides the recipe; the filter turned on, and an unfavorite with the filter on, clear the selection with two panes and keep it with one; turning the filter off restores nothing
- [x] T005 [P] [US4] [any] The same cases in new `android-test/catalog/CatalogPanePresenterTest.kt`, except quantity: until #144 the quantity belongs to the separate recipe screen, so its cases come with T018
- [x] T006 [US1] [any] In `ios/HomeBarTests/CatalogPaneTests.swift` and `android-test/catalog/CatalogPanePresenterTest.kt`: a focus request appears only when a different recipe is selected with two panes; never for one pane, a reselect, a pane change, or a start recipe; it clears when taken and when the selection changes (depends on T004, T005)
- [x] T007 [P] [US3] [any] New `ios/HomeBarTests/MessagePlacementTests.swift` and `android-test/catalog/MessagePlacementTest.kt`: every case in `specs/contracts/fixtures/fold-cases.json` gives the wider side (leading when equal) from `leftWidth` and `rightWidth`, and the full width when there is no split

### Implementation

- [x] T008 [US1] [any] `ios/Catalog/CatalogFeature.swift`: add `showsTwoPanes`, `focusRequest`, and the actions that report the pane count and that focus was taken; set and clear the request in `.select`, `.deselect` and `apply(_:)`
- [x] T009 [US4] [any] `ios/Catalog/CatalogFeature+Preferences.swift`: clear the selection and reset the quantity when a filter or favorite change stops listing the selected recipe and two panes show (depends on T008)
- [x] T010 [US1] [any] `android/catalog/CatalogScreen.kt` and `android/catalog/CatalogPresenter.kt`: the same state, events and rules, with the pane count false until the UI reports it
- [x] T011 [P] [US3] [any] New `ios/Catalog/MessagePlacement.swift` and `android/catalog/MessagePlacement.kt`: a pure function from content width and fold to an offset and width
- [x] T012 [US3] [any] `ios/Catalog/CatalogStateViews.swift` and the loading view in `ios/Catalog/CatalogListView.swift`: place the recipe messages with T011, reading both reserved-region kinds as `ios/Catalog/RecipeDetailView.swift` does (depends on T011)
- [x] T013 [US3] [any] `android/catalog/CatalogStateUi.kt`: place the recipe messages with T011 and `rememberFoldBounds()`, converting window coordinates to the content's own (depends on T011)
- [x] T014 [any] `scripts/verify-expectations.py`: name the two message placement suites in the `fold-cases.json` note. `specs/areas/recipes.md`: add the message placement rule. `specs/areas/app-shell.md`: narrow the SHL-025 difference by the recipe messages; list the new suites beside `fold-cases.json`
- [x] T015 [Mac] Run `make ios-test`; view the loading, empty and error states on a partly open iPhone Duo
- [x] T016 [P] [PC] Run `gradlew.bat test`; view the same states on a half-open foldable emulator

**Checkpoint**: both suites pass, and no committed screenshot changes.

---

## Phase 3: Android panes (#144, stacked on #143)

**Goal**: US1 to US4 on Android, and the recipe-unavailable state gone (#8).

**Independent test**: quickstart steps 1, 2 and 4 to 8 on Android.

### Tests first

- [x] T017 [US1] [any] Move the cases in `android-test/catalog/RecipeDetailPresenterTest.kt` that still apply (unit, favorite, quantity, source, ownership, status) into new `android-test/catalog/OpenRecipePresenterTest.kt`, driven through `CatalogPresenter`; drop the loading, unavailable and back-pop cases
- [x] T018 [US1] [any] `android-test/catalog/CatalogPresenterTest.kt`: selecting sets the open recipe and navigates nowhere; a different recipe resets the quantity to 1; a reselect changes nothing; an unknown id, a skipped recipe and an unreadable catalog leave nothing selected (FR-019); the start recipe opens with its start quantity
- [x] T019 [US2] [any] `android-test/catalog/CatalogPanePresenterTest.kt`: a restored selection returns at a quantity of 1, and a restored id that didn't load reads as none; neither makes a focus request. `android-test/TopLevelNavigationTest.kt`: going to Ingredients and back keeps the recipe and its quantity, with no focus request
- [x] T020 [US1] [any] New `android-test/ui/CatalogPanesTest.kt` (Robolectric): at 1333 dp the prompt, then the recipe, sits beside the list and the selected card says it is selected; at 411 dp there is one pane, no prompt and no selected card; loading, empty and error show alone; back clears the selection only with one pane; with two, the list comes before the recipe in reading order; a newly selected recipe starts at its top; a recipe pane under 600 dp in a wider window uses one column; and a recipe closed by unfavoriting while it holds focus hands focus to the prompt

### Implementation

- [x] T021 [any] `android/gradle/libs.versions.toml` and `android/app/build.gradle.kts`: add `androidx.compose.material3.adaptive:adaptive` and `adaptive-layout`, with versions from the Compose BOM
- [x] T022 [US1] [any] `android/catalog/CatalogScreen.kt`: `Loaded` gains the open recipe (recipe, group, quantity and its limits), and the events the recipe screen had
- [x] T023 [US1] [any] `android/catalog/CatalogPresenter.kt`: own the open recipe; saved selection, retained quantity; the recipe's heart goes through the same `FavoriteTapped` rule as a card's, so unfavoriting it there closes it under the filter (FR-011); remove the navigator; take the link opener (depends on T022)
- [x] T024 [US1] [any] Delete `android/catalog/RecipeDetailPresenter.kt`, `android/catalog/RecipeDetailScreen.kt` and `android-test/catalog/RecipeDetailPresenterTest.kt`; remove their registrations in `android/HomeBarGraph.kt` (depends on T017, T023)
- [x] T025 [US1] [any] `android/catalog/RecipeDetailUi.kt`: draw from the catalog's state; show the back arrow only with one pane; take the focus request on the recipe's name; start each recipe at its top (depends on T022)
- [x] T026 [US1] [any] `android/catalog/CatalogUi.kt`: `ListDetailPaneScaffold` with the value computed from the selection and the medium-width directive; report the pane count; handle back only with one pane showing a recipe (depends on T021, T023, T025)
- [x] T027 [US3] [any] `android/catalog/CatalogUi.kt`: change the directive as research R3 lists: our fold as the excluded bounds, no spacer at a fold, no automatic focus (depends on T026)
- [x] T028 [US1] [any] `android/catalog/CatalogStateUi.kt` and `android/app/src/main/res/values/strings.xml`: the prompt, using the spec's three strings, merged for TalkBack and not a live region. It takes focus only when it replaces a recipe that held it (FR-021)
- [x] T029 [US1] [any] `android/catalog/CatalogUi.kt`: mark the selected card, visibly without relying on colour and as a state for TalkBack, only with two panes
- [x] T030 [any] Retire the state (#8): remove `RecipeUnavailable` from `android/catalog/CatalogStateUi.kt`, the `recipe_unavailable_*` strings, and its cases in `android-test/ui/AccessibilityGateTest.kt`; update `android-test/ui/RecipeDetailAccessibilityTest.kt`, `android-test/scenario/ScenarioLoaderTest.kt` and `android-test/TopLevelNavigationTest.kt` for the new state
- [x] T031 [any] Specs for #8: in `specs/areas/recipes.md` remove the "Known parity defect" copy section and its marker, move REC-059 to Removed, and drop its Differences row and fixture mentions; update SHL-012, SHL-017 and SHL-034 in `specs/areas/app-shell.md`, and `specs/contracts/expectations.md`. `make verify-copy` lists nothing as not yet met
- [x] T032 [PC] Run `gradlew.bat test`, then quickstart steps 1, 2 and 4 to 8, and research T-2 and T-3 on the emulator. If a pane crosses the fold, use the scaffold's pane expansion

**Checkpoint**: Android is complete. Don't merge to `main` before Phase 4 has merged into this branch.

---

## Phase 4: iOS panes and finish (#145, stacked on #144; needs T003)

**Goal**: US1 to US4 on iOS.

**Independent test**: quickstart steps 1, 3 and 5 to 7 on iOS.

### Tests first

- [x] T033 [US1] [any] `ios/HomeBarTests/CatalogSelectionTests.swift`: an unknown id and an unreadable catalog leave nothing selected (the skipped case exists). `ios/HomeBarTests/RootFeatureTests.swift`: going to Ingredients and back keeps the recipe and its quantity, with no focus request
- [x] T034 [US1] [any] New `ios/HomeBarTests/CatalogSplitViewTests.swift`: the compact column is the recipe when one is selected and the list otherwise; the system moving to the list deselects; the prompt's label is the spec's announcement; the selected card has the selected trait only with two panes

### Implementation

- [x] T035 [US1] [any] `ios/Ingredients/Copy.swift` and `ios/Catalog/CatalogStateViews.swift`: the prompt's strings, and its view on `CenteredMessage` as one element
- [x] T036 [US1] [any] New `ios/Catalog/CatalogSplitView.swift`: `NavigationSplitView` as in research R7, showing loading, empty and error in its place; report the pane count from the horizontal size class; move `CatalogDetailView` here; when the prompt replaces a recipe that held VoiceOver's focus, move focus to the prompt (FR-021) (depends on T035)
- [x] T037 [US1] [any] `ios/Catalog/CatalogListView.swift`: remove the `NavigationStack` and the pushed destination; mark the selected card as in T029
- [x] T038 [US1] [any] `ios/Catalog/RecipeDetailView.swift`: move VoiceOver to the name on a focus request and report it; start each recipe at its top
- [x] T039 [US1] [any] `ios/App/RootView.swift`: host `CatalogSplitView` in the Recipes tab (depends on T036, T037)
- [x] T040 [Mac] Run `make ios-project` and `make ios-test`, then quickstart steps 1, 3 and 5 to 7, including the back button on a closed Duo

### Finish, both platforms

- [x] T041 [any] FR-017 check (research T-4), using T032 and T040. Record the answer in `specs/019-two-pane-recipes/decisions.md`. If no hinge can cross a recipe on either platform, remove the fold branch and what exists only for it from `ios/Catalog/RecipeDetailLayout.swift`, `ios/Catalog/RecipeDetailView.swift`, `android/catalog/RecipeDetailLayout.kt`, `android/catalog/RecipeDetailUi.kt`, `specs/contracts/fixtures/detail-layout-cases.json` and both layout suites; otherwise keep it on both
- [x] T042 [Mac] Retake the expanded recipe images with `make ios-screenshots`, and the six recipe captures with `make ios-screenshots-duo`. Compact recipe images must not change
- [x] T043 [P] [PC] Retake the Android expanded recipe images. Compact recipe images must not change
- [x] T044 [any] `docs/screenshots/README.md`: replace "why they look wrong" and the hinge notes; `README.md`: any text about the recipe layout; `docs/reference-slice.md`: the list-and-detail pattern
- [x] T045 [any] `specs/areas/recipes.md`: the new rules and prompt copy; REC-026, REC-027, REC-028, REC-030, REC-040, REC-045, REC-051, and REC-054 by T041; History; remove the "Not built yet" entry. `specs/areas/app-shell.md`: SHL-006, SHL-010, the recipe-list half of the SHL-025 difference, History. `specs/areas/screenshots-and-ci.md`: its "Not built yet" entry
- [x] T046 [any] Code comments that cite changed or removed rules, found by searching for REC-026, REC-054 and REC-059 in `ios/`, `android/` and `scripts/`
- [ ] T047 [any] Set `specs/019-two-pane-recipes/spec.md` to Built, tick this list, and check every contract gate and `make lint` on the pull request
- [ ] T048 [Mac] [PC] Collin: VoiceOver and TalkBack by hand (quickstart step 6)

---

## Dependencies

- Phase 2 needs nothing from the amendment. Phase 3 needs Phase 2. Phase 4 needs Phase 3 and T003.
- The iOS tasks T033 to T039 touch no Android files, so with T003 done they can start alongside Phase 3.
- US1 comes first on each platform. US2 follows from the state rules plus the container. US3 needs the
  container for the panes, but its messages are done in Phase 2. US4's rules are done in Phase 2.
- #145 merges into #144's branch, then #144 merges to `main` and closes #144, #145, #7 and #8 (plan.md,
  Delivery).

## Parallel examples

- **Phase 2**: T004, T005 and T007 together, then T006, then T008 with T010 and T011.
- **Phase 3**: T021 with T022, then T028 beside T023.
- **Phase 4**: T033 with T034 and T035; later T042 with T043.

## Strategy

The smallest useful result is US1 on both platforms, but it can't merge without US3: content under the
hinge breaks a standing rule. So the feature ships as one pair of pull requests, after two that change
nothing important on screen. Sonnet subagents write Phases 2 to 4; each pull request is reviewed before the
next begins.

## Phase 5: Convergence

- [ ] T049 [US2] [PC] `android-test/catalog/CatalogPanePresenterTest.kt`: a pane count change in both directions keeps the open recipe's quantity as well as the selection, listed or hidden by the filter, as `CatalogPaneTests.swift` checks on iOS, per SC-002 and Constitution V (partial)
- [ ] T050 [any] `android/catalog/ScreenReaderFocus.kt` and `android/catalog/RecipeDetailUi.kt`: cite REC-073 instead of FR-021 in the three comments, per plan: area specs and T046 (partial)
