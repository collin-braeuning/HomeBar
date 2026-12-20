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

- [ ] T001 ☁ Add `verify-screenshot-scenarios`, `ios-screenshots`, `android-screenshots` and
  `screenshots-pull` targets to `Makefile`, add `verify-screenshot-scenarios` to `test`, and add
  `.build/screenshots/` to the targets' output (already git-ignored under `.build/`).
- [ ] T002 [P] 🪟 Pin Roborazzi: pick the newest release compatible with Robolectric 4.15.1 and
  Compose BOM 2026.12.00, add it to `android/gradle/libs.versions.toml` (library and Gradle
  plugin) and `android/app/build.gradle.kts` as test-only, and record the version and the check in
  `research.md` R3 as a declared correction if it changes anything stated there. Also check
  whether a Robolectric release now supports API 37; if so, note it for a separate commit.
- [ ] T003 [P] 🍎 Spike the iOS render technique (research R4): in a throwaway test, host
  `RootView` in a `UIWindow` on the test host's scene at 1032×1376 with regular horizontal size
  class, draw it with `drawHierarchy`, and write a PNG to a host path. Confirm the `TabView`
  renders in its regular-width form. Delete the spike; record the outcome in R4.

---

## Phase 2: Foundational (blocks every story)

**Purpose**: the contract check, and the scenario types and loaders both renderers and the debug
launch share.

- [ ] T004 ☁ Write `scripts/verify-screenshot-scenarios.py` (stdlib only, run with `-I`) enforcing
  every validation rule in `data-model.md` › Scenario, and printing the summary line from
  `quickstart.md` §1 on success. Failures name the scenario id and the offending value.
- [ ] T005 ☁ Add a `Verify screenshot scenarios` step to the `catalog-parity` job in
  `.github/workflows/tests.yml`.
- [ ] T006 [P] ☁ iOS: `ios/HomeBar/Sources/App/Scenario/Scenario.swift`: `Codable` types for the
  contract, `#if DEBUG` only, refusing any `schemaVersion` other than 1 and unknown keys.
- [ ] T007 [P] ☁ Android: `android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt`:
  kotlinx.serialization types for the contract with `ignoreUnknownKeys = false`, refusing any
  `schemaVersion` other than 1.
- [ ] T008 ☁ iOS: `ScenarioLoader.swift`: scenario → `RootFeature.State` (destination,
  `catalog.pendingSelectionID`, ingredient filter input fields) plus a `DependencyValues` override
  for the catalog client (bundled, fixture file, never-returning) and an in-memory pantry client
  seeded with live records for the current owner. Depends on T006 and on PR #17 for the pantry.
- [ ] T009 ☁ Android: `ScenarioLoader.kt` and `InMemoryPantryRepository.kt` under
  `src/debug/kotlin/com/homebar/scenario/`: scenario → `HomeBarGraph` inputs (catalog source,
  pantry, start destination, initial recipe, initial filter criteria). Depends on T007 and PR #17.
- [ ] T010 ☁ Android: make `HomeBarGraph` take the pantry repository, the initial recipe id
  (replacing the mutable `debugStartRecipeId`) and initial ingredient criteria as constructor
  parameters, and give `IngredientsPresenter` an `initialCriteria` input that seeds its retained
  criteria. Release wiring passes the defaults. Update `TopLevelNavigationTest`, `RootPresenterTest`
  and `CatalogPresenterTest` for the new parameters.
- [ ] T011 [P] ☁ iOS: `ios/HomeBarTests/ScenarioLoaderTests.swift`: for every scenario in the
  contract, run the loader's state and overrides through a `TestStore` with `.onAppear` and
  assert the settled state kind, owned count, filtered row count and selected recipe. Loading
  scenarios assert the store is still loading. For the issue #20 scenarios also assert
  `state.emptiness`: `.noMatches` for `ingredient-list-search-empty`, `.barIsEmpty` for
  `ingredient-list-bar-empty`, `nil` for `-search` (4 rows: the four rums) and `-category`
  (16 rows: every liqueur). Read the contract from `specs/` via `FixtureLoader`.
