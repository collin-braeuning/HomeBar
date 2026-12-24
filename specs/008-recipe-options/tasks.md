# Tasks: Recipe Options — Optional Items, Units and Favorites

**Input**: Design documents from `/specs/008-recipe-options/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/catalog-format-v3.md,
contracts/units.md, contracts/recipe-preferences.md, contracts/copy.md

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable on both
platforms; the catalog, match and unit fixtures must pass on both (merge gate 2, FR-011).

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: Can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 / US2 / US3, mapping to the user stories in spec.md
- **Machine tags**: **[cloud]** code and document edits (any session; both platforms' code can
  be written in the cloud), **[Mac]** needs Xcode or the iOS simulator, **[PC]** needs the
  Android SDK or emulator.

**Commit discipline**: a spec edit is a deliberate, separate commit, never a side effect of a
task (Principle I). If the spec turns out to be wrong while building, stop and ask, then change
the spec where the problem was found. At merge the spec describes the behaviour as built
(gate 4).

**Baseline**: this branch, `48-recipe-options`, which is `52-lint-setup` (PR #54, already on top of
#31) plus the spec commits. Once #54 merges, merge `origin/main` in (merge, never rebase or
force-push).

**Lint**: every commit passes `make lint` (#54), with SwiftLint's default limits left as they are:
split a file or function that reaches one.

---

## Phase 1: Setup

- [x] T001 [cloud] Bring the branch up to date: `git fetch origin` and merge `origin/52-lint-setup`
  (or `origin/main` if #54 has merged). Confirm `.specify/feature.json` points at
  `specs/008-recipe-options`.
- [x] T002 [cloud] Check the constitution amendment (decision A2: Matching semantics says "every
  required ingredient present"). It gates merging, not starting: this feature's code must not merge ahead of it. If it
  is neither on `main` nor open as a PR, tell Collin and carry on.
- [ ] T003 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-match-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios`.

---

## Phase 2: Foundational — catalog v3 and the measure formatter

**Purpose**: The v3 format, both decoders, the converted catalog and the pure formatter that
renders a line in any unit. Blocks every user story: nothing renders a v3 line without it.

- [x] T004 [cloud] Fixtures: rewrite the 12 v2 fixtures in `specs/contracts/fixtures/` to v3
  (`contracts/catalog-format-v3.md`, *Rewritten from v2*), changing only line shapes; in
  `multiple-failures.json` swap the whitespace `measure` faults for bad `amount` faults
  (`ingredients[1].amount`, `ingredients[10].amount`, `ingredients[2].amount`); add one optional
  line and one dash line to `valid-minimal.json`; set `unknown-schema-version.json`'s sentinel
  to a value that is neither 1, 2 nor 3. Add `v2-document.json` and `line-fields-v3.json` exactly
  as the contract's *New* table says. Update `specs/contracts/expectations.md` rows to match.
