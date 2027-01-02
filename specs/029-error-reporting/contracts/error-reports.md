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
| Catalog failed | `catalog-failed.` + `unreadable`, `not-json`, `malformed` or `unknown-version` | `version`, for `unknown-version` only |
| Drawings failed | `drawings-failed.` + `not-found`, `not-json`, `unknown-version` or `bad-contents` | none |
| Pantry store failed | `pantry-store-failed.` + `open`, `read`, `observe` or `write` | `error` |
| Recipe preferences store failed | `preferences-store-failed.` + `open`, `read`, `observe` or `write` | `error` |
| Orphaned pantry record | none, it is never sent | |

| Detail | Value |
|---|---|
| `index` | The entry's position in the catalog file, as a number |
| `field` | The key paths, joined with `,` when there are several |
| `count` | How many alternatives the line had |
| `version` | The catalog's `schemaVersion`, a whole number |
| `error` | The platform's own value. Android: the error's short class name, or `Throwable` when it has none. iOS: the error's type name, a space, its `NSError` domain, a space and its code, such as `SwiftDataError SwiftData.SwiftDataError 1` |

The four catalog causes, the same on both platforms. iOS counts a `schemaVersion` that isn't a whole number as an unknown
version today; it becomes `malformed`. The log line has the same cause and version as the report.

| Cause | When |
|---|---|
| `unreadable` | The file is missing or can't be read |
| `not-json` | It isn't JSON |
| `malformed` | It isn't an object, has no whole-number `schemaVersion`, or has no `ingredients` or `recipes` list |
| `unknown-version` | Its `schemaVersion` isn't one this build knows |

## Rules

1. The log line comes first, then the report.
2. A report name is sent once per launch. The set of names already sent is kept in memory only.
3. The details are the ones in the table and no others. In particular: no `recipeId`, `ingredientId`, `reason`, owner,
   error message, file path or stack of the original error.
4. Sending never throws, never waits and may be called from any thread.
5. Nothing is handed to Crashlytics unless `start()` has succeeded. Until then, and always in a debug build, a report is
   dropped after its log line. Calling Crashlytics before Firebase has started ends the app.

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
                                               └→ ErrorReporter ── once per name ──→ Crashlytics
app start   → CrashReporting.start ──→ Firebase, then Crashlytics
```

Only these files may import Firebase:

| Platform | File | Holds |
|---|---|---|
| iOS | `ios/HomeBar/Sources/Reporting/FirebaseStart.swift` | A check that the options load, then `FirebaseApp.configure()`. It says whether Firebase started, and does nothing else |
| iOS | `ios/HomeBar/Sources/Reporting/CrashlyticsReporting.swift` | Every Crashlytics call |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/FirebaseStart.kt` | `FirebaseApp.initializeApp`. It says whether Firebase started, and does nothing else |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/CrashlyticsReporting.kt` | Every Crashlytics call |

`make verify-firebase-boundary` fails when another file imports `Firebase…` or `com.google.firebase…`, and when either
build lists an Analytics package, any file sets a Crashlytics user id, or a committed build file turns on the reporting test
build's flag. A later part (login, a database) adds its own file to the list, in its own pull request.

## What the state layer and the app see

| Name | iOS | Android | Behaviour |
|---|---|---|---|
| Error reporter | `ErrorReportingClient` (`@Dependency`) | `ErrorReporter` (interface) | `send(report)` |
| Crash reporting | `CrashReporting` | `CrashReporting` | `start()` at launch |

The test value of each records its calls. On iOS an unset test value fails the test, as `SharedCatalog`'s does.

**`start()`** runs before a store or the catalog is opened. In a release build it starts Firebase, and Crashlytics starts
with it. In any other build it does nothing, so nothing is collected or sent. If Firebase can't start, for example because a
clone has no config file, the app goes on without reports.
