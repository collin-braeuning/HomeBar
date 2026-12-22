# Tasks: State-Driven Screenshots

**Input**: Design documents from `/specs/005-state-driven-screenshots/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/scenarios.md](contracts/scenarios.md)

**Tests**: Required. Constitution Principle V requires state-layer tests for the scenario loaders
on both platforms; the renders themselves are test targets but assert nothing about pixels.

**Where tasks run**: ☁ cloud session · 🍎 MacBook Air (Xcode, simulator) · 🪟 Windows PC (Android
SDK). Code is written in the cloud; 🍎 and 🪟 mark the step that must be run on that machine.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: US1, US2, US3 from the spec

---

## Phase 1: Setup

- [x] T001 ☁ Add `verify-screenshot-scenarios`, `ios-screenshots`, `android-screenshots` and
  `screenshots-copy` targets to `Makefile` (`screenshots-copy` replaced `screenshots-pull` on
  2026-12-21, T037), add `verify-screenshot-scenarios` to `test`, and add
  `.build/screenshots/` to the targets' output (already git-ignored under `.build/`).
- [x] T002 [P] 🪟 Pin Roborazzi: pick the newest release compatible with Robolectric 4.15.1 and
  Compose BOM 2026.12.00, add it to `android/gradle/libs.versions.toml` (library and Gradle
  plugin) and `android/app/build.gradle.kts` as test-only, and record the version and the check in
  `research.md` R3 as a declared correction if it changes anything stated there. Also check
  whether a Robolectric release now supports API 37; if so, note it for a separate commit.
- [x] T003 [P] 🍎 Spike the iOS render technique (research R4): in a throwaway test, host
  `RootView` in a `UIWindow` on the test host's scene at 1032×1376 with regular horizontal size
  class, draw it with `drawHierarchy`, and write a PNG to a host path. Confirm the `TabView`
  renders in its regular-width form. Delete the spike; record the outcome in R4.

---

## Phase 2: Foundational (blocks every story)

**Purpose**: the contract check, and the scenario types and loaders both renderers and the debug
launch share.

- [x] T004 ☁ Write `scripts/verify-screenshot-scenarios.py` (stdlib only, run with `-I`) enforcing
  every validation rule in `data-model.md` › Scenario, and printing the summary line from
  `quickstart.md` §1 on success. Failures name the scenario id and the offending value.
- [x] T005 ☁ Add a `Verify screenshot scenarios` step to the `catalog-parity` job in
  `.github/workflows/tests.yml`.
- [x] T006 [P] ☁ iOS: `ios/HomeBar/Sources/App/Scenario/Scenario.swift`: `Codable` types for the
  contract, `#if DEBUG` only, refusing any `schemaVersion` other than 1 and unknown keys.
- [x] T007 [P] ☁ Android: `android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt`:
  kotlinx.serialization types for the contract with `ignoreUnknownKeys = false`, refusing any
  `schemaVersion` other than 1.
- [x] T008 ☁ iOS: `ScenarioLoader.swift`: scenario → `RootFeature.State` (destination,
  `catalog.pendingSelectionID`, ingredient filter input fields) plus a `DependencyValues` override
  for the catalog client (bundled, fixture file, never-returning) and an in-memory pantry client
  seeded with live records for the current owner. Depends on T006 and on PR #17 for the pantry.
- [x] T009 ☁ Android: `ScenarioLoader.kt` and `InMemoryPantryRepository.kt` under
  `src/debug/kotlin/com/homebar/scenario/`: scenario → `HomeBarGraph` inputs (catalog source,
  pantry, start destination, initial recipe, initial filter criteria). Depends on T007 and PR #17.
- [x] T010 ☁ Android: make `HomeBarGraph` take the pantry repository, the initial recipe id
  (replacing the mutable `debugStartRecipeId`) and initial ingredient criteria as constructor
  parameters, and give `IngredientsPresenter` an `initialCriteria` input that seeds its retained
  criteria. Release wiring passes the defaults. Update `TopLevelNavigationTest`, `RootPresenterTest`
  and `CatalogPresenterTest` for the new parameters.
- [x] T011 [P] ☁ iOS: `ios/HomeBarTests/ScenarioLoaderTests.swift`: for every scenario in the
  contract, run the loader's state and overrides through a `TestStore` with `.onAppear` and
  assert the settled state kind, owned count, filtered row count and selected recipe. Loading
  scenarios assert the store is still loading. Read the contract from `specs/` via `FixtureLoader`.
