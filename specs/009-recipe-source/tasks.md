# Tasks: Recipe Source

**Input**: Design documents from `/specs/009-recipe-source/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md,
contracts/catalog-format-v3-source.md, contracts/copy.md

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

**Baseline**: this branch, `009-recipe-source`, which is `008-recipe-options` (PR #51) plus the
spec commits. Merge, never rebase or force-push.

---

## Phase 1: Setup

- [ ] T001 [cloud] Bring the branch up to date: `git fetch origin`, merge `origin/008-recipe-options`
  (or `origin/main` if #51 has merged). Confirm `.specify/feature.json` points at
  `specs/009-recipe-source`.
- [ ] T002 [cloud] **Version check (decision A1).** Look at `main`'s
  `ios/HomeBar/Sources/Catalog/CatalogClient.swift`: if it already accepts `schemaVersion` 3,
  this feature is **format 4**. Then, in every task below, read "v3" as "v4": decoders accept 4
  only and refuse 1, 2 and 3; every fixture moves to 4; `unknown-schema-version.json`'s sentinel
  must be none of 1–4; add `v3-document.json` (a valid v3 document without `source`, expected
  error state) beside `v2-document.json`; and write the version line at the top of
  `contracts/catalog-format-v3-source.md` as settled, in a spec commit. If `main` reads only 2,
  carry on at v3, and do this feature's catalog work **after** 008's T004–T010 on the same
  branch, before anything merges.
- [ ] T003 [cloud] Run the cloud gates once before any edit and record that they pass:
  `make verify-catalog verify-references verify-expectations verify-match-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios`.

---

## Phase 2: Foundational — format, decoders, catalog (US2)

- [ ] T004 [cloud] [US2] Gates first. `scripts/verify-references.py`: for each catalog copy, fail
  (naming the recipes) when a recipe has no `source` object or a blank `source.name`; when two
  source names are equal after `strip().lower()` (collapse internal runs of whitespace too) but
  not equal as written; when recipes with the same source name have different `edition` values
  (absent counts as a value); when `source` has a key other than `name`, `edition`,
  `collection`. `scripts/verify-rule-coverage.py`: add
  `specs/009-recipe-source/contracts/catalog-format-v3-source.md` to the contracts it reads.
  `scripts/verify-copy.py`: add `specs/009-recipe-source/contracts/copy.md` to `COPY_FILES`.
- [ ] T005 [cloud] [US2] Fixtures: add `"source": { "name": "HomeBar" }` to every recipe in every
  catalog fixture under `specs/contracts/fixtures/` that is at the current format version
  (008's 12 rewritten plus `line-fields-v3.json`), so each asserts exactly what it did. In
  `valid-minimal.json` give the second recipe `{ "name": "IBA Official Cocktails", "edition":
  "2023", "collection": "The Unforgettables" }`. Leave `v1-document.json`, `v2-document.json`
  and `not-json.json` alone.
- [ ] T006 [cloud] [US2] New fixture `specs/contracts/fixtures/source-fields.json`, exactly as the
  contract's *New* table says (seven recipes, two load, five expected `field` lists). Add its
  row to `specs/contracts/expectations.md`.
- [ ] T007 [cloud] [US2] Shipped catalog: write `scripts/add-recipe-source.py` (one-off; reads a
  catalog, adds `"source": {"name": "HomeBar"}` to every recipe immediately after `descriptor`,
  writes it back with the file's existing indentation and key order). Run it on
  `ios/HomeBar/Resources/catalog.json`, copy the result to
  `android/app/src/main/assets/catalog.json`, then `make verify-catalog verify-references`.
- [ ] T008 [P] [cloud] [US2] iOS decoder. In `ios/HomeBar/Sources/Catalog/Recipe.swift` add
  `struct RecipeSource: Equatable, Sendable { let name: String; let edition: String?; let
  collection: String? }` and `let source: RecipeSource` on `Recipe`. In `CatalogClient.swift`,
  in the recipe pass, read `source`: not a dictionary → fault `source` and skip nested checks;
  else `name` must be a non-blank `String` (fault `source.name`); `edition` and `collection`
  each absent/`NSNull` → nil, else must be a non-blank `String` (fault `source.edition` /
  `source.collection`). Use the existing blank-string helper. Faults join the recipe's sorted
  `field` list. Fix every compile site that builds a `Recipe` (previews, `ScenarioLoader`, test
  builders) with `RecipeSource(name: "HomeBar", edition: nil, collection: nil)`.
- [ ] T009 [P] [cloud] [US2] Android decoder. The same in
  `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` (`data class RecipeSource(val name:
  String, val edition: String?, val collection: String?)`, `val source: RecipeSource` on `Recipe`)
  and `CatalogRepository.kt` (`source` not a `JsonObject` → `source`; `JsonNull` or absent means
  none for the optional two; a non-string primitive is a fault). Fix every construction site.
- [ ] T010 [P] [cloud] [US2] iOS tests. `ios/HomeBarTests/CatalogClientTests.swift`: decode
  `source-fields.json` and assert two loaded recipes with the expected sources and the five skip
  `field` lists in order; assert every recipe of the shipped catalog decodes with source name
  `HomeBar`. `CatalogFeatureTests.swift`: a state-layer test loading `source-fields.json` through
  the shared catalog load (name the fixture in the test, as `verify-expectations` requires),
  asserting two recipes listed and five skips reported once each.
- [ ] T011 [P] [cloud] [US2] Android tests. The same in `CatalogRepositoryTest.kt` and
  `CatalogPresenterTest.kt`.

**Checkpoint**: `make verify-catalog verify-references verify-expectations verify-rule-coverage`
pass in the cloud. Code compiles on both platforms (checked on Mac and PC in Phase 4).

---

## Phase 3: User Story 1 — see where a recipe comes from (P1)

- [ ] T012 [P] [cloud] [US1] iOS formatter and copy. In `ios/HomeBar/Sources/Ingredients/Copy.swift`
  add `enum Source { static let label = "Source" }` under `Copy`. In `Recipe.swift` add to
  `RecipeSource`: `var displayText: String` → `"\(Copy.Source.label): \(name)"` + `" (\(edition))"`
  if present + `" · \(collection)"` if present (U+00B7 with a space either side); `var spokenText:
  String` → `"\(Copy.Source.label), \(name)"` + `", \(edition)"` + `", \(collection)"`, each if
  present.
- [ ] T013 [P] [cloud] [US1] iOS formatter tests: in `CatalogClientTests.swift`, a separate
  `@Suite("RecipeSource")` asserting the four rows of `contracts/copy.md` (visible and spoken).
- [ ] T014 [P] [cloud] [US1] Android formatter and copy. In `res/values/strings.xml` add
  `<string name="recipe_detail_source_label">Source</string>`. In `Recipe.kt` add
  `fun RecipeSource.displayText(label: String): String` and `fun RecipeSource.spokenText(label:
  String): String`, building the same strings as T012.
- [ ] T015 [P] [cloud] [US1] Android formatter tests: new
  `android/app/src/test/kotlin/com/homebar/catalog/RecipeSourceTest.kt` with the four rows.
- [ ] T016 [P] [cloud] [US1] iOS view. In `ios/HomeBar/Sources/Catalog/RecipeDetailView.swift`,
  after the Steps section (or the Ingredients section when there are no steps), add
  `Text(recipe.source.displayText).font(.footnote).foregroundStyle(.secondary)
  .frame(maxWidth: .infinity, alignment: .leading).fixedSize(horizontal: false, vertical: true)
  .accessibilityLabel(recipe.source.spokenText)`, inside the same `VStack` so it scrolls with the
  content and keeps its spacing. No heading. Update the doc comment at the top of the file that
  lists the elements in reading order.
- [ ] T017 [P] [cloud] [US1] Android view. In `RecipeDetailUi.kt`, the same position: a `Text`
  with `MaterialTheme.typography.bodySmall`, color `onSurfaceVariant`, and
  `Modifier.semantics { contentDescription = spoken }` where `spoken` is
  `recipe.source.spokenText(stringResource(R.string.recipe_detail_source_label))`. Update the KDoc
  listing elements in reading order.
- [ ] T018 [P] [cloud] [US1] Detail state tests: `CatalogFeatureTests.swift` and
  `RecipeDetailPresenterTest.kt` each assert that selecting a recipe from `valid-minimal.json`
  puts that recipe, with its full source, in detail state (no new state field; the test pins
  that the source reaches the screen's state).

**Checkpoint**: all cloud gates pass, including `verify-copy`.

---

## Phase 4: Verify on devices, docs, screenshots

- [ ] T019 [Mac] `make ios-test` and `make ios-test-turkish`; fix anything red. By hand, the iOS
  half of `quickstart.md` (end of Daiquiri and Old Fashioned, VoiceOver, largest text size,
  two-pane).
- [ ] T020 [PC] `make android-test`; the Android half of `quickstart.md` (TalkBack, font scale,
  unfolded).
- [ ] T021 [Mac] [PC] Screenshots: re-render the Old Fashioned detail scenario on each platform
  (`make ios-screenshots`, `make android-screenshots`), check the new last line, copy with
  `make screenshots-copy`.
- [ ] T022 [cloud] Spec commit: if implementation changed anything the spec says (copy, fault
  paths, placement), update the spec, contracts and decisions to match (gate 4). Tick
  `checklists/requirements.md`.

---

## Dependencies

- T002 decides the version for everything after it.
- T004–T007 before T008–T011 (gates and fixtures define what the decoders must do).
- T008/T009 before T012–T018 (the view needs `recipe.source`).
- Phase 4 needs Phases 2 and 3.
- iOS and Android tasks marked [P] are independent of each other.

## Not in this feature

Setting IBA sources on drinks (issue #50), any list or card change, links, filtering by source.
