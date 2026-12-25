# Tasks: Custom Cocktails

**Input**: Design documents from `/specs/017-custom-cocktails/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/user-recipes-store.md,
contracts/user-recipe-body.md, contracts/amount-entry.md, contracts/editor.md, contracts/copy.md

**Tests**: REQUIRED. Principle V makes state-layer tests non-negotiable on both platforms; the
three new shared fixtures must pass on both, and every store row needs a store-level test on each.

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 / US2 / US3, mapping to spec.md
- **Machine**: **[cloud]** code and document edits (both platforms' code can be written in the
  cloud), **[Mac]** needs Xcode or the iOS simulator, **[PC]** needs the Android SDK or emulator.

**Parts** (one PR each, each with a closing keyword to its own part issue, merged in order):

| Part | Tasks | Branch (suggested) | Base |
|---|---|---|---|
| 1 — US1 make a cocktail | T001–T044 | `64-part1-create-cocktail` | `main` (after this spec PR merges) |
| 2 — US2 edit and delete | T045–T055 | `64-part2-edit-delete` | `main` after Part 1 |
| 3 — US3 photo | T056–T067 | `64-part3-photo` | `main` after Part 2 |
| Polish | T068–T072 | in whichever part is last | — |

If Part 1 is too large for one review, split it: **1a** = T001–T021, the list and detail halves
of T022, T026, T027, T032 and T033, and the list and detail scenarios of T038–T039 (no New
cocktail button, so nothing user-visible changes); **1b** = the editor (T023–T025, T028–T031,
T034–T037), its scenarios and the Mac/PC checks.

**Commit discipline**: a spec edit is a deliberate, separate commit, never a side effect of a task
(Principle I). If the spec is wrong, change it where the problem is found and say so in the PR.

**Lint**: every commit passes `make lint` with SwiftLint's default limits; split a file before it
reaches one.

---

## Part 1 — Phase 1: Setup

- [ ] T001 [cloud] Branch from `origin/main`. Record in the PR body which related items are on
  `main`, because each changes a task below: #85 (source line → T032, T033), #62 / spec 015
  (filters → T026, T030), #82 / spec 014 (quantity → T034), #7 / PR #24 (two-pane → T022, T024,
  T027), #50 / PR #55 (new ingredient list and measures → T004, T018, T037), #14 (UI components →
  T032, T033), #61 / spec 012 (CI path filters → T007).
- [ ] T002 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios`.

## Part 1 — Phase 2: Foundational (blocks every story)

**Purpose**: the shared fixtures and their gates, the pure codecs and validator, the store, and the
merge of custom cocktails into the recipe list. Nothing user-visible yet.

- [ ] T003 [P] [cloud] Create `specs/contracts/fixtures/user-recipes/` and
  `specs/contracts/fixtures/authoring/`.
