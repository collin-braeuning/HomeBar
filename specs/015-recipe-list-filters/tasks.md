# Tasks: Recipe List Filters — Spirit, Ingredients and Search

**Input**: Design documents from `/specs/015-recipe-list-filters/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/catalog-family.md,
contracts/recipe-filtering.md, contracts/copy.md, contracts/scenarios-v4.md

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable on both
platforms; the shared filter fixture must pass on both, in the default locale and in Turkish
(FR-020).

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 / US2 / US3, mapping to spec.md's user stories
- **Machine**: **[cloud]** code and document edits (both platforms' code can be written in the
  cloud), **[Mac]** needs Xcode or the iOS simulator, **[PC]** needs the Android SDK or emulator
  (run Gradle from `android/` with `gradlew.bat` there; `make` targets need bash)

**Parts** (plan.md, Delivery in parts): part 2 = T001–T011; part 3 = T012–T032 and T038–T044 (T045 only if #7 is on `main`);
part 4 = T033–T037 plus the `recipe-list-search` scenario and its screenshots. Each part is its own
branch from `main` (`62-part-2-spirit-families`, `62-part-3-spirit-ingredient-filters`,
`62-part-4-recipe-search`), its own PR with `Closes #<part issue>`, merged in order.

**Commit discipline**: a spec edit is a deliberate, separate commit, never a side effect of a task
(Principle I). If the spec turns out to be wrong while building, change it where the problem was
found and record the change in decisions.md. At merge the spec describes the behaviour as built
(gate 4).

**Lint**: every commit passes `make lint`; split a file or function that reaches SwiftLint's default
limits (`CatalogFeature.swift` is at 199 lines, `CatalogListView.swift` at 155, `CatalogUi.kt` at 391:
put new views in the new files named below, not in these).

---

## Phase 1: Setup (part 2)

- [ ] T001 [cloud] Branch `62-part-2-spirit-families` from `origin/main`. Set `.specify/feature.json`
  to `specs/015-recipe-list-filters` locally and restore it before committing.
- [ ] T002 [cloud] Read the catalog `schemaVersion` on `main` (`ios/HomeBar/Resources/catalog.json`)
  and whether #84 (PR #87) and #50 (PR #55) have merged or are mid-build. Call it N. If #50 is being
  built at the same time and neither has merged, agree one shared bump (catalog-family.md, Version)
  and record which in decisions.md.
- [ ] T003 [cloud] Run the cloud gates once before any edit and note they pass:
  `make verify-catalog verify-references verify-expectations verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios`.

---

## Phase 2: Foundational — spirit families in the catalog (part 2)

**Purpose**: the data every spirit choice comes from. Blocks US1. No visible change on its own.

- [ ] T004 [cloud] Fixtures (`contracts/catalog-family.md`, Fixtures): every catalog fixture in
  `specs/contracts/fixtures/` to `schemaVersion` N+1; add `v<N>-document.json` (refused) and
  `family-fields.json`; give one spirit in `valid-minimal.json` `"family": "Whiskey"`; add the rows
  to `specs/contracts/expectations.md`.
- [ ] T005 [cloud] Catalog: write N+1 into `contracts/catalog-family.md` (spec commit of its own).
  Add `"family"` to the 19 spirits in `ios/HomeBar/Resources/catalog.json` exactly as research R2's
  table says, set `schemaVersion` N+1, copy the file byte-for-byte to
  `android/app/src/main/assets/catalog.json`, run `make verify-catalog`. A short throwaway script is
  fine; don't commit it (the change is 19 keys and one number).
- [ ] T006 [cloud] `scripts/verify-references.py`: accept `schemaVersion` N+1 and fail, naming id
  and name, when a shipped `spirit` has no non-blank string `family`. Run it.
