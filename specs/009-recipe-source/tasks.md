# Tasks: Recipe Source

**Input**: Design documents from `/specs/009-recipe-source/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md,
contracts/catalog-format-v4.md, contracts/copy.md

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable on both
platforms; the catalog fixtures must pass on both (merge gate 2's catalog analogue,
`specs/contracts/expectations.md`).

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: Can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 (see the source) / US2 (the catalog can't ship without one)
- **Machine tags**: **[cloud]** code and document edits (any session), **[Mac]** needs Xcode or
  the iOS simulator, **[PC]** needs the Android SDK or emulator.

**Commit discipline**: a spec edit is a separate commit, never a side effect of a task
(Principle I). If the spec turns out to be wrong while building, stop and ask, then change the
spec where the problem was found.

**Baseline**: `009-recipe-source`, which is `main` plus the spec commits. Merge, never rebase or
force-push.

**Pull requests** (plan, *Pull requests*): Phases 1 and 2 are the format PR, Phases 3 and 4 the
source line PR. Each has its own issue and branch, stacked in that order on `009-recipe-source`.

---

## Phase 1: Setup

- [X] T001 [cloud] Bring the branch up to date: `git fetch origin`, merge `origin/main`. Do **not**
  merge `origin/008-recipe-options`: #51 was closed and that branch is superseded. Confirm `.specify/feature.json` points at
  `specs/009-recipe-source`.
- [X] T002 [cloud] **Version check.** This feature is catalog **format 4** (decision A1). Confirm
  `main` still reads `schemaVersion` 3 in `CatalogClient.swift` and `CatalogRepository.kt`. If
  something else has taken 4, stop and ask.
- [X] T003 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios`,
  and `make lint` where the linters are installed.

---

## Phase 2: Foundational — format, decoders, catalog (US2)

- [X] T004 [cloud] [US2] Gates first. `scripts/verify-references.py`: expect `schemaVersion` 4 (it is
  hardcoded to 3 in `check`); accept optional catalog paths as arguments, inside or outside the
  repo, defaulting to the two shipped copies (today arguments are ignored); and for each catalog copy, fail
  (naming the recipes) when a recipe has no `source` object or a blank `source.name`; when two
  source names are equal after `strip().lower()` (collapse internal runs of whitespace too) but
  not equal as written; when recipes with the same source name have different `edition` values
  (absent counts as a value); when `source` has a key other than `name`, `edition`,
  `collection`. After T007, run it on a scratch copy broken once for each of these rules and record
  in the PR that each run fails and names the recipes. `scripts/verify-rule-coverage.py`: add
  `specs/009-recipe-source/contracts/catalog-format-v4.md` to the contracts it reads.
- [X] T005 [cloud] [US2] Fixtures: move the 12 catalog fixtures under `specs/contracts/fixtures/` that
  are at `schemaVersion` 3 to 4, and add `"source": { "name": "HomeBar" }` to every recipe in them
  (11 have recipes; `empty-catalog.json` has none), so each asserts exactly what it did. In
  `valid-minimal.json` give the second recipe `{ "name": "IBA Official Cocktails", "edition":
  "2023", "collection": "The Unforgettables" }`. Leave `v1-document.json`, `v2-document.json`,
  `unknown-schema-version.json` (99) and `not-json.json` alone. Leave `scenarios.json` at 3: its
  `schemaVersion` belongs to a different format.
- [X] T006 [cloud] [US2] New fixtures in `specs/contracts/fixtures/`, exactly as the contract's *New*
  table says: `source-fields.json` (seven recipes, two load, five expected `field` lists) and
  `v3-document.json` (a valid v3 document without `source`, refused). In
  `specs/contracts/expectations.md`: add both fixtures' rows and per-fixture detail; add the four
  source faults to the *`field` names a path* table; add `source` (then `name`, `edition`,
  `collection`) after `descriptor` in *Validation order*; and add the source line to *Assistive
  technology structure* as one element reading `"Source, <name>, <edition>, <collection>"`, last on
  detail and absent from cards.
