# Tasks: Crash and Error Reports

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md), [quickstart.md](./quickstart.md),
[contracts/error-reports.md](./contracts/error-reports.md) ("the contract" below), [contracts/about.md](./contracts/about.md)

**Tests**: Required. They are written first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** crashes, **[US2]** errors, **[US3]** About
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK; **[Collin]** needs his accounts or his word

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`.
A path that starts with `android/app/` or `android/gradle/` is as written, from the repository root.

**True of every pull request**: it opens as a draft and says `Closes` its own part's issue; changed area rules end with
`*(changed in 029)*` and the area gains a History row; code cites rule ids; the affected tests, every `verify-*` check and
lint pass.

## Phase 1: Before any code

- [ ] T001 [Collin] Answer P3 and P4 in `specs/029-error-reporting/decisions.md`
- [X] T002 [any] Part 2, closes #316, merged as #321, with #323 taking out the switch: make exactly the agreed amendment in `.specify/memory/constitution.md`, with its Sync Impact entry, as its own pull request to `main`

**Checkpoint**: #321 is merged. #323 merges before phase 4 does.

## Phase 2: Part 3, reports without Firebase (P1)

Closes #317.

**Goal**: every problem makes exactly the report the contract's table gives. Nothing leaves the phone.

**Independent test**: both suites pass every case in the shared fixture.

- [ ] T003 [US2] [any] Add `specs/contracts/fixtures/reports/error-report-cases.json`: a `version`, and for every row of the contract's table a case with a unique id, the channel, its input and the expected name and details. Include a skip with two field paths, each catalog and drawings cause, each store operation with a made-up `error`, and an orphaned record that expects no report. Describe it in `specs/contracts/expectations.md`, and check that `make verify-expectations` leaves the folder out, as it does `match/` and `units/`
- [ ] T004 [P] [US2] [Mac] Tests in `ios-test/ErrorReportTests.swift`: every case by id; a skip with a sentinel id and reason, neither of which appears anywhere in the report; the same name twice is sent once; the log line comes before the report
- [ ] T005 [P] [US2] [PC] The same in `android-test/reporting/ErrorReportTest.kt`
- [ ] T006 [US2] [Mac] Make the closed sets enums: store operations (`open`, `read`, `observe`, `write`) in `ios/Catalog/DiagnosticsClient.swift` and its callers in `ios/Pantry/PantryClient.swift`, `ios/Preferences/RecipePreferencesClient.swift`, `ios/Preferences/RecipePreferencesStore.swift`, `ios/Ingredients/IngredientsFeature.swift` and `ios/Catalog/CatalogFeature+Preferences.swift`. `recordFailure` takes `CatalogError` and `recordDrawingsFailure` takes `Drawings.Failure`. Give the contract's `error` detail one function, and use it at every place that has `String(describing: type(of: error))`
- [ ] T007 [US2] [PC] The same in `android/catalog/Diagnostics.kt`, `android/pantry/FallbackPantryRepository.kt`, `android/preferences/FallbackRecipePreferencesRepository.kt`, `android/ingredients/IngredientsPresenter.kt` and `android/HomeBarApplication.kt`. In `android/catalog/CatalogLoadResult.kt` and `android/catalog/CatalogRepository.kt`, `Failed` carries one of the contract's four causes, and no parser message. Keep the names of `Throwable` classes in `android/app/proguard-rules.pro`
- [ ] T008 [US2] [Mac] Add `ios/Reporting/ErrorReport.swift` and `ios/Reporting/ErrorReportingClient.swift` as the contract says. `DiagnosticsClient.liveValue` logs, then reports. The live reporter checks the names already sent, then hands the report to a function that does nothing until T023
- [ ] T009 [US2] [PC] The same: `android/reporting/ErrorReport.kt`, `android/reporting/ErrorReporter.kt` and `android/reporting/ReportingDiagnostics.kt`, which wraps `LogDiagnostics`, wired in `android/HomeBarApplication.kt`
- [ ] T010 [P] [any] FR-009: take the ingredient id out of the `preconditionFailure` message in `ios/Catalog/RecipeCardView.swift`, and check every other `fatalError`, `precondition`, `error(`, `require(` and `check(` in both apps for text that could hold what a person entered
- [ ] T011 [P] [any] `specs/contracts/diagnostics.md`: move in the reports table and its rules, add "Sent" to the privacy table, and correct the catalog cause. `specs/areas/app-shell.md`: SHL-037 to SHL-039. `specs/areas/pantry.md`: PAN-059. SHL-040 still says nothing leaves the phone

**Checkpoint**: no image changes, and nothing in the build mentions Firebase.

## Phase 3: Part 4, About (P2)

Closes #318. Needs T001's answers to P3 and P4.

**Goal**: a person can read what is sent and open the privacy policy.

**Independent test**: open About from every state of the list, and open the policy from it.

- [ ] T012 [P] [US3] [Mac] Tests in `ios-test/AboutFeatureTests.swift`: opening from each state of the list, the version shown, the policy's address opened, closing. Accessibility in `ios-test/AboutAccessibilityTests.swift`
- [ ] T013 [P] [US3] [PC] The same in `android-test/about/AboutPresenterTest.kt`, with rows in `android-test/ui/AccessibilityGateTest.kt` and the title row at the largest text size in `android-test/ui/RecipeListBarTest.kt`
- [ ] T014 [US3] [Mac] Add `ios/About/AboutFeature.swift` and `ios/About/AboutView.swift`, the button in `ios/Catalog/CatalogListView.swift` outside the "only when loaded" condition, presented from `ios/Catalog/CatalogFeature.swift`, and strings in `ios/Ingredients/Copy.swift`. Add `ios/HomeBar/Resources/PrivacyInfo.xcprivacy` as `contracts/about.md` says. Run `make ios-project`
- [ ] T015 [US3] [PC] The same: `android/about/AboutScreen.kt`, `android/about/AboutPresenter.kt`, `android/about/AboutUi.kt`, `android/HomeBarGraph.kt`, the button in `android/catalog/CatalogUi.kt`'s `ListBar` in every state, and `android/app/src/main/res/values/strings.xml`
- [ ] T016 [P] [US3] [any] Add an About key and its three scenarios to `specs/contracts/screenshots/scenarios.json` at the next `schemaVersion`, and teach it to `scripts/verify-screenshot-scenarios.py`, `ios/App/Scenario/Scenario.swift`, `ios/App/Scenario/ScenarioLoader.swift`, and `Scenario.kt` and `ScenarioLoader.kt` in `android/app/src/debug/kotlin/com/homebar/scenario/`. Update `docs/screenshots/README.md` and `specs/areas/screenshots-and-ci.md`
- [ ] T017 [P] [US3] [any] `specs/areas/app-shell.md`: rules for About, and its Copy table, which `verify-copy` reads. `specs/areas/recipes.md`: REC-006
- [ ] T018 [US3] [Collin] Finish the privacy policy, publish it from `docs/privacy.md`, and give its address for T014 and T015
- [ ] T028 [P] [Mac] Retake the iOS images that changed in `docs/screenshots/`: About, and every recipe list, the iPhone Duo ones included, because the title row has a new button
- [ ] T029 [P] [PC] The same for Android

## Phase 4: Part 5, Firebase (P1)

Closes #319. Stacked on part 4. Needs the two Firebase files and T018.

**Goal**: crashes and reports from release builds arrive in the dashboard.

**Independent test**: [quickstart.md](./quickstart.md), 1, 2 and 5.

- [ ] T019 [US1] [Collin] Steps 1 to 4 of *What Collin does* in `specs/029-error-reporting/plan.md`. The files go to `ios/HomeBar/Resources/GoogleService-Info.plist` and `android/app/google-services.json`
- [ ] T020 [US1] [PC] **First, before other Android work**: add the BoM, Crashlytics and the two plugins to `android/gradle/libs.versions.toml`, `android/build.gradle.kts` and `android/app/build.gradle.kts`, with the symbol upload on except where `CI` is set, read through `providers.environmentVariable`. Check that `make android-test` and `CI=1 make android-release-build` pass with AGP 9.5.3 and the configuration cache. If the plugin doesn't work with this AGP, stop and say so on #319: lowering AGP or loosening R8 isn't decided here
- [ ] T021 [US1] [Mac] **First, before other iOS work**: time a clean `make ios-build-for-testing`, add Crashlytics to `ios/project.yml` with `exactVersion`, `-ObjC`, and the symbol script with the input files Firebase lists, for the Release configuration only. Time the build again, and check that a warning in a package doesn't fail it. Put both times in the pull request
- [ ] T022 [P] [US1] [any] Add `scripts/verify-firebase-boundary.py`, its `make` target, a place in `make test` and a step in `.github/workflows/tests.yml`. It reads the allowed files from `specs/contracts/diagnostics.md` and fails as the contract's *The boundary* says, and when a file gives Crashlytics a user id (FR-008)
- [ ] T023 [US1] [Mac] Add `ios/Reporting/FirebaseStart.swift` and `ios/Reporting/CrashlyticsReporting.swift`, and `ios/Reporting/CrashReporting.swift` with the contract's `start()`. T008's reporter now sends through them. Call `start()` from `HomeBarApp.init()` in `ios/App/HomeBarApp.swift`. Test that it starts once, before a store opens, and never in a debug build, in `ios-test/CrashReportingTests.swift` with recorded calls
- [ ] T024 [US1] [PC] The same: `android/reporting/FirebaseStart.kt`, `android/reporting/CrashlyticsReporting.kt`, `android/reporting/CrashReporting.kt`, called first in `HomeBarApplication.onCreate`, and `android-test/reporting/CrashReportingTest.kt`. In `android/app/src/main/AndroidManifest.xml`, remove `FirebaseInitProvider`, so that Firebase starts only from `FirebaseStart`
- [ ] T025 [P] [US1] [any] The reporting test build: `make ios-reporting-test` and `make android-reporting-test` make release builds with a flag that no committed configuration sets, which adds "Test crash" and "Test error" to About. Android's is signed with the debug key so that it installs. A test on each platform shows that an ordinary release build has neither row
- [ ] T026 [P] [US1] [any] `specs/contracts/diagnostics.md`: the boundary, "Delivery is device-local" rewritten, `TODO(REMOTE_DIAGNOSTICS)` closed. `specs/areas/app-shell.md`: SHL-040, rules for sending, starting and the boundary, and its "Not built yet" entry. `specs/areas/screenshots-and-ci.md`: SCI-044, SCI-046, SCI-058 and the test build. `README.md`: one line on reports, and how to build a fork without sending to this project
- [ ] T027 [US1] [Mac] [PC] Go through `specs/029-error-reporting/quickstart.md` on both platforms, and put the results it asks for in the pull request

## Phase 5: Polish

- [ ] T030 [any] Run `/speckit-converge`, and check that `specs/029-error-reporting/spec.md` describes what was built
- [ ] T031 [Collin] When listing the apps, fill in the stores' privacy forms from `specs/029-error-reporting/contracts/about.md`

## Dependencies

- T001 comes before phase 3. Phase 2 needs nothing and can start now.
- Phase 2 before phase 3 before phase 4. In each: fixture and tests, then code, then area specs beside it.
- T014 and T015 can use the policy's planned address before T018 publishes it. T018 must be done before T019's files are
  used in a release.
- T020 and T021 come before the rest of phase 4, because either can change the plan.
- T022 reads the boundary that T026 writes in `diagnostics.md`, so write that section first.
- T028 and T029 come last in phase 3. Part 5 changes no image.

## In parallel

The iOS and Android tasks of each step, and the area specs beside them. T018 and T019 can be done at any time.

## Strategy

Phase 2 is worth having alone: it fixes Android's catalog reason and makes the channels typed. Nothing is sent until the
last pull request, after the policy exists.