- [ ] T007 [P] [cloud] iOS decoder: `ios/HomeBar/Sources/Ingredients/Ingredient.swift` gains
  `let family: String?`; `ios/HomeBar/Sources/Catalog/CatalogClient.swift` accepts N+1 only (refuse
  N and earlier with the existing error) and reads `family` as a JSON string, trimmed, non-blank,
  else `nil`, never a failure. Fix every `Ingredient(` call site (previews,
  `App/Scenario/ScenarioLoader.swift`, test builders).
- [ ] T008 [P] [cloud] Android decoder: `android/app/src/main/kotlin/com/homebar/ingredients/Ingredient.kt`
  gains `val family: String? = null`; `catalog/CatalogRepository.kt` the same version and family
  rules (`(element["family"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.ifBlank { null }`).
- [ ] T009 [P] [cloud] iOS tests: `ios/HomeBarTests/CatalogClientTests.swift` (the two new fixtures,
  each `family` case, version refusal) and `CatalogFeatureTests.swift` (state-layer test per new
  `expectations.md` row, which `verify-expectations` requires).
- [ ] T010 [P] [cloud] Android tests: `android/app/src/test/kotlin/com/homebar/catalog/CatalogRepositoryTest.kt`
  and `CatalogPresenterTest.kt`, the same list.
- [ ] T011 [Mac] `make ios-test`. [PC] `gradlew.bat :app:testDebugUnitTest`. Open part 2's PR
  (`Closes #<62 part 2 issue>`); merge before starting part 3.

**Checkpoint**: both platforms decode families; nothing visible changed.

---

## Phase 3: Foundational — the pure filter and its fixture (part 3)

**Purpose**: one predicate per platform, proven equal. Blocks every story.

- [ ] T012 [cloud] Branch `62-part-3-spirit-ingredient-filters` from `main`. Copy: add
  `specs/015-recipe-list-filters/contracts/copy.md` to `COPY_FILES` in `scripts/verify-copy.py`; add
  its strings to a new `ios/HomeBar/Sources/Catalog/RecipeFilterCopy.swift` (`extension Copy { enum
  RecipeFilter { ... } }`, templates as functions) and to
  `android/app/src/main/res/values/strings.xml` (`recipe_filter_*`, `%1$d` / `%2$d` for templates).
  Mark the search placeholder row `<!-- verify-copy: not-yet-met -->` if part 4 is a separate PR,
  and remove the marker there. Run `make verify-copy`.
- [ ] T013 [cloud] Write `specs/contracts/fixtures/recipe-filter-cases.json` exactly as
  `contracts/recipe-filtering.md`, Fixture, says (catalog at the format version on `main`, with
  `filterContractVersion: 1`, `favorites`, `expectedSpiritChoices`, `expectedIngredientSections`,
  `ingredientChoiceQueries`, `cases` with optional `favoritesOverride`). Generate fresh UUIDs once
  and keep them. Add the file to `EXCLUSIONS` in `scripts/verify-expectations.py` with its reason.
- [ ] T014 [cloud] `scripts/verify-recipe-filter-coverage.py` (copy `verify-match-coverage.py`:
  duplicate ids, contract version match, every case id named in both suites); a
  `verify-recipe-filter-coverage` target in `Makefile`, added to `test`'s prerequisites; a step
  `make verify-recipe-filter-coverage` after `verify-match-coverage` in `.github/workflows/tests.yml`.
- [ ] T015 [P] [cloud] iOS: new `ios/HomeBar/Sources/Catalog/RecipeFilter.swift`:
  `RecipeFilterCriteria` (`query`, `families: Set<String>`, `ingredients: Set<UUID>`, `isActive(favoritesOnly:)`),
  `RecipeFilterIndex` (built from ingredients + recipes; per-recipe ingredient ids, family keys,
  search texts), `SpiritChoice`, `IngredientChoiceSection`, `RecipeFilter.passes(...)`,
  `spiritChoices`, `ingredientSections(query:)`, `RecipeListEmptiness` (`noFavorites`,
  `noMatches`). Use `normalizeIngredientName` only.
- [ ] T016 [P] [cloud] Android: new `android/app/src/main/kotlin/com/homebar/catalog/RecipeFilter.kt`,
  the same types and functions (`normalizeIngredientName` only).