- [X] T007 [cloud] [US2] Shipped catalog: write `scripts/add-recipe-source.py` (one-off; reads a
  v3 catalog, sets `schemaVersion` to 4, adds `"source": {"name": "HomeBar"}` to every recipe
  immediately after `descriptor`, and writes it back with `indent=2`, `ensure_ascii=False` and a
  final newline, which reproduces the file's current formatting exactly). Run it on
  `ios/HomeBar/Resources/catalog.json`, copy the result to
  `android/app/src/main/assets/catalog.json`, then `make verify-catalog verify-references`.
- [X] T008 [P] [cloud] [US2] iOS decoder. Set `supportedSchemaVersion` to 4 and update the comments
  that cite v3. In `ios/HomeBar/Sources/Catalog/Recipe.swift` add
  `struct RecipeSource: Equatable, Sendable { let name: String; let edition: String?; let
  collection: String? }` and `let source: RecipeSource` on `Recipe`. In `CatalogClient.swift`,
  in the recipe pass, read `source`: not a dictionary → fault `source` and skip nested checks;
  else `name` must be a non-blank `String` (fault `source.name`); `edition` and `collection`
  each absent/`NSNull` → nil, else must be a non-blank `String` (fault `source.edition` /
  `source.collection`). Use the existing blank-string helper. Faults join the recipe's sorted
  `field` list. Fix every site that builds a `Recipe` (the two `RecipeDetailView` previews,
  `MatchEngineTests`, `MatchAccessibilityTests`) with `RecipeSource(name: "HomeBar", edition: nil, collection: nil)`.
- [X] T009 [P] [cloud] [US2] Android decoder. The same, including the version, in
  `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` (`data class RecipeSource(val name:
  String, val edition: String?, val collection: String?)`, `val source: RecipeSource` on `Recipe`)
  and `CatalogRepository.kt` (`source` not a `JsonObject` → `source`; `JsonNull` or absent means
  none for the optional two; a non-string primitive is a fault). Fix every construction site (the `CatalogUi` and
  `RecipeDetailUi` previews, `MatchEngineTest`, `CatalogListPositionTest`, `AccessibilityGateTest`).
- [X] T010 [P] [cloud] [US2] iOS tests. `ios/HomeBarTests/CatalogClientTests.swift`: decode
  `source-fields.json` and assert two loaded recipes with the expected sources and the five skip
  `field` lists in order; assert every recipe of the shipped catalog decodes with source name
  `HomeBar`. `CatalogFeatureTests.swift`: a state-layer test loading `source-fields.json` through
  the shared catalog load (name the fixture in the test, as `verify-expectations` requires),
  asserting two recipes listed and five skips reported once each. In both files, add
  `v3-document.json` beside the `v2-document.json` tests: refused, error state. Move the inline
  document in `CatalogLineDecoderTests.swift` to version 4 with a `source`.
- [X] T011 [P] [cloud] [US2] Android tests. The same in `CatalogRepositoryTest.kt` and
  `CatalogPresenterTest.kt`. Move the inline documents to version 4, with a `source` on each valid
  recipe, in `CatalogRepositoryTest.kt`, `RecipeDetailPresenterTest.kt` and
  `TopLevelNavigationTest.kt`; `ingredients/IngredientsPresenterTest.kt` has no recipes and needs
  only the version.

**Checkpoint (format PR)**: every cloud gate passes, and CI's lint and test jobs pass on both
platforms. Nothing on screen has changed, so no screenshots.

---

## Phase 3: User Story 1 — see where a recipe comes from (P1)

- [X] T012 [P] [cloud] [US1] iOS formatter and copy. In `ios/HomeBar/Sources/Ingredients/Copy.swift`
  add `enum Source { static let label = "Source" }` under `Copy`. In `scripts/verify-copy.py` add
  `specs/009-recipe-source/contracts/copy.md` to `COPY_FILES` (it passes once T014 is in too). In `Recipe.swift` add to
  `RecipeSource`: `var displayText: String` → `"\(Copy.Source.label): \(name)"` + `" (\(edition))"`
  if present + `" · \(collection)"` if present (U+00B7 with a space either side); `var spokenText:
  String` → `"\(Copy.Source.label), \(name)"` + `", \(edition)"` + `", \(collection)"`, each if
  present.
- [X] T013 [P] [cloud] [US1] iOS formatter tests: in `CatalogClientTests.swift`, a separate
  `@Suite("RecipeSource")` asserting the four rows of `contracts/copy.md` (visible and spoken).
- [X] T014 [P] [cloud] [US1] Android formatter and copy. In `res/values/strings.xml` add
  `<string name="recipe_detail_source_label">Source</string>`. In `Recipe.kt` add
  `fun RecipeSource.displayText(label: String): String` and `fun RecipeSource.spokenText(label:
  String): String`, building the same strings as T012.
- [X] T015 [P] [cloud] [US1] Android formatter tests: new
  `android/app/src/test/kotlin/com/homebar/catalog/RecipeSourceTest.kt` with the four rows.
- [X] T016 [P] [cloud] [US1] iOS view. In `ios/HomeBar/Sources/Catalog/RecipeDetailView.swift`,
  after the Steps section (or the Ingredients section when there are no steps), add
  `Text(recipe.source.displayText).font(.footnote).foregroundStyle(.secondary)
  .frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
  .accessibilityLabel(recipe.source.spokenText)`, inside the same `VStack` so it scrolls with the
  content and keeps its spacing. No heading. Update the doc comment at the top of the file that
  lists the elements in reading order.
- [X] T017 [P] [cloud] [US1] Android view. In `RecipeDetailUi.kt`, the same position: a `Text`
  with `MaterialTheme.typography.bodySmall`, color `onSurfaceVariant`, and
  `Modifier.semantics { contentDescription = spoken }` where `spoken` is
  `recipe.source.spokenText(stringResource(R.string.recipe_detail_source_label))`. Update the KDoc
  listing elements in reading order.
- [X] T018 [P] [cloud] [US1] Detail state tests: `CatalogFeatureTests.swift` and
  `RecipeDetailPresenterTest.kt` each assert that selecting a recipe from `valid-minimal.json`
  puts that recipe, with its full source, in detail state (no new state field; the test pins
  that the source reaches the screen's state).
- [X] T023 [P] [cloud] [US1] Accessibility tests, in `ios/HomeBarTests/FavoritesAccessibilityTests.swift`
  (an extension of `MatchAccessibilityTests`, whose own file is near its length limit)
  and `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt`. On each: the source is
  one element labelled `Source, HomeBar`, with no action; it is the last element of detail for a
  recipe with steps (Daiquiri) and one without (Old Fashioned); a recipe with all three source
  fields is read as the last row of `contracts/copy.md`; and no element of the recipe list mentions
  the source (FR-006, FR-007, FR-008).

**Checkpoint**: all cloud gates pass, including `verify-copy`.

---

## Phase 3b: `source` becomes optional (O6, 2026-12-25)

These change what T004 to T017 built. Where they differ, these win.

- [X] T024 [Mac] [US2] Format PR, shared and iOS: `verify-references.py` accepts a recipe whose
  `source` is absent or `null` and keeps every other source rule; `source-fields.json` loads three
  recipes and skips four, with `expectations.md` to match; `Recipe.source` is `RecipeSource?`; the
  iOS decoder and its tests cover absent and `null`.
- [X] T025 [PC] [US2] Format PR, Android: `Recipe.source` is `RecipeSource?`; decoder and tests as T024.
- [X] T026 [Mac] [PC] [US1] Source line PR, both platforms: no source, no line and no gap; an
  accessibility test that such a recipe's detail has no element mentioning the source.
- [X] T027 [Mac] [US2] Format PR, shared and iOS: the optional `source.url` (O7). Build check,
  fixture and `expectations.md`; the iOS decoder, with a test of every case in the contract's table.
- [X] T028 [PC] [US2] Format PR, Android: decoder and tests as T027.
- [X] T029 [Mac] [PC] [US1] Source line PR, both platforms: FR-009. State-layer tests that the tap
  opens the recipe's address through the injected opener, and that a recipe with no `url`
  opens nothing; accessibility tests that a linked line is one element with the same words and an
  action, announced as a link, and that a plain one has no action.

---

## Phase 4: Verify on devices, docs, screenshots

- [ ] T019 [Mac] `make ios-test` and `make ios-test-turkish`; fix anything red. By hand, the iOS
  half of `quickstart.md` (end of Daiquiri and Old Fashioned, VoiceOver, largest text size,
  two-pane).
- [ ] T020 [PC] `make android-test`; the Android half of `quickstart.md` (TalkBack, font scale,
  unfolded).
- [X] T021 [Mac] [PC] Screenshots: re-render all four recipe-detail scenarios (`recipe-detail`,
  `-matched`, `-ml`, `-parts`) at both sizes on each platform (`make ios-screenshots`,
  `make android-screenshots`), check the new last line wherever the image reaches the end of the
  recipe, and copy with `make screenshots-copy`. Then `make ios-screenshots-duo` for the three
  iPhone Duo detail shots.
- [ ] T022 [cloud] Spec commit: if implementation changed anything the spec says (copy, fault
  paths, placement), update the spec, contracts and decisions to match (gate 4). Tick
  `checklists/requirements.md`.

---

## Dependencies

- T002 (a check) before everything after it.
- T004–T007 before T008–T011 (gates and fixtures define what the decoders must do).
- T008/T009 before T012–T018 (the view needs `recipe.source`); T012–T017 before T023.
- Phase 4 needs Phases 2 and 3.
- iOS and Android tasks marked [P] are independent of each other.

## Not in this feature

Setting IBA sources on drinks (issue #50), any list or card change, links, filtering by source.