- [ ] T012 [P] ☁ Android: `android/app/src/test/kotlin/com/homebar/scenario/ScenarioLoaderTest.kt`:
  the same assertions with `presenterTestOf` and Turbine, including `Emptiness.NO_MATCHES` and
  `Emptiness.BAR_IS_EMPTY` for the two issue #20 empty scenarios, reading the contract from
  `specs/` via `FixtureLoader`.
- [ ] T013 🍎🪟 Run `make ios-test` on the Mac and `gradlew.bat :app:testDebugUnitTest` on the PC;
  both suites pass, including T011 and T012.

**Checkpoint**: the contract is checked in CI, and both platforms turn every scenario into the
expected state.

---

## Phase 3: User Story 1: Regenerate every gate 6 screenshot without driving the app (P1) 🎯 MVP

**Goal**: one command per platform renders every scenario × size; CI renders on every PR; a cloud
session can pull the images and commit them.

**Independent Test**: spec US1, and quickstart §2–§4 and §6.

- [ ] T014 [P] [US1] ☁ iOS: add the `HomeBarScreenshots` unit-test target (hosted by the app) and
  a `HomeBarScreenshots` scheme to `ios/project.yml`; the `HomeBar` scheme does not include it.
  Regenerate `HomeBar.xcodeproj` on the Mac in T019.
- [ ] T015 [P] [US1] ☁ iOS: `ios/HomeBarScreenshots/ScreenshotRenderer.swift`: host a view in a
  `UIWindow` on the test host's window scene at a scenario size, apply `traitOverrides`
  (horizontal size class, display scale), disable animations, wait for the store to settle, draw
  with `UIGraphicsImageRenderer` at the size's scale, and write the PNG named per
  `contracts/scenarios.md` › File names into `HOMEBAR_SCREENSHOT_DIR`. Fix locale `en_US`, time
  zone UTC, light appearance (research R10).
- [ ] T016 [US1] ☁ iOS: `ios/HomeBarScreenshots/ScenarioScreenshots.swift`: one test per scenario
  × size from the contract, rendering `RootView` over a `Store` built from the loader (T008). An
  unsatisfiable reference fails with the scenario id. Write `manifest-ios.json` (Xcode version,
  simulator, runtime, file list).
- [ ] T017 [P] [US1] ☁ Android: exclude `com/homebar/screenshots/**` from unit-test tasks unless
  the `screenshots` Gradle property is set, in `android/app/build.gradle.kts`.
- [ ] T018 [US1] ☁ Android:
  `android/app/src/test/kotlin/com/homebar/screenshots/ScenarioScreenshotTest.kt`:
  `ParameterizedRobolectricTestRunner` over scenario × size, `@GraphicsMode(NATIVE)`, `sdk = 35`,
  qualifiers set per size with `RuntimeEnvironment.setQualifiers` before content is set, the graph
  built from the loader (T009), `HomeBarRoot` inside `HomeBarTheme` and `CircuitCompositionLocals`,
  compose clock idle, then `captureRoboImage` to `.build/screenshots/android/<name>.png`. Write
  `manifest-android.json` (Robolectric SDK, Roborazzi version, file list).
- [ ] T019 [US1] 🍎 Run `make ios-project`, then `make ios-screenshots`; confirm 20 images and
  quickstart §3 and §4. Commit the regenerated project file.
- [ ] T020 [US1] 🪟 Run the Android render with `-Pscreenshots`; confirm 20 images and quickstart
  §2 and §4.