- [ ] T017 [P] [cloud] iOS tests: new `ios/HomeBarTests/RecipeFilterTests.swift`, one `@Test` per case
  id (parameterised over the file, with the id in the name so the coverage gate finds it), plus the
  expected spirit choices, sections and choice queries. Runs in the Turkish pass via
  `make ios-test-turkish`.
- [ ] T018 [P] [cloud] Android tests: new `android/app/src/test/kotlin/com/homebar/catalog/RecipeFilterTest.kt`,
  the same, plus one pass with `Locale.setDefault(Locale.forLanguageTag("tr-TR"))` restored after,
  as `IngredientFilterTest.kt` does.

**Checkpoint**: `make verify-recipe-filter-coverage` passes; both suites green on their machines
(T025).

---

## Phase 4: User Story 1 — drinks by spirit (P1) 🎯 MVP

**Goal**: the Spirit control, the narrowing line with Clear filters, and "No matches".

**Independent Test**: spec US1.

- [ ] T019 [P] [US1] [cloud] iOS state, `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`: `State`
  gains `recipeFilter = RecipeFilterCriteria()`, `ingredientPicker: IngredientPickerState? = nil`
  (US2 uses it) and `filterIndex: RecipeFilterIndex?` set in `apply(_:)` on success and cleared on
  failure; actions `familyToggled(String)` (ignored unless a current spirit choice) and
  `filtersCleared`. `CatalogFeature+Filter.swift`: `isListed` asks `RecipeFilter.passes`, so
  `visibleGroups(of:)` and `listedRecipes` narrow by every criterion; add `spiritChoices`,
  `listedCount`, `totalCount`, `isFiltering`, `emptiness`, and redefine `showsEmptyFavorites` as
  `emptiness == .noFavorites`. Make `isListed(_:)` internal for #7 (research R6). No action clears
  `selectedRecipeID`.
- [ ] T020 [P] [US1] [cloud] Android state: `catalog/CatalogPresenter.kt` holds
  `RecipeFilterCriteria` in `rememberRetained` beside `favoritesOnly`, builds the index with
  `remember(r)`, narrows `recipes` and `match` with the predicate (generalise `MatchOutcome.only` to
  take it); `catalog/CatalogScreen.kt` `Loaded` gains `spiritChoices`, `chosenFamilies`,
  `listedCount`, `totalCount`, `isFiltering`, `emptiness`, and events `FamilyToggled(key)`,
  `FiltersCleared`; `showsEmptyFavorites` becomes `emptiness == NO_FAVORITES`.
- [ ] T021 [P] [US1] [cloud] iOS views: new `ios/HomeBar/Sources/Catalog/RecipeFilterViews.swift`
  with `SpiritMenu` (a toolbar `Menu` labelled `Spirit`, one `Toggle` per choice,
  `.accessibilityValue` `None selected` / `<n> selected`), `NarrowingLine` (text + `Clear filters`,
  44 pt target, as `IngredientsView.narrowingBanner`) and `NoMatchesView` (heading, body, Clear
  filters, announcement on appear). In `CatalogListView.swift`: the menu after
  `FavoritesFilterToggle` in the toolbar; the line at the top of the loaded content, under the
  pantry notice; `NoMatchesView` where `EmptyFavoritesView` is, by `emptiness`; post the narrowing
  announcement from `body` on change, as `IngredientsView` does.