- [x] T012 [P] ☁ Android: `android/app/src/test/kotlin/com/homebar/scenario/ScenarioLoaderTest.kt`:
  the same assertions with `presenterTestOf` and Turbine, reading the contract from `specs/` via
  `FixtureLoader`.
- [x] T013 🍎🪟 Run `make ios-test` on the Mac and `gradlew.bat :app:testDebugUnitTest` on the PC;
  both suites pass, including T011 and T012.

**Checkpoint**: the contract is checked in CI, and both platforms turn every scenario into the
expected state.

---

## Phase 3: User Story 1: Regenerate every gate 6 screenshot without driving the app (P1) 🎯 MVP

**Goal**: one command per platform renders every scenario × size, and one command copies that
platform's render into `docs/screenshots/` on the machine that made it. Rendering is local only
(owner, 2026-12-21).

**Independent Test**: spec US1, and quickstart §2–§4 and §6.

- [x] T014 [P] [US1] ☁ iOS: add the `HomeBarScreenshots` unit-test target (hosted by the app) and
  a `HomeBarScreenshots` scheme to `ios/project.yml`; the `HomeBar` scheme does not include it.
  Regenerate `HomeBar.xcodeproj` on the Mac in T019.
- [x] T015 [P] [US1] ☁ iOS: `ios/HomeBarScreenshots/ScreenshotRenderer.swift`: host a view in a
  `UIWindow` on the test host's window scene at a scenario size, apply `traitOverrides`
  (horizontal size class, display scale), disable animations, wait for the store to settle, draw
  with `UIGraphicsImageRenderer` at the size's scale, and write the PNG named per
  `contracts/scenarios.md` › File names into `HOMEBAR_SCREENSHOT_DIR`. Fix locale `en_US`, time
  zone UTC, light appearance (research R10).
- [x] T016 [US1] ☁ iOS: `ios/HomeBarScreenshots/ScenarioScreenshots.swift`: one test per scenario
  × size from the contract, rendering `RootView` over a `Store` built from the loader (T008). An
  unsatisfiable reference fails with the scenario id. Write `manifest-ios.json` (Xcode version,
  simulator, runtime, file list).
- [x] T017 [P] [US1] ☁ Android: exclude `com/homebar/screenshots/**` from unit-test tasks unless
  the `screenshots` Gradle property is set, in `android/app/build.gradle.kts`.
- [x] T018 [US1] ☁ Android:
  `android/app/src/test/kotlin/com/homebar/screenshots/ScenarioScreenshotTest.kt`:
  `ParameterizedRobolectricTestRunner` over scenario × size, `@GraphicsMode(NATIVE)`, `sdk = 35`,
  qualifiers set per size with `RuntimeEnvironment.setQualifiers` before content is set, the graph
  built from the loader (T009), `HomeBarRoot` inside `HomeBarTheme` and `CircuitCompositionLocals`,
  compose clock idle, then `captureRoboImage` to `.build/screenshots/android/<name>.png`. Write
  `manifest-android.json` (Robolectric SDK, Roborazzi version, file list).
- [x] T019 [US1] 🍎 Run `make ios-project`, then `make ios-screenshots`; confirm 16 images and
  quickstart §3 and §4. Commit the regenerated project file.
- [x] T020 [US1] 🪟 Run the Android render with `-Pscreenshots`; confirm 16 images and quickstart
  §2 and §4.
- ~~T021~~ *Removed 2026-12-21 (local only).* CI render steps and artifact uploads in the `ios`
  and `android` jobs. Built, then taken out by T038.
- ~~T022~~ *Removed 2026-12-21.* The `screenshot-report` CI job. Built, then taken out by T038.
- ~~T023~~ *Removed 2026-12-21.* `scripts/pull-screenshots.py`. Built, then taken out by T038;
  T037 replaces it.
- [x] T024 [US1] ☁ First refresh: commit the 32 rendered images (they came from CI run
  50691654583 at d923319, before the rescope) and delete the twelve device-captured gate 6 files
  the rendered set replaces, as its own commit.
- [x] T025 [US1] ☁ Rewrite `docs/screenshots/README.md` (FR-017): rendered versus device captures,
  the new file names, how to render and refresh locally, that renders from different machines can
  differ slightly, and a capture record that points to `manifest.json`. Keep the iPhone Duo
  section and the "why two expanded shots look wrong" section, updated to the new file names.