- [ ] T021 [US1] ☁ CI: add a render step after the tests in the `ios` job (`make ios-screenshots`
  with the job's `XCB_EXTRA` and `SIMULATOR='iPhone 18 Pro'`) and in the `android` job, each
  uploading its directory as `screenshots-ios` / `screenshots-android`. Keep
  `permissions: contents: read`.
- [ ] T022 [US1] ☁ CI: add a `screenshot-report` job that needs both platform jobs, downloads both
  artifacts, compares them with `docs/screenshots/` by file name and bytes, and writes changed,
  added, removed and missing files (SC-006) to `$GITHUB_STEP_SUMMARY`. It exits 0 on any
  difference and fails only if an artifact is missing.
- [ ] T023 [US1] ☁ Write `scripts/pull-screenshots.py`: find the `Tests` run for `HEAD` with
  `gh api`, refuse unless both render steps succeeded on that commit, download both artifacts,
  delete rendered files (device field `^[0-9]+(pt|dp)$`) not in the new set, copy the new files,
  never touch device captures, and write `docs/screenshots/manifest.json` per `data-model.md`.
- [ ] T024 [US1] ☁ Push, wait for CI, run `make screenshots-pull`, review every image against
  quickstart, delete the twelve device-captured gate 6 files the rendered set replaces, and commit
  the refresh as its own commit.
- [ ] T024a [US1] ☁ Review issue #20's ten images in the refresh: `<p>_ingredient-list-compact-search`,
  `-category`, `-search-empty`, `-bar-empty` and `-filtered` for `ios_402pt` and `android_411dp`.
  Confirm the search and category images show the narrowing indication, and that `-search-empty`
  and `-bar-empty` show different headings and bodies (spec US1 scenario 6; 002 US3 scenario 6).
  If a platform hides the search text or selected category at the initial scroll position, note
  it in the PR; do not change the screen (spec, Session 2026-12-20).
- [ ] T025 [US1] ☁ Rewrite `docs/screenshots/README.md` (FR-017): rendered versus device captures,
  the new file names, how CI renders and how to pull, local renders for iteration only, and a
  capture record that points to `manifest.json`. Keep the iPhone Duo section and the
  "why two expanded shots look wrong" section, updated to the new file names. Drop the "seeded
  pantry" section PR #17 adds (owned marks now come from the `home-shelf` scenario pantry), and
  list issue #20's states in the table, as the issue asks.
- [ ] T025a [US1] ☁ Comment on issue #20 with the ten file names and the commit that added them.
  Do not close the issue; the owner does.

**Checkpoint**: gate 6 can be met from a cloud session with no Mac or Android SDK.

---

## Phase 4: User Story 2: Add a new screenshot by naming a state (P2)

**Goal**: show a new scenario needs only a contract change.

**Independent Test**: spec US2 and quickstart §5.

- [ ] T026 [US2] ☁ On a scratch branch, add the `ingredient-list-garnish` scenario from
  quickstart §5, push, and confirm both platforms render it with no other file changed. Record the
  result in the PR; do not merge the scratch scenario.
- [ ] T027 [P] [US2] ☁ Add negative cases to the verifier's own self-test (a `--self-test` flag
  over in-memory documents): unknown `openRecipe`, duplicate id, unknown key, filters on the
  recipes destination, missing fixture. Run it in `catalog-parity`.
- [ ] T028 [US2] ☁ Confirm removal: delete a scenario on the scratch branch, pull, and confirm
  its images are removed and device captures are untouched (FR-013).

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
- [ ] T035 ☁ Update the README's Build and test section with the four new Make targets.
- [ ] T036 ☁ Run `/speckit-analyze` again against the built code before marking the PR ready.

---

## Dependencies

- Phase 2 needs Phase 1. T008/T009 (and so T011, T012, T016, T018) need PR #17 for the pantry and
  filter inputs. Scenarios without a pantry or filters can be rendered before #17 by temporarily
  skipping the six dependent scenarios (`-owned`, `-filtered`, and issue #20's `-search`,
  `-category`, `-search-empty`, `-bar-empty`), but the contract is not edited to remove them.
- Issue #20 is met by T024 (its images), T024a (review), T025 (README table) and T025a; it needs
  no task of its own beyond those, because its states are contract entries.
- US1 needs Phase 2. US2 needs US1. US3 needs Phase 2 and PR #16; it does not need US1.
- 🍎 and 🪟 steps can run in parallel with each other.

## Parallel example

After T010: T011 (iOS) and T012 (Android) in parallel; after Phase 2: T014–T016 (iOS) and
T017–T018 (Android) in parallel.

## MVP

Phases 1–3. That alone meets the request: gate 6 regenerated from state with no device driving.