- [x] T005 [cloud] Write `scripts/convert-catalog-v3.py`: reads a v2 catalog, writes v3 (mapping
  in research R1; `"optional": true` on the 19 lines in research R2, identified by recipe name
  and ingredient name, failing if any of the 19 isn't found), and with `--check` renders every
  line of the v2 and v3 files in ml (`[measure] [name] [preparation]`) and exits non-zero on any
  difference (SC-001). The conversion overwrites the v2 file, so `--check` reads v2 from git:
  `git show e884a67:ios/HomeBar/Resources/catalog.json`. Run it on `ios/HomeBar/Resources/catalog.json`, copy the result to
  `android/app/src/main/assets/catalog.json`, and run `--check` and `make verify-catalog`.
- [x] T006 [cloud] `scripts/verify-references.py`: read v3 lines (`schemaVersion` 3, no `measure`)
  and keep every existing check. `scripts/verify-rule-coverage.py`: add
  `specs/008-recipe-options/contracts/catalog-format-v3.md` to the tables it reads.
- [x] T007 [P] [cloud] iOS decoder: in `ios/HomeBar/Sources/Catalog/Recipe.swift` replace
  `measure: String?` with `amount: Int?`, `unit: LineUnit?` (`enum LineUnit: String { case ml,
  dash }`) and `optional: Bool`; in `CatalogClient.swift` accept `schemaVersion` 3 only (refuse 1
  and 2 with the existing error), decode the new keys with the v3 fault rows (each contributing
  its `ingredients[<n>].<key>` path to the sorted `field` list), and fault on a `measure` key.
  `as? Int` turns JSON `true` into 1 and `as? Bool` turns `1` into true, so check for a JSON
  boolean (`CFGetTypeID(value as CFTypeRef) == CFBooleanGetTypeID()`) before either cast. Move line
  decoding to a new `CatalogLineDecoder.swift`: `CatalogClient.swift` is at 372 of SwiftLint's 400
  lines. Fix every compile site (`RecipeDetailView` previews, `ScenarioLoader`, tests' builders).
- [x] T008 [P] [cloud] Android decoder: the same in
  `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` and `CatalogRepository.kt`
  (`enum class LineUnit { ML, DASH }` with wire names `ml`/`dash`). Integer check: accept a JSON
  number only when it has no fractional part and is 1–10000 (`60.0` accepted, `2.5` refused), and refuse a quoted
  `"60"` or `"true"` (`isString`), which `intOrNull` and `booleanOrNull` would accept. Two tests
  build v2 catalogs by hand and move to v3 too: `TopLevelNavigationTest.kt` and
  `IngredientsPresenterTest.kt`.
- [x] T009 [P] [cloud] iOS tests: `ios/HomeBarTests/CatalogClientTests.swift` covers every v3
  fixture row, including `v2-document.json` (error state) and each `line-fields-v3.json` recipe's `field` list. `ios/HomeBarTests/CatalogFeatureTests.swift` covers the two new fixtures
  at the state layer, which is where `verify-expectations` looks, and its `measure` paths move to
  `amount`. Split `CatalogClientTests.swift` (373 lines) before it passes 400.
- [x] T010 [P] [cloud] Android tests: `CatalogRepositoryTest.kt` the same, with `CatalogPresenterTest.kt` as
  the state-layer suite.
- [x] T011 [cloud] Unit fixture: write `specs/contracts/fixtures/units/unit-cases.json`
  (`unitContractVersion` 1) with every case in `contracts/units.md` *Cases*, expected text and
  spoken text computed from the contract by hand and cross-checked with research R3's table.
  Write `scripts/verify-unit-coverage.py` (copy `verify-match-coverage.py`: every case id must
  appear in `ios/HomeBarTests/MeasureFormatterTests.swift` and
  `android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`) and add
  `verify-unit-coverage` to `make test` and the CI workflow's gate list.
- [x] T012 [P] [cloud] iOS formatter: `ios/HomeBar/Sources/Units/MeasureFormatter.swift` with
  `enum DisplayUnit: String, CaseIterable { case ml, oz, parts }` and a pure
  `MeasureFormatter` exposing `text(line:unit:base:)`, `spoken(line:unit:base:)`,
  `base(lines:)` and `hasVolume(lines:)`, implementing `units.md` with `Int` arithmetic only (no
  `Double`, no `NumberFormatter`, digits via `String(n)`). Tests in
  `ios/HomeBarTests/MeasureFormatterTests.swift` load the fixture and assert every case by id.
- [x] T013 [P] [cloud] Android formatter: `android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt`
  with `enum class DisplayUnit { ML, OZ, PARTS }` (wire names lower case) and the same functions
  on `Int` (no `Double`, no `String.format`, digits via `toString()`). Tests in
  `android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`, every case by id.
- [x] T014 [cloud] Render lines through the formatter in ml on both platforms: replace the
  `[measure] [name] [preparation]` helpers in `CatalogListView.swift` and `CatalogUi.kt` with
  ones that take a `DisplayUnit` and a `base` and call the formatter (ml everywhere until T037 and T038 pass the chosen unit).
  Existing accessibility tests must still pass unchanged except where a spoken ml form is now
  `milliliters` (update those assertions deliberately; decision A19).
- [x] T015 [Mac] Regenerate the Xcode project (`make ios-project`) so the new `Units/` file is in
  `project.pbxproj`; commit the regenerated file alone. Run `make ios-test`.
- [x] T016 [PC] `make android-test`.

**Checkpoint**: both apps read catalog v3 and show every recipe exactly as before.

---

## Phase 3: User Story 1 — the catalog says which ingredients are optional (P1)

**Goal**: optionality comes from the line's flag; the rims are optional.

**Independent Test**: spec US1 (tequila, triple sec and lime juice owned → Margarita Ready, salt
rim `(Optional)`).

- [x] T017 [US1] [cloud] Documents (one commit, before T018–T021): rewrite 004's FR-006 ("a line
  is optional exactly when the catalog marks it"), SC-005 ("one-line catalog change"), its
  Assumptions bullet on rims, its Out of Scope line "Any change to the catalog format", research
  R1's decision paragraph (keep the table as history), and `contracts/match-engine.md`
  (`matchContractVersion` 2; remove `policy`; `optional(line) = line.optional`; fixture format
  without `garnishesOptional`). Mark 002's `catalog-format-v2.md` status "Superseded by 008's
  catalog-format-v3.md".
- [x] T018 [US1] [cloud] Match fixture: rewrite `specs/contracts/fixtures/match/match-cases.json`
  to `matchContractVersion` 2 with v3 line shapes (`"1 oz"` → `"amount": 30, "unit": "ml"`;
  `"optional": true` where 004's rule made a line optional). Remove every `garnishesOptional`
  key. Rewrite the two `strict-policy-*` cases over a fixture recipe whose garnish is unmarked
  and rename them `unmarked-garnish-blocks` and `unmarked-garnish-owned-is-ready`. Add
  `marked-line-with-measure-is-optional` and `same-ingredient-optional-and-required-is-required`
  (research R5). 15 cases. Update `scripts/verify-match-coverage.py` if it reads the contract
  version.
- [x] T019 [P] [US1] [cloud] iOS engine: `MatchPolicy.swift` drops `garnishesOptional` and
  `default`; `isOptional(_ line:)` returns `line.optional` (keep the type as the one place both
  the engine and the label ask). `MatchEngine.swift` drops its policy parameter;
  `RecipeDetailView.swift` asks `MatchPolicy.isOptional(line)`. `MatchEngineTests.swift` runs
  every v2 case by id.
- [x] T020 [P] [US1] [cloud] Android engine: the same in `MatchPolicy.kt`, `MatchEngine.kt`,
  `RecipeDetailPresenter.kt`, `MatchEngineTest.kt`. The detail state's `optionalIds` is a set of
  ingredient ids today, so two lines of one ingredient share a label. Replace it with each line's
  own flag, as iOS does, and test a recipe with one ingredient on a required and an optional line
  on both platforms: only the optional line is labelled.
- [x] T020a [P] [US1] Both decoders: a malformed `optional` means required and is not a fault
  (O10). `CatalogLineDecoder.swift` and `CatalogRepository.kt` read only a JSON `true` as
  optional; both `line-fields-v3.json` tests expect two recipes, both Bad Optional lines required,
  and skips at indexes 2, 3 and 4.
- [x] T021 [US1] [cloud] Shipped-catalog check: a small test or script that runs the engine over
  the shipped catalog for every single-ingredient-removed pantry (each catalog ingredient owned
  except one) under 004's rule and under the flag, and asserts that only the Margarita and the
  Sidecar ever differ (research R2). Keep it as a one-off script in the PR description if it
  needs 004's removed code; otherwise as a test.
- [x] T022 [US1] [Mac] `make ios-test`. [PC] `make android-test`.

**Checkpoint**: US1 complete on both platforms.

---

## Phase 4: Foundational for US2 and US3 — the recipe-preferences store

**Purpose**: the saved data both remaining stories need. US2 needs only the unit half and US3
only the favorite half, but the store, boundary and fallback are shared, so they're built once.

- [x] T023 [cloud] `specs/contracts/diagnostics.md`: add the "Recipe preferences store failed"
  channel beside "Pantry store failed", same shape (operation, cause; no recipe names). No
  version bump (006 A8). Add the channel to `DiagnosticsClient.swift` and `Diagnostics.kt`.
- [x] T024 [P] [cloud] iOS records: `ios/HomeBar/Sources/Preferences/RecipePreferencesRecord.swift`
  with `@Model FavoriteRecord` and `@Model UnitPreferenceRecord` (data-model.md), value types
  `FavoriteValue` / `UnitPreferenceValue`, `RecipePreferencesSchemaV1` at `Schema.Version(1, 0, 0)`
  and an empty `RecipePreferencesMigrationPlan` (copy `PantryRecord.swift`'s shape).
- [x] T025 [P] [cloud] iOS store: `RecipePreferencesStore.swift`, a `@ModelActor` applying
  data-model.md's transitions (desired state, no-op writes skipped, soft delete for unfavorite,
  unknown stored unit read as absent and left alone), in its own container at
  `RecipePreferences.store` (copy `PantryStore.swift`).
- [x] T026 [cloud] iOS boundary: `RecipePreferencesClient.swift` with `favorites`, `setFavorite`,
  `unit`, `setUnit`, `observe` (an `AsyncStream` of `(favorites: Set<UUID>, unit: DisplayUnit?)`), `liveValue` (open the container; on failure report once on the new channel
  and fall back to `inMemory`, as `PantryClient.liveValue` does), `testValue` unimplemented,
  `inMemory(owner:now:)`. Owner from `OwnerIdentityClient`.
- [x] T027 [P] [cloud] Android Room: `preferences/RecipePreferencesDatabase.kt` (version 1,
  `exportSchema = false` as the pantry, file `recipe-preferences.db`) with `FavoriteEntity`
  (index `(ownerId, recipeId)`), `UnitPreferenceEntity` (index `(ownerId)`), lower-case UUID
  strings, epoch-ms timestamps, and one DAO.
- [x] T028 [P] [cloud] Android repository: `RecipePreferencesRepository.kt` (interface plus the
  Room-backed implementation applying the transitions under a `Mutex`, observe as a `StateFlow`
  that is updated with the desired state **before** the database write and put back if the write
  fails, so `CatalogPresenter`'s row heart and `RecipeDetailPresenter`'s detail heart, which are
  separate presenters on a two-pane layout, agree in the same frame; decision A29),
  `InMemoryRecipePreferencesRepository.kt`, and `FallbackRecipePreferencesRepository.kt`
  (copy `FallbackPantryRepository.kt`, reporting on the new channel).
- [x] T029 [cloud] Android wiring: build the repository once in `HomeBarApplication.kt` (owner
  from `PreferencesOwnerIdentity`) and pass it through `HomeBarGraph.kt` to `CatalogPresenter`
  and `RecipeDetailPresenter` (constructor parameters, defaulted in tests to a fake).
- [x] T030 [P] [cloud] iOS store tests: `ios/HomeBarTests/RecipePreferencesStoreTests.swift`,
  one test per row F1–F7, U1–U6, B1–B8 of `contracts/recipe-preferences.md`, each named with its
  row id.
- [x] T031 [P] [cloud] Android store tests: `preferences/RecipePreferencesRepositoryTest.kt` the
  same, plus `FakeRecipePreferencesRepository.kt` for presenter tests and a fallback test like
  `FallbackPantryRepositoryTest.kt`.
- [x] T032 [cloud] `scripts/verify-expectations.py`: read the F/U/B table in
  `specs/008-recipe-options/contracts/recipe-preferences.md` and require each row id in both
  store suites, as it does for `pantry.md`.
- [x] T033 [Mac] `make ios-project`, commit `project.pbxproj` alone, `make ios-test`.
  [PC] `make android-test`.

---

## Phase 5: User Story 2 — read a cocktail in ml, oz or parts (P2)

**Goal**: a unit control on recipe detail that sets one saved unit for every recipe.

**Independent Test**: spec US2 (Daiquiri in oz and parts; the Negroni and every card follow; remembered after
relaunch).

- [x] T034 [US2] [cloud] Copy: add `specs/008-recipe-options/contracts/copy.md` to
  `scripts/verify-copy.py`'s list; add the unit strings (`Units`, option labels and their spoken
  forms) to `ios/HomeBar/Sources/Units/UnitCopy.swift` (like `Match/MatchCopy.swift`) and
  `android/app/src/main/res/values/strings.xml` (where 004's strings live). (Favorite strings follow in T042, so put `<!-- verify-copy: not-yet-met -->`
  before copy.md's *Recipe detail: favorite* and *Recipe list* headings until then.)
- [x] T035 [P] [US2] [cloud] iOS state: in `CatalogFeature.swift` add `unit: DisplayUnit = .ml`
  to state, read by the detail and every card, actions `unitChosen(DisplayUnit)`,
  `preferencesChanged(favorites:unit:)`, `preferencesWriteFailed(...)`; start observing the
  preferences client from an `observePreferences` action sent by the view's `.task`, as
  `observePantry` is (not from `.onAppear`, which only starts the catalog load); on `unitChosen` set state at once and
  run `setUnit` in a cancellable effect with one id (`cancelInFlight: true`), reverting and reporting on
  failure.
- [x] T036 [P] [US2] [cloud] Android state: `RecipeDetailPresenter.kt` collects the repository's
  flow, exposes `unit` and `showsUnitControl` in its state and handles a `UnitChosen` event the
  same way (immediate state, latest write wins, revert on failure). `CatalogPresenter.kt` collects
  the same flow and exposes `unit` for the cards.
- [x] T037 [P] [US2] [cloud] iOS view: in `RecipeDetailView.swift` a `Picker("Units", …)` with
  `.segmented` style above the ingredient lines, shown only when `MeasureFormatter.hasVolume`;
  lines render with the chosen unit and the recipe's `base`; each line's accessibility label uses
  `MeasureFormatter.spoken` (FR-013). `CatalogListView.swift`'s cards render and speak their lines
  in that unit the same way, with no control of their own (FR-008).
- [x] T038 [P] [US2] [cloud] Android view: in `RecipeDetailUi.kt` a
  `SingleChoiceSegmentedButtonRow` with the three options and `contentDescription` /
  `stateDescription` per copy.md; same rendering and spoken text rules, on the cards in
  `CatalogUi.kt` too.
- [x] T039 [P] [US2] [cloud] iOS tests (new `CatalogUnitsTests.swift`, `MatchAccessibilityTests.swift`):
  ml before any choice; choosing oz sets state and writes once; choosing the same unit
  writes nothing; two quick choices leave the last; a failed write reverts; the unit restored from
  an observed emission; a recipe with no volume lines hides the control; spoken text for the
  Daiquiri in oz, on the detail and on its card; choosing oz on one recipe
  changes every card and the next recipe opened; parts still use each recipe's own `base`.
- [x] T040 [P] [US2] [cloud] Android tests (`RecipeDetailPresenterTest.kt`, `CatalogPresenterTest.kt`,
  `AccessibilityGateTest.kt`): the same list.
- [x] T041 [US2] [Mac] `make ios-project` for the new test file, commit it alone, `make ios-test`,
  then check US2's acceptance scenarios by hand on a
  simulator (quickstart steps 2, 3, 6). [PC] `make android-test` and the same by hand.

**Checkpoint**: US1 and US2 complete on both platforms.

---

## Phase 6: User Story 3 — keep favorite cocktails (P3)

**Goal**: hearts on detail and rows; a favorites filter on the list.

**Independent Test**: spec US3.

- [x] T042 [US3] [cloud] Favorite copy: add the recipe detail and recipe list strings from
  copy.md to `UnitCopy.swift` and `strings.xml` (`%1$s` for `<name>`) and remove both
  `verify-copy: not-yet-met` markers from T034.
- [x] T043 [P] [US3] [cloud] iOS state: `CatalogFeature.swift` gains `favorites: Set<Recipe.ID>`
  (from `preferencesChanged`) and `favoritesOnly: Bool` (false initially, never saved); actions
  `favoriteTapped(Recipe.ID)` (flip at once, `setFavorite` with the desired state in a
  cancellable effect keyed by recipe id, revert and report on failure) and
  `favoritesFilterToggled`. The visible groups (and the ungrouped list before the pantry is read)
  narrow to `favorites` when `favoritesOnly`, empty groups hidden; `showsEmptyFavorites` when
  the filter leaves nothing. When filtering hides the selected recipe, clear `selectedRecipeID` only if the detail is beside
  the list (research R7). `navigationDestination(item:)` is bound to it, so clearing it on a phone
  would close the detail under the person. Side by side exists only once PR #24 is on this branch;
  until then filtering never clears the selection.
  Next-bottle suggestions stay computed over the whole catalog.
- [x] T044 [P] [US3] [cloud] Android state: `CatalogPresenter.kt` the same (favorites from the
  repository's flow; `favoritesOnly` in `rememberRetained`, not saved across process death);
  `RecipeDetailPresenter.kt` exposes `isFavorite` and a `FavoriteTapped` event.
- [x] T045 [P] [US3] [cloud] iOS views: heart button in `RecipeDetailView`'s toolbar (`heart` /
  `heart.fill`, labels and `.isSelected` per copy.md); a heart drawn on each card in
  `CatalogListView.swift`, its label naming the recipe. The card is one `Button` whose label
  ignores its children for accessibility, so the heart is a second button laid over the card's top
  trailing corner (`ZStack` or `.overlay` on the card button), never inside its label, with space
  reserved so a long name doesn't run under it;
  a `Favorites` toggle in the list toolbar; the empty-favorites note in place of the list. If PR
  #18's recipe card is on the branch by now, put the row heart on that card, under the same rule.
- [x] T046 [P] [US3] [cloud] Android views: `TopAppBar` action on recipe detail
  (`Icons.Filled.Favorite` / `Icons.Outlined.FavoriteBorder`, 48 dp target, `stateDescription`);
  an `IconButton` drawn on each card in `CatalogUi.kt`, placed over the card in a `Box` and not
  inside it, because the card's `clearAndSetSemantics` would hide it from TalkBack; a
  `FilterChip` or toggle action labelled `Favorites` in the list's top bar; the empty note. Same
  #18 rule as T045.
- [x] T047 [P] [US3] [cloud] iOS tests (new `CatalogFavoritesTests.swift`): favorite from row and from
  detail both update `favorites` at once and write once; tapping twice quickly leaves the last
  state; failed write reverts; filter narrows each group in 004's order and hides empty groups;
  filter before the pantry is read narrows the ungrouped list; filter with no favorites shows
  the empty note; unfavoriting the selected recipe with the filter on keeps the selection when the detail is a
  screen of its own; if #24 is on the branch, side by side it clears, as does turning the filter
  on with a non-favorite selected; each card's heart is its own accessibility element, named for
  its recipe; next bottles unchanged by the filter;
  filter off after a fresh store (not restored).
- [x] T048 [P] [US3] [cloud] Android tests (`CatalogPresenterTest.kt`,
  `RecipeDetailPresenterTest.kt`, `AccessibilityGateTest.kt`): the same list, plus the detail
  heart's `Favorite` / `Not a favorite` state, which `verify-copy` can't check.
- [x] T049 [US3] [Mac] `make ios-project`, commit it alone, `make ios-test` and quickstart steps 4–6 by hand. [PC] the same.

**Checkpoint**: all three stories complete on both platforms.

---

## Phase 7: Polish and merge gates

- [x] T050 [cloud] Screenshot scenarios: add `recipe-detail-oz`, `recipe-detail-parts`,
  `recipe-list-favorites` and `recipe-list-favorites-empty` to
  `specs/contracts/screenshots/scenarios.json`. Seeding them needs the new keys in research R10,
  and 005 makes a new key a version bump, so in one change move `schemaVersion` to 3 in the file,
  005's `contracts/scenarios.md`, both readers (`Scenario.swift`, `Scenario.kt`) and
  `scripts/verify-screenshot-scenarios.py`, with both `ScenarioLoader`s supplying an in-memory
  preferences store. Version 2 files are then refused; update the reader tests to say so.
- [x] T051 [Mac] `make ios-screenshots`, `make screenshots-copy PLATFORM=ios`; commit
  `docs/screenshots/` for the new scenarios and every recipe list and detail scenario.
- [x] T052 [PC] `make android-screenshots`, `make screenshots-copy PLATFORM=android`; commit.
- [x] T053 [cloud] `docs/reference-slice.md`: one line naming the recipe-preferences store as the
  second instance of the pantry store's pattern.
- [x] T054 [cloud] Re-read spec.md against what was built (gate 4); fix any gap in the spec, in its
  own commit, and record it in decisions.md.
- [ ] T055 [cloud] The PR's Catalog parity and Lint jobs pass; update the PR description
  with what was checked on which machine.
- [ ] T056 [Mac] [PC] VoiceOver and TalkBack pass over recipe detail (oz and parts) and the
  list's hearts and filter (SC-006).

## Phase 8: Review fixes (PR #58 review, 2026-12-24)

Each fix lands in its own commit, and the session that makes it comments on PR #58 with the
commit's sha.

- [x] T058 [cloud] Spec agreement: spec and plan headers, contract statuses, US1 scenario 3 and
  its edge case (label whatever the pantry state), FR-017's announcement, and
  `recipe-preferences.md` row U7.
- [x] T059 [Mac] iOS unit control titles grow with Dynamic Type (`UnitControl` in
  `RecipeDetailView.swift`).
- [x] T060 [Mac] [PC] `(Optional)` shown and spoken on recipe detail while the pantry is unread,
  with a test on each platform.
- [x] T061 [Mac] [PC] U7 on both stores: iOS already revives, so it adds the store test; Android
  reads and revives the owner's unit record whatever its `deletedAt`, with the store test.
- [x] T062 [Mac] iOS `observe()` leaves no observer behind when the stream ends before
  `subscribe` runs.
- [x] T063 [Mac] iOS announces the empty favorites note when it appears (FR-017), matching
  Android's live region, with a test in `FavoritesAccessibilityTests`.

## Phase 9: Default unit (stack review, 2026-12-24)

O11 replaces the ml default that T035, T036, T039 and T040 describe.

- [x] T064 [Mac] [PC] Show oz until a unit is chosen, from one named default per platform, with the
  state, screen-reader and store tests (U2, U5) to match.
- [x] T065 [cloud] Replace the `recipe-detail-oz` screenshot scenario (T050) with `recipe-detail-ml`: with oz as
  the default, it no longer showed a choice.
- [x] T066 [Mac] [PC] Retake every screenshot that shows a measure.

## Phase 10: Keep a choice that can't be saved (#79)

O12 replaces the revert that T028, T035, T036, T039, T043, T044, T047 and T048 describe. The work is
specified in `specs/011-keep-unsaved-choice/`.

- [x] T067 [Mac] iOS: a failed save keeps the unit or favorite shown, and later emissions leave it alone,
  with the state tests (011 T002, T004, T005, T007, T008).
- [x] T068 [PC] Android: the repository keeps a failed change shown, also when the store can't be read,
  with the repository and presenter tests (011 T003, T006, T009).

---

## Dependencies and order

- T002 (constitution amendment) gates merging, not starting.
- Phase 2 blocks everything. T004–T006 before T007–T010; T011 before T012–T013; T012–T014
  before T015.
- Phase 3 (US1) needs Phase 2 only.
- Phase 4 needs Phase 2; it does not need US1.
- Phase 5 (US2) needs Phase 4's unit half; Phase 6 (US3) needs Phase 4's favorite half. US2 and
  US3 can be built in parallel after Phase 4, in different sessions, but both edit
  `CatalogFeature.swift`, so on iOS do them one after the other.
- Phase 7 after the stories it covers.

## Parallel examples

- After T006: T007 + T008 (decoders), then T009 + T010 (decoder tests).
- After T011: T012 + T013 (formatters).
- Phase 4: T024 + T025 + T027 + T028, then T030 + T031.

## Implementation strategy

MVP is Phase 2 + US1: catalog v3 and optional flags, no new UI. Then the store, then US2, then
US3. Each phase ends with both platforms green, so the branch can stop after any story and still
merge (US3 cuttable, spec Out of Scope permitting).