- [x] T037 [US1] ☁ Write `scripts/copy-screenshots.py` (stdlib only, run with `-I`, runs without
  `make`) and the `screenshots-copy` Make target: for each platform with a render folder, or only
  those named, refuse unless every image the contract lists for it is present; delete that
  platform's rendered files (device field `^[0-9]+(pt|dp)$`) not in the contract; copy the
  rendered set; never touch device captures; rewrite only that platform's entry in
  `docs/screenshots/manifest.json` per `data-model.md`. Convert the existing manifest to the
  per-platform shape.
- [x] T038 [US1] ☁ Remove the CI-only pieces: the render and upload steps and the
  `screenshot-report` job in `tests.yml`, `scripts/screenshot-report.py`,
  `scripts/pull-screenshots.py`, and `make screenshots-pull`. Keep the contract check step.
- [ ] T039 [US1] 🍎 Run `make ios-screenshots`, then `make screenshots-copy PLATFORM=ios`; confirm
  quickstart §6 for iOS.
- [ ] T040 [US1] 🪟 Run the Android render with `-Pscreenshots`, then
  `python -I scripts\copy-screenshots.py android`; confirm quickstart §6 for Android.

### Issue #20 states and scenario names (2026-12-20, 2026-12-21)

- [x] T041 [US1] ☁ Contract: add `ingredient-list-search`, `-category`, `-search-empty` and
  `-bar-empty` (A30); rename `ingredient-list-owned` to `-marked` and replace `-filtered` with
  `-owned-only` (O4). Update the iOS loader test that names `ingredient-list-owned`.
- [x] T042 [P] [US1] ☁ iOS: `ScenarioLoaderTests.swift`: also assert `state.emptiness` per
  scenario: `.noMatches` for `ingredient-list-search-empty`, `.barIsEmpty` for
  `ingredient-list-bar-empty`, `nil` with 4 rows for `-search` and 16 for `-category`.
- [ ] T043 [P] [US1] ☁ Android: `ScenarioLoaderTest.kt`: the same, with `Emptiness.NO_MATCHES` and
  `Emptiness.BAR_IS_EMPTY`. (Android done)
- [x] T044 [US1] 🍎 `make ios-screenshots` then `make screenshots-copy PLATFORM=ios`: 20 images;
  the copy removes the `-owned` and `-filtered` images.
- [ ] T045 [US1] 🪟 Android render with `-Pscreenshots`, then
  `python -I scripts\copy-screenshots.py android`: 20 images, same removals. *Render confirmed
  2026-12-21: `testDebugUnitTest -Pscreenshots` produces the 20 images into
  `.build/screenshots/android` (`android_411dp_ingredient-list-compact-search.png`,
  `-category`, `-search-empty`, `-bar-empty` among them), same removals as iOS (no `-owned` or
  `-filtered` files). The copy step still needs `python -I scripts\copy-screenshots.py android`
  on a PC with Python installed; this PC has none. iOS half re-rendered and copied 2026-12-21 at
  b0d0c91 (20 images; the old names were already gone after T044).*
- [ ] T046 [US1] ☁ Review issue #20's images (`-search`, `-category`, `-search-empty`, `-bar-empty`,
  `-owned-only`, compact, both platforms): the narrowing indication shows where a filter is on,
  and `-search-empty` and `-bar-empty` have different headings and bodies (US1 scenario 6). Note
  any hidden control in the PR; do not change the screen (A38). Update the scenario table in
  `docs/screenshots/README.md` to the new names.
- [ ] T047 [US1] ☁ Comment on issue #20 with the file names and the commit that added them. Do
  not close it; the owner does.

### Filters applied after load (FR-018, SC-007)

- [ ] T048 ☁ Contract to version 2: add `filtersApplied` to the verifier (`"initially"` default,
  `"afterLoad"`, only with `filters`), set `schemaVersion` to 2, set `"filtersApplied":
  "afterLoad"` on `ingredient-list-category`, and mark contracts/scenarios.md and data-model as
  version 2.
- [ ] T049 [P] ☁ iOS: `Scenario.swift` accepts version 2 (and refuses 1 and 3) with the new key;
  `ScenarioLoader` leaves filters out of the starting state for `afterLoad` and returns the
  actions to send; `ScreenshotRenderer` sends them after `settle` and one layout pass, then
  settles again. Update the version tests.
