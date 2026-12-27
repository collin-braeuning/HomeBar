# Tasks: Ingredient Catalog & Pantry

**Input**: Design documents from `/specs/002-ingredient-pantry/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: REQUIRED. Constitution Principle V makes state-layer tests non-negotiable, and merge
gate 1 blocks any change whose state transitions lack a passing test. Test tasks below are not
optional.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: US1 / US2 / US3, mapping to the user stories in spec.md

**Parallelism note**: iOS and Android tasks touch disjoint trees and separate toolchains, so
same-numbered pairs are almost always parallelizable. The binding constraint is usually one
person, not the dependency graph.

**Build protocol**: automated checks run through the `Makefile`, never bare `xcodebuild` or
`./gradlew`. App builds, installs, and simulator or emulator runs are done from the Xcode and
Android Studio GUIs.

**Commit discipline** (constitution v3.0.0, merge gate 7): this feature's spec and
implementation share one pull request. Every commit touching `specs/` MUST land before any
commit touching a platform tree, and no commit may touch both. The spec commits are already in
place; from Phase 1 onward, a spec correction discovered during implementation needs its own
commit *and* a note in the pull request explaining why it was not knowable earlier — Principle I
still forbids revising a spec to describe code already built.

---

## Phase 0: Preparatory — contract relocation (decision required)

**Purpose**: Put the shared contracts where the constitution says they belong, before two
features share them. Research [R2](./research.md#r2--where-the-contracts-live).

**⚠️ GATE**: This phase is a **separate commit landed before T005**. The constitution reserves
contract changes for deliberate, standalone acts, and a path move is a contract change — so it
was raised for decision rather than bundled. **Approved 2026-12-16**: `specs/` is the correct
home. This phase is unconditional, and every `specs/contracts/...` path below is the real
destination.

- [X] T001 `git mv specs/001-recipe-catalog-browsing/contracts specs/contracts`. Content unchanged — this is a pure move.
- [X] T002 Update the hardcoded fixture paths in `ios/HomeBarTests/FixtureLoader.swift`, `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`, and the `EXPECTATIONS` constant in `scripts/verify-expectations.py`.
- [X] T003 Update every link to the moved files in `specs/001-recipe-catalog-browsing/spec.md`, `plan.md`, `data-model.md`, `tasks.md`, and `checklists/requirements.md`, plus the three contract documents under `specs/002-ingredient-pantry/contracts/`.
- [X] T004 Run `make test`. Everything must pass with zero behavioural change; a move that alters a result is not a move. Commit alone, with a message stating it is a relocation and why.

**Checkpoint**: contracts live at `specs/contracts/`, all gates green, nothing else touched.

---

## Phase 1: Setup — the version 2 catalog and its gates

**Purpose**: Author the data and stand up the checks before any code reads it. Mirrors how 001
sequenced T001–T006, deliberately.

- [X] T005 Extract the distinct ingredient set from `ios/HomeBar/Resources/recipes.json` into a working list, assigning each a UUID and one of the eight categories in `data-model.md`. Record the count; it becomes an asserted expectation later.
- [X] T006 Extend that list to the ~60–80 entry curated superset permitted by FR-029 — common home-bar bottles no current recipe uses. Keep the superset defensible: every addition should be something a person plausibly owns, not padding.
- [X] T007 Author `ios/HomeBar/Resources/catalog.json` at `schemaVersion: 2` per `contracts/catalog-format-v2.md`: the `ingredients` array from T006, and the existing 24 recipes with their lines rewritten to `{ ingredientId, measure }`. Preserve every existing recipe `id`, `updatedAt`, `deletedAt`, `ownerId`, step order, and null measure exactly — a recipe must not change because its storage did.
- [X] T008 `git rm ios/HomeBar/Resources/recipes.json`. The old name is now a lie about the file's contents.
- [X] T009 Copy `ios/HomeBar/Resources/catalog.json` byte-for-byte to `android/app/src/main/assets/catalog.json` and remove the old Android copy.
- [X] T010 Update the `verify-catalog` target in `/Makefile` for the new filenames.
- [X] T011 Write `scripts/verify-references.py` implementing the four build-time assertions in `contracts/catalog-format-v2.md#referential-integrity-fr-021`: no dangling reference, no duplicate `id`, no duplicate `name` after the `contracts/filtering.md` normalisation, no category outside the eight. It MUST NOT fail on an unreferenced ingredient (FR-029).
- [X] T012 Add a `verify-references` target to `/Makefile` and make it a prerequisite of `test`.
- [X] T013 Prove T011 fails on each of its four conditions, one at a time, restoring between: point a line at a random UUID; duplicate an `id`; add `Bourbon` twice differing only in case; set a ninth category. A gate nobody has seen fail is not known to work.
- [X] T014 [P] Rewrite the five existing fixtures under `specs/contracts/fixtures/` to version 2, preserving exactly which behaviour each asserts. Change `unknown-schema-version.json`'s sentinel to a value no reader knows — it must not become `1`, which is now a separately tested refused version.
- [X] T015 [P] Author the five new fixtures in `contracts/catalog-format-v2.md#new`: `v1-document.json`, `dangling-reference.json`, `malformed-ingredient.json`, `unreferenced-ingredient.json`, `empty-ingredients.json`.
- [X] T016 [P] Author `specs/contracts/fixtures/filter-cases.json` — the eleven-ingredient catalog and all twenty-six cases in `contracts/filtering.md#fixtures`, including the pantry state each owned-only case assumes. `Weißbier`, `Rakı` and `Rødgrød Cordial` are regression tests for three separately measured failure modes, not padding; none is optional.
- [X] T017 *(done at the end of Phase 2, as planned.)* Extend `scripts/verify-expectations.py` to cover the new fixture rows and the `contracts/pantry.md` expectation table, and to read its suite list from more than the two catalog test files it names today. It cannot land in Phase 1: the script asserts that every fixture has a state-layer test, and those tests do not exist until Phase 2, so landing it here would mean a gate red for the whole of Phase 2 on both platforms.
- [X] T017a Write `scripts/verify-commit-order.py` enforcing **merge gate 7** from constitution v3.0.0: across the commits this branch adds to `main`, no commit may touch both `specs/` and a platform tree (`ios/`, `android/`, `scripts/`, `Makefile`), and every commit touching `specs/` must precede every commit that does not. Add a `verify-commit-order` target to `/Makefile` and wire it into CI, not into `test` — it is a property of a branch, not of a working tree, so running it from a developer's checkout mid-feature would fail by design.
- [X] T017b Prove T017a fails: create a throwaway commit mixing a `specs/` edit with an `ios/` edit, confirm non-zero exit naming the commit, then drop it. Gate 7 exists because commit order is now the only evidence the spec was not retrofitted; a gate nobody has seen fail is not known to work. **Note for whoever maintains this**: a squash merge destroys the history this gate reads, which is why v3.0.0 records merge commits as a requirement rather than a preference.