- [ ] T004 [P] [cloud] Write `specs/contracts/fixtures/user-recipes/body-cases.json`
  (`bodyContractVersion: 1`) with every case `contracts/user-recipe-body.md` *Fixture* lists, using
  ingredient ids from the shipped catalog (and one id that is in neither today's catalog nor
  #50's, for the orphan case used by T018).
- [ ] T005 [P] [cloud] Write `specs/contracts/fixtures/authoring/amount-cases.json`
  (`amountContractVersion: 1`) with every case `contracts/amount-entry.md` *Fixture* lists.
- [ ] T006 [P] [cloud] Write `specs/contracts/fixtures/authoring/draft-cases.json`
  (`draftContractVersion: 1`): one case per `DraftProblem` (data-model.md), a valid minimal draft,
  a valid full draft, problems in field order with several at once, whitespace-only name, steps
  box with blank lines (dropped), 20 and 21 lines, 30 and 31 steps, 300- and 301-character
  steps, a 60-character name with combining accents (counts as 60), and an orphaned line.
- [ ] T007 [cloud] Gates: add `scripts/verify-body-coverage.py` and
  `scripts/verify-draft-coverage.py` (copy `verify-unit-coverage.py`'s structure: each fixture case
  id must appear in a test on both platforms); extend `verify-unit-coverage.py` to also read
  `authoring/amount-cases.json`; add `verify-body-coverage` and `verify-draft-coverage` targets to
  the `Makefile` (and to `test`), and steps to the `verify` job in `.github/workflows/tests.yml`.
- [ ] T008 [cloud] Extend `scripts/verify-expectations.py` with the S-row table of
  `specs/017-custom-cocktails/contracts/user-recipes-store.md` (S1–S14 required in Part 1; S15–S22
  checked from Part 3, T057), and `scripts/verify-copy.py`'s `COPY_FILES` with
  `specs/017-custom-cocktails/contracts/copy.md`. (Both go red until their tests and strings land
  in this part; do not merge Part 1 with them red.)
- [ ] T009 [cloud] `specs/contracts/diagnostics.md`: add the "User recipes store failed" channel
  under *Stores that hold the person's data*, exactly as `user-recipes-store.md` *When the store
  fails* says (no version bump, 008 A31).
- [ ] T010 [P] [cloud] iOS body codec: `ios/HomeBar/Sources/UserRecipes/UserRecipe.swift` (value:
  record fields + `[UserRecipeLine]` + steps; `asRecipe`) and `UserRecipeBody.swift`
  (`decode(_ text: String) throws -> Body`, `encode(_ body: Body) -> String`, canonical per the
  contract; JSON-boolean check as in `CatalogLineDecoder.swift` before any `as? Int`). Add
  `var isUserAuthored: Bool { ownerId != nil }` to `ios/HomeBar/Sources/Catalog/Recipe.swift`.
  Tests: `ios/HomeBarTests/UserRecipeBodyTests.swift`, one test per fixture case id.
- [ ] T011 [P] [cloud] Android body codec: `android/app/src/main/kotlin/com/homebar/userrecipes/UserRecipe.kt`
  and `UserRecipeBody.kt` (parse with `kotlinx.serialization.json.Json.parseToJsonElement`, refuse
  quoted numbers, fractional numbers and non-`true` optionals; encode with a hand-written canonical
  writer, not `Json.encodeToString`, so key order and escaping match the contract). Add
  `val isUserAuthored` to `catalog/Recipe.kt`. Tests:
  `android/app/src/test/kotlin/com/homebar/userrecipes/UserRecipeBodyTest.kt`.
- [ ] T012 [P] [cloud] iOS `ios/HomeBar/Sources/Editor/AmountEntry.swift` (`MeasureKind`,
  `AmountEntry.parse(_:kind:) -> Result<StoredAmount, AmountProblem>`, `formatEntry`), characters
  and integers only. Tests `ios/HomeBarTests/AmountEntryTests.swift`: every fixture case, plus the
  full round trip q = 1…1320 through `parse`, `formatEntry` and 008's `MeasureFormatter` oz text
  (SC-004). Must also pass under `make ios-test-turkish`.
- [ ] T013 [P] [cloud] Android `android/app/src/main/kotlin/com/homebar/editor/AmountEntry.kt` and
  `android/app/src/test/kotlin/com/homebar/editor/AmountEntryTest.kt`, the same, with a test that
  sets `Locale.setDefault(Locale("tr", "TR"))` around the fixture run.
- [ ] T014 [P] [cloud] iOS `ios/HomeBar/Sources/Editor/RecipeDraft.swift` (`RecipeDraft`,
  `DraftLine`, `normalized`, `hasChanges(from:)`, `toSave() -> UserRecipeSaveValue`) and
  `RecipeDraftValidator.swift` (`validate(_:catalogIngredientIDs:) -> [DraftProblem]`). Tests
  `ios/HomeBarTests/RecipeDraftValidatorTests.swift`, one per draft fixture case.
- [ ] T015 [P] [cloud] Android `editor/RecipeDraft.kt`, `editor/RecipeDraftValidator.kt`
  (grapheme counts with `java.text.BreakIterator.getCharacterInstance()`), tests
  `editor/RecipeDraftValidatorTest.kt`.
- [ ] T016 [cloud] iOS store: `ios/HomeBar/Sources/UserRecipes/UserRecipeRecord.swift` (`@Model
  UserRecipeRecord`, `UserRecipesSchemaV1`, empty `UserRecipesMigrationPlan`, values that cross the
  boundary), `UserRecipesStore.swift` (`@ModelActor`, copying `RecipePreferencesStore.swift`'s
  structure), `UserRecipesClient.swift` (`open`, `read`, `observe`, `save`, `delete`; `liveValue`
  with **no** in-memory fallback, reporting `open`; unimplemented `testValue`; `inMemory(owner:now:)`;
  `DependencyValues.userRecipes`). Add `recordUserRecipesFailure(operation:errorType:)` to
  `ios/HomeBar/Sources/Catalog/DiagnosticsClient.swift`. Tests
  `ios/HomeBarTests/UserRecipesStoreTests.swift`: S1–S14, each test named with its row.
- [ ] T017 [cloud] Android store: `userrecipes/UserRecipesDatabase.kt` (entity, DAO, `VERSION = 1`,
  `exportSchema = false` as the preferences DB), `userrecipes/UserRecipesRepository.kt` (interface
  + `RoomUserRecipesRepository` with a `Mutex` serialising writes, as
  `RecipePreferencesRepository.kt`), `userrecipes/InMemoryUserRecipesRepository.kt`; add
  `userRecipesFailed(operation, errorType)` to `catalog/Diagnostics.kt`; build it once in
  `HomeBarApplication.kt` (owner = the same `PreferencesOwnerIdentity`; on open failure an
  "unavailable" repository that reports `open` once and whose `observe` emits an unavailable
  status). Tests `userrecipes/UserRecipesRepositoryTest.kt` (Robolectric, in-memory Room) S1–S14,
  and `userrecipes/FakeUserRecipesRepository.kt` for presenter tests.
- [ ] T018 [P] [cloud] iOS `ios/HomeBar/Sources/UserRecipes/ListedRecipes.swift`: merge (catalog
  then custom by `createdAt`, `id`), display ingredients with orphan entries (research R6, suffix
  from `copy.md`), `nextBottles` filtered to catalog ids. Tests in
  `ios/HomeBarTests/CatalogUserRecipesTests.swift` (first part): merge order, orphan line name,
  orphan counts as missing, orphan never in next bottles, a custom cocktail completing a near-miss
  raises its ingredient in next bottles, 100 custom cocktails match without error.
- [ ] T019 [P] [cloud] Android `userrecipes/ListedRecipes.kt` and
  `catalog/CatalogUserRecipesTest.kt` (first part), the same cases.
- [ ] T020 [Mac] `make ios-project`, then `make ios-test`, `make ios-test-turkish`, `make lint-ios`.
- [ ] T021 [PC] `make android-test`, `make lint-android`.

**Checkpoint**: fixtures, gates, codecs, validator, store and merge pass on both platforms.

## Part 1 — Phase 3: User Story 1, make a cocktail (P1) 🎯 MVP

**Goal**: New cocktail → editor → saved → shown in the list among the catalog's, labelled
`Yours`, matched, filterable.

**Independent Test**: spec US1 *Independent Test*.

### State layer

- [ ] T022 [US1] [cloud] iOS `ios/HomeBar/Sources/Catalog/CatalogFeature.swift`: add `userRecipes`,
  `userStore: UserStoreStatus`, `yoursOnly`, `@Presents var editor: RecipeEditorFeature.State?`;
  route every id resolution (`select`, `selectedRecipe`, `apply(_:)`'s pending selection, `match`)
  through `ListedRecipes`; actions `observeUserRecipes`, `userRecipesChanged`,
  `userStoreUnavailable`, `newCocktailTapped`, `yoursFilterToggled`, `editor(PresentationAction)`.
  Put their reducer in a new `CatalogFeature+UserRecipes.swift` (as `CatalogFeature+Preferences.swift`).
  Widen the favorite guard in `CatalogFeature+Preferences.swift` to the merged list. `.empty`
  shows only when both the catalog and custom cocktails are empty.
- [ ] T023 [US1] [cloud] iOS `ios/HomeBar/Sources/Editor/RecipeEditorFeature.swift`: state (draft,
  `problems`, `pickerQuery`, `pickerTarget`, `isSaving`, `saveFailed`, `@Presents` discard alert),
  actions for every field edit, `addIngredientTapped`, `ingredientPicked`, `removeLine`,
  `measureKindChosen`, `saveTapped`, `saveFinished(Result<Recipe.ID, Failure>)`, `cancelTapped`,
  `discardConfirmed`, `delegate(.saved(Recipe.ID))`. New lines default to `oz` unless the person's
  unit is `ml` (editor.md). Save: validate → problems (announce the first) or save effect through
  `userRecipes.save` keyed by a cancel id so only the latest save is in flight.
- [ ] T024 [US1] [cloud] iOS: handle `editor(.presented(.delegate(.saved(id))))` in
  `CatalogFeature+UserRecipes.swift`: dismiss, then select `id` once it is in `userRecipes` (the
  observation may arrive after the delegate: keep it as `pendingSelectionID` until then).
- [ ] T025 [US1] [cloud] iOS tests: `ios/HomeBarTests/RecipeEditorFeatureTests.swift` (every editor
  transition: field edits, picker add and change, remove line, validation shown and cleared, save
  success → delegate, save failure keeps the draft and shows the error, second Save while saving
  ignored, cancel with/without changes, discard) and the rest of
  `ios/HomeBarTests/CatalogUserRecipesTests.swift` (store observed into the list, `Yours` filter
  alone and with favorites, `Yours` empty note state, store unavailable hides New cocktail and
  shows the notice, catalog empty with custom cocktails, catalog failed hides custom cocktails,
  new cocktail selected after save, favorite on a custom cocktail).
- [ ] T026 [US1] [cloud] Android `catalog/CatalogScreen.kt` (`Loaded.userStore`, `yoursOnly`,
  `showsEmptyYours`; events `NewCocktail`, `YoursFilterToggled`) and `catalog/CatalogPresenter.kt`
  (observe `UserRecipesRepository`, build `ListedRecipes`, `loadedIds` from the merged list,
  `yoursOnly` retained like `favoritesOnly`, `NewCocktail` → `navigator.goTo(RecipeEditorScreen(null))`).
  If spec 015 is on `main`, add `Yours` to its filter model instead of a second toggle.
- [ ] T027 [US1] [cloud] Android `catalog/RecipeDetailPresenter.kt`: resolve the id through
  `ListedRecipes` (custom cocktails included) and match against the merged list; `Unavailable` only
  when neither has it.
- [ ] T028 [US1] [cloud] Android `editor/RecipeEditorScreen.kt` (`@Parcelize data class
  RecipeEditorScreen(val recipeId: String?)`, state, events) and `editor/RecipeEditorPresenter.kt`
  (same transitions as T023; `rememberRetained` draft so rotation keeps it; on save success
  `navigator.pop()` then `goTo(RecipeDetailScreen(id))` for a new cocktail; back with changes sets
  the discard question). Register both in `HomeBarGraph.kt`.
- [ ] T029 [US1] [cloud] Android tests: `editor/RecipeEditorPresenterTest.kt` (the T025 editor list)
  and the rest of `catalog/CatalogUserRecipesTest.kt` (the T025 list) plus
  `catalog/RecipeDetailPresenterTest.kt` cases for a custom cocktail and an orphaned line.

### Views

- [ ] T030 [US1] [cloud] iOS `CatalogListView.swift`: `New cocktail` toolbar button (SF Symbol
  `plus`, label from copy) shown when `userStore == .open` and the catalog loaded; `Yours` toggle
  beside the favorites toggle; store notice row above the groups; `.sheet(item: $store.scope(state:
  \.editor, action: \.editor))`. `CatalogStateViews.swift`: `Yours` empty note (announced when it
  appears, as 008's favorites note).
- [ ] T031 [US1] [cloud] iOS `ios/HomeBar/Sources/Editor/RecipeEditorView.swift`,
  `EditorLineView.swift`, `IngredientPickerView.swift`, `EditorCopy.swift`: layout, controls and
  accessibility per `contracts/editor.md` (640 pt column, `ReservedRegion` / hinge avoidance as the
  ingredient list does, page-sized sheet on regular width, picker `.searchable` focused, count
  announcement, line as one element with `Remove` action, measure control with spoken names, first
  problem announced).
- [ ] T032 [US1] [cloud] iOS `RecipeCardView.swift` and `RecipeDetailView.swift`: `Yours` label
  (spoken `Your recipe`); detail ends with `Source: Your recipe` (009's view if #85 is on `main`,
  else a line in 009's position and style); empty descriptor hides the card's descriptor line.
- [ ] T033 [US1] [cloud] Android `catalog/CatalogUi.kt`: `ExtendedFloatingActionButton` `New cocktail`
  (hidden when the store is unavailable), `Yours` `FilterChip` beside favorites, store notice;
  `catalog/CatalogStateUi.kt`: `Yours` empty note with `liveRegion`; card `Yours` label;
  `catalog/RecipeDetailUi.kt`: label and source line.
- [ ] T034 [US1] [cloud] Android `editor/RecipeEditorUi.kt` and `editor/IngredientPicker.kt`
  (`ExposedDropdownMenuBox` + `MenuAnchorType.PrimaryEditable`, at most 50 results, count via
  `liveRegion`), measure `SingleChoiceSegmentedButtonRow` with spoken names, steps
  `OutlinedTextField(minLines = 4)`, `TopAppBar` back + Save, `BackHandler` for the discard question,
  `FoldingFeature`-aware 640 dp column. If #82's quantity control is on `main`, check it renders for
  a custom cocktail (FR-019).
- [ ] T035 [US1] [cloud] All `copy.md` strings into `ios/HomeBar/Sources/Editor/EditorCopy.swift`
  (and `Copy` where list strings live) and `android/app/src/main/res/values/strings.xml`;
  `make verify-copy` passes.
- [ ] T036 [US1] [cloud] Accessibility tests: iOS `ios/HomeBarTests/EditorAccessibilityTests.swift`
  (labels, line element name and actions, problem announcement text, `Yours` spoken label);
  Android extend `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt` to the editor
  and the `Yours` label.
- [ ] T037 [P] [US1] [cloud] `scripts/check-picker-prefixes.py`: for every catalog ingredient, the
  shortest prefix of its normalised name (at most 4 characters) narrows the picker to ten or fewer
  results; fail and list any that need more (SC-001). Run it on today's catalog and note #50's.

### Scenarios and screenshots (Part 1)

- [ ] T038 [US1] [cloud] `specs/005-state-driven-screenshots/contracts/scenarios.md` and
  `specs/contracts/screenshots/scenarios.json`: next `schemaVersion` (3 → 4 unless another PR took
  4 first; then the next free number), top-level `userRecipes` sets (`home-shelf-originals`: three
  custom cocktails, one using an id absent from the catalog), scenario keys `userRecipes`,
  `yoursOnly`, `editor` (`{ "recipe": "new" | <id>, "query"?: string, "showProblems"?: true }`),
  screen `recipe-editor`, catalog kind `userStoreUnavailable`; scenarios
  `recipe-list-yours`, `recipe-list-yours-empty`, `recipe-list-yours-unavailable` (compact),
  `recipe-detail-yours`, `recipe-editor-new`, `recipe-editor-filled`, `recipe-editor-picker`
  (research R13). Update `scripts/verify-screenshot-scenarios.py`.
- [ ] T039 [US1] [cloud] Scenario readers: iOS `ios/HomeBar/Sources/App/Scenario/Scenario.swift`,
  `ScenarioLoader.swift` (seed an `inMemory` user-recipes client; open the editor from `editor`);
  Android `android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt`, `ScenarioLoader.kt`,
  `HomeBarApplication.rebuildGraph` (in-memory repository). Tests: `ScenarioLoaderTests.swift`,
  `scenario/ScenarioLoaderTest.kt`, `scenario/ScenarioContractTest.kt`.
- [ ] T040 [Mac] `make ios-project ios-test ios-test-turkish lint-ios`, then
  `make ios-screenshots` and `make screenshots-copy PLATFORM=ios`; check each new image by eye at
  both sizes; `make ios-screenshots-duo` for the editor on the folded-open iPhone Duo.
- [ ] T041 [PC] `make android-test lint-android`, then `make android-screenshots` and
  `make screenshots-copy PLATFORM=android`; check by eye.
- [ ] T042 [Mac] VoiceOver pass on iPhone simulator: create a cocktail with only VoiceOver
  (SC-005); note anything that reads badly in the PR.
- [ ] T043 [PC] TalkBack pass on the emulator: the same.
- [ ] T044 [cloud] Quickstart Part 1 steps (`quickstart.md`) recorded in the PR; spec status
  updated to say what is built (gate 4).

**Checkpoint**: Part 1 PR ready: both platforms, all gates green, screenshots committed.

## Part 2 — User Story 2, edit and delete (P2)

**Independent Test**: spec US2 *Independent Test*.

- [ ] T045 [US2] [cloud] iOS `RecipeDraft.from(_ recipe: UserRecipe)` using `formatEntry` with each
  line's `entryUnit`; test that opening and saving unchanged produces no write (store S4) in
  `RecipeEditorFeatureTests.swift`.
- [ ] T046 [P] [US2] [cloud] Android `RecipeDraft.from(...)` and the same test in
  `RecipeEditorPresenterTest.kt`.
- [ ] T047 [US2] [cloud] iOS `RecipeEditorFeature`: `moveLineUp`, `moveLineDown`,
  `deleteTapped` → confirmation alert naming the cocktail → `delegate(.deleted(id))`. A line whose
  ingredient left the catalog shows its saved name with the not-in-list suffix as soon as the
  editor opens (US2 scenario 7); its `Ingredient not in list` problem appears when Save is tapped,
  as every problem does (editor.md *Validation*). `CatalogFeature`:
  `Edit` opens the editor for the selected custom cocktail; `.deleted` dismisses and clears the
  selection; the delete effect through `userRecipes.delete`.
- [ ] T048 [P] [US2] [cloud] Android `RecipeEditorPresenter`: the same. On delete it pops the
  editor; `RecipeDetailPresenter`, seeing its id leave `ListedRecipes`, pops itself rather than
  showing `Unavailable`, so the list shows with no selection. Test both steps.
- [ ] T049 [US2] [cloud] iOS `RecipeDetailView.swift` `Edit` toolbar button for custom cocktails
  only; `EditorLineView.swift` `Move up` / `Move down` buttons and accessibility actions (hidden
  where they can't apply); `RecipeEditorView.swift` `Delete cocktail` (destructive role) at the end.
- [ ] T050 [P] [US2] [cloud] Android `RecipeDetailUi.kt` `Edit` action; `RecipeEditorUi.kt` line
  `Move up` / `Move down` (`semantics { customActions }`), `Delete cocktail` with an
  `AlertDialog`.
- [ ] T051 [US2] [cloud] Tests: iOS `RecipeEditorFeatureTests.swift` (move, delete confirmed and
  cancelled, existing-mode discard), `CatalogUserRecipesTests.swift` (edit keeps id and favorite,
  delete clears selection, `Yours` empty after deleting the last); Android the same in
  `RecipeEditorPresenterTest.kt`, `CatalogUserRecipesTest.kt`, `RecipeDetailPresenterTest.kt`.
  Store rows S3–S6 already pass from Part 1.
- [ ] T052 [US2] [cloud] Scenario `recipe-editor-edit` (an existing custom cocktail with an
  orphaned line flagged and the Delete button visible) in `scenarios.json`; no version bump (keys
  exist from T038).
- [ ] T053 [Mac] `make ios-test ios-test-turkish lint-ios ios-screenshots`, copy, check by eye.
- [ ] T054 [PC] `make android-test lint-android android-screenshots`, copy, check by eye.
- [ ] T055 [cloud] Quickstart Part 2 steps in the PR; spec status updated.

## Part 3 — User Story 3, photo (P3)

**Independent Test**: spec US3 *Independent Test*.

- [ ] T056 [US3] [cloud] iOS `ios/HomeBar/Sources/UserRecipes/UserRecipePhotos.swift`: downscale
  with ImageIO (`kCGImageSourceThumbnailMaxPixelSize` 1600,
  `kCGImageSourceCreateThumbnailWithTransform`, `kCGImageSourceCreateThumbnailFromImageAlways`),
  JPEG 0.8 via `CGImageDestination` with no metadata, paths under Application Support, sweep on
  open; `UserRecipesClient.savePhoto`, `discardPhoto`, and `save` deleting the replaced file after
  the write (S15–S19).
- [ ] T057 [US3] [cloud] iOS store tests S15–S22 in `UserRecipesStoreTests.swift` (test images
  generated in code: a 6000 × 4000 image with a GPS dictionary for S21, random bytes for S20); turn
  on S15–S22 in `verify-expectations.py`.
- [ ] T058 [P] [US3] [cloud] Android `userrecipes/UserRecipePhotos.kt`: `ImageDecoder` with
  `setTargetSize` (long edge 1600, aspect kept), `Bitmap.compress(JPEG, 80)` to
  `filesDir/user-recipe-photos/`, sweep on open; repository photo operations; tests S15–S22 in
  `UserRecipesRepositoryTest.kt` (Robolectric; generated bitmaps; EXIF read back with
  `android.media.ExifInterface` to assert no GPS tags).
- [ ] T059 [US3] [cloud] iOS editor: `PhotosPicker(selection:matching: .images)` in
  `RecipeEditorView.swift`; `RecipeEditorFeature` actions `photoPicked(Data)`,
  `photoProcessed(Result<UUID, Failure>)`, `removePhotoTapped`; draft `photo` state; discard and
  cancel call `discardPhoto` for an unsaved new photo. Tests in `RecipeEditorFeatureTests.swift`.
- [ ] T060 [P] [US3] [cloud] Android editor: `rememberLauncherForActivityResult(PickVisualMedia())`
  in `RecipeEditorUi.kt`, the URI read through `ContentResolver` in the presenter's effect (not the
  UI), same actions and tests in `RecipeEditorPresenterTest.kt`.
- [ ] T061 [US3] [cloud] iOS `RecipeDetailView.swift`: photo at the top (`Image(uiImage:)` loaded in
  the state layer's effect, `.scaledToFit`, max height 40% of the window), accessibility label
  `Photo of <name>`; nothing when the file is missing.
- [ ] T062 [P] [US3] [cloud] Android `RecipeDetailUi.kt`: the same with an `ImageBitmap` decoded in
  the presenter (`BitmapFactory.decodeFile`), `contentDescription` from copy.
- [ ] T063 [US3] [cloud] Detail tests for photo present, absent and file missing on both platforms
  (`CatalogUserRecipesTests.swift`, `RecipeDetailPresenterTest.kt`).
- [ ] T064 [US3] [cloud] Scenario `recipe-detail-yours-photo` with a bundled test photo (an
  original image made for the repo, no third-party photography) in each screenshot target's test
  resources; scenario key `photo` under the `userRecipes` entry (part of the T038 version bump if
  Part 3 is built before Part 1 merges; otherwise its own bump).
- [ ] T065 [Mac] `make ios-project ios-test ios-test-turkish lint-ios ios-screenshots`, copy, check.
- [ ] T066 [PC] `make android-test lint-android android-screenshots`, copy, check.
- [ ] T067 [cloud] Quickstart Part 3 steps in the PR; spec status updated.

## Polish (in the last part to merge)

- [ ] T068 [cloud] `docs/reference-slice.md`: name the user-recipes store as the third store
  instance after the pantry and preferences, and record its one deviation (no in-memory fallback,
  research R10).
- [ ] T069 [cloud] `README.md`: one line under features for custom cocktails, if the README lists
  features.
- [ ] T070 [cloud] Re-read `spec.md` against what was built; amend in a separate commit where it
  differs (gate 4), and mark the spec's Status.
- [ ] T071 [Mac] By hand: 100 custom cocktails seeded through a debug scenario, re-match measured
  under 16 ms in Instruments (SC-006); record the number in the PR.
- [ ] T072 [PC] By hand: the same with the Android Studio profiler.

## Dependencies and order

- T001–T002 → T003–T009 (fixtures and gates) → T010–T019 (codecs, validator, store, merge; the
  iOS and Android halves in parallel) → T020/T021 → US1 state (T022–T029) → US1 views (T030–T037)
  → scenarios (T038–T039) → Mac/PC checks (T040–T044).
- Part 2 needs Part 1 merged. Part 3 needs Part 2 merged (it edits the editor's existing mode).
- Within a phase, iOS and Android tasks marked [P] run in parallel; the Mac and PC tasks wait for
  their platform's cloud tasks.

## Parallel example (Part 1, Phase 2)

```text
cloud session A: T004 → T010 → T012 → T014 → T016 → T018   (iOS)
cloud session B: T005 → T011 → T013 → T015 → T017 → T019   (Android)
cloud session C: T006, T007, T008, T009                     (fixtures, gates, docs)
```