- [ ] T022 [P] [US1] [cloud] Android views: new `catalog/RecipeFilterHeader.kt` replacing
  `FavoritesBar` in `CatalogUi.kt`: a header capped at 40% of the height that scrolls within it
  (copy `IngredientsUi.kt`'s `heightIn(max = maxHeight * 0.4f)`), with a row holding the `Favorites`
  chip (moved, same strings and `stateDescription`), a `Spirit` label and a horizontally scrolling
  row of family `FilterChip`s, and the narrowing line (`liveRegion = Polite`) with a `Clear filters`
  `TextButton` while `isFiltering`. `CatalogStateUi.kt`: `CatalogNoMatches` beside
  `CatalogNoFavorites` (heading, body, Clear filters, `liveRegion`). `CatalogUi.kt`: show it by
  `emptiness`; widen the keep-at-top `remember` key from `state.favoritesOnly` to the whole criteria
  value.
- [ ] T023 [P] [US1] [cloud] iOS tests: new `ios/HomeBarTests/CatalogFilterTests.swift` — a family
  narrows each group in 004's order and hides empty groups; before the pantry is read it narrows the
  ungrouped list; two families list either; family + favorites; `familyToggled` with an unknown key
  does nothing; `filtersCleared` turns everything off, favorites included; count and total;
  `emptiness` precedence (no favorites at all beats no matches; favorites exist → no matches);
  next bottles and `match` unchanged by any criterion; criteria survive `select`/`deselect`; no
  criteria change clears `selectedRecipeID`; criteria start empty in a fresh `State`. New
  `RecipeFilterAccessibilityTests.swift`: menu value strings, narrowing text, No matches
  announcement text. `CatalogFavoritesTests.swift` still passes unchanged.
- [ ] T024 [P] [US1] [cloud] Android tests: `CatalogPresenterTest.kt` (the same list, plus criteria
  kept across a retained-state round trip and reset in a new presenter),
  `ui/AccessibilityGateTest.kt` (chip states, Spirit row, narrowing live region, No matches),
  `ui/CatalogListPositionTest.kt` (a list at the top stays there when a family is chosen).
- [ ] T025 [US1] [Mac] `make ios-project` for the new files, commit `project.pbxproj` alone;
  `make ios-test`, `make ios-test-turkish`; quickstart step 2 by hand. [PC]
  `gradlew.bat :app:testDebugUnitTest`; quickstart step 2 on the emulator.

**Checkpoint**: US1 complete on both platforms (screenshots in Phase 7).

---

## Phase 5: User Story 2 — drinks with these ingredients (P2)

**Goal**: the Ingredients control and its sheet.

**Independent Test**: spec US2.

- [ ] T026 [P] [US2] [cloud] iOS state: actions `ingredientToggled(UUID)` (ignored unless a current
  choice), `ingredientPickerOpened` (only while loaded; query `""`), `ingredientPickerQueryChanged`
  (ignored while closed), `ingredientPickerClosed`; derived `ingredientSections` for the open
  picker's query and `chosenIngredientCount`.
- [ ] T027 [P] [US2] [cloud] Android state: the same events; `IngredientPickerState?` in
  `rememberRetained`; `Loaded.ingredientPicker` (sections for its query, chosen ids) or `null`;
  `chosenIngredients`.
- [ ] T028 [P] [US2] [cloud] iOS tests in `CatalogFilterTests.swift`: Mint lists the Mai Tai via its
  optional line; two ingredients need both; toggling while the picker is open narrows the list at
  once; closing keeps choices and reopening empties the query; a narrowed-out choice stays chosen;
  opening is ignored while loading; `filtersCleared` leaves the picker as it is.
  `RecipeFilterAccessibilityTests.swift`: Ingredients button value, row selected trait.
- [ ] T029 [P] [US2] [cloud] Android tests in `CatalogPresenterTest.kt` and `AccessibilityGateTest.kt`:
  the same list, plus the checkbox rows' toggleable state and the chip's `stateDescription`.
- [ ] T030 [P] [US2] [cloud] iOS views: `IngredientsButton` in `RecipeFilterViews.swift` (toolbar,
  label `Ingredients`, `.accessibilityValue`); new `ios/HomeBar/Sources/Catalog/IngredientPickerView.swift`:
  `.sheet(isPresented:)` from `CatalogListView` bound to `ingredientPicker != nil` (dismissal sends
  `ingredientPickerClosed`), a `NavigationStack` titled `Choose ingredients` with
  `.searchable(prompt: "Search ingredients")`, `List` sections by `IngredientCategory.displayName`,
  rows as `Button`s with a checkmark and `.isSelected`, the no-match text, and a `Done` button.
  Keep rows off a fold (research R7): `GeometryReader` + `reservedRegions(kind: .division)` and
  `.occlusion`, trailing padding to the fold's leading edge when one crosses the content.
- [ ] T031 [P] [US2] [cloud] Android views: an `Ingredients` `FilterChip` in `RecipeFilterHeader.kt`
  (selected while any is chosen, `stateDescription`); new `catalog/IngredientPickerSheet.kt`: a
  `ModalBottomSheet` shown while `ingredientPicker != null` (`onDismissRequest` sends
  `IngredientPickerClosed`) with a title, an `OutlinedTextField`, section headers
  (`IngredientCategory.displayName()`), `Checkbox` rows with `Modifier.toggleable(role = Role.Checkbox)`,
  the no-match text and a `Done` `TextButton`. Make `rememberFoldBounds()` in
  `ingredients/IngredientsUi.kt` `internal` and pad the sheet content's end to the fold's left edge
  when `splitsColumns()` (research R7).
- [ ] T032 [US2] [Mac] `make ios-project` if files were added since T025, `make ios-test`,
  quickstart step 3, including step 3.5 on the iPhone Duo simulator unfolded. [PC]
  `gradlew.bat :app:testDebugUnitTest`, quickstart step 3 on a foldable emulator unfolded. If a sheet
  can't be kept off the hinge, switch that platform to research R7's fallback and record it.

**Checkpoint**: US1 and US2 complete on both platforms.

---

## Phase 6: User Story 3 — find a drink by typing (P3, part 4)

**Goal**: the search field. The pure filter, its fixture cases and the `query` state already exist
(Phase 3, T019/T020).

**Independent Test**: spec US3.

- [ ] T033 [P] [US3] [cloud] iOS: action `searchChanged(String)`; `.searchable(text:prompt:)` on the
  recipes `NavigationStack` in `CatalogListView.swift`, prompt `Search recipes`, bound through the
  store.
- [ ] T034 [P] [US3] [cloud] Android: event `SearchChanged(text)`; `Loaded.query`; an
  `OutlinedTextField` at the top of `RecipeFilterHeader.kt`, placeholder `Search recipes`,
  single line.
- [ ] T035 [P] [US3] [cloud] iOS tests in `CatalogFilterTests.swift`: typing narrows groups; spaces
  only is not filtering (no line, `isFiltering` false); search + family; typing that hides nothing
  never clears the selection; `filtersCleared` empties the text.
- [ ] T036 [P] [US3] [cloud] Android tests in `CatalogPresenterTest.kt` and `AccessibilityGateTest.kt`:
  the same, plus the field's accessible name.
- [ ] T037 [US3] [Mac] `make ios-test`, quickstart step 4. [PC] `gradlew.bat :app:testDebugUnitTest`,
  quickstart step 4. Remove the `verify-copy: not-yet-met` marker from T012 if it was added.

**Checkpoint**: all three stories complete on both platforms.

---

## Phase 7: Polish and merge gates

- [ ] T038 [cloud] Screenshot scenarios (`contracts/scenarios-v4.md`): `recipeFilters` in
  `specs/contracts/screenshots/scenarios.json` with the next `schemaVersion`, 005's
  `contracts/scenarios.md`, both readers (`ios/HomeBar/Sources/App/Scenario/Scenario.swift`,
  `android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt`), both loaders
  (`ScenarioLoader.swift` sets `state.catalog.recipeFilter` / `ingredientPicker`; Android passes a
  `startRecipeFilter` and `startPickerOpen` through `HomeBarGraph.kt` to `CatalogPresenter`, as
  `initialFavoritesOnly` is passed), and `scripts/verify-screenshot-scenarios.py` (new key, family
  and ingredient checks against the bundled catalog). Add the four part-3 scenarios (part 4 adds
  `recipe-list-search`). Reader tests: `ios/HomeBarTests/ScenarioLoaderTests.swift`,
  `android/app/src/test/kotlin/com/homebar/scenario/ScenarioContractTest.kt` and
  `ScenarioLoaderTest.kt` (old version refused, new key read, bad family fails). The sheet is a
  window of its own on Android, and `ScenarioScreenshotTest.kt` captures `compose.onRoot()`, which
  leaves it out: capture with Roborazzi's `captureScreenRoboImage` for a scenario with
  `pickerOpen` (research R9). On iOS, check the `drawHierarchy` render in
  `ios/HomeBarScreenshots/ScreenshotRenderer.swift` includes the presented sheet; if not, draw the
  presented controller's window too.
- [ ] T039 [Mac] `make ios-screenshots`, `make screenshots-copy PLATFORM=ios`; commit
  `docs/screenshots/` for the new scenarios and every `recipe-list` scenario.
- [ ] T040 [PC] Android screenshots (from `android/`, `HOMEBAR_SCREENSHOT_DIR` set:
  `gradlew.bat :app:testDebugUnitTest -Pscreenshots --tests "com.homebar.screenshots.*"`, or
  `make android-screenshots` with bash), `make screenshots-copy PLATFORM=android`; commit.
- [ ] T041 [Mac] `make ios-screenshots-duo` with the picker open (debug launch of
  `recipe-list-ingredient-picker`); confirm no row sits on the hinge (FR-019).
- [ ] T042 [cloud] Spec notes, one deliberate commit: 001 spec Out of Scope "No search, filter, or
  sort" → note "superseded by 015 for search and filters"; 008 spec FR-016 and FR-018 → note
  "extended to every recipe list filter by 015 FR-016 and FR-011", and US3's Android filter placement
  → "moved by 015 (A13)"; 010 spec A18 → note "search is 015" only if #50 has merged (else leave a
  note on #50).
- [ ] T043 [cloud] Re-read spec.md against what was built (gate 4); fix any gap in the spec in its own
  commit and record it in decisions.md.
- [ ] T044 [Mac] [PC] VoiceOver and TalkBack pass over the Spirit control, chips, the sheet, the
  narrowing line and No matches (SC-006), and the largest text size (FR-018, quickstart step 5).
  Update the PR description with what was checked where.

## Conditional

- [ ] T045 [US1] [cloud] Only if #7 (PR #24) is on `main` when part 3 is built: after every criteria
  change (and `favoriteTapped` with the favorites filter on, which 008 already covers), clear the
  selection when the detail is beside the list and `isListed(selected)` is false, on both
  platforms, with tests in `CatalogFilterTests.swift` and `CatalogPresenterTest.kt` (typing that
  hides it, choosing a family that hides it, Clear filters not restoring it, a phone keeping it).
  If #7 lands later, it does this (note posted on #7).

---

## Dependencies and order

- Part 2 (T001–T011) merges before part 3 starts: part 3's fixture and choices need `family`.
- Phase 3 blocks Phases 4–6. T012–T014 before T017–T018; T015/T016 before T017/T018.
- Phase 4 (US1) needs Phase 3. Phase 5 (US2) needs T019/T020 (state fields) but not US1's views.
  Phase 6 (US3) needs T019/T020.
- On iOS, T019, T026 and T033 all edit `CatalogFeature.swift`: one after the other. On Android,
  T020, T027 and T034 all edit `CatalogPresenter.kt` and `CatalogScreen.kt`: the same.
- T038 before T039–T041. T042, T043 last.

## Parallel examples

- After T014: T015 + T016, then T017 + T018.
- Phase 4: T019 + T020 (state), then T021 + T022 (views) and T023 + T024 (tests).
- Phase 5: T026 + T027, then T028–T031.

## Implementation strategy

MVP is part 2 + Phase 3 + US1: families in the data and the Spirit filter with its line, clear and
empty state. Then US2 in the same part. Search (part 4) can be cut, or merged into part 3, without
changing anything else. Each phase ends with both platforms green.