**Checkpoint**: `make verify-catalog verify-references verify-commit-order` green. **Nothing compiles** — `catalog.json` exists, `recipes.json` is gone, and no decoder understands version 2. This broken state is anticipated and is repaired by Phase 2 on each platform.

*Recorded at completion*: 76 ingredients (47 referenced, 29 superset), 24 recipes, every line verified to render byte-identically to its v1 text before the file was written. T017 moved to Phase 2 — see its note.

---

## Phase 2: Foundational — version 2 decode on both platforms

**Purpose**: Stage 1 of the plan. After this phase the app does exactly what it does today, on a
v2 format. Nothing new is visible and everything still works.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete on its platform.

### iOS

- [X] T018 [P] Define `Ingredient` and `IngredientCategory` in `ios/HomeBar/Sources/Ingredients/Ingredient.swift` and `IngredientCategory.swift` per `data-model.md`. `IngredientCategory` decodes only the eight known values and fails on anything else — it MUST NOT coerce to `other`.
- [X] T019 Change `ios/HomeBar/Sources/Catalog/Recipe.swift`: `IngredientEntry` becomes `RecipeIngredientLine` carrying `ingredientId` and `measure`.
- [X] T020 Extend `CatalogLoadResult` in `ios/HomeBar/Sources/Catalog/CatalogLoadResult.swift` to carry loaded ingredients and ingredient skips alongside recipes and recipe skips, keeping skips as returned data rather than logged side effects — the property that made 001's FR-020 assertable.
- [X] T021 Update `ios/HomeBar/Sources/Catalog/CatalogClient.swift` to decode v2: refuse an unknown or v1 `schemaVersion`, decode `ingredients` with per-entry skipping, decode recipes, then resolve every line's `ingredientId` and skip any recipe with an unresolvable one, with `field` set to `ingredients[<n>].ingredientId`.
- [X] T022 Add the ingredient-skip diagnostic channel to `ios/HomeBar/Sources/Catalog/DiagnosticsClient.swift`, distinct from the recipe channel per `contracts/pantry.md#diagnostics`.
- [X] T023 Update `ios/HomeBar/Sources/Catalog/RecipeDetailView.swift` and `CatalogListView.swift` to render each line's resolved canonical ingredient name (FR-006, FR-008). The screens must be indistinguishable from before.
- [X] T024 Update `ios/HomeBarTests/FixtureLoader.swift` for `catalog.json` and the new fixtures.
- [X] T025 Update `ios/HomeBarTests/CatalogClientTests.swift` and `CatalogFeatureTests.swift` for every rewritten and new fixture, asserting the ingredient count recorded in T005–T006 and the recipe count unchanged at 24.

### Android

- [X] T026 [P] Define `Ingredient` and `IngredientCategory` in `android/app/src/main/kotlin/com/homebar/ingredients/`, mirroring T018. The serializer must reject unknown category values rather than default them.
- [X] T027 Change `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` to the reference-plus-measure line shape.
- [X] T028 Extend `CatalogLoadResult.kt` as in T020.
- [X] T029 Update `android/app/src/main/kotlin/com/homebar/catalog/CatalogSource.kt` and `CatalogRepository.kt` to decode v2 with the same refusal, skipping, and resolution rules as T021. `field` strings must match iOS exactly — this is contract text, not a message.
- [X] T030 Add the ingredient-skip channel to `android/app/src/main/kotlin/com/homebar/catalog/Diagnostics.kt`.
- [X] T031 Update `CatalogUi.kt` and `RecipeDetailUi.kt` to render resolved canonical names.
- [X] T032 Update `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt` for the new paths and fixtures.
- [X] T033 Update `CatalogRepositoryTest.kt` and `CatalogPresenterTest.kt` for every fixture row, asserting the same counts as T025.

**Checkpoint**: `make test` green on both platforms. The app is exactly as capable as before, on a
v2 format. **This is a shippable state** — if the milestone runs out here, nothing is half-built.

---

## Phase 3: User Story 1 — see what the app knows about (P1)

**Goal**: An ingredient list as a second top-level destination, showing name and category.

**Independent test**: Open the ingredients destination offline, scroll to the end, confirm every
row has a name and category and no name appears twice, and confirm names match the recipe screens.

### Navigation (both platforms — research R10)

