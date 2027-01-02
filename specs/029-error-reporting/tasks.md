# Tasks: Crash and Error Reports

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md), [quickstart.md](./quickstart.md),
[contracts/error-reports.md](./contracts/error-reports.md) ("the contract" below), [contracts/settings.md](./contracts/settings.md)

**Tests**: Required. They are written first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** crashes, **[US2]** errors, **[US3]** Settings
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK; **[Collin]** needs his accounts or his word

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`.
A path that starts with `android/app/` or `android/gradle/` is as written, from the repository root.

**True of every pull request**: it opens as a draft and says `Closes` its own part's issue; changed area rules end with
`*(changed in 029)*` and the area gains a History row; code cites rule ids; the affected tests, every `verify-*` check and
lint pass.

## Phase 1: Before any code

- [X] T001 [Collin] Answer P3 and P4 in `specs/029-error-reporting/decisions.md`: now O11 and O12
- [X] T002 [any] Part 2, closes #316, merged as #321 and #323: make exactly the agreed amendment in `.specify/memory/constitution.md`, with its Sync Impact entry, as its own pull request to `main`

**Checkpoint**: done. #321 and #323 are merged.

## Phase 2: Part 3, reports without Firebase (P1)

Closes #317.

**Goal**: every problem makes exactly the report the contract's table gives. Nothing leaves the phone.

**Independent test**: both suites pass every case in the shared fixture.

- [X] T003 [US2] [any] Add `specs/contracts/fixtures/reports/error-report-cases.json`: a `version`, and for every row of the contract's table a case with a unique id, the channel, its input and the expected name and details. Include a skip with two field paths, each catalog and drawings cause, an unknown catalog version with its number, a `schemaVersion` that isn't a whole number (`malformed`), each store operation with a made-up `error`, and an orphaned record that expects no report. Describe it in `specs/contracts/expectations.md`, and check that `make verify-expectations` leaves the folder out, as it does `match/` and `units/`
- [X] T004 [P] [US2] [Mac] Tests in `ios-test/ErrorReportTests.swift`: every case by id; a skip with a sentinel id and reason, neither of which appears anywhere in the report; the same name twice is sent once; the log line comes before the report; a report made when reporting hasn't started is dropped and nothing fails. Test the function that builds `error` with a real `NSError`: its type, domain and code, and never its message
- [X] T005 [P] [US2] [PC] The same in `android-test/reporting/ErrorReportTest.kt`. There, `error` is the exception's short class name, or `Throwable` when it has none
- [X] T006 [US2] [Mac] Make the closed sets enums: store operations (`open`, `read`, `observe`, `write`) in `ios/Catalog/DiagnosticsClient.swift` and its callers in `ios/Pantry/PantryClient.swift`, `ios/Preferences/RecipePreferencesClient.swift`, `ios/Preferences/RecipePreferencesStore.swift`, `ios/Ingredients/IngredientsFeature.swift` and `ios/Catalog/CatalogFeature+Preferences.swift`. `recordFailure` takes `CatalogError`, whose `unsupportedSchemaVersion` now always has a whole number: in `ios/Catalog/CatalogClient.swift` a version that isn't one throws `malformedCatalog`. `recordDrawingsFailure` takes `Drawings.Failure`. Give the contract's `error` detail one function, and use it at every place that has `String(describing: type(of: error))`
- [X] T007 [US2] [PC] The same in `android/catalog/Diagnostics.kt`, `android/pantry/FallbackPantryRepository.kt`, `android/preferences/FallbackRecipePreferencesRepository.kt`, `android/ingredients/IngredientsPresenter.kt` and `android/HomeBarApplication.kt`. In `android/catalog/CatalogLoadResult.kt` and `android/catalog/CatalogRepository.kt`, `Failed` carries one of the contract's four causes, with the version number for an unknown version, and no parser message. Keep the names of `Throwable` classes in `android/app/proguard-rules.pro`
- [X] T008 [US2] [Mac] Add `ios/Reporting/ErrorReport.swift` and `ios/Reporting/ErrorReportingClient.swift` as the contract says. `DiagnosticsClient.liveValue` logs, then reports. The live reporter checks the names already sent, then hands the report to a function that does nothing unless `start()` has succeeded (T023), so never in a debug build
- [X] T009 [US2] [PC] The same: `android/reporting/ErrorReport.kt`, `android/reporting/ErrorReporter.kt` and `android/reporting/ReportingDiagnostics.kt`, which wraps `LogDiagnostics`, wired in `android/HomeBarApplication.kt`
- [X] T010 [P] [any] FR-009: take the ingredient id out of the `preconditionFailure` message in `ios/Catalog/RecipeCardView.swift`, and check every other `fatalError`, `precondition`, `error(`, `require(` and `check(` in both apps for text that could hold what a person entered or an id. Kotlin's `getValue` puts the missing key in its error, so replace each one keyed by an ingredient or recipe id with a lookup whose error has no id: `android/match/NearMiss.kt`, `android/match/MatchEngine.kt` and `android/catalog/CatalogUi.kt`
- [X] T011 [P] [any] `specs/contracts/diagnostics.md`: move in the reports table and its rules, add "Sent" to the privacy table with a row for an unknown catalog version (public, sent), and correct the catalog cause. `specs/areas/app-shell.md`: SHL-037 to SHL-039. `specs/areas/pantry.md`: PAN-059, and take 029 out of its "Not built yet". SHL-040 still says nothing leaves the phone

**Checkpoint**: no image changes, and nothing in the build mentions Firebase.

## Phase 3: Part 4, Settings (P2)

Closes #318.

**Goal**: a person can read what is sent and open the privacy policy.

**Independent test**: open Settings from the other two destinations, and open the policy from it.

- [X] T012 [P] [US3] [Mac] Tests in `ios-test/SettingsFeatureTests.swift`: the version shown and the policy's address opened. In `ios-test/RootFeatureTests.swift`: going to Settings and back changes nothing in the other two, and a failed catalog doesn't change Settings. The start value `settings` in `ios-test/LaunchArgumentsTests.swift`. Accessibility in `ios-test/SettingsAccessibilityTests.swift`
- [X] T013 [P] [US3] [PC] The same in `android-test/settings/SettingsPresenterTest.kt`, `android-test/RootPresenterTest.kt` and `android-test/TopLevelNavigationTest.kt` (Back from Settings goes to Recipes), with rows in `android-test/ui/AccessibilityGateTest.kt`, one at the largest text size
- [X] T014 [US3] [Mac] Add `ios/Settings/SettingsFeature.swift` and `ios/Settings/SettingsView.swift`, the third destination in `ios/App/RootFeature.swift` and `ios/App/RootView.swift`, its start value in `ios/App/LaunchArguments.swift`, and strings in `ios/Ingredients/Copy.swift`. Add `ios/HomeBar/Resources/PrivacyInfo.xcprivacy` as `contracts/settings.md` says. Run `make ios-project`
- [X] T015 [US3] [PC] The same: `android/settings/SettingsScreen.kt`, `android/settings/SettingsPresenter.kt`, `android/settings/SettingsUi.kt`, `android/HomeBarGraph.kt`, the third destination in `android/RootPresenter.kt` and `android/RootUi.kt` with a stack of its own, and `android/app/src/main/res/values/strings.xml`
- [X] T016 [P] [US3] [any] Add the screen `settings`, the destination `settings` and two scenarios (`settings` at both sizes, `settings-dark` compact) to `specs/contracts/screenshots/scenarios.json` at the next `schemaVersion`, and teach it to `scripts/verify-screenshot-scenarios.py`, `ios/App/Scenario/Scenario.swift`, `ios/App/Scenario/ScenarioLoader.swift`, and `Scenario.kt` and `ScenarioLoader.kt` in `android/app/src/debug/kotlin/com/homebar/scenario/`. Update `docs/screenshots/README.md` and `specs/areas/screenshots-and-ci.md`
- [X] T017 [P] [US3] [any] `specs/areas/app-shell.md`: SHL-001, SHL-004, SHL-005 and SHL-009, rules for Settings, and its Copy table, which `verify-copy` reads. Correct "two destinations" and "the other destination" in `specs/areas/README.md`, `specs/areas/writing-an-area.md`, `specs/areas/recipes.md`, `specs/areas/pantry.md` and `docs/reference-slice.md`.
- [X] T018 [US3] [Collin] Finish the privacy policy, merge it as `docs/privacy.md` in a pull request of its own, turn on GitHub Pages, and give its address for T014 and T015
- [X] T028 [P] [Mac] Retake every iOS image in `docs/screenshots/`, the nine iPhone Duo ones included, because every one shows the tab bar, and add the Settings ones
- [X] T029 [P] [PC] The same for Android

## Phase 4: Part 5, Firebase (P1)

Closes #319. Stacked on part 4, and merged together with it. Needs the two Firebase files and T018.

**Goal**: crashes and reports from release builds arrive in the dashboard.

**Independent test**: [quickstart.md](./quickstart.md), 1, 2 and 5.

- [ ] T019 [US1] [Collin] Steps 1 to 4 of *What Collin does* in `specs/029-error-reporting/plan.md`. The files go to `ios/HomeBar/Resources/GoogleService-Info.plist` on the Mac and `android/app/google-services.json` on the PC, once the first step of T020 and T021 has added them to `.gitignore`. Never commit them
- [X] T020 [US1] [PC] **First, before other Android work**: add `android/app/google-services.json` to `.gitignore`. Add the BoM, Crashlytics and the two plugins to `android/gradle/libs.versions.toml`, `android/build.gradle.kts` and `android/app/build.gradle.kts`, with the symbol upload on except where `CI` is set, read through `providers.environmentVariable`. Apply the two plugins only when `google-services.json` is there, and print a warning that names it when a release build is made without it (research R7). With the file and without it, check that `make android-test` and `CI=1 make android-release-build` pass with AGP 9.5.3 and the configuration cache. If the plugin doesn't work with this AGP, stop and say so on #319: lowering AGP or loosening R8 isn't decided here
- [X] T021 [US1] [Mac] **First, before other iOS work**: add `ios/HomeBar/Resources/GoogleService-Info.plist` to `.gitignore`. Time a clean `make ios-build-for-testing`, add Crashlytics to `ios/project.yml` with `exactVersion`, `-ObjC`, and the symbol script with the input files Firebase lists, for the Release configuration only. Leave the plist out of the target's sources, and add a Release step before the symbol script that copies it into the app when it is there, and otherwise prints a warning that names it. Without it the symbol script does nothing (research R7). Check that a Release build passes with the file and without it, script sandboxing on, and that `make ios-project` gives the same project either way. Time the build again, and check that a warning in a package doesn't fail it. Put both times in the pull request
- [X] T026 [P] [US1] [any] `specs/contracts/diagnostics.md`: the boundary, "Delivery is device-local" rewritten, `TODO(REMOTE_DIAGNOSTICS)` closed. `specs/areas/app-shell.md`: SHL-040, rules for sending, starting and the boundary, and take 029 and `TODO(REMOTE_DIAGNOSTICS)` out of its "Not built yet". `specs/areas/screenshots-and-ci.md`: SCI-044, SCI-046, SCI-058 and the test build, and take 029 out of its "Not built yet". `README.md`: one line on reports, and that a clone builds without reports, and where to put Firebase files of its own
- [X] T022 [US1] [any] After T020, T021 and T026's boundary section. Add `scripts/verify-firebase-boundary.py`, its `make` target, a place in `make test` and a step in `.github/workflows/tests.yml`. It reads the allowed files from `specs/contracts/diagnostics.md` and fails as the contract's *The boundary* says, when a file gives Crashlytics a user id (FR-008), and when `ios/project.yml` or a Gradle file turns on T025's flag
- [X] T023 [US1] [Mac] Add `ios/Reporting/FirebaseStart.swift` and `ios/Reporting/CrashlyticsReporting.swift`, and `ios/Reporting/CrashReporting.swift` with the contract's `start()`. `FirebaseStart` checks that the options load before it configures, because `FirebaseApp.configure()` ends the app when the plist is missing or broken. T008's reporter now sends through them. Call `start()` from `HomeBarApp.init()` in `ios/App/HomeBarApp.swift`. Test that it starts once, before a store opens, never in a debug build, and that without options it starts nothing and a report is dropped, in `ios-test/CrashReportingTests.swift` with recorded calls
- [X] T024 [US1] [PC] The same: `android/reporting/FirebaseStart.kt`, `android/reporting/CrashlyticsReporting.kt`, `android/reporting/CrashReporting.kt`, called first in `HomeBarApplication.onCreate`, and `android-test/reporting/CrashReportingTest.kt`. In `android/app/src/main/AndroidManifest.xml`, remove `FirebaseInitProvider`, so that Firebase starts only from `FirebaseStart`. `initializeApp` gives nothing back when it has no options: then Crashlytics is never called
- [X] T025 [US1] [any] After T022, T023 and T024. The reporting test build: `make ios-reporting-test` and `make android-reporting-test` make release builds with a flag that no committed configuration sets, which adds "Test crash" and "Test error" to Settings. Both targets stop and name the config file when it is missing. Presses of "Test error" send `pantry-store-failed.write` and `preferences-store-failed.write` in turn, each with the `error` `ReportingTest`. Android's build is signed with the debug key so that it installs. The flag doesn't depend on debug or release, so a test on each platform, built without it, shows that Settings has neither row, and T022's check shows that no committed configuration turns it on
- [ ] T027 [US1] [Mac] [PC] Go through `specs/029-error-reporting/quickstart.md` on both platforms, and put the results it asks for in the pull request. Done on 2027-01-02: steps 1 to 3, 5 and 8, and 4 on Android. Step 6 (launch speed, SC-004) is postponed by Collin. Open: 4 on iOS, 7 and 9

## Phase 5: Polish

- [X] T030 [any] Run `/speckit-converge`, and check that `specs/029-error-reporting/spec.md` describes what was built
- [ ] T031 [Collin] When listing the apps, fill in the stores' privacy forms from `specs/029-error-reporting/contracts/settings.md`

## Dependencies

- Phase 2 needs nothing and can start now.
- Phase 2 before phase 3 before phase 4. In each: fixture and tests, then code, then area specs beside it.
- T014 and T015 can be built with the policy's planned address. T018 must be done before parts 4 and 5 merge, and those two
  merge together.
- T020 and T021 come before the rest of phase 4, because either can change the plan.
- T022 reads the boundary that T026 writes in `diagnostics.md`, so write that section first. T020, T021, T022 and T025 share
  the `Makefile` and the build files, so T022 comes after T020 and T021, and T025 after T022 to T024.
- T028 and T029 come last in phase 3. Part 5 changes no image.

## In parallel

The iOS and Android tasks of each step, and the area specs beside them. T018 and T019 can be done at any time,
except that the Firebase files go into the clones only once git ignores them.

## Strategy

Phase 2 is worth having alone: it fixes Android's catalog reason and makes the channels typed. Nothing is sent until the
last pull request, after the policy exists.

## Phase 6: Convergence

- [X] T032 Change the contact address in `docs/privacy.md` to the one in `contracts/settings.md` per FR-020 (partial). Closes #326
- [X] T033 In "Not built yet" of `specs/areas/app-shell.md`, call 016's Account tab a fourth destination per FR-017 (partial)
