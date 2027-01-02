# Implementation Plan: Crash and Error Reports

**Branch**: `029-error-reporting-spec` | **Date**: 2027-01-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/029-error-reporting/spec.md`

## Summary

The app already passes every problem through one place per platform. That place also makes a small report with a fixed
name and fixed details. Release builds send reports and crashes to Firebase Crashlytics. A Settings screen says so
and links the privacy policy. Only two files per platform import Firebase.

## Technical Context

**Language/Version**: Swift 6 and SwiftUI with TCA; Kotlin 2.4.21 and Compose with Circuit; Python 3 for the check

**Primary Dependencies**: Added: Firebase Crashlytics on both platforms, and the Google services and Crashlytics Gradle
plugins. No Google Analytics. Versions are in [research R9](./research.md#r9--versions)

**Storage**: None. No store, schema or migration changes

**Testing**: Swift Testing; JUnit with Robolectric; one shared fixture; a new `make verify-firebase-boundary`

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps

**Performance Goals**: At most 50 ms added to the median cold launch (SC-004)

**Constraints**: Nothing waits for the network; tests never use it; the repository is public

**Scale/Scope**: 19 report names; one new screen; a few dozen people

One thing is unknown until it is tried, so it comes first in part 5: whether the Crashlytics Gradle plugin works with AGP
9.5.3 (research R9).

## Constitution Check

*Checked against 4.2.0 before research and after design, and against 6.0.0 after the amendment.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The rules go in the area specs and `diagnostics.md` |
| II. One-way state | Pass. Sending is an effect behind a dependency |
| III. Native, with parity | Pass. Same names, details and words on both. No shared code |
| IV. Offline, sync-ready | Pass. Nothing waits for the network, and no record changes |
| V. Tested at the state layer | Pass. Every dependency has a test value, and no test starts Firebase |
| VI. Reference slice | Pass. Settings copies the Catalog slice's structure |
| VII. Narrow and finished | Pass since 5.0.0: crash and error reporting may ship in any milestone |
| Technology Stack | Pass since 5.0.0: Crashlytics without Analytics, release builds only, and a check holds the files that may import Firebase |

The last two failed against 4.2.0. [The amendment](./contracts/constitution-amendment.md), part 2, settled both. It is merged
as #321 (5.0.0) and #323 (6.0.0).

## Depends On

- The amendment, #321 and #323. Both are merged.
- Collin's published privacy policy, before parts 4 and 5 merge, and his Firebase files, before part 5 is built
  ([setup](#what-collin-does)).
- PR #287 (self-hosted iOS job) also changes `tests.yml`. Whichever merges later resolves it.
- #169 touches the same pantry reporting code. Neither needs the other.

## Area Specs This Changes

New rules take the next free numbers when they are written: SHL-058 on, SCI-063 on.

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| app-shell | What is sent and how often; what never is; Settings and its Copy; when reporting starts; where Firebase may be imported | SHL-001, SHL-004, SHL-005, SHL-009, SHL-037, SHL-038, SHL-039, SHL-040 | none |
| pantry | none | PAN-059 | none |
| screenshots-and-ci | `verify-firebase-boundary`; the reporting test build; symbol uploads | SCI-001, SCI-007, SCI-010, SCI-014, SCI-015, SCI-044, SCI-046, SCI-058, and the scenario contract's version | none |

`specs/contracts/diagnostics.md`: the reports table and the boundary move in, "Delivery is device-local" is rewritten, the
privacy table gains a "Sent" column, and `TODO(REMOTE_DIAGNOSTICS)` is closed. app-shell loses it from "Not built yet".

## Project Structure

```text
ios/HomeBar/Sources/Reporting/         ErrorReport, ErrorReportingClient, CrashReporting;
                                       FirebaseStart, CrashlyticsReporting (the only two that import Firebase)
ios/HomeBar/Sources/Settings/          SettingsFeature, SettingsView
ios/HomeBar/Sources/Catalog/           DiagnosticsClient (also reports), CatalogLoadResult, CatalogClient
ios/HomeBar/Sources/App/               HomeBarApp (starts reporting first), RootFeature, RootView, LaunchArguments
ios/HomeBar/Resources/                 PrivacyInfo.xcprivacy (new), GoogleService-Info.plist (Collin's, ignored by git)
ios/project.yml                        the package, -ObjC, the config file's copy step, the symbol script

android/.../homebar/reporting/         ErrorReport, ErrorReporter, ReportingDiagnostics, CrashReporting;
                                       FirebaseStart, CrashlyticsReporting (the only two that import Firebase)
android/.../homebar/settings/          SettingsScreen, SettingsPresenter, SettingsUi
android/.../homebar/catalog/           Diagnostics, CatalogRepository, CatalogLoadResult, CatalogUi
android/.../homebar/                   HomeBarApplication (starts reporting first), HomeBarGraph, RootPresenter,
                                       RootUi
android/app/                           build.gradle.kts, proguard-rules.pro, AndroidManifest.xml,
                                       google-services.json (Collin's, ignored by git)
android/gradle/libs.versions.toml      Firebase and its two plugins

specs/contracts/fixtures/reports/      error-report-cases.json (new, read by both test suites)
scripts/verify-firebase-boundary.py    new
.gitignore                             the two Firebase files
docs/privacy.md                        Collin's text, published with GitHub Pages
```

## Order of Work

| Part | Needs from Collin | What a person sees |
|---|---|---|
| 1. Spec (#315) | | Nothing |
| 2. Constitution (#316), merged | | Nothing |
| 3. Reports, without Firebase (#317) | | Nothing |
| 4. Settings (#318) | The privacy policy, published | The Settings tab |
| 5. Firebase (#319) | The two Firebase files | Nothing new. Reports now arrive |

Parts 3, 4 and 5 are a stack and each covers both platforms. Part 3 can merge alone. **Parts 4 and 5 merge together**, as
two pull requests of one stack: Settings says that reports are sent, which isn't true until part 5.

The privacy policy, `docs/privacy.md`, goes to `main` first, in a small pull request of its own. GitHub Pages publishes from
`main`, so the link in Settings works only after that.

## What Collin does

These need his accounts, and accepting terms or stating things in his name.

1. Create a Firebase project on the free Spark plan, with **Google Analytics off**. Don't create a database.
2. Add an iOS app with the bundle id `com.homebar.HomeBar` and an Android app with the package `com.homebar`. Download
   `GoogleService-Info.plist` and `google-services.json`, and keep a copy of each outside the repository. They are never
   committed ([research R7](./research.md#r7--the-config-files-stay-out-of-the-repository)). Once part 5's branch ignores
   them, put the first on the Mac and the second on the PC, at the paths in T019.
3. Open Crashlytics in the console for both apps, and check that its e-mail alerts are on.
4. In Google Cloud, under API keys, limit the iOS key to that bundle id and the Android key to that package with the
   release signing certificate.
5. Read and change [the privacy policy draft](./contracts/settings.md#the-privacy-policy-a-draft-for-collin), fill in its
   date, merge it as `docs/privacy.md`, and turn on GitHub Pages so it has an address.
6. When listing the apps, fill in Apple's App Privacy and Google's Data safety. Suggested answers are in
   [settings.md](./contracts/settings.md#the-store-forms-suggested-answers).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| A third destination for a version, a text and one link | Both stores require the policy link inside the app, and Collin expects more settings to follow | A button and a sheet on the recipe list is smaller, and was offered; he chose the tab. The iOS Settings app isn't inside the app, and Android has no equivalent |