- [x] T034 Create `ios/HomeBar/Sources/App/RootFeature.swift` composing both destinations' stores, and `RootView.swift` with a `TabView`. Neither destination's state may reset on switch; recipe selection and both scroll positions survive (FR-025). Scroll position is kept by `TabView`, not mirrored into the stores (research R10).
- [x] T035 Update `ios/HomeBar/Sources/App/HomeBarApp.swift` to host `RootView`.
- [x] T036 [P] Create `android/app/src/main/kotlin/com/homebar/HomeBarApplication.kt` doing the manual wiring named in research R5, and update `MainActivity.kt` to host a `NavigationSuiteScaffold` with per-destination saveable navigation state, the inactive destination's state held by a `SaveableStateHolder` (research R10).
- [x] T037 [P] Test on each platform that switching destinations and returning preserves both scroll positions and the recipe selection. This is the FR-025 assertion. iOS asserts the selection and both child states at the state layer (`RootFeatureTests`); scroll position there is `TabView`'s view state and has no store value to assert. Android asserts both scroll positions and the open recipe over the real root (`TopLevelNavigationTest`).

### iOS

- [x] T038 Create `ios/HomeBar/Sources/Ingredients/IngredientsFeature.swift`: state holds loaded ingredients and the load state; actions cover appearance and load completion. Copy `CatalogFeature.swift`'s structure (Principle VI).
- [x] T039 Create `IngredientsView.swift` with an adaptive `LazyVGrid` (research R7), consulting `reservedRegions` for hinge insets. No `NavigationSplitView`, no detail pane (FR-030).
- [x] T040 Create `IngredientsStateViews.swift` with the empty-catalog and unreadable-catalog states, worded distinctly per FR-010, copying `CatalogStateViews.swift`.
- [x] T041 Order the list by normalised name ascending, per `contracts/filtering.md#ordering`.
- [x] T042 Accessibility: each row exposes name and category as one label (FR-026). Extend the Robolectric-equivalent iOS assertions already established for the catalog screens.
- [x] T043 `ios/HomeBarTests/IngredientsFeatureTests.swift` covering populated, empty-catalog, and unreadable-catalog states against the fixtures.

### Android

- [x] T044 [P] Create `IngredientsScreen.kt`, `IngredientsPresenter.kt`, and `IngredientsUi.kt` under `android/app/src/main/kotlin/com/homebar/ingredients/`, mirroring T038–T039 with `LazyVerticalGrid` and `GridCells.Adaptive`, consulting `FoldingFeature` for hinge bounds.
- [x] T045 [P] Create `IngredientsStateUi.kt` with the same two states and the same copy as T040. Shared copy is contract (Principle III).
- [x] T046 [P] Same ordering rule as T041.
- [x] T047 [P] Accessibility semantics per T042, with a Robolectric assertion in `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt`.
- [x] T048 `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt` covering the same three states as T043.

**Checkpoint**: the ingredient list works on both platforms, read-only, unfiltered. Shippable.

---

## Phase 4: User Story 2 — record what is on my shelf (P2)

**Goal**: Mark and unmark ownership, persisted, with sync-ready record shape.

**Independent test**: Mark several, force-quit, reopen, confirm every mark survived; unmark one,
repeat; re-mark it and confirm one record exists, not two.

### iOS

- [x] T049 Create `ios/HomeBar/Sources/Pantry/OwnerIdentityClient.swift`: a `@Dependency` generating a UUID once and storing it in `UserDefaults`, overridable to a fixed value in tests (FR-019a, research R6).
- [x] T050 Create `PantryRecord.swift` as a SwiftData `@Model` per `data-model.md`. It MUST NOT be referenced outside `Sources/Pantry/`.
- [x] T051 Create `PantryStore.swift` as a `@ModelActor` owning the container and implementing every transition in `data-model.md#transitions`, including the two no-op rows that must not bump `updatedAt`.
- [x] T052 Create `PantryClient.swift` as the `@Dependency` boundary, exposing only `Sendable` value types — no `@Model`, no `ModelContext` crosses it (research R4). Provide live, in-memory, and failing implementations.
- [x] T053 Declare the store's schema version explicitly as 1 (research R9).
- [x] T054 Extend `IngredientsFeature` with ownership state and mark/unmark actions, writing through `PantryClient` as an effect — never inline in a view (Principle II).
- [~] T055 Make the whole row the control (FR-030), announcing name, category, owned state, and the action it will perform (FR-026).
      - **Reopened 2026-12-18, partially met.** The row is the control and announces name,
        category and its action. It does **not** announce the owned state in both directions:
        an unowned row reads `<name>, <category>` and says nothing about ownership, which the
        amended FR-026 forbids. T099–T101 close it; this tick is downgraded until they do,
        rather than left standing over behaviour the spec no longer accepts.
- [x] T056 Report orphaned pantry records on their own redacted diagnostic channel (FR-018, `contracts/pantry.md#diagnostics`). This is the project's first diagnostic carrying user data; redact it from the first line, as 001 had to retrofit.
- [x] T057 `ios/HomeBarTests/PantryStoreTests.swift` covering all fourteen rows of `contracts/pantry.md#expectations` against a real in-memory container.
- [x] T058 Extend `IngredientsFeatureTests.swift` with the toggle transitions, using the in-memory `PantryClient` and a pinned owner id.

### Android

- [x] T059 [P] Add Room 2.8.5 and a KSP plugin matching Kotlin 2.4.21 to `android/gradle/libs.versions.toml` and `android/app/build.gradle.kts`. Confirm the Room version against the androidx release page rather than copying it from research R5.
- [x] T060 [P] Create `OwnerIdentity.kt` backed by `SharedPreferences` (DEVIATION: the graph needs the id synchronously and one string key does not earn DataStore's async API; see the file's comment), injectable and overridable, mirroring T049.
- [x] T061 [P] Create `PantryEntity.kt`, `PantryDao.kt`, and `PantryDatabase.kt` under `android/app/src/main/kotlin/com/homebar/pantry/`, with schema version declared as 1 and the unique-undeleted-record invariant enforced by the store.
- [x] T062 [P] Create `PantryRepository.kt` as the injectable boundary, implementing the same transitions as T051 including both no-ops.
- [x] T063 [P] Wire the database, DAO, and repository into `HomeBarApplication.kt` — the manual construction research R5 committed to. If this file starts needing ordering comments, that is one of R5's named trigger conditions; say so rather than tidying it.
- [x] T064 [P] Extend `IngredientsPresenter` with ownership state and mark/unmark events, mirroring T054.
- [x] T065 [P] Row-as-control and semantics per T055.
- [x] T066 [P] Orphan diagnostic channel per T056, with the same redaction.
- [x] T067 `android/app/src/test/kotlin/com/homebar/pantry/PantryRepositoryTest.kt` covering all fourteen expectation rows against an in-memory Room database.
- [x] T068 Extend `IngredientsPresenterTest.kt` with the toggle transitions, pinned owner id, fake repository.

