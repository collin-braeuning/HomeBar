# Implementation Plan: Crash and Error Reports

**Branch**: `029-error-reporting-spec` | **Date**: 2027-01-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/029-error-reporting/spec.md`

## Summary

The app already passes every problem through one place per platform. That place also makes a small report with a fixed
name and fixed details. Release builds send reports and crashes to Firebase Crashlytics. An About screen has the switch
that turns it off and the privacy policy. Only two files per platform import Firebase.

## Technical Context

**Language/Version**: Swift 6 and SwiftUI with TCA; Kotlin 2.4.21 and Compose with Circuit; Python 3 for the check

**Primary Dependencies**: Added: Firebase Crashlytics on both platforms, and the Google services and Crashlytics Gradle
plugins. No Google Analytics. Versions are in [research R9](./research.md#r9--versions)

**Storage**: One on/off value in `UserDefaults` / `SharedPreferences`. No store, schema or migration changes

**Testing**: Swift Testing; JUnit with Robolectric; one shared fixture; a new `make verify-firebase-boundary`

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps

**Performance Goals**: At most 50 ms added to the median cold launch (SC-004)

**Constraints**: Nothing waits for the network; tests never use it; the repository is public

**Scale/Scope**: 19 report names; one new screen; a few dozen people

Two things are unknown until they are tried, so they come first in part 5: whether the Crashlytics Gradle plugin works
with AGP 9.5.3, and whether anything is sent while the switch is off. Research R9 and R6 say what to do in each case.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. The rules go in the area specs and `diagnostics.md` |
| II. One-way state | Pass. The switch is state changed by an event. Sending is an effect behind a dependency |
| III. Native, with parity | Pass. Same names, details and words on both. No shared code |
| IV. Offline, sync-ready | Pass. Nothing waits for the network. The choice isn't a user-owned record (decision A10) |
| V. Tested at the state layer | Pass. Every dependency has a test value, and no test starts Firebase |
| VI. Reference slice | Pass. About copies the Catalog slice's structure |
| VII. Narrow and finished | **Fails as written**: crash reporting is recorded as v3 |
| Technology Stack | **Fails as written**: no network code in v1 or v2, and the backend is Supabase |

Both failures are settled by [the amendment](./contracts/constitution-amendment.md), part 2, which Collin approved (#321).
**Parts 3 to 5 must not merge before it does.**

## Depends On

- #321, the amendment, merged before parts 3 to 5.
- Collin's Firebase files and published privacy policy, before part 5 ([setup](#what-collin-does)).
- PR #287 (self-hosted iOS job) also changes `tests.yml`. Whichever merges later resolves it.
- #169 touches the same pantry reporting code. Neither needs the other.

## Area Specs This Changes

New rules take the next free numbers when they are written: SHL-058 on, SCI-063 on.

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| app-shell | What is sent and how often; what never is; the switch; About and its Copy; when reporting starts; where Firebase may be imported | SHL-037, SHL-038, SHL-039, SHL-040 | none |
| recipes | none | REC-006 | none |
| pantry | none | PAN-059 | none |
| screenshots-and-ci | `verify-firebase-boundary`; the reporting test build; symbol uploads | SCI-044, SCI-046, SCI-058, and the scenario contract's version | none |

`specs/contracts/diagnostics.md`: the reports table and the boundary move in, "Delivery is device-local" is rewritten, the
privacy table gains a "Sent" column, and `TODO(REMOTE_DIAGNOSTICS)` is closed. app-shell loses it from "Not built yet".

## Project Structure

```text
ios/HomeBar/Sources/Reporting/         ErrorReport, ErrorReportingClient, ReportingChoiceClient, CrashReporting;
                                       FirebaseStart, CrashlyticsReporting (the only two that import Firebase)
ios/HomeBar/Sources/About/             AboutFeature, AboutView
ios/HomeBar/Sources/Catalog/           DiagnosticsClient (also reports), CatalogLoadResult, CatalogFeature, CatalogListView
ios/HomeBar/Sources/App/               HomeBarApp (starts reporting first)
ios/HomeBar/Info.plist                 collection off by default (new)
ios/HomeBar/Resources/                 PrivacyInfo.xcprivacy (new), GoogleService-Info.plist (Collin's)
ios/project.yml                        the package, -ObjC, the symbol script

android/.../homebar/reporting/         ErrorReport, ErrorReporter, ReportingDiagnostics, ReportingChoice, CrashReporting;
                                       FirebaseStart, CrashlyticsReporting (the only two that import Firebase)
android/.../homebar/about/             AboutScreen, AboutPresenter, AboutUi
android/.../homebar/catalog/           Diagnostics, CatalogRepository, CatalogLoadResult, CatalogUi
android/.../homebar/                   HomeBarApplication (starts reporting first), HomeBarGraph
android/app/                           build.gradle.kts, proguard-rules.pro, AndroidManifest.xml,
                                       google-services.json (Collin's)
android/gradle/libs.versions.toml      Firebase and its two plugins

specs/contracts/fixtures/reports/      error-report-cases.json (new, read by both test suites)
scripts/verify-firebase-boundary.py    new
docs/privacy.md                        Collin's text, published with GitHub Pages
```

## Order of Work

| Part | Needs from Collin | What a person sees |
|---|---|---|
| 1. Spec (#315) | | Nothing |
| 2. Constitution (#316) | A review of #321 | Nothing |
| 3. Reports, without Firebase (#317) | | Nothing |
| 4. About (#318) | The words, and a contact address for the policy | The About screen |
| 5. Firebase (#319) | The two Firebase files, and the policy published | Nothing new. Reports now arrive |

Part 2 merges by itself, first. Parts 3, 4 and 5 are a stack and each covers both platforms. Part 3 can merge alone.
**Parts 4 and 5 merge together**, because the switch's text isn't true until part 5.

## What Collin does

These need his accounts, and accepting terms or stating things in his name.

1. Create a Firebase project on the free Spark plan, with **Google Analytics off**. Don't create a database.
2. Add an iOS app with the bundle id `com.homebar.HomeBar` and an Android app with the package `com.homebar`. Download
   `GoogleService-Info.plist` and `google-services.json`, and hand both to whoever builds part 5. They aren't secret.
3. Open Crashlytics in the console for both apps, and check that its e-mail alerts are on.
4. In Google Cloud, under API keys, limit the iOS key to that bundle id and the Android key to that package with the
   release signing certificate.
5. Read and change [the privacy policy draft](./contracts/about.md#the-privacy-policy-a-draft-for-collin), add a contact
   address, and turn on GitHub Pages so it has an address.
6. When listing the apps, fill in Apple's App Privacy and Google's Data safety. Suggested answers are in
   [about.md](./contracts/about.md#the-store-forms-suggested-answers).

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Principle VII and the Technology Stack, until amended | Collin asked for crash reports before release | Waiting for v3 leaves V1's crashes unknown |
| A new screen for one switch and one link | Both stores require the policy link inside the app | The iOS Settings app isn't inside the app, and Android has no equivalent |
