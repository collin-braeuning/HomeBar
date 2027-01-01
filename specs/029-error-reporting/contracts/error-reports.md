# Contract: Error Reports

What the app sends when something goes wrong without a crash, and where Firebase is allowed in the code. When the feature
is built, the reports table moves to [diagnostics.md](../../contracts/diagnostics.md), and this file points there.

## The reports

A report has a **name** and **details**. Both come from fixed lists. Nothing here is shown to the person.

| Diagnostics channel | Report name | Details |
|---|---|---|
| Recipe skipped | `recipe-skipped` | `index`, `field` |
| Ingredient skipped | `ingredient-skipped` | `index`, `field` |
| Alternatives dropped | `alternatives-dropped` | `index`, `field`, `count` |
| Catalog failed | `catalog-failed.` + `unreadable`, `not-json`, `malformed` or `unknown-version` | none |
| Drawings failed | `drawings-failed.` + `not-found`, `not-json`, `unknown-version` or `bad-contents` | none |
| Pantry store failed | `pantry-store-failed.` + `open`, `read`, `observe` or `write` | `error` |
| Recipe preferences store failed | `preferences-store-failed.` + `open`, `read`, `observe` or `write` | `error` |
| Orphaned pantry record | none, it is never sent | |

| Detail | Value |
|---|---|
| `index` | The entry's position in the catalog file, as a number |
| `field` | The key paths, joined with `,` when there are several |
| `count` | How many alternatives the line had |
| `error` | Android: the error's class name. iOS: the error's type name, a space, its `NSError` domain, a space and its code, such as `SwiftDataError SwiftData.SwiftDataError 1` |

The four catalog causes, which both platforms' existing failures map to:

| Cause | When |
|---|---|
| `unreadable` | The file is missing or can't be read |
| `not-json` | It isn't JSON |
| `malformed` | It isn't an object, has no whole-number `schemaVersion`, or has no `ingredients` or `recipes` list |
| `unknown-version` | Its `schemaVersion` isn't one this build knows |

## Rules

1. The log line comes first, then the report.
2. A report name is sent once per launch. The set of names already sent is kept in memory only.
3. Before sending, the reporter checks the person's choice. When it is off, the report is dropped, not kept.
4. The details are the ones in the table and no others. In particular: no `recipeId`, `ingredientId`, `reason`, owner,
   error message, file path or stack of the original error.
5. Sending never throws, never waits and may be called from any thread.

## How each platform hands a report to Crashlytics

Crashlytics decides how reports are grouped. These shapes give one group per report name.

- **iOS**: `record(error:)` with an `NSError` whose `domain` is the report's name, whose `code` is 0 and whose `userInfo`
  is the details. Crashlytics groups by domain and code.
- **Android**: `recordException(throwable, keys)`. The throwable is the app's own `ReportedError`, its message is the
  report's name, and its stack trace is replaced by one frame whose class is the report's name, because Crashlytics groups
  mostly by stack frames. `keys` is the details.

Crashlytics keeps the 8 newest of these per launch and sends them the next time the app opens. That is why rule 2 exists:
a store that fails on every tap would push out everything else.

## The boundary

```text
state layer → DiagnosticsClient / Diagnostics ─┬→ the phone's log (as today)
                                               └→ ErrorReporter ── checks the choice, once per name ──→ Crashlytics
app start   → CrashReporting.start ──→ Firebase, then Crashlytics
About       → ReportingChoice ──→ CrashReporting
```

Only these files may import Firebase:

| Platform | File | Holds |
|---|---|---|
| iOS | `ios/HomeBar/Sources/Reporting/FirebaseStart.swift` | `FirebaseApp.configure()` and nothing else |
| iOS | `ios/HomeBar/Sources/Reporting/CrashlyticsReporting.swift` | Every Crashlytics call |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/FirebaseStart.kt` | `FirebaseApp.initializeApp` and nothing else |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/CrashlyticsReporting.kt` | Every Crashlytics call |

`make verify-firebase-boundary` fails when another file imports `Firebase…` or `com.google.firebase…`, and when either
build lists an Analytics package or any file sets a Crashlytics user id. A later part (login, a database) adds its own file to the list, in its own pull request.

## What the state layer and the app see

| Name | iOS | Android | Behaviour |
|---|---|---|---|
| Error reporter | `ErrorReportingClient` (`@Dependency`) | `ErrorReporter` (interface) | `send(report)` |
| Reporting choice | `ReportingChoiceClient` (`@Dependency`) | `ReportingChoice` (interface) | `isOn()`, `set(on)`. Kept in `UserDefaults` / `SharedPreferences` under `com.homebar.sendsReports`. Absent means on |
| Crash reporting | `CrashReporting` | `CrashReporting` | `start()` at launch, `choiceChanged(on)` from About |

The test value of each records its calls. On iOS an unset test value fails the test, as `SharedCatalog`'s does.

**`start()`**, in this order, in release builds only:

1. Start Firebase.
2. Set Crashlytics collection to the person's choice.
3. When the choice is off, delete unsent reports.

**`choiceChanged(off)`**: set collection to off, and delete unsent reports. Crashlytics applies "off" from the next launch,
so a crash before then is caught by step 3 of that launch's `start()`.
**`choiceChanged(on)`**: delete unsent reports, then set collection to on.

Collection is off by default in the apps' own configuration (`FirebaseCrashlyticsCollectionEnabled`,
`firebase_crashlytics_collection_enabled`), so a mistake in `start()` sends nothing rather than everything.