**Checkpoint**: ownership works and persists on both platforms. **Shippable without filtering** —
this is the state the plan's staging exists to make reachable.

---

## Phase 5: User Story 3 — find one ingredient (P3)

**Goal**: Search by name, filter by category and ownership, composed as conjunction.

**Independent test**: Type a partial name and watch the list narrow per keystroke; clear it;
select categories; combine; confirm the intersection.

**Cuttable**: Principle VII names this the first thing to go if the milestone runs short.

### iOS

- [x] T069 (built on `normalizeIngredientName`, not `folding()`; proven against every fixture name and a tr_TR run instead) Create `ios/HomeBar/Sources/Ingredients/IngredientFilter.swift` implementing the normalisation sequence in `contracts/filtering.md#normalisation`. Use `folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil)` after trimming — a conforming implementation of steps 2–5, measured against every fixture name. `locale: nil` is required and is verified locale-invariant; never `.current` or `lowercased(with:)`.
- [x] T070 `ios/HomeBarTests/IngredientFilterTests.swift` driving every case in `filter-cases.json`, including one full pass with the process locale forced to Turkish per `contracts/filtering.md#fixtures` — without it every case passes whether or not the locale was pinned. `turkish-hazard` and `turkish-hazard-upper` fail if a locale-aware lowercasing API was used.
- [x] T071 Extend `IngredientsFeature` with `FilterCriteria`, computing the visible list as derived state — never stored as a second source of truth (Principle II).
- [x] T072 Filter synchronously on every keystroke. No debounce, no clock dependency (research R8).
- [x] T073 Add the search field and category and ownership controls to `IngredientsView.swift`.
- [x] T074 Add the *nothing matched* state with a clear-filters affordance, and the distinct *bar is empty* message for `ownedOnly` with an empty pantry (FR-010).
- [x] T075 Announce the visible count and the fact that a filter is narrowing the list (FR-015, SC-009).
- [x] T076 Confirm filter state survives width and posture changes and is not persisted across launches (FR-016).
- [x] T077 Extend `IngredientsFeatureTests.swift` with filter transitions, composition, and both empty messages.

### Android