- [ ] T050 [P] ☁ Android: `Scenario.kt` version 2; the loader leaves `initialCriteria` empty for
  `afterLoad`; `ScenarioScreenshotTest` sends the presenter's filter events after the first idle
  and waits for idle again.
- [ ] T051 [P] ☁ Both loader suites: an `afterLoad` scenario settles to the same filtered state as
  the same filters given initially.
- [ ] T052 🍎 SC-007: render `ingredient-list-category` on a commit without PR #37's fix and on one
  with it; the first shows empty space where the large title belongs, the second does not. Put
  both images in the PR. If the first does not show the fault, FR-018 does not catch issue #36 as
  designed: stop and report before going further.
- [ ] T053 🍎🪟 `make test`, then re-render and copy both platforms on version 2.

**Checkpoint**: gate 6 can be met with one render and one copy per platform, on the machine that
has that platform's toolchain.

---

## Phase 4: User Story 2: Add a new screenshot by naming a state (P2)

**Goal**: show a new scenario needs only a contract change.

**Independent Test**: spec US2 and quickstart §5.

- [ ] T026 [US2] 🍎🪟 On a scratch branch, add the `ingredient-list-garnish` scenario from
  quickstart §5, render on the Mac and the PC, and confirm both platforms render it with no other
  file changed. Record the result in the PR; do not merge the scratch scenario.
- [ ] T027 [P] [US2] ☁ Add negative cases to the verifier's own self-test (a `--self-test` flag
  over in-memory documents): unknown `openRecipe`, duplicate id, unknown key, filters on the
  recipes destination, missing fixture. Run it in `catalog-parity`.
- [ ] T028 [US2] 🍎🪟 Confirm removal: delete a scenario on the scratch branch, render and copy,
  and confirm its images are removed and device captures are untouched (FR-013).

---

## Phase 5: User Story 3: Open the running app in a named state (P3)

**Goal**: one debug launch argument replaces two. Depends on PR #16 merging.

**Independent Test**: spec US3 and quickstart §8.

- [ ] T029 [P] [US3] ☁ iOS: replace `-startDestination` and `-startRecipe` in
  `LaunchArguments.swift` and `HomeBarApp.swift` with `-scenario <id>`, building the store from
  the loader (T008) with the in-memory pantry; an unknown id starts normally and logs the name.
  Update the launch-argument tests.
- [ ] T030 [P] [US3] ☁ iOS: Debug-only copy phase in `ios/project.yml` that bundles
  `specs/contracts/screenshots/scenarios.json` and the fixtures it names, with declared inputs and
  outputs (user script sandboxing is on). Release builds contain neither.
- [ ] T031 [P] [US3] ☁ Android: replace the `startDestination` and `startRecipe` extras in
  `MainActivity.kt` and `RootPresenter.kt` with `scenario`, gated on `BuildConfig.DEBUG`, building
  the graph from the loader with the in-memory pantry (an unknown id starts normally and logs the
  name); add a `debug` source set assets directory
  for the contract and fixtures in `android/app/build.gradle.kts`. Update `RootPresenterTest`.
- [ ] T032 [US3] ☁ Switch `scripts/capture-duo-screenshots.sh` (from PR #16) to `-scenario`.
- [ ] T033 [US3] 🍎🪟 Run quickstart §8 on a simulator and an emulator, including the pantry
  check and a release build.

---

## Phase 6: Polish

- [ ] T034 ☁ Run `make test` and `make verify-commit-order`; both pass, with spec commits before
  code commits.
- [ ] T035 ☁ Update the README's Build and test section with the four new Make targets
  (`verify-screenshot-scenarios`, `ios-screenshots`, `android-screenshots`, `screenshots-copy`).
- [ ] T036 ☁ Run `/speckit-analyze` again against the built code before marking the PR ready.

---

## Dependencies

- Phase 2 needs Phase 1. T008/T009 (and so T011, T012, T016, T018) need PR #17 for the pantry and
  filter inputs. Scenarios without a pantry or filters can be rendered before #17 by temporarily
  skipping the two dependent scenarios, but the contract is not edited to remove them.
- US1 needs Phase 2. US2 needs US1. US3 needs Phase 2 and PR #16; it does not need US1.
- 🍎 and 🪟 steps can run in parallel with each other.

## Parallel example

After T010: T011 (iOS) and T012 (Android) in parallel; after Phase 2: T014–T016 (iOS) and
T017–T018 (Android) in parallel.

## MVP

Phases 1–3. That alone meets the request: gate 6 regenerated from state with no device driving.