- [x] T078 [P] Create `IngredientFilter.kt` implementing the same sequence: `Normalizer.normalize(trimmed, NFD)`, strip U+0300–U+036F, `.replace("ß","ss").replace("ẞ","ss")`, then `lowercase(Locale.ROOT)`. Two prohibitions, both measured: never the no-argument `lowercase()` (takes the default locale, reintroduces the Turkish hazard), and never `uppercase(ROOT).lowercase(ROOT)` as a shortcut to the eszett step (destroys the dotless `ı`, so `Rakı` becomes `raki` and diverges from iOS).
- [x] T079 [P] `IngredientFilterTest.kt` driving the same `filter-cases.json`, asserting the same visible-id lists, including one pass with the JVM default locale set to Turkish (T070's counterpart). `eszett-expanded` fails if the expansion was skipped; `dotless-i-not-dotted` fails if it was done with an uppercase round-trip.
- [x] T080 [P] Filter criteria in the presenter, derived visible list, no debounce (T071–T072).
- [x] T081 [P] Search field and filter controls in `IngredientsUi.kt`.
- [x] T082 [P] Both empty messages, same copy as T074.
- [x] T083 [P] Semantics per T075.
- [x] T084 [P] Filter survival per T076.
- [x] T085 Extend `IngredientsPresenterTest.kt` per T077.

**Checkpoint**: all three stories complete on both platforms.

---

## Phase 6: Finishing — the gates Principle VII actually measures

- [x] T086 Run `make test` and read the counts from `.xcresult` and the Gradle XML. A quiet exit is not evidence.
      - iOS 59/59 passed; Android 103 tests, 0 failures, 0 errors. Counts read from the
        `.xcresult` and Gradle XML, not from a silent exit.
- [x] T087 Confirm `verify-expectations` covers every new fixture and the pantry table, and prove it fails when a test is removed from one platform only.
      - Falsification proved: renaming `valid-minimal.json` on the iOS side only made the gate
        fail ("iOS: valid-minimal.json absent from..."); restoring it made it pass. **The pantry
        half does not apply yet** — `specs/contracts/expectations.md` has no pantry table because
        US2 is deferred. That clause moves to the pass that builds the pantry.
      - **Reconciled 2026-12-19.** The deferred pantry half is now discharged by T106: the
        obligation is in `expectations.md` and `verify-expectations.py` enforces P1–P14 per row
        against both store suites. The deferral above has expired; nothing in T087 is outstanding.
- [x] T088 Walk `quickstart.md` section 3 on both platforms at compact and expanded sizes, folded and unfolded.
      - **Story 1 only.** Offline launch verified with airplane mode on (12 rows rendered, catalog
        is a bundled asset); all 76 ingredients carry a category, with no duplicate name raw or
        normalised; FR-006 holds structurally, since recipe lines carry only `ingredientId` and no
        literal name, so a displayed name is always looked up and cannot diverge. Story 1 step 4 is
        T090. **Stories 2 and 3 are not walkable** — they describe the pantry and filtering, both
        deferred. Folded and unfolded postures were not walked: the fold path is covered by unit
        tests (`IngredientGridPlanTests`, `IngredientGridColumnsTest`), not by a driven device.
      - **Reconciled 2026-12-19.** Stories 2 and 3 are built and walkable, so "not walkable"
        no longer holds. The quickstart walk for them is **not** done: it is T110 (steps 5a and 5b,
        device restart and over-the-top install), which needs a device and is still open. The
        folded/unfolded gap recorded above is unchanged and still carried by unit tests.
- [x] T089 Screen reader pass on both platforms, all three screens, nothing announced unlabelled (SC-009).
      - **Partly done, and not by a screen reader.** Verified against Android's live accessibility
        tree: every ingredient row exposes one merged label (`'Absinthe, Spirit'`), matching FR-026,
        and iOS does the same via `.accessibilityElement(children: .ignore)` plus a merged
        `accessibilityLabel`. Navigation items carry their names on descendant text nodes with
        `selected=true` set on the active one, which is how Compose's `NavigationBar` renders and
        what TalkBack reads. **Nobody has listened to TalkBack or VoiceOver actually speak these
        screens**; that pass still needs a human and is not claimed here.
      - **Superseded in part, 2026-12-19.** The recorded label `'Absinthe, Spirit'` is no
        longer what ships: FR-026 was amended and T099/T100 changed both platforms to state
        ownership in both directions, so a row now reads `'Absinthe, Spirit, owned'` or
        `', not owned'`. The *finding* (one merged label per row, nothing unlabelled) still holds
        and is now gated by `verify-copy.py`'s fragment check rather than resting on this walk.
        Still not done by an actual screen reader.
- [x] T090 Largest system text size on all three screens, both platforms; nothing clipped, controls reachable (FR-026).
      - Passed on all six: three screens × two platforms. Android at `font_scale 2.0`, iOS at
        `accessibility-extra-extra-extra-large`. Text wraps, nothing is clipped or ellipsised, the
        back button stays reachable, nav labels stay readable. Both settings were restored
        afterwards. The "ownership control stays reachable" clause has nothing to test — FR-030 is
        deferred. Captures caught mid-launch do not count; each was re-taken after the load settled.
      - **Still valid 2026-12-19.** Phase 7 changed no layout, font or rendered string on
        either platform, so the largest-text pass is not stale.
- [x] T091 Recapture **all twelve** screenshots under `docs/screenshots/` — three screens × two window sizes × two platforms. Adding a destination makes every existing shot stale, not merely incomplete (merge gate 6).

- [x] T091a Confirm FR-009 and FR-030: the ingredient screen exposes no affordance to add, rename, recategorise, or remove an ingredient, and a row's only action is its ownership control. Assert it where it can regress — in the accessibility semantics tests on both platforms, which already enumerate each row's exposed actions — rather than by reading the view code.
  **Status:** Android asserts it in `AccessibilityGateTest` (no click, long-click or toggle action on any row). iOS has no SwiftUI semantics harness in this project, so the iOS half is **not asserted** and the task stays open until US2 gives the row its one action and one test can pin both the presence of that action and the absence of every other.
      - Verified against the live tree: 12 ingredient rows, none clickable, long-clickable or
        checkable, and no Button class anywhere on the screen. FR-009 and FR-030 both hold.
      - **Done 2026-12-27 (#187).** iOS asserts it in
        `ios/HomeBarTests/IngredientsAccessibilityTests.swift`: `ingredientRows` and
        `narrowedControls` list every control on the screen. The contents of the Categories menu
        are not read.
- [x] T092 Update the reference slice marker and documentation so it carries the three patterns this feature introduced — persistence behind a dependency boundary, derived filter state, multi-branch composition. Principle VI requires updating the exemplar, not just citing it; a stale exemplar is a defect.
      - **The marker never existed.** Principle VI requires one marked exemplar per platform; no
        mark was present anywhere in the repo, so this task could not "update" one. Created at
        `docs/reference-slice.md`. Only one of the three promised patterns was built —
        multi-branch composition; persistence and derived filter state belong to the deferred US2
        and US3, and the marker says so rather than describing code that is not there. Recorded in
        `plan.md`.
      - **Re-checked and fixed, 2026-12-19.** It had drifted, and worse than "understating":
        `docs/reference-slice.md` asserted "Nothing in the repo persists anything yet" while US2
        ships a SwiftData/Room pantry, so the exemplar actively denied a pattern the codebase
        demonstrates. Both missing patterns are now written up against their real locations, and
        the `RootUi.kt` entry — which described only the saveable holder — now describes the
        retained holder nested inside it, since choosing wrongly between those two *is* the Phase 7
        bug. Added the T111 caveat so the next slice copies the boundary without copying the
        assumption that opening the store is free.
- [x] T093 Confirm `spec.md` describes the behaviour as built (merge gate 4). If implementation revealed the spec is wrong, amend the spec first and bring the code to match — never the reverse, and never as a side effect of this task.
      - FR-030 now records that the owned/not-owned interaction is planned but not built, so the
        spec describes the app as it stands. The requirement itself is unchanged and still binds
        the pass that builds US2.
- [x] T094 Record in `plan.md` whether research R5's DI trigger conditions were met. If `HomeBarApplication.kt` ended up needing ordering comments, say so; that is the evidence the next revisit should start from.
      - **Trigger not met.** `HomeBarApplication.kt` is 29 lines with no ordering comments, so
        manual DI stands. Recorded in `plan.md`, with the note that persistence in US2 is the more
        likely thing to trip R5's condition.

---

## Phase 7: The 2026-12-18 clarification round — obligations added after Phase 6

These exist because `/speckit-clarify` resolved four ambiguities on 2026-12-18 and three of them
moved the spec past the code. **None of these is a defect found in the implementation** — the
implementation matched the spec as it then read. The spec now asks for more, which is why the
requirements checklist's "feature meets measurable outcomes" item is unchecked, and these tasks
are what re-check it.

Gate 7 still binds: the spec commits for this round are already in place, so every task below is
a platform or script commit and none may touch `specs/`, except T106 and T107, which are spec
commits and MUST land before the platform commits they describe.

### Filter state survives a destination switch (FR-016, FR-025, SC-010)

- [x] T095 [US3] Make `criteria` survive the ingredients destination leaving composition in `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsPresenter.kt`. `rememberRetained` at line 56 survives a configuration change but not a destination switch, while `rememberSaveableStateHolder` in `android/app/src/main/kotlin/com/homebar/RootUi.kt` restores only *saveable* state — so the two mechanisms miss each other. Either give `FilterCriteria` a `Saver` and hold it in `rememberSaveable`, or scope a retained registry to the destination. The contract is the behaviour, not the mechanism.
- [x] T096 [P] [US3] Assert the switch in `android/app/src/test/kotlin/com/homebar/TopLevelNavigationTest.kt`: set a query, select a category, enable owned-only, move to Recipes, return, and find all three unchanged. This is the assertion whose absence let the two platforms diverge unnoticed.
- [x] T097 [P] [US3] Assert the configuration change in `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt` — a Robolectric rotation or resize with filters active. Closes audit item F, which recorded FR-016 as holding on Android "only by construction".
- [x] T098 [P] [US3] Assert the tab switch at the state layer in `ios/HomeBarTests/` (`RootFeatureTests`). iOS already passes by construction because the criteria live in the store; the task is to pin that so a later refactor to view-scoped state fails a test rather than silently recreating the divergence.

### An unowned row announces that it is not owned (FR-026, SC-009)

- [x] T099 [US2] Append `, not owned` to the unowned label in `ios/HomeBar/Sources/Ingredients/IngredientCategory+Display.swift` — line 24 currently emits `"\(name), \(category.displayName)"` with the ownership clause only when owned.
- [x] T100 [P] [US2] Change `ingredient_row_description` in `android/app/src/main/res/values/strings.xml` (line 32) to `%1$s, %2$s, not owned`. `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsUi.kt` line 270 already selects between the two strings and needs no change.
- [x] T101 [P] [US2] Assert both labels on both platforms — `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt` and `ios/HomeBarTests/IngredientsFeatureTests.swift` — so the owned and unowned readings are each pinned rather than only the owned one.
- [x] T102 Gate the ownership tokens in `scripts/verify-copy.py`. Row labels are templates, which `contracts/copy.md` exempts from literal gating, and that exemption is exactly how this drifted: `verify-copy` passed on both platforms while neither announced the unowned state. Gate the presence of `owned` and `not owned` in the row-label strings without gating interpolation.

### The proofs SC-002, SC-004 and SC-008 now require

- [x] T103 [US2] Assert the one-activation property (SC-002) in `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt` and the iOS equivalent: a row exposes exactly one action, no confirmation step follows it, and no mode is entered or left. **This also closes the open half of T091a** — that task stayed open because iOS had no semantics harness to assert the absence of every other action; US2 has since given the row its one action, so presence and absence can now be pinned together.
      - **Partial.** Android asserts it fully in `AccessibilityGateTest` — one `OnClick`, no
        long-click, custom actions, dismiss or selected state, one click emitting exactly one
        event, no dialog, and an unchanged semantics node count. iOS asserts it at the reducer
        only: one action is one transition, and whole-state equality proves no confirmation field
        or mode moved. That the iOS row *exposes* exactly one accessibility action is a view
        property this project still cannot assert — there is no SwiftUI semantics harness — so no
        vacuous test was written for it and **T091a's iOS half stays open**.
      - **Done 2026-12-27 (#187).** `ios/HomeBarTests/IngredientsAccessibilityTests.swift` now
        asserts it on the iOS view: `ingredientRows` pins one button with no custom actions, and
        `activatingARow` that activating it changes only that mark, with nothing asked or pushed.
        The latter found that the row did not answer activation, fixed in the same change.
- [x] T104 [P] [US3] Assert per-keystroke reachability (SC-004) in `android/app/src/test/kotlin/com/homebar/ingredients/IngredientFilterTest.kt` and `ios/HomeBarTests/IngredientFilterTests.swift`: every name in the shipped catalog is matched by substrings of its own normalised form, and narrowing happens on each character with no submission step. Run it over the real catalog, not the fixture set, since SC-004 is a claim about what ships.
- [x] T105 [P] Assert the fifth presentation (SC-008): `Your bar is empty` is reachable and distinct from `No matches` on both platforms, in `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt` and `ios/HomeBarTests/IngredientsFeatureTests.swift`. Both strings exist in the sources already; neither is asserted, so one could be served where the other belongs and every check would still pass.
- [x] T106 Add the pantry expectation table to `specs/contracts/expectations.md` and extend `scripts/verify-expectations.py` to enforce per-row coverage of it. **Carried forward from T087**, which deferred this clause on the grounds that US2 was not built; US2 is built, so the deferral has expired. `contracts/pantry.md` states the obligation directly: without this, P1–P14 coverage "reverts to review vigilance — which is the gap that script exists because of".
      - **Done, with a deliberate deviation from this wording.** The fourteen rows were **not**
        copied into `expectations.md`. `pantry.md` states each row with the reasoning that produced
        it, and a second copy would drift from the first — this feature has already produced five
        divergences that each began as a detail two documents agreed on until one changed. So
        `expectations.md` names the obligation and `verify-expectations.py` reads the row ids from
        `pantry.md`. Both store suites already named P1–P14, so the gate passed on arrival: 14 rows
        × 2 platforms. Falsified — renaming P8 in the iOS suite alone reports `iOS: P8 absent`.
        Landed as two commits, because gate 7 forbids one commit touching both `specs/` and
        `scripts/`; any task worded "add X to specs/ and extend scripts/" has the same problem.

### Closing the round

- [~] T109 [P] Assert SC-001's structural claim on both platforms: the ingredient list reaches first paint with no network call, no permission prompt and no migration on the path, reading the catalog from the app binary. `ios/HomeBarTests/CatalogClientTests.swift` and `android/app/src/test/kotlin/com/homebar/catalog/`. The 1-second figure is not asserted as a number; the structure that produces it is.
      - **Partial.** Both platforms assert the structure: no permissions, the catalog read from
        the bundle or assets, and no network or persistence symbols on the catalog path. Both lean
        partly on a source scan, which is weaker than a type-level proof and is labelled as such in
        the tests. Android's scan covers the catalog path only, so it does not speak to the Room
        pantry. See **T111**, which is the real question this surfaced.
- [x] T110 Walk `quickstart.md` steps 5a and 5b on both platforms — device restart, and an install over an existing build without uninstalling first. These are the two SC-003 transitions no test can drive. Record the result in `specs/002-ingredient-pantry/quickstart.md`; an uninstall-first walk proves nothing and does not count.
      - **iOS: both steps pass, walked 2026-12-19 on iPhone 18 Pro (iOS 27.3).** The pantry
        store is `Library/Application Support/pantry.store`, which is inside the app's *data*
        container — the thing these two steps actually put at risk, since a store under Caches or
        tmp would pass every unit test and still lose marks on update.
      - **5b (install over existing):** the simulator already held twelve marks written through
        the app in an earlier session, timestamped 2025-12-09. `simctl install` over the existing
        build, with no uninstall, left all twelve in place. Real app-written data that predates the
        install by a year is better evidence here than anything I could have seeded.
      - **5a (restart):** `simctl shutdown` then `boot`, then relaunch — twelve live marks,
        fingerprint `b0eb2398bd86f19e`, identical before and after.
      - **Falsified:** the same fingerprint over eleven of the twelve rows is `d340465e1b8f2a24`,
        so the check distinguishes a lost mark rather than reporting success unconditionally.
      - **Two limits, stated rather than implied.** A simulator shutdown/boot is an OS restart,
        not a hardware power cycle; it proves the marks are on disk and survive process and OS
        teardown, which is what SC-003 turns on, but it is not the same event. And verification was
        at the SQLite layer, not on screen — that the store survives is proven here, that the UI
        renders its contents as owned is proven by the P1–P14 store suite, not by this walk.
      - **Android: not walked, and currently unwalkable.** Collin has no Android hardware, Android
        work is done on the Windows machine by standing instruction, and that machine's emulator
        cannot boot (no hypervisor acceleration after the OS change — see the dev-machines skill).
        The Mac could boot one, but that would cut across the standing instruction, so it was not
        done. **SC-003's restart and update claims are therefore evidenced on iOS only.** The
        Android store is Room with the same shape, and P1–P14 cover it at the store layer, but the
        container-survival question this walk exists to answer is open on Android.
      - **Superseded later on 2026-12-19: Android walked, both steps pass.** BIOS virtualization
        was turned on, so `CollinsDesktop`'s emulator now boots with WHPX acceleration. The walk
        ran on `Medium_Phone_API_37.0` (API 37, x86_64), debug build of `2874d24`. The Room store
        is `databases/pantry.db` in the app's data directory. Five ingredients were marked, and a
        sixth was marked then unmarked so the store also held a tombstone. Each snapshot was taken
        after `am force-stop`: `pantry.db` and its `-wal` and `-shm` were copied out with `run-as`
        and fingerprinted as the SHA-256 of every `pantry` row
        (`id|ingredientId|ownerId|updatedAt|deletedAt`, by `id`), with duplicate
        `(ownerId, ingredientId)` pairs counted. Baseline: 6 rows, 5 owned, 0 duplicates,
        `934f440a2965bf07`.
      - **5b (install over existing):** rebuilt with `versionCode` raised from 1 to 2 (a local
        edit, not committed), so this was a real new build (APK `4753eaf0…` → `3baaeb04…`), and
        installed with `adb install -r`. `dumpsys package` showed `versionCode` 2 and a new
        `lastUpdateTime`, with `firstInstallTime` unchanged, so there was no uninstall. Relaunched:
        fingerprint `934f440a2965bf07`, identical.
      - **5a (restart):** `adb reboot`. The kernel `boot_id` changed (`a427787b…` → `fa121748…`)
        and uptime read 0 min, so this was a full guest OS restart, the emulator's equivalent of
        the simulator's shutdown/boot. Relaunched: fingerprint `934f440a2965bf07`, identical.
      - **Falsified:** the same fingerprint over a copy of the baseline with one owned row deleted
        is `7776d1e8699cc44c` (5 rows, 4 owned), so the check catches a lost mark.
      - **Limits:** the same as the iOS walk's. An emulator reboot isn't a hardware power cycle,
        and the evidence is at the SQLite layer. As a cross-check only, the row labels read back
        `owned` for the same five ingredients after each step, before the store was pulled. The
        unmarked row came back as its tombstone and not as a second record, so there was no
        duplicate. **SC-003's restart and update claims are now evidenced on both platforms.**
- [x] T111 Decide whether SC-001's "no migration on the path to first paint" survives a version 2 pantry schema, and record the answer in `specs/002-ingredient-pantry/spec.md`. **Found while building T109, and latent rather than live.** `ios/HomeBar/Sources/Pantry/PantryClient.swift` declares `liveValue` as a `static let` that constructs the `ModelContainer`, and `IngredientsFeature.onAppear` captures `[pantry]`, which resolves it synchronously inside `reduce` — so the SwiftData store opens on the path to first paint. At schema version 1 there is no migration, so SC-001 holds as written today; the moment a version 2 exists, a migration lands on that path and SC-001 is breached without anything in the spec changing. Android has the same shape with Room. Either SC-001 is narrowed to the catalog path, or the pantry open moves off the first-paint path. Do not tick this by asserting today's behaviour: the point is the version-2 case.
      - **Decided 2026-12-19 (Collin): narrow SC-001 and leave a tripwire.** SC-001 no longer
        claims that no migration runs on the first-paint path, because that claim was true only by
        accident of the schema's age. What it still claims — no account, no setup, no network, no
        permission prompt — is structurally guaranteed and already asserted by T109.
      - The dropped clause became **SC-001a**, owed at the first pantry schema version 2 rather
        than now, and written so it cannot be discharged by observing that no migration exists
        today. That is the whole point: the failure mode is a release that changes no requirement
        and regresses first paint anyway.
      - Rejected the alternative of moving the store open off the first-paint path now. It would
        have kept SC-001 broad by construction, but it is a change to both platforms made against
        a hypothetical, and this PR is already carrying a behaviour change per platform.
- [~] T107 Re-run merge gate 4 against `specs/002-ingredient-pantry/spec.md` and record the result in `specs/002-ingredient-pantry/checklists/requirements.md`, re-checking "feature meets measurable outcomes" only once T095–T106 and T109–T111 are done. T093's recorded note is now stale twice over: it cites FR-030's deferral paragraph, which this branch deleted, and it predates this round's three new obligations.
      - **Gate 4 run 2026-12-19: passes.** "The feature's spec reflects the behavior as built"
        now holds across everything the clarification round changed. FR-016 and FR-025 describe
        what both platforms do; FR-026 matches both row labels and is gated; FR-010's five
        presentations match the code and the fifth is asserted; SC-001 no longer claims the
        migration property it could not keep; SC-002, SC-004, SC-008 and SC-010 describe asserted
        behaviour. The one forward-looking clause, SC-001a, is explicitly owed at schema version 2
        rather than describing today — flagged here because a spec stating a future obligation is
        worth a reader noticing, not because it fails the gate.
      - **Checklist stays 15/16, for a new reason.** The three obligations that unchecked
        "feature meets measurable outcomes" are all closed; it stays unchecked because SC-003's
        restart and update halves are evidenced on iOS only (see T110). The reason moved; the box
        did not.
      - **Left partial, not closed.** T107 cannot be ticked while T103, T109 and T110 are
        partial — ticking a task whose own definition is "re-check once the others are done"
        would be exactly the vacuous close this task exists to prevent.
      - **Reconciled later on 2026-12-19.** T110 is now done on both platforms, so the
        checklist's stated reason, SC-003 evidenced on iOS only, no longer holds. The box is still
        left unchecked and T107 still partial. T103 and T109 are partial, and this task's own
        definition re-checks the box only once those are done. Whether that rule should hold the
        box now that SC-003 is no longer the blocker is a gate 4 call for the next run of this
        task, not something to settle in a note.
- [x] T108 Reconcile the stale deferral notes in Phase 6 of this file. T087, T088, T089, T090, T091a and T092 each record US2 or US3 as "deferred" or "not walkable", while Phases 4 and 5 are now ticked. The notes were accurate when written and are not now, and a reader cannot tell which parts of those gates were actually discharged. Gate 6 (T091) also needs a fresh capture cycle for the owned indicator and the filter controls — audit item H — which needs a device run.
      - **Done 2026-12-19, and gate 6 needs no capture.** Each Phase 6 note above now carries a
        reconciliation line saying which parts were discharged, which expired, and which are still
        open, so a reader is no longer left to infer it from the tick.
      - **Audit item H was already closed before this task ran.** Commit `1d4ab7f` retook the
        ingredient-list screenshots *with* the owned marks and the filter controls — exactly what
        H asked for — so the capture cycle this task calls for had already happened.
      - **Phase 7 changed no pixels**, so those shots still match the screens they document, which
        is the test gate 6 actually applies. Every change in the phase was an accessibility label
        (`ingredient_row_description`, `.accessibilityLabel`), a doc comment, or state plumbing;
        the iOS `Copy.nothingVisible` refactor renders the same symbol, heading and body through a
        function instead of an inline switch. All four ingredient-list shots — both window sizes,
        both platforms — remain current. **No emulator boot and no capture were needed.**

---

## Dependencies

- **Phase 0** gates Phase 1 only if accepted; it is otherwise skipped entirely.
- **Phase 1** gates everything. No decoder can be written against an unauthored format.
- **T017a/T017b** gate nothing technically, but gate 7 cannot be satisfied retroactively: once an implementation commit lands, a later spec commit is already a violation. Land them with the rest of Phase 1, before any platform code.
- **Phase 2** gates all three stories on its own platform. The two platforms do not gate each other until the merge gates.
- **US1 (Phase 3)** gates US2 and US3 — there is nothing to mark or filter without a list.
- **US2 (Phase 4)** gates only the ownership filter in US3 (T074's second message, and the `owned-*` filter cases). Name and category filtering do not depend on it.
- **Phase 6** gates merge.
- **Phase 7** gates merge as well, and is not optional: it carries the obligations the
  2026-12-18 clarification round added. Within it, T095 gates T096; T106's spec commit gates its
  script change; T107 gates the rest of Phase 7, since it is the gate that reads the result.
  T102 should land after T099 and T100, or it fails on the strings it is being added to protect.

## Parallel opportunities

- T014, T015, T016 — three disjoint fixture sets.
- All of Phase 2's iOS block against all of its Android block.
- T038–T043 against T044–T048; T049–T058 against T059–T068; T069–T077 against T078–T085.
- Within Android's Phase 4, T059–T063 are infrastructure and T064–T066 are presentation; the former gates the latter.

- Within Phase 7: T096/T097/T098 are three disjoint test files; T099 against T100; T104 against
  T105. T095 gates T096 and nothing else in the phase.

**The one thing not to parallelise**: filtering on one platform while the pantry is unfinished on
the other. That is the state the plan's staging exists to avoid — a filter built on a store that
does not yet persist everywhere is exactly Principle VII's named failure mode.
